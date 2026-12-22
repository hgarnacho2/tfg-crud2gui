#!/usr/bin/env bash
set -euo pipefail

header=""
reset=""
if [[ -t 1 && "${TERM:-}" != "dumb" && -z "${NO_COLOR:-}" ]]; then
    header=$'\033[38;5;208m'
    reset=$'\033[0m'
fi

printf '\n%s[%s]%s\n' "$header" "Ejecutando los tests de java-model-extractor" "$reset"

script_dir=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)
project_root=$(cd -- "$script_dir/../../.." && pwd)

mkdir -p "$project_root/log"
finish() {
    local status=$?
    if (( status == 0 )); then
        printf '\n\033[1;32m[OK] Tests del módulo java-model-extractor finalizados. Resultado guardado en: log/test-java-model-extractor.log\033[0m\n'
    else
        printf '\n\033[1;31m[KO] Tests del módulo java-model-extractor fallidos (código %d). Revisa el resultado en: log/test-java-model-extractor.log\033[0m\n' "$status"
    fi
}
trap finish EXIT
mvn -f "$project_root/pom.xml" -pl modules/java-model-extractor -am test 2>&1 | tee "$project_root/log/test-java-model-extractor.log"


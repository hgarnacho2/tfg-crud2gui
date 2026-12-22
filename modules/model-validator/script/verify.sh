#!/usr/bin/env bash
set -euo pipefail

header=""
reset=""
if [[ -t 1 && "${TERM:-}" != "dumb" && -z "${NO_COLOR:-}" ]]; then
    header=$'\033[1;32m'
    reset=$'\033[0m'
fi

script_dir=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)
project_root=$(cd -- "$script_dir/../../.." && pwd)

printf '\n%s[%s]%s\n' "$header" "Verificando model y model-validator" "$reset"
mkdir -p "$project_root/log"
finish() {
    local status=$?
    if (( status == 0 )); then
        printf '\n\033[1;32m[OK] Verificación del módulo model-validator finalizada. Resultado guardado en: log/verify-model-validator.log\033[0m\n'
    else
        printf '\n\033[1;31m[KO] Verificación del módulo model-validator fallida (código %d). Revisa el resultado en: log/verify-model-validator.log\033[0m\n' "$status"
    fi
}
trap finish EXIT
mvn -f "$project_root/pom.xml" -pl modules/model-validator -am clean verify 2>&1 | tee "$project_root/log/verify-model-validator.log"

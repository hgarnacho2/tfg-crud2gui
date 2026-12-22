#!/usr/bin/env bash
set -euo pipefail

header=""
reset=""
if [[ -t 1 && "${TERM:-}" != "dumb" && -z "${NO_COLOR:-}" ]]; then
    header=$'\033[1;35m'
    reset=$'\033[0m'
fi

# Extrae la descripcion del pom.xml
get_module_description() {
    local pom_file="$1"
    if [[ -f "$pom_file" ]]; then
        grep -oP '(?<=<description>).*?(?=</description>)' "$pom_file" | head -1
    fi
}

script_dir=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)
module_dir="$(cd -- "$script_dir/.." && pwd)"
pom_file="$module_dir/pom.xml"
description=$(get_module_description "$pom_file" || echo "")
project_root=$(cd -- "$script_dir/../../.." && pwd)
printf '\n%s[%s]%s\n' "$header" "Compilando e instalando el módulo java-model-extractor" "$reset"
if [[ -n "$description" ]]; then
    printf '%s%s%s\n' "$header" "$description" "$reset"
fi
mkdir -p "$project_root/log"
finish() {
    local status=$?
    if (( status == 0 )); then
        printf '\n\033[1;32m[OK] Instalación del módulo java-model-extractor finalizada. Resultado guardado en: log/install-java-model-extractor.log\033[0m\n'
    else
        printf '\n\033[1;31m[KO] Instalación del módulo java-model-extractor fallida (código %d). Revisa el resultado en: log/install-java-model-extractor.log\033[0m\n' "$status"
    fi
}
trap finish EXIT
mvn -f "$project_root/pom.xml" -pl modules/java-model-extractor -am install 2>&1 | tee "$project_root/log/install-java-model-extractor.log"

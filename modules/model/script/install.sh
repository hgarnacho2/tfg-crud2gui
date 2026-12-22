#!/usr/bin/env bash
set -euo pipefail

header=""
reset=""
if [[ -t 1 && "${TERM:-}" != "dumb" && -z "${NO_COLOR:-}" ]]; then
    header=$'\033[1;35m'
    reset=$'\033[0m'
fi

# Extrae la descripción del pom.xml
get_module_description() {
    local pom_file="$1"
    if [[ -f "$pom_file" ]]; then
        grep -oP '(?<=<description>).*?(?=</description>)' "$pom_file" | head -1
    fi
}

module_dir="$(dirname "$0")/.."
pom_file="$module_dir/pom.xml"
description=$(get_module_description "$pom_file" || echo "")

printf '\n%s[%s]%s\n' "$header" "Compilando e instalando el módulo model" "$reset"
if [[ -n "$description" ]]; then
    printf '%s%s%s\n' "$header" "$description" "$reset"
fi

cd "$module_dir"
project_root=$(cd ../.. && pwd)
mkdir -p "$project_root/log"
finish() {
    local status=$?
    if (( status == 0 )); then
        printf '\n\033[1;32m[OK] Instalación del módulo model finalizada. Resultado guardado en: log/install-model.log\033[0m\n'
    else
        printf '\n\033[1;31m[KO] Instalación del módulo model fallida (código %d). Revisa el resultado en: log/install-model.log\033[0m\n' "$status"
    fi
}
trap finish EXIT
mvn clean install 2>&1 | tee "$project_root/log/install-model.log"


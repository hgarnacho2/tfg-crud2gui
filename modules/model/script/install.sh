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
mvn clean install

printf '\n%s[%s]%s\n' "$header" "Instalación completada con éxito" "$reset"

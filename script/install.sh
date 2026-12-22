#!/usr/bin/env bash
set -euo pipefail

header=""
reset=""
ok=""
ko=""
if [[ -t 1 && "${TERM:-}" != "dumb" && -z "${NO_COLOR:-}" ]]; then
    header=$'\033[1;35m'
    reset=$'\033[0m'
    ok=$'\033[1;32m'
    ko=$'\033[1;31m'
fi

# Extrae la descripcion del pom.xml
get_module_description() {
    local pom_file="$1"
    if [[ -f "$pom_file" ]]; then
        grep -oP '(?<=<description>).*?(?=</description>)' "$pom_file" | head -1
    fi
}

module_dir="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)"
pom_file="$module_dir/pom.xml"
description=$(get_module_description "$pom_file" || echo "")
printf '\n%s[%s]%s\n' "$header" "Compilando e instalando todos los módulos del proyecto" "$reset"
if [[ -n "$description" ]]; then
    printf '%s%s%s\n' "$header" "$description" "$reset"
fi

cd "$module_dir"
mkdir -p log
finish() {
    local status=$?
    if (( status == 0 )); then
        printf '\n%s[OK] Instalación finalizada. Resultado guardado en: log/install.log%s\n' "$ok" "$reset"
    else
        printf '\n%s[KO] Instalación fallida (código %d). Revisa el resultado en: log/install.log%s\n' "$ko" "$status" "$reset"
    fi
}
trap finish EXIT
mvn clean install 2>&1 | tee log/install.log | sed -u -n 's/^\[INFO\] Building \(.*\)$/\n>>> Módulo: \1/p'


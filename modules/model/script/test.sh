#!/usr/bin/env bash
set -euo pipefail

header=""
reset=""
if [[ -t 1 && "${TERM:-}" != "dumb" && -z "${NO_COLOR:-}" ]]; then
    header=$'\033[38;5;208m'
    reset=$'\033[0m'
fi

printf '\n%s[%s]%s\n' "$header" "Ejecutando los tests del módulo model" "$reset"
cd "$(dirname "$0")/.."
mvn test

printf '%s[%s]%s\n' "$header" "Tests de model completados con éxito" "$reset"

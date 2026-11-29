#!/usr/bin/env bash
set -euo pipefail

header=""
reset=""
if [[ -t 1 && "${TERM:-}" != "dumb" && -z "${NO_COLOR:-}" ]]; then
    header=$'\033[38;5;208m'
    reset=$'\033[0m'
fi

printf '\n%s[%s]%s\n' "$header" "Ejecutando los tests del módulo statement-analyzer" "$reset"
# Nos situamos en la raíz del módulo statement-analyzer (subiendo un nivel desde script/)
cd "$(dirname "$0")/.."
mvn test

printf '%s[%s]%s\n' "$header" "¡Pruebas de statement-analyzer completadas con éxito!" "$reset"

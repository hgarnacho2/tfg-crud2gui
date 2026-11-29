#!/usr/bin/env bash
set -euo pipefail

header=""
reset=""
if [[ -t 1 && "${TERM:-}" != "dumb" && -z "${NO_COLOR:-}" ]]; then
    header=$'\033[38;5;208m'
    reset=$'\033[0m'
fi

# Nos situamos siempre en la raíz del proyecto (subiendo un nivel desde script/)
cd "$(dirname "$0")/.."

# Si le pasas un argumento (ej: ./script/test.sh modules/common), ejecuta solo ese módulo.
# Si no le pasas nada, puedes decidir si ejecuta todo o avisa.
if [ -n "${1:-}" ]; then
    printf '\n%s[%s]%s\n' "$header" "Ejecutando tests para el módulo: $1 ==/=" "$reset"
    mvn test -pl "$1"
else
    printf '%s[%s]%s\n' "$header" "Ejecutando los tests de todo el proyecto" "$reset"
    mvn test
fi

printf '%s[%s]%s\n' "$header" "¡Pruebas completadas con éxito!" "$reset"

#!/usr/bin/env bash
set -euo pipefail

header=""
reset=""
if [[ -t 1 && "${TERM:-}" != "dumb" && -z "${NO_COLOR:-}" ]]; then
    header=$'\033[1;35m'
    reset=$'\033[0m'
fi

if [ -z "${1:-}" ]; then
    echo "No se ha indicado proveedor, se usará 'gemini' por defecto."
    PROVIDER="gemini"
else
    PROVIDER="$1"
fi

# Navegar a la raíz del proyecto statement-analyzer (subiendo desde la carpeta script/)
cd "$(dirname "$0")/.."

printf '\n%s[%s]%s\n' "$header" "Listando modelos disponibles para el proveedor: $PROVIDER" "$reset"
mvn -q compile exec:java -Dexec.args="list $PROVIDER"
printf '\n%s[%s]%s\n' "$header" "Proceso completado" "$reset"

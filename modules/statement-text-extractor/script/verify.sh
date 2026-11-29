#!/usr/bin/env bash
set -euo pipefail

header=""
reset=""
if [[ -t 1 && "${TERM:-}" != "dumb" && -z "${NO_COLOR:-}" ]]; then
    header=$'\033[1;32m'
    reset=$'\033[0m'
fi

printf '\n%s[%s]%s\n' "$header" "Verificando statement-text-extractor" "$reset"

# Ir al directorio raíz del módulo Maven
cd "$(dirname "$0")/.."

echo "Verificando el módulo Maven statement-text-extractor..."
mvn clean verify

echo "Verificación completada correctamente."
printf '\n%s[%s]%s\n' "$header" "Verificacion completada" "$reset"

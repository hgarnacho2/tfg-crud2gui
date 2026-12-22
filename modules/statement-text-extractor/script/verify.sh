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
project_root=$(cd ../.. && pwd)
mkdir -p "$project_root/log"
finish() {
    local status=$?
    if (( status == 0 )); then
        printf '\n\033[1;32m[OK] Verificación del módulo statement-text-extractor finalizada. Resultado guardado en: log/verify-statement-text-extractor.log\033[0m\n'
    else
        printf '\n\033[1;31m[KO] Verificación del módulo statement-text-extractor fallida (código %d). Revisa el resultado en: log/verify-statement-text-extractor.log\033[0m\n' "$status"
    fi
}
trap finish EXIT
mvn clean verify 2>&1 | tee "$project_root/log/verify-statement-text-extractor.log"


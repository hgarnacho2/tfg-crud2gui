#!/usr/bin/env bash
set -euo pipefail

header=""
reset=""
if [[ -t 1 && "${TERM:-}" != "dumb" && -z "${NO_COLOR:-}" ]]; then
    header=$'\033[38;5;208m'
    reset=$'\033[0m'
fi

printf '\n%s[%s]%s\n' "$header" "Ejecutando los tests del módulo common" "$reset"
# Nos situamos en la raíz del módulo common (subiendo un nivel desde script/)
cd "$(dirname "$0")/.."
project_root=$(cd ../.. && pwd)
mkdir -p "$project_root/log"
finish() {
    local status=$?
    if (( status == 0 )); then
        printf '\n\033[1;32m[OK] Tests del módulo common finalizados. Resultado guardado en: log/test-common.log\033[0m\n'
    else
        printf '\n\033[1;31m[KO] Tests del módulo common fallidos (código %d). Revisa el resultado en: log/test-common.log\033[0m\n' "$status"
    fi
}
trap finish EXIT
mvn test 2>&1 | tee "$project_root/log/test-common.log"


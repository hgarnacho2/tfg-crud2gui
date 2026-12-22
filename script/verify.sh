#!/usr/bin/env bash
set -euo pipefail

header=""
reset=""
ok=""
ko=""
if [[ -t 1 && "${TERM:-}" != "dumb" && -z "${NO_COLOR:-}" ]]; then
    header=$'\033[1;32m'
    reset=$'\033[0m'
    ok=$'\033[1;32m'
    ko=$'\033[1;31m'
fi

printf '\n%s[%s]%s\n' "$header" "Verificando tfg-crud2gui" "$reset"

# Ir al directorio raíz del módulo Maven
cd "$(dirname "$0")/.."
mkdir -p log
finish() {
    local status=$?
    if (( status == 0 )); then
        printf '\n%s[OK] Verificación finalizada. Resultado guardado en: log/verify.log%s\n' "$ok" "$reset"
    else
        printf '\n%s[KO] Verificación fallida (código %d). Revisa el resultado en: log/verify.log%s\n' "$ko" "$status" "$reset"
    fi
}
trap finish EXIT

echo
echo "Verificando todos los módulos del proyecto..."
mvn clean verify 2>&1 | tee log/verify.log | sed -u -n 's/^\[INFO\] Building \(.*\)$/\n>>> Módulo: \1/p'

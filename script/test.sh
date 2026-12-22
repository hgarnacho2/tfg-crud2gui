#!/usr/bin/env bash
set -euo pipefail

header=""
reset=""
ok=""
ko=""
if [[ -t 1 && "${TERM:-}" != "dumb" && -z "${NO_COLOR:-}" ]]; then
    header=$'\033[38;5;208m'
    reset=$'\033[0m'
    ok=$'\033[1;32m'
    ko=$'\033[1;31m'
fi

# Nos situamos siempre en la raíz del proyecto (subiendo un nivel desde script/)
cd "$(dirname "$0")/.."
mkdir -p log
finish() {
    local status=$?
    if (( status == 0 )); then
        printf '\n%s[OK] Pruebas finalizadas. Resultado guardado en: log/test.log%s\n' "$ok" "$reset"
    else
        printf '\n%s[KO] Pruebas fallidas (código %d). Revisa el resultado en: log/test.log%s\n' "$ko" "$status" "$reset"
    fi
}
trap finish EXIT

# Si le pasas un argumento (ej: ./script/test.sh modules/common), ejecuta solo ese módulo.
# Si no le pasas nada, puedes decidir si ejecuta todo o avisa.
if [ -n "${1:-}" ]; then
    printf '\n%s[%s]%s\n' "$header" "Ejecutando tests para el módulo: $1 ==/=" "$reset"
    mvn test -pl "$1" 2>&1 | tee log/test.log | sed -u -n 's/^\[INFO\] Building \(.*\)$/\n>>> Módulo: \1/p'
else
    printf '\n%s[%s]%s\n' "$header" "Ejecutando los tests de todo el proyecto" "$reset"
    mvn test 2>&1 | tee log/test.log | sed -u -n 's/^\[INFO\] Building \(.*\)$/\n>>> Módulo: \1/p'
fi


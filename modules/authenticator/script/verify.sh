#!/usr/bin/env bash
set -euo pipefail

header=""
reset=""
if [[ -t 1 && "${TERM:-}" != "dumb" && -z "${NO_COLOR:-}" ]]; then
    header=$'\033[1;32m'
    reset=$'\033[0m'
fi

script_dir=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)
project_root=$(cd -- "$script_dir/../../.." && pwd)

printf '\n%s[%s]%s\n' "$header" "Verificando common y authenticator" "$reset"
mkdir -p "$project_root/log"
finish() {
    local status=$?
    if (( status == 0 )); then
        printf '\n\033[1;32m[OK] Verificación del módulo authenticator finalizada. Resultado guardado en: log/verify-authenticator.log\033[0m\n'
    else
        printf '\n\033[1;31m[KO] Verificación del módulo authenticator fallida (código %d). Revisa el resultado en: log/verify-authenticator.log\033[0m\n' "$status"
    fi
}
trap finish EXIT
mvn -f "$project_root/pom.xml" -pl modules/authenticator -am clean verify 2>&1 | tee "$project_root/log/verify-authenticator.log"

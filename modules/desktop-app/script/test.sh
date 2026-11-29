#!/usr/bin/env bash
set -euo pipefail

header=""
reset=""
if [[ -t 1 && "${TERM:-}" != "dumb" && -z "${NO_COLOR:-}" ]]; then
    header=$'\033[38;5;208m'
    reset=$'\033[0m'
fi

script_dir=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)
project_root=$(cd -- "$script_dir/../../.." && pwd)

printf '\n%s[%s]%s\n' "$header" "Ejecutando tests de CRUD2GUI Desktop App" "$reset"
mvn -f "$project_root/pom.xml" -pl modules/desktop-app -am test
printf '%s[%s]%s\n' "$header" "Tests completados" "$reset"

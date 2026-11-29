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

printf '\n%s[%s]%s\n' "$header" "Verificando java-model-extractor" "$reset"
mvn -f "$project_root/pom.xml" -pl modules/java-model-extractor -am verify
printf '\n%s[%s]%s\n' "$header" "Verificacion completada" "$reset"

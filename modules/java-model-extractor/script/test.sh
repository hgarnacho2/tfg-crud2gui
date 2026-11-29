#!/usr/bin/env bash
set -euo pipefail

header=""
reset=""
if [[ -t 1 && "${TERM:-}" != "dumb" && -z "${NO_COLOR:-}" ]]; then
    header=$'\033[38;5;208m'
    reset=$'\033[0m'
fi

printf '\n%s[%s]%s\n' "$header" "Ejecutando los tests de java-model-extractor" "$reset"

script_dir=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)
project_root=$(cd -- "$script_dir/../../.." && pwd)

mvn -f "$project_root/pom.xml" -pl modules/java-model-extractor -am test

printf '\n%s[%s]%s\n' "$header" "Tests de java-model-extractor completados con éxito" "$reset"

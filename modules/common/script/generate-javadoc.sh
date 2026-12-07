#!/usr/bin/env bash
set -euo pipefail

header=""
reset=""
if [[ -t 1 && "${TERM:-}" != "dumb" && -z "${NO_COLOR:-}" ]]; then
    header=$'\033[1;36m'
    reset=$'\033[0m'
fi

script_dir="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
module_dir="$(cd "$script_dir/.." && pwd)"
module_name="$(basename "$module_dir")"
project_root="$(cd "$script_dir/../../.." && pwd)"
docs_dir="$module_dir/docs"

printf '\n%s[%s]%s\n' "$header" "Generando Javadoc del modulo $module_name" "$reset"

rm -f "$module_dir/target/maven-javadoc-plugin-stale-data.txt"
mvn -f "$project_root/pom.xml" -pl "modules/$module_name" -am compile \
    org.apache.maven.plugins:maven-javadoc-plugin:3.12.0:javadoc \
    -Ddoclint=none -Dshow=package

mkdir -p "$docs_dir"
cp -R "$module_dir/target/reports/apidocs/." "$docs_dir/"

printf '\n%s[%s]%s\n' "$header" "Javadoc generado y copiado a docs/index.html" "$reset"

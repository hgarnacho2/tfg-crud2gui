#!/usr/bin/env bash
set -euo pipefail

header=""
reset=""
if [[ -t 1 && "${TERM:-}" != "dumb" && -z "${NO_COLOR:-}" ]]; then
    header=$'\033[1;34m'
    reset=$'\033[0m'
fi

script_dir=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)
module_dir=$(cd -- "$script_dir/.." && pwd)
project_root=$(cd -- "$script_dir/../../.." && pwd)
install_dependencies=false
show_info=false

usage() {
    cat >&2 <<USAGE
Uso: $0 [opciones]

Opciones:
	--install      Instala desktop-app y sus dependencias antes de arrancar.
	--no-install   Alias compatible; omite la instalación (comportamiento predeterminado).
	--debug        Muestra la salida INFO de Maven y el diagnóstico DEBUG de MSAL.
	-h, --help     Muestra esta ayuda.

Ejemplos:
	$0
	$0 --install
	$0 --no-install
	$0 --debug --no-install
USAGE
    exit 2
}

for arg in "$@"; do
    case "$arg" in
        --install)
            install_dependencies=true
            ;;
        --no-install)
            install_dependencies=false
            ;;
        --debug)
            show_info=true
            ;;
        -h|--help)
            usage
            ;;
        *)
            echo "Opción desconocida: $arg" >&2
            usage
            ;;
    esac
done

cd "$project_root"

maven=(mvn)
if [[ "$show_info" != "true" ]]; then
    maven+=(-q)
else
    export MAVEN_OPTS="${MAVEN_OPTS:-} -Dorg.slf4j.simpleLogger.log.com.microsoft.aad.msal4j=debug"
fi

if [[ "$install_dependencies" == "true" ]]; then
    printf '\n%s[%s]%s\n' "$header" "Preparando dependencias de CRUD2GUI Desktop App" "$reset"
    "${maven[@]}" -f "$project_root/pom.xml" -pl modules/desktop-app -am -DskipTests install
fi

printf '%s[%s]%s\n' "$header" "Iniciando CRUD2GUI Desktop App ..." "$reset"
"${maven[@]}" -f "$module_dir/pom.xml" javafx:run
printf '%s[%s]%s\n' "$header" "Ejecucion completada" "$reset"

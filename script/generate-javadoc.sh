#!/usr/bin/env bash
set -euo pipefail

header=""
reset=""
if [[ -t 1 && "${TERM:-}" != "dumb" && -z "${NO_COLOR:-}" ]]; then
    header=$'\033[1;36m'
    reset=$'\033[0m'
fi

script_dir="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
project_root="$(cd "$script_dir/.." && pwd)"
generated_dir="$project_root/target/reports/apidocs"
overview_file="$project_root/target/generated-javadoc-overview.html"
docs_dir="$project_root/docs/javadoc"
api_dir="$docs_dir/api"
index_file="$docs_dir/index.html"

pom_element() {
    local tag="$1"
    local pom_file="$2"

    awk -v tag="$tag" '
        BEGIN {
            opening = "<" tag ">"
            closing = "</" tag ">"
        }
        !inside && index($0, opening) {
            inside = 1
            sub(".*" opening, "")
        }
        inside {
            if (index($0, closing)) {
                sub(closing ".*", "")
                if ($0 != "") print
                exit
            }
            if ($0 != "") print
        }
    ' "$pom_file" |
        tr '\n' ' ' |
        sed -E 's/[[:space:]]+/ /g; s/^ //; s/ $//'
}

html_escape() {
    printf '%s' "$1" | sed -e 's/&/\&amp;/g' -e 's/</\&lt;/g' -e 's/>/\&gt;/g'
}

printf '\n%s[%s]%s\n' "$header" "Generando Javadoc global de todos los modulos" "$reset"

mkdir -p "$project_root/target"
{
    cat <<'HTML'
<html>
<body>
<h2>Modulos Maven</h2>
<p>Paquetes incluidos en cada modulo Maven:</p>
<div class="caption"><span>Modules and Packages</span></div>
<div class="summary-table three-column-summary" style="font-family:var(--body-font-family)">
<div class="table-header col-first">Maven Module</div>
<div class="table-header col-second">Description</div>
<div class="table-header col-last">Packages</div>
HTML
    module_index=0
    while IFS= read -r module_path; do
        [[ -n "$module_path" ]] || continue
        module_dir="$project_root/$module_path"
        [[ -f "$module_dir/pom.xml" ]] || continue

        module_id="$(basename "$module_dir")"
        module_description="$(pom_element description "$module_dir/pom.xml")"
        source_root="$module_dir/src/main/java"
        packages=""
        if [[ -d "$source_root" ]]; then
            while IFS= read -r -d '' source_file; do
                package="$(sed -n -E 's/^[[:space:]]*package[[:space:]]+([[:alnum:]_.]+)[[:space:]]*;.*/\1/p' "$source_file" | head -n 1)"
                if [[ -n "$package" ]]; then
                    packages+="${package}"$'\n'
                fi
            done < <(find "$source_root" -type f -name '*.java' -print0)
        fi

        if (( module_index % 2 == 0 )); then
            row_color="even-row-color"
        else
            row_color="odd-row-color"
        fi
        printf '<div class="col-first %s"><a href="../../../modules/%s/docs/index.html"><strong>%s</strong></a></div>\n' \
            "$row_color" "$module_id" "$module_id"
        printf '<div class="col-second %s">%s</div>\n' \
            "$row_color" "$(html_escape "$module_description")"
        printf '<div class="col-last %s">\n' "$row_color"
        linked_packages=false
        if [[ -n "$packages" ]]; then
            while IFS= read -r package; do
                [[ -n "$package" ]] || continue
                package_path="${package//.//}"
                if [[ "$linked_packages" == false ]]; then
                    printf '<ul class="contents-list">\n'
                fi
                printf '<li><a href="%s/package-summary.html">%s</a></li>\n' "$package_path" "$package"
                linked_packages=true
            done < <(printf '%s' "$packages" | sort -u)
        fi
        if [[ "$linked_packages" == true ]]; then
            printf '</ul>\n'
        else
            printf '&nbsp;\n'
        fi
        printf '</div>\n'
        module_index=$((module_index + 1))
    done < <(sed -n 's|^[[:space:]]*<module>\([^<]*\)</module>[[:space:]]*$|\1|p' "$project_root/pom.xml")
    printf '</div>\n'
    cat <<'HTML'
</body>
</html>
HTML
} > "$overview_file"

rm -f "$project_root/target/maven-javadoc-plugin-stale-data.txt"
rm -rf "$generated_dir"

mvn -f "$project_root/pom.xml" -Doverview="$overview_file" -Ddoclint=none -Dshow=package compile \
    org.apache.maven.plugins:maven-javadoc-plugin:3.12.0:aggregate

if [[ ! -f "$generated_dir/index.html" ]]; then
    printf 'Error: no se encontro el Javadoc agregado en %s\n' "$generated_dir" >&2
    exit 1
fi

rm -rf "$docs_dir"
mkdir -p "$api_dir"
cp -R "$generated_dir/." "$api_dir/"

cat > "$index_file" <<'HTML'
<!DOCTYPE HTML>
<html lang="es">
<head>
<meta name="viewport" content="width=device-width, initial-scale=1">
<meta http-equiv="Content-Type" content="text/html; charset=UTF-8">
<title>CRUD2GUI - Maven Modules API</title>
<link rel="stylesheet" type="text/css" href="api/resource-files/jquery-ui.min.css">
<link rel="stylesheet" type="text/css" href="api/resource-files/stylesheet.css">
<script type="text/javascript" src="api/script-files/script.js"></script>
</head>
<body class="package-index-page">
<script type="text/javascript">const pathtoroot = "api/"; loadScripts(document, 'script');</script>
<noscript>
<div>JavaScript is disabled on your browser.</div>
</noscript>
<header role="banner">
<nav role="navigation">
<div class="top-nav" id="navbar-top">
<div class="nav-content">
<div class="nav-menu-button"><button id="navbar-toggle-button" aria-controls="navbar-top" aria-expanded="false" aria-label="Toggle navigation links"><span class="nav-bar-toggle-icon">&nbsp;</span><span class="nav-bar-toggle-icon">&nbsp;</span><span class="nav-bar-toggle-icon">&nbsp;</span></button></div>
<div class="skip-nav"><a href="#skip-navbar-top" title="Skip navigation links">Skip navigation links</a></div>
<ul id="navbar-top-firstrow" class="nav-list" title="Navigation">
<li class="nav-bar-cell1-rev">Modules</li>
<li><a href="api/index.html">Packages</a></li>
<li><a href="api/overview-tree.html">Tree</a></li>
<li><a href="api/deprecated-list.html">Deprecated</a></li>
<li><a href="api/index-all.html">Index</a></li>
<li><a href="api/search.html">Search</a></li>
<li><a href="api/help-doc.html#overview">Help</a></li>
</ul>
</div>
</div>
<div class="sub-nav">
<div class="nav-content">
<ol class="sub-nav-list"><li><a href="index.html" class="current-selection">CRUD2GUI modules</a></li></ol>
</div>
</div>
<span class="skip-nav" id="skip-navbar-top"></span>
</nav>
</header>
<div class="main-grid">
<main role="main">
<div class="header">
<h1 class="title">CRUD2GUI API - Maven Modules</h1>
</div>
<div id="all-modules-table">
<div class="caption"><span>Modules and Packages</span></div>
<div class="summary-table three-column-summary">
<div class="table-header col-first">Maven Module</div>
<div class="table-header col-second">Description</div>
<div class="table-header col-last">Packages</div>
HTML

module_index=0
while IFS= read -r module_path; do
    [[ -n "$module_path" ]] || continue
    module_dir="$project_root/$module_path"
    [[ -f "$module_dir/pom.xml" ]] || continue

    module_name="$(basename "$module_dir")"
    module_description="$(pom_element description "$module_dir/pom.xml")"
    source_root="$module_dir/src/main/java"
    packages=""
    if [[ -d "$source_root" ]]; then
        while IFS= read -r -d '' source_file; do
            package="$(sed -n -E 's/^[[:space:]]*package[[:space:]]+([[:alnum:]_.]+)[[:space:]]*;.*/\1/p' "$source_file" | head -n 1)"
            if [[ -n "$package" ]]; then
                packages+="${package}"$'\n'
            fi
        done < <(find "$source_root" -type f -name '*.java' -print0)
    fi

    if (( module_index % 2 == 0 )); then
        row_color="even-row-color"
    else
        row_color="odd-row-color"
    fi
    printf '<div class="col-first %s"><a href="../../modules/%s/docs/index.html"><strong>%s</strong></a></div>\n' \
        "$row_color" "$module_name" "$module_name" >> "$index_file"
    printf '<div class="col-second %s">%s</div>\n' \
        "$row_color" "$(html_escape "$module_description")" >> "$index_file"
    printf '<div class="col-last %s">\n' "$row_color" >> "$index_file"
    linked_packages=false
    if [[ -n "$packages" ]]; then
        while IFS= read -r package; do
            [[ -n "$package" ]] || continue
            package_path="${package//.//}"
            if [[ -f "$api_dir/$package_path/package-summary.html" ]]; then
                if [[ "$linked_packages" == false ]]; then
                    printf '<ul class="contents-list">\n' >> "$index_file"
                fi
                printf '<li><a href="api/%s/package-summary.html">%s</a></li>\n' "$package_path" "$package" >> "$index_file"
                linked_packages=true
            fi
        done < <(printf '%s' "$packages" | sort -u)
    fi

    if [[ "$linked_packages" == true ]]; then
        printf '</ul>\n' >> "$index_file"
    else
        printf 'No packages documented for this module.\n' >> "$index_file"
    fi
    printf '</div>\n' >> "$index_file"
    module_index=$((module_index + 1))
done < <(sed -n 's|^[[:space:]]*<module>\([^<]*\)</module>[[:space:]]*$|\1|p' "$project_root/pom.xml")

cat >> "$index_file" <<'HTML'
</div>
</main>
<footer>
<hr>
<p class="legal-copy"><small>CRUD2GUI API documentation</small></p>
</footer>
</div>
</body>
</html>
HTML

printf '\n%s[%s]%s\n' "$header" "Indice de modulos generado en docs/javadoc/index.html" "$reset"

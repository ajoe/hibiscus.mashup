#!/usr/bin/env bash
# Originalprojekt: The Hibiscus-Mashup Project
# Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
# Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
# Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
# Projekt: https://github.com/ajoe/hibiscus.mashup/
#
# Neu im Fork: registriert die Basis-Jars aus der lokalen Jameica-/Hibiscus-Installation
# und ruft danach den Maven-Build auf. Nutzung, Veränderung und Weitergabe nur
# unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
#
# Fork 1.0.25: Die provided-Abhängigkeiten werden vor dem Build im lokalen
# Maven-Repository registriert. install-file laufen mit einem leeren POM, damit
# nicht schon die Projekt-POM mit den noch fehlenden Basis-Artefakten gelesen wird.

set -euo pipefail

project_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$project_dir"

jameica_home="${JAMEICA_HOME:-C:/Program Files/jameica}"
hibiscus_home="${HIBISCUS_HOME:-$HOME/.jameica/plugins/hibiscus}"
swt_platform="${SWT_PLATFORM:-win64}"

set_property() {
  case "$1" in
    jameica.home) jameica_home="$2" ;;
    hibiscus.home) hibiscus_home="$2" ;;
    swt.platform) swt_platform="$2" ;;
  esac
}

read_property() {
  local property="${1#-D}"
  property="${property%%=*}"
  set_property "$property" "${1#*=}"
}

# Weil die Registration ein anderes POM nutzt, liest Maven .mvn/maven.config
# nicht automatisch aus diesem Projektverzeichnis. Das Skript übernimmt daher
# die Optionen selbst; Kommandozeilenoptionen stehen danach und haben Vorrang.
config_args=()
if [[ -f .mvn/maven.config ]]; then
  while IFS= read -r line || [[ -n "$line" ]]; do
    line="${line%$'\r'}"
    [[ "$line" =~ ^[[:space:]]*$ ]] && continue
    [[ "$line" =~ ^[[:space:]]*# ]] && continue
    config_args+=("$line")
  done < .mvn/maven.config
fi

# Nur Optionen übernehmen, die auch die Registration braucht. Goals (verify,
# clean ...) und -f bleiben für den eigentlichen Build reserviert; -f würde das
# leere Registrations-POM überschreiben.
build_args=("$@")
all_args=()
if ((${#config_args[@]} > 0)); then
  all_args+=("${config_args[@]}")
fi
if ((${#build_args[@]} > 0)); then
  all_args+=("${build_args[@]}")
fi
# Die beiden Standardoptionen machen das Array auch unter Bash 3.2 mit set -u
# nicht leer; sie werden beim Aufruf nicht noch einmal ergänzt.
registration_args=(-B -ntp)
for ((i = 0; i < ${#all_args[@]}; i++)); do
  argument="${all_args[i]}"
  case "$argument" in
    -D*=*)
      read_property "$argument"
      registration_args+=("$argument")
      ;;
    -D)
      if ((i + 1 < ${#all_args[@]})); then
        i=$((i + 1))
        argument="-D${all_args[i]}"
        read_property "$argument"
        registration_args+=("$argument")
      fi
      ;;
    -Dmaven.repo.local)
      if ((i + 1 < ${#all_args[@]})); then
        i=$((i + 1))
        registration_args+=("-Dmaven.repo.local=${all_args[i]}")
      fi
      ;;
    -s|--settings|-gs|--global-settings)
      registration_args+=("$argument")
      if ((i + 1 < ${#all_args[@]})); then
        i=$((i + 1))
        registration_args+=("${all_args[i]}")
      fi
      ;;
    --settings=*|--global-settings=*|-o|--offline|-B|--batch-mode|-ntp|--no-transfer-progress|-q|--quiet)
      registration_args+=("$argument")
      ;;
    -f|--file)
      if ((i + 1 < ${#all_args[@]})); then
        i=$((i + 1))
      fi
      ;;
    --file=*)
      ;;
  esac
done

jar_files=(
  "$jameica_home/jameica.jar"
  "$jameica_home/lib/de_willuhn_util/de_willuhn_util.jar"
  "$jameica_home/lib/de_willuhn_ds/de_willuhn_ds.jar"
  "$jameica_home/lib/swt/$swt_platform/swt.jar"
  "$jameica_home/lib/swt/org.eclipse.jface-3.28.0.jar"
  "$jameica_home/lib/swt/org.eclipse.ui.forms_3.6.100.v20140422-1825.jar"
  "$hibiscus_home/hibiscus.jar"
)
group_ids=(
  de.willuhn.jameica
  de.willuhn
  de.willuhn
  org.eclipse
  org.eclipse
  org.eclipse
  de.willuhn.jameica
)
artifact_ids=(
  jameica
  de_willuhn_util
  de_willuhn_ds
  swt
  jface
  ui.forms
  hibiscus
)

for i in "${!jar_files[@]}"; do
  if [[ ! -f "${jar_files[i]}" ]]; then
    printf 'Basis-Jar fehlt: %s\n' "${jar_files[i]}" >&2
    printf 'Pfade mit -Djameica.home, -Dhibiscus.home und -Dswt.platform oder in .mvn/maven.config setzen.\n' >&2
    exit 1
  fi
done

registration_dir="$(mktemp -d "${TMPDIR:-/tmp}/hibiscus-mashup.XXXXXX")"
trap 'rm -rf -- "$registration_dir"' EXIT
cat > "$registration_dir/pom.xml" <<'EOF'
<project xmlns="http://maven.apache.org/POM/4.0.0">
  <modelVersion>4.0.0</modelVersion>
  <groupId>local</groupId>
  <artifactId>basis-registration</artifactId>
  <version>local</version>
</project>
EOF

for i in "${!jar_files[@]}"; do
  sh "$project_dir/mvnw" -f "$registration_dir/pom.xml" \
    "${registration_args[@]}" \
    org.apache.maven.plugins:maven-install-plugin:3.2.0:install-file \
    "-Dfile=${jar_files[i]}" "-DgroupId=${group_ids[i]}" \
    "-DartifactId=${artifact_ids[i]}" -Dversion=local -Dpackaging=jar
done

# Zum Build wird wieder die Projekt-POM sowie .mvn/maven.config verwendet.
sh "$project_dir/mvnw" "$@"

#!/system/bin/sh
# Recuper Bridge — run this from the AndroidIDE Terminal.
# Copies accessible AndroidIDE projects to shared storage; originals are never changed.
set -eu
OUT="/storage/emulated/0/AndroidIDE-Recuper"
mkdir -p "$OUT" 2>/dev/null || { echo "ERREUR: autorise AndroidIDE à accéder aux fichiers."; exit 1; }
TMPBASE="$OUT/.recuper-tmp-$$"
mkdir -p "$TMPBASE"
COUNT=0
SEEN="$TMPBASE/seen.txt"
: > "$SEEN"
is_project() {
  d="$1"; [ -d "$d" ] || return 1
  for f in settings.gradle settings.gradle.kts build.gradle build.gradle.kts gradlew package.json pubspec.yaml Cargo.toml pom.xml index.html main.py; do [ -f "$d/$f" ] && return 0; done
  find "$d" -maxdepth 1 -type f -name "*.mdc" -print -quit 2>/dev/null | grep -q .
}
copy_project() {
  src="$1"; [ -d "$src" ] || return 0
  grep -F -x -q "$src" "$SEEN" 2>/dev/null && return 0
  printf "%s\n" "$src" >> "$SEEN"
  name="$(basename "$src")"; [ -n "$name" ] || name="project"
  suffix="$(printf "%s" "$src" | cksum | awk '{print $1}')"
  dest="$OUT/$name-$suffix"
  tmp="$TMPBASE/copy-$COUNT"; mkdir -p "$tmp"
  echo "Copie: $name"
  cp -R "$src"/. "$tmp"/
  rm -rf "$dest"
  mv "$tmp" "$dest"
  COUNT=$((COUNT + 1))
}
if is_project "$PWD"; then copy_project "$PWD"; fi
for root in "${ANDROIDIDE_PROJECTS_DIR:-}" "$HOME/AndroidIDEProjects" "$HOME/projects" "$HOME/project" "$HOME/../project" "/storage/emulated/0/AndroidIDEProjects"; do
  [ -n "$root" ] && [ -d "$root" ] || continue
  if is_project "$root"; then copy_project "$root"; continue; fi
  find "$root" -maxdepth 5 \
    \( -name .git -o -name .gradle -o -name build -o -name node_modules -o -name .idea -o -name .cxx -o -name Android -o -name .kotlin \) -prune -o \
    -type f \( -name settings.gradle -o -name settings.gradle.kts -o -name package.json -o -name pubspec.yaml -o -name Cargo.toml -o -name pom.xml -o -name index.html -o -name main.py -o -name "*.mdc" \) -print 2>/dev/null > "$TMPBASE/list.txt"
  while IFS= read -r file; do
    project="${file%/*}"
    [ -d "$project" ] && copy_project "$project"
  done < "$TMPBASE/list.txt"
done
rm -rf "$TMPBASE"
echo ""
if [ "$COUNT" -gt 0 ]; then
  echo "Terminé: $COUNT projet(s) copié(s) dans $OUT"
  echo "Ouvre Recuper puis appuie sur DÉTECTER ET SAUVEGARDER."
else
  echo "Aucun projet détecté. Dans AndroidIDE, ouvre un projet, puis exécute pwd dans son Terminal."
  echo "Vérifie aussi que le Terminal peut lire le dossier du projet."
fi

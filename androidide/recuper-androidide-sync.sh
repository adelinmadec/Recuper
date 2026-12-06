#!/usr/bin/env bash
# Recuper bridge for AndroidIDE. Run with: bash recuper-androidide-sync.sh
# Copies project files to shared storage; never edits or deletes originals.
set -u
OUT="/storage/emulated/0/AndroidIDE-Recuper"
mkdir -p "$OUT" 2>/dev/null || { echo "Accès au stockage partagé refusé."; exit 1; }
if ! touch "$OUT/.recuper-write-test" 2>/dev/null; then
  echo "Autorise AndroidIDE à accéder aux fichiers et médias, puis relance."
  exit 1
fi
rm -f "$OUT/.recuper-write-test"
CANDIDATES=("/data/user/0/com.itsaky.androidide/files/project" "/data/data/com.itsaky.androidide/files/project" "$HOME/project" "$HOME/../project" "/storage/emulated/0/AndroidIDEProjects")
SRC=""
for p in "${CANDIDATES[@]}"; do
  if [ -d "$p" ] && [ -r "$p" ]; then SRC="$p"; break; fi
done
if [ -z "$SRC" ]; then
  echo "Dossier de projets introuvable. HOME=$HOME"
  echo "Vérifie avec : ls -la \"$HOME\" et ls -la /storage/emulated/0/"
  exit 2
fi
echo "Source : $SRC"
echo "Destination : $OUT"
echo "Synchronisation toutes les 20 secondes. Garde le terminal ouvert; Ctrl+C pour arrêter."
while true; do
  for dir in "$SRC"/*; do
    [ -d "$dir" ] || continue
    name="${dir##*/}"
    case "$name" in .|..|.gradle|build|.git|node_modules|.idea|.cxx) continue ;; esac
    if [ -f "$dir/build.gradle" ] || [ -f "$dir/build.gradle.kts" ] || [ -f "$dir/settings.gradle" ] || [ -f "$dir/settings.gradle.kts" ] || [ -f "$dir/AndroidManifest.xml" ] || [ -f "$dir/project.properties" ] || [ -f "$dir/package.json" ] || [ -f "$dir/index.html" ] || [ -f "$dir/main.py" ] || [ -f "$dir/Cargo.toml" ] || [ -n "$(find "$dir" -maxdepth 1 -type f -name "*.mdc" -print -quit 2>/dev/null)" ]; then
      mkdir -p "$OUT/$name"
      cp -Ru "$dir/." "$OUT/$name/" 2>/dev/null
    fi
  done
  echo "Synchronisation terminée : $(date '+%H:%M:%S')"
  sleep 20
done

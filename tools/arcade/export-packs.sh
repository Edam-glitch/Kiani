#!/usr/bin/env bash
set -euo pipefail
engine="${1:?Godot editor required}"
workspace="${2:?assembled workspace required}"
dest="${3:?generated assets directory required}"
mkdir -p "$dest"
dest="$(cd "$dest" && pwd)"
shift 3
if [ "$#" -eq 0 ]; then set -- platformer:obby city-builder:city farm:farm tycoon:tycoon; fi
for pair in "$@"; do
  game="${pair%:*}"
  name="${pair#*:}"
  project="$workspace/$game"
  cat > "$project/export_presets.cfg" <<'EOF'
[preset.0]
name="Kiani Android Pack"
platform="Android"
runnable=false
dedicated_server=false
custom_features=""
export_filter="all_resources"
include_filter="kiani-notices/*"
exclude_filter="scripts/kiani_*_test.gd,screenshots/*,sample map/*"
export_path=""
encryption_include_filters=""
encryption_exclude_filters=""
encrypt_pck=false
encrypt_directory=false
script_export_mode=2

[preset.0.options]
gradle_build/use_gradle_build=false
EOF
  timeout 240 "$engine" --headless --path "$project" --export-pack "Kiani Android Pack" "$dest/$name.pck"
  test -s "$dest/$name.pck"
done
du -h "$dest"/*.pck

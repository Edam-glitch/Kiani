#!/usr/bin/env bash
set -euo pipefail
engine="${1:?Godot editor required}"
workspace="${2:?assembled workspace required}"
dest="${3:?generated assets directory required}"
mkdir -p "$dest"
dest="$(cd "$dest" && pwd)"
for pair in platformer:obby city-builder:city farm:farm tycoon:tycoon; do
  game="${pair%:*}"
  name="${pair#*:}"
  project="$workspace/$game"
  # A desktop import can leave a texture with only a BPTC remap, which the Android
  # pack drops. Use the portable lossless format for those VRAM-compressed textures.
  needs_reimport=false
  while IFS= read -r -d '' importer; do
    if grep -qx 'importer="texture"' "$importer" && grep -qx 'compress/mode=2' "$importer"; then
      sed -i 's/^compress\/mode=2$/compress\/mode=0/' "$importer"
      needs_reimport=true
    fi
  done < <(find "$project" -type f -name '*.import' -print0)
  if "$needs_reimport"; then
    timeout 240 "$engine" --headless --editor --path "$project" --import
  fi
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

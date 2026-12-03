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
  python3 - "$project/project.godot" <<'PY'
import pathlib, re, sys
p = pathlib.Path(sys.argv[1])
s = p.read_text()
for key in ("textures/vram_compression/import_s3tc_bptc", "textures/vram_compression/import_etc2_astc"):
    pattern = r"(?m)^" + re.escape(key) + r"=.*$"
    if re.search(pattern, s):
        s = re.sub(pattern, key + "=true", s)
    elif "[rendering]" in s:
        s = s.replace("[rendering]", "[rendering]\n" + key + "=true", 1)
    else:
        s += "\n[rendering]\n" + key + "=true\n"
p.write_text(s)
PY
  timeout 240 "$engine" --headless --path "$project" --editor --import
  cat > "$project/export_presets.cfg" <<'EOF'
[preset.0]
name="Kiani Android Pack"
platform="Android"
runnable=false
dedicated_server=false
custom_features=""
export_filter="all_resources"
include_filter="kiani-notices/*"
exclude_filter="scripts/kiani_*_test.gd,screenshots/*"
export_path=""
encryption_include_filters=""
encryption_exclude_filters=""
encrypt_pck=false
encrypt_directory=false
script_export_mode=2

[preset.0.options]
gradle_build/use_gradle_build=false
texture_format/s3tc_bptc=true
texture_format/etc2_astc=true
EOF
  timeout 240 "$engine" --headless --path "$project" --export-pack "Kiani Android Pack" "$dest/$name.pck"
  test -s "$dest/$name.pck"
done
du -h "$dest"/*.pck

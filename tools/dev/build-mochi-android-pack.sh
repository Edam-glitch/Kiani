#!/usr/bin/env bash
set -euo pipefail

repo="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
toolchain="${KIANI_DEV_ROOT:-/workspace/kiani-toolchain}"
source "$toolchain/env.sh"
out="$(realpath -m "${1:?Usage: build-mochi-android-pack.sh OUTPUT_DIRECTORY}")"
version=$("$KIANI_GODOT" --version)
template="${XDG_DATA_HOME:?}/godot/export_templates/${version%.official.*}/android_source.zip"
test -f "$template"
mkdir -p "$out/assets/mochi"
project="$(mktemp -d "$out/project.XXXXXX")"
trap 'rm -rf -- "$project"' EXIT
cp "$repo"/games/mochi3d/android/{export_presets.cfg,project.godot,room.gd,room.tscn} "$project/"
cp "$repo"/games/mochi3d/mochi_lab/{catalog_renderer.gd,mochi-wardrobe.glb} "$project/"
"$KIANI_GODOT" --headless --path "$project" --editor --import
"$KIANI_GODOT" --headless --path "$project" --quit-after 240 -- --verify-catalog
"$KIANI_GODOT" --headless --path "$project" --export-pack "Kiani Mochi Android Pack" "$out/assets/mochi/mochi.pck"
test -s "$out/assets/mochi/mochi.pck"
if [ ! -s "$out/godot.aar" ]; then
    unzip -p "$template" libs/debug/godot-lib.template_debug.aar > "$out/godot.aar"
fi
test -s "$out/godot.aar"

#!/usr/bin/env bash
set -euo pipefail

project="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
engine="${1:-godot}"
dest="${2:-"$project/../../app/build/generated/arcade3d/assets/arcade/heist.pck"}"
version="$("$engine" --version)"
case "$version" in
  4.7.2.stable.official.*) ;;
  *) printf 'Se requiere Godot 4.7.2 estable, como el host Android. Se encontró %s\n' "$version" >&2; exit 2 ;;
esac

mkdir -p "$(dirname "$dest")"
dest="$(cd "$(dirname "$dest")" && pwd)/$(basename "$dest")"
"$engine" --headless --path "$project" --editor --import
"$engine" --headless --path "$project" --export-pack 'Kiani Debug Pack' "$dest"
test -s "$dest"
printf 'Paquete exportado: %s\n' "$dest"

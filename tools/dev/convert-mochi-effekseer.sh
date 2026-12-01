#!/usr/bin/env bash
set -euo pipefail

if [ "$#" -ne 3 ]; then
    printf '%s\n' 'Usage: convert-mochi-effekseer.sh ZIP_DIRECTORY EFFEKSEER_EDITOR OUTPUT_DIR' >&2
    exit 2
fi
archives=$(realpath "$1")
editor=$(realpath "$2")
output=$(realpath -m "$3")
samples=$(dirname "$(dirname "$editor")")/Sample
test -x "$editor"
test ! -e "$output"
stage=$(mktemp -d "$(dirname "$output")/.effekseer.XXXXXX")
trap 'rm -rf -- "$stage"' EXIT
python3 "$(dirname "$0")/prepare-mochi-effekseer.py" "$archives" "$samples" "$stage/effects"

export EFFEKSEER_TOOL="$editor" EFFEKSEER_EFFECTS="$stage/effects"
tr '\n' '\0' < "$EFFEKSEER_EFFECTS/projects-to-convert.txt" |
    xargs -0 -r -P "${KIANI_EFFEKSEER_JOBS:-2}" -n 1 bash -eu -c '
        source="$EFFEKSEER_EFFECTS/$1"
        timeout 60 "$EFFEKSEER_TOOL" -cui -in "$source" -o "${source%.efkproj}.efkefc"
        test -s "${source%.efkproj}.efkefc"
    ' bash
count=$(find "$EFFEKSEER_EFFECTS" -name '*.efkefc' | wc -l)
expected=$(wc -l < "$EFFEKSEER_EFFECTS/projects-to-convert.txt")
test "$count" -eq "$((expected + 4))"
mv "$EFFEKSEER_EFFECTS" "$output"
printf 'EFFEKSEER_CONVERTED %s (%s converted plus 4 native)\n' "$count" "$expected"

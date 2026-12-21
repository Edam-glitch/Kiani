#!/usr/bin/env bash
# Assemble the five recovered game projects and export with the SAME Godot as Mochi.
# WORKSPACE must contain untouched pinned upstream trees and PROVENANCE.txt.
set -euo pipefail
repo="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
source "${KIANI_DEV_ROOT:-/workspace/kiani-toolchain}/env.sh"
workspace="$(realpath "${1:?Usage: build-arcade-android-packs.sh FRESH_WORKSPACE SHARED_HOST_OUTPUT}")"
out="$(realpath -m "${2:?Shared host output directory required}")"
version="$("$KIANI_GODOT" --version)"
[[ "$version" == 4.7.2.stable.official.* ]] || { echo "Godot 4.7.2 required" >&2; exit 2; }
test "$(git -C "$workspace/platformer" rev-parse HEAD)" = 3fa8a04b1c01ab23db43123d4ce814a34c3fc7f0
test "$(git -C "$workspace/city-builder" rev-parse HEAD)" = 4535092b740b378b700efd9df9e27a631815b84a
test "$(git -C "$workspace/virtual-joystick" rev-parse HEAD)" = f573d464f89d8f48eb4569386708464d625791c2
test -s "$workspace/PROVENANCE.txt"
for game in platformer city-builder virtual-joystick; do
    test -z "$(git -C "$workspace/$game" status --porcelain --untracked-files=normal)"
done
mkdir -p "$out/assets/arcade" "$out/arcade-logs"
for kind in obby city farm tycoon; do
    python3 "$repo/tools/arcade/assemble-$kind.py" "$workspace"
done
python3 "$repo/tools/arcade/prepare-audio.py" "$workspace"
# Fail the build for engine errors and resource leaks, even if Godot returns zero.
run_checked() {
    local label="$1"; shift
    local log="$out/arcade-logs/$label.log"
    timeout 240 "$@" 2>&1 | tee "$log" || {
        local status=$?
        echo "::error::Godot validation failed in $label (exit $status)"
        return "$status"
    }
    if grep -Eiq 'SCRIPT ERROR|(^|[[:space:]])ERROR:|ObjectDB instances leaked|resources? still in use|resources? retained' "$log"; then
        echo "Validation failed: $label" >&2; return 1
    fi
}
for game in platformer city-builder farm tycoon; do
    project="$workspace/$game"
    cp "$repo/tools/arcade/overlays/smoke_lifecycle.gd" "$project/scripts/kiani_smoke_lifecycle.gd"
    run_checked "$game-import" "$KIANI_GODOT" --headless --path "$project" --editor --import
    case "$game" in
      city-builder) test_script=city_economy ;;
      farm) test_script=farm_rules ;;
      tycoon) test_script=tycoon_rules ;;
      platformer) test_script= ;;
    esac
    if [[ -n "$test_script" ]]; then
        run_checked "$game-rules" "$KIANI_GODOT" --headless --path "$project" --script "res://scripts/kiani_${test_script}_test.gd"
    fi
    if [[ "$game" == city-builder ]]; then
        run_checked "save-scope" "$KIANI_GODOT" --headless --path "$project" --script res://scripts/kiani_save_scope_test.gd
    fi
    run_checked "$game-lifecycle" "$KIANI_GODOT" --headless --path "$project" --script res://scripts/kiani_smoke_lifecycle.gd -- --kiani-save-scope="$(printf 'a%.0s' {1..64})"
done
bash "$repo/tools/arcade/export-packs.sh" "$KIANI_GODOT" "$workspace" "$out/assets/arcade"
# Test Heist on a disposable copy; don't modify its tracked imported assets.
heist="$(mktemp -d "${TMPDIR:-/tmp}/kiani-heist.XXXXXX")"
trap 'rm -rf -- "$heist"' EXIT
cp -a "$repo/tools/mochi-heist/." "$heist/"
run_checked heist-import "$KIANI_GODOT" --headless --path "$heist" --editor --import
run_checked heist-suite "$KIANI_GODOT" --headless --path "$heist" --script res://tests/run.gd
run_checked heist-export "$KIANI_GODOT" --headless --path "$heist" --export-pack 'Kiani Debug Pack' "$out/assets/arcade/heist.pck"
for game in obby city farm tycoon heist; do
    pack="$out/assets/arcade/$game.pck"
    test -s "$pack"
    run_checked "$game-packed" "$KIANI_GODOT" --headless --main-pack "$pack" \
        --script "$repo/tools/arcade/overlays/smoke_lifecycle.gd" -- --kiani-save-scope="$(printf 'b%.0s' {1..64})"
done
(cd "$out/assets/arcade" && sha256sum obby.pck city.pck farm.pck tycoon.pck heist.pck) > "$out/arcade-packs.sha256"
echo "All five pack checks passed. Device QA remains required."

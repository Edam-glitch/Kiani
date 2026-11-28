#!/usr/bin/env bash
set -euo pipefail
root="$(cd "$(dirname "$0")/../.." && pwd)"
cd "$root"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
python3 tools/v2/import_upstreams.py obby racing zombie
cp -a build/v2-upstreams/obby "$work/platformer"
cp -a build/v2-upstreams/racing "$work/racing"
cp -a build/v2-upstreams/zombie "$work/zombie"
git init -q "$work/virtual-joystick"
git -C "$work/virtual-joystick" fetch --depth 1 https://github.com/Saulo-de-Souza/VirtualJoystick.git f573d464f89d8f48eb4569386708464d625791c2
git -C "$work/virtual-joystick" checkout --detach FETCH_HEAD
test "$(git -C "$work/virtual-joystick" rev-parse HEAD)" = f573d464f89d8f48eb4569386708464d625791c2
printf '%s\n' 'Kenney platformer 3fa8a04b1c01ab23db43123d4ce814a34c3fc7f0' 'VirtualJoystick f573d464f89d8f48eb4569386708464d625791c2' > "$work/PROVENANCE.txt"
python3 tools/arcade/assemble-obby.py "$work"
cp tools/arcade/overlays/save_scope.gd "$work/platformer/scripts/kiani_save_scope.gd"
mkdir -p "$work/racing/kiani-notices"
grep -Fq 'MIT License' "$work/racing/README.md"
grep -Fq 'CC0 licensed' "$work/racing/README.md"
cp "$work/racing/README.md" "$work/racing/kiani-notices/kenney-readme.md"
printf '%s\n' 'Kenney racing 2f2e5f2646dda89cb21d4e8539bab60c6e955dc8' > "$work/racing/kiani-notices/PROVENANCE.txt"
cp tools/v2/racing_controls.gd "$work/racing/kiani_racing_controls.gd"
python3 - "$work/racing/project.godot" <<'PY'
import pathlib,sys
p=pathlib.Path(sys.argv[1])
s=p.read_text()
for old,new in [
('config/name="Starter Kit Racing"','config/name="Mochi Racing"'),
('"4.6", "Forward Plus"','"4.6", "GL Compatibility"'),
('[display]','[autoload]\n\nKianiRacingControls="*res://kiani_racing_controls.gd"\n\n[display]'),
('[rendering]','[rendering]\n\nrenderer/rendering_method="gl_compatibility"\nrenderer/rendering_method.mobile="gl_compatibility"'),
('anti_aliasing/quality/msaa_3d=2','anti_aliasing/quality/msaa_3d=0'),
]:
    assert s.count(old)==1,old
    s=s.replace(old,new)
p.write_text(s)
PY
python3 tools/v2/prepare_fps.py "$work"
asset="Godot_v4.6-stable_linux.x86_64.zip"
curl --fail --silent --show-error --location --retry 2 https://api.github.com/repos/godotengine/godot-builds/releases/tags/4.6-stable > "$work/release.json"
digest="$(jq -er --arg name "$asset" '.assets[] | select(.name == $name) | .digest | select(test("^sha256:[0-9a-f]{64}$"))' "$work/release.json")"
curl --fail --silent --show-error --location --retry 2 "https://github.com/godotengine/godot-builds/releases/download/4.6-stable/$asset" -o "$work/$asset"
printf '%s  %s\n' "${digest#sha256:}" "$work/$asset" | sha256sum -c -
unzip -q "$work/$asset" -d "$work"
engine="$work/Godot_v4.6-stable_linux.x86_64"
chmod +x "$engine"
mkdir -p build/v2-review/arcade
for game in platformer racing zombie; do
  project="$work/$game"
  timeout 180 "$engine" --headless --path "$project" --import 2>&1 | tee "build/v2-review/arcade/$game-import.log"
  cp tools/arcade/overlays/smoke_lifecycle.gd "$project/kiani_smoke.gd"
  timeout 60 "$engine" --headless --path "$project" --script res://kiani_smoke.gd 2>&1 | tee "build/v2-review/arcade/$game-run.log"
  grep -Fq 'Kiani main scene lifecycle completed' "build/v2-review/arcade/$game-run.log"
  if grep -Ei 'SCRIPT ERROR|Parse Error|^ERROR:' "build/v2-review/arcade/$game-import.log" "build/v2-review/arcade/$game-run.log"; then exit 1; fi
  rm "$project/kiani_smoke.gd"
done
bash tools/arcade/export-packs.sh "$engine" "$work" "$root/app/build/generated/arcade3d/assets/arcade" platformer:obby racing:racing zombie:robot-arena

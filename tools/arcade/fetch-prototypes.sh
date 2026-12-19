#!/usr/bin/env bash
# Fetch audited candidate templates to a disposable workspace, never into app/src.
set -euo pipefail
destination="${1:-}"
if [[ -z "$destination" || "$destination" == "/" || -e "$destination" ]]; then
  echo "Usage: bash tools/arcade/fetch-prototypes.sh NEW_WORKSPACE_PATH" >&2
  exit 2
fi
mkdir -p "$destination"
destination="$(cd "$destination" && pwd)"
fetch() {
  local name="$1" url="$2" revision="$3"
  git init -q "$destination/$name"
  git -C "$destination/$name" remote add origin "$url"
  git -C "$destination/$name" fetch --depth 1 origin "$revision"
  git -C "$destination/$name" checkout --detach FETCH_HEAD
  test "$(git -C "$destination/$name" rev-parse HEAD)" = "$revision"
  if [[ "$name" != "virtual-joystick" ]]; then test -f "$destination/$name/project.godot"; fi
  test -f "$destination/$name/LICENSE.md"
  printf '%s %s %s\n' "$name" "$url" "$revision" >> "$destination/PROVENANCE.txt"
}
fetch platformer https://github.com/KenneyNL/Starter-Kit-3D-Platformer.git 3fa8a04b1c01ab23db43123d4ce814a34c3fc7f0
fetch city-builder https://github.com/KenneyNL/Starter-Kit-City-Builder.git 4535092b740b378b700efd9df9e27a631815b84a
fetch virtual-joystick https://github.com/Saulo-de-Souza/VirtualJoystick.git f573d464f89d8f48eb4569386708464d625791c2
test -f "$destination/virtual-joystick/addons/virtual_joystick_plus/virtual_joystick_plus.gd"
printf 'Sources downloaded; audit assets and adapt renderer/touch controls before exporting.\n'

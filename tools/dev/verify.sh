#!/usr/bin/env bash
set -euo pipefail

repo="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd -P)"
root=${KIANI_DEV_ROOT:-"$HOME/.local/share/kiani-dev"}
source "$root/env.sh"
work="$(mktemp -d "${KIANI_SMOKE_TMPDIR:-${TMPDIR:-/tmp}}/kiani-smoke.XXXXXX")"
trap 'rm -rf "$work"' EXIT
project="$work/godot"
mkdir -p "$project/addons"

cat > "$work/Smoke.java" <<'JAVA'
class Smoke {
    public static void main(String[] args) {
        System.out.println("KIANI_JAVA_OK");
    }
}
JAVA
javac -d "$work" "$work/Smoke.java"
java -cp "$work" Smoke

cat > "$work/CMakeLists.txt" <<'CMAKE'
cmake_minimum_required(VERSION 3.22)
project(KianiNativeSmoke CXX)
add_executable(kiani_native smoke.cpp)
CMAKE
printf '%s\n' 'int main() { return 0; }' > "$work/smoke.cpp"
cmake -S "$work" -B "$work/host"
cmake --build "$work/host"
"$work/host/kiani_native"
cmake -S "$work" -B "$work/android" \
    -DCMAKE_TOOLCHAIN_FILE="$ANDROID_NDK_HOME/build/cmake/android.toolchain.cmake" \
    -DANDROID_ABI=arm64-v8a -DANDROID_PLATFORM=android-24
cmake --build "$work/android"
"$ANDROID_NDK_HOME/toolchains/llvm/prebuilt/linux-x86_64/bin/llvm-readelf" -h "$work/android/kiani_native" |
    grep -E 'Machine:.*AArch64'

git init -q "$work/lfs"
(
    cd "$work/lfs"
    git lfs install --local
    git lfs track '*.glb'
    cp "$repo/games/mochi3d/assets/food/apple.glb" apple.glb
    git add .gitattributes apple.glb
    git show :apple.glb > "$work/apple.pointer"
    git lfs pointer --check --file="$work/apple.pointer"
    git lfs smudge < "$work/apple.pointer" > "$work/lfs-roundtrip.glb"
    cmp apple.glb "$work/lfs-roundtrip.glb"
)
printf '%s\n' KIANI_LFS_OK

if [[ "${KIANI_WITH_BLENDER:-1}" == 0 ]]; then
    cp "$repo/games/mochi3d/assets/food/apple.glb" "$project/apple.glb"
    printf "%s\n" "KIANI_BLENDER_AUTHORING_SKIPPED"
else
"$KIANI_BLENDER" --background --factory-startup --python-exit-code 1 --python-expr '
import bpy
import sys

source, output = sys.argv[-2:]
bpy.ops.wm.read_factory_settings(use_empty=True)
assert "FINISHED" in bpy.ops.import_scene.gltf(filepath=source)
assert any(obj.type == "MESH" for obj in bpy.context.scene.objects)
assert "FINISHED" in bpy.ops.export_scene.gltf(
    filepath=output, export_format="GLB", export_draco_mesh_compression_enable=False)
bpy.ops.wm.read_factory_settings(use_empty=True)
assert "FINISHED" in bpy.ops.import_scene.gltf(filepath=output)
assert any(obj.type == "MESH" for obj in bpy.context.scene.objects)
print("KIANI_BLENDER_GLB_OK")
' -- "$repo/games/mochi3d/assets/food/apple.glb" "$project/apple.glb"
fi

cat > "$project/project.godot" <<'GODOT'
config_version=5

[application]
config/name="Kiani toolchain smoke"
config/icon="res://icon.svg"
run/main_scene="res://smoke.tscn"

[rendering]
renderer/rendering_method="gl_compatibility"
textures/vram_compression/import_etc2_astc=true
GODOT
printf '%s\n' '<svg xmlns="http://www.w3.org/2000/svg" width="64" height="64"><rect width="64" height="64" fill="#5569a8"/></svg>' > "$project/icon.svg"
cat > "$project/smoke.tscn" <<'SCENE'
[gd_scene format=3]

[node name="ToolchainSmoke" type="Node3D"]
SCENE
cat > "$project/smoke.gd" <<'GDSCRIPT'
extends SceneTree

func _initialize() -> void:
    var extension := "res://addons/effekseer/effekseer.gdextension"
    if not GDExtensionManager.is_extension_loaded(extension):
        if GDExtensionManager.load_extension(extension) != GDExtensionManager.LOAD_STATUS_OK:
            quit(1)
            return
    var packed := load("res://apple.glb") as PackedScene
    if packed == null or not ClassDB.can_instantiate("EffekseerEmitter3D"):
        quit(1)
        return
    packed.instantiate().free()
    ClassDB.instantiate("EffekseerEmitter3D").free()
    print("KIANI_GODOT_GLB_AND_EFFEKSEER_OK")
    quit()
GDSCRIPT

"$KIANI_GODOT" --headless --path "$project" --editor --import
cp -a "$KIANI_EFFEKSEER" "$project/addons/"
"$KIANI_GODOT" --headless --path "$project" --script res://smoke.gd
cat > "$project/export_presets.cfg" <<'PRESET'
[preset.0]
name="Android smoke"
platform="Android"
runnable=true
dedicated_server=false
advanced_options=false
export_filter="all_resources"
include_filter=""
exclude_filter=""
export_path=""

[preset.0.options]
gradle_build/use_gradle_build=false
architectures/armeabi-v7a=false
architectures/arm64-v8a=true
package/unique_name="org.kiani.toolchain.smoke"
package/signed=false
PRESET
"$KIANI_GODOT" --headless --path "$project" --export-debug 'Android smoke' "$work/smoke.apk"
unzip -tq "$work/smoke.apk"
unzip -Z1 "$work/smoke.apk" > "$work/apk-entries"
grep -q '^lib/arm64-v8a/libgodot_android.so$' "$work/apk-entries"
grep '^lib/arm64-v8a/.*effekseer.*\.so$' "$work/apk-entries"
build_tools="$ANDROID_HOME/build-tools/36.0.0"
"$build_tools/aapt2" dump packagename "$work/smoke.apk" > "$work/package"
grep -Fx 'org.kiani.toolchain.smoke' "$work/package"
"$build_tools/zipalign" -c 4 "$work/smoke.apk"
adb version
gradle --version

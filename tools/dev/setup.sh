#!/usr/bin/env bash
set -euo pipefail

case "${1:-}" in
    '') check=false ;;
    --check) check=true ;;
    -h|--help)
        printf '%s\n' 'Usage: tools/dev/setup.sh [--check]' \
            'KIANI_DEV_ROOT defaults to ~/.local/share/kiani-dev.' \
            'KIANI_DOWNLOAD_TMPDIR sets the temporary archive location.' \
            'KIANI_WITH_BLENDER=0 skips authoring-only Blender; default is 1.'
        exit ;;
    *) exit 2 ;;
esac

with_blender=${KIANI_WITH_BLENDER:-1}
[[ "$with_blender" == 0 || "$with_blender" == 1 ]] || { echo "KIANI_WITH_BLENDER must be 0 or 1" >&2; exit 2; }

die() { printf '%s\n' "$*" >&2; exit 1; }
[[ "$(uname -sm)" == 'Linux x86_64' ]] || die "Linux x86_64 required."
for tool in curl git tar unzip sha1sum sha256sum g++ ldd python3; do
    command -v "$tool" >/dev/null || die "Missing host tool: $tool"
done

root=${KIANI_DEV_ROOT:-"$HOME/.local/share/kiani-dev"}
if ! $check; then mkdir -p "$root"; fi
root="$(cd "$root" && pwd -P)"
mkdir -p "$root/xdg-cache"
sdk="$root/android"
ndk="$sdk/ndk/27.1.12297006"
templates="$root/xdg-data/godot/export_templates/4.7.2.stable"
effects="$root/addons/effekseer-1.80.5.1"
addon="$effects/EffekseerForGodot4-180_5_1/addons/effekseer"
godot="$root/godot-4.7.2/Godot_v4.7.2-stable_linux.x86_64"
lfs="$root/git-lfs-3.6.1/git-lfs"
blender="$root/blender-4.3.2/blender"
manager="$sdk/cmdline-tools/latest/bin/sdkmanager"

# Download into a temporary file, verify the full archive, then move the installation into place.
install_archive() (
    target=$1 kind=$2 url=$3 digest=$4
    shift 4
    [[ ! -e "$target" ]] || die "Incomplete or incompatible installation: $target"
    mkdir -p "$(dirname "$target")"
    archive="$(mktemp "${KIANI_DOWNLOAD_TMPDIR:-${TMPDIR:-/tmp}}/kiani-download.XXXXXX")"
    stage="$(mktemp -d "$root/.install.XXXXXX")"
    trap 'rm -f "$archive"; rm -rf "$stage"' EXIT
    curl -fLsS --retry 2 -C - --max-time 900 -o "$archive" "$url"
    if [[ ${#digest} == 40 ]]; then
        printf '%s  %s\n' "$digest" "$archive" | sha1sum -c -
    else
        printf '%s  %s\n' "$digest" "$archive" | sha256sum -c -
    fi
    mkdir "$stage/payload"
    case "$kind" in
        tar) tar -xzf "$archive" -C "$stage/payload" --strip-components=1 ;;
        tar-xz) tar -xJf "$archive" -C "$stage/payload" --strip-components=1 ;;
        zip) unzip -q "$archive" -d "$stage/payload" ;;
        zip-root) unzip -q "$archive" -d "$stage"; rmdir "$stage/payload"; mv "$stage/$1" "$stage/payload" ;;
        templates) unzip -qj "$archive" 'templates/android_*' templates/version.txt -d "$stage/payload" ;;
    esac
    mv "$stage/payload" "$target"
)

export XDG_CACHE_HOME="$root/xdg-cache"
if [[ ! -x "$godot" ]] && command -v godot >/dev/null &&
    [[ "$(godot --version)" == 4.7.2.stable.official.* ]]; then
    godot="$(command -v godot)"
fi
if [[ ! -x "$lfs" ]] && command -v git-lfs >/dev/null; then lfs="$(command -v git-lfs)"; fi
if [[ "$with_blender" == 0 ]]; then
    blender=""
elif [[ ! -x "$blender" ]] && command -v blender >/dev/null &&
    [[ "$(blender --version | sed -n '1p')" == 'Blender 4.3.2' ]]; then
    blender="$(command -v blender)"
fi

if ! $check; then
    [[ -x "$root/jdk/bin/javac" ]] || install_archive "$root/jdk" tar \
        'https://github.com/adoptium/temurin21-binaries/releases/download/jdk-21.0.13.1%2B2/OpenJDK21U-jdk_x64_linux_hotspot_21.0.13.1_2.tar.gz' \
        bb8a93f9ae6e7a693b2b721e85dbeff26ae1a77447985a8d7afcdd9c7cf6222e
    [[ -x "$root/gradle-9.3.1/bin/gradle" ]] || install_archive "$root/gradle-9.3.1" zip-root \
        https://downloads.gradle.org/distributions/gradle-9.3.1-bin.zip \
        b266d5ff6b90eada6dc3b20cb090e3731302e553a27c5d3e4df1f0d76beaff06 gradle-9.3.1
    [[ -x "$manager" ]] || install_archive "$sdk/cmdline-tools/latest" zip-root \
        https://dl.google.com/android/repository/commandlinetools-linux-16111833_latest.zip \
        e025545c62a8e64c7559119566a569fb1dec5f60 cmdline-tools
    if [[ -L "$ndk" && ! -e "$ndk" ]]; then unlink "$ndk"; fi
    [[ -x "$ndk/toolchains/llvm/prebuilt/linux-x86_64/bin/clang++" ]] || install_archive "$ndk" zip-root \
        https://dl.google.com/android/repository/android-ndk-r27b-linux.zip \
        33e16af1a6bbabe12cad54b2117085c07eab7e4fa67cdd831805f0e94fd826c1 android-ndk-r27b
    export JAVA_HOME="$root/jdk" ANDROID_HOME="$sdk" ANDROID_SDK_ROOT="$sdk"
    packages=()
    for package in 'platform-tools' 'platforms;android-36.1' 'build-tools;36.0.0' 'cmake;3.22.1'; do
        directory="$sdk/${package//;/\/}"
        if [[ ! -f "$directory/source.properties" && ! -f "$directory/package.xml" ]]; then
            packages+=("$package")
        fi
    done
    if (( ${#packages[@]} )); then "$manager" --sdk_root="$sdk" "${packages[@]}"; fi
    [[ -x "$godot" ]] || install_archive "$root/godot-4.7.2" zip \
        https://github.com/godotengine/godot-builds/releases/download/4.7.2-stable/Godot_v4.7.2-stable_linux.x86_64.zip \
        cadd3204e728a35d3f13adb7fd0d7902636b79f6b95c40c265eb73b6c35329e4
    [[ -f "$templates/android_debug.apk" ]] || install_archive "$templates" templates \
        https://github.com/godotengine/godot-builds/releases/download/4.7.2-stable/Godot_v4.7.2-stable_export_templates.tpz \
        f298490b8d44d934be425a5a65a51bf15f422428b229a06a6e11d9ffea248011
    [[ -d "$effects" ]] || install_archive "$effects" zip \
        https://github.com/effekseer/EffekseerForGodot4/releases/download/1.80.5.1/EffekseerForGodot4-180_5_1.zip \
        1a4987f748156b4707659e9b96b9e28dad42614e2862dc63ec0da8408e089cb6
    [[ -x "$lfs" ]] || install_archive "$root/git-lfs-3.6.1" tar \
        https://github.com/git-lfs/git-lfs/releases/download/v3.6.1/git-lfs-linux-amd64-v3.6.1.tar.gz \
        2138d2e405a12f1a088272e06790b76699b79cb90d0317b77aafaf35de908d76
    [[ "$with_blender" == 0 || -x "$blender" ]] || install_archive "$root/blender-4.3.2" tar-xz \
        https://mirrors.dotsrc.org/blender/release/Blender4.3/blender-4.3.2-linux-x64.tar.xz \
        4da1c956673c0485e63054e563ee69198cc8f80d8157dd7592dffc8a6a5592e6
    cache="$root/gradle-cache"
    if [[ -d "$root/gradle-proxied" ]]; then cache="$root/gradle-proxied"; fi
    mkdir -p "$root"/{xdg-config/godot,xdg-data}
    {
        printf 'export %s=%q\n' JAVA_HOME "$root/jdk" ANDROID_HOME "$sdk" ANDROID_SDK_ROOT "$sdk" \
            ANDROID_NDK_HOME "$ndk" GRADLE_USER_HOME "$cache" KIANI_GODOT "$godot" KIANI_EFFEKSEER "$addon" KIANI_BLENDER "$blender" KIANI_WITH_BLENDER "$with_blender" \
            XDG_DATA_HOME "$root/xdg-data" XDG_CONFIG_HOME "$root/xdg-config" XDG_CACHE_HOME "$root/xdg-cache"
        printf 'export PATH=%q:"$PATH"\n' "$root/jdk/bin:$root/gradle-9.3.1/bin:$sdk/platform-tools:$sdk/cmake/3.22.1/bin:$(dirname "$lfs")"
    } > "$root/env.sh"
    python3 - "$root" <<'PY'
import json
import pathlib
import sys

root = pathlib.Path(sys.argv[1])
settings = root / "xdg-config/godot/editor_settings-4.7.tres"
if not settings.exists():
    settings.write_text('[gd_resource type="EditorSettings" format=3]\n\n[resource]\n'
                        f'export/android/android_sdk_path = {json.dumps(str(root / "android"))}\n'
                        f'export/android/java_sdk_path = {json.dumps(str(root / "jdk"))}\n')
PY
fi

for file in "$root/jdk/bin/javac" "$root/gradle-9.3.1/bin/gradle" "$godot" "$lfs" "$manager" \
    "$sdk/platform-tools/adb" "$sdk/cmake/3.22.1/bin/cmake" "$sdk/build-tools/36.0.0/aapt2" \
    "$ndk/toolchains/llvm/prebuilt/linux-x86_64/bin/clang++"; do
    [[ -x "$file" ]] || die "Missing executable: $file"
done
for file in "$templates"/{android_debug.apk,android_release.apk,android_source.zip,version.txt} \
    "$sdk/platforms/android-36.1/android.jar" "$addon/effekseer.gdextension"; do
    [[ -s "$file" ]] || die "Missing file: $file"
done
libraries="$(ldd "$addon/bin/linux/libeffekseer.x86_64.so")"
[[ "$libraries" != *'not found'* ]] || die "$libraries"
"$root/jdk/bin/javac" -version
"$sdk/platform-tools/adb" version
"$sdk/cmake/3.22.1/bin/cmake" --version
"$godot" --version
if [[ "$with_blender" == 1 ]]; then
    [[ -x "$blender" ]] || die "Missing Blender executable: $blender"
    "$blender" --version
else
    printf "%s\n" "Blender authoring checks intentionally disabled."
fi
"$lfs" version
printf 'Environment: %s/env.sh\n' "$root"

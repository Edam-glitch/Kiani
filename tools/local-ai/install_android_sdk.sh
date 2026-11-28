#!/usr/bin/env bash
# Locate command-line tools even if the CI image does not expose sdkmanager on PATH.
set -euo pipefail
sdk="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"
if [[ -z "$sdk" || ! -d "$sdk" ]]; then
  echo "::error::Android SDK directory is missing"
  exit 1
fi
manager="$(command -v sdkmanager || true)"
if [[ -z "$manager" && -d "$sdk/cmdline-tools" ]]; then
  manager="$(find "$sdk/cmdline-tools" -type f -path '*/bin/sdkmanager' | sort -V | tail -n 1)"
fi
packages=()
for package in "$@"; do
  directory="${package//;/\/}"
  if [[ ! -f "$sdk/$directory/package.xml" && ! -f "$sdk/$directory/source.properties" ]]; then
    packages+=("$package")
  fi
done
if (( ${#packages[@]} == 0 )); then
  echo "Requested Android SDK packages already present."
  exit 0
fi
if [[ -z "$manager" || ! -x "$manager" ]]; then
  echo "::error::sdkmanager not found; missing packages: ${packages[*]}"
  exit 1
fi
"$manager" --sdk_root="$sdk" "${packages[@]}"

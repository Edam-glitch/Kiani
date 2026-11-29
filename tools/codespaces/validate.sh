#!/usr/bin/env bash
# Private development validation only. No deployment, release signing, or GitHub Actions usage.
set -euo pipefail
mode="${1:-}"
if [[ $# -gt 1 || ( -n "$mode" && "$mode" != "--preview-apk" ) ]]; then
  echo "Uso: bash tools/codespaces/validate.sh [--preview-apk]"
  exit 2
fi
cd "$(git rev-parse --show-toplevel)"
if [[ "$(git branch --show-current)" != "integracion/kiani-invitado-paridad-v1" ]]; then
  echo "Abre la rama integracion/kiani-invitado-paridad-v1 antes de ejecutar esta prueba."
  exit 1
fi
if [[ -n "$(git status --porcelain --untracked-files=no)" ]]; then
  echo "Hay cambios locales. No se sobrescribirá tu trabajo."
  exit 1
fi
git fetch origin refs/heads/integracion/kiani-invitado-paridad-v1:refs/remotes/origin/integracion/kiani-invitado-paridad-v1
git merge --ff-only refs/remotes/origin/integracion/kiani-invitado-paridad-v1

# Keep downloaded tools outside the Git repository.
tools="$HOME/.kiani-codespaces"
mkdir -p "$tools"
export ANDROID_HOME="$tools/android-sdk"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
gradle_dir="$tools/gradle-9.3.1"
manager="$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager"
export PATH="$gradle_dir/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/cmdline-tools/latest/bin:$PATH"
log="$tools/validation.log"
stage="inicio"
trap 'echo "Falló la etapa: $stage. Registro local: $log" >&2' ERR
echo "Kiani: validación privada del código. No genera APK de producción."
echo "Commit: $(git rev-parse HEAD)"

stage="Java 21"
if ! java -version 2>&1 | grep -Eq 'version "21([.]|")'; then
  if [[ ! -x /usr/lib/jvm/java-21-openjdk-amd64/bin/java ]]; then
    sudo apt-get update
    sudo apt-get install -y openjdk-21-jdk-headless
  fi
  export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
  export PATH="$JAVA_HOME/bin:$PATH"
fi
java -version
stage="Gradle"
if [[ ! -x "$gradle_dir/bin/gradle" ]]; then
  curl -fL --retry 3 https://services.gradle.org/distributions/gradle-9.3.1-bin.zip -o "$tools/gradle.zip"
  printf '%s  %s\n' b266d5ff6b90eada6dc3b20cb090e3731302e553a27c5d3e4df1f0d76beaff06 "$tools/gradle.zip" | sha256sum -c -
  unzip -q -o "$tools/gradle.zip" -d "$tools"
  rm "$tools/gradle.zip"
fi
stage="Android SDK"
if [[ ! -x "$manager" ]]; then
  echo "Consulta la licencia oficial de Android SDK: https://developer.android.com/studio#terms-and-conditions"
  read -r -p "Si has leído y aceptas sus términos, escribe SI: " consent
  [[ "$consent" == "SI" ]] || { echo "Instalación cancelada; no se ha descargado el SDK."; exit 1; }
  mkdir -p "$ANDROID_HOME/cmdline-tools"
  curl -fL --retry 3 https://dl.google.com/android/repository/commandlinetools-linux-15859902_latest.zip -o "$tools/android-tools.zip"
  printf '%s  %s\n' 4e4c464f145a7512b57d088ac6c278c03c9eea610886b35a5e0804e74eedf583 "$tools/android-tools.zip" | sha256sum -c -
  tmp="$(mktemp -d "$tools/sdk.XXXXXX")"
  unzip -q "$tools/android-tools.zip" -d "$tmp"
  test ! -e "$ANDROID_HOME/cmdline-tools/latest"
  mv "$tmp/cmdline-tools" "$ANDROID_HOME/cmdline-tools/latest"
  rmdir "$tmp"
  rm "$tools/android-tools.zip"
fi
# Review any additional license prompts interactively. Do not silently accept on the owner's behalf.
if [[ ! -f "$ANDROID_HOME/platforms/android-36.1/package.xml" && ! -f "$ANDROID_HOME/platforms/android-36.1/source.properties" ]]; then
  "$manager" --sdk_root="$ANDROID_HOME" --licenses
fi
bash tools/local-ai/install_android_sdk.sh "platforms;android-36.1" "platform-tools" "build-tools;36.0.0"
if [[ "$mode" == "--preview-apk" ]]; then
  stage="APK privada de prueba"
  # Never enable remote generation, native experimental AI or the 3D/account pilots for this preview.
  unset KIANI_AI_GATEWAY_URL KIANI_PRIVATE_LEGACY_AI
  : > "$log"
  gradle --no-daemon --no-configuration-cache --max-workers=2 -PkianiLocalAi=false -PkianiArcade3d=false -PkianiLocalAccountPilot=false :app:assembleDebug --stacktrace --console=plain 2>&1 | tee -a "$log"
  apk="app/build/outputs/apk/debug/app-debug.apk"
  test -s "$apk"
  verifier="$ANDROID_HOME/build-tools/36.0.0/apksigner"
  "$verifier" verify "$apk"
  echo "APK PRIVADA GENERADA: $apk"
  sha256sum "$apk"
  echo "Descarga el archivo desde el explorador de Codespaces. No desinstales una versión anterior si tienes datos que quieras conservar."
  echo "Detén Codespaces después de descargar para ahorrar cuota."
  exit 0
fi
stage="Compilación Kotlin"
: > "$log"
# Ordinary host configuration, followed by the private local-account pilot.
gradle --no-daemon --no-configuration-cache --max-workers=2 :app:compileDebugKotlin --stacktrace --console=plain 2>&1 | tee -a "$log"
gradle --no-daemon --no-configuration-cache --max-workers=2 -PkianiLocalAccountPilot=true :app:compileDebugKotlin --stacktrace --console=plain 2>&1 | tee -a "$log"
echo "COMPILACIÓN KOTLIN CORRECTA. Aún no es un APK ni prueba de dispositivo."
echo "Registro local: $log"
echo "Detén Codespaces desde https://github.com/codespaces para ahorrar cuota."

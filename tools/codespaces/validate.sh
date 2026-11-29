#!/usr/bin/env bash
# Private development validation only. No deployment, release signing, or GitHub Actions usage.
set -euo pipefail
mode="${1:-}"
if [[ $# -gt 1 || ( -n "$mode" && "$mode" != "--preview-apk" ) ]]; then
  echo "Uso: bash tools/codespaces/validate.sh [--preview-apk]"
  exit 2
fi
cd "$(git rev-parse --show-toplevel)"
branch="$(git branch --show-current)"
if [[ "$branch" != "integracion/kiani-invitado-paridad-v1" && "$branch" != "chatgpt/material3-expressive" ]]; then
  echo "Abre una rama de validación autorizada antes de ejecutar esta prueba."
  exit 1
fi
if [[ -n "$(git status --porcelain --untracked-files=no)" ]]; then
  echo "Hay cambios locales. No se sobrescribirá tu trabajo."
  exit 1
fi
git fetch origin "refs/heads/$branch:refs/remotes/origin/$branch"
git merge --ff-only "refs/remotes/origin/$branch"

# Keep downloaded tools outside the Git repository.
tools="$HOME/.kiani-codespaces"
mkdir -p "$tools"
export ANDROID_HOME="$tools/android-sdk"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
gradle_dir="$tools/gradle-9.5.0"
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
stage="Firma debug privada"
# Preserve the configured signingConfigs and any existing debug key.
# GitHub Actions secrets are not automatically present in Codespaces.
if [[ ! -f debug.keystore ]]; then
  (
    umask 077
    tmp_key_dir="$(mktemp -d "$tools/debug-key.XXXXXX")"
    trap 'rm -rf -- "$tmp_key_dir"' EXIT
    tmp_key="$tmp_key_dir/debug.keystore"
    if [[ -n "${DEBUG_KEYSTORE_B64:-}" ]]; then
      printf '%s' "$DEBUG_KEYSTORE_B64" | base64 -d > "$tmp_key"
      echo "Restaurando la firma debug desde el secreto de Codespaces."
    else
      echo "No se encontró la firma debug original."
      echo "Una clave nueva puede impedir actualizar la APK anterior y usar Google Sign-In con el certificado previo."
      echo "No desinstales la APK anterior ni borres sus datos. La firma de producción no se modifica."
      read -r -p "¿Crear una firma NUEVA solo para la prueba privada? Escribe SI para aceptar: " debug_consent
      [[ "${debug_consent^^}" == "SI" ]] || { echo "Cancelado. Recupera la firma debug original para continuar."; exit 1; }
      keytool -genkeypair -keystore "$tmp_key" -storetype JKS -storepass android -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Kiani Private Test,C=CO"
    fi
    keytool -list -keystore "$tmp_key" -storepass android -alias androiddebugkey >/dev/null
    test ! -e debug.keystore
    mv "$tmp_key" debug.keystore
    chmod 600 debug.keystore
  )
fi
keytool -list -keystore debug.keystore -storepass android -alias androiddebugkey >/dev/null
echo "Firma debug disponible. No se han alterado los signingConfigs."

stage="Gradle"
if [[ ! -x "$gradle_dir/bin/gradle" ]]; then
  curl -fL --retry 3 https://services.gradle.org/distributions/gradle-9.5.0-bin.zip -o "$tools/gradle.zip"
  printf '%s  %s\n' 553c78f50dafcd54d65b9a444649057857469edf836431389695608536d6b746 "$tools/gradle.zip" | sha256sum -c -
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
if [[ ! -f "$ANDROID_HOME/platforms/android-37.1/package.xml" && ! -f "$ANDROID_HOME/platforms/android-37.1/source.properties" ]]; then
  "$manager" --sdk_root="$ANDROID_HOME" --licenses
fi
bash tools/local-ai/install_android_sdk.sh "platforms;android-37.1" "platform-tools" "build-tools;36.0.0"
stage="Auditoría UX Unslop"
: > "$log"
command -v node >/dev/null || { echo "Node 18+ es obligatorio para la auditoría UX"; exit 1; }
audit="$tools/ux-audit.json"
rc=0
node tools/ux/unslop-anything/scripts/detect.js app/src/main/java/com/example/ui app/src/main/java/com/example/MainActivity.kt app/src/main/res --platform mobile --json > "$audit" || rc=$?
[[ "$rc" == 0 || "$rc" == 2 ]] || { echo "Auditoría incompleta: $audit"; exit 1; }
echo "Auditoría estática: $audit (revisar hallazgos; no es certificación visual)"
if [[ "$mode" == "--preview-apk" ]]; then
  stage="APK privada de prueba"
  # Never enable remote generation, native experimental AI or the 3D/account pilots for this preview.
  unset KIANI_AI_GATEWAY_URL KIANI_PRIVATE_LEGACY_AI
  gradle --no-daemon --no-configuration-cache --max-workers=2 -PkianiLocalAi=false -PkianiArcade3d=false -PkianiLocalAccountPilot=false :app:checkDebugAarMetadata :app:assembleDebug --stacktrace --console=plain 2>&1 | tee -a "$log"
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
stage="Compilación Kotlin y metadatos AAR"
# Ordinary host configuration, followed by the private local-account pilot.
gradle --no-daemon --no-configuration-cache --max-workers=2 :app:checkDebugAarMetadata :app:compileDebugKotlin --stacktrace --console=plain 2>&1 | tee -a "$log"
gradle --no-daemon --no-configuration-cache --max-workers=2 -PkianiLocalAccountPilot=true :app:compileDebugKotlin --stacktrace --console=plain 2>&1 | tee -a "$log"
stage="Pruebas unitarias"
gradle --no-daemon --no-configuration-cache --max-workers=2 -PkianiLocalAi=false -PkianiArcade3d=false -PkianiLocalAccountPilot=false :app:testDebugUnitTest --stacktrace --console=plain 2>&1 | tee -a "$log"
echo "PRUEBAS UNITARIAS COMPLETADAS"
stage="APK privada"
gradle --no-daemon --no-configuration-cache --max-workers=2 -PkianiLocalAi=false -PkianiArcade3d=false -PkianiLocalAccountPilot=false :app:assembleDebug --stacktrace --console=plain 2>&1 | tee -a "$log"
apk="app/build/outputs/apk/debug/app-debug.apk"
test -s "$apk"
"$ANDROID_HOME/build-tools/36.0.0/apksigner" verify "$apk"
sha256sum "$apk"
echo "Compilación, pruebas y APK privada completadas. Todavía falta Android físico y revisión visual."
echo "Registro local: $log"
echo "Detén Codespaces desde https://github.com/codespaces para ahorrar cuota."

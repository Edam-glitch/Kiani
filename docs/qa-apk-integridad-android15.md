# Integridad del APK QA de Kiani en Android 15

Fecha: 2026-12-03
Estado: **diagnóstico estático; recuperación bloqueada**. No se ejecutaron compilaciones, pruebas, `unzip`, `apksigner`, `zipalign`, `aapt2` ni `adb`.

## 1. Bloqueos exactos

1. **No hay acceso al repositorio privado `Kiani-QA`.** Este entorno no tiene shell, red ni credenciales; las herramientas de red están denegadas por política. No se puede leer el activo publicado, su SHA-256 completo ni sus notas.
2. **No se pudo revisar `codex/kiani-interfaz-ia` en `5f3c34fd`.** Ese commit no está en el árbol visible; `.git` está fuera de lectura por política y no hay `git` ejecutable. Los hallazgos de este documento corresponden al checkout visible y **pueden no coincidir** con los scripts de esa rama.
3. **No hay binarios originales en el checkout.** No existen `.apk`, `.aar`, `.pck` de Kiani, `android_source.zip`, `SHA256SUMS` ni logs de instalación. Solo hay ZIP de terceros bajo `games/mochi3d/third_party/pack-archives/`.
4. **No hay toolchain Android utilizable en esta sesión.** Sin JDK, Gradle, Android SDK/build-tools, `adb`, `readelf` ni dispositivo. No se puede reproducir el CRC, comprobar la firma ni medir ABIs.
5. **No se accedió a secretos, no se modificó el certificado, no se publicó nada y no se fusionó ni desplegó nada.**

Consecuencia: no es posible confirmar si el APK recibido coincide con el SHA esperado, si el CRC está realmente dañado, ni recuperar el artefacto desde aquí. La reparación debe ejecutarse en el entorno autorizado que tenga el APK/AAR originales o acceso de lectura al canal privado de QA.

## 2. Hallazgos estáticos en los scripts visibles

| Archivo / línea | Hallazgo | Riesgo para la entrega |
| --- | --- | --- |
| `tools/dev/build-mochi-android-pack.sh:20-23` | El `godot.aar` se reutiliza si existe y **solo** se comprueba que no esté vacío (`test -s`). La extracción se hace con `unzip -p ... > "$out/godot.aar"` sin archivo temporal ni `unzip -t`. | Un AAR truncado por falta de espacio, interrupción o corrupción previa queda aceptado y se reutiliza indefinidamente. Es el defecto estático más importante para explicar librerías Godot dañadas. |
| `tools/dev/build-mochi-android-pack.sh:9-11` | No se valida que `$KIANI_GODOT --version` sea exactamente `4.7.2.stable.official`. | Un toolchain distinto puede aportar un AAR incompatible aunque la ruta exista. |
| `app/build.gradle.kts:77` | `ndk.abiFilters` agrega `arm64-v8a` y `x86_64` solo para `debug`. | El APK de QA debe declarar explícitamente su variante. Si se publica `release`, el AAR y el PCK no se adjuntan en la configuración actual. |
| `app/build.gradle.kts:111-116` | El AAR local y los assets de Mochi se declaran con `debugImplementation` y en `sourceSets` de `debug`. | Una compilación `release` no incluye Mochi 3D; no debe suponerse que un APK release contiene Godot. |
| `app/build.gradle.kts:51-64` | La firma debug usa `${rootDir}/debug.keystore`; si CI no lo restaura, la clave puede ser efímera. | Un APK nuevo con certificado distinto no actualiza una instalación previa (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`). El registro ya advierte de esta condición en `DEVELOPMENT_LOG.md:312`. No se debe cambiar el certificado para “arreglarlo”. |
| `tools/dev/check-google-qa.py:52-63` | Comprueba firma, paquete y correspondencia del certificado con OAuth; **no** comprueba CRC ZIP, `zipalign`, ABIs, alineación de 16 KB ni SHA-256 del APK. | Un APK con ZIP corrupto o librería truncada puede pasar este preflight si `apksigner` acepta la firma. |
| `tools/dev/verify.sh:132-140` | La verificación de ZIP y `zipalign -c 4` se aplica al APK de humo de Godot, no al APK de Kiani; no usa `-P 16`. | No existe una puerta de integridad end-to-end para el artefacto que recibe QA. |
| `app/src/main/AndroidManifest.xml` | No declara `android:extractNativeLibs`; el manifiesto del AAR de Godot podría declararlo. | Si el manifiesto fusionado deja `extractNativeLibs=true`, las `.so` se comprimen/extraen y un CRC malo puede abortar la instalación. Hay que verificarlo en el APK final, no en el manifiesto fuente. |
| `games/mochi3d/android/export_presets.cfg:13-17` | El preset de Godot exporta PCK solo para `arm64-v8a`; el AAR y `abiFilters` añaden `x86_64`. | El PCK es independiente de ABI, pero las `.so` nativas deben existir y ser válidas para cada ABI declarada. No se debe añadir una ABI “de relleno”. |
| SHA reportado `bf4c022c3491` | Es un prefijo de 12 caracteres hex. | Un prefijo no certifica identidad. Se debe comparar el SHA-256 completo de 64 caracteres del APK **después de la firma final**. |

También es relevante que `tools/dev/setup.sh:104-106` sí fija el SHA-256 del `.tpz` oficial de plantillas (`f298490b...`). Esa cadena de procedencia permite reconstruir un AAR confiable, pero `build-mochi-android-pack.sh` no la reutiliza para verificar el AAR extraído.

## 3. Diagnóstico diferencial

| Síntoma | Causa probable | Acción correcta |
| --- | --- | --- |
| `sha256(APK recibido)` no empieza por `bf4c022c3491` | Descarga/transferencia truncada, artefacto equivocado o reempaquetado posterior. | Detener la instalación. Comparar el SHA-256 completo publicado en QA; volver a descargar por un canal binario; si el remoto tampoco coincide, reemplazar el activo por una compilación verificada. **No** “reparar” el ZIP. |
| `unzip -t APK` falla en `lib/arm64-v8a/libgodot_android.so` y/o `lib/x86_64/libgodot_android.so` | ZIP final corrupto, AAR de origen corrupto o APK modificado después de firmar. | Comparar byte a byte la `.so` del APK con la del AAR. Si difieren, el origen es el AAR/empaquetado; si coinciden pero el CRC falla, el ZIP final fue alterado. Reconstruir, no parchear. |
| `unzip -t AAR` también falla | AAR truncado/corrupto en la caché de build. | Borrar `$out/godot.aar`, reextraerlo del `android_source.zip` derivado del `.tpz` verificado y reconstruir limpio. |
| `apksigner verify` falla o solo valida v1 | APK re-firmado mal, modificado después de firmar o sin esquema v2/v3. Android 15 con `targetSdk 36` no debe depender de v1. | Reconstruir y firmar en el orden correcto: `zipalign` → `apksigner sign` → `apksigner verify`. No volver a comprimir ni reemplazar entradas después de firmar. |
| `apksigner` pasa, pero la instalación falla con `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | El APK está firmado con otro certificado distinto al de la app ya instalada (típico de keystore debug efímero). | Conservar el certificado correcto. En el dispositivo de QA, respaldar datos y desinstalar la app anterior, o usar una instalación limpia. Si la keystore original no está disponible, **no se puede producir una actualización compatible**: ese es un bloqueo de custodia, no de código. |
| `INSTALL_FAILED_NO_MATCHING_ABIS` | El APK no contiene la ABI del dispositivo, o el AAR no aporta esa ABI. | Verificar `native-code` con `aapt2` y las entradas `lib/`. Corregir la compilación; no inventar una `.so`. |
| `INSTALL_FAILED_INVALID_APK` / “Failed to extract native libraries” | `.so` comprimida/truncada, alineación de página incorrecta o página de 16 KB en Android 15. | Revisar `extractNativeLibs`, `zipalign -c -P 16 4` y `readelf -lW` (alineación `0x4000`). Si Godot no soporta 16 KB, hay que reconstruir el motor/plantilla; no se arregla firmando de nuevo. |
| `INSTALL_FAILED_VERSION_DOWNGRADE` | `versionCode` menor que el instalado. | Incrementar `versionCode` en la compilación de QA o desinstalar la versión anterior con respaldo. |
| `INSTALL_FAILED_TEST_ONLY` | APK marcado `testOnly`. | Compilar sin esa marca o instalar con `adb install -t` solo en QA. No cambiar la firma. |
| `INSTALL_FAILED_VERIFICATION_FAILURE` / Play Protect | Verificación del instalador, no CRC ni firma del APK. | Confirmar en un dispositivo QA controlado; no desactivar protecciones en producción ni publicar el APK. |
| `unzip -t` y `apksigner` pasan, pero Godot falla al cargar | PCK corrupto, `.so` truncada o ABI/ELF incompatible. | Verificar `assets/mochi/mochi.pck`, sus hashes y `readelf` de cada `.so`; ejecutar `--verify-catalog` sobre el PCK. |

## 4. Procedimiento reproducible de verificación

Los comandos siguientes son una **propuesta**. No se ejecutaron en esta sesión. Usar un directorio de trabajo vacío, conservar los originales y no imprimir contraseñas ni contenido de keystores.

### 4.1 Cadena de custodia y SHA-256

```bash
set -euo pipefail
APK="<ruta>/kiani-qa.apk"
AAR="<ruta>/godot.aar"
TPZ="<ruta>/Godot_v4.7.2-stable_export_templates.tpz"

stat -c '%n %s bytes' "$APK" "$AAR" "$TPZ"
sha256sum "$APK" "$AAR" "$TPZ"
```

Comparar el SHA-256 **completo** del APK con el valor publicado en el canal privado de QA. El prefijo `bf4c022c3491` solo sirve como señal rápida; no sustituye la comparación completa.

### 4.2 Verificación ZIP completa

```bash
unzip -t "$APK"
unzip -t "$AAR"
unzip -l "$APK" | grep -E 'lib/(arm64-v8a|x86_64)/|assets/mochi/|assets/arcade/'
unzip -v "$APK" | grep -E 'lib/(arm64-v8a|x86_64)/|assets/mochi/'
```

`unzip -t` debe terminar sin `bad CRC`, sin `truncated` y con código 0. Si falla, no continuar con la instalación.

### 4.3 AAR contra APK, byte a byte

```bash
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT

unzip -Z1 "$AAR" | grep -E '^jni/(arm64-v8a|x86_64)/.*\.so$'
unzip -p "$AAR" jni/arm64-v8a/libgodot_android.so > "$tmp/aar-arm64.so"
unzip -p "$AAR" jni/x86_64/libgodot_android.so   > "$tmp/aar-x86_64.so"
unzip -p "$APK" lib/arm64-v8a/libgodot_android.so > "$tmp/apk-arm64.so"
unzip -p "$APK" lib/x86_64/libgodot_android.so   > "$tmp/apk-x86_64.so"

sha256sum "$tmp"/*.so
cmp "$tmp/aar-arm64.so"  "$tmp/apk-arm64.so"
cmp "$tmp/aar-x86_64.so" "$tmp/apk-x86_64.so"
```

Si los `cmp` fallan, el APK no contiene exactamente las librerías del AAR: hay que investigar empaquetado o transferencia. Si coinciden y aun así el CRC falla, el ZIP final fue alterado.

### 4.4 Firma

```bash
BT="${ANDROID_HOME:?}/build-tools/36.0.0"
"$BT/apksigner" verify --verbose --print-certs --min-sdk-version 24 "$APK"
```

Comprobar que aparecen los esquemas v2/v3 esperados y que el certificado es el registrado en QA. `--print-certs` imprime datos públicos del certificado; no imprime contraseñas. No volver a firmar si el certificado no coincide: primero hay que resolver la custodia de la clave.

### 4.5 Alineación y página de 16 KB

```bash
"$BT/zipalign" -c -v -p 4 "$APK"
"$BT/zipalign" -c -v -P 16 4 "$APK"
```

Además, comprobar la alineación ELF de las librerías extraídas:

```bash
readelf -lW "$tmp/apk-arm64.so"  | grep LOAD
readelf -lW "$tmp/apk-x86_64.so" | grep LOAD
```

Para un dispositivo Android 15 con páginas de 16 KB, los segmentos `LOAD` deben estar alineados a `0x4000`, no solo a `0x1000`. Si Godot no los ofrece, se necesita una plantilla/motor compatible; no se corrige con `zipalign` sobre el APK ya firmado.

### 4.6 Paquete, SDK y ABIs

```bash
"$BT/aapt2" dump badging "$APK" | grep -E 'package:|sdkVersion|targetSdkVersion|native-code'
"$BT/aapt2" dump xmltree --file AndroidManifest.xml "$APK" | grep -i extractNativeLibs
```

Debe aparecer `com.aistudio.menti.kxrzpm`, `minSdk 24`, `targetSdk 36` y las ABIs realmente incluidas. No declarar una ABI que no tenga `.so` válida.

### 4.7 Instalación en Android 15 y logs

```bash
adb devices -l
adb shell getprop ro.build.version.release
adb shell getprop ro.build.version.sdk
adb shell getconf PAGE_SIZE
adb shell getprop ro.product.cpu.abilist

adb install --no-streaming -r "$APK"
adb logcat -d -v threadtime | grep -Ei 'PackageManager|PackageInstaller|installd|NativeLibraryHelper|zip|CRC|godot' | tail -200
```

`--no-streaming` fuerza el envío completo del APK a `/data/local/tmp` antes de instalar y ayuda a distinguir un problema de transferencia de uno de instalación. Anotar el código exacto de error de `pm install`/`adb install`; no basta con “paquete rechazado”.

### 4.8 Reconstrucción limpia si el origen es el AAR

```bash
# 1. Verificar la plantilla oficial y reextraer el AAR desde el .tpz, no desde una caché.
sha256sum "$TPZ"   # debe coincidir con f298490b8d44d934be425a5a65a51bf15f422428b229a06a6e11d9ffea248011
unzip -t "$TPZ"
mkdir -p fresh
unzip -q "$TPZ" 'templates/android_source.zip' -d fresh
unzip -t fresh/templates/android_source.zip

# 2. Extraer a un archivo temporal y validarlo antes de reemplazar.
tmp_aar="$(mktemp fresh/godot.aar.XXXXXX)"
unzip -p fresh/templates/android_source.zip libs/debug/godot-lib.template_debug.aar > "$tmp_aar"
unzip -t "$tmp_aar"
unzip -Z1 "$tmp_aar" | grep -E '^jni/(arm64-v8a|x86_64)/.*\.so$'
mv -f "$tmp_aar" fresh/godot.aar

# 3. Reemplazar el AAR de trabajo y borrar la caché de build.
cp fresh/godot.aar "<host>/godot.aar"
rm -rf app/build
# Reexportar el PCK y reconstruir desde el mismo commit, con la misma firma.
```

La reconstrucción debe usar el mismo commit, la misma variante (`debug` o `release`) y la misma keystore. Si el APK reconstruido pasa `unzip -t`, `apksigner`, `zipalign` y la instalación, el artefacto entregado era el corrupto, no el código.

## 5. Reparación recomendada, en orden

1. **Transferencia:** si el SHA no coincide, volver a descargar desde el activo privado y comparar el SHA completo. Si el remoto no coincide, reemplazar el activo. No usar `zip -FF`, `7z r` ni “arreglar” el APK: eso puede invalidar la firma.
2. **AAR:** si el AAR falla `unzip -t` o no coincide con el APK, reextraerlo del `.tpz` oficial verificado y reemplazarlo de forma atómica. Eliminar `godot.aar` viejo y `app/build` antes de reconstruir.
3. **Firma:** si `apksigner` falla, reconstruir y firmar en orden (`zipalign` antes de `apksigner`). No modificar el APK después de firmar. Mantener el certificado actual; no rotarlo para evitar el error de actualización.
4. **Certificado instalado:** si el error es `INSTALL_FAILED_UPDATE_INCOMPATIBLE`, conservar el certificado y limpiar la instalación de QA (con respaldo) o usar un dispositivo limpio. Si la keystore original no está disponible, informar el bloqueo de custodia; no generar una identidad nueva y llamarla “actualización”.
5. **Android 15 / 16 KB:** si `zipalign -P 16` o `readelf` muestran alineación de 4 KB, reconstruir la plantilla/motor con soporte de 16 KB. No se puede reparar solo con firma o `zipalign` sobre un APK ya firmado.
6. **ABI:** si falta `x86_64` o `arm64-v8a`, corregir el AAR o `abiFilters` y reconstruir. No añadir una `.so` de otra versión de Godot.

## 6. Criterios de aceptación antes de entregar

| Comprobación | Resultado exigido |
| --- | --- |
| SHA-256 completo del APK | Igual al valor publicado en QA (no solo el prefijo). |
| SHA-256 del APK tras descarga | Idéntico al SHA del APK recién compilado y al del activo remoto. |
| `unzip -t` de APK y AAR | Código 0, sin `bad CRC`, sin entradas truncadas. |
| `.so` del APK vs `.so` del AAR | Idénticas byte a byte para cada ABI incluida. |
| `apksigner verify` | Firma válida, esquemas v2/v3, certificado esperado. |
| `zipalign -c -P 16 4` | Sin errores. |
| `readelf -lW` | Segmentos `LOAD` alineados a `0x4000` para Android 15 de 16 KB. |
| `aapt2 dump badging` | Paquete `com.aistudio.menti.kxrzpm`, `minSdk 24`, `targetSdk 36`, ABIs declaradas correctas. |
| Instalación Android 15 | Instala y abre en un dispositivo/emulador de QA; sin `CRC`, `NO_MATCHING_ABIS` ni `UPDATE_INCOMPATIBLE`. |
| Logs | `adb logcat` sin errores de extracción de librerías ni de verificación de paquete. |

## 7. Recomendaciones textuales para workflows y rutas protegidas

No se editó ningún workflow ni regla. Para el propietario del CI:

- Añadir un job/bloque de integridad que falle cerrado con: `sha256sum` del AAR y del APK, `unzip -t` de ambos, `apksigner verify --verbose --print-certs`, `zipalign -c -P 16 4`, `aapt2 dump badging`, `readelf` de cada `.so` y comparación byte a byte AAR/APK.
- Publicar el APK de QA como activo binario en el repositorio privado, junto con `SHA256SUMS` y un `verification.txt` sin secretos. Evitar depender de un ZIP de artefacto intermedio para la entrega final; si se usa, verificar el SHA después de descargarlo.
- Fijar `DEBUG_KEYSTORE_B64` (o usar siempre la keystore release de QA) para que la firma debug no sea efímera. No cambiar el certificado actual; solo estabilizar el que ya corresponde a QA.
- Borrar `godot.aar` y `app/build` antes de la compilación de QA, o hacer que el script de empaquetado valide el AAR y lo reextraiga si está truncado. La comprobación `test -s` no es suficiente.
- Mantener la compilación de QA separada de `main` y de cualquier publicación pública. No publicar reglas, APK ni secretos.
- Si se requiere Mochi 3D en `release`, ampliar la configuración de Gradle también para `release`; hoy el AAR y los assets están solo en `debug`.

## 8. Limitaciones de esta revisión

- No se ejecutó ningún comando de la sección 4; no se declara PASS ni FAIL de integridad.
- No se pudo verificar el commit `5f3c34fd` ni el contenido exacto del repositorio privado `Kiani-QA`.
- No se pudo comprobar el CRC reportado, el SHA real, la firma, las ABIs ni la instalación en Android 15.
- Los hallazgos son estáticos y deben confirmarse con el APK/AAR originales en el entorno autorizado. Si esos binarios o la keystore no están disponibles, el bloqueo es de acceso/custodia, no de código.

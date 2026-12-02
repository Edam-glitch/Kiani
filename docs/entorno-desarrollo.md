# Entorno de desarrollo de Kiani en Linux x86_64

La instalación conserva herramientas y cachés en un directorio persistente. Las pruebas 3D usan un proyecto desechable con un GLB de la rama. La configuración de Firebase, las claves y las escenas de producto quedan fuera del instalador.

## Configurar y reutilizar

Se necesita Bash, Git, curl, certificados CA, Python 3, tar con xz, unzip, G++ y las bibliotecas de escritorio habituales de Linux. En Debian o Ubuntu se pueden obtener con el gestor de paquetes del host. Dejar espacio para varios GiB de herramientas y caché Gradle. Una instalación nueva puede necesitar alrededor de 10 GiB libres durante descarga y compilación, según el directorio de temporales y el contenido previo.

```bash
export KIANI_DEV_ROOT="$HOME/.local/share/kiani-dev"
tools/dev/setup.sh
source "$KIANI_DEV_ROOT/env.sh"
tools/dev/setup.sh --check
tools/dev/verify.sh
```

En el entorno de Codex se reutilizó `KIANI_DEV_ROOT=/workspace/kiani-toolchain`. En la sesión siguiente basta cargar `env.sh` y ejecutar `--check` para verificar la instalación. Puede usarse `KIANI_DOWNLOAD_TMPDIR` para ubicar los archivos comprimidos en otro volumen y `KIANI_SMOKE_TMPDIR` para ubicar los proyectos de prueba. En Codex, cuando el sandbox lo permite, `/dev/shm` sirve para temporales desechables. El NDK queda en disco persistente.

`env.sh` configura el SDK Android, el JDK, la caché Gradle y los directorios XDG aislados de la instalación. Mantener el proxy y el almacén de certificados del entorno para Maven y los repositorios de descarga. Android SDK puede solicitar la aceptación de licencias al instalar paquetes en una máquina nueva.

| Herramienta | Versión o paquete |
| --- | --- |
| Godot | 4.7.2 stable y plantillas Android debug, release y fuente de la misma versión |
| Blender | 4.3.2 por terminal. Se reutiliza la instalación coincidente del host o se descarga la distribución fijada |
| Android SDK | Android 36.1, build-tools 36.0.0, platform-tools y herramientas de línea de comandos |
| Android NDK | r27b / 27.1.12297006 |
| Java y Gradle | Temurin JDK 21.0.13.1+2 y Gradle 9.3.1 |
| CMake | 3.22.1 del SDK |
| Git LFS | Se reutiliza la instalación del host. La descarga fijada es 3.6.1 |
| EffekseerForGodot4 | 1.80.5.1. Extensión nativa oficial fuera del checkout |

El instalador fija y comprueba las huellas de sus descargas directas. En Linux, `ldd` de la extensión de Effekseer resuelve el cargador de glibc, `libc` y `libm`. CMake y el NDK sirven para compilar código nativo Android. El complemento se usa como binario GDExtension publicado por su proyecto. [Godot](https://github.com/godotengine/godot-builds/releases/tag/4.7.2-stable) · [Effekseer](https://github.com/effekseer/EffekseerForGodot4/releases/tag/1.80.5.1) · [Blender](https://mirrors.dotsrc.org/blender/release/Blender4.3/)

## Compilar Kiani

```bash
source "$KIANI_DEV_ROOT/env.sh"
gradle :app:compileDebugKotlin
gradle :app:assembleDebug :app:testDebugUnitTest
```

`assembleDebug` usa el `debug.keystore` que espera la configuración existente. La comprobación de Codex reutilizó su clave local de pruebas anterior mediante un enlace local ignorado por Git. El build local admite la advertencia por ausencia de `google-services.json`. La configuración auténtica de Google Sign-In se comprueba en un entorno autorizado con su configuración existente. La exportación de prueba de Godot usa un paquete desechable distinto y sale sin firma.

## Resultados de la validación

Pruebas ejecutadas el 1 de diciembre de 2026 sobre la rama `integracion/mochi-3d-clasica`, base `e744141`.

| Comprobación | Resultado observado |
| --- | --- |
| Reutilización | `setup.sh` y `setup.sh --check` completaron sobre el entorno anterior. Se reinstaló el NDK r27b en disco porque su enlace apuntaba a un directorio temporal desaparecido. |
| Blender 4.3.2 | Importó el `apple.glb` de Kiani, exportó un GLB nuevo y lo reimportó con geometría. La instalación Debian avisó que falta su complemento Draco. Se verificó la descarga completa del archivo oficial de la versión desde el espejo Dotsrc con el SHA-256 fijado. El servidor canónico devolvió HTTP 403 al descargar desde este entorno. |
| Godot y Effekseer | El proyecto de prueba importó e instanció el GLB. La carga explícita de la GDExtension en ejecución headless permitió instanciar `EffekseerEmitter3D`. Se exportó un APK ARM64 desechable con `libgodot_android.so` y `libeffekseer.arm64.so`. AAPT2 confirmó el paquete y zipalign comprobó el archivo. |
| Java, SDK, NDK y CMake | Java compiló y ejecutó un programa. CMake compiló y ejecutó C++ en Linux, y compiló y enlazó un ELF Android AArch64 para API 24 con el NDK. ADB arrancó y consultó la lista de dispositivos. |
| Git LFS | Un repositorio temporal convirtió el GLB en un puntero LFS y recuperó bytes idénticos al original. |
| Gradle y Kiani | `:app:assembleDebug :app:testDebugUnitTest` completó. Los XML registraron 104/104 pruebas aprobadas. `apksigner verify` validó el APK debug de 32 175 669 bytes, SHA-256 `bdf56fbcb571225685b34e38df58f6eba8421f55b87aca4cf394254af190b1ce`. |
| Firestore | 7/7 pruebas del emulador local con el proyecto demo y el puerto 8185. `compile_applet` no estuvo disponible en Codex. |

Los archivos de Godot, Effekseer y NDK llegaron desde los distribuidores oficiales y se contrastaron con las huellas fijadas. Gradle resolvió sus dependencias con el proxy y los certificados del entorno. La instalación y las pruebas se ejecutaron con permisos de usuario.

La primera compilación se interrumpió por espacio. La repetición pasó tras retirar el AVD desechable y cachés regenerables de la sesión previa y usar temporales de pruebas en RAM. Al cierre quedaron aproximadamente 205 MiB libres en el volumen persistente. Para una reinstalación limpia o compilaciones en paralelo, usar un volumen con más espacio.

Godot abortó en la primera prueba al combinar importación headless del editor y carga de Effekseer. El script verificado importa el GLB primero y carga el complemento al ejecutar la prueba. El APK de prueba verifica la exportación y el empaquetado ARM64. La rama contiene recursos de Mochi 3D, y la prueba ejecutó el proyecto desechable generado por el script. El renderizado de Effekseer y la instalación de los APK en un teléfono quedan por verificar.

## Modo de ejecución sin Blender

Para reutilizar la herramienta instalada y desactivar solo la autoría 3D:

```bash
export KIANI_DEV_ROOT=/workspace/kiani-toolchain
KIANI_WITH_BLENDER=0 bash tools/dev/setup.sh
KIANI_WITH_BLENDER=0 bash tools/dev/setup.sh --check
bash tools/dev/verify.sh
bash tools/dev/build-mochi-android-pack.sh /ruta/escribible/mochi-android
gradle -PkianiMochi3dRoot=/ruta/escribible/mochi-android :app:assembleDebug :app:testDebugUnitTest
```

Si se vuelve a necesitar Blender para editar los originales, ejecutar `KIANI_WITH_BLENDER=1 bash tools/dev/setup.sh` con el mismo directorio. Se reutiliza Blender 4.3.2 si ya está instalado y, en un entorno sin esa versión, se verifica y extrae la distribución fijada. Los originales están en `games/mochi3d/mochi_lab/source/`.

El 2 de diciembre de 2026 se recuperaron los dos editables y los dos GLB de GitHub en `64038abe`. Los cuatro coincidieron byte a byte con el checkout. Blender 4.3.2 era un paquete Debian de sistema en `/usr/bin/blender` y no existía una instalación aislada en `KIANI_DEV_ROOT`. Se conservó el paquete compartido y quedó desactivado en `env.sh`. `df -B1` registró 230.109.184 bytes libres antes y después de esa decisión. `setup.sh`, `--check`, `verify.sh`, la reconstrucción del PCK y el APK firmado se ejecutaron con la autoría desactivada. Las 109 pruebas de Gradle pasaron.

El preflight `python3 tools/dev/check-google-qa.py --apk <APK>` confirmó el paquete y la firma. Devolvió 1 por falta del archivo OAuth privado y de un dispositivo autorizado. La firma de depuración no se pudo cotejar con las huellas registradas en QA.

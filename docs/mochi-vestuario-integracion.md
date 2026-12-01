# Mochi 3D en Kiani

## Vestuario y catálogo clásico

El editable aprobado en `mochi_lab/source/mochi.blend` sigue siendo la referencia. `source/mochi-wardrobe.blend` conserva sus mallas y matrices de enlace. El GLB de vestuario añade la chaqueta universitaria, las gafas redondas y el brote, cada uno con su ID clásico. Godot aplica los tres colores de skin del catálogo clásico a la malla de piel y monta la lámpara constelación como decoración de habitación. Los elementos nuevos se diseñaron en Kiani. [Vistas de frente, perfil y espalda](mochi-vestuario-vistas.png)

El botón **Abrir Mochi en 3D** está en el mundo de la mascota del APK de prueba que incluye el PCK. El host Android reutiliza el arranque de `GodotActivity` del respaldo y vive en un proceso propio. El ViewModel envía el clip, su secuencia, la reproducción en bucle y los IDs equipados que corresponden a objetos en propiedad. Godot comunica la petición de cuidado o el fin de un clip. Kiani ejecuta la operación y devuelve el resultado de la transacción. La tienda, la habitación y el monedero mantienen su navegación nativa. El huevo y la evolución conservan la representación clásica.

La compra usa el artículo canónico y valida saldo y cantidad sobre las lecturas de la transacción. La confirmación de tienda muestra el saldo vigente y bloquea un artículo agotado por el límite de 999 unidades. El guardarropa confirma propiedad, permite equipar y desequipar, y presenta el estado confirmado. El catálogo y sus precios son los de la rama clásica.

Los datos fuera de la aplicación requieren una garantía adicional. Una prueba específica comprobó que las reglas vigentes de Firestore aceptan un débito que difiere del precio canónico. Esa condición impide aprobar la economía para producción. Las reglas, configuración y firmas quedaron fuera del cambio.

## Reproducir

Activar el entorno existente con `source /workspace/kiani-toolchain/env.sh`. Ejecutar desde la raíz del repositorio. El primer comando usa el editable aprobado y genera una copia en un directorio nuevo. El paquete usa el AAR de la plantilla de Godot 4.7.2 instalada.

```sh
lab=games/mochi3d/mochi_lab
blender -b --python-exit-code 1 --python "$lab/source/build_catalog_wardrobe.py" -- \
  --approved "$lab/source/mochi.blend" --output /ruta/escribible/vestuario-nuevo
blender -b --python-exit-code 1 --python "$lab/source/verify_catalog_wardrobe.py" -- \
  "$lab/source/mochi.blend" "$lab/source/mochi-wardrobe.blend"

tools/dev/build-mochi-android-pack.sh /ruta/escribible/host
godot --headless --main-pack /ruta/escribible/host/assets/mochi/mochi.pck \
  --quit-after 240 -- --verify-catalog
gradle -PkianiMochi3dRoot=/ruta/escribible/host :app:assembleDebug :app:testDebugUnitTest
```

## Evidencia y límites

- Blender comparó las mallas, colores base, huesos y claves con el editable aprobado. Evaluó 242 poses de los 22 clips y comprobó siete pares de superficies del torso, las lentes, los ojos y las hojas. Las zonas de contacto de las patillas y del tallo se revisaron en las vistas renderizadas.
- Godot abrió el PCK exportado de Android y aplicó los IDs de dos combinaciones a cada uno de los 22 clips. También comprobó las tres skins, la decoración y el rechazo de secuencias antiguas. La lámina se obtuvo de 180 cuadros reales del motor.
- Firestore Emulator pasó nueve pruebas. Las nuevas comprobaron escritura conjunta de saldo, inventario y asiento, saldo insuficiente, compras simultáneas, cambio de accesorio, rechazo sin propiedad, consumo simultáneo del último alimento, conservación de un juguete y reversión al rechazar una escritura. La comprobación del precio manipulado está separada de las pruebas aprobadas. El guard del cliente lo rechaza y el emulador confirmó el límite de las reglas vigentes.
- El APK de prueba incluye PCK, host y plugin internos y bibliotecas Godot arm64 y x86_64. El entorno requiere un dispositivo Android y la configuración privada de Kiani para completar la prueba de arranque físico con cuenta. El catálogo experimental permanece fuera del cobro.

La compilación ejecutó 109 pruebas unitarias con cero fallos. Se verificaron la firma v2 del APK, el manifiesto del host interno y la igualdad byte a byte de su PCK frente a la exportación probada. SHA-256 del APK de esa ejecución `f56d0942b3fcaf36d14c03a33ecf29ea2a9afc6c0bc9d72ec575cdc8088fef7b`. ADB devolvió una lista de dispositivos vacía. [Host de referencia en el respaldo](https://github.com/Edam-glitch/Kiani/blob/0f96c9ae7a6f5988db7049843f3db8bf79e38671/app/src/arcade3d/java/com/example/arcade/ArcadeActivity.kt) · [Licencia de Godot](https://godotengine.org/license/)

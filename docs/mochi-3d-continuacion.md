# Mochi 3D · estudio y colecciones

## Alcance visual

El frente toma la silueta, los ojos, la boca, las mejillas y el color crema del avatar clásico en `PetAvatarView` y `MochiPalette`. La profundidad y los perfiles lateral y posterior son provisionales. Para aprobar una apariencia definitiva hace falta una referencia de esos ángulos o la aprobación expresa del propietario. El laboratorio está en `games/mochi3d/mochi_lab`. La aplicación clásica y la ficha de catálogo quedan fuera de ese laboratorio.

El archivo `source/mochi.blend` contiene 18 mallas, un esqueleto de 13 huesos y 14 acciones de Blender. El GLB tiene una textura de 64 × 64 incorporada. El babero, el lazo de tres piezas y el colgante son originales y se pueden ocultar en Godot. Las curvas de parpadeo y desplazamiento lateral del baile vienen, respectivamente, de `blink` de Chickensoft y `Dance_Loop` de Quaternius. Sus ritmos se adaptaron a las proporciones de Mochi.

Las acciones cubren respiración, parpadeo, alimentación, baño, sueño, juego, caricias, curiosidad, tristeza, celebración, baile, saludo, concentración, narración y evaluación. El parlamento de prueba pregunta qué número viene después de uno, dos y tres. Rhubarb 1.13.0 produjo las marcas labiales a partir de ese WAV. Godot mezcla las acciones en 240 ms. `demo.mp4` y `demo-fotogramas.png` proceden de la ejecución local en Godot y sirven para revisión visual.

## Colecciones y licencias

| Colección | Material verificado | Licencia y respaldo |
| --- | --- | --- |
| Kenney Food Kit y Furniture Kit | 682 archivos del inventario fijado, 340 GLB y 200 imágenes incorporadas | CC0; respaldo íntegro con README y licencia del espejo. [Food Kit](https://kenney.nl/assets/food-kit) · [Furniture Kit](https://kenney.nl/assets/furniture-kit) |
| Kenney Interface, Impact y Music Jingles | 328 archivos del inventario fijado | CC0; respaldo íntegro con los avisos de cada paquete. [Kenney](https://kenney.nl/assets) |
| KayKit Furniture Bits | 330 archivos, 53 glTF, 53 búferes y 53 referencias externas de imagen | CC0; respaldo íntegro con licencia. [KayKit](https://github.com/KayKit-Game-Assets/KayKit-Furniture-Bits-1.0) |
| Chickensoft Chicken | 43 archivos; diez punteros LFS resueltos por SHA-256 y tamaño. El GLB contiene 14 clips. | Modelo Chickensoft Mascot © 2024 Chickensoft, CC BY 4.0. Animaciones CC0 1.0. Respaldo del modelo editable y GLB con los avisos. El resto del repositorio se recupera con el importador fijado. [Licencia](https://github.com/chickensoft-games/Chicken/blob/a36677354738ee0c1b37fbf0a732630f2672dc85/LICENSE.md) |
| Godot Baked Lipsync | 180 archivos, dos GLB y 22 clips en los recursos del repositorio. La llamada desde Godot a Rhubarb generó 30 marcas TSV. | Complemento MIT respaldado. Las escenas, voces y el arte de ejemplo se conservan en la caché local y se recuperan desde el upstream fijado. Falta confirmar sus derechos por recurso para redistribuirlos. Rhubarb se instala por separado como herramienta de autoría. [Baked Lipsync](https://github.com/fbcosentino/godot-baked-lipsync) · [Rhubarb](https://github.com/DanielSWolf/rhubarb-lip-sync/releases/tag/v1.13.0) |
| Universal Animation Library Standard | ZIP completo de la edición gratuita, 7 archivos y 46 clips en el GLB de Godot. El espejo glTF fijado también se verificó (6 archivos y 46 clips). | CC0, incluye Godot, Unity y Unreal; ZIP original respaldado. [Godot Asset Store](https://store.godotengine.org/asset/quaternius/universal-animation-library/) |
| Effekseer CC0 | Los 12 ZIP completos de las diez colecciones fijadas, incluidas dos variantes, suman 959 archivos originales. Se convirtieron 312 proyectos y se conservaron cuatro efectos nativos. | CC0. ZIP originales y 316 efectos convertidos o nativos con sus recursos. `MagicFire1` y `MagicWater` de NextSoft01 se conservan como proyectos originales y requieren tres WAV ausentes del material oficial. [Distribución oficial](https://effekseer.github.io/en/contribute.html) |
| Animated Smooth Pets | Colección completa pendiente. La descarga exige una compra y la licencia prohíbe redistribuir los archivos originales. | Se requiere acceso legítimo al paquete completo. [Distribución y licencia](https://sneznyj.itch.io/smooth-pets) |

Las siete colecciones del inventario suman 1.582 archivos verificados, incluidos los 1.563 del encargo inicial. Los 21 glTF de Quaternius Cute Animated Monsters ya estaban en la rama. Se conservaron en su ruta existente.

## Recuperar y reproducir

Ejecutar desde la raíz del repositorio. La [configuración de las herramientas](entorno-desarrollo.md) incluye la reinstalación de Blender y Godot. Godot 4.7.2, Blender 4.3.2, Python 3.11 o posterior y el editor Effekseer 1.80.5 son las versiones utilizadas o requeridas por estos comandos.

```sh
cache=/ruta/escribible/mochi-cache
archives=games/mochi3d/third_party/pack-archives
lab=games/mochi3d/mochi_lab

(cd "$archives" && sha256sum -c SHA256SUMS)
python3 tools/dev/import-mochi-packs.py --dest "$cache"
python3 tools/dev/import-mochi-packs.py --dest "$cache" --verify-only

python3 tools/dev/import-mochi-archives.py --dest "$cache" --archive "$archives/universal-animation-library-standard.zip" universal-animation-library-standard
python3 tools/dev/import-mochi-archives.py --dest "$cache" rhubarb-linux
python3 tools/dev/audit-mochi-packs.py "$cache"/kenney-models "$cache"/kenney-audio "$cache"/kaykit "$cache"/chicken "$cache"/baked-lipsync "$cache"/universal-animation-library-standard "$cache"/universal-animation-library

chicken="$cache/chicken/chickensoft_mascot_sandbox/components/chickensoft_skin/chickensoft_mascot.glb"
motions="$cache/universal-animation-library-standard/Animation Library[Standard]/Godot/AnimationLibrary_Godot_Standard.glb"
blender -b --python-exit-code 1 --python "$lab/make_mochi.py" -- --output "$lab" --cues "$lab/lesson-cues.json" --chicken "$chicken" --animations "$motions"
blender -b --python-exit-code 1 --python "$lab/source/verify_blender.py" -- "$lab"
godot --headless --editor --path "$lab" --import
godot --headless --path "$lab" --quit-after 240 -- --verify
godot --path "$lab"
```

En Godot, las flechas recorren los clips, **W** muestra u oculta la ropa y **Espacio** repite el clip. Para volver a crear las marcas, ejecutar Rhubarb con `-r pocketSphinx -f json --threads 2 -o lesson-cues.json lesson.wav`. Para capturar el recorrido, usar Movie Maker con `--write-movie /ruta/temporal/mochi.avi --fixed-fps 30 --resolution 640x480 -- --demo` durante la ejecución gráfica de Godot y convertir a MP4 con FFmpeg.

Para recuperar el paquete de reproducción, extraer `effekseer-runtime-1.80.5.tar.gz` en el proyecto Godot. Los doce ZIP de autoría siguen íntegros. Para reconvertir, instalar el editor con el paquete `effekseer-editor-linux` y ejecutar `tools/dev/convert-mochi-effekseer.sh ZIP_DIRECTORY EDITOR SALIDA` bajo una sesión gráfica o Xvfb. La preparación repara referencias relativas de Pierre, Suzuki y tktk con recursos de esas colecciones o del editor Effekseer. Los fondos de vista previa de autoría quedan fuera del inventario de dependencias de reproducción. En proyectos MAGICALxSPIRAL se retiraron rutas que apuntaban a una carpeta o a otro archivo de proyecto donde el motor esperaba una textura. Esas capas usan la textura vacía del motor. Los ZIP de autoría mantienen los originales. El archivo `blocked-projects.txt` identifica los proyectos con recursos originales ausentes. El ensayo `tools/dev/verify-mochi-effekseer.gd` usa un proyecto Godot con `addons/effekseer` habilitado y el respaldo extraído bajo `res://effects`.

Para repetir el ensayo de voz, preparar un proyecto Godot de prueba con el complemento en `addons/baked_lipsync`, Rhubarb en `addons/baked_lipsync/oven/Rhubarb-Lip-Sync-1.13.0-Linux` y `lesson.wav` en su raíz. Ejecutar el script `tools/dev/verify-mochi-lipsync.gd` desde ese proyecto con el argumento `--script`. El binario y los datos de reconocimiento se usan durante la generación de animaciones, en el entorno de desarrollo.

## Verificaciones y límites

- Blender abrió el archivo editable y reimportó el GLB. Evaluó 11 posiciones por clip en cada archivo. Se verificaron las 18 mallas con deformación, la textura incorporada, coordenadas finitas y movimiento en los 14 clips.
- Godot verificó las 14 animaciones, los 13 huesos, cinco piezas de vestuario, la textura incorporada, la pista de voz de 5,26 s y la interpolación de respiración a sueño. El ensayo de Effekseer usa los 316 efectos restaurados del respaldo y llama al emisor nativo para cada uno. El ensayo de Baked Lipsync ejecutó Rhubarb 1.13.0 desde Godot.
- Gradle ejecutó nuevamente 104 pruebas unitarias de Kiani con cero fallos. `:app:assembleDebug` terminó correctamente y reutilizó el APK vigente. El emulador local de Firestore ejecutó 7 pruebas de reglas y todas pasaron. `compile_applet` no está disponible en este entorno.
- Godot importó e instanció 398 archivos glTF/GLB de las nuevas colecciones. La auditoría verificó sus huellas y referencias a archivos. Otros formatos, como las ediciones FBX alternativas, y el aspecto de los efectos en Android requieren pruebas aparte.
- El estudio 3D requiere revisión de la identidad desde otros ángulos, contacto entre extremidades y accesorios durante todos los clips, sincronía con narración real en español, y rendimiento en un dispositivo Android. Ningún recurso del estudio se marcó aprobado para el catálogo clásico.
- Se recuperaron 1.089.093.632 bytes de cachés Gradle regenerables y 272.515.072 bytes de tres instaladores ZIP verificados y extraídos. Son mediciones por operación. Blender, Godot y los editables se conservan. La limpieza final de recursos queda pendiente de la aprobación y verificación del personaje definitivo.

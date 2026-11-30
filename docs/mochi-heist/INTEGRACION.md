# Mochi Heist · Estuario de las Luces

Mochi explora un estuario, atraviesa puentes durante las crecidas y transporta criaturas luminosas hasta su refugio. Dos correos autónomos recorren el estuario y compiten por cápsulas que aún están libres. Las entregas abren espacios en el refugio y una nueva expedición conserva los descubrimientos del cuaderno.

## Ejecutar en escritorio

Desde la raíz de Kiani, con el ejecutable oficial Godot **4.6 estable** en el PATH.

```sh
godot --version
godot --headless --path tools/mochi-heist --editor --import
godot --path tools/mochi-heist
godot --headless --path tools/mochi-heist --script res://tests/run.gd
```

Usa WASD o las flechas para desplazarte, E para recoger, entregar o acelerar, y Esc para pausar. En una pantalla táctil, arrastra el mando inferior izquierdo y usa el botón de acción que cambia según el contexto. Para refugiar una luz durante el temporal, cruza el puente elevado o activa el abrigo con conchas. Abre el cuaderno en el círculo ámbar para consultar especies, ampliar el refugio, mejorar el abrigo o aumentar el rendimiento de la baliza. En el mismo cuaderno se puede reducir el movimiento, desactivar las sombras o silenciar los efectos.

## Compilar para el host Android

El repositorio incluye la actividad privada y el lanzador Kotlin basado en Jetpack Compose. El módulo incorpora un PCK solo en la variante debug habilitada explícitamente. El ejecutable Godot y las bibliotecas del motor se descargan de sus orígenes oficiales.

```sh
bash tools/mochi-heist/export-pack.sh /ruta/absoluta/a/godot
gradle -PkianiArcade3d=true :app:assembleDebug
```

En una compilación de desarrollo con los requisitos de dispositivo que aplica el host, el acceso está en **Mundo de Mochi → Sala de juegos → Aventuras 3D → Mochi Heist · Estuario de las Luces**. El host existente verifica el PCK en los recursos antes de mostrar su acceso. En pantalla pequeña puede ser necesario girar el dispositivo para el juego. Android usa el modo de gráficos ligeros de inicio.

Una vez exportado, el PCK se puede comprobar desde un directorio externo con el escritorio Godot 4.6. Se debe usar una ruta absoluta al archivo para que Godot encuentre sus recursos.

```sh
godot --headless --main-pack /ruta/absoluta/heist.pck --quit-after 6
rea inspect-artifact /ruta/absoluta/heist.pck --json
```

## Contrato del host y de guardado

La entrada `heist` resuelve `arcade/heist.pck`. El host facilita `--kiani-save-scope` con un identificador hexadecimal de 64 caracteres. Para invitado, también emite `--kiani-guest-save-dir` hacia el directorio existente de arcade que elimina la gestión de datos de invitado. Android exige un espacio válido de guardado. Escritorio usa su almacenamiento local de Godot cuando no hay argumentos de Kiani.

La versión 1 del guardado JSON incluye existencias de conchas, número de rescates, expedición actual, cuaderno, ejemplares alojados, mejoras, fase de marea, segundos restantes de abrigo y cápsula transportada con su origen. El modelo valida tipo, límites y coherencia antes de aplicar la partida. Conserva el archivo anterior, permite recuperar la generación previa si la actual es inválida y evita sobrescribir una partida de lectura bloqueada o dañada. Al volver, Mochi comienza en el refugio y conserva la cápsula transportada. La posición de los correos y la distribución de cápsulas del mapa vuelven a la configuración de inicio. El reloj se detiene al abrir el cuaderno, pausar o enviar la actividad al fondo.

Las conchas pertenecen únicamente a la simulación del estuario. Esta variante reutiliza el host y el ciclo de vida de Kiani. Incluye almacenamiento local sin servicios de red, chat, compras ni interacción externa.

## Archivos y recursos

- `world.gd` gestiona cámara, físicas de movimiento, controles, correos autónomos, audio y señales del HUD.
- `expedition.gd` implementa reglas, marea, economía local, progresión y validación del formato.
- `art.gd` genera la geometría editable del estuario y de sus habitantes. Los materiales se comparten y la geometría de elementos sencillos se agrupa por material.
- `synthesize-audio.py` recrea los efectos WAV de recogida y entrega con Python 3. Godot comprime las muestras al importar. El audio se carga cuando se utiliza.
- `storage.gd` adapta el espacio de datos por perfil y conserva una generación recuperable.
- `tests/run.gd` acciona el botón de juego y el control táctil de la escena, además de comprobar reglas y persistencia.

Los pasos del PCK y la modificación de las dos clases Kotlin son específicos de esta rama. Aplicar sus commits en orden y verificar la lista `Arcade3DGame` si otra rama incorpora juegos simultáneamente. Las herramientas de importación y el directorio `app/build/generated` deben ejecutarse aparte en cada clon.

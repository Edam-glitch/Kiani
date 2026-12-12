# Accesibilidad y rendimiento · Fase 2

## Decisiones de presentación

- Se aplica el tema del anfitrión. Se reutilizan colores semánticos, formas y tipografía de `MentiTheme`, incluidos modo oscuro, alto contraste y Lexend. El diseño usa una columna desplazable de hasta 560 dp, márgenes de 20 dp, áreas seguras y alturas mínimas. Los textos admiten varias líneas y las fichas se redistribuyen en filas.
- El título identifica el panel y el número de actividad. La nueva actividad, los problemas y las ideas de práctica incluyen avisos semánticos de prioridad moderada. Los controles de pausa, lectura, detención e ideas tienen nombre accesible.
- Las opciones únicas forman un grupo de botones de radio. Las múltiples son casillas. Cada fila es un solo control de al menos 56 dp, con icono marcado, borde y texto en negrita cuando se selecciona. Los desplegables indican «Abierto» o «Cerrado». Las acciones secundarias y los iconos interactivos tienen al menos 48 dp.
- El enunciado completo contiene las cantidades de las fichas. El avatar, los iconos decorativos y las fichas redundantes no duplican el contenido para TalkBack. No hay acciones que exijan arrastrar, mantener pulsado o responder a tiempo.
- El anfitrión puede proporcionar `ActivityReader`. Se lee por solicitud el tema, enunciado, instrucción y opciones numeradas en el orden visible. El lector se detiene al retirar la actividad de la composición o al pedirlo. El contrato excluye selección, clave y perfil. La prueba usa un doble que guarda el texto en memoria. Sin lector no aparece el control. Antes de conectar síntesis local hay que comprobar disponibilidad de voz sin red, autorización, pausa en segundo plano, pronunciación de números y el efecto de escuchar en tareas de lectura.
- `reduceMotion` vale `true` por defecto. Se muestra un instante del gesto de Mochi. Solo se solicita movimiento en bienvenida y pausa si se permite y el criterio compartido de gráficos ligeros no está activo. El mensaje de texto no depende de la animación. Falta comprobar la configuración real del dispositivo y el consumo del renderizador compartido.
- Un reto visible, una idea por página y un desplegable activo limitan el contenido simultáneo. Los cálculos del perfil trabajan con un máximo de doce turnos. No hay carga de archivos multimedia, servicios de IA o almacenamiento en disco en el controlador. El renderizador usa los componentes que ya incluye la aplicación.

## Comprobaciones reproducibles

[ProfileExperienceTest](../../app/src/test/java/com/example/ui/pedagogy/profile/ProfileExperienceTest.kt) usa Compose en Robolectric API 36. El teclado de prueba solicita foco y activa el inicio con Intro y una casilla con Espacio. Las pruebas verifican selección exclusiva, elección múltiple, lectura simulada, desplazamiento hasta controles, tamaño mínimo de ejemplos y reintento en horizontal.

Se midió el cociente de luminancia relativa de diez pares de colores en doce configuraciones del tema. Se cruzaron modos claro y oscuro, alto contraste activo e inactivo y acentos indigo, emerald y sunset. Los 120 resultados alcanzaron al menos 4,5 a 1. Esta prueba de pares de colores no cubre cada píxel del degradado, todos los indicadores de foco ni la percepción en una pantalla física.

<p>
<img src="evidencias/pausa.png" width="245" alt="Pausa con opciones de reanudar, salir o solicitar cancelación">
<img src="evidencias/texto-grande.png" width="222" alt="Vista desplazada de un ejercicio de lectura con texto ampliado, tema oscuro y alto contraste">
</p>

<img src="evidencias/horizontal.png" width="610" alt="Error recuperable de guardado y botón para reintentar en orientación horizontal">

Las capturas muestran ventanas simuladas de 412 × 915, 320 × 568 y 760 × 360 dp a densidad mdpi. En la pequeña se aplicó escala de la aplicación de 1,35 y de Compose de 1,6. La captura muestra una porción intermedia tras desplazar al enunciado. Las orientaciones se probaron como configuraciones independientes.

## Validación física pendiente

| Prueba en Android | Criterio para activar |
|---|---|
| TalkBack en español y navegación por encabezados | Se anuncia una vez el nuevo turno, las opciones en orden y su estado. Avisos y cambios de pantalla sin pistas de acierto. |
| Tab, Mayús + Tab, teclado direccional, interruptor y Atrás | Foco visible y orden útil de principio a fin. Acceso al cierre sin gestos exclusivos. |
| Fuente y pantalla al máximo, giro durante una selección y ventanas estrechas | Todo texto y acción se puede alcanzar. La rotación preserva el turno y no envía respuestas. |
| Voz local sin Internet y con lector de pantalla | No hay superposición involuntaria, lectura de respuestas privadas ni descarga de voces. Se puede detener siempre. |
| Movimiento reducido y teléfono de gama baja | Sin movimiento obligatorio. Verificar tiempos de fotograma, memoria y fluidez con las ayudas activas y en repeticiones prolongadas. |
| Recuperación integrada | Cierre forzado, reinicio, cambio de cuenta y retorno desde segundo plano mantienen privacidad y estado confirmado. |

La revisión física requiere una compilación y dispositivos autorizados en una fase posterior. No se declara conformidad de accesibilidad.

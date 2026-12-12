# Arquitectura de presentación · Fase 2

Código [bf2c2a4](https://github.com/Edam-glitch/Kiani/commit/bf2c2a4b938458c7a7b1560931f86615303f397d) sobre el [núcleo P1](README.md). Todo el código nuevo de producción está en [ui/pedagogy/profile](../../app/src/main/java/com/example/ui/pedagogy/profile/). El núcleo de dominio y la ruta de registro permanecen intactos.

## Responsabilidades

| Archivo | Contrato |
|---|---|
| [ProfileSession.kt](../../app/src/main/java/com/example/ui/pedagogy/profile/ProfileSession.kt) | `ProfileSession`, `ProfilePage`, `ProfileFrame`, eventos, errores y almacenamiento atómico en memoria. Kotlin y StateFlow. |
| [ProfileContent.kt](../../app/src/main/java/com/example/ui/pedagogy/profile/ProfileContent.kt) | Proyecciones de solo lectura `ActivityCard` y `StudentReport`. Edición visual E1, equivalencia de alternativas, razones y repaso. |
| [ProfileExperience.kt](../../app/src/main/java/com/example/ui/pedagogy/profile/ProfileExperience.kt) | Entrada Compose, control de Atrás, bienvenida, pausa, descarte, cierre, problemas y contrato `ActivityReader`. |
| [ProfileQuestions.kt](../../app/src/main/java/com/example/ui/pedagogy/profile/ProfileQuestions.kt) | Selección, lectura opcional, fichas de datos y patrones, acciones de confirmar, limpiar y pasar. |
| [ProfileResults.kt](../../app/src/main/java/com/example/ui/pedagogy/profile/ProfileResults.kt) | Secciones desplegables, ideas paginadas con motivo, ejemplos resueltos y comparación privada. |
| [MochiGuide.kt](../../app/src/main/java/com/example/ui/pedagogy/profile/MochiGuide.kt) | Siete estados expresivos de una muestra de Mochi. El mensaje conserva la información sin depender del dibujo. |

## Flujo y transiciones

`ProfileExperience` observa `session.frames`. Cada representación tiene identidad propia. Una acción entrega a `send` la instancia de `ProfileFrame` capturada al renderizar. El controlador serializa las llamadas y descarta cualquier acción de un estado obsoleto, incluso cuando ambos estados tienen textos iguales. Las colecciones publicadas son copias de solo lectura. El controlador conserva la selección provisional fuera del registro. El cambio de actividad restablece el desplazamiento, cambiar una selección mantiene la misma pantalla.

| Estado | Evento admitido | Resultado |
|---|---|---|
| Apertura | Leer y validar los tres campos | Sin datos abre `Welcome`. Un borrador válido tiene prioridad y abre `Pause`. Solo perfil abre `Result`. |
| `Welcome` | `START` | Guarda el primer checkpoint vacío y presenta la actividad de preferencias. |
| `Question` | `Choose(id)`, `CLEAR` | Sustituye una opción o alterna una casilla. Se ignoran índices ajenos. No hay escritura. |
| `Question` | `SUBMIT` con selección o `SKIP` sin ella | P1 valida turno, ID y opciones. Tras confirmar la escritura aparece la siguiente actividad o `Finish`. |
| `Question` o `Finish` | `PAUSE` o Atrás | `Pause` informa del próximo turno o del cierre por confirmar. |
| `Pause` | `RESUME` | Reproduce el checkpoint. Una selección sin confirmar sobrevive en la misma instancia. |
| `Pause` o `Finish` | `CANCEL` | `Discard` solicita confirmar o seguir. |
| `Discard` | `RESUME` o Atrás, `DISCARD` | Volver conserva el intento. Descartar borra solo el borrador y recupera el resultado previo o la bienvenida. |
| `Finish` | `FINISH` | Con respuestas, mueve el resultado vigente a anterior y el borrador a vigente en un paso. Ante omisión total solo elimina el borrador. |
| `Result` | `REPEAT` | `ProfileEngine.repeat` inicia el siguiente intento sin borrar resultados. Deshabilitado si se agota el contador. |
| `Problem` | `RETRY` | Reintenta el guardado pendiente o vuelve a leer según el error. |
| Cualquier estado abierto | Salida o `detach()` | Invalida la instancia, suelta el almacén y vacía los datos del controlador. `Closed` ya no admite eventos. |

La salida solicitada desde Compose llama una vez a `onExit` si el estado aún está vigente. El anfitrión puede descartar una instancia al cambiar de cuenta sin disparar navegación. Atrás desde bienvenida, pausa, problema o resultado sale del componente. Si hay un error de guardado, salir descarta la operación pendiente en RAM. Solo el almacén permite saber si la escritura llegó a efectuarse.

## Versión, cálculo y privacidad

El [contrato original](README.md) prescribe el orden P1. E1 conserva ese orden dentro del núcleo, el ID completo de la pregunta y la lista de índices canónicos. Solo cambia el orden **visible** de seis retos. `Option.id` mapea cada fila al índice P1. La lectura recorre las filas visibles. El controlador nunca envía la posición de pantalla. Los textos de once preguntas y nueve alternativas incorrectas se ajustan al presentar. La prueba de auditoría exige una permutación completa y la misma respuesta correcta para cada reto.

El adaptador de E1 interpreta el sufijo del ID de reto P1. Una revisión del formato requiere actualizar el adaptador y las pruebas. El checkpoint P1 permite reproducir las decisiones del motor, pero no distingue ediciones de redacción. Antes de mezclar ediciones en un almacenamiento real se debe registrar la edición de presentación en el contenedor anfitrión y retener su proyector. No inferir qué distractor textual se vio en versiones antiguas.

Cada turno surge de `ProfileEngine.resume`. La UI de diagnóstico recibe únicamente la tarjeta actual, sin clave, explicaciones, sugerencias parciales ni tiempos. Después de confirmar, `report` reconstruye las preguntas respondidas desde sus prefijos para mostrar el repaso. El máximo de doce pasos acota esta operación. Las recomendaciones conservan la prioridad del núcleo y después permiten consultar las demás. Se reutilizan las quince estrategias ya declaradas. No se ejecutan nuevas metodologías.

## Atomicidad y fallos

`ProfileSessionStore.read()` entrega `SessionRecord(revision, draft, finished, previous)`. Los tres últimos valores son textos P1 opcionales. `replace(expectedRevision, next)` verifica y cambia el registro completo en una operación indivisible. La revisión sube exactamente una unidad. `MemoryProfileStore` sincroniza lectura y reemplazo. Este contrato inmediato solo admite operaciones de memoria. [Integración futura](CONTRATO-INTEGRACION.md).

- `READ` conserva los datos ante una excepción de lectura. `SAVE` conserva el candidato exacto ante una excepción de escritura. Un reintento usa el mismo contenido y revisión esperada.
- Si la revisión ya avanzó, se compara el registro completo. La igualdad confirma una escritura cuya respuesta se perdió. Un contenido distinto produce `CHANGED` y obliga a releer el registro vigente.
- `INCOMPATIBLE` bloquea datos inválidos, versión desconocida, nivel distinto, resultados incompletos, orden imposible de intentos o revisión agotada. No se sobrescribe ni se reconvierte el dato.
- Solo una instancia del almacén retenida por el anfitrión puede sobrevivir al cierre del controlador en este ensayo. Al morir el proceso se pierde la RAM. Ni la validación de ruta ni la revisión autentican a una persona. El anfitrión deberá aislar cuentas y evitar registros de depuración de estados, respuestas o perfiles.

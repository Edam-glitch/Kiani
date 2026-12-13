# Paso 3 · Aprender con Mochi

**Code 2 · Fase 2 · 12 de diciembre de 2026.** Componentes independientes para la revisión de dirección visual y pedagógica. El acceso clásico sigue intacto. [Arquitectura](ARQUITECTURA-PRESENTACION.md) · [Accesibilidad](ACCESIBILIDAD.md) · [Integración](CONTRATO-INTEGRACION.md) · [Pruebas e inventario](PRUEBAS-FASE-2.md).

## Del primer saludo a la práctica

Mochi presenta el propósito con una pregunta, «¿Cómo te gusta aprender?». El estudiante puede salir, explorar a su ritmo o pasar cualquier actividad. La bienvenida anticipa entre 11 y 12 actividades. Después se muestra solo el número actual. La pausa, el cierre, la práctica y la consulta de resultados quedan fuera de ese conteo.

<p>
<img src="evidencias/bienvenida.png" width="240" alt="Mochi presenta la duración y las opciones para empezar o salir">
<img src="evidencias/preferencias.png" width="240" alt="Se eligieron lectura y ejemplos en la actividad sobre la huerta">
<img src="evidencias/datos.png" width="240" alt="Reto de la ciclovía con cantidades en el texto y en fichas y cuatro opciones">
</p>

Capturas de Compose con Robolectric y datos ficticios. El botón de lectura aparece en la prueba que inyecta un lector simulado. [Condiciones de captura](PRUEBAS-FASE-2.md).

| Actividad visible | Experiencia | Evidencia |
|---|---|---|
| 1 y 7 | Explorar una huerta y participar en una feria de ciencias. Casillas de selección múltiple. | Formato y participación declarados. |
| 4 y 10 | Recordar una sesión de estudio y qué hacer cuando algo cuesta. También admiten varias elecciones. | Planificación, repaso, estrategias, verificación, reconocimiento de dificultad, ayuda y persistencia. |
| 2, 3, 5 y 6 | Lectura, matemáticas, razonamiento lógico y datos. | Una alternativa por reto. La adaptación la decide P1. |
| 8, 9 y 11 | Secuencias, aplicación de reglas y situaciones cotidianas. | Los datos de las fichas también aparecen en el enunciado. |
| 12, solo si P1 la propone | Otro contexto del primer reto con error, con igual concepto y dificultad. | Distingue resultados mixtos de una dificultad repetida. Pasar sigue siendo válido. |

Elegir permite cambiar de opinión antes de continuar. «Quitar selección» vuelve a habilitar «Pasar esta pregunta». Pasar deja evidencia pendiente. Mochi acompaña sin revelar soluciones, calificar ni cambiar de estado según el acierto. Tampoco hay reloj, recompensa, clasificación pública o penalización.

### Pausa, cierre y reevaluación

- «Pausar» o Atrás durante un reto permite reanudar, salir por ahora o pedir la cancelación. Descartar exige confirmación. La memoria conserva únicamente las respuestas confirmadas al recrear la sesión con el mismo almacén.
- Al terminar, el estudiante puede confirmar, pausar o cancelar. Si pasó todo, el cierre conserva el perfil anterior. El diagnóstico inicial y el repaso están separados.
- «Tu perfil educativo» abre con un ejemplo y ofrece seis secciones desplegables. Distinguen preferencias, conocimientos previos observados, comprensión y desempeño, hábitos, reflexión y búsqueda de apoyo, y evidencia pendiente. Una respuesta correcta acredita solo un ejemplo.
- «Ideas para practicar» muestra una propuesta a la vez. «¿Por qué esta idea?» revela el motivo y las actividades de origen. Con solo una preferencia visual se puede proponer un mapa, mientras las siete habilidades siguen por explorar. «Repasar con ejemplos» explica retos ya respondidos sin cambiar el perfil. Las omisiones siguen sin solución revelada.
- «Hacer otro recorrido» abre un intento opcional. El resultado previo se conserva hasta confirmar el nuevo. La comparación privada aplica los filtros de [P1](BANCO.md). Solo describe tareas de igual dificultad con ejemplos distintos y una respuesta por habilidad en cada intento, además de cambios declarados en apartados contestados en ambos. No estima progreso, inteligencia ni rasgos de personalidad.

<p>
<img src="evidencias/perfil.png" width="240" alt="Resumen, seis secciones plegadas y una primera sugerencia">
<img src="evidencias/motivo.png" width="240" alt="Recomendación de recuperación activa con motivo y números de actividad">
<img src="evidencias/comparacion.png" width="240" alt="Comparación privada limitada a cuatro habilidades comparables">
</p>

## Mochi y la interfaz clásica

La presentación toma colores, formas, escalado y tipografía de `MentiTheme`. Usa Material 3 y el `PetAvatarView` existente. La figura es una muestra de etapa bebé, sin vínculo con el nombre, estado, nacimiento o saldo de una cuenta. Las asociaciones de gestos son provisionales. La dirección visual conserva la decisión final. No se añadieron dibujos, voces, dependencias ni animaciones.

| Momento | Clip disponible | Ejemplo de acompañamiento |
|---|---|---|
| Bienvenida | `v2_emote_01` | «¡Hola! Soy Mochi». |
| Curiosidad | `v2_emote_02` | «Me interesa tu punto de vista». |
| Pensamiento | `v2_emote_19` | «Tómate el tiempo que quieras para pensar». |
| Motivación | `v2_emote_01` | «Vamos a tu ritmo. Si quieres, puedes pasar». |
| Celebración | `v2_emote_17` | Reconoce un ejemplo al confirmar o agradece lo compartido. |
| Apoyo | `v2_emote_04` | «Este contratiempo no cambia lo que sabes». |
| Descanso | `v2_emote_19` | «Aquí te espero. Tú decides cuándo seguir». |

## Segunda revisión de contenido · Edición de presentación E1

Se cotejaron los 105 retos de la [matriz original](BANCO.md) con sus claves, distractores, explicaciones y dificultad dentro de cada familia. La revisión de Code 2 es independiente de la lógica de puntuación. Falta una revisión docente externa. Se conservaron los 35 objetivos con tres variantes, las 24 preguntas heredadas y las 12 posiciones heredadas. La revisión detectó problemas de presentación. No se justificó ampliar el banco ni importar material de MPAK 2.0.

| IDs de P1 | Hallazgo y ajuste en [ProfileContent.kt](../../app/src/main/java/com/example/ui/pedagogy/profile/ProfileContent.kt) |
|---|---|
| `READING-0-0`, `READING-4-1` | Se explicita la secuencia de lluvia y canasto para el primer nivel. Se concretan las predicciones de dos hipótesis en un ensayo para evitar una discusión sobre probabilidades sin datos. |
| `LOGIC-4-1`, `PATTERN-4-2` | Se delimita el conjunto de estaciones y se ordenan los dos cambios del inventario antes de preguntar por la cantidad estable. |
| `MATH-1-1`, `SITUATION-0-2`, `APPLICATION-0-2` | Se aclara «materas» con «macetas» y se acorta la instrucción de la plaza. El escenario no exige disponer de esos materiales. |
| `DATA-2-0`, `DATA-3-2` | Se precisa la proporción de puntualidad. La mediana recibe datos ordenados en texto y fichas como en las otras dos variantes. Así se reduce la carga extra de ordenar. |
| `SITUATION-2-0`, `SITUATION-3-2` | Se precisan la salida simultánea de los buses y la compra en un solo local. Los costos dados bastan para resolver el caso. |
| `DATA-4-0`, `DATA-4-1`, `DATA-4-2` | Se sustituyen nueve distractores poco pertinentes por alternativas sobre comparación de cursos, cobertura de una encuesta y conteo de tráfico. La clave conserva su significado e índice. |
| `DATA-2-0`, `PATTERN-1-0`, `PATTERN-2-0`, `APPLICATION-0-0`, `SITUATION-0-1`, `SITUATION-3-1` | Se rota el orden visible de alternativas para reducir rachas. El identificador de la opción sigue siendo su índice en P1. |

Se revisaron contexto, vocabulario, longitud y equivalencia textual de las 24 secuencias visuales. Las tareas reutilizan el concepto dentro de un nivel de forma intencional. El recorrido evita repetir el mismo ítem en la comprobación. Los nueve niveles comparten algunos escenarios. No se exige conocer tarifas reales, marcas ni lugares específicos. Una ilustración de biblioteca o feria tampoco garantiza familiaridad para toda la población. Queda por contrastar con docentes la pertinencia urbana y rural, la carga lectora, las alternativas plausibles y la dificultad entre formas, especialmente en primaria y en niveles de entrada amplios.

En 3.456 recorridos sintéticos se observaron 144 con cuatro claves consecutivas en la misma posición antes de aplicar E1 y cero después. Se contaron solo actividades objetivas. Esto describe la muestra ensayada y no asegura aleatoriedad, validez psicométrica ni eliminación total de sesgos. [Método y límites](PRUEBAS-FASE-2.md).

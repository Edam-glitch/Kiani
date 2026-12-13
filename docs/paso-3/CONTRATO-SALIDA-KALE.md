# Salida del perfil educativo para un futuro consumidor local

[LearningProfileOutput.kt](../../app/src/main/java/com/example/domain/pedagogy/profile/LearningProfileOutput.kt) · [Ejemplos ejecutables](../../app/src/test/java/com/example/domain/pedagogy/profile/LearningProfileOutputTest.kt)

La entrada pública es `session.confirmedOutput(frame, requests)`. Solo entrega una proyección nueva cuando el marco aún es el visible y muestra un resultado confirmado. Durante una reevaluación el resultado anterior permanece en el almacén y se puede recuperar al cancelar. No se muestran soluciones anteriores dentro del test. Desechar cualquier proyección al cambiar de titular. El llamador no debe conservarla como historia ni registrarla en logs.

| Dato | Alcance pedagógico |
|---|---|
| `preferences` | Formatos y participación declarados. Elegir audio no prueba comprensión auditiva. |
| `studyHabits`, `selfRegulation` | Planificación, repaso y estrategias, separados de verificación, reconocimiento de dudas, pedir ayuda y persistencia. Son declaraciones. |
| `requests` | Conjunto opcional y efímero de pasos breves, lectura en voz alta, más ejemplos o presentación tranquila. Solo por solicitud expresa. Vacío por defecto. No se deduce de hábitos, nivel, errores ni condiciones médicas. |
| `evidence`, `demonstrated`, `priorKnowledge` | Habilidad, concepto, dificultad del ejercicio, desempeño y actividad de origen desde 1. La lectura resuelta evidencia comprensión de ese ejemplo. |
| `toReview`, `signals`, `insufficient` | Respuestas por revisar, señales por habilidad y casos sin evidencia o con resultados mixtos. Una omisión no figura como error. Incluso una respuesta acertada aislada requiere verificación posterior. |
| `practice` | Estrategias del catálogo existente, acción, razón y actividades que la sustentan. Ninguna preferencia elimina una práctica útil. |
| `changes` | Solo dos resultados confirmados de la misma persona y nivel. Se comparan tareas distintas de igual dificultad con una respuesta por habilidad. Los cambios declarados exigen selección en ambas ocasiones. No hay nota global. |

Cada consulta se puede volver a calcular con nuevas evidencias o apoyos. La salida omite identidad, grado, edad, tiempo, alternativas, textos privados, claves correctas y checkpoint. No implica autorización de transferencia. Un número de actividad vale únicamente dentro del recorrido consultado.

## Nueve ejemplos ficticios reproducibles

La prueba `nineExamplesAndBothLessonSourcesRespectEvidenceScope` recorre esta tabla. En cada caso el primer ejemplo de la habilidad indicada se resuelve en el segundo contexto después de un error. Las otras seis habilidades tienen un acierto cada una. Las nueve personas ficticias declaran planificación, verificación, identificación de dudas y búsqueda de ayuda. Ninguna pidió un apoyo adicional. La tabla describe datos de prueba, sin generalizarlos a esos niveles.

| Clave de nivel | Preferencia | Evidencia mixta, pendiente de otro ejemplo |
|---|---|---|
| primaria | Dibujo o mapa | Lectura |
| secundaria | Leer a mi ritmo | Matemáticas |
| decimo | Audio | Lógica |
| undecimo | Ejemplo práctico | Datos |
| tecnico | Historia o manga | Patrones |
| universitario | Dibujo o mapa | Aplicación |
| posgrado | Leer a mi ritmo | Situaciones |
| autodidacta | Audio | Lectura |
| otro | Ejemplo práctico | Matemáticas |

## Dos mecanismos, una vista local por habilidad

```kotlin
val output = session.confirmedOutput(frame, setOf(RequestedSupport.SHORT_STEPS))
val prepared = output?.forLesson(LessonSource.PRELOADED, Skill.MATH)
val requested = output?.forLesson(LessonSource.ON_REQUEST, Skill.MATH)
```

`LessonBrief` contiene origen, habilidad consultada, preferencias, apoyos solicitados, observaciones y señal de esa habilidad. Incluye solo recomendaciones sustentadas íntegramente por ese conjunto de actividades. Se excluyen historial, otras habilidades y hábitos. Sin observaciones se recibe `UNSEEN` y una lista de evidencia vacía. El consumidor debe distinguirlo de dificultad repetida.

| Uso futuro | Origen y foco de ejemplo | Cómo aprovechar la vista local |
|---|---|---|
| Clase precargada | PRELOADED · DATA | Presentar tabla y texto accesible si prefiere mapas. Si hay resultados mixtos, comparar dos tablas. |
| Clase solicitada libremente | ON_REQUEST · APPLICATION | Ofrecer un caso cotidiano cuando el estudiante elige ejemplos. Si no hay evidencia, preguntar qué conoce. |
| Explicación escolar | ON_REQUEST · READING | Partir de un párrafo y pedir la frase de apoyo. Admitir una explicación oral solicitada. |
| Fotografía de apuntes | ON_REQUEST · DATA | Si en el futuro se autoriza tratar la imagen, usar la señal de interpretación para orientar una explicación breve. El contrato no recibe la foto ni extrae texto. |
| Ejercicio matemático | PRELOADED u ON_REQUEST · MATH | Ante dos intentos con dificultad, ofrecer un ejemplo guiado y después otro autónomo. |
| Lección universitaria | PRELOADED u ON_REQUEST · LOGIC | Ante un acierto, explorar una condición distinta sin atribuir dominio de la asignatura. |
| Conocimientos para la vida | PRELOADED · SITUATION | Comparar dos planes de transporte con datos incluidos y dividir en pasos si se pidió. |

Estos son ejemplos de uso futuro. El módulo no contiene KALE, generadores, instrucciones para proveedores, OCR, recursos multimedia ni llamadas de red. El apoyo voluntario es un parámetro de consulta. Falta acordar cómo recogerlo en el anfitrión con consentimiento y sin añadir turnos al diagnóstico.

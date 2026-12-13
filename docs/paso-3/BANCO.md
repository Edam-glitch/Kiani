# Banco P1 y criterios pedagógicos

## Qué se observa

El recorrido parte de la [auditoría de diagnóstico](../auditoria-paso-3-test-educativo.md). Las preguntas son originales y usan español de Colombia, situaciones de biblioteca, huerta, ciclovía, bazar, vereda, transporte y estudio. En esta versión se puede responder sin adquirir materiales, compartir datos privados o conocer una marca. Los problemas de costos incluyen las cifras necesarias. El material de referencia para la autorregulación y la recuperación está en la auditoría previa. No se han incorporado inventarios de personalidad, escalas clínicas ni ítems externos.

| Evidencia | Recogida | Uso permitido |
|---|---|---|
| Preferencias | Dos selecciones múltiples opcionales con cinco alternativas cada una | Probar formatos y participación elegidos. |
| Desempeño | Siete tareas con clave y, ante un error, una comprobación | Elegir apoyos, observar conocimientos previos en tareas concretas y explorar transferencia. |
| Hábitos | Dos selecciones múltiples opcionales con cuatro y tres alternativas | Proponer estrategias de estudio a partir de lo que la persona dice hacer. |

La persona puede elegir dibujo, lectura, audio, ejemplo, historia o manga, exploración, experimentación, problemas, colaboración o autonomía. Las preguntas sobre hábitos cubren planear, repasar, verificar, explicar sin apuntes, reconocer dificultades, pedir ayuda y persistir con pausas. No elegir algo no equivale a carencia. No se registra tiempo de respuesta.

## Auditoría de contenido

[ChallengeBank.kt](../../app/src/main/java/com/example/domain/pedagogy/profile/ChallengeBank.kt) contiene 35 objetivos, con tres situaciones por objetivo. Cada reto incluye pregunta, cuatro opciones, clave y explicación. Los textos y claves se revisaron contra la matriz de [ChallengeBankTest.kt](../../app/src/test/java/com/example/domain/pedagogy/profile/ChallengeBankTest.kt). El nivel expresa complejidad de la actividad. No es una nota del estudiante.

| Habilidad | 0 | 1 | 2 | 3 | 4 |
|---|---|---|---|---|---|
| Lectura | Hechos | Avisos | Hecho e hipótesis | Condiciones | Alcance |
| Matemáticas | Suma y resta | Grupos iguales | Fracciones | Porcentajes sucesivos | Media ponderada |
| Lógica | Descarte | Orden | Condición necesaria | Dos premisas | Contraejemplos |
| Datos | Cantidades | Diferencias | Proporciones | Mediana | Límites de una muestra |
| Patrones | Ciclos | Cambio constante | Reglas alternadas | Recurrencia | Equilibrio |
| Aplicación | Señales | Proporción directa | Escalas y razones | Costos fijos y variables | Filtros sucesivos |
| Situaciones | Faltantes | Horarios | Capacidad mínima | Costos | Tareas simultáneas |

En las 105 tareas se comprobaron claves textuales, posiciones, unicidad del enunciado normalizado y de las opciones, explicaciones presentes y límites de longitud. Las claves ocupan las cuatro posiciones 25, 27, 27 y 26 veces. Cada enunciado tiene hasta 35 palabras y 260 caracteres, cada alternativa hasta 16 palabras y 120 caracteres. Veinticuatro retos de datos y patrones ofrecen secuencias visuales equivalentes al texto. Se usan nombres y números legibles sin depender del color.

Se preserva `DiagnosticQuestionQuality`. Su contrato heredado exige cuatro etiquetas de enfoque distintas por pregunta. P1 no asigna una metodología a cada distractor y comprueba directamente las restricciones pertinentes. Las selecciones subjetivas carecen de clave.

Las 24 preguntas originales y sus 12 posiciones permanecen intactas. Se verificaron ambas variantes y sus opciones contra las claves heredadas. La ruta local habitual sigue terminando tras 11 respuestas. Las tres preguntas subjetivas antiguas y los ocho enfoques no se transforman en competencias ni se homologan con las quince estrategias.

Se conservan `DiagnosticBankLab`, `MangaDiagnosticReader` y la [documentación de MPAK 2.0](../diagnostic-bank-integration.md). El directorio de recursos de diagnóstico de esta base contiene el README. El ZIP documentado de 96 actividades no se incluyó ni se usó como fuente. No se adjudican licencias ni validaciones a ese contenido.

## Secuencia y adaptación

Los turnos 0, 3, 6 y 9 recogen formato, estudio, participación y apoyo. Los demás presentan lectura, matemáticas, lógica, datos, patrones, aplicación y situaciones, en ese orden. El primer error objetivo abre un único turno adicional al final, con otro ejemplo del mismo concepto y dificultad. Si se pasa un reto, no se cuenta como error ni se fuerza su repetición. El test termina tras 11 o 12 interacciones. Una persona puede salir antes y conservar el prefijo.

| Clave de nivel | Inicio | Intervalo |
|---|---:|---|
| primaria | 0 | 0–1 |
| secundaria | 1 | 0–2 |
| decimo | 2 | 1–3 |
| undecimo, tecnico | 3 | 1–4 |
| universitario | 3 | 2–4 |
| posgrado | 4 | 2–4 |
| autodidacta, otro | 1 | 0–4 |

Cada familia parte del nivel de entrada. Lectura, lógica y situaciones comparten el ajuste de razonamiento verbal. Matemáticas, patrones y aplicación comparten el ajuste cuantitativo. Datos tiene entrada independiente. Un acierto sube un peldaño, un error baja uno y pasar conserva el actual, siempre dentro del intervalo. Las familias solo orientan la selección. Las observaciones y recomendaciones se conservan por habilidad. El ajuste y los umbrales son decisiones de diseño pendientes de calibrar con docentes y estudiantes. Un acierto aislado puede deberse al azar.

En décimo, por ejemplo, un error de lectura en el nivel 2 lleva lógica al nivel 1. Matemáticas se mantiene en 2. Si se acierta el segundo caso de lectura al final, el perfil conserva evidencia mixta y propone comparar ambos casos. Dos errores apuntan a probar apoyo graduado. Siete aciertos bastan para cerrar la exploración inicial. Las lagunas se informan incluso al llegar al límite.

La forma primaria es el intento módulo tres. La verificación usa la forma anterior del ciclo. La siguiente ronda primaria evita las dos formas de la ronda precedente. Repetir una verificación puede reutilizar un contexto anterior. Tras tres intentos vuelve a empezar el ciclo. No inferir retención diferida sin control de exposición, intervalo y tareas equivalentes.

## De evidencia a recomendación

Se usa el enum `PedagogicalStrategy` de `AdaptivePedagogyEngine` sin cambiar sus reglas ni ejecutar el paso 5.

| Indicio | Estrategias que se pueden probar |
|---|---|
| Cualquier reto respondido | Recuperación activa y repetición espaciada. |
| Lectura o lógica resuelta | Método socrático y constructivismo. |
| Datos o patrones resueltos | Cognitivismo y constructivismo. |
| Aplicación o matemáticas resueltas | Experiencia de Kolb y aprendizaje significativo de Ausubel. |
| Situación resuelta | Aprendizaje basado en problemas y en proyectos. |
| Error inicial | Conductismo con retroalimentación breve y gestión de la carga cognitiva. |
| Dificultad repetida | Apoyo sociocultural de Vygotsky, carga cognitiva y aprendizaje por dominio. |
| Resultados mixtos | Metacognición y método socrático. |
| Interés por explorar | Gamificación opcional sin premios económicos ni presión por tiempo. |

Cada preferencia y hábito declarado añade una actividad concreta con su evidencia. Nunca retira prácticas por preferencia. El perfil guarda señales revisables y aspectos sin evaluar. Las parejas comparables requieren un único intento observado por habilidad en cada recorrido, igual nivel y dificultad, situaciones distintas y dos respuestas efectivas. Los cambios de preferencias o hábitos requieren selecciones en ambos formularios correspondientes. Omitir un formulario no señala un retroceso.

## Límites de uso

La auditoría es técnica y de contenido. Quedan pendientes contraste docente por grado, control de ambigüedad y sesgos de lenguaje, revisión de distracciones y análisis de dificultad real. No se ha demostrado equivalencia estadística de las formas ni validez psicométrica. Leer en pantalla, escuchar una narración o recibir ayuda puede modificar lo observado en lectura. Al integrar esos apoyos habrá que distinguirlos antes de interpretar resultados. Ninguna recomendación prueba causalidad, mide inteligencia ni asigna un estilo fijo.

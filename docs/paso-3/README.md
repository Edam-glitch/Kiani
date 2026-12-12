# Paso 3 · Núcleo local del perfil educativo

Code 2 · 12 de diciembre de 2026 · Rama `codex/kiani-paso-3-perfil-educativo`
Base de Code Prime [c1763731](https://github.com/Edam-glitch/Kiani/commit/c17637316e78d040b34fd617df1f8d233753e8aa)

**Estado** — Núcleo Kotlin independiente. El flujo Android instalado sigue utilizando el diagnóstico anterior. El paso 3 continúa abierto. Pasos 1 y 2 certificados, 10 restantes. El paso 2.5 corresponde a Code Prime.

- [Banco, reglas pedagógicas y límites](BANCO.md)
- [Pruebas, inventario y reproducción](VERIFICACION.md)
- [Plan maestro](../VISION-RECTORA-KIANI.md) y [auditoría previa](../auditoria-paso-3-test-educativo.md)
- [Código](../../app/src/main/java/com/example/domain/pedagogy/profile/) y [pruebas](../../app/src/test/java/com/example/domain/pedagogy/profile/)

## Contrato de consumo

La entrada es una clave de `EducationLevels`. La versión 1 no recibe nombre, edad, identificador de cuenta, ubicación, texto libre, tiempo, saldos ni datos de red. No se añaden dependencias. No hay efectos secundarios, escritura, sincronización, uso de IA ni consumo de tokens. La preparación del entorno de compilación sí requiere dependencias locales.

Ejemplo de una primera interacción con un estudiante ficticio. Las posiciones y los índices empiezan en cero.

```kotlin
val start = ProfileCheckpoint(grade = "decimo")
val first = requireNotNull(ProfileEngine.resume(start).next)
val answered = ProfileEngine.submit(start, Response(
    step = start.responses.size,
    promptId = first.id,
    selections = listOf(0, 4)
))
val payload = CheckpointCodec.encode(answered)
val restored = CheckpointCodec.decode(payload)
val state = ProfileEngine.resume(restored)
check(state.next?.dimension == Dimension.CHALLENGE)
check(state.profile.observations.isEmpty())
```

1. Invocar `resume` al abrir, recuperar o reintentar. Mostrar solo `next` durante el recorrido. El prompt no contiene la clave. No exponer observaciones, ayudas ni explicaciones del perfil parcial antes de terminar, para no inducir la comprobación.
2. Presentar todas las opciones en su orden original. Enviar el identificador recibido y el índice del turno. Cada reto acepta una selección. Las preguntas personales permiten varias. Una lista vacía significa pasar voluntariamente. Cerrar o interrumpir no envía una lista vacía.
3. `submit` valida por reproducción completa. Devuelve un checkpoint nuevo. Una entrada no válida produce `IllegalArgumentException`. El consumidor conserva el último estado válido, evita envíos simultáneos y solo avanza tras confirmar un guardado atómico. No registrar el contenido de la respuesta ni el payload en logs.
4. `next == null` indica finalización. `COVERED` expresa cobertura inicial con siete aciertos. `LIMIT` expresa cierre prudente tras completar la ruta con errores u omisiones. Ninguno acredita dominio. Usar `summary` y hasta tres `highlights` antes de ofrecer más detalles.
5. `repeat(completed)` devuelve un intento vacío con el mismo nivel y un contador mayor. Mantener por separado el último perfil finalizado hasta confirmar el nuevo. La comparación requiere dos intentos de la misma persona y nivel, en orden ascendente. El llamador debe garantizar la identidad y el orden. No comparar cuentas, ni trasladar automáticamente evidencias entre niveles.

## Datos y recuperación

| Contrato | Uso previsto |
|---|---|
| `Prompt` | Texto completo, dimensión, instrucción, formato, selección máxima, opciones y secuencia visual opcional. |
| `Response` | Turno, ID cerrado de la versión, nivel e intento, e índices elegidos. |
| `ProfileCheckpoint` | Nivel, intento, respuestas y versión. Se rechazan rutas imposibles, preguntas de otro intento, duplicados y opciones fuera de rango. |
| `CheckpointCodec` | Representación canónica local con cabecera P1, contador de respuestas y pares de pregunta y selección. Límite de entrada de 1.024 caracteres. Comprueba la ruta y la representación canónica. |
| `EducationalProfile` | Preferencias y hábitos con turno de origen. Evidencias por habilidad, concepto, dificultad e ítem. Aciertos, aspectos por practicar, incertidumbre y próximos pasos. |
| `Suggestion` | Conjunto de estrategias del enum existente, turnos de evidencia, razón en español y actividad propuesta. |
| `ProfileChanges` | Pares de observaciones comparables y cambios en declaraciones voluntarias. No calcula una nota de progreso. |

El transporte contiene datos educativos sensibles. La validación estructural no autentica el origen ni impide que se reemplace una selección por otra opción válida. No incluye cifrado, almacenamiento ni vínculo de cuenta. Para publicar hará falta un contenedor autorizado con aislamiento por perfil, protección de integridad, control de concurrencia y tratamiento de datos de menores. Conservar el orden de alternativas, claves, reglas y formularios de P1. Para cambios incompatibles, versionar y conservar el lector anterior.

**Continuidad histórica.** Para una sesión guardada como `List<DiagnosticAnswerRecord>`, usar `LegacyDiagnostic.resume(grade, answers, excluded)`. Valida con `LocalDiagnosticQuestions.validCheckpoint`, delega en `DynamicDiagnosticController` y conserva el selector y el resultado de `LocalLearningRecommendation`. El estado `Finished.original` pertenece al modelo anterior. No trasladar su confianza heurística a la experiencia nueva. Distinguir el formato por un discriminador de almacenamiento acordado, nunca por un intento de conversión tras un error. No mezclar respuestas antiguas con P1. No borrar el registro ante una incompatibilidad.

## Integración pendiente y responsables

### Con Code Prime

1. Acordar el punto de entrada tras el registro certificado, la activación reversible por versión y el tratamiento de perfiles ya completados o en curso. Conservar identidad, nivel y navegación clásica.
2. Diseñar y autorizar almacenamiento Room para P1, aislamiento por cuenta e intento, actualización transaccional, migraciones, protección de copias y recuperación. No escribir P1 en el campo anterior.
3. Conectar el ViewModel con exclusión de doble envío, restauración tras muerte del proceso y cambio de cuenta, gestión de errores y reemplazo atómico del perfil solo al terminar. Comprobar interrupciones antes y después de guardar y reintentos sin pérdida del perfil anterior.
4. Acordar con el propietario el uso local de evidencias futuras por materia, minimización, conservación y borrado. La sincronización sigue fuera de alcance. No otorgar Koins ni modificar progreso verificado a partir del diagnóstico.

### Con dirección visual

1. Incorporar a Compose selección simple y múltiple, pasar, pausa, reanudación y repetición. Mostrar avance como máximo de 12 interacciones sin prometer una duodécima obligatoria. Probar foco, navegación por teclado, escalado de texto, contraste, TalkBack y lectura en voz alta. Sin cronómetro.
2. Presentar las fichas de `visualSequence` en orden. El texto contiene la misma información. Evitar duplicar la lectura de fichas decorativas. Acordar tarjetas de resultados cortas, motivos y detalle opcional.
3. Antes de habilitar audio, video o manga, validar disponibilidad, versión, licencia, integridad, transcripción y accesibilidad en un catálogo local. `LocalResource` solo describe una referencia. No ejecuta ni autoriza recursos. Ningún reto P1 necesita un archivo multimedia. Conservar el laboratorio y el lector existentes.

### Validación conjunta antes de certificar

Revisión docente y de lenguaje por niveles, pilotaje autorizado, revisión de salvaguardas de menores y sesgos. Pruebas reales del flujo nuevo con registro, Room, ViewModel, Compose, recuperación, accesibilidad, identidad y saldos. Después, con autorización expresa, prueba física de la aplicación completa. No se ha iniciado el paso 4 ni la implementación de metodologías del paso 5.

**Continuar con paso 3** una vez coordinada la integración.

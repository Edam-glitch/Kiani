# AGENTS.md — Protocolo de Coordinación Colaborativa (Kiani)

Repositorio oficial: `Edam-glitch/Kiani`

Este documento define las responsabilidades, límites de edición y contratos técnicos para la colaboración entre los dos agentes que construyen **Kiani**.

---

## 1. División de Roles y Propiedad de Archivos

### Agente A — ChatGPT (Dirección Creativa, UI/UX y Experiencia Visual)
- **Responsabilidad exclusiva:** Identidad visual definitiva, diseño de interfaces, jerarquía tipográfica, paletas de color, micro-interacciones, redacción de copy visual, selección de logo definitivo e integración visual de la mascota mochi.
- **Carpetas bajo propiedad principal:**
  - `app/src/main/java/com/example/ui/screens/**`
  - `app/src/main/java/com/example/ui/theme/**`
  - `app/src/main/java/com/example/ui/components/**`
  - `app/src/main/res/drawable/**` (excepto propuestas nuevas entregadas para revisión)
  - `app/src/main/res/values/strings.xml` (copy de interfaz y branding)
- **Regla:** Los cambios visuales realizados por ChatGPT **NO deben ser rediseñados ni sobrescritos** por el agente técnico sin autorización explícita.

### Agente B — Desarrollador Técnico (IA, Kotlin, Firebase, Rendimiento y Arquitectura)
- **Responsabilidad exclusiva:** Motor pedagógico adaptativo, diagnóstico dinámico, reevaluación continua, orquestación Gemini (Firebase AI Logic), sincronización resiliente con Firestore, reglas de seguridad, recuperación de sesiones, protección de datos personales, lógica interna + sistema de animaciones de la mascota mochi, pruebas unitarias/Robolectric y optimización de rendimiento.
- **Carpetas bajo propiedad principal:**
  - `app/src/main/java/com/example/domain/pedagogy/**`
  - `app/src/main/java/com/example/domain/pet/**`
  - `app/src/main/java/com/example/data/ai/**`
  - `app/src/main/java/com/example/data/resilience/**`
  - `app/src/main/java/com/example/data/security/**`
  - `app/src/main/java/com/example/data/preferences/**`
  - `app/src/main/java/com/example/data/model/**`
  - `app/src/main/java/com/example/data/repository/**`
  - `app/src/main/java/com/example/firebase/**`
  - `app/src/main/java/com/example/ui/viewmodel/**` (preservando siempre protecciones previas de ChatGPT)
  - `firestore.rules`, `firebase-blueprint.json`, `firestore.test.js`
  - `app/src/test/**`

---

## 2. Invariantes Pedagógicas y de Producto (Obligatorias)

1. **Sin etiquetas rígidas ni diagnósticos psicológicos:** Kiani utiliza un motor basado en 15 teorías y estrategias educativas (constructivismo, conductismo, cognitivismo, Ausubel, Vygotsky, Kolb, método socrático, ABP, proyectos, gamificación, repetición espaciada, recuperación activa, metacognición, aprendizaje por dominio y carga cognitiva). La selección se basa en evidencia real de comprensión, retención y aplicación, y puede variar por materia.
2. **Lentitud ≠ falta de comprensión:** El tiempo que tarda el estudiante en responder jamás penaliza su calificación ni degrada su perfil cognitivo.
3. **Protección de menores y datos personales:** Solo se almacenan apodo, edad, género (opcional), grado y progreso académico. `PrivacySanitizer` redacta correos, teléfonos o documentos antes de enviar texto libre a la IA o persistir mensajes.
4. **Mascota mochi con bienestar positivo:** Nombre inicial aleatorio entre **Yuls** o **Kiani** (modificable en cualquier momento). La mascota **nunca muere**, nunca retrocede de etapa evolutiva y **nunca culpa emocionalmente** al estudiante por ausentarse.
5. **Economía académica íntegra:** Las evaluaciones (`evaluations`) son inmutables y desacopladas de las EduCoins (`transactions` append-only). Nunca se venden calificaciones ni cajas aleatorias.

---

## 3. Contratos Técnicos Clave para Integración con ChatGPT

- **Animaciones de la Mascota Mochi:** `MentiViewModel.mochiAnimationState: StateFlow<MochiAnimationState>` expone `clip`, `emotionalState`, `physics` (`squashX`, `squashY`, `bounceDp`, `breathScale`, `blushAlpha`, `sparkleIntensity`), `equippedSlots` y `evolutionStage`. ChatGPT puede conectar Compose Canvas, vectores o Lottie directamente a este estado sin tocar lógica interna.
- **Protección contra respuestas duplicadas:** Mantener los guards en `MentiViewModel.submitDiagnosticAnswer` (`loading`, `analyzing`, `completedAnalysis`, `answers.any { it.stepIndex == question.stepIndex }`) + `RequestDeduplicator`.
- **Resiliencia Firebase:** Errores en subcolecciones secundarias (`pet`, `topics`, `evaluations`, `transactions`, `inventory`, `tutor_messages`) **nunca bloquean** la pantalla completa; se exponen de forma no bloqueante en `DashboardData.partialSyncWarnings`.
- **Firebase & Gemini Invariants:**
  - `configureAppCheck(this, intent)` siempre al inicio de `MainActivity.onCreate()`.
  - `FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))` (nunca instancia sin argumentos).
  - Autenticación exclusivamente con Google Sign-In mediante Jetpack `CredentialManager`.
  - Gemini via Firebase AI Logic (`Firebase.ai`), sin `GEMINI_API_KEY` en cliente.

---

## 4. Flujo de Trabajo y Registro

1. Antes de editar archivos compartidos, revisar `DEVELOPMENT_LOG.md`.
2. Registrar todos los archivos creados/modificados y el estado de las pruebas en `DEVELOPMENT_LOG.md`.
3. Ejecutar `gradle :app:testDebugUnitTest`, `FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js` y `compile_applet` antes de dar por cerrada una iteración técnica.
4. Distinguir explícitamente qué funcionalidades están verificadas por pruebas y cuáles quedan pendientes de integración visual o sincronización manual en GitHub.


## 5. Licencias y publicación comercial (obligatorio)

- Aplicar `docs/commercial-release-compliance.md` antes de incorporar dependencias, recursos, voces, modelos, datos o paquetes educativos. Preferir licencias permisivas comerciales y conservar los avisos exigidos. Revisar dependencias transitivas y derechos del recurso concreto; no aceptar licencia desconocida o no comercial. No agregar copyleft incompatible con el producto propietario sin autorización y revisión jurídica.
- No publicar, distribuir a menores ni presentar como lista para lanzamiento la versión actual con Gemini/Firebase AI Logic. La restricción de edad de sus condiciones es un bloqueador de lanzamiento, no un fallo de firma. La arquitectura actual de IA solo se conserva para pruebas privadas del propietario adulto mientras se resuelve un motor permitido para el público educativo previsto. No eliminar autenticación/Firestore ni alterar firma por esta razón.
- No confundir compilación, disponibilidad de un APK firmado para pruebas privadas ni documentación con autorización legal comercial. Resolver lista de verificación y revisión jurídica antes de publicación.


---

## 6. Criterio de aceptación de producto — generación universal de clases

- Requisito del propietario: la modalidad manga debe generar una clase nueva para un tema académico solicitado por el estudiante, adaptada al nivel, edad y evidencia pedagógica. El lector de REA y sus cinco capítulos instalados son una base y ejemplos de referencia, NO el generador universal terminado. No sustituir el tema solicitado por un capítulo fijo ni presentar un borrador de texto como manga completo.
- Cierre de extremo a extremo: entrada libre de tema; fuentes curriculares fiables y contextualizadas (incluida jurisdicción y vigencia cuando corresponda); objetivos y explicación correctos; guion, personajes consistentes, escenas e ilustraciones pertinentes; diálogos, narración, decisiones, actividades y evaluación revisable; validación de contenido y contrato, integración con lector y guardado por perfil. Ante falta de fuentes, modelo, memoria o validación, mostrar limitación explícita y alternativa, sin inventar contenido.
- Criterios de aceptación: probar temas inéditos ajenos a los cinco capítulos (p. ej., acción de tutela colombiana, derecho romano, Código Civil colombiano y temas de otras materias); revisar exactitud y coherencia del contenido y arte; comprobar recorrido completo, narración, evaluación, recuperación y cancelación en una APK instalada en Android físico. Medir RAM y latencia en hardware objetivo; verificar licencias, seguridad y edad permitida antes de distribución. Mantener la protección de menores y las restricciones DEBUG actuales hasta superar esas puertas. No prometer cobertura infalible de cualquier consulta ni forzar una generación si no es fiable.
- No declarar «completo», «listo» ni porcentajes de producto por cantidad de commits, archivos importados, esquemas validados o pruebas simuladas. Separar incorporación de código, compilación, pruebas con modelos reales, validación pedagógica y prueba física. Si un requisito queda bloqueado, documentar el bloqueo y su alcance sin presentar un sustituto parcial como entrega final. Priorizar este flujo completo sobre nuevos ajustes secundarios. No contratar servicios, cambiar firma ni publicar sin autorización.


## 7. Auditoría visual obligatoria — unslop-anything

Antes de diseñar, modificar o cerrar una pantalla, consultar `.unslop-anything/chart.md`, `tools/ux/unslop-anything/SKILL.md` y sus referencias Android, tells, treatment y report según el alcance. Aplicarlas como guía subordinada a los requisitos del propietario y las invariantes de Kiani. No adoptar otra plantilla genérica ni cambiar la identidad o las reglas de negocio sin autorización. Ejecutar el detector local antes/después cuando haya Node 18+; interpretar cada hallazgo en contexto y revisar capturas reales, navegación, estados vacíos/error/offline, accesibilidad y controles. No certificar rendimiento sin medición ni calidad visual por ausencia de hallazgos. Registrar lo no probado. Usar Codex únicamente para programación o compilación que lo requiera, no para lectura o análisis que puedan hacerse sin sus créditos. Documentación y comando: tools/ux/README.md.


## 8. Plan maestro y actualización de alcance (29/11/2026)
- Consultar y mantener [docs/PLAN-MAESTRO-KIANI.md](docs/PLAN-MAESTRO-KIANI.md) antes de iniciar/cerrar cada prioridad. Es el inventario consolidado de requisitos, propuestas y pendientes; no declarar completado por presencia en el documento.
- No limitar alcance por gama, RAM o peso de APK; No fijar mínimo de RAM ni gama/CPU/GPU; 4 GB es una referencia histórica, no un objetivo obligatorio. Mantener guardas por recursos efectivos, memoria disponible, almacenamiento y seguridad de cada motor. Evaluar compatibilidad real después del desarrollo; no degradar funciones por una cifra arbitraria de RAM ni quitar protecciones de ejecución.
- Incorporar examen final general independiente, desbloqueado por temas estudiados con evidencia, inspirado en Saber 11 y adaptado al nivel/competencias. El umbral de diez temas es propuesta configurable, no decisión cerrada. Mantenerlo separado del diagnóstico sin nota, y del resto de evaluaciones. Exámenes integradores por períodos, más exigentes y con recompensa superior a un examen normal equivalente; calibración pendiente. No pasar a implementarlo hasta cerrar la prioridad visual actual.

- Núcleo obligatorio de producto: generar clases inéditas para la solicitud exacta de cualquier materia, con comprensión lectora, adaptación y reenseñanza por evidencia; las precargadas son muestras/respaldo. Mochi del perfil es profesor y guía de todas las modalidades. Revisar también docs/TRAZABILIDAD-REQUISITOS-KIANI.md para evitar regresiones.

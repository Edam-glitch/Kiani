# DEVELOPMENT_LOG.md — Registro Técnico de Colaboración (Kiani)

Repositorio: `Edam-glitch/Kiani`  
Última actualización: 2026-11-27

---

## Iteración Técnica 1 — Motor Pedagógico Adaptativo, Resiliencia Firebase/IA, Mascota Mochi y Documentación Compartida

### Protección de Cambios Previos de ChatGPT (Verificado)
- `app/src/main/res/values/strings.xml`: **Sin sobrescribir** (`app_name = "Kiani"` y `a11y_hero_banner` preservados intactos).
- `app/src/main/java/com/example/ui/screens/**`, `ui/theme/**`, `ui/components/**`: **Sin rediseños ni modificaciones visuales**.
- `app/src/main/java/com/example/ui/viewmodel/MentiViewModel.kt`: **Preservadas** las guardas contra respuestas duplicadas de ChatGPT en `submitDiagnosticAnswer` y reforzadas con `DynamicDiagnosticController.appendAnswerSafely` + `RequestDeduplicator`.

---

### Archivos Nuevos Creados

#### Coordinación
- `AGENTS.md` — Protocolo de roles, límites de propiedad de carpetas, invariantes pedagógicas y contratos técnicos.
- `DEVELOPMENT_LOG.md` — Este registro técnico de cambios y verificación.

#### Motor Pedagógico, Diagnóstico Dinámico y Reevaluación Continua
- `app/src/main/java/com/example/domain/pedagogy/AdaptivePedagogyEngine.kt` — Motor permanente con las 15 teorías y estrategias (constructivismo, conductismo, cognitivismo, Ausubel, Vygotsky ZDP, Kolb, método socrático, ABP, proyectos, gamificación, repetición espaciada, recuperación activa, metacognición, aprendizaje por dominio, carga cognitiva), puntaje por evidencia real de comprensión/retención/aplicación por materia y cero penalización por lentitud.
- `app/src/main/java/com/example/domain/pedagogy/DynamicDiagnosticController.kt` — Control adaptativo de diagnóstico (elimina el tope rígido de 6 preguntas; opera con límites adaptativos de 4 a 12 preguntas basados en convergencia de evidencia y carga cognitiva).
- `app/src/main/java/com/example/domain/pedagogy/ContinuousReevaluationEngine.kt` — Detector continuo de estancamiento (precisión, errores recurrentes, retención a largo plazo, uso de pistas, rendimiento por metodología) que dispara minitests adaptativos y rotación hacia estrategias no probadas.
- `app/src/main/java/com/example/domain/pedagogy/SubjectCurriculumCatalog.kt` — Catálogo curricular y de formatos (lecturas, historias, ejemplos cotidianos, juegos, simulaciones, debates, ejercicios prácticos, analogías, preguntas socráticas, casos de estudio) para Derecho, Literatura, Lengua Castellana, Matemáticas, Álgebra, Español, Inglés, Japonés, Ciencias Naturales, Ciencias Sociales y cualquier tema libre.

#### Mascota Virtual Mochi y Sistema Técnico de Animaciones
- `app/src/main/java/com/example/domain/pet/MochiPetEngine.kt` — Lógica interna de mascota mochi: nombre inicial aleatorio entre `"Yuls"` y `"Kiani"` (editable), estados emocionales positivos, alimentación, descanso, regalos, juguetes, ropa, accesorios, evolución permanente sin regresión, cero muerte y recuperación suave sin culpa ante ausencias (`SAFE_NEED_FLOOR = 35L`).
- `app/src/main/java/com/example/domain/pet/MochiAnimationSystem.kt` — Máquina de estados de animación desacoplada (`MochiAnimationController`, `MochiAnimClip`, `MochiAnchorSlot`, `MochiPhysicsParams`, `MochiAnimationEvent`) lista para integración visual de ChatGPT mediante `MentiViewModel.mochiAnimationState`.

#### Resiliencia, Validación de IA, Recuperación de Sesión y Privacidad
- `app/src/main/java/com/example/data/security/PrivacySanitizer.kt` — Redacción de correos, teléfonos, documentos de identidad y direcciones antes de enviar texto libre a Gemini o persistir mensajes.
- `app/src/main/java/com/example/data/ai/AiResponseValidator.kt` — Validación y normalización estricta de respuestas estructuradas de Gemini (preguntas diagnósticas, perfil, temas, lecciones, notas abiertas y minijuegos).
- `app/src/main/java/com/example/data/resilience/RequestDeduplicator.kt` — Control concurrente por clave (`Mutex`) contra solicitudes duplicadas de IA o escrituras en Firestore.
- `app/src/main/java/com/example/data/preferences/SessionRecoveryStore.kt` — Persistencia local ligera en DataStore (scoped por UID, sin PII) para recuperar sesiones diagnósticas interrumpidas.

#### Propuestas de Logo Original Kiani Mochi (para selección de ChatGPT)
- `app/src/main/res/drawable/img_logo_kiani_mochi_a.jpg`
- `app/src/main/res/drawable/img_logo_kiani_mochi_b.jpg`
- `app/src/main/res/drawable/img_logo_kiani_mochi_c.jpg`

#### Pruebas Automatizadas
- `app/src/test/java/com/example/AdaptivePedagogyEngineTest.kt`
- `app/src/test/java/com/example/DynamicDiagnosticControllerTest.kt`
- `app/src/test/java/com/example/MochiPetEngineTest.kt`
- `app/src/test/java/com/example/ResilienceAndValidationTest.kt`

---

### Archivos Existentes Modificados
- `metadata.json` — Sincronizado `"name": "Kiani"` preservando `MAJOR_CAPABILITY_SERVER_SIDE_GEMINI_API`.
- `settings.gradle.kts` — Sincronizado `rootProject.name = "Kiani"`.
- `firebase-blueprint.json` — Esquema ampliado con mapas de evidencia pedagógica por materia, alertas de estancamiento, minitests adaptativos y campos de la mascota mochi.
- `firestore.rules` — Reglas zero-trust sincronizadas 1:1 con el esquema extendido y desplegadas mediante `DeployRules`.
- `firestore.test.js` — Nuevo caso de prueba cubriendo campos extendidos de pedagogía, `minitest_adaptativo`, mascota mochi y categorías `regalo` / `accesorio`.
- `app/src/main/java/com/example/data/model/DomainModels.kt` — Nuevos campos opcionales compatibles hacia atrás (`strategyEvidenceScores`, `subjectStrategyMap`, `stagnationAlertTopicId`, `emotionalState`, `giftCount`, `lastVisitEpochMs`, `equippedAccessory`, `subject`, `strategyUsed`, `hintsUsed`, `miniTestReevaluation`, `EvaluationType.MINITEST_ADAPTATIVO`).
- `app/src/main/java/com/example/data/model/ShopCatalog.kt` — Categorías `REGALO` y `ACCESORIO` e ítems mochi.
- `app/src/main/java/com/example/data/model/AiModels.kt` — Campos `strategyUsed` y `contentFormatsUsed` en `GeneratedLesson`; `updatedStrategyScores` y `updatedSubjectStrategies` en `ProfileEvolutionResult`.
- `app/src/main/java/com/example/data/repository/GeminiAiRepository.kt` — Actualizado a `gemini-3.8-flash` (razonamiento principal) + `gemini-3.5-flash-lite` (diálogos rápidos de mascota), integrando `AdaptiveInstructionalPlan`, `DiagnosticStepDecision`, `SubjectCurriculumCatalog`, `PrivacySanitizer` y `AiResponseValidator`.
- `app/src/main/java/com/example/data/repository/MentiFirestoreRepository.kt` — Escrituras secundarias aisladas, integración con `MochiPetEngine`, `renamePet`, `persistGentlePetReturn`, `PrivacySanitizer` y persistencia de evidencia pedagógica por materia.
- `app/src/main/java/com/example/ui/viewmodel/MentiUiState.kt` — `adaptiveConfidencePercent`, `hintsUsedCount`, `partialSyncWarnings` y `stagnationTopicId`.
- `app/src/main/java/com/example/ui/viewmodel/MentiViewModel.kt` — Sincronización resiliente no bloqueante con caché por stream y `retrySync()`, diagnóstico dinámico (4–12), motor pedagógico + reevaluación automática con minitest adaptativo, recuperación de sesión, deduplicación y `mochiAnimationState`.
- `app/src/main/java/com/example/MainActivity.kt` — Conexión técnica mínima de `SessionRecoveryStore` en el `viewModelFactory` (sin cambios visuales).
- `app/src/test/java/com/example/ExampleRobolectricTest.kt` — Actualizada aserción de `app_name` a `"Kiani"`.

---

### Estado de Verificación
- **Verificado (PASS):**
  - `compile_applet`: Compilación Android exitosa.
  - `gradle :app:testDebugUnitTest`: **20/20 pruebas unitarias y Robolectric aprobadas** (`ExampleUnitTest`, `ExampleRobolectricTest`, `AdaptivePedagogyEngineTest`, `DynamicDiagnosticControllerTest`, `MochiPetEngineTest`, `ResilienceAndValidationTest`).
  - `firebase emulators:exec --only firestore --project demo-no-project 'FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js'`: **5/5 pruebas de seguridad de Firestore aprobadas**.
  - Revisión estática de seguridad (`grep`): sin `signInAnonymously`, sin `FirebaseFirestore.getInstance()` sin ID de base de datos, sin claves hardcodeadas.
  - Despliegue de `firestore.rules` a Firebase: completado exitosamente (`DeployRules`).
- **Pendiente (fuera de alcance técnico o del entorno):**
  - Integración visual por parte de ChatGPT de `MentiViewModel.mochiAnimationState`, controles visuales de renombrar mascota/regalos/accesorios y elección final entre las 3 propuestas de logo (`img_logo_kiani_mochi_a/b/c.jpg`).
  - Sincronización (`push`) hacia la rama `main` de `Edam-glitch/Kiani`: el entorno del agente en AI Studio no tiene repositorio `.git` ni credenciales para ejecutar `git push`; el usuario debe subir los cambios desde el menú de GitHub de AI Studio.

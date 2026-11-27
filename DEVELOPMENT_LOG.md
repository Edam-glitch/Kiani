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

---

## Iteración Técnica 2 — Estabilización, Auditoría de Seguridad, Fallback de Modelos y Resiliencia

### Respeto Estricto de Límites de Colaboración (Verificado)
- **Sin modificaciones visuales:** `app/src/main/java/com/example/ui/screens/**`, `ui/theme/**`, `ui/components/**` y `app/src/main/res/values/strings.xml` permanecen **100% intactos** para no interferir con la rama `chatgpt/diseno-kiani`.
- **Sin nuevas funcionalidades:** Enfoque exclusivo en estabilización, auditoría de concurrencia, seguridad de economía, modelos Gemini y cobertura real de pruebas.

---

### Hallazgos y Correcciones Técnicas Aplicadas

1. **Verificación de Modelos Gemini y Política de Fallback (`AiModelFallbackPolicy.kt`, `GeminiAiRepository.kt`)**
   - Modelos oficiales compatibles con Firebase AI Logic confirmados (sin facturación Blaze):
     - Principal de razonamiento y JSON estructurado: `gemini-3.8-flash`
     - Alternativo ligero / ultra-rápido: `gemini-3.5-flash-lite`
   - Se implementó `AiModelFallbackPolicy` (`executeWithFallback` y `streamWithFallback`) con caché concurrente de modelos (`ConcurrentHashMap`) en `GeminiAiRepository`.
   - Ante errores transitorios (503/429/red), respuestas malformadas o timeouts (`TimeoutCancellationException`), las 9 operaciones de IA cambian automáticamente al modelo alterno (`gemini-3.8-flash` ↔ `gemini-3.5-flash-lite`).
   - Las cancelaciones reales de corrutinas (`CancellationException`) se propagan sin reintentos espurios, y el streaming solo cambia de modelo antes de emitir el primer fragmento para evitar respuestas duplicadas.

2. **Auditoría de `RequestDeduplicator` ante Cancelación de Corrutinas**
   - **Hallazgo real corregido:** La implementación previa usaba `Mutex.withLock` suspendible dentro de `finally`; si una corrutina se cancelaba en vuelo, `withLock` podía lanzar `CancellationException` antes de remover la clave, dejando bloqueada permanentemente esa operación.
   - **Solución:** Reescritura lock-free y atómica sobre `ConcurrentHashMap.newKeySet<String>()` (`add` / `remove` no suspendible en `finally`). Se añadió `activeKeyCount()` y pruebas dedicadas de cancelación en vuelo y excepciones.

3. **Seguridad e Integridad de EduCoins y Rachas (`EduCoinLedgerGuard.kt`, `MentiFirestoreRepository.kt`, `firestore.rules`)**
   - **Hallazgos reales corregidos:**
     - Las mutaciones de saldo en `recordAssessmentOutcome`, `purchaseShopItem` y `completeDailyMissionIfEligible` se migraron a **transacciones atómicas `db.runTransaction`** leyendo primero saldo real, inventario real y documentos deterministas en `transactions/` desde el servidor antes de escribir.
     - Se unificaron los IDs deterministas de misiones diarias (`tx_mission_mision_*`) y compras de artículos no consumibles (`spend_unique_<catalogId>`) para bloquear recompensas o compras duplicadas incluso bajo condiciones de carrera multidispositivo.
     - En `firestore.rules`:
       - Creación de perfil exige saldo y progreso inicial en cero (`eduCoins == 0`, `xp == 0`, `level == 1`, `streakDays == 0`).
       - Actualización de perfil exige `streakDays <= existing + 1`, `xp` no decreciente (`+500` máx. por actualización) y techo escalonado de EduCoins (`+400` normal; `+800` únicamente al cruzar racha de 30 días sin reclamar; `+2800` únicamente al cruzar racha de 100 días sin reclamar).
       - Colección append-only `transactions/{txId}` exige `referenceKey == txId`, monto `1..2500` (alineado con ítems de tienda hasta `2000` y meta de 100 días de `2500`), y bloquea `update` y `delete`.
     - Optimización del presupuesto de expresiones en `users/{userId}` `allow update` (cálculo único de `diff().affectedKeys()`), eliminando el error de límite de 1000 expresiones detectado en el emulador.

4. **Reevaluación Continua Adaptativa (`ContinuousReevaluationEngine.kt`, `AdaptivePedagogyEngineTest.kt`)**
   - Verificado que un único intento bajo nunca dispara estancamiento; se requiere evidencia multi-intento real (caída de retención, notas bajas consecutivas, errores recurrentes o alta dependencia de pistas) sin penalizar lentitud.
   - Verificado el bloqueo anti-bucle de minitests consecutivos (`shouldLaunchAdaptiveMiniTest == false` tras un minitest reciente, manteniendo la rotación de estrategia pedagógica).

5. **Recuperación de Sesión, Sincronización Firebase y Privacidad (`SessionRecoveryStore.kt`, `MentiViewModel.kt`, `FirestoreErrorHandler.kt`)**
   - `SessionRecoveryStore`: sanitización en guardado y carga (`stepIndex in 0..11`, deduplicación, ordenamiento, aislamiento por `userId`). Validado con prueba Robolectric dedicada (`SessionRecoveryStoreTest`).
   - `MentiViewModel.observeResilient`: `lastKnown` elevado fuera de `flatMapLatest` para conservar la última caché válida durante `retrySync()`; retorno suave de mascota aislado con `runCatching`; eliminación de condición de carrera entre `saveDiagnosticCheckpoint` y `clearDiagnosticCheckpoint` al finalizar diagnóstico.
   - `FirestoreErrorHandler`: eliminado el correo electrónico del estudiante de los logs de Logcat (protección de datos personales de menores).

---

### Archivos Creados y Modificados en Iteración 2
- **Nuevos:**
  - `app/src/main/java/com/example/data/ai/AiModelFallbackPolicy.kt`
  - `app/src/main/java/com/example/data/resilience/EduCoinLedgerGuard.kt`
  - `app/src/test/java/com/example/SessionRecoveryStoreTest.kt`
- **Modificados:**
  - `app/src/main/java/com/example/data/repository/GeminiAiRepository.kt`
  - `app/src/main/java/com/example/data/resilience/RequestDeduplicator.kt`
  - `app/src/main/java/com/example/data/repository/MentiFirestoreRepository.kt`
  - `app/src/main/java/com/example/data/preferences/SessionRecoveryStore.kt`
  - `app/src/main/java/com/example/ui/viewmodel/MentiViewModel.kt`
  - `app/src/main/java/com/example/firebase/FirestoreErrorHandler.kt`
  - `firestore.rules`
  - `firestore.test.js`
  - `app/src/test/java/com/example/ResilienceAndValidationTest.kt`
  - `app/src/test/java/com/example/AdaptivePedagogyEngineTest.kt`
  - `DEVELOPMENT_LOG.md`

---

### Resultados Reales de Verificación (Iteración 2)
- **`compile_applet`**: **PASS** (`Build succeeded - the applet is compiled`).
- **`gradle :app:testDebugUnitTest`**: **31/31 pruebas unitarias y Robolectric aprobadas (0 fallos, 0 omitidas)**:
  - `AdaptivePedagogyEngineTest`: 8/8 PASS
  - `DynamicDiagnosticControllerTest`: 5/5 PASS
  - `MochiPetEngineTest`: 4/4 PASS
  - `ResilienceAndValidationTest`: 11/11 PASS
  - `SessionRecoveryStoreTest` (Robolectric SDK 36): 1/1 PASS
  - `ExampleRobolectricTest`: 1/1 PASS
  - `ExampleUnitTest`: 1/1 PASS
- **Reglas de Seguridad de Firestore (`firebase emulators:exec ... node --test firestore.test.js`)**: **6/6 pruebas aprobadas (0 fallos)**, incluyendo validación de saldo inicial en cero, topes de EduCoins/XP, anti-spoofing de rachas, hito legítimo de 30 días, rechazo de `referenceKey` alterado y bloqueo de recompensas duplicadas.
- **Auditoría estática de seguridad (`grep` sobre `app/src/main/`)**: **CLEAN** (sin `signInAnonymously`, sin `FirebaseFirestore.getInstance()` sin ID de BD, sin `GEMINI_API_KEY` ni secretos hardcodeados).
- **Despliegue de `firestore.rules` (`DeployRules`)**: Actualizado y desplegado en Firebase.
- **Pendiente de sincronización manual:** El contenedor de AI Studio no dispone de `.git`/`git push`; el usuario debe sincronizar esta iteración con `Edam-glitch/Kiani` desde el botón de GitHub en AI Studio.


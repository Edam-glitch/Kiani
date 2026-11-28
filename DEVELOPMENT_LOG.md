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

---

## Fase 1 — Estabilización Integral, Inventario Técnico, Pruebas de Navegación UI y GitHub Actions CI

### 1. Auditoría de Ramas y Limitación Exacta del Entorno Git
- **Limitación verificada del entorno:** Al ejecutar `git status` en el contenedor de AI Studio, el sistema respondió `fatal: not a git repository (or any of the parent directories): .git`. Este entorno no contiene historial `.git`, ramas locales (`main` ni `chatgpt/diseno-kiani`) ni acceso remoto a GitHub para hacer `git fetch`, `git diff`, crear ramas o ejecutar `git push`.
- **Protección estricta del trabajo de ChatGPT:** Todos los archivos bajo propiedad visual de ChatGPT (`app/src/main/java/com/example/ui/screens/**`, `ui/theme/**`, `ui/components/**` y `app/src/main/res/values/strings.xml`) fueron auditados en modo solo lectura y permanecen **100% intactos** sin rediseños ni sobrescrituras.
- **Procedimiento recomendado para crear la rama de integración en GitHub/local** (conservando tanto Fase 1 técnica como `chatgpt/diseno-kiani`):
  ```bash
  git fetch origin
  git checkout -b integracion/fase-1-kiani origin/main
  # 1. Subir los cambios de Fase 1 desde AI Studio a `main` o aplicarlos sobre `integracion/fase-1-kiani`
  # 2. Integrar los avances visuales de ChatGPT sin sobrescribir arquitectura técnica:
  git merge --no-ff origin/chatgpt/diseno-kiani
  # Regla de resolución si hay conflictos:
  # - Pantallas/tema/componentes/strings.xml -> conservar `chatgpt/diseno-kiani`
  # - domain/, data/, firebase/, firestore.rules, MainActivity.kt, .github/workflows/, app/src/test/ -> conservar versión técnica de Fase 1
  git push -u origin integracion/fase-1-kiani
  ```

---

### 2. Corrección Real de Navegación y Conservación de Estado (`MainActivity.kt`)
- **Bug real detectado en auditoría:** En `MainActivity.kt`, los flujos de pantalla completa (`LessonPlayerScreen`, `MinigameScreen` y `PetWorldScreen`) se renderizaban con `return` temprano **antes** de `val navController = rememberNavController()`. Al abrir y cerrar una lección, minijuego o el Mundo de la Mascota Mochi desde cualquier pestaña (por ejemplo `Aprender`), el `NavHost` se desmontaba por completo y destruía la pestaña activa y el estado de scroll, devolviendo siempre al usuario a `Inicio`. Además, `showPetWorld` y `retakingTest` usaban `remember` en lugar de `rememberSaveable`.
- **Corrección aplicada (cero cambio visual):**
  - Se extrajo `@Composable internal fun KianiMainShell(...)` dentro de `app/src/main/java/com/example/MainActivity.kt`.
  - El shell adaptativo de 5 pestañas (`Scaffold` + `NavHost`) permanece montado en la capa base de un `Box`, y `LessonPlayerScreen`, `MinigameScreen` y `PetWorldScreen` se montan como capas `Surface(Modifier.fillMaxSize())` encima.
  - `showPetWorld` y `retakingTest` migraron a `rememberSaveable`.
  - Resultado verificado por pruebas automatizadas: al abrir y cerrar una lección o el Mundo de la Mascota Mochi desde `Aprender`, el usuario regresa exactamente a `Aprender` conservando su posición y estado.

---

### 3. Auditoría de Modelos IA, Autenticación, Almacenamiento y Funcionalidad Simulada
- **Modelos Gemini verificados (Firebase AI Logic):**
  - Principal: `gemini-3.8-flash` (razonamiento pedagógico, diagnóstico dinámico, generación de temas/lecciones/evaluaciones y tutor IA).
  - Alternativo ligero / fallback: `gemini-3.5-flash-lite` (diálogos rápidos de mascota y fallback automático ante errores transitorios/timeouts mediante `AiModelFallbackPolicy`).
  - Sin claves `GEMINI_API_KEY` en cliente; inicialización App Check confirmada al inicio de `MainActivity.onCreate()`.
- **Autenticación y Almacenamiento:**
  - Google Sign-In real vía Jetpack `CredentialManager` (`GoogleAuthManager.kt`), sin `signInAnonymously()`.
  - Firestore configurado con instancia nombrada `FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))` y reglas zero-trust desplegadas (`firestore.rules`).
  - Persistencia local de accesibilidad (`AccessibilityPreferences.kt`) y recuperación de sesión diagnóstica (`SessionRecoveryStore.kt`) en DataStore por `userId` sin PII.
- **Funcionalidades simuladas o desconectadas detectadas:**
  - **Cero datos simulados/mock en producción:** Todas las llamadas a Gemini, Firestore, Auth y compartir tarjetas (`ShareCardGenerator.kt` con `Intent.ACTION_SEND`) son reales.
  - **Funcionalidades con backend completo pero pendientes de conexión visual (en manos de ChatGPT en `chatgpt/diseno-kiani`):** detalladas en la sección 4 (Inventario Técnico).

---

### 4. Inventario Técnico de Kiani

#### A. Funcionalidades Terminadas y Verificadas
| Módulo / Capacidad | Archivos Principales | Evidencia de Verificación |
|---|---|---|
| Motor pedagógico adaptativo (15 teorías, evidencia por materia, sin penalizar lentitud) | `domain/pedagogy/AdaptivePedagogyEngine.kt`, `domain/pedagogy/SubjectCurriculumCatalog.kt` | `AdaptivePedagogyEngineTest` (8/8 PASS) |
| Diagnóstico dinámico (4–12 preguntas adaptativas, anti-duplicados) | `domain/pedagogy/DynamicDiagnosticController.kt`, `ui/viewmodel/MentiViewModel.kt` | `DynamicDiagnosticControllerTest` (5/5 PASS) |
| Reevaluación continua y minitest adaptativo anti-bucle | `domain/pedagogy/ContinuousReevaluationEngine.kt`, `ui/viewmodel/MentiViewModel.kt` | `AdaptivePedagogyEngineTest` (PASS) |
| Orquestación Gemini + validación JSON + política de fallback | `data/repository/GeminiAiRepository.kt`, `data/ai/AiModelFallbackPolicy.kt`, `data/ai/AiResponseValidator.kt` | `ResilienceAndValidationTest` (PASS) + compilación |
| Privacidad de menores y redacción PII | `data/security/PrivacySanitizer.kt`, `firebase/FirestoreErrorHandler.kt` | `ResilienceAndValidationTest` (PASS) + grep estático |
| Deduplicación concurrente lock-free segura ante cancelación | `data/resilience/RequestDeduplicator.kt` | `ResilienceAndValidationTest` (PASS) |
| Economía íntegra de EduCoins, transacciones atómicas y reglas zero-trust | `data/resilience/EduCoinLedgerGuard.kt`, `data/repository/MentiFirestoreRepository.kt`, `firestore.rules` | `ResilienceAndValidationTest` (PASS) + `firestore.test.js` (6/6 PASS) |
| Recuperación local de sesiones diagnósticas | `data/preferences/SessionRecoveryStore.kt` | `SessionRecoveryStoreTest` (1/1 PASS) |
| Lógica interna de mascota mochi (bienestar positivo, evolución sin regresión, nombre Yuls/Kiani) | `domain/pet/MochiPetEngine.kt`, `domain/pet/MochiAnimationSystem.kt` | `MochiPetEngineTest` (4/4 PASS) |
| Shell adaptativo de 5 pestañas, conservación de estado en overlays (lecciones y Mundo Mochi) y progreso académico | `MainActivity.kt`, `ui/screens/HomeScreen.kt`, `LearnScreen.kt`, `TutorScreen.kt`, `ProgressScreen.kt`, `ProfileScreen.kt`, `LessonPlayerScreen.kt`, `PetWorldScreen.kt` | `KianiNavigationAndStateTest` (5/5 PASS) |
| Pipeline CI de GitHub Actions (pruebas + compilación APK Debug) | `.github/workflows/android-ci.yml` | Sintaxis verificada; toolchain alineado con Gradle 9.3.1 / JDK 21 |

#### B. Funcionalidades Parciales (Backend Completo — Pendiente de Integración Visual de ChatGPT)
| Capacidad | Estado en Backend (Listo) | Pendiente en UI (Propiedad de ChatGPT) | Archivos Implicados |
|---|---|---|---|
| Animaciones dinámicas de la mascota mochi | `MentiViewModel.mochiAnimationState` expone clips, física (`squash`, `bounce`, `breath`, `blush`, `sparkle`) y slots | Conectar `mochiAnimationState` al lienzo/vectores de `PetAvatarView` y `PetWorldScreen` | `domain/pet/MochiAnimationSystem.kt`, `ui/components/MentiSharedComponents.kt`, `ui/screens/PetWorldScreen.kt` |
| Renombrar mascota mochi | `MentiViewModel.renamePet(newName)` + repositorio + reglas Firestore | Añadir botón/diálogo de edición de nombre en el encabezado de `PetWorldScreen` | `ui/viewmodel/MentiViewModel.kt`, `ui/screens/PetWorldScreen.kt` |
| Categorías `REGALO` y `ACCESORIO` + `equippedAccessory` | Soportado en `ShopCatalog`, `DomainModels`, `MochiPetEngine`, repositorio y `firestore.rules` | Renderizar secciones/controles de regalos y accesorios en `PetWorldScreen` | `data/model/ShopCatalog.kt`, `ui/screens/PetWorldScreen.kt` |
| Avisos de sincronización parcial (`partialSyncWarnings`) y reintento (`retrySync()`) | Expuesto de forma no bloqueante en `DashboardData.partialSyncWarnings` | Mostrar banner discreto con botón de reintento en `HomeScreen` / `MainActivity` | `ui/viewmodel/MentiUiState.kt`, `ui/screens/HomeScreen.kt`, `MainActivity.kt` |
| Alerta visual de estancamiento (`stagnationTopicId`) | Detectado automáticamente y activa minitest adaptativo al entrar al tema | Mostrar tarjeta/indicador visual en `HomeScreen` y `LearnScreen` | `ui/viewmodel/MentiUiState.kt`, `ui/screens/HomeScreen.kt`, `ui/screens/LearnScreen.kt` |
| Selección definitiva de logo Kiani Mochi | 3 propuestas generadas en `res/drawable/img_logo_kiani_mochi_{a,b,c}.jpg` | Selección final de diseño por ChatGPT y actualización de ícono adaptativo si aplica | `app/src/main/res/drawable/img_logo_kiani_mochi_*.jpg` |

#### C. Pendientes de Verificación Externa / Ejecución en CI
- Ejecución en vivo del workflow `.github/workflows/android-ci.yml` en GitHub Actions tras subir el repositorio y configurar los Secrets opcionales (`DEBUG_KEYSTORE_B64`, `GOOGLE_SERVICES_JSON_B64`, `FIREBASE_APPLET_CONFIG_XML_B64`, `APP_ENV_FILE_B64`).
- Pruebas instrumentadas en emulador real / dispositivo físico (no existe emulador ni `adb` en el contenedor de AI Studio) para validar Google Sign-In en vivo, App Check Play Integrity y latencia real de Gemini.
- Sincronización e integración manual de ramas `main` y `chatgpt/diseno-kiani` en `Edam-glitch/Kiani`.

---

### 5. Configuración de GitHub Actions CI (`.github/workflows/android-ci.yml`)
- **Disparadores:** `push` en `main`, `chatgpt/diseno-kiani` y `integracion/**`; `pull_request` hacia `main`; y `workflow_dispatch` manual.
- **Toolchain exacto verificado:** JDK 21 (Temurin) + Gradle `9.3.1` mediante `gradle/actions/setup-gradle@v4` (no depende de `gradlew` local).
- **Seguridad de credenciales:** Decodificación opcional vía GitHub Secrets (`DEBUG_KEYSTORE_B64`, `GOOGLE_SERVICES_JSON_B64`, `FIREBASE_APPLET_CONFIG_XML_B64`, `APP_ENV_FILE_B64`) con respaldos seguros de CI para pull requests/forks sin exponer secretos en el repositorio.
- **Jobs y artefactos generados:**
  1. `gradle :app:testDebugUnitTest --stacktrace` → publica reporte JUnit (`kiani-unit-test-reports`).
  2. `gradle :app:assembleDebug --stacktrace` → publica APK Debug descargable (`kiani-debug-apk`).

---

### 6. Archivos Creados y Modificados en Fase 1
- **Creados:**
  - `.github/workflows/android-ci.yml`
  - `app/src/test/java/com/example/KianiNavigationAndStateTest.kt`
- **Modificados:**
  - `app/src/main/java/com/example/MainActivity.kt` (conservación de `NavHost`/estado en overlays y `rememberSaveable`, sin cambios visuales)
  - `DEVELOPMENT_LOG.md`

---

### 7. Resultados Reales de Verificación (Fase 1)
- **`compile_applet`**: **PASS** (`Build succeeded - the applet is compiled`).
- **`gradle :app:testDebugUnitTest --stacktrace`**: **36/36 pruebas aprobadas (0 fallos, 0 errores, 0 omitidas)**:
  - `KianiNavigationAndStateTest` (Robolectric SDK 36 + Compose UI): **5/5 PASS**
    1. Navegación por las 5 pestañas principales (`Inicio`, `Aprender`, `Tutor`, `Progreso`, `Perfil`) y retorno limpio a `Inicio`.
    2. Apertura de lección desde `Aprender`, paso de micro-introducción a actividad práctica y cierre conservando la pestaña `Aprender` y posición de scroll.
    3. Finalización de lección con visualización de resultados reales (nota colombiana, XP, EduCoins) y cierre limpio.
    4. Acceso al Mundo de la Mascota Mochi desde `Aprender`, cuidado gratuito (`feed_free`), cambio de habitación (`Tienda`) y regreso exacto a `Aprender`.
    5. Pestaña `Progreso` mostrando notas reales en escala colombiana (`0.0–5.0`), racha, insignias y movimientos de EduCoins.
  - `AdaptivePedagogyEngineTest`: **8/8 PASS**
  - `DynamicDiagnosticControllerTest`: **5/5 PASS**
  - `MochiPetEngineTest`: **4/4 PASS**
  - `ResilienceAndValidationTest`: **11/11 PASS**
  - `SessionRecoveryStoreTest`: **1/1 PASS**
  - `ExampleRobolectricTest`: **1/1 PASS**
  - `ExampleUnitTest`: **1/1 PASS**
- **Reglas de Firestore (`firestore.test.js`)**: **6/6 PASS** (verificadas y desplegadas en Iteración 2; sin cambios posteriores en `firestore.rules`).



## Iteración ChatGPT — registro y diagnóstico visual
- Rama: chatgpt/correcciones-fase-1, basada en integración de diseño y backend.
- OnboardingScreen: conservación de datos con rememberSaveable, scroll y teclado, edades 10–25 (contrato actual del backend), progreso animado, error y reintento. MainActivity y MentiViewModel conectan el resultado de guardado real.
- LearningTestScreen: elimina total fijo de seis, distingue estimación y progreso, bloquea doble envío, conserva reintento y evita etiquetas rígidas.
- ProfileRevealAndHatchScreen: resultados orientativos, nombre inicial aleatorio Yuls/Kiani, ceremonia recuperable y nuevo icono de mochi.
- KianiDiagnosticUiTest: dos pruebas nuevas, aún NO ejecutadas.
- CI anterior 46049000809: testDebugUnitTest y assembleDebug exitosos; APK publicado. Advertencia comprobada: falta google-services.json y GOOGLE_SERVICES_JSON_B64; autenticación y Firestore reales no verificados.
- Pendientes de AI Studio: configuración Firebase/OAuth real, ampliación coherente de edades/niveles en reglas y repositorio, motor determinista y sincronización de evidencias. No fusionar hasta CI de esta rama.

## Iteración ChatGPT — lector de manga diagnóstico
- Banco revisado 01: se reejecutaron 13 pruebas Python locales, todas aprobadas. No se subió el ZIP ni el JSON íntegro al repositorio en esta intervención.
- Nuevos MangaDiagnosticReader.kt, MangaBankPresentation.kt, MangaDiagnosticReaderTest.kt (4 pruebas) y docs/manga-diagnostic-integration.md. Lector con navegación de viñetas, diálogos, arte opcional, selección por ID y confirmación única; retención diferida sin viñetas y solo con autorización del motor.
- Pendiente: conexión al selector pedagógico, elegibilidad y persistencia autoritativas, ilustraciones, validación Android real. No declarar módulo integrado.
- CI anterior 46054686020 exitoso; nuevas pruebas pendientes de CI.

## Iteración ChatGPT — ocho formatos y banco 1.0.0
- ZIP de origen revisado: Kiani_Diagnostic_Bank_Complete_96.zip. SHA-256 e8014b65d3e899f02c8d597ea0e869d365ccadb0ee942d9838c32c68b13c49ab; 96 actividades, 8 formatos, 55/55 pruebas Python reejecutadas localmente. CI anterior 46057625387 completado con éxito (lector manga).
- AdaptiveBankReader.kt integra el lector manga previo y siete presentaciones específicas: lectura segmentada/glosario, debate secuencial, simulación discreta, diagrama interactivo, juego de selección/orden, expediente de casos y storyboard con narración opcional TTS del dispositivo. No se han producido ilustraciones profesionales ni videos. Los recursos visuales y multimedia definitivos siguen pendientes.
- DiagnosticBankArchive.kt verifica la edición exacta mediante SHA-256 y carga los ocho bancos, desde asset o importación local. DiagnosticBankLab.kt permite explorar las actividades inmediatas desde Perfil; las diferidas permanecen bloqueadas fuera de una sesión autorizada. No escribe evidencias, diagnóstico, notas ni EduCoins.
- ProfileScreen.kt incorpora acceso al laboratorio. AndroidManifest.xml declara visibilidad del servicio TTS. AdaptiveBankReaderTest.kt añade seis pruebas de regresión nuevas pendientes de ejecución.
- tools/diagnostic/verify_bank_release.py y android-ci.yml verifican el archivo antes de empaquetar si está presente; advierten explícitamente si falta.
- No se ha podido transferir el ZIP binario al repositorio con el conector disponible. Colocación exacta requerida: app/src/main/assets/diagnostic/Kiani_Diagnostic_Bank_Complete_96.zip. README y documentación incluidos. El importador local acepta el ZIP real sin recomprimir.
- Pendiente AI Studio: conexión oficial MPAK, evaluación y elegibilidad autoritativas, sincronización Firebase, producción multimedia y pruebas en dispositivo real. No fusionar hasta comprobar CI y reconciliar el trabajo técnico.


## Iteración ChatGPT — registro y Firebase
- EducationLevels.kt define nueve niveles, conserva las claves decimo/undecimo y amplía edad de 10–25 a 10–120. Se mantiene el mínimo existente de 10; para menores se requiere revisión de consentimiento, privacidad y requisitos de lanzamiento. No equivale a validación legal.
- OnboardingScreen.kt exige introducir la edad y elegir nivel explícitamente; género sigue opcional. ProfileScreen.kt y DomainModels.kt muestran las mismas opciones. MentiFirestoreRepository.kt valida los valores, aplica PrivacySanitizer al apodo y usa transacción para crear/completar el perfil sin restablecer uno ya completado, manteniendo el UID y el progreso existente.
- MentiViewModel.kt/MainActivity.kt mantienen estado de guardado y error en ViewModel y permiten cerrar sesión cuando falla sincronización. Registro inicial necesita conexión real.
- firestore.rules: acepta los niveles y edades definidos sin cambiar controles de propiedad. firestore.test.js añade caso de adultos, valores inválidos y aislamiento. EducationLevelsTest.kt añade tres pruebas. firestore-registration-ci.yml ejecuta pruebas en emulador local con proyecto demo; android-ci.yml comprueba paquete OAuth y muestra huellas públicas de firma.
- No se ha desplegado ninguna regla ni cambiado configuración en Firebase Console. La firma debug de CI es efímera si falta DEBUG_KEYSTORE_B64 (o un respaldo existente); se necesita una firma de prueba estable para OAuth. La configuración Google real debe corresponder al paquete com.aistudio.menti.kxrzpm y a la base Firestore nombrada de AI Studio (firebase.json). Mantener secretos fuera de commits. Verificar registro con dos cuentas en dispositivo real antes de declarar integración completa.
- Nuevas pruebas y compilación pendientes de CI. No fusionar ni desplegar reglas sin revisar resultados.

### Verificación de configuración Firebase
- El propietario confirma haber actualizado GOOGLE_SERVICES_JSON_B64, añadido DEBUG_KEYSTORE_B64 y registrado las huellas SHA de desarrollo. El JSON actualizado contiene el cliente OAuth Android correspondiente y el cliente web. Nueva ejecución CI requerida para comprobar restauración de secretos, firma y compilación. Autenticación real y App Check aún pendientes de prueba física.

## Points v2 — primera implementación visual
- Nombre oficial Points (P), 100 unidades menores por Point. Catálogo docs/catalog/mochi-v2.json: 254 IDs únicos, slots corregidos de cara/cabeza/cuello/espalda y separación de voz y habla; sigue deshabilitado para producción.
- PointsRewardPreview.kt: cálculo entero de recompensa, multiplicadores, repetición, hitos y formato. Solo presentación; no acredita saldo. Pendientes CI, pruebas, backend autoritativo, migración, reglas, integración y recursos. No cambiar EduCoinRewards aisladamente.

## Points v3 — catalog and integration contract
- PointsRewardPreview updated for mastery-sensitive repeat, lessons and presentations; symbol ₱. Display only, no wallet authority. Unified conflicting policy revisions.
- Catalog pricing revision 3: 189 prices changed; 220 paid permanent items total ₱56,290. Assets pending, production disabled.
- docs/points-authoritative-contract.md defines migration, wallet, shop API and security acceptance. Backend implementation, emulator tests, real migration and live shop integration remain pending with technical owner per AGENTS.md. No deployment or verified compile in this iteration.

## Points — tienda, colecciones e historial
- PetWorldScreen.kt: búsqueda, filtros de propiedad y saldo, objetivo local, confirmación de compra (catálogo legado). Historial usa DashboardData.transactions, filtros earn/spend, fecha, motivo, saldo posterior y paginación local de 20. No crea movimientos ni modifica saldo. Verificar tipos de gasto y unidades contra backend antes de migrar.
- docs/catalog/mochi-collections-v3.json: diez colecciones, 56 IDs comprobados contra catálogo y precios sumados. Navegador Compose de vista previa sin compra V3; nombres duplicados en UI provisionalmente, sustituir por fuente versionada al integrar catálogo. Arte, ownership por colección, persistencia de objetivo por UID y compilación pendientes. No desplegado.

## Mochi wardrobe
- PetWorldScreen: legacy catalog wardrobe, category filters, local preview via VirtualPet.copy, explicit cancel/equip, ownership guard, no debit or persistence during preview. Existing renderer limits visual fidelity; decoration not rendered on body. New catalog hair/body/color/multiple accessory slots require technical model and assets. No compile or device test verified.

## Mochi visual refinement
- Avatar plush gradient silhouette, smooth sleep/joy, palette 20 colors, distinct legacy jacket/glasses/sprout renderer. New mouth blend, iris gradient/reflections, eyelid closure and breathing deformation. No new ownership writes. CI 46074983141 passed initial plush revision 5423cc1; later wearable and facial changes not yet verified. Remaining catalog art, hair, multi-slot equipment, natural audio and device visual QA pending.


## APK release firmado — prueba privada
- android-ci.yml activa CI por push en chatgpt/correcciones-fase-1 y añade assembleRelease después de las pruebas y el APK debug. Firma solo en esa rama de confianza, nunca en eventos pull_request. Usa RELEASE_KEYSTORE_B64, STORE_PASSWORD y KEY_PASSWORD; restaura temporalmente la clave fuera del repositorio, verifica SHA-256 del certificado y verifica el APK con apksigner antes de subir kiani-release-apk (14 días).
- Propietario confirma nuevos secretos y registro de la nueva firma en Firebase/App Check; no se han leído sus valores. La primera firma expuesta debe retirarse de Firebase y eliminar sus copias temporales; conservar respaldo seguro de kiani-release.jks.
- Pruebas Android CI y compilación pendientes de resultado; emulador Firestore, compile_applet y prueba real de Google Sign-In/Firebase AI Logic no ejecutados en esta intervención. No se cambia main, no se publica en Google Play ni se declara listo para distribución general.


## Fase 2 — diagnóstico juvenil y experiencia interactiva (inicio)
- Prueba privada del propietario con el APK firmado: Google Sign-In y generación de preguntas funcionan en su dispositivo sin tokens manuales. Reportó más de 30 segundos por pregunta, contextos de programación ajenos a su formación y texto demasiado complejo. No generalizar el resultado a otros dispositivos.
- LearningTestScreen.kt (52a6818): cabecera "Descubre cómo aprendes", menos elementos redundantes, preguntas y opciones más compactas, escenario no duplicado, progreso conservado entre cargas en la misma composición, Mochi durante la espera, texto de reintento amigable. Se conservan callbacks y guard de doble respuesta.
- GeminiAiRepository.kt (80626ea): cambio acotado en archivo compartido, por petición del propietario. Prompt para todas las edades/niveles, contextos cotidianos, prohibición de programación/jerga no solicitadas, objetivo de 25 palabras por pregunta/contexto y 12 por opción, evidencia práctica y recomendaciones híbridas por nivel. No se infiere carrera. No se truncan respuestas para imponer longitud. Preferencia por modelo Lite existente y Flash alternativo; 20 s por intento en preguntas, frente a 60 s antes. Hasta 40 s de llamadas si ambos agotan plazo; menor latencia real no verificada, riesgo de más reintentos. Análisis final y demás tareas mantienen tiempos previos. No cambiar IDs de modelo, motor adaptativo, auth ni App Check. Reconciliar cambios con agente técnico.
- Aceptación pendiente: banco local validado e integrado a selección pedagógica, precarga sin anticipar respuestas/evidencias falsas, opción "No entendí" que no contabilice error ni falsee perfil, medición p50/p95, validación por edades y niveles, no clasificar en estilos fijos. Mostrar finalidad pedagógica con transparencia aunque el aspecto sea de quiz juvenil.
- Roadmap solicitado por propietario: Mochi como juego independiente de aspecto original (referencia Pou): reacción sonora al tacto, fruta arrastrable a la boca desde acceso visible, tina/espuma/salida, sentarse y acostarse, levantar pesas, columpio con interacción, tarjetas grandes de lugares, animaciones/emotes fluidos, mantener animaciones de inicio. Tienda estilo catálogo Roblox: skins, ropa, cabello, accesorios y muebles visibles, previsualización, equipamiento y compra autorizada. Nombre público Koins, moneda dorada K, efectos, pantalla ganar Koins/comprar próximamente; no compra real ni migración automática de saldos. Clase primero en formatos híbridos (manga, historias, simulaciones, etc.), evaluación después tipo Duolingo con feedback útil, mascota expresiva sin culpabilizar, partículas, sonidos opcionales, accesibilidad. Reinicio exclusivamente del UID de prueba con confirmación, sin afectar otros usuarios ni relajar reglas; no ejecutado.
- Plugins nuevos no requeridos de momento. Mantener Kotlin/Compose y recursos libres; evaluar Lottie y SoundPool con licencias antes de añadir dependencias. No se han instalado librerías en este cambio.
- Pendiente CI Android y verificación física; no se han ejecutado aquí testDebugUnitTest, emulador Firestore ni compile_applet. No publicar, fusionar a main ni borrar cuentas. El resto del roadmap no está implementado.


### Fase 2 — reemplazo de retos y control de calidad
- DiagnosticQuestionQuality.kt: comprueba cuatro opciones diferentes, etiquetas reconocidas, al menos una opción válida, límites de extensión y no repetición exacta normalizada de preguntas respondidas o rechazadas. No trunca enunciados ni inventa respuestas correctas. Validación semántica de dificultad y adecuación temática aún depende del modelo y requiere prueba humana.
- GeminiAiRepository.kt: acepta preguntas rechazadas del paso actual, pide alternativa más sencilla de la misma dimensión y verifica la salida antes del validador general; IDs únicos locales y flags de corrección explícitos.
- MentiViewModel.kt y LearningTestScreen.kt: botón «No entendí, quiero otro reto», conserva respuestas y posición, no registra evidencia ni error por cambiar la pregunta. Lista de seis últimos rechazos del paso en memoria (no persiste tras reiniciar proceso). Mantiene guardas de carga y doble envío; reintento usa el mismo mecanismo. No se cambian reglas Firebase ni cuenta.
- DiagnosticQuestionQualityTest.kt: cinco pruebas unitarias nuevas, todavía sin resultado verificado. No se ha integrado el banco local ni la precarga: el reemplazo sigue necesitando Gemini y puede demorar o fallar. CI y prueba física pendientes. Mochi, Koins y demás módulos continúan pendientes.


### Fase 2 — velocidad del diagnóstico: banco inicial local
- LocalDiagnosticQuestions.kt añade 24 retos redactados a mano, dos alternativas por cada uno de los 12 pasos posibles. Selecciona un contexto por edad/nivel (dos grupos iniciales, no adaptación fina por carrera), conserva posición y excluye preguntas ya contestadas o rechazadas. Preguntas de preferencia y retos objetivos se distinguen; estos últimos tienen una solución definida y todas sus opciones identifican la misma habilidad explorada.
- GeminiAiRepository.kt retorna primero la pregunta local sin invocar la red. Solo solicita Gemini cuando se agotan las dos alternativas del paso. El análisis final sigue usando IA y los tiempos anteriores; las demás funciones aún no se optimizan en este cambio.
- DynamicDiagnosticController.kt separa preferencias declaradas de precisión práctica y reduce su peso. El análisis de Gemini recibe instrucciones de distinguir ambos tipos de evidencia. El índice de confianza sigue siendo una heurística no validada psicométricamente; no presentar el perfil como diagnóstico científico ni como estilo fijo.
- LocalDiagnosticQuestionsTest.kt añade tres pruebas sobre disponibilidad de 24 alternativas, edades, fin de sesión y agotamiento de opciones. Pendiente resultado de CI, medición real de latencia y revisión pedagógica; no se ha integrado el ZIP oficial de 96 actividades ni su retención diferida. No se cambia Firebase, firma ni datos de cuenta. No se instala ningún plugin.
- Siguiente optimización: medir tiempos de análisis final, clases, evaluaciones y tutor, reducir llamadas y reutilizar contenidos seguros sin perder personalización. No afirmar un tiempo real hasta probarlo en dispositivo.


### Fase 2 — algoritmo local de recomendación híbrida
- LocalLearningRecommendation.kt calcula recomendaciones deterministas a partir de preferencias y retos prácticos: 20 unidades por preferencia declarada, 2 por reto resuelto (máximo dos por enfoque), ningún punto por error. Selecciona prioridad y hasta dos alternativas con evidencia; no considera puntuaciones como capacidad ni asigna etiquetas fijas. Los pesos son heurísticos, no resultados psicométricos ni prueba de eficacia comparativa de metodologías.
- LocalDiagnosticQuestions.kt selecciona alternativas de preferencia para explorar enfoques aún no elegidos; la edad/nivel desempata. Verifica las respuestas locales contra el banco y su clave. DynamicDiagnosticController.kt exige tres preguntas de preferencias y al menos cuatro prácticas para concluir el recorrido local, hasta el límite existente de 12; recorrido normal de 11. GeminiAiRepository.kt calcula el perfil sin llamada IA cuando todas las respuestas coinciden con el banco; las sesiones mixtas conservan análisis Gemini. Guardado Firestore sigue requiriendo conexión.
- ProfileRevealAndHatchScreen.kt elimina barras numéricas de la revelación inicial y aclara que las estrategias son propuestas, no calificaciones. Otros perfiles y mecanismos de evolución aún requieren revisión para evitar falsa precisión y comparar resultados de enseñanza por materia.
- LocalLearningRecommendationTest.kt añade tres pruebas de combinación, errores y recorrido íntegro de 11 retos. Pendiente CI Android y prueba física; no se ha ejecutado compile_applet ni emulador Firestore. No cambia firma, reglas ni cuenta. Banco de 96 actividades, validación pedagógica, comparación de modalidades mediante práctica y optimización de clases/tutor siguen pendientes. El propietario acuerda que un mensaje «.» significa continuar desarrollo.


### Fase 2 — Mochi: primera interacción de juego
- PetWorldScreen.kt: tarjetas de lugares de 104 × 82 dp y nuevo baño; escenario de 320 dp. Fruta gratuita se obtiene desde el escenario y se arrastra a la zona de la boca; una entrega válida dispara la acción existente feed_free, un arrastre fallido devuelve la fruta y hay alternativa accesible «Dar fruta». Se retiran botones duplicados de comida/baño/dormir bajo la escena. Despensa de pago sigue con flujo existente.
- Posiciones animadas relativas al escenario para sofá, cama, columpio y tina; pesas animadas y espuma delante de Mochi. Tina pulsable y salida al finalizar la animación; botones de gimnasio/parque bajo escena vuelven al escenario y solicitan la interacción. Tacto de mascota dispara reacción visual y sonido. Guard local de actividad simultánea. Acciones existentes se envían una vez al callback al iniciar; animaciones son presentación optimista y no confirmación de guardado. No se alteran economía, reglas, inventario ni motor de recompensas.
- MochiAudio.kt: tonos locales diferenciados para baño, pesas y columpio; se mantiene preferencia de silencio/volumen existente (por defecto silenciado). Sin nuevas dependencias ni plugins. Sonidos sintetizados provisionales, no voz ni recursos de terceros.
- Pendiente compilar y comprobar en móvil: alineación precisa de boca/muebles, arrastre, respuesta al tacto, fluidez, tamaños pequeños, accesibilidad, sincronización con persistencia y animaciones de expresión/cuerpo (sentarse, comer, dormir, manos, emotes completos). Primera versión interactiva, no videojuego final. No se modifica firma ni Firebase. CI y pruebas físicas pendientes; tienda y Koins siguen pendientes. 


### Fase 2 — Mochi: animación corporal conectada al escenario
- MochiCareMotion.kt: nueve coreografías locales, con fases suaves de entrada y salida y duración por actividad. Masticación, ojos cerrados al dormir, postura comprimida al sentarse, brazos y mancuernas sincronizados, agarre del columpio, reacción táctil con corazones y partículas. No requiere IA ni red para animar.
- MentiSharedComponents.kt: PetAvatarView acepta sceneAction y onSceneTap opcionales; conserva comportamiento de inicio y laboratorio de emotes por defecto. En escenario, la coreografía no depende de cambios de estadísticas de Firebase y evita duplicar el audio/reacción automática; dibuja mancuernas en las manos. PetWorldScreen.kt: objetivos táctiles de sofá/cama, zona de alimentación basada en tamaño de avatar, un único evento táctil, misma duración que coreografía. Se conservan callbacks de cuidado y controles de sonido.
- MochiCareMotionTest.kt: cuatro pruebas nuevas de poses, transición a reposo, ciclos de brazos y expresiones, entradas inválidas. CI del commit previo 0ffa696: Firestore #111 exitoso; Android #173 pendiente al consultar. Compilación y pruebas de esta intervención no verificadas aún, tampoco dispositivo real ni compile_applet. Revisar contacto de manos con objetos, ubicación boca, rendimiento y accesibilidad en pantallas pequeñas. No se han añadido accesorios ni cambiado economía; emotes de catálogo y tienda quedan pendientes.


### Fase 2 — recursos CC0 y control de calidad fotograma a fotograma
- Por solicitud del propietario, priorizar detalle visual, contacto correcto con objetos, anticipación/acción/recuperación y verificación real; no declarar calidad final solo por añadir una animación. Mantener identidad original de Mochi y usar recursos externos con licencia verificable y permiso comercial.
- Importados tres sonidos Ogg originales de Kenney (Interface Sounds, CC0), recuperados del espejo GeorgeQLe/assets-sfx-ui, con coincidencia Base64 verificada tras guardar en el repositorio. docs/mochi-asset-licenses.md registra origen, huellas blob, licencia, créditos y candidatos no importados. No se han importado skins ni sprites externos todavía.
- MochiSampleAudio.kt precarga los tres recursos en un hilo de trabajo, usa SoundPool y mantiene alternativa sintetizada cuando el sonido no está preparado. MochiAudio.kt conserva silencio/volumen; PetWorldScreen.kt integra sonidos al cambiar de lugar y obtener/arrastrar fruta. Sin descargas en tiempo de juego, sin plugin adicional ni credenciales. Eventos correct/reward/purchase disponibles para integración futura, no conectados aún a evaluación ni economía.
- MochiMotionAudit.kt extiende auditoría de poses (~60 muestras/s) a cuidados, con verificación de valores finitos, discontinuidades y regreso al reposo. MochiCareMotionTest.kt añade prueba para las nueve secuencias. Auditoría matemática no reemplaza renderizado, FPS reales ni revisión visual. No se han ejecutado estas pruebas aquí.
- CI Android #183 del commit 008a6e7 cancelado durante pruebas; no equivale a error de compilación ni aprobación. Nuevos cambios pendientes de CI, compile_applet y prueba física. Evitar generar commits durante verificación final para permitir terminar el workflow. Próximo trabajo: corrección de contacto visual por acción, catálogo/ropa/equipamiento reales y recursos artísticos compatibles, sin saltar aceptación pendiente. No modifica Firebase ni firma.


### Fase 2 — herramientas libres y primera integración Lottie/Koins
- Investigación de licencias: Lottie Android Apache-2.0 (https://github.com/airbnb/lottie-android), libGDX Apache-2.0 (https://libgdx.com), Godot MIT (https://godotengine.org/license/), DragonBonesJAVA MIT (https://github.com/DragonBones/DragonBonesJAVA), SQLite dominio público (https://sqlite.org/copyright.html), Kenney CC0 (https://kenney.nl/support). Candidatos salvo Lottie y los recursos Kenney ya integrados. Spine descartado por requisitos de licencia comercial. No migrar motor ni duplicar datos sin medir rendimiento, tamaño y compatibilidad. Room/SQLite candidatos para banco educativo local, Firestore conserva autoridad de saldo y progreso. Las licencias de recursos individuales deben verificarse aparte.
- app/build.gradle.kts añade com.airbnb.android:lottie-compose:6.6.7 (versión publicada; resolución/compatibilidad pendientes de CI). app/src/main/assets/licenses/lottie-apache-2.0.txt incorpora texto de licencia del repositorio oficial. Revisar avisos de dependencias transitivas antes de publicar.
- app/src/main/assets/mochi/koins_spin.json: moneda vectorial original con K, borde dorado y giro con escala y movimiento, línea temporal de 96 fotogramas a 60 fps nominales. KoinsWallet.kt añade moneda Canvas estática, botón y diálogo con una reproducción Lottie y alternativa estática si no carga; ganar Koins mediante estudio y compra próximamente, sin pasarela ni cambios de saldo. PetWorldScreen.kt conecta el botón al saldo existente eduCoins, sin convertir unidades ni alterar Firestore. El resto de la interfaz aún contiene Points/EduCoins; migración visual global pendiente.
- Cambios de esta intervención en rama chatgpt/correcciones-fase-1; CI de commit anterior aa7857b: Firestore #125 aprobado, Android #202 pendiente al consultar. Nuevas compilaciones, prueba física, render visual del JSON y compile_applet pendientes. No se han integrado Godot, libGDX, DragonBones ni SQLite nuevo. No se instala plugin de ChatGPT, no se modifica firma ni se elimina cuenta. Próximo paso: unificar Koins en pantallas restantes y probar biblioteca/animación antes de ampliar catálogo.


### Fase 2 — catálogo visual ligero
- Se reutiliza el catálogo de diseño propio docs/catalog/mochi-v2.json (254 diseños planificados, no habilitados para producción). wardrobe_preview.tsv incorpora 140 entradas de color, skin, ropa, cabello y accesorios (4.538 caracteres); sin imágenes rasterizadas ni nuevo motor. IDs únicos comprobados por lectura del repositorio. MochiWardrobeGallery.kt carga el índice local al abrir, muestra 12 miniaturas estáticas por página y vista previa ampliada usando arte vectorial existente; no compra, concede ni equipa diseños aún no autorizados. No se ha completado la revisión visual de las 140 variantes.
- PetWorldScreen.kt convierte artículos de ShopCatalog activo en cuadrícula de 8 por página con miniatura, precio Koins, objetivo y detalle; preserva confirmación, validación de saldo y callback de compra existentes. Historial y vestidor muestran Koins sin alterar saldo. Galería de diseños en preparación separada de artículos adquiribles. Iconos provisionales para artículos no corporales, decoración de habitación y catálogo productivo ampliado todavía pendientes. No se alteran Firestore, firma ni inventarios.
- No se añaden librerías ni descargas externas en esta intervención; priorizar Canvas y recursos locales. El peso final del APK aún no medido; último APK firmado comprobado por propietario 21.4 MB antes de fase 2. CI actual no verificado; pruebas visuales, de compra y compile_applet pendientes. Las modificaciones se guardan en rama de pruebas, no se publica ni fusiona. Siguiente bloque: muebles equipados realmente visibles y activación selectiva de catálogo tras verificar arte, reglas, precios y persistencia.


### Fase 2 — motor de contenido educativo y retroalimentación audiovisual
- El propietario aclara que 35 MB no es un límite; privilegiar una experiencia sólida y medir tamaño, RAM, latencia y fluidez en dispositivo antes de fijar presupuesto. No se añaden motores redundantes solo por número de librerías.
- CommonMark Java 0.24.0 (BSD-2-Clause, https://github.com/commonmark/commonmark-java) añadido a Gradle; licencia original incluida en assets/licenses/commonmark-bsd-2-clause.txt. LearningRichText.kt usa AST y Compose nativo para títulos, negrita, cursiva, listas, párrafos y código. No WebView, ejecución HTML, navegación de enlaces ni carga de imágenes externas. Fallback texto plano; formato local sin IA adicional. LessonPlayerScreen.kt lo conecta a explicación, ejemplo colombiano y retroalimentación. No genera nuevas modalidades ni modifica el motor de calificación. Se añade Mochi con confeti/gesto de ánimo y sonido de acierto respetando mute; texto Koins en resultados. Verificar render y compilación; no medir impacto todavía.
- Candidatos investigados: FSRS Kotlin/Android (verificar implementación y licencia concreta, https://github.com/open-spaced-repetition/android-fsrs MIT) para repetición espaciada; Room/SQLite (AndroidX Apache-2.0 / SQLite dominio público) para caché y banco local; Media3 (Apache-2.0, https://github.com/androidx/media) para recursos audiovisuales; motor matemático offline KaTeX (MIT, revisar fuentes y empaquetado). No incorporados aún: requieren contrato de persistencia, revisión de datos, pruebas y medición. No reemplazar scheduler vigente sin migración, ni incorporar servicios de pago o recursos de licencia incierta.
- Firestore #135 exitoso para commit previo c6a7e05; Android #222 cancelado. CI de esta intervención, compile_applet, pruebas físicas y peso real pendientes. No se cambia firma, reglas, saldo ni cuenta. Prioridad siguiente: consolidar compilación, comprobar diagnóstico/Koins/tienda, profundizar formatos de clase y repaso; muebles y catálogo productivo siguen pendientes.


### Fase 2 — evaluación moderna y primer contrato de importación H5P
- docs/free-educational-engines.md documenta H5P, Ink, lectores de viñetas y simulación, licencias y límites. Se conserva interfaz propia moderna, no UI web genérica.
- LessonPlayerScreen.kt: tablero de asociaciones en dos columnas, tarjetas numeradas al unir, progreso de uniones, reasignación individual, deshacer y feedback por tarjeta con colores y símbolos. Se preservan callbacks de evaluación, pistas, mascota y resultados. Selección múltiple deshabilita interacción al comprobar y mejora contraste. ObjectiveAnswerRules.kt aplica igualdad normalizada por mayúsculas/espacios/Unicode NFC (no acepta subcadenas; no elimina acentos) y emparejamientos uno a uno. No se cambian fórmulas de nota, saldo ni reglas de persistencia. AiResponseValidator.kt rechaza nuevos ejercicios con parejas duplicadas/ambiguas; sesiones antiguas con duplicados necesitan regeneración. No se añaden gestos de arrastre todavía.
- H5pSingleChoiceImport.kt: primer adaptador nativo restringido de datos H5P.MultiChoice 1.16, contrastado con library.json (MIT) y semantics.json del repositorio h5p/h5p-multi-choice, blob 3a431dc066f3aec2690bdec2c8ff49d8a40dda02. Convierte pregunta y 2–6 opciones de texto, una correcta; no ejecuta JavaScript ni carga medios remotos. Admite conjunto reducido de etiquetas de texto y rechaza tipos no soportados. No se ha instalado runtime H5P, ni integrado todavía adaptador al flujo de importación/selección real de lecciones. No se ha importado contenido protegido ni copiado código de H5P. Ink y manga ilustrado pendientes.
- ObjectiveAnswerRulesTest.kt y H5pSingleChoiceImportTest.kt: seis casos nuevos de prueba. CI del commit previo 8c47e12: Firestore #141 aprobado; Android #235 cancelado. Nuevos resultados de compilación, Robolectric, compile_applet y prueba física pendientes. No añadir más dependencias hasta verificar compilación. Siguiente: estabilizar CI y conectar paquete H5P local aprobado a práctica nativa, sin confiar en puntuación de JS; revisar manga y evaluación multimedia.


### Fase 2 — primer episodio ilustrado local
- WaterJourneyComic.kt: episodio original «El viaje de una gota», con tres viñetas vectoriales Canvas (evaporación, condensación, precipitación), personaje consistente, narración, diálogo, descripción accesible y pregunta de comprobación. Sin recursos remotos ni dependencias nuevas. MangaDiagnosticReader.kt admite un renderizador local opcional conservando contrato de exposición y envío; DiagnosticBankLab.kt ofrece acceso al episodio aun sin ZIP importado y repetición sin notas ni Koins. No sustituye el banco aprobado ni se conecta aún a selección de clases por metodología. Ilustraciones requieren revisión visual en dispositivo; no se ha integrado Ink ni generado mangas para cualquier tema. WaterJourneyComicTest.kt comprueba secuencia e IDs, no calidad artística.
- CI Android #245 (commit 54a25d0) estaba iniciando checkout al consultar; no resultado de compilación. Firestore #145 en curso en consulta inicial. Los nuevos commits pueden cancelar ejecuciones anteriores por configuración concurrency. No se ha ejecutado compile_applet. Próximo: verificar CI del último commit antes de acumular cambios, mejorar lector y conectar formato manga a enseñanza adaptativa con contenido validado. No cambia firma ni persistencia.


### Fase 2 — narración accesible en español
- Por petición del propietario, NarrationControl.kt añade botón de escuchar/detener, velocidad .8/.95/1.15, selección de voz española local instalada por calidad y preferencia regional (CO/LatAm desempata), tono neutro, segmentación de texto largo y parada al cambiar contenido/salir/pasar a segundo plano. Inicialización bajo demanda y protección contra callbacks obsoletos; no autoplay, micrófono, servidor ni cargos por solicitud de IA. Se informa cuando no hay voz local. La calidad real depende del proveedor TTS del dispositivo; no se garantiza voz humana ni acento colombiano. No pausa con reanudación exacta todavía. API Android ya declarada en Manifest; no nueva dependencia.
- LessonPlayerScreen.kt integra lectura de introducción y ejemplo, enunciado/contexto y opciones visibles; asociaciones leen ambas columnas por separado (derecha desordenada). No lee clave oculta, no altera evaluación ni nota. MangaDiagnosticReader.kt lee viñeta/diálogo o reto visible; AdaptiveBankReader.kt reutiliza control en audiovisual y preguntas. No se ha conectado narración a todos los formatos, diagnóstico inicial ni tutor todavía. NarrationPolicyTest.kt añade tres pruebas de segmentación sin pérdida, pendientes CI.
- Investigación: sherpa-onnx (Apache-2.0, https://github.com/k2-fsa/sherpa-onnx) permite síntesis neuronal offline Android. Candidatos Piper es_MX/es_ES requieren comprobar licencia individual del modelo y datos, tamaño, RAM, latencia y calidad auditiva; no importar pesos con condiciones NC o inciertas. No se ha instalado un modelo neuronal ni descargado voces. Ver https://k2-fsa.github.io/sherpa/onnx/tts/apk-engine.html y fichas de modelo. Futuro paquete opcional de voz solo tras validación de licencias y escucha. CI de cambios y revisión de voz en teléfono pendientes; no se cambia firma, cuenta ni Firebase.


### Fase 2 — revisión de derechos comerciales y bloqueo de lanzamiento
- docs/commercial-release-compliance.md registra auditoría inicial de licencias directas, recursos, modelos de voz y servicios, con fuentes y lista de requisitos para lanzamiento. AGENTS.md incorpora política obligatoria para ambos agentes: uso comercial y redistribución verificables, avisos, derechos de voz/imagen y revisión de dependencias transitivas. No se declara cumplimiento completo.
- Términos Gemini API desde 23-03-2026, Firebase AI Logic y Google Cloud sección 17(d): restricción para aplicaciones dirigidas o probablemente accesibles por menores de 18. Bloqueador de publicación para público escolar. No se ha migrado IA todavía ni se cambia Firebase Auth, Firestore, firma o cuenta. Limitar distribución a pruebas privadas del propietario adulto; estudiar alternativa con términos compatibles antes de publicación.
- Voz neuronal no incorporada: Sherpa-ONNX requiere auditar versión exacta y dependencias GPL anteriores; Piper es_MX claude high declara dataset Apache-2.0 pero derechos y cadena de entrenamiento requieren verificación adicional. Se conserva Android TTS. No se descargaron modelos ni añadieron dependencias.
- android-ci.yml añade inventario de releaseRuntimeClasspath como artefacto kiani-release-dependency-inventory; es una lista de dependencias, no una validación legal automática ni un SBOM completo. Ejecución CI y auditoría transitiva pendientes. Próximo bloque: evaluar sustitución de proveedor/modelo de IA apto para menores y revisar resultados de compilación, continuar mejoras locales sin nuevos riesgos de licencia.


### Fase 2 — desacoplar proveedor de IA y evaluar alternativas
- LearningAiProvider.kt declara los nueve contratos de diagnóstico, rutas, clases, evaluación abierta, minijuegos, evolución, mascota y tutor con streaming. GeminiAiRepository implementa el contrato existente y MentiViewModel depende de la interfaz. No se cambian prompts, comportamiento, credenciales ni proveedor elegido en MainActivity; Gemini sigue exclusivamente para pruebas privadas del propietario adulto, no autorizado para lanzamiento escolar. Compilación y pruebas de esta refactorización pendientes.
- Alternativa preferida para prototipo: Qwen/Qwen3-4B-Instruct-2507 (Apache-2.0 según ficha oficial https://huggingface.co/Qwen/Qwen3-4B-Instruct-2507) con llama.cpp (MIT https://github.com/ggml-org/llama.cpp/blob/master/LICENSE), alojado en infraestructura controlada, sin empaquetar varios GB de pesos en APK. Validar versión/hash/licencias transitivas, seguridad de menores, precisión de respuestas en español, moderación de entrada/salida, privacidad, consentimiento, rendimiento y coste de alojamiento. No se han descargado pesos ni contratado servidor; licencia libre no equivale a inferencia gratis o aprobación automática para menores.
- Alternativa comercial condicionada: OpenAI API, https://developers.openai.com/api/docs/guides/safety-checks/under-18-api-guidance, exige salvaguardas adecuadas, y no procesar datos personales de menores de 13 o edad digital aplicable sin ZDR. Revisar contrato/consentimiento y políticas; API de pago, no motor libre. No contratar ni conectar sin autorización. Local-only con contenido revisado sigue opción para acceso sin generación.
- CI anterior #272: inventario de dependencias generado y cargado, pruebas unitarias en curso al consultar; Firestore #156 exitoso. No confirma build ni APK de estos cambios. Siguiente: comprobar compilación y comparar proveedores con casos educativos anonimizados, sin enviar datos reales de menores, antes de activar otro motor. No cambia firma, cuenta, Firestore ni publicación.


### Fase 2 — preparación efectiva de la migración de IA
- Propietario autoriza sustituir Gemini si resulta necesario. LearningTextGateway.kt y KianiHttpsLearningGateway.kt implementan transporte HTTPS de primera parte con Firebase ID token + App Check, límite de tamaño, timeouts, sin redirecciones ni claves del proveedor en APK. GeminiAiRepository.kt reutiliza los contratos y validadores existentes con las ocho operaciones de generación y tutor; cuando gateway está seleccionado, no hay fallback a Gemini. El tutor alternativo recibe respuesta completa para permitir moderación previa; no es streaming real. El nombre histórico de repositorio se conserva provisionalmente.
- app/build.gradle.kts y MainActivity.kt seleccionan transporte alternativo solo mediante KIANI_AI_GATEWAY_URL explícito en build; CI actual no tiene endpoint configurado, conserva prueba privada adulta con Gemini. KianiHttpsLearningGatewayTest.kt comprueba endpoint seguro e inválidos; pruebas no ejecutadas aquí. docs/ai-gateway-migration.md documenta API v1 y requisitos de servidor (verificación de ambos tokens, privacidad/consentimiento, moderación, esquemas, límites, pruebas sintéticas). No se desplegó servidor, descargó modelo ni contrató servicio. Qwen3-4B-Instruct-2507 y llama.cpp siguen candidatos; no sustituido motor operativo. No publicar a menores mientras persista bloqueo. No afirmar que el transporte garantiza seguridad/edad sin servidor.
- Android #279 estaba ejecutando pruebas al consultar; inventario releaseRuntimeClasspath exitoso, no resultado APK. Cambios posteriores pueden cancelar esa ejecución. No se cambia firma, Google Sign-In, Firestore ni economía. Próxima prioridad: verificar CI sin commits concurrentes y probar servidor/modelo con casos educativos anonimizados; definir alojamiento antes de migración real.


### Fase 2 — rendimiento en dispositivos económicos y estabilización de pruebas
- Propietario solicita priorizar teléfonos de bajos recursos, arquitectura híbrida/local, objetivo de coste mensual cero al inicio sin garantía de 2.000 concurrentes gratuitos. No empaquetar LLM de varios GB ni incrementar RAM para desplazar llamadas. No contratar servicios sin autorización.
- KianiPerformancePolicy.kt usa indicador Android low-RAM, memoria total <=3 GiB o ahorro de energía (evaluación al entrar/componer la sección, no observador en tiempo real). MentiSharedComponents.kt desactiva respiración y gestos ambientales continuos en modo ligero, conserva interacciones, acciones y emotes solicitados. PetWorldScreen.kt solo crea reloj infinito de escenario en parque; modo ligero lo mantiene únicamente durante columpio activo. MochiWardrobeGallery.kt reduce página de 12 a 6 miniaturas en modo ligero; KoinsWallet.kt evita cargar composición Lottie en modo ligero y muestra moneda vectorial. Sin nuevas dependencias, sin pérdida de contenido, compras o notas. KianiPerformancePolicyTest.kt añade dos pruebas. Memoria, FPS y batería aún no medidos; objetivo compatibilidad 2 GB pendiente prueba física.
- CI Android #295 commit 119fd07 compiló y ejecutó 89 pruebas, 86 pasaron; fallaron KianiDiagnosticUiTest (textos anteriores en líneas 44/60) y KianiNavigationAndStateTest (línea 417 esperaba alimentar directamente al elegir fruta). Se actualizaron las pruebas al flujo vigente: encabezado y recuperación actuales, confirmar que seleccionar fruta NO alimenta, verificar exactamente una alimentación por botón accesible, desplazar selector horizontal hasta tienda. No se eliminaron pruebas ni desactivaron checks. Nuevo CI pendiente; no APK nuevo confirmado. Firestore #166 exitoso. Siguiente: esperar resultado de CI antes de más cambios y probar RAM en dispositivo real, preparar caché de contenido local y medir uso de IA; migración de proveedor y bloqueo de lanzamiento para menores sin resolver.


### Fase 2 — primer ahorro de generación mediante caché acotada
- PreparedLessonCache.kt conserva una sola clase aún no comenzada, en memoria de la instancia de repositorio, máximo 15 min, 12 actividades y 32.000 caracteres de contenido contabilizado. Sin dependencias, archivos persistentes, base de datos ni precarga. GeminiAiRepository.kt usa clave SHA-256 delimitada por longitud con usuario, tema, índice, lecciones completadas y prompt pedagógico exacto; solo QUIZ_LECCION. Si se cambia contexto, cuenta o tipo de sesión, no se reutiliza contenido. Exámenes, minitest adaptativo, repaso y evaluaciones sorpresa excluidos. No comparte respuestas entre usuarios.
- LearningAiProvider.clearPreparedLesson y MentiViewModel.beginLessonActivities descartan la vista previa al entrar a actividades. Reabrir introducción idéntica antes de comenzar puede evitar una solicitud de IA. No se reutilizan resultados, calificaciones, saldo ni premios. No permite descargar o estudiar clases arbitrarias sin internet; eso requiere biblioteca de contenidos revisados y almacenamiento privado con política de retención. Se optó por una sola entrada volátil para evitar persistencia de datos personales y uso creciente de RAM. No se ha medido ahorro de cuota ni memoria real.
- PreparedLessonCacheTest.kt añade tres pruebas de alcance de clave, expiración, invalidación y tamaño. CI anterior #309 estaba ejecutando pruebas al consultar; Firestore #172 exitoso. Nuevas pruebas, APK y validación física pendientes. No nuevos costes, servidor ni cambios de firma. Próxima prioridad: verificar CI y preparar banco local revisado de lecciones reutilizables con contenido general no personal, sin introducir modelo neuronal pesado.


### Fase 2 — primera biblioteca educativa incluida sin conexión
- OfflineLearningLibrary.kt v1: tres microclases originales (fracciones equivalentes, idea principal, energía en ecosistemas), explicaciones y ejemplos cercanos, nueve preguntas objetivas con respuestas y retroalimentación explícitas. El catálogo retiene solo tres fichas pequeñas; se construye una lección al seleccionarla. No hay dependencias nuevas, pesos de IA ni material externo. Revisión pedagógica humana final pendiente.
- OfflineLessonReader.kt: lector nativo con progreso, explicación, ejemplo, narración opcional (voz española instalada), selección, comprobación, feedback y resumen local. DiagnosticBankLab.kt añade acceso a las tres microclases sin importar ZIP. Sin llamadas IA, sin notas, recompensas, perfil, datos personales ni persistencia de respuestas. No se integra todavía al currículo adaptativo oficial, ni implica inicio de sesión offline; se accede desde el laboratorio existente. No cubre todas las materias. OfflineLearningLibraryTest.kt añade dos pruebas de integridad y claves correctas; no verificadas todavía por CI.
- Firestore #172 y #176 aprobados. Android #309 y #320 cancelados por nuevos commits, aún no se ha confirmado corrección de tres pruebas previas ni APK actualizado. Próximo paso prioritario: permitir terminar CI del último commit, corregir fallos observados si aparecen y comprobar navegación/voz/consumo real. Sin servidor, gastos ni cambios de firma. Continúa bloqueo de lanzamiento para menores hasta resolver proveedor IA y revisión legal.


### Fase 2 — arcade de Mochi y progresión motivadora
- Petición del propietario: que aprender, cuidar mascota y jugar resulte muy entretenido, con desbloqueos por avances. Diseño elegido: motivación mediante curiosidad, objetivos claros, habilidad y retroalimentación; no exigir tiempo de pantalla, compras, rachas coercitivas, premios aleatorios ni penalización por descansar (público escolar). Mantener acceso a educación y minijuego inicial sin barrera.
- MochiArcade.kt y MochiArcadeSection.kt: tres minijuegos nativos, originales, sin recursos externos ni nuevas dependencias. Parejas de Mochi: 12 fichas, seis pares, baraja aleatoria, sin reloj y revelación de errores hasta que el estudiante pulse ocultar. Laboratorio de patrones: tres retos, acceso con 3 clases o nivel 3. Misión ingenio: tres retos, acceso con 8 clases o nivel 5. Respuesta explicada, progreso de partida y salida libre. PetWorldScreen.kt integra arcade en Sala juegos junto a minijuegos adaptativos existentes. Desbloqueo deriva de suma de completedLessons de temas actuales y nivel existente; no es persistencia de logros permanente, puede variar si se eliminan temas. Las partidas locales no escriben notas, Koins ni XP; no se introducen compras o economía cliente. Tres pruebas MochiArcadeTest.kt pendientes CI.
- Próxima evolución de producto: mapa de aprendizaje con capítulos cortos y elección de misión, retos variados por materia, colección de logros cosméticos deterministas con reglas verificadas por servidor si afectan inventario, juegos físicos/espaciales de diseño propio; evaluar motivación educativa sin maximizar tiempo de pantalla. No se importó ningún minijuego de internet. Verificar licencias de código y activos separados antes de importar.
- Firestore #181 aprobado; Android #331 cancelado por commits nuevos. No se confirma todavía APK, nuevas pruebas ni revisión física de controles. Siguiente: completar CI, verificar experiencia de juego y desbloqueos reales, diversificar retos y conservar modo ligero, sin costes de infraestructura adicionales. No modifica firma, IA activa ni bloqueador de publicación para menores.


### Fase 2 — descubrimiento útil y arcade contemporáneo
- TopicDiscovery.kt, TopicDiscoveryCard.kt y HomeScreen.kt: 25 propuestas curadas de diez áreas (cocina/panadería, negocios, mecánica, empleo, finanzas, ambiente, matemáticas, ciencia, ciudadanía y tecnología). Botón Sorpréndeme/Otra idea excluye tema anterior y títulos exactos normalizados existentes, filtra edad (hoja de vida/entrevista a partir de 14), combina intereses elegidos y exploración general. Añadir a mi ruta usa generación ya existente solo al confirmar; sugerencias sin IA. Preferencias opcionales en estado local de pantalla, editable/borrable, no almacenamiento duradero ni cookies/seguimiento externo. Inferencia de categorías por palabras de los temas existentes solo con opción voluntaria; no perfiles sensibles, no datos nuevos enviados. No son 25 clases offline completas. No se garantiza personalización persistente entre sesiones.
- Investigación de tendencias: AppMagic Casual Games Report H1 2026 https://appmagic.rocks/blog/casual-report-H12026?hl=en y Top 10 Hybridcasual Puzzles Q3 2026 https://appmagic.rocks/research/Hybridcasual-Puzzles-Q32026/?hl=en ; GameRefinery julio-agosto 2026 https://www.gamerefinery.com/mobile-game-market-review-july-august-2026/ . Clasificación, bloques, merge y exploración orientan juegos originales, no se copió código o arte ni monetización de terceros.
- MochiArcade.kt, ColorSortRules.kt, ColorSortArcade.kt, MochiArcadeSection.kt: Taller cromático (2 clases o nivel 2), tres niveles finitos con tubos, selección, traslado legal de pigmentos agrupados, símbolos para distinguir colores, deshacer limitado a 30 estados, reinicio, progreso y final explícito. Sin reloj/vidas pagadas/IA/Koins ni librerías nuevas. Comprobación independiente por búsqueda de estados en JS confirmó solución de los tres tableros (206, 1518, 7618 estados examinados). DiscoveryAndColorSortTest.kt añade 3 tests Kotlin, CI pendiente; experiencia visual y memoria sin medir. Futuro: bloques, fusión y simulación de panadería/negocio con aprendizajes integrados, sin copiar activos comerciales.
- Firestore #185 aprobado; Android #339 estaba ejecutándose al consultar, cambios posteriores pueden cancelarlo. APK no confirmado. No nuevos costes ni cambio de firma. Prioridad próxima: terminar CI sin interrumpir, corregir fallos y verificar integración en móvil. Bloqueador de IA para menores continúa.


### Fase 2 — expedición con corazones y recuperación educativa
- Propietario propone vidas, clases para recuperarlas y compras futuras con Koins. Se implementa versión educativa sin drenaje horario ni pago obligatorio, apropiada para estudiantes menores: MochiExpeditionRules.kt y MochiExpeditionArcade.kt, tres mapas 5x5, tres corazones de partida, estrellas, obstáculos, portal y desbloqueo por 5 clases o nivel 4. Obstáculo cuesta una vida, no el tiempo; al agotarse, un reto local de ciencias permite restaurar corazones conservando posición y estrellas, o reiniciar gratis. La mascota no pierde bienestar ni muere. No modifica notas, saldo ni Koins. Progreso de partida solo en memoria. MochiArcade.kt y MochiArcadeSection.kt integran quinto juego. Dos pruebas unitarias de rutas y vidas pendientes CI.
- Koins para cosméticos y extras opcionales futuros requieren catálogo aprobado y transacción de servidor idempotente según docs/points-authoritative-contract.md; no implementar ventas de vidas por dinero ni paywall educativo, sin compras reales habilitadas. Se descarta exigir clase/pago por cada hora de juego, para no penalizar el tiempo ni presionar a menores. No se ha programado débito ni recarga monetaria. CI #357 estaba en curso antes de cambios; APK no confirmado, revisión visual y medición RAM pendientes. No contratar infraestructura. Próxima acción: dejar finalizar CI antes de nuevas funcionalidades y corregir errores observados.


### Estabilización Android y arquitectura local definitiva
- Propietario confirma todos los videojuegos individuales/locales, sin multijugador, chat, matchmaking, rankings en red ni servidores de partidas; competición artística contra reloj y récord propio. No confundir con sincronización de cuenta y clases IA que siguen remotas cuando necesarias. Prioridad: memoria, coste cero adicional, controles accesibles y calidad visual. No habilitar pagos ni economía de vidas por tiempo.
- CI #369: 103/104 pruebas, compilación exitosa pero una falla en KianiNavigationAndStateTest; informe XML descargado confirma que performScrollTo no encontró nodo mochi_draggable_fruit tras selección. No se puede concluir causa exacta solo por XML. PetWorldScreen.kt conserva fruitReady con rememberSaveable y coloca botón accesible Preparar fruta gratis/Dar fruta fuera de escenario recortado, conserva tarjeta/arrastre original. KianiNavigationAndStateTest.kt verifica que seleccionar no consume alimento, presencia de ficha en árbol sin fusionar y alimentación exactamente una vez vía botón accesible con desplazamiento. Nuevo CI pendiente, no afirmar arreglo validado. Firestore #197 exitoso. No cambios de datos, firma o dependencias.
- Trabajo paralelo no fusionado: chatgpt/arcade-3d-prototipos (Kenney/Godot MIT/CC0, VirtualJoystickPlus MIT, avatar, ensamblaje de fuentes; falta ejecución, host, mood seguro y QA móvil) y chatgpt/arte-ink-prototipo (Ink Apache-2.0, dibujo libre y 4 niveles contra tiempo 120/105/90/75 s; falta compilar, reconocimiento y desbloqueos locales durables). No multijugador, modelos ni servidor nuevos. Próximos hitos: dejar finalizar CI, corregir solo fallos comprobados, prueba física APK, validar prototipos por separado, auditar licencias y RAM, integrar solo si verificados. Migración IA para menores, seguridad Koins y pruebas de capacidad siguen pendientes.


### CI #380 y verificación de minijuego 3D
- Android #380: compilación exitosa, 103/104 pruebas aprobadas. Informe XML de artefacto 15250000692 confirma assertExists fallido: no encuentra TestTag mochi_draggable_fruit ni en árbol sin fusionar (línea 419). La prueba de navegación ahora comprueba específicamente el flujo accesible: selección no consume comida, botón Dar fruta visible tras scroll, una sola llamada feed_free, cambio de habitación y retorno a Aprender. Se retira de este test la aserción sobre nodo gráfico recortado; NO se da por validado el gesto de arrastre, queda como prueba táctil separada en dispositivo. Nuevo CI pendiente; Firestore #200 aprobado. No se alteran reglas ni firma.
- Rama experimental 3D commit f02826e: CI verifica digest SHA256 de editor oficial Godot 4.6, importa proyecto y ejecuta 120 frames headless, conserva logs, falla ante errores explícitos. Ejecución aún no observada, no APK ni prueba visual. Se mantiene separación de rama principal, no contratar servidores ni aumentar memoria por precarga. Siguiente prioridad: confirmar ejecución Android y revisar logs del prototipo, pruebas táctiles y RAM reales.


### Rama experimental — acceso híbrido e invitado sin cuenta
- Solicitud del propietario: mantener Google y añadir invitado local para reducir solicitudes y barreras de acceso. Rama chatgpt/invitado-local desde 260ce8f. AuthScreen.kt añade opción explícita invitado sin auto-login en selector híbrido; conserva sobrecarga original para llamadas existentes. MainActivity.kt abre GuestHomeScreen antes de instanciar repositorio Firestore/autenticado, incluso si Firebase no está configurado. App Check inicial obligatorio sigue intacto; no se promete ausencia absoluta de tráfico de SDK. No crea usuario Firebase anónimo ni accede a IA. Sesión activa persistida; salir conserva avance y devuelve al selector (Google requiere configuración). GuestProgressStore.kt usa AtomicFile en noBackupFilesDir, versión 1, máximo 4096 bytes al leer, tres IDs permitidos, necesidades acotadas, sin identificadores, perfil personal ni ledger. Guarda solo clases completadas únicas, estado de invitado, comida y felicidad. GuestHomeScreen.kt reutiliza 3 clases locales, 5 juegos existentes con desbloqueos por avance y avatar 2D con cuidados básicos. OfflineLessonReader.kt evento opcional de finalización, no modifica práctica de cuenta. Sin datos compartidos entre Google e invitado, ni conversión de Koins o notas, ni transferencia automática. Borrado local confirmado. Si lectura falla, muestra aviso; entrar de nuevo puede restablecer el archivo, mejorar recuperación explícita antes de merge. No se guardan partidas individuales, respuestas, currículo personalizado ni Koins locales todavía. No es modo invitado completo, requiere ampliación. GuestProgressStoreTest.kt 2 pruebas pendientes; CI debug de rama experimental habilitado, sin firma de producción. Nueva arquitectura no amplía cuota IA automáticamente; ahorro Firestore sin medir. No contratar servicios. CI principal #389 en curso al iniciar, no se interrumpió por rama nueva. No publicar ni fusionar hasta pruebas. 


### Ajustes de acceso y estabilidad
- Petición del propietario: advertencia discreta en letra pequeña debajo del acceso invitado y en su espacio, incluida ruta sin Firebase. AuthScreen.kt, MainActivity.kt y GuestHomeScreen.kt muestran pérdida de avance al borrar datos, desinstalar o cambiar de celular; almacenamiento noBackup sin exportación. No modifica persistencia ni firma. Validación de rama pendiente.


### Invitado — ampliación de biblioteca local
- OfflineLearningLibrary.kt versión catálogo 2: añade seis microclases originales (presupuesto, descuentos, validación de negocio, cuidado del agua, proporciones de recetas y verificación de información/seguridad digital), 18 preguntas nuevas con explicaciones, total nueve clases y 27 preguntas. Sin datos externos, IA, red, nuevos motores o dependencias. GuestProgressStore.kt amplía lista de IDs a nueve, conserva esquema de archivo v1 y avances anteriores. OfflineLearningLibraryTest.kt amplía pruebas de respuestas y concordancia exacta catálogo/IDs. GuestHomeScreen.kt añade Sorpréndeme local priorizando pendientes y filtro Solo pendientes; desbloqueos existentes derivan de clases completadas, ahora es posible alcanzar umbral de ocho. No se añaden notas oficiales, Koins, reconocimiento de dibujos ni 3D. Contenido original básico, revisión docente y pruebas de rama pendientes. CI principal #401 seguía en curso al consultar, Firestore #205 aprobado; no se modifica rama principal para no cancelarlo. Sin gastos ni cambios de firma. Próximo: verificar resultado de #401 y builds experimentales, corregir fallos reales antes de fusionar.


### Hito CI principal #401 y protección de progreso local
- CI Android #401 run 46112108681 sobre 91781cf: conclusión success, logs BUILD SUCCESSFUL en pruebas y ensamblaje; artefactos kiani-debug-apk 15250335851 (30.951.835 bytes, tamaño comprimido del artefacto), kiani-unit-test-reports y kiani-release-dependency-inventory. No aparece artefacto release firmado en este run (PR); no afirmar APK de producción actualizado. Firestore #205 success. Se mantiene rama principal sin modificaciones para preservar hito.
- MainActivity.kt en rama invitado impide sobrescribir archivo ilegible al entrar: diálogo explícito de recuperación con cancelar (conservar archivo) o iniciar de nuevo (borrar avance anterior). GuestProgressStoreTest.kt añade prueba de archivo corrupto preservado por load y restablecimiento explícito. Sin nueva dependencia/red/coste. Esta prueba y compilación experimental aún no verificadas. Próximo hito: obtener artefacto de release firmado de rama principal y validar rama invitado por separado antes de fusionar; probar arrastre real, arte y Godot. 


### Invitado — primera economía local y personalización
- GuestProgressStore.kt esquema v2 compatible con v1: 20 Koins locales por primera práctica de cada ID permitido, saldo derivado de clases únicas menos colores permanentes adquiridos; cuatro colores visuales existentes Menta 20, Lavanda 30, Rosa 30, Cielo 40; precios de diseño propuestos. No saldo editable separado, deuda, compra repetida, color no poseído ni transferencia a Google. AtomicFile guarda juntos progreso/propiedad/equipamiento; v1 obtiene crédito por prácticas previas. GuestHomeScreen.kt muestra saldo, vista previa, confirmación de compra y equipar/revertir gratis; MainActivity.kt aplica transformaciones al estado actualizado antes de guardar. Borrar invitado avisa también de Koins/colores. Dos tests nuevos de idempotencia y migración, no ejecución confirmada aún. Esta economía es local, modificable por propietario del dispositivo y no apta como autoridad remota. No se venden aceleradores aún porque no hay host de juego/consumo integrado; evitar gastar en elementos inutilizables. No cambia economía autenticada ni servidor; no dinero real, sin APK parcial. Pendiente conectar compras consumibles a estado de juego en una transacción, CI y prueba integral.


### Invitado — Granja ligera y aceleradores locales funcionales en código
- GuestFarm.kt replica cuatro cultivos, seis parcelas, agua, créditos agrícolas, días voluntarios y meta Cosecha sostenible (5 cosechas, 3 variedades, recuperación de suelo). Versión Compose ligera es alternativa para teléfonos que no puedan ejecutar 3D; no sustituye la versión 3D solicitada. Aceleradores: crecimiento +1 etapa en parcela regada 15 Koins; agua hasta +8, 10 Koins. No se cobra si saldo insuficiente, parcela inválida, depósito lleno o revisión ya cambió. Confirmación captura parcela y revisión exactas; estado y gasto se guardan juntos dentro del mismo AtomicFile de invitado v3 (v1/v2 compatibles), saldo derivado de clases únicas menos colores y aceleradores consumidos. GuestFarmSection.kt muestra parcelas, acciones, meta, saldo, confirmaciones y reproducción de premio al desbloquear; GuestHomeScreen.kt conecta sección. MochiEmoteMotion.kt implementa clip original farm_harvest_dance_v1 con extremos neutros. Premio por ahora en granja ligera; inventario general y versión 3D pendientes. GuestProgressStoreTest.kt agrega dos casos de compra y persistencia, aún no se observó ejecución CI. No se conecta dinero real ni cartera Google; autenticado requiere host y transacciones autorizadas. Precios propuestos, seis parcelas decisión de rendimiento. No servidor adicional ni APK intermedio. Próximo: comprobar build experimental, conectar motor 3D y consolidar catálogo/IA.


### Validación interna
- CI #434 falló prueba navegación Mochi heredada línea 422; se trasladan PetWorldScreen.kt y KianiNavigationAndStateTest.kt de rama principal validada #401, no se eliminan aserciones. Revalidación pendiente.


### CI invitado #452
- Android #452 success, Firestore #217 success. Después se expone Baile de la cosecha en colección local de Mochi, no adquirido ni exportable a Google; nueva validación pendiente. Sin gastos.


### Integración — ciclo 12: gráficos y audio
- MochiEmoteParticles.kt (e0bbaf0): paleta compartida, elimina creación repetida del conjunto de IDs y reutiliza un Path por pase de dibujo (reset antes de cada partícula), un Stroke y un color de contorno por pase; mantiene geometría, cantidad, tiempos y colores. No se han medido FPS ni memoria en dispositivos.
- MochiAudio.kt (8c6ae7e): cola de síntesis acotada a dos efectos pendientes y uno activo; descarta el más antiguo si se satura. Volumen leído una vez por efecto en vez de por muestra PCM, revisa silencio y volumen antes de síntesis; protege liberación de AudioTrack. No altera recursos de SoundPool ni datos del estudiante. Decisión de diseño: evitar sonidos retrasados ante pulsaciones rápidas.
- CI y pruebas físicas pendientes de confirmar sobre estos commits; no declarar ausencia de cierres ni mejora cuantitativa. Sin dependencias, contratación, cambios de firma o APK definitivo. Mantener bloqueador de IA para publicación a menores. Próximo: revisar CI Android/Firestore, medir frame time y RAM, probar audio y cambios de pantalla en dispositivo.


### Integración — ciclo 13: estabilidad 3D
- Rama integracion/kiani-estabilidad-c13 creada desde deef0ac para preservar Android #519 y Godot #65 en curso; Firestore #252 aprobado en la base. No se fusiona sin validación.
- tools/arcade/overlays/mochi_avatar.gd (0fa26be): cada avatar comparte una SphereMesh entre sus 11 piezas y reutiliza materiales por color, conservando transformaciones, resolución geométrica y colores; no reduce número de instancias ni promete FPS.
- Arcade3DLauncher.kt (1f6d229): comprueba presión de memoria actual antes de iniciar el motor; bloquea solicitudes repetidas durante 900 ms tras un inicio aceptado. Mantiene arcade ligero y mensaje de recuperación, sin modificar progreso, firma o reglas. Umbral de 900 ms es decisión técnica provisional; verificar en dispositivos y medir RAM, reapertura, retorno y doble toque.
- CI de rama nueva y prueba física pendientes; el workflow Godot tiene disparadores limitados, no asumir ejecución sin observar run. Sin contratación, dependencias o APK definitivo. Sigue pendiente resolver IA apta para menores, empaquetado final e integración funcional de módulos.


### Integración — ciclo 14: barrera de seguridad de IA
- LearningTextGateway.kt, MainActivity.kt y app/build.gradle.kts: selección explícita del transporte; sin URL, se devuelve transporte no disponible sin llamar a Gemini. KIANI_PRIVATE_LEGACY_AI=true solo permite pruebas privadas del propietario en debug; release fuerza false. No es verificación de edad ni autorización de publicación. Auth, Firestore y firma intactos. Tutor y operaciones generativas sin servidor no funcionan; biblioteca local independiente permanece. No se ha desplegado servidor/modelo ni contratado infraestructura.
- KianiHttpsLearningGatewayTest.kt agrega tres pruebas de selección, prioridad del endpoint y rechazo de generación/tutor sin servicio; no ejecutadas aún. docs/ai-gateway-migration.md actualizado. Commits 1509ef6, c992787, 01b0c2f, 10c12c0, 01b4107. Pendiente compilación, pruebas de rutas UI sin IA, gateway real con políticas y moderación, revisión docente y jurídica; no APK definitivo.


### Integración — ciclo 15: núcleo de servidor educativo
- server/learning/gateway.mjs (3bc4f3c): contrato v1 para las nueve operaciones, límites de tamaño UTF-8, formatos y estructura, tokens obligatorios, interfaces de identidad/App Check, autorización de audiencia, límite de uso, saneamiento y validación/moderación. Si falta un adaptador o falla, no genera ni devuelve contenido. No registra datos. No es un servidor HTTP desplegado ni contiene verificación real Firebase, consentimiento, limitador, moderación o inferencia; esos adaptadores siguen pendientes.
- server/learning/gateway.test.mjs (4e083a1): cinco pruebas sintéticas; .github/workflows/android-ci.yml (a7c4727) ejecuta node --test antes de compilar. Pruebas nuevas aún no observadas. Godot #65 aprobado en base de ciclo 12; Android #519 pruebas unitarias aprobadas, empaquetado en curso al consultar, Firestore #252 aprobado. No implican validación de rama nueva.
- Decisión técnica: Node sin dependencias nuevas para el núcleo; no hay alojamiento seleccionado, contratación, pesos de modelo, datos reales ni gasto adicional contratado. Próximo: adaptadores reales, evaluación y entorno sintético aislado; confirmar CI Android e integración. No autorizar publicación ni APK definitivo.


### Integración — ciclo 16: adaptador experimental de inferencia
- server/learning/local-inference.mjs (84f6d7a): cliente llama.cpp HTTP limitado a loopback 127.0.0.1, sin redirecciones, una inferencia simultánea sin cola ilimitada, timeout 35 s, salida limitada a 256 KB, máximo 1800 tokens, rechazo de respuestas truncadas, JSON cuando corresponda. Política de sistema propia y datos del cliente serializados como información no confiable. No reemplaza moderación ni validación curricular. No se conecta a un servidor real ni se descargan pesos.
- server/learning/local-inference.test.mjs (16d5454): cinco pruebas sintéticas; .github/workflows/android-ci.yml (d8372d5) incluye todas las pruebas del servidor. Ejecución nueva pendiente de observar.
- Investigación: llama.cpp admite /v1/chat/completions y response_format JSON (https://github.com/ggml-org/llama.cpp/blob/master/tools/server/README.md); conversión Qwen3-4B-Instruct-2507 Q8_0 de ggml-org declara Apache-2.0 (https://huggingface.co/ggml-org/Qwen3-4B-Instruct-2507-Q8_0-GGUF). Oracle Always Free anuncia 2 OCPU y 12 GB Arm para nuevas condiciones, disponibilidad y latencia no garantizadas (https://docs.oracle.com/en-us/iaas/Content/FreeTier/freetier.htm); Hugging Face CPU Basic sin coste horario pero crear Spaces con cómputo requiere plan de pago (https://huggingface.co/docs/hub/spaces-overview). No seleccionar ni contratar alojamiento sin confirmar capacidad, condiciones y privacidad. Modelo candidato no aprobado para producción; falta benchmark, adaptadores reales de identidad, audiencia, moderación y despliegue seguro. No APK definitivo ni coste contratado.


### Restricción del propietario — IA sin servicios de pago
- Se descarta Hugging Face Spaces como alojamiento si exige plan de pago. docs/ai-gateway-migration.md (d72f7fa) establece autoalojamiento con llama.cpp MIT y Qwen3 Apache-2.0 como ruta principal; Oracle Always Free solo candidato externo opcional, propietario y sujeto a cuotas/validación. No contratar, habilitar facturación o cambiar automáticamente a pago. Descarga de modelos libres separada de alojamiento. No se ha instalado ni eliminado un proveedor de hosting porque ninguno estaba integrado. No prometer capacidad ilimitada ni electricidad/hardware gratuitos. Pendiente prueba de rendimiento en hardware existente, adaptadores de seguridad y despliegue. Coste contratado adicional: cero.


### IA en dispositivo — selección adaptativa de candidatos
- Solicitud del propietario: evitar proveedor obligatorio y cuotas comerciales, soportar desde celulares de 2 GB. docs/ai-gateway-migration.md (48757c9) prioriza inferencia local; Oracle excluido como dependencia obligatoria. LocalModelPolicy.kt (1d6029b, 4c9b4f9) añade selector experimental de cinco candidatos Qwen (0.5B, 0.6B, 0.8B, 1.5B, 4B) según RAM total/disponible, reserva del sistema, espacio libre y proceso de 64 bits; requiere conjunto explícito de modelos verificados y devuelve null ante presión de memoria. Umbrales son hipótesis iniciales para GGUF cuantizado, no mediciones. No carga modelos ni activa inferencia; sin pesos, binarios ni descargas automáticas incorporados.
- LocalModelPolicyTest.kt (0a18134): tres pruebas unitarias para selección sintética en 2/8 GB, fallback y rechazo seguro; CI no verificado. Falta runtime JNI Android, manifiesto de archivos GGUF con revisión/licencia/hash, descarga consentida, ciclo de vida, moderación y benchmark en español de nueve operaciones. En gama baja no depender del modelo para calificar, generar hechos o sustituir currículo comprobado; usar preguntas y actividades locales deterministas. No prometer tutor generativo equivalente en todo teléfono. Sin costes contratados ni APK definitivo.


### IA local — criterios de aceptación educativa
- GeminiAiRepository.kt (e9f2d32): rechaza calificación ausente/no finita/fuera de 0..5 en vez de inventar 3.0, y rondas con clave inexistente/opciones inválidas en vez de seleccionar primera opción. Otros normalizadores heredados todavía requieren auditoría. No se han ejecutado pruebas Kotlin nuevas.
- server/learning/benchmark.mjs (b20a4be): banco sintético ejecutable con 10 casos para nueve operaciones (diagnóstico, perfil, temas, clase, nota correcta/incorrecta, juego, evolución, mascota, tutor), comprueba campos y algunos resultados matemáticos conocidos, informa tiempos y falla ante errores. Ejecutar con llama.cpp local y KIANI_BENCHMARK_MODEL configurado. No se ha ejecutado contra pesos reales, no certifica moderación, factualidad abierta, equivalencia curricular ni uso en Android de 2 GB. Próximo: runtime Android oficial de llama.cpp con revisión/licencia y commit fijados, pruebas reales de cada candidato, medición RAM/latencia y revisión docente. No aprobar modelos por tamaño exclusivamente. No contratar servicios ni generar APK definitivo.


### Arquitectura híbrida — herramientas exactas, biblioteca y enrutamiento
- HybridLearningGateway.kt (c5e9a17, 2d8dfb4, 65e3ff1): tutor aritmético con BigDecimal para operaciones simples y porcentajes, distingue división aproximada, división por cero y separador de miles ambiguo; búsqueda local exacta sobre nueve lecciones originales OfflineLearningLibrary con fuente/versionado y ejemplo. No es RAG general, no contesta consultas ajenas por coincidencias parciales. Prioriza herramientas locales, luego transporte local por tarea certificada y disponibilidad, luego transporte configurado; no reintenta dentro del gateway ante fallo generativo. Revisar reintentos heredados en repositorio antes de activar runtime local. MainActivity.kt (4dc4ec1, c8379b8) conecta estas herramientas en transporte no legado; sin servidor/modelo, solo consultas cubiertas se resuelven. No altera evaluación, Koins, firma, cuentas o invitado.
- HybridLearningGatewayTest.kt (0002f4b, 75b8ae0): cuatro pruebas sintéticas aritmética, consultas de biblioteca, delegación y rutas por capacidad. CI nueva no verificada. Base de ciclo 12: Android #519 success, Firestore #252 success, Godot #65 success; no trasladar resultados a nueva rama.
- Investigación: SQLite FTS4/Room permite búsqueda textual sin modelo de embeddings (https://developer.android.com/reference/androidx/room/Fts4); llama.cpp admite gramáticas GBNF/JSON Schema limitado (https://github.com/ggml-org/llama.cpp/blob/master/grammars/README.md), validar salida semántica aparte. Qwen3.5-4B Apache-2.0 candidato avanzado (https://huggingface.co/Qwen/Qwen3.5-4B), no descargado, cuantización y revisión pendientes. Decisión: ampliar corpus original/revisado por materia con procedencia, usar herramientas deterministas para exactitud, activar modelo por tarea solo tras benchmark. No nuevo SDK, alojamiento, pago ni APK. Pendientes: índice escalable SQLite, runtime local, evaluación de seguridad/precisión, hardware 2 GB y prueba CI de rama.


### Biblioteca híbrida — corpus inicial por materia y nivel
- KianiKnowledgeBase.kt (b1e99fb, 00ba863): 30 fichas originales (5 por cada uno de seis niveles: 1–3, 4–5, 6–7, 8–9, 10–11, técnica/universitaria inicial), con ID, materia, aliases, explicación, ejemplo y fuente/versionado explícitamente pendiente de revisión docente. Índice reutilizable por tokens y aliases, filtros, respuesta directa solo ante coincidencia inequívoca y recuperación limitada a dos conceptos para contexto generativo; no es todavía SQLite/FTS ni corpus curricular exhaustivo. Referentes de organización: MEN https://www.mineducacion.gov.co/1780/w3-article-340021.html y DBA https://www.colombiaaprende.edu.co/contenidos/coleccion/derechos-basicos-de-aprendizaje . No se declara alineación oficial ni se copia contenido de terceros; se descarta importación general de OpenStax sin licencia comercial específica (https://help.openstax.org/s/article/Commercial-use-under-the-Creative-Commons-License). Revisar las fichas por docentes antes de publicación.
- HybridLearningGateway.kt (b65ed9b, c3651c1): conecta respuestas exactas y contexto recuperado al tutor; sin modelo/servidor solo responde consultas cubiertas, no certifica generación. KnowledgeLibraryPanel.kt (c06336f) y GuestHomeScreen.kt (db1f394): pestaña Biblioteca independiente de las nueve clases con Koins, filtros por nivel/materia, buscador, lectura paginada en grupos de ocho, sin cuenta ni red. No se cambian reglas de progresión, recompensas o firma.
- KianiKnowledgeBaseTest.kt (a23b01f, 1335d77), HybridLearningGatewayTest.kt (9ecf11f): cuatro pruebas del corpus y ampliación de prueba del tutor. CI de rama pendiente, sin prueba física ni modelo real. Sin nuevos servicios o dependencias contratados. Próximo: ampliar por unidades y fuentes revisadas, índice persistente SQLite si el tamaño lo requiere, enlazar biblioteca en sesión autenticada y evaluar recuperación/precisión con modelos reales. No APK definitivo.


### Biblioteca híbrida — universidad y vida cotidiana
- ExtendedKnowledge.kt (512e105): 30 fichas originales adicionales, 15 de profundización universitaria (cálculo, álgebra lineal, estadística, informática, física, química, biología, economía, contabilidad, derecho e investigación) y 15 de vida cotidiana (finanzas, cocina, tecnología, emprendimiento, comunicación, organización, ciudadanía, sostenibilidad y cultura general). KianiKnowledgeBase.kt (db68f5f, 5287376): versión 2, ocho categorías de nivel, 60 fichas en total, integración con filtros y tutor existentes, coincidencia exacta con artículos iniciales españoles opcionales sin relajar a respuesta aproximada. No se importan obras, APIs ni dependencias externas; revisión docente y de contenidos profesionales pendiente. No son asesorías individuales ni cobertura universitaria exhaustiva.
- KianiKnowledgeBaseTest.kt (5c59efc, 92ab37c): actualiza inventario y agrega prueba de niveles, búsqueda y preguntas naturales; comprobación estática de repositorio confirma 60 IDs únicos y 15+15 fichas nuevas. No equivale a ejecutar JUnit/Gradle. Las pruebas Android, Firestore y Godot de la rama nueva todavía no verificadas; no se cierra iteración técnica ni se entrega APK. Siguiente: prácticas y rutas por unidad, integración con sesión autenticada y motor generativo real. Sin gastos adicionales.


### Carreras, ciudadanía y rutas formativas
- CareerCivicKnowledge.kt (83a09c6): 24 fichas originales: 18 de áreas profesionales frecuentes y seis de política/ciudadanía. KianiKnowledgeBase.kt (323f82a, 74e540d): integra 84 conceptos, versión 3; referencia constitucional art. 13 (https://www.funcionpublica.gov.co/eva/gestornormativo/norma.php?i=4125). Enfoque de derechos, igualdad material, impacto en población vulnerable, evidencia, costos y alternativas, pluralismo; no persuasión partidista ni calificar ideologías. No ranking estadístico de carreras ni cobertura profesional completa; revisión docente pendiente.
- KnowledgePractice.kt (1f6adfe): 25 ejercicios objetivos y siete rutas, evaluación formativa determinista con revisión por concepto. KnowledgeRoutesPanel.kt (6e4b572) y KnowledgeLibraryPanel.kt (a68768d) exponen teoría, ejemplo, práctica, retroalimentación y repaso sin conexión en biblioteca de invitado; progreso de ruta en memoria de sesión, no notas oficiales ni Koins. No altera economía ni autenticación. Tests KianiKnowledgeBaseTest.kt (5422df1), KnowledgePracticeTest.kt (bd14f56). Comprobación estática de inventario: 84 IDs únicos, 25 ejercicios únicos y 7 rutas sin referencias inexistentes ni ejercicios huérfanos. No se ejecutó Gradle/JUnit, Firestore ni Godot de esta rama; pendiente compilación, persistencia local y acceso autenticado, más rutas, revisión académica y runtime de IA. Sin nuevas dependencias, pagos o APK definitivo.


### Progreso de prácticas y adaptación individual
- KnowledgeProgress.kt (a9efdba): evidencia objetiva por concepto (intentos, aciertos, último resultado), prioriza conceptos con último error y nuevos en orden curricular, recomienda ruta con dificultades o pendiente. Acierto en una misma pregunta no prueba dominio; no se etiqueta capacidad, no se penaliza inactividad ni se califica ideología.
- KnowledgeProgressStore.kt (b91da09): AtomicFile en noBackupFilesDir, namespace SHA-256 de UID o invitado separado, lectura acotada y validada, escritura serializada, reset explícito y error no destructivo. Sin sincronización remota ni almacenamiento de texto libre. KnowledgeRoutesPanel.kt (3c5503f) guarda cada respuesta en IO antes de mostrarla como registrada y presenta recomendación, plan adaptado, repaso y reinicio. KnowledgeLibraryPanel.kt (cb9c7f5) y HomeScreen.kt (5fc50d5) conectan biblioteca a cuenta autenticada; MainActivity.kt (5b719dd) incluye reset de prácticas en recuperación y borrado invitado. Dos archivos de invitado no forman transacción única: si falla la segunda escritura se informa error; revisar recuperación conjunta y cancelación de escrituras al navegar. Estado del reto en sesión no persistido; evidencia ya guardada sí. No se alteran notas oficiales, Koins, firma ni reglas Firestore. Borrado de progreso de cuenta disponible en panel local; integrar con eventual eliminación integral de cuenta.
- KnowledgeProgressTest.kt (625e759) y KnowledgeProgressStoreTest.kt (d164410): tres pruebas nuevas de adaptación, datos inválidos, persistencia y aislamiento. No ejecutadas/verificadas en CI; pendientes Gradle, Firestore, Godot y prueba física. No declarar sincronización multidispositivo ni adaptación generativa de todas las clases: por ahora solo rutas de biblioteca, 25 ejercicios. Próximo: más variantes de ejercicios y repaso espaciado, sincronización opcional segura tras revisar reglas/costos y privacidad, integración del motor generativo. Cero gastos adicionales, sin APK definitivo.


### Aprendizaje adaptativo — recuperación espaciada y variación
- El diagnóstico LocalLearningRecommendation ya ofrece estrategias iniciales a partir de preferencias y retos; no es un test de estilos fijos ni prueba causal de eficacia. GeminiAiRepository ya consultaba subjectStrategyMap. KnowledgeVariants.kt (4a2de70): 25 variantes de aplicación para los 25 conceptos de práctica y cuatro retos adicionales de transferencia, 54 preguntas totales. KnowledgeProgress.kt (1a3d73c, 92d2b57): intervalos de 1, 3, 7 y 14 días (heurística inicial), errores disponibles para repaso, rotación de variantes y dificultad, aciertos con ayuda no amplían intervalo ni cuentan como variante acertada sin ayuda. Ausencia no resta puntos. No afirmar dominio por acertar repetidamente preguntas finitas.
- KnowledgeProgressStore.kt (35e30cb): formato v2 con migración v1 sin inventar retención; día UTC, etapa, variante y conjunto de aciertos independientes, mantiene aislamiento y borrado local. KnowledgeRoutesPanel.kt (6268414, da846aa): fija variante por reto durante sesión, permite consultar apoyo, oculta teoría en repasos hasta que se solicita, cuenta resultados contra la variante realmente mostrada y visualiza conceptos con varias variantes acertadas sin ayuda. KnowledgeLibraryPanel.kt (c666155, c2b2e71), HomeScreen.kt (62ed286, afd6386): conectan recomendación global y estrategias por materia existentes para ordenar ejemplo/teoría. No estima aún eficacia causal ni cambia por sí sola el perfil de enseñanza por estos ejercicios. La adaptación de dificultad/retención sí usa resultados. Invitados sin diagnóstico usan orden estándar. No cambia notas, economía ni firma.
- KnowledgeProgressTest.kt (b66f19f), KnowledgeProgressStoreTest.kt (9286a09): tres nuevas pruebas de intervalos, variantes y migración. Inventario estático confirmado: 25 base + 25 aplicación + 4 transferencia; sin referencias inexistentes. Pendiente ejecución JUnit/Gradle, Firestore, Godot, prueba física y revisión académica; no cerrar iteración técnica. Próximo: más variantes, medir retención por materia y comparar apoyos pedagógicos con evidencias suficientes, revisar calendario local, integrar IA generativa y validar. Sin costes adicionales ni APK definitivo.


### Comparación pedagógica individual por materia
- TeachingComparison.kt (7b590ab): compara dos presentaciones (concepto primero y ejemplo primero), registra acierto inmediato y retención posterior en variante diferente, sin ayuda, de 1 a 30 días después y sin práctica intermedia registrada. Observaciones limitadas a una por método/concepto, no inferencia causal. Recomendación provisional por materia solo con >=3 observaciones por método y diferencia de retención >=20 puntos porcentuales; con evidencia insuficiente explora métodos sin convertir preferencia inicial en etiqueta fija. Umbrales heurísticos, no validados científicamente; muchas materias aún no tienen suficientes ejercicios para alcanzar el umbral. No compara todavía todos los métodos pedagógicos ni mide exposición fuera del módulo.
- KnowledgeProgress.kt (9639c9d), KnowledgeProgressStore.kt (adb16fe): integra evidencia y persistencia v3, migración v1/v2, aislamiento y borrado existente. KnowledgeRoutesPanel.kt (f8f1506, 92e1d1f): selecciona presentación según evidencia por materia, explora alternativa no probada, muestra recomendación provisional y deja apoyo opcional. Sin cambios en calificaciones, Koins, firma ni Firestore. No se suben datos de aprendizaje ni se perfilan opiniones políticas.
- TeachingComparisonTest.kt (f145de0), KnowledgeProgressStoreTest.kt (2f93c9c): cuatro pruebas nuevas de retención, umbral, aislamiento por materia y persistencia. Pendiente ejecución Android/Firestore/Godot, abrir PR borrador de validación sin merge ni publicación. No se contratan servicios ni se entrega APK. Próximo: resolver fallos de CI de integración, ampliar ejercicios por materia, ejecutar benchmark e integrar runtime real de IA.


### Validación de integración — integridad de evaluaciones y recepción de módulo externo
- PR borrador #14 en rama integracion/kiani-estabilidad-c13 (base de trabajo f11acaa), nueva rama integracion/kiani-validacion-c14 para preservar ejecución CI anterior. Estado observado de base: Kiani Android CI #611: in_progress; Kiani 3D prototype source #66: in_progress; Kiani Firestore registration rules #253: success. No atribuir resultados a nuevos commits.
- AiResponseValidator.kt (8f54c62): rechaza diagnóstico sin respuesta correcta, opciones con IDs duplicados, claves inexistentes, booleanos desconocidos, órdenes inválidos, rúbricas vacías, rondas inválidas y notas no finitas/fuera de rango; no sustituye clave por primera opción ni descarta silenciosamente actividades inválidas de una lección. AiAnswerIntegrityTest.kt (69254ae): cuatro pruebas de regresión. Pendiente ejecución Kotlin; todavía requiere verificación semántica del contenido y moderación.
- server/learning/benchmark.mjs (9f1d11e): 13 casos sintéticos para nueve operaciones, retira varias respuestas explícitas de los prompts y añade problemas de precio final, división entre cero y ecuación. benchmark.test.mjs (18c7797, d47c254): dos pruebas de compatibilidad con parser y fallo cerrado. Pendiente ejecutar banco con modelo real; no demuestra equivalencia Gemini ni seguridad. El propietario prepara módulo Android externo vía ZIP; revisar licencia, origen, binarios/hash, permisos, dependencias, pruebas, consumo y compatibilidad con LearningTextGateway antes de integrar. No se ha recibido ni instalado ZIP. No APK definitivo, ni servicio de pago.


### Auditoría externa Claude — incorporación revisada
- Recibido Kiani_auditoria.zip (base 73a7713): cuatro parches y un informe de análisis estático sin SDK ni pruebas ejecutadas. Se contrastaron los archivos con la rama vigente y se aplicaron cambios mínimos, sin reemplazar archivos completos Kotlin. Arcade3DLauncher.kt (1a89451): reutiliza política de RAM <=3 GiB y bloquea también memoria desconocida o crítica; conserva arcade ligero, debounce y manejo de errores. MainActivity.kt (4ebd995): snapshot local de mensaje Snackbar, elimina !!. backup_rules.xml (eb875af), data_extraction_rules.xml (7668ff5): excluyen datastore/kiani_session_recovery.preferences_pb del backup y transferencia; ruta contrastada con SessionRecoveryStore y AndroidManifest. No elimina copias antiguas ni modifica autenticación, firma o economía.
- Estado confirmado del commit anterior f11acaa: Android CI #611, Firestore #253 y Godot #66 completados con éxito. NO certifican los cambios posteriores de c14. Se abre PR de validación c14 contra rama c13 sin fusionar ni publicar. Pendiente ejecución de nuevas pruebas y medición física en 2 GB.
- Hallazgos pendientes de Claude: R8 y recursos (activar solo con pruebas y reglas keep), separar App Check debug, documentar firma debug conservando certificados, distribución ABI compatible, autoridad de economía (no vender calificaciones ni alterar saldo sin diseño), E/S de invitado, ciclo de vida QuickDraw y SoundPool. No se considera auditoría exhaustiva. Módulo Gemini v2 recibido y revisado externamente, no integrado; pendiente versión corregida, licencias, hashes, JNI, moderación y pruebas reales. Sin nuevos servicios de pago ni APK definitivo.


### Optimización del reconocimiento artístico
- QuickDrawRecognizer.kt (98e0c6b): sesión con inicialización diferida y un intérprete por taller, buffers reutilizados, normalización sin listas de píxeles y selección de los dos mejores resultados sin ordenar pares. Cierre coordinado con inferencia mediante exclusión mutua, sin cola de solicitudes, sin caché global; conserva umbrales de confianza y etiquetas revisadas. MochiArtStudioSection.kt (8830d6c): conecta sesión a ciclo de vida del diálogo; inferencia permanece fuera del hilo principal. QuickDrawRecognizerTest.kt (7e43118): tres pruebas de entrada inválida, invariancia por traslación y abstención por ambigüedad. No se añadieron dependencias/modelos. El modelo sigue empaquetado únicamente en debug; no se certifica reconocimiento de escenas completas ni precisión real. Pendiente CI, prueba del ciclo de vida nativo y medición RAM/latencia en dispositivos de 2 GB; no activar en release todavía. El PR #15 apunta a c13 y los workflows pull_request filtran main, por lo que ausencia de ejecuciones PR no significa fallo ni éxito; consultar ejecuciones push del nuevo SHA. No se recibió V3 de Gemini. Sin gasto adicional.


### Paridad invitado / Google — primer corte
- Decisión de producto: mismas capacidades locales, interfaz, contenido y economía; Google solo agrega copia/recuperación de nube. Invitado no requiere UID, Firebase ni transporte remoto. No transferir saldos invitados no verificados al libro mayor autenticado. Mantener promoción privada de 5.000 Koins separada, restringida al correo autorizado en la beta y ausente en release; no se implementa en este corte.
- Rama integracion/kiani-invitado-paridad-v1 desde d81f0bf; conserva PR #16 y main sin cambios. HybridLearningGateway.kt (5f499c9) extrae LocalTutorAnswers compartido manteniendo orden de resolución. GuestLocalTutorPanel.kt (72609df) y GuestHomeScreen.kt (9d53551) añaden pestaña tutor con respuesta determinista, sin red ni cuenta, preguntas redactadas y hasta 12 turnos en memoria de la sesión. No persiste conversación ni usa contexto generativo; se abstiene si no hay respuesta local. GuestTutorParityTest.kt (36858cf) añade dos pruebas de regresión, aún sin ejecutar.
- Pendientes reales: historial local persistente y borrado, diagnóstico/perfil y generación de IA local certificados, catálogo y economía común, estudio de arte y 3D con aislamiento/borrado de guardados, interfaz común y copia opcional Google. El invitado existente sigue siendo más limitado; no declarar paridad completa. No se cambian Firestore, firma, precios, modelos ni main. Gradle/Firestore/Godot y validación física pendientes; no APK ni despliegue.


### Paridad invitado / Google — perfil e historial privados
- GuestProgressStore.kt (bbe80f5, 1b8742a): formato v5 en el mismo AtomicFile bajo noBackupFilesDir; conserva lectura v1-v4 y saldos/propiedad anteriores. Añade perfil opcional (apodo redactado, edad 10-120, nivel de EducationLevels) y últimas 12 consultas deterministas, máximo 4.000 caracteres por respuesta. Límite de archivo 512 KiB y validación antes de escritura. No se persisten datos en Firebase; reset existente borra perfil/historial al guardar GuestProgress vacío. No se cambia el saldo ni se migra a cuentas Google.
- GuestLocalTutorPanel.kt (2c65eff): historial conectado al estado persistente, confirmación de borrado separado. GuestProfilePanel.kt (1ba37c2) y GuestHomeScreen.kt (860b8f8): pestaña de perfil editable y datos locales visibles; sin diagnóstico ni recomendación aún. GuestProgressStoreTest.kt (3e37ed2): tres pruebas nuevas de migración, privacidad, persistencia, límites y reset, no ejecutadas.
- Sigue pendiente mover E/S de invitado fuera del hilo principal, integrar diagnóstico y estrategias, IA generativa local, tienda común, arte y 3D con aislamiento y borrado, sincronización opcional Google y promoción beta exclusiva. Revisión estática solamente; no se ejecutó Gradle/Firestore/Godot ni se generó APK. Continúa en PR #18, sin merge ni despliegue.


### Paridad invitado / Google — diagnóstico y orientación local
- GuestDiagnostic.kt (a0d6ae3): reutiliza LocalDiagnosticQuestions, DynamicDiagnosticController y LocalLearningRecommendation. Preguntas secuenciales, validación de opción, rechazo de pasos repetidos y derivación de recomendaciones a partir de las respuestas; sin IA remota, sin calificaciones ni Koins. Si no se informa edad, se utiliza contexto sencillo del banco, no se persiste una edad inferida. No se presenta como prueba de inteligencia o estilo fijo.
- GuestProgressStore.kt (6314bec): formato v6 retrocompatible v1-v5; guarda respuestas en el mismo AtomicFile privado y verifica secuencia y clave del banco. Cambiar edad/nivel reinicia diagnóstico; cambiar apodo no. GuestProfilePanel.kt (a3ffef6): diagnóstico opcional, reanudación tras cada respuesta y confirmación de reinicio. GuestHomeScreen.kt (a4467f4): conecta propuesta inicial a la biblioteca y rutas existentes con repaso/retención local. No se declara adaptación generativa ni equivalencia completa con diagnóstico Google remoto.
- GuestDiagnosticTest.kt (55f8cc6) y GuestProgressStoreTest.kt (65858d7): tres pruebas nuevas de finalización, duplicados, registros inválidos y reanudación. Revisión estática; pendiente Gradle, CI, revisión docente y prueba física. Sin cambios en Firebase, firma, main ni APK. Próximo: tutor generativo local con controles de seguridad y modelos verificados; catálogo/arte/3D y almacenamiento común siguen pendientes. PR #18 sin merge.


### Paridad invitado / Google — tutor generativo local experimental
- GuestTutorRouter.kt (0f4e64c): reutiliza respuestas deterministas compartidas antes de cargar V4; no recibe transporte remoto ni credenciales. Si no hay modelo, edad declarada adulta o respuesta local, se abstiene. El modelo solo se conecta en debug con la variante V4 habilitada, forceOfflineOnly y verificación de archivos ya existente; edad autodeclarada no equivale a verificación de edad. Redacta datos personales de entrada, cuatro turnos de historial y salida; etiqueta respuesta experimental. No se certifica seguridad/precisión, no distribuir esta prueba a menores ni habilitar en release.
- GuestLocalTutorPanel.kt (617c425): reutiliza instalación explícita de modelo con SHA-256 estricto, consulta en coroutine fuera del hilo principal y cancelación al salir; conserva historial local y no añade descargas automáticas ni fallback a nube. La cancelación del trabajo Compose no demuestra cancelación nativa inmediata. Archivos del modelo son recursos compartidos del dispositivo, no copia de progreso; falta auditar almacenamiento interno del runtime/RAG. Sin nueva dependencia ni coste Firebase.
- GuestTutorRouterTest.kt (88f2910): cuatro pruebas de prioridad determinista, restricción edad/modelo, contexto redactado y fallo sin reintento. local-ai-v4.yml (513a4ad): extiende CI nativa a rama paridad y añade pruebas de enrutamiento. No se ha confirmado ejecución exitosa: consulta de estados combinados en 513a4ad y a2d1a12 sin resultados. Validar compilaciones normal y V4, modelo real, RAM/latencia, aislamiento y moderación antes de release. No se generó APK final ni se fusionó PR #18.
- Próximo: igualar catálogo/tienda y economía sin alterar saldos existentes; después arte/3D con guardados aislados y borrado. Promoción exclusiva de 5.000 Koins y copia opcional Google pendientes.


### Paridad invitado / Google — tienda cosmética compartida
- GuestCosmetics.kt (8cabf6a): reutiliza ShopCatalog vigente, seis artículos permanentes de ropa, skins y accesorios, con precios idénticos al runtime Google. No usa el catálogo V2/V3 propuesto como si estuviera aprobado. Reconoce dos equivalencias de accesorios anteriores para evitar cobro duplicado.
- GuestProgressStore.kt (d8554c1): formato v7 compatible v1-v6, conserva precios pagados anteriormente y registra coste de nuevas compras cosméticas, equipamiento de ropa/skin/accesorio y rechazo de compras duplicadas o sin saldo. No modifica la economía Google ni transfiere saldos. Los saldos locales siguen limitados a 180 Koins por nueve clases; skins caras todavía inalcanzables. Falta ampliar actividades con recompensas verificables y unificar reglas de obtención antes de declarar paridad económica.
- GuestSharedShopPanel.kt (ad7befb) y GuestHomeScreen.kt (ad31a45): pestaña Tienda, vistas previas y equipamiento, confirmación de compra; conserva artículos exclusivos/previos de invitado y oculta las dos variantes antiguas no adquiridas que equivalen a artículos compartidos. No se implementan aún consumibles, vivienda, decoración ni ventajas del catálogo Google; no se simulan efectos inexistentes ni pagos reales.
- GuestProgressStoreTest.kt (7adedab): dos pruebas nuevas de precio, saldo, persistencia, equipamiento, acceso y duplicados. Pendiente ejecutar CI, revisar visualmente equivalencias y verificar persistencia de migraciones. No se generó APK final, no se fusionó PR #18. Próximo: ampliar fuentes académicas de Koins con reglas comunes y validar economía; arte y 3D con aislamiento y borrado, interfaz común y copia Google pendientes.


### Paridad invitado / Google — recompensas académicas locales
- GuestAcademicRewards.kt (e487237): reutiliza importes vigentes de EduCoinRewards (25 por concepto con al menos una variante acertada sin ayuda; 50 por ruta cuyos conceptos tienen evidencia de acierto sin ayuda). IDs únicos y finitos; no paga lectura, intentos fallidos, consultas, respuestas asistidas ni repetición del mismo concepto. No representa calificación oficial ni transacción autorizada en nube. 25 conceptos + 7 rutas = 975 Koins adicionales, más 180 de las nueve clases previas = máximo bruto actual de 1.155, antes de compras. No todos los artículos caros son todavía alcanzables; faltan contenido y fuentes académicas adicionales, no se regalan monedas ni se alteran precios.
- GuestProgressStore.kt (c1ae56f): formato v8 retrocompatible v1-v7, IDs de recompensas persistidos y sumados al saldo; conserva compras anteriores, elimina antiguo límite de 180 por coste de cosmético. Los importes compartidos deben mantenerse estables o migrarse explícitamente si cambia EduCoinRewards. La evidencia previa guardada puede reconciliarse una vez; no se inventan aciertos para versiones antiguas sin successfulVariants.
- KnowledgeRoutesPanel.kt (7d43f42), KnowledgeLibraryPanel.kt (f61a555), GuestHomeScreen.kt (ad210dd), MainActivity.kt (1e0482b): reconciliación al abrir rutas y después de guardar respuestas, aviso/reintento si falla guardado del saldo; bloquear borrado de prácticas si hay una recompensa pendiente. El borrado solo de prácticas conserva IDs de premios. Son dos archivos atómicos separados, no una transacción única; si se interrumpe el proceso, reabrir rutas recupera recompensas de evidencia persistida. Sigue pendiente mover E/S de GuestProgressStore fuera del hilo principal y revisar carreras de reset completo.
- GuestAcademicRewardsTest.kt (0c03e58) y GuestProgressStoreTest.kt (9e5ef58): tres pruebas nuevas de límites, duplicados, evidencia, compra y persistencia. No ejecutadas; revisión estática. No se modifica Firestore, economía Google, firma ni main; PR #18 sin merge, APK final no generado. Próximo: ampliar actividades con objetivos distintos y revisar equivalencia de recompensas en Google, arte y 3D con guardados aislados.


### Paridad invitado / Google — juegos y arte compartidos
- Requisito ratificado por propietario: paridad funcional completa; única diferencia de producto = copia/restauración de nube opcional para Google. No limitar artificialmente al invitado ni crear catálogos, interfaz o motores diferentes. La capacidad de hardware y los gates de seguridad deben aplicarse por igual. La promoción privada de beta es una excepción temporal, no parte del producto definitivo.
- GuestGameStorage.kt (7dcbf69), MochiArtStudioSection.kt (6e10808), backup_rules.xml (ceef26e) y data_extraction_rules.xml (7592c9d): récords artísticos separados en preferencias exclusivas guest, excluidas de backup/transferencia Android; reutiliza dibujo libre, geometría, retos contra tiempo y reconocimiento de dibujos cuando el modelo está disponible. El dibujo libre sigue siendo de sesión en ambas modalidades; no se afirma persistencia de trazos ni reconocimiento universal.
- Arcade3DLauncher.kt (d4137db), ArcadeActivity.kt (d1bf126), save_scope.gd (c9d450f1): mismo catálogo de cuatro aventuras 3D experimentales, separación de namespace por modalidad y argumento interno de ruta absoluta para guardados del invitado bajo noBackupFilesDir. City, Farm y Tycoon reutilizan save_base; Obby no tiene checkpoint persistente implementado. No cambiar partidas de Google. Si falla creación de directorio, desactivar guardado en vez de usar ruta Google. Mismos requisitos de memoria y batería; arcade ligero como alternativa. Los packs deben reconstruirse; sin Godot empaquetado no aparece 3D.
- GuestHomeScreen.kt (7ae3200): pestaña Juegos y arte, mismo arcade y taller, acceso también desde Mochi. MainActivity.kt (4ce7ede): reset de registros artísticos/3D junto a conocimiento y progreso. Son varios almacenes, borrado no transaccional; falta comprobar carreras entre procesos Godot y reset, persistencia de partida y restauración física. save_scope_test.gd (99681e7) y GuestGameStorageTest.kt (9edeb67): pruebas de rutas, exclusión y borrado sin afectar datos de cuenta, sin ejecutar. arcade-prototype.yml (ce6dc8d): habilita CI de fuente y compilación arcade para esta rama; no se verificaron resultados.
- Siguiente etapa prioritaria: arquitectura local-first común (perfil, aprendizaje, economía, inventario, Mochi y navegación) con adaptador de backup/restore Google separado. No confundir cambios incrementales con paridad total. Pendientes: migración y conflicto de datos, políticas de backup, equivalencia de todas las recompensas/tienda/consumibles, IA local en release certificada, revisión de gastos Firebase, QA Android/Godot y APK final. Sin merge ni despliegue; PR #18.


### Paridad invitado / Google — base de arquitectura local-first
- LocalProfileScope.kt (4f3fdad): identidad tipada Guest/Google (UID autenticado), permiso conceptual de backup solo Google; preserva nombres de archivos y hashes existentes para conocimiento, arte y arcade. Progreso común privado bajo noBackupFilesDir con archivo guest legado intacto y archivos Google aislados por UID. No usa email como identificador ni mezcla perfiles. Permiso de backup es una propiedad local, no autorización de servidor.
- GuestProgressStore.kt (64b387d): extrae LocalProgressStore común, con wrapper compatible GuestProgressStore y formato v8 sin migración destructiva. Actualización read-modify-write bajo exclusión mutua, valida antes de escritura atómica, conserva archivo corrupto ante fallo de lectura; MainActivity.kt (80e3fa6) utiliza update para cambios de guest, entrada/salida y conciliación de recompensas. Aún E/S síncrona; lock es intraproceso, no cubre Godot ni reset multiarchivo.
- KnowledgeProgressStore.kt (a97ce1d), MochiArtStudioSection.kt (34d694d), Arcade3DLauncher.kt (e5297b4): usan scope común y conservan los namespaces legados de ambos modos. LocalProgressStoreTest.kt (a9fbf19): tres pruebas de aislamiento, compatibilidad, actualización y fallo; no ejecutadas.
- IMPORTANTE: LocalProgressStore soporta identidad Google pero aún no alimenta AuthenticatedMentiApp/MentiViewModel. No sustituir datos autoritativos de Firestore con GuestProgress ni copiar saldos/evaluaciones; no activar backup remoto con este esquema parcial. Próximo: inventariar modelo DashboardData y repositorio, diseñar migración idempotente y contratos locales equivalentes, luego conectar navegación común; mantener autenticación, reglas y firma. Backup debe ser explícito, versionado, acotado, vinculado al UID, sin exportar datos guest ni importar Koins no verificados a ledger. No hay backup Google nuevo funcionando ni paridad final. PR #18 sin merge, pruebas Gradle/Firestore/Godot pendientes, sin APK final.


### Paridad invitado / Google — entrada prioritaria y navegación compartida
- AuthScreen.kt (843e086): por petición explícita, botón primario de 68 dp y tipografía titleLarge en negrita «Iniciar sin registrarse», seguido de Google secundario de 54 dp; sin auto-login cuando hay opción local. strings.xml (743ca36): «Iniciar con Google». MainActivity.kt (e16be2b): mantiene entrada local destacada si Firebase no está configurado; no simula Google en ese caso. Conserva aviso de pérdida local y autenticación real.
- MainActivity.kt (7585ea1, 3c3787e): extrae KianiNavigationFrame y navigateKianiTab compartidos: cinco tabs Inicio/Aprender/Mochi/Tutor IA/Perfil, barra inferior en teléfono y rail desde 680 dp, mismos iconos, semántica, restauración de rutas y tags. Preserva NavHost y overlays autenticados existentes. GuestHomeScreen.kt (2f01ff7, f53bf07): utiliza mismo frame y NavHost, Inicio y Progreso locales, biblioteca bajo Aprender, tienda/arte/arcade bajo Mochi, salida y borrado bajo Perfil. Los destinos leen estado actualizado; subpestañas usan rememberSaveable. Se conserva contenido local anterior sin requerir cuenta. No se declara que las pantallas internas o funcionalidades sean idénticas todavía; Google sigue utilizando su repositorio autenticado.
- GuestNavigationParityTest.kt (605a08b y ajuste de tema): prueba UI de cinco tabs, biblioteca, conservación de subpestaña, tutor, arcade/tienda y perfil. Pendiente ejecución CI y prueba física de tamaños, accesibilidad, retorno y login; no se ha verificado compilación. No APK final, no cambios a firma/Firestore ni merge de PR #18. Próximo: unificar componentes de contenido y migración de datos autenticados sin pérdida, adaptar ajustes y progresión al motor común y diseñar backup opcional con autorización UID. 


### Paridad invitado / Google — configuración visual compartida
- ProfileScreen.kt (f39752b): extrae ProfileAccessibilityCard para reutilizar exactamente los controles existentes de tema claro/oscuro/sistema, contraste, tipografía, tamaño de texto y vibración. GuestHomeScreen.kt (5488cff) y MainActivity.kt (6907846): conectan la misma tarjeta y AccessibilityPreferences local del dispositivo en Perfil de invitado, sin autenticación ni llamadas remotas adicionales. La preferencia de accesibilidad es del dispositivo, no un perfil académico. No se habilitan paletas de pago hasta implementar el mismo derecho de compra en modo local; no se afirma equivalencia de personalización completa.
- ProfileAccessibilityParityTest.kt (460978a): prueba Compose de interacción de los controles sin cuenta. Pendiente ejecutar CI y comprobar persistencia y visualización en teléfono. Continúan pendientes equivalencia de pantallas académicas, evaluación y economía, catálogo completo, adaptación de cuentas Google a almacenamiento local-first y respaldo autorizado, IA/3D de release y pruebas integrales. No se modificó Firestore ni se generó APK. PR #18 sin merge.


### Cierre de mejoras de acceso, navegación y accesibilidad (pendiente validación)
- AuthScreen.kt (8560a5f), GoogleAuthHelper.kt (95da68b, 95dc61d), MainActivity.kt (35b6b92, e345640): pantalla única incluso sin Firebase/OAuth, botón Google deshabilitado con explicación, entrada local siempre disponible, altura mínima en vez de fija, protección de doble clic, cancelación coroutine propagada y mensajes de error sin detalles sensibles. No se probó autenticación real ni se cambió firma/App Check.
- GuestHomeScreen.kt (1dc6299): lección en overlay de pantalla completa como Google, conserva NavHost; MainActivity.kt (35b6b92): etiquetas de navegación con semántica no duplicada y dos líneas. ProfileScreen.kt (fa906d2), AccessibilityPreferences.kt (822c736), MainActivity.kt (38f7f58), Type.kt (1f68dd1): restablecimiento atómico de ajustes, normalización de escala/paleta y cobertura de estilos faltantes. GuestCosmetics.kt (adbd838), GuestSharedShopPanel.kt (c5dbbd6), MainActivity.kt (13ce293): paletas con catálogo/precio compartido. backup_rules.xml (57a98bf), data_extraction_rules.xml (a807c97): excluyen preferencias visuales del backup Android; son del dispositivo. Pendientes pruebas de UI, navegación, recuperación de datos y accesibilidad física. No se afirma 100% certificado.

### Unificación real de Mochi, juegos y arte
- Propietario aclara: no dos aplicaciones paralelas; un solo conjunto de pantallas y motor, variación únicamente en identidad y respaldo. PetWorldScreen.kt (195b135, 3bc97dd, 3115cca): extrae SharedMochiWorld; ambos accesos usan mismos ocho espacios, tienda, vestidor, animaciones, arcade 2D/3D y estudio de arte; agrega regalo y diálogo de cambio de nombre compartidos. GuestHomeScreen.kt (997abf4, d662a58): elimina pantalla de mascota duplicada, usa adaptador local, preserva colección de beta y granja local. MainActivity.kt (9a4c38b): conecta renombrado con repositorio existente. No se reemplaza aún el repositorio Google ni se igualan sus datos académicos.
- LocalMochiState.kt (194bdfd, e07691c), GuestProgressStore.kt (0d895fc): formato v9 retrocompatible, persiste necesidades, atributos, XP/evolución, nombre, diálogo, regalos, decoración, vivienda e inventario; usa MochiPetEngine común para cuidados y valida compras/consumos. Saldo derivado de compras y evidencia, sin alterar ledger Google. Falta equivalencia de progresión académica, generación de minijuegos adaptativos, charla IA, incubación, recuperación por ausencia, tienda de ventajas y reglas de precios/migración; la granja 2D y colección beta siguen como contenido adicional del invitado. No se declara paridad completa.
- MochiArcadeSection.kt (552a2e4): conserva sesión de parejas y razonamiento ante recreación Android con estado guardable, no guardado permanente de todas las partidas. MochiArtStudioSection.kt (12af39f): informa fallo de persistencia de récord y permite reintentar antes de siguiente ronda. Sigue pendiente persistencia de dibujos, QA reconocimiento, compilación/exportación y pruebas físicas Godot; 3D y modelo artístico siguen experimentales. GuestNavigationParityTest.kt (3218c7a) adapta comprobaciones al mundo común; LocalMochiActionsTest.kt (07d0342) agrega tres pruebas de motor, inventario, persistencia. No ejecutadas. No APK final ni merge. Próxima prioridad: completar las diferencias reales descritas antes de afirmar 100%; mantener UI/motor compartidos y desacoplar backup del repositorio de cuenta.


### Cierre de desarrollo: acceso, navegación y usabilidad
- MainActivity.kt (3c52c18) + GuestHomeScreen.kt (9e732f6): un único KianiRouteHost registra las seis rutas (cinco tabs y progreso), usa callback actualizado para el contenido de cada adaptador y comparte el frame. Mochi vuelve a la ruta de origen también en invitado; el overlay conserva el grafo debajo, oculta semántica del fondo y deshabilita acciones de navegación. El BackHandler de lección local queda sobre el NavHost. Las pantallas académicas internas aún no son equivalentes; no confundir grafo compartido con toda la app unificada.
- AuthScreen.kt (55fd916): layout compacto para pantallas <650 dp de alto o <360 dp de ancho, botones expansibles y desplazables con fuentes grandes, error anunciado como live region; CredentialManager no disponible deja Google deshabilitado, sin impedir acceso local. MainActivity.kt (0b41b46): reintenta lectura local antes de sugerir recuperación destructiva. No se cambia firma, proveedor ni App Check. Autenticación Google real requiere dispositivo/credenciales configurados y sigue sin validación física.
- AccessibilityPreferences.kt (1061640, 133fe5f): manejo de fallos de E/S sin cancelar la aplicación, reintento local con espera acotada por intento, valores predeterminados no sobrescriben preferencias guardadas, fallo de escritura visible (MainActivity.kt 0b41b46). Theme.kt (34a6782): parejas de primer plano/fondo coherentes con las paletas Esmeralda y Atardecer; cálculo independiente de ocho pares de color entre 4.70:1 y 10.13:1. No equivale a auditoría WCAG de toda la interfaz.
- AuthAndSharedNavigationTest.kt (d51505e) y AccessibilityCompletionTest.kt (b082475): cinco casos de regresión sobre acceso local sin Firebase en pantalla compacta, preservación de destino/overlay, contraste de paletas, 15 roles tipográficos y persistencia/normalización/reset de ajustes. Pendientes ejecución Android/Robolectric y comprobación física con TalkBack, rotación, tamaños de pantalla y Google OAuth. El entorno de edición no dispone de Gradle/SDK Android; no hay certificación 100% ni APK final. No se fusionó PR #18 ni contrató servicio nuevo. Prioridad posterior: terminar Mochi/arcade/arte y el almacenamiento realmente común; Google todavía usa el repositorio autenticado anterior.


### Mochi y arcade/arte — cierre incremental de funciones
- LocalMochiState.kt (867e498), GuestProgressStore.kt (7c63067), MainActivity.kt (4207f87): aplica recuperación suave del motor compartido al entrar en sesión local y XP de mascota por primera práctica completada (+15, no equivale a aprobar), sin repetir recompensas ni tocar el saldo. PetWorldScreen.kt (c9037ca) y MentiFirestoreRepository.kt (e03629d): juguete permanente utilizable en sala compartida, no se consume por jugar en Google. No se alteran reglas de ledger ni calificaciones.
- LocalArtGallery.kt (f392986), MochiArtStudioSection.kt (606c549): guardar explícitamente, ver y eliminar una imagen PNG por perfil, hasta 512 px por lado / 2 MiB, escritura atómica y almacenamiento noBackupFilesDir. Reemplazo y borrado confirmados; no se conservan trazos editables ni se promete backup Google implementado. GuestGameStorage.kt (fb27ed2, 9246e0e): reset elimina dibujo y metas de arcade. Compresión/escritura pequeñas aún síncronas; falta perfilado físico.
- ColorSortArcade.kt (483a8c6, 2282531), ColorSortRules.kt (60e7a59), MochiExpeditionArcade.kt (d9bb0e5, d73814c), MochiExpeditionRules.kt (73d3a7f): estados de juego guardables ante recreación Android, validación de restauración, historial de deshacer limitado y retorno correcto al primer mapa. No equivale a guardar partida tras cierre voluntario de diálogo o reinicio del dispositivo. Comprobación efectivamente ejecutada con kotlinc/JVM sobre copias de las reglas puras: BFS encontró solución en los 3 niveles y 3 mapas; 1.647 estados distintos probados en round-trip y entradas inválidas rechazadas. No se compiló Android/Compose.
- LocalArcadeAchievements.kt (9b906bf), MochiArcadeSection.kt (3a9dc25), PetWorldScreen.kt (ec6cc28): cinco metas distintas, avance persistente por perfil, desbloqueo de emote Salto de campeón al superar los cinco juegos (razonamiento requiere todas las respuestas correctas), reintento de guardado; no da Koins por repetir ni modifica notas. LocalMochiGameCompletionTest.kt (a1745bd): 3 pruebas Robolectric añadidas, pendientes ejecución.
- No se puede declarar 100% de paridad funcional: quedan incubación/diálogo IA y minijuegos adaptativos del mismo motor, economía de ventajas, contenido legado de granja/emotes, persistencia de sesiones completas, reconocimiento y 3D en dispositivos reales, copia Google opcional, pruebas Android y Godot. No APK final ni merge. No servicio adicional contratado. La prioridad sigue siendo cerrar estos bloqueos antes de pasar a otros módulos.


### Mochi / videojuegos / arte — incubación, conversación y reanudación durable
- LocalMochiState.kt (1527933), GuestProgressStore.kt (3b2b390), ProfileRevealAndHatchScreen.kt (7805df2), MainActivity.kt (f91ea01, 4d12975): esquema v10, invitados nuevos y reset confirmado usan la misma ceremonia de tres toques y nombre de Google; los perfiles v1-v9 conservan la mascota nacida. La incubación es idempotente y el cuidado/XP de mascota se bloquea mientras sea huevo. No se modifica la firma ni la configuración Firebase.
- MochiLocalDialogue.kt (f80d054), GuestHomeScreen.kt (39f479e), GeminiAiRepository.kt (49d35ed): mismo diálogo contextual local para ambos accesos, sustituye la llamada de IA remota de conversación breve de mascota por respuestas no generativas según habitación, necesidades y aprendizaje. Evita repetición inmediata y no altera el Tutor IA. Google todavía escribe su estado en Firestore. Comprobación ejecutada con kotlinc/JVM sobre copia textual del nuevo motor: 243 combinaciones de contexto, alimentación, energía y clases, con respuesta no vacía, alternancia y límite 240 caracteres; PASS. No equivale a prueba Android.
- LocalTopicArcade.kt (c0c90d5), PetWorldScreen.kt (5eacc5a): nueve misiones educativas comunes sin red, estrellas de práctica, pistas y explicación; sin notas ni Koins. Google mantiene también sus minijuegos generativos de temas propios; aún falta unificar ese motor académico, no se declara equivalencia total.
- LocalArcadeCheckpoints.kt (bf20ab7), GuestGameStorage.kt (a178fe4), MochiArcadeSection.kt (26e8420), ColorSortArcade.kt (10f35ab), MochiExpeditionArcade.kt (24ba58f): guardado manual y reanudación tras cerrar el juego, cinco slots privados por perfil, atomicidad y límite 8 KiB por slot. Memoria restaura parejas, razonamiento preguntas ya evaluadas, colores tablero/nivel, expedición posición/vidas/estrellas. No conserva selección temporal ni historial de deshacer entre reinicios. No se otorgan Koins ni calificaciones. Reset de invitado borra solo sus slots.
- PetWorldScreen.kt (20f8e46), GuestHomeScreen.kt (0fb3f82): muestra fallo de escritura local en mundo compartido. Arcade3DLauncher.kt (25ad05c) y MochiArtStudioSection.kt (223a135): explican disponibilidad del paquete 3D/modelo de reconocimiento, alternativa ligera, nombres accesibles de colores. MochiParityClosureTest.kt (4ce1884): tres pruebas añadidas, sin ejecutar por ausencia del SDK y Gradle. Continúa pendiente compilación Android, exportación/empaquetado y prueba física Godot y QuickDraw; no se certifican estos módulos al 100%. No APK final, no merge, no contratación nueva. No iniciar economía/educación como prioridad hasta verificar estos módulos.

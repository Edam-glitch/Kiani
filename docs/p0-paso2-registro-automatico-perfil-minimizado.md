# P0 · Paso 2 — Registro automático Google → formulario → perfil educativo minimizado (sin edad)

**Fecha:** 2026-12-06
**Estado:** propuesta textual. **No aplicada, no compilada, no probada, no desplegada, no fusionada.**
**Modelo usado:** `opencode/deepseek-v4.1-flash-free`. Cero gastos, sin APK, sin publicación, sin secretos.

---

## 0. Límites de esta sesión y contexto histórico

### 0.1 Lo que no se pudo verificar

- No hay shell ni `git` ejecutable: `opencode.json` deniega `tool.use shell:*`. No se pudo abrir `.git/*` (lectura denegada).
- **No se verificó el commit `49ed3556bedf28be09653d34efdb88b7ebadb5e3`.** No se afirma que el árbol visible sea ese commit ni que sea `HEAD`.
- Tampoco se verificó ningún run de CI de esta propuesta. **No se ejecutó** `gradle :app:testDebugUnitTest`, `node --test firestore.test.js`, el emulador Firestore ni `compile_applet`.
- El checkout visible se describe solo por los archivos leídos en esta sesión. Si la rama objetivo difiere, los diffs deben reconciliarse por contenido antes de aplicarse.

### 0.2 Uso del snapshot

`docs/p0-contexto-codigo-actual.md` se usa **solo como contexto histórico**. Ese documento describe reglas con `electronicConsents`, `basicEnrollments`, `registrationAuthorizations` y claims de autorización que **no están presentes en el `firestore.rules` visible** de esta sesión. **No se afirma que el snapshot sea `HEAD`.** No se copian sus decisiones como si fueran el estado actual.

Esta propuesta **sustituye**, para el alta ordinaria, lo que las propuestas previas `docs/p0-paso2-parche-transicion-perfil.md` y `docs/p0-paso2-validadores-perfil-ia.md` planteaban con matrícula mínima y autorización de registro confiable. Aquellos documentos conservan valor como antecedente y para el diseño de IA; no se presentan como estado aplicado.

### 0.3 Estado visible relevante

| Archivo | Hallazgo leído |
|---|---|
| `app/src/main/java/com/example/MainActivity.kt:168-193` | Con usuario autenticado se monta `AuthenticatedMentiApp`; no hay compuerta de consentimiento. |
| `MainActivity.kt:291-303` | Si no hay perfil o `onboardingCompleted` es falso, se muestra `OnboardingScreen`; el formulario pide apodo, edad, género y grado. |
| `app/src/main/java/com/example/ui/screens/OnboardingScreen.kt:79-94, 198-221, 380-401` | Formulario de 5 pasos con paso de edad obligatorio (`MIN_AGE..MAX_AGE`). |
| `app/src/main/java/com/example/data/repository/MentiFirestoreRepository.kt:257-359` | `saveOnboardingProfile` exige edad, la valida y la escribe en `users/{uid}`. |
| `app/src/main/java/com/example/data/model/DomainModels.kt:138-186` | `StudentProfile.age: Long = 16L`; la edad es parte del modelo y tiene un valor por defecto que puede parecer real. |
| `firestore.rules:45-81` | `isValidStudentProfile` exige `age` entre 10 y 120. |
| `firestore.rules:92-97` | `isAllowedProfileAction` permite cambiar `age`. |
| `firestore.rules:314-344` | `users/{uid}` exige edad en creación y actualización; no hay consentimiento ni revocación. |
| `firestore.rules:467-481` | `tutor_messages` permite escritura a cualquier propietario autenticado; no hay autorización de IA externa. |
| `firestore.test.js:40-78` | El fixture `validProfilePayload` incluye `age: 16`. |
| `firestore.test.js:563-580, 797-843` | Varias pruebas dependen de edades concretas (42, 120, 121, 9, 22, 16). |
| `app/src/test/java/com/example/KianiOnboardingUiTest.kt:68-97` | La prueba del formulario exige el campo de edad y espera `22`. |
| `app/src/main/java/com/example/data/repository/GeminiAiRepository.kt:492, 790` | Los prompts envían `profile.age` tal cual. |
| `app/src/main/java/com/example/data/repository/GeminiAiRepository.kt:285-299, 354-367` | Los prompts de diagnóstico también envían edad. |
| `app/src/main/java/com/example/data/repository/LocalDiagnosticQuestions.kt:131` | La selección local usa `age >= 16` además del grado. |
| `app/src/main/java/com/example/ui/screens/HomeScreen.kt:294` | `TopicDiscoveryCard` recibe `profile.age`. |
| `app/src/main/java/com/example/ui/components/TopicDiscovery.kt:60-63` | La sugerencia de temas filtra por `minimumAge`. |

### 0.4 Lo que no se toca

- Google Sign-In con `CredentialManager`, App Check al inicio, Firestore con base nombrada, `PrivacySanitizer`, `RequestDeduplicator`, guardas anti-duplicado del diagnóstico, evaluaciones inmutables y ledger append-only.
- No se añade perfil local (Room/DataStore/SharedPreferences) ni un segundo shell de navegación.
- No se editan archivos de producción en esta sesión. Los diffs son textuales.

---

## 1. Decisión propuesta

### 1.1 Flujo

```text
Google Sign-In (CredentialManager)
  → pantalla de consentimiento declarado     (antes del formulario; §5.3.4)
  → electronicConsents/{uid}                  (declaración, revocable, sin edad)
  → formulario: apodo, género opcional, grado (sin edad)
  → users/{uid}                               (perfil educativo minimizado)
  → diagnóstico
  → Mochi y resto de la app
```

La compuerta de consentimiento y el formulario son pantallas consecutivas del mismo flujo de alta; el consentimiento se confirma antes de escribir el perfil. La compuerta vive en `MainActivity`/UI (§5.3.4) y no modifica la navegación de 5 pestañas.

No hay `basicEnrollments`, no hay `registrationAuthorizations` y no hay aprobación administrativa para registrarse. La autorización de IA externa es un artefacto **separado y opcional** que no condiciona el registro educativo.

### 1.2 Qué se elimina del camino de registro

1. **Edad exacta y fecha de nacimiento:** no se piden, no se guardan y no se envían a modelos externos.
2. **Matrícula separada:** el grado forma parte del perfil; no se crea un documento `basicEnrollments`.
3. **Autorización administrativa de registro:** no hay consola de operador ni `registrationAuthorizations` para crear el perfil.
4. **Verificación de edad educativa:** no se infiere edad a partir del grado ni se usa el grado como prueba de edad.

### 1.3 Qué se conserva

- Consentimiento legal aplicable como **declaración registrada y revocable**, no como prueba de representación.
- Aislamiento por UID en consentimiento, perfil y subcolecciones.
- Revocación explícita que detiene escrituras y llamadas a IA; no borra datos automáticamente.
- Recompensas, XP, rachas, Koins y evaluaciones con sus protecciones actuales.
- Bloqueo de IA externa sin autorización independiente. Sin emisor confiable, la IA externa queda desactivada.

---

## 2. Contrato de datos minimizado

### 2.1 `electronicConsents/{uid}`

Documento mínimo, separado del perfil, sin PII y legible solo por su propietario.

| Campo | Tipo | Obligatorio | Regla |
|---|---|---|---|
| `userId` | string | Sí | Debe ser igual a `request.auth.uid` y al ID del documento. |
| `policyVersion` | string | Sí | Versión exacta vigente, por ejemplo `minimized-education-v1`. |
| `evidence` | string | Sí | Solo `declaration_only`. No existe `verified` escribible por cliente. |
| `declaredRole` | string | Sí | `self` o `guardian`. **No cambia permisos.** |
| `acceptedAt` | timestamp | Sí | `request.time` en la aceptación. |
| `revoked` | bool | Sí | `false` al aceptar; `true` al revocar. |
| `revokedAt` | timestamp | No | Solo al revocar. |

**No se guardan** aquí: edad, fecha de nacimiento, nombre real, correo, teléfono, documento, foto, género, grado, saldo, evaluaciones ni mensajes.

`declaredRole=guardian` es una **declaración de quien acepta**, no una prueba de representación legal. No desbloquea ninguna función adicional frente a `self`.

### 2.2 `users/{uid}` — perfil educativo minimizado

Se conservan los campos pedagógicos y de gamificación existentes, pero **la edad deja de ser obligatoria y deja de escribirse en perfiles nuevos**.

Campos de identidad educativa que se conservan:

- `userId`, `nickname` (saneado), `gender` (opcional, por defecto `prefiero_no_responder`), `grade`.
- `onboardingCompleted`, `testCompleted`, campos pedagógicos y de gamificación.
- `createdAt`, `updatedAt`.

Campos que **no** se guardan en perfiles nuevos:

- `age`, fecha de nacimiento, nombre legal, correo, teléfono, foto, dirección, institución, documentos.

Compatibilidad: un perfil antiguo puede conservar `age`; las reglas lo toleran si está presente y es válido, pero no lo exigen y no permiten añadirlo a perfiles nuevos. La migración para borrar la edad de documentos históricos **no forma parte de este parche**.

### 2.3 `aiAuthorizations/{uid}` — autorización independiente de IA externa

Solo para IA externa. No condiciona el registro, el diagnóstico local, el progreso, Mochi, Koins ni las recompensas.

| Campo | Tipo | Regla |
|---|---|---|
| `userId` | string | Igual al UID. |
| `issuer` | string | `kiani-trusted-ai-issuer-v1`. |
| `audience` | string | `kiani-external-ai-v1`. |
| `status` | string | `active`. |
| `eligible` | bool | `true`. El emisor confiable afirma elegibilidad; la app no guarda edad. |
| `sequence` | int | `>= 1`. |
| `issuedAt` | timestamp | No futuro. |
| `expiresAt` | timestamp | Futuro. |

- El cliente puede **leer** su propio documento para mostrar el estado.
- El cliente **no puede** crear, actualizar, listar ni borrar este documento.
- No hay consola manual: el emisor debe ser automatizado o un backend ya existente. Si no existe, el documento no existe y la IA externa permanece desactivada.
- Esta autorización no sustituye los términos del proveedor de IA ni la revisión jurídica.

### 2.4 Lo que no se almacena

- No se guarda la edad en `electronicConsents`, `users` (perfiles nuevos) ni `aiAuthorizations`.
- No se guarda el nombre, correo o foto de la cuenta Google; solo se usa el UID autenticado.
- No se crea un perfil local independiente.
- No se guardan mensajes de tutor sin consentimiento activo y autorización de IA.

---

## 3. Consentimiento: qué es y qué no es

### 3.1 Declaración, no prueba

`electronicConsents/{uid}` registra que la persona aceptó una versión de la política y qué rol **declara**. No verifica:

- la edad real;
- la identidad;
- que quien acepta sea el representante legal;
- que el menor tenga autorización parental verificable.

Por eso `evidence` solo puede ser `declaration_only` y el copy nunca debe decir “autorización verificada” ni “representante comprobado”.

### 3.2 Efecto del rol declarado

`self` y `guardian` reciben **el mismo** conjunto de funciones educativas minimizadas. El rol no se usa para conceder permisos, recompensas ni IA. Se guarda solo para transparencia y para una futura revisión jurídica. Si se necesitara una verificación real de representación, debería ser un documento aparte escrito por un emisor confiable; no se implementa aquí.

### 3.3 Revocación y reconsentimiento

- Revocar escribe `revoked=true` y `revokedAt=request.time`; no borra el perfil ni las recompensas.
- Con la revocación, las **escrituras** de perfil y subcolecciones se deniegan; las llamadas a IA se bloquean.
- El titular puede seguir leyendo y eliminando sus propios datos cuando la regla lo permita; el borrado completo/exportación requiere backend y no se declara implementado.
- El reconsentimiento es explícito: actualiza la misma declaración con una nueva `acceptedAt`, `revoked=false` y sin `revokedAt`. Nunca es automático.
- Un cambio de `policyVersion` exige reconsentimiento: la versión anterior deja de ser activa.

### 3.4 Límite legal que no se oculta

La eliminación de la edad y la declaración de rol **no convierten el flujo en consentimiento parental verificable**. Sujetos a revisión jurídica:

- Ley 1581 de 2012 y la exigencia de autorización para el tratamiento de datos de menores en Colombia.
- COPPA y GDPR/Art. 8 cuando el público incluya menores de las edades aplicables.
- Términos de Gemini/Firebase AI Logic, que restringen el público menor de 18 según `docs/commercial-release-compliance.md:30-34`.

**No se afirma cumplimiento legal.** Si el producto se ofrece a menores, este flujo por sí solo no satisface la autorización verificable del representante. Antes de publicar se requiere revisión jurídica y, si corresponde, un mecanismo de consentimiento verificable o un cambio de público/alcance. La ausencia de edad impide además aplicar un régimen diferenciado por edad; por eso la app debe asumir que cualquier usuario puede ser menor y mantener la IA externa desactivada, sin publicidad ni cesión de datos.

---

## 4. Flujo, estados y escrituras

### 4.1 Estados

| Estado | Qué ve la persona | Qué puede hacer |
|---|---|---|
| `Loading` | indicador breve | nada |
| `Error` | error no bloqueante con reintento y cerrar sesión | reintentar o salir |
| Sin consentimiento | primer paso del onboarding: resumen + aceptación | aceptar o salir; no se crea perfil |
| Consentimiento activo, sin perfil | formulario (apodo, género opcional, grado) | crear perfil |
| Revocado | pantalla de consentimiento revocado | reconsentir explícitamente o salir |
| Versión de política antigua | pantalla de reconsentimiento | aceptar la versión vigente o salir |
| IA externa sin autorización | funciones de IA desactivadas con motivo | usar contenido local; no se llama al modelo |

### 4.2 Orden de escrituras

1. Se escribe y confirma `electronicConsents/{uid}`.
2. Solo después se escribe `users/{uid}`.

No se deben escribir ambos documentos en una sola transacción/batch: las reglas evalúan `hasActiveConsent` contra el estado confirmado. Si el perfil falla, el consentimiento puede quedar registrado; la persona reintenta el formulario. Si el consentimiento falla, no se escribe el perfil.

### 4.3 Sin conexión

Sin red no se puede leer ni crear el consentimiento. La app debe mostrar reintento/cerrar sesión; **no** debe crear un perfil local ni un consentimiento local que luego se considere válido. El contenido offline existente puede seguir disponible solo si no requiere un perfil sincronizado.

### 4.4 Copy mínimo (propiedad de ChatGPT)

El texto debe incluir, sin ambigüedad:

- “No guardamos tu edad.”
- “Esta aceptación es una declaración; no verifica tu edad ni que seas representante legal.”
- “Puedes revocar el consentimiento cuando quieras.”
- “Sin autorización independiente, la IA externa permanece desactivada.”

No debe decir “verificado”, “representante comprobado” ni “autorización parental aprobada”.

---

## 5. Diffs concretos (textuales, no aplicados)

> Los números de línea corresponden al checkout visible de esta sesión. La rama objetivo puede haber desplazado las anclas; reconciliar por contenido.

### 5.1 `firestore.rules`

#### 5.1.1 Helpers de consentimiento y de IA

Insertar después de `isBoundedIntList` (`firestore.rules:39-41`), antes de `// --- ENTITY VALIDATION HELPERS ---`:

```diff
+    // --- CONSENT AND EXTERNAL AI HELPERS ---
+    // A consent document is a declaration, never proof of age or guardianship.
+    function consentPath(userId) {
+      return /databases/$(database)/documents/electronicConsents/$(userId);
+    }
+
+    function aiAuthorizationPath(userId) {
+      return /databases/$(database)/documents/aiAuthorizations/$(userId);
+    }
+
+    function hasActiveConsent(userId) {
+      let path = consentPath(userId);
+      return exists(path) &&
+             get(path).data.userId == userId &&
+             get(path).data.policyVersion == 'minimized-education-v1' &&
+             get(path).data.evidence == 'declaration_only' &&
+             get(path).data.revoked == false;
+    }
+
+    function isOwnerWithConsent(userId) {
+      return isOwner(userId) && hasActiveConsent(userId);
+    }
+
+    function isValidConsent(data, userId) {
+      return data.userId == userId &&
+             data.policyVersion == 'minimized-education-v1' &&
+             data.evidence == 'declaration_only' &&
+             data.declaredRole in ['self', 'guardian'] &&
+             data.revoked is bool &&
+             data.acceptedAt is timestamp &&
+             data.acceptedAt <= request.time &&
+             (!('revokedAt' in data) || data.revokedAt is timestamp);
+    }
+
+    function hasIndependentAiAuthorization(userId) {
+      let path = aiAuthorizationPath(userId);
+      return hasActiveConsent(userId) &&
+             exists(path) &&
+             get(path).data.userId == userId &&
+             get(path).data.issuer == 'kiani-trusted-ai-issuer-v1' &&
+             get(path).data.audience == 'kiani-external-ai-v1' &&
+             get(path).data.status == 'active' &&
+             get(path).data.eligible == true &&
+             get(path).data.sequence is int && get(path).data.sequence >= 1 &&
+             get(path).data.issuedAt is timestamp &&
+             get(path).data.expiresAt is timestamp &&
+             get(path).data.expiresAt > request.time;
+    }
```

#### 5.1.2 Colección de consentimiento

Insertar antes de `// --- USER PROFILE & NESTED SUBCOLLECTIONS ---` (`firestore.rules:312`):

```diff
+    // --- DECLARED CONSENT (NO AGE, NO GUARDIAN PROOF) ---
+    match /electronicConsents/{userId} {
+      allow get: if isOwner(userId) && isValidId(userId);
+      allow list: if false;
+
+      allow create: if isOwner(userId) &&
+                      isValidId(userId) &&
+                      incoming().keys().hasAll(['userId', 'policyVersion', 'evidence', 'declaredRole', 'acceptedAt', 'revoked']) &&
+                      incoming().keys().hasOnly(['userId', 'policyVersion', 'evidence', 'declaredRole', 'acceptedAt', 'revoked']) &&
+                      isValidConsent(incoming(), userId) &&
+                      incoming().acceptedAt == request.time &&
+                      incoming().revoked == false;
+
+      // Explicit revocation. The document is never deleted.
+      allow update: if isOwner(userId) &&
+                      isValidId(userId) &&
+                      existing().revoked == false &&
+                      incoming().diff(existing()).affectedKeys().hasOnly(['revoked', 'revokedAt']) &&
+                      incoming().revoked == true &&
+                      incoming().revokedAt == request.time &&
+                      isValidConsent(incoming(), userId);
+
+      // Explicit re-consent after revocation. It is never automatic.
+      // 'revokedAt' appears in the diff because it is deleted.
+      allow update: if isOwner(userId) &&
+                      isValidId(userId) &&
+                      existing().revoked == true &&
+                      incoming().diff(existing()).affectedKeys().hasOnly([
+                        'revoked', 'revokedAt', 'acceptedAt', 'policyVersion', 'declaredRole', 'evidence'
+                      ]) &&
+                      incoming().revoked == false &&
+                      !('revokedAt' in incoming()) &&
+                      incoming().acceptedAt == request.time &&
+                      isValidConsent(incoming(), userId);
+
+      allow delete: if false;
+    }
+
+    // --- EXTERNAL AI AUTHORIZATION (SEPARATE FROM EDUCATION) ---
+    // The owner may read the status; only a trusted issuer may write it.
+    match /aiAuthorizations/{userId} {
+      allow get: if isOwner(userId) && isValidId(userId);
+      allow list, create, update, delete: if false;
+    }
```

Notas:

- `policyVersion` exacta: si cambia, el consentimiento anterior deja de ser activo y se exige reconsentimiento.
- El cliente no puede escribir `aiAuthorizations`; las reglas sí pueden leerlo internamente con `get()`.
- No hay aprobación manual de registro. `aiAuthorizations` solo afecta a la IA externa.

#### 5.1.3 Edad fuera del perfil

`isValidStudentProfile` (`firestore.rules:45-81`):

```diff
-             data.age is int && data.age >= 10 && data.age <= 120 &&
+             (!('age' in data) || (data.age is int && data.age >= 10 && data.age <= 120)) &&
```

`isAllowedProfileAction` (`firestore.rules:92-97`):

```diff
-      return diffKeys.hasOnly(['nickname', 'age', 'gender', 'grade', 'onboardingCompleted', 'dailyGoalLessons', 'passingGrade', 'updatedAt']) ||
+      return diffKeys.hasOnly(['nickname', 'gender', 'grade', 'onboardingCompleted', 'dailyGoalLessons', 'passingGrade', 'updatedAt']) ||
```

Creación (`firestore.rules:318-332`):

```diff
       allow create: if isOwner(userId) &&
                        isValidId(userId) &&
+                       hasActiveConsent(userId) &&
-                       incoming().keys().hasAll(['userId', 'nickname', 'age', 'gender', 'grade', 'onboardingCompleted', 'testCompleted', 'xp', 'level', 'eduCoins', 'streakDays', 'passingGrade', 'createdAt', 'updatedAt']) &&
+                       incoming().keys().hasAll(['userId', 'nickname', 'gender', 'grade', 'onboardingCompleted', 'testCompleted', 'xp', 'level', 'eduCoins', 'streakDays', 'passingGrade', 'createdAt', 'updatedAt']) &&
-                       incoming().keys().hasOnly(['userId', 'nickname', 'age', 'gender', 'grade', 'onboardingCompleted', 'testCompleted', 'primaryApproach', 'secondaryApproaches', 'approachScores', 'strengths', 'strategies', 'profileExplanation', 'confidencePercent', 'evolutionNotice', 'xp', 'level', 'eduCoins', 'streakDays', 'longestStreak', 'streakProtectors', 'xpMultiplierRemaining', 'extraHints', 'dailyGoalLessons', 'dailyLessonsCompleted', 'lastActiveDate', 'activeDates', 'passingGrade', 'unlockedBadges', 'completedMissionsDate', 'completedMissionIds', 'claimedStreakMilestones', 'strategyEvidenceScores', 'subjectStrategyMap', 'stagnationAlertTopicId', 'createdAt', 'updatedAt', 'koinPolicy']) &&
+                       incoming().keys().hasOnly(['userId', 'nickname', 'gender', 'grade', 'onboardingCompleted', 'testCompleted', 'primaryApproach', 'secondaryApproaches', 'approachScores', 'strengths', 'strategies', 'profileExplanation', 'confidencePercent', 'evolutionNotice', 'xp', 'level', 'eduCoins', 'streakDays', 'longestStreak', 'streakProtectors', 'xpMultiplierRemaining', 'extraHints', 'dailyGoalLessons', 'dailyLessonsCompleted', 'lastActiveDate', 'activeDates', 'passingGrade', 'unlockedBadges', 'completedMissionsDate', 'completedMissionIds', 'claimedStreakMilestones', 'strategyEvidenceScores', 'subjectStrategyMap', 'stagnationAlertTopicId', 'createdAt', 'updatedAt', 'koinPolicy']) &&
```

Actualización principal (`firestore.rules:334-340`):

```diff
       allow update: if isOwner(userId) &&
                        isValidId(userId) &&
+                       hasActiveConsent(userId) &&
                        request.resource.data.userId == resource.data.userId &&
```

`allow get` del perfil se mantiene con `isOwner` para que el titular pueda leer sus datos aunque haya revocado; las escrituras se bloquean con `hasActiveConsent`. La app decide no montar el panel cuando el consentimiento está revocado.

#### 5.1.4 Matriz de subcolecciones

Las lecturas y borrados del propio titular se mantienen con `isOwner`; las **creaciones y actualizaciones** pasan a `isOwnerWithConsent`. No se cambia ninguna validación de entidad, economía ni evaluación.

| Bloque | Líneas visibles | Cambio |
|---|---|---|
| `pets` get/list | 350-351 | Sin cambio (`isOwner`). |
| `pets` create/update | 353-374 | `isOwner` → `isOwnerWithConsent`. |
| `pets` delete | 376 | Sin cambio (`isOwner`). |
| `topics` get/list | 381-382 | Sin cambio. |
| `topics` create/update | 384-405 | `isOwner` → `isOwnerWithConsent`. |
| `topics` delete | 407 | Sin cambio. |
| `evaluations` get/list | 512-513 | Sin cambio. |
| `evaluations` create | 515 | `isOwner` → `isOwnerWithConsent`. |
| `evaluations` update | 523 | Sigue `false`. |
| `evaluations` delete | 524 | Sin cambio. |
| `transactions` get/list | 529-530 | Sin cambio. |
| `transactions` create | 533 | `isOwner` → `isOwnerWithConsent`. |
| `transactions` update/delete | 541-542 | Siguen `false`. |
| `inventory` get/list | 547-548 | Sin cambio. |
| `inventory` create/update | 550-565 | `isOwner` → `isOwnerWithConsent`. |
| `inventory` delete | 567 | Sigue `false`. |
| `tutor_messages` get/list | 469-470 | Sin cambio (`isOwner`). |
| `tutor_messages` create | 472 | `isOwnerWithConsent` **y** `hasIndependentAiAuthorization`. |
| `tutor_messages` update | 479 | Sigue `false`. |
| `tutor_messages` delete | 480 | Sin cambio (`isOwner`), para permitir borrado propio. |

Diff del tutor:

```diff
-        allow create: if isOwner(userId) &&
+        allow create: if isOwnerWithConsent(userId) &&
+                         hasIndependentAiAuthorization(userId) &&
                          isValidId(messageId) &&
```

Lectura y borrado del historial se mantienen con `isOwner` para que el titular conserve acceso y pueda borrar sus mensajes. La **creación** de mensajes nuevos exige consentimiento activo y autorización de IA.

#### 5.1.5 Nota sobre Google-only

El `isSignedIn()` visible (`firestore.rules:11-13`) solo comprueba `request.auth != null`. La app usa exclusivamente Google, pero las reglas no lo exigen. Endurecerlo a `sign_in_provider == 'google.com'` es recomendable, pero obliga a actualizar todos los fixtures de `firestore.test.js`; se propone como cambio separado para no mezclarlo con este parche. No se afirma que el estado actual ya restrinja proveedores a nivel de reglas.

### 5.2 `firestore.test.js`

#### 5.2.1 Fixtures

```diff
 function validProfilePayload(uid, ts = pastDate()) {
   return {
     userId: uid,
     nickname: "Valentina",
-    age: 16,
     gender: "femenino",
     grade: "decimo",
@@
   };
 }
```

Añadir:

```js
function validConsentPayload(uid, overrides = {}) {
  return {
    userId: uid,
    policyVersion: "minimized-education-v1",
    evidence: "declaration_only",
    declaredRole: "self",
    acceptedAt: pastDate(),
    revoked: false,
    ...overrides,
  };
}
```

Sembrar consentimiento activo en `beforeEach` para las pruebas que no son de consentimiento:

```diff
 beforeEach(async () => {
   if (testEnv) {
     await testEnv.clearFirestore();
+    await testEnv.withSecurityRulesDisabled(async (ctx) => {
+      await ctx.firestore().doc(`electronicConsents/${ALICE_UID}`)
+        .set(validConsentPayload(ALICE_UID));
+    });
   }
 });
```

Las pruebas nuevas que verifican “sin consentimiento” deben borrar ese documento con `withSecurityRulesDisabled` antes de actuar.

#### 5.2.2 Pruebas existentes que deben cambiar

| Prueba visible | Cambio necesario |
|---|---|
| `Registration supports adult and independent learners...` (`563-580`) | Reemplazar por una prueba sin edad: crear perfil sin `age`, recorrer los 9 grados, rechazar `age` en creación, rechazar `grade` inválido y mantener el aislamiento de Bob. |
| `Fresh university profile...` (`797-818`) | Quitar `age: 22`; comprobar `saved.age` ausente, `grade`, `koinPolicy=1`, `eduCoins=0` y que no se puede inflar el saldo. |
| `Incomplete profile...` (`820-843`) | Quitar `age: 16` y `age: 22`; completar onboarding cambiando apodo, género y grado, sin edad. |
| Fixture `validProfilePayload` | Sin `age`; las pruebas de mascota/tema/evaluación no dependen de edad. |

Ninguna de estas pruebas se ejecutó en esta sesión.

#### 5.2.3 Pruebas nuevas propuestas

**F-01 — Sin consentimiento no hay perfil, con consentimiento sí, y la edad se rechaza**

```js
test("Age-free profile requires active consent and rejects a persisted age", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const profile = db.collection("users").doc(ALICE_UID);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().doc(`electronicConsents/${ALICE_UID}`).delete();
  });

  await assertFails(profile.set(validProfilePayload(ALICE_UID)));

  // Client-side creation must use the server timestamp; `pastDate()` only
  // works on documents seeded with security rules disabled.
  await assertSucceeds(db.collection("electronicConsents").doc(ALICE_UID)
    .set(validConsentPayload(ALICE_UID, { acceptedAt: serverTimestamp() })));
  await assertSucceeds(profile.set(validProfilePayload(ALICE_UID)));

  // A new profile cannot be created with age. Use Bob for a clean create.
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().doc(`electronicConsents/${BOB_UID}`)
      .set(validConsentPayload(BOB_UID));
  });
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bob.collection("users").doc(BOB_UID)
    .set({ ...validProfilePayload(BOB_UID), age: 22 }));
});
```

**F-02 — Aislamiento de consentimiento y perfil por UID**

```js
test("Consent and profile remain isolated by UID", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bob.collection("electronicConsents").doc(ALICE_UID).get());
  await assertFails(bob.collection("electronicConsents").doc(ALICE_UID)
    .update({ revoked: true, revokedAt: serverTimestamp() }));
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(bob.collection("users").doc(ALICE_UID)
    .set(validProfilePayload(ALICE_UID)));
  await assertFails(alice.collection("electronicConsents").get());
});
```

**F-03 — Revocación, datos conservados y reconsentimiento explícito**

```js
test("Revocation stops writes, keeps data, and reconsent is explicit", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const profile = db.collection("users").doc(ALICE_UID);
  const pet = profile.collection("pets").doc("companion");
  await assertSucceeds(profile.set(validProfilePayload(ALICE_UID)));
  await assertSucceeds(pet.set(validPetPayload(ALICE_UID)));

  await assertSucceeds(db.collection("electronicConsents").doc(ALICE_UID).update({
    revoked: true,
    revokedAt: serverTimestamp(),
  }));

  await assertFails(profile.update({ nickname: "Nuevo", updatedAt: pastDate() }));
  await assertFails(pet.update({ food: 50, updatedAt: pastDate() }));
  // Own read/delete remains available.
  await assertSucceeds(profile.get());
  await assertSucceeds(pet.delete());

  await assertSucceeds(db.collection("electronicConsents").doc(ALICE_UID).update({
    revoked: false,
    acceptedAt: serverTimestamp(),
    policyVersion: "minimized-education-v1",
    declaredRole: "self",
    evidence: "declaration_only",
    revokedAt: firebase.firestore.FieldValue.delete(),
  }));
  await assertSucceeds(profile.update({ nickname: "Nuevo", updatedAt: pastDate() }));
});
```

**F-04 — No se puede borrar el consentimiento ni falsificar evidencia**

```js
test("Consent cannot be deleted or forged as verified", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const consent = db.collection("electronicConsents").doc(ALICE_UID);
  // Uses the consent seeded in beforeEach. A client `set` over an existing
  // document is an update and is only allowed for revocation or re-consent.
  await assertSucceeds(consent.get());
  await assertFails(consent.delete());
  await assertFails(consent.update({ evidence: "verified", acceptedAt: serverTimestamp() }));
  await assertFails(consent.update({ declaredRole: "admin", acceptedAt: serverTimestamp() }));
});
```

**F-05 — IA externa sin autorización y con autorización vencida**

```js
test("External AI is denied without a separate trusted authorization", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const user = db.collection("users").doc(ALICE_UID);
  const msg = user.collection("tutor_messages").doc("msg_1");
  const payload = { userId: ALICE_UID, sender: "user", text: "¿Qué es una célula?", createdAt: pastDate() };
  await assertSucceeds(user.set(validProfilePayload(ALICE_UID)));

  await assertFails(msg.set(payload));
  await assertFails(db.collection("aiAuthorizations").doc(ALICE_UID).set({
    userId: ALICE_UID, issuer: "kiani-trusted-ai-issuer-v1",
    audience: "kiani-external-ai-v1", status: "active", eligible: true,
    sequence: 1, issuedAt: pastDate(), expiresAt: new Date(Date.now() + 600_000),
  }));

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().doc(`aiAuthorizations/${ALICE_UID}`).set({
      userId: ALICE_UID, issuer: "kiani-trusted-ai-issuer-v1",
      audience: "kiani-external-ai-v1", status: "active", eligible: true,
      sequence: 1, issuedAt: pastDate(), expiresAt: new Date(Date.now() + 600_000),
    });
  });
  await assertSucceeds(msg.set(payload));

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().doc(`aiAuthorizations/${ALICE_UID}`)
      .update({ expiresAt: pastDate() });
  });
  await assertFails(user.collection("tutor_messages").doc("msg_2").set(payload));
});
```

**F-06 — Recompensas no dependen del consentimiento y siguen protegidas**

```js
test("Consent grants no rewards and the existing reward guards remain", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const user = db.collection("users").doc(ALICE_UID);
  await assertSucceeds(user.set(validProfilePayload(ALICE_UID)));

  const saved = (await user.get()).data();
  assert.equal(saved.eduCoins, 0);
  assert.equal(saved.xp, 0);
  assert.equal((await user.collection("transactions").get()).size, 0);

  await assertFails(user.update({ eduCoins: 15, updatedAt: pastDate() }));
  await assertFails(user.update({ xp: 600, updatedAt: pastDate() }));
  const tx = user.collection("transactions").doc("tx_fake");
  await assertFails(tx.set({
    userId: ALICE_UID, txType: "earn", amount: 15, reason: "Prueba",
    referenceKey: "tx_fake", balanceAfter: 15, createdAt: pastDate(),
  }));
});
```

**F-07 — Versión de política antigua exige reconsentimiento**

```js
test("An old policy version is inactive until explicit reconsent", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().doc(`electronicConsents/${ALICE_UID}`).set(
      validConsentPayload(ALICE_UID, { policyVersion: "old-version" })
    );
  });
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID)));
});
```

**F-08 — Perfil legado con edad sigue actualizándose; la edad no se puede añadir**

```js
test("Legacy profile with age remains readable but age is not writable on create", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().doc(`users/${ALICE_UID}`).set({
      ...validProfilePayload(ALICE_UID), age: 16,
    });
  });
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const profile = db.collection("users").doc(ALICE_UID);
  await assertSucceeds(profile.update({ nickname: "Vale", updatedAt: pastDate() }));
  await assertFails(profile.update({ age: 22, updatedAt: pastDate() }));
});
```

**No ejecutadas.** Requieren emulador Firestore y `node`; no disponibles en esta sesión.

### 5.3 Kotlin

#### 5.3.1 Modelo de consentimiento

Nuevo `app/src/main/java/com/example/data/model/ConsentRecord.kt`:

```kotlin
package com.example.data.model

enum class DeclaredRole(val wire: String) {
    SELF("self"),
    GUARDIAN("guardian");

    companion object {
        fun fromWire(raw: String?): DeclaredRole =
            entries.firstOrNull { it.wire == raw } ?: SELF
    }
}

object ConsentPolicy {
    // Must match the literal in firestore.rules.
    const val POLICY_VERSION = "minimized-education-v1"
    const val EVIDENCE = "declaration_only"
}

data class ConsentRecord(
    val userId: String = "",
    val policyVersion: String = ConsentPolicy.POLICY_VERSION,
    val evidence: String = ConsentPolicy.EVIDENCE,
    val declaredRole: DeclaredRole = DeclaredRole.SELF,
    val acceptedAt: Long = 0L,
    val revoked: Boolean = false,
    val revokedAt: Long = 0L
) {
    val isActive: Boolean
        get() = !revoked && policyVersion == ConsentPolicy.POLICY_VERSION
}
```

#### 5.3.2 Repositorio de consentimiento

Nuevo `app/src/main/java/com/example/data/repository/ConsentRepository.kt`:

```kotlin
package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.ConsentPolicy
import com.example.data.model.ConsentRecord
import com.example.data.model.DeclaredRole
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ConsentRepository(context: Context) {
    private val db = FirebaseFirestore.getInstance(
        context.applicationContext.getString(R.string.firestore_database_id)
    )
    private val auth: FirebaseAuth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: error("Debes iniciar sesión con Google para continuar.")

    fun observe(userId: String): Flow<ConsentRecord?> =
        db.collection("electronicConsents").document(userId).snapshots().map { snap ->
            if (!snap.exists()) return@map null
            ConsentRecord(
                userId = snap.getString("userId").orEmpty(),
                policyVersion = snap.getString("policyVersion").orEmpty(),
                evidence = snap.getString("evidence").orEmpty(),
                declaredRole = DeclaredRole.fromWire(snap.getString("declaredRole")),
                acceptedAt = snap.getTimestamp("acceptedAt")?.toDate()?.time ?: 0L,
                revoked = snap.getBoolean("revoked") ?: true,
                revokedAt = snap.getTimestamp("revokedAt")?.toDate()?.time ?: 0L
            )
        }

    suspend fun accept(role: DeclaredRole): Result<Unit> = runCatching {
        val uid = requireUserId()
        db.collection("electronicConsents").document(uid).set(
            mapOf(
                "userId" to uid,
                "policyVersion" to ConsentPolicy.POLICY_VERSION,
                "evidence" to ConsentPolicy.EVIDENCE,
                "declaredRole" to role.wire,
                "acceptedAt" to FieldValue.serverTimestamp(),
                "revoked" to false
            )
        ).await()
    }

    suspend fun revoke(): Result<Unit> = runCatching {
        val uid = requireUserId()
        db.collection("electronicConsents").document(uid).update(
            mapOf(
                "revoked" to true,
                "revokedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun reconsent(role: DeclaredRole): Result<Unit> = runCatching {
        val uid = requireUserId()
        db.collection("electronicConsents").document(uid).update(
            mapOf(
                "revoked" to false,
                "revokedAt" to FieldValue.delete(),
                "acceptedAt" to FieldValue.serverTimestamp(),
                "policyVersion" to ConsentPolicy.POLICY_VERSION,
                "declaredRole" to role.wire,
                "evidence" to ConsentPolicy.EVIDENCE
            )
        ).await()
    }
}
```

- No guarda perfil en disco.
- `accept` solo crea; si ya existe, la regla de creación falla y la app usa `reconsent` cuando corresponde.
- No escribe `verified` ni `guardian_verified`.

#### 5.3.3 Edad fuera del modelo y del repositorio

`DomainModels.kt:142`:

```diff
-    val age: Long = 16L,
+    /** Legacy compatibility only. New profiles never write age; 0 means unspecified. */
+    val age: Long = 0L,
```

Añadir un helper para prompts:

```kotlin
val promptAgeClause: String
    get() = if (age in 10..120) "$age años, " else ""
```

`MentiFirestoreRepository.saveOnboardingProfile` (`257-359`):

```diff
     suspend fun saveOnboardingProfile(
         nickname: String,
-        age: Int,
         gender: String,
         grade: String
     ): Result<Unit> {
@@
             val cleanNick = PrivacySanitizer.sanitizeNickname(nickname)
-            require(age in EducationLevels.MIN_AGE..EducationLevels.MAX_AGE) { "Edad fuera del rango admitido." }
-            val safeAge = age.toLong()
             val safeGender = if (gender in listOf("femenino", "masculino", "no_binario", "prefiero_no_responder")) {
                 gender
             } else "prefiero_no_responder"
@@
                         "nickname" to cleanNick,
-                        "age" to safeAge,
                         "gender" to safeGender,
                         "grade" to safeGrade,
@@
                         "nickname" to cleanNick,
-                        "age" to safeAge,
                         "gender" to safeGender,
                         "grade" to safeGrade,
```

No se elimina la validación del documento completo ni la transacción; solo se retira la edad. Si el perfil existente es parcial, se conserva el `FAILED_PRECONDITION` actual.

#### 5.3.4 ViewModel y MainActivity

`MentiViewModel.kt:315-320`:

```diff
-    fun completeOnboarding(nickname: String, age: Int, gender: String, grade: String, onSaved: (Boolean) -> Unit = {}) {
+    fun completeOnboarding(nickname: String, gender: String, grade: String, onSaved: (Boolean) -> Unit = {}) {
@@
-                val res = repository.saveOnboardingProfile(nickname, age, gender, grade)
+                val res = repository.saveOnboardingProfile(nickname, gender, grade)
```

`MainActivity.kt:298-300`:

```diff
-                    onComplete = { nick, age, gender, grade ->
-                        viewModel.completeOnboarding(nick, age, gender, grade)
+                    onComplete = { nick, gender, grade ->
+                        viewModel.completeOnboarding(nick, gender, grade)
                     }
```

Compuerta de consentimiento (nuevo composable, propiedad de UI si ChatGPT lo revisa):

```diff
                     if (user == null) {
                         AuthScreen(onAuthSuccess = {})
                     } else {
                         key(user.uid) {
-                            AuthenticatedMentiApp(
-                                currentUserId = user.uid,
-                                accessibility = accessibility,
-                                a11yPrefs = a11yPrefs
-                            )
+                            ConsentGate(
+                                currentUserId = user.uid,
+                                accessibility = accessibility,
+                                a11yPrefs = a11yPrefs,
+                                onSignOut = { signOutUser(credentialManager, scope) }
+                            )
                         }
                     }
```

`ConsentGate` debe:

1. Observar `electronicConsents/{uid}`.
2. Si no existe, está revocado o la versión es antigua, mostrar el paso de consentimiento.
3. Si está activo, montar `AuthenticatedMentiApp`.
4. Si se revoca mientras la app está abierta, volver a la pantalla de revocación y desmontar el panel.
5. No crear perfil local si falla la lectura.

No se incluye aquí el código completo de los composables nuevos porque `ui/screens/**` es propiedad visual de ChatGPT. El contrato es el anterior.

#### 5.3.5 Onboarding sin edad (propiedad de ChatGPT)

`OnboardingScreen.kt:79-94`:

```diff
 fun OnboardingScreen(
     hapticsEnabled: Boolean,
-    onComplete: (nickname: String, age: Int, gender: String, grade: String) -> Unit,
+    onComplete: (nickname: String, gender: String, grade: String) -> Unit,
@@
-    var step by rememberSaveable { mutableIntStateOf(0) } // 0=Intro, 1=Nickname, 2=Age, 3=Gender, 4=Grade
+    var step by rememberSaveable { mutableIntStateOf(0) } // 0=Intro, 1=Nickname, 2=Gender, 3=Grade
@@
-    var ageText by rememberSaveable { mutableStateOf("") }
     var gender by rememberSaveable { mutableStateOf("prefiero_no_responder") }
     var grade by rememberSaveable { mutableStateOf("") }

-    val totalSteps = 5
+    val totalSteps = 4
```

Debe eliminarse el `AgeStep` (`380-401`), la validación `ageValid` (`198-221`) y el tag `onboarding_age_input`. El botón de envío no debe exigir edad. El copy de edad (`388`) se elimina o se sustituye por “No necesitamos tu edad”.

#### 5.3.6 Prueba de onboarding sin edad (`app/src/test/**`)

`KianiOnboardingUiTest.kt` deja de compilar con la nueva firma. Diff textual:

```diff
     private var submissions = 0
     private var lastNickname: String? = null
-    private var lastAge: Int? = null
     private var lastGender: String? = null
     private var lastGrade: String? = null
@@
                 OnboardingScreen(
                     hapticsEnabled = false,
-                    onComplete = { nickname, age, gender, grade ->
+                    onComplete = { nickname, gender, grade ->
                         submissions += 1
                         lastNickname = nickname
-                        lastAge = age
                         lastGender = gender
                         lastGrade = grade
                     },
@@
-    fun `registration validates nickname age and grade before submitting once`() {
+    fun `registration validates nickname and grade before submitting once`() {
         setOnboarding()
@@
         composeRule.onNodeWithTag("onboarding_nickname_input").performTextInput("Sofi")
         composeRule.onNodeWithTag("onboarding_next_button").performClick()
-
-        composeRule.onNodeWithTag("onboarding_next_button").assertIsNotEnabled()
-        composeRule.onNodeWithTag("onboarding_age_input").performTextInput("7")
-        composeRule.onNodeWithTag("onboarding_next_button").assertIsNotEnabled()
-
-        composeRule.onNodeWithTag("onboarding_age_input").performTextClearance()
-        composeRule.onNodeWithTag("onboarding_age_input").performTextInput("22")
-        composeRule.onNodeWithTag("onboarding_next_button").performClick()
         composeRule.onNodeWithTag("onboarding_next_button").performClick()

         composeRule.onNodeWithTag("onboarding_next_button").assertIsNotEnabled()
         composeRule.onNodeWithTag("grade_universitario").performScrollTo().performClick()
         composeRule.onNodeWithTag("onboarding_next_button").performClick()
@@
         composeRule.runOnIdle {
             assertEquals(1, submissions)
             assertEquals("Sofi", lastNickname)
-            assertEquals(22, lastAge)
             assertEquals("prefiero_no_responder", lastGender)
             assertEquals("universitario", lastGrade)
         }
```

Notas:

- El segundo `performClick` avanza del paso de género (con `prefiero_no_responder` preseleccionado) al de grado. Si la UI de ChatGPT exige una elección explícita de género, ajustar ese paso en la prueba, no añadir edad.
- `performTextClearance` puede quedar sin uso; no rompe la compilación.
- Añadir una prueba K-03b que verifique que **no existe** `onboarding_age_input` en el árbol y que el envío funciona sin edad.
- `EducationLevelsTest.kt` no cambia: `EducationLevels.MIN_AGE/MAX_AGE` se conservan solo para tolerar documentos legados con `age`, no para el registro nuevo.


#### 5.3.7 Prompts sin edad

`GeminiAiRepository` no debe inventar 16 años cuando la edad es 0.

- En `generateNextDiagnosticQuestion` (`285-299`):

```diff
-            Edad: $age años. Nivel registrado: $grade. No conoces su carrera ni sus materias concretas.
+            ${if (age in 10..120) "Edad: $age años. " else ""}Nivel registrado: $grade. No conoces su carrera ni sus materias concretas.
```

- En `analyzeLearningProfile` (`354-367`):

```diff
-            Analiza TODAS las respuestas REALES (${answers.size} pasos adaptativos) del diagnóstico de $safeNick ($age años, grado $grade en Colombia) en Kiani.
+            Analiza TODAS las respuestas REALES (${answers.size} pasos adaptativos) del diagnóstico de $safeNick (${if (age in 10..120) "$age años, " else ""}grado $grade en Colombia) en Kiani.
```

- En lecciones (`492`) y tutor (`790`):

```diff
-            Crea una experiencia educativa real, precisa y motivadora en español para $safeNick (${profile.age} años, ${profile.gradeLabel}, Colombia) en Kiani.
+            Crea una experiencia educativa real, precisa y motivadora en español para $safeNick (${profile.promptAgeClause}${profile.gradeLabel}, Colombia) en Kiani.
```

```diff
-            Eres el Tutor IA personal de $safeNick (${profile.age} años, ${profile.gradeLabel} en Colombia) dentro de la app Kiani.
+            Eres el Tutor IA personal de $safeNick (${profile.promptAgeClause}${profile.gradeLabel} en Colombia) dentro de la app Kiani.
```

- `LocalDiagnosticQuestions.select` (`131`) puede seguir usando `age >= 16` solo si la edad existe; con `age=0` decide por grado. El grado es nivel educativo, no prueba de edad. No se debe enviar “0 años” a ningún modelo.

#### 5.3.8 Sugerencias de temas

`HomeScreen.kt:294` y `TopicDiscoveryCard.kt:18-26` usan `profile.age`. Con `age=0`, `TopicDiscovery.suggest` puede no devolver temas. Opciones:

1. Cambiar la firma a `educationLevel: String` y filtrar por grado (recomendado).
2. Si no se cambia, ocultar la tarjeta cuando `age <= 0` y explicar “Completa tu nivel para ver sugerencias”.

No se edita esta UI en este parche. Es una incompatibilidad pendiente que ChatGPT debe resolver.

#### 5.3.9 Bloqueo de IA externa

La regla de `tutor_messages` bloquea la escritura, pero **no protege una llamada directa al endpoint del modelo**. Se requieren tres capas:

1. **Cliente:** antes de cualquier llamada a `GeminiAiRepository` o `KianiHttpsLearningGateway`, comprobar consentimiento activo y autorización de IA. Sin autorización, usar contenido local o mostrar “IA externa no disponible”.
2. **Gateway:** el servidor debe verificar el ID token, App Check y `aiAuthorizations/{uid}` con Admin SDK antes de llamar al modelo. Una regla de Firestore no sustituye esa verificación.
3. **Proveedor:** los términos de Gemini/Firebase AI Logic siguen bloqueando el público menor de 18. `eligible=true` no cambia los términos.

Propuesta de guard:

```kotlin
object ExternalAiPolicy {
    fun canCall(
        consent: ConsentRecord?,
        authorization: ExternalAiAuthorization?
    ): Boolean =
        consent?.isActive == true &&
            authorization?.status == "active" &&
            authorization.eligible &&
            authorization.expiresAt > System.currentTimeMillis()
}
```

`GeminiAiRepository` debe llamar a `requireExternalAi()` justo antes de la llamada de red, **después** de intentar el banco local cuando exista. Si `KIANI_AI_GATEWAY_URL` está vacío, se recomienda desactivar la ruta directa de Firebase AI para este flujo; de lo contrario, un cliente modificado podría saltarse la compuerta de Firestore. No se usa ninguna clave de modelo en el cliente.

### 5.4 `firebase-blueprint.json`

El esquema visible está desactualizado. Cambios mínimos:

```diff
-        "age": { "type": "integer", "description": "Student age (10-25)." },
+        "age": { "type": "integer", "description": "Legacy only. New profiles never write age; 10-120 when present." },
...
-      "required": ["userId", "nickname", "age", "gender", "grade", ...]
+      "required": ["userId", "nickname", "gender", "grade", ...]
```

Además, el enum de `grade` debe alinearse con los 9 niveles de `EducationLevels`; el blueprint actual solo lista `decimo` y `undecimo`. No se usa como fuente de verdad de las reglas.

### 5.5 `strings.xml` (propiedad de ChatGPT)

Claves propuestas, sin editar el archivo:

```xml
<string name="consent_title">Antes de empezar</string>
<string name="consent_body">Kiani guarda un perfil educativo mínimo: apodo, género opcional y grado. No guardamos tu edad ni tu nombre legal.</string>
<string name="consent_declaration">Declaro que soy la persona usuaria o que tengo autoridad para aceptar. Esta declaración no verifica mi edad ni mi representación legal.</string>
<string name="consent_accept">Aceptar y continuar</string>
<string name="consent_role_self">Uso la cuenta para mí</string>
<string name="consent_role_guardian">Acepto en nombre de un menor (declaración)</string>
<string name="consent_revoked_title">Consentimiento revocado</string>
<string name="consent_revoked_body">Puedes volver a aceptar cuando quieras. Mientras tanto, no se guardará progreso nuevo ni se usará IA externa.</string>
<string name="consent_reconsent">Volver a aceptar</string>
<string name="consent_revoke">Revocar consentimiento</string>
<string name="consent_ai_unavailable">La IA externa no está autorizada para esta cuenta. Puedes seguir usando el contenido local.</string>
```

No se afirma que este copy sea jurídicamente suficiente; solo evita presentar la declaración como prueba.

---

## 6. Recompensas y economía

No se relajan las protecciones existentes:

- **Creación de perfil:** `eduCoins=0`, `xp=0`, `level=1`, racha 0, `koinPolicy=1`, `extraHints<=2`. Aceptar el consentimiento no concede Koins ni XP.
- **Transacciones:** siguen append-only; `allow update/delete: if false`. Solo se añade `isOwnerWithConsent` a la creación.
- **Evaluaciones:** siguen inmutables; solo se añade `isOwnerWithConsent` a la creación.
- **Compras:** la transacción de débito, inventario y recibo no cambia. No se compran notas ni calificaciones.
- **Recompensas por estudio revisado:** el flujo de `reviewedStudy` y el ledger no cambia; no se usa para autorizar el registro.
- **Revocación:** no borra saldo, XP, rachas, inventario ni historial. Detiene escrituras nuevas y llamadas a IA hasta el reconsentimiento.
- **Lentitud:** no se introduce ningún campo de tiempo ni penalización por demora.

---

## 7. Aislamiento y revocación

### 7.1 Aislamiento por UID

| Recurso | Lectura | Escritura |
|---|---|---|
| `electronicConsents/{uid}` | Solo `isOwner`; `list=false`. | Solo `isOwner`; sin borrado. |
| `users/{uid}` | Solo `isOwner`; `list=false`. | Solo `isOwnerWithConsent`; `delete=false`. |
| Subcolecciones educativas | Solo `isOwner`; `list` por UID. | Solo `isOwnerWithConsent`; evaluaciones/transacciones siguen inmutables. |
| `aiAuthorizations/{uid}` | Solo `isOwner`; `list=false`. | Nadie desde cliente; solo emisor confiable. |

Ninguna ruta usa el apodo, el grado o un ID del cliente para resolver el propietario: siempre `request.auth.uid`.

### 7.2 Efecto de la revocación

| Acción | Antes de revocar | Después de revocar |
|---|---|---|
| Leer perfil propio | Sí | Sí (el titular conserva acceso). |
| Crear/actualizar perfil | Sí | No. |
| Crear/actualizar Mochi, temas, evaluaciones, inventario, transacciones | Sí | No. |
| Leer/eliminar datos propios | Sí | Sí, según la regla de cada bloque. |
| Crear mensajes de tutor | Solo con IA autorizada | No. |
| Llamar a IA externa | Solo con consentimiento + autorización | No. |
| Recompensas históricas | Visibles | No se borran; no se crean nuevas. |
| Reconsentimiento | — | Explícito, nunca automático. |

---

## 8. Incompatibilidades y riesgos identificados

| # | Incompatibilidad | Impacto | Acción propuesta |
|---|---|---|---|
| 1 | `StudentProfile.age` tiene default `16L`. | Si el documento no tiene edad, la app podría mostrar/enviar “16 años” como si fuera real. | Default `0L`, helper de prompt y pruebas que verifiquen ausencia. |
| 2 | `firestore.rules` exige `age` y permite cambiarla. | Un perfil sin edad no se puede crear/actualizar. | Hacer `age` opcional, quitarla de `isAllowedProfileAction` y de las listas de creación. |
| 3 | `OnboardingScreen` y `KianiOnboardingUiTest` exigen edad. | El formulario no compila si se cambia la firma; la prueba falla. | Cambiar firma y pasos en la UI (ChatGPT, §5.3.5) y actualizar la prueba (Agent B, §5.3.6). |
| 4 | `saveOnboardingProfile` valida y escribe edad. | El perfil seguiría guardando edad aunque la UI la quite. | Quitar parámetro, validación y campos de escritura. |
| 5 | `GeminiAiRepository` envía `profile.age` en varios prompts. | Se enviaría “0 años” o un default falso. | Omitir la cláusula de edad cuando no exista. |
| 6 | `LocalDiagnosticQuestions` usa `age >= 16`. | Con `age=0` cambia la selección; no es una verificación, pero puede alterar el diagnóstico. | Aceptar `age=0` y decidir por grado; documentar que el grado no es prueba de edad. |
| 7 | `TopicDiscoveryCard` filtra por `minimumAge`. | Con `age=0` puede no sugerir temas. | Migrar a filtro por grado o tratar 0 como “sin filtro educativo”. |
| 8 | `firestore.test.js` usa edades concretas en fixtures y pruebas. | Varias pruebas fallan al quitar la edad. | Actualizar fixture y las 3 pruebas indicadas; añadir F-01 a F-10. |
| 9 | `firebase-blueprint.json` exige edad y solo lista dos grados. | Documentación de esquema incoherente. | Quitar `age` de `required` y alinear `grade`. |
| 10 | El snapshot histórico usa `basicEnrollments` y `registrationAuthorizations`. | Si la rama objetivo los conserva, el flujo seguiría bloqueado o exigiría autorización administrativa. | No usarlos en el registro; si existen, retirarlos de la compuerta y dejar `registrationAuthorizations` denegado. No borrar datos. |
| 11 | El snapshot histórico usa `accounts/{uid}`. | Duplicaría el modelo de consentimiento. | Esta propuesta usa solo `electronicConsents` + `aiAuthorizations`; no crear `accounts` para este flujo. |
| 12 | `tutor_messages` permite escritura sin autorización de IA. | Un cliente podría guardar mensajes y llamar al modelo. | Regla con `hasIndependentAiAuthorization` + guard de cliente + verificación en gateway. |
| 13 | `GeminiAiRepository` puede usar Firebase AI directo si no hay gateway. | La regla de Firestore no impide una llamada directa desde un cliente modificado. | Exigir gateway para IA externa o desactivar la ruta directa; sin gateway, no hay IA externa. |
| 14 | Términos de Gemini/Firebase AI Logic restringen menores de 18. | `aiAuthorizations` no cambia los términos. | Mantener IA desactivada para el público menor; revisión jurídica y proveedor apto antes de habilitar. |
| 15 | Sin edad no se puede aplicar consentimiento parental por tramos. | Un checkbox/declaración no satisface COPPA/GDPR/Ley 1581 para menores. | No afirmar cumplimiento; revisión jurídica; considerar público adulto, modo local sin perfil o consentimiento verificable. |
| 16 | Revocación no es borrado. | El titular puede esperar eliminación completa. | Copy claro; borrado/exportación requiere backend y no se declara implementado. |
| 17 | Sin red no se puede leer/crear consentimiento. | Un modo offline podría saltarse la compuerta. | No crear perfil/consentimiento local; reintentar o cerrar sesión. |
| 18 | El `isSignedIn` visible no exige Google. | Las reglas aceptan otros proveedores si se habilitan. | Endurecer en una fase separada con fixture `googleAccount`; no mezclar con este parche. |

---

## 9. Pruebas específicas propuestas

> **Ninguna prueba de esta sección fue ejecutada.** No hay shell, Gradle, SDK Android, emulador Firestore, `node` ni `adb`. La columna “Estado” es siempre “Propuesta”; no hay PASS/FAIL. Los resultados históricos de `DEVELOPMENT_LOG.md` no se reejecutaron.

### 9.1 Firebase Rules

| ID | Prueba | Casos | Estado |
|---|---|---|---|
| F-01 | Perfil sin consentimiento | Sin `electronicConsents` el alta falla; con consentimiento activo pasa; con `age` en creación falla. | Propuesta |
| F-02 | Aislamiento UID | Bob no lee/escribe consentimiento ni perfil de Alice; `list` falla. | Propuesta |
| F-03 | Revocación/reconsentimiento | Revocar bloquea perfil y Mochi; los datos siguen; reconsentir explícito restaura. | Propuesta |
| F-04 | Consentimiento no falsificable | No se borra; no se cambia `evidence` a `verified`; rol inválido falla. | Propuesta |
| F-05 | IA externa | Sin `aiAuthorizations` falla; cliente no puede escribirla; con autorización activa pasa; expirada falla. | Propuesta |
| F-06 | Recompensas | Consentimiento no crea transacciones; saldo inicial 0; XP/Coins no se inflan; ledger inmutable. | Propuesta |
| F-07 | Versión de política | Versión antigua no autoriza perfil hasta reconsentir. | Propuesta |
| F-08 | Perfil legado | Perfil con edad sigue actualizando otros campos; no se puede añadir/cambiar edad. | Propuesta |
| F-09 | Evaluaciones inmutables | Crear con consentimiento; `update`/`delete` según reglas actuales; no se venden notas. | Propuesta |
| F-10 | Tutor propio | El titular puede leer/borrar su historial; no puede crear sin IA autorizada. | Propuesta |

### 9.2 Android/JVM

| ID | Prueba | Casos | Estado |
|---|---|---|---|
| K-01 | `ConsentPolicy` | `ConsentRecord` sin consentimiento no es activo; activo solo con versión vigente y `revoked=false`. | Propuesta |
| K-02 | `ConsentRepository` | `accept`, `revoke`, `reconsent`; UID ajeno rechazado; no persiste perfil local. | Propuesta |
| K-03 | Onboarding sin edad | El formulario no tiene campo de edad; envía apodo/género/grado una sola vez; error y reintento; atrás conserva datos. | Propuesta |
| K-03b | Sin tag de edad | `onNodeWithTag("onboarding_age_input")` no existe; el envío funciona sin edad. | Propuesta |
| K-04 | `StudentProfile` | Default `age=0`; `promptAgeClause` vacío con 0 y con edad legado válida. | Propuesta |
| K-05 | `ExternalAiPolicy` | Falso sin consentimiento, revocado, sin autorización o expirado; verdadero solo con ambos activos. | Propuesta |
| K-06 | ViewModel | `sendTutorMessage` no llama al proveedor sin autorización; muestra estado, no rompe la pantalla. | Propuesta |
| K-07 | Recompensas | El consentimiento no altera XP/Coins/rachas; las guardas de evaluación siguen. | Propuesta |
| K-08 | Aislamiento local | `KnowledgeProgressStore`/`SessionRecoveryStore` siguen namespaced por UID; no usan apodo/grado. | Propuesta |

### 9.3 Integración/manual (no ejecutada)

| ID | Prueba | Casos | Estado |
|---|---|---|---|
| I-01 | Flujo completo | Google → consentimiento → formulario → perfil sin edad → diagnóstico. Verificar en Firestore que no existe `age`. | Propuesta |
| I-02 | Revocación en dispositivo | Revocar → app bloquea escrituras/IA; datos siguen; reconsentir restaura. | Propuesta |
| I-03 | Gateway | Solicitud directa sin `aiAuthorizations` recibe 403; con autorización activa y elegible responde. Requiere backend. | Propuesta |
| I-04 | Sin red | No se crea perfil/consentimiento local; se muestra reintento/cierre. | Propuesta |
| I-05 | Términos del proveedor | Confirmar que el público previsto está permitido antes de habilitar IA. | Propuesta |

**Total esperado:** 16 pruebas Firebase visibles + 10 nuevas = 26 (más las que se mantengan); no se declara que pasen. Android: se modifican `KianiOnboardingUiTest` y se añaden las pruebas K-01 a K-08 más K-03b; no se declara un total ejecutado.

---

## 10. Orden de aplicación y rollback

1. Reconciliar este documento con la rama objetivo. Si existen `basicEnrollments`, `registrationAuthorizations` o `accounts`, decidir explícitamente si se retiran de la compuerta; no borrar datos.
2. Aplicar `firestore.rules`: helpers, `electronicConsents`, `aiAuthorizations`, edad opcional, create/update y matriz de subcolecciones.
3. Actualizar `firestore.test.js`: fixture sin edad, consentimiento sembrado, 3 pruebas existentes y F-01 a F-10.
4. Actualizar Kotlin: `ConsentRecord`, `ConsentRepository`, `StudentProfile.age`, `saveOnboardingProfile`, ViewModel, `MainActivity` y prompts.
5. Aplicar la UI de consentimiento y el formulario sin edad (ChatGPT).
6. Endurecer la IA externa: regla de tutor, guard de cliente y verificación en gateway.
7. Ejecutar pruebas solo cuando exista entorno: `gradle :app:testDebugUnitTest`, emulador Firestore con `node --test firestore.test.js`, `compile_applet`. **No ejecutadas aquí.**
8. Rollback: revertir los archivos del diff. Los documentos creados en emulador son efímeros; no hay migración de producción en este documento.

**Criterios de aceptación (no verificados):**

- Un usuario nuevo puede registrarse sin edad tras aceptar el consentimiento.
- Sin consentimiento activo no se crea perfil ni se escriben subcolecciones.
- La edad no se escribe en perfiles nuevos ni se envía a modelos externos.
- Bob no puede leer ni escribir el consentimiento/perfil de Alice.
- Revocar detiene escrituras e IA; reconsentir es explícito.
- Las recompensas, evaluaciones y ledger conservan sus protecciones.
- Sin `aiAuthorizations` activa, no se crean mensajes de tutor ni se llama al modelo.
- El gateway rechaza solicitudes sin autorización.
- Las pruebas se ejecutan y pasan en CI/emulador; hasta entonces no se declara nada.

---

## 11. No afirmaciones

- No se afirma que el árbol visible sea `HEAD` ni que corresponda a `49ed3556bedf28be09653d34efdb88b7ebadb5e3`.
- No se afirma que `docs/p0-contexto-codigo-actual.md` sea el estado actual; es contexto histórico.
- No se afirma cumplimiento de Ley 1581, COPPA, GDPR ni términos de proveedores.
- No se afirma que una declaración sea prueba de representante legal.
- No se afirma que la IA externa sea apta para menores.
- No se afirma que se hayan ejecutado pruebas, compilaciones, despliegues, APK, publicación o merge.
- No se usaron secretos, no se contrató nada y no se generó gasto.

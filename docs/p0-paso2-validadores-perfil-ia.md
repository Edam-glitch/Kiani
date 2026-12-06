# P0 · Paso 2 — Validadores de alta, perfil educativo e IA externa separada

**Fecha:** 2026-12-06
**Estado:** propuesta textual. **No aplicada, no compilada, no probada, no desplegada, no fusionada.**
**Rama solicitada:** `codex/kiani-interfaz-ia` @ `8a985f6662abb24d31db9b1e9844cd8de5d6ee5f`.
**Base realmente legible:** checkout visible, que el registro anterior identifica como `master`. No es la rama Codex.

---

## 1. Bloqueo de acceso y resultados que no se pueden confirmar

No fue posible leer la rama `codex/kiani-interfaz-ia` en `8a985f66` ni sus archivos exactos:

- `opencode.json` deniega `read` sobre `.git/*` y `tool.use shell:*`; no hay shell para ejecutar `git`, `gh` ni `firebase`.
- `glob`/`grep` no encuentran el hash `8a985f6662abb24d31db9b1e9844cd8de5d6ee5f` en el árbol visible.
- No hay acceso a GitHub Actions, a los runs `47617609963` / `47618557735`, ni a sus logs/artefactos.
- No se puede confirmar el estado 30/31 ni 15/31; se toma como reporte del propietario, no como resultado verificado aquí.
- No se puede confirmar el límite de 1000 expresiones sin el log del emulador. **No se afirma que esa sea la causa.**

**Consecuencia:** este documento no es una revisión de la rama. Es un diseño y un parche textual contra el checkout visible. Antes de aplicarlo debe reconciliarse con el diff real de `8a985f66`. Si el checkout de la rama ya contiene `accounts/{uid}`, `hasRegistrationAuthorization` o nombres distintos, el parche debe adaptarse; no se inventan esos nombres.

**Qué desbloquearía la revisión exacta:** un worktree legible del commit, un `.patch` exportado sin secretos, o una sesión con lectura de `.git` y `git` ejecutable.

---

## 2. Triaje de las dos ejecuciones (sin logs)

| Señal | Interpretación probable | Cómo confirmarlo |
|---|---|---|
| 30/31 antes; 15/31 después de añadir la revocación a `hasRegistrationAuthorization`; se revierte y vuelve a 30/31 | La comprobación nueva cambió una precondición global, no solo un caso | Ver el nombre exacto del test que falla y el error Firestore |
| `PERMISSION_DENIED: Missing or insufficient permissions` en muchos tests | Faltan documentos `accounts` en fixtures, o `get()` sobre un documento inexistente, o la condición de revocación se evalúa como `false` | Buscar en el log `Missing or insufficient permissions` y el path evaluado |
| `RESOURCE_EXHAUSTED`, `too many expressions`, `expression count`, `1000` | Límite de expresiones | Buscar esas cadenas exactas en el log del emulador |
| Fallan pets/topics/evaluations/tutor pero pasa el alta | `hasRegistrationAuthorization` se añadió a subcolecciones sin sembrar `accounts` en los tests | Revisar si los tests nuevos crean `accounts/{uid}` antes de escribir subcolecciones |
| Fallan solo altas con payload completo | El validador de creación se acerca al presupuesto o una condición nueva no está en cortocircuito | Ejecutar un test de alta con todos los campos opcionales |

**Hipótesis más económica:** el cambio de 30/31 a 15/31 es compatible con una precondición de cuenta ausente o mal inicializada en los fixtures, no necesariamente con el límite de 1000. Un `get()` sobre `accounts/{uid}` inexistente dentro de una función usada por varias subcolecciones explicaría muchos fallos a la vez. El límite de expresiones sigue siendo posible, pero no está confirmado.

**Regla de diagnóstico:** no relajar la comprobación de revocación para “arreglar” tests. Primero distinguir permiso denegado por ausencia de cuenta de error por presupuesto. Después simplificar el validador y sembrar cuentas válidas en los tests.

---

## 3. Decisión de arquitectura: dos planos separados

### 3.1 Plano educativo (sincronización automática, sin aprobación manual)

- Vive en `users/{uid}` y sus subcolecciones (`pets`, `topics`, `evaluations`, `transactions`, `inventory`).
- No se crea un perfil local independiente. La app solo mantiene estado transitorio de UI; la fuente de verdad es Firestore.
- Se habilita automáticamente cuando `accounts/{uid}.permissions.progressSync == true` y la cuenta no está revocada. No hay aprobación manual por operador.
- La cuenta `accounts/{uid}` es un documento mínimo de servidor: consentimiento, banda de edad, método, evidencia y permisos. No contiene apodo, edad exacta, género, grado, mensajes, notas ni saldo.
- El alta de `users/{uid}` exige `progressSync`. Si la cuenta no existe, está `unknown`, `guardian_pending`, `guardian_attested_unverified` o `revoked`, el alta se deniega.

### 3.2 Plano de IA externa (autorización separada y revocable)

- Campo propio: `permissions.externalAi` (no reutilizar `progressSync`, `diagnostics`, `pet`, `koins` ni `tutor` genérico).
- Por defecto `false`. Solo se activa con una acción explícita y separada del consentimiento educativo.
- `tutor_messages` exige `hasExternalAiAuthorization(userId)`: cuenta existente, no revocada, `consentStatus == adult_self_attested`, `ageBand == 18_plus`, `evidenceStatus == unverified` y `externalAi == true`.
- Para menores (`under_13`, `13_17`) la IA externa queda denegada. No se habilita con una declaración del acudiente ni con aprobación manual. Si en el futuro existe verificación automatizada y el proveedor lo permite, se añade una rama explícita, no se relaja la actual.
- La regla de Firestore es defensa en profundidad. El gateway HTTPS debe verificar la cuenta con Admin SDK antes de llamar al modelo; una regla de cliente no sustituye esa verificación.

### 3.3 Por qué esto no es “perfil local” ni “aprobación manual”

- No hay Room, DataStore ni SharedPreferences con perfil académico. `accounts/{uid}` y `users/{uid}` son documentos de servidor.
- No hay consola de operador que apruebe altas. El alta se habilita por el estado de la cuenta, escrito por el flujo de consentimiento.
- La revocación es una escritura de la propia cuenta que pone todos los permisos en `false`; no requiere intervención administrativa.

---

## 4. Simplificación concreta de los validadores de alta

### 4.1 Qué se elimina y qué se conserva

Se conserva:

- Propiedad por UID (`isOwner`), ID válido, timestamps no futuros.
- Esquema completo de `StudentProfile` en `isValidStudentProfile`.
- Valores iniciales de economía y progreso (0 XP, nivel 1, 0 EduCoins, racha 0, etc.).
- Límites de listas, mapas, cadenas y enums existentes.
- Protección de menores: sin `progressSync` no hay alta; sin `externalAi` no hay tutor; menores no pueden activar IA externa.

Se elimina de la ruta de creación:

- La lista `hasAll([...15 campos...])` duplicada, porque `isValidStudentProfile` ya exige cada campo requerido. Si falta uno, la expresión falla y la escritura se deniega.
- Las comprobaciones iniciales repetidas (`eduCoins`, `xp`, `level`, etc.) dispersas en `allow create`; se agrupan en `hasInitialProfileValues`.
- La llamada a un validador de actualización desde creación. Creación y actualización comparten `isValidStudentProfile`, pero no `isAllowedProfileAction`.

### 4.2 Presupuesto

La ruta nueva queda en:

1. `isOwner` + `isValidId`.
2. `hasRegistrationAuthorization` (un solo `get()` con `exists()` en cortocircuito).
3. `keys().hasOnly(profileCreateKeys())`.
4. `hasInitialProfileValues`.
5. `isValidStudentProfile`.

No se ejecutan dos listas de campos requeridos ni dos validadores completos. Si el log confirma el límite de 1000, la siguiente palanca es reducir el payload de alta a un conjunto canónico y mover los campos opcionales a la actualización; este documento no lo aplica para no romper los payloads actuales.

---

## 5. Parche textual de `firestore.rules` (contra el checkout visible)

> Ruta protegida. No se editó `firestore.rules`; el parche se entrega aquí. Los números de línea corresponden al checkout visible y pueden desplazarse en la rama.

### 5.1 Helpers nuevos

Insertar después de `isBoundedIntList`:

```diff
@@
     function isBoundedIntList(val, maxSize) {
       return val is list && val.size() <= maxSize && (val.size() == 0 || val[0] is int);
     }

+    // --- ACCOUNT ACCESS: consent, permissions and revocation ---
+    function accountPath(userId) {
+      return /databases/$(database)/documents/accounts/$(userId);
+    }
+
+    function isValidAccountPermissions(data) {
+      return data is map &&
+             data.keys().hasOnly(['basicAccess', 'progressSync', 'diagnostics', 'pet', 'koins', 'externalAi']) &&
+             data.keys().hasAll(['basicAccess', 'progressSync', 'diagnostics', 'pet', 'koins', 'externalAi']) &&
+             data.basicAccess is bool &&
+             data.progressSync is bool &&
+             data.diagnostics is bool &&
+             data.pet is bool &&
+             data.koins is bool &&
+             data.externalAi is bool;
+    }
+
+    function isValidAccount(data, userId) {
+      return data.userId == userId &&
+             data.schemaVersion == 2 &&
+             data.consentStatus in ['unknown', 'adult_self_attested', 'guardian_pending', 'guardian_attested_unverified', 'guardian_verified', 'revoked'] &&
+             data.ageBand in ['unknown', 'under_13', '13_17', '18_plus'] &&
+             data.consentMethod in ['none', 'self', 'guardian_declaration', 'trusted_provider'] &&
+             data.evidenceStatus in ['none', 'unverified', 'verified'] &&
+             data.consentPolicyVersion is string && data.consentPolicyVersion.size() >= 1 && data.consentPolicyVersion.size() <= 40 &&
+             isValidAccountPermissions(data.permissions) &&
+             isValidTimestamp(data.createdAt) &&
+             isValidTimestamp(data.updatedAt) &&
+             (!('revokedAt' in data) || isValidTimestamp(data.revokedAt));
+    }
+
+    function hasNoPermissions(data) {
+      return data.permissions.basicAccess == false &&
+             data.permissions.progressSync == false &&
+             data.permissions.diagnostics == false &&
+             data.permissions.pet == false &&
+             data.permissions.koins == false &&
+             data.permissions.externalAi == false;
+    }
+
+    function isClientWritableAccount(data) {
+      return data.evidenceStatus in ['none', 'unverified'] &&
+             data.consentStatus in ['unknown', 'adult_self_attested', 'guardian_pending', 'guardian_attested_unverified', 'revoked'];
+    }
+
+    function isAccountStateConsistent(data) {
+      return (data.consentStatus == 'revoked' && hasNoPermissions(data)) ||
+             (data.consentStatus in ['unknown', 'guardian_pending', 'guardian_attested_unverified'] && hasNoPermissions(data)) ||
+             (data.consentStatus == 'adult_self_attested' &&
+              data.ageBand == '18_plus' &&
+              data.consentMethod == 'self' &&
+              data.evidenceStatus == 'unverified');
+    }
+
+    function isAgeBandConsistent(ageBand, age) {
+      return (ageBand == '18_plus' && age >= 18) ||
+             (ageBand == '13_17' && age >= 13 && age <= 17) ||
+             (ageBand == 'under_13' && age < 13);
+    }
+
+    function hasRegistrationAuthorization(userId, age) {
+      let path = accountPath(userId);
+      return exists(path) &&
+             isRegistrationAccount(get(path).data, userId, age);
+    }
+
+    function isRegistrationAccount(account, userId, age) {
+      return account.userId == userId &&
+             account.consentStatus != 'revoked' &&
+             account.permissions.progressSync == true &&
+             isAgeBandConsistent(account.ageBand, age);
+    }
+
+    function hasAccountFeature(userId, feature) {
+      let path = accountPath(userId);
+      return exists(path) &&
+             isAccountFeature(get(path).data, userId, feature);
+    }
+
+    function isAccountFeature(account, userId, feature) {
+      return account.userId == userId &&
+             account.consentStatus != 'revoked' &&
+             account.permissions.get(feature, false) == true;
+    }
+
+    function hasExternalAiAuthorization(userId) {
+      let path = accountPath(userId);
+      return exists(path) &&
+             isExternalAiAccount(get(path).data, userId);
+    }
+
+    function isExternalAiAccount(account, userId) {
+      return account.userId == userId &&
+             account.consentStatus == 'adult_self_attested' &&
+             account.ageBand == '18_plus' &&
+             account.evidenceStatus == 'unverified' &&
+             account.permissions.externalAi == true;
+    }
+
+    function profileCreateKeys() {
+      return [
+        'userId', 'nickname', 'age', 'gender', 'grade', 'onboardingCompleted',
+        'testCompleted', 'primaryApproach', 'secondaryApproaches', 'approachScores',
+        'strengths', 'strategies', 'profileExplanation', 'confidencePercent',
+        'evolutionNotice', 'xp', 'level', 'eduCoins', 'koinPolicy', 'streakDays',
+        'longestStreak', 'streakProtectors', 'xpMultiplierRemaining', 'extraHints',
+        'dailyGoalLessons', 'dailyLessonsCompleted', 'lastActiveDate', 'activeDates',
+        'passingGrade', 'unlockedBadges', 'completedMissionsDate', 'completedMissionIds',
+        'claimedStreakMilestones', 'strategyEvidenceScores', 'subjectStrategyMap',
+        'stagnationAlertTopicId', 'createdAt', 'updatedAt'
+      ];
+    }
+
+    function hasInitialProfileValues(data) {
+      return data.eduCoins == 0 &&
+             data.koinPolicy == 1 &&
+             data.xp == 0 &&
+             data.level == 1 &&
+             data.streakDays == 0 &&
+             data.get('longestStreak', 0) == 0 &&
+             data.get('streakProtectors', 0) == 0 &&
+             data.get('xpMultiplierRemaining', 0) == 0 &&
+             data.get('extraHints', 2) <= 2;
+    }
```

**Nota de sintaxis:** `data.permissions.get(feature, false)` usa el método `get` de mapas ya empleado en el archivo (`incoming().get('koinPolicy', 0)`). Si el compilador de reglas de la rama no acepta la clave dinámica, sustituir por funciones explícitas `hasDiagnosticsAccess`, `hasPetAccess`, `hasKoinsAccess` que lean campos literales; no cambiar la semántica.

### 5.2 Nueva colección `accounts/{userId}`

Insertar antes de `match /users/{userId}`:

```diff
@@
-    // --- USER PROFILE & NESTED SUBCOLLECTIONS ---
+    // --- ACCOUNT ACCESS: minimal consent, no PII ---
+    match /accounts/{userId} {
+      allow get: if isOwner(userId) && isValidId(userId);
+      allow list: if false;
+
+      allow create: if isOwner(userId) &&
+                       isValidId(userId) &&
+                       isValidAccount(incoming(), userId) &&
+                       isClientWritableAccount(incoming()) &&
+                       isAccountStateConsistent(incoming());
+
+      allow update: if isOwner(userId) &&
+                       isValidId(userId) &&
+                       isValidAccount(incoming(), userId) &&
+                       isClientWritableAccount(incoming()) &&
+                       isAccountStateConsistent(incoming()) &&
+                       incoming().userId == existing().userId &&
+                       incoming().createdAt == existing().createdAt &&
+                       isValidTimestamp(incoming().updatedAt) &&
+                       incoming().diff(existing()).affectedKeys().hasOnly([
+                         'consentStatus', 'ageBand', 'consentMethod', 'evidenceStatus',
+                         'consentPolicyVersion', 'permissions', 'updatedAt', 'revokedAt'
+                       ]);
+
+      allow delete: if false;
+    }
+
+    // --- USER PROFILE & NESTED SUBCOLLECTIONS ---
```

`guardian_verified` y `evidenceStatus == 'verified'` no son escribibles por cliente: `isClientWritableAccount` los excluye. Solo un backend confiable (Admin SDK) puede escribirlos. Esto no se implementa aquí.

### 5.3 Alta de perfil simplificada

Reemplazar el bloque `allow create` de `users/{userId}` (líneas 318-332 del checkout visible) por:

```diff
@@
-      allow create: if isOwner(userId) &&
-                       isValidId(userId) &&
-                       incoming().keys().hasAll(['userId', 'nickname', 'age', 'gender', 'grade', 'onboardingCompleted', 'testCompleted', 'xp', 'level', 'eduCoins', 'streakDays', 'passingGrade', 'createdAt', 'updatedAt']) &&
-                       incoming().keys().hasOnly(['userId', 'nickname', 'age', 'gender', 'grade', 'onboardingCompleted', 'testCompleted', 'primaryApproach', 'secondaryApproaches', 'approachScores', 'strengths', 'strategies', 'profileExplanation', 'confidencePercent', 'evolutionNotice', 'xp', 'level', 'eduCoins', 'streakDays', 'longestStreak', 'streakProtectors', 'xpMultiplierRemaining', 'extraHints', 'dailyGoalLessons', 'dailyLessonsCompleted', 'lastActiveDate', 'activeDates', 'passingGrade', 'unlockedBadges', 'completedMissionsDate', 'completedMissionIds', 'claimedStreakMilestones', 'strategyEvidenceScores', 'subjectStrategyMap', 'stagnationAlertTopicId', 'createdAt', 'updatedAt', 'koinPolicy']) &&
-                       incoming().eduCoins == 0 &&
-                       incoming().get('koinPolicy', 0) == 1 &&
-                       incoming().get('extraHints', 0) <= 2 &&
-                       incoming().get('xpMultiplierRemaining', 0) == 0 &&
-                       incoming().get('streakProtectors', 0) == 0 &&
-                       incoming().xp == 0 &&
-                       incoming().level == 1 &&
-                       incoming().streakDays == 0 &&
-                       isValidTimestamp(incoming().createdAt) &&
-                       isValidTimestamp(incoming().updatedAt) &&
-                       isValidStudentProfile(incoming(), userId);
+      allow create: if isOwner(userId) &&
+                       isValidId(userId) &&
+                       hasRegistrationAuthorization(userId, incoming().age) &&
+                       incoming().keys().hasOnly(profileCreateKeys()) &&
+                       hasInitialProfileValues(incoming()) &&
+                       isValidStudentProfile(incoming(), userId);
```

Añadir la autorización al `allow update` principal:

```diff
@@
       allow update: if isOwner(userId) &&
                        isValidId(userId) &&
+                       hasRegistrationAuthorization(userId, incoming().age) &&
                        request.resource.data.userId == resource.data.userId &&
                        request.resource.data.createdAt == resource.data.createdAt &&
                        isValidTimestamp(request.resource.data.updatedAt) &&
                        isAllowedProfileAction(incoming().diff(existing()).affectedKeys(), incoming(), existing()) &&
                        isValidStudentProfile(request.resource.data, userId);
```

Añadir permiso de Koins al `allow update` de compra:

```diff
@@
       allow update: if isOwner(userId) && isValidId(userId) &&
+                       hasAccountFeature(userId, 'koins') &&
                        isValidTimestamp(incoming().updatedAt) &&
                        isKoinPurchaseProfile(userId, existing(), incoming(), incoming().diff(existing()).affectedKeys());
```

### 5.4 Permisos por subcolección

Aplicar el permiso correspondiente a lectura y escritura. Si se prefiere una migración menos disruptiva, aplicar solo a escrituras; este documento aplica ambos para que la revocación detenga también la lectura de datos sensibles.

```diff
@@ match /pets/{petId}
-        allow get: if isOwner(userId) && isValidId(petId);
-        allow list: if isOwner(userId);
+        allow get: if isOwner(userId) && isValidId(petId) && hasAccountFeature(userId, 'pet');
+        allow list: if isOwner(userId) && hasAccountFeature(userId, 'pet');
@@
-        allow create: if isOwner(userId) &&
+        allow create: if isOwner(userId) &&
+                         hasAccountFeature(userId, 'pet') &&
@@
-        allow update: if isOwner(userId) &&
+        allow update: if isOwner(userId) &&
+                         hasAccountFeature(userId, 'pet') &&
@@
-        allow delete: if isOwner(userId) && isValidId(petId);
+        allow delete: if isOwner(userId) && isValidId(petId) && hasAccountFeature(userId, 'pet');
```

```diff
@@ match /topics/{topicId}
-        allow get: if isOwner(userId) && isValidId(topicId);
-        allow list: if isOwner(userId);
+        allow get: if isOwner(userId) && isValidId(topicId) && hasAccountFeature(userId, 'diagnostics');
+        allow list: if isOwner(userId) && hasAccountFeature(userId, 'diagnostics');
@@
-        allow create: if isOwner(userId) &&
+        allow create: if isOwner(userId) &&
+                         hasAccountFeature(userId, 'diagnostics') &&
@@
-        allow update: if isOwner(userId) &&
+        allow update: if isOwner(userId) &&
+                         hasAccountFeature(userId, 'diagnostics') &&
@@
-        allow delete: if isOwner(userId) && isValidId(topicId);
+        allow delete: if isOwner(userId) && isValidId(topicId) && hasAccountFeature(userId, 'diagnostics');
```

```diff
@@ match /evaluations/{evalId}
-        allow get: if isOwner(userId) && isValidId(evalId);
-        allow list: if isOwner(userId);
+        allow get: if isOwner(userId) && isValidId(evalId) && hasAccountFeature(userId, 'diagnostics');
+        allow list: if isOwner(userId) && hasAccountFeature(userId, 'diagnostics');
@@
-        allow create: if isOwner(userId) &&
+        allow create: if isOwner(userId) &&
+                         hasAccountFeature(userId, 'diagnostics') &&
@@
-        allow delete: if isOwner(userId) && isValidId(evalId);
+        allow delete: if isOwner(userId) && isValidId(evalId) && hasAccountFeature(userId, 'diagnostics');
```

`evaluations` sigue siendo inmutable (`allow update: if false`).

```diff
@@ match /transactions/{txId}
-        allow get: if isOwner(userId) && isValidId(txId);
-        allow list: if isOwner(userId);
+        allow get: if isOwner(userId) && isValidId(txId) && hasAccountFeature(userId, 'koins');
+        allow list: if isOwner(userId) && hasAccountFeature(userId, 'koins');
@@
-        allow create: if isOwner(userId) && isValidId(txId) &&
+        allow create: if isOwner(userId) && isValidId(txId) &&
+                         hasAccountFeature(userId, 'koins') &&
```

```diff
@@ match /inventory/{itemId}
-        allow get: if isOwner(userId) && isValidId(itemId);
-        allow list: if isOwner(userId);
+        allow get: if isOwner(userId) && isValidId(itemId) && hasAccountFeature(userId, 'koins');
+        allow list: if isOwner(userId) && hasAccountFeature(userId, 'koins');
@@
-        allow create: if isOwner(userId) && isValidId(itemId) &&
+        allow create: if isOwner(userId) && isValidId(itemId) &&
+                         hasAccountFeature(userId, 'koins') &&
@@
-        allow update: if isOwner(userId) && isValidId(itemId) &&
+        allow update: if isOwner(userId) && isValidId(itemId) &&
+                         hasAccountFeature(userId, 'koins') &&
```

```diff
@@ match /tutor_messages/{messageId}
-        allow get: if isOwner(userId) && isValidId(messageId);
-        allow list: if isOwner(userId);
+        allow get: if isOwner(userId) && isValidId(messageId) && hasExternalAiAuthorization(userId);
+        allow list: if isOwner(userId) && hasExternalAiAuthorization(userId);
@@
-        allow create: if isOwner(userId) &&
+        allow create: if isOwner(userId) &&
+                         hasExternalAiAuthorization(userId) &&
@@
-        allow delete: if isOwner(userId) && isValidId(messageId);
+        allow delete: if isOwner(userId) && isValidId(messageId) && hasExternalAiAuthorization(userId);
```

**Efecto:** revocar la cuenta deja `progressSync`, `diagnostics`, `pet`, `koins` y `externalAi` en `false`; las escrituras y lecturas de esas subcolecciones se deniegan sin borrar datos históricos. La IA externa no se habilita con `progressSync` ni con una aprobación manual.

---

## 6. Parche textual de `firestore.test.js`

> Ruta protegida. No se editó el archivo. Las pruebas nuevas no se ejecutaron; requieren emulador Firestore y shell, no disponibles en esta sesión.

### 6.1 Helper de cuenta y fixtures

Insertar después de `validProfilePayload`:

```diff
@@
 function validProfilePayload(uid, ts = pastDate()) {
   return {
     userId: uid,
     nickname: "Valentina",
-    age: 16,
+    age: 22,
@@
   };
 }

+function validAccountPayload(uid, overrides = {}) {
+  const base = {
+    userId: uid,
+    schemaVersion: 2,
+    consentStatus: "adult_self_attested",
+    ageBand: "18_plus",
+    consentMethod: "self",
+    evidenceStatus: "unverified",
+    consentPolicyVersion: "2026-12-06",
+    permissions: {
+      basicAccess: true,
+      progressSync: true,
+      diagnostics: true,
+      pet: true,
+      koins: true,
+      externalAi: false,
+    },
+    createdAt: pastDate(),
+    updatedAt: pastDate(),
+  };
+  return {
+    ...base,
+    ...overrides,
+    permissions: { ...base.permissions, ...(overrides.permissions || {}) },
+  };
+}
+
+function noPermissions() {
+  return {
+    basicAccess: false,
+    progressSync: false,
+    diagnostics: false,
+    pet: false,
+    koins: false,
+    externalAi: false,
+  };
+}
+
+function allEducationalPermissions() {
+  return {
+    basicAccess: true,
+    progressSync: true,
+    diagnostics: true,
+    pet: true,
+    koins: true,
+    externalAi: false,
+  };
+}
```

Sembrar cuentas válidas antes de cada prueba. Así las pruebas existentes que no hablan de consentimiento siguen probando su materia, y las nuevas pruebas borran o cambian la cuenta de forma explícita:

```diff
@@
 beforeEach(async () => {
   if (testEnv) {
     await testEnv.clearFirestore();
+    await testEnv.withSecurityRulesDisabled(async (ctx) => {
+      const db = ctx.firestore();
+      await db.collection("accounts").doc(ALICE_UID).set(validAccountPayload(ALICE_UID));
+      await db.collection("accounts").doc(BOB_UID).set(validAccountPayload(BOB_UID));
+    });
   }
 });
```

**Cambio obligatorio en la prueba de onboarding incompleto:** hoy crea un perfil de 16 años y lo actualiza a 22. Con la comprobación de banda de edad, un perfil de 16 no puede usar una cuenta `18_plus`. Cambiar el alta inicial a 22; la prueba sigue verificando el paso de `onboardingCompleted=false` a `true` y el cambio de grado:

```diff
@@
   await assertSucceeds(profile.set({
     ...validProfilePayload(ALICE_UID),
     onboardingCompleted: false,
-    age: 16,
+    age: 22,
     grade: "decimo",
     createdAt: serverTimestamp(), updatedAt: serverTimestamp(),
   }));
```

**Cambio obligatorio en la prueba de ciclo de vida:** `tutor_messages` ahora exige `externalAi`. Antes de crear el mensaje del tutor, activar solo esa autorización:

```diff
@@
   // TutorMessage create succeeds; update forbidden
+  await assertSucceeds(
+    aliceDb.collection("accounts").doc(ALICE_UID).update({
+      permissions: {
+        basicAccess: true, progressSync: true, diagnostics: true,
+        pet: true, koins: true, externalAi: true,
+      },
+      updatedAt: pastDate(1000),
+    })
+  );
   const msgRef = aliceDb.collection("users").doc(ALICE_UID).collection("tutor_messages").doc("msg_1");
```

Las demás pruebas existentes quedan cubiertas por las cuentas sembradas: `progressSync=true` para el perfil, `diagnostics=true` para temas/evaluaciones, `pet=true` para mascota y `koins=true` para inventario/transacciones. `externalAi` sigue en `false` por defecto; solo se activa donde la prueba lo declara.

### 6.2 Revocación antes del alta y reconsentimiento explícito

Añadir al final del archivo:

```js
test("Revocation before profile creation is authoritative and reconsent is explicit", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const account = aliceDb.collection("accounts").doc(ALICE_UID);
  const profile = aliceDb.collection("users").doc(ALICE_UID);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().doc(account.path).set(validAccountPayload(ALICE_UID, {
      consentStatus: "revoked",
      consentMethod: "none",
      evidenceStatus: "none",
      revokedAt: pastDate(),
      permissions: noPermissions(),
    }));
  });

  await assertFails(profile.set(validProfilePayload(ALICE_UID)));

  // Reconsentimiento explícito: primero un estado sin permisos.
  await assertSucceeds(account.update({
    consentStatus: "unknown",
    consentMethod: "none",
    evidenceStatus: "none",
    permissions: noPermissions(),
    updatedAt: pastDate(1000),
  }));
  await assertFails(profile.set(validProfilePayload(ALICE_UID)));

  // Después, autoatestación adulta explícita. Nunca automática.
  await assertSucceeds(account.update({
    consentStatus: "adult_self_attested",
    ageBand: "18_plus",
    consentMethod: "self",
    evidenceStatus: "unverified",
    permissions: allEducationalPermissions(),
    updatedAt: pastDate(900),
  }));
  await assertSucceeds(profile.set(validProfilePayload(ALICE_UID)));
});
```

### 6.3 Cuenta nueva y alta sin aprobación manual

```js
test("New account cannot sync an educational profile until explicit adult consent", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const account = db.collection("accounts").doc(ALICE_UID);
  const profile = db.collection("users").doc(ALICE_UID);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().doc(account.path).delete();
  });
  await assertFails(profile.set(validProfilePayload(ALICE_UID)));

  await assertSucceeds(account.set(validAccountPayload(ALICE_UID, {
    consentStatus: "unknown",
    ageBand: "unknown",
    consentMethod: "none",
    evidenceStatus: "none",
    permissions: noPermissions(),
  })));
  await assertFails(profile.set(validProfilePayload(ALICE_UID)));

  await assertSucceeds(account.update({
    consentStatus: "adult_self_attested",
    ageBand: "18_plus",
    consentMethod: "self",
    evidenceStatus: "unverified",
    permissions: allEducationalPermissions(),
    updatedAt: pastDate(1000),
  }));
  await assertSucceeds(profile.set(validProfilePayload(ALICE_UID)));
});
```

### 6.4 Aislamiento entre cuentas

```js
test("Account documents and educational data remain isolated by UID", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertFails(bobDb.collection("accounts").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("accounts").doc(ALICE_UID).update({
    consentStatus: "revoked",
    consentMethod: "none",
    evidenceStatus: "none",
    permissions: noPermissions(),
    updatedAt: pastDate(),
  }));

  await assertFails(bobDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID)));
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).set(validProfilePayload(BOB_UID)));

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("pets").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("topics").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("evaluations").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("tutor_messages").get());
});
```

### 6.5 Revocación detiene diagnóstico, progreso y Mochi

```js
test("Revoking consent stops profile, diagnostics, progress, Koins and Mochi", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const account = db.collection("accounts").doc(ALICE_UID);
  const user = db.collection("users").doc(ALICE_UID);
  const ts = pastDate(8000);

  await assertSucceeds(user.set(validProfilePayload(ALICE_UID)));
  const pet = user.collection("pets").doc("companion");
  await assertSucceeds(pet.set(validPetPayload(ALICE_UID, ts)));
  const topic = user.collection("topics").doc("topic_revoke");
  await assertSucceeds(topic.set({
    userId: ALICE_UID,
    title: "Tema de revocación",
    subject: "Matemáticas",
    masteryStatus: "en_aprendizaje",
    totalLessons: 3,
    completedLessons: 0,
    difficultyLevel: 1,
    createdAt: ts,
    updatedAt: ts,
  }));
  await assertSucceeds(user.collection("evaluations").doc("eval_revoke").set({
    userId: ALICE_UID,
    topicId: "topic_revoke",
    topicTitle: "Tema de revocación",
    evaluationType: "quiz_leccion",
    grade: 4.0,
    passed: true,
    correctCount: 4,
    totalCount: 5,
    createdAt: ts,
  }));

  await assertSucceeds(account.update({
    consentStatus: "revoked",
    consentMethod: "none",
    evidenceStatus: "none",
    revokedAt: pastDate(),
    permissions: noPermissions(),
    updatedAt: pastDate(1000),
  }));

  await assertFails(user.update({ nickname: "Nuevo", updatedAt: pastDate(900) }));
  await assertFails(pet.update({ food: 50, updatedAt: pastDate(900) }));
  await assertFails(topic.update({ masteryStatus: "comprendido", updatedAt: pastDate(900) }));
  await assertFails(user.collection("evaluations").doc("eval_after_revoke").set({
    userId: ALICE_UID,
    topicId: "topic_revoke",
    topicTitle: "Tema de revocación",
    evaluationType: "quiz_leccion",
    grade: 4.0,
    passed: true,
    correctCount: 4,
    totalCount: 5,
    createdAt: pastDate(800),
  }));
  await assertFails(user.collection("transactions").doc("koin_buy_ropa_basica").set({
    userId: ALICE_UID,
    txType: "spend",
    amount: 120,
    reason: "Compra",
    referenceKey: "koin_buy_ropa_basica",
    balanceAfter: 0,
    catalogId: "ropa_basica",
    koinVerified: true,
    createdAt: serverTimestamp(),
  }));
  await assertFails(user.collection("pets").get());
  await assertFails(user.collection("topics").get());
  await assertFails(user.collection("evaluations").get());
});
```

### 6.6 IA externa denegada sin autorización y detenida al revocar

```js
test("External AI stays denied until explicit adult authorization and stops on revocation", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const account = db.collection("accounts").doc(ALICE_UID);
  const user = db.collection("users").doc(ALICE_UID);
  const msg = user.collection("tutor_messages").doc("msg_ai");
  const payload = {
    userId: ALICE_UID,
    sender: "user",
    text: "¿Qué es una célula?",
    createdAt: pastDate(),
  };

  await assertSucceeds(user.set(validProfilePayload(ALICE_UID)));
  await assertFails(msg.set(payload));

  await assertSucceeds(account.update({
    permissions: {
      basicAccess: true, progressSync: true, diagnostics: true,
      pet: true, koins: true, externalAi: true,
    },
    updatedAt: pastDate(1000),
  }));
  await assertSucceeds(msg.set(payload));

  // Un menor no puede autoatestarse adulto ni activar IA externa.
  await assertFails(account.update({
    consentStatus: "adult_self_attested",
    ageBand: "13_17",
    consentMethod: "self",
    evidenceStatus: "unverified",
    permissions: {
      basicAccess: true, progressSync: true, diagnostics: true,
      pet: true, koins: true, externalAi: true,
    },
    updatedAt: pastDate(900),
  }));

  await assertSucceeds(account.update({
    consentStatus: "revoked",
    consentMethod: "none",
    evidenceStatus: "none",
    revokedAt: pastDate(),
    permissions: noPermissions(),
    updatedAt: pastDate(800),
  }));
  await assertFails(msg.set({ ...payload, createdAt: pastDate(700) }));
  await assertFails(user.collection("tutor_messages").get());
});
```

### 6.7 Regresión de presupuesto con payload completo

```js
test("Full registration payload with every optional field creates and updates", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const profile = db.collection("users").doc(ALICE_UID);
  await assertSucceeds(profile.set({
    ...validProfilePayload(ALICE_UID),
    strategyEvidenceScores: {
      constructivismo: 80,
      kolb_experiencial: 86,
      metodo_socratico: 78,
    },
    subjectStrategyMap: {
      Derecho: "metodo_socratico",
      Matemáticas: "aprendizaje_problemas",
      "Japonés": "repeticion_espaciada",
    },
    stagnationAlertTopicId: "topic_algebra_1",
  }));
  await assertSucceeds(profile.update({
    nickname: "Vale",
    updatedAt: pastDate(1000),
  }));
});
```

**Ejecución pendiente:** `FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js` dentro de `firebase emulators:exec --only firestore --project demo-no-project`. No ejecutado aquí.

---

## 7. Contrato Kotlin mínimo para separar perfil educativo e IA

**Bloqueo:** no se entrega diff Kotlin “aplicable” porque la rama `8a985f66` no es legible y no se conocen sus clases exactas. Se entrega el contrato que debe cumplir la implementación, sin inventar nombres de archivos de la rama.

### 7.1 Modelo

Reutilizar el `AccountAccess` propuesto en `docs/p0-paso2-acceso-identidad-consentimiento.md` (secciones 6.1-6.3) con este cambio obligatorio:

- Sustituir el permiso genérico `tutor` por `externalAi`.
- `canUseTutor(access, providerEligibleForMinors)` se reemplaza por `canUseExternalAi(access)`.
- `canUseExternalAi` devuelve `true` solo si: `access != null`, no revocado, `ageBand == EIGHTEEN_PLUS`, `consentStatus == ADULT_SELF_ATTESTED`, `evidenceStatus == UNVERIFIED` y `permissions.externalAi`.
- El perfil educativo se considera autorizado si: no revocado y `permissions.progressSync`.

### 7.2 Repositorio

- `AccountAccessRepository.observe(uid)` lee `accounts/{uid}`.
- `grantAdultEducationalConsent(...)` escribe `adult_self_attested`, `ageBand=18_plus`, `evidenceStatus=unverified`, permisos educativos y `externalAi=false`.
- `grantExternalAiConsent(...)` escribe únicamente `permissions.externalAi=true` (y `updatedAt`); no cambia el perfil ni crea datos locales.
- `revokeConsent(...)` escribe `consentStatus=revoked`, todos los permisos `false`, `revokedAt`.
- Ninguna de estas operaciones requiere aprobación de un operador.
- No se guarda perfil en Room/DataStore/SharedPreferences. Solo se cachea el `Flow` en memoria de la UI.

### 7.3 Llamadas a IA

Antes de cualquier llamada a `GeminiAiRepository`, `KianiHttpsLearningGateway` o equivalente:

```kotlin
if (!AccessPolicy.canUseExternalAi(access)) {
    // Mostrar estado "IA externa desactivada" y usar contenido local existente.
    return
}
```

No basta con ocultar el botón: la regla de `tutor_messages` y el gateway deben denegar la operación. El cliente no debe enviar texto libre a un modelo externo si `externalAi` es `false` o la cuenta está revocada.

### 7.4 Alta de perfil

`saveOnboardingProfile` no debe crear `accounts/{uid}` ni conceder permisos. Debe asumir que el flujo de acceso ya escribió la cuenta. Si la escritura de `users/{uid}` falla por `PERMISSION_DENIED`, no reintentar con un payload reducido ni con una escritura administrativa; mostrar el estado de consentimiento y permitir reconsentimiento explícito.

---

## 8. Límites del consentimiento declarado (no confundir con verificación)

1. `adult_self_attested` es una **declaración**, no una verificación de edad ni una identidad certificada. Un menor puede mentir; las reglas no pueden comprobarlo.
2. `guardian_attested_unverified` no es consentimiento parental verificable. No habilita datos ni IA.
3. `guardian_verified` solo puede escribirlo un backend confiable con evidencia; no se implementa aquí y no se finge.
4. La comprobación de banda de edad (`isAgeBandConsistent`) evita inconsistencias accidentales entre `accounts.ageBand` y `users.age`, pero no convierte la autoatestación en prueba.
5. Para menores, la decisión honesta es mantener `progressSync=false` y `externalAi=false` hasta que exista verificación automatizada y proveedor de IA apto. Esto puede bloquear el uso educativo de menores; es un bloqueo legal/producto, no un bug que se deba ocultar.
6. La revocación detiene permisos y escrituras, pero no borra datos históricos. Borrado/exportación requieren backend y no forman parte de este parche.
7. Firestore Rules no sustituyen la autorización del gateway. El servidor debe verificar `accounts/{uid}` con Admin SDK y aplicar la política de edad/consentimiento del proveedor.

---

## 9. Orden de aplicación y rollback

1. Reconciliar este parche con el diff real de `8a985f66`; no aplicar a ciegas.
2. Añadir helpers y `accounts` a `firestore.rules`.
3. Simplificar `users` create/update y añadir permisos a subcolecciones.
4. Sembrar `accounts` en `firestore.test.js`; ajustar la prueba de onboarding y la de tutor.
5. Añadir las pruebas 6.2-6.7.
6. Ejecutar el emulador. Si falla por expresiones, aplicar la variante de payload canónico; si falla por permisos, revisar fixtures antes de tocar reglas.
7. Rollback: revertir el parche de reglas y tests; las cuentas creadas en emulador son efímeras. No hay migración de producción en este documento.

**Criterios de aceptación:** 31/31 (o el total vigente) en Firestore con las pruebas nuevas; alta denegada sin cuenta, cuenta `unknown`, `guardian_pending` y `revoked`; alta permitida tras reconsentimiento adulto explícito; aislamiento por UID; diagnóstico/progreso/Mochi/Koins denegados tras revocar; IA denegada con `externalAi=false` y tras revocar; IA permitida solo para adulto autoatestado con opt-in explícito. Nada de esto se declara verificado hasta ejecutarlo.

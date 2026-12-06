# P0 · Paso 2 — Identidad Google, consentimiento previo y permisos por función

**Fecha:** 2026-12-06
**Estado:** propuesta técnica, **no aplicada**, **no compilada**, **no probada**, **no desplegada**.
**Rama objetivo:** `codex/kiani-interfaz-ia` @ `c10c30fc5711b328ab4ca4e6dbe8e9926110544d`.
**Base realmente revisada:** checkout visible, `HEAD` en `master` (según `.git/HEAD`). No es la rama Codex.

---

## 1. Resultado de acceso a la rama y al diff exacto

**No fue posible revisar el diseño ni el diff exactos de `codex/kiani-interfaz-ia` en `c10c30fc`.** Evidencia comprobable en esta sesión:

- `opencode.json` deniega `read` sobre `.git/*` y deniega `tool.use shell:*`; no hay shell disponible para ejecutar `git`.
- `glob`/`grep` no encuentran el hash `c10c30fc5711b328ab4ca4e6dbe8e9926110544d` en el árbol visible.
- El registro previo `docs/qa-apk-integridad-android15.md:9` documenta la misma limitación para el commit `5f3c34fd`.
- El checkout visible corresponde a `master`; sus archivos pueden no coincidir con la rama Codex.

**Consecuencia:** este documento **no es una revisión de la rama Codex** ni una garantía de que el parche aplique sobre ella. Es una propuesta aditiva basada solo en el checkout visible. Antes de aplicar nada debe reconciliarse contra el diff real de `c10c30fc`.

**Qué desbloquearía la revisión exacta:**

1. Un worktree legible de `c10c30fc` dentro del espacio de trabajo, o un archivo de diff/parche exportado (sin secretos).
2. Acceso de lectura a `.git` y un `git` ejecutable en una sesión futura.
3. El contrato backend exacto de la rama (esquema Firestore, OpenAPI o documento equivalente) si difiere del visible.

No se inventan endpoints, nombres de campos ni decisiones de la rama Codex.

---

## 2. Revisión estática del checkout visible

### 2.1 Flujo actual

```
Google Sign-In
  → AuthScreen
  → users/{uid} inexistente o perfil incompleto
  → OnboardingScreen (apodo, edad, género, grado)
  → users/{uid} completo
  → diagnóstico
  → eclosión de Mochi
  → KianiMainShell (5 pestañas)
```

### 2.2 Hallazgos exactos

| Área | Archivo y líneas | Hallazgo |
|---|---|---|
| Autenticación | `app/src/main/java/com/example/firebase/GoogleAuthHelper.kt:55-144` | Solo Google Sign-In con `CredentialManager`; no hay `signInAnonymously`. `signOutUser` limpia credenciales y cierra sesión. |
| Compuerta de entrada | `app/src/main/java/com/example/MainActivity.kt:168-193` | Con usuario autenticado se monta `AuthenticatedMentiApp`; no hay compuerta de consentimiento. |
| Perfil obligatorio | `app/src/main/java/com/example/MainActivity.kt:291-303` | Si `profile == null` o `!onboardingCompleted`, se muestra `OnboardingScreen` y se retorna. |
| Diagnóstico obligatorio | `app/src/main/java/com/example/MainActivity.kt:305-319` | Si `!profile.testCompleted`, se muestra el test y se retorna. |
| Mascota obligatoria | `app/src/main/java/com/example/MainActivity.kt:321-331` | Si no hay mascota o no eclosionó, se muestra la ceremonia y se retorna. |
| Shell sin perfil | `app/src/main/java/com/example/MainActivity.kt:453` | `KianiMainShell` hace `val profile = data.profile ?: return`; sin perfil no hay interfaz. |
| Creación de perfil | `app/src/main/java/com/example/data/repository/MentiFirestoreRepository.kt:257-359` | `saveOnboardingProfile` exige apodo, edad, género y grado; crea un documento con más de 30 campos. |
| Perfil parcial | `MentiFirestoreRepository.kt:274-293` | Un documento `users/{uid}` parcial se rechaza con `FAILED_PRECONDITION` (`REG-CONF`); no se repara desde el cliente. |
| Reglas de perfil | `firestore.rules:314-346` | `create` exige 15 campos y `isValidStudentProfile`; `update` valida el documento completo y acciones permitidas. |
| Modelo de perfil | `app/src/main/java/com/example/data/model/DomainModels.kt:136-186` | `StudentProfile` no tiene consentimiento, permisos por función, representación de menores ni revocación. |
| Estado de UI | `app/src/main/java/com/example/ui/viewmodel/MentiUiState.kt:18-22,69-79` | `SyncState` y `DashboardData` no exponen estado de acceso/consentimiento. |
| Pantallas | `HomeScreen.kt:91`, `LearnScreen.kt:70`, `ProgressScreen.kt:56`, `ProfileScreen.kt:76` | Cada pantalla retorna si `data.profile == null`; no hay modo básico. |
| Privacidad en Perfil | `ProfileScreen.kt:335-362` | Solo hay una nota de privacidad y cierre de sesión; no hay permisos ni revocación. |
| Blueprint | `firebase-blueprint.json:5-46` | El esquema visible está desactualizado (edad 10–25, solo décimo/undécimo) frente a `firestore.rules` (10–120, nueve niveles). No se usa como fuente de verdad. |
| Gateway IA | `app/src/main/java/com/example/data/ai/KianiHttpsLearningGateway.kt:15-20` y `docs/ai-gateway-migration.md:11-14` | El contrato ya exige que el servidor verifique consentimiento/edad; hoy no existe una fuente de consentimiento que el gateway pueda consultar. |
| Acceso académico manual | `docs/recompensas-academicas-verificadas.md:7` | `academicAccess/{uid}` se habilita por operador. No sirve para acceso básico y contradice “sin autorizaciones administrativas individuales”. |

### 2.3 Problema concreto

1. **No existe acceso básico:** sin perfil completo no se llega al shell clásico.
2. **No existe consentimiento previo:** no hay estado, versión de política ni registro de autorización.
3. **No hay permisos por función:** progreso, Koins, tutor, diagnóstico y mascota están todos disponibles o todos bloqueados por el mismo perfil.
4. **No hay revocación:** cerrar sesión no revoca consentimiento ni detiene funciones.
5. **No hay representación de menores:** no hay vínculo acudiente–menor ni estado de verificación.
6. **No hay fuente para el gateway:** el servidor no puede consultar una autorización verificable.

### 2.4 Lo que se conserva

- Google Sign-In exclusivo y App Check al inicio (`MainActivity.kt:143-144`).
- Firestore con base nombrada (`MentiFirestoreRepository.kt:76-81`).
- Reglas zero-trust y economía autoritativa existentes.
- `PrivacySanitizer` y `FirestoreErrorHandler` sin cambios.
- Una sola interfaz clásica de 5 pestañas (`KianiMainShell`).
- Lecciones offline existentes (`OfflineLearningLibrary`), sin convertirlas en un perfil local.
- Tutor y gateway existentes, sin añadir un chatbot nuevo.

---

## 3. Requisitos legales frente a decisiones de producto

| Tema | Naturaleza | Estado en esta propuesta |
|---|---|---|
| Autorización del representante legal para tratar datos de menores (Colombia, Ley 1581 de 2012; otras jurisdicciones según público) | **Requisito legal**, alcance exacto sujeto a revisión jurídica | **No satisfecho.** No se declara cumplimiento. |
| Evidencia verificable de consentimiento parental / verificación de edad cuando aplique | **Requisito legal/contractual** según jurisdicción y proveedor | **Bloqueado.** No se identificó un mecanismo gratuito y verificable. No se finge evidencia. |
| Términos del proveedor de IA que permitan público menor de 18 | **Requisito contractual/legal** | **Bloqueado** para Gemini/Firebase AI Logic según `docs/commercial-release-compliance.md:30-34`. |
| Autoatestación de mayoría de edad | **Decisión de producto**, no prueba legal | Se propone, marcada como `unverified`; no se presenta como verificación. |
| Permisos por función (progreso, diagnóstico, mascota, Koins, tutor) | **Decisión de producto y buena práctica de privacidad** | Se propone. |
| Revocación del consentimiento | **Requisito de privacidad variable**; no equivale a borrado completo | Se propone revocación de permisos; el borrado/exportación requiere backend. |
| Sin autorizaciones administrativas individuales | **Decisión del propietario** | Se respeta: no se usa `academicAccess` ni una consola de operador para acceso básico. |
| Sin perfil local independiente | **Decisión del propietario** | Se respeta: no hay Room/DataStore/SharedPreferences de perfil; el mínimo vive en Firestore. |
| Única interfaz clásica | **Decisión del propietario** | Se respeta: mismo `KianiMainShell` y mismas 5 pestañas. |
| Modelo gratuito y cero gastos | **Decisión del propietario** | Se respeta: no se contrata nada; el agente usa `opencode/deepseek-v4.1-flash-free`. |

**No se afirma** que la autoatestación adulta cumpla una norma, que un checkbox sea consentimiento parental, ni que la app esté lista para menores.

---

## 4. Contrato backend propuesto (aditivo, Firestore)

### 4.1 Por qué `accounts/{uid}` y no relajar `users/{uid}`

Se propone un documento **mínimo y separado** `accounts/{uid}` para identidad, consentimiento y permisos. No se relajan las reglas estrictas de `users/{uid}` ni se crean perfiles parciales.

Ventajas:

- Conserva la integridad del perfil académico y de la economía existentes.
- Separa consentimiento/permisos de datos académicos.
- No almacena PII en el documento mínimo.
- Evita el `REG-CONF` de perfiles parciales.
- Permite que el acceso básico exista sin perfil completo.
- El perfil completo sigue siendo opcional y se crea solo cuando el usuario elige personalizar.

No es un “perfil local independiente”: es un documento de servidor, y la UI solo mantiene estado transitorio.

### 4.2 Esquema `accounts/{uid}`

| Campo | Tipo | Obligatorio | Notas |
|---|---|---|---|
| `userId` | string | Sí | Igual al UID de Firebase Auth. |
| `schemaVersion` | integer | Sí | `2` para este contrato. |
| `consentStatus` | string | Sí | `unknown`, `adult_self_attested`, `guardian_pending`, `guardian_attested_unverified`, `guardian_verified`, `revoked`. |
| `ageBand` | string | Sí | `unknown`, `under_13`, `13_17`, `18_plus`. Banda, no edad exacta. |
| `consentMethod` | string | Sí | `none`, `self`, `guardian_declaration`, `trusted_provider`. |
| `evidenceStatus` | string | Sí | `none`, `unverified`, `verified`. El cliente nunca escribe `verified`. |
| `consentPolicyVersion` | string | Sí | Versión de la política aceptada; permite exigir reconsentimiento. |
| `permissions` | map | Sí | `basicAccess`, `progressSync`, `diagnostics`, `pet`, `koins`, `tutor` (booleanos). |
| `createdAt` | timestamp | Sí | `FieldValue.serverTimestamp()`. |
| `updatedAt` | timestamp | Sí | `FieldValue.serverTimestamp()`. |
| `revokedAt` | timestamp | No | Solo al revocar. |

**No se guardan** en `accounts`: apodo, edad exacta, género, grado, correo, foto, mensajes del tutor, evaluaciones, saldo ni inventario.

### 4.3 Esquema `guardian_links/{linkId}` (bloqueado hasta tener verificación)

| Campo | Tipo | Notas |
|---|---|---|
| `minorUserId` | string | UID del menor. |
| `guardianUserId` | string | UID de la cuenta Google del acudiente. |
| `status` | string | `pending`, `verified`, `revoked`. |
| `verificationMethod` | string | `none`, `external_provider`, `institution`. |
| `evidenceRef` | string | Referencia opaca; nunca documentos, fotos ni datos sensibles. |
| `createdAt`, `updatedAt`, `verifiedAt` | timestamp | Servidor. |

Regla clave: **solo un backend confiable (Admin SDK) puede escribir `verified`**. El cliente solo puede crear `pending` o marcar `revoked`. Un inicio de sesión de Google del acudiente prueba control de una cuenta, **no** la representación legal. Por eso no se activa nada con ese solo hecho.

Ese backend debe ser **automatizado y auditado**: no se propone una consola de aprobación individual por usuario. Si no existe un verificador automatizado y legalmente aceptable, no se escribe `guardian_verified`; el menor permanece pendiente.

Este esquema queda **propuesto y bloqueado**: no se implementa hasta que exista un mecanismo de verificación legalmente aceptable y disponible sin coste, o una decisión jurídica explícita.

### 4.4 Transiciones de estado

| Desde | Acción | Hasta | Permisos resultantes |
|---|---|---|---|
| sin documento | autoatestación adulta (18+) | `adult_self_attested` | `basicAccess`, `progressSync`, `diagnostics`, `pet`, `koins`; `tutor=false`; `evidenceStatus=unverified` |
| sin documento | solicitud de menor | `guardian_pending` | todos `false` |
| `guardian_pending` | declaración de acudiente | `guardian_attested_unverified` | todos `false`; no se finge verificación |
| `guardian_pending` / `guardian_attested_unverified` | backend confiable verifica | `guardian_verified` | básicos + progreso/diagnóstico/mascota/Koins; `tutor` solo si el proveedor lo permite |
| cualquiera | revocar | `revoked` | todos `false`; `revokedAt` |
| `revoked` | reconsentimiento explícito | adulto o menor según banda | vuelve al flujo; nunca automático |
| cualquiera | cambia `consentPolicyVersion` | requiere reconsentimiento | permisos no se amplían solos |

`tutor` permanece `false` por defecto incluso para adultos hasta que el proveedor de IA y la revisión legal lo permitan. La autoatestación adulta no autoriza IA para menores ni resuelve el bloqueo de términos.

### 4.5 `users/{uid}` sigue siendo el perfil completo

- Solo se crea cuando el usuario elige personalizar y tiene `progressSync`.
- No se crean perfiles parciales.
- No se cambia el esquema de `StudentProfile` en esta fase.
- La escritura de `users` debe exigir `accounts` con `progressSync` en una fase posterior, **después** de decidir la migración de usuarios existentes. En esta propuesta no se afirma que la revocación ya sea autoritativa para datos históricos.

### 4.6 Diff textual de `firestore.rules` (no aplicado, no desplegado)

> Ruta protegida por la instrucción del propietario. Este es el único lugar donde se entrega el diff; no se editó `firestore.rules`.

```diff
@@ function helpers
+    function isValidAccessPermissions(data) {
+      return data is map &&
+             data.keys().hasOnly(['basicAccess', 'progressSync', 'diagnostics', 'pet', 'koins', 'tutor']) &&
+             data.keys().hasAll(['basicAccess', 'progressSync', 'diagnostics', 'pet', 'koins', 'tutor']) &&
+             data.basicAccess is bool &&
+             data.progressSync is bool &&
+             data.diagnostics is bool &&
+             data.pet is bool &&
+             data.koins is bool &&
+             data.tutor is bool;
+    }
+
+    function isValidAccount(data, userId) {
+      return data.userId == userId &&
+             data.schemaVersion == 2 &&
+             data.consentStatus in ['unknown', 'adult_self_attested', 'guardian_pending', 'guardian_attested_unverified', 'guardian_verified', 'revoked'] &&
+             data.ageBand in ['unknown', 'under_13', '13_17', '18_plus'] &&
+             data.consentMethod in ['none', 'self', 'guardian_declaration', 'trusted_provider'] &&
+             data.evidenceStatus in ['none', 'unverified', 'verified'] &&
+             data.consentPolicyVersion is string && data.consentPolicyVersion.size() <= 40 &&
+             isValidAccessPermissions(data.permissions) &&
+             isValidTimestamp(data.createdAt) &&
+             isValidTimestamp(data.updatedAt);
+    }
+
+    function isNoPermission(data) {
+      return data.permissions.basicAccess == false &&
+             data.permissions.progressSync == false &&
+             data.permissions.diagnostics == false &&
+             data.permissions.pet == false &&
+             data.permissions.koins == false &&
+             data.permissions.tutor == false;
+    }
+
@@ match /databases/{database}/documents
+    match /accounts/{userId} {
+      allow get: if isOwner(userId) && isValidId(userId);
+      allow list: if false;
+
+      allow create: if isOwner(userId) &&
+                       isValidId(userId) &&
+                       isValidAccount(incoming(), userId) &&
+                       incoming().evidenceStatus in ['none', 'unverified'] &&
+                       incoming().permissions.tutor == false &&
+                       (
+                         incoming().consentStatus == 'unknown' ||
+                         (incoming().consentStatus == 'adult_self_attested' &&
+                          incoming().ageBand == '18_plus' &&
+                          incoming().consentMethod == 'self') ||
+                         (incoming().consentStatus == 'guardian_pending' &&
+                          incoming().consentMethod == 'guardian_declaration' &&
+                          isNoPermission(incoming()))
+                       );
+
+      allow update: if isOwner(userId) &&
+                       isValidId(userId) &&
+                       isValidAccount(incoming(), userId) &&
+                       incoming().userId == existing().userId &&
+                       incoming().createdAt == existing().createdAt &&
+                       incoming().diff(existing()).affectedKeys().hasOnly([
+                         'consentStatus', 'ageBand', 'consentMethod', 'evidenceStatus',
+                         'consentPolicyVersion', 'permissions', 'updatedAt', 'revokedAt'
+                       ]) &&
+                       incoming().evidenceStatus != 'verified' &&
+                       incoming().permissions.tutor == false &&
+                       (
+                         (incoming().consentStatus == 'revoked' && isNoPermission(incoming())) ||
+                         (incoming().consentStatus == 'adult_self_attested' &&
+                          incoming().ageBand == '18_plus' &&
+                          incoming().consentMethod == 'self') ||
+                         (incoming().consentStatus == 'guardian_pending' && isNoPermission(incoming())) ||
+                         (incoming().consentStatus == 'guardian_attested_unverified' && isNoPermission(incoming()))
+                       );
+
+      allow delete: if false;
+    }
```

Notas de revisión:

- `guardian_verified` y `evidenceStatus == 'verified'` solo pueden escribirse con Admin SDK; las reglas de cliente no lo permiten.
- Falta definir la transición exacta de `adult_self_attested` a `revoked` y el reconsentimiento; el diff anterior es un punto de partida, no una regla final.
- Falta el chequeo de `accounts` en `users` (fase 2b). No se incluye porque los usuarios existentes no tienen `accounts` y la migración no está decidida. Sin ese chequeo, la revocación es de cliente + `accounts`, no autoritativa para escrituras históricas de `users`.
- El diff **no fue probado** en el emulador; puede requerir ajustes por límites de expresiones y por `diff()` en mapas anidados.

### 4.7 Diff textual de `firebase-blueprint.json` (no aplicado)

```diff
@@ entities
+    "AccountAccess": {
+      "title": "AccountAccess",
+      "description": "Minimal server-side consent and per-function permissions. No PII.",
+      "type": "object",
+      "properties": {
+        "userId": { "type": "string" },
+        "schemaVersion": { "type": "integer", "enum": [2] },
+        "consentStatus": {
+          "type": "string",
+          "enum": ["unknown", "adult_self_attested", "guardian_pending", "guardian_attested_unverified", "guardian_verified", "revoked"]
+        },
+        "ageBand": { "type": "string", "enum": ["unknown", "under_13", "13_17", "18_plus"] },
+        "consentMethod": { "type": "string", "enum": ["none", "self", "guardian_declaration", "trusted_provider"] },
+        "evidenceStatus": { "type": "string", "enum": ["none", "unverified", "verified"] },
+        "consentPolicyVersion": { "type": "string" },
+        "permissions": {
+          "type": "object",
+          "properties": {
+            "basicAccess": { "type": "boolean" },
+            "progressSync": { "type": "boolean" },
+            "diagnostics": { "type": "boolean" },
+            "pet": { "type": "boolean" },
+            "koins": { "type": "boolean" },
+            "tutor": { "type": "boolean" }
+          },
+          "required": ["basicAccess", "progressSync", "diagnostics", "pet", "koins", "tutor"]
+        },
+        "createdAt": { "type": "string", "format": "date-time" },
+        "updatedAt": { "type": "string", "format": "date-time" },
+        "revokedAt": { "type": "string", "format": "date-time" }
+      },
+      "required": ["userId", "schemaVersion", "consentStatus", "ageBand", "consentMethod", "evidenceStatus", "consentPolicyVersion", "permissions", "createdAt", "updatedAt"]
+    },
@@ paths
+    "/accounts/{userId}": {
+      "schema": { "$ref": "#/entities/AccountAccess" },
+      "description": "Minimal consent and per-function permissions; no academic profile or PII."
+    },
```

---

## 5. Flujo de interfaz única

### 5.1 Estados de acceso

| Estado | Pantalla | Acción permitida |
|---|---|---|
| `Loading` | indicador breve | ninguna |
| `Error` | error no bloqueante con reintento y “cerrar sesión” | reintentar o salir |
| `Missing` / `unknown` | `AccessGateScreen` | elegir banda de edad y autorizar o salir |
| `adult_self_attested` | `KianiMainShell` en modo básico | funciones con permiso |
| `guardian_pending` | `GuardianPendingScreen` | cerrar sesión; consultar estado; no hay acceso a datos |
| `guardian_attested_unverified` | `GuardianPendingScreen` | igual; no se finge verificación |
| `guardian_verified` | `KianiMainShell` | funciones con permiso |
| `revoked` | `AccessRevokedScreen` | reconsentimiento explícito o salir |

### 5.2 Flujo adulto

1. Google Sign-In.
2. `AccessGateScreen`: elige “18 años o más”.
3. Lee el resumen de consentimiento y confirma.
4. Se crea/actualiza `accounts/{uid}` con `adult_self_attested`, `evidenceStatus=unverified` y permisos básicos.
5. Entra al mismo `KianiMainShell` en modo básico.
6. Puede personalizar el perfil completo cuando quiera; eso crea `users/{uid}` y habilita diagnóstico/mascota según permisos.

No se pide apodo, edad exacta, género ni grado para el acceso básico.

### 5.3 Flujo de menor

1. Google Sign-In.
2. `AccessGateScreen`: elige “menos de 13” o “13 a 17”.
3. Se muestra `GuardianPendingScreen` con texto claro: **“Todavía no hemos verificado la autorización de tu acudiente.”**
4. Se puede crear `guardian_links/{id}` en estado `pending` con el UID del acudiente, si el acudiente inicia sesión con su propia cuenta Google.
5. **No se activan** progreso, diagnóstico, mascota, Koins ni tutor.
6. Solo un backend confiable puede pasar a `verified`; no hay aprobación manual por operador.
7. Si no existe un mecanismo gratuito y verificable, el menor queda bloqueado para funciones con datos. Es el resultado honesto, no un fallo que se deba ocultar.

### 5.4 Flujo de revocación

1. Perfil → “Privacidad y permisos” → “Revocar consentimiento”.
2. Diálogo de confirmación con consecuencias: se detienen sincronización, diagnóstico, mascota, Koins y tutor; no se borran automáticamente los datos académicos.
3. Se escribe `consentStatus=revoked`, todos los permisos `false`, `revokedAt`.
4. La app vuelve a `AccessRevokedScreen`; no hay reconsentimiento automático.
5. Reconsentimiento explícito vuelve al flujo adulto o de menor.
6. El borrado/exportación completo requiere backend y no se declara implementado.

### 5.5 Modo básico dentro del shell clásico

Se conserva `KianiMainShell` y las 5 pestañas. No hay segunda navegación ni “modo invitado” local.

Para que las pantallas existentes no retornen con `profile == null`, se pasa un `StudentProfile` **derivado en memoria** desde `AccountAccess`:

```kotlin
fun AccountAccess.toBasicStudentProfile(): StudentProfile = StudentProfile(
    id = userId,
    userId = userId,
    nickname = "Explorador",
    age = 0L,
    gender = "prefiero_no_responder",
    grade = "",
    onboardingCompleted = false,
    testCompleted = false
)
```

No se persiste. `grade=""` muestra “Nivel no especificado”; `age=0` no inventa una edad. No es un perfil local independiente: es una vista derivada del documento de servidor.

| Pestaña | Modo básico |
|---|---|
| Inicio | Banner “Modo básico”; sugerencias y acceso a “Personalizar”. Sin IA si falta permiso. |
| Aprender | Lecciones offline existentes; clases IA deshabilitadas con motivo si falta `progressSync`. |
| Mochi | Tarjeta bloqueada si falta `pet` o no hay mascota; no se escriben cuidados. |
| Tutor | Tarjeta bloqueada si falta `tutor` o el proveedor no es apto; no se añade chatbot. |
| Progreso | Tarjeta “Activa el progreso” si falta `progressSync`; no se muestran datos inventados. |
| Perfil | Permisos por función, estado de acudiente, revocación y cierre de sesión. |

### 5.6 Propiedad de la interfaz

- `MainActivity.kt` es el punto técnico de la compuerta; el diff se propone abajo.
- `AccessGateScreen.kt`, `GuardianPendingScreen.kt`, `AccessRevokedScreen.kt`, `ProfileScreen.kt` y `strings.xml` son propiedad visual de ChatGPT según `AGENTS.md`.
- **No se editaron esos archivos.** Los cambios de UI se entregan como texto para que ChatGPT los aplique y revise el copy.
- No se añade un chatbot: la compuerta es un formulario; el Tutor existente no se amplía.

---

## 6. Parche técnico concreto (diffs textuales)

### 6.1 Nuevo `app/src/main/java/com/example/data/model/AccountAccess.kt`

```kotlin
package com.example.data.model

enum class ConsentStatus(val wire: String) {
    UNKNOWN("unknown"),
    ADULT_SELF_ATTESTED("adult_self_attested"),
    GUARDIAN_PENDING("guardian_pending"),
    GUARDIAN_ATTESTED_UNVERIFIED("guardian_attested_unverified"),
    GUARDIAN_VERIFIED("guardian_verified"),
    REVOKED("revoked");

    companion object {
        fun fromWire(raw: String?): ConsentStatus =
            entries.firstOrNull { it.wire == raw } ?: UNKNOWN
    }
}

enum class AgeBand(val wire: String) {
    UNKNOWN("unknown"),
    UNDER_13("under_13"),
    THIRTEEN_TO_SEVENTEEN("13_17"),
    EIGHTEEN_PLUS("18_plus");

    companion object {
        fun fromWire(raw: String?): AgeBand =
            entries.firstOrNull { it.wire == raw } ?: UNKNOWN
    }
}

enum class EvidenceStatus(val wire: String) {
    NONE("none"),
    UNVERIFIED("unverified"),
    VERIFIED("verified");

    companion object {
        fun fromWire(raw: String?): EvidenceStatus =
            entries.firstOrNull { it.wire == raw } ?: NONE
    }
}

enum class AccessFeature(val wire: String) {
    BASIC("basicAccess"),
    PROGRESS("progressSync"),
    DIAGNOSTICS("diagnostics"),
    PET("pet"),
    KOINS("koins"),
    TUTOR("tutor")
}

data class AccessPermissions(
    val basicAccess: Boolean = false,
    val progressSync: Boolean = false,
    val diagnostics: Boolean = false,
    val pet: Boolean = false,
    val koins: Boolean = false,
    val tutor: Boolean = false
) {
    fun allows(feature: AccessFeature): Boolean = when (feature) {
        AccessFeature.BASIC -> basicAccess
        AccessFeature.PROGRESS -> progressSync
        AccessFeature.DIAGNOSTICS -> diagnostics
        AccessFeature.PET -> pet
        AccessFeature.KOINS -> koins
        AccessFeature.TUTOR -> tutor
    }

    fun with(feature: AccessFeature, allowed: Boolean): AccessPermissions = when (feature) {
        AccessFeature.BASIC -> copy(basicAccess = allowed)
        AccessFeature.PROGRESS -> copy(progressSync = allowed)
        AccessFeature.DIAGNOSTICS -> copy(diagnostics = allowed)
        AccessFeature.PET -> copy(pet = allowed)
        AccessFeature.KOINS -> copy(koins = allowed)
        AccessFeature.TUTOR -> copy(tutor = allowed)
    }
}

data class AccountAccess(
    val userId: String = "",
    val schemaVersion: Int = 2,
    val consentStatus: ConsentStatus = ConsentStatus.UNKNOWN,
    val ageBand: AgeBand = AgeBand.UNKNOWN,
    val consentMethod: String = "none",
    val evidenceStatus: EvidenceStatus = EvidenceStatus.NONE,
    val consentPolicyVersion: String = "",
    val permissions: AccessPermissions = AccessPermissions(),
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val revokedAt: Long = 0L
) {
    val isRevoked: Boolean get() = consentStatus == ConsentStatus.REVOKED
    val hasBasicAccess: Boolean get() = permissions.basicAccess && !isRevoked
    val needsConsentGate: Boolean get() = consentStatus == ConsentStatus.UNKNOWN
    val isMinorPending: Boolean get() =
        consentStatus == ConsentStatus.GUARDIAN_PENDING ||
            consentStatus == ConsentStatus.GUARDIAN_ATTESTED_UNVERIFIED
}
```

### 6.2 Nuevo `app/src/main/java/com/example/domain/access/AccessPolicy.kt`

```kotlin
package com.example.domain.access

import com.example.data.model.AccessPermissions
import com.example.data.model.AccountAccess
import com.example.data.model.AgeBand
import com.example.data.model.ConsentStatus
import com.example.data.model.EvidenceStatus

/**
 * Decisión de producto, no dictamen jurídico.
 * La autoatestación adulta se marca "unverified"; no es prueba de edad.
 */
object AccessPolicy {
    const val POLICY_VERSION = "2026-12-p0"
    const val SCHEMA_VERSION = 2

    fun newAccount(userId: String): AccountAccess = AccountAccess(
        userId = userId,
        schemaVersion = SCHEMA_VERSION,
        consentPolicyVersion = POLICY_VERSION
    )

    fun adultSelfAttested(userId: String): AccountAccess = newAccount(userId).copy(
        consentStatus = ConsentStatus.ADULT_SELF_ATTESTED,
        ageBand = AgeBand.EIGHTEEN_PLUS,
        consentMethod = "self",
        evidenceStatus = EvidenceStatus.UNVERIFIED,
        permissions = AccessPermissions(
            basicAccess = true,
            progressSync = true,
            diagnostics = true,
            pet = true,
            koins = true,
            tutor = false
        )
    )

    fun minorGuardianPending(userId: String, ageBand: AgeBand): AccountAccess = newAccount(userId).copy(
        consentStatus = ConsentStatus.GUARDIAN_PENDING,
        ageBand = ageBand,
        consentMethod = "guardian_declaration",
        evidenceStatus = EvidenceStatus.NONE,
        permissions = AccessPermissions()
    )

    /**
     * Una declaración del acudiente no es evidencia verificada.
     * Se conserva el estado para mostrar "pendiente", pero no se concede ningún permiso.
     */
    fun guardianAttestedUnverified(userId: String, ageBand: AgeBand): AccountAccess = newAccount(userId).copy(
        consentStatus = ConsentStatus.GUARDIAN_ATTESTED_UNVERIFIED,
        ageBand = ageBand,
        consentMethod = "guardian_declaration",
        evidenceStatus = EvidenceStatus.UNVERIFIED,
        permissions = AccessPermissions()
    )

    fun revoke(current: AccountAccess): AccountAccess = current.copy(
        consentStatus = ConsentStatus.REVOKED,
        evidenceStatus = EvidenceStatus.NONE,
        permissions = AccessPermissions()
    )

    fun requiresReconsent(current: AccountAccess): Boolean =
        current.consentPolicyVersion != POLICY_VERSION

    fun canWriteProgress(access: AccountAccess?): Boolean =
        access != null && !access.isRevoked && access.permissions.progressSync

    fun canUseTutor(access: AccountAccess?, providerEligibleForMinors: Boolean): Boolean {
        if (access == null || access.isRevoked || !access.permissions.tutor) return false
        return providerEligibleForMinors || access.ageBand == AgeBand.EIGHTEEN_PLUS
    }
}
```

> `guardian_verified` no se construye en el cliente. Solo un backend confiable puede escribir ese estado con Admin SDK.

### 6.3 Nuevo `app/src/main/java/com/example/data/repository/AccountAccessRepository.kt`

```kotlin
package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.AccessPermissions
import com.example.data.model.AccountAccess
import com.example.data.model.AgeBand
import com.example.data.model.ConsentStatus
import com.example.data.model.EvidenceStatus
import com.example.domain.access.AccessPolicy
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AccountAccessRepository(context: Context) {
    private val db = FirebaseFirestore.getInstance(
        context.applicationContext.getString(R.string.firestore_database_id)
    )
    private val auth: FirebaseAuth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: error("Debes iniciar sesión con Google para continuar.")

    fun observe(userId: String): Flow<AccountAccess?> =
        db.collection("accounts").document(userId).snapshots().map { snap ->
            if (!snap.exists()) return@map null
            val perms = snap.get("permissions") as? Map<*, *> ?: emptyMap<Any, Any>()
            AccountAccess(
                userId = snap.getString("userId").orEmpty(),
                schemaVersion = snap.getLong("schemaVersion")?.toInt() ?: 0,
                consentStatus = ConsentStatus.fromWire(snap.getString("consentStatus")),
                ageBand = AgeBand.fromWire(snap.getString("ageBand")),
                consentMethod = snap.getString("consentMethod").orEmpty(),
                evidenceStatus = EvidenceStatus.fromWire(snap.getString("evidenceStatus")),
                consentPolicyVersion = snap.getString("consentPolicyVersion").orEmpty(),
                permissions = AccessPermissions(
                    basicAccess = perms["basicAccess"] as? Boolean ?: false,
                    progressSync = perms["progressSync"] as? Boolean ?: false,
                    diagnostics = perms["diagnostics"] as? Boolean ?: false,
                    pet = perms["pet"] as? Boolean ?: false,
                    koins = perms["koins"] as? Boolean ?: false,
                    tutor = perms["tutor"] as? Boolean ?: false
                ),
                createdAt = snap.getTimestamp("createdAt")?.toDate()?.time ?: 0L,
                updatedAt = snap.getTimestamp("updatedAt")?.toDate()?.time ?: 0L,
                revokedAt = snap.getTimestamp("revokedAt")?.toDate()?.time ?: 0L
            )
        }

    suspend fun writeConsent(next: AccountAccess): Result<Unit> = runCatching {
        val uid = requireUserId()
        require(next.userId == uid) { "El consentimiento no pertenece a la sesión actual." }
        val ref = db.collection("accounts").document(uid)
        db.runTransaction { tx ->
            val snap = tx.get(ref)
            val data = next.toWriteMap(includeCreatedAt = !snap.exists())
            tx.set(ref, data, SetOptions.merge())
        }.await()
    }

    suspend fun grantAdultSelfAttestation(): Result<Unit> =
        writeConsent(AccessPolicy.adultSelfAttested(requireUserId()))

    suspend fun requestGuardianConsent(ageBand: AgeBand): Result<Unit> =
        writeConsent(AccessPolicy.minorGuardianPending(requireUserId(), ageBand))

    suspend fun revokeConsent(current: AccountAccess): Result<Unit> =
        writeConsent(AccessPolicy.revoke(current))

    private fun AccountAccess.toWriteMap(includeCreatedAt: Boolean): Map<String, Any?> {
        val map = mutableMapOf<String, Any?>(
            "userId" to userId,
            "schemaVersion" to schemaVersion,
            "consentStatus" to consentStatus.wire,
            "ageBand" to ageBand.wire,
            "consentMethod" to consentMethod,
            "evidenceStatus" to evidenceStatus.wire,
            "consentPolicyVersion" to consentPolicyVersion,
            "permissions" to mapOf(
                "basicAccess" to permissions.basicAccess,
                "progressSync" to permissions.progressSync,
                "diagnostics" to permissions.diagnostics,
                "pet" to permissions.pet,
                "koins" to permissions.koins,
                "tutor" to permissions.tutor
            ),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (includeCreatedAt) map["createdAt"] = FieldValue.serverTimestamp()
        if (consentStatus == ConsentStatus.REVOKED) {
            map["revokedAt"] = FieldValue.serverTimestamp()
        } else if (!includeCreatedAt) {
            // Al reconsentir se limpia la marca anterior; en creación no existe.
            map["revokedAt"] = FieldValue.delete()
        }
        return map
    }
}
```

> El repositorio nunca escribe `evidenceStatus=verified` ni `consentStatus=guardian_verified`. Las reglas deben rechazarlo si un cliente lo intenta.

### 6.4 Diff textual de `MainActivity.kt` (no aplicado)

```diff
@@ imports
+import com.example.data.model.AccessFeature
+import com.example.data.model.AccountAccess
+import com.example.data.model.AgeBand
+import com.example.data.repository.AccountAccessRepository
+import com.example.domain.access.AccessPolicy
+import com.example.ui.screens.AccessGateScreen
+import com.example.ui.screens.AccessRevokedScreen
+import com.example.ui.screens.GuardianPendingScreen
+import kotlinx.coroutines.flow.catch
+import kotlinx.coroutines.flow.map
@@ setContent
             val currentUser by Firebase.auth.authStateFlow().collectAsStateWithLifecycle(
                 initialValue = Firebase.auth.currentUser
             )
+            val accessRepository = remember { AccountAccessRepository(applicationContext) }
@@
                     val user = currentUser
                     if (user == null) {
                         AuthScreen(onAuthSuccess = {})
                     } else {
                         key(user.uid) {
-                            AuthenticatedMentiApp(
-                                currentUserId = user.uid,
-                                accessibility = accessibility,
-                                a11yPrefs = a11yPrefs
-                            )
+                            AccessGate(
+                                userId = user.uid,
+                                accessRepository = accessRepository,
+                                accessibility = accessibility,
+                                a11yPrefs = a11yPrefs
+                            )
                         }
                     }
@@
 }
+
+private sealed interface AccessUiState {
+    data object Loading : AccessUiState
+    data class Ready(val access: AccountAccess?) : AccessUiState
+    data class Error(val message: String) : AccessUiState
+}
+
+@Composable
+private fun AccessGate(
+    userId: String,
+    accessRepository: AccountAccessRepository,
+    accessibility: AccessibilitySettings,
+    a11yPrefs: AccessibilityPreferences
+) {
+    val scope = rememberCoroutineScope()
+    val context = LocalContext.current
+    val credentialManager = remember(context) { CredentialManager.create(context) }
+    val accessState by produceState<AccessUiState>(AccessUiState.Loading, userId) {
+        accessRepository.observe(userId)
+            .map<AccountAccess?, AccessUiState> { AccessUiState.Ready(it) }
+            .catch { emit(AccessUiState.Error(it.message ?: "No pudimos leer el consentimiento.")) }
+            .collect { value = it }
+    }
+
+    when (val state = accessState) {
+        AccessUiState.Loading -> LoadingScreen()
+        is AccessUiState.Error -> AccessErrorScreen(
+            message = state.message,
+            onRetry = { /* incrementar un trigger y repetir observe */ },
+            onSignOut = { signOutUser(credentialManager, scope) }
+        )
+        is AccessUiState.Ready -> {
+            val access = state.access
+            var forceGate by remember { mutableStateOf(false) }
+            when {
+                access == null || access.needsConsentGate || forceGate -> AccessGateScreen(
+                    onAdultSelfAttest = {
+                        forceGate = false
+                        scope.launch { accessRepository.grantAdultSelfAttestation() }
+                    },
+                    onMinorRequest = { band: AgeBand ->
+                        forceGate = false
+                        scope.launch { accessRepository.requestGuardianConsent(band) }
+                    },
+                    onSignOut = { signOutUser(credentialManager, scope) }
+                )
+                access.consentStatus == com.example.data.model.ConsentStatus.REVOKED -> AccessRevokedScreen(
+                    // Reconsentir vuelve a la compuerta de edad; nunca autoatestarse adulto desde aquí.
+                    onReconsent = { forceGate = true },
+                    onSignOut = { signOutUser(credentialManager, scope) }
+                )
+                access.isMinorPending -> GuardianPendingScreen(
+                    onSignOut = { signOutUser(credentialManager, scope) }
+                )
+                else -> AuthenticatedMentiApp(
+                    currentUserId = userId,
+                    accessibility = accessibility,
+                    a11yPrefs = a11yPrefs,
+                    access = access
+                )
+            }
+        }
+    }
+}
@@ AuthenticatedMentiApp
 private fun AuthenticatedMentiApp(
     currentUserId: String,
     accessibility: AccessibilitySettings,
-    a11yPrefs: AccessibilityPreferences
+    a11yPrefs: AccessibilityPreferences,
+    access: AccountAccess
 ) {
@@
         is SyncState.Ready -> {
             val data = sync.data
-            val profile = data.profile
+            val storedProfile = data.profile
+            val profile = storedProfile ?: access.toBasicStudentProfile()
+            val effectiveData = if (storedProfile == null) data.copy(profile = profile) else data
             val pet = data.pet

-            // 1. Onboarding Gate
-            if (profile == null || !profile.onboardingCompleted) {
+            // 1. Onboarding completo solo si el usuario eligió personalizar.
+            if (storedProfile != null && !storedProfile.onboardingCompleted) {
                 OnboardingScreen(
@@
                 return
             }

-            // 2. Viral Adaptive Learning Test Gate (initial or retake)
-            if (!profile.testCompleted || retakingTest) {
+            // 2. Diagnóstico solo con permiso y perfil completo.
+            if (storedProfile != null && (!storedProfile.testCompleted || retakingTest) &&
+                access.permissions.diagnostics
+            ) {
@@
             }

-            // 3. Profile Reveal + Mysterious Egg Hatching Ceremony Gate
-            if (pet == null || !pet.hatched) {
+            // 3. Mascota solo con permiso y perfil completo.
+            if (storedProfile != null && (pet == null || !pet.hatched) && access.permissions.pet) {
@@
@@
 internal fun KianiMainShell(
     data: DashboardData,
     pet: VirtualPet,
+    access: AccountAccess,
     lessonState: LessonSessionUiState,
@@
             KianiMainShell(
-                data = data,
-                pet = pet,
+                data = effectiveData,
+                pet = pet ?: VirtualPet(userId = currentUserId, name = "Mochi", hatched = false),
+                access = access,
@@
-                onSendTutorMessage = { viewModel.sendTutorMessage(it) },
+                onSendTutorMessage = {
+                    if (AccessPolicy.canUseTutor(access, providerEligibleForMinors = false)) {
+                        viewModel.sendTutorMessage(it)
+                    } else {
+                        viewModel.showMessage("El Tutor IA no está disponible para este perfil.")
+                    }
+                },
@@
-                onBuyShopItem = { item -> viewModel.buyShopItem(item) },
+                onBuyShopItem = { item ->
+                    if (access.permissions.koins) viewModel.buyShopItem(item)
+                    else viewModel.showMessage("Koins no está activado para este perfil.")
+                },
@@
-                onCareForPet = { action, item -> viewModel.careForPet(action, item) },
+                onCareForPet = { action, item ->
+                    if (access.permissions.pet) viewModel.careForPet(action, item)
+                    else viewModel.showMessage("Activa el permiso de Mochi para cuidarla.")
+                },
```

Notas:

- `LoadingScreen` y `AccessErrorScreen` son nuevos composables mínimos; pueden vivir en `MainActivity.kt` o en un archivo de UI propiedad de ChatGPT.
- `produceState` con `catch` necesita un `retryTrigger` para el reintento; el comentario del diff lo indica.
- `KianiMainShell` debe aceptar `access` y usar `access.permissions` para mostrar tarjetas bloqueadas. Ese cambio de UI es de ChatGPT; no se edita aquí.
- `pet` se pasa como `VirtualPet` no nulo para no romper la firma; si no hay mascota, es un marcador visual y los callbacks de cuidado están bloqueados. No se persiste.
- `onGenerateTopics`, `onStartLesson`, `onRetakeTest` y `onSaveProfileSettings` deben recibir guards equivalentes; se omiten del diff para no hacerlo ilegible.
- La extensión `AccountAccess.toBasicStudentProfile()` (sección 5.5) debe añadirse a `AccountAccess.kt`; no persiste nada ni crea un perfil local.
- El perfil derivado usa `nickname = "Explorador"`, `age = 0L`, `grade = ""` y `onboardingCompleted = false`; las pantallas deben mostrar “sin especificar” en lugar de inventar datos.

### 6.5 Diff textual de `ProfileScreen.kt` (propiedad de ChatGPT; no aplicado)

```diff
 fun ProfileScreen(
     data: DashboardData,
     ...
+    access: AccountAccess,
+    onTogglePermission: (AccessFeature, Boolean) -> Unit,
+    onRevokeConsent: () -> Unit,
+    onRequestGuardian: () -> Unit,
     onSignOut: () -> Unit,
 )
@@
+        item {
+            MentiCard(modifier = Modifier.fillMaxWidth()) {
+                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
+                    Text("Privacidad y permisos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
+                    Text(
+                        "Puedes decidir qué funciones usan tus datos. Revocar no borra automáticamente tu progreso.",
+                        style = MaterialTheme.typography.bodySmall,
+                        color = MaterialTheme.colorScheme.onSurfaceVariant
+                    )
+                    PermissionRow("Guardar mi progreso", access.permissions.progressSync) {
+                        onTogglePermission(AccessFeature.PROGRESS, it)
+                    }
+                    PermissionRow("Diagnóstico de aprendizaje", access.permissions.diagnostics) {
+                        onTogglePermission(AccessFeature.DIAGNOSTICS, it)
+                    }
+                    PermissionRow("Cuidar a Mochi", access.permissions.pet) {
+                        onTogglePermission(AccessFeature.PET, it)
+                    }
+                    PermissionRow("Usar Koins", access.permissions.koins) {
+                        onTogglePermission(AccessFeature.KOINS, it)
+                    }
+                    PermissionRow(
+                        "Tutor IA",
+                        access.permissions.tutor,
+                        enabled = access.permissions.tutor,
+                        supporting = "No disponible hasta cumplir las condiciones del proveedor y la revisión legal."
+                    ) {
+                        onTogglePermission(AccessFeature.TUTOR, it)
+                    }
+                    if (access.isMinorPending) {
+                        Text("Representación de menores: pendiente de verificación.", style = MaterialTheme.typography.bodySmall)
+                    }
+                    OutlinedButton(onClick = onRevokeConsent, modifier = Modifier.fillMaxWidth()) {
+                        Text("Revocar consentimiento")
+                    }
+                }
+            }
+        }
```

`PermissionRow` es un composable nuevo; el copy debe revisarlo ChatGPT. No se edita `ProfileScreen.kt`.

### 6.6 Claves de `strings.xml` propuestas (propiedad de ChatGPT; no aplicado)

```xml
<string name="access_gate_title">Antes de empezar</string>
<string name="access_gate_body">Kiani necesita saber qué funciones puedes usar. No guardaremos tu nombre, edad exacta ni nivel hasta que elijas personalizar tu perfil.</string>
<string name="access_gate_age_under_13">Tengo menos de 13 años</string>
<string name="access_gate_age_teen">Tengo entre 13 y 17 años</string>
<string name="access_gate_age_adult">Tengo 18 años o más</string>
<string name="access_gate_adult_action">Continuar como adulto</string>
<string name="access_gate_minor_action">Solicitar autorización de mi acudiente</string>
<string name="access_gate_now_now">Ahora no</string>
<string name="access_guardian_pending_title">Autorización pendiente</string>
<string name="access_guardian_pending_body">Todavía no hemos verificado la autorización de tu acudiente. No activaremos progreso, tutor, Koins ni diagnóstico hasta verificarla.</string>
<string name="access_revoked_title">Consentimiento revocado</string>
<string name="access_revoked_body">Puedes volver a autorizar cuando quieras. Mientras tanto, no sincronizaremos progreso ni usaremos funciones que dependan de tus datos.</string>
<string name="access_basic_banner">Estás en modo básico. Puedes personalizar tu perfil cuando quieras.</string>
<string name="access_permission_progress">Guardar mi progreso</string>
<string name="access_permission_diagnostics">Hacer el diagnóstico de aprendizaje</string>
<string name="access_permission_pet">Cuidar a Mochi</string>
<string name="access_permission_koins">Usar Koins</string>
<string name="access_permission_tutor">Usar el Tutor IA</string>
<string name="access_permission_tutor_unavailable">El Tutor IA no está disponible para este perfil hasta que se cumplan las condiciones del proveedor y la revisión legal.</string>
<string name="access_revoke">Revocar consentimiento</string>
<string name="access_revoke_confirm">Se detendrán la sincronización, el tutor, Koins y el diagnóstico. ¿Continuar?</string>
```

No se edita `strings.xml`; ChatGPT debe revisar tono, longitud y traducción.

---

## 7. Pruebas propuestas (ninguna ejecutada)

> **Ninguna prueba de esta sección fue ejecutada en esta sesión.** No hay shell, Gradle, SDK Android, emulador Firestore, `node` ni `adb` disponibles. La columna “Estado” es siempre “propuesta”; no hay PASS/FAIL. Los resultados históricos de `DEVELOPMENT_LOG.md` no se reejecutaron y no se usan como evidencia de este parche.

| ID | Prueba | Tipo | Casos | Estado |
|---|---|---|---|---|
| P-01 | Cuenta nueva sin permisos precargados | JVM puro | `newAccount` deja `consentStatus=unknown` y todos los permisos `false` | Propuesta |
| P-02 | Autoatestación adulta | JVM puro | 18+ concede básico/progreso/diagnóstico/mascota/Koins; `tutor=false`; `evidenceStatus=unverified` | Propuesta |
| P-03 | Menor pendiente | JVM puro | `guardian_pending` no concede ningún permiso | Propuesta |
| P-04 | Declaración de acudiente no verificada | JVM puro | `guardian_attested_unverified` no concede nada; no se presenta como verificado | Propuesta |
| P-05 | Recurrente | JVM + emulador | Segundo inicio no duplica `accounts`, no resetea consentimiento ni permisos | Propuesta |
| P-06 | Revocación | JVM + emulador | Revocar deja todos los permisos `false`, `consentStatus=revoked`; no se reconsiente solo | Propuesta |
| P-07 | Aislamiento | Emulador Firestore | UID A no lee/escribe `accounts`, `users`, `guardian_links` de UID B | Propuesta |
| P-08 | Navegación básica | Compose/Robolectric | Google → gate → modo básico; sin perfil completo; 5 pestañas; Tutor/Progreso bloqueados con motivo | Propuesta |
| P-09 | Cliente no puede verificarse | Emulador Firestore | Cliente no puede escribir `evidenceStatus=verified`, `guardian_verified` ni `tutor=true` | Propuesta |
| P-10 | Escritura de perfil con permiso | Emulador Firestore | `users/{uid}` solo se crea/actualiza con `accounts.progressSync=true` (fase 2b) | Propuesta, bloqueada por migración |
| P-11 | Sin perfil local | Robolectric | Tras matar el proceso no hay perfil en DataStore/SharedPreferences; solo Firestore | Propuesta |
| P-12 | Sin conexión | Manual/Robolectric | Sin red no se crea perfil local; se muestra error y no se inventan datos | Propuesta |
| P-13 | Dos cuentas | Dispositivo real | Cambio de cuenta no mezcla progreso, Koins, tutor ni consentimiento | Propuesta, requiere dispositivo |
| P-14 | Revocación y reconsentimiento | Dispositivo real | Revocar detiene funciones; reconsentir es explícito y restaura solo lo autorizado | Propuesta, requiere dispositivo |

### 7.1 Esquema de `AccountAccessPolicyTest.kt` (no añadido al árbol)

```kotlin
package com.example

import com.example.data.model.AccessFeature
import com.example.data.model.AgeBand
import com.example.data.model.ConsentStatus
import com.example.data.model.EvidenceStatus
import com.example.domain.access.AccessPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountAccessPolicyTest {
    @Test
    fun `new account has no preloaded permissions`() {
        val access = AccessPolicy.newAccount("uid-1")
        assertEquals(ConsentStatus.UNKNOWN, access.consentStatus)
        AccessFeature.entries.forEach { assertFalse(access.permissions.allows(it)) }
    }

    @Test
    fun `adult self attestation grants basics but never tutor`() {
        val access = AccessPolicy.adultSelfAttested("uid-1")
        assertTrue(access.permissions.progressSync)
        assertTrue(access.permissions.diagnostics)
        assertTrue(access.permissions.pet)
        assertTrue(access.permissions.koins)
        assertFalse(access.permissions.tutor)
        assertEquals(EvidenceStatus.UNVERIFIED, access.evidenceStatus)
    }

    @Test
    fun `minor pending grants no feature`() {
        val access = AccessPolicy.minorGuardianPending("uid-1", AgeBand.THIRTEEN_TO_SEVENTEEN)
        AccessFeature.entries.forEach { assertFalse(access.permissions.allows(it)) }
    }

    @Test
    fun `unverified guardian declaration still grants nothing`() {
        val access = AccessPolicy.guardianAttestedUnverified("uid-1", AgeBand.UNDER_13)
        AccessFeature.entries.forEach { assertFalse(access.permissions.allows(it)) }
    }

    @Test
    fun `revocation clears every permission`() {
        val access = AccessPolicy.revoke(AccessPolicy.adultSelfAttested("uid-1"))
        assertEquals(ConsentStatus.REVOKED, access.consentStatus)
        AccessFeature.entries.forEach { assertFalse(access.permissions.allows(it)) }
    }
}
```

### 7.2 Casos propuestos para `firestore.test.js` (no añadidos)

- `accounts`: crear cuenta nueva sin permisos; el cliente no puede crear con `tutor=true`.
- `accounts`: el cliente no puede escribir `evidenceStatus=verified` ni `guardian_verified`.
- `accounts`: adulto puede autoatestarse y revocar; un segundo usuario no puede leer ni escribir.
- `accounts`: menor puede quedar en `guardian_pending` sin permisos; no puede autoascenderse.
- `users`: creación con `accounts.progressSync=false` rechazada (fase 2b).
- `users`: creación con `accounts.progressSync=true` aceptada con el esquema completo existente.
- `guardian_links`: solo `pending`/`revoked` desde cliente; `verified` rechazado.

### 7.3 Pruebas de navegación propuestas (no añadidas)

`AccessNavigationTest` (Compose/Robolectric):

1. Google autenticado + `accounts=null` → `AccessGateScreen`, sin `OnboardingScreen`.
2. Adulto autoatestado → `KianiMainShell`, 5 pestañas, banner básico, sin perfil completo.
3. Menor pendiente → `GuardianPendingScreen`, sin pestañas de datos.
4. Revocado → `AccessRevokedScreen`; reconsentimiento explícito vuelve al gate.
5. Tutor/Progreso bloqueados muestran motivo y no llaman callbacks.
6. Volver atrás no pierde la pestaña activa ni crea un perfil local.

---

## 8. Dependencias no disponibles gratis y bloqueos

| Dependencia | Para qué | ¿Gratuita y verificable? | Estado |
|---|---|---|---|
| Verificación de edad / consentimiento parental | Autorizar menores con evidencia | **No se identificó** un mecanismo gratuito y verificable | Bloqueado; no se finge evidencia |
| Backend confiable para escribir `guardian_verified` | Verificación automática, no aprobación manual | Requiere hosting/Admin SDK; no gratuito a escala | Bloqueado; no desplegado |
| Proveedor de IA apto para menores | Tutor, diagnóstico, clases | Gemini/Firebase AI Logic bloqueado por términos; Qwen autoalojado requiere hosting; modelo local no cabe en móviles modestos | Bloqueado; no se contrata nada |
| Revisión jurídica | Ley 1581, consentimiento, privacidad, términos | Servicio profesional, no gratuito | Pendiente; no se declara cumplimiento |
| Borrado/exportación de datos | Revocación completa | Requiere backend y automatización | No implementado |
| APK de QA e integridad Android 15 | Cerrar P0 de APK | Depende de artefactos/credenciales existentes | Sigue abierto (`docs/qa-apk-integridad-android15.md`); no se tocó |
| Google Sign-In / Firebase Auth / Firestore | Identidad y sincronización | Servicios existentes con términos y cuotas propias | No se añadió coste; no se modificó configuración |
| Modelo del agente | Esta sesión | `opencode/deepseek-v4.1-flash-free` según `opencode.json` | Sin gasto; no se invocó proveedor de pago |

**Cero gastos:** no se contrató hosting, verificación, IA, abogado ni servicio de pago. No se añadieron dependencias. No se ejecutó una compilación que pudiera consumir cuotas.

---

## 9. Decisiones pendientes del propietario

1. **Contrato:** aprobar `accounts/{uid}` aditivo o preferir relajar `users/{uid}`. La propuesta recomienda `accounts` para no tocar la economía ni el perfil estricto.
2. **Autoatestación adulta:** aprobar como decisión de producto, sabiendo que **no es prueba legal de edad**.
3. **Menores:** decidir entre bloquear funciones con datos hasta tener verificación (recomendado y honesto) o permitir un modo básico sin datos. No se recomienda aceptar una declaración no verificada como consentimiento.
4. **Reglas:** aprobar el diff y ejecutar pruebas de emulador antes de cualquier despliegue. No se despliega en este paso.
5. **Migración de usuarios existentes:** decidir si se bloquean escrituras hasta pasar por el gate o si se aplica una excepción temporal. No se debe conceder consentimiento silencioso.
6. **`academicAccess`:** retirarlo del camino de acceso básico; queda solo para el API académico si el propietario lo mantiene.
7. **Acceso a la rama Codex:** proporcionar worktree/diff de `c10c30fc` para reconciliar el parche.
8. **Legal:** revisar Ley 1581, política de privacidad, términos, retención, transferencias y derechos de menores antes de cualquier publicación.
9. **UI:** pedir a ChatGPT aplicar las pantallas/copy y revisar accesibilidad; no se editaron sus archivos.

### 9.1 Secuencia mínima propuesta (no ejecutada)

1. Reconciliar este documento con el diff real de `c10c30fc`.
2. Aprobar el contrato `accounts/{uid}` y la decisión sobre menores.
3. Añadir `AccountAccess.kt`, `AccessPolicy.kt` y `AccountAccessRepository.kt`; pruebas JVM puras.
4. Aplicar la compuerta en `MainActivity.kt` y las pantallas de UI con ChatGPT.
5. Probar reglas en emulador Firestore; no desplegar.
6. Decidir migración de usuarios existentes y enforcement de `users` (fase 2b).
7. Solo con verificación gratuita/legal disponible, activar menores; si no, mantener bloqueo honesto.
8. No compilar APK ni publicar hasta cerrar el P0 de integridad y la revisión legal.

---

## 10. Archivos exactos y resultados

### 10.1 Creados en esta intervención

- `docs/p0-paso2-acceso-identidad-consentimiento.md` (este documento).

### 10.2 Modificados en esta intervención

- `DEVELOPMENT_LOG.md` (registro de la iteración).

### 10.3 No modificados

- `app/src/main/java/com/example/MainActivity.kt`
- `app/src/main/java/com/example/ui/viewmodel/MentiViewModel.kt`
- `app/src/main/java/com/example/ui/viewmodel/MentiUiState.kt`
- `app/src/main/java/com/example/data/repository/MentiFirestoreRepository.kt`
- `app/src/main/java/com/example/data/model/DomainModels.kt`
- `app/src/main/java/com/example/firebase/GoogleAuthHelper.kt`
- `app/src/main/java/com/example/ui/screens/AuthScreen.kt`
- `app/src/main/java/com/example/ui/screens/OnboardingScreen.kt`
- `app/src/main/java/com/example/ui/screens/ProfileScreen.kt`
- `app/src/main/res/values/strings.xml`
- `firestore.rules`
- `firebase-blueprint.json`
- `firestore.test.js`
- `.github/workflows/**`
- `opencode.json`, `AGENTS.md`, `CLAUDE.md`, `tools/agente/**`
- Cualquier keystore, `google-services.json`, `firebase_applet_config.xml`, `.env`, credencial o secreto.
- La rama `codex/kiani-interfaz-ia` (no accesible; no modificada).

### 10.4 Resultados

| Comprobación | Resultado |
|---|---|
| Revisión estática del checkout visible | **Completada** |
| Revisión del diff exacto de `c10c30fc` | **Bloqueada**; no accesible |
| Pruebas JVM/Robolectric | **No ejecutadas** |
| Pruebas Firestore/emulador | **No ejecutadas** |
| `compile_applet` / Gradle / APK | **No ejecutados**; P0 de APK sigue abierto |
| Despliegue de reglas | **No realizado** |
| Fusión / push / despliegue | **No realizado** |
| Secretos / workflows / rutas protegidas | **No tocados** |
| Gasto | **Cero**; modelo gratuito configurado |

### 10.5 Bloqueos

1. Rama/commit `c10c30fc` inaccesible: sin `.git` legible ni shell; el diff exacto no se revisó.
2. Sin mecanismo gratuito y verificable de consentimiento parental/edad: menores no pueden activarse legalmente.
3. Gemini/Firebase AI Logic no es apto para menores según los términos citados; no hay alternativa gratuita verificada.
4. Sin backend confiable para escribir `guardian_verified` ni para borrado/exportación.
5. Sin revisión jurídica de Ley 1581, privacidad, términos y retención.
6. Sin migración decidida para usuarios existentes sin `accounts`; la revocación no es autoritativa para datos históricos.
7. Sin compilación/pruebas: el parche es textual y no está verificado.
8. P0 de integridad de APK Android 15 sigue abierto; no se compila APK.

---

## 11. Anexo — lo que este documento no afirma

- No es una revisión de `codex/kiani-interfaz-ia@c10c30fc`.
- No es asesoría jurídica ni certificación de cumplimiento.
- No afirma que la autoatestación adulta sea prueba de edad.
- No afirma que un checkbox o un inicio de sesión de Google del acudiente sea consentimiento parental verificable.
- No afirma que las reglas propuestas estén completas, probadas o desplegadas.
- No afirma que la revocación borre datos automáticamente.
- No afirma que el Tutor IA esté disponible para menores.
- No afirma que Firebase sea gratuito de forma permanente.
- No declara la APK, la rama ni el producto listos para publicar.

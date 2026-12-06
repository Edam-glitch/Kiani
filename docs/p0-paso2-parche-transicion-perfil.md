# P0 · Paso 2 — Parche de transición matrícula mínima → perfil completo

**Fecha:** 2026-12-06
**Estado:** propuesta textual. **No aplicada, no compilada, no probada, no desplegada, no fusionada.**
**Base leída:** `docs/p0-contexto-codigo-actual.md` en esta rama.
**Diff completo:** `docs/p0-paso2-transicion-perfil.patch`.

---

## 0. Contexto exacto citado

| Archivo | Blob citado en el contexto | Uso en este parche |
|---|---|---|
| `firestore.rules` | `b618df5caccd1fcf029d1e0be462f98fe35c6b9c` | Transición, autorización interna, IA externa |
| `firestore.test.js` | `83c03e09a58e14c6f50ec4940b492af56a1e2933` | Fixtures del emisor y pruebas nuevas |
| `MainActivity.kt` | `8d68fb63c1998169ff218f6d294afeb0ecc45a34` | Paso de matrícula a perfil completo |
| `MentiFirestoreRepository.kt` | `719760442c37047a21b3d264bad8722ddec938a3` | Guardas de transición, diagnóstico, progreso y Mochi |

Rama/commit citados: `codex/kiani-interfaz-ia` @ `4e9250076b52e6d2a9b9950d5a64ca3ca8a4baac`.
Run citado: `47678141990` (30/32; fallaron 25 y 27 por lectura cliente de autorizaciones, revertido en `4e92500`).
Run anterior citado: `47677691022` (11 Android y 32 Firebase aprobadas).
**No se reejecutó ninguna prueba en esta sesión.** No hay shell, Gradle, emulador ni `node` disponibles. No se afirma PASS/FAIL.

---

## 1. Decisión técnica y bloqueo real

### 1.1 Lo que sí resuelve el parche

1. **Transición validada internamente por Firebase:** el perfil completo `users/{uid}` solo puede crearse si existe:
   - una matrícula mínima `basicEnrollments/{uid}` válida;
   - una autorización de registro `registrationAuthorizations/{uid}` activa, no expirada, con `issuer`, `audience`, `sequence`, `issuedAt`, `expiresAt`, `userId`, `status` y banda de edad coherente;
   - consentimiento no revocado;
   - sesión Google del mismo UID.
2. **Sin lectura cliente de `registrationAuthorizations`:** se añade un `match` explícito `allow read, write: if false`. Las reglas pueden leerlo con `get()` de forma interna; el cliente no. Esto preserva los tests 25 y 27 del run `47678141990`.
3. **Sin aprobación manual:** no hay consola de operador, ni `academicAccess`, ni escritura cliente de la autorización. La autorización solo puede provenir de un emisor confiable con Admin SDK.
4. **Sin perfil local:** `basicEnrollments` y `users` son documentos de servidor. El borrador de `MainActivity` es estado transitorio de UI, no se persiste en Room/DataStore/SharedPreferences.
5. **Diagnóstico/progreso/Mochi separados de la matrícula mínima:** las subcolecciones siguen exigiendo `canWriteStudentData` (perfil completo y consentimiento activo). La matrícula mínima sola no habilita ninguna.
6. **IA externa separada:** `tutor_messages` exige adulto, reclamo `kiani_adult_ai_qa`, autorización de registro activa y `externalAiAllowed == true`. No se activa con consentimiento educativo ni con una declaración de acudiente.
7. **Consentimiento declarado ≠ verificado:** `electronicConsents` sigue siendo declaración (`guardian_declared` / `adult_self`), no prueba de edad ni representación legal. La autorización confiable es otro documento, escrito solo por el emisor.

### 1.2 Bloqueo que no se oculta

**No existe en el repositorio un emisor confiable de `registrationAuthorizations`.** Los tests lo simulan con `withSecurityRulesDisabled`, que **no es un emisor de producción**. Por tanto:

- El parche de reglas es correcto como defensa en profundidad, pero **no desbloquea por sí solo la transición en producción**.
- No se añade escritura cliente de la autorización, ni una pantalla de aprobación manual, ni un perfil local para “simular” el permiso.
- Mientras no exista un emisor confiable, la app debe mostrar el estado honesto: matrícula mínima guardada; perfil completo pendiente de autorización; sin progreso, diagnóstico, Mochi ni IA externa.
- La ruta segura propuesta está en la sección 8. No se inventan permisos ni se declara cumplimiento legal.

---

## 2. Contrato de transición

```
Google Sign-In verificado
  → electronicConsents/{uid}                 (declaración, revocable)
  → basicEnrollments/{uid}                   (grade + createdAt; sin edad, nombre ni progreso)
  → registrationAuthorizations/{uid}         (SOLO emisor confiable; cliente jamás lee/escribe)
  → users/{uid}                              (perfil completo; reglas validan matrícula + autorización)
  → diagnóstico (testCompleted)
  → huevo Mochi + progreso (pets/topics/evaluations)
```

### 2.1 Regla de transición

`hasRegistrationAuthorization(data)` pasa a ser:

```rules
return hasBasicEnrollment(request.auth.uid) &&
       activeRegistrationAuthorization(request.auth.uid, data.age, false);
```

`hasRegistrationAuthorization` ya se invoca en:

- `users/{userId}` `allow create` (contexto, líneas 415–431);
- `isAllowedRegistrationUpdate` (contexto, líneas 135–140), que se usa en `allow update`.

No se duplica la comprobación en `allow create` para no gastar dos `get()` ni acercarse al límite de expresiones.

### 2.2 Por qué no se lee la autorización desde el cliente

- `registrationAuthorizations/{uid}` no tiene `allow get` ni `allow list`; el parche añade una denegación explícita.
- Las funciones `exists()` / `get()` de las reglas se evalúan en el servidor y **no están sujetas a las reglas de lectura del cliente**. Por eso el cliente no necesita leerla y las reglas sí pueden validarla.
- El cliente solo lee `basicEnrollments/{uid}` (permitido por ser propietario) para la UX y para la guarda previa del repositorio. Nunca lee la autorización.

---

## 3. Parche de `firestore.rules`

> Anclas exactas sobre el blob `b618df5caccd1fcf029d1e0be462f98fe35c6b9c`. El diff completo está en `docs/p0-paso2-transicion-perfil.patch`.

### 3.1 Denegación explícita de la autorización

**Ancla:** después del bloque `match /basicEnrollments/{userId}` (contexto, líneas 33–45), antes de `// --- GLOBAL PRIMITIVE HELPERS ---`.

```diff
+    // Trusted issuer artifact: rules may read it internally; clients never can.
+    // This explicit deny also protects the regression fixed in 4e92500
+    // (tests 25 and 27 of run 47678141990).
+    match /registrationAuthorizations/{userId} {
+      allow read, write: if false;
+    }
```

Esto conserva:

- test 25: `authorization.set`, `authorization.get`, `authorization.delete` fallan;
- test 27: `approval.get` y `approval.set` fallan, y la expiración/revocación siguen mandando.

### 3.2 Helpers de transición

**Ancla:** después de `isBoundedIntList` (contexto, líneas 101–103), antes de `// --- ENTITY VALIDATION HELPERS ---`.

```rules
    // --- REGISTRATION TRANSITION HELPERS ---
    // One get() per document, cached by the rules engine, to stay well below
    // the per-request document access limit and to avoid null .data errors.
    // The client never reads registrationAuthorizations. Firestore evaluates these
    // get() calls server-side; the explicit deny above does not block internal reads.
    function hasBasicEnrollment(userId) {
      let enrollment = get(/databases/$(database)/documents/basicEnrollments/$(userId));
      return enrollment != null &&
             enrollment.data.grade in ['primaria', 'secundaria', 'decimo', 'undecimo', 'tecnico', 'universitario', 'posgrado', 'autodidacta', 'otro'] &&
             isValidTimestamp(enrollment.data.createdAt);
    }

    function activeRegistrationAuthorization(userId, age, requireExternalAi) {
      let auth = get(/databases/$(database)/documents/registrationAuthorizations/$(userId));
      return auth != null &&
             auth.data.userId == userId &&
             auth.data.status == 'active' &&
             auth.data.issuer == 'kiani-trusted-issuer-v1' &&
             auth.data.audience == 'kiani-profile-v1' &&
             auth.data.sequence is int && auth.data.sequence >= 1 &&
             isValidTimestamp(auth.data.issuedAt) &&
             auth.data.expiresAt is timestamp && auth.data.expiresAt > request.time &&
             (!requireExternalAi || auth.data.externalAiAllowed == true) &&
             (age >= 18
               ? auth.data.ageBand == 'adult'
               : auth.data.ageBand == 'minor' &&
                 request.auth.token.get('kiani_minor_registration_authorized', false) == true);
    }

    // External AI is a separate adult-only capability, never granted by educational consent.
    function hasExternalAiAuthorization(userId) {
      let userDoc = get(/databases/$(database)/documents/users/$(userId));
      return canWriteStudentData(userId) &&
             userDoc != null &&
             userDoc.data.age >= 18 &&
             request.auth.token.get('kiani_adult_ai_qa', false) == true &&
             hasBasicEnrollment(userId) &&
             activeRegistrationAuthorization(userId, userDoc.data.age, true);
    }
```

### 3.3 Reemplazo de `hasRegistrationAuthorization`

**Ancla:** contexto, líneas 125–133.

```diff
     function hasRegistrationAuthorization(data) {
-      // Only the trusted issuer integration can write this document. Default-deny also prevents client reads.
-      let approval = get(/databases/$(database)/documents/registrationAuthorizations/$(request.auth.uid)).data;
-      return approval != null && approval.expiresAt is timestamp && approval.expiresAt > request.time &&
-             (data.age >= 18
-               ? approval.ageBand == 'adult'
-               : approval.ageBand == 'minor' &&
-                 request.auth.token.get('kiani_minor_registration_authorized', false) == true);
+      // Full profile = minimal enrollment + active trusted authorization.
+      // No client read, no manual approval, no local profile.
+      return hasBasicEnrollment(request.auth.uid) &&
+             activeRegistrationAuthorization(request.auth.uid, data.age, false);
     }
```

### 3.4 Separación de IA externa

**Ancla:** `canWriteTutorHistory` (contexto, líneas 74–79).

```diff
     function canWriteTutorHistory(userId) {
-      return canWriteStudentData(userId) &&
-             get(/databases/$(database)/documents/users/$(userId)).data.age >= 18 &&
-             request.auth.token.get('kiani_adult_ai_qa', false) == true &&
-             hasRegistrationAuthorization(get(/databases/$(database)/documents/users/$(userId)).data);
+      // Tutor history is external AI history: adult QA claim + separate trusted grant.
+      return hasExternalAiAuthorization(userId);
     }
```

### 3.5 Qué no cambia en `users/{userId}`

No se toca el bloque `allow create` ni el `allow update` principal. La transición queda exigida dentro de `hasRegistrationAuthorization`, que ya está en ambos caminos. Esto reduce el riesgo de superar el presupuesto de expresiones y evita duplicar listas de campos.

---

## 4. Parche de `firestore.test.js`

> Anclas sobre el blob `83c03e09a58e14c6f50ec4940b492af56a1e2933`. Las 32 pruebas existentes se conservan; se añaden 6 pruebas específicas.

### 4.1 Fixture del emisor confiable

**Ancla:** `authorizeRegistration` (contexto, líneas 637–640).

```js
// Simulates the trusted issuer. withSecurityRulesDisabled is NOT a production issuer:
// it only lets the tests exercise the rules that validate the issuer artifact.
async function authorizeRegistration(
  uid,
  ageBand,
  expiresAt = new Date(Date.now() + 600_000),
  externalAiAllowed = false
) {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.doc(`registrationAuthorizations/${uid}`).set({
      userId: uid,
      ageBand,
      status: "active",
      issuer: "kiani-trusted-issuer-v1",
      audience: "kiani-profile-v1",
      sequence: 1,
      issuedAt: pastDate(),
      expiresAt,
      externalAiAllowed,
    });
    await db.doc(`basicEnrollments/${uid}`).set({
      grade: "decimo",
      createdAt: pastDate(),
    });
  });
}
```

Esto mantiene las pruebas existentes: cada `authorizeRegistration(uid, ...)` sigue autorizando el alta, pero ahora también siembra la matrícula mínima que la transición exige.

### 4.2 Ajuste mínimo de la prueba de tutor

**Ancla:** test de ciclo de vida, `authorizeRegistration(BOB_UID, "adult")` (contexto, línea 960).

```diff
-  await authorizeRegistration(BOB_UID, "adult");
+  // Tutor history is external AI: the trusted issuer must grant it separately.
+  await authorizeRegistration(BOB_UID, "adult", new Date(Date.now() + 600_000), true);
```

### 4.3 Pruebas nuevas (6)

1. **Minimal enrollment cannot become a full profile without a trusted authorization**
   - Siembra solo `basicEnrollments`; el alta falla.
   - El cliente no puede leer `registrationAuthorizations`.
   - Tras `authorizeRegistration`, el alta pasa.

2. **Trusted authorization must match the declared age band and remain unexpired**
   - Autorización `minor` + edad 22 falla; edad 16 pasa.
   - Autorización expirada falla; lectura cliente falla.

3. **No client path can approve a minimal enrollment as a full profile**
   - Consentimiento declarado + matrícula mínima no bastan.
   - El cliente no puede escribir `registrationAuthorizations` ni actualizar `basicEnrollments`.
   - Solo el emisor confiable habilita el alta.

4. **Diagnostic, progress and Mochi stay closed until the full profile exists**
   - Con solo matrícula mínima, `pets`, `topics` y `evaluations` fallan.
   - Tras perfil completo, las tres escrituras pasan.

5. **External AI is a separate adult-only authorization, not educational consent**
   - Adulto con autorización educativa pero sin `externalAiAllowed` falla.
   - Con `externalAiAllowed` y reclamo `kiani_adult_ai_qa` pasa.
   - Sin reclamo adulto falla; menor falla aunque tenga `externalAiAllowed`.

6. **Declared consent alone neither authorizes a profile nor becomes verified evidence**
   - `electronicConsents` declarado no crea autorización.
   - El cliente no puede añadir `verified: true` ni escribir la autorización.

**No ejecutadas.** Requieren emulador Firestore y `node`; no disponibles en esta sesión. No se declara PASS.

---

## 5. Parche de `MainActivity.kt`

> Anclas sobre el blob `8d68fb63c1998169ff218f6d294afeb0ecc45a34`.

### 5.1 Estado transitorio

**Ancla:** junto a `editingRegistration` (contexto, línea 2006).

```diff
     var retakingTest by rememberSaveable { mutableStateOf(false) }
     var editingRegistration by rememberSaveable { mutableStateOf(false) }
+    var basicMode by rememberSaveable(currentUserId) { mutableStateOf(false) }
```

`basicMode` es solo estado de UI. No se guarda en disco ni crea un perfil local.

### 5.2 La compuerta de matrícula ya no es un callejón sin salida

**Ancla:** condición de selección de grado (contexto, línea 2058) y éxito de guardado (línea 2071).

```diff
-            if (profile == null && enrollmentChecked && (enrollmentGrade == null || editingRegistration)) {
+            if (profile == null && sync is SyncState.Ready && enrollmentChecked &&
+                (enrollmentGrade == null || editingRegistration)) {
...
-                                    else { enrollmentGrade = saved; editingRegistration = false }
+                                    else { enrollmentGrade = saved; editingRegistration = false; basicMode = false }
```

### 5.3 Nuevo paso “matrícula mínima → perfil completo”

**Ancla:** después del bloque de selección de grado (contexto, líneas 2058–2083), antes de `// 1. Onboarding Gate` (línea 2085).

```kotlin
            // Transition: minimal enrollment -> full profile. The draft is transient UI state;
            // nothing is persisted locally. Firestore rules validate the enrollment and the
            // trusted registration authorization internally, without a client read of it.
            if (profile == null && sync is SyncState.Ready && enrollmentChecked &&
                enrollmentGrade != null && !basicMode) {
                val enrollmentDraft = StudentProfile(
                    userId = currentUserId,
                    nickname = "",
                    age = 0L,
                    gender = "prefiero_no_responder",
                    grade = enrollmentGrade!!,
                    onboardingCompleted = false,
                    testCompleted = false
                )
                Column(Modifier.fillMaxSize()) {
                    TextButton(onClick = { basicMode = true }) {
                        Text("Continuar solo con matrícula mínima")
                    }
                    Box(Modifier.weight(1f)) {
                        OnboardingScreen(
                            hapticsEnabled = accessibility.hapticsEnabled,
                            submitting = onboardingSaving,
                            saveError = enrollmentNotice ?: registrationNotice,
                            onChangeAccount = changeAccount,
                            draft = enrollmentDraft,
                            onComplete = { nick, age, gender, grade ->
                                viewModel.completeOnboarding(nick, age, gender, grade) { saved ->
                                    if (!saved) {
                                        enrollmentNotice = "Tu matrícula está guardada, pero el perfil completo requiere una autorización de registro vigente emitida por el servicio de confianza. No hay aprobación manual ni permisos concedidos."
                                    }
                                }
                            }
                        )
                    }
                }
                return
            }
```

**Contrato de UI (propiedad de ChatGPT):** `OnboardingScreen` debe tratar `draft.age <= 0` como campo vacío. Si la versión visual no lo hace, ChatGPT debe añadir `initialGrade: String?` o equivalente; este parche no edita `ui/screens/**`.

### 5.4 “Configurar perfil” desde el modo básico

**Ancla:** `onConfigureRegistration` (contexto, línea 2182).

```diff
-                onConfigureRegistration = { editingRegistration = true },
+                onConfigureRegistration = { basicMode = false; editingRegistration = true },
```

Flujo resultante:

1. Sin matrícula → selector de grado.
2. Matrícula guardada → formulario de perfil completo (borrador transitorio).
3. Si el usuario elige “Continuar solo con matrícula mínima” → `basicMode = true`; shell clásico sin perfil, sin progreso/Mochi/IA.
4. “Configurar perfil” → vuelve a matrícula y luego al formulario completo.
5. Si el alta completa falla por autorización → mensaje honesto, sin reintento con payload reducido ni perfil local.

### 5.5 Mensaje de sincronización

**Ancla:** `basicSyncMessage` (contexto, líneas 2184–2188).

```diff
-                    is SyncState.Ready -> if (profile != null) null else enrollmentGrade?.let { "Matrícula sincronizada · ${EducationLevels.label(it)}" } ?: if (enrollmentChecked) null else "No se ha confirmado la matrícula. Reintenta la sincronización."
+                    is SyncState.Ready -> if (profile != null) null else enrollmentGrade?.let {
+                        "Matrícula mínima sincronizada · ${EducationLevels.label(it)}. El perfil completo requiere autorización del servicio de registro."
+                    } ?: if (enrollmentChecked) null else "No se ha confirmado la matrícula. Reintenta la sincronización."
```

---

## 6. Parche de `MentiFirestoreRepository.kt`

> Anclas sobre el blob `719760442c37047a21b3d264bad8722ddec938a3`.

### 6.1 Guarda de transición en `saveOnboardingProfile`

**Ancla:** inicio de `saveOnboardingProfile` (contexto, líneas 2791–2799).

```kotlin
            // Transition guard: a full profile only grows from a persisted minimal enrollment.
            // This reads the user's own basicEnrollments document; it never reads
            // registrationAuthorizations. Firestore rules remain the authority.
            val enrollment = db.collection("basicEnrollments").document(uid).get().await()
            val enrolledGrade = enrollment.getString("grade")
            if (!enrollment.exists() || enrolledGrade == null ||
                runCatching { EducationLevels.requireValid(enrolledGrade) }.isFailure) {
                return Result.failure(BasicEnrollmentRequired())
            }
```

### 6.2 Error honesto cuando las reglas deniegan la transición

**Ancla:** `catch` de `saveOnboardingProfile` (contexto, líneas 2882–2887).

```kotlin
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            if (e is FirebaseFirestoreException &&
                e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                // No active trusted authorization, expired, wrong age band, or revoked consent.
                // Never retry with a reduced payload or a client-side approval.
                Result.failure(TrustedRegistrationAuthorizationRequired())
            } else {
                Result.failure(e)
            }
        }
```

### 6.3 Diagnóstico y Mochi solo con perfil completo

**Ancla:** inicio de `saveLearningTestResultsAndCreateEgg` (contexto, líneas 2890–2896).

```kotlin
            val liveProfile = db.collection("users").document(uid).get().await()
            if (liveProfile.getBoolean("onboardingCompleted") != true) {
                return Result.failure(FullProfileRequired())
            }
```

**Ancla:** inicio de `recordAssessmentOutcome` (contexto, línea 3207).

```kotlin
        if (!profile.onboardingCompleted) return Result.failure(FullProfileRequired())
```

**Ancla:** inicio de `performPetCareAction` (contexto, línea 3541).

```kotlin
        if (!profile.onboardingCompleted) return Result.failure(FullProfileRequired())
```

**Ancla:** inicio de `purchaseShopItem` (contexto, línea 3636).

```kotlin
        if (!profile.onboardingCompleted) return Result.failure(FullProfileRequired())
```

Estas guardas son de UX; la autoridad sigue en `canWriteStudentData` de las reglas.

### 6.4 Nuevos errores

Nuevo archivo `app/src/main/java/com/example/data/security/RegistrationTransitionErrors.kt`:

```kotlin
package com.example.data.security

class BasicEnrollmentRequired : IllegalStateException(
    "Primero guarda tu matrícula mínima antes de crear el perfil completo."
)

class TrustedRegistrationAuthorizationRequired : IllegalStateException(
    "El perfil completo requiere una autorización de registro vigente emitida por el servicio de confianza. No hay aprobación manual."
)

class FullProfileRequired : IllegalStateException(
    "Esta función requiere un perfil completo y consentimiento activo."
)
```

---

## 7. Integración diagnóstico / progreso / Mochi e IA externa

### 7.1 Secuencia funcional

| Etapa | Documento/regla | Qué habilita | Qué no habilita |
|---|---|---|---|
| Consentimiento declarado | `electronicConsents/{uid}` | Registrar la aceptación y permitir la matrícula mínima | No verifica edad ni representación legal |
| Matrícula mínima | `basicEnrollments/{uid}` | Guardar `grade` y mostrar el nivel | No crea perfil, ni progreso, ni Mochi, ni IA |
| Autorización confiable | `registrationAuthorizations/{uid}` | Permite la transición a perfil completo | No la escribe el cliente; no es aprobación manual |
| Perfil completo | `users/{uid}` | Diagnóstico, progreso, Mochi, Koins | No habilita IA externa por sí solo |
| Diagnóstico | `users/{uid}` + `testCompleted` | Análisis pedagógico y huevo Mochi | No envía texto libre a IA externa |
| Progreso | `topics`, `evaluations` | Lecciones, repaso espaciado, dominio | Evaluaciones inmutables; no venden notas |
| Mochi | `pets/companion` | Cuidado, evolución, bienestar positivo | Nunca muere, nunca retrocede, nunca culpa |
| IA externa | `tutor_messages` + gateway | Tutor adulto con opt-in separado | Menores y cuentas sin `externalAiAllowed` quedan fuera |

### 7.2 Diagnóstico

- `saveLearningTestResultsAndCreateEgg` exige perfil completo (`onboardingCompleted == true`).
- Guarda `testCompleted`, enfoques, fortalezas, estrategias, explicación y confianza.
- Solo entonces crea el huevo Mochi (`hatched=false`) con nombre inicial aleatorio `Yuls`/`Kiani`.
- Las guardas anti-duplicado de `MentiViewModel.submitDiagnosticAnswer` no se tocan.
- La lentitud no penaliza: no hay ningún campo de tiempo en la decisión.

### 7.3 Progreso

- `recordAssessmentOutcome` exige perfil completo.
- La evaluación se escribe inmutable en `evaluations`; las EduCoins siguen desacopladas en `transactions`.
- El dominio y la repetición espaciada se actualizan en `topics`.
- Un fallo de Mochi o de una subcolección secundaria no bloquea la evaluación ni la pantalla completa.

### 7.4 Mochi

- `performPetCareAction` y `purchaseShopItem` exigen perfil completo.
- `pets/companion` sigue bajo `canWriteStudentData`; la matrícula mínima no puede crear ni cuidar Mochi.
- La evolución es permanente; no hay muerte ni retroceso; la ausencia se recupera sin culpa.

### 7.5 IA externa separada

- `tutor_messages` exige `hasExternalAiAuthorization(userId)`.
- Requisitos: sesión Google, perfil completo, edad ≥ 18, reclamo `kiani_adult_ai_qa == true`, autorización de registro activa y `externalAiAllowed == true`.
- Un menor no puede activarla ni con `externalAiAllowed` ni con declaración de acudiente.
- El cliente no debe llamar a `GeminiAiRepository` / `KianiHttpsLearningGateway` sin `ExternalAiPolicy.canUseExternalAi(...)`. Esa política es solo UX; la regla de Firestore y el gateway con Admin SDK son la autoridad.
- Sin `GEMINI_API_KEY` en cliente. Sin nuevo chatbot.

### 7.6 Consentimiento declarado vs verificado

- `electronicConsents` es **declaración**: no prueba edad, identidad ni representación legal.
- `registrationAuthorizations` es **artefacto del emisor confiable**: el cliente no lo lee ni lo escribe.
- `kiani_minor_registration_authorized` y `kiani_adult_ai_qa` son reclamos que solo puede fijar un backend confiable.
- `guardian_declared` no se presenta como “verificado”. `guardian_verified` no se implementa aquí.

---

## 8. Ruta segura ante la falta de emisor confiable

### 8.1 Estado honesto mientras no exista emisor

1. La matrícula mínima se guarda y se muestra.
2. El perfil completo, el diagnóstico, el progreso, Mochi y la IA externa quedan cerrados.
3. La UI muestra: “Tu matrícula está guardada. El perfil completo requiere autorización del servicio de registro.”
4. No se reintenta con un payload reducido, ni se escribe la autorización desde el cliente, ni se crea un perfil local.

### 8.2 Opciones de emisor, sin inventar permisos

| Opción | Coste | Estado |
|---|---|---|
| Backend existente del propietario con Admin SDK | Según infraestructura existente | **Preferida si ya existe**; debe verificar edad/representación y escribir la autorización de forma automatizada |
| Cloud Function con Admin SDK | Requiere plan Blaze/facturación | **Bloqueada por la restricción de cero gastos**; no se propone como ejecutada |
| Consola manual de operador | Cero técnico, pero aprobación manual | **Prohibida** por la instrucción y por el diseño |
| Escritura cliente de la autorización | Cero | **Prohibida**; rompería tests 25/27 y la separación de confianza |
| Perfil local para “simular” permiso | Cero | **Prohibido**; no es fuente de verdad ni permiso |

### 8.3 Proyección opcional para UX (no autoridad)

Si en el futuro existe emisor, se puede añadir `registrationStatus/{uid}` como documento **legible por el propietario**, sin PII y escrito solo por el emisor:

```text
state: none | pending | authorized | expired | revoked
ageBand: adult | minor
profileAllowed: bool
externalAiAllowed: bool
expiresAt: timestamp
updatedAt: timestamp
```

La UI podría leerlo para mostrar el botón correcto. **No sustituye** a `registrationAuthorizations`; las reglas siguen leyendo la autorización real internamente. Mientras no haya emisor, el documento no existe y la UI muestra el estado bloqueado. Este parche no lo implementa para no añadir otra colección sin emisor.

### 8.4 Decisión de producto que no se toma aquí

No se decide que una autoatestación adulta sea “verificación”. Si el propietario quisiera un piloto adulto con autoatestación, seguiría siendo **no verificado**, requeriría revisión jurídica y no resolvería el caso de menores. Este documento no lo implementa ni lo presenta como cumplimiento.

---

## 9. Preservación de pruebas y pruebas añadidas

### 9.1 Firebase

- **32 pruebas existentes preservadas** en el diff: no se elimina ninguna.
- El único cambio en pruebas existentes es el fixture `authorizeRegistration` (siembra matrícula + autorización completa) y el `externalAiAllowed` del test de tutor.
- **6 pruebas nuevas** (sección 4.3).
- Resultado esperado: 38 pruebas. **No ejecutadas; no se declara PASS.**

### 9.2 Android

- **11 pruebas existentes preservadas**; no se toca ninguna.
- **2 pruebas nuevas** JVM:
  - `RegistrationTransitionPolicyTest` (4 casos de transición y banda de edad).
  - `ExternalAiPolicyTest` (5 casos de IA externa).
- Resultado esperado: 13 pruebas Android. **No ejecutadas; no se declara PASS.**

### 9.3 Lo que no se puede afirmar

- No se ejecutó `gradle :app:testDebugUnitTest`.
- No se ejecutó `FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js`.
- No se ejecutó `compile_applet`.
- No se generó APK, no se desplegaron reglas, no se publicó nada, no se hizo merge, no se usaron secretos.

---

## 10. Orden de aplicación y rollback

1. Reconciliar el diff con los blobs citados; si la rama ya cambió, adaptar anclas por contenido.
2. Aplicar `firestore.rules` (denegación explícita + helpers + reemplazos).
3. Aplicar `firestore.test.js` (fixture + ajuste de tutor + 6 pruebas).
4. Aplicar `MainActivity.kt` (estado `basicMode`, compuerta de perfil completo, mensajes).
5. Aplicar `MentiFirestoreRepository.kt` (guardas y errores).
6. Añadir archivos nuevos de seguridad y pruebas Android.
7. Ejecutar emulador y Gradle **solo cuando haya entorno**; si falla, revisar primero fixtures y anclas antes de relajar reglas.
8. Rollback: revertir los archivos del diff; no hay migración de producción en este documento. Los documentos creados en emulador son efímeros.

**Criterios de aceptación (no verificados):**

- Alta de perfil denegada sin matrícula mínima.
- Alta denegada sin autorización confiable, expirada o con banda de edad incorrecta.
- Alta permitida solo con matrícula + autorización activa + consentimiento no revocado.
- Cliente no puede leer ni escribir `registrationAuthorizations`.
- Diagnóstico/progreso/Mochi cerrados con matrícula mínima sola; abiertos con perfil completo.
- IA externa cerrada sin `externalAiAllowed` o sin reclamo adulto; abierta solo para adulto con ambos.
- Las 32 pruebas Firebase y 11 Android existentes siguen pasando; las nuevas también.

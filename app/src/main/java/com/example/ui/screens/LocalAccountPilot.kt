package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.preferences.*
import com.example.data.repository.AccountLocalMigrationGate
import com.example.data.repository.LocalAccountBackupRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Private opt-in integration. Existing Firestore accounts retain their original data path. */
@Composable
internal fun LocalAccountPilot(
    uid: String,
    auth: FirebaseAuth,
    db: FirebaseFirestore,
    accessibility: AccessibilitySettings,
    prefs: AccessibilityPreferences,
    onExit: () -> Unit,
    legacy: @Composable () -> Unit
) {
    val context = LocalContext.current.applicationContext
    val identity = remember(uid) { LocalProfileScope.Google(uid) }
    val store = remember(identity,context) { LocalProgressStore(context,identity) }
    val backup = remember(identity,db,auth) { LocalAccountBackupRepository(db,auth,identity) }
    val gate = remember(identity,db,auth,store,backup) { AccountLocalMigrationGate(db,auth,identity,store,backup) }
    val jobs = rememberCoroutineScope()
    var destination by remember(identity) { mutableStateOf<AccountLocalMigrationGate.Destination?>(null) }
    var progress by remember(identity) { mutableStateOf<GuestProgress?>(null) }
    var busy by remember(identity) { mutableStateOf(true) }
    var error by remember(identity) { mutableStateOf<String?>(null) }
    fun loadLocal() {
        check(auth.currentUser?.uid == uid)
        progress = store.load().getOrThrow()
        destination = AccountLocalMigrationGate.Destination.Local
    }
    fun inspect() {
        busy = true
        error = null
        jobs.launch {
            try {
                destination = gate.inspect()
                if (destination == AccountLocalMigrationGate.Destination.Local) loadLocal()
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { error = "No pudimos comprobar tus datos. No se creó ni reemplazó ningún perfil." }
            finally { busy = false }
        }
    }
    LaunchedEffect(identity) { inspect() }
    if (destination == AccountLocalMigrationGate.Destination.Legacy) {
        legacy()
        return
    }
    val current = progress
    if (current == null) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp,Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Tu espacio Kiani",style = MaterialTheme.typography.headlineSmall)
            if (busy) CircularProgressIndicator()
            error?.let { Text(it,color = MaterialTheme.colorScheme.error) }
            if (!busy) {
                val target = destination
                when (target) {
                    AccountLocalMigrationGate.Destination.New -> {
                        Text("No encontramos un perfil anterior ni una copia de esta cuenta. Puedes crear tu espacio local.")
                        Button(onClick = {
                            busy = true; error = null
                            jobs.launch {
                                try { gate.createNew(); loadLocal() }
                                catch (e: CancellationException) { throw e }
                                catch (_: Exception) { error = "No pudimos crear el perfil de forma segura." }
                                finally { busy = false }
                            }
                        },modifier = Modifier.testTag("account_create_local")) { Text("Crear espacio local") }
                    }
                    is AccountLocalMigrationGate.Destination.Recover -> {
                        Text("Encontramos una copia de esta cuenta. Puedes recuperar el progreso principal guardado.")
                        Button(onClick = {
                            busy = true; error = null
                            jobs.launch {
                                try { gate.recover(target.revision); loadLocal() }
                                catch (e: CancellationException) { throw e }
                                catch (_: Exception) { error = "No pudimos recuperar la copia. Conservamos los datos." }
                                finally { busy = false }
                            }
                        },modifier = Modifier.testTag("account_recover_local")) { Text("Restaurar copia") }
                    }
                    else -> Unit
                }
                OutlinedButton(onClick = ::inspect) { Text("Reintentar comprobación") }
            }
            TextButton(onClick = onExit,enabled = !busy) { Text("Cerrar sesión") }
        }
        return
    }

    fun update(change: (GuestProgress) -> GuestProgress): Boolean {
        if (auth.currentUser?.uid != uid) return false
        val next = store.update(change).getOrNull()
        if (next == null) { error = "No pudimos guardar el progreso. Intenta nuevamente."; return false }
        progress = next; error = null
        return true
    }
    if (localEntryPhase(current) in setOf(LocalEntryPhase.PROFILE, LocalEntryPhase.DIAGNOSTIC)) {
        LocalEntrySetupScreen(current, accessibility.hapticsEnabled, error,
            onChange = { change -> update(change) }, onExit = onExit)
        return
    }
    if (!current.mochi.hatched) {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            error?.let { Text(it,color = MaterialTheme.colorScheme.error) }
            TextButton(onClick = onExit) { Text("Cerrar sesión") }
            EggHatchingContent(studentNickname = current.student.nickname.ifBlank { "estudiante" },
                hapticsEnabled = accessibility.hapticsEnabled,
                onFinishHatch = { name -> update { LocalMochiActions.hatch(it,name,System.currentTimeMillis()) } })
        }
        return
    }
    LaunchedEffect(identity) { update { LocalMochiActions.welcome(it,System.currentTimeMillis()) } }
    GuestHomeScreen(progress = current, onChange = { change -> update(change) }, onExit = onExit,
        onReset = {}, allowReset = false, error = error, profileScope = identity,
        onGuestEvidence = { evidence -> update { it.reconcileAcademicRewards(evidence) } },
        onTutorResult = { question,answer -> update { it.recordTutor(question,answer) } },
        onPracticeResult = { id,correct,total,assisted,reviewing -> update { it.finishPractice(id,correct,total,assisted,reviewing) } },
        onUseHint = {
            var consumed = false
            val saved = update { state -> state.useHint().also { consumed = it != state } }
            saved && consumed
        },
        onPurchase = { item ->
            var rejection: String? = null
            val saved = update { state ->
                rejection = LocalMochiActions.purchaseFailure(state,item.catalogId)
                if (rejection == null) LocalMochiActions.buy(state,item.catalogId) else state
            }
            if (!saved) "No se pudo guardar la compra." else rejection ?: "Compraste ${item.name} por ${item.price} Koins."
        },
        profileSettings = {
            ProfileAccessibilityCard(accessibility,unlockedCustomThemes = GuestCosmetics.owns(current,GuestCosmetics.PALETTE_ID),
                onSetThemeMode = { jobs.launch { prefs.setThemeMode(it) } },
                onSetHighContrast = { jobs.launch { prefs.setHighContrast(it) } },
                onSetFontStyle = { jobs.launch { prefs.setFontStyle(it) } },
                onSetFontScale = { jobs.launch { prefs.setFontScale(it) } },
                onSetHaptics = { jobs.launch { prefs.setHapticsEnabled(it) } },
                onSetAccentTheme = { jobs.launch { prefs.setAccentTheme(it) } },
                onReset = { jobs.launch { prefs.reset() } })
            LocalAccountBackupPanel(store,backup,auth,uid) { restored -> progress = restored }
            LocalSupplementalBackupPanel(uid,auth,db)
        })
}

@Composable
private fun LocalAccountBackupPanel(
    store: LocalProgressStore,
    backup: LocalAccountBackupRepository,
    auth: FirebaseAuth,
    uid: String,
    onRestored: (GuestProgress) -> Unit
) {
    val jobs = rememberCoroutineScope()
    val currentRestored by rememberUpdatedState(onRestored)
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var reviewed by remember { mutableStateOf(false) }
    var revision by remember { mutableStateOf<Long?>(null) }
    var token by remember { mutableStateOf<String?>(null) }
    var action by remember { mutableStateOf<String?>(null) }
    fun launchOperation(block: suspend () -> Unit) {
        busy = true; message = null
        jobs.launch {
            try { block() }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { reviewed = false; message = "No se pudo confirmar la operación. Revisa la copia antes de intentarlo de nuevo." }
            finally { busy = false }
        }
    }
    ElevatedCard(Modifier.fillMaxWidth().testTag("account_backup_panel")) {
        Column(Modifier.padding(16.dp),verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Copia de seguridad de Google",style = MaterialTheme.typography.headlineSmall)
            Text("Solo al confirmar. Incluye perfil, clases, Koins, Mochi e historial del tutor redactado. Las copias adicionales de dibujos, partidas 2D y prácticas se gestionan por separado.")
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            message?.let { Text(it) }
            OutlinedButton(enabled = !busy,onClick = {
                launchOperation {
                    val before = withContext(Dispatchers.IO) { store.accountRestoreToken().getOrThrow() }
                    val remote = backup.read()
                    token = before; revision = remote?.revision; reviewed = true
                    message = if (remote == null) "No hay una copia previa." else "Copia disponible: revisión ${remote.revision}."
                }
            }) { Text("Consultar copia") }
            if (reviewed) {
                com.example.ui.components.KianiActionButton(enabled = !busy,onClick = { action = "upload" }) { Text("Guardar copia") }
                OutlinedButton(enabled = !busy && revision != null,onClick = { action = "restore" }) { Text("Restaurar copia") }
            }
        }
    }
    action?.let { selected ->
        AlertDialog(onDismissRequest = { action = null },
            title = { Text(if (selected == "upload") "¿Guardar copia en Google?" else "¿Restaurar progreso principal?") },
            text = { Text(if (selected == "upload")
                "Se enviará el progreso principal de esta cuenta, incluido el historial del tutor redactado. Reemplazará la copia que revisaste, si existe."
                else "El progreso principal de este dispositivo se reemplazará por la copia revisada. Los archivos de dibujo y juegos no se reemplazan.") },
            confirmButton = { TextButton(onClick = {
                action = null
                val expected = revision
                val expectedToken = token
                launchOperation {
                    check(auth.currentUser?.uid == uid)
                    if (selected == "upload") {
                        val snapshot = withContext(Dispatchers.IO) {
                            store.accountSnapshotForToken(expectedToken).getOrThrow()
                        }
                        val next = backup.upload(snapshot,expected)
                        message = "Copia guardada. Revisión $next."
                    } else {
                        val saved = requireNotNull(backup.read())
                        check(saved.revision == expected)
                        val restored = withContext(Dispatchers.IO) {
                            check(auth.currentUser?.uid == uid)
                            store.restoreAccountSnapshot(saved.snapshot,expectedToken).getOrThrow()
                        }
                        currentRestored(restored)
                        message = "Progreso principal restaurado."
                    }
                    reviewed = false
                }
            }) { Text("Confirmar") } },
            dismissButton = { TextButton(onClick = { action = null }) { Text("Cancelar") } })
    }
}

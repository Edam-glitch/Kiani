package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.preferences.*
import com.example.data.repository.LocalAccountBackupRepository
import com.example.data.repository.LocalAccountBackupRepository.Section
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Each independent file is reviewed and restored atomically; never claim an all-files transaction. */
@Composable
internal fun LocalSupplementalBackupPanel(uid: String, auth: FirebaseAuth, db: FirebaseFirestore) {
    val context = LocalContext.current.applicationContext
    val scope = remember(uid) { LocalProfileScope.Google(uid) }
    val knowledge = remember(scope,context) { KnowledgeProgressStore(context,uid) }
    val gallery = remember(scope,context) { LocalArtGallery(context,scope) }
    val records = remember(scope,context) { LocalArtRecords(context,scope) }
    val goals = remember(scope,context) { LocalArcadeAchievements(context,scope) }
    val arcade = remember(scope,context) { LocalArcadeCheckpoints(context,scope) }
    val labels = remember {
        mapOf(Section.KNOWLEDGE to "Prácticas de la biblioteca", Section.ART to "Dibujo guardado",
            Section.ART_RECORDS to "Récords artísticos", Section.GOALS to "Metas del arcade", Section.MEMORY to "Parejas de Mochi",
            Section.PATTERN to "Patrones", Section.LOGIC to "Misión ingenio",
            Section.COLOR_SORT to "Taller cromático", Section.EXPEDITION to "Expedición")
    }
    fun token(section: Section): String? = when(section) {
        Section.KNOWLEDGE -> knowledge.accountRestoreToken().getOrThrow()
        Section.ART -> gallery.accountRestoreToken().getOrThrow()
        Section.ART_RECORDS -> records.accountRestoreToken().getOrThrow()
        Section.GOALS -> goals.accountRestoreToken().getOrThrow()
        else -> arcade.accountRestoreToken(section.documentId).getOrThrow()
    }
    fun capture(section: Section, expected: String?): LocalAccountSnapshot = when(section) {
        Section.KNOWLEDGE -> knowledge.accountSnapshotForToken(requireNotNull(expected)).getOrThrow()
        Section.ART -> gallery.accountSnapshotForToken(expected).getOrThrow()
        Section.ART_RECORDS -> records.accountSnapshotForToken(requireNotNull(expected)).getOrThrow()
        Section.GOALS -> goals.accountSnapshotForToken(requireNotNull(expected)).getOrThrow()
        else -> arcade.accountSnapshotForToken(section.documentId,expected).getOrThrow()
    }
    fun restore(section: Section, snapshot: LocalAccountSnapshot, expected: String?) {
        when(section) {
            Section.KNOWLEDGE -> knowledge.restoreAccountSnapshot(snapshot,requireNotNull(expected)).getOrThrow()
            Section.ART -> gallery.restoreAccountSnapshot(snapshot,expected).getOrThrow()
            Section.ART_RECORDS -> records.restoreAccountSnapshot(snapshot,requireNotNull(expected)).getOrThrow()
            Section.GOALS -> goals.restoreAccountSnapshot(snapshot,requireNotNull(expected)).getOrThrow()
            else -> arcade.restoreAccountSnapshot(section.documentId,snapshot,expected).getOrThrow()
        }
    }
    var selected by remember(scope) { mutableStateOf<Section?>(null) }
    var batchBusy by remember(scope) { mutableStateOf(false) }
    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp),verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Copias adicionales",style = MaterialTheme.typography.headlineSmall)
            Text("Consulta todas las secciones en un lugar. Puedes guardar juntas las revisadas o restaurar una por una. Los mundos 3D aún no se incluyen.")
            if (selected == null) {
                SupplementalBatchControls(scope,auth,db,labels,::token,::capture,batchBusy) { batchBusy = it }
                HorizontalDivider()
                labels.forEach { (section,label) ->
                    OutlinedButton(enabled = !batchBusy,onClick = { selected = section },modifier = Modifier.fillMaxWidth()) { Text(label) }
                }
            }
            selected?.let { section ->
                key(section) {
                    val transport = remember(scope,section,db,auth) { LocalAccountBackupRepository(db,auth,scope,section) }
                    SectionBackupControls(labels.getValue(section),auth,uid,transport,
                        token = { token(section) },
                        capture = { expected -> capture(section,expected) },
                        restore = { snapshot,expected -> restore(section,snapshot,expected) },
                        onClose = { selected = null })
                    if (section == Section.ART) Text("Límite del dibujo en la nube: 380 KiB. Los dibujos más grandes permanecen en el celular.",style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

private data class ReviewedSection(val token: String?, val revision: Long?)

/** Explicit review and confirmation, with independent transactions and truthful partial results. */
@Composable
private fun SupplementalBatchControls(
    scope: LocalProfileScope.Google, auth: FirebaseAuth, db: FirebaseFirestore,
    labels: Map<Section,String>, token: (Section) -> String?,
    capture: (Section,String?) -> LocalAccountSnapshot, busy: Boolean, setBusy: (Boolean) -> Unit
) {
    val jobs = rememberCoroutineScope()
    var reviewed by remember(scope) { mutableStateOf<Map<Section,ReviewedSection>>(emptyMap()) }
    var outcomes by remember(scope) { mutableStateOf<Map<Section,String>>(emptyMap()) }
    var confirm by remember(scope) { mutableStateOf(false) }
    val eligible = reviewed.filterValues { it.token != null }
    OutlinedButton(enabled = !busy,onClick = {
        setBusy(true)
        reviewed = emptyMap()
        outcomes = emptyMap()
        jobs.launch {
            try {
                for (section in labels.keys) {
                    if (auth.currentUser?.uid != scope.uid) break
                    try {
                        val local = withContext(Dispatchers.IO) { token(section) }
                        val remote = LocalAccountBackupRepository(db,auth,scope,section).read()
                        reviewed = reviewed + (section to ReviewedSection(local,remote?.revision))
                        val state = if (local == null) "Sin archivo local" else "Archivo local disponible"
                        val cloud = if (remote == null) "Sin copia" else "Nube rev. ${remote.revision}"
                        outcomes = outcomes + (section to "$state · $cloud")
                    } catch (e: CancellationException) { throw e }
                    catch (_: Exception) { outcomes = outcomes + (section to "No se pudo consultar; excluida") }
                }
            } finally { setBusy(false) }
        }
    },modifier = Modifier.fillMaxWidth()) { Text("Consultar todas las copias") }
    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
    outcomes.forEach { (section,status) -> Text("${labels.getValue(section)}: $status",style = MaterialTheme.typography.bodySmall) }
    if (eligible.isNotEmpty()) com.example.ui.components.KianiActionButton(enabled = !busy,onClick = { confirm = true },modifier = Modifier.fillMaxWidth()) {
        Text("Guardar ${eligible.size} secciones revisadas")
    }
    if (confirm) AlertDialog(onDismissRequest = { confirm = false },
        title = { Text("¿Guardar las secciones revisadas?") },
        text = { Text("Se guardarán ${eligible.size} secciones con archivo local, incluidas las copias existentes que se revisaron. Si una copia o archivo cambia, esa sección se rechazará. No es una operación única: se mostrará el resultado de cada sección.") },
        confirmButton = { TextButton(onClick = {
            confirm = false
            val batch = eligible.toMap()
            reviewed = emptyMap()
            setBusy(true)
            jobs.launch {
                try {
                    for ((section,review) in batch) {
                        if (auth.currentUser?.uid != scope.uid) {
                            outcomes = outcomes + (section to "No enviada: sesión cambiada")
                            continue
                        }
                        try {
                            val snapshot = withContext(Dispatchers.IO) { capture(section,review.token) }
                            val next = LocalAccountBackupRepository(db,auth,scope,section).upload(snapshot,review.revision)
                            outcomes = outcomes + (section to "Guardada · Rev. $next")
                        } catch (e: CancellationException) { throw e }
                        catch (_: Exception) { outcomes = outcomes + (section to "No confirmada; consulta de nuevo") }
                    }
                } finally { setBusy(false) }
            }
        }) { Text("Confirmar") } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancelar") } })
}

@Composable
private fun SectionBackupControls(
    title: String, auth: FirebaseAuth, uid: String, transport: LocalAccountBackupRepository,
    token: () -> String?, capture: (String?) -> LocalAccountSnapshot,
    restore: (LocalAccountSnapshot,String?) -> Unit, onClose: () -> Unit
) {
    val jobs = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var reviewed by remember { mutableStateOf(false) }
    var localToken by remember { mutableStateOf<String?>(null) }
    var revision by remember { mutableStateOf<Long?>(null) }
    var action by remember { mutableStateOf<String?>(null) }
    fun operation(block: suspend () -> Unit) {
        if (busy) return
        busy = true; message = null
        jobs.launch {
            try {
                check(auth.currentUser?.uid == uid)
                block()
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) {
                reviewed = false
                message = "No pudimos confirmar la operación. Revisa el archivo, su tamaño y la conexión. Los archivos locales no se eliminan."
            } finally { busy = false }
        }
    }
    Text(title, style = MaterialTheme.typography.titleMedium)
    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
    message?.let { Text(it) }
    OutlinedButton(enabled = !busy,onClick = {
        operation {
            localToken = withContext(Dispatchers.IO) { token() }
            revision = transport.read()?.revision
            reviewed = true
            message = if (revision == null) "No hay copia previa de esta sección." else "Copia disponible: revisión $revision."
            if (localToken == null) message += " No hay archivo local guardado."
        }
    }) { Text("Consultar copia") }
    if (reviewed) {
        Button(enabled = !busy && localToken != null,onClick = { action = "upload" }) { Text("Guardar esta sección") }
        OutlinedButton(enabled = !busy && revision != null,onClick = { action = "restore" }) { Text("Restaurar esta sección") }
    }
    TextButton(enabled = !busy,onClick = onClose) { Text("Elegir otra sección") }
    action?.let { selected ->
        AlertDialog(onDismissRequest = { action = null },
            title = { Text(if(selected == "upload") "¿Guardar $title?" else "¿Restaurar $title?") },
            text = { Text(if(selected == "upload") "Se enviará únicamente esta sección y se reemplazará su copia revisada."
                else "Se reemplazará únicamente esta sección local por la revisión consultada. Las demás secciones no cambian.") },
            confirmButton = { TextButton(onClick = {
                action = null
                val expectedToken = localToken
                val expectedRevision = revision
                operation {
                    if (selected == "upload") {
                        val snapshot = withContext(Dispatchers.IO) { capture(expectedToken) }
                        val next = transport.upload(snapshot,expectedRevision)
                        message = "Copia guardada. Revisión $next."
                    } else {
                        val saved = requireNotNull(transport.read())
                        check(saved.revision == expectedRevision)
                        withContext(Dispatchers.IO) {
                            check(auth.currentUser?.uid == uid)
                            restore(saved.snapshot,expectedToken)
                        }
                        message = "Sección restaurada. Abre de nuevo su pantalla para verla."
                    }
                    reviewed = false
                }
            }) { Text("Confirmar") } },
            dismissButton = { TextButton(onClick = { action = null }) { Text("Cancelar") } })
    }
}

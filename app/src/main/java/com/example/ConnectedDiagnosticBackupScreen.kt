package com.example

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.PersistableBundle
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.preferences.DiagnosticRestoreResult
import com.example.data.preferences.SessionRecoveryStore
import com.example.data.sync.PortableBackup
import com.example.data.sync.PortableRecoveryKey
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Available only inside the authenticated, online application. Never creates an independent account. */
@Composable
internal fun ConnectedDiagnosticBackupScreen(
    userId: String,
    grade: String,
    store: SessionRecoveryStore,
    onClose: () -> Unit,
    onRestored: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()
    var consent by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var input by remember { mutableStateOf("") }
    var exportKey by remember { mutableStateOf("") }
    var exportBytes by remember { mutableStateOf<ByteArray?>(null) }
    var fileReady by remember { mutableStateOf(false) }

    fun authorized() = hasValidatedInternet(context) && Firebase.auth.currentUser?.uid == userId
    fun requireSession() = check(authorized())
    fun copySensitive(value: String) {
        requireSession()
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText("Kiani — clave privada", value)
        clip.description.extras = PersistableBundle().apply {
            putBoolean("android.content.extra.IS_SENSITIVE", true)
        }
        clipboard.setPrimaryClip(clip)
    }
    fun resultMessage(result: DiagnosticRestoreResult) {
        status = when (result) {
            DiagnosticRestoreResult.RESTORED -> "Borrador recuperado."
            DiagnosticRestoreResult.UNCHANGED -> "Este borrador ya está guardado."
            DiagnosticRestoreResult.CONFLICT -> "Ya existe un borrador diferente. No se ha reemplazado ninguno."
            DiagnosticRestoreResult.WRONG_ACCOUNT -> "La copia pertenece a otra cuenta o nivel educativo."
            DiagnosticRestoreResult.INVALID -> "No se pudo abrir la copia. Comprueba la llave y el archivo."
        }
        if (result == DiagnosticRestoreResult.RESTORED) {
            input = ""
            if (authorized()) onRestored()
        }
    }

    DisposableEffect(activity) {
        val window = activity?.window
        val alreadySecure = (window?.attributes?.flags ?: 0) and WindowManager.LayoutParams.FLAG_SECURE != 0
        window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose { if (!alreadySecure) window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE) }
    }
    BackHandler { if (!busy) onClose() }
    val createFile = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val bytes = exportBytes
        exportBytes = null
        if (uri == null || bytes == null || !authorized()) {
            exportKey = ""
            fileReady = false
            busy = false
            status = "No se guardó una copia."
        } else scope.launch {
            try {
                requireSession()
                withContext(Dispatchers.IO) {
                    val output = checkNotNull(context.contentResolver.openOutputStream(uri, "wt"))
                    output.use { it.write(bytes) }
                }
                requireSession()
                fileReady = true
                status = "Archivo guardado. Copia ahora su clave y guárdala por separado."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                exportKey = ""
                fileReady = false
                status = "No se pudo guardar la copia. No se modificó el diagnóstico."
            } finally {
                bytes.fill(0)
                busy = false
            }
        }
    }
    val openFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null || !authorized() || !consent || !PortableBackup.validKey(input)) {
            busy = false
            status = "No se restauró ninguna copia."
        } else scope.launch {
            try {
                requireSession()
                val bytes = withContext(Dispatchers.IO) {
                    checkNotNull(context.contentResolver.openInputStream(uri)).use(PortableBackup::readBounded)
                }
                requireSession()
                val result = store.restoreFile(userId, grade, input, bytes)
                bytes.fill(0)
                requireSession()
                resultMessage(result)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                status = "No se pudo recuperar el archivo. Revisa la clave y tu conexión."
            } finally {
                busy = false
            }
        }
    }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().imePadding().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TextButton(enabled = !busy, onClick = onClose) { Text("Volver") }
            Text("Copia de seguridad", style = MaterialTheme.typography.headlineMedium)
            Text("Tu cuenta de Google recupera los datos sincronizados con Kiani.")
            Text("Android puede respaldar el borrador en dispositivos y servicios compatibles con copias cifradas. Android decide cuándo realizar esa copia.")
            Text("Copia manual del diagnóstico pendiente", style = MaterialTheme.typography.titleLarge)
            Text("Usa la misma cuenta de Google y nivel educativo. Esta llave no reemplaza el inicio de sesión ni contiene todos los datos de tu cuenta.")
            Text("La llave completa permite leer el borrador. Guárdala en privado; no la compartas.")
            Row {
                Checkbox(checked = consent, onCheckedChange = { consent = it }, enabled = !busy)
                Text("Autorizo crear o recuperar una copia de mi diagnóstico. Si soy menor, debe autorizarlo mi representante.")
            }
            Button(
                enabled = consent && !busy,
                onClick = {
                    busy = true
                    scope.launch {
                        try {
                            requireSession()
                            val value = store.exportKey(userId, grade)
                            if (value == null) status = "No tienes un diagnóstico pendiente para respaldar."
                            else {
                                copySensitive(value)
                                status = "Llave copiada. Guárdala fuera de Kiani, en un lugar privado."
                            }
                        } catch (e: CancellationException) { throw e }
                        catch (e: Exception) { status = "No se pudo crear la llave. Inténtalo de nuevo." }
                        finally { busy = false }
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("connected_backup_copy_key")
            ) { Text("Copiar llave de recuperación") }
            OutlinedButton(
                enabled = consent && !busy,
                onClick = {
                    busy = true
                    fileReady = false
                    exportKey = ""
                    scope.launch {
                        try {
                            requireSession()
                            val key = PortableBackup.createKey()
                            val bytes = store.exportFile(userId, grade, key)
                            if (bytes == null) {
                                status = "No tienes un diagnóstico pendiente para respaldar."
                                busy = false
                            } else {
                                requireSession()
                                exportKey = key
                                exportBytes = bytes
                                createFile.launch("kiani-diagnostico.kiani")
                            }
                        } catch (e: CancellationException) { throw e }
                        catch (e: Exception) {
                            exportKey = ""
                            exportBytes = null
                            busy = false
                            status = "No se pudo preparar el archivo."
                        }
                    }
                }, modifier = Modifier.fillMaxWidth().testTag("connected_backup_export_file")
            ) { Text("Crear archivo cifrado") }
            if (fileReady) {
                OutlinedButton(enabled = consent && !busy, onClick = {
                    try {
                        copySensitive(exportKey)
                        status = "Clave del archivo copiada. Guárdala por separado antes de salir."
                    } catch (e: Exception) { status = "No se pudo copiar la clave." }
                }, modifier = Modifier.fillMaxWidth()) { Text("Copiar clave del archivo") }
            }
            HorizontalDivider()
            Text("Recuperar una copia", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                value = input,
                onValueChange = { input = it.take(PortableRecoveryKey.maxChars) },
                label = { Text("Pegar llave o clave de archivo") },
                visualTransformation = PasswordVisualTransformation(),
                enabled = consent && !busy, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("connected_backup_input")
            )
            Button(
                enabled = consent && !busy && PortableRecoveryKey.validFormat(input),
                onClick = {
                    busy = true
                    scope.launch {
                        try {
                            requireSession()
                            val result = store.restoreKey(userId, grade, input)
                            requireSession()
                            resultMessage(result)
                        } catch (e: CancellationException) { throw e }
                        catch (e: Exception) { status = "No se pudo recuperar la llave. Revisa tu conexión." }
                        finally { busy = false }
                    }
                }, modifier = Modifier.fillMaxWidth().testTag("connected_backup_restore_key")
            ) { Text("Recuperar con llave") }
            OutlinedButton(
                enabled = consent && !busy && PortableBackup.validKey(input),
                onClick = {
                    try {
                        requireSession()
                        busy = true
                        openFile.launch(arrayOf("application/octet-stream", "*/*"))
                    } catch (e: Exception) {
                        busy = false
                        status = "No se pudo abrir el selector de archivos."
                    }
                }, modifier = Modifier.fillMaxWidth().testTag("connected_backup_restore_file")
            ) { Text("Seleccionar archivo y recuperar") }
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (status.isNotBlank()) Text(status, modifier = Modifier.testTag("connected_backup_status"))
        }
    }
}

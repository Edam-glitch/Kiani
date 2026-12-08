package com.example

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.sync.RecoveryKit
import com.example.data.sync.SyncCrypto
import com.example.ui.viewmodel.LocalMentiViewModel

@Composable
internal fun KianiSyncPanel(model:LocalMentiViewModel,hasProfile:Boolean,onClose:()->Unit,
                            recoveryOnly:Boolean=false,onLegacyAccess:(()->Unit)?=null) {
    val busy by model.busy.collectAsStateWithLifecycle()
    val connected by model.syncConnected.collectAsStateWithLifecycle()
    val status by model.syncStatus.collectAsStateWithLifecycle()
    var oldText by remember { mutableStateOf("") }
    var oldKit by remember { mutableStateOf<RecoveryKit?>(null) }
    var prepared by remember { mutableStateOf<RecoveryKit?>(null) }
    var deviceKeyId by remember { mutableStateOf("") }
    var saved by remember { mutableStateOf(false) }
    var consent by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var showAcademic by remember { mutableStateOf(false) }
    val activity=LocalContext.current as? Activity
    DisposableEffect(activity) {
        val window=activity?.window
        val alreadySecure=(window?.attributes?.flags ?: 0) and WindowManager.LayoutParams.FLAG_SECURE != 0
        window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose { if(!alreadySecure)window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE) }
    }
    BackHandler {if(!busy){if(showAcademic)showAcademic=false else onClose()}}
    if(showAcademic){KianiAcademicPanel(model){showAcademic=false};return}
    Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement=Arrangement.spacedBy(12.dp)) {
        TextButton(onClick=onClose,enabled=!busy){Text("Volver")}
        Text(if(recoveryOnly) "Recuperar mi cuenta Kiani" else "Cuenta y sincronización Kiani",style=MaterialTheme.typography.headlineMedium)
        onLegacyAccess?.let { TextButton(onClick=it,enabled=!busy) { Text("Consultar mi cuenta anterior") } }
        if(!model.syncEnabled){
            Text("Este servicio no está configurado en esta versión. Tu progreso sigue guardado en Room y puedes aprender sin conexión.")
            return@Column
        }
        Text("La copia de perfil, diagnóstico y Mochi se cifra en el dispositivo. El servidor no recibe la clave de cifrado. Los Koins y el inventario se consultan por separado.")
        Text("La recuperación revoca el dispositivo anterior. Guarda el código completo fuera del teléfono; Kiani no puede reconstruir una clave perdida.")
        Row { Checkbox(checked=consent,onCheckedChange={consent=it},enabled=!busy)
            Text("Autorizo guardar mi copia cifrada. Si soy menor, mi representante debe autorizar este tratamiento. Esto no concede permisos de IA ni verifica la edad.") }
        if(!recoveryOnly&&connected&&prepared==null) {
            Button(onClick=model::synchronize,enabled=!busy&&consent,modifier=Modifier.testTag("kiani_sync_now")){Text("Sincronizar y actualizar Koins")}
            OutlinedButton(onClick={showAcademic=true},enabled=!busy){Text("Actividades verificadas y ventajas")}
        }
        if(!recoveryOnly&&hasProfile&&!connected&&prepared==null) Button(enabled=consent&&!busy,onClick={
            oldKit=null;prepared=RecoveryKit.create();deviceKeyId=SyncCrypto.random();saved=false
        }){Text("Preparar mi cuenta Kiani")}
        if(prepared==null) {
            OutlinedTextField(value=oldText,onValueChange={oldText=it},label={Text("Código de recuperación KIANI1")},
                visualTransformation=PasswordVisualTransformation(),modifier=Modifier.fillMaxWidth().testTag("kiani_recovery_code"),enabled=!busy)
            OutlinedButton(enabled=consent&&!busy&&oldText.isNotBlank(),onClick={
                val kit=runCatching{RecoveryKit.parse(oldText)}.getOrNull()
                if(kit==null)error="Código de recuperación no válido." else {
                    oldKit=kit;prepared=kit.copy(secret=SyncCrypto.random());saved=false;oldText="";error=null
                }
            }){Text("Preparar recuperación")}
        }
        prepared?.let { kit ->
            Text("Guarda este nuevo código antes de confirmar. No lo compartas.",style=MaterialTheme.typography.titleMedium)
            SelectionContainer { Text(kit.encode(),modifier=Modifier.testTag("kiani_new_recovery_code")) }
            Row { Checkbox(checked=saved,onCheckedChange={saved=it},enabled=!busy)
                Text("He guardado el código completo en un lugar seguro.") }
            Button(enabled=consent&&saved&&!busy,onClick={
                val previous=oldKit
                if(previous==null)model.enrollSync(kit,deviceKeyId) else model.recoverSync(previous,kit)
            }){Text(if(oldKit==null)"Activar copia cifrada" else "Recuperar y revocar acceso anterior")}
            TextButton(enabled=!busy,onClick={prepared=null;oldKit=null;saved=false;deviceKeyId=""}){Text("Cerrar código")}
        }
        if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
        error?.let { Text(it,color=MaterialTheme.colorScheme.error) }
        status?.let { Text(it) }
        Text("Las partidas guardadas de las cinco aventuras se incluyen en la copia cifrada al cerrar el juego. Los datos de Google no se transfieren automáticamente. Las copias en conflicto no se sobrescriben.",style=MaterialTheme.typography.bodySmall)
    }
}

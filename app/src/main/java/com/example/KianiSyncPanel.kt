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
import com.example.data.sync.PortableBackup
import com.example.data.sync.PortableRecoveryKey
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
    var showOnline by remember { mutableStateOf(!model.portableEnabled) }
    val activity=LocalContext.current as? Activity
    DisposableEffect(activity) {
        val window=activity?.window
        val alreadySecure=(window?.attributes?.flags ?: 0) and WindowManager.LayoutParams.FLAG_SECURE != 0
        window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose { if(!alreadySecure)window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE) }
    }
    BackHandler {if(!busy){if(showAcademic)showAcademic=false else onClose()}}
    if(showAcademic){KianiAcademicPanel(model){showAcademic=false};return}
    Surface(modifier=Modifier.fillMaxSize(),color=MaterialTheme.colorScheme.background,
        contentColor=MaterialTheme.colorScheme.onBackground) {
    Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement=Arrangement.spacedBy(12.dp)) {
        TextButton(onClick=onClose,enabled=!busy){Text("Volver")}
        Text(if(recoveryOnly) "Recuperar mi cuenta Kiani" else if(model.portableEnabled) "Copia de seguridad" else "Cuenta y sincronización Kiani",style=MaterialTheme.typography.headlineMedium)
        if(model.portableEnabled) {
            Text("En Android 9 o posterior, el respaldo cifrado del dispositivo puede recuperar una copia compatible al instalar Kiani.")
            PortableBackupControls(model,hasProfile&&!recoveryOnly,busy)
        }
        if(model.syncEnabled && model.portableEnabled) {
            TextButton(onClick={showOnline=!showOnline},enabled=!busy,modifier=Modifier.testTag("kiani_online_options")) {
                Text(if(showOnline) "Ocultar sincronización en línea" else "Sincronización en línea")
            }
        }
        onLegacyAccess?.let { TextButton(onClick=it,enabled=!busy) { Text("Consultar mi cuenta anterior") } }
        if(!model.syncEnabled || !showOnline){
            if(!model.syncEnabled && !model.portableEnabled) Text("La recuperación en línea no está configurada.")
            if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
            status?.let { Text(it,modifier=Modifier.testTag("kiani_portable_status")) }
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
}

/** Primary recovery: copy and paste the complete private bearer key without a server. */
@Composable
private fun PortableBackupControls(model:LocalMentiViewModel,canExport:Boolean,busy:Boolean) {
    val context=LocalContext.current
    val clipboard=remember(context){context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager}
    var consent by remember{mutableStateOf(false)}
    var pasted by remember{mutableStateOf<String?>(null)}
    var feedback by remember{mutableStateOf<String?>(null)}
    var showFiles by remember{mutableStateOf(false)}
    var showRestore by remember{mutableStateOf(!canExport)}
    Text("Tu llave Kiani",style=MaterialTheme.typography.titleLarge)
    Text(if(canExport)"Guarda tu llave fuera del teléfono. Actualízala al avanzar." else "Pega tu llave para recuperar tu progreso.")
    Row {
        Checkbox(checked=consent,onCheckedChange={consent=it;if(!it){pasted=null;feedback=null;showFiles=false}},
            enabled=!busy,modifier=Modifier.testTag("kiani_portable_consent"))
        Text("Autorizo la copia o recuperación. Si soy menor, autoriza mi representante legal.",style=MaterialTheme.typography.bodyMedium)
    }
    if(canExport)Button(enabled=consent&&!busy,onClick={
        pasted=null;feedback=null
        model.copyRecoveryKey { key ->
            val clip=ClipData.newPlainText("Llave privada Kiani",key)
            clip.description.extras=PersistableBundle().apply{
                putBoolean("android.content.extra.IS_SENSITIVE",true)
            }
            clipboard.setPrimaryClip(clip)
        }
    },modifier=Modifier.fillMaxWidth().testTag("kiani_copy_key")){Text("Copiar llave")}
    if(canExport) TextButton(onClick={showRestore=!showRestore;pasted=null;feedback=null},enabled=!busy,modifier=Modifier.testTag("kiani_show_restore")) {
        Text(if(showRestore) "Ocultar recuperación" else "Recuperar cuenta")
    }
    if(showRestore) {
    OutlinedButton(enabled=consent&&!busy,onClick={
        pasted=null;feedback=null
        val value=runCatching{clipboard.primaryClip?.getItemAt(0)?.text?.toString()?.trim()}.getOrNull()
        if(value!=null&&PortableRecoveryKey.validFormat(value)){pasted=value;feedback="Llave lista."}
        else feedback="No hay una llave Kiani válida en el portapapeles."
    },modifier=Modifier.fillMaxWidth().testTag("kiani_paste_key")){Text("Pegar llave")}
    Button(enabled=consent&&!busy&&pasted!=null,onClick={
        val key=pasted?:return@Button
        pasted=null;feedback=null
        model.recoverFromKey(key)
    },modifier=Modifier.fillMaxWidth().testTag("kiani_portable_restore")){Text("Recuperar cuenta")}
    feedback?.let{Text(it,modifier=Modifier.testTag("kiani_key_feedback"))}
    }
    Text("Llave privada: no la compartas. Incluye tu progreso y Koins locales.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
    TextButton(onClick={showFiles=!showFiles},enabled=consent&&!busy,
        modifier=Modifier.testTag("kiani_file_options")){Text(if(showFiles)"Ocultar opciones de archivo" else "Opciones de archivo")}
    if(showFiles)LegacyPortableBackupControls(model,canExport,busy)
}

/** Compatibility path for earlier file backups and large snapshots. */
@Composable
private fun LegacyPortableBackupControls(model:LocalMentiViewModel,canExport:Boolean,busy:Boolean) {
    val resolver=LocalContext.current.contentResolver
    var consent by remember { mutableStateOf(false) }
    var generated by remember { mutableStateOf<String?>(null) }
    var saved by remember { mutableStateOf(false) }
    var restoreKey by remember { mutableStateOf("") }
    var picking by remember { mutableStateOf(false) }
    val create=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        picking=false
        val key=generated
        if(uri!=null && key!=null && consent && saved)model.exportPortable(resolver,uri,key)
    }
    val open=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        picking=false
        val key=restoreKey
        restoreKey=""
        if(uri!=null && consent && PortableBackup.validKey(key))model.importPortable(resolver,uri,key)
    }
    val enabled=!busy&&!picking
    Text("Copia cifrada sin Internet",style=MaterialTheme.typography.titleLarge)
    Text("Recupera tu apodo, nivel, diagnóstico, progreso local, Mochi y partidas guardadas con un archivo Kiani y su clave. Incluye tus Koins e inventario locales. Conserva el archivo y su clave por separado.")
    Text("Guarda la copia fuera del teléfono y su clave por separado. Sin ambos no se puede recuperar una cuenta perdida. No se reemplazan cuentas ni progresos distintos.")
    Row {
        Checkbox(checked=consent,onCheckedChange={consent=it; if(!it){generated=null;saved=false;restoreKey=""}},
            enabled=enabled,modifier=Modifier.testTag("kiani_file_consent"))
        Text("Autorizo crear o recuperar mi copia personal cifrada. Si soy menor, debe autorizarlo mi representante legal. No concede acceso a IA ni verifica la edad.")
    }
    if(canExport){
        OutlinedButton(enabled=enabled&&consent&&generated==null,onClick={generated=PortableBackup.createKey();saved=false},
            modifier=Modifier.testTag("kiani_portable_prepare")){Text("Crear copia cifrada")}
        generated?.let { key ->
            Text("Guarda esta clave en un lugar seguro antes de elegir el archivo.")
            SelectionContainer {Text(key,modifier=Modifier.testTag("kiani_portable_generated_key"))}
            Row {
                Checkbox(checked=saved,onCheckedChange={saved=it},enabled=enabled)
                Text("He guardado la clave por separado.")
            }
            Button(enabled=enabled&&consent&&saved,onClick={picking=true;create.launch("Kiani-progreso.kiani")},
                modifier=Modifier.testTag("kiani_portable_export")){Text("Guardar archivo cifrado")}
            TextButton(enabled=enabled,onClick={generated=null;saved=false}){Text("Cerrar clave")}
        }
    }
    OutlinedTextField(value=restoreKey,onValueChange={if(it.length<=128)restoreKey=it},
        enabled=enabled&&consent,label={Text("Clave de copia KIANI-LOCAL1")},
        visualTransformation=PasswordVisualTransformation(),singleLine=true,
        modifier=Modifier.fillMaxWidth().testTag("kiani_portable_key"))
    Button(enabled=enabled&&consent&&PortableBackup.validKey(restoreKey),
        onClick={picking=true;open.launch(arrayOf("*/*"))},modifier=Modifier.testTag("kiani_file_restore")){
        Text("Elegir archivo y recuperar cuenta")
    }
}

package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Shield
import com.example.jetsnack.ui.components.JetsnackButton
import com.example.jetsnack.ui.components.JetsnackCard
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.firebase.onGoogleSignInClicked

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onBeginLocal: (() -> Unit)? = null,
    googleAvailable: Boolean = true,
    onRecoverKiani: (() -> Unit)? = null,
    onLegacyAccess: (() -> Unit)? = null,
    onBackToKiani: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context, googleAvailable) { if (googleAvailable) CredentialManager.create(context) else null }

    var declaredAdult by remember { mutableStateOf(false) }
    var guardianDeclared by remember { mutableStateOf(false) }
    var informedConsent by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "KIANI · APRENDE A TU RITMO",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Image(
                painter = painterResource(id = R.drawable.ic_launcher_foreground),
                contentDescription = "Mochi feliz de Kiani",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(180.dp)
                    .clip(RoundedCornerShape(40.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = stringResource(R.string.auth_title),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = if (onBeginLocal != null) "Tu espacio de aprendizaje, con identidad propia de Kiani." else stringResource(R.string.auth_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FeatureMiniPill("Tu diagnóstico", Modifier.weight(1f))
                FeatureMiniPill("Aprende a tu ritmo", Modifier.weight(1f))
                FeatureMiniPill("Tu mascota", Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(28.dp))

            if (errorMessage != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp)
                ) {
                    Text(
                        text = errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            if (onBeginLocal != null) {
                androidx.compose.material3.Button(onClick = onBeginLocal, enabled = !isLoading,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 58.dp).testTag("begin_local")) {
                    Text("COMENZAR", modifier = Modifier.fillMaxWidth().testTag("begin_local_label"),
                        textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(8.dp))
                Text("Elige tu apodo y nivel, completa el diagnóstico y entra a tu espacio. No necesitas correo, contraseña ni Google.",
                    modifier = Modifier.fillMaxWidth().testTag("begin_local_explanation"),
                    textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onBackground,
                    style = MaterialTheme.typography.bodyMedium)
                onRecoverKiani?.let { androidx.compose.material3.TextButton(onClick = it, enabled = !isLoading, modifier = Modifier.testTag("recover_kiani")) { Text("Recuperar mi cuenta Kiani") } }
                onLegacyAccess?.let { androidx.compose.material3.TextButton(onClick = it, enabled = !isLoading, modifier = Modifier.testTag("legacy_access")) { Text("Consultar mi cuenta anterior") } }
                Spacer(modifier = Modifier.height(18.dp))
            }
            if (googleAvailable) {
            onBackToKiani?.let { androidx.compose.material3.TextButton(onClick = it, enabled = !isLoading) { Text("Volver a Kiani") } }
            Text("Antes de continuar: Google comparte una credencial de identidad con Firebase para autenticar tu cuenta. Esto no verifica tu edad ni autoriza tu perfil educativo.")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = declaredAdult, onCheckedChange = { declaredAdult = it; guardianDeclared = false; informedConsent = false }, enabled = !isLoading)
                Text("Declaro que tengo 18 años o más")
            }
            if (!declaredAdult) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = guardianDeclared, onCheckedChange = { guardianDeclared = it; informedConsent = false }, enabled = !isLoading)
                    Text("Declaro que soy el representante legal del menor, que le he explicado el acceso educativo, he escuchado y considerado su opinión según su madurez y autorizo el acceso con su cuenta de Google.")
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = informedConsent, onCheckedChange = { informedConsent = it }, enabled = (declaredAdult || guardianDeclared) && !isLoading)
                Text("Autorizo el intercambio de identidad con Google y Firebase para iniciar sesión. Esta aceptación no autoriza publicidad ni el envío de datos educativos a servicios de IA.")
            }
            if (!declaredAdult) Text("Si eres menor de 18 años, entrega este celular a tu representante legal. La declaración no verifica por sí sola el parentesco.")
            JetsnackButton(
                onClick = {
                    if (isLoading) return@JetsnackButton
                    errorMessage = null
                    isLoading = true
                    onGoogleSignInClicked(
                        context = context,
                        credentialManager = requireNotNull(credentialManager),
                        onAuthSuccess = {
                            isLoading = false
                            onAuthSuccess()
                        },
                        onAuthError = { msg ->
                            isLoading = false
                            errorMessage = msg
                        },
                        scope = scope,
                        declaredAdult = declaredAdult,
                        informedConsent = informedConsent,
                        guardianDeclared = guardianDeclared,
                        onAuthCancelled = {
                            isLoading = false
                        }
                    )
                },
                enabled = !isLoading && (declaredAdult != guardianDeclared) && informedConsent,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 58.dp)
                    .testTag("google_sign_in_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.5.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Conectando...",
                        style = MaterialTheme.typography.titleMedium
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Login,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.auth_sign_in_google),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            }
            Spacer(modifier = Modifier.height(18.dp))

            JetsnackCard(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                elevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (onBeginLocal != null) "Tus datos permanecen en Room. La copia cifrada y la recuperación son opcionales y requieren autorización aplicable." else stringResource(R.string.auth_privacy_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun FeatureMiniPill(label: String, modifier: Modifier = Modifier) {
    JetsnackCard(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        elevation = 2.dp,
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)
        )
    }
}

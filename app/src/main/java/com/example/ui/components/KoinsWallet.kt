package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import java.text.NumberFormat
import java.util.Locale

private fun balanceText(balance: Long): String =
    NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-CO")).format(balance)

@Composable
fun KoinsCoin(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val r = size.minDimension * .43f
        val c = center
        drawCircle(Color(0xFFA86B15), r, c + Offset(0f, r*.12f))
        drawCircle(Color(0xFFD69A23), r, c)
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFEDAA),Color(0xFFF2BB39)), c-Offset(r*.28f,r*.28f),r*1.5f), r*.88f, c)
        drawCircle(Color(0xFFE2A42B), r*.76f, c, style = androidx.compose.ui.graphics.drawscope.Stroke(r*.045f))
        val k = Path().apply {
            moveTo(c.x-r*.31f,c.y-r*.48f)
            lineTo(c.x-r*.10f,c.y-r*.48f)
            lineTo(c.x-r*.10f,c.y-r*.10f)
            lineTo(c.x+r*.26f,c.y-r*.48f)
            lineTo(c.x+r*.48f,c.y-r*.48f)
            lineTo(c.x+r*.06f,c.y)
            lineTo(c.x+r*.48f,c.y+r*.48f)
            lineTo(c.x+r*.24f,c.y+r*.48f)
            lineTo(c.x-r*.10f,c.y+r*.10f)
            lineTo(c.x-r*.10f,c.y+r*.48f)
            lineTo(c.x-r*.31f,c.y+r*.48f)
            close()
        }
        drawPath(k,Color(0xFFAD701D))
        drawOval(Color(0xFFFFF4D1),topLeft=c-Offset(r*.62f,r*.65f),size=androidx.compose.ui.geometry.Size(r*.36f,r*.14f))
    }
}

@Composable
fun KoinsWalletButton(balance: Long, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier.testTag("koins_wallet"),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer
    ) {
        Row(Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            KoinsCoin(Modifier.size(28.dp))
            Column {
                Text(balanceText(balance), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                Text("Koins", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
fun KoinsWalletDialog(balance: Long, onDismiss: () -> Unit) {
    val lightweight = rememberLightweightGraphics()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tus Koins") },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(100.dp), contentAlignment = Alignment.Center) {
                    AnimatedKoinsCoin(Modifier.size(100.dp))
                }
                Text("${balanceText(balance)} Koins", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                    Column(Modifier.fillMaxWidth().padding(14.dp)) {
                        Text("Ganar Koins", fontWeight = FontWeight.Bold)
                        Text("Completa actividades y alcanza tus objetivos de estudio. Usa tus Koins para personalizar a Mochi.")
                    }
                }
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Column(Modifier.fillMaxWidth().padding(14.dp)) {
                        Text("Comprar Koins", fontWeight = FontWeight.Bold)
                        Text("Próximamente · No disponible", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Entendido") } }
    )
}

/** The existing, bundled Koins Lottie asset. Finite motion and a static fallback. */
@Composable
internal fun AnimatedKoinsCoin(modifier: Modifier = Modifier) {
    val lightweight = rememberLightweightGraphics()
    val motionAllowed = android.os.Build.VERSION.SDK_INT < 26 || android.animation.ValueAnimator.areAnimatorsEnabled()
    if (lightweight || !motionAllowed) {
        KoinsCoin(modifier)
    } else {
        val composition by rememberLottieComposition(LottieCompositionSpec.Asset("mochi/koins_spin.json"))
        val progress by animateLottieCompositionAsState(composition, iterations = 1)
        if (composition == null) KoinsCoin(modifier)
        else LottieAnimation(composition = composition, progress = { progress }, modifier = modifier)
    }
}

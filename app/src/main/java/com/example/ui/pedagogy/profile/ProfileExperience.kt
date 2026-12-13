package com.example.ui.pedagogy.profile

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.pedagogy.profile.ProfileEvent.Command.*

/** Optional, verified on-device reader. Never receives answers, keys or profile data. */
interface ActivityReader {
    fun speak(text: String)
    fun stop()
}

/** Standalone content for a host using MentiTheme. No navigation graph or global state. */
@Composable
fun ProfileExperience(
    session: ProfileSession,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
    reduceMotion: Boolean = true,
    reader: ActivityReader? = null
) {
    key(session) {
        val frame by session.frames.collectAsState()
        val captured = frame
        if (captured.page != ProfilePage.Closed) {
            ProfileBody(session, captured, onExit, modifier, reduceMotion, reader)
        }
    }
}

@Composable
private fun ProfileBody(
    session: ProfileSession,
    captured: ProfileFrame,
    onExit: () -> Unit,
    modifier: Modifier,
    reduceMotion: Boolean,
    reader: ActivityReader?
) {
    val page = captured.page
    val send: (ProfileEvent) -> Unit = { event ->
        if (event == EXIT) {
            if (session.exit(captured)) onExit()
        } else session.send(captured, event)
    }
    BackHandler {
        send(when (page) {
            is ProfilePage.Question, is ProfilePage.Finish -> PAUSE
            ProfilePage.Discard -> RESUME
            else -> EXIT
        })
    }
    val colors = MaterialTheme.colorScheme
    val background = Brush.verticalGradient(listOf(colors.primaryContainer, colors.background, colors.background))
    Surface(modifier.fillMaxSize(), color = colors.background, contentColor = colors.onBackground) {
        Box(Modifier.fillMaxSize().background(background).safeDrawingPadding(),
            contentAlignment = if (page is ProfilePage.Question || page is ProfilePage.Result)
                Alignment.TopCenter else Alignment.Center) {
            // A new activity starts at the top. Selection changes keep scroll and focus.
            key(page::class, (page as? ProfilePage.Question)?.activity?.id) {
                Column(
                    Modifier.widthIn(max = 560.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (page) {
                        ProfilePage.Loading, ProfilePage.Saving -> {
                            val saving = page == ProfilePage.Saving
                            Title(if (saving) "Guardando tu recorrido" else "Abriendo tu recorrido")
                            Speech(Guide.THINKING, if (saving)
                                "Espera la confirmación antes de continuar. Si sales ahora, al volver revisaremos qué quedó guardado."
                                else "Vamos a revisar dónde quedaste.", reduceMotion)
                            Secondary("Salir", "exit") { send(EXIT) }
                        }
                        ProfilePage.Welcome -> Welcome(session.grade, reduceMotion, send)
                        is ProfilePage.Question -> QuestionContent(page, reduceMotion, reader, send)
                        is ProfilePage.Pause -> {
                            Hero("Una pausa", Guide.REST, reduceMotion, "Aquí te espero. Tú decides cuándo seguir.")
                            Text(when {
                                page.ready -> "Terminaste las actividades. Falta confirmar el cierre."
                                page.count == 1 -> "Hay una actividad guardada. Seguimos en la actividad 2."
                                page.count == 0 -> "Al volver, seguimos en la primera pregunta."
                                else -> "Hay ${page.count} actividades guardadas. Seguimos en la actividad ${page.count + 1}."
                            })
                            Primary("Reanudar", "resume") { send(RESUME) }
                            Secondary("Salir por ahora", "exit") { send(EXIT) }
                            Secondary("Cancelar recorrido", "cancel") { send(CANCEL) }
                        }
                        ProfilePage.Discard -> {
                            Title("¿Descartar este recorrido?")
                            Speech(Guide.SUPPORT, "Podemos volver a intentarlo en otro momento.", reduceMotion)
                            Text("Se borrarán solo las respuestas de este intento. Si ya tenías un perfil, se conservará.")
                            Primary("Seguir con mi recorrido", "resume") { send(RESUME) }
                            Secondary("Descartar intento", "discard") { send(DISCARD) }
                        }
                        is ProfilePage.Finish -> {
                            Title(if (page.hasAnswers) "¿Cerramos el recorrido?" else "Pasaste todas las actividades")
                            Speech(Guide.ENCOURAGE, "Gracias por llegar hasta aquí. Podemos parar un momento si quieres.", reduceMotion)
                            Text(when {
                                !page.hasAnswers -> "No hay respuestas para crear un perfil. Podrás intentarlo otro día."
                                page.repeating -> "Al confirmar, podrás comparar los dos recorridos en privado."
                                else -> "Al confirmar, verás lo que descubrimos y algunas ideas para practicar."
                            })
                            Primary(if (page.hasAnswers) "Ver mi perfil" else "Cerrar sin cambios", "finish") { send(FINISH) }
                            Secondary("Pausar", "pause") { send(PAUSE) }
                            Secondary("Cancelar recorrido", "cancel") { send(CANCEL) }
                        }
                        is ProfilePage.Result -> ResultContent(page.report, reduceMotion, send)
                        is ProfilePage.Problem -> {
                            Title("Hagamos una pausa")
                            Speech(Guide.SUPPORT, "Este contratiempo no cambia lo que sabes.", reduceMotion)
                            Text(when (page.kind) {
                                Issue.SAVE -> "No pudimos confirmar el guardado. Reintenta antes de salir para conservar tu elección."
                                Issue.LOCKED -> "No pudimos abrir el almacenamiento protegido. Vuelve a intentarlo cuando esté disponible."
                                Issue.READ -> "No pudimos abrir tu recorrido. Intenta de nuevo."
                                Issue.CHANGED -> "El recorrido cambió en otra ventana. Vuelve a abrir la versión más reciente."
                                Issue.INCOMPATIBLE -> "No pudimos leer esta versión del recorrido. Tus datos siguen intactos."
                            }, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                            Primary(when (page.kind) {
                                Issue.SAVE -> "Reintentar guardado"
                                Issue.LOCKED -> "Reintentar"
                                else -> "Volver a abrir"
                            }, "retry") { send(RETRY) }
                            Secondary("Salir", "exit") { send(EXIT) }
                        }
                        ProfilePage.Closed -> Unit
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun Welcome(grade: String, reduced: Boolean, send: (ProfileEvent) -> Unit) {
    val hello = when (grade) {
        "autodidacta" -> "Soy Mochi. Si aprendes por tu cuenta, podemos explorar cómo organizar tu práctica a tu ritmo."
        "tecnico", "universitario", "posgrado" ->
            "Soy Mochi. Exploremos cómo estudias y qué estrategias puedes aplicar en tu próximo proyecto."
        else -> "¡Hola! Soy Mochi. Vamos a descubrir qué te interesa y qué podemos practicar juntos."
    }
    Hero("¿Cómo te gusta aprender?", Guide.WELCOME, reduced, hello)
    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Feature(Icons.Rounded.Explore, "Elige y explora", "Entre 11 y 12 actividades cortas, sin reloj.")
            Feature(Icons.Rounded.PauseCircle, "Tú decides", "Puedes pasar cualquier pregunta o hacer una pausa.")
            Feature(Icons.Rounded.Lightbulb, "Ideas para ti", "Verás sugerencias que pueden cambiar contigo.")
        }
    }
    Primary("Empezar con Mochi", "start") { send(START) }
    Secondary("En otro momento", "exit") { send(EXIT) }
}

@Composable
private fun Feature(icon: ImageVector, name: String, detail: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(detail, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun Hero(title: String, guide: Guide, reduced: Boolean, message: String) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Companion(guide, reduced, hero = true)
        Title(title)
        Text(message, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onBackground)
    }
}

@Composable
internal fun Title(text: String) {
    Text(text, Modifier.fillMaxWidth().semantics { heading(); paneTitle = text },
        style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground, textAlign = TextAlign.Center)
}

@Composable
internal fun Primary(label: String, tag: String, enabled: Boolean = true, action: () -> Unit) {
    Button(action, Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag(tag), enabled = enabled,
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.buttonColors(
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        )) {
        Text(label, textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
internal fun Secondary(label: String, tag: String, action: () -> Unit) {
    TextButton(action, Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag(tag),
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)) {
        Text(label, textAlign = TextAlign.Center)
    }
}

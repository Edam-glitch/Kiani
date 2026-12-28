package com.example.ui.components

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics

private data class Decision(
    val question: String,
    val choices: List<String>,
    val answer: Int,
    val guidance: String,
    val reason: String
)

private val scenarios = mapOf(
    "first_aid" to listOf(
        Decision("Ves una persona en el suelo junto a un cable caído. ¿Qué haces primero?",
            listOf("Avisar a emergencias desde una zona segura", "Esperar a que alguien más avise"), 0,
            "Evita demoras. Mantente lejos del cable y de la persona y pide ayuda de inmediato.",
            "El cable puede seguir bajo tensión. No te acerques ni toques a la persona. Avisa a emergencias y mantén a los demás lejos."),
        Decision("Desde un lugar seguro, ¿qué información das a emergencias?",
            listOf("Solo el nombre del barrio", "Ubicación precisa, persona en el suelo y cable caído"), 1,
            "El barrio es una zona amplia. Indica la calle, una referencia y el peligro eléctrico.",
            "La ubicación y el riesgo eléctrico ayudan a coordinar el rescate. Sigue las instrucciones de emergencias sin acercarte.")
    ),
    "citizenship" to listOf(
        Decision("¿Cómo incluirías a quienes trabajan durante la reunión?",
            listOf("Votar solo entre asistentes", "Aceptar propuestas por escrito"), 1,
            "Quienes trabajan a esa hora quedarían fuera. Busca otra forma de escucharles.",
            "Recibir propuestas antes de la reunión permite participar a quienes no pueden asistir."),
        Decision("Hay dos horarios posibles. ¿Qué publicarías antes de decidir?",
            listOf("Ambos horarios y sus costos", "Solo el horario favorito"), 0,
            "Sin conocer la otra opción, el barrio no puede comparar alternativas.",
            "Con los horarios y costos a la vista, el barrio puede comparar acceso y presupuesto."),
        Decision("¿Cómo comprobarías si abrir los sábados funciona?",
            listOf("Contar los votos iniciales", "Revisar la asistencia tras un mes"), 1,
            "Un voto expresa interés. ¿Qué dato indica cuántas personas usaron el servicio?",
            "La asistencia permite contrastar el uso real con lo previsto y ajustar el horario.")
    ),
    "digital_safety" to listOf(
        Decision("Un correo amenaza con cancelar tu beca hoy. ¿Cómo verificas el aviso?",
            listOf("Consultar el portal habitual", "Responder al remitente"), 0,
            "El remitente podría suplantar a la institución. Busca un canal independiente.",
            "Usar tu marcador habitual evita depender de enlaces o contactos del mensaje."),
        Decision("La institución confirma el engaño. ¿Qué haces con el correo?",
            listOf("Reenviarlo al grupo", "Reportar fraude y bloquear"), 1,
            "Reenviar el mensaje expone a otras personas. Puedes advertirles sin compartir el enlace.",
            "Reportar ayuda al servicio de correo a detectar el fraude. Bloquear limita nuevos mensajes del remitente.")
    )
)

@Composable
internal fun DecisionPractice(id: String, speed: MutableState<Float>, group: NarrationGroup? = null) {
    val steps = scenarios[id] ?: return
    var index by rememberSaveable(id) { mutableIntStateOf(0) }
    var choice by rememberSaveable(id) { mutableIntStateOf(-1) }
    val step = steps[index]
    val correct = choice == step.answer
    val feedback = when {
        choice < 0 -> ""
        correct -> step.reason
        else -> step.guidance
    }
    Text("Decisión ${index + 1} de ${steps.size}", style = MaterialTheme.typography.labelLarge)
    Text(step.question, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
    step.choices.forEachIndexed { i, label ->
        FilterChip(selected = choice == i, onClick = { choice = i }, label = { Text(label) })
    }
    if (feedback.isNotEmpty()) Text(feedback, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
    if (correct) {
        OutlinedButton(onClick = {
            choice = -1
            index = (index + 1) % steps.size
        }) { Text(if (index == steps.lastIndex) "Repetir caso" else "Siguiente decisión") }
    }
    val script = if (choice < 0) step.choices.joinToString(" o ") else "${step.choices[choice]}. $feedback"
    NarrationControl(text = "${step.question} $script", speedState = speed, label = "Escuchar caso", group = group,
        transcriptLabel = "Leer caso", tagPrefix = "decision", alwaysOfferTranscript = true)
}

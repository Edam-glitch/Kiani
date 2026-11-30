package com.example.ui.components.education

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.ai.createExperimentalLocalTutor
import com.example.domain.education.LabComparison
import com.example.domain.education.ScienceLab
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.single
import kotlinx.coroutines.launch

@Composable
internal fun LabComparisonDraft(lab: ScienceLab, age: Int?, reviewing: Boolean, onLoad: (List<Int>) -> Unit) {
    if (!BuildConfig.DEBUG || age == null || age < 18) return
    val context = LocalContext.current.applicationContext
    val model = remember(context) { createExperimentalLocalTutor(context, remoteConfigured = false) } ?: return
    val scope = rememberCoroutineScope()
    var job by remember(lab) { mutableStateOf<Job?>(null) }
    var comparison by remember(lab) { mutableStateOf<LabComparison?>(null) }
    var unavailable by remember(lab) { mutableStateOf(false) }
    OutlinedButton(onClick = {
        if (job?.isActive == true) {
            job?.cancel()
        } else {
            job = scope.launch {
                comparison = null
                unavailable = false
                try {
                    comparison = withContext(Dispatchers.Default) {
                        if (!model.shouldUseLocal()) return@withContext null
                        val maxima = lab.variables.joinToString(",") { it.values.lastIndex.toString() }
                        val profile = if (reviewing) "Elige incrementos pequeños." else "Elige un contraste claro."
                        val prompt = """Solo JSON {"version":1,"model":"${lab.name}","a":[...],"b":[...]}. Pon índices enteros a partir de 0, máximos por variable [$maxima]. Cambia exactamente un índice entre a y b. $profile"""
                        LabComparison.parse(model.answer(age.toLong(), lab.title, emptyList(), prompt).single(), lab)
                    }
                    unavailable = comparison == null
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    unavailable = true
                } finally {
                    job = null
                }
            }
        }
    }) { Text(if (job?.isActive == true) "Cancelar propuesta" else "Proponer comparación con el modelo local") }
    if (unavailable) Text("No hay una comparación válida. Puedes seguir con el experimento incluido.")
    comparison?.let { plan ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { onLoad(plan.first) }) { Text("Cargar A") }
            OutlinedButton(onClick = { onLoad(plan.second) }) { Text("Cargar B") }
        }
    }
}

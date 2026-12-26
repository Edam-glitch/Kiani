package com.example

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.ui.components.AdaptiveBankReader
import com.example.ui.components.DiagnosticBankArchive
import com.example.ui.components.bankFormatLabels
import com.example.ui.theme.MentiTheme
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AdaptiveBankReaderTest {
    @get:Rule val composeRule = createComposeRule()

    private fun activity(format: String, body: JSONObject, dimension: String = "comprension"): JSONObject =
        JSONObject("""
          {
            "id":"KIANI-DIAG-TEST-001","version":"1.0.0",
            "instrucciones":"Explora a tu ritmo.",
            "pregunta":{"enunciado":"Pregunta de prueba","contexto_pregunta":"Contexto"},
            "opciones":[{"id":"A","texto":"Primera opción"},{"id":"B","texto":"Segunda opción"},{"id":"C","texto":"Tercera opción"}],
            "respuesta_correcta":"B","explicacion":"NO MOSTRAR ANTES"
          }
        """.trimIndent())
            .put("formato", format)
            .put("dimension_evaluada", dimension)
            .put("tipo_evaluacion", if (dimension == "retencion_diferida") "diferida" else "inmediata")
            .put("contenido_educativo", JSONObject().put("titulo", "Actividad de prueba").put("cuerpo_contenido", body))

    @Test fun eightFormatsAvailableAndModifiedZipRejected() {
        assertEquals(8, bankFormatLabels.size)
        assertThrows(IllegalArgumentException::class.java) { DiagnosticBankArchive.read(byteArrayOf(1,2,3)) }
    }

    @Test fun deferredActivityIsBlockedBeforeAuthorization() {
        val item = activity("lectura_inmersiva", JSONObject(), "retencion_diferida")
        composeRule.setContent { MentiTheme { AdaptiveBankReader(item, "test", { _,_,_ -> true }) } }
        composeRule.onNodeWithText("Este repaso aún no está habilitado.").assertIsDisplayed()
        composeRule.onNodeWithText("Pregunta de prueba").assertDoesNotExist()
    }

    @Test fun authorizedDeferredDoesNotExposeStudyContent() {
        val item = activity("lectura_inmersiva", JSONObject().put("organizador_previo","PISTA PRIVADA"), "retencion_diferida")
        composeRule.setContent { MentiTheme { AdaptiveBankReader(item, "test", { _,_,_ -> true }, authorizedDeferred = true) } }
        composeRule.onNodeWithText("Pregunta de prueba").assertIsDisplayed()
        composeRule.onNodeWithText("PISTA PRIVADA").assertDoesNotExist()
        composeRule.onNodeWithText("NO MOSTRAR ANTES").assertDoesNotExist()
    }

    @Test fun preferenceSubmitsStableIdentityAndDoesNotLabelCorrectness() {
        val item = activity("juegos_educativos", JSONObject(), "preferencias_personales")
        val answers = mutableListOf<Triple<String,String,String>>()
        composeRule.setContent {
            MentiTheme { AdaptiveBankReader(item, "test", { id, version, option -> answers.add(Triple(id,version,option)); true }) }
        }
        composeRule.onNodeWithText("No hay una respuesta correcta o incorrecta.").assertIsDisplayed()
        composeRule.onNodeWithTag("bank_option_B").performScrollTo().performClick()
        composeRule.onNodeWithTag("bank_submit").performClick()
        composeRule.onNodeWithTag("bank_submit").assertIsNotEnabled()
        composeRule.runOnIdle { assertEquals(listOf(Triple("KIANI-DIAG-TEST-001","1.0.0","B")), answers) }
    }

    @Test fun hidingVisualLayerRemovesDetailsAndKeepsVoiceSpeed() {
        val item = activity("exploracion_visual", JSONObject("""{
            "elementos_visuales":[
                {"id_elemento":"a","etiqueta":"Agua","coordenadas_normalizadas":{"x":0.2,"y":0.6}},
                {"id_elemento":"b","etiqueta":"Vapor","descripcion_accesible":"Estado gaseoso","coordenadas_normalizadas":{"x":0.6,"y":0.2}}],
            "interacciones_disponibles":[{"id_interaccion":"layer","tipo_interaccion":"alternar_capa",
                "etiqueta_accion":"Capa superior","elementos_objetivo":["b"],"parametros_control":{"valor_inicial":true}}],
            "conexiones_y_relaciones":[{"origen_id":"a","destino_id":"b","descripcion_accesible":"El agua se evapora"}]
        }"""))
        composeRule.setContent { MentiTheme { AdaptiveBankReader(item, "visual", { _, _, _ -> true }) } }
        composeRule.onNodeWithText("Vapor").performScrollTo().performClick()
        composeRule.onNodeWithText("Estado gaseoso").assertExists()
        composeRule.onNodeWithText("El agua se evapora").assertExists()
        composeRule.onNodeWithTag("narration_speed").performScrollTo().performClick()
        composeRule.onNodeWithText("Capa superior").performScrollTo().performClick()
        composeRule.onNodeWithText("Estado gaseoso").assertDoesNotExist()
        composeRule.onNodeWithText("El agua se evapora").assertDoesNotExist()
        composeRule.onNodeWithTag("bank_open_question").performClick()
        composeRule.onNodeWithTag("narration_speed").assertTextEquals("1,15×")
    }

    @Test fun caseKeepsEvidenceIndependentAndSharesSpeedWithTheChallenge() {
        val item = activity("casos_practicos", JSONObject("""{
            "rol_estudiante":"representante","situacion":"Hay dos rutas.",
            "evidencias":[{"id":"A","texto":"Hay un cruce","origen":"Mapa"},{"id":"B","texto":"Hay obras"}],
            "tarea_previa":"Compara los riesgos."
        }"""))
        composeRule.setContent { MentiTheme { AdaptiveBankReader(item, "case", { _, _, _ -> true }) } }
        composeRule.onNodeWithText("Examinar evidencia A").performScrollTo().performClick()
        composeRule.onNodeWithText("Mapa").assertExists()
        composeRule.onNodeWithText("Hay obras").assertDoesNotExist()
        composeRule.onNodeWithTag("narration_speed").performScrollTo().performClick()
        composeRule.onNodeWithText("Cerrar evidencia A").performScrollTo().performClick()
        composeRule.onNodeWithText("Mapa").assertDoesNotExist()
        composeRule.onNodeWithTag("bank_open_question").performClick()
        composeRule.onNodeWithTag("narration_speed").assertTextEquals("1,15×")
    }

    @Test fun debateRevealsArgumentsAndEvidenceWithoutLosingSpeed() {
        val item = activity("debate_conversacion", JSONObject("""{
            "contexto_debate":{"escenario":"Consejo escolar","pregunta_central_debate":"¿Qué ruta elegimos?"},
            "personajes_debate":[{"id_personaje":"a","nombre":"Ana"},{"id_personaje":"b","nombre":"Leo"}],
            "intercambios_debate":[{"hablante_id":"a","contenido":"La corta."},{"hablante_id":"b","contenido":"La segura."}],
            "evidencias_y_escenarios":[{"tipo":"Mapa","enunciado":"Hay un cruce","fuente_o_condicion":"Plano municipal"}]
        }"""))
        composeRule.setContent { MentiTheme { AdaptiveBankReader(item, "debate", { _, _, _ -> true }) } }
        composeRule.onNodeWithText("La segura.").assertDoesNotExist()
        composeRule.onNodeWithTag("narration_speed").performScrollTo().performClick()
        composeRule.onNodeWithText("Ver siguiente argumento").performScrollTo().performClick()
        composeRule.onNodeWithText("La segura.").assertExists()
        composeRule.onNodeWithText("Contrastar evidencias").performScrollTo().performClick()
        composeRule.onNodeWithText("Plano municipal").assertExists()
        composeRule.onNodeWithText("Cerrar evidencias").performScrollTo().performClick()
        composeRule.onNodeWithText("Plano municipal").assertDoesNotExist()
        composeRule.onNodeWithTag("bank_open_question").performClick()
        composeRule.onNodeWithTag("narration_speed").assertTextEquals("1,15×")
        composeRule.onNodeWithText("NO MOSTRAR ANTES").assertDoesNotExist()
    }

    @Test fun readingKeepsSpeedWhenTurningPagesAndOpeningGlossary() {
        val item = activity("lectura_inmersiva", JSONObject("""{
            "secciones_lectura":[{"subtitulo":"Agua","texto_narrativo":"Llueve."},
                {"subtitulo":"Nubes","texto_narrativo":"Se forman gotas."}],
            "glosario_contextual":[{"termino":"Gota","definicion":"Porción pequeña de líquido."}]
        }"""))
        composeRule.setContent { MentiTheme { AdaptiveBankReader(item, "read", { _, _, _ -> true }) } }
        composeRule.onNodeWithTag("narration_speed").performScrollTo().performClick()
        composeRule.onNodeWithText("Siguiente").performScrollTo().performClick()
        composeRule.onNodeWithText("Se forman gotas.").assertExists()
        composeRule.onNodeWithText("Gota").assertDoesNotExist()
        composeRule.onNodeWithText("Abrir glosario").performScrollTo().performClick()
        composeRule.onNodeWithText("Gota").assertExists()
        composeRule.onNodeWithTag("narration_speed").assertTextEquals("1,15×")
        composeRule.onNodeWithText("NO MOSTRAR ANTES").assertDoesNotExist()
    }

    @Test fun sceneAndChallengeShareTheLibrarySpeed() {
        val body = JSONObject("""{"escenas":[{"inicio_segundos":0,"fin_segundos":6,
            "descripcion_visual":"Una nube","narracion":"El vapor se enfría."}]}""")
        val item = activity("audiovisual", body)
        val speed = androidx.compose.runtime.mutableStateOf(1.15f)
        composeRule.setContent {
            MentiTheme { AdaptiveBankReader(item, "test", { _, _, _ -> true }, narrationSpeed = speed) }
        }
        composeRule.onNodeWithTag("narration_speed").assertTextEquals("1,15×").performScrollTo().performClick()
        composeRule.onNodeWithText("Ir al reto").performClick()
        composeRule.onNodeWithTag("narration_speed").assertTextEquals("0,8×")
        composeRule.onNodeWithText("NO MOSTRAR ANTES").assertDoesNotExist()
        composeRule.runOnIdle { assertEquals(.8f, speed.value) }
    }

    @Test fun discreteSimulationChangesActualOutput() {
        val item = activity("simulacion", JSONObject("""
            {"supuestos_modelo":"Modelo de prueba","actividad_exploracion":"Cambia la masa.",
             "estado_inicial":"M2","controles":[{"id":"masa","etiqueta":"Masa","unidad":"kg","valores":[2,4]}],
             "estados":[{"id":"M2","entradas":{"masa":2},"salidas":{"aceleracion":12}},
                         {"id":"M4","entradas":{"masa":4},"salidas":{"aceleracion":6}}]}
        """.trimIndent()))
        composeRule.setContent { MentiTheme { AdaptiveBankReader(item, "test", { _,_,_ -> true }) } }
        composeRule.onNodeWithText("12").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("narration_speed").performScrollTo().performClick()
        composeRule.onNodeWithText("4").performScrollTo().performClick()
        composeRule.onNodeWithText("6").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("narration_speed").assertTextEquals("1,15×")
    }

    @Test fun orderedGameRequiresExactPracticeBeforeQuestion() {
        val item = activity("juegos_educativos", JSONObject("""
          {"contexto_juego":"Ordena las cartas.","rondas_practica":[
            {"id":"R1","modo":"order","consigna":"Orden correcto","cartas":[{"id":"x","texto":"Uno"},{"id":"y","texto":"Dos"}],
             "solucion_ids":["x","y"],"retroalimentacion":"Inténtalo de nuevo."}]}
        """.trimIndent()))
        composeRule.setContent { MentiTheme { AdaptiveBankReader(item, "test", { _,_,_ -> true }) } }
        composeRule.onNodeWithTag("bank_open_question").assertIsNotEnabled()
        composeRule.onNodeWithTag("narration_speed").performScrollTo().performClick()
        composeRule.onNodeWithText("Inténtalo de nuevo.").assertDoesNotExist()
        composeRule.onNodeWithText("Dos").performScrollTo().performClick()
        composeRule.onNodeWithText("Uno").performScrollTo().performClick()
        composeRule.onNodeWithText("Comprobar práctica").performScrollTo().performClick()
        composeRule.onNodeWithText("Inténtalo de nuevo.").assertExists()
        composeRule.onNodeWithTag("bank_open_question").assertIsNotEnabled()
        composeRule.onNodeWithText("Reordenar").performScrollTo().performClick()
        composeRule.onNodeWithText("Inténtalo de nuevo.").assertDoesNotExist()
        composeRule.onNodeWithText("Uno").performScrollTo().performClick()
        composeRule.onNodeWithText("Dos").performScrollTo().performClick()
        composeRule.onNodeWithText("Comprobar práctica").performScrollTo().performClick()
        composeRule.onNodeWithText("¡Práctica terminada!").assertIsDisplayed()
        composeRule.onNodeWithTag("bank_open_question").performClick()
        composeRule.onNodeWithTag("narration_speed").assertTextEquals("1,15×")
        composeRule.onNodeWithText("Pregunta de prueba").assertIsDisplayed()
    }
}

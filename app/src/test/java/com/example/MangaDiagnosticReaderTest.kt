package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.ui.components.*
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
class MangaDiagnosticReaderTest {
    @get:Rule val composeRule = createComposeRule()

    private fun fixture() = JSONObject("""
        {
          "id":"KIANI-DIAG-MNG-001", "version":"1.0.0",
          "formato":"manga_narrativa", "dimension_evaluada":"comprension",
          "tipo_evaluacion":"inmediata", "instrucciones":"Lee sin prisa.",
          "contenido_educativo":{
            "titulo":"Episodio de prueba",
            "personajes":[{"id_personaje":"MATEO","nombre":"Mateo"}],
            "vinetas":[
              {"numero_vineta":1,"descripcion_visual":"Escena inicial","accion":"Mateo observa",
               "narracion":null,"dialogos":[{"personaje_id":"MATEO","tipo_globo":"habla","texto":"Veamos el ejemplo."}],
               "onomatopeyas":[]},
              {"numero_vineta":2,"descripcion_visual":"Escena final","accion":"Mateo reflexiona",
               "narracion":"Fin del episodio","dialogos":[],"onomatopeyas":[]}
            ]
          },
          "pregunta":{"enunciado":"¿Qué observaste?","contexto_pregunta":"Elige una opción."},
          "opciones":[{"id":"A","texto":"Primera"},{"id":"B","texto":"Segunda"},{"id":"C","texto":"Tercera"}],
          "respuesta_correcta":"B", "explicacion":"NO MOSTRAR ANTES DE RESPONDER",
          "rubrica":{"criterios_evaluacion":{"B":{"puntaje":1}}}
        }
    """.trimIndent())

    @Test fun mapsNarrativeAndOnlyPresentationFields() {
        val item = MangaBankPresentation.fromActivity(fixture())
        assertEquals("Mateo", item.panels.first().dialogues.first().speaker)
        assertEquals("KIANI-DIAG-MNG-001/1.0.0/panel-1", item.panels.first().imageKey)
        assertEquals(listOf("A","B","C"), item.options.map { it.id })
        assertFalse(item.toString().contains("NO MOSTRAR"))
        assertEquals(MangaPhase.LEARN_THEN_QUESTION, item.phase)
    }

    @Test fun deferredRetrievalRequiresEligibilityAndNeverCarriesPanels() {
        val json = fixture().put("dimension_evaluada","retencion_diferida").put("tipo_evaluacion","diferida")
        assertThrows(IllegalArgumentException::class.java) { MangaBankPresentation.fromActivity(json) }
        val item = MangaBankPresentation.fromActivity(json, authorizedDeferredRetrieval = true)
        assertEquals(MangaPhase.QUESTION_ONLY, item.phase)
        assertTrue(item.panels.isEmpty())
        assertFalse(item.instructions.contains("Lee sin prisa."))
    }

    @Test fun readerNavigatesAndConfirmsStableOptionIdOnlyOnce() {
        val item = MangaBankPresentation.fromActivity(fixture())
        val selected = mutableListOf<String>()
        composeRule.setContent {
            MentiTheme {
                MangaDiagnosticReader(content = item, sessionId = "test-session", onSubmit = { selected.add(it); true })
            }
        }
        composeRule.onNodeWithTag("manga_panel_1").assertIsDisplayed()
        composeRule.onNodeWithTag("manga_previous").assertIsNotEnabled()
        composeRule.onNodeWithTag("manga_next").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("manga_panel_2").assertIsDisplayed()
        composeRule.onNodeWithTag("manga_next").performClick()
        composeRule.onNodeWithTag("manga_option_B").performScrollTo().performClick()
        composeRule.onNodeWithTag("manga_submit").performClick()
        composeRule.onNodeWithTag("manga_submit").assertIsNotEnabled()
        composeRule.runOnIdle { assertEquals(listOf("B"), selected) }
    }

    @Test fun preferenceIsNotPresentedAsCorrectOrIncorrect() {
        val item = MangaBankPresentation.fromActivity(fixture().put("dimension_evaluada","preferencias_personales"))
        assertTrue(item.isPreference)
        composeRule.setContent {
            MentiTheme {
                MangaDiagnosticReader(item, "preference-session", { true })
            }
        }
        composeRule.onNodeWithTag("manga_next").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("manga_next").performClick()
        composeRule.onNodeWithText("No hay una respuesta correcta o incorrecta.").assertIsDisplayed()
    }
}

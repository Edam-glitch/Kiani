package com.example.ui.components

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test

@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [36])
class SimulationSpeechTest {
    @Test fun readsOnlyActiveInputsAndTheirOutputs() {
        val controls = listOf(JSONObject("""{"id":"m","etiqueta":"Masa","unidad":"kg","valores":[2,4]}"""))
        fun read(mass: Int, result: String) = simulationSpeech("", "Cambia la masa.", controls,
            JSONObject().put("m", mass), listOf("aceleración_media" to result))
        assertEquals("Cambia la masa. Masa: 2 kg. Resultado del modelo. aceleración media: 12.", read(2, "12"))
        assertEquals("Cambia la masa. Masa: 4 kg. Resultado del modelo. aceleración media: 6.", read(4, "6"))
    }
}

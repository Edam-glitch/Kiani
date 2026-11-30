package com.example.domain.education

import android.util.JsonReader
import android.util.JsonToken
import java.io.StringReader

/** A private draft may choose two settings of an approved model. The model computes all outcomes. */
internal data class LabComparison(val first: List<Int>, val second: List<Int>) {
    companion object {
        fun parse(text: String, lab: ScienceLab): LabComparison? {
            if (text.length !in 1..640) return null
            return runCatching {
                JsonReader(StringReader(text)).use { reader ->
                    reader.isLenient = false
                    require(reader.peek() == JsonToken.BEGIN_OBJECT)
                    reader.beginObject()
                    var version = 0
                    var model = ""
                    var first: List<Int>? = null
                    var second: List<Int>? = null
                    val fields = mutableSetOf<String>()
                    while (reader.hasNext()) {
                        val field = reader.nextName()
                        require(fields.add(field))
                        when (field) {
                            "version" -> version = reader.exactInt()
                            "model" -> {
                                require(reader.peek() == JsonToken.STRING)
                                model = reader.nextString()
                            }
                            "a" -> first = reader.settings(lab)
                            "b" -> second = reader.settings(lab)
                            else -> error("Campo no permitido")
                        }
                    }
                    reader.endObject()
                    require(reader.peek() == JsonToken.END_DOCUMENT && version == 1 && model == lab.name)
                    val a = requireNotNull(first)
                    val b = requireNotNull(second)
                    require(a.zip(b).count { (initial, comparison) -> initial != comparison } == 1)
                    LabComparison(a, b)
                }
            }.getOrNull()
        }

        private fun JsonReader.exactInt(): Int {
            require(peek() == JsonToken.NUMBER)
            return nextString().toInt()
        }

        private fun JsonReader.settings(lab: ScienceLab): List<Int> {
            beginArray()
            val values = lab.variables.map { variable ->
                exactInt().also { require(it in variable.values.indices) }
            }
            require(!hasNext())
            endArray()
            return values
        }
    }
}

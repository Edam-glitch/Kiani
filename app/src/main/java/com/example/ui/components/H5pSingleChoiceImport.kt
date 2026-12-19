package com.example.ui.components

import org.json.JSONObject
import androidx.core.text.HtmlCompat

/**
 * Restricted H5P.MultiChoice 1.16 data adapter. No JavaScript, remote assets,
 * xAPI score, package execution or Firestore writes. Only trusted authoring
 * content with one correct answer can enter the native quiz pipeline.
 */
internal object H5pSingleChoiceImport {
    data class Question(val prompt: String, val options: List<String>, val correctAnswer: String, val randomize: Boolean)

    fun parse(library: String, content: String): Question {
        require(library == "H5P.MultiChoice 1.16") { "Unsupported H5P library." }
        require(content.length <= 24000)
        val root = JSONObject(content)
        val media = root.optJSONObject("media")
        require(media == null || media.optJSONObject("type") == null) { "Media requires a separate approved importer." }
        val behaviour = root.optJSONObject("behaviour")
        require(behaviour?.optString("type", "auto") in listOf(null, "auto", "single"))
        val answers = root.getJSONArray("answers")
        require(answers.length() in 2..6)
        val rows = (0 until answers.length()).map { index ->
            val answer = answers.getJSONObject(index)
            plain(answer.getString("text"), 240) to answer.getBoolean("correct")
        }
        require(rows.map { it.first.lowercase(java.util.Locale.ROOT) }.distinct().size == rows.size)
        require(rows.count { it.second } == 1)
        return Question(
            prompt = plain(root.getString("question"), 1200),
            options = rows.map { it.first },
            correctAnswer = rows.single { it.second }.first,
            randomize = behaviour?.optBoolean("randomAnswers", true) ?: true
        )
    }

    private fun plain(value: String, limit: Int): String {
        // Reject tags with attributes, URLs, images, script or other unsupported
        // markup instead of silently dropping educational meaning.
        require(value.length <= limit*4)
        val unsupported = Regex("<[^>]*>").findAll(value).any {
            !it.value.matches(Regex("</?(p|strong|em|b|i|br)\\s*/?>", RegexOption.IGNORE_CASE))
        }
        require(!unsupported)
        val text = HtmlCompat.fromHtml(value, HtmlCompat.FROM_HTML_MODE_COMPACT).toString().trim()
        require(text.isNotBlank() && text.length <= limit)
        return text
    }
}

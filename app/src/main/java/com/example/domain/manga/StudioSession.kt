package com.example.domain.manga

import com.bladecoder.ink.runtime.Story

internal data class StudioProgress(
    val route: List<String>, val cursor: Int, val answers: Map<String, String>,
    val assessmentIndex: Int = -1, val mode: StudioMode = StudioMode.GUIDED,
    val paper: Boolean = false, val fontScale: Float = 1f, val rtl: Boolean = false,
    val reducedMotion: Boolean = false, val economyArt: Boolean = false,
)

/** Ink owns branching. The persisted route is replayed through Ink before it is trusted. */
internal class StudioSession(private val chapter: StudioChapter, source: String, saved: StudioProgress?) {
    private val ink = Story(source)
    var progress: StudioProgress
        private set
    val panel get() = chapter.byId.getValue(progress.route[progress.cursor])

    init {
        require(readPanel() == chapter.start) { "Inicio de Ink incompatible" }
        if (saved != null) {
            require(saved.route.isNotEmpty() && saved.route.size <= chapter.panels.size &&
                saved.route.first() == chapter.start && saved.cursor in saved.route.indices)
            saved.route.zipWithNext().forEach { (from, to) ->
                val previous = chapter.byId.getValue(from)
                val choice = previous.choices.indexOfFirst { it.target == to }
                if (choice >= 0) choose(previous, choice)
                else require(previous.next == to)
                require(readPanel() == to) { "El guardado no coincide con Ink" }
            }
            val answered = saved.answers.all { (id, selected) ->
                chapter.questions[id]?.options?.any { it.id == selected } == true
            }
            require(answered && saved.assessmentIndex in -1..chapter.assessment.size)
            val tail = chapter.byId.getValue(saved.route.last())
            val isEnding = tail.next == null && tail.choices.isEmpty()
            require(saved.assessmentIndex < 0 || isEnding)
            val active = saved.route.mapNotNull { chapter.byId.getValue(it).question?.id }.toSet()
            val assessmentIds = if (saved.assessmentIndex < 0) emptySet() else
                chapter.assessment.take(saved.assessmentIndex + 1).map { it.id }.toSet()
            require(saved.answers.keys.all { it in active || it in assessmentIds })
            require(chapter.assessment.take(saved.assessmentIndex.coerceAtLeast(0)).all { it.id in saved.answers })
        }
        progress = saved ?: StudioProgress(listOf(chapter.start), 0, emptyMap())
    }

    fun jump(index: Int) {
        if (progress.assessmentIndex < 0 && index in progress.route.indices) progress = progress.copy(cursor = index)
    }

    fun advance(choiceId: String? = null) {
        if (progress.assessmentIndex >= 0 || panel.question?.id?.let { it !in progress.answers } == true) return
        if (progress.cursor < progress.route.lastIndex) {
            if (choiceId == null) jump(progress.cursor + 1)
            return
        }
        val active = panel
        val target = if (active.choices.isNotEmpty()) {
            val index = active.choices.indexOfFirst { it.id == choiceId }
            if (index < 0) return
            choose(active, index)
            active.choices[index].target
        } else {
            if (choiceId != null) return
            active.next
        }
        if (target == null) {
            require(!ink.canContinue() && ink.currentChoices.isEmpty()) { "Cierre de Ink incompatible" }
            progress = progress.copy(assessmentIndex = 0)
        } else {
            require(readPanel() == target) { "Escena de Ink incompatible" }
            progress = progress.copy(route = progress.route + target, cursor = progress.cursor + 1)
        }
    }

    fun answer(id: String, option: String) {
        val question = if (progress.assessmentIndex < 0) panel.question
            else chapter.assessment.getOrNull(progress.assessmentIndex)
        if (question?.id != id || id in progress.answers || question.options.none { it.id == option }) return
        progress = progress.copy(answers = progress.answers + (id to option))
    }

    fun nextQuestion() {
        val question = chapter.assessment.getOrNull(progress.assessmentIndex) ?: return
        if (question.id in progress.answers) progress = progress.copy(assessmentIndex = progress.assessmentIndex + 1)
    }

    fun preferences(update: (StudioProgress) -> StudioProgress) {
        val next = update(progress)
        progress = progress.copy(mode = next.mode, paper = next.paper, rtl = next.rtl,
            reducedMotion = next.reducedMotion, fontScale = next.fontScale.coerceIn(.85f, 1.5f),
            economyArt = next.economyArt)
    }

    private fun choose(panel: StudioPanel, index: Int) {
        require(!ink.canContinue() && ink.currentChoices.map { it.text.trim() } == panel.choices.map { it.label }) {
            "Opciones de Ink incompatibles"
        }
        ink.chooseChoiceIndex(index)
    }

    private fun readPanel(): String {
        require(ink.canContinue()) { "Secuencia de Ink agotada" }
        val line = ink.Continue().trim()
        require(line.startsWith("PANEL ") && line.removePrefix("PANEL ") in chapter.byId) { "Viñeta de Ink inválida" }
        return line.removePrefix("PANEL ")
    }
}

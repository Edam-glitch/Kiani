package com.example.ui.components

import com.example.domain.pedagogy.PracticeCourse

/** Local arcade access is based on milestones, never screen time or spending. */
internal object MochiArcade {
    enum class Game(val title: String, val description: String, val unlockText: String) {
        MEMORY("Parejas de Mochi", "Encuentra las parejas y ejercita tu memoria.", "Disponible desde el inicio"),
        PATTERN("Laboratorio de patrones", "Descubre la regla de cada secuencia.", "3 clases completadas o nivel 3"),
        LOGIC("Misión ingenio", "Resuelve pequeñas situaciones con lógica.", "8 clases completadas o nivel 5"),
        COLOR_SORT("Taller cromático", "Clasifica pigmentos y completa los tubos de color.", "2 clases completadas o nivel 2"),
        EXPEDITION("Expedición de Mochi", "Explora mapas, recoge estrellas y protege tus tres corazones.", "5 clases completadas o nivel 4")
    }

    fun gameReason(game: Game, missed: List<Int>): String {
        val context = when {
            3 in missed -> "Puedes hacer una pausa antes de revisar tu respuesta al reto 3."
            missed.isNotEmpty() -> "Antes de volver al reto ${missed.first()}, puedes hacer una pausa."
            else -> "Completaste todos los retos con acierto."
        }
        return "$context ${game.title}. ${game.description} Jugar es opcional y no cambia tu nota."
    }

    fun practiceGame(course: PracticeCourse, lessons: Long, level: Long, missed: List<Int> = emptyList()): Game? {
        val game = when (course) {
            PracticeCourse.READING -> if (lessons >= 1 || level >= 2) Game.MEMORY else return null
            PracticeCourse.WATER -> if (unlocked(Game.EXPEDITION, lessons, level)) Game.EXPEDITION else Game.COLOR_SORT
            PracticeCourse.EQUATIONS, PracticeCourse.PERCENTAGE -> Game.PATTERN
            PracticeCourse.PROBLEM_SOLVING -> Game.LOGIC
            PracticeCourse.BUDGET, PracticeCourse.SAVINGS, PracticeCourse.FIRST_AID,
            PracticeCourse.DIGITAL_SAFETY, PracticeCourse.CITIZENSHIP -> when {
                missed.isEmpty() -> return null
                3 in missed && unlocked(Game.LOGIC, lessons, level) -> Game.LOGIC
                course in listOf(PracticeCourse.BUDGET, PracticeCourse.SAVINGS) &&
                    unlocked(Game.PATTERN, lessons, level) -> Game.PATTERN
                else -> Game.MEMORY
            }
        }
        return game.takeIf { unlocked(it, lessons, level) }
    }

    fun unlocked(game: Game, lessons: Long, level: Long): Boolean = when (game) {
        Game.MEMORY -> true
        Game.COLOR_SORT -> lessons >= 2 || level >= 2
        Game.EXPEDITION -> lessons >= 5 || level >= 4
        Game.PATTERN -> lessons >= 3 || level >= 3
        Game.LOGIC -> lessons >= 8 || level >= 5
    }

    data class Challenge(val prompt: String, val options: List<String>, val answer: Int, val explanation: String)
    fun challenges(game: Game): List<Challenge> = when (game) {
        Game.PATTERN -> listOf(
            Challenge("2, 4, 8, 16, …", listOf("20", "24", "32"), 2, "Cada número es el doble del anterior."),
            Challenge("1, 4, 9, 16, …", listOf("25", "20", "32"), 0, "Son los cuadrados de 1, 2, 3, 4 y 5."),
            Challenge("▲ ● ● ▲ ● ● ▲ …", listOf("▲", "●", "■"), 1, "Se repite un triángulo seguido de dos círculos.")
        )
        Game.LOGIC -> listOf(
            Challenge("Mochi tiene tres cajas: roja, azul y verde. La fruta no está en la roja ni en la verde. ¿Dónde está?", listOf("Roja", "Azul", "Verde"), 1, "Al descartar dos cajas, queda la azul."),
            Challenge("Hay cuatro mesas. En cada una caben tres personas. Llegan diez personas. ¿Cuántas sillas quedan libres?", listOf("2", "3", "4"), 0, "Hay doce lugares y se ocupan diez."),
            Challenge("Ana llega antes que Luis. Luis llega antes que Sol. ¿Quién llega al final?", listOf("Ana", "Luis", "Sol"), 2, "El orden es Ana, Luis, Sol.")
        )
        Game.MEMORY, Game.COLOR_SORT, Game.EXPEDITION -> emptyList()
    }

    fun deck(): List<Int> = (0..5).flatMap { listOf(it, it) }.shuffled()
}

internal data class MemoryRun(
    val deck: List<Int> = MochiArcade.deck(),
    val first: Int = -1,
    val second: Int = -1,
    val matched: Set<Int> = emptySet()
) {
    val started get() = first >= 0 || matched.isNotEmpty()

    fun reveal(index: Int): MemoryRun = when {
        index !in deck.indices || index in matched || index == first || second >= 0 -> this
        first < 0 -> copy(first = index)
        deck[first] == deck[index] -> copy(first = -1, matched = matched + first + index)
        else -> copy(second = index)
    }

    fun hide() = copy(first = -1, second = -1)
    fun save() = (deck + first + second + matched).toIntArray()

    companion object {
        fun restore(data: IntArray): MemoryRun? {
            if (data.size !in 14..26) return null
            val deck = data.take(12)
            if (!(0..5).all { symbol -> deck.count { it == symbol } == 2 }) return null
            val first = data[12]
            val second = data[13]
            val matched = data.drop(14).toSet()
            if (matched.size != data.size - 14 || matched.any { it !in deck.indices }) return null
            if (matched.groupingBy { deck[it] }.eachCount().values.any { it != 2 }) return null
            if (first !in -1..11 || second !in -1..11 || first in matched || second in matched) return null
            if (second >= 0 && (first < 0 || deck[first] == deck[second])) return null
            return MemoryRun(deck, first, second, matched)
        }
    }
}

internal data class ReasoningRun(
    val answers: List<Int> = emptyList(),
    val selected: Int = -1,
    val checked: Boolean = false
) {
    val started get() = answers.isNotEmpty() || selected >= 0

    fun resumeLabel(game: MochiArcade.Game): String? {
        val total = MochiArcade.challenges(game).size
        if (!started || total == 0) return null
        if (answers.size == total) return "Ver resultado de ${game.title}"
        val detail = if (checked) "explicación del reto" else "reto"
        return "Reanudar ${game.title} · $detail ${answers.size + 1} de $total"
    }

    fun advance() = when {
        selected < 0 -> this
        checked -> ReasoningRun(answers + selected)
        else -> copy(checked = true)
    }

    fun score(questions: List<MochiArcade.Challenge>) =
        answers.indices.count { answers[it] == questions[it].answer }

    fun save() = (listOf(selected, if (checked) 1 else 0) + answers).toIntArray()

    companion object {
        fun restore(game: MochiArcade.Game, data: IntArray): ReasoningRun? {
            val questions = MochiArcade.challenges(game)
            if (questions.isEmpty() || data.size !in 2..(questions.size + 2) || data[1] !in 0..1) return null
            val answers = data.drop(2)
            if (answers.indices.any { answers[it] !in questions[it].options.indices }) return null
            val selected = data[0]
            if (selected == -1 && data[1] == 1) return null
            if (selected != -1 && questions.getOrNull(answers.size)?.options?.getOrNull(selected) == null) return null
            return ReasoningRun(answers, selected, data[1] == 1)
        }
    }
}

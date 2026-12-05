package com.example.ui.components

import com.example.data.model.EvaluationRecord
import com.example.data.model.EvaluationType
import com.example.data.model.LearningTopic
import com.example.data.model.StudentProfile
import com.example.domain.pedagogy.AdaptivePedagogyEngine
import com.example.domain.pedagogy.LocalStudentProfile
import com.example.domain.pedagogy.PedagogicalStrategy
import com.example.domain.pedagogy.PedagogicalStrategy.*
import com.example.domain.pedagogy.PracticeCourse

internal fun recommendedLocalStrategy(profile: LocalStudentProfile, lessonId: String, now: Long): PedagogicalStrategy {
    val catalog = OfflineLearningLibrary.cards.map { Triple(it.id, it.title, it.area) } +
        PracticeCourse.entries.map { Triple(it.id, it.title, it.subject) }
    val topics = catalog.associate { (id, title, subject) ->
        val result = profile.progress[id]
        id to LearningTopic(id = id, title = title, subject = subject,
            attemptsCount = if (result == null) 0L else 1L,
            averageGrade = result?.let { 5.0 * it.correct / it.total } ?: 0.0)
    }
    val evidence = profile.progress.mapNotNull { (id, result) ->
        val topic = topics[id] ?: return@mapNotNull null
        EvaluationRecord(topicId = id, subject = topic.subject, strategyUsed = result.strategy.key,
            grade = 5.0 * result.correct / result.total, correctCount = result.correct.toLong(), totalCount = result.total.toLong())
    }
    val type = if (profile.progress[lessonId]?.let { it.nextReviewAt <= now } == true)
        EvaluationType.REPASO_ESPACIADO else EvaluationType.QUIZ_LECCION
    return AdaptivePedagogyEngine().buildInstructionalPlan(
        StudentProfile(grade = profile.level), topics.getValue(lessonId), type, evidence, topics
    ).primaryStrategy
}

internal val PedagogicalStrategy.exploreBeforeReading: Boolean get() = when (this) {
    CONSTRUCTIVISMO, APRENDIZAJE_PROBLEMAS, KOLB_EXPERIENCIAL, METODO_SOCRATICO,
    RECUPERACION_ACTIVA, REPETICION_ESPACIADA -> true
    else -> false
}

internal fun PedagogicalStrategy.localTask(lesson: OfflineLearningLibrary.Lesson): String = when (this) {
    CONSTRUCTIVISMO -> "Observa el caso y propone una regla que lo explique. Después compárala con el concepto de la clase.\n\n${lesson.example}"
    CONDUCTISMO -> "Resuelve un reto a la vez. Después de comprobar tu respuesta, usa la explicación para ajustar tu siguiente intento."
    COGNITIVISMO -> "Organiza el concepto, el ejemplo y su explicación en tres recuadros. Une con flechas los elementos que se relacionen."
    AUSUBEL_SIGNIFICATIVO -> "Recuerda una situación que se parezca al ejemplo. Identifica qué parte del concepto ya conocías y qué parte es nueva."
    VYGOTSKY_SOCIOCULTURAL -> "Explica a otra persona cómo resolverías el primer reto, o hazlo en voz baja. Usa el ejemplo como pista al comienzo y prueba el último reto sin esa ayuda."
    KOLB_EXPERIENCIAL -> "Imagina que estás en la situación del ejemplo. Predice qué ocurriría, explica tu predicción y adapta tu idea al primer reto.\n\n${lesson.example}"
    METODO_SOCRATICO -> "Propón una respuesta y pregúntate qué tendría que ser cierto para que funcionara. Busca un contraejemplo antes de leer.\n\n${lesson.questions.first().prompt}"
    APRENDIZAJE_PROBLEMAS -> "Identifica qué necesitas saber para resolver el problema. Piensa en dos soluciones posibles y elige la que puedas justificar.\n\n${lesson.questions.first().prompt}"
    APRENDIZAJE_PROYECTOS -> "Prepara una tarjeta para enseñar este tema. Escribe una regla, crea un ejemplo propio y comprueba que la tarjeta ayude a resolver los retos."
    GAMIFICACION -> "Completa los retos de la misión. Cada respuesta comprobada llena un tramo del recorrido. Si aciertas todos, desbloqueas el logro de dominio local."
    REPETICION_ESPACIADA -> "Recuerda lo aprendido desde la sesión anterior. Empieza por esta pregunta y compara tu explicación con la clase.\n\n${lesson.questions.first().prompt}"
    RECUPERACION_ACTIVA -> "Responde de memoria antes de volver a leer. Después identifica qué parte recordaste y cuál necesitas recuperar.\n\n${lesson.questions.first().prompt}"
    METACOGNICION -> "Antes de responder, decide cómo comprobarás que tu razonamiento funciona. Al final, identifica qué cambiarías en tu próximo intento."
    APRENDIZAJE_DOMINIO -> "Practica el concepto clave. Si alguna respuesta falla, vuelve a su explicación y repite; se guardará tu mejor resultado."
    CARGA_COGNITIVA -> "Avanza en bloques cortos. Lee primero una idea, luego mira su ejemplo y por último resuelve un solo reto a la vez."
}

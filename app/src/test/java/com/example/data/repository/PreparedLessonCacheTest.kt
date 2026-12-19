package com.example.data.repository

import com.example.data.model.ActivityKind
import com.example.data.model.EvaluationType
import com.example.data.model.GeneratedLesson
import com.example.data.model.LessonActivity
import org.junit.Assert.*
import org.junit.Test

class PreparedLessonCacheTest {
    private fun lesson() = GeneratedLesson(
        topicId = "test", topicTitle = "Agua", lessonIndex = 0, lessonTitle = "El ciclo",
        evaluationType = EvaluationType.QUIZ_LECCION, approachUsed = "experiencial",
        strategyUsed = "kolb_experiencial", estimatedMinutes = 4,
        microIntroTitle = "Evaporación", microIntroBody = "El agua pasa a vapor.",
        colombianExample = "Un charco se seca.", petEncouragement = "¡Vamos!",
        activities = listOf(LessonActivity(id = "1", kind = ActivityKind.MULTIPLE_CHOICE,
            prompt = "¿Qué se forma?", contextCard = "", options = listOf("Vapor","Hielo"),
            correctAnswer = "Vapor", hint = "", explanation = "", alternativeExample = ""))
    )

    @Test fun onlyOneExactPreviewAndExpiry() {
        var time = 100L
        val cache = PreparedLessonCache(now = { time }, ttlMs = 50L)
        val lesson = lesson()
        cache.put("a", lesson)
        assertEquals(lesson, cache.get("a"))
        time = 150
        assertNull(cache.get("a"))
        cache.put("a", lesson)
        assertNull(cache.get("b"))
        assertNull(cache.get("a"))
    }

    @Test fun openingActivitiesClearsPreviewAndOversizedContentIsNotRetained() {
        val cache = PreparedLessonCache(now = { 100L })
        val lesson = lesson()
        cache.put("a", lesson)
        cache.clear()
        assertNull(cache.get("a"))
        cache.put("b", lesson.copy(microIntroBody = "a".repeat(33_000)))
        assertNull(cache.get("b"))
    }

    @Test fun keysAreScopedAndUnambiguous() {
        assertNotEquals(PreparedLessonCache.key("ab", "c"), PreparedLessonCache.key("a", "bc"))
        assertNotEquals(PreparedLessonCache.key("user-a", "topic"), PreparedLessonCache.key("user-b", "topic"))
        assertEquals(PreparedLessonCache.key("a", "b"), PreparedLessonCache.key("a", "b"))
    }
}

package com.example.domain.pedagogy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class KaleVerifiedEvidenceSnapshotTest {
    private val last = KaleVerifiedEvidenceSnapshot("ana", "verified_first_aid", 0, 3)
    private val older = last.copy(topicId = "verified_water", correct = 3)
    private fun latest(vararg attempts: KaleVerifiedEvidenceSnapshot, owner: String = "ana") =
        KaleVerifiedEvidenceSnapshot.latest(owner, attempts.asSequence(), setOf("first_aid", "water"))

    @Test fun homeReproducesTheCompletedPracticeForAllStoredStrategies() {
        val course = PracticeCourse.FIRST_AID
        for (method in KaleMethod.entries) for (score in 0..3) {
            val attempt = last.copy(correct = score.toLong(), strategyKey = method.strategy.key)
            assertEquals(MochiAssessment.summarize(score, 3, method).guidanceFor(course),
                attempt.guidanceFor("ana", course))
        }
    }

    @Test fun noAdviceForMissingStrategyWrongOwnerWrongCourseOrInvalidScore() {
        val attempt = last.copy(strategyKey = KaleMethod.DOMINIO.strategy.key)
        assertNull(last.guidanceFor("ana", PracticeCourse.FIRST_AID))
        assertNull(attempt.guidanceFor("otra", PracticeCourse.FIRST_AID))
        assertNull(attempt.guidanceFor("ana", PracticeCourse.WATER))
        assertNull(attempt.copy(correct = 4).guidanceFor("ana", PracticeCourse.FIRST_AID))
    }

    @Test fun newestValidAttemptWinsEvenWithZeroCorrect() {
        assertEquals(last, latest(last, older))
        assertEquals(older, latest(older, last))
    }

    @Test fun skipsInvalidOrForeignRecords() {
        assertEquals(older, latest(last.copy(userId = "otra"), last.copy(topicId = "water"),
            last.copy(topicId = "verified_unknown"), last.copy(correct = -1), last.copy(correct = 4),
            last.copy(total = 0), last.copy(total = 21), older))
    }

    @Test fun noResultForAbsentOrUnidentifiedProfile() {
        assertNull(latest())
        assertNull(latest(last.copy(userId = ""), owner = ""))
        assertNull(latest(last, owner = "otra"))
    }

    @Test fun privatePracticeNeverCountsAsAnAcademicGrade() {
        assertEquals(false, last.isAcademicFor("ana"))
        assertEquals(false, last.copy(topicId = "verified_unknown").isAcademicFor("ana"))
        val lesson = last.copy(topicId = "lesson")
        assertEquals(true, lesson.isAcademicFor("ana"))
        assertEquals(false, lesson.isAcademicFor("otra"))
    }

    @Test fun progressCountsOnlyValidAttemptsAndKeepsLatestScorePerCourse() {
        val progress = KaleVerifiedEvidenceSnapshot.progress("ana",
            sequenceOf(last, older, last.copy(correct = 3), older.copy(total = 0),
                older.copy(userId = "otra"), older.copy(topicId = "lesson")),
            setOf("first_aid", "water"))
        assertEquals(listOf("first_aid", "water"), progress.keys.toList())
        assertEquals(last, progress.getValue("first_aid").latest)
        assertEquals(2, progress.getValue("first_aid").attempts)
        assertEquals(1, progress.getValue("water").attempts)
    }

    @Test fun reviewUsesLatestPerCourseAndComparesFractionsWithoutRepeatingPerfectResults() {
        val water = older.copy(correct = 2, total = 6)
        val aid = last.copy(correct = 1, total = 2)
        fun review(vararg rows: KaleVerifiedEvidenceSnapshot) =
            KaleVerifiedEvidenceSnapshot.nextReview("ana", rows.toList())
        assertEquals(KaleVerifiedEvidenceSnapshot.Review(PracticeCourse.WATER, 2, 6), review(aid, water, last))
        assertEquals(PracticeCourse.FIRST_AID, review(aid, older, water)?.course)
        assertNull(review(older, water, last.copy(correct = 3), last))
        assertEquals(PracticeCourse.WATER, review(water, last.copy(correct = 1))?.course)
    }

    @Test fun reviewIgnoresOtherProfilesUnknownCoursesAndInvalidScores() {
        val rows = listOf(last.copy(userId = "otro"), last.copy(topicId = "verified_unknown"),
            last.copy(total = 0), last.copy(topicId = "first_aid"))
        assertNull(KaleVerifiedEvidenceSnapshot.nextReview("ana", rows))
        assertNull(KaleVerifiedEvidenceSnapshot.nextReview("", listOf(last)))
    }

    @Test fun reviewCarriesAdviceFromTheSelectedAttemptOnly() {
        val attempt = last.copy(strategyKey = KaleMethod.DOMINIO.strategy.key)
        val review = requireNotNull(KaleVerifiedEvidenceSnapshot.nextReview("ana", listOf(older, attempt)))
        assertEquals(MochiAssessment.summarize(0, 3, KaleMethod.DOMINIO).guidanceFor(PracticeCourse.FIRST_AID),
            review.guidance)
        assertNull(KaleVerifiedEvidenceSnapshot.nextReview("ana", listOf(last))?.guidance)
    }

    @Test fun homeKeepsRecentAndSuggestsOnlyADifferentPendingCourse() {
        fun home(vararg rows: KaleVerifiedEvidenceSnapshot) =
            KaleVerifiedEvidenceSnapshot.homePractice("ana", rows.asSequence())
        val summary = requireNotNull(home(last.copy(userId = "otro"), older, last))
        assertEquals(older, summary.recent)
        assertEquals(PracticeCourse.FIRST_AID, summary.additionalReview?.course)
        assertNull(home(last, older)?.additionalReview)
        assertNull(home(older, last.copy(correct = 3), last)?.additionalReview)
        assertNull(home(last.copy(userId = "otro")))
    }

    @Test fun comparisonUsesOnlyThePreviousValidAttemptOnThisCourseAndProfile() {
        val perfect = last.copy(correct = 2, total = 2)
        val prior = last.copy(correct = 1)
        val rows = sequenceOf(perfect, older, last.copy(userId = "otro"), last.copy(total = 0), prior, last)
        val home = requireNotNull(KaleVerifiedEvidenceSnapshot.homePractice("ana", rows))
        assertEquals(perfect, home.recent)
        assertEquals(prior, home.previous)
        assertNull(home.additionalReview)
        assertNull(KaleVerifiedEvidenceSnapshot.homePractice("ana", sequenceOf(perfect, older))?.previous)
    }
}

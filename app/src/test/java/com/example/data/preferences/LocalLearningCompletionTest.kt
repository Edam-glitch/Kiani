package com.example.data.preferences

import org.junit.Assert.*
import org.junit.Test
import com.example.ui.components.OfflineLearningLibrary

class LocalLearningCompletionTest {
    @Test fun fullPracticeAndReviewHaveDistinctRewards() {
        val id = "fractions"
        val count = requireNotNull(OfflineLearningLibrary.open(id)).questions.size
        val initial = GuestProgress()
        val first = initial.finishPractice(id,count,count,false,false,20000)
        assertEquals(65,first.koins)
        assertEquals(count,first.lessonEvidence.getValue(id).bestIndependent)
        val reviewed = first.finishPractice(id,count,count,false,false,20000)
        assertEquals(90,reviewed.koins)
        assertEquals(reviewed.koins,reviewed.finishPractice(id,count,count,false,false,20000).koins)
        assertEquals(3,reviewed.finishPractice(id,count,count,false,false,20000).lessonEvidence.getValue(id).attempts)
    }

    @Test fun assistedOrPartialPracticeDoesNotClaimIndependentMastery() {
        val id = "fractions"
        val count = requireNotNull(OfflineLearningLibrary.open(id)).questions.size
        val first = GuestProgress().finishPractice(id,count-1,count,false,false,20000)
        assertEquals(20,first.koins)
        val partial = first.finishPractice(id,1,1,false,true,20000)
        assertEquals(count-1,partial.lessonEvidence.getValue(id).bestIndependent)
        assertEquals(first.koins,partial.koins)
        assertEquals(first.benefits,partial.benefits)
        val fullCorrection = first.finishPractice(id,count,count,false,true,20000)
        assertEquals(first.koins,fullCorrection.koins)
        assertEquals(count-1,fullCorrection.lessonEvidence.getValue(id).bestIndependent)
        assertTrue(fullCorrection.lessonEvidence.getValue(id).lastAssisted)
        assertTrue(partial.lessonEvidence.getValue(id).needsReview(20000,count))
        val assisted = first.finishPractice(id,count,count,true,false,20000)
        assertEquals(first.koins,assisted.koins)
        assertTrue(assisted.lessonEvidence.getValue(id).needsReview(20000,count))
        assertEquals(GuestProgress(),GuestProgress().finishPractice(id,1,1,false,true,20000))
        assertEquals(first,first.finishPractice(id,count+1,count,false,false,20000))
    }
}

package com.example

import org.junit.Assert.*
import org.junit.Test

class PendingPracticeTest {
    private fun restore(saved: Any, owner: String? = "ana", grade: String? = "10") =
        PendingPractice.restore(saved, owner, grade) { it == "water" }

    @Test fun keepsCourseAndEntryTogether() {
        for (recall in listOf(false, true)) {
            val request = PendingPractice("water", recall)
            val saved = requireNotNull(request.save("ana", "10"))
            assertEquals(request, restore(saved))
            assertNull(restore(saved, owner = "luz"))
            assertNull(restore(saved, grade = "11"))
            assertNull(restore(saved, owner = null))
            assertNull(restore(saved, grade = null))
        }
    }

    @Test fun rejectsLegacyIncompleteAndRemovedCourses() {
        assertNull(restore("water"))
        assertNull(restore(true))
        assertNull(restore(listOf("ana", "10", "water")))
        assertNull(restore(listOf("ana", "10", "water", "false")))
        assertNull(restore(listOf("ana", "10", "removed", true)))
        assertNull(PendingPractice("water", true).save("", "10"))
    }
}

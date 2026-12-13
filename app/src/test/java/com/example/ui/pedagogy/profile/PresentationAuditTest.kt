package com.example.ui.pedagogy.profile

import com.example.data.model.EducationLevels
import com.example.domain.pedagogy.profile.*
import org.junit.Assert.*
import org.junit.Test

class PresentationAuditTest {
    @Test fun everyRevisedCardPreservesCanonicalKeysAndAccessibleText() {
        val texts = mutableSetOf<String>()
        var shifts = 0
        var revised = 0
        for (skill in Skill.entries) for (level in 0..4) for (form in 0..2) {
            val task = ChallengeBank.get(skill, level, form)
            val card = present(task.prompt, 1)
            assertTrue(texts.add(card.text))
            assertEquals(task.prompt.options[task.key], card.options.single { it.id == task.key }.text)
            assertEquals(listOf(0, 1, 2, 3), card.options.map { it.id }.sorted())
            assertEquals(4, card.options.map { it.text }.distinct().size)
            assertTrue(card.options.all { it.text in card.spokenText && it.text.split(" ").size <= 16 })
            assertTrue(card.text in card.spokenText && card.text.split(" ").size <= 35)
            assertFalse(task.explanation in card.spokenText)
            if (card.options.first().id != 0) shifts++
            if (card.text != task.prompt.text) revised++
            for (tile in card.tiles) for (part in tile.split("=", "/")) {
                assertTrue(card.text.contains(part, ignoreCase = true))
            }
        }
        assertEquals(105, texts.size)
        assertEquals(6, shifts)
        assertEquals(11, revised)
    }

    @Test fun all3456DisplayedPathsMatchP1WithNoFourConsecutiveAnswerPositions() {
        var paths = 0
        var originalFour = 0
        val frequencies = IntArray(4)
        fun longestRun(keys: List<Int>) = keys.windowed(4).any { it.distinct().size == 1 }
        for (grade in EducationLevels.labels.keys) for (form in 0..2) for (mask in 0..127) {
            var checkpoint = ProfileCheckpoint(grade, form)
            val canonical = mutableListOf<Int>()
            val positions = mutableListOf<Int>()
            while (true) {
                val next = ProfileEngine.resume(checkpoint).next ?: break
                val step = checkpoint.responses.size
                val card = present(next, step)
                val index = if (card.multiple) 0 else {
                    val challenge = card.challenge()
                    val key = challenge.key
                    val position = card.options.indexOfFirst { it.id == key }
                    frequencies[position]++
                    val correct = mask and (1 shl canonical.size) != 0
                    canonical += key
                    positions += position
                    if (correct) position else (position + 1) % 4
                }
                val response = Response(step, card.id, listOf(card.options[index].id))
                checkpoint = ProfileEngine.submit(checkpoint, response)
            }
            val result = ProfileEngine.resume(checkpoint).profile
            val expected = (0..6).map { mask and (1 shl it) != 0 }
            assertEquals(if (mask == 127) expected else expected + false, result.observations.map { it.correct })
            assertEquals(if (mask == 127) 11 else 12, checkpoint.responses.size)
            if (longestRun(canonical)) originalFour++
            assertFalse(longestRun(positions))
            paths++
        }
        assertEquals(3456, paths)
        assertEquals(144, originalFour)
        assertArrayEquals(intArrayOf(6986, 6837, 6902, 6896), frequencies)
    }
}

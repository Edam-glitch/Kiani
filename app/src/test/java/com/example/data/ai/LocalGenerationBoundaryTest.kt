package com.example.data.ai

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class LocalGenerationBoundaryTest {
    @Test fun recentContextIsBoundedRedactedAndContainsOnlyCompletePairs() {
        val random = Random(2026)
        repeat(10000) {
            val input = List(random.nextInt(0,20)) { index ->
                LocalGenerationBoundary.Turn(listOf("user","assistant","system","tool")[random.nextInt(4)],
                    "item$index test@example.com " + "x".repeat(random.nextInt(0,700)))
            }
            val output = LocalGenerationBoundary.history(input)
            assertTrue(output.size <= 8 && output.size % 2 == 0)
            assertTrue(output.sumOf { it.text.length } <= LocalGenerationBoundary.MAX_HISTORY_CHARS)
            assertTrue(output.chunked(2).all { it[0].role == "user" && it[1].role == "assistant" })
            assertTrue(output.none { "test@example.com" in it.text })
        }
    }

    @Test fun safetyBlockWinsAndAmbiguousOrMissingTerminalFails() {
        val events = listOf("complete","block","fail")
        for (a in events) for (b in events) for (c in events) {
            val sequence = listOf(a,b,c)
            val terminal = LocalGenerationBoundary.Terminal()
            sequence.forEach {
                when(it) {
                    "complete" -> terminal.complete("respuesta test@example.com")
                    "block" -> terminal.block("bloqueado")
                    else -> terminal.fail()
                }
            }
            val result = runCatching { terminal.result() }
            if ("block" in sequence) assertEquals("bloqueado",result.getOrThrow())
            else assertTrue(result.isFailure)
        }
        assertEquals("respuesta [correo protegido]",LocalGenerationBoundary.Terminal().apply {
            complete("respuesta test@example.com")
        }.result())
        assertTrue(runCatching { LocalGenerationBoundary.Terminal().result() }.isFailure)
        assertTrue(runCatching { LocalGenerationBoundary.Terminal().apply { complete(" ") }.result() }.isFailure)
        assertEquals(3800,LocalGenerationBoundary.Terminal().apply { complete("x".repeat(5000)) }.result().length)
        assertEquals("[correo protegido]",LocalGenerationBoundary.question("test@example.com"))
        assertNull(LocalGenerationBoundary.subject(" "))
    }
}

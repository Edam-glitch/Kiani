package com.example.data.preferences

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class LocalCoinHistoryIntegrityTest {
    @Test fun rejectsInvalidHistoryBeforeAnyAppend() {
        val invalid = listOf(
            LocalCoinHistory(-1),
            LocalCoinHistory(10, listOf(LocalCoinMovement(5,99,"A",0))),
            LocalCoinHistory(10, listOf(LocalCoinMovement(0,10,"A",0))),
            LocalCoinHistory(10, listOf(LocalCoinMovement(1,11,"",0))),
            LocalCoinHistory(10, listOf(LocalCoinMovement(1,11,"A",-1))),
            LocalCoinHistory(Int.MAX_VALUE, listOf(LocalCoinMovement(1,Int.MIN_VALUE,"A",0)))
        )
        invalid.forEach { assertTrue(runCatching { it.record(20,"Compra",1) }.isFailure) }
    }

    @Test fun noMovementForUnchangedBalanceAndIntegerBoundsRemainValid() {
        val original = LocalCoinHistory(10)
        assertSame(original, original.record(10,"Sin cambio",0))
        assertTrue(LocalCoinHistory(0).record(Int.MAX_VALUE,"Ingreso",1).record(0,"Gasto",2).valid(0))
    }

    @Test fun rollingHistoryPreservesBalanceAndBoundedSize() {
        val random = Random(271)
        var history = LocalCoinHistory(1000)
        var balance = 1000
        repeat(25000) { i ->
            balance = (balance + random.nextInt(-100,101)).coerceAtLeast(0)
            history = history.record(balance,"Movimiento",i.toLong())
            assertTrue(history.valid(balance))
            assertTrue(history.entries.size <= LocalCoinHistory.LIMIT)
        }
        assertEquals(LocalCoinHistory.LIMIT, history.entries.size)
    }
}

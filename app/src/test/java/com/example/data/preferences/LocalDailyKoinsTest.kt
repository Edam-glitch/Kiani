package com.example.data.preferences

import org.junit.Assert.*
import org.junit.Test

class LocalDailyKoinsTest {
    @Test fun dailyMissionsAreUniqueAndStudyStreakRequiresStudy() {
        val initial = LocalDailyKoins()
        val care = initial.earn(LocalDailyKoins.CARE,20000)
        assertEquals(25,care.total)
        assertEquals(0,care.streak)
        val study = care.earn(LocalDailyKoins.LESSON,20000)
        assertEquals(70,study.total)
        val all = study.earn(LocalDailyKoins.REVIEW,20000)
        assertEquals(95,all.total)
        assertEquals(all,all.earn(LocalDailyKoins.CARE,20000))
        assertEquals(all,all.earn(LocalDailyKoins.LESSON,19999))
        assertTrue(all.valid())
    }

    @Test fun streakMilestonesAreLifetimeAwardsNotRepeatable() {
        var state = LocalDailyKoins()
        repeat(100) { day ->
            state = state.earn(LocalDailyKoins.REVIEW,20000+day)
            assertTrue(state.valid())
        }
        assertEquals(7750,state.total)
        assertEquals(100,state.longest)
        val resetStreak = state.earn(LocalDailyKoins.REVIEW,20102)
        assertEquals(1,resetStreak.streak)
        assertEquals(7795,resetStreak.total)
        assertEquals(100,resetStreak.longest)
    }

    @Test fun protectionOnlyCoversOneMissedDay() {
        val first = LocalDailyKoins().earn(LocalDailyKoins.LESSON,20000)
        assertEquals(2,first.earn(LocalDailyKoins.REVIEW,20002,true).streak)
        assertEquals(1,first.earn(LocalDailyKoins.REVIEW,20002,false).streak)
        assertEquals(1,first.earn(LocalDailyKoins.REVIEW,20003,true).streak)
        assertEquals(first,first.earn(8,20001))
    }

    @Test fun protectorPurchaseAndUseAreAtomicInProgress() {
        val initial = (20000..20004).fold(GuestProgress()) { p,day -> p.earnDaily(LocalDailyKoins.REVIEW,day) }
        val id = LocalMochiActions.STREAK_PROTECTOR
        val bought = LocalMochiActions.buy(initial,id)
        assertEquals(initial.koins-100,bought.koins)
        val used = bought.earnDaily(LocalDailyKoins.REVIEW,20006)
        assertEquals(6,used.dailyKoins.streak)
        assertEquals(1,used.petConsumed[id])
        assertEquals(used,used.earnDaily(LocalDailyKoins.REVIEW,20006))
        val next = used.earnDaily(LocalDailyKoins.REVIEW,20008)
        assertEquals(1,next.dailyKoins.streak)
        assertEquals(1,next.petConsumed[id])
        assertEquals(used.koins+45,next.koins)
    }

    @Test fun randomizedTransitionsRemainBoundedAndMonotone() {
        val rng = kotlin.random.Random(69)
        repeat(100) {
            var state = LocalDailyKoins()
            var day = 20000
            repeat(1000) {
                day += rng.nextInt(-1,3)
                val next = state.earn(listOf(1,2,4,8).random(rng),day,rng.nextBoolean())
                assertTrue(next.valid())
                assertTrue(next.total >= state.total)
                if(day < state.day) assertEquals(state,next)
                state = next
            }
        }
    }
}

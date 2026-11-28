package com.example.data.model

import com.example.data.resilience.EduCoinLedgerGuard
import com.example.data.resilience.PendingCoinReward
import org.junit.Assert.*
import org.junit.Test

class MochiEconomyV2Test {
    @Test fun passedLessonRewardScalesWithGrade() {
        assertEquals(52L, EduCoinRewards.passedLessonReward(3.0))
        assertEquals(66L, EduCoinRewards.passedLessonReward(4.0))
        assertEquals(80L, EduCoinRewards.passedLessonReward(5.0))
        assertEquals(80L, EduCoinRewards.passedLessonReward(9.0))
        assertEquals(0L, EduCoinRewards.passedLessonReward(Double.NaN))
        assertEquals(80L, EduCoinRewards.COMPLETE_LESSON + EduCoinRewards.lessonQuizReward(5.0))
    }

    @Test fun perfectLessonAndThirtyDayMilestoneFitAtomicCap() {
        val amounts = listOf(EduCoinRewards.COMPLETE_LESSON, EduCoinRewards.lessonQuizReward(5.0),
            EduCoinRewards.NEW_TOPIC_FIRST_LESSON_BONUS, EduCoinRewards.COMPLETE_TOPIC,
            EduCoinRewards.DAILY_STREAK_MAINTAINED, EduCoinRewards.COMPLETE_DAILY_MISSION,
            EduCoinRewards.STREAK_30_DAYS)
        val rewards = amounts.mapIndexed { index, amount -> PendingCoinReward("reward_$index", amount, "test") }
        assertEquals(785L, amounts.sum())
        assertEquals(rewards, EduCoinLedgerGuard.filterNewRewards(rewards, emptySet(), EduCoinLedgerGuard.MAX_MILESTONE_30_SESSION_EARN_DELTA))
        assertFalse(EduCoinLedgerGuard.filterNewRewards(rewards, setOf("reward_0"), EduCoinLedgerGuard.MAX_MILESTONE_30_SESSION_EARN_DELTA).any { it.txId == "reward_0" })
    }

    @Test fun unfinishedGamesNeverChargePlayers() {
        assertEquals(3, MochiGameCatalog.games.count { it.price == 0L })
        assertEquals(5, MochiGameCatalog.games.count { it.price > 0L })
        val heist = MochiGameCatalog.games.single { it.id == "mochi-heist" }
        assertEquals(100L, MochiGameCatalog.missingCoins(heist, 50L))
        assertEquals(0L, MochiGameCatalog.missingCoins(heist, 200L))
        assertFalse(MochiGameCatalog.canPurchase(heist, 10000L, false))
        assertTrue(MochiGameCatalog.games.none { MochiGameCatalog.canPurchase(it, 10000L, false) })
    }
}

package com.example.data.preferences

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class GuestProgressStoreTest {
    @Test fun localSessionAndProgressSurviveReopening() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = GuestProgressStore(context)
        store.reset().getOrThrow()
        try {
            val p = GuestProgress(active = true).complete("fractions").feed()
            store.save(p).getOrThrow()
            assertEquals(p, GuestProgressStore(context).load().getOrThrow())
            store.save(p.copy(active = false)).getOrThrow()
            val reopened = GuestProgressStore(context).load().getOrThrow()
            assertFalse(reopened.active)
            assertEquals(setOf("fractions"), reopened.completed)
        } finally { store.reset().getOrThrow() }
    }

    @Test fun corruptFileIsNotSilentlyReplacedByLoad() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = java.io.File(context.noBackupFilesDir, "kiani-guest-v1.json")
        val store = GuestProgressStore(context)
        store.reset().getOrThrow()
        try {
            file.writeText("invalid-progress")
            assertTrue(store.load().isFailure)
            assertEquals("invalid-progress", file.readText())
            store.reset().getOrThrow()
            assertEquals(GuestProgress(), store.load().getOrThrow())
        } finally { store.reset().getOrThrow() }
    }

    @Test fun localKoinsAndColorOwnershipAreIdempotent() {
        val empty = GuestProgress()
        assertEquals(0, empty.koins)
        assertEquals(empty, empty.purchaseColor("v2_color_02"))
        assertEquals(empty, empty.equipColor("v2_color_02"))
        val earned = empty.complete("fractions")
        assertEquals(20, earned.koins)
        assertEquals(earned, earned.complete("fractions"))
        val bought = earned.purchaseColor("v2_color_02")
        assertEquals(0, bought.koins)
        assertEquals(setOf("v2_color_02"), bought.ownedColors)
        assertEquals("v2_color_02", bought.equippedColor)
        assertEquals(bought, bought.purchaseColor("v2_color_02"))
        assertEquals(bought, bought.purchaseColor("unknown"))
        assertEquals(0, bought.equipColor("skin_default").koins)
    }

    @Test fun migrateOldProgressAndSaveLocalPurchase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = java.io.File(context.noBackupFilesDir, "kiani-guest-v1.json")
        val store = GuestProgressStore(context)
        store.reset().getOrThrow()
        try {
            file.writeText("""{"version":1,"active":true,"completed":["fractions"],"happiness":85,"food":80}""")
            val old = store.load().getOrThrow()
            assertEquals(20, old.koins)
            val bought = old.purchaseColor("v2_color_02")
            store.save(bought).getOrThrow()
            assertEquals(bought, GuestProgressStore(context).load().getOrThrow())
            assertTrue(store.save(GuestProgress(ownedColors = setOf("v2_color_05"))).isFailure)
            assertEquals(bought, store.load().getOrThrow())
        } finally { store.reset().getOrThrow() }
    }

    @Test fun farmBoostCommitsEffectAndCostTogetherAndRejectsReplay() {
        val initial = GuestProgress().complete("fractions")
        val planted = initial.copy(farm = initial.farm.plant(0, 0))
        assertEquals(planted, planted.buyFarmGrowth(0, planted.farm.revision))
        val wet = planted.copy(farm = planted.farm.irrigate(0))
        val revision = wet.farm.revision
        val boosted = wet.buyFarmGrowth(0, revision)
        assertEquals(5, boosted.koins)
        assertEquals(1, boosted.farm.plots[0].growth)
        assertFalse(boosted.farm.plots[0].wet)
        assertEquals(boosted, boosted.buyFarmGrowth(0, revision))
        assertEquals(boosted, boosted.buyFarmWater(boosted.farm.revision))
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = GuestProgressStore(context)
        store.reset().getOrThrow()
        try {
            store.save(boosted).getOrThrow()
            assertEquals(boosted, GuestProgressStore(context).load().getOrThrow())
        } finally { store.reset().getOrThrow() }
    }

    @Test fun waterBoostRequiresCapacityAndFunds() {
        val p = GuestProgress().complete("fractions")
        assertEquals(p, p.buyFarmWater(p.farm.revision))
        val wet = p.copy(farm = p.farm.plant(0, 1).irrigate(0))
        val bought = wet.buyFarmWater(wet.farm.revision)
        assertEquals(24, bought.farm.water)
        assertEquals(10, bought.koins)
        assertEquals(bought, bought.buyFarmWater(wet.farm.revision))
    }

    @Test fun emoteMilestonesUseDistinctValidLessonsWithoutSpendingKoins() {
        var progress = GuestProgress()
        assertEquals(setOf("v2_emote_01", "v2_emote_02"), progress.unlockedEmotes().map { it.id }.toSet())
        assertFalse(progress.canPlayEmote("unknown"))
        assertFalse(progress.canPlayEmote("farm_harvest_dance_v1"))
        progress = progress.complete("fractions").complete("main-idea").complete("fractions").complete("fake")
        assertFalse(progress.canPlayEmote("v2_emote_16"))
        progress = progress.complete("ecosystem")
        assertTrue(progress.canPlayEmote("v2_emote_16"))
        assertFalse(progress.canPlayEmote("v2_emote_23"))
        assertEquals(60, progress.koins)
        progress = GuestProgress.ALLOWED_LESSONS.fold(progress) { state, id -> state.complete(id) }
        assertTrue(progress.canPlayEmote("v2_emote_23"))
        assertTrue(progress.canPlayEmote("v2_emote_05"))
        assertEquals(20 * GuestProgress.ALLOWED_LESSONS.size, progress.koins)
        assertFalse(GuestProgress().canPlayEmote("v2_emote_05"))
    }

    @Test fun accessoriesRespectBalanceOwnershipAndPersistence() {
        val start = GuestProgress()
        val scarf = "v2_accesorio_01"
        val glasses = "v2_accesorio_02"
        assertTrue(start.ownsAccessory(scarf))
        assertEquals(0, start.equipAccessory(scarf).koins)
        assertEquals(start, start.equipAccessory(glasses))
        assertEquals(start, start.purchaseAccessory(glasses))
        val earned = start.complete("fractions").complete("ecosystem")
        val bought = earned.purchaseAccessory(glasses)
        assertEquals(20, bought.koins)
        assertEquals(glasses, bought.equippedAccessory)
        assertEquals(bought, bought.purchaseAccessory(glasses))
        assertEquals(bought, bought.purchaseAccessory("unknown"))
        val removed = bought.equipAccessory("")
        assertEquals(20, removed.koins)
        assertTrue(removed.ownsAccessory(glasses))
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = GuestProgressStore(context)
        store.reset().getOrThrow()
        try {
            store.save(removed).getOrThrow()
            assertEquals(removed, store.load().getOrThrow())
            assertEquals(bought, removed.equipAccessory(glasses))
            assertTrue(store.save(start.copy(equippedAccessory = glasses)).isFailure)
            assertTrue(store.save(start.copy(ownedAccessories = setOf(glasses))).isFailure)
            assertEquals(removed, store.load().getOrThrow())
        } finally { store.reset().getOrThrow() }
    }

    @Test fun repeatingOrInventingLessonDoesNotGrantMoreProgress() {
        val p = GuestProgress().complete("fractions")
        assertEquals(p, p.complete("fractions"))
        assertEquals(p, p.complete("fake"))
        assertEquals(100, GuestProgress(food = 98).feed().food)
        assertEquals(100, GuestProgress(happiness = 98).play().happiness)
    }

    @Test fun guestProfileAndTutorHistoryPersistWithoutChangingKoins() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = GuestProgressStore(context)
        store.reset().getOrThrow()
        try {
            val student = GuestStudentProfile.fromInput("Aprendiz", 16, "decimo")
            var progress = GuestProgress(active = true, student = student).complete("fractions")
            repeat(15) { i -> progress = progress.recordTutor("Pregunta $i", "Respuesta $i") }
            assertEquals(12, progress.tutorHistory.size)
            assertEquals("Pregunta 3", progress.tutorHistory.first().question)
            assertEquals(20, progress.koins)
            store.save(progress).getOrThrow()
            assertEquals(progress, GuestProgressStore(context).load().getOrThrow())
            val cleared = progress.copy(tutorHistory = emptyList())
            store.save(cleared).getOrThrow()
            assertEquals(student, store.load().getOrThrow().student)
            assertTrue(store.load().getOrThrow().tutorHistory.isEmpty())
        } finally { store.reset().getOrThrow() }
        assertEquals(GuestProgress(), store.load().getOrThrow())
    }

    @Test fun guestProfileAndQuestionsRedactPersonalData() {
        val student = GuestStudentProfile.fromInput("test@example.com", null, null)
        assertEquals("Estudiante", student.nickname)
        val progress = GuestProgress(student = student).recordTutor("Mi correo es test@example.com", "Respuesta")
        assertFalse(progress.tutorHistory.single().question.contains("test@example.com"))
        assertTrue(progress.tutorHistory.single().question.contains("[correo protegido]"))
        assertTrue(runCatching { GuestStudentProfile.fromInput("Alumno", 5, null) }.isFailure)
        assertTrue(runCatching { GuestStudentProfile.fromInput("Alumno", 18, "inexistente") }.isFailure)
    }

    @Test fun oldGuestProgressMigratesToEmptyProfileAndHistory() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = GuestProgressStore(context)
        val file = java.io.File(context.noBackupFilesDir, "kiani-guest-v1.json")
        store.reset().getOrThrow()
        try {
            file.writeText("""{"version":1,"active":true,"completed":["fractions"],"happiness":85,"food":80}""")
            val old = store.load().getOrThrow()
            assertEquals(GuestStudentProfile(), old.student)
            assertTrue(old.tutorHistory.isEmpty())
            assertEquals(20, old.koins)
            assertTrue(old.active)
            store.save(old).getOrThrow()
            assertEquals(old, store.load().getOrThrow())
        } finally { store.reset().getOrThrow() }
    }

    @Test fun guestDiagnosticSurvivesReopenAndRejectsTampering() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = GuestProgressStore(context)
        store.reset().getOrThrow()
        try {
            val p = GuestProgress(active = true, student = GuestStudentProfile.fromInput("Alumno", 17, "decimo"))
            val q = requireNotNull(com.example.domain.pedagogy.GuestDiagnostic.next(p.student, p.diagnosticAnswers))
            val answered = p.submitDiagnostic(q.stepIndex, q.options.first().id)
            store.save(answered).getOrThrow()
            val reopened = GuestProgressStore(context).load().getOrThrow()
            assertEquals(answered, reopened)
            val invalid = reopened.copy(diagnosticAnswers = listOf(reopened.diagnosticAnswers.single().copy(stepIndex = 5)))
            assertTrue(store.save(invalid).isFailure)
            assertEquals(answered, store.load().getOrThrow())
        } finally { store.reset().getOrThrow() }
    }

    @Test fun sharedCosmeticsUseLiveCatalogAndPreserveLegacyCosts() {
        val initial = GuestProgress.ALLOWED_LESSONS.fold(GuestProgress()) { state, id -> state.complete(id) }
        val legacy = initial.purchaseAccessory("v2_accesorio_02")
        assertTrue(GuestCosmetics.owns(legacy, "accesorio_gafas_estudio"))
        assertEquals(legacy, legacy.purchaseSharedCosmetic("accesorio_gafas_estudio"))
        assertEquals(legacy.koins, legacy.equipSharedCosmetic("accesorio_gafas_estudio").koins)
        val item = requireNotNull(GuestCosmetics.byId("ropa_basica"))
        val bought = legacy.purchaseSharedCosmetic(item.catalogId)
        assertEquals(legacy.koins - item.price.toInt(), bought.koins)
        assertEquals(item.catalogId, bought.equippedOutfit)
        assertEquals(bought, bought.purchaseSharedCosmetic(item.catalogId))
        assertEquals(bought, bought.purchaseSharedCosmetic("fruta_lulo"))
        assertEquals(bought, bought.purchaseSharedCosmetic("skin_legendaria"))
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = GuestProgressStore(context)
        store.reset().getOrThrow()
        try {
            store.save(bought).getOrThrow()
            assertEquals(bought, GuestProgressStore(context).load().getOrThrow())
            assertTrue(store.save(GuestProgress(equippedOutfit = item.catalogId)).isFailure)
            assertEquals(bought, store.load().getOrThrow())
        } finally { store.reset().getOrThrow() }
    }

    @Test fun sharedAccessoryCannotBePurchasedAgainThroughLegacyId() {
        val initial = GuestProgress.ALLOWED_LESSONS.fold(GuestProgress()) { state, id -> state.complete(id) }
        val bought = initial.purchaseSharedCosmetic("accesorio_gafas_estudio")
        assertEquals(initial.koins - 110, bought.koins)
        assertEquals(bought, bought.purchaseAccessory("v2_accesorio_02"))
        assertTrue(GuestCosmetics.owns(bought, "accesorio_gafas_estudio"))
        assertFalse(GuestCosmetics.owns(bought, "unknown"))
    }

    @Test fun expandedColorsRetainLegacyPricesAndDebitOnlyOnce() {
        assertEquals(19, GuestProgress.COLORS.size)
        assertEquals(20, GuestProgress.COLORS.getValue("v2_color_02").price)
        assertEquals(40, GuestProgress.COLORS.getValue("v2_color_05").price)
        val initial = GuestProgress.ALLOWED_LESSONS.fold(GuestProgress()) { state, id -> state.complete(id) }
        val id = "v2_color_19"
        val purchased = initial.purchaseColor(id)
        assertEquals(initial.koins - 75, purchased.koins)
        assertEquals(id, purchased.equippedColor)
        assertEquals(purchased, purchased.purchaseColor(id))
        assertEquals(purchased.koins, purchased.equipColor("skin_default").koins)
        assertEquals(GuestProgress(), GuestProgress().purchaseColor(id))
    }

    @Test fun expandedAccessoriesAndEmotesUseExistingArtAndPreserveOwnership() {
        assertEquals(40, GuestProgress.ACCESSORIES.size)
        assertEquals(20, GuestProgress.ACCESSORIES.getValue("v2_accesorio_02").price)
        assertEquals(40, GuestProgress.ACCESSORIES.getValue("v2_accesorio_15").price)
        val initial = GuestProgress.ALLOWED_LESSONS.fold(GuestProgress()) { state, id -> state.complete(id) }
        val id = "v2_accesorio_03"
        val bought = initial.purchaseAccessory(id)
        assertEquals(initial.koins - 20, bought.koins)
        assertEquals(id, bought.equippedAccessory)
        assertEquals(bought, bought.purchaseAccessory(id))
        assertEquals(bought.koins, bought.equipAccessory("").koins)
        assertEquals(GuestProgress(), GuestProgress().purchaseAccessory(id))
        for (emote in GuestProgress.EMOTES) {
            assertTrue(com.example.ui.components.MochiEmoteMotion.duration(emote.id) > 0)
        }
        assertFalse(GuestProgress().canPlayEmote("v2_emote_29"))
        assertTrue(initial.canPlayEmote("v2_emote_29"))
    }

    @Test fun localGarmentsArePurchasedOnceAndRestoredWithoutCloudCatalogChanges() {
        val item = requireNotNull(GuestCosmetics.byId("v2_ropa_02"))
        assertEquals(40, GuestCosmetics.items.count { it.category == com.example.data.model.ShopCategory.ROPA })
        assertNull(com.example.data.model.ShopCatalog.byId(item.catalogId))
        assertNull(GuestCosmetics.byId("v2_ropa_04")) // Equivalent legacy jacket, not a second purchase.
        val initial = GuestProgress.ALLOWED_LESSONS.fold(GuestProgress()) { state, id -> state.complete(id) }
        assertNotNull(LocalMochiActions.purchaseFailure(GuestProgress(), item.catalogId))
        assertNotNull(LocalMochiActions.purchaseFailure(initial.copy(mochi = initial.mochi.copy(hatched = false)), item.catalogId))
        assertNull(LocalMochiActions.purchaseFailure(initial, item.catalogId))
        val bought = LocalMochiActions.buy(initial, item.catalogId)
        assertEquals(initial.koins - item.price.toInt(), bought.koins)
        assertEquals(bought, LocalMochiActions.buy(bought, item.catalogId))
        assertNotNull(LocalMochiActions.purchaseFailure(bought, item.catalogId))
        assertEquals(initial, LocalMochiActions.buy(initial, "v2_ropa_unknown"))
        assertEquals(item.catalogId, bought.equippedOutfit)
        assertEquals(bought, bought.purchaseSharedCosmetic(item.catalogId))
        assertTrue(LocalMochiActions.inventory(bought).any { it.catalogId == item.catalogId && it.quantity == 1L })
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = GuestProgressStore(context)
        store.reset().getOrThrow()
        try {
            store.save(bought).getOrThrow()
            assertEquals(bought, GuestProgressStore(context).load().getOrThrow())
            assertEquals(bought.koins, bought.copy(equippedOutfit = "").koins)
        } finally { store.reset().getOrThrow() }
    }

    @Test fun academicRewardClaimsPersistAcrossPracticeReset() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = GuestProgressStore(context)
        val practiceStore = KnowledgeProgressStore(context, null)
        store.reset().getOrThrow()
        practiceStore.reset().getOrThrow()
        try {
            val id = "math-place"
            val exercise = requireNotNull(com.example.data.ai.KnowledgePractice.exercise(id))
            val evidence = practiceStore.record(id, exercise.correct).getOrThrow()
            val earned = GuestProgress().reconcileAcademicRewards(evidence)
            store.save(earned).getOrThrow()
            practiceStore.reset().getOrThrow()
            val reopened = GuestProgressStore(context).load().getOrThrow()
            assertEquals(25, reopened.koins)
            val repeated = practiceStore.record(id, exercise.correct).getOrThrow()
            assertEquals(earned, reopened.reconcileAcademicRewards(repeated))
            assertTrue(store.save(reopened.copy(academicRewardIds = setOf("fake"))).isFailure)
            assertEquals(earned, store.load().getOrThrow())
        } finally {
            practiceStore.reset().getOrThrow()
            store.reset().getOrThrow()
        }
    }
}

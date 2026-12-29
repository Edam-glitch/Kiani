package com.example.ui.screens

import com.example.data.local.KianiEducationRepository
import com.example.data.model.LearningProfileAnalysis
import com.example.data.sync.KianiRoomSyncStore
import com.example.ui.pedagogy.profile.ProfileRoomFixture
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.test.junit4.StateRestorationTester
import com.example.ui.components.MochiArcadeSection
import com.example.ui.components.resultSpeech
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.data.model.InventoryItem
import com.example.data.model.ShopCatalog
import com.example.data.model.ShopCategory
import com.example.data.model.VirtualPet
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ShopGoalUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun accessoryStatusSurvivesEquipAndRemovalWithoutChargingAgain() {
        val context = RuntimeEnvironment.getApplication()
        val name = "shop-${java.util.UUID.randomUUID()}.db"
        fun open() = androidx.room.Room.databaseBuilder(context, com.example.data.local.KianiDatabase::class.java, name).build()
        var db = open()
        try {
            var repo = KianiEducationRepository(db)
            val owner = runBlocking {
                val id = repo.register("Luz", "primaria")
                repo.saveDiagnostic(id, LearningProfileAnalysis("experiencial", emptyList(), emptyMap(),
                    emptyList(), emptyList(), "Perfil inicial", 0))
                repo.hatch(id, "Mochi")
                for (topic in listOf("equations", "fractions")) {
                    val lesson = requireNotNull(com.example.ui.components.OfflineLearningLibrary.open(topic))
                    repo.addTopics(id, lesson.card.title)
                    val total = lesson.questions.size
                    repo.recordPractice(id, "lesson-$topic", topic, com.example.data.model.EvaluationType.QUIZ_LECCION, total, total)
                }
                id
            }
            val item = requireNotNull(ShopCatalog.byId("accesorio_brote_mochi"))
            val purchased = runBlocking {
                repo.buyOffline(owner, item.catalogId)
                repo.offlineWallet(owner)
            }
            val pet = mutableStateOf(runBlocking { requireNotNull(repo.dashboard(owner).second) })
            val visible = mutableStateOf(true)
            compose.setContent {
                if (visible.value) Column(Modifier.verticalScroll(rememberScrollState())) {
                    TiendaRoomSection(pet.value, purchased.balance, purchased.transactions, purchased.inventory,
                        item.category, {}, { error("Unexpected purchase") }, { accessory ->
                            runBlocking {
                                repo.equip(owner, accessory.catalogId, repo.offlineWallet(owner))
                                pet.value = requireNotNull(repo.dashboard(owner).second)
                            }
                        })
                }
            }
            val status = compose.onNodeWithTag("shop_status_${item.catalogId}")
            status.assertTextEquals("Tuyo")
            for (equip in listOf(true, false)) {
                compose.onNodeWithTag("shop_buy_${item.catalogId}").performScrollTo().performClick()
                compose.onNodeWithTag("shop_equip").assertTextEquals(if (equip) "Equipar" else "Desequipar").performClick()
                val label = if (equip) "Equipado" else "Tuyo"
                status.assertTextEquals(label)
                compose.runOnIdle { visible.value = false }
                compose.waitForIdle()
                db.close()
                db = open()
                repo = KianiEducationRepository(db)
                val restored = runBlocking {
                    org.junit.Assert.assertEquals(purchased, repo.offlineWallet(owner))
                    requireNotNull(repo.dashboard(owner).second)
                }
                org.junit.Assert.assertEquals(if (equip) item.catalogId else "", restored.equippedAccessory)
                compose.runOnIdle {
                    pet.value = restored
                    visible.value = true
                }
                status.assertTextEquals(label)
            }
        } finally {
            db.close()
            context.deleteDatabase(name)
        }
    }

    @Test fun giftConfirmationConsumesOneBoxAndPersistsAffection() {
        val context = RuntimeEnvironment.getApplication()
        val name = "shop-${java.util.UUID.randomUUID()}.db"
        fun open() = androidx.room.Room.databaseBuilder(context, com.example.data.local.KianiDatabase::class.java, name).build()
        var db = open()
        try {
            var repo = KianiEducationRepository(db)
            val owner = runBlocking {
                val id = repo.register("Luz", "primaria")
                repo.saveDiagnostic(id, LearningProfileAnalysis("experiencial", emptyList(), emptyMap(),
                    emptyList(), emptyList(), "Perfil inicial", 0))
                repo.hatch(id, "Mochi")
                repo.addTopics(id, com.example.ui.components.OfflineLearningLibrary.cards.single { it.id == "equations" }.title)
                repo.recordPractice(id, "local-equations", "equations", com.example.data.model.EvaluationType.QUIZ_LECCION, 3, 3)
                id
            }
            val id = "regalo_cajita_sorpresa"
            val purchased = runBlocking {
                repeat(2) { repo.buyOffline(owner, id) }
                repo.offlineWallet(owner)
            }
            val before = runBlocking { requireNotNull(repo.dashboard(owner).second) }
            val wallet = mutableStateOf(purchased)
            val pet = mutableStateOf(before)
            compose.setContent {
                val data = com.example.ui.viewmodel.DashboardData(
                    profile = com.example.data.model.StudentProfile(userId = owner, age = 20L),
                    pet = pet.value, inventory = wallet.value.inventory
                )
                PetWorldScreen(data, { action, item ->
                    org.junit.Assert.assertEquals("give_gift", action)
                    runBlocking {
                        pet.value = repo.careWithOfflineItem(owner, action, requireNotNull(item).catalogId).updatedPet
                        wallet.value = repo.offlineWallet(owner)
                    }
                }, { error("Unexpected purchase") }, {}, {}, {})
            }
            compose.onNodeWithTag("pet_room_scroll").performScrollToIndex(1)
            val gift = compose.onNodeWithTag("gift_$id")
            gift.performScrollTo().performClick()
            compose.onNodeWithText("Cancelar").performClick()
            runBlocking { org.junit.Assert.assertEquals(purchased, repo.offlineWallet(owner)) }
            gift.performScrollTo().performClick()
            compose.onNodeWithTag("gift_confirm").performClick()
            gift.assertTextContains("×1", substring = true)
            compose.onNodeWithTag("gift_confirm").assertDoesNotExist()
            db.close()
            db = open()
            repo = KianiEducationRepository(db)
            runBlocking {
                val saved = repo.offlineWallet(owner)
                org.junit.Assert.assertEquals(1L, saved.inventory.single().quantity)
                org.junit.Assert.assertEquals(purchased.balance, saved.balance)
                org.junit.Assert.assertEquals(purchased.transactions, saved.transactions)
                val updated = requireNotNull(repo.dashboard(owner).second)
                org.junit.Assert.assertEquals(before.giftCount + 1, updated.giftCount)
                org.junit.Assert.assertEquals(minOf(100L, before.affection + 22), updated.affection)
            }
        } finally {
            db.close()
            context.deleteDatabase(name)
        }
    }

    @Test fun arcadeToyCanBePlayedTwiceWithoutAnotherCharge() {
        val context = RuntimeEnvironment.getApplication()
        val name = "shop-${java.util.UUID.randomUUID()}.db"
        fun open() = androidx.room.Room.databaseBuilder(context, com.example.data.local.KianiDatabase::class.java, name).build()
        var db = open()
        try {
            var repo = KianiEducationRepository(db)
            val owner = runBlocking {
                val id = repo.register("Luz", "primaria")
                repo.saveDiagnostic(id, LearningProfileAnalysis("experiencial", emptyList(), emptyMap(),
                    emptyList(), emptyList(), "Perfil inicial", 0))
                repo.hatch(id, "Mochi")
                repo.addTopics(id, com.example.ui.components.OfflineLearningLibrary.cards.single { it.id == "equations" }.title)
                repo.recordPractice(id, "local-equations", "equations", com.example.data.model.EvaluationType.QUIZ_LECCION, 3, 3)
                id
            }
            val toy = requireNotNull(ShopCatalog.byId("juguete_basico"))
            val purchased = runBlocking {
                repo.buyOffline(owner, toy.catalogId)
                repo.offlineWallet(owner)
            }
            val pet = mutableStateOf(runBlocking { requireNotNull(repo.dashboard(owner).second) })
            val initialXp = pet.value.petXp
            val stock = purchased.inventory.single()
            val inventory = mutableStateOf(listOf(stock.copy(userId = "other"), stock.copy(quantity = 0L)))
            compose.setContent {
                val data = com.example.ui.viewmodel.DashboardData(
                    profile = com.example.data.model.StudentProfile(userId = owner, age = 20L, eduCoins = purchased.balance),
                    pet = pet.value, inventory = inventory.value
                )
                PetWorldScreen(data, { action, item ->
                    org.junit.Assert.assertEquals("play_toy", action)
                    org.junit.Assert.assertEquals(stock, item)
                    pet.value = runBlocking { repo.careWithOfflineItem(owner, action, toy.catalogId).updatedPet }
                }, { error("Unexpected purchase") }, {}, {}, {})
            }
            compose.onNodeWithTag("pet_room_sala_juegos").performScrollTo().performClick()
            compose.onNodeWithTag("pet_room_scroll").performScrollToIndex(1)
            val play = compose.onNodeWithTag("arcade_toy_juguete_basico")
            play.assertDoesNotExist()
            compose.runOnIdle { inventory.value = listOf(stock, stock) }
            repeat(2) { turn ->
                play.performScrollTo().performClick()
                compose.runOnIdle {
                    org.junit.Assert.assertEquals(initialXp + 15L * (turn + 1), pet.value.petXp)
                }
                db.close()
                db = open()
                repo = KianiEducationRepository(db)
                runBlocking {
                    org.junit.Assert.assertEquals(purchased, repo.offlineWallet(owner))
                    org.junit.Assert.assertEquals(pet.value.petXp, requireNotNull(repo.dashboard(owner).second).petXp)
                }
            }
        } finally {
            db.close()
            context.deleteDatabase(name)
        }
    }

    @Test fun lessonRewardBuysFruitAndSurvivesDatabaseReopen() {
        val context = RuntimeEnvironment.getApplication()
        val name = "shop-${java.util.UUID.randomUUID()}.db"
        fun open() = androidx.room.Room.databaseBuilder(context, com.example.data.local.KianiDatabase::class.java, name).build()
        var db = open()
        try {
            var repo = KianiEducationRepository(db)
            val owner = runBlocking {
                val id = repo.register("Luz", "primaria")
                repo.saveDiagnostic(id, LearningProfileAnalysis("experiencial", emptyList(), emptyMap(),
                    emptyList(), emptyList(), "Perfil inicial", 0))
                repo.hatch(id, "Mochi")
                repo.addTopics(id, com.example.ui.components.OfflineLearningLibrary.cards.single { it.id == "equations" }.title)
                val before = repo.offlineWallet(id)
                val failed = repo.recordPractice(id, "equations-start", "equations",
                    com.example.data.model.EvaluationType.QUIZ_LECCION, 1, 3)
                check(!failed.passed && failed.coinsEarned == 0L && failed.xpEarned == 0L)
                val guidance = failed.rewardDetails.single()
                check(guidance.contains("Acertaste 1 de 3") && guidance.contains("al menos 2 de 3"))
                check(failed.resultSpeech(currency = "Koins").contains(guidance))
                org.junit.Assert.assertEquals(before, repo.offlineWallet(id))
                val first = repo.recordPractice(id, "local-equations", "equations", com.example.data.model.EvaluationType.QUIZ_LECCION, 2, 3)
                check(first.passed && first.coinsEarned > 0 && first.xpEarned > 0)
                val afterPass = repo.offlineWallet(id)
                org.junit.Assert.assertEquals(before.balance + first.coinsEarned, afterPass.balance)
                org.junit.Assert.assertEquals(before.xp + first.xpEarned, afterPass.xp)
                org.junit.Assert.assertEquals(before.transactions.size + 1, afterPass.transactions.size)
                org.junit.Assert.assertEquals("earn", afterPass.transactions.first().txType)
                val award = "Recibiste ${first.coinsEarned} Koins por aprobar este tema por primera vez."
                org.junit.Assert.assertEquals(award, first.rewardDetails.single())
                check(first.resultSpeech(currency = "Koins").split(award).size == 2)
                id
            }
            val item = requireNotNull(ShopCatalog.byId("fruta_lulo"))
            val initial = runBlocking { repo.offlineWallet(owner) }
            val wallet = mutableStateOf(initial)
            val visible = mutableStateOf(true)
            val atHome = mutableStateOf(false)
            val pet = mutableStateOf(runBlocking { requireNotNull(repo.dashboard(owner).second) })
            compose.setContent {
                if (visible.value) Column(Modifier.verticalScroll(rememberScrollState())) {
                    val current = wallet.value
                    if (atHome.value) {
                        CasaRoomSection(pet.value, current.inventory) { action, food ->
                            runBlocking {
                                pet.value = repo.careWithOfflineItem(owner, action, requireNotNull(food).catalogId).updatedPet
                                wallet.value = repo.offlineWallet(owner)
                            }
                        }
                    } else TiendaRoomSection(pet.value, current.balance, current.transactions,
                        current.inventory, item.category, {}, { offer ->
                            wallet.value = runBlocking {
                                repo.buyOffline(owner, offer.catalogId)
                                repo.offlineWallet(owner)
                            }
                        })
                }
            }
            compose.onNodeWithTag("shop_stock_fruta_lulo").assertDoesNotExist()
            compose.onNodeWithTag("shop_buy_fruta_lulo").performScrollTo().performClick()
            compose.onNodeWithText("Comprar").performClick()
            compose.onNodeWithTag("shop_confirm").performClick()
            val remaining = initial.balance - item.price
            fun checkShop() {
                compose.onNodeWithText("Saldo disponible: $remaining Koins").assertExists()
                compose.onNodeWithTag("shop_stock_fruta_lulo").assertTextContains("En inventario: 1")
            }
            checkShop()
            compose.runOnIdle { visible.value = false }
            compose.waitForIdle()
            db.close()
            db = open()
            repo = KianiEducationRepository(db)
            val saved = runBlocking {
                val purchased = repo.offlineWallet(owner)
                repo.updateSettings(owner, "Luz", "primaria", 3, 4.0)
                val type = com.example.data.model.EvaluationType.QUIZ_LECCION
                val previous = repo.recordPractice(owner, "local-equations", "equations", type, 2, 3)
                val stricter = repo.recordPractice(owner, "strict-equations", "equations", type, 2, 3)
                check(previous.passed && !stricter.passed && previous.grade == stricter.grade)
                repo.updateSettings(owner, "Luz", "primaria", 3, 3.0)
                check(!repo.recordPractice(owner, "strict-equations", "equations", type, 2, 3).passed)
                org.junit.Assert.assertEquals(purchased, repo.offlineWallet(owner))
                for (attempt in listOf("local-equations", "equations-review")) {
                    val result = repo.recordPractice(owner, attempt, "equations",
                        com.example.data.model.EvaluationType.QUIZ_LECCION, 2, 3)
                    org.junit.Assert.assertEquals(0L, result.coinsEarned)
                    val expected = if (attempt == "local-equations") "Este intento ya estaba registrado"
                        else "Ya recibiste los Koins de este tema"
                    val notice = result.rewardDetails.single()
                    check(notice.startsWith(expected))
                    val speech = result.resultSpeech(currency = "Koins")
                    check(speech.contains(notice))
                    check(speech.contains("Ganaste") == (result.xpEarned > 0))
                    check(!speech.contains("0 Koins"))
                    val current = repo.offlineWallet(owner)
                    org.junit.Assert.assertEquals(purchased.balance, current.balance)
                    org.junit.Assert.assertEquals(purchased.transactions, current.transactions)
                    org.junit.Assert.assertEquals(purchased.inventory, current.inventory)
                    org.junit.Assert.assertEquals(purchased.xp + result.xpEarned, current.xp)
                    check(if (attempt == "local-equations") result.xpEarned == 0L else result.xpEarned > 0L)
                }
                val beforeMiss = repo.offlineWallet(owner)
                val miss = repo.recordPractice(owner, "equations-miss", "equations",
                    com.example.data.model.EvaluationType.QUIZ_LECCION, 0, 3)
                check(!miss.passed && miss.rewardDetails.single().startsWith("Ya recibiste los Koins"))
                check(miss.resultSpeech(currency = "Koins").contains(miss.rewardDetails.single()))
                org.junit.Assert.assertEquals(beforeMiss, repo.offlineWallet(owner))
                purchased
            }
            org.junit.Assert.assertEquals(initial.transactions.size + 1, saved.transactions.size)
            org.junit.Assert.assertEquals("spend", saved.transactions.first().txType)
            org.junit.Assert.assertEquals(remaining, saved.transactions.first().balanceAfter)
            compose.runOnIdle {
                wallet.value = saved
                visible.value = true
            }
            checkShop()
            compose.runOnIdle { atHome.value = true }
            val feed = compose.onNodeWithContentDescription("Dar ${item.name} a Mochi. Disponibles: 1")
            feed.performScrollTo().performClick()
            feed.assertDoesNotExist()
            compose.runOnIdle { visible.value = false }
            compose.waitForIdle()
            db.close()
            db = open()
            repo = KianiEducationRepository(db)
            val after = runBlocking {
                org.junit.Assert.assertEquals(pet.value.petXp, requireNotNull(repo.dashboard(owner).second).petXp)
                repo.offlineWallet(owner)
            }
            org.junit.Assert.assertEquals(saved.transactions, after.transactions)
            org.junit.Assert.assertEquals(remaining, after.balance)
            org.junit.Assert.assertTrue(after.inventory.isEmpty())
            compose.runOnIdle {
                wallet.value = after
                atHome.value = false
                visible.value = true
            }
            compose.onNodeWithTag("shop_stock_fruta_lulo").assertDoesNotExist()
            compose.onNodeWithText("Saldo disponible: $remaining Koins").assertExists()
        } finally {
            db.close()
            context.deleteDatabase(name)
        }
    }

    @Test fun petWorldBackReturnsToMemoryBeforeLeavingTheScreen() {
        val owner = "world-memory"
        RuntimeEnvironment.getApplication().shopGoal(owner).select("decoracion_habitacion")
        val data = com.example.ui.viewmodel.DashboardData(
            profile = com.example.data.model.StudentProfile(userId = owner, age = 20L),
            pet = VirtualPet(userId = owner)
        )
        var exits = 0
        lateinit var dispatcher: androidx.activity.OnBackPressedDispatcher
        compose.setContent {
            dispatcher = requireNotNull(androidx.activity.compose.LocalOnBackPressedDispatcherOwner.current)
                .onBackPressedDispatcher
            PetWorldScreen(data, { _, _ -> }, {}, {}, {}, { exits++ })
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        fun showRoom() = compose.onNodeWithTag("pet_room_scroll").performScrollToIndex(1)
        click("pet_room_sala_juegos")
        showRoom()
        click("arcade_memory")
        click("memory_tile_0")
        compose.onNodeWithText("Pausar").performScrollTo().performClick()
        for (systemBack in listOf(true, false)) {
            showRoom()
            click("arcade_shop_goal")
            showRoom()
            compose.onNodeWithTag("shop_return_arcade").assertExists()
            if (systemBack) compose.runOnIdle { dispatcher.onBackPressed() }
            else compose.onNodeWithTag("pet_world_back_button").performClick()
            showRoom()
            compose.onNodeWithTag("arcade_memory").assertTextContains("Reanudar", substring = true)
            compose.runOnIdle { check(exits == 0) }
        }
        click("arcade_memory")
        compose.onNodeWithTag("memory_tile_0").assertIsNotEnabled()
        compose.onNodeWithText("Pausar").performScrollTo().performClick()
        compose.runOnIdle { dispatcher.onBackPressed() }
        compose.runOnIdle { check(exits == 1) }
    }

    @Test fun shopVisitPreservesFourIndependentGamesInPetWorld() {
        val owner = "world-four-games"
        RuntimeEnvironment.getApplication().shopGoal(owner).select("decoracion_habitacion")
        val data = com.example.ui.viewmodel.DashboardData(
            profile = com.example.data.model.StudentProfile(userId = owner, age = 20L, level = 5L),
            pet = VirtualPet(userId = owner)
        )
        compose.setContent {
            PetWorldScreen(data, { _, _ -> }, { error("Compra inesperada") }, {}, {}, {})
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        fun pause() = compose.onNodeWithText("Pausar").performScrollTo().performClick()
        fun showRoom() = compose.onNodeWithTag("pet_room_scroll").performScrollToIndex(1)
        click("pet_room_sala_juegos")
        showRoom()
        compose.onNodeWithTag("arcade_resume_count").assertDoesNotExist()
        click("arcade_color_sort")
        click("sort_tube_0")
        click("sort_tube_2")
        pause()
        click("arcade_logic")
        click("arcade_choice_0")
        click("arcade_check")
        pause()
        click("arcade_pattern")
        click("arcade_choice_1")
        pause()
        click("arcade_expedition")
        click("expedition_tile_1")
        click("expedition_tile_6")
        pause()
        showRoom()
        click("arcade_shop_goal")
        showRoom()
        click("shop_return_arcade")
        showRoom()
        compose.onNodeWithTag("arcade_resume_count").assertTextContains("Partidas para reanudar: 4")
        click("arcade_expedition")
        compose.onNodeWithTag("expedition_lives").assertTextContains("♥ ♥ ♡", substring = true)
        pause()
        click("arcade_pattern")
        compose.onNodeWithTag("arcade_check").assertIsEnabled().assertTextContains("Comprobar")
        pause()
        click("arcade_logic")
        click("arcade_check")
        compose.onNodeWithText("Reto 2 de 3").assertExists()
        pause()
        click("arcade_color_sort")
        compose.onNodeWithText("Deshacer").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Tubo 3, vacío").assertExists()
    }

    @Test fun onlyDistinctLessonsFromTheActiveProfileUnlockGames() {
        val owner = "ana"
        val topic = com.example.data.model.LearningTopic(id = "fractions", userId = owner,
            title = "Fracciones", completedLessons = 1L)
        val topics = mutableStateOf(listOf(
            topic.copy(userId = "luz", completedLessons = 8L),
            topic, topic,
            topic.copy(id = "foreign", userId = "luz", completedLessons = 8L),
            topic.copy(id = "", completedLessons = 8L)
        ))
        val launched = mutableListOf<String>()
        compose.setContent {
            val data = com.example.ui.viewmodel.DashboardData(
                profile = com.example.data.model.StudentProfile(userId = owner, age = 20L, level = 1L),
                pet = VirtualPet(userId = owner), topics = topics.value
            )
            PetWorldScreen(data, { _, _ -> }, {}, {}, { launched.add(it.userId) }, {})
        }
        compose.onNodeWithTag("pet_room_sala_juegos").performScrollTo().performClick()
        compose.onNodeWithTag("pet_room_scroll").performScrollToIndex(1)
        compose.onNodeWithText("Clases completadas: 1 · Nivel 1").assertExists()
        compose.onNodeWithTag("arcade_memory").assertIsEnabled()
        for (game in listOf("color_sort", "pattern", "expedition", "logic")) {
            compose.onNodeWithTag("arcade_$game").assertIsNotEnabled()
        }
        compose.onNodeWithTag("sala_minigame_foreign").assertDoesNotExist()
        compose.onNodeWithTag("sala_minigame_fractions").performScrollTo().performClick()
        compose.runOnIdle {
            check(launched == listOf(owner))
            topics.value = topics.value + topic.copy(id = "equations", title = "Ecuaciones")
        }
        compose.onNodeWithText("Clases completadas: 2 · Nivel 1").assertExists()
        compose.onNodeWithTag("arcade_color_sort").assertIsEnabled()
        compose.onNodeWithTag("arcade_pattern").assertIsNotEnabled()
    }

    @Test fun pantryOnlyShowsTheActiveOwnersFood() {
        val fruit = InventoryItem(userId = "ana", catalogId = "fruta_lulo",
            category = ShopCategory.COMIDA.key, name = "Lulo", quantity = 2L)
        val data = com.example.ui.viewmodel.DashboardData(
            profile = com.example.data.model.StudentProfile(userId = "ana", age = 20L),
            pet = VirtualPet(userId = "ana"),
            inventory = listOf(fruit, fruit.copy(userId = "luz", quantity = 7L))
        )
        compose.setContent { PetWorldScreen(data, { _, _ -> }, {}, {}, {}, {}) }
        compose.onNodeWithTag("pet_room_scroll").performScrollToIndex(1)
        compose.onNodeWithText("Lulo (x2)").assertExists()
        compose.onNodeWithText("Lulo (x7)").assertDoesNotExist()
    }

    @Test fun uniqueItemAcquiredDuringConfirmationStaysBlockedAfterBalanceRecovers() {
        val owner = "inventory-refresh"
        val pet = mutableStateOf(VirtualPet(userId = owner))
        val item = requireNotNull(ShopCatalog.byId("decoracion_habitacion"))
        val owned = InventoryItem(userId = owner, catalogId = item.catalogId,
            category = item.category.key, quantity = 1L)
        val inventory = mutableStateOf(emptyList<InventoryItem>())
        val balance = mutableStateOf(item.price)
        compose.setContent {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                TiendaRoomSection(pet.value, balance.value, emptyList(),
                    inventory.value, item.category, {}, { error("Compra duplicada") })
            }
        }
        compose.onNodeWithTag("shop_buy_${item.catalogId}").performScrollTo().performClick()
        compose.onNodeWithText("Comprar").performClick()
        compose.runOnIdle { inventory.value = listOf(owned.copy(userId = "other")) }
        compose.onNodeWithTag("shop_confirm").assertIsEnabled()
        compose.runOnIdle {
            pet.value = pet.value.copy(equippedDecor = item.catalogId)
        }
        compose.onNodeWithTag("shop_confirm").assertIsNotEnabled()
        compose.runOnIdle {
            pet.value = VirtualPet(userId = owner)
            inventory.value = listOf(owned)
            balance.value = 0L
        }
        compose.onNodeWithText("Ya tienes ${item.name} en tu colección.", substring = true).assertExists()
        compose.onNodeWithTag("shop_confirm").assertIsNotEnabled()
        compose.runOnIdle { balance.value = item.price }
        compose.onNodeWithTag("shop_confirm").assertIsNotEnabled()
        compose.onNodeWithText("Cancelar").performClick()
        compose.onNodeWithTag("shop_confirm").assertDoesNotExist()
    }

    @Test fun wardrobeDropsLostItemsAndIsolatesRestoredPreviews() {
        val glasses = requireNotNull(ShopCatalog.byId("accesorio_gafas_estudio"))
        val owner = mutableStateOf("ana")
        val item = InventoryItem(userId = "ana", catalogId = glasses.catalogId,
            category = glasses.category.key, quantity = 1L)
        val inventory = mutableStateOf(listOf(item))
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                HabitacionRoomSection(VirtualPet(userId = owner.value), inventory.value) {
                    error("No se solicitó equipar")
                }
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        val equip = compose.onNodeWithTag("wardrobe_equip")
        click("wardrobe_category_${glasses.category.key}")
        click("wardrobe_preview_${glasses.catalogId}")
        restoration.emulateSavedInstanceStateRestore()
        equip.assertIsEnabled()
        compose.runOnIdle { inventory.value = listOf(item.copy(quantity = 0L)) }
        equip.assertDoesNotExist()
        compose.runOnIdle { inventory.value = listOf(item) }
        equip.assertDoesNotExist()
        click("wardrobe_preview_${glasses.catalogId}")
        compose.runOnIdle { owner.value = "luz" }
        equip.assertDoesNotExist()
        click("wardrobe_category_${glasses.category.key}")
        click("wardrobe_preview_${glasses.catalogId}")
        equip.assertIsNotEnabled()
        restoration.emulateSavedInstanceStateRestore()
        equip.assertIsNotEnabled()
    }

    @Test fun wardrobeSwitchPersistsIntoShopAfterRoomReopens() {
        ProfileRoomFixture().use { fx ->
            val repo = KianiEducationRepository(fx.db)
            val sprout = "accesorio_brote_mochi"
            val jacket = "ropa_basica"
            val glasses = requireNotNull(ShopCatalog.byId("accesorio_gafas_estudio"))
            val owner = runBlocking {
                val id = repo.register("Estudiante", "primaria")
                repo.saveDiagnostic(id, LearningProfileAnalysis("experiencial", emptyList(),
                    emptyMap(), emptyList(), emptyList(), "Perfil inicial", 0))
                repo.hatch(id, "Mochi")
                val stock = JSONArray()
                for (code in listOf(sprout, glasses.catalogId, jacket)) {
                    stock.put(JSONObject().put("id", code).put("quantity", 1))
                }
                KianiRoomSyncStore(fx.db, fx.vault).saveWallet(id, JSONObject()
                    .put("balance", glasses.price + 7L).put("stock", stock)
                    .put("ledger", JSONArray()).put("consumptions", JSONArray()))
                repo.equip(id, jacket, repo.wallet(id))
                repo.equip(id, sprout, repo.wallet(id))
                id
            }
            val wallet = runBlocking { repo.wallet(owner) }
            val pet = mutableStateOf(runBlocking { requireNotNull(repo.dashboard(owner).second) })
            val inventory = mutableStateOf(wallet.inventory)
            RuntimeEnvironment.getApplication().shopGoal(owner).select(glasses.catalogId)
            var selected: InventoryItem? = null
            compose.setContent {
                val data = com.example.ui.viewmodel.DashboardData(
                    profile = com.example.data.model.StudentProfile(userId = owner, age = 20L, eduCoins = wallet.balance),
                    pet = pet.value, inventory = inventory.value
                )
                PetWorldScreen(data, { _, _ -> }, { error("Compra inesperada") }, { selected = it }, {}, {})
            }
            fun room(tag: String) {
                compose.onNodeWithTag(tag).performScrollTo().performClick()
                compose.onNodeWithTag("pet_room_scroll").performScrollToIndex(1)
            }
            room("pet_room_habitacion")
            compose.onNodeWithTag("wardrobe_category_${glasses.category.key}").performScrollTo().performClick()
            compose.onNodeWithTag("wardrobe_category_${glasses.category.key}").assertIsSelected()
            compose.onNodeWithTag("wardrobe_preview_${glasses.catalogId}").performScrollTo().performClick()
            compose.onNodeWithTag("wardrobe_status").assertTextEquals("Prueba: ${glasses.name}")
            val original = requireNotNull(ShopCatalog.byId(sprout))
            compose.onNodeWithTag("wardrobe_replacement").assertTextContains(original.name, substring = true)
                .assertTextContains(glasses.name, substring = true)
            compose.onNodeWithText("Cancelar prueba").performScrollTo().performClick()
            compose.onNodeWithTag("wardrobe_replacement").assertDoesNotExist()
            compose.onNodeWithTag("wardrobe_status").assertTextEquals("En uso: ${original.name}")
            compose.runOnIdle { check(selected == null) }
            compose.onNodeWithTag("wardrobe_preview_${glasses.catalogId}").performScrollTo().performClick()
            compose.onNodeWithTag("wardrobe_equip").performScrollTo().performClick()
            val entry = compose.runOnIdle { requireNotNull(selected) }
            val updated = runBlocking {
                repo.equip(owner, entry.catalogId, wallet)
                requireNotNull(repo.dashboard(owner).second)
            }
            compose.runOnIdle { pet.value = updated }
            compose.onNodeWithTag("wardrobe_status").assertTextEquals("En uso: ${glasses.name}")
            compose.onNodeWithTag("wardrobe_replacement").assertDoesNotExist()
            check(updated.equippedOutfit == jacket)
            compose.runOnIdle { inventory.value = emptyList() }
            fx.reopen()
            val fresh = KianiEducationRepository(fx.db)
            val restored = runBlocking { requireNotNull(fresh.dashboard(owner).second) }
            val reloaded = runBlocking { fresh.wallet(owner) }
            check(restored.equippedOutfit == jacket)
            check(restored.equippedAccessory == glasses.catalogId)
            check(reloaded == wallet)
            check(reloaded.inventory.map { it.catalogId }.toSet() == setOf(sprout, glasses.catalogId, jacket))
            compose.runOnIdle { pet.value = restored }
            room("pet_room_tienda")
            compose.onNodeWithTag("shop_goal_detail").performScrollTo().performClick()
            compose.onNodeWithTag("shop_equip").assertDoesNotExist()
            compose.onNodeWithText("Comprar").assertDoesNotExist()
            compose.onNodeWithTag("shop_wait_inventory").assertExists()
            compose.runOnIdle { inventory.value = reloaded.inventory }
            compose.onNodeWithTag("shop_wait_inventory").assertDoesNotExist()
            compose.onNodeWithTag("shop_preview_status").assertTextEquals("Mochi ya usa ${glasses.name}.")
            compose.onNodeWithTag("shop_equip").assertTextEquals("Desequipar")
        }
    }

    @Test fun accessoryPreviewLeavesCurrentItemUntilExplicitSwitch() {
        val owner = "accessory-switch"
        val sprout = requireNotNull(ShopCatalog.byId("accesorio_brote_mochi"))
        val glasses = requireNotNull(ShopCatalog.byId("accesorio_gafas_estudio"))
        val stock = listOf(sprout, glasses).map {
            InventoryItem(userId = owner, catalogId = it.catalogId, category = it.category.key, quantity = 1L)
        }
        val pet = mutableStateOf(VirtualPet(userId = owner, equippedAccessory = sprout.catalogId,
            equippedOutfit = "ropa_basica"))
        val changes = mutableListOf<String>()
        compose.setContent {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                TiendaRoomSection(pet.value, 0L, emptyList(), stock, glasses.category, {},
                    onBuy = { error("Compra inesperada") }, onEquip = {
                        changes.add(it.catalogId)
                        pet.value = pet.value.copy(equippedAccessory = it.catalogId)
                    })
            }
        }
        fun open(id: String) = compose.onNodeWithTag("shop_buy_$id").performScrollTo().performClick()
        for ((from, to) in listOf(sprout to glasses, glasses to sprout)) {
            open(to.catalogId)
            compose.onNodeWithTag("shop_preview_status")
                .assertTextEquals("Vista previa de ${to.name}. Mochi sigue usando ${from.name}.")
            compose.onNodeWithText("Cerrar").performClick()
            compose.runOnIdle { check(pet.value.equippedAccessory == from.catalogId) }
            open(to.catalogId)
            compose.onNodeWithTag("shop_equip").assertTextEquals("Equipar").performClick()
            open(to.catalogId)
            compose.onNodeWithTag("shop_preview_status").assertTextEquals("Mochi ya usa ${to.name}.")
            compose.onNodeWithTag("shop_equip").assertTextEquals("Desequipar")
            compose.onNodeWithText("Cerrar").performClick()
        }
        compose.runOnIdle {
            check(changes == listOf(glasses.catalogId, sprout.catalogId))
            check(pet.value.equippedOutfit == "ropa_basica")
        }
    }

    @Test fun changingBalanceRequiresExplicitConfirmationAtExactPrice() {
        val item = requireNotNull(ShopCatalog.byId("decoracion_habitacion"))
        val balance = mutableStateOf(item.price - 1L)
        val purchases = mutableListOf<String>()
        compose.setContent {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                TiendaRoomSection(VirtualPet(userId = "changing-balance"), balance.value, emptyList(),
                    emptyList(), item.category, {}, { purchases.add(it.catalogId) })
            }
        }
        compose.onNodeWithTag("shop_buy_${item.catalogId}").performScrollTo().performClick()
        compose.onNodeWithTag("shop_detail_block").assertTextEquals("Te falta 1 Koin.")
        compose.onNodeWithText("Comprar").assertIsNotEnabled()
        compose.runOnIdle { balance.value = item.price }
        compose.onNodeWithTag("shop_detail_block").assertDoesNotExist()
        compose.onNodeWithTag("shop_detail_balance").assertTextContains("precio exacto", substring = true)
        compose.onNodeWithTag("shop_confirm").assertDoesNotExist()
        compose.onNodeWithText("Comprar").assertIsEnabled().performClick()
        compose.runOnIdle { balance.value = item.price - 1L }
        compose.onNodeWithTag("shop_confirm").assertIsNotEnabled()
        compose.runOnIdle { balance.value = item.price }
        compose.onNodeWithText("te quedarían 0 Koins", substring = true).assertExists()
        compose.runOnIdle { check(purchases.isEmpty()) }
        compose.onNodeWithTag("shop_confirm").assertIsEnabled().performClick()
        compose.runOnIdle { check(purchases == listOf(item.catalogId)) }
    }

    @Test fun oneKoinShortReturnsToPausedGameWithoutSpending() {
        val owner = "shop-shortfall"
        val item = requireNotNull(ShopCatalog.byId("decoracion_habitacion"))
        RuntimeEnvironment.getApplication().shopGoal(owner).select(item.catalogId)
        val wallet = com.example.data.local.OfflineWallet.read()
        wallet.reward("fractions", item.price - 1L)
        val before = wallet.display(owner)
        val data = com.example.ui.viewmodel.DashboardData(
            profile = com.example.data.model.StudentProfile(userId = owner, age = 20L, eduCoins = before.balance),
            pet = VirtualPet(userId = owner), inventory = before.inventory, transactions = before.transactions
        )
        compose.setContent {
            PetWorldScreen(data, { _, _ -> }, { error("Compra sin saldo") }, {}, {}, {})
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        fun showRoom() = compose.onNodeWithTag("pet_room_scroll").performScrollToIndex(1)
        click("pet_room_sala_juegos")
        showRoom()
        click("arcade_memory")
        click("memory_tile_0")
        compose.onNodeWithText("Pausar").performScrollTo().performClick()
        showRoom()
        click("arcade_shop_goal")
        showRoom()
        click("shop_goal_detail")
        compose.onNodeWithTag("shop_detail_balance").assertTextEquals("Saldo disponible: ${before.balance} Koins")
        compose.onNodeWithTag("shop_detail_block").assertTextEquals("Te falta 1 Koin.")
        compose.onNodeWithText("Comprar").assertIsNotEnabled()
        compose.onNodeWithTag("shop_confirm").assertDoesNotExist()
        compose.onNodeWithText("Cerrar").performClick()
        showRoom()
        click("shop_return_arcade")
        showRoom()
        compose.onNodeWithTag("arcade_goal_receipt").assertDoesNotExist()
        compose.onNodeWithText("Lecciones completadas: 0 · Saldo: ${before.balance} Koins").assertExists()
        click("arcade_memory")
        compose.onNodeWithTag("memory_tile_0").assertIsNotEnabled()
        compose.runOnIdle {
            val after = wallet.display(owner)
            check(before.transactions == after.transactions && before.inventory == after.inventory)
        }
    }

    @Test fun confirmedGoalPurchaseSurvivesWalletReloadAndKeepsMemory() {
        val owner = "shop-wallet"
        val item = requireNotNull(ShopCatalog.byId("decoracion_habitacion"))
        RuntimeEnvironment.getApplication().shopGoal(owner).select(item.catalogId)
        val wallet = com.example.data.local.OfflineWallet.read()
        wallet.reward("fractions", item.price + 7L)
        val view = mutableStateOf(wallet.display(owner))
        compose.setContent {
            val snapshot = view.value
            val data = com.example.ui.viewmodel.DashboardData(
                profile = com.example.data.model.StudentProfile(userId = owner, age = 20L, level = 3L, eduCoins = snapshot.balance),
                pet = VirtualPet(userId = owner), inventory = snapshot.inventory, transactions = snapshot.transactions
            )
            PetWorldScreen(data, { _, _ -> }, { offer ->
                wallet.buy(offer.catalogId, "order-room")
                view.value = com.example.data.local.OfflineWallet.read(org.json.JSONObject(wallet.encode())).display(owner)
            }, {}, {}, {})
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        fun showRoom() = compose.onNodeWithTag("pet_room_scroll").performScrollToIndex(1)
        fun checkAccess() {
            for (game in listOf("memory", "pattern", "color_sort")) {
                compose.onNodeWithTag("arcade_$game").assertIsEnabled()
            }
            for (game in listOf("logic", "expedition")) {
                compose.onNodeWithTag("arcade_$game").assertIsNotEnabled()
            }
        }
        click("pet_room_sala_juegos")
        showRoom()
        compose.onNodeWithTag("arcade_goal_receipt").assertDoesNotExist()
        checkAccess()
        click("arcade_memory")
        click("memory_tile_0")
        compose.onNodeWithText("Pausar").performScrollTo().performClick()
        showRoom()
        compose.runOnIdle { check(view.value.balance == item.price + 7L) }
        click("arcade_shop_goal")
        showRoom()
        click("shop_goal_detail")
        compose.onNodeWithText("Comprar").performClick()
        compose.onNodeWithTag("shop_confirm").performClick()
        showRoom()
        click("shop_return_arcade")
        showRoom()
        compose.onNodeWithText("Objetivo cumplido. Ya está en tu colección.").assertExists()
        compose.onNodeWithText("Lecciones completadas: 0 · Saldo: 7 Koins").assertExists()
        compose.onNodeWithTag("arcade_goal_receipt").assertTextContains("Compra registrada por ${item.price} Koins")
        compose.runOnIdle {
            check(view.value.inventory.single().quantity == 1L)
            check(view.value.transactions.count { it.txType == "spend" } == 1)
        }
        checkAccess()
        click("arcade_memory")
        compose.onNodeWithTag("memory_tile_0").assertIsNotEnabled()
        compose.onNodeWithText("Pausar").performScrollTo().performClick()
        showRoom()
        checkAccess()
        compose.runOnIdle {
            check(view.value.balance == 7L)
            check(view.value.transactions.count { it.txType == "spend" } == 1)
        }
    }

    @Test fun memorySurvivesShopVisitAndRecreation() {
        val owner = "memory-shop"
        val item = requireNotNull(ShopCatalog.byId("decoracion_habitacion"))
        RuntimeEnvironment.getApplication().shopGoal(owner).select(item.catalogId)
        val category = mutableStateOf<ShopCategory?>(null)
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            val sessions = rememberSaveableStateHolder()
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (category.value == null) {
                    ArcadeShopGoal(owner, 0L, item.price, emptyList()) { category.value = it }
                    MochiArcadeSection(0L, 1L, owner, sessions)
                } else {
                    ArcadeReturnButton { category.value = null }
                    TiendaRoomSection(VirtualPet(userId = owner), item.price, emptyList(),
                        emptyList(), category.value, {}, { error("Compra inesperada") })
                }
            }
        }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        click("arcade_memory")
        click("memory_tile_0")
        compose.onNodeWithText("Pausar").performScrollTo().performClick()
        click("arcade_shop_goal")
        compose.onNodeWithTag("shop_goal_detail").assertExists()
        restoration.emulateSavedInstanceStateRestore()
        click("shop_return_arcade")
        compose.onNodeWithTag("arcade_memory").assertTextContains("Reanudar", substring = true)
        click("arcade_memory")
        compose.onNodeWithTag("memory_tile_0").assertIsNotEnabled()
        compose.onNodeWithTag("memory_tile_1").assertIsEnabled()
    }

    @Test fun arcadeShowsOnePracticeRewardAfterRetryAndRoomRestart() {
        ProfileRoomFixture().use { fx ->
            val card = com.example.ui.components.OfflineLearningLibrary.cards.first()
            val total = requireNotNull(com.example.ui.components.OfflineLearningLibrary.open(card.id)).questions.size
            val owner = runBlocking {
                val repo = KianiEducationRepository(fx.db)
                val id = repo.register("Estudiante", "primaria")
                repo.saveDiagnostic(id, LearningProfileAnalysis("experiencial", emptyList(), emptyMap(),
                    emptyList(), emptyList(), "Perfil inicial", 0))
                repo.hatch(id, "Mochi")
                repo.addTopics(id, card.title)
                id
            }
            fun snapshot(attempt: String, correct: Int) = runBlocking {
                val repo = KianiEducationRepository(fx.db)
                repo.recordPractice(owner, attempt, card.id, com.example.data.model.EvaluationType.QUIZ_LECCION,
                    correct, total)
                val (profile, pet) = repo.dashboard(owner)
                val wallet = repo.offlineWallet(owner)
                com.example.ui.viewmodel.DashboardData(profile = profile.copy(eduCoins = wallet.balance),
                    pet = pet, topics = repo.learning(owner).first, transactions = wallet.transactions)
            }
            val state = mutableStateOf(snapshot("failed", 0))
            RuntimeEnvironment.getApplication().shopGoal(owner).select("fruta_lulo")
            compose.setContent { PetWorldScreen(state.value, { _, _ -> }, {}, {}, {}, {}) }
            compose.onNodeWithTag("pet_room_sala_juegos").performScrollTo().performClick()
            compose.onNodeWithTag("pet_room_scroll").performScrollToIndex(1)
            compose.onNodeWithTag("arcade_practice_reward").assertDoesNotExist()
            compose.onNodeWithText("Lecciones completadas: 0 · Saldo: 0 Koins").assertExists()
            val passed = snapshot("passed", total)
            val reward = passed.transactions.single()
            check(reward.amount > 0 && reward.referenceKey == card.id)
            val title = passed.topics.single { it.id == card.id }.title
            fun verify(data: com.example.ui.viewmodel.DashboardData) {
                check(data.transactions == passed.transactions)
                compose.runOnIdle { state.value = data }
                compose.onNodeWithTag("arcade_practice_reward")
                    .assertTextEquals("Última práctica recompensada · $title · +${reward.amount} Koins")
                compose.onNodeWithText("Lecciones completadas: 1 · Saldo: ${reward.amount} Koins").assertExists()
            }
            verify(passed)
            fx.reopen()
            verify(snapshot("passed", total))
            verify(snapshot("review", total))
        }
    }

    @Test fun arcadeMatchesRestoredReceiptByOwnerAndItemWithoutLosingOperationId() {
        ProfileRoomFixture().use { fx ->
            val purchase = requireNotNull(javaClass.getResourceAsStream("/kiani-shop-receipt.json"))
                .bufferedReader().use { JSONObject(it.readText()) }
            val item = requireNotNull(ShopCatalog.byId(purchase.getString("item")))
            val owner = runBlocking {
                val id = KianiEducationRepository(fx.db).register("Estudiante", "primaria")
                val stock = JSONObject().put("id", item.catalogId).put("quantity", 1)
                KianiRoomSyncStore(fx.db, fx.vault).saveWallet(id, JSONObject()
                    .put("balance", purchase.getLong("balanceAfter")).put("stock", JSONArray().put(stock))
                    .put("ledger", JSONArray().put(purchase)).put("consumptions", JSONArray()))
                id
            }
            fx.reopen()
            val wallet = runBlocking { KianiEducationRepository(fx.db).wallet(owner) }
            val receipt = wallet.transactions.single()
            check(receipt.id == purchase.getString("id") && receipt.referenceKey == item.catalogId)
            check(receipt.createdAt?.toDate()?.time == purchase.getLong("createdAt"))
            check(receipt.balanceAfter == wallet.balance && receipt.amount == item.price)
            val other = "receipt-other"
            val active = mutableStateOf(owner)
            val app = RuntimeEnvironment.getApplication()
            for (id in listOf(owner, other)) app.shopGoal(id).select(item.catalogId)
            val inventory = wallet.inventory + wallet.inventory.single().copy(userId = other)
            val history = listOf(
                receipt.copy(id = "other-item", referenceKey = "ropa_basica", amount = 12L),
                receipt.copy(id = "other-owner", userId = other, amount = item.price + 1L),
                receipt
            )
            compose.setContent {
                ArcadeShopGoal(active.value, 0L, wallet.balance, inventory, history) {}
            }
            compose.onNodeWithTag("arcade_goal_receipt")
                .assertTextEquals("Compra registrada por ${item.price} Koins")
            compose.runOnIdle { active.value = other }
            compose.onNodeWithTag("arcade_goal_receipt")
                .assertTextEquals("Compra registrada por ${item.price + 1L} Koins")
        }
    }

    @Test fun arcadeRecognizesOnlyTheCurrentProfilesEquipmentBeforeInventoryArrives() {
        val owner = mutableStateOf("arcade-glasses")
        val item = requireNotNull(ShopCatalog.byId("accesorio_gafas_estudio"))
        val pet = VirtualPet(userId = owner.value, equippedAccessory = item.catalogId)
        val app = RuntimeEnvironment.getApplication()
        app.shopGoal(owner.value).select(item.catalogId)
        app.shopGoal("arcade-second").select(item.catalogId)
        compose.setContent {
            ArcadeShopGoal(owner.value, 1L, item.price, emptyList(), pet = pet) {}
        }
        val fulfilled = "Objetivo cumplido. Ya está en tu colección."
        val affordable = "Ya puedes comprar este artículo."
        compose.onNodeWithText(fulfilled).assertExists()
        compose.onNodeWithText(affordable).assertDoesNotExist()
        compose.onNodeWithTag("arcade_goal_receipt").assertDoesNotExist()
        compose.runOnIdle { owner.value = "arcade-second" }
        compose.onNodeWithText(fulfilled).assertDoesNotExist()
        compose.onNodeWithText(affordable).assertExists()
        compose.runOnIdle { owner.value = pet.userId }
        compose.onNodeWithText(fulfilled).assertExists()
    }

    @Test fun arcadeGoalTracksLearningAndBalanceWithoutMixingProfiles() {
        val owner = mutableStateOf("arcade-owner")
        val item = requireNotNull(ShopCatalog.byId("decoracion_habitacion"))
        RuntimeEnvironment.getApplication().shopGoal(owner.value).select(item.catalogId)
        val balance = mutableStateOf(0L)
        val opened = mutableListOf<ShopCategory>()
        val foreign = InventoryItem(userId = "other", catalogId = item.catalogId,
            category = item.category.key, quantity = 1L)
        compose.setContent {
            ArcadeShopGoal(owner.value, 7L, balance.value, listOf(foreign)) { opened.add(it) }
        }
        compose.onNodeWithText("Lecciones completadas: 7 · Saldo: 0 Koins").assertExists()
        compose.onNodeWithText("Ya puedes comprar este artículo.").assertDoesNotExist()
        compose.runOnIdle { balance.value = item.price }
        compose.onNodeWithText("Ya puedes comprar este artículo.").assertExists()
        compose.onNodeWithTag("arcade_shop_goal").performClick()
        compose.runOnIdle {
            check(opened == listOf(item.category))
            owner.value = "other"
        }
        compose.onNodeWithTag("arcade_shop_goal").assertDoesNotExist()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w640dp-h320dp-land")
    fun shortShopDialogsKeepActionsAvailableWhileReading() {
        val item = requireNotNull(ShopCatalog.byId("decoracion_habitacion"))
        val purchases = mutableListOf<String>()
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.6f)) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    TiendaRoomSection(VirtualPet(userId = "short-shop"), item.price, emptyList(),
                        emptyList(), item.category, {}, { purchases.add(it.catalogId) })
                }
            }
        }
        fun openConfirmation() {
            compose.onNodeWithTag("shop_buy_${item.catalogId}").performScrollTo().performClick()
            compose.onNodeWithText(item.effectSummary).performScrollTo().assertIsDisplayed()
            compose.onNodeWithText("Comprar").assertIsDisplayed().performClick()
            compose.onNodeWithText("te quedarían 0 Koins", substring = true)
                .performScrollTo().assertIsDisplayed()
        }
        openConfirmation()
        compose.onNodeWithText("Cancelar").assertIsDisplayed().performClick()
        compose.runOnIdle { org.junit.Assert.assertTrue(purchases.isEmpty()) }
        openConfirmation()
        compose.onNodeWithTag("shop_confirm").assertIsDisplayed().performClick()
        compose.runOnIdle { org.junit.Assert.assertEquals(listOf(item.catalogId), purchases) }
    }

    @Test fun narrowShopSupportsPagingAndFilteringWithLargeText() {
        val owner = "narrow-shop"
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.6f)) {
                Column(Modifier.width(240.dp).verticalScroll(rememberScrollState())) {
                    TiendaRoomSection(VirtualPet(userId = owner), 0L, emptyList(), emptyList(),
                        null, {}, { error("Compra inesperada") })
                }
            }
        }
        fun button(index: Int) = compose.onNodeWithTag("shop_buy_${ShopCatalog.items[index].catalogId}")
        button(0).performScrollTo().assertIsDisplayed()
        org.junit.Assert.assertTrue(button(1).fetchSemanticsNode().positionInRoot.y >
            button(0).fetchSemanticsNode().positionInRoot.y)
        compose.onNodeWithText("Siguiente").performScrollTo().assertIsDisplayed().performClick()
        button(8).assertExists()
        button(0).assertDoesNotExist()
        compose.onNodeWithText("Anterior").performScrollTo().assertIsDisplayed().performClick()
        button(0).assertExists()
        for (label in listOf("Mis artículos", "A mi alcance")) {
            compose.onNodeWithText(label).performScrollTo().assertIsDisplayed().performClick()
            compose.onNodeWithText("Limpiar filtros").performScrollTo().performClick()
            button(0).assertExists()
        }
    }

    @Test fun narrowWardrobeWrapsActionsWithLargeTextAndProtectsUnownedItems() {
        val owned = mutableStateOf(true)
        val calls = mutableListOf<String>()
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.6f)) {
                Column(Modifier.width(240.dp).verticalScroll(rememberScrollState())) {
                    WardrobeActions(owned.value, owned.value,
                        onCancel = { calls.add("cancel") }, onEquip = { calls.add("equip") })
                }
            }
        }
        val remove = compose.onNodeWithText("Desequipar")
        val cancel = compose.onNodeWithText("Cancelar prueba")
        remove.assertIsDisplayed().assertWidthIsAtLeast(48.dp)
        cancel.assertIsDisplayed().assertWidthIsAtLeast(48.dp)
        org.junit.Assert.assertTrue(cancel.fetchSemanticsNode().boundsInRoot.top >=
            remove.fetchSemanticsNode().boundsInRoot.bottom)
        remove.performClick()
        compose.runOnIdle { owned.value = false }
        compose.onNodeWithText("Equipar").assertIsNotEnabled()
        cancel.performClick()
        compose.runOnIdle { org.junit.Assert.assertEquals(listOf("equip", "cancel"), calls) }
    }

    @Test fun previewChangesOnlyTheSelectedLayerAndCancelRestoresTheRoom() {
        val pet = VirtualPet(userId = "preview")
        val lamp = requireNotNull(ShopCatalog.byId("decoracion_habitacion"))
        val preview = mutableStateOf(pet.previewing(lamp))
        compose.setContent { RoomDecoration(preview.value.equippedDecor, Modifier.size(150.dp)) }
        compose.onNodeWithContentDescription(lamp.name).assertIsDisplayed()
        compose.runOnIdle {
            org.junit.Assert.assertEquals(pet.copy(equippedDecor = lamp.catalogId), preview.value)
            preview.value = pet.previewing(null)
        }
        compose.onNodeWithContentDescription(lamp.name).assertDoesNotExist()
        val decorated = pet.previewing(lamp)
        for (item in ShopCatalog.items) {
            val expected = when (item.category) {
                ShopCategory.SKIN -> decorated.copy(equippedSkin = item.catalogId)
                ShopCategory.ROPA -> decorated.copy(equippedOutfit = item.catalogId)
                ShopCategory.ACCESORIO -> decorated.copy(equippedAccessory = item.catalogId)
                else -> continue
            }
            org.junit.Assert.assertEquals(expected, decorated.previewing(item))
        }
    }

    @Test fun purchasedPaletteRespectsContrastAndProfileOwnership() {
        val owner = mutableStateOf("student")
        val stock = mutableStateOf(emptyList<InventoryItem>())
        val settings = mutableStateOf(com.example.data.preferences.AccessibilitySettings(
            themeMode = com.example.data.preferences.ThemeMode.LIGHT))
        var primary = androidx.compose.ui.graphics.Color.Unspecified
        compose.setContent {
            com.example.ui.theme.MentiTheme(accessibility = settings.value) {
                val color = androidx.compose.material3.MaterialTheme.colorScheme.primary
                androidx.compose.runtime.SideEffect { primary = color }
                Column {
                    AccentPicker(owner.value, stock.value, settings.value) {
                        settings.value = settings.value.copy(accentTheme = it)
                    }
                }
            }
        }
        compose.onNodeWithText("Esmeralda").assertDoesNotExist()
        val original = compose.runOnIdle {
            stock.value = listOf(InventoryItem(userId = "student", catalogId = "ventaja_tema_interfaz",
                category = "ventaja", quantity = 1L))
            primary
        }
        compose.onNodeWithText("Esmeralda").performClick().assertIsSelected()
        compose.runOnIdle {
            check(primary != original)
            settings.value = settings.value.copy(highContrast = true)
        }
        compose.onNodeWithText("El alto contraste tiene prioridad", substring = true).assertExists()
        val contrast = compose.runOnIdle { primary }
        compose.onNodeWithText("Atardecer").performClick().assertIsSelected()
        compose.runOnIdle {
            check(primary == contrast)
            settings.value = settings.value.copy(highContrast = false)
        }
        compose.runOnIdle {
            check(primary != contrast && primary != original)
            owner.value = "other"
        }
        compose.onNodeWithText("Atardecer").assertDoesNotExist()
    }

    @Test fun missionRequiresOwnedPassAndCanBeReplayedWithoutPaying() {
        val item = requireNotNull(ShopCatalog.byId("ventaja_mision_especial"))
        val owner = mutableStateOf("other")
        compose.setContent {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                val pass = InventoryItem(userId = owner.value, catalogId = item.catalogId,
                    category = item.category.key, quantity = 1L)
                TiendaRoomSection(VirtualPet(userId = "student"), 0L, emptyList(), listOf(pass),
                    item.category, {}, onBuy = { error("Unexpected debit") })
            }
        }
        compose.onNodeWithTag("mission_start").assertDoesNotExist()
        compose.runOnIdle { owner.value = "student" }
        fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
        click("mission_start")
        repeat(3) { click("mission_poster") }
        repeat(2) { click("mission_table") }
        compose.onNodeWithText("Gastaste 19 y reservaste 5", substring = true).assertExists()
        compose.onNodeWithText("Cerrar misión").performClick()
        click("mission_start")
        compose.onNodeWithText("Carteles a 3 créditos · 0").assertExists()
    }

    @Test fun ownedClothingCanBeEquippedAndRemovedWithoutBuyingAgain() {
        val owner = "shop-outfit"
        val item = ShopCatalog.items.first { it.category == ShopCategory.ROPA && !it.consumable }
        val stock = InventoryItem(userId = owner, catalogId = item.catalogId, category = item.category.key, quantity = 1L)
        val pet = mutableStateOf(VirtualPet(userId = owner))
        val calls = mutableListOf<InventoryItem>()
        compose.setContent {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                TiendaRoomSection(pet.value, 0L, emptyList(), listOf(stock), item.category, {},
                    onBuy = { error("Compra inesperada") }, onEquip = { calls.add(it) })
            }
        }
        fun open() = compose.onNodeWithTag("shop_buy_${item.catalogId}").performScrollTo().performClick()
        open()
        compose.onNodeWithTag("shop_equip").assertTextEquals("Equipar").performClick()
        compose.runOnIdle {
            org.junit.Assert.assertEquals(listOf(stock), calls)
            pet.value = pet.value.copy(equippedOutfit = item.catalogId)
        }
        open()
        compose.onNodeWithTag("shop_equip").assertTextEquals("Desequipar").performClick()
        compose.runOnIdle { org.junit.Assert.assertEquals(listOf(stock, stock), calls) }
    }

    @Test fun fullGoalRemainsAccessibleOutsideResultsAndSurvivesFilterReset() {
        val owner = "shop-ui"
        val item = requireNotNull(ShopCatalog.byId("fruta_lulo"))
        RuntimeEnvironment.getApplication().shopGoal(owner).select(item.catalogId)
        val category = mutableStateOf<ShopCategory?>(item.category)
        val stock = InventoryItem(userId = owner, catalogId = item.catalogId,
            category = item.category.key, quantity = 999L)
        compose.setContent {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                TiendaRoomSection(VirtualPet(userId = owner), item.price, emptyList(),
                    listOf(stock), category.value, { category.value = it }, { error("Compra inesperada") })
            }
        }
        compose.onNodeWithText("Mis artículos").performScrollTo().performClick()
        compose.onNodeWithText("A mi alcance").performScrollTo().performClick()
        compose.onNodeWithText("No hay artículos con estos filtros.").assertExists()
        compose.onNodeWithTag("shop_goal_detail").performScrollTo().performClick()
        compose.onNodeWithText("Comprar").assertIsNotEnabled()
        compose.onNodeWithText("Cerrar").performClick()
        compose.onNodeWithText("Limpiar filtros").performScrollTo().performClick()
        compose.onNodeWithText("Todos").assertIsSelected()
        compose.onNodeWithText("Mis artículos").assertIsNotSelected()
        compose.onNodeWithText("A mi alcance").assertIsNotSelected()
        compose.onNodeWithText("Mi objetivo: ${item.name}").assertExists()
        compose.onNodeWithText("Limpiar filtros").assertDoesNotExist()
    }
}

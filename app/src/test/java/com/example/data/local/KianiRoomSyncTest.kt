package com.example.data.local

import com.example.ui.viewmodel.retryDashboard

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.sync.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.json.JSONArray
import com.example.data.model.LearningProfileAnalysis
import com.example.data.model.InventoryItem
import com.example.data.preferences.AccessibilityPreferences
import com.example.data.preferences.FontStyleOption
import com.example.data.preferences.ThemeMode
import com.example.domain.pedagogy.PracticeCourse
import com.example.domain.pedagogy.PracticeSchedule
import com.example.ui.components.MochiAudio
import com.example.ui.components.OfflineLearningLibrary
import com.example.ui.components.WaterJourneyComic
import java.util.UUID
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import javax.crypto.spec.SecretKeySpec

@RunWith(RobolectricTestRunner::class)
class KianiRoomSyncTest {
    private val vault=object:SyncVault {
        private val key=SecretKeySpec(ByteArray(32){1},"AES")
        override fun seal(localId:String,plaintext:String)=SyncCrypto.seal(key,localId,plaintext)
        override fun open(localId:String,ciphertext:String)=SyncCrypto.open(key,localId,ciphertext)
    }
    private fun db()=Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(),KianiDatabase::class.java).build()
    @Test fun cleanRestoreKeepsDatesScopedAndPreservesNewerLocalPractice() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences(PracticeSchedule.PREFERENCES, Context.MODE_PRIVATE)
        val id = "clean-review"
        val backup = ScopedPracticeBackup(context)
        val dates = JSONObject().put("$id:grade:primaria:due", 5L).put("$id:grade:secundaria:due", 9L)
        val saved = JSONObject().put("math", dates).put("manga", JSONObject())
        fun due(level: String) = PracticeSchedule.dueKey(PracticeCourse.PERCENTAGE,
            PracticeSchedule.owner(prefs, id, level))
        try {
            assertTrue(prefs.all.keys.none { it.startsWith("$id:") })
            backup.restore(id, saved)
            assertFalse(prefs.contains(due("decimo")))
            assertEquals(9L, prefs.getLong(due("secundaria"), 0L))
            assertEquals(5L, prefs.getLong(due("primaria"), 0L))
            prefs.edit().putLong(due("primaria"), 12L).commit()
            backup.restore(id, saved)
            val exported = backup.snapshot(id).getJSONObject("math")
            assertEquals(2, exported.length())
            assertEquals(12L, exported.getLong("$id:grade:primaria:due"))
            assertEquals(9L, exported.getLong("$id:grade:secundaria:due"))
        } finally {
            val editor = prefs.edit()
            prefs.all.keys.filter { it.startsWith("$id:") }.forEach { editor.remove(it) }
            editor.commit()
        }
    }

    @Test fun portableReviewsRetainBothGradesWhenDestinationStartsInReverseOrder() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val prefs = context.getSharedPreferences("kiani_math_review", android.content.Context.MODE_PRIVATE)
        val backup = ScopedPracticeBackup(context)
        val id = "review-transfer"
        val key = "$id:review_grade"
        try {
            prefs.edit().putString(key, "primaria").putLong("$id:due", 5L)
                .putLong("$id:grade:secundaria:due", 9L).commit()
            val saved = backup.snapshot(id)
            prefs.edit().remove("$id:due").remove("$id:grade:secundaria:due")
                .putString(key, "secundaria").commit()
            backup.restore(id, saved)
            assertEquals(9L, prefs.getLong("$id:due", 0L))
            assertEquals(5L, prefs.getLong("$id:grade:primaria:due", 0L))
        } finally {
            prefs.edit().remove(key).remove("$id:due").remove("$id:grade:primaria:due")
                .remove("$id:grade:secundaria:due").commit()
        }
    }

    @Test fun encryptedSnapshotRestoresAccountWithoutWalletOrCrossAccountOverwrite()=runBlocking {
        val first=db();val second=db()
        try {
            val repo=KianiEducationRepository(first)
            val id=repo.register("Estudiante","autodidacta");repo.addTopics(id,"Matematicas")
            val s=KianiRoomSyncStore(first,vault);val kit=RecoveryKit.create()
            val b=SyncBinding(kit.accountId,SyncCrypto.random(),kit.dataKey,1)
            s.saveBinding(id,b);s.saveWallet(id,JSONObject().put("balance",500))
            val raw=s.snapshot(id)
            assertFalse(raw.contains(kit.dataKey));assertFalse(raw.contains("sync_meta"))
            val envelope=SyncCrypto.snapshotSeal(kit.dataKey,kit.accountId,1,raw)
            assertEquals(raw,SyncCrypto.snapshotOpen(kit.dataKey,kit.accountId,1,envelope))
            assertTrue(runCatching { SyncCrypto.snapshotOpen(kit.dataKey,kit.accountId,2,envelope) }.isFailure)
            val target=KianiRoomSyncStore(second,vault)
            val other=KianiEducationRepository(second).register("Otra persona","primaria")
            assertEquals(id,target.restore(raw,b))
            assertEquals(id,target.activeId())
            assertNotNull(second.records().get(other,"profile","student"))
            assertNull(target.wallet(id))
            assertEquals(raw,target.snapshot(id))
            assertEquals(setOf("fractions", "equations"), KianiEducationRepository(second).learning(id).first.map { it.id }.toSet())
            KianiEducationRepository(second).updateSettings(id,"Nuevo apodo","autodidacta",2,3.0)
            assertTrue(runCatching { target.restore(raw,b) }.exceptionOrNull() is SyncConflict)
            assertEquals("Nuevo apodo",KianiEducationRepository(second).dashboard(id).first.nickname)
            assertEquals(kit,RecoveryKit.parse(kit.encode()))
        } finally {first.close();second.close()}
    }
    @Test fun coordinatorSynchronizesAndPreviewsRecoveryBeforeRevokingDevice()=runBlocking {
        val first=db();val second=db()
        try {
            val repo=KianiEducationRepository(first);val id=repo.register("Estudiante","primaria")
            val source=KianiRoomSyncStore(first,vault);val target=KianiRoomSyncStore(second,vault)
            val kit=RecoveryKit.create();val server=ContractTransport()
            val signer=object:DeviceSigner {
                override fun publicKey()=byteArrayOf(1,2,3)
                override fun sign(challenge:ByteArray)=byteArrayOf(4,5,6)
            }
            val a=KianiSyncCoordinator(source,server,signer);val b=KianiSyncCoordinator(target,server,signer)
            a.enroll(id,kit,SyncCrypto.random())
            assertEquals(1L,server.revision)
            assertFalse(server.ciphertext.contains("Estudiante"))
            repo.updateSettings(id,"Alias nuevo","primaria",2,3.0);a.synchronize(id)
            assertEquals(2L,server.revision)
            a.synchronize(id);assertEquals(2L,server.revision)
            val wrong=kit.copy(dataKey=SyncCrypto.random())
            assertTrue(runCatching { b.recover(wrong,wrong.copy(secret=SyncCrypto.random())) }.isFailure)
            assertEquals(0,server.rotations)
            val next=kit.copy(secret=SyncCrypto.random())
            server.loseRecoveryResponse=true
            assertTrue(runCatching { b.recover(kit,next) }.exceptionOrNull() is java.io.IOException)
            assertEquals(1,server.rotations)
            assertNull(target.binding(id))
            val journalRow=second.records().get("installation","sync_pending_recovery",kit.accountId)!!
            assertFalse(journalRow.payload.contains(next.secret))
            assertFalse(journalRow.payload.contains(kit.dataKey))
            // Recreate the coordinator/store as after process termination.
            val restarted=KianiSyncCoordinator(KianiRoomSyncStore(second,vault),server,signer)
            assertEquals(id,restarted.recover(kit,next))
            assertEquals(1,server.rotations)
            assertNull(target.pendingRecovery(kit.accountId))
            assertEquals("Alias nuevo",KianiEducationRepository(second).dashboard(id).first.nickname)
            assertEquals(2L,target.binding(id)?.revision)
            assertTrue(runCatching { a.synchronize(id) }.isFailure)
            assertTrue(runCatching { b.recover(kit,kit.copy(secret=SyncCrypto.random())) }.isFailure)
            // The unchanged classic screen can generate a fresh replacement after restart.
            val lost=next.copy(secret=SyncCrypto.random())
            server.loseRecoveryResponse=true
            assertTrue(runCatching { b.recover(next,lost) }.exceptionOrNull() is java.io.IOException)
            assertEquals(2,server.rotations)
            val fresh=next.copy(secret=SyncCrypto.random())
            val restartedAgain=KianiSyncCoordinator(KianiRoomSyncStore(second,vault),server,signer)
            assertEquals(id,restartedAgain.recover(next,fresh))
            assertEquals(3,server.rotations)
            assertNull(target.pendingRecovery(kit.accountId))
            assertTrue(runCatching { b.recover(lost,lost.copy(secret=SyncCrypto.random())) }.isFailure)
        } finally {first.close();second.close()}
    }

    @Test fun onlyPassedTopicsCountOnceEvenAfterAFailedReview() = runBlocking {
        val database = db()
        try {
            val repo = KianiEducationRepository(database)
            val id = repo.register("Estudiante", "primaria")
            repo.saveDiagnostic(id, LearningProfileAnalysis("experiencial", emptyList(), emptyMap(),
                emptyList(), emptyList(), "Perfil inicial", 0))
            repo.hatch(id, "Mochi")
            val cards = OfflineLearningLibrary.cards.take(2)
            suspend fun attempt(index: Int, key: String, pass: Boolean) {
                val topic = cards[index].id
                val total = requireNotNull(OfflineLearningLibrary.open(topic)).questions.size
                repo.recordPractice(id, key, topic, com.example.data.model.EvaluationType.QUIZ_LECCION,
                    if (pass) total else 0, total)
            }
            for ((index, card) in cards.withIndex()) {
                repo.addTopics(id, card.title)
                attempt(index, "failed-$index", false)
            }
            suspend fun completed() = repo.learning(id).first.sumOf { it.completedLessons }
            assertEquals(0L, completed())
            assertEquals(0L, repo.offlineWallet(id).balance)
            attempt(0, "passed-first", true)
            val earned = repo.offlineWallet(id).balance
            assertTrue(earned > 0)
            attempt(0, "passed-first", true)
            attempt(0, "review-first", false)
            val first = repo.learning(id).first.single { it.id == cards.first().id }
            assertEquals(3L, first.attemptsCount)
            assertEquals(com.example.data.model.MasteryStatus.NECESITA_REPASO.key, first.masteryStatus)
            assertEquals(1L, completed())
            assertEquals(earned, repo.offlineWallet(id).balance)
            attempt(1, "passed-second", true)
            assertEquals(2L, completed())
        } finally {
            database.close()
        }
    }

    @Test fun foodStockAndCareSurviveReopensWithoutExtraCharges() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "purchase-${UUID.randomUUID()}.db"
        suspend fun <T> session(block: suspend (KianiEducationRepository) -> T): T {
            val db = Room.databaseBuilder(context, KianiDatabase::class.java, name).build()
            return try { block(KianiEducationRepository(db)) } finally { db.close() }
        }
        val fruit = requireNotNull(com.example.data.model.ShopCatalog.byId("fruta_lulo"))
        try {
            val (owner, balance) = session { repo ->
                val id = repo.register("Estudiante", "primaria")
                repo.saveDiagnostic(id, LearningProfileAnalysis("experiencial", emptyList(), emptyMap(),
                    emptyList(), emptyList(), "Perfil inicial", 0))
                repo.hatch(id, "Mochi")
                val card = OfflineLearningLibrary.cards.first()
                repo.addTopics(id, card.title)
                val count = requireNotNull(OfflineLearningLibrary.open(card.id)).questions.size
                repo.recordPractice(id, "attempt-${card.id}", card.id,
                    com.example.data.model.EvaluationType.QUIZ_LECCION, count, count)
                val earned = repo.offlineWallet(id).balance
                repeat(2) { repo.buyOffline(id, fruit.catalogId) }
                id to (earned - 2 * fruit.price)
            }
            val xp = session { repo ->
                assertTrue(runCatching { repo.careWithOfflineItem("other", "feed_item", fruit.catalogId) }.isFailure)
                assertTrue(runCatching { repo.careWithOfflineItem(owner, "give_gift", fruit.catalogId) }.isFailure)
                assertEquals(2L, repo.offlineWallet(owner).inventory.single().quantity)
                repo.careWithOfflineItem(owner, "feed_item", fruit.catalogId).updatedPet.petXp
            }
            session { repo ->
                assertEquals(xp, requireNotNull(repo.dashboard(owner).second).petXp)
                assertEquals(1L, repo.offlineWallet(owner).inventory.single().quantity)
                repo.careWithOfflineItem(owner, "feed_item", fruit.catalogId)
                assertTrue(runCatching { repo.careWithOfflineItem(owner, "feed_item", fruit.catalogId) }.isFailure)
            }
            session { repo ->
                val wallet = repo.offlineWallet(owner)
                assertTrue(wallet.inventory.isEmpty())
                assertEquals(balance, wallet.balance)
                assertEquals(2, wallet.transactions.count { it.txType == "spend" })
            }
        } finally {
            context.deleteDatabase(name)
        }
    }

    @Test fun dismissingOrRetryingAReceiptCannotRepeatAConsumableCharge() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(),
            KianiDatabase::class.java).build()
        try {
            val repo = KianiEducationRepository(db)
            val owner = repo.register("Estudiante", "autodidacta")
            repo.saveDiagnostic(owner, LearningProfileAnalysis("experiencial", emptyList(),
                emptyMap(), emptyList(), emptyList(), "Perfil inicial", 0))
            repo.hatch(owner, "Mochi")
            repo.addTopics(owner, "Matematicas")
            repo.saveFinalPractice(owner, "review", "fractions",
                com.example.data.model.EvaluationType.MINITEST_ADAPTATIVO, 3, 3)
            val pending = com.example.ui.viewmodel.PendingInventory()
            val fruit = requireNotNull(com.example.data.model.ShopCatalog.byId("fruta_lulo"))
            suspend fun tapBuy(): String = pending.purchase(owner) {
                val balance = repo.buyOffline(owner, fruit.catalogId)
                com.example.ui.viewmodel.purchaseConfirmation(fruit.name, balance) {
                    error("Inventory unavailable")
                }
            }.message
            val original = tapBuy()
            val reading = requireNotNull(pending.snapshot(owner))
            assertNull(pending.snapshot("other"))
            assertEquals(original, tapBuy())
            assertEquals(original, tapBuy())
            val first = repo.offlineWallet(owner)
            assertEquals(1L, first.inventory.single().quantity)
            assertEquals(75L - fruit.price, first.balance)
            assertEquals(1, first.transactions.count { it.txType == "spend" })
            pending.refreshed(reading)
            assertNull(pending.snapshot(owner))
            tapBuy()
            pending.refreshed(reading)
            assertNotNull(pending.snapshot(owner))
            assertEquals(2L, repo.offlineWallet(owner).inventory.single().quantity)
        } finally { db.close() }
    }

    @Test fun recoveredGuidedReviewsPayForOnePersistentOutfitEvenIfRefreshFails() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "guided-shop-${UUID.randomUUID()}.db"
        fun open() = Room.databaseBuilder(context, KianiDatabase::class.java, name).build()
        var db = open()
        try {
            val repo = KianiEducationRepository(db)
            val owner = repo.register("Estudiante", "autodidacta")
            repo.saveDiagnostic(owner, LearningProfileAnalysis("experiencial", emptyList(),
                emptyMap(), emptyList(), emptyList(), "Perfil inicial", 0))
            repo.hatch(owner, "Mochi")
            val type = com.example.data.model.EvaluationType.MINITEST_ADAPTATIVO
            for (card in OfflineLearningLibrary.cards.take(2)) {
                repo.addTopics(owner, card.title)
                repo.saveFinalPractice(owner, "first-${card.id}", card.id, type, 1, 3, listOf(1, 2))
                repo.stagePractice(owner, "review-${card.id}", card.id, type, 3, 3)
            }
            assertEquals(0L, repo.offlineWallet(owner).balance)
            db.close()
            db = open()
            val shop = KianiEducationRepository(db)
            assertEquals(2, shop.recoverPractices(owner).recovered)
            val item = requireNotNull(com.example.data.model.ShopCatalog.byId("ropa_basica"))
            val balance = shop.buyOffline(owner, item.catalogId)
            assertEquals(150L - item.price, balance)
            val receipt = com.example.ui.viewmodel.purchaseConfirmation(item.name, balance) {
                error("Simulated refresh failure")
            }
            assertTrue(receipt.needsReload)
            assertTrue(receipt.message.contains("Saldo: $balance Koins."))
            assertTrue(receipt.message.contains("No repitas la compra."))
            val request = com.example.ui.viewmodel.PracticeReload(owner, receipt.message)
            val retry = requireNotNull(request.retry({ owner }) { error("Read failed again") })
            assertEquals(receipt.message, retry.purchaseReceipt)
            var reads = 0
            val next = retry.retry({ owner }) {
                reads++
                val current = shop.offlineWallet(owner)
                assertEquals(balance, current.balance)
                assertEquals(item.catalogId, current.inventory.single().catalogId)
                assertEquals(1, current.transactions.count { it.txType == "spend" })
            }
            assertTrue(next == null)
            assertEquals(1, reads)
            shop.equip(owner, item.catalogId, shop.offlineWallet(owner))
            db.close()
            db = open()
            val restored = KianiEducationRepository(db)
            assertEquals(0, restored.recoverPractices(owner).recovered)
            val wallet = restored.offlineWallet(owner)
            assertEquals(balance, wallet.balance)
            assertEquals(1, wallet.transactions.count { it.txType == "spend" })
            assertEquals(item.catalogId, wallet.inventory.single().catalogId)
            assertEquals(item.catalogId, restored.dashboard(owner).second?.equippedOutfit)
            assertEquals(4, restored.learning(owner).second.size)
        } finally {
            db.close()
            context.deleteDatabase(name)
        }
    }

    @Test fun earnedCoinsAndSinglePurchaseSurviveRoomReopens() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "purchase-${UUID.randomUUID()}.db"
        suspend fun <T> session(block: suspend (KianiEducationRepository) -> T): T {
            val db = Room.databaseBuilder(context, KianiDatabase::class.java, name).build()
            return try { block(KianiEducationRepository(db)) } finally { db.close() }
        }
        val item = requireNotNull(com.example.data.model.ShopCatalog.byId("decoracion_habitacion"))
        try {
            val (owner, earned) = session { repo ->
                val id = repo.register("Estudiante", "primaria")
                repo.saveDiagnostic(id, LearningProfileAnalysis("experiencial", emptyList(), emptyMap(),
                    emptyList(), emptyList(), "Perfil inicial", 0))
                repo.hatch(id, "Mochi")
                for (card in OfflineLearningLibrary.cards.take(3)) {
                    repo.addTopics(id, card.title)
                    val count = requireNotNull(OfflineLearningLibrary.open(card.id)).questions.size
                    repo.recordPractice(id, "attempt-${card.id}", card.id,
                        com.example.data.model.EvaluationType.QUIZ_LECCION, count, count)
                }
                val balance = repo.offlineWallet(id).balance
                assertTrue(balance >= 2 * item.price)
                repo.buyOffline(id, item.catalogId)
                id to balance
            }
            val receipt = session { repo ->
                val wallet = repo.offlineWallet(owner)
                assertEquals(earned - item.price, wallet.balance)
                assertEquals(item.catalogId, wallet.inventory.single().catalogId)
                val failure = runCatching { repo.buyOffline(owner, item.catalogId) }.exceptionOrNull()
                assertEquals("Ya tienes ${item.name} en tu colección.", failure?.message)
                wallet.transactions.single { it.txType == "spend" }.id
            }
            session { repo ->
                val wallet = repo.offlineWallet(owner)
                assertEquals(1L, wallet.inventory.single().quantity)
                val charge = wallet.transactions.single { it.txType == "spend" }
                assertEquals(receipt, charge.id)
                assertEquals(owner, charge.userId)
                assertEquals(item.price, charge.amount)
                assertEquals(earned - item.price, wallet.balance)
                assertEquals(wallet.balance, charge.balanceAfter)
            }
        } finally {
            context.deleteDatabase(name)
        }
    }

    @Test fun missingAndMalformedWalletKeepThePaidReceiptUntilAValidRead() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(),
            KianiDatabase::class.java).build()
        try {
            val repo = KianiEducationRepository(db)
            val owner = repo.register("Estudiante", "primaria")
            val store = KianiRoomSyncStore(db, vault)
            val pending = com.example.ui.viewmodel.PendingInventory()
            var charges = 0
            suspend fun buy() = pending.purchase(owner) {
                charges++
                com.example.ui.viewmodel.purchaseConfirmation("Lulo", null) {
                    requireNotNull(repo.storedWallet(owner))
                }
            }
            val receipt = buy()
            assertTrue(receipt.needsReload)
            val wallet = JSONObject().put("balance", -1).put("ledger", JSONArray())
                .put("stock", JSONArray().put(JSONObject().put("id", "fruta_lulo").put("quantity", 1)))
            store.saveWallet(owner, wallet)
            val request = com.example.ui.viewmodel.PracticeReload(owner, receipt.message)
            suspend fun reload() {
                val snapshot = pending.snapshot(owner)
                requireNotNull(repo.storedWallet(owner))
                pending.refreshed(snapshot)
            }
            val retry = requireNotNull(request.retry({ owner }) { reload() })
            assertEquals(receipt, buy())
            assertEquals(1, charges)
            store.saveWallet(owner, wallet.put("balance", 30))
            assertNull(retry.retry({ owner }) { reload() })
            assertNull(pending.snapshot(owner))
            assertEquals(1, charges)
        } finally {
            db.close()
        }
    }

    @Test fun outfitAndWalletSurviveClosingAndReopeningRoom() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "wardrobe-${UUID.randomUUID()}.db"
        suspend fun <T> withDatabase(block: suspend (KianiDatabase) -> T): T {
            val database = Room.databaseBuilder(context, KianiDatabase::class.java, name).build()
            return try {
                block(database)
            } finally {
                database.close()
            }
        }
        try {
            val (id, wallet) = withDatabase { database ->
                val repo = KianiEducationRepository(database)
                val owner = repo.register("Estudiante", "primaria")
                repo.saveDiagnostic(owner, LearningProfileAnalysis("experiencial", emptyList(),
                    emptyMap(), emptyList(), emptyList(), "Perfil inicial", 0))
                repo.hatch(owner, "Mochi")
                val stock = JSONArray()
                for (item in listOf("ropa_basica", "decoracion_habitacion", "accesorio_brote_mochi", "skin_epica")) {
                    stock.put(JSONObject().put("id", item).put("quantity", 1))
                }
                KianiRoomSyncStore(database, vault).saveWallet(owner, JSONObject()
                    .put("balance", 10).put("stock", stock)
                    .put("ledger", JSONArray()).put("consumptions", JSONArray()))
                val original = repo.wallet(owner)
                assertEquals(4, original.inventory.size)
                for (entry in original.inventory) {
                    assertTrue(repo.equip(owner, entry.catalogId, original).startsWith("Equipaste "))
                }
                owner to original
            }
            withDatabase { database ->
                val repo = KianiEducationRepository(database)
                val pet = requireNotNull(repo.dashboard(id).second)
                assertEquals("ropa_basica", pet.equippedOutfit)
                assertEquals("decoracion_habitacion", pet.equippedDecor)
                assertEquals("accesorio_brote_mochi", pet.equippedAccessory)
                assertEquals("skin_epica", pet.equippedSkin)
                val current = repo.wallet(id)
                assertEquals(wallet.balance, current.balance)
                assertTrue(repo.equip(id, "ropa_basica", current).contains("Sigue en tu colección"))
                repo.equip(id, "skin_epica", current)
            }
            withDatabase { database ->
                val repo = KianiEducationRepository(database)
                val pet = requireNotNull(repo.dashboard(id).second)
                assertEquals("", pet.equippedOutfit)
                assertEquals("skin_default", pet.equippedSkin)
                assertEquals("decoracion_habitacion", pet.equippedDecor)
                assertEquals("accesorio_brote_mochi", pet.equippedAccessory)
                val current = repo.wallet(id)
                assertEquals(wallet.balance, current.balance)
                assertEquals(wallet.inventory.associate { it.catalogId to it.quantity },
                    current.inventory.associate { it.catalogId to it.quantity })
                assertEquals(wallet.transactions, current.transactions)
            }
        } finally {
            context.deleteDatabase(name)
        }
    }

    @Test fun paidCareReceiptsAndWardrobeAreAppliedOnlyOnceInRoom()=runBlocking {
        val db=db()
        try {
            val repo=KianiEducationRepository(db);val id=repo.register("Estudiante","primaria")
            repo.saveDiagnostic(id,LearningProfileAnalysis(primaryApproach="experiencial",
                secondaryApproaches=emptyList(),approachScores=emptyMap(),strengths=emptyList(),
                strategies=emptyList(),explanation="Perfil inicial",confidencePercent=0))
            repo.hatch(id,"Mochi")
            val store=KianiRoomSyncStore(db,vault);val receipt=UUID.randomUUID().toString()
            val walletJson=JSONObject().put("balance",10).put("stock",JSONArray()
                .put(JSONObject().put("id","fruta_lulo").put("quantity",0))
                .put(JSONObject().put("id","ropa_basica").put("quantity",1)))
                .put("ledger",JSONArray()).put("consumptions",JSONArray()
                    .put(JSONObject().put("id","consume:$receipt").put("item","fruta_lulo")))
            store.saveWallet(id,walletJson)
            val wallet=repo.wallet(id)
            val before=requireNotNull(repo.dashboard(id).second).petXp
            assertNotNull(repo.reconcileWallet(id,wallet))
            val after=requireNotNull(repo.dashboard(id).second).petXp
            assertTrue(after>before)
            assertNull(KianiEducationRepository(db).reconcileWallet(id,wallet))
            assertEquals(after,repo.dashboard(id).second?.petXp)
            repo.equip(id,"ropa_basica",wallet)
            assertEquals("ropa_basica",repo.dashboard(id).second?.equippedOutfit)
            repo.equip(id,"ropa_basica",wallet)
            assertEquals("",repo.dashboard(id).second?.equippedOutfit)
            assertTrue(runCatching { repo.equip(id,"skin_epica",wallet) }.isFailure)
            assertEquals(10L,wallet.balance)
            assertEquals(0L,repo.dashboard(id).first.eduCoins) // cached wallet never rewrites local profile authority
        } finally {db.close()}
    }

    @Test fun lostPurchaseResponseReusesOperationAfterRestartAndRejectsLateWallet() = runBlocking {
        com.example.ui.pedagogy.profile.ProfileRoomFixture().use { fx ->
            val id = KianiEducationRepository(fx.db).register("Estudiante", "primaria")
            val item = "fruta_lulo"
            val operations = mutableListOf<String>()
            val charges = mutableSetOf<String>()
            fun store() = KianiRoomSyncStore(fx.db, fx.vault)
            store().saveBinding(id, SyncBinding(SyncCrypto.random(), SyncCrypto.random(), SyncCrypto.random()))
            val transport = SyncTransport { path, body, _ ->
                when (path) {
                    "challenge" -> JSONObject().put("challenge", SyncCrypto.random())
                    "login" -> JSONObject().put("token", "test")
                    "buy" -> {
                        val request = requireNotNull(body)
                        check(request.getString("itemId") == item)
                        val op = request.getString("operationId")
                        operations.add(op)
                        if (charges.add(op)) throw java.io.IOException("Respuesta perdida tras el cargo")
                        val receipt = JSONObject().put("id", "spend:$op").put("kind", "spend")
                            .put("item", item).put("amount", 5).put("balanceAfter", 20)
                        JSONObject().put("balance", 20).put("ledger", JSONArray().put(receipt))
                            .put("stock", JSONArray().put(JSONObject().put("id", item).put("quantity", 1)))
                            .put("consumptions", JSONArray())
                    }
                    else -> error(path)
                }
            }
            fun client() = KianiSyncCoordinator(store(), transport, object : DeviceSigner {
                override fun publicKey() = byteArrayOf(1)
                override fun sign(challenge: ByteArray) = byteArrayOf(2)
            })
            assertTrue(runCatching { client().buy(id, item) }.exceptionOrNull() is java.io.IOException)
            assertNull(store().wallet(id))
            fx.reopen()
            client().buy(id, item)
            fx.reopen()
            val op = charges.single()
            assertEquals(listOf(op, op), operations)
            val next = store().pending(id, "buy", item)
            assertNotEquals(op, next)
            val stale = KianiRoomSyncStore.PendingAction("buy", item, op)
            assertTrue(runCatching { store().saveWallet(id, JSONObject(), stale) }.isFailure)
            assertEquals(next, store().pending(id, "buy", item))
            val wallet = KianiEducationRepository(fx.db).wallet(id)
            assertEquals(20L, wallet.balance)
            assertEquals(1L, wallet.inventory.single().quantity)
            assertEquals("spend:$op", wallet.transactions.single().id)
            assertEquals(item, wallet.transactions.single().referenceKey)
        }
    }

    @Test fun paidRetryRepairsWalletAfterNetworkFailureWithoutResendingBuy() = runBlocking {
        val db = db()
        try {
            val repo = KianiEducationRepository(db)
            val id = repo.register("Estudiante", "primaria")
            val owner = com.example.ui.pedagogy.profile.ProfileOwner(id, "student", "primaria")
            val store = KianiRoomSyncStore(db, vault)
            val kit = RecoveryKit.create()
            store.saveBinding(id, SyncBinding(kit.accountId, SyncCrypto.random(), kit.dataKey))
            var active = owner
            var onClaim: () -> Unit = {}
            val routes = mutableListOf<String>()
            fun wallet(balance: Int) = JSONObject().put("balance", balance)
                .put("stock", JSONArray().put(JSONObject().put("id", "fruta_lulo").put("quantity", 1)))
                .put("ledger", JSONArray()).put("consumptions", JSONArray())
            val transport = SyncTransport { path, _, _ ->
                when (path) {
                    "challenge" -> JSONObject().put("challenge", SyncCrypto.random())
                    "login" -> JSONObject().put("token", SyncCrypto.random())
                    "buy" -> { routes.add(path); wallet(-1) }
                    "claim" -> {
                        routes.add(path)
                        if (routes.size == 2) throw java.io.IOException("interrupted")
                        onClaim()
                        wallet(30)
                    }
                    else -> error("Unexpected route $path")
                }
            }
            val client = KianiSyncCoordinator(store, transport, object : DeviceSigner {
                override fun publicKey() = byteArrayOf(1)
                override fun sign(challenge: ByteArray) = byteArrayOf(2)
            })
            client.buy(id, "fruta_lulo")
            assertTrue(runCatching { repo.storedWallet(id) }.isFailure)
            val request = com.example.ui.viewmodel.PracticeReload(owner, "Compra confirmada")
            var reads = 0
            val retry = requireNotNull(request.retryDashboard({ owner }, client) { reads++ })
            assertEquals(0, reads)
            assertEquals(request.purchaseReceipt, retry.purchaseReceipt)
            assertNull(retry.retryDashboard({ owner }, client) { paid ->
                assertTrue(paid)
                reads++
                val result = requireNotNull(repo.storedWallet(id))
                assertEquals(30L, result.balance)
                assertEquals(1L, result.inventory.single().quantity)
            })
            assertEquals(1, reads)
            assertEquals(listOf("buy", "claim", "claim"), routes)

            // A practice retry must never initiate a wallet request.
            val practice = com.example.ui.viewmodel.PracticeReload(owner)
            assertNull(practice.retryDashboard({ active }, client) { paid ->
                assertFalse(paid)
                reads++
            })
            assertEquals(2, reads)
            assertEquals(listOf("buy", "claim", "claim"), routes)

            // Switch during the response, then try a stale action from the previous profile.
            onClaim = { active = com.example.ui.pedagogy.profile.ProfileOwner("other", "student", "9") }
            assertNull(request.retryDashboard({ active }, client) { reads++ })
            assertFalse(active == owner)
            assertNull(request.retryDashboard({ active }, client) { reads++ })
            assertEquals(2, reads)
            assertEquals(listOf("buy", "claim", "claim", "claim"), routes)
        } finally {
            db.close()
        }
    }

    @Test fun receiptPagesResumeAfterInterruptionAndApplyEffectsOnlyOnce()=runBlocking {
        val db=db()
        try {
            val repo=KianiEducationRepository(db);val id=repo.register("Estudiante","primaria")
            repo.saveDiagnostic(id,LearningProfileAnalysis(primaryApproach="experiencial",
                secondaryApproaches=emptyList(),approachScores=emptyMap(),strengths=emptyList(),
                strategies=emptyList(),explanation="Perfil inicial",confidencePercent=0))
            repo.hatch(id,"Mochi")
            val store=KianiRoomSyncStore(db,vault);val kit=RecoveryKit.create()
            store.saveBinding(id,SyncBinding(kit.accountId,SyncCrypto.random(),kit.dataKey))
            val item = "fruta_lulo"
            val operation = store.pending(id, "consume", item)
            val requests = mutableListOf<String>()
            val ids=(1..2).map { "consume:12345678-1234-1234-1234-"+it.toString().padStart(12,'0') } + "consume:$operation"
            fun receipt(n:Int)=JSONObject().put("id",ids[n]).put("item","fruta_lulo")
            fun cursor(n:Int)=JSONObject().put("createdAt",1000L).put("id",ids[n])
            fun page(n:Int)=JSONObject().put("consumptions",JSONArray().put(receipt(n)))
                .put("consumptionCursor",if(n<2)cursor(n) else JSONObject.NULL)
            var interrupted=true;var firstPageRequests=0;var expectedCount=3
            val transport=SyncTransport { path,body,_ ->
                when(path){
                    "challenge"->JSONObject().put("challenge",SyncCrypto.random())
                    "login"->JSONObject().put("token",SyncCrypto.random())
                    "consume", "claim" -> {
                        if (path == "consume") {
                            val request = requireNotNull(body)
                            assertEquals(item, request.getString("itemId"))
                            requests.add(request.getString("operationId"))
                        }
                        page(0).put("balance",10).put("stock",JSONArray()).put("ledger",JSONArray()).put("consumptionCount",expectedCount)
                    }
                    "wallet/consumptions"->{
                        when(body!!.getString("id")){
                            ids[0]->{firstPageRequests++;page(1)}
                            ids[1]->{if(interrupted){interrupted=false;throw java.io.IOException("lost page")};page(2)}
                            else->error("unexpected cursor")
                        }
                    }
                    else->error("unexpected route")
                }
            }
            val signer=object:DeviceSigner{
                override fun publicKey()=byteArrayOf(1)
                override fun sign(challenge:ByteArray)=byteArrayOf(2)
            }
            val client=KianiSyncCoordinator(store,transport,signer)
            val initialXp = repo.dashboard(id).second!!.petXp
            assertTrue(runCatching{client.consume(id, item)}.exceptionOrNull() is java.io.IOException)
            assertNull(store.wallet(id))
            assertNotNull(store.receiptStage(id))
            assertEquals(initialXp, repo.dashboard(id).second!!.petXp)
            assertEquals(operation, store.pending(id, "consume", item))
            val pending = KianiRoomSyncStore.PendingAction("consume", item, operation)
            for (rows in listOf(JSONArray(), JSONArray().put(receipt(2).put("item", "comida_completa")),
                JSONArray().put(receipt(2)).put(receipt(2)))) {
                val invalid = JSONObject().put("consumptions", rows)
                assertTrue(runCatching { store.saveWallet(id, invalid, pending) }.exceptionOrNull() is IllegalStateException)
                assertNull(store.wallet(id))
                assertNotNull(store.receiptStage(id))
                assertEquals(operation, store.pending(id, "consume", item))
            }
            KianiSyncCoordinator(store, transport, signer).consume(id, item)
            assertEquals(listOf(operation, operation), requests)
            assertNull(db.records().get(id, "sync_pending", "consume-$item"))
            assertEquals(1,firstPageRequests)
            assertNull(store.receiptStage(id))
            val wallet=repo.wallet(id);assertEquals(3,wallet.consumptions.size)
            assertEquals(operation to item, wallet.consumptions.last())
            assertNotNull(repo.reconcileWallet(id,wallet))
            val xp=repo.dashboard(id).second!!.petXp
            assertNull(repo.reconcileWallet(id,wallet))
            assertEquals(xp,repo.dashboard(id).second!!.petXp)
            assertEquals(3,db.records().snapshot(id).count{it.category=="pet_effect"})
            client.refreshWallet(id)
            assertEquals(1,firstPageRequests) // unchanged complete history reused
            expectedCount=4
            assertTrue(runCatching{client.refreshWallet(id)}.isFailure)
            assertNull(store.receiptStage(id))
            assertEquals(3,repo.wallet(id).consumptions.size) // preserve prior complete wallet
            assertEquals(2,firstPageRequests)
            expectedCount=3
            client.refreshWallet(id)
            assertEquals(2,firstPageRequests)
        }finally{db.close()}
    }

    // A protocol contract double, not a live Turso/Cloudflare call. Encryption and both Room DBs are real.
    private class ContractTransport:SyncTransport {
        var revision=0L
        var ciphertext=""
        var rotations=0
        var loseRecoveryResponse=false
        private var recoveryPublicKey=""
        private var account=""
        private var key=""
        private var secret=""
        private var token=""
        override suspend fun request(path:String,body:JSONObject?,token:String?):JSONObject {
            val b=body?:JSONObject()
            require(!b.has("dataKey"))
            fun response(vararg fields:Pair<String,Any>)=JSONObject().apply {fields.forEach{(k,v)->put(k,v)}}
            fun authorize(){if(token!=this.token||token.isNullOrBlank())throw SyncHttpError(401)}
            return when(path){
                "enroll"->{account=b.getString("accountId");key=b.getString("keyId");secret=b.getString("secret");response("accountId" to account,"keyId" to key)}
                "challenge"->{if(b.getString("keyId")!=key||b.getString("accountId")!=account)throw SyncHttpError(401);response("challenge" to SyncCrypto.random())}
                "login"->{require(b.getString("keyId")==key);this.token=SyncCrypto.random();response("token" to this.token)}
                "snapshot"->{
                    authorize()
                    if(body!=null){if(b.getLong("expectedRevision")!=revision)throw SyncHttpError(409);revision++;ciphertext=b.getString("ciphertext")}
                    response("revision" to revision,"ciphertext" to ciphertext)
                }
                "recovery-preview"->{if(b.getString("secret")!=secret||b.getString("accountId")!=account)throw SyncHttpError(400);response("revision" to revision,"ciphertext" to ciphertext)}
                "recover"->{
                    require(b.getString("accountId")==account&&b.getLong("expectedRevision")==revision)
                    if(b.getString("secret")==secret){
                        rotations++;secret=b.getString("newSecret");key=SyncCrypto.random()
                        recoveryPublicKey=b.getString("publicKey")
                        this.token=""
                    }else require(b.getString("newSecret")==secret&&b.getString("publicKey")==recoveryPublicKey)
                    this.token=SyncCrypto.random()
                    if(loseRecoveryResponse){loseRecoveryResponse=false;throw java.io.IOException("response lost")}
                    response("keyId" to key,"token" to this.token)
                }
                "claim"->{authorize();response("balance" to 0,"stock" to JSONArray(),"ledger" to JSONArray(),"consumptions" to JSONArray())}
                else->error("Unexpected route")
            }
        }
    }

    @Test fun fiveArcadeSavesRoundTripWithoutWalletOrCrossAccountWrites()=runBlocking {
        val first=db();val second=db()
        val dir1=java.nio.file.Files.createTempDirectory("arcade-source").toFile()
        val dir2=java.nio.file.Files.createTempDirectory("arcade-target").toFile()
        try {
            val id=KianiEducationRepository(first).register("Estudiante","primaria")
            val scope=ArcadeSaveBridge.scope(id)
            for(game in ArcadeSaveBridge.games)java.io.File(dir1,"kiani-$game-$scope-v1.json").writeText(JSONObject().put("version",1).put("game",game).toString())
            val bridge=ArcadeSaveBridge(dir1);val store=KianiRoomSyncStore(first,vault,bridge)
            val raw=store.snapshot(id);val kit=RecoveryKit.create()
            val target=KianiRoomSyncStore(second,vault,ArcadeSaveBridge(dir2))
            target.restore(raw,SyncBinding(kit.accountId,SyncCrypto.random(),kit.dataKey,1))
            assertEquals(bridge.read(id),ArcadeSaveBridge(dir2).read(id))
            assertEquals(5,ArcadeSaveBridge(dir2).read(id).size)
            assertEquals(0L,KianiEducationRepository(second).dashboard(id).first.eduCoins)
            assertTrue(runCatching{ArcadeSaveBridge.validRecord("../bad","{}")}.isFailure)
            java.io.File(dir2,"kiani-city-$scope-v1.json").writeText("{\"changed\":true}")
            assertTrue(runCatching{target.restore(raw,SyncBinding(kit.accountId,SyncCrypto.random(),kit.dataKey,1))}.exceptionOrNull() is SyncConflict)
            assertEquals("{\"changed\":true}",ArcadeSaveBridge(dir2).read(id)["city"])
        }finally{first.close();second.close();dir1.deleteRecursively();dir2.deleteRecursively()}
    }

    @Test fun portableBackupRestoresRealRoomAndFiveGamesWithoutRemoteAuthority()=runBlocking {
        val first=db();val second=db();val third=db()
        val dir1=java.nio.file.Files.createTempDirectory("portable-source").toFile()
        val dir2=java.nio.file.Files.createTempDirectory("portable-target").toFile()
        try {
            val repo=KianiEducationRepository(first);val id=repo.register("Luz Ágil","primaria")
            repo.addTopics(id,"Matematicas")
            repo.saveDiagnostic(id,LearningProfileAnalysis(primaryApproach="experiencial",
                secondaryApproaches=emptyList(),approachScores=emptyMap(),strengths=emptyList(),
                strategies=emptyList(),explanation="Perfil inicial",confidencePercent=0))
            repo.hatch(id,"Mochi")
            repo.recordPractice(id,"portable-practice","fractions",com.example.data.model.EvaluationType.QUIZ_LECCION,3,3)
            val scope=ArcadeSaveBridge.scope(id)
            for(game in ArcadeSaveBridge.games)java.io.File(dir1,"kiani-$game-$scope-v1.json").writeText(JSONObject().put("game",game).toString())
            val source=KianiRoomSyncStore(first,vault,ArcadeSaveBridge(dir1))
            val kit=RecoveryKit.create()
            source.saveBinding(id,SyncBinding(kit.accountId,SyncCrypto.random(),kit.dataKey))
            source.saveWallet(id,JSONObject().put("balance",900))
            val raw=source.snapshot(id);val key=PortableBackup.createKey()
            val bytes=PortableBackup.seal(key,raw)
            assertFalse(bytes.toString(Charsets.US_ASCII).contains("Luz"))
            assertFalse(bytes.toString(Charsets.US_ASCII).contains(key))
            assertFalse(raw.contains("sync_meta"))
            assertFalse(raw.contains(kit.dataKey))
            assertFalse(bytes.contentEquals(PortableBackup.seal(key,raw)))
            val target=KianiRoomSyncStore(second,vault,ArcadeSaveBridge(dir2))
            assertTrue(runCatching{PortableBackup.open(PortableBackup.createKey(),bytes)}.isFailure)
            val tampered=bytes.copyOf();tampered[tampered.lastIndex]=if(tampered.last()==48.toByte())49 else 48
            assertTrue(runCatching{PortableBackup.open(key,tampered)}.isFailure)
            assertTrue(runCatching{PortableBackup.open(key,bytes.copyOf(20))}.isFailure)
            assertTrue(runCatching{PortableBackup.readBounded(java.io.ByteArrayInputStream(ByteArray(2 * KianiRoomSyncStore.maxBackupBytes + 129)))}.isFailure)
            assertNull(target.activeId())
            assertEquals(id,target.restorePortable(PortableBackup.open(key,PortableBackup.readBounded(java.io.ByteArrayInputStream(bytes)))))
            assertEquals(id,target.restorePortable(raw))
            assertEquals(raw,target.snapshot(id))
            assertEquals("Luz Ágil",KianiEducationRepository(second).dashboard(id).first.nickname)
            assertTrue(KianiEducationRepository(second).dashboard(id).first.testCompleted)
            assertEquals("Mochi",KianiEducationRepository(second).dashboard(id).second?.name)
            assertEquals(5,ArcadeSaveBridge(dir2).read(id).size)
            assertEquals(1,KianiEducationRepository(second).learning(id).second.size)
            assertNull(target.binding(id));assertNull(target.wallet(id))
            KianiEducationRepository(second).updateSettings(id,"Apodo nuevo","primaria",2,3.0)
            assertTrue(runCatching{target.restorePortable(raw)}.exceptionOrNull() is SyncConflict)
            assertEquals("Apodo nuevo",KianiEducationRepository(second).dashboard(id).first.nickname)
            val other=KianiEducationRepository(third).register("Otra persona","primaria")
            val otherStore=KianiRoomSyncStore(third,vault)
            assertTrue(runCatching{otherStore.restorePortable(raw)}.exceptionOrNull() is SyncConflict)
            assertEquals(other,otherStore.activeId())
            assertNull(third.records().get(id,"profile","student"))
        }finally{first.close();second.close();third.close();dir1.deleteRecursively();dir2.deleteRecursively()}
    }

    @Test fun automaticBackupRestoresRoomWalletAndFiveGamesWithoutExportingCredentials() = runBlocking {
        val sourceDb = db()
        val restoredDb = db()
        val directory = java.nio.file.Files.createTempDirectory("kiani-auto-backup-test").toFile()
        val sourceGames = ArcadeSaveBridge(java.io.File(directory, "source-games"))
        val restoredGames = ArcadeSaveBridge(java.io.File(directory, "restored-games"))
        val context = ApplicationProvider.getApplicationContext<Context>()
        val math = context.getSharedPreferences("kiani_math_review", Context.MODE_PRIVATE)
        val manga = context.getSharedPreferences("kiani_manga_reading", Context.MODE_PRIVATE)
        val sound = context.getSharedPreferences("mochi_audio", Context.MODE_PRIVATE)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val sourceSettings = AccessibilityPreferences(PreferenceDataStoreFactory.create(scope = scope) {
            directory.resolve("source.preferences_pb")
        })
        val targetSettings = AccessibilityPreferences(PreferenceDataStoreFactory.create(scope = scope) {
            directory.resolve("target.preferences_pb")
        })
        try {
            val repo = KianiEducationRepository(sourceDb)
            val id = repo.register("Estudiante", "primaria")
            repo.updateSettings(id, "Estudiante", "primaria", 3, 3.5)
            repo.saveDiagnostic(id, LearningProfileAnalysis("experiencial", emptyList(), emptyMap(),
                emptyList(), emptyList(), "Perfil de ensayo", 0))
            repo.hatch(id, "Mochi")
            val cards = OfflineLearningLibrary.cards.take(2)
            val game = cards.first()
            val gameType = com.example.data.model.EvaluationType.MINIJUEGO
            val gameSize = requireNotNull(OfflineLearningLibrary.open(game.id)).questions.size
            val gameAttempt = "attempt-${game.id}"
            repo.addTopics(id, game.title)
            val earned = repo.saveFinalPractice(id, gameAttempt, game.id, gameType, gameSize, gameSize)
            assertEquals(75L, earned.coinsEarned)
            val quiz = cards.last()
            repo.addTopics(id, quiz.title)
            val count = requireNotNull(OfflineLearningLibrary.open(quiz.id)).questions.size
            repo.saveFinalPractice(id, "attempt-${quiz.id}", quiz.id,
                com.example.data.model.EvaluationType.QUIZ_LECCION, count, count)
            repo.buyOffline(id, "fruta_lulo")
            repo.buyOffline(id, "ropa_basica")
            repo.equip(id, "ropa_basica", repo.offlineWallet(id))
            assertTrue(runCatching { repo.buyOffline(id, "skin_legendaria") }.isFailure)
            val expectedProfile = repo.dashboard(id)
            val expectedWallet = repo.offlineWallet(id)
            val expectedLearning = repo.learning(id)
            assertEquals(25L, expectedWallet.balance)
            assertTrue(expectedWallet.inventory.any { it.catalogId == "fruta_lulo" && it.userId == id })
            assertTrue(expectedWallet.inventory.all { it.userId == id })
            assertTrue(expectedWallet.transactions.all { it.userId == id })
            assertEquals("ropa_basica", expectedWallet.transactions.first().referenceKey)
            assertEquals(expectedWallet.balance, expectedWallet.transactions.first().balanceAfter)

            sourceSettings.setThemeMode(ThemeMode.DARK)
            sourceSettings.setFontStyle(FontStyleOption.READABLE)
            sourceSettings.setFontScale(1.3f)
            sourceSettings.setHighContrast(true)
            sourceSettings.setHapticsEnabled(false)
            sourceSettings.setAccentTheme("emerald")
            sourceSettings.migrateAccent(id)
            sourceSettings.migrateAccent("another-profile")
            assertEquals("indigo", sourceSettings.settingsFor("another-profile").first().accentTheme)
            assertEquals("emerald", sourceSettings.settingsFor(id).first().accentTheme)
            sourceSettings.setAccentTheme("sunset", "another-profile")
            assertEquals("sunset", sourceSettings.settingsFor("another-profile").first().accentTheme)
            assertEquals("indigo", sourceSettings.settingsFlow.first().accentTheme)
            val expectedSettings = sourceSettings.settingsFor(id).first()
            sound.edit().clear().putBoolean("muted", false).putFloat("volume", 0.7f).commit()
            val comic = WaterJourneyComic.content
            val bookmark = "$id:${comic.activityId}:${comic.activityVersion}"
            manga.edit().clear().putInt(bookmark, 2).putBoolean("$bookmark:read", true).commit()
            val presentation = "${PracticeCourse.SAVINGS.progressScope(id)}:presentation"
            val pace = "${PracticeCourse.SAVINGS.progressScope(id)}:pace"
            val challenge = "${PracticeCourse.SAVINGS.progressScope(id)}:challenge"
            val foreignPresentation = "${PracticeCourse.WATER.progressScope("foreign")}:presentation"
            val foreignPace = "${PracticeCourse.WATER.progressScope("foreign")}:pace"
            math.edit().clear()
                .putInt("$id:completed", 3)
                .putString(presentation, "guided")
                .putString(pace, "brief")
                .putString(challenge, "support")
                .putInt("foreign:completed", 11)
                .putString(foreignPresentation, "focus")
                .putString(foreignPace, "complete")
                .commit()
            val source = KianiRoomSyncStore(sourceDb, vault, sourceGames, ScopedPracticeBackup(context, sourceSettings))
            source.saveWallet(id, JSONObject().put("balance", 999))
            val privateToken = SyncCrypto.random()
            source.saveBinding(id, SyncBinding(SyncCrypto.random(), SyncCrypto.random(), privateToken))
            val games = (ArcadeSaveBridge.games + "heist-previous").associateWith { game -> JSONObject().put("game", game).toString() }
            sourceGames.locked(id).use { sourceGames.materialize(id, games, emptyMap()) }

            val automatic = KianiAutoBackup(directory, source)
            automatic.prepare()
            val file = java.io.File(directory, "backup/kiani-progress-v1.snapshot")
            val captured = file.readText()
            val raw = captured.substringAfter('\n').substringAfter('\n')
            assertFalse(captured.contains(privateToken))
            assertFalse(captured.contains("sync_meta"))
            assertTrue(captured.contains("local_wallet"))
            assertFalse(captured.contains("foreign:completed"))
            assertFalse(captured.contains(foreignPresentation))
            assertFalse(captured.contains(foreignPace))
            assertTrue(captured.contains(presentation))
            assertTrue(captured.contains(pace))
            assertTrue(captured.contains(challenge))
            val targetPractice = ScopedPracticeBackup(context, targetSettings)
            targetPractice.validate(id, JSONObject(raw).getJSONObject("practice"))
            val restored = KianiRoomSyncStore(restoredDb, vault, restoredGames, targetPractice)
            math.edit().clear().commit()
            manga.edit().clear().commit()
            sound.edit().clear().putBoolean("muted", true).commit()
            targetSettings.setThemeMode(ThemeMode.LIGHT)
            val automaticRestore = KianiAutoBackup(directory, restored)
            val invalidSettings = JSONObject(raw).apply {
                getJSONObject("deviceSettings").put("volume", 100)
            }
            assertTrue(runCatching { restored.restorePortable(invalidSettings.toString()) }.isFailure)
            val invalidPresentation = JSONObject(raw).apply {
                getJSONObject("practice").getJSONObject("math").put(presentation, "invented")
            }
            assertTrue(runCatching { restored.restorePortable(invalidPresentation.toString()) }.isFailure)
            val invalidPace = JSONObject(raw).apply {
                getJSONObject("practice").getJSONObject("math").put(pace, "rushed")
            }
            assertTrue(runCatching { restored.restorePortable(invalidPace.toString()) }.isFailure)
            val invalidChallenge = JSONObject(raw).apply {
                getJSONObject("practice").getJSONObject("math").put(challenge, "impossible")
            }
            assertTrue(runCatching { restored.restorePortable(invalidChallenge.toString()) }.isFailure)
            assertNull(restored.activeId())
            assertFalse(math.contains(presentation))
            assertEquals(ThemeMode.LIGHT, targetSettings.settingsFlow.first().themeMode)

            file.writeText(captured.replace("Estudiante", "Modificado"))
            automaticRestore.restoreIfPresent()
            assertTrue(KianiEducationRepository(restoredDb).registrationAvailable())
            file.writeText(captured)
            automaticRestore.restoreIfPresent()
            assertEquals(id, restored.activeId())
            val profile = KianiEducationRepository(restoredDb)
            assertEquals(expectedProfile, profile.dashboard(id))
            assertEquals("ropa_basica", profile.dashboard(id).second?.equippedOutfit)
            assertEquals(expectedLearning, profile.learning(id))
            assertEquals(expectedWallet, profile.offlineWallet(id))
            assertEquals(expectedSettings.copy(themeMode = ThemeMode.LIGHT), targetSettings.settingsFor(id).first())
            assertEquals(0.7f, MochiAudio.volume(context), 0f)
            assertTrue(MochiAudio.muted(context))
            assertEquals(2, manga.getInt(bookmark, 0))
            assertTrue(manga.getBoolean("$bookmark:read", false))
            assertEquals(games, restoredGames.read(id))
            assertEquals(3, math.getInt("$id:completed", 0))
            assertEquals("guided", math.getString(presentation, null))
            assertEquals("brief", math.getString(pace, null))
            assertEquals("support", math.getString(challenge, null))
            assertFalse(math.contains("foreign:completed"))
            assertFalse(math.contains(foreignPresentation))
            assertFalse(math.contains(foreignPace))
            assertNull(restored.binding(id))
            assertNull(restored.wallet(id))

            // A lost receipt can replay the graded game after the purchases and restore.
            repeat(2) {
                val replay = profile.saveFinalPractice(id, gameAttempt, game.id, gameType, gameSize, gameSize)
                assertEquals(0L, replay.coinsEarned)
                assertEquals(0L, replay.xpEarned)
                automaticRestore.restoreIfPresent()
                assertEquals(expectedWallet, profile.offlineWallet(id))
                assertEquals(expectedLearning, profile.learning(id))
                assertEquals(games, restoredGames.read(id))
                assertTrue(restoredDb.records().pendingPractices(id).isEmpty())
            }

            profile.updateSettings(id, "Nuevo apodo", "primaria", 2, 3.0)
            automaticRestore.restoreIfPresent()
            assertEquals("Nuevo apodo", profile.dashboard(id).first.nickname)

            val fileKey = PortableBackup.createKey()
            assertEquals(raw, PortableBackup.open(fileKey, PortableBackup.seal(fileKey, raw)))
            assertEquals(raw, PortableRecoveryKey.open(PortableRecoveryKey.seal(raw)))
            val manualDb = db()
            try {
                val manualSettings = AccessibilityPreferences(PreferenceDataStoreFactory.create(scope = scope) {
                    directory.resolve("manual.preferences_pb")
                })
                sound.edit().clear().commit()
                val manual = KianiRoomSyncStore(manualDb, vault,
                    ArcadeSaveBridge(directory.resolve("manual-games")), ScopedPracticeBackup(context, manualSettings))
                math.edit().clear().commit()
                assertEquals(id, manual.restorePortable(PortableBackup.open(fileKey, PortableBackup.seal(fileKey, raw))))
                assertEquals(expectedWallet, KianiEducationRepository(manualDb).offlineWallet(id))
                assertEquals(expectedProfile, KianiEducationRepository(manualDb).dashboard(id))
                assertEquals(expectedSettings, manualSettings.settingsFor(id).first())
                assertEquals("guided", math.getString(presentation, null))
                assertEquals("brief", math.getString(pace, null))
                assertEquals("support", math.getString(challenge, null))
                assertFalse(math.contains(foreignPresentation))
                assertFalse(math.contains(foreignPace))
                assertFalse(MochiAudio.muted(context))
            } finally {
                manualDb.close()
            }
        } finally {
            scope.cancel()
            sound.edit().clear().commit()
            manga.edit().clear().commit()
            math.edit().clear().commit()
            sourceDb.close()
            restoredDb.close()
            directory.deleteRecursively()
        }
    }

    @Test fun portableFileRestoresPendingDiagnosticAndLostPointerWithoutNewIdentity()=runBlocking {
        val first=db();val second=db()
        val file=java.io.File.createTempFile("kiani-backup-",".kiani")
        try {
            val repo=KianiEducationRepository(first);val id=repo.register("Luz Ágil","primaria")
            val controller=com.example.domain.pedagogy.DynamicDiagnosticController()
            val question=requireNotNull(com.example.data.repository.LocalDiagnosticQuestions.select(0,"primaria",
                controller.evaluateNextStep(emptyList()),emptyList(),emptyList()))
            val option=question.options.first()
            val answers=listOf(com.example.data.model.DiagnosticAnswerRecord(question.stepIndex,question.categoryLabel,
                question.questionText,option.text,option.approachTag,option.correctForMiniTask))
            repo.saveAnswers(id,answers)
            val source=KianiRoomSyncStore(first,vault)
            val key=PortableBackup.createKey()
            file.writeBytes(PortableBackup.seal(key,source.snapshot(id)))
            val raw=PortableBackup.open(key,file.inputStream().use{PortableBackup.readBounded(it)})
            val target=KianiRoomSyncStore(second,vault)
            assertEquals(id,target.restorePortable(raw))
            val recovered=KianiEducationRepository(second)
            assertFalse(recovered.dashboard(id).first.testCompleted)
            assertEquals(answers,recovered.loadAnswers(id))
            assertFalse(recovered.registrationAvailable())
            second.records().delete("installation","identity","active")
            assertFalse(recovered.registrationAvailable())
            assertEquals(id,target.restorePortable(raw))
            assertEquals(answers,recovered.loadAnswers(id))
            assertEquals(listOf(id),second.records().profileAccounts())
        }finally{first.close();second.close();file.delete()}
    }

    @Test fun singleRecoveryKeyRestoresActualRoomAndRejectsInvalidOrDivergentCopies()=runBlocking {
        val first=db();val second=db()
        try {
            val repo=KianiEducationRepository(first);val id=repo.register("Luz Ágil","primaria")
            repo.addTopics(id,"Matematicas")
            repo.recordPractice(id,"key-practice","fractions",com.example.data.model.EvaluationType.QUIZ_LECCION,3,3)
            val source=KianiRoomSyncStore(first,vault)
            source.saveWallet(id,JSONObject().put("balance",900))
            val raw=source.snapshot(id)
            val code=PortableRecoveryKey.seal(raw)
            assertTrue(PortableRecoveryKey.validFormat(code))
            assertFalse(code.contains("Luz"))
            assertNotEquals(code,PortableRecoveryKey.seal(raw))
            assertEquals(raw,PortableRecoveryKey.open(code))
            val pos=code.length/2
            val changed=code.substring(0,pos)+(if(code[pos]=='A')'B' else 'A')+code.substring(pos+1)
            assertTrue(runCatching{PortableRecoveryKey.open(changed)}.isFailure)
            assertTrue(runCatching{PortableRecoveryKey.open(code.dropLast(8))}.isFailure)
            assertFalse(PortableRecoveryKey.validFormat("KIANI-LLAVE1-"+"A".repeat(250_001)))
            assertTrue(runCatching{PortableRecoveryKey.seal("A".repeat(480_001))}.isFailure)
            val random=ByteArray(250_000).also{java.security.SecureRandom().nextBytes(it)}
            val incompressible=android.util.Base64.encodeToString(random,android.util.Base64.NO_WRAP)
            assertTrue(runCatching{PortableRecoveryKey.seal(incompressible)}.exceptionOrNull() is PortableRecoveryKey.TooLarge)
            val target=KianiRoomSyncStore(second,vault)
            assertEquals(id,target.restorePortable(PortableRecoveryKey.open(code)))
            assertEquals(raw,target.snapshot(id))
            assertNull(target.wallet(id));assertNull(target.binding(id))
            assertEquals(1,KianiEducationRepository(second).learning(id).second.size)
            KianiEducationRepository(second).updateSettings(id,"Otro apodo","primaria",2,3.0)
            assertTrue(runCatching{target.restorePortable(PortableRecoveryKey.open(code))}.exceptionOrNull() is SyncConflict)
        }finally{first.close();second.close()}
    }

    @Test fun purchaseOperationSurvivesStoreRecreation()=runBlocking {
        val db=db()
        try {
            val id=KianiEducationRepository(db).register("Estudiante","primaria")
            val s=KianiRoomSyncStore(db,vault);val op=s.pending(id,"buy","fruta_lulo")
            val reopened=KianiRoomSyncStore(db,vault)
            assertEquals(op,reopened.pending(id,"buy","fruta_lulo"))
            reopened.finish(id,"buy","fruta_lulo",op)
            assertNotEquals(op,reopened.pending(id,"buy","fruta_lulo"))
        } finally {db.close()}
    }
}

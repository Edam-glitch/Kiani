package com.example.data.preferences

import android.content.Context
import android.util.AtomicFile
import org.json.JSONObject
import org.json.JSONArray
import java.io.File
import com.example.ui.components.OfflineLearningLibrary
import com.example.data.model.EducationLevels
import com.example.data.ai.KnowledgeProgress
import com.example.data.model.ShopCategory
import com.example.data.model.ShopCatalog
import com.example.data.model.DiagnosticAnswerRecord
import com.example.domain.pedagogy.GuestDiagnostic
import com.example.data.security.PrivacySanitizer

internal data class GuestStudentProfile(
    val nickname: String = "",
    val age: Int? = null,
    val educationLevel: String? = null
) {
    fun valid(): Boolean =
        (nickname.isEmpty() || nickname == PrivacySanitizer.sanitizeNickname(nickname).trim()) &&
            (age == null || age in EducationLevels.MIN_AGE..EducationLevels.MAX_AGE) &&
            (educationLevel == null || educationLevel in EducationLevels.labels)

    companion object {
        fun fromInput(nickname: String, age: Int?, educationLevel: String?) =
            GuestStudentProfile(
                if (nickname.isBlank()) "" else PrivacySanitizer.sanitizeNickname(nickname).trim(),
                age, educationLevel
            ).also { require(it.valid()) }
    }
}

internal data class GuestTutorTurn(val question: String, val answer: String) {
    fun valid(): Boolean = question.isNotBlank() && question.length <= 512 &&
        question == PrivacySanitizer.redactPersonalData(question) &&
        answer.isNotBlank() && answer.length <= MAX_ANSWER

    companion object {
        const val MAX_TURNS = 12
        const val MAX_ANSWER = 4000
    }
}

/** Device-only, deliberately excluded from Android Auto Backup. No Firebase UID or account ledger. */
internal data class GuestProgress(
    val active: Boolean = false,
    val completed: Set<String> = emptySet(),
    val happiness: Int = 85,
    val food: Int = 80,
    val ownedColors: Set<String> = emptySet(),
    val equippedColor: String = "skin_default",
    val farm: GuestFarm = GuestFarm(),
    val ownedAccessories: Set<String> = emptySet(),
    val equippedAccessory: String = "",
    val student: GuestStudentProfile = GuestStudentProfile(),
    val tutorHistory: List<GuestTutorTurn> = emptyList(),
    val diagnosticAnswers: List<DiagnosticAnswerRecord> = emptyList(),
    val sharedCosmeticCosts: Map<String, Int> = emptyMap(),
    val equippedOutfit: String = "",
    val academicRewardIds: Set<String> = emptySet(),
    val mochi: LocalMochiState = LocalMochiState(),
    val petPurchases: Map<String, Int> = emptyMap(),
    val petConsumed: Map<String, Int> = emptyMap(),
    val dailyKoins: LocalDailyKoins = LocalDailyKoins(),
    val benefits: LocalStudyBenefits = LocalStudyBenefits(),
    val petPurchaseCosts: Map<String, Int> = emptyMap(),
    val coinHistory: LocalCoinHistory? = null,
    val lessonEvidence: Map<String, LocalLessonEvidence> = emptyMap(),
    val equippedHair: String = "",
    val diagnosticRound: Int = 0
) {
    fun updateStudent(next: GuestStudentProfile): GuestProgress {
        require(next.valid())
        return copy(student = next, diagnosticAnswers =
            if (student.age == next.age && student.educationLevel == next.educationLevel) diagnosticAnswers
            else emptyList())
    }

    fun submitDiagnostic(step: Int, optionId: String): GuestProgress =
        copy(diagnosticAnswers = GuestDiagnostic.submit(student, diagnosticAnswers, step, optionId, diagnosticRound))

    fun restartDiagnostic(): GuestProgress = copy(diagnosticAnswers = emptyList(), diagnosticRound = (diagnosticRound + 1) % GuestDiagnostic.retakeCount)

    fun recordTutor(question: String, answer: String): GuestProgress {
        val turn = GuestTutorTurn(PrivacySanitizer.redactPersonalData(question), PrivacySanitizer.redactPersonalData(answer).take(GuestTutorTurn.MAX_ANSWER))
        if (!turn.valid()) return this
        return copy(tutorHistory = (tutorHistory + turn).takeLast(GuestTutorTurn.MAX_TURNS))
    }

    val hintsRemaining: Int get() = benefits.hintsRemaining(petPurchases[LocalStudyBenefits.HINT_PACK] ?: 0)
    val multiplierRemaining: Int get() = benefits.multiplierRemaining(petPurchases[LocalStudyBenefits.XP_PACK] ?: 0)
    val studentXp: Long get() = completed.size * LocalStudyBenefits.LESSON_XP + benefits.reviewXp + benefits.bonusXp
    val studentLevel: Long get() = studentXp / 200L + 1L
    fun useHint(): GuestProgress = copy(benefits = benefits.useHint(petPurchases[LocalStudyBenefits.HINT_PACK] ?: 0))
    fun purchaseCost(id: String): Int = petPurchaseCosts[id] ?: ((petPurchases[id] ?: 0) * requireNotNull(ShopCatalog.byId(id)).price.toInt())

    fun complete(id: String): GuestProgress =
        if (id !in ALLOWED_LESSONS || id in completed) this
        else LocalMochiActions.lessonCompleted(copy(completed = completed + id, happiness = (happiness + 5).coerceAtMost(100),
            benefits = benefits.earnXp(petPurchases[LocalStudyBenefits.XP_PACK] ?: 0, LocalStudyBenefits.LESSON_XP, false)))
    fun finishPractice(id: String, correct: Int, total: Int, assisted: Boolean, reviewing: Boolean,
                       day: Int = LocalDailyKoins.today()): GuestProgress {
        val lesson = OfflineLearningLibrary.open(id) ?: return this
        if (reviewing && id !in completed) return this
        if (day !in 0..100000 || total !in 1..lesson.questions.size || correct !in 0..total ||
            (!reviewing && total != lesson.questions.size)) return this
        val evidence = LocalLessonEvidence.record(lessonEvidence[id],lesson.questions.size,correct,total,assisted || reviewing,day)
        val first = id !in completed
        var next = copy(lessonEvidence = lessonEvidence + (id to evidence))
        if (!reviewing) next = next.complete(id)
        if (LocalLessonEvidence.qualifiesForIndependentMission(lesson.questions.size,correct,total,assisted,reviewing)) {
            next = next.earnDaily(if (first && !reviewing) LocalDailyKoins.LESSON else LocalDailyKoins.REVIEW,day)
        }
        return next
    }

    fun reconcileAcademicRewards(evidence: KnowledgeProgress): GuestProgress =
        copy(academicRewardIds = academicRewardIds + GuestAcademicRewards.eligible(evidence))

    fun earnDaily(event: Int, day: Int = LocalDailyKoins.today()): GuestProgress {
        val id = LocalMochiActions.STREAK_PROTECTOR
        val available = (petPurchases[id] ?: 0) - (petConsumed[id] ?: 0)
        val protect = event in setOf(LocalDailyKoins.LESSON, LocalDailyKoins.REVIEW) &&
            day >= dailyKoins.day && dailyKoins.lastStudyDay >= 0 && day - dailyKoins.lastStudyDay == 2 && available > 0
        val next = dailyKoins.earn(event, day, protect)
        if (next == dailyKoins) return this
        return copy(dailyKoins = next, benefits = if (next.reviews > dailyKoins.reviews) benefits.earnXp(petPurchases[LocalStudyBenefits.XP_PACK] ?: 0, LocalStudyBenefits.REVIEW_XP, true) else benefits, petConsumed = if (protect && next.lastStudyDay == day)
            petConsumed + (id to ((petConsumed[id] ?: 0) + 1)) else petConsumed)
    }

    // Balance is derived from unique academic evidence, daily milestones and purchases.
    val koins: Int get() {
        val balance = dailyKoins.total.toLong() + completed.size * KOINS_PER_LESSON + academicRewardIds.sumOf { GuestAcademicRewards.values.getValue(it).toLong() } - ownedColors.sumOf { COLORS.getValue(it).price.toLong() } - farm.spent - ownedAccessories.sumOf { ACCESSORIES.getValue(it).price.toLong() } - sharedCosmeticCosts.values.sumOf { it.toLong() } - petPurchases.keys.sumOf { purchaseCost(it).toLong() }
        require(balance in Int.MIN_VALUE.toLong()..Int.MAX_VALUE.toLong())
        return balance.toInt()
    }

    fun purchaseSharedCosmetic(id: String): GuestProgress {
        val item = GuestCosmetics.byId(id) ?: return this
        if (GuestCosmetics.owns(this, id) || item.price <= 0 || item.price > koins.toLong()) return this
        return copy(sharedCosmeticCosts = sharedCosmeticCosts + (id to item.price.toInt()))
            .equipSharedCosmetic(id)
    }

    fun equipSharedCosmetic(id: String): GuestProgress {
        if (!GuestCosmetics.owns(this, id)) return this
        if (GuestCosmetics.isHair(id)) return copy(equippedHair = id)
        return when (GuestCosmetics.byId(id)?.category) {
            ShopCategory.SKIN -> copy(equippedColor = id)
            ShopCategory.ROPA -> copy(equippedOutfit = id)
            ShopCategory.ACCESORIO -> copy(equippedAccessory = id)
            else -> this
        }
    }

    fun purchaseColor(id: String): GuestProgress {
        val item = COLORS[id] ?: return this
        if (id in ownedColors || koins < item.price) return this
        return copy(ownedColors = ownedColors + id, equippedColor = id)
    }
    fun equipColor(id: String): GuestProgress =
        if (id == "skin_default" || id in ownedColors) copy(equippedColor = id) else this

    fun ownsAccessory(id: String): Boolean = ACCESSORIES[id]?.let { it.price == 0 || id in ownedAccessories } ?: (!GuestCosmetics.isHair(id) && GuestCosmetics.byId(id)?.category == ShopCategory.ACCESORIO && GuestCosmetics.owns(this, id))

    fun purchaseAccessory(id: String): GuestProgress {
        val item = ACCESSORIES[id] ?: return this
        if (ownsAccessory(id) || koins < item.price || GuestCosmetics.legacyAliases.any { (canonical, legacy) -> legacy == id && canonical in sharedCosmeticCosts }) return this
        return copy(ownedAccessories = ownedAccessories + id, equippedAccessory = id)
    }

    fun equipAccessory(id: String): GuestProgress =
        if (id.isEmpty() || ownsAccessory(id)) copy(equippedAccessory = id) else this

    fun buyFarmGrowth(index: Int, expectedRevision: Int) =
        copy(farm = farm.buyGrowth(index, expectedRevision, koins))
    fun buyFarmWater(expectedRevision: Int) =
        copy(farm = farm.buyWater(expectedRevision, koins))

    /** Local rewards derived from completed, valid lessons and the farm mission.
     * No duplicate grants, purchases, account sync or additional persisted state. */
    fun unlockedEmotes(): List<GuestEmote> = EMOTES.filter { canPlayEmote(it.id) }

    fun canPlayEmote(id: String): Boolean {
        val reward = EMOTES.firstOrNull { it.id == id } ?: return false
        return if (reward.requiresFarm) farm.missionComplete
        else completed.count { it in ALLOWED_LESSONS } >= reward.lessons
    }

    data class GuestEmote(val id: String, val title: String, val lessons: Int = 0, val requiresFarm: Boolean = false) {
        val requirement: String get() = when {
            requiresFarm -> "Completa Cosecha sostenible"
            lessons == 0 -> "Disponible desde el inicio"
            else -> "Completa $lessons clases distintas"
        }
    }

    fun feed() = copy(food = (food + 10).coerceAtMost(100))
    fun play() = copy(happiness = (happiness + 5).coerceAtMost(100))
    data class ColorItem(val title: String, val price: Int)
    companion object {
        const val KOINS_PER_LESSON = 20
        // Guest-only milestones; independent from the authenticated shop and prices.
        val EMOTES = listOf(
            GuestEmote("v2_emote_01", "Saludo"),
            GuestEmote("v2_emote_02", "Sonrisa"),
            GuestEmote("v2_emote_16", "Aplauso", 3),
            GuestEmote("v2_emote_23", "Victoria", 6),
            GuestEmote("v2_emote_05", "Baile gracioso", 9),
            GuestEmote("v2_emote_12", "Risa", 10),
            GuestEmote("v2_emote_18", "Giro", 11),
            GuestEmote("v2_emote_22", "Confeti", 12),
            GuestEmote("v2_emote_29", "Baile cumbia", 14),
            GuestEmote("farm_harvest_dance_v1", "Baile de la cosecha", requiresFarm = true)
        )
        // Guest-only prices in whole local Koins, not authenticated catalog prices.
        val ACCESSORIES = linkedMapOf(
            "v2_accesorio_01" to ColorItem("Bufanda explorador", 0),
            "v2_accesorio_02" to ColorItem("Gafas redondas", 20),
            "v2_accesorio_05" to ColorItem("Gorra", 25),
            "v2_accesorio_08" to ColorItem("Corona de flores", 35),
            "v2_accesorio_15" to ColorItem("Brote luminoso", 40),
            "v2_accesorio_03" to ColorItem("Gafas cuadradas", 20),
            "v2_accesorio_04" to ColorItem("Gafas sol", 35),
            "v2_accesorio_06" to ColorItem("Sombrero pescador", 35),
            "v2_accesorio_07" to ColorItem("Boina", 30),
            "v2_accesorio_09" to ColorItem("Corona dorada", 180),
            "v2_accesorio_10" to ColorItem("Diadema", 20),
            "v2_accesorio_11" to ColorItem("Orejas gato", 50),
            "v2_accesorio_12" to ColorItem("Orejas conejo", 50),
            "v2_accesorio_13" to ColorItem("Cuernos dragón", 120),
            "v2_accesorio_14" to ColorItem("Halo", 150),
            "v2_accesorio_16" to ColorItem("Casco bicicleta", 40),
            "v2_accesorio_17" to ColorItem("Casco moto", 65),
            "v2_accesorio_18" to ColorItem("Casco espacial", 180),
            "v2_accesorio_19" to ColorItem("Sombrero mago", 90),
            "v2_accesorio_20" to ColorItem("Sombrero pirata", 80),
            "v2_accesorio_21" to ColorItem("Lazo", 15),
            "v2_accesorio_22" to ColorItem("Pañuelo", 20),
            "v2_accesorio_23" to ColorItem("Mochila escolar", 45),
            "v2_accesorio_24" to ColorItem("Mochila cohete", 150),
            "v2_accesorio_25" to ColorItem("Alas hada", 250),
            "v2_accesorio_26" to ColorItem("Alas dragón", 350),
            "v2_accesorio_27" to ColorItem("Collar estrella", 65),
            "v2_accesorio_28" to ColorItem("Pajarita", 20),
            "v2_accesorio_29" to ColorItem("Corbata", 25),
            "v2_accesorio_30" to ColorItem("Auriculares", 80),
            "v2_accesorio_31" to ColorItem("Antifaz", 40),
            "v2_accesorio_32" to ColorItem("Monóculo", 35),
            "v2_accesorio_33" to ColorItem("Visera", 25),
            "v2_accesorio_34" to ColorItem("Gorro lana", 30),
            "v2_accesorio_35" to ColorItem("Gorro chef", 35),
            "v2_accesorio_36" to ColorItem("Gorro fiesta", 25),
            "v2_accesorio_37" to ColorItem("Tiara cristal", 250),
            "v2_accesorio_38" to ColorItem("Corona lunar", 500),
            "v2_accesorio_39" to ColorItem("Alas celestiales", 750),
            "v2_accesorio_40" to ColorItem("Corona cósmica", 1000)
        )
        val COLORS = linkedMapOf(
            "v2_color_02" to ColorItem("Menta", 20),
            "v2_color_03" to ColorItem("Lavanda", 30),
            "v2_color_04" to ColorItem("Rosa", 30),
            "v2_color_05" to ColorItem("Cielo", 40),
            "v2_color_06" to ColorItem("Melocotón", 20),
            "v2_color_07" to ColorItem("Limón", 25),
            "v2_color_08" to ColorItem("Coral", 25),
            "v2_color_09" to ColorItem("Turquesa", 35),
            "v2_color_10" to ColorItem("Lila", 35),
            "v2_color_11" to ColorItem("Café", 25),
            "v2_color_12" to ColorItem("Gris nube", 25),
            "v2_color_13" to ColorItem("Verde bosque", 40),
            "v2_color_14" to ColorItem("Azul noche", 45),
            "v2_color_15" to ColorItem("Rojo cereza", 40),
            "v2_color_16" to ColorItem("Perla", 60),
            "v2_color_17" to ColorItem("Arena", 30),
            "v2_color_18" to ColorItem("Violeta", 45),
            "v2_color_19" to ColorItem("Cobre", 75),
            "v2_color_20" to ColorItem("Blanco nieve", 50)
        )
        // The catalog is the single source of truth; retained lesson IDs remain stable.
        val ALLOWED_LESSONS = OfflineLearningLibrary.cards.map { it.id }.toSet()
    }
}

internal class LocalProgressStore(context: Context, private val scope: LocalProfileScope) {
    private val file = AtomicFile(File(context.noBackupFilesDir, scope.progressFilename))
    private val maxBytes = 512 * 1024

    fun load(): Result<GuestProgress> = synchronized(lock) { read() }

    private fun hasSavedFile(): Boolean = file.baseFile.exists() || File(file.baseFile.path + ".bak").exists()

    private fun read(): Result<GuestProgress> = runCatching {
        if (!hasSavedFile()) return@runCatching GuestProgress(mochi = LocalMochiState(hatched = false))
        val bytes = file.openRead().use { input ->
            val buffer = ByteArray(maxBytes + 1)
            var size = 0
            while (size < buffer.size) {
                val read = input.read(buffer, size, buffer.size - size)
                if (read <= 0) break
                size += read
            }
            buffer.copyOf(size)
        }
        decode(bytes)
    }

    private fun decode(bytes: ByteArray): GuestProgress {
        require(bytes.size in 1..maxBytes)
        val json = JSONObject(bytes.toString(Charsets.UTF_8))
        val version = json.getInt("version")
        require(version in 1..14)
        if (version < 5) require(bytes.size <= 4096)
        val completed = json.getJSONArray("completed")
        require(completed.length() <= GuestProgress.ALLOWED_LESSONS.size)
        val ids = (0 until completed.length()).map { completed.getString(it) }.toSet()
        require(ids.all { it in GuestProgress.ALLOWED_LESSONS })
        val colors = if (version >= 2) json.getJSONArray("ownedColors") else JSONArray()
        require(colors.length() <= GuestProgress.COLORS.size)
        val owned = (0 until colors.length()).map { colors.getString(it) }.toSet()
        require(owned.size == colors.length() && owned.all { it in GuestProgress.COLORS })
        val equipped = if (version >= 2) json.getString("equippedColor") else "skin_default"
        val accessories = if (version >= 4) json.getJSONArray("ownedAccessories") else JSONArray()
        require(accessories.length() <= GuestProgress.ACCESSORIES.size)
        val ownedAccessories = (0 until accessories.length()).map { accessories.getString(it) }.toSet()
        require(ownedAccessories.size == accessories.length())
        val equippedAccessory = if (version >= 4) json.getString("equippedAccessory") else ""
        require(ids.size == completed.length())
        return GuestProgress(json.getBoolean("active"), ids,
            json.getInt("happiness").also { require(it in 0..100) },
            json.getInt("food").also { require(it in 0..100) }, owned, equipped, if (version >= 3) readFarm(json.getJSONObject("farm")) else GuestFarm(), ownedAccessories, equippedAccessory,
            if (version >= 5) readStudent(json.getJSONObject("student")) else GuestStudentProfile(),
            if (version >= 5) readTutor(json.getJSONArray("tutorHistory")) else emptyList(),
            if (version >= 6) readDiagnostic(json.getJSONArray("diagnosticAnswers")) else emptyList(),
            if (version >= 7) readCosmetics(json.getJSONObject("sharedCosmeticCosts")) else emptyMap(),
            if (version >= 7) json.getString("equippedOutfit") else "",
            if (version >= 8) readRewards(json.getJSONArray("academicRewardIds")) else emptySet(),
            if (version >= 9) LocalMochiState.read(json.getJSONObject("mochi")) else LocalMochiState(),
            if (version >= 9) readPetItems(json.getJSONObject("petPurchases")) else emptyMap(),
            if (version >= 9) readPetItems(json.getJSONObject("petConsumed")) else emptyMap(),
            if (version >= 11) readDaily(json.getJSONObject("dailyKoins")) else LocalDailyKoins(),
            if (version >= 12) readBenefits(json.getJSONObject("benefits")) else LocalStudyBenefits(),
            if (version >= 12) readPetItems(json.getJSONObject("petPurchaseCosts")) else emptyMap(),
            if (version >= 12 && !json.isNull("coinHistory")) readCoinHistory(json.getJSONObject("coinHistory")) else null,
            if (version >= 13) readLessonEvidence(json.getJSONObject("lessonEvidence")) else emptyMap(),
            if (version >= 14) json.getString("equippedHair") else "",
            json.optInt("diagnosticRound", 0)).let { progress ->
            // Legacy files did not retain individual receipt prices; freeze the balance at migration.
            if (version < 12) progress.copy(petPurchaseCosts = progress.petPurchases.keys.associateWith { progress.purchaseCost(it) }) else progress
        }.also(::validate)
    }

    fun save(progress: GuestProgress): Result<Unit> = synchronized(lock) { write(progress) }

    /** Read latest state and commit under the same lock; failed reads never overwrite progress. */
    fun update(change: (GuestProgress) -> GuestProgress): Result<GuestProgress> = synchronized(lock) {
        read().mapCatching { previous ->
            val candidate = change(previous)
            val next = if (candidate.koins != previous.koins) {
                val history = previous.coinHistory ?: LocalCoinHistory(previous.koins)
                candidate.copy(coinHistory = history.record(candidate.koins, movementReason(previous,candidate), System.currentTimeMillis().coerceAtLeast(0L)))
            } else candidate.copy(coinHistory = previous.coinHistory)
            if (next != previous) write(next).getOrThrow()
            next
        }
    }

    private fun encode(progress: GuestProgress): ByteArray {
        validate(progress)
        val bytes = JSONObject().put("version", 14).put("active", progress.active)
            .put("completed", JSONArray(progress.completed.sorted()))
            .put("happiness", progress.happiness).put("food", progress.food)
            .put("ownedColors", JSONArray(progress.ownedColors.sorted()))
            .put("equippedColor", progress.equippedColor)
            .put("farm", writeFarm(progress.farm))
            .put("ownedAccessories", JSONArray(progress.ownedAccessories.sorted()))
            .put("equippedAccessory", progress.equippedAccessory)
            .put("student", JSONObject().put("nickname", progress.student.nickname)
                .put("age", progress.student.age ?: JSONObject.NULL)
                .put("educationLevel", progress.student.educationLevel ?: JSONObject.NULL))
            .put("tutorHistory", JSONArray(progress.tutorHistory.map {
                JSONObject().put("question", it.question).put("answer", it.answer)
            }))
            .put("diagnosticRound", progress.diagnosticRound)
            .put("diagnosticAnswers", JSONArray(progress.diagnosticAnswers.map {
                JSONObject().put("step", it.stepIndex).put("category", it.categoryLabel)
                    .put("question", it.questionText).put("selected", it.selectedOptionText)
                    .put("approach", it.approachTag).put("correct", it.solvedCorrectly)
            }))
            .put("sharedCosmeticCosts", JSONObject(progress.sharedCosmeticCosts))
            .put("equippedOutfit", progress.equippedOutfit)
            .put("academicRewardIds", JSONArray(progress.academicRewardIds.sorted()))
            .put("mochi", progress.mochi.json())
            .put("petPurchases", JSONObject(progress.petPurchases))
            .put("petConsumed", JSONObject(progress.petConsumed))
            .put("dailyKoins", writeDaily(progress.dailyKoins))
            .put("benefits", writeBenefits(progress.benefits))
            .put("petPurchaseCosts", JSONObject(progress.petPurchaseCosts))
            .put("coinHistory", progress.coinHistory?.let(::writeCoinHistory) ?: JSONObject.NULL)
            .put("lessonEvidence", writeLessonEvidence(progress.lessonEvidence))
            .put("equippedHair", progress.equippedHair)
            .toString().toByteArray(Charsets.UTF_8)
        require(bytes.size in 1..maxBytes)
        return bytes
    }

    private fun write(progress: GuestProgress): Result<Unit> = runCatching {
        val bytes = encode(progress)
        val stream = file.startWrite()
        try {
            stream.write(bytes)
            file.finishWrite(stream)
        } catch (e: Exception) {
            file.failWrite(stream)
            throw e
        }
    }

    /**
     * Snapshot transport boundary: a Google profile may explicitly back up its own local state.
     * Guest profiles cannot use it. This does not perform network calls, grant server Koins or
     * represent a complete backup of game/art/knowledge files.
     */
    fun accountSnapshot(): Result<LocalAccountSnapshot> = synchronized(lock) { runCatching {
        require(scope is LocalProfileScope.Google) { "El invitado no tiene copia en la nube." }
        require(hasSavedFile()) { "Todavía no existe progreso local de esta cuenta." }
        val current = read().getOrThrow()
        val progress = current.copy(active = false, tutorHistory = current.tutorHistory.map { turn ->
            turn.copy(answer = PrivacySanitizer.redactPersonalData(turn.answer).take(GuestTutorTurn.MAX_ANSWER))
        })
        val payload = encode(progress).toString(Charsets.UTF_8)
        LocalAccountSnapshot.create(scope.knowledgeNamespace, payload, maxBytes)
    } }

    /** Capture exactly the reviewed local revision under the same lock as progress updates. */
    fun accountSnapshotForToken(expected: String?): Result<LocalAccountSnapshot> = synchronized(lock) { runCatching {
        require(expected != null && accountRestoreToken().getOrThrow() == expected) {
            "El progreso local cambió. Revísalo antes de guardar la copia."
        }
        accountSnapshot().getOrThrow()
    } }

    /** New account only, after the caller verifies no legacy profile or backup exists. */
    fun initializeAccount(): Result<GuestProgress> = synchronized(lock) { runCatching {
        require(scope is LocalProfileScope.Google)
        require(!hasSavedFile()) { "La cuenta ya tiene progreso local." }
        val fresh = GuestProgress(mochi = LocalMochiState(hatched = false))
        write(fresh).getOrThrow()
        fresh
    } }

    /** Current content fingerprint for an explicit compare-and-replace operation. */
    fun accountRestoreToken(): Result<String?> = synchronized(lock) { runCatching {
        require(scope is LocalProfileScope.Google)
        if (!hasSavedFile()) null else LocalAccountSnapshot.fingerprint(encode(read().getOrThrow()))
    } }

    /** A stale token, unreadable local file or malformed snapshot never overwrites saved progress. */
    fun restoreAccountSnapshot(snapshot: LocalAccountSnapshot, expectedCurrentToken: String?): Result<GuestProgress> =
        synchronized(lock) { runCatching {
            require(scope is LocalProfileScope.Google && snapshot.ownerNamespace == scope.knowledgeNamespace)
            val bytes = snapshot.verifiedBytes(scope.knowledgeNamespace,maxBytes)
            val restored = decode(bytes).copy(active = false)
            // Do not transfer raw unredacted legacy tutor text through restore.
            require(restored.tutorHistory.all { it.answer == PrivacySanitizer.redactPersonalData(it.answer) })
            val current = accountRestoreToken().getOrThrow()
            require(current == expectedCurrentToken) { "El progreso local cambió desde la última revisión." }
            write(restored).getOrThrow()
            restored
        } }

    private fun validate(progress: GuestProgress) {
        require(progress.completed.all { it in GuestProgress.ALLOWED_LESSONS })
        require(progress.lessonEvidence.all { (id,evidence) -> id in progress.completed && OfflineLearningLibrary.open(id)?.questions?.size?.let { evidence.valid(it) } == true })
        require(progress.happiness in 0..100 && progress.food in 0..100)
        require(progress.ownedColors.all { it in GuestProgress.COLORS })
        require(progress.equippedColor == "skin_default" || progress.equippedColor in progress.ownedColors ||
            (GuestCosmetics.byId(progress.equippedColor)?.category == ShopCategory.SKIN && GuestCosmetics.owns(progress, progress.equippedColor)))
        require(progress.ownedAccessories.all { (GuestProgress.ACCESSORIES[it]?.price ?: 0) > 0 })
        require(progress.equippedAccessory.isEmpty() || progress.ownsAccessory(progress.equippedAccessory))
        require(progress.equippedHair.isEmpty() || GuestCosmetics.isHair(progress.equippedHair) && GuestCosmetics.owns(progress, progress.equippedHair))
        require(progress.sharedCosmeticCosts.size <= GuestCosmetics.items.size)
        require(progress.sharedCosmeticCosts.all { (id, cost) ->
            GuestCosmetics.byId(id)?.price?.let { it > 0L } == true && cost in 1..100000 &&
                GuestCosmetics.legacyAliases[id]?.let { it !in progress.ownedAccessories } != false
        })
        require(progress.equippedOutfit.isEmpty() ||
            (GuestCosmetics.byId(progress.equippedOutfit)?.category == ShopCategory.ROPA && GuestCosmetics.owns(progress, progress.equippedOutfit)))
        require(progress.farm.valid())
        require(progress.academicRewardIds.all { it in GuestAcademicRewards.values })
        require(progress.mochi.valid())
        require(progress.dailyKoins.valid())
        require(progress.petPurchases.all { (id, count) ->
            (id in LocalMochiActions.consumables && count in 1..10000) ||
                (id in LocalMochiActions.permanent && count == 1)
        })
        require(progress.petConsumed.all { (id, count) ->
            id in LocalMochiActions.consumables && count in 1..(progress.petPurchases[id] ?: 0)
        })
        require(progress.mochi.decor.isEmpty() || progress.mochi.decor in progress.petPurchases)
        require(!progress.mochi.expanded || "ampliacion_vivienda" in progress.petPurchases)
        require(progress.petPurchaseCosts.all { (id, cost) -> id in progress.petPurchases && cost.toLong() in progress.petPurchases.getValue(id).toLong()..(progress.petPurchases.getValue(id) * 100000L) })
        require(progress.petConsumed.keys.none { it == LocalStudyBenefits.HINT_PACK || it == LocalStudyBenefits.XP_PACK })
        require(progress.benefits.valid(progress.petPurchases[LocalStudyBenefits.HINT_PACK] ?: 0, progress.petPurchases[LocalStudyBenefits.XP_PACK] ?: 0))
        require(progress.koins >= 0)
        require(progress.coinHistory?.valid(progress.koins) != false)
        require(progress.student.valid())
        require(progress.tutorHistory.size <= GuestTutorTurn.MAX_TURNS)
        require(progress.tutorHistory.all { it.valid() })
        require(progress.diagnosticRound in 0 until GuestDiagnostic.retakeCount)
        require(GuestDiagnostic.valid(progress.student, progress.diagnosticAnswers, progress.diagnosticRound))
    }

    private fun movementReason(before: GuestProgress, after: GuestProgress): String {
        val bought = after.petPurchases.keys.firstOrNull { (after.petPurchases[it] ?: 0) > (before.petPurchases[it] ?: 0) }
            ?: (after.sharedCosmeticCosts.keys - before.sharedCosmeticCosts.keys).firstOrNull()
            ?: (after.ownedColors - before.ownedColors).firstOrNull()
            ?: (after.ownedAccessories - before.ownedAccessories).firstOrNull()
        if (after.koins < before.koins) return if (bought != null) ("Compra: " + (LocalMochiActions.byId(bought)?.name ?: GuestProgress.ACCESSORIES[bought]?.title ?: bought)).take(135) else "Compra o mejora local"
        return when {
            after.completed != before.completed && after.dailyKoins != before.dailyKoins -> "Práctica y misión diaria"
            after.completed != before.completed -> "Primera práctica"
            after.academicRewardIds != before.academicRewardIds -> "Recompensa de aprendizaje"
            after.dailyKoins != before.dailyKoins -> "Misiones y racha"
            else -> "Recompensa local"
        }
    }

    private fun writeLessonEvidence(values: Map<String,LocalLessonEvidence>) = JSONObject().apply {
        values.toSortedMap().forEach { (id,e) ->
            put(id,JSONObject().put("attempts",e.attempts).put("bestIndependent",e.bestIndependent)
                .put("lastCorrect",e.lastCorrect).put("lastTotal",e.lastTotal)
                .put("lastAssisted",e.lastAssisted).put("lastDay",e.lastDay))
        }
    }
    private fun readLessonEvidence(json: JSONObject): Map<String,LocalLessonEvidence> {
        require(json.length() <= GuestProgress.ALLOWED_LESSONS.size)
        return json.keys().asSequence().associateWith { id ->
            val e = json.getJSONObject(id)
            LocalLessonEvidence(e.getInt("attempts"),e.getInt("bestIndependent"),e.getInt("lastCorrect"),
                e.getInt("lastTotal"),e.getBoolean("lastAssisted"),e.getInt("lastDay"))
        }
    }

    private fun writeBenefits(b: LocalStudyBenefits) = JSONObject().put("hintsUsed",b.hintsUsed)
        .put("multiplierUsed",b.multiplierUsed).put("reviewXp",b.reviewXp).put("bonusXp",b.bonusXp)
    private fun readBenefits(j: JSONObject) = LocalStudyBenefits(j.getInt("hintsUsed"),j.getInt("multiplierUsed"),
        j.getLong("reviewXp"),j.getLong("bonusXp"))
    private fun writeCoinHistory(h: LocalCoinHistory) = JSONObject().put("opening",h.opening)
        .put("entries",JSONArray(h.entries.map { JSONObject().put("delta",it.delta).put("after",it.balanceAfter)
            .put("reason",it.reason).put("time",it.timeMs) }))
    private fun readCoinHistory(j: JSONObject): LocalCoinHistory {
        val entries = j.getJSONArray("entries")
        require(entries.length() <= LocalCoinHistory.LIMIT)
        return LocalCoinHistory(j.getInt("opening"),(0 until entries.length()).map {
            val e = entries.getJSONObject(it)
            LocalCoinMovement(e.getInt("delta"),e.getInt("after"),e.getString("reason"),e.getLong("time"))
        })
    }

    private fun writeDaily(d: LocalDailyKoins) = JSONObject().put("day",d.day).put("mask",d.mask)
        .put("lastStudyDay",d.lastStudyDay).put("streak",d.streak).put("longest",d.longest)
        .put("studyDays",d.studyDays).put("lessons",d.lessons).put("care",d.care).put("reviews",d.reviews)

    private fun readDaily(j: JSONObject) = LocalDailyKoins(j.getInt("day"),j.getInt("mask"),
        j.getInt("lastStudyDay"),j.getInt("streak"),j.getInt("longest"),j.getInt("studyDays"),
        j.getInt("lessons"),j.getInt("care"),j.getInt("reviews"))

    private fun readPetItems(json: JSONObject): Map<String, Int> {
        require(json.length() <= ShopCatalog.items.size)
        return json.keys().asSequence().associateWith { json.getInt(it) }
    }

    private fun readRewards(json: JSONArray): Set<String> {
        require(json.length() <= GuestAcademicRewards.values.size)
        return (0 until json.length()).map { json.getString(it) }.toSet().also {
            require(it.size == json.length())
        }
    }

    private fun readCosmetics(json: JSONObject): Map<String, Int> {
        require(json.length() <= GuestCosmetics.items.size)
        return json.keys().asSequence().associateWith { json.getInt(it) }
    }

    private fun readDiagnostic(json: JSONArray): List<DiagnosticAnswerRecord> {
        require(json.length() <= 12)
        return (0 until json.length()).map {
            val a = json.getJSONObject(it)
            DiagnosticAnswerRecord(stepIndex = a.getInt("step"), categoryLabel = a.getString("category"),
                questionText = a.getString("question"), selectedOptionText = a.getString("selected"),
                approachTag = a.getString("approach"), solvedCorrectly = a.getBoolean("correct"))
        }
    }

    private fun readStudent(json: JSONObject) = GuestStudentProfile(
        json.getString("nickname"),
        if (json.isNull("age")) null else json.getInt("age"),
        if (json.isNull("educationLevel")) null else json.getString("educationLevel")
    )

    private fun readTutor(json: JSONArray): List<GuestTutorTurn> {
        require(json.length() <= GuestTutorTurn.MAX_TURNS)
        return (0 until json.length()).map {
            val turn = json.getJSONObject(it)
            GuestTutorTurn(turn.getString("question"), turn.getString("answer"))
        }
    }

    private fun writeFarm(f: GuestFarm) = JSONObject()
        .put("day", f.day).put("water", f.water).put("credits", f.credits)
        .put("harvested", f.harvested).put("kinds", JSONArray(f.kinds.sorted()))
        .put("restoredSoil", f.restoredSoil).put("growthPurchases", f.growthPurchases)
        .put("waterPurchases", f.waterPurchases).put("revision", f.revision)
        .put("plots", JSONArray(f.plots.map { p ->
            JSONObject().put("crop", p.crop).put("growth", p.growth).put("wet", p.wet).put("soil", p.soil)
        }))

    private fun readFarm(j: JSONObject): GuestFarm {
        val plots = j.getJSONArray("plots")
        val kinds = j.getJSONArray("kinds")
        require(plots.length() == 6 && kinds.length() <= GuestFarm.CROPS.size)
        val ids = (0 until kinds.length()).map { kinds.getInt(it) }.toSet()
        require(ids.size == kinds.length())
        return GuestFarm(j.getInt("day"), j.getInt("water"), j.getInt("credits"),
            (0 until plots.length()).map {
                val p = plots.getJSONObject(it)
                GuestFarm.Plot(p.getInt("crop"), p.getInt("growth"), p.getBoolean("wet"), p.getInt("soil"))
            }, j.getInt("harvested"), ids, j.getBoolean("restoredSoil"),
            j.getInt("growthPurchases"), j.getInt("waterPurchases"), j.getInt("revision"))
    }

    fun reset(): Result<Unit> = save(GuestProgress())

    private companion object { val lock = Any() }
}

/** Compatibility entry point for existing guest screens and tests. */
internal class GuestProgressStore(context: Context) {
    private val delegate = LocalProgressStore(context, LocalProfileScope.Guest)
    fun load() = delegate.load()
    fun save(progress: GuestProgress) = delegate.save(progress)
    fun update(change: (GuestProgress) -> GuestProgress) = delegate.update(change)
    fun reset() = delegate.reset()
}

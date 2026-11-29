package com.example.data.preferences

import com.example.data.model.InventoryItem
import com.example.data.model.PetStage
import com.example.data.model.ShopCatalog
import com.example.data.model.ShopCategory
import com.example.data.model.ShopItem
import com.example.data.model.VirtualPet
import com.example.domain.pet.MochiPetEngine
import com.example.domain.pet.MochiEmotionalState
import com.example.data.security.PrivacySanitizer
import com.example.data.resilience.EduCoinLedgerGuard
import org.json.JSONObject

/** Local persistence of the same VirtualPet used by the authenticated world.
 * Food, happiness and equipped cosmetic slots remain in legacy fields for migration.
 */
internal data class LocalMochiState(
    val name: String = "Mochi",
    val xp: Long = 1,
    val energy: Long = 85,
    val hygiene: Long = 85,
    val fitness: Long = 70,
    val education: Long = 70,
    val rest: Long = 85,
    val affection: Long = 90,
    val intelligence: Long = 10,
    val strength: Long = 10,
    val creativity: Long = 10,
    val agility: Long = 10,
    val curiosity: Long = 15,
    val gifts: Long = 0,
    val lastVisit: Long = 0,
    val emotion: String = "curioso",
    val dialogue: String = "¡Aprendamos juntos!",
    val decor: String = "",
    val expanded: Boolean = false,
    val hatched: Boolean = true
) {
    fun toPet(progress: GuestProgress, scope: LocalProfileScope = LocalProfileScope.Guest) = VirtualPet(
        userId = scope.profileId, name = name, hatched = hatched,
        stage = PetStage.forXp(xp, hatched).key, petXp = xp, emotionalState = emotion,
        food = progress.food.toLong(), happiness = progress.happiness.toLong(),
        energy = energy, hygiene = hygiene, fitness = fitness, education = education, rest = rest,
        affection = affection, intelligence = intelligence, strength = strength, creativity = creativity,
        agility = agility, curiosity = curiosity, giftCount = gifts, lastVisitEpochMs = lastVisit,
        equippedSkin = progress.equippedColor, equippedAccessory = progress.equippedAccessory,
        equippedOutfit = progress.equippedOutfit, equippedDecor = decor, houseExpanded = expanded,
        unlockedAnimations = listOf("saludo") + if ("ventaja_animacion_mascota" in progress.petPurchases) listOf("baile_estelar") else emptyList(),
        lastDialogue = dialogue
    )

    fun valid() = name.isNotBlank() && name.length <= 30 && name == PrivacySanitizer.redactPersonalData(name) &&
        xp in 1..1_000_000_000 && gifts in 0..1_000_000_000 && lastVisit >= 0 &&
        listOf(energy,hygiene,fitness,education,rest,affection).all { it in 0..100 } &&
        listOf(intelligence,strength,creativity,agility,curiosity).all { it in 0..1000 } &&
        MochiEmotionalState.entries.any { it.key == emotion } && dialogue.length <= 580 &&
        dialogue == PrivacySanitizer.redactPersonalData(dialogue) &&
        (decor.isEmpty() || decor == "decoracion_habitacion")

    fun json() = JSONObject().put("name",name).put("xp",xp).put("energy",energy)
        .put("hygiene",hygiene).put("fitness",fitness).put("education",education).put("rest",rest)
        .put("affection",affection).put("intelligence",intelligence).put("strength",strength)
        .put("creativity",creativity).put("agility",agility).put("curiosity",curiosity)
        .put("gifts",gifts).put("lastVisit",lastVisit).put("emotion",emotion).put("dialogue",dialogue)
        .put("decor",decor).put("expanded",expanded).put("hatched",hatched)

    companion object {
        fun fromPet(p: VirtualPet) = LocalMochiState(p.name,p.petXp.coerceIn(1,1_000_000_000),p.energy,
            p.hygiene,p.fitness,p.education,p.rest,p.affection,p.intelligence,p.strength,p.creativity,
            p.agility,p.curiosity,p.giftCount.coerceIn(0,1_000_000_000),p.lastVisitEpochMs,p.emotionalState,
            PrivacySanitizer.redactPersonalData(p.lastDialogue).take(580),p.equippedDecor,p.houseExpanded,p.hatched)
        fun read(j: JSONObject) = LocalMochiState(j.getString("name"),j.getLong("xp"),j.getLong("energy"),
            j.getLong("hygiene"),j.getLong("fitness"),j.getLong("education"),j.getLong("rest"),j.getLong("affection"),
            j.getLong("intelligence"),j.getLong("strength"),j.getLong("creativity"),j.getLong("agility"),
            j.getLong("curiosity"),j.getLong("gifts"),j.getLong("lastVisit"),j.getString("emotion"),
            j.getString("dialogue"),j.getString("decor"),j.getBoolean("expanded"),j.optBoolean("hatched",true)).also { require(it.valid()) }
    }
}

/** All purchases and care use validated catalog IDs; no remote ledger or official grades. */
internal object LocalMochiActions {
    const val STREAK_PROTECTOR = "ventaja_protector_racha"
    val consumables = setOf("fruta_lulo","comida_completa","regalo_cajita_sorpresa", STREAK_PROTECTOR, LocalStudyBenefits.HINT_PACK, LocalStudyBenefits.XP_PACK)
    val permanent = setOf("juguete_basico","material_escolar","accesorio_deportivo",
        "decoracion_habitacion","ampliacion_vivienda","ventaja_animacion_mascota","ventaja_mision_especial")
    val freeActions = setOf("feed_free","bathe","sleep","study_school","train_gym","play_park","hug")
    // Keep historical ownership fields and prices; expose a single read model.
    val catalog: List<ShopItem> by lazy { (ShopCatalog.items.filter {
        GuestCosmetics.byId(it.catalogId) != null || it.catalogId in consumables || it.catalogId in permanent
    } + GuestCosmetics.items + GuestProgress.COLORS.map { (id, item) ->
        ShopItem(id, item.title, "Color para personalizar a Mochi.", item.price.toLong(), ShopCategory.SKIN, false, "Color equipable")
    } + GuestProgress.ACCESSORIES.filterKeys { it !in GuestCosmetics.legacyAliases.values }.map { (id, item) ->
        ShopItem(id, item.title, "Accesorio para personalizar a Mochi.", item.price.toLong(), ShopCategory.ACCESORIO, false, "Accesorio equipable")
    }).distinctBy { it.catalogId } }
    private val itemsById by lazy { catalog.associateBy { it.catalogId } }

    fun byId(id: String): ShopItem? = itemsById[id]

    fun equip(p: GuestProgress, id: String): GuestProgress {
        if (!p.mochi.hatched || inventory(p).none { it.catalogId == id }) return p
        return when {
            id in GuestProgress.COLORS -> p.equipColor(id)
            id in GuestProgress.ACCESSORIES -> p.equipAccessory(id)
            id == "decoracion_habitacion" -> p.copy(mochi = p.mochi.copy(decor = id))
            else -> p.equipSharedCosmetic(id)
        }
    }

    fun inventory(progress: GuestProgress, scope: LocalProfileScope = LocalProfileScope.Guest): List<InventoryItem> =
        catalog.mapNotNull { item ->
            val count = if (item.catalogId == LocalStudyBenefits.HINT_PACK) { if (item.catalogId in progress.petPurchases) progress.hintsRemaining else 0 }
            else if (item.catalogId == LocalStudyBenefits.XP_PACK) progress.multiplierRemaining
            else if (item.catalogId in consumables)
                (progress.petPurchases[item.catalogId] ?: 0) - (progress.petConsumed[item.catalogId] ?: 0)
            else if (item.catalogId in progress.ownedColors || item.catalogId in GuestProgress.ACCESSORIES && progress.ownsAccessory(item.catalogId)) 1
            else if (item.catalogId in permanent && item.catalogId in progress.petPurchases ||
                GuestCosmetics.owns(progress,item.catalogId)) 1 else 0
            if (count <= 0) null else InventoryItem(id = item.catalogId, userId = scope.profileId,
                catalogId = item.catalogId,name = item.name,category = item.category.key,quantity = count.toLong())
        }

    fun hatch(p: GuestProgress, rawName: String, now: Long): GuestProgress {
        if (p.mochi.hatched) return p
        val name = MochiPetEngine.normalizePetName(PrivacySanitizer.redactPersonalData(rawName))
        return p.copy(mochi = p.mochi.copy(hatched = true, name = name, lastVisit = now.coerceAtLeast(0L),
            dialogue = "¡Hola! Soy tu nuevo compañero de aprendizaje."))
    }

    fun care(p: GuestProgress, action: String, itemId: String?, now: Long): GuestProgress {
        if (!p.mochi.hatched) return p
        val item = inventory(p).firstOrNull { it.catalogId == itemId }
        if (itemId != null && item == null || !MochiPetEngine.allowsCareItem(action,item)) return p
        val next = MochiPetEngine.applyCareAction(p.mochi.toPet(p),action,item,now).updatedPet
        return p.copy(food = next.food.toInt(), happiness = next.happiness.toInt(),
            mochi = LocalMochiState.fromPet(next),
            petConsumed = if (itemId != null && itemId in consumables) p.petConsumed +
                (itemId to ((p.petConsumed[itemId] ?: 0) + 1)) else p.petConsumed)
    }

    fun welcome(p: GuestProgress, now: Long): GuestProgress {
        if (!p.mochi.hatched || now <= p.mochi.lastVisit) return p
        val next = MochiPetEngine.applyGentleAbsenceRecovery(p.mochi.toPet(p), now).updatedPet
        return p.copy(food = next.food.toInt(), happiness = next.happiness.toInt(),
            mochi = LocalMochiState.fromPet(next))
    }

    /** Completion is not a passing grade; award only the base pet XP once per unique lesson. */
    fun lessonCompleted(p: GuestProgress): GuestProgress {
        if (!p.mochi.hatched) return p
        val next = p.mochi.toPet(p).let { pet ->
            val xp = (pet.petXp + 15L).coerceAtMost(1_000_000_000L)
            pet.copy(petXp = xp, stage = PetStage.forXp(xp, true).key,
                education = (pet.education + 5).coerceAtMost(100),
                emotionalState = MochiEmotionalState.CELEBRANDO.key,
                lastDialogue = "¡Completaste una práctica! Sigamos aprendiendo.")
        }
        return p.copy(mochi = LocalMochiState.fromPet(next))
    }

    /** Same purchase validation used by the cloud shop; expose an explicit rejection to the UI. */
    fun purchaseFailure(p: GuestProgress, id: String): String? {
        val item = byId(id) ?: return "Artículo no disponible."
        if (!p.mochi.hatched) return "Necesitas una mascota activa."

        val owned = inventory(p).firstOrNull { it.catalogId == id }?.quantity ?: 0L
        if (ShopCatalog.byId(id) != null) {
            EduCoinLedgerGuard.validatePurchase(p.koins.toLong(),item,owned)?.let { return it }
        } else {
            // Only the trusted local cosmetic catalog; never accept caller-provided prices.
            if (owned > 0L) return "Ya tienes ${item.name} en tu colección."
            if (item.consumable || item.price !in 1L..EduCoinLedgerGuard.MAX_SINGLE_TX_AMOUNT) return "Artículo no disponible."
            if (p.koins.toLong() < item.price) return "No tienes suficientes Koins."
        }
        val protectors = (p.petPurchases[STREAK_PROTECTOR] ?: 0) - (p.petConsumed[STREAK_PROTECTOR] ?: 0)
        EduCoinLedgerGuard.validateBenefitCapacity(id,p.hintsRemaining.toLong(),p.multiplierRemaining.toLong(),protectors.toLong())?.let { return it }
        if ((p.petPurchases[id] ?: 0) >= 10000) return "Alcanzaste el límite de compras de este artículo."
        return null
    }

    fun buy(p: GuestProgress, id: String): GuestProgress {
        if (purchaseFailure(p,id) != null) return p
        val item = requireNotNull(byId(id))
        if (id in GuestProgress.COLORS) return p.purchaseColor(id)
        if (id in GuestProgress.ACCESSORIES) return p.purchaseAccessory(id)
        if (GuestCosmetics.byId(id) != null) return p.purchaseSharedCosmetic(id)
        val count = p.petPurchases[id] ?: 0
        return p.copy(petPurchases = p.petPurchases + (id to (count + 1)),
            petPurchaseCosts = p.petPurchaseCosts + (id to (p.purchaseCost(id) + item.price.toInt())),
            happiness = when(id) { "ampliacion_vivienda" -> 100; "ventaja_animacion_mascota" -> (p.happiness + 15).coerceAtMost(100); else -> p.happiness },
            mochi = if (id == "ampliacion_vivienda") p.mochi.copy(expanded = true) else p.mochi)
    }
}

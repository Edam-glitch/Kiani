package com.example.domain.pet

import com.example.data.model.InventoryItem
import com.example.data.model.PetStage
import com.example.data.model.ShopCategory
import com.example.data.model.VirtualPet
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/**
 * Emotional states of Kiani's mochi companion.
 * Zero-guilt design: never includes dying, sick, angry, or guilt-tripping states.
 */
enum class MochiEmotionalState(
    val key: String,
    val label: String,
    val defaultClip: MochiAnimClip
) {
    RADIANTE("radiante", "Radiante", MochiAnimClip.BOUNCE_JOY),
    FELIZ("feliz", "Feliz", MochiAnimClip.IDLE_HAPPY),
    CURIOSO("curioso", "Curioso", MochiAnimClip.TILT_CURIOUS),
    CONCENTRADO("concentrado", "Concentrado", MochiAnimClip.STUDY_FOCUS),
    SONOLIENTO("sonoliento", "Con sueñito", MochiAnimClip.DROWSY_SWAY),
    HAMBRIENTO_SUAVE("hambriento_suave", "Con antojito", MochiAnimClip.TUMMY_WIGGLE),
    CELEBRANDO("celebrando", "Celebrando", MochiAnimClip.CELEBRATE_SQUISH),
    ORGULLOSO("orgulloso", "Orgulloso de ti", MochiAnimClip.PROUD_SPARKLE),
    TRANQUILO("tranquilo", "Tranquilo", MochiAnimClip.IDLE_BREATH);

    companion object {
        fun fromKey(raw: String?): MochiEmotionalState =
            entries.firstOrNull { it.key.equals(raw?.trim(), ignoreCase = true) } ?: TRANQUILO
    }
}

/**
 * Pure domain result of applying a pet care, feeding, rest, gift, toy, or academic event.
 */
data class MochiStateTransition(
    val updatedPet: VirtualPet,
    val emotionalState: MochiEmotionalState,
    val animationEvent: MochiAnimationEvent,
    val feedbackMessage: String,
    val evolvedTo: PetStage? = null
)

/**
 * Core domain engine for Kiani's mochi-inspired virtual pet.
 *
 * Guarantees:
 * - Random default initial name between "Yuls" and "Kiani", editable anytime.
 * - Tracks hunger (food), rest, energy, hygiene, fitness, education, affection, happiness,
 *   gifts, clothing, accessories, toys, skins, decor, and permanent non-regressing evolution.
 * - NEVER dies, NEVER regresses in evolution stage, and NEVER emotionally punishes absence.
 */
object MochiPetEngine {

    val DEFAULT_INITIAL_NAMES: List<String> = listOf("Yuls", "Kiani")

    // Soft comfort floors guarantee the mochi pet NEVER hits critical/death states.
    const val SAFE_NEED_FLOOR = 35L
    const val MAX_NEED = 100L
    const val MAX_ATTRIBUTE = 1000L

    /**
     * Picks the initial mochi pet name randomly between "Yuls" and "Kiani".
     */
    fun pickInitialPetName(random: Random = Random.Default): String =
        DEFAULT_INITIAL_NAMES[random.nextInt(DEFAULT_INITIAL_NAMES.size)]

    /**
     * Normalizes a custom pet name while respecting Firestore bounds (1..30 chars).
     */
    fun normalizePetName(rawName: String, fallbackRandom: Random = Random.Default): String {
        val cleaned = rawName.trim().replace(Regex("\\s+"), " ").take(30)
        return cleaned.ifBlank { pickInitialPetName(fallbackRandom) }
    }

    /**
     * Evaluates the mochi pet's current emotional state from its needs and context.
     */
    fun evaluateEmotionalState(pet: VirtualPet, recentAcademicWin: Boolean = false): MochiEmotionalState {
        if (!pet.hatched) return MochiEmotionalState.CURIOSO
        if (recentAcademicWin) return MochiEmotionalState.CELEBRANDO
        return when {
            pet.rest < 48L || pet.energy < 45L -> MochiEmotionalState.SONOLIENTO
            pet.food < 48L -> MochiEmotionalState.HAMBRIENTO_SUAVE
            pet.happiness >= 90L && pet.affection >= 85L && pet.food >= 75L -> MochiEmotionalState.RADIANTE
            pet.education >= 85L && pet.curiosity >= 25L -> MochiEmotionalState.CURIOSO
            pet.happiness >= 75L -> MochiEmotionalState.FELIZ
            else -> MochiEmotionalState.TRANQUILO
        }
    }

    /**
     * Applies gentle, non-punitive passive time passage when a student returns after hours or days away.
     * - Needs soften slowly and NEVER drop below [SAFE_NEED_FLOOR].
     * - Rest actually recovers while the student was away (the mochi took peaceful naps!).
     * - Returns a warm, zero-guilt welcome message.
     */
    fun applyGentleAbsenceRecovery(
        pet: VirtualPet,
        nowEpochMs: Long = System.currentTimeMillis()
    ): MochiStateTransition {
        val lastVisit = pet.lastVisitEpochMs
        if (!pet.hatched || lastVisit <= 0L || nowEpochMs <= lastVisit) {
            val emotion = evaluateEmotionalState(pet)
            return MochiStateTransition(
                updatedPet = pet.copy(
                    emotionalState = emotion.key,
                    lastVisitEpochMs = nowEpochMs
                ),
                emotionalState = emotion,
                animationEvent = MochiAnimationEvent.IdleRefresh,
                feedbackMessage = pet.lastDialogue
            )
        }

        val elapsedHours = ((nowEpochMs - lastVisit) / 3_600_000L).coerceIn(0L, 168L)
        if (elapsedHours < 4L) {
            val emotion = evaluateEmotionalState(pet)
            return MochiStateTransition(
                updatedPet = pet.copy(
                    emotionalState = emotion.key,
                    lastVisitEpochMs = nowEpochMs
                ),
                emotionalState = emotion,
                animationEvent = MochiAnimationEvent.IdleRefresh,
                feedbackMessage = pet.lastDialogue
            )
        }

        // Gentle appetite softening (capped by SAFE_NEED_FLOOR — never starving, never dying)
        val gentleFoodDrop = (elapsedHours / 4L).coerceAtMost(30L)
        val gentleHygieneDrop = (elapsedHours / 8L).coerceAtMost(20L)
        // Peaceful nap recovery while waiting calmly for the student
        val peacefulRestGain = (elapsedHours * 3L).coerceAtMost(35L)

        val nextFood = max(SAFE_NEED_FLOOR, pet.food - gentleFoodDrop)
        val nextHygiene = max(SAFE_NEED_FLOOR + 10L, pet.hygiene - gentleHygieneDrop)
        val nextRest = min(MAX_NEED, pet.rest + peacefulRestGain)
        val nextEnergy = min(MAX_NEED, max(SAFE_NEED_FLOOR + 15L, pet.energy + (peacefulRestGain / 2L)))

        val updated = pet.copy(
            food = nextFood,
            hygiene = nextHygiene,
            rest = nextRest,
            energy = nextEnergy,
            lastVisitEpochMs = nowEpochMs
        )
        val emotion = evaluateEmotionalState(updated)
        val welcomeLine = if (elapsedHours >= 24L) {
            "¡Qué alegría verte de vuelta! Estuve descansando suavecito mientras volvías. ¿Aprendemos algo nuevo a tu ritmo?"
        } else {
            "¡Hola de nuevo! Recargué energía y estoy listo para acompañarte hoy."
        }

        return MochiStateTransition(
            updatedPet = updated.copy(
                emotionalState = emotion.key,
                lastDialogue = welcomeLine
            ),
            emotionalState = emotion,
            animationEvent = MochiAnimationEvent.WelcomeBackWarm,
            feedbackMessage = welcomeLine
        )
    }

    /**
     * Processes feeding, resting, bathing, gifting, playing with toys, studying, or training.
     * Guarantees permanent non-regressing evolution and safe bounded stats.
     */
    fun allowsCareItem(action: String, item: InventoryItem?): Boolean {
        if (item != null && item.quantity <= 0) return false
        return when (action) {
            "feed_item" -> item?.category == ShopCategory.COMIDA.key
            "give_gift" -> item?.category == ShopCategory.REGALO.key
            "play_toy" -> item?.category == ShopCategory.JUGUETE.key
            "study_school" -> item == null || item.catalogId == "material_escolar"
            "train_gym" -> item == null || item.catalogId == "accesorio_deportivo"
            "feed_free","bathe","sleep","play_park","hug" -> item == null
            else -> false
        }
    }

    fun applyCareAction(
        pet: VirtualPet,
        action: String,
        item: InventoryItem? = null,
        nowEpochMs: Long = System.currentTimeMillis()
    ): MochiStateTransition {
        var food = pet.food
        var happiness = pet.happiness
        var energy = pet.energy
        var hygiene = pet.hygiene
        var fitness = pet.fitness
        var education = pet.education
        var rest = pet.rest
        var affection = pet.affection
        var intelligence = pet.intelligence
        var strength = pet.strength
        var creativity = pet.creativity
        var agility = pet.agility
        var curiosity = pet.curiosity
        var petXp = pet.petXp
        var giftCount = pet.giftCount

        val animEvent: MochiAnimationEvent
        val feedback: String

        when (action) {
            "feed_free" -> {
                food = min(MAX_NEED, food + 16L)
                happiness = min(MAX_NEED, happiness + 6L)
                energy = min(MAX_NEED, energy + 8L)
                petXp += 8L
                animEvent = MochiAnimationEvent.EatSnack(isSpecialTreat = false)
                feedback = "¡Ñam! ${pet.name} disfrutó su snack mochi gratis y sonríe contento."
            }
            "feed_item" -> {
                val isFullMeal = item?.catalogId == "comida_completa"
                food = min(MAX_NEED, food + if (isFullMeal) 35L else 20L)
                energy = min(MAX_NEED, energy + if (isFullMeal) 22L else 10L)
                happiness = min(MAX_NEED, happiness + 14L)
                affection = min(MAX_NEED, affection + 8L)
                petXp += if (isFullMeal) 18L else 12L
                animEvent = MochiAnimationEvent.EatSnack(isSpecialTreat = true)
                feedback = "¡Delicioso! ${pet.name} amó ${item?.name ?: "su comida especial"}."
            }
            "give_gift" -> {
                giftCount += 1L
                happiness = min(MAX_NEED, happiness + 20L)
                affection = min(MAX_NEED, affection + 22L)
                creativity = min(MAX_ATTRIBUTE, creativity + 6L)
                curiosity = min(MAX_ATTRIBUTE, curiosity + 6L)
                petXp += 16L
                animEvent = MochiAnimationEvent.UnwrapGift(itemName = item?.name ?: "Regalo sorpresa")
                feedback = "¡A ${pet.name} le brillaron los ojos con tu regalo!"
            }
            "play_toy" -> {
                happiness = min(MAX_NEED, happiness + 24L)
                affection = min(MAX_NEED, affection + 12L)
                creativity = min(MAX_ATTRIBUTE, creativity + 9L)
                agility = min(MAX_ATTRIBUTE, agility + 6L)
                energy = max(SAFE_NEED_FLOOR, energy - 5L)
                petXp += 15L
                animEvent = MochiAnimationEvent.PlayWithToy(toyId = item?.catalogId ?: "juguete_basico")
                feedback = "¡Rebote feliz! ${pet.name} jugó con ${item?.name ?: "su juguete favorito"}."
            }
            "bathe" -> {
                hygiene = MAX_NEED
                happiness = min(MAX_NEED, happiness + 10L)
                affection = min(MAX_NEED, affection + 6L)
                petXp += 8L
                animEvent = MochiAnimationEvent.SparkleClean
                feedback = "¡Espumita suave! ${pet.name} quedó reluciente y esponjoso."
            }
            "sleep" -> {
                rest = MAX_NEED
                energy = min(MAX_NEED, energy + if (pet.houseExpanded) 40L else 28L)
                happiness = min(MAX_NEED, happiness + 6L)
                petXp += 6L
                animEvent = MochiAnimationEvent.SleepNap
                feedback = "${pet.name} tomó una siesta suavecita y recuperó toda su energía."
            }
            "study_school" -> {
                education = min(MAX_NEED, education + 20L)
                val intelligenceGain = if (item?.catalogId == "material_escolar") 12L else 8L
                intelligence = min(MAX_ATTRIBUTE, intelligence + intelligenceGain)
                curiosity = min(MAX_ATTRIBUTE, curiosity + 6L)
                energy = max(SAFE_NEED_FLOOR, energy - 5L)
                petXp += 15L
                animEvent = MochiAnimationEvent.StudyTogether
                feedback = "¡${pet.name} estudió concentrado contigo! (+$intelligenceGain Inteligencia)"
            }
            "train_gym" -> {
                fitness = min(MAX_NEED, fitness + 22L)
                val trainingGain = if (item?.catalogId == "accesorio_deportivo") 10L else 8L
                strength = min(MAX_ATTRIBUTE, strength + trainingGain)
                agility = min(MAX_ATTRIBUTE, agility + trainingGain)
                energy = max(SAFE_NEED_FLOOR, energy - 7L)
                hygiene = max(SAFE_NEED_FLOOR, hygiene - 5L)
                petXp += 15L
                animEvent = MochiAnimationEvent.BounceExercise
                feedback = "¡Qué agilidad de mochi! (+$trainingGain Fuerza, +$trainingGain Agilidad)"
            }
            "play_park" -> {
                happiness = min(MAX_NEED, happiness + 22L)
                affection = min(MAX_NEED, affection + 14L)
                creativity = min(MAX_ATTRIBUTE, creativity + 7L)
                curiosity = min(MAX_ATTRIBUTE, curiosity + 7L)
                energy = max(SAFE_NEED_FLOOR, energy - 5L)
                petXp += 14L
                animEvent = MochiAnimationEvent.PlayWithToy(toyId = "park_adventure")
                feedback = "¡Gran paseo en el parque! (+7 Creatividad, +7 Curiosidad)"
            }
            else -> {
                affection = min(MAX_NEED, affection + 15L)
                happiness = min(MAX_NEED, happiness + 12L)
                petXp += 8L
                animEvent = MochiAnimationEvent.HappySquish
                feedback = "${pet.name} se acurrucó feliz contigo."
            }
        }

        val computedStage = PetStage.forXp(petXp, hatched = pet.hatched)
        val finalStage = if (computedStage.order >= pet.petStage.order) computedStage else pet.petStage
        val evolvedTo = if (finalStage.order > pet.petStage.order) finalStage else null

        val candidate = pet.copy(
            stage = finalStage.key,
            food = food,
            happiness = happiness,
            energy = energy,
            hygiene = hygiene,
            fitness = fitness,
            education = education,
            rest = rest,
            affection = affection,
            intelligence = intelligence,
            strength = strength,
            creativity = creativity,
            agility = agility,
            curiosity = curiosity,
            petXp = petXp,
            giftCount = giftCount,
            lastVisitEpochMs = nowEpochMs
        )
        val emotion = if (evolvedTo != null) {
            MochiEmotionalState.ORGULLOSO
        } else {
            evaluateEmotionalState(candidate)
        }
        val finalEvent = if (evolvedTo != null) {
            MochiAnimationEvent.EvolutionBurst(newStage = evolvedTo)
        } else animEvent

        return MochiStateTransition(
            updatedPet = candidate.copy(
                emotionalState = emotion.key,
                lastDialogue = feedback
            ),
            emotionalState = emotion,
            animationEvent = finalEvent,
            feedbackMessage = feedback,
            evolvedTo = evolvedTo
        )
    }

    /**
     * Resolves which customization slot an inventory item equips into
     * (supports skins, clothing, accessories, toys, and room decoration).
     */
    fun slotForCategory(categoryKey: String): MochiAnchorSlot? = when (categoryKey) {
        ShopCategory.SKIN.key -> MochiAnchorSlot.AURA
        ShopCategory.ROPA.key -> MochiAnchorSlot.BODY
        ShopCategory.ACCESORIO.key -> MochiAnchorSlot.HEAD
        ShopCategory.JUGUETE.key -> MochiAnchorSlot.HAND_RIGHT
        ShopCategory.DECORACION.key -> MochiAnchorSlot.ROOM_BACKDROP
        else -> null
    }
}

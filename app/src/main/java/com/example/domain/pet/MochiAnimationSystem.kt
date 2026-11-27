package com.example.domain.pet

import com.example.data.model.PetStage
import com.example.data.model.VirtualPet
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Named animation clips for Kiani's mochi virtual pet.
 * ChatGPT can map each clip directly to Compose Canvas/Vector paths, Lottie assets,
 * or sprite keyframes without changing any business logic.
 */
enum class MochiAnimClip(
    val clipId: String,
    val loop: Boolean,
    val defaultDurationMs: Long
) {
    EGG_WOBBLE("mochi_egg_wobble", loop = true, defaultDurationMs = 1600L),
    IDLE_BREATH("mochi_idle_breath", loop = true, defaultDurationMs = 2400L),
    IDLE_HAPPY("mochi_idle_happy", loop = true, defaultDurationMs = 1800L),
    BOUNCE_JOY("mochi_bounce_joy", loop = true, defaultDurationMs = 1100L),
    TILT_CURIOUS("mochi_tilt_curious", loop = true, defaultDurationMs = 2000L),
    STUDY_FOCUS("mochi_study_focus", loop = true, defaultDurationMs = 2200L),
    DROWSY_SWAY("mochi_drowsy_sway", loop = true, defaultDurationMs = 2800L),
    TUMMY_WIGGLE("mochi_tummy_wiggle", loop = true, defaultDurationMs = 1500L),
    EAT_CHOMP("mochi_eat_chomp", loop = false, defaultDurationMs = 1400L),
    SLEEP_ZZZ("mochi_sleep_zzz", loop = true, defaultDurationMs = 3000L),
    GIFT_UNWRAP("mochi_gift_unwrap", loop = false, defaultDurationMs = 1800L),
    TOY_PLAY("mochi_toy_play", loop = false, defaultDurationMs = 1700L),
    EQUIP_SPARKLE("mochi_equip_sparkle", loop = false, defaultDurationMs = 1300L),
    CLEAN_BUBBLES("mochi_clean_bubbles", loop = false, defaultDurationMs = 1600L),
    GYM_HOP("mochi_gym_hop", loop = false, defaultDurationMs = 1500L),
    CELEBRATE_SQUISH("mochi_celebrate_squish", loop = false, defaultDurationMs = 2000L),
    PROUD_SPARKLE("mochi_proud_sparkle", loop = false, defaultDurationMs = 2200L),
    EVOLUTION_BURST("mochi_evolution_burst", loop = false, defaultDurationMs = 3200L),
    WELCOME_BACK_WAVE("mochi_welcome_back_wave", loop = false, defaultDurationMs = 2000L),
    STAR_DANCE("mochi_star_dance", loop = false, defaultDurationMs = 2600L)
}

/**
 * Attachment slots for clothing, accessories, toys, skins, and room backdrops
 * so ChatGPT's visual layer renders layered items consistently across all evolution stages.
 */
enum class MochiAnchorSlot(val slotKey: String) {
    HEAD("head"),
    FACE("face"),
    BODY("body"),
    HAND_RIGHT("hand_right"),
    AURA("aura"),
    ROOM_BACKDROP("room_backdrop")
}

/**
 * Procedural soft-body physics parameters describing mochi squishiness & expression cues.
 * ChatGPT's Compose animations can interpolate directly toward these targets.
 */
data class MochiPhysicsParams(
    val squashX: Float = 1.0f,
    val squashY: Float = 1.0f,
    val bounceOffsetDp: Float = 0f,
    val tiltDegrees: Float = 0f,
    val breathScaleAmplitude: Float = 0.04f,
    val blushAlpha: Float = 0.35f,
    val sparkleIntensity: Float = 0.0f
)

/**
 * High-level animation trigger events emitted by domain actions.
 */
sealed interface MochiAnimationEvent {
    data object IdleRefresh : MochiAnimationEvent
    data object WelcomeBackWarm : MochiAnimationEvent
    data object HappySquish : MochiAnimationEvent
    data object SparkleClean : MochiAnimationEvent
    data object SleepNap : MochiAnimationEvent
    data object StudyTogether : MochiAnimationEvent
    data object BounceExercise : MochiAnimationEvent
    data class EatSnack(val isSpecialTreat: Boolean) : MochiAnimationEvent
    data class UnwrapGift(val itemName: String) : MochiAnimationEvent
    data class PlayWithToy(val toyId: String) : MochiAnimationEvent
    data class EquipCosmetic(val slot: MochiAnchorSlot, val catalogId: String) : MochiAnimationEvent
    data class EvolutionBurst(val newStage: PetStage) : MochiAnimationEvent
    data object AcademicMilestoneCelebration : MochiAnimationEvent
}

/**
 * Immutable UI-ready animation snapshot exposed via StateFlow for ChatGPT's renderer.
 */
data class MochiAnimationState(
    val petName: String = "Kiani",
    val evolutionStage: PetStage = PetStage.HUEVO,
    val emotionalState: MochiEmotionalState = MochiEmotionalState.CURIOSO,
    val activeClip: MochiAnimClip = MochiAnimClip.EGG_WOBBLE,
    val physics: MochiPhysicsParams = MochiPhysicsParams(),
    val equippedSlots: Map<MochiAnchorSlot, String> = emptyMap(),
    val unlockedClipIds: Set<String> = setOf("saludo"),
    val eventSequenceId: Long = 0L,
    val activeParticleTag: String = ""
)

/**
 * Decoupled Technical Animation State Machine for Kiani's mochi pet.
 * Handles state synchronization from Firestore, one-shot event priority,
 * physics target presets, and automatic return to baseline emotion loop.
 */
class MochiAnimationController {

    private val _state = MutableStateFlow(MochiAnimationState())
    val state: StateFlow<MochiAnimationState> = _state.asStateFlow()

    /**
     * Synchronizes persistent pet properties (stage, equipped items, unlocked clips, emotion)
     * without interrupting an active high-priority celebration clip unless forced.
     */
    fun syncFromPet(pet: VirtualPet, forceBaselineClip: Boolean = false) {
        val emotion = MochiEmotionalState.fromKey(pet.emotionalState)
            .takeIf { pet.emotionalState.isNotBlank() }
            ?: MochiPetEngine.evaluateEmotionalState(pet)

        val slots = buildMap {
            if (pet.equippedSkin.isNotBlank()) put(MochiAnchorSlot.AURA, pet.equippedSkin)
            if (pet.equippedOutfit.isNotBlank()) put(MochiAnchorSlot.BODY, pet.equippedOutfit)
            if (pet.equippedAccessory.isNotBlank()) put(MochiAnchorSlot.HEAD, pet.equippedAccessory)
            if (pet.equippedDecor.isNotBlank()) put(MochiAnchorSlot.ROOM_BACKDROP, pet.equippedDecor)
        }

        val baselineClip = if (!pet.hatched) MochiAnimClip.EGG_WOBBLE else emotion.defaultClip

        _state.update { current ->
            val shouldKeepTransient = !forceBaselineClip && !current.activeClip.loop
            val nextClip = if (shouldKeepTransient) current.activeClip else baselineClip
            current.copy(
                petName = pet.name,
                evolutionStage = pet.petStage,
                emotionalState = emotion,
                activeClip = nextClip,
                physics = physicsFor(nextClip, emotion),
                equippedSlots = slots,
                unlockedClipIds = pet.unlockedAnimations.toSet()
            )
        }
    }

    /**
     * Dispatches a domain animation event and computes the corresponding clip,
     * soft-body mochi squash/stretch physics, and optional particle cue.
     */
    fun dispatch(event: MochiAnimationEvent, pet: VirtualPet? = null) {
        if (pet != null) {
            syncFromPet(pet, forceBaselineClip = false)
        }

        val (clip, particle, overrideEmotion) = when (event) {
            MochiAnimationEvent.IdleRefresh -> {
                val emo = _state.value.emotionalState
                Triple(
                    if (_state.value.evolutionStage == PetStage.HUEVO) MochiAnimClip.EGG_WOBBLE else emo.defaultClip,
                    "",
                    emo
                )
            }
            MochiAnimationEvent.WelcomeBackWarm ->
                Triple(MochiAnimClip.WELCOME_BACK_WAVE, "warm_hearts", MochiEmotionalState.FELIZ)
            MochiAnimationEvent.HappySquish ->
                Triple(MochiAnimClip.CELEBRATE_SQUISH, "pastel_hearts", MochiEmotionalState.FELIZ)
            MochiAnimationEvent.SparkleClean ->
                Triple(MochiAnimClip.CLEAN_BUBBLES, "soap_bubbles", MochiEmotionalState.RADIANTE)
            MochiAnimationEvent.SleepNap ->
                Triple(MochiAnimClip.SLEEP_ZZZ, "soft_zzz", MochiEmotionalState.TRANQUILO)
            MochiAnimationEvent.StudyTogether ->
                Triple(MochiAnimClip.STUDY_FOCUS, "idea_sparks", MochiEmotionalState.CONCENTRADO)
            MochiAnimationEvent.BounceExercise ->
                Triple(MochiAnimClip.GYM_HOP, "energy_rings", MochiEmotionalState.RADIANTE)
            is MochiAnimationEvent.EatSnack ->
                Triple(
                    MochiAnimClip.EAT_CHOMP,
                    if (event.isSpecialTreat) "mochi_stars" else "yum_crumbs",
                    MochiEmotionalState.FELIZ
                )
            is MochiAnimationEvent.UnwrapGift ->
                Triple(MochiAnimClip.GIFT_UNWRAP, "confetti_ribbon", MochiEmotionalState.RADIANTE)
            is MochiAnimationEvent.PlayWithToy ->
                Triple(MochiAnimClip.TOY_PLAY, "play_sparkles", MochiEmotionalState.CELEBRANDO)
            is MochiAnimationEvent.EquipCosmetic ->
                Triple(MochiAnimClip.EQUIP_SPARKLE, "wardrobe_shine", MochiEmotionalState.ORGULLOSO)
            is MochiAnimationEvent.EvolutionBurst ->
                Triple(MochiAnimClip.EVOLUTION_BURST, "aurora_evolution", MochiEmotionalState.ORGULLOSO)
            MochiAnimationEvent.AcademicMilestoneCelebration -> {
                val hasStarDance = "baile_estelar" in _state.value.unlockedClipIds
                Triple(
                    if (hasStarDance) MochiAnimClip.STAR_DANCE else MochiAnimClip.CELEBRATE_SQUISH,
                    "gold_confetti",
                    MochiEmotionalState.CELEBRANDO
                )
            }
        }

        _state.update { current ->
            val updatedSlots = if (event is MochiAnimationEvent.EquipCosmetic) {
                current.equippedSlots.toMutableMap().apply {
                    if (event.catalogId.isBlank()) remove(event.slot) else put(event.slot, event.catalogId)
                }
            } else current.equippedSlots

            current.copy(
                emotionalState = overrideEmotion,
                activeClip = clip,
                physics = physicsFor(clip, overrideEmotion),
                equippedSlots = updatedSlots,
                eventSequenceId = current.eventSequenceId + 1L,
                activeParticleTag = particle
            )
        }
    }

    /**
     * Called by the UI animation layer once a non-looping clip finishes playing
     * to settle smoothly back to the pet's baseline emotional idle loop.
     */
    fun onClipCompleted() {
        _state.update { current ->
            val baseline = if (current.evolutionStage == PetStage.HUEVO) {
                MochiAnimClip.EGG_WOBBLE
            } else {
                current.emotionalState.defaultClip
            }
            current.copy(
                activeClip = baseline,
                physics = physicsFor(baseline, current.emotionalState),
                activeParticleTag = ""
            )
        }
    }

    private fun physicsFor(clip: MochiAnimClip, emotion: MochiEmotionalState): MochiPhysicsParams =
        when (clip) {
            MochiAnimClip.EGG_WOBBLE -> MochiPhysicsParams(1.02f, 0.98f, 0f, 6f, 0.03f, 0.1f, 0.25f)
            MochiAnimClip.IDLE_BREATH -> MochiPhysicsParams(1.0f, 1.0f, 0f, 0f, 0.04f, 0.35f, 0.0f)
            MochiAnimClip.IDLE_HAPPY -> MochiPhysicsParams(1.04f, 0.96f, -3f, 0f, 0.05f, 0.55f, 0.2f)
            MochiAnimClip.BOUNCE_JOY -> MochiPhysicsParams(0.94f, 1.08f, -10f, 0f, 0.06f, 0.65f, 0.45f)
            MochiAnimClip.TILT_CURIOUS -> MochiPhysicsParams(1.01f, 0.99f, -2f, 8f, 0.04f, 0.40f, 0.2f)
            MochiAnimClip.STUDY_FOCUS -> MochiPhysicsParams(1.02f, 0.98f, 0f, -4f, 0.03f, 0.30f, 0.35f)
            MochiAnimClip.DROWSY_SWAY -> MochiPhysicsParams(1.07f, 0.92f, 2f, 3f, 0.06f, 0.25f, 0.0f)
            MochiAnimClip.TUMMY_WIGGLE -> MochiPhysicsParams(1.06f, 0.94f, 0f, -5f, 0.05f, 0.45f, 0.0f)
            MochiAnimClip.EAT_CHOMP -> MochiPhysicsParams(1.12f, 0.89f, -4f, 0f, 0.07f, 0.70f, 0.35f)
            MochiAnimClip.SLEEP_ZZZ -> MochiPhysicsParams(1.10f, 0.88f, 3f, 0f, 0.07f, 0.30f, 0.1f)
            MochiAnimClip.GIFT_UNWRAP -> MochiPhysicsParams(0.92f, 1.12f, -14f, 4f, 0.06f, 0.80f, 0.85f)
            MochiAnimClip.TOY_PLAY -> MochiPhysicsParams(0.93f, 1.10f, -12f, -6f, 0.06f, 0.75f, 0.65f)
            MochiAnimClip.EQUIP_SPARKLE -> MochiPhysicsParams(1.05f, 0.96f, -6f, 0f, 0.05f, 0.65f, 0.90f)
            MochiAnimClip.CLEAN_BUBBLES -> MochiPhysicsParams(1.04f, 0.97f, -4f, 5f, 0.05f, 0.60f, 0.75f)
            MochiAnimClip.GYM_HOP -> MochiPhysicsParams(0.90f, 1.14f, -16f, 0f, 0.07f, 0.60f, 0.40f)
            MochiAnimClip.CELEBRATE_SQUISH -> MochiPhysicsParams(1.14f, 0.88f, -14f, 0f, 0.07f, 0.85f, 0.90f)
            MochiAnimClip.PROUD_SPARKLE -> MochiPhysicsParams(1.03f, 1.03f, -6f, 0f, 0.05f, 0.75f, 0.85f)
            MochiAnimClip.EVOLUTION_BURST -> MochiPhysicsParams(0.88f, 1.18f, -20f, 0f, 0.08f, 0.95f, 1.0f)
            MochiAnimClip.WELCOME_BACK_WAVE -> MochiPhysicsParams(1.05f, 0.96f, -6f, 7f, 0.05f, 0.70f, 0.50f)
            MochiAnimClip.STAR_DANCE -> MochiPhysicsParams(0.92f, 1.12f, -18f, 10f, 0.08f, 0.90f, 1.0f)
        }.let { base ->
            if (emotion == MochiEmotionalState.RADIANTE) {
                base.copy(sparkleIntensity = maxOf(base.sparkleIntensity, 0.5f))
            } else base
        }
}

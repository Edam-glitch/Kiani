package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class LearningApproach(
    val key: String,
    val title: String,
    val shortTitle: String,
    val description: String,
    val minigameStyle: String
) {
    EXPERIENCIAL(
        key = "experiencial",
        title = "Aprendizaje experiencial",
        shortTitle = "Experiencial",
        description = "Aprendes mejor viviendo casos cotidianos, simulaciones y aplicando la teoría a situaciones reales.",
        minigameStyle = "Simulaciones y aventuras interactivas"
    ),
    SIGNIFICATIVO(
        key = "significativo",
        title = "Aprendizaje significativo",
        shortTitle = "Significativo",
        description = "Conectas ideas nuevas con lo que ya conoces de tu entorno y tu vida diaria.",
        minigameStyle = "Asociación de conceptos con situaciones cotidianas"
    ),
    DESCUBRIMIENTO(
        key = "descubrimiento",
        title = "Aprendizaje por descubrimiento",
        shortTitle = "Descubrimiento",
        description = "Te motiva explorar pistas, experimentar y deducir las reglas por ti mismo.",
        minigameStyle = "Exploración de pistas y deducción"
    ),
    PROBLEMAS(
        key = "problemas",
        title = "Aprendizaje basado en problemas",
        shortTitle = "Resolución de problemas",
        description = "Brillas cuando enfrentas retos concretos, acertijos y misiones que requieren estrategia.",
        minigameStyle = "Acertijos y misiones estratégicas"
    ),
    OBSERVACIONAL(
        key = "observacional",
        title = "Aprendizaje observacional",
        shortTitle = "Observacional",
        description = "Captas patrones con rapidez al analizar ejemplos paso a paso y comparar modelos.",
        minigameStyle = "Secuencias y reconocimiento de patrones"
    ),
    REFLEXIVO(
        key = "reflexivo",
        title = "Aprendizaje reflexivo",
        shortTitle = "Reflexivo",
        description = "Comprendes a profundidad cuando analizas el porqué de las cosas y evalúas decisiones.",
        minigameStyle = "Investigaciones y toma de decisiones"
    ),
    ACTIVO(
        key = "activo",
        title = "Aprendizaje activo",
        shortTitle = "Activo",
        description = "Retienes mejor construyendo soluciones, practicando de inmediato e interactuando con retos cortos.",
        minigameStyle = "Desafíos interactivos y construcción de soluciones"
    ),
    MULTISENSORIAL(
        key = "multisensorial",
        title = "Aprendizaje con recursos visuales, auditivos y prácticos",
        shortTitle = "Multisensorial",
        description = "Combinas esquemas visuales, ritmo verbal y práctica directa para fijar cada concepto.",
        minigameStyle = "Retos creativos multisensoriales"
    );

    companion object {
        fun fromKey(raw: String?): LearningApproach =
            entries.firstOrNull { it.key.equals(raw?.trim(), ignoreCase = true) } ?: EXPERIENCIAL
    }
}

enum class MasteryStatus(val key: String, val label: String) {
    NO_ESTUDIADO("no_estudiado", "No estudiado"),
    EN_APRENDIZAJE("en_aprendizaje", "En aprendizaje"),
    COMPRENDIDO("comprendido", "Comprendido"),
    DOMINADO("dominado", "Dominado"),
    NECESITA_REPASO("necesita_repaso", "Necesita repaso");

    companion object {
        fun fromKey(raw: String?): MasteryStatus =
            entries.firstOrNull { it.key == raw } ?: NO_ESTUDIADO
    }
}

enum class PetStage(
    val key: String,
    val label: String,
    val minXp: Long,
    val order: Int
) {
    HUEVO("huevo", "Huevo misterioso", 0L, 0),
    BEBE("bebe", "Bebé", 1L, 1),
    INFANCIA("infancia", "Infancia", 120L, 2),
    ADOLESCENCIA("adolescencia", "Adolescencia", 350L, 3),
    ADULTEZ("adultez", "Adultez", 750L, 4);

    companion object {
        fun fromKey(raw: String?): PetStage =
            entries.firstOrNull { it.key == raw } ?: HUEVO

        fun forXp(petXp: Long, hatched: Boolean): PetStage {
            if (!hatched) return HUEVO
            return when {
                petXp >= ADULTEZ.minXp -> ADULTEZ
                petXp >= ADOLESCENCIA.minXp -> ADOLESCENCIA
                petXp >= INFANCIA.minXp -> INFANCIA
                else -> BEBE
            }
        }
    }
}

enum class EvaluationType(val key: String, val label: String) {
    QUIZ_LECCION("quiz_leccion", "Quiz de lección"),
    EXAMEN_TEMA("examen_tema", "Examen de tema"),
    ACUMULATIVO("acumulativo", "Evaluación acumulativa"),
    EXAMEN_SORPRESA("examen_sorpresa", "Examen sorpresa"),
    SEMANAL("semanal", "Evaluación semanal"),
    REPASO_ESPACIADO("repaso_espaciado", "Repaso espaciado"),
    MINIJUEGO("minijuego", "Minijuego educativo"),
    MINITEST_ADAPTATIVO("minitest_adaptativo", "Minitest adaptativo");

    companion object {
        fun fromKey(raw: String?): EvaluationType =
            entries.firstOrNull { it.key == raw } ?: QUIZ_LECCION
    }
}

@Keep
@IgnoreExtraProperties
data class StudentProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val nickname: String = "",
    val age: Long = 16L,
    val gender: String = "prefiero_no_responder",
    val grade: String = "decimo",
    val onboardingCompleted: Boolean = false,
    val testCompleted: Boolean = false,
    val primaryApproach: String = LearningApproach.EXPERIENCIAL.key,
    val secondaryApproaches: List<String> = emptyList(),
    val approachScores: Map<String, Long> = emptyMap(),
    val strengths: List<String> = emptyList(),
    val strategies: List<String> = emptyList(),
    val profileExplanation: String = "",
    val confidencePercent: Long = 0L,
    val evolutionNotice: String = "",
    val xp: Long = 0L,
    val level: Long = 1L,
    val eduCoins: Long = 0L,
    val streakDays: Long = 0L,
    val longestStreak: Long = 0L,
    val streakProtectors: Long = 0L,
    val xpMultiplierRemaining: Long = 0L,
    val extraHints: Long = 2L,
    val dailyGoalLessons: Long = 2L,
    val dailyLessonsCompleted: Long = 0L,
    val lastActiveDate: String = "",
    val activeDates: List<String> = emptyList(),
    val passingGrade: Double = 3.0,
    val unlockedBadges: List<String> = emptyList(),
    val completedMissionsDate: String = "",
    val completedMissionIds: List<String> = emptyList(),
    val claimedStreakMilestones: List<Long> = emptyList(),
    val strategyEvidenceScores: Map<String, Long> = emptyMap(),
    val subjectStrategyMap: Map<String, String> = emptyMap(),
    val stagnationAlertTopicId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val gradeLabel: String
        get() = EducationLevels.label(grade)

    val xpInCurrentLevel: Long
        get() = xp % 200L

    val xpToNextLevel: Long
        get() = 200L - xpInCurrentLevel
}

@Keep
@IgnoreExtraProperties
data class VirtualPet(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "Kiani",
    val hatched: Boolean = false,
    val stage: String = PetStage.HUEVO.key,
    val emotionalState: String = "curioso",
    val food: Long = 80L,
    val happiness: Long = 85L,
    val energy: Long = 85L,
    val hygiene: Long = 85L,
    val fitness: Long = 70L,
    val education: Long = 70L,
    val rest: Long = 85L,
    val affection: Long = 90L,
    val intelligence: Long = 10L,
    val strength: Long = 10L,
    val creativity: Long = 10L,
    val agility: Long = 10L,
    val curiosity: Long = 15L,
    val petXp: Long = 0L,
    val giftCount: Long = 0L,
    val lastVisitEpochMs: Long = 0L,
    val equippedSkin: String = "skin_default",
    val equippedOutfit: String = "",
    val equippedAccessory: String = "",
    val equippedDecor: String = "",
    val houseExpanded: Boolean = false,
    val unlockedAnimations: List<String> = listOf("saludo"),
    val lastDialogue: String = "¡Un huevo misterioso brilla con curiosidad!",
    val memories: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val petStage: PetStage
        get() = PetStage.fromKey(stage)
}

@Keep
@IgnoreExtraProperties
data class LearningTopic(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val subject: String = "General",
    val summary: String = "",
    val masteryStatus: String = MasteryStatus.NO_ESTUDIADO.key,
    val recommendedApproach: String = LearningApproach.EXPERIENCIAL.key,
    val totalLessons: Long = 4L,
    val completedLessons: Long = 0L,
    val lessonTitles: List<String> = emptyList(),
    val bestGrade: Double = 0.0,
    val averageGrade: Double = 0.0,
    val attemptsCount: Long = 0L,
    val difficultyLevel: Long = 1L,
    val reviewIntervalDays: Long = 1L,
    val nextReviewEpochMs: Long = 0L,
    val firstLessonBonusClaimed: Boolean = false,
    val topicCompletionBonusClaimed: Boolean = false,
    @get:com.google.firebase.firestore.Exclude
    val localReviewIndices: List<Int> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: MasteryStatus
        get() = MasteryStatus.fromKey(masteryStatus)

    val progressFraction: Float
        get() = if (totalLessons <= 0L) 0f else (completedLessons.toFloat() / totalLessons.toFloat()).coerceIn(0f, 1f)

    fun dueForReview(nowMs: Long = System.currentTimeMillis()): Boolean =
        completedLessons > 0L && nextReviewEpochMs > 0L && nextReviewEpochMs <= nowMs
}

@Keep
@IgnoreExtraProperties
data class EvaluationRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val topicId: String = "",
    val topicTitle: String = "",
    val subject: String = "",
    val evaluationType: String = EvaluationType.QUIZ_LECCION.key,
    val approachUsed: String = LearningApproach.EXPERIENCIAL.key,
    val strategyUsed: String = "",
    val grade: Double = 0.0,
    val passed: Boolean = false,
    val correctCount: Long = 0L,
    val totalCount: Long = 1L,
    val hintsUsed: Long = 0L,
    val miniTestReevaluation: Boolean = false,
    val aiFeedback: String = "",
    val weakConcepts: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @get:com.google.firebase.firestore.Exclude val localMethodKey: String = ""
)

@Keep
@IgnoreExtraProperties
data class CoinTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val txType: String = "earn",
    val amount: Long = 0L,
    val reason: String = "",
    val referenceKey: String = "",
    val balanceAfter: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InventoryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val catalogId: String = "",
    val name: String = "",
    val category: String = "comida",
    val quantity: Long = 0L,
    val equipped: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

internal fun VirtualPet.equippedFor(category: ShopCategory): String? = when (category) {
    ShopCategory.SKIN -> equippedSkin
    ShopCategory.ROPA -> equippedOutfit
    ShopCategory.ACCESORIO -> equippedAccessory
    ShopCategory.DECORACION -> equippedDecor
    else -> null
}

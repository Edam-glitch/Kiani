package com.example.data.repository

import com.example.data.model.*
import com.example.domain.pet.MochiStateTransition
import kotlinx.coroutines.flow.Flow

/**
 * Shared Kiani data contract. The same screens and ViewModel can consume
 * either an authenticated cloud repository or an isolated local repository.
 * Implementations must preserve atomic rewards, inventory and care invariants.
 */
interface KianiProgressRepository {
    fun observeProfile(userId: String): Flow<StudentProfile?>

    fun observePet(userId: String): Flow<VirtualPet?>

    fun observeTopics(userId: String): Flow<List<LearningTopic>>

    fun observeEvaluations(userId: String): Flow<List<EvaluationRecord>>

    fun observeTransactions(userId: String): Flow<List<CoinTransaction>>

    fun observeInventory(userId: String): Flow<List<InventoryItem>>

    fun observeTutorMessages(userId: String): Flow<List<TutorMessage>>

    suspend fun saveOnboardingProfile(
        nickname: String,
        age: Int,
        gender: String,
        grade: String
    ): Result<Unit>

    suspend fun saveLearningTestResultsAndCreateEgg(
        analysis: LearningProfileAnalysis,
        existingProfile: StudentProfile?
    ): Result<Unit>

    suspend fun hatchPet(petName: String, studentNickname: String): Result<String>

    suspend fun renamePet(newName: String): Result<String>

    suspend fun persistGentlePetReturn(transition: MochiStateTransition): Result<Unit>

    suspend fun updateProfileSettings(
        nickname: String,
        grade: String,
        dailyGoalLessons: Int,
        passingGrade: Double
    ): Result<Unit>

    suspend fun dismissEvolutionNotice(): Result<Unit>

    suspend fun createTopicsFromDrafts(drafts: List<OrganizedTopicDraft>): Result<List<String>>

    suspend fun deleteTopic(topicId: String): Result<Unit>

    suspend fun recordAssessmentOutcome(
        profile: StudentProfile,
        pet: VirtualPet?,
        topic: LearningTopic?,
        topicTitleFallback: String,
        lessonIndex: Int,
        evaluationType: EvaluationType,
        approachUsed: String,
        gradeRaw: Double,
        correctCount: Int,
        totalCount: Int,
        aiFeedback: String,
        weakConcepts: List<String>,
        strategyUsed: String = "",
        hintsUsed: Int = 0,
        evolvedNotice: String? = null,
        evolvedPrimaryApproach: String? = null,
        updatedApproachScores: Map<String, Long>? = null,
        updatedStrategyEvidenceScores: Map<String, Long>? = null,
        updatedSubjectStrategyMap: Map<String, String>? = null,
        stagnationAlertTopicId: String? = null
    ): Result<AssessmentOutcome>

    suspend fun performPetCareAction(
        profile: StudentProfile,
        pet: VirtualPet,
        action: String,
        customDialogue: String? = null,
        consumeInventoryItem: InventoryItem? = null
    ): Result<MochiStateTransition>

    suspend fun updatePetDialogue(dialogue: String): Result<Unit>

    suspend fun purchaseShopItem(
        profile: StudentProfile,
        pet: VirtualPet?,
        item: ShopItem,
        existingInventory: List<InventoryItem>
    ): Result<String>

    suspend fun equipInventoryItem(pet: VirtualPet, item: InventoryItem): Result<String>

    suspend fun consumeExtraHint(profile: StudentProfile): Result<Unit>

    suspend fun saveTutorMessage(
        sender: String,
        text: String,
        topicContext: String,
        profileForMission: StudentProfile? = null
    ): Result<Unit>
}

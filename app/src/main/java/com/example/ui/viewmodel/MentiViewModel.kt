package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.security.MinorRegistrationAuthorizationRequired
import com.example.data.model.CoinTransaction
import com.example.data.model.DiagnosticAnswerRecord
import com.example.data.model.DiagnosticOption
import com.example.data.model.EvaluationRecord
import com.example.data.model.EvaluationType
import com.example.data.model.GeneratedLesson
import com.example.data.model.InventoryItem
import com.example.data.model.LearningTopic
import com.example.data.model.ShopItem
import com.example.data.model.StudentProfile
import com.example.data.model.VirtualPet
import com.example.data.preferences.SessionRecoveryStore
import com.example.data.repository.LearningAiProvider
import com.example.data.repository.MentiFirestoreRepository
import com.example.data.repository.VerifiedPracticeEvidence
import com.example.data.resilience.RequestDeduplicator
import com.example.domain.pedagogy.AdaptivePedagogyEngine
import com.example.domain.pedagogy.ContinuousReevaluationEngine
import com.example.domain.pedagogy.DiagnosticStepDecision
import com.example.domain.pedagogy.DynamicDiagnosticController
import com.example.domain.pedagogy.PedagogicalStrategy
import com.example.domain.pedagogy.KaleMethod
import com.example.domain.pedagogy.KaleVerifiedPractice
import com.example.domain.pedagogy.PracticeCourse
import com.example.domain.pedagogy.profile.LearningProfileOutput
import com.example.domain.pedagogy.profile.toConnectedAnalysis
import com.example.domain.pet.MochiAnimationController
import com.example.domain.pet.MochiAnimationEvent
import com.example.domain.pet.MochiAnimationState
import com.example.domain.pet.MochiPetEngine
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "MentiViewModel"

private data class StreamSnapshot<T>(
    val value: T? = null,
    val loading: Boolean = true,
    val failure: ProfileSyncFailure? = null,
    val warning: String? = null
)

data class MochiCareFeedback(
    val request: String,
    val attempt: Long,
    val animationSequence: Long?,
    val message: String
)

@OptIn(ExperimentalCoroutinesApi::class)
class MentiViewModel(
    private val repository: MentiFirestoreRepository,
    private val aiRepository: LearningAiProvider,
    private val currentUserId: String,
    private val sessionRecoveryStore: SessionRecoveryStore? = null
) : ViewModel() {
    companion object {
        internal fun independent(database: com.example.data.local.KianiDatabase,
            sync:com.example.data.sync.KianiSyncCoordinator?=null,
            portableStore:com.example.data.sync.KianiRoomSyncStore?=null,
            autoBackup:com.example.data.sync.KianiAutoBackup?=null): LocalMentiViewModel {
            checkNotNull(database.educationalVault)
            return LocalMentiViewModel(com.example.data.local.KianiEducationRepository(database),
                sync, portableStore, autoBackup)
        }
    }

    private val pedagogyEngine = AdaptivePedagogyEngine()
    private val diagnosticController = DynamicDiagnosticController()
    private val reevaluationEngine = ContinuousReevaluationEngine()
    private val deduplicator = RequestDeduplicator()

    private val _mochiCareFeedback = MutableStateFlow<MochiCareFeedback?>(null)
    val mochiCareFeedback = _mochiCareFeedback.asStateFlow()
    private var mochiCareAttempt = 0L
    val mochiAnimationController = MochiAnimationController()
    val mochiAnimationState: StateFlow<MochiAnimationState> = mochiAnimationController.state

    private val retryTrigger = MutableStateFlow(0)
    private var hasCheckedGentleReturn = false

    /**
     * Wraps a Firestore realtime Flow so transient or secondary stream errors NEVER
     * crash or wipe last-known-good cached data.
     */
    private fun <T> observeResilient(
        tag: String,
        fallbackMessage: String,
        sourceProvider: () -> Flow<T>
    ): StateFlow<StreamSnapshot<T>> {
        // Hoisted outside flatMapLatest so retrySync() preserves last-known cached data seamlessly
        var lastKnown: T? = null
        return retryTrigger
            .flatMapLatest {
                flow {
                    emit(StreamSnapshot(value = lastKnown, loading = lastKnown == null))
                    sourceProvider()
                        .catch { error ->
                            if (error is CancellationException) throw error
                            val failure = ProfileSyncFailure.from(error)
                            if (failure.invalidatesCachedProfile) lastKnown = null
                            Log.w(TAG, "Error observing $tag: ${failure.name}")
                            emit(
                                StreamSnapshot(
                                    value = lastKnown,
                                    loading = false,
                                    failure = failure,
                                    warning = fallbackMessage
                                )
                            )
                        }
                        .collect { item ->
                            lastKnown = item
                            emit(StreamSnapshot(value = item, loading = false))
                        }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = StreamSnapshot(loading = true)
            )
    }

    private val profileState = observeResilient("profile", "No pudimos cargar tu perfil.") {
        repository.observeProfile(currentUserId)
    }
    private val inventoryState = observeResilient("inventory", "Sincronización temporal de inventario pendiente.") {
        repository.observeInventory(currentUserId)
    }
    private val petState = observeResilient("pet", "Sincronización temporal de mascota pendiente.") {
        repository.observePet(currentUserId)
            .combine(inventoryState) { pet, inventory ->
                val owned = inventory.value.orEmpty().filter { it.quantity > 0L }.associateBy { it.catalogId }
                pet?.copy(
                    equippedSkin = pet.equippedSkin.takeIf { owned[it]?.category == "skin" } ?: "skin_default",
                    equippedOutfit = pet.equippedOutfit.takeIf { owned[it]?.category == "ropa" }.orEmpty(),
                    equippedAccessory = pet.equippedAccessory.takeIf { owned[it]?.category == "accesorio" }.orEmpty(),
                    equippedDecor = pet.equippedDecor.takeIf { owned[it]?.category == "decoracion" }.orEmpty(),
                    houseExpanded = pet.houseExpanded && "ampliacion_vivienda" in owned,
                    unlockedAnimations = pet.unlockedAnimations.filter {
                        it == "saludo" || (it == "baile_estelar" && "ventaja_animacion_mascota" in owned)
                    }
                )
            }
    }
    private val topicsState = observeResilient("topics", "Sincronización temporal de temas pendiente.") {
        repository.observeTopics(currentUserId)
    }
    private val evaluationsState = observeResilient("evaluations", "Sincronización temporal de evaluaciones pendiente.") {
        repository.observeEvaluations(currentUserId)
    }
    private val transactionsState = observeResilient("transactions", "Sincronización temporal de EduCoins pendiente.") {
        repository.observeTransactions(currentUserId)
    }

    @Suppress("UNCHECKED_CAST")
    val dashboardState: StateFlow<SyncState<DashboardData>> = combine(
        profileState,
        petState,
        topicsState,
        evaluationsState,
        transactionsState,
        inventoryState
    ) { arr ->
        val p = arr[0] as StreamSnapshot<StudentProfile?>
        val pet = arr[1] as StreamSnapshot<VirtualPet?>
        val topics = arr[2] as StreamSnapshot<List<LearningTopic>>
        val evals = arr[3] as StreamSnapshot<List<EvaluationRecord>>
        val txs = arr[4] as StreamSnapshot<List<CoinTransaction>>
        val inv = arr[5] as StreamSnapshot<List<InventoryItem>>

        // A transient failure can use a cached profile, but revoked access invalidates it.
        if (p.failure != null && p.value == null) {
            SyncState.Error(p.failure)
        } else if (p.loading && p.value == null) {
            SyncState.Loading
        } else {
            val secondaryWarnings = listOfNotNull(
                p.warning,
                pet.warning,
                topics.warning,
                evals.warning,
                txs.warning,
                inv.warning
            )
            val profileData = p.value
            val topicList = topics.value.orEmpty()
            val evalList = evals.value.orEmpty()
            val stagnationTopic = if (profileData != null) {
                reevaluationEngine.findTopStagnationCandidate(profileData, topicList, evalList)?.topicId
                    ?: profileData.stagnationAlertTopicId.takeIf { it.isNotBlank() }
            } else null

            SyncState.Ready(
                DashboardData(
                    profile = profileData,
                    pet = pet.value,
                    topics = topicList,
                    evaluations = evalList,
                    transactions = txs.value.orEmpty(),
                    inventory = inv.value.orEmpty(),
                    partialSyncWarnings = secondaryWarnings,
                    stagnationTopicId = stagnationTopic
                )
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = SyncState.Loading
    )

    private val _diagnosticState = MutableStateFlow(DiagnosticUiState())
    val diagnosticState: StateFlow<DiagnosticUiState> = _diagnosticState.asStateFlow()

    private val _lessonState = MutableStateFlow(LessonSessionUiState())
    val lessonState: StateFlow<LessonSessionUiState> = _lessonState.asStateFlow()

    private val _minigameState = MutableStateFlow(MinigameUiState())
    val minigameState: StateFlow<MinigameUiState> = _minigameState.asStateFlow()

    private val _generatingTopics = MutableStateFlow(false)
    val generatingTopics: StateFlow<Boolean> = _generatingTopics.asStateFlow()

    private val _surpriseDismissed = MutableStateFlow(false)
    val surpriseDismissed: StateFlow<Boolean> = _surpriseDismissed.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    init {
        // Keep the technical mochi animation controller synchronized with Firestore pet state
        // and apply gentle, zero-guilt absence recovery once per session.
        viewModelScope.launch {
            combine(petState, profileState) { pet, profile ->
                pet.value.takeIf { profile.value?.onboardingCompleted == true }
            }.collect { snapshot ->
                val pet = snapshot ?: return@collect
                mochiAnimationController.syncFromPet(pet)
                if (pet.hatched && !hasCheckedGentleReturn) {
                    hasCheckedGentleReturn = true
                    val transition = MochiPetEngine.applyGentleAbsenceRecovery(pet)
                    if (transition.animationEvent is MochiAnimationEvent.WelcomeBackWarm) {
                        mochiAnimationController.dispatch(transition.animationEvent, transition.updatedPet)
                        launch {
                            runCatching {
                                repository.persistGentlePetReturn(transition)
                            }.onFailure { err ->
                                if (err is CancellationException) throw err
                                Log.w(TAG, "Non-fatal error persisting gentle pet return", err)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun currentData(): DashboardData? = (dashboardState.value as? SyncState.Ready)?.data

    fun retrySync() {
        retryTrigger.update { it + 1 }
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    // --- ONBOARDING ---

    private val _onboardingSaving = MutableStateFlow(false)
    val onboardingSaving = _onboardingSaving.asStateFlow()
    private val _registrationNotice = MutableStateFlow<String?>(null)
    val registrationNotice = _registrationNotice.asStateFlow()

    private fun onboardingFailureMessage(error: Throwable?): String {
        if (error is MinorRegistrationAuthorizationRequired) {
            return "Falta confirmar el consentimiento para esta cuenta de Google (REG-CONSENT)."
        }
        return when (ProfileSyncFailure.from(error)) {
            ProfileSyncFailure.PERMISSION ->
                "No pudimos confirmar una verificación de edad vigente para esta cuenta. Comprueba que usas la cuenta de Google con la que la verificaste (REG-PERM)."
            ProfileSyncFailure.AUTH ->
                "Tu sesión necesita verificarse. Vuelve a iniciar sesión con Google (REG-AUTH)."
            ProfileSyncFailure.NETWORK ->
                "No pudimos conectar con el servidor. Intenta nuevamente cuando tengas conexión (REG-NET)."
            ProfileSyncFailure.CONFIGURATION ->
                "La configuración del registro requiere revisión (REG-CONF)."
            else -> "No pudimos guardar tu perfil. Intenta de nuevo. Si continúa, informa el código REG-OTHER."
        }
    }

    fun completeOnboarding(nickname: String, age: Int, gender: String, grade: String, onSaved: (Boolean) -> Unit = {}) {
        if (!_onboardingSaving.compareAndSet(false, true)) return
        _registrationNotice.value = null
        viewModelScope.launch {
            try {
                val res = withTimeoutOrNull(20_000) {
                    repository.saveOnboardingProfile(nickname, age, gender, grade)
                }
                if (res == null) {
                    _registrationNotice.value = "El servidor tardó en responder. Comprueba la conexión e intenta guardar de nuevo (REG-NET)."
                    onSaved(false)
                    return@launch
                }
                if (res.isFailure) {
                    _registrationNotice.value = onboardingFailureMessage(res.exceptionOrNull())
                }
                onSaved(res.isSuccess)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _registrationNotice.value = onboardingFailureMessage(e)
                onSaved(false)
            } finally {
                _onboardingSaving.value = false
            }
        }
    }

    // --- DYNAMIC ADAPTIVE DIAGNOSTIC TEST (NO RIGID 6-QUESTION LIMIT) ---

    private val rejectedDiagnosticQuestions = mutableListOf<String>()

    fun resetDiagnosticForRoute() {
        if (!_diagnosticState.value.loading && !_diagnosticState.value.analyzing)
            _diagnosticState.value = DiagnosticUiState()
    }

    suspend fun completeConnectedProfile(output: LearningProfileOutput, grade: String): Result<Unit> {
        val profile = currentData()?.profile
        if (profile == null || !profile.onboardingCompleted || profile.userId != currentUserId || profile.grade != grade) {
            return Result.failure(IllegalStateException("La cuenta o el nivel educativo cambió."))
        }
        return withTimeoutOrNull(25_000) {
            repository.saveLearningTestResultsAndCreateEgg(output.toConnectedAnalysis(), profile)
        } ?: Result.failure(IllegalStateException("No se confirmó la sincronización. Reintenta sin perder el diagnóstico."))
    }

    fun resumeRestoredDiagnostic() {
        val current = _diagnosticState.value
        if (current.loading || current.analyzing) return
        _diagnosticState.value = DiagnosticUiState()
        startOrResumeDiagnosticTest()
    }

    fun startOrResumeDiagnosticTest(forceRestart: Boolean = false) {
        val current = _diagnosticState.value
        if (current.loading || current.analyzing || (!forceRestart && current.currentQuestion != null)) return
        val profile = currentData()?.profile ?: return
        rejectedDiagnosticQuestions.clear()
        _diagnosticState.update { it.copy(loading = true, active = true, error = null) }

        viewModelScope.launch {
            val restored = try {
                if (!forceRestart) {
                    sessionRecoveryStore?.loadDiagnosticCheckpoint(currentUserId, profile.grade)
                } else {
                    sessionRecoveryStore?.clearDiagnosticCheckpoint(currentUserId, profile.grade)
                    null
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _diagnosticState.value = DiagnosticUiState(error = "No pudimos recuperar el diagnóstico. Vuelve a intentarlo.")
                return@launch
            }

            val seedAnswers = restored?.answers.orEmpty()
            val decision = diagnosticController.evaluateNextStep(seedAnswers)

            _diagnosticState.value = DiagnosticUiState(
                active = true,
                loading = !decision.shouldFinalize,
                analyzing = decision.shouldFinalize,
                answers = seedAnswers,
                adaptiveConfidencePercent = decision.confidencePercent,
                latestInsight = restored?.latestInsight?.takeIf { it.isNotBlank() }
                    ?: "¡Wow! Estamos descubriendo cómo aprende tu cerebro."
            )

            if (decision.shouldFinalize) {
                finalizeDiagnostic(profile.nickname, profile.age, profile.grade, seedAnswers)
            } else {
                loadNextDiagnosticQuestion(profile.nickname, profile.age, profile.grade, decision, seedAnswers)
            }
        }
    }

    private fun loadNextDiagnosticQuestion(
        nickname: String,
        age: Long,
        grade: String,
        stepDecision: DiagnosticStepDecision,
        answers: List<DiagnosticAnswerRecord>
    ) {
        viewModelScope.launch {
            deduplicator.runExclusive("diagnostic_q_${stepDecision.nextStepIndex}") {
                _diagnosticState.update {
                    it.copy(
                        loading = true,
                        error = null,
                        adaptiveConfidencePercent = stepDecision.confidencePercent
                    )
                }
                try {
                    // Save the accepted answers before another network request. A failed
                    // save leaves a retriable state rather than silently losing a draft.
                    if (answers.isNotEmpty()) sessionRecoveryStore?.saveDiagnosticCheckpoint(
                        currentUserId, answers, _diagnosticState.value.latestInsight, grade
                    )
                    val question = aiRepository.generateNextDiagnosticQuestion(
                        nickname = nickname,
                        age = age,
                        grade = grade,
                        stepDecision = stepDecision,
                        previousAnswers = answers,
                        excludedQuestions = rejectedDiagnosticQuestions.toList()
                    )
                    _diagnosticState.update {
                        it.copy(
                            loading = false,
                            currentQuestion = question,
                            latestInsight = question.liveInsightBanner,
                            adaptiveConfidencePercent = stepDecision.confidencePercent
                        )
                    }
                } catch (e: TimeoutCancellationException) {
                    Log.e(TAG, "Diagnostic question timed out", e)
                    _diagnosticState.update {
                        it.copy(loading = false, error = com.example.domain.pedagogy.DiagnosticFailureMessage.forError(e))
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "Diagnostic question failed", e)
                    _diagnosticState.update {
                        it.copy(loading = false, error = com.example.domain.pedagogy.DiagnosticFailureMessage.forError(e))
                    }
                }
            }
        }
    }

    fun retryDiagnosticStep() {
        val profile = currentData()?.profile ?: return
        val state = _diagnosticState.value
        if (state.loading || state.analyzing || state.completedAnalysis != null) return
        // A misunderstood question is replaced, not submitted as evidence.
        if (state.error == null) {
            val question = state.currentQuestion ?: return
            rejectedDiagnosticQuestions.add(question.questionText)
            if (rejectedDiagnosticQuestions.size > 6) rejectedDiagnosticQuestions.removeAt(0)
        }
        _diagnosticState.update { it.copy(currentQuestion = null, loading = true, error = null) }
        val decision = diagnosticController.evaluateNextStep(state.answers)
        if (decision.shouldFinalize) {
            finalizeDiagnostic(profile.nickname, profile.age, profile.grade, state.answers)
        } else {
            loadNextDiagnosticQuestion(
                profile.nickname,
                profile.age,
                profile.grade,
                decision,
                state.answers
            )
        }
    }

    fun submitDiagnosticAnswer(option: DiagnosticOption) {
        val profile = currentData()?.profile ?: return
        val state = _diagnosticState.value
        // Preserve ChatGPT's duplicate-answer protections + reinforce with domain guard
        if (state.loading || state.analyzing || state.completedAnalysis != null) return
        val question = state.currentQuestion ?: return
        if (state.answers.any { it.stepIndex == question.stepIndex }) return

        val record = DiagnosticAnswerRecord(
            stepIndex = question.stepIndex,
            categoryLabel = question.categoryLabel,
            questionText = question.questionText,
            selectedOptionText = option.text,
            approachTag = option.approachTag,
            solvedCorrectly = option.correctForMiniTask
        )
        val updatedAnswers = diagnosticController.appendAnswerSafely(state.answers, record) ?: return
        rejectedDiagnosticQuestions.clear()
        val decision = diagnosticController.evaluateNextStep(updatedAnswers)

        _diagnosticState.update {
            it.copy(
                answers = updatedAnswers,
                currentQuestion = null,
                loading = true,
                adaptiveConfidencePercent = decision.confidencePercent
            )
        }

        if (decision.shouldFinalize) {
            finalizeDiagnostic(profile.nickname, profile.age, profile.grade, updatedAnswers)
        } else {
            loadNextDiagnosticQuestion(
                nickname = profile.nickname,
                age = profile.age,
                grade = profile.grade,
                stepDecision = decision,
                answers = updatedAnswers
            )
        }
    }

    private fun finalizeDiagnostic(
        nickname: String,
        age: Long,
        grade: String,
        answers: List<DiagnosticAnswerRecord>
    ) {
        viewModelScope.launch {
            deduplicator.runExclusive("diagnostic_finalize") {
                _diagnosticState.update {
                    it.copy(
                        loading = false,
                        analyzing = true,
                        error = null,
                        latestInsight = "¡Ya casi tenemos tu perfil! Analizando tus respuestas reales..."
                    )
                }
                try {
                    sessionRecoveryStore?.saveDiagnosticCheckpoint(
                        currentUserId, answers, _diagnosticState.value.latestInsight, grade
                    )
                    val analysis = aiRepository.analyzeLearningProfile(nickname, age, grade, answers)
                    val saveRes = repository.saveLearningTestResultsAndCreateEgg(analysis, currentData()?.profile)
                    if (saveRes.isFailure) {
                        _diagnosticState.update {
                            it.copy(
                                analyzing = false,
                                error = saveRes.exceptionOrNull()?.localizedMessage ?: "Error al guardar perfil."
                            )
                        }
                    } else {
                        try {
                            sessionRecoveryStore?.clearDiagnosticCheckpoint(currentUserId, grade)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            Log.w(TAG, "Unable to remove completed diagnostic checkpoint")
                        }
                        _diagnosticState.update {
                            it.copy(
                                analyzing = false,
                                completedAnalysis = analysis,
                                adaptiveConfidencePercent = analysis.confidencePercent.toInt()
                            )
                        }
                    }
                } catch (e: TimeoutCancellationException) {
                    _diagnosticState.update {
                        it.copy(analyzing = false, error = com.example.domain.pedagogy.DiagnosticFailureMessage.forError(e))
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "Diagnostic finalize failed", e)
                    _diagnosticState.update {
                        it.copy(analyzing = false, error = com.example.domain.pedagogy.DiagnosticFailureMessage.forError(e))
                    }
                }
            }
        }
    }

    fun hatchCompanionEgg(petName: String) {
        val nick = currentData()?.profile?.nickname ?: "Estudiante"
        viewModelScope.launch {
            deduplicator.runExclusive("hatch_pet") {
                val res = repository.hatchPet(petName, nick)
                if (res.isSuccess) {
                    val resolvedName = res.getOrNull() ?: MochiPetEngine.normalizePetName(petName)
                    _diagnosticState.value = DiagnosticUiState()
                    mochiAnimationController.dispatch(MochiAnimationEvent.WelcomeBackWarm)
                    _snackbarMessage.value = "¡Bienvenido, $resolvedName!"
                } else {
                    _snackbarMessage.value = res.exceptionOrNull()?.localizedMessage ?: "No pudimos nombrar a tu mascota."
                }
            }
        }
    }

    fun renamePet(newName: String) {
        viewModelScope.launch {
            deduplicator.runExclusive("rename_pet") {
                val res = repository.renamePet(newName)
                if (res.isSuccess) {
                    val clean = res.getOrNull().orEmpty()
                    mochiAnimationController.dispatch(MochiAnimationEvent.HappySquish)
                    _snackbarMessage.value = "¡Tu mascota ahora se llama $clean!"
                } else {
                    _snackbarMessage.value = res.exceptionOrNull()?.localizedMessage ?: "No pudimos cambiar el nombre."
                }
            }
        }
    }

    // --- MULTI-TOPIC ORGANIZER ---

    fun generateLearningPathForTopics(rawInput: String, onSuccess: () -> Unit = {}) {
        val profile = currentData()?.profile ?: return
        if (rawInput.isBlank()) {
            _snackbarMessage.value = "Escribe al menos un tema para crear tu ruta."
            return
        }
        viewModelScope.launch {
            deduplicator.runExclusive("organize_topics") {
                _generatingTopics.value = true
                try {
                    val drafts = aiRepository.organizeTopicsIntoPaths(rawInput.trim(), profile)
                    if (drafts.isEmpty()) {
                        _snackbarMessage.value = "No identificamos temas académicos válidos. Intenta escribirlos con claridad."
                    } else {
                        val saveRes = repository.createTopicsFromDrafts(drafts)
                        if (saveRes.isSuccess) {
                            _snackbarMessage.value = "¡Ruta creada con ${drafts.size} tema(s) adaptados a ti!"
                            onSuccess()
                        } else {
                            _snackbarMessage.value = saveRes.exceptionOrNull()?.localizedMessage ?: "Error guardando los temas."
                        }
                    }
                } catch (e: TimeoutCancellationException) {
                    _snackbarMessage.value = "La IA tardó demasiado organizando los temas. Intenta de nuevo."
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "Organize topics failed", e)
                    _snackbarMessage.value = e.localizedMessage ?: "Error generando tu ruta."
                } finally {
                    _generatingTopics.value = false
                }
            }
        }
    }

    fun deleteTopic(topicId: String) {
        viewModelScope.launch {
            deduplicator.runExclusive("delete_topic_$topicId") {
                val res = repository.deleteTopic(topicId)
                if (res.isFailure) {
                    _snackbarMessage.value = "No pudimos eliminar el tema."
                }
            }
        }
    }

    /**
     * Stores the objective result of the reviewed native practice. No reward is granted here.
     * The repository uses [attemptId] as an immutable retry key.
     */
    internal suspend fun recordVerifiedPractice(
        course: PracticeCourse,
        method: KaleMethod,
        correct: Int,
        total: Int,
        attemptId: String
    ): Result<Unit> {
        val data = currentData() ?: return Result.failure(IllegalStateException("Perfil no disponible"))
        val profile = data.profile?.takeIf {
            it.userId == currentUserId && it.onboardingCompleted && it.testCompleted
        } ?: return Result.failure(IllegalStateException("Perfil no autorizado"))
        val evidence = runCatching {
            VerifiedPracticeEvidence(course, method, correct, total, attemptId)
        }.getOrElse { return Result.failure(it) }
        val topic = data.topics.firstOrNull {
            KaleVerifiedPractice.courseForTopic(it.title, it.subject) == course
        }
        return repository.recordVerifiedPracticeEvidence(profile, topic, evidence)
    }

    // --- ADAPTIVE INTERACTIVE LESSON, CONTINUOUS RE-EVALUATION & MINI-TEST PLAYER ---

    fun launchAdaptiveMiniTest(topic: LearningTopic) {
        startLessonOrAssessment(
            topic = topic,
            lessonIndex = topic.completedLessons.toInt().coerceAtMost((topic.totalLessons.toInt() - 1).coerceAtLeast(0)),
            evaluationType = EvaluationType.MINITEST_ADAPTATIVO
        )
    }

    fun startLessonOrAssessment(
        topic: LearningTopic,
        lessonIndex: Int,
        evaluationType: EvaluationType
    ) {
        val data = currentData() ?: return
        val profile = data.profile ?: return
        val topicsById = data.topics.associateBy { it.id }

        val stagnationReport = reevaluationEngine.analyzeTopicTrajectory(
            profile = profile,
            topic = topic,
            allEvaluations = data.evaluations,
            topicsById = topicsById
        )

        // Automatically pivot to an adaptive mini-test when genuine stagnation is detected
        val effectiveType = if (evaluationType == EvaluationType.QUIZ_LECCION && stagnationReport.shouldLaunchAdaptiveMiniTest) {
            _snackbarMessage.value = stagnationReport.summaryMessage
            EvaluationType.MINITEST_ADAPTATIVO
        } else {
            evaluationType
        }

        val instructionalPlan = pedagogyEngine.buildInstructionalPlan(
            profile = profile,
            topic = topic,
            evaluationType = effectiveType,
            evaluations = data.evaluations,
            topicsById = topicsById,
            stagnationReport = stagnationReport
        )

        val recentWeak = (stagnationReport.recurringWeakConcepts +
            data.evaluations.filter { it.topicId == topic.id }.take(3).flatMap { it.weakConcepts })
            .distinct()
            .take(6)

        _lessonState.value = LessonSessionUiState(loading = true)

        viewModelScope.launch {
            deduplicator.runExclusive("lesson_gen_${topic.id}_${lessonIndex}_${effectiveType.key}") {
                try {
                    val lesson = aiRepository.generateAdaptiveLesson(
                        profile = profile,
                        pet = data.pet,
                        topic = topic,
                        lessonIndex = lessonIndex,
                        evaluationType = effectiveType,
                        recentWeakConcepts = recentWeak,
                        instructionalPlan = instructionalPlan
                    )
                    _lessonState.value = LessonSessionUiState(
                        loading = false,
                        lesson = lesson,
                        showingIntro = effectiveType == EvaluationType.QUIZ_LECCION || effectiveType == EvaluationType.MINITEST_ADAPTATIVO
                    )
                } catch (e: TimeoutCancellationException) {
                    _lessonState.value = LessonSessionUiState(
                        loading = false,
                        error = "La generación de la clase tardó demasiado. Toca reintentar."
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "Lesson generation failed", e)
                    _lessonState.value = LessonSessionUiState(
                        loading = false,
                        error = e.localizedMessage ?: "Error al generar la lección."
                    )
                }
            }
        }
    }

    fun beginLessonActivities() {
        aiRepository.clearPreparedLesson()
        _lessonState.update { it.copy(showingIntro = false) }
    }

    fun requestLessonHint() {
        val profile = currentData()?.profile ?: return
        if (_lessonState.value.showHint) return
        if (profile.extraHints > 0L) {
            viewModelScope.launch {
                repository.consumeExtraHint(profile)
                _lessonState.update { it.copy(showHint = true, hintsUsedCount = it.hintsUsedCount + 1) }
            }
        } else {
            // Free pedagogical hint always available without blocking learning
            _lessonState.update { it.copy(showHint = true, hintsUsedCount = it.hintsUsedCount + 1) }
        }
    }

    fun toggleAlternativeExample() {
        _lessonState.update { it.copy(showAlternativeExample = !it.showAlternativeExample) }
    }

    fun evaluateOpenActivityAnswer(studentAnswer: String) {
        val profile = currentData()?.profile ?: return
        val state = _lessonState.value
        val lesson = state.lesson ?: return
        val activity = lesson.activities.getOrNull(state.currentActivityIndex) ?: return

        if (activity.kind != com.example.data.model.ActivityKind.OPEN_ENDED ||
            studentAnswer.trim().length !in 6..2000 || state.evaluatingOpenAnswer || state.latestOpenGrade != null) return

        fun updateCurrentActivity(transform: (LessonSessionUiState) -> LessonSessionUiState) {
            _lessonState.update { current ->
                if (current.lesson === lesson && current.currentActivityIndex == state.currentActivityIndex) {
                    transform(current)
                } else current
            }
        }

        viewModelScope.launch {
            deduplicator.runExclusive("open_eval_${lesson.topicId}_${state.currentActivityIndex}") {
                if (_lessonState.value.lesson !== lesson) return@runExclusive
                updateCurrentActivity { it.copy(evaluatingOpenAnswer = true, error = null) }
                try {
                    val grade = aiRepository.evaluateOpenAnswer(
                        topicTitle = lesson.topicTitle,
                        questionPrompt = activity.prompt,
                        expectedCriteria = activity.correctAnswer,
                        studentAnswer = studentAnswer,
                        profile = profile
                    )
                    updateCurrentActivity {
                        it.copy(evaluatingOpenAnswer = false, latestOpenGrade = grade)
                    }
                } catch (e: TimeoutCancellationException) {
                    updateCurrentActivity {
                        it.copy(evaluatingOpenAnswer = false, error = "La evaluación tardó demasiado. Intenta enviar de nuevo.")
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "Open answer eval failed", e)
                    updateCurrentActivity {
                        it.copy(evaluatingOpenAnswer = false, error = "No pudimos obtener una evaluación válida. Intenta enviar de nuevo.")
                    }
                }
            }
        }
    }

    fun advanceLessonActivity(
        wasCorrect: Boolean,
        scoreFraction: Double, // 0.0..1.0
        weakConceptIfWrong: String?
    ) {
        val state = _lessonState.value
        val lesson = state.lesson ?: return
        val nextCorrect = state.correctCount + if (wasCorrect) 1 else 0
        val nextScore = state.earnedScorePoints + scoreFraction.coerceIn(0.0, 1.0)
        val nextWeak = if (!wasCorrect && !weakConceptIfWrong.isNullOrBlank()) {
            (state.weakConcepts + weakConceptIfWrong.take(90)).distinct()
        } else state.weakConcepts

        val nextIdx = state.currentActivityIndex + 1
        if (nextIdx < lesson.activities.size) {
            _lessonState.update {
                it.copy(
                    currentActivityIndex = nextIdx,
                    correctCount = nextCorrect,
                    earnedScorePoints = nextScore,
                    weakConcepts = nextWeak,
                    latestOpenGrade = null,
                    showHint = false,
                    showAlternativeExample = false
                )
            }
        } else {
            finishLessonAndRecord(
                lesson = lesson,
                correctCount = nextCorrect,
                earnedPoints = nextScore,
                hintsUsed = state.hintsUsedCount,
                weakConcepts = nextWeak
            )
        }
    }

    private fun finishLessonAndRecord(
        lesson: GeneratedLesson,
        correctCount: Int,
        earnedPoints: Double,
        hintsUsed: Int,
        weakConcepts: List<String>
    ) {
        val data = currentData() ?: return
        val profile = data.profile ?: return
        val topic = data.topics.firstOrNull { it.id == lesson.topicId }
        val topicsById = data.topics.associateBy { it.id }
        val total = lesson.activities.size.coerceAtLeast(1)
        val gradeColombian = ((earnedPoints / total.toDouble()) * 5.0).coerceIn(0.0, 5.0)
        val usedStrategy = PedagogicalStrategy.fromKey(lesson.strategyUsed.ifBlank { lesson.approachUsed })

        viewModelScope.launch {
            deduplicator.runExclusive("lesson_finish_${lesson.topicId}_${lesson.lessonIndex}") {
                _lessonState.update { it.copy(loading = true) }

                // Update evidence-based 15-strategy scores & per-subject strategy map
                val (updatedStrategyScores, updatedSubjectMap) = pedagogyEngine.computeUpdatedStrategyMaps(
                    profile = profile,
                    evaluations = data.evaluations,
                    topicsById = topicsById,
                    justEvaluatedSubject = topic?.subject ?: "General",
                    justUsedStrategy = usedStrategy,
                    justGrade = gradeColombian
                )

                // Check adaptive profile evolution using real evaluation history
                val evolution = aiRepository.evaluateAdaptiveProfileEvolution(
                    profile = profile,
                    recentEvaluations = data.evaluations
                )

                // Re-evaluate stagnation status after this session
                val projectedEval = EvaluationRecord(
                    userId = currentUserId,
                    topicId = topic?.id ?: lesson.topicId,
                    topicTitle = lesson.topicTitle,
                    subject = topic?.subject ?: "General",
                    evaluationType = lesson.evaluationType.key,
                    approachUsed = lesson.approachUsed,
                    strategyUsed = usedStrategy.key,
                    grade = gradeColombian,
                    passed = gradeColombian >= profile.passingGrade,
                    correctCount = correctCount.toLong(),
                    totalCount = total.toLong(),
                    hintsUsed = hintsUsed.toLong(),
                    miniTestReevaluation = lesson.evaluationType == EvaluationType.MINITEST_ADAPTATIVO,
                    weakConcepts = weakConcepts
                )
                val nextStagnationId = reevaluationEngine.findTopStagnationCandidate(
                    profile = profile,
                    topics = data.topics,
                    evaluations = listOf(projectedEval) + data.evaluations
                )?.topicId.orEmpty()

                val aiFeedback = when {
                    gradeColombian >= 4.5 -> "¡Dominio sobresaliente en ${lesson.lessonTitle}! Aplicaste los conceptos con gran claridad."
                    gradeColombian >= profile.passingGrade -> "¡Muy bien! Comprendiste los puntos clave de ${lesson.lessonTitle}."
                    else -> "Buen esfuerzo. Ajustaremos la estrategia pedagógica con nuevos ejemplos para afianzarlo a tu ritmo."
                }

                val res = repository.recordAssessmentOutcome(
                    profile = profile,
                    pet = data.pet,
                    topic = topic,
                    topicTitleFallback = lesson.topicTitle,
                    lessonIndex = lesson.lessonIndex,
                    evaluationType = lesson.evaluationType,
                    approachUsed = lesson.approachUsed,
                    gradeRaw = gradeColombian,
                    correctCount = correctCount,
                    totalCount = total,
                    aiFeedback = aiFeedback,
                    weakConcepts = weakConcepts,
                    strategyUsed = usedStrategy.key,
                    hintsUsed = hintsUsed,
                    evolvedNotice = evolution?.takeIf { it.evolved }?.noticeMessage,
                    evolvedPrimaryApproach = evolution?.takeIf { it.evolved }?.newPrimaryApproach,
                    updatedApproachScores = evolution?.updatedScores,
                    updatedStrategyEvidenceScores = updatedStrategyScores,
                    updatedSubjectStrategyMap = updatedSubjectMap,
                    stagnationAlertTopicId = nextStagnationId
                )

                if (res.isSuccess) {
                    val outcome = res.getOrNull()
                    if (lesson.evaluationType == EvaluationType.EXAMEN_SORPRESA) {
                        _surpriseDismissed.value = true
                    }
                    when {
                        outcome?.petEvolvedTo != null ->
                            mochiAnimationController.dispatch(MochiAnimationEvent.EvolutionBurst(outcome.petEvolvedTo))
                        outcome?.passed == true ->
                            mochiAnimationController.dispatch(MochiAnimationEvent.AcademicMilestoneCelebration)
                    }
                    _lessonState.update {
                        it.copy(
                            loading = false,
                            correctCount = correctCount,
                            outcome = outcome
                        )
                    }
                } else {
                    _lessonState.update {
                        it.copy(
                            loading = false,
                            error = res.exceptionOrNull()?.localizedMessage ?: "No pudimos guardar tu resultado."
                        )
                    }
                }
            }
        }
    }

    fun clearLessonSession() {
        _lessonState.value = LessonSessionUiState()
    }

    // --- ADAPTIVE MINIGAMES ---

    fun startAdaptiveMinigame(topic: LearningTopic) {
        val data = currentData() ?: return
        val profile = data.profile ?: return
        _minigameState.value = MinigameUiState(loading = true)

        viewModelScope.launch {
            deduplicator.runExclusive("minigame_${topic.id}") {
                try {
                    val game = aiRepository.generateAdaptiveMinigame(profile, data.pet, topic)
                    _minigameState.value = MinigameUiState(loading = false, game = game)
                } catch (e: TimeoutCancellationException) {
                    _minigameState.value = MinigameUiState(
                        loading = false,
                        error = "El minijuego tardó demasiado en crearse. Intenta de nuevo."
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "Minigame generation failed", e)
                    _minigameState.value = MinigameUiState(
                        loading = false,
                        error = e.localizedMessage ?: "No pudimos crear el minijuego."
                    )
                }
            }
        }
    }

    fun advanceMinigameRound(wonRound: Boolean) {
        val state = _minigameState.value
        val game = state.game ?: return
        val nextCorrect = state.correctRounds + if (wonRound) 1 else 0
        val nextIdx = state.currentRoundIndex + 1

        if (nextIdx < game.rounds.size) {
            _minigameState.update {
                it.copy(currentRoundIndex = nextIdx, correctRounds = nextCorrect)
            }
        } else {
            val data = currentData() ?: return
            val profile = data.profile ?: return
            val topic = data.topics.firstOrNull { it.id == game.topicId }
            val total = game.rounds.size.coerceAtLeast(1)
            val grade = ((nextCorrect.toDouble() / total.toDouble()) * 5.0).coerceIn(0.0, 5.0)
            viewModelScope.launch {
                deduplicator.runExclusive("minigame_finish_${game.topicId}") {
                    _minigameState.update { it.copy(loading = true) }
                    val res = repository.recordAssessmentOutcome(
                        profile = profile,
                        pet = data.pet,
                        topic = topic,
                        topicTitleFallback = game.topicTitle,
                        lessonIndex = 0,
                        evaluationType = EvaluationType.MINIJUEGO,
                        approachUsed = game.approachUsed,
                        gradeRaw = grade,
                        correctCount = nextCorrect,
                        totalCount = total,
                        aiFeedback = "Completaste el minijuego ${game.title} aplicando ${game.topicTitle}.",
                        weakConcepts = emptyList(),
                        strategyUsed = PedagogicalStrategy.GAMIFICACION.key
                    )
                    if (res.isSuccess) {
                        mochiAnimationController.dispatch(MochiAnimationEvent.AcademicMilestoneCelebration)
                    }
                    _minigameState.update {
                        it.copy(
                            loading = false,
                            correctRounds = nextCorrect,
                            outcome = res.getOrNull(),
                            error = res.exceptionOrNull()?.localizedMessage
                        )
                    }
                }
            }
        }
    }

    fun clearMinigame() {
        _minigameState.value = MinigameUiState()
    }

    // --- MOCHI VIRTUAL PET WORLD, ANIMATIONS & SHOP ---

    fun careForPet(action: String, consumeItem: InventoryItem? = null) {
        val data = currentData() ?: return
        val profile = data.profile ?: return
        val pet = data.pet ?: return
        viewModelScope.launch {
            deduplicator.runExclusive("pet_care_$action") {
                val res = repository.performPetCareAction(profile, pet, action, null, consumeItem)
                val transition = res.getOrNull()
                if (transition != null) {
                    mochiAnimationController.dispatch(transition.animationEvent, transition.updatedPet)
                    _snackbarMessage.value = transition.feedbackMessage
                } else {
                    _snackbarMessage.value = res.exceptionOrNull()?.localizedMessage
                }
                _mochiCareFeedback.value = MochiCareFeedback(
                    action, ++mochiCareAttempt,
                    transition?.let { mochiAnimationState.value.eventSequenceId },
                    transition?.feedbackMessage ?: res.exceptionOrNull()?.localizedMessage
                        ?: "No pudimos completar el cuidado."
                )
            }
        }
    }

    fun givePetGift(item: InventoryItem) {
        careForPet("give_gift", item)
    }

    fun playWithPetToy(item: InventoryItem) {
        careForPet("play_toy", item)
    }

    fun onMochiAnimationCompleted(sequence: Long) {
        if (mochiAnimationState.value.eventSequenceId == sequence) {
            mochiAnimationController.onClipCompleted()
        }
    }

    fun buyShopItem(item: ShopItem) {
        val data = currentData() ?: return
        val profile = data.profile ?: return
        viewModelScope.launch {
            deduplicator.runExclusive("shop_buy_${item.catalogId}") {
                val res = repository.purchaseShopItem(profile, data.pet, item)
                _snackbarMessage.value = res.getOrNull() ?: res.exceptionOrNull()?.localizedMessage
            }
        }
    }

    fun equipItem(item: InventoryItem) {
        val pet = currentData()?.pet ?: return
        viewModelScope.launch {
            deduplicator.runExclusive("pet_equip_${item.catalogId}") {
                val res = repository.equipInventoryItem(pet, item)
                if (res.isSuccess) {
                    MochiPetEngine.slotForCategory(item.category)?.let { slot ->
                        mochiAnimationController.dispatch(
                            MochiAnimationEvent.EquipCosmetic(slot = slot, catalogId = item.catalogId)
                        )
                    }
                }
                _snackbarMessage.value = res.getOrNull() ?: res.exceptionOrNull()?.localizedMessage
            }
        }
    }

    // --- PROFILE SETTINGS & BANNERS ---

    fun dismissEvolutionBanner() {
        viewModelScope.launch { repository.dismissEvolutionNotice() }
    }

    fun postponeSurpriseChallenge() {
        _surpriseDismissed.value = true
        _snackbarMessage.value = "Desafío aplazado sin penalización. ¡Cuando quieras!"
    }

    fun updateSettings(nickname: String, grade: String, dailyGoal: Int, passingGrade: Double) {
        viewModelScope.launch {
            deduplicator.runExclusive("profile_settings") {
                val res = repository.updateProfileSettings(nickname, grade, dailyGoal, passingGrade)
                _snackbarMessage.value = if (res.isSuccess) {
                    "Preferencias guardadas"
                } else {
                    res.exceptionOrNull()?.localizedMessage ?: "No pudimos guardar los cambios."
                }
            }
        }
    }
}

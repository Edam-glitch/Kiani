package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.DiagnosticAnswerRecord
import com.example.data.model.DiagnosticOption
import com.example.data.model.EvaluationType
import com.example.data.model.InventoryItem
import com.example.data.model.LearningTopic
import com.example.data.model.ShopItem
import com.example.data.repository.GeminiAiRepository
import com.example.data.repository.MentiFirestoreRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "MentiViewModel"
private const val DIAGNOSTIC_TOTAL_STEPS = 6

class MentiViewModel(
    private val repository: MentiFirestoreRepository,
    private val aiRepository: GeminiAiRepository,
    private val currentUserId: String
) : ViewModel() {

    private fun <T> kotlinx.coroutines.flow.Flow<T>.toSafeUiState(
        tag: String,
        fallbackMessage: String
    ): StateFlow<SyncState<T>> = this
        .map<T, SyncState<T>> { SyncState.Ready(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing $tag", rootError)
            emit(SyncState.Error(rootError.message ?: fallbackMessage))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = SyncState.Loading
        )

    private val profileState = repository.observeProfile(currentUserId)
        .toSafeUiState("profile", "No pudimos cargar tu perfil.")
    private val petState = repository.observePet(currentUserId)
        .toSafeUiState("pet", "No pudimos cargar tu mascota.")
    private val topicsState = repository.observeTopics(currentUserId)
        .toSafeUiState("topics", "No pudimos cargar tus temas.")
    private val evaluationsState = repository.observeEvaluations(currentUserId)
        .toSafeUiState("evaluations", "No pudimos cargar tus evaluaciones.")
    private val transactionsState = repository.observeTransactions(currentUserId)
        .toSafeUiState("transactions", "No pudimos cargar tus EduCoins.")
    private val inventoryState = repository.observeInventory(currentUserId)
        .toSafeUiState("inventory", "No pudimos cargar tu inventario.")
    private val tutorMessagesState = repository.observeTutorMessages(currentUserId)
        .toSafeUiState("tutor_messages", "No pudimos cargar el chat del Tutor IA.")

    val dashboardState: StateFlow<SyncState<DashboardData>> = combine(
        profileState,
        petState,
        topicsState,
        evaluationsState,
        transactionsState,
        inventoryState,
        tutorMessagesState
    ) { arr ->
        val p = arr[0] as SyncState<com.example.data.model.StudentProfile?>
        val pet = arr[1] as SyncState<com.example.data.model.VirtualPet?>
        val topics = arr[2] as SyncState<List<LearningTopic>>
        val evals = arr[3] as SyncState<List<com.example.data.model.EvaluationRecord>>
        val txs = arr[4] as SyncState<List<com.example.data.model.CoinTransaction>>
        val inv = arr[5] as SyncState<List<InventoryItem>>
        val msgs = arr[6] as SyncState<List<com.example.data.model.TutorMessage>>

        val firstError = listOf(p, pet, topics, evals, txs, inv, msgs)
            .filterIsInstance<SyncState.Error>()
            .firstOrNull()
        if (firstError != null) {
            firstError
        } else if (p is SyncState.Loading) {
            SyncState.Loading
        } else {
            SyncState.Ready(
                DashboardData(
                    profile = (p as? SyncState.Ready)?.data,
                    pet = (pet as? SyncState.Ready)?.data,
                    topics = (topics as? SyncState.Ready)?.data.orEmpty(),
                    evaluations = (evals as? SyncState.Ready)?.data.orEmpty(),
                    transactions = (txs as? SyncState.Ready)?.data.orEmpty(),
                    inventory = (inv as? SyncState.Ready)?.data.orEmpty(),
                    tutorMessages = (msgs as? SyncState.Ready)?.data.orEmpty()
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

    private val _tutorState = MutableStateFlow(TutorUiState())
    val tutorState: StateFlow<TutorUiState> = _tutorState.asStateFlow()

    private val _generatingTopics = MutableStateFlow(false)
    val generatingTopics: StateFlow<Boolean> = _generatingTopics.asStateFlow()

    private val _petDialogueLoading = MutableStateFlow(false)
    val petDialogueLoading: StateFlow<Boolean> = _petDialogueLoading.asStateFlow()

    private val _surpriseDismissed = MutableStateFlow(false)
    val surpriseDismissed: StateFlow<Boolean> = _surpriseDismissed.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private fun currentData(): DashboardData? = (dashboardState.value as? SyncState.Ready)?.data

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    // --- ONBOARDING ---

    fun completeOnboarding(nickname: String, age: Int, gender: String, grade: String) {
        viewModelScope.launch {
            val res = repository.saveOnboardingProfile(nickname, age, gender, grade)
            if (res.isFailure) {
                _snackbarMessage.value = res.exceptionOrNull()?.localizedMessage ?: "No pudimos guardar tus datos."
            }
        }
    }

    // --- VIRAL ADAPTIVE LEARNING TEST ---

    fun startOrResumeDiagnosticTest(forceRestart: Boolean = false) {
        val current = _diagnosticState.value
        if (!forceRestart && (current.loading || current.currentQuestion != null)) return
        val profile = currentData()?.profile ?: return

        _diagnosticState.value = DiagnosticUiState(
            active = true,
            loading = true,
            answers = emptyList(),
            latestInsight = "¡Wow! Estamos descubriendo cómo aprende tu cerebro."
        )
        loadNextDiagnosticQuestion(profile.nickname, profile.age, profile.grade, 0, emptyList())
    }

    private fun loadNextDiagnosticQuestion(
        nickname: String,
        age: Long,
        grade: String,
        stepIndex: Int,
        answers: List<DiagnosticAnswerRecord>
    ) {
        viewModelScope.launch {
            _diagnosticState.update { it.copy(loading = true, error = null) }
            try {
                val question = aiRepository.generateNextDiagnosticQuestion(
                    nickname = nickname,
                    age = age,
                    grade = grade,
                    stepIndex = stepIndex,
                    totalSteps = DIAGNOSTIC_TOTAL_STEPS,
                    previousAnswers = answers
                )
                _diagnosticState.update {
                    it.copy(
                        loading = false,
                        currentQuestion = question,
                        latestInsight = question.liveInsightBanner
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Diagnostic question timed out", e)
                _diagnosticState.update {
                    it.copy(loading = false, error = "La IA tardó demasiado en responder. Toca reintentar.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Diagnostic question failed", e)
                _diagnosticState.update {
                    it.copy(loading = false, error = e.localizedMessage ?: "No pudimos generar la pregunta.")
                }
            }
        }
    }

    fun retryDiagnosticStep() {
        val profile = currentData()?.profile ?: return
        val state = _diagnosticState.value
        if (state.answers.size >= DIAGNOSTIC_TOTAL_STEPS) {
            finalizeDiagnostic(profile.nickname, profile.age, profile.grade, state.answers)
        } else {
            loadNextDiagnosticQuestion(
                profile.nickname,
                profile.age,
                profile.grade,
                state.answers.size,
                state.answers
            )
        }
    }

    fun submitDiagnosticAnswer(option: DiagnosticOption) {
        val profile = currentData()?.profile ?: return
        val state = _diagnosticState.value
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
        val updatedAnswers = state.answers + record
        _diagnosticState.update { it.copy(answers = updatedAnswers, currentQuestion = null, loading = true) }

        if (updatedAnswers.size >= DIAGNOSTIC_TOTAL_STEPS) {
            finalizeDiagnostic(profile.nickname, profile.age, profile.grade, updatedAnswers)
        } else {
            loadNextDiagnosticQuestion(
                nickname = profile.nickname,
                age = profile.age,
                grade = profile.grade,
                stepIndex = updatedAnswers.size,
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
            _diagnosticState.update {
                it.copy(
                    loading = false,
                    analyzing = true,
                    error = null,
                    latestInsight = "¡Ya casi tenemos tu perfil! Analizando tus respuestas reales..."
                )
            }
            try {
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
                    _diagnosticState.update {
                        it.copy(
                            analyzing = false,
                            completedAnalysis = analysis
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                _diagnosticState.update {
                    it.copy(analyzing = false, error = "El análisis tardó demasiado. Intenta nuevamente.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Diagnostic finalize failed", e)
                _diagnosticState.update {
                    it.copy(analyzing = false, error = e.localizedMessage ?: "No pudimos analizar el test.")
                }
            }
        }
    }

    fun hatchCompanionEgg(petName: String) {
        val nick = currentData()?.profile?.nickname ?: "Estudiante"
        viewModelScope.launch {
            val res = repository.hatchPet(petName, nick)
            if (res.isSuccess) {
                _diagnosticState.value = DiagnosticUiState()
                _snackbarMessage.value = "¡Bienvenido, ${petName.trim().ifBlank { "Chispita" }}!"
            } else {
                _snackbarMessage.value = res.exceptionOrNull()?.localizedMessage ?: "No pudimos nombrar a tu mascota."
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

    fun deleteTopic(topicId: String) {
        viewModelScope.launch {
            val res = repository.deleteTopic(topicId)
            if (res.isFailure) {
                _snackbarMessage.value = "No pudimos eliminar el tema."
            }
        }
    }

    // --- ADAPTIVE INTERACTIVE LESSON & EVALUATION PLAYER ---

    fun startLessonOrAssessment(
        topic: LearningTopic,
        lessonIndex: Int,
        evaluationType: EvaluationType
    ) {
        val data = currentData() ?: return
        val profile = data.profile ?: return
        val recentWeak = data.evaluations
            .filter { it.topicId == topic.id }
            .take(3)
            .flatMap { it.weakConcepts }
            .distinct()

        _lessonState.value = LessonSessionUiState(loading = true)

        viewModelScope.launch {
            try {
                val lesson = aiRepository.generateAdaptiveLesson(
                    profile = profile,
                    pet = data.pet,
                    topic = topic,
                    lessonIndex = lessonIndex,
                    evaluationType = evaluationType,
                    recentWeakConcepts = recentWeak
                )
                _lessonState.value = LessonSessionUiState(
                    loading = false,
                    lesson = lesson,
                    showingIntro = evaluationType == EvaluationType.QUIZ_LECCION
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

    fun beginLessonActivities() {
        _lessonState.update { it.copy(showingIntro = false) }
    }

    fun requestLessonHint() {
        val profile = currentData()?.profile ?: return
        if (_lessonState.value.showHint) return
        if (profile.extraHints > 0L) {
            viewModelScope.launch {
                repository.consumeExtraHint(profile)
                _lessonState.update { it.copy(showHint = true) }
            }
        } else {
            // Free pedagogical hint always available without blocking learning
            _lessonState.update { it.copy(showHint = true) }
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

        viewModelScope.launch {
            _lessonState.update { it.copy(evaluatingOpenAnswer = true, error = null) }
            try {
                val grade = aiRepository.evaluateOpenAnswer(
                    topicTitle = lesson.topicTitle,
                    questionPrompt = activity.prompt,
                    expectedCriteria = activity.correctAnswer,
                    studentAnswer = studentAnswer,
                    profile = profile
                )
                _lessonState.update {
                    it.copy(evaluatingOpenAnswer = false, latestOpenGrade = grade)
                }
            } catch (e: TimeoutCancellationException) {
                _lessonState.update {
                    it.copy(evaluatingOpenAnswer = false, error = "La evaluación tardó demasiado. Intenta enviar de nuevo.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Open answer eval failed", e)
                _lessonState.update {
                    it.copy(evaluatingOpenAnswer = false, error = e.localizedMessage ?: "No pudimos evaluar tu respuesta.")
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
                weakConcepts = nextWeak
            )
        }
    }

    private fun finishLessonAndRecord(
        lesson: com.example.data.model.GeneratedLesson,
        correctCount: Int,
        earnedPoints: Double,
        weakConcepts: List<String>
    ) {
        val data = currentData() ?: return
        val profile = data.profile ?: return
        val topic = data.topics.firstOrNull { it.id == lesson.topicId }
        val total = lesson.activities.size.coerceAtLeast(1)
        val gradeColombian = ((earnedPoints / total.toDouble()) * 5.0).coerceIn(0.0, 5.0)

        viewModelScope.launch {
            _lessonState.update { it.copy(loading = true) }

            // Check adaptive profile evolution using real evaluation history
            val evolution = aiRepository.evaluateAdaptiveProfileEvolution(
                profile = profile,
                recentEvaluations = data.evaluations
            )

            val aiFeedback = when {
                gradeColombian >= 4.5 -> "¡Dominio sobresaliente en ${lesson.lessonTitle}! Aplicaste los conceptos con gran claridad."
                gradeColombian >= profile.passingGrade -> "¡Muy bien! Comprendiste los puntos clave de ${lesson.lessonTitle}."
                else -> "Buen esfuerzo. Repasemos los detalles clave con nuevos ejemplos para afianzarlo."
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
                evolvedNotice = evolution?.takeIf { it.evolved }?.noticeMessage,
                evolvedPrimaryApproach = evolution?.takeIf { it.evolved }?.newPrimaryApproach,
                updatedApproachScores = evolution?.updatedScores
            )

            if (res.isSuccess) {
                if (lesson.evaluationType == EvaluationType.EXAMEN_SORPRESA) {
                    _surpriseDismissed.value = true
                }
                _lessonState.update {
                    it.copy(
                        loading = false,
                        correctCount = correctCount,
                        outcome = res.getOrNull()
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

    fun clearLessonSession() {
        _lessonState.value = LessonSessionUiState()
    }

    // --- ADAPTIVE MINIGAMES ---

    fun startAdaptiveMinigame(topic: LearningTopic) {
        val data = currentData() ?: return
        val profile = data.profile ?: return
        _minigameState.value = MinigameUiState(loading = true)

        viewModelScope.launch {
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
                    weakConcepts = emptyList()
                )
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

    fun clearMinigame() {
        _minigameState.value = MinigameUiState()
    }

    // --- VIRTUAL PET WORLD & SHOP ---

    fun careForPet(action: String, consumeItem: InventoryItem? = null) {
        val data = currentData() ?: return
        val profile = data.profile ?: return
        val pet = data.pet ?: return
        viewModelScope.launch {
            val res = repository.performPetCareAction(profile, pet, action, null, consumeItem)
            _snackbarMessage.value = res.getOrNull() ?: res.exceptionOrNull()?.localizedMessage
        }
    }

    fun askPetToTalk(contextHint: String) {
        val data = currentData() ?: return
        val profile = data.profile ?: return
        val pet = data.pet ?: return
        viewModelScope.launch {
            _petDialogueLoading.value = true
            try {
                val line = aiRepository.generatePetDialogue(profile, pet, data.topics, contextHint)
                repository.updatePetDialogue(line)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Pet dialogue failed", e)
                _snackbarMessage.value = "No pudimos escuchar a ${pet.name} ahora. Intenta de nuevo."
            } finally {
                _petDialogueLoading.value = false
            }
        }
    }

    fun buyShopItem(item: ShopItem) {
        val data = currentData() ?: return
        val profile = data.profile ?: return
        viewModelScope.launch {
            val res = repository.purchaseShopItem(profile, data.pet, item, data.inventory)
            _snackbarMessage.value = res.getOrNull() ?: res.exceptionOrNull()?.localizedMessage
        }
    }

    fun equipItem(item: InventoryItem) {
        val pet = currentData()?.pet ?: return
        viewModelScope.launch {
            val res = repository.equipInventoryItem(pet, item)
            _snackbarMessage.value = res.getOrNull() ?: res.exceptionOrNull()?.localizedMessage
        }
    }

    // --- AI TUTOR STREAMING CHAT ---

    fun setTutorTopicContext(topicTitle: String) {
        _tutorState.update { it.copy(selectedTopicContext = topicTitle) }
    }

    fun sendTutorMessage(question: String) {
        val trimmed = question.trim()
        if (trimmed.isBlank()) return
        val data = currentData() ?: return
        val profile = data.profile ?: return
        val topicCtx = _tutorState.value.selectedTopicContext

        viewModelScope.launch {
            _tutorState.update { it.copy(streaming = true, streamingReply = "", error = null) }
            repository.saveTutorMessage("user", trimmed, topicCtx, profileForMission = profile)

            val accumulated = StringBuilder()
            try {
                aiRepository.streamTutorResponse(
                    profile = profile,
                    topics = data.topics,
                    evaluations = data.evaluations,
                    history = data.tutorMessages,
                    userQuestion = trimmed,
                    topicContext = topicCtx
                ).collect { chunk ->
                    accumulated.append(chunk)
                    _tutorState.update { it.copy(streamingReply = accumulated.toString()) }
                }
                val finalReply = accumulated.toString().trim()
                if (finalReply.isNotBlank()) {
                    repository.saveTutorMessage("model", finalReply, topicCtx)
                    _tutorState.update { it.copy(streaming = false, streamingReply = "") }
                } else {
                    _tutorState.update {
                        it.copy(streaming = false, error = "El Tutor IA devolvió una respuesta vacía.")
                    }
                }
            } catch (e: TimeoutCancellationException) {
                _tutorState.update {
                    it.copy(streaming = false, error = "El Tutor IA tardó demasiado en responder. Intenta de nuevo.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Tutor streaming failed", e)
                _tutorState.update {
                    it.copy(streaming = false, error = e.localizedMessage ?: "Error al conectar con el Tutor IA.")
                }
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
            val res = repository.updateProfileSettings(nickname, grade, dailyGoal, passingGrade)
            _snackbarMessage.value = if (res.isSuccess) {
                "Preferencias guardadas"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "No pudimos guardar los cambios."
            }
        }
    }
}

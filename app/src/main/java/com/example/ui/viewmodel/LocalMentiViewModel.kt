package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.KianiEducationRepository
import com.example.data.model.*
import com.example.data.repository.LocalDiagnosticQuestions
import com.example.domain.pedagogy.DynamicDiagnosticController
import com.example.domain.pedagogy.LocalLearningRecommendation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Installation-scoped learning. Never constructs Firebase or a remote AI provider. */
class LocalMentiViewModel(private val repository: KianiEducationRepository) : ViewModel() {
    private val controller = DynamicDiagnosticController()
    private val _dashboard = MutableStateFlow<DashboardData?>(null)
    val dashboard = _dashboard.asStateFlow()
    private val _busy = MutableStateFlow(true)
    val busy = _busy.asStateFlow()
    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()
    private val _diagnostic = MutableStateFlow(DiagnosticUiState())
    val diagnostic = _diagnostic.asStateFlow()
    private val _retaking = MutableStateFlow(false)
    val retaking = _retaking.asStateFlow()
    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()
    private var accountId: String? = null
    private val excluded = mutableListOf<String>()

    init { viewModelScope.launch {
        try { accountId = repository.activeAccount(); refresh() }
        catch (e: CancellationException) { throw e }
        catch (_: Exception) { _error.value = "No se pudo abrir el perfil guardado. Reintenta." }
        finally { _busy.value = false }
    } }

    private suspend fun refresh() {
        val id = accountId ?: return
        val (profile, pet) = repository.dashboard(id)
        _dashboard.value = DashboardData(profile = profile, pet = pet)
    }

    fun retryOpen() = work {
        accountId = repository.activeAccount()
        refresh()
    }

    fun register(nickname: String, grade: String) = work {
        EducationLevels.requireValid(grade)
        accountId = repository.register(nickname, grade)
        refresh()
    }

    private fun work(block: suspend () -> Unit) {
        if (!_busy.compareAndSet(false, true)) return
        _error.value = null
        viewModelScope.launch {
            try { block() }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { _error.value = "No se pudo guardar o leer el progreso local. Reintenta." }
            finally { _busy.value = false }
        }
    }

    fun startDiagnostic() {
        val state = _diagnostic.value
        if (state.loading || state.analyzing || state.currentQuestion != null || state.completedAnalysis != null) return
        val id = accountId ?: return
        diagnosticWork {
            val answers = repository.loadAnswers(id)
            require(answers.all(LocalDiagnosticQuestions::containsAnswer))
            next(answers)
        }
    }

    fun retake() {
        val id = accountId ?: return
        if (_busy.value || _diagnostic.value.loading || _diagnostic.value.analyzing) return
        _diagnostic.value = DiagnosticUiState()
        _retaking.value = true
        excluded.clear()
        diagnosticWork { repository.saveAnswers(id, emptyList()); next(emptyList()) }
    }

    fun submit(option: DiagnosticOption) {
        val state = _diagnostic.value
        if (state.loading || state.analyzing || state.completedAnalysis != null) return
        val question = state.currentQuestion ?: return
        val actual = question.options.firstOrNull { it == option } ?: return
        val record = DiagnosticAnswerRecord(question.stepIndex, question.categoryLabel, question.questionText,
            actual.text, actual.approachTag, actual.correctForMiniTask)
        if (!LocalDiagnosticQuestions.containsAnswer(record)) return
        val answers = controller.appendAnswerSafely(state.answers, record) ?: return
        val id = accountId ?: return
        diagnosticWork {
            repository.saveAnswers(id, answers)
            excluded.clear()
            next(answers)
        }
    }

    fun retryDiagnostic() {
        val state = _diagnostic.value
        if (state.loading || state.analyzing) return
        val id = accountId ?: return
        if (state.error == null) state.currentQuestion?.let { excluded.add(it.questionText) }
        diagnosticWork { next(repository.loadAnswers(id)) }
    }

    private fun diagnosticWork(block: suspend () -> Unit) {
        _diagnostic.value = _diagnostic.value.copy(loading = true, error = null)
        viewModelScope.launch {
            try { block() }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) {
                _diagnostic.value = _diagnostic.value.copy(loading = false, analyzing = false,
                    error = "No se pudo continuar el diagnóstico local. Reintenta.")
            }
        }
    }

    private suspend fun next(answers: List<DiagnosticAnswerRecord>) {
        val id = requireNotNull(accountId)
        val profile = requireNotNull(_dashboard.value?.profile)
        val decision = controller.evaluateNextStep(answers)
        if (decision.shouldFinalize) {
            _diagnostic.value = DiagnosticUiState(active = true, analyzing = true, answers = answers)
            val analysis = LocalLearningRecommendation.analyze(answers)
            repository.saveDiagnostic(id, analysis)
            refresh()
            _diagnostic.value = DiagnosticUiState(completedAnalysis = analysis, answers = answers)
            _retaking.value = false
        } else {
            val question = LocalDiagnosticQuestions.select(0, profile.grade, decision, answers, excluded)
                ?: LocalDiagnosticQuestions.select(0, profile.grade, decision, answers, emptyList())
                ?: error("No local question")
            _diagnostic.value = DiagnosticUiState(active = true, currentQuestion = question,
                answers = answers, latestInsight = question.liveInsightBanner,
                adaptiveConfidencePercent = decision.confidencePercent)
        }
    }

    fun hatch(name: String) = work { repository.hatch(requireNotNull(accountId), name); refresh() }
    fun care(action: String, item: InventoryItem?) {
        if (item != null) { remoteUnavailable(); return }
        work { _message.value = repository.care(requireNotNull(accountId), action); refresh() }
    }
    fun settings(nick: String, grade: String, goal: Int, passing: Double) = work {
        repository.updateSettings(requireNotNull(accountId), nick, grade, goal, passing)
        refresh()
        _message.value = "Preferencias guardadas en este dispositivo."
    }
    fun remoteUnavailable() { _message.value = "Esta función necesita un servicio educativo autorizado; no se enviaron datos ni se modificaron Koins." }
    fun clearMessage() { _message.value = null }
}

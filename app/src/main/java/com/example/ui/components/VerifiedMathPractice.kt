package com.example.ui.components

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.VirtualPet
import com.example.domain.pedagogy.ChoicePracticeExercise
import com.example.domain.pedagogy.safeNumericDraft
import com.example.domain.pedagogy.LinearEquationExercise
import com.example.domain.pedagogy.KaleMediaMode
import com.example.domain.pedagogy.reviewFormat
import com.example.domain.pedagogy.promptsRecall
import com.example.domain.pedagogy.KaleMediaPlanner
import com.example.domain.pedagogy.KaleMethod
import com.example.domain.pedagogy.KaleNextAction
import com.example.domain.pedagogy.KalePracticeEvaluator
import com.example.domain.pedagogy.KalePaceChoice
import com.example.domain.pedagogy.KaleChallengeChoice
import com.example.domain.pedagogy.KaleSessionPolicy
import com.example.domain.pedagogy.KalePresentationChoice
import com.example.domain.pedagogy.KalePresentationPolicy
import com.example.domain.pedagogy.PracticeCourse
import com.example.domain.pedagogy.ReadingFocus
import com.example.domain.pedagogy.BudgetFocus
import com.example.domain.pedagogy.SavingsFocus
import com.example.domain.pedagogy.SafetyFocus
import com.example.domain.pedagogy.ProblemFocus
import com.example.domain.pedagogy.CitizenshipFocus
import com.example.domain.pedagogy.FirstAidFocus
import com.example.domain.pedagogy.WaterFocus
import com.example.domain.pedagogy.ReviewedOpenResponse
import com.example.domain.pedagogy.narration
import com.example.domain.pedagogy.PracticeNarration
import com.example.domain.pedagogy.relatedFinancePractice
import com.example.domain.pedagogy.everydayCase
import com.example.domain.pedagogy.forPracticeSpeech
import com.example.domain.pedagogy.MathAnswer
import com.example.domain.pedagogy.MathReview
import com.example.domain.pedagogy.AssessmentView
import com.example.domain.pedagogy.MochiAssessment
import com.example.domain.pedagogy.PedagogicalStrategy
import com.example.domain.pedagogy.PercentageExercise
import com.example.domain.pedagogy.VerifiedMathTutor
import com.example.domain.pedagogy.PracticeSchedule
import com.example.domain.pedagogy.PracticeEntry
import java.util.UUID

@Composable
internal fun VerifiedMathPractice(
    profileId: String,
    recommendedStrategy: PedagogicalStrategy,
    pet: VirtualPet?,
    onExit: () -> Unit,
    course: PracticeCourse = PracticeCourse.PERCENTAGE,
    onOpenManga: (() -> Unit)? = null,
    recommendationNotice: String? = null,
    retryGuidance: String? = null,
    recovered: Boolean = false,
    preferredMedia: KaleMediaMode? = null,
    practiceGame: MochiArcade.Game? = null,
    entry: PracticeEntry = PracticeEntry.PRACTICE,
    onRelatedPractice: ((PracticeCourse) -> Unit)? = null,
    readDay: () -> Long = PracticeSchedule::today,
    gameForResult: ((List<Int>) -> MochiArcade.Game?)? = null,
    sharedSpeed: androidx.compose.runtime.MutableState<Float>? = null,
    latestVerifiedId: String? = null,
    pinnedReview: Boolean = false,
    onRecordEvidence: (suspend (PracticeCourse, KaleMethod, Int, Int, String) -> Result<Unit>)? = null
) {
    androidx.compose.runtime.key(profileId) {
        val narrationSpeed = sharedSpeed ?: rememberSaveable { mutableStateOf(.95f) }
        androidx.compose.runtime.key(course.id) {
            PracticeContent(profileId, recommendedStrategy, pet, onExit, course, onOpenManga,
                recommendationNotice, retryGuidance, recovered, preferredMedia, gameForResult ?: { practiceGame },
                entry, onRelatedPractice, readDay, narrationSpeed, latestVerifiedId, pinnedReview, onRecordEvidence)
        }
    }
}

@Composable
private fun PracticeContent(
    profileId: String,
    recommendedStrategy: PedagogicalStrategy,
    pet: VirtualPet?,
    onExit: () -> Unit,
    course: PracticeCourse,
    onOpenManga: (() -> Unit)?,
    recommendationNotice: String?,
    retryGuidance: String?,
    recovered: Boolean,
    preferredMedia: KaleMediaMode?,
    gameForResult: (List<Int>) -> MochiArcade.Game?,
    entry: PracticeEntry,
    onRelatedPractice: ((PracticeCourse) -> Unit)?,
    readDay: () -> Long,
    narrationSpeed: androidx.compose.runtime.MutableState<Float>,
    latestVerifiedId: String?,
    pinnedReview: Boolean,
    onRecordEvidence: (suspend (PracticeCourse, KaleMethod, Int, Int, String) -> Result<Unit>)?
) {
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val preferences = remember(context) { context.getSharedPreferences(PracticeSchedule.PREFERENCES, Context.MODE_PRIVATE) }
    val today = currentReviewDay(readDay = readDay)
    val scope = course.progressScope(profileId)
    val dueKey = PracticeSchedule.dueKey(course, profileId)
    val levelKey = "$scope:level"
    val focusKey = "$scope:reading_focus"
    var readingFocus by remember(scope) {
        val savedFocus = if (course == PracticeCourse.READING) preferences.all[focusKey] else null
        mutableStateOf(ReadingFocus.entries.firstOrNull { it.name == savedFocus })
    }
    val budgetKey = "$scope:budget_focus"
    var budgetFocus by remember(scope) {
        val saved = if (course == PracticeCourse.BUDGET) preferences.all[budgetKey] else null
        mutableStateOf(BudgetFocus.entries.firstOrNull { it.name == saved })
    }
    val savingsKey = "$scope:savings_focus"
    var savingsFocus by remember(scope) {
        val saved = if (course == PracticeCourse.SAVINGS) preferences.all[savingsKey] else null
        mutableStateOf(SavingsFocus.entries.firstOrNull { it.name == saved })
    }
    val safetyKey = "$scope:safety_focus"
    var safetyFocus by remember(scope) {
        val saved = if (course == PracticeCourse.DIGITAL_SAFETY) preferences.all[safetyKey] else null
        mutableStateOf(SafetyFocus.entries.firstOrNull { it.name == saved })
    }
    val problemKey = "$scope:problem_focus"
    var problemFocus by remember(scope) {
        val saved = if (course == PracticeCourse.PROBLEM_SOLVING) preferences.all[problemKey] else null
        mutableStateOf(ProblemFocus.entries.firstOrNull { it.name == saved })
    }
    val citizenshipKey = "$scope:citizenship_focus"
    var citizenshipFocus by remember(scope) {
        val saved = if (course == PracticeCourse.CITIZENSHIP) preferences.all[citizenshipKey] else null
        mutableStateOf(CitizenshipFocus.entries.firstOrNull { it.name == saved })
    }
    val firstAidKey = "$scope:first_aid_focus"
    var firstAidFocus by remember(scope) {
        val saved = if (course == PracticeCourse.FIRST_AID) preferences.all[firstAidKey] else null
        mutableStateOf(FirstAidFocus.entries.firstOrNull { it.name == saved })
    }
    val waterKey = "$scope:water_focus"
    var waterFocus by remember(scope) {
        val saved = if (course == PracticeCourse.WATER) preferences.all[waterKey] else null
        mutableStateOf(WaterFocus.entries.firstOrNull { it.name == saved })
    }
    var attemptFocus by rememberSaveable(scope) { mutableStateOf<String?>(null) }
    val completedKey = "$scope:completed"
    val nextMethodKey = KalePracticeEvaluator.suggestionKey(course, profileId)
    var nextMethod by remember(scope) { mutableStateOf(preferences.all[nextMethodKey] as? String) }
    val lastMethodKey = "$scope:last_method"
    var lastMethod by remember(scope) { mutableStateOf(preferences.getString(lastMethodKey, null)) }
    val bestKey = "$scope:best"
    var completed by rememberSaveable(scope) { mutableIntStateOf(preferences.getInt(completedKey, 0)) }
    var dueDay by rememberSaveable(scope) { mutableStateOf(PracticeSchedule.day(preferences.all[dueKey])) }
    var reviewLevel by rememberSaveable(scope) { mutableIntStateOf(PracticeSchedule.level(preferences.all[levelKey])) }
    var sessionReviewLevel by rememberSaveable(scope) { mutableStateOf<Int?>(null) }
    var strategyKey by rememberSaveable(scope) { mutableStateOf(recommendedStrategy.key) }
    val hasManga = onOpenManga != null
    var methodChosenByLearner by rememberSaveable(scope) { mutableStateOf(false) }
    var methodKey by rememberSaveable(scope) {
        mutableStateOf(KaleMethod.fromStrategy(recommendedStrategy, course, hasManga).key)
    }
    val method = KaleMethod.entries.firstOrNull { it.key == methodKey && it.available(course, hasManga) }
        ?: KaleMethod.fromStrategy(recommendedStrategy, course, hasManga)
    val suggestion = preferredMedia.takeUnless { methodChosenByLearner }
    val mediaPlan = remember(course, method, hasManga, suggestion) {
        KaleMediaPlanner.plan(course, method, hasManga, suggestion)
    }
    // Scratch text is never persisted, logged, graded or sent anywhere.
    var draft by remember(scope, method.key) { mutableStateOf("") }
    var stage by rememberSaveable(scope) { mutableIntStateOf(0) }
    LaunchedEffect(recommendedStrategy.key, scope, hasManga, stage, methodChosenByLearner) {
        // A restored automatic choice must follow newer verified evidence. An explicit
        // learner choice wins, and an active attempt never changes method mid-answer.
        if (stage == 0 && !methodChosenByLearner) {
            strategyKey = recommendedStrategy.key
            methodKey = KaleMethod.fromStrategy(recommendedStrategy, course, hasManga).key
        }
    }
    var paused by rememberSaveable(scope) { mutableStateOf(false) }
    var firstCorrect by rememberSaveable(scope) { mutableStateOf(false) }
    var secondCorrect by rememberSaveable(scope) { mutableStateOf(false) }
    var openCorrect by rememberSaveable(scope) { mutableStateOf(false) }

    var resultName by rememberSaveable(scope) { mutableStateOf<String?>(null) }
    var attemptId by rememberSaveable(scope) { mutableStateOf("") }
    val retryScope = rememberCoroutineScope()
    var discountStage by rememberSaveable(scope, attemptId) { mutableIntStateOf(0) }
    var currentGuidance by rememberSaveable(scope) { mutableStateOf<String?>(null) }
    var retryPrompt by rememberSaveable(scope) { mutableStateOf<String?>(null) }
    var retryExplanation by rememberSaveable(scope) { mutableStateOf<String?>(null) }
    var previousResult by rememberSaveable(scope) { mutableStateOf<String?>(null) }
    var reviewedStages by rememberSaveable(scope, attemptId) { mutableStateOf(arrayListOf<Int>()) }
    var evidenceStatus by rememberSaveable(scope) { mutableStateOf("idle") }
    var showExample by rememberSaveable(scope) { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    val strategy = PedagogicalStrategy.fromKey(strategyKey)
    val presentationKey = "$scope:presentation"
    var presentationChoiceKey by rememberSaveable(scope) {
        mutableStateOf(preferences.getString(presentationKey, null) ?: KalePresentationChoice.AUTO.key)
    }
    var presentationMenuOpen by remember { mutableStateOf(false) }
    val presentationChoice = KalePresentationChoice.fromKey(presentationChoiceKey)
    val presentationPlan = remember(strategy, presentationChoice) {
        KalePresentationPolicy.plan(strategy, presentationChoice)
    }
    val paceKey = "$scope:pace"
    val challengeKey = "$scope:challenge"
    var paceChoiceKey by rememberSaveable(scope) {
        mutableStateOf(preferences.getString(paceKey, null) ?: KalePaceChoice.AUTO.key)
    }
    var challengeChoiceKey by rememberSaveable(scope) {
        mutableStateOf(preferences.getString(challengeKey, null) ?: KaleChallengeChoice.AUTO.key)
    }
    var paceMenuOpen by remember { mutableStateOf(false) }
    var challengeMenuOpen by remember { mutableStateOf(false) }
    val paceChoice = KalePaceChoice.fromKey(paceChoiceKey)
    val challengeChoice = KaleChallengeChoice.fromKey(challengeChoiceKey)
    val sessionPlan = remember(method, paceChoice, challengeChoice) {
        KaleSessionPolicy.plan(method, paceChoice, challengeChoice)
    }
    val sessionBestKey = sessionPlan.bestKey(scope)
    val sessionBest = remember(sessionBestKey, completed) {
        sessionPlan.previousBest(preferences.getInt(sessionBestKey, -1), preferences.getInt(bestKey, -1))
    }
    val opening = course.opening(strategy)
    val result = resultName?.let(MathAnswer::valueOf)
    val teacherCue = kaleTeacherCue(stage, sessionPlan.maxStage, result, paused)
    fun exerciseAt(number: Int) = when (number) {
        1 -> sessionPlan.first(course, sessionReviewLevel)
        2 -> sessionPlan.followUp(course, firstCorrect)
        else -> course.openResponse()
    }
    val exercise = exerciseAt(stage)
    // Free text must stay out of Android saved instance state.
    var answer by if (exercise is ReviewedOpenResponse) {
        remember(scope, stage) { mutableStateOf("") }
    } else {
        // Decimal keyboards still allow arbitrary clipboard text.
        fun safeDraft(value: String): String = when (exercise) {
            is ChoicePracticeExercise -> exercise.options.firstOrNull { it.id == value }?.id.orEmpty()
            else -> safeNumericDraft(value)
        }
        rememberSaveable(scope, stateSaver = Saver<String, String>(
            save = { safeDraft(it) }, restore = { safeDraft(it) }
        )) { mutableStateOf("") }
    }
    val practice = stage in 1..sessionPlan.maxStage
    fun sessionResults() = listOf(firstCorrect, secondCorrect, openCorrect).take(sessionPlan.maxStage)
    fun sessionScore() = sessionResults().count { it }
    val tooLong = exercise is ReviewedOpenResponse && answer.length > ReviewedOpenResponse.MAX_LENGTH
    val canCheck = !tooLong && !paused && practice && result != MathAnswer.CORRECT && result != MathAnswer.INCORRECT && answer.isNotBlank()
    val scroll = rememberScrollState()
    LaunchedEffect(stage) { scroll.scrollTo(0) }

    // Keep only the presence of a draft when Android recreates the practice.
    var hintIndex by rememberSaveable(scope, attemptId, stage) { mutableIntStateOf(-1) }
    var hadOpenDraft by rememberSaveable(scope, attemptId, stage) { mutableStateOf(false) }
    var privateAnswerCleared by rememberSaveable(scope, attemptId, stage) { mutableStateOf(false) }
    fun checkAnswer() {
        if (!canCheck) return
        val checked = exercise.evaluate(answer)
        hintIndex = if (exercise is ReviewedOpenResponse && checked == MathAnswer.INCORRECT)
            exercise.partialHintIndex(answer) else -1
        if (exercise is PercentageExercise && exercise.answeredWithDiscount(answer)) {
            discountStage = stage
        }
        if (course == PracticeCourse.READING && exercise is ReviewedOpenResponse) {
            attemptFocus = exercise.readingFocus(answer)?.name
        } else if (course == PracticeCourse.WATER && exercise is ReviewedOpenResponse) {
            attemptFocus = exercise.waterFocus(answer)?.name
        } else if (course == PracticeCourse.BUDGET && exercise is ReviewedOpenResponse) {
            attemptFocus = exercise.budgetFocus(answer)?.name
        } else if (course == PracticeCourse.SAVINGS && exercise is ReviewedOpenResponse) {
            attemptFocus = exercise.savingsFocus(answer)?.name
        } else if (course == PracticeCourse.DIGITAL_SAFETY && exercise is ReviewedOpenResponse) {
            attemptFocus = exercise.safetyFocus(answer)?.name
        } else if (course == PracticeCourse.PROBLEM_SOLVING && exercise is ReviewedOpenResponse) {
            attemptFocus = exercise.problemFocus(answer)?.name
        } else if (course == PracticeCourse.CITIZENSHIP && exercise is ReviewedOpenResponse) {
            attemptFocus = exercise.citizenshipFocus(answer)?.name
        } else if (course == PracticeCourse.FIRST_AID && exercise is ReviewedOpenResponse) {
            attemptFocus = exercise.firstAidFocus(answer)?.name
        }
        resultName = checked.name
        if (checked == MathAnswer.INVALID) {
            if (exercise is ReviewedOpenResponse && exercise.containsPrivateData(answer)) {
                answer = ""
                hadOpenDraft = false
                privateAnswerCleared = true
            }
            return
        }
        focus.clearFocus()
        when (stage) {
            1 -> firstCorrect = checked == MathAnswer.CORRECT
            2 -> secondCorrect = checked == MathAnswer.CORRECT
            3 -> openCorrect = checked == MathAnswer.CORRECT
        }
    }

    // A retry may be confirmed on another day. Keep the date of the actual practice.
    var completedDay by rememberSaveable(scope) { mutableStateOf(readDay()) }
    fun updateSchedule(currentScore: Int, edit: android.content.SharedPreferences.Editor) {
        val previous = dueDay.takeIf { it > 0L }?.let { MathReview(it, reviewLevel) }
        val review = PracticeSchedule.afterPractice(
            previous, sessionReviewLevel, completedDay, currentScore == sessionPlan.maxStage
        )
        if (review != null) {
            dueDay = review.dueDay
            reviewLevel = review.level
            edit.putLong(dueKey, dueDay).putInt(levelKey, reviewLevel)
        }
    }

    fun advancePractice() {
        if (paused || !practice || resultName !in listOf(MathAnswer.CORRECT.name, MathAnswer.INCORRECT.name)) return
        if (stage == sessionPlan.maxStage) {
            val currentScore = sessionScore()
            completed = (completed + 1).coerceAtMost(100_000)
            nextMethod = KalePracticeEvaluator.decide(currentScore, sessionPlan.maxStage, method).recommendedMethod.key
            lastMethod = method.key
            val edit = preferences.edit()
                .putString(nextMethodKey, nextMethod)
                .putString(lastMethodKey, method.key)
                .putInt(completedKey, completed)
                .putInt(sessionBestKey, maxOf(sessionBest ?: 0, currentScore))
                .putInt(bestKey, maxOf(preferences.getInt(bestKey, 0), currentScore))
            if (course == PracticeCourse.READING && sessionPlan.maxStage == 3) {
                readingFocus = ReadingFocus.entries.firstOrNull { it.name == attemptFocus }
                edit.putString(focusKey, readingFocus?.name)
            } else if (course == PracticeCourse.WATER && sessionPlan.maxStage == 3) {
                waterFocus = WaterFocus.entries.firstOrNull { it.name == attemptFocus }
                edit.putString(waterKey, waterFocus?.name)
            } else if (course == PracticeCourse.BUDGET && sessionPlan.maxStage == 3) {
                budgetFocus = BudgetFocus.entries.firstOrNull { it.name == attemptFocus }
                edit.putString(budgetKey, budgetFocus?.name)
            } else if (course == PracticeCourse.SAVINGS && sessionPlan.maxStage == 3) {
                savingsFocus = SavingsFocus.entries.firstOrNull { it.name == attemptFocus }
                edit.putString(savingsKey, savingsFocus?.name)
            } else if (course == PracticeCourse.DIGITAL_SAFETY && sessionPlan.maxStage == 3) {
                safetyFocus = SafetyFocus.entries.firstOrNull { it.name == attemptFocus }
                edit.putString(safetyKey, safetyFocus?.name)
            } else if (course == PracticeCourse.PROBLEM_SOLVING && sessionPlan.maxStage == 3) {
                problemFocus = ProblemFocus.entries.firstOrNull { it.name == attemptFocus }
                edit.putString(problemKey, problemFocus?.name)
            } else if (course == PracticeCourse.CITIZENSHIP && sessionPlan.maxStage == 3) {
                citizenshipFocus = CitizenshipFocus.entries.firstOrNull { it.name == attemptFocus }
                edit.putString(citizenshipKey, citizenshipFocus?.name)
            } else if (course == PracticeCourse.FIRST_AID && sessionPlan.maxStage == 3) {
                firstAidFocus = FirstAidFocus.entries.firstOrNull { it.name == attemptFocus }
                edit.putString(firstAidKey, firstAidFocus?.name)
            }
            completedDay = readDay()
            if (onRecordEvidence == null) updateSchedule(currentScore, edit)
            edit.apply()
        }
        answer = ""
        resultName = null
        stage++
    }

    val pendingSave = needsEvidenceConfirmation(stage, sessionPlan.maxStage, onRecordEvidence != null, evidenceStatus)
    var confirmExit by remember(scope, pendingSave) { mutableStateOf(false) }
    fun requestExit() {
        if (pendingSave) confirmExit = true else onExit()
    }
    BackHandler(enabled = !pendingSave, onBack = onExit)
    if (confirmExit) {
        AlertDialog(
            onDismissRequest = { confirmExit = false },
            title = { Text("¿Salir de la práctica?") },
            text = { Text("El guardado aún no se ha confirmado. Si sales ahora, el resultado podría perderse.") },
            confirmButton = {
                TextButton(onClick = { confirmExit = false }) { Text("Seguir aquí") }
            },
            dismissButton = {
                TextButton(onClick = { confirmExit = false; onExit() }) { Text("Salir de todos modos") }
            }
        )
    }

    val reviewLesson = remember(course) { course.optionalReview() }
    // Keep a paused game while the student consults the lesson for this attempt.
    val memory = androidx.compose.runtime.key(scope, attemptId) { rememberMemoryRun() }
    val reasoning = androidx.compose.runtime.key(scope, attemptId) { rememberReasoningGames() }
    val colorRun = androidx.compose.runtime.key(scope, attemptId) { rememberColorRun() }
    val expedition = androidx.compose.runtime.key(scope, attemptId) {
        rememberSaveable(saver = ExpeditionSession.saver) { ExpeditionSession() }
    }
    var reviewingLesson by rememberSaveable(scope) {
        mutableStateOf(stage == 0 && entry.opensReader(dueDay, today))
    }
    var assessmentView by rememberSaveable(scope, attemptId) { mutableStateOf(AssessmentView.SUMMARY) }
    val correctionsExpanded = assessmentView == AssessmentView.CORRECTIONS
    val reviewState = rememberSaveableStateHolder()
    var manualRecall by rememberSaveable(scope) { mutableStateOf(entry == PracticeEntry.TOPIC_REVIEW) }
    val recallBeforePractice = stage == 0 && (manualRecall || PracticeSchedule.isDue(dueDay, today))
    val recallFirst = recallBeforePractice ||
        (!presentationPlan.revealRuleInitially && (method.recallFirst || opening.recallFirst))
    val readerRecall = stage == 0 && (recallBeforePractice || (recallFirst && !showExample))
    val recallKey = if (recallBeforePractice) "$scope:scheduled:$dueDay" else "$scope:methodRecall"
    var readingWaterCycle by rememberSaveable(scope) {
        mutableStateOf(reviewingLesson && course == PracticeCourse.WATER && entry == PracticeEntry.WATER_CYCLE_REMINDER)
    }
    val waterLessonId = OpenMaicVerifiedWaterCycle.card.id
    val activeLessonId = when {
        readingWaterCycle && course == PracticeCourse.WATER -> waterLessonId
        reviewingLesson -> reviewLesson?.lessonId
        else -> null
    }
    if (activeLessonId != null && !pendingSave && !practice) {
        val closeReader = {
            readingWaterCycle = false
            reviewingLesson = false
        }
        val reviewDecision = if (stage > sessionPlan.maxStage) {
            MochiAssessment.summarize(sessionScore(), sessionPlan.maxStage, method).decision
        } else null
        val openingRecall = readerRecall && (!readingWaterCycle || recallBeforePractice)
        val recall = openingRecall || reviewDecision?.promptsRecall == true
        val reviewKey = if (openingRecall && readingWaterCycle) "$recallKey:$waterLessonId"
            else if (openingRecall) recallKey else "$scope:$activeLessonId" + if (recall) ":recall:$attemptId" else ""
        reviewState.SaveableStateProvider(reviewKey) {
            OfflineLessonReader(
                id = activeLessonId,
                recallFirst = recall,
                preferredMedia = mediaPlan.reviewFormat(reviewDecision, if (methodChosenByLearner) mediaPlan.primary else suggestion),
                narrationSpeed = narrationSpeed,
                onExit = closeReader,
                modifier = Modifier.fillMaxSize(),
                returnLabel = when {
                    reviewDecision != null -> "Volver al resultado"
                    readingWaterCycle -> "Volver a la práctica del agua"
                    else -> "Volver a ${course.title.lowercase()}"
                },
                onCompletedExit = {
                    reviewState.removeState(reviewKey)
                    closeReader()
                }
            )
        }
        return
    }

    Column(
        Modifier.fillMaxSize().imePadding().verticalScroll(scroll).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(presentationPlan.spacingDp.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = ::requestExit, modifier = Modifier.testTag("verified_math_exit")) { Text("Volver") }
            KaleTeacherAvatar(pet = pet, cue = teacherCue, revision = stage)
            if (!paused && stage <= sessionPlan.maxStage) {
                TextButton(onClick = { focus.clearFocus(); paused = true },
                    modifier = Modifier.testTag("kale_teacher_pause")) { Text("Pausa") }
            }
        }
        Text("${course.title} con Mochi", style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.semantics { heading() })
        if (stage == 0 && !methodChosenByLearner) {
            val reason = KaleMethod.fallbackReason(recommendedStrategy, course, hasManga)
            if (reason != null && method == KaleMethod.MICROAPRENDIZAJE) {
                Text("$reason Mochi propone Microaprendizaje para avanzar en pasos breves. Puedes elegir otro método.",
                    modifier = Modifier.testTag("kale_method_fallback").semantics { liveRegion = LiveRegionMode.Polite },
                    style = MaterialTheme.typography.bodySmall)
            } else recommendationNotice?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        }
        if (stage == 0 && !paused && recovered) {
            Text("En tu último intento acertaste todo. Prueba a explicar cómo lo resolviste sin mirar el ejemplo.",
                modifier = Modifier.testTag("mochi_recovered"))
            PracticeSchedule.notice(dueDay, today)?.let {
                Text(it, modifier = Modifier.testTag("mochi_recovered_review"))
            }
            RecoveryExplanation(course, narrationSpeed)
        }
        if (stage == 0 && !paused) (currentGuidance ?: retryGuidance)?.let {
            Text("Mochi Evaluador · $it", style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.testTag("mochi_retry_guidance"))
            // Identical scripts still belong to different learners.
            androidx.compose.runtime.key(scope) {
                val prompt = retryPrompt
                val explanation = retryExplanation
                if (prompt != null && explanation != null) {
                    RetryExample(scope, "math_retry", prompt, "procedimiento del reto", explanation, narrationSpeed)
                }
                waterFocus?.let { focus ->
                    RetryExample(scope, "water_retry", focus.prompt, "ejemplo del charco",
                        remember { OpenMaicVerifiedWaterCycle.lesson().example }, narrationSpeed)
                }
                budgetFocus?.let { focus ->
                    RetryExample(scope, "budget_retry", focus.prompt, "ejemplo de presupuesto", focus.example, narrationSpeed)
                }
                savingsFocus?.let { focus ->
                    RetryExample(scope, "savings_retry", focus.prompt, "ejemplo de ahorro", focus.example, narrationSpeed)
                }
                safetyFocus?.let { focus ->
                    RetryExample(scope, "safety_retry", focus.prompt, "ejemplo de seguridad", focus.example, narrationSpeed)
                }
                problemFocus?.let { focus ->
                    RetryExample(scope, "problem_retry", focus.prompt, "ejemplo de la biblioteca", focus.example, narrationSpeed)
                }
                citizenshipFocus?.let { focus ->
                    RetryExample(scope, "citizenship_retry", focus.prompt, "ejemplo de convivencia", focus.example, narrationSpeed)
                }
                firstAidFocus?.let { focus ->
                    RetryExample(scope, "first_aid_retry", focus.prompt, "ejemplo de primeros auxilios", focus.example, narrationSpeed)
                }
                if (course == PracticeCourse.READING) ReadingRetryExample(scope, it, narrationSpeed, readingFocus)
            }
        }
        Text(teacherCue.message, style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (teacherCue == KaleTeacherCue.PAUSED) {
            Button(onClick = { paused = false }, modifier = Modifier.fillMaxWidth().testTag("kale_teacher_resume")) {
                Text("Continuar práctica")
            }
        } else when {
            stage == 0 -> {
                Text("Práctica local · ${course.subject}")
                if (completed > 0) Text("Sesiones completadas: $completed")
                if (sessionBest != null) {
                    Text("Mejor resultado en este ritmo: $sessionBest de ${sessionPlan.maxStage}",
                        modifier = Modifier.testTag("verified_best_score"))
                }
                if (onOpenManga != null && KaleMediaMode.MANGA in mediaPlan.available) {
                    TextButton(onClick = onOpenManga) { Text("Leer El viaje de una gota") }
                }
                fun selectMethod(choice: KaleMethod) {
                    methodChosenByLearner = true
                    methodKey = choice.key
                    strategyKey = choice.strategy.key
                    showExample = false
                    menuOpen = false
                }
                val suggested = if (latestVerifiedId != null) null else
                    KalePracticeEvaluator.savedSuggestion(nextMethod, course, hasManga, method)
                if (suggested != null) {
                    KalePracticeEvaluator.reason(suggested)?.let { reason ->
                        Text(reason, modifier = Modifier.testTag("kale_next_method_reason"))
                    }
                    TextButton(onClick = { selectMethod(suggested) },
                        modifier = Modifier.testTag("kale_next_method")) {
                        Text("Seguir la recomendación de Mochi · ${suggested.label}")
                    }
                }
                KaleMethod.previous(lastMethod, course, hasManga)?.takeIf { it != method && it != suggested }?.let { previous ->
                    TextButton(onClick = { selectMethod(previous) },
                        modifier = Modifier.testTag("kale_previous_method")) {
                        Text("Usar método anterior · ${previous.label}")
                    }
                }
                Box {
                    TextButton(onClick = { menuOpen = true },
                        modifier = Modifier.testTag("kale_method_picker").semantics {
                            val source = if (methodChosenByLearner) "Método elegido por ti" else "Método automático"
                            stateDescription = "$source. Formato recomendado: ${mediaPlan.primary.label}"
                        }) { Text(method.label) }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        KaleMethod.entries.forEach { choice ->
                            val available = choice.available(course, hasManga)
                            DropdownMenuItem(
                                text = { Text(if (available) choice.label else "${choice.label} · recurso pendiente") },
                                enabled = available,
                                onClick = { selectMethod(choice) }
                            )
                        }
                    }
                }
                if (methodChosenByLearner) {
                    TextButton(
                        onClick = {
                            methodChosenByLearner = false
                            showExample = false
                        },
                        modifier = Modifier.testTag("kale_method_auto")
                    ) {
                        val automatic = KaleMethod.fromStrategy(recommendedStrategy, course, hasManga)
                        val format = KaleMediaPlanner.plan(course, automatic, hasManga, preferredMedia).primary
                        Text("Volver al método automático · ${automatic.label} · ${format.label}")
                    }
                }
                Box {
                    TextButton(
                        onClick = { presentationMenuOpen = true },
                        modifier = Modifier.testTag("kale_presentation_picker")
                    ) { Text("Presentación: ${presentationChoice.label}") }
                    DropdownMenu(
                        expanded = presentationMenuOpen,
                        onDismissRequest = { presentationMenuOpen = false }
                    ) {
                        KalePresentationChoice.entries.forEach { choice ->
                            DropdownMenuItem(
                                text = { Text(choice.label) },
                                onClick = {
                                    presentationChoiceKey = choice.key
                                    preferences.edit().putString(presentationKey, choice.key).apply()
                                    presentationMenuOpen = false
                                }
                            )
                        }
                    }
                }
                Text(
                    "Presentación activa: ${presentationPlan.mode.label}",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.testTag("kale_presentation_active")
                )
                Text(presentationPlan.description, style = MaterialTheme.typography.bodySmall)
                Column(
                    Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(Modifier.fillMaxWidth()) {
                        TextButton(
                            onClick = { paceMenuOpen = true },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                .testTag("kale_pace_picker")
                        ) { Text("Ritmo: ${paceChoice.label}") }
                        DropdownMenu(
                            expanded = paceMenuOpen,
                            onDismissRequest = { paceMenuOpen = false }
                        ) {
                            KalePaceChoice.entries.forEach { choice ->
                                DropdownMenuItem(
                                    text = { Text(choice.label) },
                                    onClick = {
                                        paceChoiceKey = choice.key
                                        preferences.edit().putString(paceKey, choice.key).apply()
                                        paceMenuOpen = false
                                    }
                                )
                            }
                        }
                    }
                    Box(Modifier.fillMaxWidth()) {
                        TextButton(
                            onClick = { challengeMenuOpen = true },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                .testTag("kale_challenge_picker")
                        ) { Text("Nivel: ${challengeChoice.label}") }
                        DropdownMenu(
                            expanded = challengeMenuOpen,
                            onDismissRequest = { challengeMenuOpen = false }
                        ) {
                            KaleChallengeChoice.entries.forEach { choice ->
                                DropdownMenuItem(
                                    text = { Text(choice.label) },
                                    onClick = {
                                        challengeChoiceKey = choice.key
                                        preferences.edit().putString(challengeKey, choice.key).apply()
                                        challengeMenuOpen = false
                                    }
                                )
                            }
                        }
                    }
                }
                Text(
                    "Sesión: ${sessionPlan.pace.label} · ${sessionPlan.maxStage} retos",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.testTag("kale_session_plan")
                )
                Text(sessionPlan.description, style = MaterialTheme.typography.bodySmall)
                Text(course.objective, style = MaterialTheme.typography.titleMedium)
                Text(
                    "Formato recomendado: ${mediaPlan.primary.label}",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.testTag("kale_media_recommendation")
                )
                Text(mediaPlan.reason, style = MaterialTheme.typography.bodySmall)
                Text(method.task(course), modifier = Modifier.testTag("kale_method_task"))
                val openingVoice = remember(scope, attemptId) { NarrationGroup() }
                if (method == KaleMethod.PROYECTOS && course == PracticeCourse.WATER) {
                    androidx.compose.runtime.key(scope, attemptId) { CondensationProject(narrationSpeed, openingVoice) }
                }
                if (method == KaleMethod.PROYECTOS && course == PracticeCourse.READING) {
                    androidx.compose.runtime.key(scope, attemptId) { ReadingNoticeCheck() }
                }
                if (method == KaleMethod.PROYECTOS && course == PracticeCourse.EQUATIONS) {
                    androidx.compose.runtime.key(scope, attemptId) { EquationBudgetCheck() }
                }
                if (method == KaleMethod.PROYECTOS && course == PracticeCourse.DIGITAL_SAFETY) {
                    androidx.compose.runtime.key(scope, attemptId) { SafetyNoticeProject(narrationSpeed, openingVoice) }
                } else if (method == KaleMethod.PROYECTOS && course == PracticeCourse.CITIZENSHIP) {
                    androidx.compose.runtime.key(scope, attemptId) { ClassroomAgreement(narrationSpeed, openingVoice) }
                } else if (method == KaleMethod.PROYECTOS && course == PracticeCourse.FIRST_AID) {
                    androidx.compose.runtime.key(scope, attemptId) { EmergencyNoticeProject(narrationSpeed, openingVoice) }
                } else if (method == KaleMethod.PROYECTOS && course == PracticeCourse.SAVINGS) {
                    androidx.compose.runtime.key(scope, attemptId) { SavingsProject(narrationSpeed, openingVoice) }
                } else if (method == KaleMethod.PROYECTOS && course == PracticeCourse.BUDGET) {
                    androidx.compose.runtime.key(scope, attemptId) { WeeklyBudgetProject(narrationSpeed, openingVoice) }
                } else if (method.draft) {
                    OutlinedTextField(value = draft, onValueChange = { draft = it.take(500) },
                        label = { Text("Borrador opcional") },
                        supportingText = { Text("No se guarda ni se califica. No incluyas información personal.") },
                        modifier = Modifier.fillMaxWidth().testTag("kale_method_draft")
                    )
                }
                if (!recovered || paused) PracticeSchedule.notice(dueDay, today)?.let { Text(it) }
                if (readerRecall && reviewLesson != null) {
                    TextButton(onClick = { reviewingLesson = true },
                        modifier = Modifier.testTag("kale_review_${reviewLesson.lessonId}")) {
                        Text("Recordar antes de ver el ejemplo · sin calificación")
                    }
                }
                if (showExample || !recallFirst) {
                    val includeExample = !method.splitExample || showExample
                    val label = when {
                        !mediaPlan.voiceFirst -> "Escuchar explicación"
                        mediaPlan.exampleFirst -> "Escuchar ejemplo y regla"
                        else -> "Escuchar antes de leer"
                    }
                    val speech = KalePracticeEvaluator.openingSpeech(
                        suggested, mediaPlan.explanation(course, includeExample), label
                    )
                    if (mediaPlan.voiceFirst && speech != null)
                        androidx.compose.runtime.key(scope) {
                            NarrationControl(
                                text = speech.text, speedState = narrationSpeed, label = speech.label,
                                alwaysOfferTranscript = true, group = openingVoice
                            )
                        }
                    if (mediaPlan.exampleFirst) {
                        Text(course.exampleExplanation, modifier = Modifier.testTag("kale_leading_example"))
                        Text(course.rule)
                    } else {
                        Text(course.rule)
                        if (includeExample) Text(course.exampleExplanation)
                        else TextButton(onClick = { showExample = true }) { Text("Ver ejemplo") }
                    }
                    if (!mediaPlan.voiceFirst && speech != null)
                        androidx.compose.runtime.key(scope) {
                            NarrationControl(text = speech.text, speedState = narrationSpeed, label = speech.label, group = openingVoice)
                        }
                    if (recallFirst) {
                        TextButton(onClick = { showExample = false },
                            modifier = Modifier.testTag("kale_hide_example")) {
                            Text("Ocultar regla y ejemplo para recordar sin ayuda")
                        }
                    }
                } else {
                    KalePracticeEvaluator.openingSpeech(suggested, null, "")?.let { speech ->
                        androidx.compose.runtime.key(scope) {
                            NarrationControl(text = speech.text, speedState = narrationSpeed, label = speech.label, group = openingVoice)
                        }
                    }
                    TextButton(onClick = { showExample = true },
                        modifier = Modifier.testTag("kale_reveal_example")) { Text("Ver regla y ejemplo") }
                }
                if (course == PracticeCourse.WATER) {
                    OutlinedButton(onClick = { readingWaterCycle = true },
                        modifier = Modifier.fillMaxWidth().testTag("kale_review_water_cycle")) {
                        Text("Explorar el ciclo del agua sin calificación")
                    }
                }
                if (reviewLesson != null && !readerRecall) {
                    Text(reviewLesson.introduction)
                    TextButton(onClick = { reviewingLesson = true },
                        modifier = Modifier.testTag("kale_review_${reviewLesson.lessonId}")) {
                        Text(reviewLesson.button)
                    }
                }
                Button(onClick = {
                    sessionReviewLevel = PracticeSchedule.startingLevel(dueDay, reviewLevel, readDay())
                    if (recallBeforePractice) {
                        reviewState.removeState(recallKey)
                        reviewState.removeState("$recallKey:$waterLessonId")
                    }
                    reviewState.removeState("$scope:methodRecall")
                    manualRecall = false
                    if (attemptId.isBlank()) attemptId = UUID.randomUUID().toString()
                    evidenceStatus = "idle"
                    stage = 1
                }, modifier = Modifier.fillMaxWidth().testTag("verified_math_start")) {
                    Text("Empezar práctica")
                }
            }
            practice -> {
                Text("Reto $stage de ${sessionPlan.maxStage}", style = MaterialTheme.typography.labelLarge)
                if (method == KaleMethod.GAMIFICACION) {
                    LinearProgressIndicator(
                        progress = { (stage - 1) / sessionPlan.maxStage.toFloat() },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (stage == 2 && !firstCorrect) Text(course.reinforcement)
                Text(exercise.prompt, style = MaterialTheme.typography.titleMedium)
                var showGuidance by rememberSaveable(scope, attemptId, stage) { mutableStateOf(false) }
                val canReview = result == MathAnswer.INCORRECT && KaleMediaMode.EXAMPLE in mediaPlan.available
                val guidance = if (canReview && showGuidance)
                    mediaPlan.explanation(course, includeExample = true) else null
                val speech = if (guidance == null) exercise.narration(result, hintIndex)
                    else PracticeNarration("Escuchar el repaso de Mochi Profesor", guidance.forPracticeSpeech())
                val clearedNotice = if (privateAnswerCleared && result == MathAnswer.INVALID)
                    "Borramos tu respuesta porque detectamos posibles datos personales. " else ""
                androidx.compose.runtime.key(scope, attemptId, stage) {
                    NarrationControl(
                        text = clearedNotice + speech.text, label = speech.label, speedState = narrationSpeed,
                        alwaysOfferTranscript = mediaPlan.voiceFirst || hintIndex >= 0
                    )
                }
                if (exercise is ChoicePracticeExercise) {
                    Column(Modifier.selectableGroup()) {
                        exercise.options.forEach { option ->
                            Row(
                                Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(
                                    selected = answer == option.id,
                                    enabled = result != MathAnswer.CORRECT && result != MathAnswer.INCORRECT,
                                    role = Role.RadioButton,
                                    onClick = { answer = option.id }
                                ).testTag("verified_choice_${option.id}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                RadioButton(selected = answer == option.id, onClick = null)
                                Text(option.text)
                            }
                        }
                    }
                } else if (exercise is ReviewedOpenResponse) {
                    if (course == PracticeCourse.READING) {
                        Text("Compara las dos ideas. ¿Qué puedes justificar con lo que leíste y qué estarías dando por hecho?",
                            modifier = Modifier.testTag("reading_transfer_guide"))
                    }
                    if (hadOpenDraft && answer.isEmpty()) {
                        val evaluated = result == MathAnswer.CORRECT || result == MathAnswer.INCORRECT
                        Text(if (evaluated) "Por privacidad, no se conservó el texto. Tu respuesta ya está evaluada. Puedes continuar."
                            else "Por privacidad, no se conservó el borrador. Escribe tu respuesta de nuevo.",
                            modifier = Modifier.testTag("open_privacy_notice")
                                .semantics { liveRegion = LiveRegionMode.Polite })
                    }
                    OutlinedTextField(value = answer, onValueChange = {
                        hadOpenDraft = it.isNotEmpty()
                        privateAnswerCleared = false
                        answer = it
                        if (result == MathAnswer.INVALID) resultName = null
                    }, label = { Text("Explica con tus palabras") },
                        supportingText = {
                            val count = "${answer.length}/${ReviewedOpenResponse.MAX_LENGTH}"
                            if (tooLong) {
                                Text("$count · Acorta la respuesta para comprobarla.",
                                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                            } else {
                                Text("$count · Evita nombres, correos y teléfonos. Si se detectan datos sensibles al comprobar, se borrará el texto.")
                            }
                        },
                        maxLines = 6,
                        readOnly = result == MathAnswer.CORRECT || result == MathAnswer.INCORRECT,
                        isError = tooLong || result == MathAnswer.INVALID,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { checkAnswer() }),
                        modifier = Modifier.fillMaxWidth().testTag("verified_open_answer")
                    )
                } else OutlinedTextField(value = answer, onValueChange = {
                    answer = it.take(12)
                    if (result == MathAnswer.INVALID) resultName = null
                }, label = { Text("Respuesta numérica") }, singleLine = true,
                    readOnly = result == MathAnswer.CORRECT || result == MathAnswer.INCORRECT,
                    isError = result == MathAnswer.INVALID,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { checkAnswer() }),
                    modifier = Modifier.fillMaxWidth().testTag("verified_math_answer")
                )
                if (exercise is LinearEquationExercise &&
                    result != MathAnswer.CORRECT && result != MathAnswer.INCORRECT
                ) {
                    EquationSignButton(answer, maxLength = 12) {
                        answer = it
                        resultName = null
                    }
                }
                if (result == MathAnswer.INVALID) {
                    if (exercise is ReviewedOpenResponse) {
                        Text(clearedNotice + exercise.correctionHint, color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                    } else NumericFormatHint(answer)
                }
                if (result == MathAnswer.INCORRECT || result == MathAnswer.CORRECT) {
                    Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
                        Text("Reto $stage de ${sessionPlan.maxStage} · Aciertos hasta ahora: ${sessionScore()}",
                            modifier = Modifier.testTag("kale_checked_progress"),
                            style = MaterialTheme.typography.bodyMedium)
                        Text(if (result == MathAnswer.CORRECT) "Respuesta correcta" else "Respuesta incorrecta",
                            style = MaterialTheme.typography.titleMedium)
                        if (result == MathAnswer.INCORRECT && exercise is ReviewedOpenResponse) {
                            exercise.hintAt(hintIndex)?.let { Text(it, modifier = Modifier.testTag("open_partial_hint")) }
                        }
                        Text(exercise.explanation)
                    }
                    if (canReview) {
                        TextButton(
                            onClick = {
                                showGuidance = !showGuidance
                                if (showGuidance && stage !in reviewedStages) {
                                    reviewedStages = ArrayList(reviewedStages).apply { add(stage) }
                                }
                            },
                            modifier = Modifier.testTag("mochi_guidance_toggle")
                        ) {
                            Text(if (showGuidance) "Cerrar repaso" else "Repasar con Mochi Profesor")
                        }
                        if (guidance != null) {
                            Text(guidance, modifier = Modifier.testTag("mochi_guidance")
                                .semantics { liveRegion = LiveRegionMode.Polite })
                        }
                    }
                    Button(onClick = ::advancePractice, modifier = Modifier.fillMaxWidth().testTag("verified_math_next")) {
                        Text("Continuar")
                    }
                } else {
                    Button(onClick = ::checkAnswer, enabled = canCheck,
                        modifier = Modifier.fillMaxWidth().testTag("verified_math_check")) {
                        Text("Comprobar")
                    }
                }
            }
            else -> {
                BackHandler(enabled = pendingSave) { confirmExit = true }
                val score = sessionScore()
                val assessment = MochiAssessment.summarize(score, sessionPlan.maxStage, method)
                val decision = assessment.decision
                val reinforcement = if (decision.action != KaleNextAction.ADVANCE)
                    KaleMediaPlanner.plan(course, decision.recommendedMethod, hasManga, suggestion)
                else null
                val explanation = reinforcement?.takeIf {
                    assessmentView == AssessmentView.EXAMPLE && KaleMediaMode.EXAMPLE in it.available
                }?.explanation(course, includeExample = true)
                val saveLock = remember(scope, attemptId) { kotlinx.coroutines.sync.Mutex() }
                suspend fun storeAttempt(id: String) {
                    val recorder = onRecordEvidence ?: return
                    if (attemptId != id || evidenceStatus == "saved" || !saveLock.tryLock()) return
                    try {
                        val status = saveKaleEvidence {
                            recorder(course, method, score, sessionPlan.maxStage, id)
                        }
                        if (attemptId == id) {
                            if (status == "saved") {
                                val edit = preferences.edit()
                                updateSchedule(score, edit)
                                edit.apply()
                            }
                            evidenceStatus = status
                        }
                    } finally {
                        saveLock.unlock()
                    }
                }
                LaunchedEffect(scope, stage, attemptId, onRecordEvidence != null) {
                    if (onRecordEvidence != null && attemptId.isNotBlank() && evidenceStatus != "saved") {
                        evidenceStatus = "saving"
                        storeAttempt(attemptId)
                    }
                }
                Text(
                    "Mochi Evaluador",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.semantics { heading() }.testTag("mochi_evaluator")
                )
                Text(
                    "Resultado tradicional: ${assessment.percent}% " +
                        "(${assessment.correct} de ${assessment.total}) · ${assessment.traditionalBand.label}",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.testTag("kale_traditional_result")
                )
                previousResult?.let {
                    Text(it, modifier = Modifier.testTag("kale_previous_result"))
                }
                val missed = assessment.missedStages(sessionResults())
                val resultVoice = remember(scope, attemptId) { NarrationGroup() }
                val practiceGame = gameForResult(missed)
                if (missed.isNotEmpty()) {
                    TextButton(
                        onClick = {
                            assessmentView = assessmentView.toggle(AssessmentView.CORRECTIONS)
                        },
                        modifier = Modifier.testTag("kale_toggle_corrections")
                    ) { Text(if (correctionsExpanded) "Ocultar correcciones" else "Revisar mis errores") }
                    if (correctionsExpanded) for (number in missed) {
                        val item = exerciseAt(number)
                        if (number in reviewedStages) {
                            Text("Reto $number · ${assessment.reviewPrompt}",
                                modifier = Modifier.testTag("mochi_reviewed_$number"))
                        }
                        Text(
                            "Reto $number · ${item.prompt}\n${item.explanation}",
                            modifier = Modifier.testTag("kale_correction_$number")
                        )
                    }
                }
                if (reinforcement != null && course == PracticeCourse.WATER) {
                    TextButton(
                        enabled = !pendingSave,
                        onClick = { readingWaterCycle = true },
                        modifier = Modifier.testTag("kale_result_review_water_cycle")
                    ) { Text("Repasar el ciclo del agua sin cambiar la nota") }
                }
                if (reinforcement != null && reviewLesson != null) {
                    TextButton(
                        enabled = !pendingSave,
                        onClick = { reviewingLesson = true },
                        modifier = Modifier.testTag("kale_result_review_${reviewLesson.lessonId}")
                    ) { Text(reviewLesson.button) }
                }
                if (onOpenManga != null && reinforcement != null && KaleMediaMode.MANGA in reinforcement.available) {
                    TextButton(
                        enabled = !pendingSave,
                        onClick = onOpenManga,
                        modifier = Modifier.testTag("kale_review_manga")
                    ) { Text("Repasar con el manga El viaje de una gota") }
                }
                if (reinforcement != null && KaleMediaMode.EXAMPLE in reinforcement.available) {
                    TextButton(onClick = {
                        assessmentView = assessmentView.toggle(AssessmentView.EXAMPLE)
                    },
                        modifier = Modifier.testTag("kale_review_example_toggle")) {
                        Text(if (explanation != null) "Volver al resultado" else "Repasar con un ejemplo")
                    }
                    if (explanation != null) {
                        Text(explanation, modifier = Modifier.testTag("kale_review_example"))
                    }
                }
                val scenario = course.everydayCase()
                val solution = scenario?.takeIf { assessmentView == AssessmentView.APPLICATION }?.explanation
                if (scenario != null) {
                    Text("Caso cotidiano sin nota · ${scenario.question}", modifier = Modifier.testTag("kale_case"))
                    TextButton(onClick = { assessmentView = assessmentView.toggle(AssessmentView.APPLICATION) },
                        modifier = Modifier.testTag("kale_case_toggle")) {
                        Text(if (solution == null) "Comparar mi idea" else "Ocultar solución")
                    }
                    if (solution != null) Text(solution, modifier = Modifier.testTag("kale_case_solution"))
                }
                val pendingNotice = when {
                    !pendingSave -> null
                    sessionReviewLevel != null -> "Tu repaso de ${course.title} sigue pendiente hasta confirmar el guardado. El plazo se cuenta desde el día en que practicaste."
                    else -> "La agenda se actualizará cuando se confirme el guardado."
                }
                val availableReview = if (PracticeSchedule.isDue(dueDay, today)) {
                    "Ya puedes repasar ${course.title}."
                } else null
                val speech = when {
                    correctionsExpanded && missed.isNotEmpty() -> PracticeNarration(
                        "Escuchar correcciones", assessment.spokenCorrections(sessionResults(), reviewedStages, ::exerciseAt)
                    )
                    explanation != null -> PracticeNarration(
                        "Escuchar el ejemplo y la regla", explanation.forPracticeSpeech()
                    )
                    else -> assessment.resultNarration(
                        course, assessmentView, previousResult, method,
                        reviewNotice = pendingNotice ?: availableReview ?: PracticeSchedule.spokenNotice(dueDay, today)
                    )
                }
                androidx.compose.runtime.key(scope, attemptId) {
                    NarrationControl(
                        text = speech.text, speedState = narrationSpeed, label = speech.label,
                        alwaysOfferTranscript = mediaPlan.voiceFirst, group = resultVoice
                    )
                }
                Text("Método de esta práctica: ${method.label}",
                    modifier = Modifier.testTag("kale_completed_method"))
                Text(decision.message, modifier = Modifier.testTag("kale_adaptive_evaluation"))
                Text(assessment.guidanceFor(course), modifier = Modifier.testTag("kale_next_class"))
                Text("Sin Koins ni premios automáticos: primero se verifica y guarda la evidencia.",
                    style = MaterialTheme.typography.bodySmall)
                when (evidenceStatus) {
                    "saving" -> Text("Guardando tu resultado…")
                    "saved" -> Text("Resultado guardado en tu perfil.", modifier = Modifier
                        .testTag("kale_evidence_saved").semantics { liveRegion = LiveRegionMode.Polite })
                    "error", "network_error", "storage_full" -> {
                        if (evidenceStatus == "storage_full") {
                            Text("Falta espacio en el dispositivo. Libera espacio y vuelve a guardar sin repetir la práctica.",
                                modifier = Modifier.testTag("kale_evidence_storage"))
                        } else if (evidenceStatus == "network_error") {
                            Text("Comprueba tu conexión a internet y vuelve a guardar sin repetir la práctica.",
                                modifier = Modifier.testTag("kale_evidence_connection"))
                        } else Text("No se confirmó el guardado. Reintenta para conservar tu resultado antes de repetir la práctica o cambiar de tema.")
                        TextButton(onClick = {
                            if (evidenceStatus in listOf("error", "network_error", "storage_full") && onRecordEvidence != null && attemptId.isNotBlank()) {
                                evidenceStatus = "saving"
                                val id = attemptId
                                retryScope.launch { storeAttempt(id) }
                            }
                        }, modifier = Modifier.testTag("kale_evidence_retry")) {
                            Text("Reintentar guardado")
                        }
                    }
                }
                val related = course.relatedFinancePractice()
                if (related != null && onRelatedPractice != null) {
                    TextButton(
                        enabled = !pendingSave,
                        onClick = { if (!pendingSave) onRelatedPractice(related) },
                        modifier = Modifier.testTag("kale_related_practice")
                    ) { Text("Practicar otro tema · ${related.title}") }
                }
                // Wait for the dashboard to include this attempt before describing the next opening.
                val reflected = evidenceStatus == "saved" && latestVerifiedId != null && attemptId.isNotBlank() &&
                    latestVerifiedId == com.example.data.repository.VerifiedPracticeEvidence(
                        course, method, score, sessionPlan.maxStage, attemptId
                    ).documentId
                if (reflected) {
                    val automatic = KaleMethod.fromStrategy(recommendedStrategy, course, hasManga)
                    val source = if (pinnedReview) "Al volver al repaso guardado en Inicio" else "Al volver, según tu historial"
                    Text("$source: ${automatic.label}",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.testTag("kale_return_method"))
                }
                if (!reflected || decision.action != KaleNextAction.ADVANCE) {
                    Text("Para este intento: ${decision.recommendedMethod.label}",
                        style = MaterialTheme.typography.bodyMedium)
                }
                Text(if (pendingSave) "Repaso" else availableReview ?: "Repaso", style = MaterialTheme.typography.titleMedium)
                if (pendingNotice != null) {
                    Text(pendingNotice, modifier = Modifier.testTag("kale_review_pending_save"))
                } else if (sessionReviewLevel != null && dueDay > today && score == sessionPlan.maxStage) {
                    val nextPractice = PracticeSchedule.reviewInterval(dueDay - today)
                    Text("Completaste el repaso de ${course.title}. Vuelve a practicar $nextPractice.",
                        modifier = Modifier.testTag("kale_review_completed"))
                } else if (sessionReviewLevel != null && score < sessionPlan.maxStage && dueDay == today + 1L) {
                    Text("Mañana volverás a practicar ${course.title}. Hoy puedes revisar los errores con Mochi.",
                        modifier = Modifier.testTag("kale_review_tomorrow"))
                } else if (dueDay == 0L && score < sessionPlan.maxStage) {
                    Text("Revisa tus errores y vuelve a intentarlo. Cuando aciertes todos los retos, Mochi programará el primer repaso.",
                        modifier = Modifier.testTag("kale_review_retry"))
                }
                Text(course.rule)
                if (!pendingSave) PracticeSchedule.notice(dueDay, today)?.let {
                    Text(it, modifier = Modifier.testTag("kale_review_date"))
                }
                if (decision.action != KaleNextAction.ADVANCE) {
                    if (practiceGame == MochiArcade.Game.MEMORY && memory.value.started && evidenceStatus == "saved") {
                        Text("Al repetir la práctica empezarás otra partida de Memoria. Tu resultado anterior queda guardado.",
                            style = MaterialTheme.typography.bodySmall)
                    }
                    Button(enabled = !pendingSave, onClick = {
                        // Capture the actual adaptive branch before resetting firstCorrect.
                        // Only course material is saved, never the learner's answer.
                        currentGuidance = assessment.guidanceFor(course)
                        val number = missed.firstOrNull()
                        val challenge = number?.let { exerciseAt(it) }
                        if (challenge != null && challenge !is ReviewedOpenResponse) {
                            val hint = if (discountStage == number)
                                "Calculaste el descuento. Réstalo del precio inicial para saber cuánto pagas. "
                            else ""
                            retryPrompt = "Revisa el reto $number · $hint${challenge.prompt}"
                            retryExplanation = challenge.explanation
                        } else {
                            retryPrompt = null
                            retryExplanation = null
                        }
                        previousResult = assessment.retrySummary(method)
                        // Accepting the proposed retry is an explicit choice, just like using the picker.
                        methodChosenByLearner = true
                        methodKey = decision.recommendedMethod.key
                        strategyKey = decision.recommendedMethod.strategy.key
                        reviewLesson?.let { reviewState.removeState("$scope:${it.lessonId}:recall:$attemptId") }
                        reviewState.removeState("$scope:$waterLessonId:recall:$attemptId")
                        assessmentView = AssessmentView.SUMMARY
                        attemptId = ""
                        evidenceStatus = "idle"
                        paused = false
                        stage = 0
                        firstCorrect = false
                        secondCorrect = false
                        openCorrect = false
                        answer = ""
                        resultName = null
                        showExample = false
                    }, modifier = Modifier.fillMaxWidth().testTag("kale_adaptive_retry")) {
                        Text("Practicar de nuevo con ${decision.recommendedMethod.label}")
                    }
                }
                if (practiceGame != null && !pendingSave) {
                    val reason = MochiArcade.gameReason(practiceGame, missed)
                    Text(reason, modifier = Modifier.testTag("kale_game_reason"))
                    var playing by remember(scope, attemptId, practiceGame) { mutableStateOf(false) }
                    if (!playing) {
                        NarrationControl(
                            text = reason, speedState = narrationSpeed, label = "Escuchar sugerencia de juego",
                            tagPrefix = "kale_game_reason", transcriptLabel = "Leer sugerencia de juego",
                            alwaysOfferTranscript = true, group = resultVoice
                        )
                    }
                    OutlinedButton(onClick = { resultVoice.stop(); playing = true },
                        modifier = Modifier.fillMaxWidth().testTag("kale_practice_game")) {
                        val label = reasoning[practiceGame]?.value?.resumeLabel(practiceGame)
                        val resume = practiceGame == MochiArcade.Game.MEMORY && memory.value.started ||
                            practiceGame == MochiArcade.Game.COLOR_SORT && colorRun.value.started ||
                            practiceGame == MochiArcade.Game.EXPEDITION &&
                            MochiExpeditionRules.hasProgress(expedition.stage.intValue, expedition.run.value)
                        Text(label ?: if (resume) "Reanudar ${practiceGame.title}" else "Descanso opcional · ${practiceGame.title}")
                    }
                    if (playing) ArcadeGameDialog(practiceGame, expedition, colorRun, reasoning, narrationSpeed, memory) { playing = false }
                }
                Button(onClick = ::requestExit,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("kale_finish")) {
                    Text("Terminar")
                }
            }
        }
    }
}

private fun score(first: Boolean, second: Boolean, open: Boolean) = listOf(first, second, open).count { it }

@Composable
internal fun RecoveryExplanation(
    course: PracticeCourse,
    speed: androidx.compose.runtime.MutableState<Float>,
    narrationTag: String = "narration"
) {
    RecoveryExplanation(remember(course) { course.openResponse() }, speed, narrationTag)
}

@Composable
internal fun RecoveryExplanation(
    task: ReviewedOpenResponse,
    speed: androidx.compose.runtime.MutableState<Float>,
    narrationTag: String
) {
    var expanded by remember(task) { mutableStateOf(false) }
    TextButton(onClick = { expanded = !expanded }, modifier = Modifier.testTag("recovery_toggle")) {
        Text(if (expanded) "Cerrar y borrar explicación" else "Explicar sin calificación")
    }
    if (!expanded) return
    // Keep this optional draft out of saved state and graded evidence.
    var draft by remember(task) { mutableStateOf("") }
    var feedback by remember(task) { mutableStateOf<String?>(null) }
    val focus = LocalFocusManager.current
    var hint by remember(task) { mutableStateOf<String?>(null) }
    var reviewed by remember(task) { mutableStateOf(false) }
    Text(task.prompt)
    // Only catalog text can reach the speech engine.
    val resource = when {
        hint != null -> "la pista de Mochi"
        reviewed -> "el ejemplo de Mochi"
        else -> "la consigna de Mochi"
    }
    NarrationControl(
        text = (hint ?: if (reviewed) task.explanation else task.prompt).forPracticeSpeech(),
        label = "Escuchar $resource",
        transcriptLabel = "Leer $resource",
        tagPrefix = narrationTag,
        speedState = speed
    )
    OutlinedTextField(
        value = draft,
        onValueChange = {
            draft = it
            hint = null
            reviewed = false
            feedback = null
        },
        label = { Text("Tu explicación sin datos personales") },
        supportingText = { Text("${draft.length}/${ReviewedOpenResponse.MAX_LENGTH} · La voz de Mochi solo lee material de la clase. Tu borrador se borra al cerrar.") },
        modifier = Modifier.fillMaxWidth().testTag("recovery_draft")
    )
    TextButton(onClick = {
        focus.clearFocus()
        val result = task.evaluate(draft)
        hint = task.partialHint(draft)
        reviewed = result == MathAnswer.CORRECT || result == MathAnswer.INCORRECT
        feedback = when (result) {
            MathAnswer.INVALID -> {
                if (task.containsPrivateData(draft)) {
                    draft = ""
                    "Borramos el borrador porque podría contener datos personales o códigos. " + task.correctionHint
                } else task.correctionHint
            }
            MathAnswer.CORRECT -> "Incluiste las ideas clave. Compara tu razonamiento con este ejemplo. ${task.explanation}"
            else -> hint
                ?: "Revisa tu explicación con este ejemplo e inténtalo de nuevo. ${task.explanation}"
        }
    }, modifier = Modifier.testTag("recovery_check")) { Text("Revisar explicación") }
    feedback?.let {
        Text(it, modifier = Modifier.testTag("recovery_feedback")
            .semantics { liveRegion = LiveRegionMode.Polite })
    }
}

@Composable
internal fun NumericFormatHint(answer: String) {
    val value = answer.trim()
    val hint = when {
        value.matches(Regex("-?[0-9]{1,7}[.,]")) ->
            "Añade una o dos cifras después de la coma o el punto, o quita el separador si es un entero."
        value.matches(Regex("-?[0-9]{1,7}[.,][0-9]{3,}")) ->
            "Usa hasta dos decimales. Escribe los miles sin separador."
        value.matches(Regex("-?[0-9]{8,}([.,][0-9]+)?")) ->
            "Usa hasta siete cifras antes de la coma o el punto."
        else -> "Escribe solo el número, sin unidades ni separadores de miles. Usa coma o punto para los decimales, como en 2,5 o 2.5."
    }
    Text("$hint Puedes corregirlo sin perder el intento.",
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.testTag("numeric_format_hint").semantics { liveRegion = LiveRegionMode.Polite })
}

@Composable
internal fun EquationSignButton(answer: String, maxLength: Int, onChange: (String) -> Unit) {
    val negative = answer.startsWith('-')
    TextButton(
        enabled = negative || answer.length < maxLength,
        onClick = { onChange(if (negative) answer.drop(1) else "-$answer") }
    ) {
        Text(if (negative) "Quitar el signo menos" else "Poner el signo menos")
    }
}

@Composable
private fun ReadingRetryExample(
    scope: String, guidance: String, speed: androidx.compose.runtime.MutableState<Float>, focus: ReadingFocus?
) {
    var choice by rememberSaveable(scope, guidance) { mutableIntStateOf(0) }
    val story = "Al salir de la biblioteca, Inés abrió el paraguas y esquivó varios charcos."
    val question = "¿Qué conclusión tiene más apoyo en el texto?"
    val guess = "Inés olvidó devolver un libro."
    val evidence = "Es probable que haya llovido."
    val feedback = when (choice) {
        1 -> "La biblioteca indica dónde estaba Inés. ¿Qué detalle habla de una devolución? Busca dos pistas que apoyen la otra conclusión."
        2 -> "El paraguas y los charcos apuntan a la lluvia. Decir «es probable» deja abierta la posibilidad de otra explicación."
        else -> null
    }
    Text("Ensayo sin calificación", style = MaterialTheme.typography.titleMedium)
    focus?.let { Text(it.prompt, modifier = Modifier.testTag("reading_retry_focus")) }
    Text(story)
    Text(question)
    val script = buildString {
        focus?.let { append(it.prompt).append(' ') }
        append("$story $question")
        if (choice != 2) append(" Opción uno. $guess Opción dos. $evidence")
        if (feedback != null) append(" $feedback")
    }
    NarrationControl(
        text = script, label = "Escuchar ensayo", speedState = speed,
        transcriptLabel = "Leer el ensayo", tagPrefix = "reading_retry", alwaysOfferTranscript = true
    )
    if (choice != 2) {
        OutlinedButton(onClick = { choice = 1 }, modifier = Modifier.testTag("reading_retry_guess")) {
            Text(guess)
        }
        OutlinedButton(onClick = { choice = 2 }, modifier = Modifier.testTag("reading_retry_evidence")) {
            Text(evidence)
        }
    }
    if (feedback != null) Text(feedback, modifier = Modifier.testTag("reading_retry_feedback")
        .semantics { liveRegion = LiveRegionMode.Polite })
}

@Composable
private fun RetryExample(
    scope: String, tag: String, prompt: String, title: String, example: String,
    speed: androidx.compose.runtime.MutableState<Float>, group: NarrationGroup? = null
) {
    var reveal by rememberSaveable(scope, prompt) { mutableStateOf(false) }
    Text(prompt, modifier = Modifier.testTag("${tag}_focus"))
    TextButton(onClick = { reveal = !reveal }, modifier = Modifier.testTag("${tag}_toggle")) {
        Text(if (reveal) "Ocultar $title" else "Ver $title")
    }
    if (reveal) Text(example, modifier = Modifier.testTag("${tag}_example"))
    NarrationControl(
        text = if (reveal) "$prompt $example" else prompt,
        label = "Escuchar repaso", speedState = speed,
        tagPrefix = tag, alwaysOfferTranscript = true, group = group
    )
}

@Composable
private fun EquationBudgetCheck() {
    var price by rememberSaveable { mutableStateOf("") }
    var checked by rememberSaveable { mutableStateOf(false) }
    OutlinedTextField(
        value = price,
        onValueChange = { input ->
            if (input.length <= 3 && input.all { it in '0'..'9' }) {
                price = input
                checked = false
            }
        },
        label = { Text("Precio por cuaderno (miles de pesos)") },
        supportingText = { Text("Opcional, sin nota. Usa un entero de 0 a 999.") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("quote_price")
    )
    TextButton(onClick = { checked = true }, enabled = price.isNotEmpty(),
        modifier = Modifier.testTag("quote_check")) {
        Text("Comprobar presupuesto")
    }
    if (checked) {
        val x = price.toInt()
        val total = 3 * x + 5
        val advice = when {
            total < 35 -> "Quedan ${35 - total} mil pesos. Prueba un precio mayor."
            total > 35 -> "Te pasas por ${total - 35} mil pesos. Prueba un precio menor."
            else -> "Presupuesto exacto. Al descontar el envío quedan 30 mil pesos. Entre tres son 10 mil por cuaderno."
        }
        Text("3 × $x + 5 = $total mil pesos. $advice",
            modifier = Modifier.testTag("quote_result").semantics { liveRegion = LiveRegionMode.Polite })
    }
}

private enum class NoticeEvidence(val label: String) {
    DIRECT("Dato explícito"), IMPLIED("Inferencia"), UNSUPPORTED("Sin respaldo")
}

private data class NoticeClaim(val text: String, val evidence: NoticeEvidence, val reason: String)

private val noticeClaims = listOf(
    NoticeClaim("El viernes la biblioteca cierra a las 16 h.", NoticeEvidence.DIRECT,
        "El aviso indica el día y la hora de cierre."),
    NoticeClaim("A las 17 h del viernes se podrá devolver un libro sin entrar.", NoticeEvidence.IMPLIED,
        "Las 17 h son posteriores al cierre y el buzón está fuera. Al unir esas pistas puedes deducirlo."),
    NoticeClaim("La biblioteca seguirá cerrada el sábado.", NoticeEvidence.UNSUPPORTED,
        "El aviso solo habla del viernes. Consulta el horario antes de afirmar algo sobre el sábado.")
)

@Composable
private fun ReadingNoticeCheck() {
    var index by rememberSaveable { mutableIntStateOf(0) }
    var answer by rememberSaveable { mutableStateOf<String?>(null) }
    val claim = noticeClaims[index]
    Text("Clasificación opcional sin nota · ${index + 1} de ${noticeClaims.size}")
    Text(claim.text, modifier = Modifier.testTag("notice_claim").semantics { liveRegion = LiveRegionMode.Polite })
    NoticeEvidence.entries.forEach { option ->
        TextButton(onClick = { answer = option.name },
            modifier = Modifier.testTag("notice_${option.name}")) { Text(option.label) }
    }
    answer?.let { choice ->
        val correct = choice == claim.evidence.name
        val hint = if (correct) "Correcto. ${claim.evidence.label}." else "Revisa tu elección."
        Text("$hint ${claim.reason}",
            modifier = Modifier.testTag("notice_feedback").semantics { liveRegion = LiveRegionMode.Polite })
        if (correct) {
            TextButton(onClick = {
                answer = null
                index = (index + 1) % noticeClaims.size
            }, modifier = Modifier.testTag("notice_next")) {
                Text(if (index == noticeClaims.lastIndex) "Practicar de nuevo" else "Siguiente afirmación")
            }
        }
    }
}

@Composable
private fun SafetyNoticeProject(speed: androidx.compose.runtime.MutableState<Float>, group: NarrationGroup) {
    var verified by rememberSaveable { mutableStateOf(false) }
    var complete by rememberSaveable { mutableStateOf(false) }
    var retry by rememberSaveable { mutableStateOf(false) }
    val announcement = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
    Text("Actividad opcional sin nota")
    if (complete) {
        ProjectSummary("Guía para el grupo. Ante la presión, detente y protege tu código. Consulta a secretaría por un canal oficial que ya conozcas. Si el aviso es falso, repórtalo y avisa al grupo sin compartir capturas ni enlaces.",
            "safety_guide", "la guía de seguridad", speed, group)
        TextButton(onClick = { verified = false; complete = false },
            modifier = Modifier.testTag("safety_reset")) { Text("Practicar de nuevo") }
        return
    }
    Text(if (verified) "Secretaría confirma que el aviso es falso. ¿Cómo alertas al grupo?"
        else "¿Cómo compruebas quién envió el aviso?", modifier = announcement)
    fun choose(safe: Boolean) {
        retry = !safe
        if (safe) {
            if (verified) complete = true else verified = true
        }
    }
    TextButton(onClick = { choose(verified) }, modifier = Modifier.testTag("safety_first")) {
        Text(if (verified) "Reportar y avisar sin reenviar el mensaje" else "Llamar al número del aviso")
    }
    TextButton(onClick = { choose(!verified) }, modifier = Modifier.testTag("safety_second")) {
        Text(if (verified) "Reenviar una captura completa" else "Llamar a secretaría con el número del directorio oficial de la escuela")
    }
    if (retry) {
        Text(if (verified) "Una captura puede revelar datos personales. Prueba otra forma de avisar."
            else "El número del aviso podría ser del mismo remitente. Busca un canal independiente.",
            modifier = announcement.testTag("safety_retry"))
    }
}

@Composable
private fun ClassroomAgreement(speed: androidx.compose.runtime.MutableState<Float>, group: NarrationGroup) {
    var stage by rememberSaveable { mutableIntStateOf(0) }
    var hint by rememberSaveable { mutableStateOf("") }
    val announcement = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
    Text("Acuerdo de aula · actividad opcional sin nota")
    fun advance(next: Int) {
        hint = ""
        stage = next
    }
    when (stage) {
        0 -> {
            Text("¿Cómo abres el diálogo?", modifier = announcement)
            TextButton(onClick = { hint = "Si solo habla la mayoría, puedes pasar por alto las necesidades del otro equipo." },
                modifier = Modifier.testTag("agreement_vote")) { Text("Escuchar solo al equipo más numeroso") }
            TextButton(onClick = { advance(1) }, modifier = Modifier.testTag("agreement_listen")) {
                Text("Dar la palabra a ambos equipos sin interrupciones")
            }
        }
        1 -> {
            Text("Cada equipo necesita al menos 10 minutos. Ambos aceptan cambiar de turno mañana. ¿Qué propones?",
                modifier = announcement)
            TextButton(onClick = { advance(2) }, modifier = Modifier.testTag("agreement_equal")) {
                Text("15 minutos por equipo")
            }
            TextButton(onClick = { hint = "Con 25 minutos para uno solo quedan 5 para el otro. Revisa el mínimo de ambos." },
                modifier = Modifier.testTag("agreement_short")) { Text("25 minutos y 5 minutos") }
            TextButton(onClick = { advance(3) }, modifier = Modifier.testTag("agreement_rotate")) {
                Text("20 minutos y 10 minutos, invirtiendo la duración mañana")
            }
        }
        else -> {
            val plan = if (stage == 2) "Cada equipo ensayará 15 minutos al día."
                else "Hoy el primer equipo ensayará 20 minutos y el segundo 10. Mañana intercambiarán las duraciones."
            ProjectSummary("Nuestro acuerdo. $plan Mañana empezará el otro equipo. Después del segundo recreo escucharemos a ambos para comprobar si pudieron ensayar y ajustar los turnos.",
            "agreement_result", "el acuerdo de aula", speed, group)
            TextButton(onClick = { advance(1) }, modifier = Modifier.testTag("agreement_edit")) {
                Text("Cambiar el reparto")
            }
            TextButton(onClick = { advance(0) }, modifier = Modifier.testTag("agreement_reset")) {
                Text("Volver al diálogo")
            }
        }
    }
    if (hint.isNotEmpty()) Text(hint, modifier = announcement.testTag("agreement_hint"))
}

@Composable
private fun EmergencyNoticeProject(speed: androidx.compose.runtime.MutableState<Float>, group: NarrationGroup) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    var retry by rememberSaveable { mutableStateOf(false) }
    val announcement = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
    Text("Simulación opcional sin nota")
    if (step == 3) {
        ProjectSummary("Aviso de práctica. Escuela Nube, calle Luna 12, entrada norte. Hay humo en el taller y veo una persona en el suelo. Estoy fuera, a salvo. Responderé a las preguntas del operador y seguiré sus instrucciones.",
            "aid_summary", "el aviso de práctica", speed, group)
        TextButton(onClick = { step = 0 }, modifier = Modifier.testTag("aid_reset")) {
            Text("Repetir la simulación")
        }
        return
    }
    val question = when (step) {
        0 -> "¿Desde dónde pides ayuda?"
        1 -> "¿Cómo indicas dónde deben acudir?"
        else -> "¿Qué puedes confirmar desde fuera?"
    }
    val options = when (step) {
        0 -> listOf("Desde dentro del taller", "Desde el lugar seguro, sin entrar")
        1 -> listOf("Escuela Nube, calle Luna 12, taller, entrada norte", "En una escuela")
        else -> listOf("La persona se desmayó por el humo", "Veo humo y una persona en el suelo")
    }
    Text(question, modifier = announcement.testTag("aid_question"))
    options.forEachIndexed { index, label ->
        TextButton(onClick = {
            retry = index != (if (step == 1) 0 else 1)
            if (!retry) step++
        }, modifier = Modifier.testTag("aid_option_$index")) { Text(label) }
    }
    if (retry) {
        val hint = when (step) {
            0 -> "No entres en el humo. Pide ayuda de inmediato desde un lugar seguro."
            1 -> "Indica la dirección y el acceso para que el equipo pueda localizar el taller."
            else -> "Se desconoce la causa. Describe solo lo que observas sin acercarte."
        }
        Text(hint, modifier = announcement.testTag("aid_hint"))
    }
}

@Composable
private fun CondensationProject(speed: androidx.compose.runtime.MutableState<Float>, group: NarrationGroup) {
    var coldFirst by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var compared by rememberSaveable { mutableStateOf(false) }
    val announcement = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
    Text("Simulación opcional sin nota. El aire está a 24 °C y su punto de rocío es 14 °C. ¿En qué vaso aparecerán gotas por fuera?")
    val prediction = coldFirst
    if (prediction == null) {
        for (temperature in listOf(20, 8)) {
            TextButton(onClick = { coldFirst = temperature < 14 },
                modifier = Modifier.testTag("dew_$temperature")) { Text("Superficie a $temperature °C") }
        }
        return
    }
    val cold = "A 8 °C aparecen gotas. La superficie enfría el aire cercano por debajo del punto de rocío."
    val warm = "A 20 °C el exterior sigue seco. La superficie está por encima del punto de rocío."
    val first = if (prediction) cold else warm
    Text(first, modifier = announcement.testTag("dew_first"))
    if (!compared) {
        TextButton(onClick = { compared = true }, modifier = Modifier.testTag("dew_compare")) {
            Text("Comparar con el otro vaso")
        }
    } else {
        val other = if (prediction) warm else cold
        Text(other, modifier = Modifier.testTag("dew_other"))
        val conclusion = "El vapor de agua del aire se condensa en la superficie fría. En las nubes, el aire húmedo se enfría hasta saturarse y el vapor forma pequeñas gotas sobre partículas suspendidas."
        Text(conclusion, modifier = announcement.testTag("dew_conclusion"))
        NarrationControl(
            text = "$first $other $conclusion".replace("°C", "grados Celsius"),
            label = "Escuchar comparación de los vasos",
            transcriptLabel = "Leer comparación de los vasos",
            tagPrefix = "dew_results", speedState = speed,
            alwaysOfferTranscript = true, group = group
        )
        val prompt = if (prediction) {
            "Mochi Profesor · Acertaste con el vaso a 8 grados. Si el vaso está cerrado, ¿de dónde viene el agua que ves por fuera?"
        } else {
            "Mochi Profesor · Elegiste 20 grados. Aunque el vaso está más frío que el aire, ¿alcanza el punto de rocío de 14 grados?"
        }
        val explanation = if (prediction) {
            "El aire contiene vapor de agua. Al tocar el vaso a 8 grados, el aire cercano se enfría hasta saturarse y parte del vapor se vuelve líquido. Piensa en un espejo frío después de una ducha."
        } else {
            "A 20 grados todavía faltan 6 grados de enfriamiento para llegar a 14. El vaso a 8 grados sí permite alcanzar ese umbral. Prueba a predecir qué pasaría con una superficie a 12 grados en el mismo aire."
        }
        RetryExample("dew_$prediction", "dew_teacher", prompt, "explicación de Mochi", explanation, speed, group)
    }
    TextButton(onClick = { compared = false; coldFirst = null }, modifier = Modifier.testTag("dew_reset")) {
        Text("Cambiar predicción")
    }
}

@Composable
private fun ProjectSummary(
    text: String, tag: String, label: String,
    speed: androidx.compose.runtime.MutableState<Float>, group: NarrationGroup
) {
    Text(text, modifier = Modifier.testTag(tag).semantics { liveRegion = LiveRegionMode.Polite })
    NarrationControl(
        text = text, label = "Escuchar $label", transcriptLabel = "Leer $label",
        speedState = speed, group = group, tagPrefix = tag, alwaysOfferTranscript = true
    )
}

@Composable
private fun SavingsProject(speed: androidx.compose.runtime.MutableState<Float>, group: NarrationGroup) {
    var goal by rememberSaveable { mutableIntStateOf(60) }
    var deposits by rememberSaveable { mutableStateOf(intArrayOf()) }
    var editing by rememberSaveable { mutableIntStateOf(-1) }
    var hideTotals by rememberSaveable { mutableStateOf(false) }
    Text("Simulación opcional sin nota. Elige cuánto reunir para materiales en tres semanas. Todas las cantidades son ficticias, en miles de pesos.")
    androidx.compose.material3.FilterChip(selected = hideTotals, onClick = { hideTotals = !hideTotals },
        label = { Text("Practicar sin ver los acumulados") }, modifier = Modifier.testTag("savings_hide"))
    Row {
        for (amount in savingsGoals) {
            androidx.compose.material3.FilterChip(
                selected = goal == amount, onClick = { goal = amount },
                label = { Text("$amount mil") }, modifier = Modifier.testTag("goal_$amount")
            )
        }
    }
    var total = 0
    deposits.forEachIndexed { index, amount ->
        total += amount
        TextButton(onClick = { editing = index }, modifier = Modifier.testTag("week_$index")) {
            val subtotal = if (hideTotals) "" else " Acumulado $total mil."
            Text("Semana ${index + 1} · $amount mil.$subtotal Ajustar")
        }
    }
    val week = if (editing >= 0) editing else deposits.size
    if (week < 3) {
        val remaining = (goal - total + deposits.getOrElse(week) { 0 }).coerceAtLeast(0)
        val slots = 3 - deposits.size + if (editing >= 0) 1 else 0
        Text(if (hideTotals) "Aporte de la semana ${week + 1}" else "Aporte de la semana ${week + 1}. Para alcanzar la meta faltan $remaining mil ${if (slots == 1) "en este aporte" else "entre $slots aportes"}.",
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        Row {
            for (amount in weeklyContributions) {
                TextButton(onClick = {
                    deposits = if (editing < 0) deposits + amount
                        else deposits.copyOf().also { it[editing] = amount }
                    editing = -1
                }, modifier = Modifier.testTag("deposit_$amount")) { Text("$amount mil") }
            }
        }
    } else {
        SavingsSelfCheck(MochiAssessment.SavingsCheck(deposits[0], deposits[1], deposits[2]), speed, group)
        if (!hideTotals) {
            val feedback = when {
                total < goal -> "Faltan ${goal - total} mil. Ajusta un aporte o revisa la meta."
                total > goal -> "Superaste la meta por ${total - goal} mil."
                else -> "Alcanzaste la meta exacta."
            }
            ProjectSummary("En tres semanas reuniste $total mil pesos de una meta de $goal mil. $feedback",
                "savings_plan", "el balance de ahorro", speed, group)
        }
    }
    TextButton(onClick = { deposits = intArrayOf(); editing = -1; goal = 60; hideTotals = false },
        modifier = Modifier.testTag("savings_restart")) { Text("Reiniciar simulación") }
}

@Composable
private fun BudgetAmounts(label: String, tag: String, options: List<Int>, selected: Int, choose: (Int) -> Unit) {
    Text(label)
    Row {
        options.forEach { amount ->
            androidx.compose.material3.FilterChip(
                selected = selected == amount, onClick = { choose(amount) },
                label = { Text("$amount mil") }, modifier = Modifier.testTag("weekly_${tag}_$amount")
            )
        }
    }
}

@Composable
private fun WeeklyBudgetProject(speed: androidx.compose.runtime.MutableState<Float>, group: NarrationGroup) {
    var income by rememberSaveable { mutableIntStateOf(0) }
    var transit by rememberSaveable { mutableIntStateOf(0) }
    var meals by rememberSaveable { mutableIntStateOf(0) }
    var saving by rememberSaveable { mutableIntStateOf(0) }
    var goal by rememberSaveable { mutableIntStateOf(60) }
    Text("Simulación semanal sin nota. Elige una cantidad ficticia en cada fila. Antes de elegir el ahorro, calcula cuánto quedará después de los dos gastos.")
    var hideResults by rememberSaveable { mutableStateOf(false) }
    androidx.compose.material3.FilterChip(
        selected = hideResults, onClick = { hideResults = !hideResults },
        label = { Text("Practicar sin ver el balance ni la proyección") },
        modifier = Modifier.testTag("weekly_hide_results")
    )
    BudgetAmounts("Ingreso", "income", listOf(50, 70, 90), income) { income = it }
    BudgetAmounts("Transporte", "transit", listOf(10, 20, 30), transit) { transit = it }
    BudgetAmounts("Alimentación", "meals", listOf(20, 30, 40), meals) { meals = it }
    BudgetAmounts("Ahorro previsto", "saving", weeklyContributions, saving) { saving = it }
    if (income > 0 && transit > 0 && meals > 0 && saving > 0) {
        val expenses = transit + meals
        val check = MochiAssessment.BudgetCheck(income, expenses, saving)
        val balance = check.before
        val remaining = check.after
        androidx.compose.runtime.key(income, transit, meals, saving) { BudgetSelfCheck(check, speed, group) }
        if (!hideResults) {
            val advice = when {
                balance < 0 -> "Faltan ${-balance} mil para cubrir los gastos. Revisa el presupuesto antes de ahorrar."
                remaining < 0 -> "Dispones de $balance mil. Para ahorrar $saving mil faltan ${-remaining} mil. Prueba otro aporte o ajusta el plazo."
                remaining == 0 -> "Dispones de $balance mil. Ahorrar $saving mil deja el saldo en cero."
                else -> "Dispones de $balance mil. Tras ahorrar $saving mil quedan $remaining mil."
            }
            ProjectSummary("De $income mil pesos, los gastos de $transit mil y $meals mil suman $expenses mil. $advice",
                "weekly_balance", "el balance semanal", speed, group)
            if (remaining >= 0) {
                BudgetAmounts("Meta para tres semanas", "goal", savingsGoals, goal) { goal = it }
                val total = saving * 3
                val needed = goal / 3
                val comparison = when {
                    total > goal -> "Superarías la meta por ${total - goal} mil."
                    total == goal -> "Alcanzarías la meta exacta."
                    needed <= balance -> "Faltarían ${goal - total} mil. Tu saldo permite aportar $needed mil por semana para alcanzar la meta."
                    else -> {
                        val weeks = (goal + saving - 1) / saving
                        "Faltarían ${goal - total} mil. Necesitarías $needed mil por semana y dispones de $balance mil. Con el aporte elegido alcanzarías la meta en $weeks semanas."
                    }
                }
                ProjectSummary("Si repites este presupuesto y ahorras $saving mil pesos por semana, en tres semanas reunirías $total mil de una meta de $goal mil. $comparison",
                    "weekly_projection", "la proyección de ahorro", speed, group)
            }
        }
    }
    TextButton(onClick = {
        income = 0
        transit = 0
        meals = 0
        saving = 0
        goal = 60
        hideResults = false
    }, modifier = Modifier.testTag("weekly_reset")) { Text("Reiniciar presupuesto") }
}

private val savingsGoals = listOf(45, 60, 75)
private val weeklyContributions = listOf(10, 15, 20, 25)

@Composable
private fun BudgetSelfCheck(check: MochiAssessment.BudgetCheck, speed: androidx.compose.runtime.MutableState<Float>, group: NarrationGroup) {
    var order by rememberSaveable(check) { mutableStateOf(check.choices.shuffled().toIntArray()) }
    var reserved by rememberSaveable { mutableStateOf(false) }
    var selected by rememberSaveable { mutableStateOf<Int?>(null) }
    val announce = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
    Text("Mochi Evaluador · comprobación opcional sin nota. Tus respuestas aquí no cambian el método recomendado.")
    val question = if (reserved) "¿Qué saldo resultaría al reservar también el ahorro previsto?"
        else "¿Qué saldo queda después de los gastos y antes de ahorrar?"
    Text(question, modifier = announce.testTag("balance_question"))
    SelfCheckOptions(order, selected, "balance_pick", question, speed, group, { selected = it }) {
        when {
            it < 0 -> "Faltan ${-it} mil"
            it == 0 -> "Saldo cero"
            else -> "Quedan $it mil"
        }
    }
    selected?.let { answer ->
        ProjectSummary(check.feedback(answer, reserved), "balance_feedback", "el comentario de Mochi", speed, group)
        if (answer == (if (reserved) check.after else check.before)) {
            TextButton(onClick = {
                selected = null
                order = order.nextChoiceOrder()
                reserved = !reserved
            },
                modifier = Modifier.testTag("balance_next")) {
                Text(if (reserved) "Repetir comprobación" else "Comprobar saldo con ahorro")
            }
        }
    }
}

@Composable
private fun SavingsSelfCheck(check: MochiAssessment.SavingsCheck, speed: androidx.compose.runtime.MutableState<Float>, group: NarrationGroup) {
    var order by rememberSaveable(check) { mutableStateOf(check.choices.shuffled().toIntArray()) }
    var cumulative by rememberSaveable(check) { mutableStateOf(false) }
    var selected by rememberSaveable(check) { mutableStateOf<Int?>(null) }
    val announcement = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
    Text("Mochi Evaluador · comprobación opcional sin nota. Tus respuestas aquí no cambian el método recomendado.")
    val question = if (cumulative) "¿Cuánto reuniste en las tres semanas?" else "¿Cuánto aportaste solo en la tercera semana?"
    Text(question, modifier = announcement.testTag("savings_question"))
    SelfCheckOptions(order, selected, "savings_pick", question, speed, group, { selected = it }) {
        "$it mil pesos"
    }
    selected?.let { answer ->
        ProjectSummary(check.feedback(answer, cumulative), "savings_feedback", "el comentario de Mochi", speed, group)
        if (answer == (if (cumulative) check.total else check.third)) {
            TextButton(onClick = {
                selected = null
                order = order.nextChoiceOrder()
                cumulative = !cumulative
            },
                modifier = Modifier.testTag("savings_next")) {
                Text(if (cumulative) "Repetir comprobación" else "Comprobar el acumulado")
            }
        }
    }
}

private fun IntArray.nextChoiceOrder(): IntArray {
    val next = copyOf().apply { shuffle() }
    if (next.contentEquals(this)) {
        val first = next[0]
        next[0] = next[1]
        next[1] = first
    }
    return next
}

@Composable
private fun SelfCheckOptions(
    order: IntArray, selected: Int?, tag: String, question: String,
    speed: androidx.compose.runtime.MutableState<Float>, group: NarrationGroup,
    choose: (Int) -> Unit, label: (Int) -> String
) {
    val alternatives = order.mapIndexed { index, value -> "Opción ${index + 1}. ${label(value)}." }
    NarrationControl(
        text = question + " " + alternatives.joinToString(" "),
        label = "Escuchar pregunta y opciones", transcriptLabel = "Leer pregunta y opciones",
        tagPrefix = tag, speedState = speed, group = group, alwaysOfferTranscript = true
    )
    Column(Modifier.selectableGroup()) {
        order.forEach { value ->
            val checked = selected == value
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(
                    selected = checked, role = Role.RadioButton, onClick = { choose(value) }
                ).testTag("${tag}_$value"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RadioButton(selected = checked, onClick = null)
                Text(label(value))
            }
        }
    }
}

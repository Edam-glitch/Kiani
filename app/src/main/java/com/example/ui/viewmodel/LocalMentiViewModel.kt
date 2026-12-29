package com.example.ui.viewmodel

import kotlinx.coroutines.sync.withLock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.KianiEducationRepository
import com.example.ui.pedagogy.profile.ProfileNavigation
import com.example.ui.pedagogy.profile.ProfileOwner
import com.example.ui.pedagogy.profile.ProfileRoute
import com.example.data.sync.*
import com.example.data.resilience.EduCoinLedgerGuard
import com.example.domain.pet.MochiStateTransition
import com.example.data.model.*
import com.example.data.repository.VerifiedPracticeEvidence
import com.example.domain.pedagogy.KaleMethod
import com.example.domain.pedagogy.PracticeCourse
import com.example.data.repository.LocalDiagnosticQuestions
import com.example.domain.pedagogy.DynamicDiagnosticController
import com.example.domain.pedagogy.LocalLearningRecommendation
import com.example.domain.pet.MochiAnimationController
import com.example.ui.components.OfflineLearningLibrary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Installation-scoped learning. Never constructs Firebase or a remote AI provider. */
class LocalMentiViewModel internal constructor(private val repository: KianiEducationRepository,
    private val sync:KianiSyncCoordinator?=null, private val portableStore:KianiRoomSyncStore?=null,
    private val autoBackup: KianiAutoBackup? = null
) : ViewModel() {
    internal val portableEnabled get()=portableStore!=null
    val syncEnabled get()=sync!=null
    private val _syncConnected=MutableStateFlow(false)
    val syncConnected=_syncConnected.asStateFlow()
    private val _syncStatus=MutableStateFlow<String?>(null)
    val syncStatus=_syncStatus.asStateFlow()
    private val controller = DynamicDiagnosticController()
    private val _dashboard = MutableStateFlow<DashboardData?>(null)
    val dashboard = _dashboard.asStateFlow()
    private val _busy = MutableStateFlow(true)
    val busy = _busy.asStateFlow()
    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()
    private val _registrationAvailable = MutableStateFlow(false)
    val registrationAvailable = _registrationAvailable.asStateFlow()
    private val _diagnostic = MutableStateFlow(DiagnosticUiState())
    val diagnostic = _diagnostic.asStateFlow()
    private val _retaking = MutableStateFlow(false)
    val retaking = _retaking.asStateFlow()
    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()
    private val _recoveryNotice = MutableStateFlow<RecoveryNotice?>(null)
    internal val recoveryNotice = _recoveryNotice.asStateFlow()

    internal fun dismissRecovery(notice: RecoveryNotice) {
        _recoveryNotice.compareAndSet(notice, null)
    }

    private val inventory = PendingInventory()
    private val _practiceReload = MutableStateFlow<PracticeReload<ProfileOwner>?>(null)
    internal val practiceReload = _practiceReload.asStateFlow()

    internal fun resolvePracticeReload(request: PracticeReload<ProfileOwner>, retry: Boolean) {
        if (!_practiceReload.compareAndSet(request, null) || !retry) return
        viewModelScope.launch {
            val next = request.retryDashboard(::currentOwner, sync) { paid ->
                refreshLock.withLock {
                    // Settings may have switched profiles while this reload waited for the lock.
                    if (currentOwner() == request.owner) refreshDashboard(requireInventory = paid)
                }
            }
            if (next != null) _practiceReload.compareAndSet(null, next)
        }
    }
    private val _lesson = MutableStateFlow(LessonSessionUiState())
    val lesson = _lesson.asStateFlow()
    private val _minigame = MutableStateFlow(MinigameUiState())
    val minigame = _minigame.asStateFlow()
    val mochiAnimationController = MochiAnimationController()
    val mochiAnimationState = mochiAnimationController.state
    private val _mochiCareFeedback = MutableStateFlow<MochiCareFeedback?>(null)
    val mochiCareFeedback = _mochiCareFeedback.asStateFlow()
    private var careAttempt = 0L
    private var accountId: String? = null
    private val excluded = mutableListOf<String>()

    // The installation factory always supplies the protected Room instance. The original
    // repository-only constructor remains available for isolated classic clients.
    internal val education = repository.database.takeIf { it.educationalVault != null }?.let { database ->
        ProfileNavigation(viewModelScope, database) { owner, entry ->
            check(owner == currentOwner())
            if (entry.p1Completed && _dashboard.value?.pet == null) {
                repository.ensureCompanion(owner.account)
                refresh()
                check(owner == currentOwner())
            }
        }
    }

    private fun currentOwner(): ProfileOwner? {
        val profile = _dashboard.value?.profile ?: return null
        if (profile.userId != accountId || !profile.onboardingCompleted) return null
        return ProfileOwner(profile.userId, "student", profile.grade)
    }

    internal fun enterEducation(retry: Boolean = false) {
        val owner = currentOwner() ?: return
        val navigation = education ?: return
        if (retry || !navigation.belongsTo(owner)) navigation.open(owner, enableNew = true)
    }

    internal fun closeEducation(screen: ProfileRoute.Diagnostic) {
        val navigation = education ?: return
        if (!navigation.leave(screen)) return
        currentOwner()?.let { navigation.open(it, enableNew = true, afterExit = true) }
    }

    internal fun leaveLocal() {
        education?.clear()
        _retaking.value = false
    }

    override fun onCleared() {
        education?.clear()
        super.onCleared()
    }

    init { viewModelScope.launch {
        try { openSavedAccount() }
        catch (e: CancellationException) { throw e }
        catch (_: Exception) { _error.value = "No se pudo abrir el perfil guardado. Reintenta." }
        finally { _busy.value = false }
    } }

    // A late practice reload must finish before a settings reload publishes the new level.
    private val refreshLock = kotlinx.coroutines.sync.Mutex()

    private suspend fun refresh(requireInventory: Boolean = false): MochiStateTransition? = refreshLock.withLock {
        refreshDashboard(requireInventory)
    }

    private suspend fun refreshDashboard(requireInventory: Boolean): MochiStateTransition? {
        val id = accountId
        if (_dashboard.value?.profile?.userId != id) {
            _dashboard.value = null
            _syncConnected.value = false
        }
        if (id == null) return null
        val paid = inventory.snapshot(id)
        // Broken credentials or an invalid/old wallet must not block offline education.
        _syncConnected.value=try {sync?.connected(id)==true}
        catch(e:CancellationException){throw e}
        catch(_:Exception){_syncStatus.value="La credencial local necesita recuperación; tus clases siguen disponibles.";false}
        var validWallet=false
        val wallet=if(_syncConnected.value)try {
            requireNotNull(repository.storedWallet(id)).also { validWallet = true }
        } catch(e:CancellationException){throw e}
          catch(_:Exception){_syncStatus.value="Actualiza el saldo desde Cuenta y sincronización.";com.example.data.local.LocalWallet()}
        else if (sync == null) repository.offlineWallet(id) else com.example.data.local.LocalWallet()
        // An empty fallback can display the profile but cannot confirm a paid inventory.
        if (requireInventory && sync != null) check(validWallet)
        val transition=if(validWallet)repository.reconcileWallet(id,wallet) else null
        val (profile, pet) = repository.dashboard(id)
        require(profile.userId.isNotBlank() && profile.grade.isNotBlank())
        val (topics, evaluations, hidden) = repository.learningSnapshot(id)
        if (accountId != id) return null
        val equipped=setOf(pet?.equippedSkin,pet?.equippedOutfit,pet?.equippedAccessory,pet?.equippedDecor)
        _dashboard.value = DashboardData(profile = profile.copy(eduCoins=wallet.balance,extraHints=wallet.hints,xpMultiplierRemaining=wallet.multipliers,
            streakProtectors=wallet.protectors,xp=wallet.xp,level=1+wallet.xp/200,streakDays=wallet.streak,
            lastActiveDate=wallet.day,dailyLessonsCompleted=wallet.dayCompleted), pet = pet, topics = topics, evaluations = evaluations,
            hiddenTopics = hidden,
            stagnationTopicId = LocalLearningRecommendation.reviewTopic(topics)?.id,
            inventory=wallet.inventory.map { it.copy(equipped=it.catalogId in equipped) },transactions=wallet.transactions)
        if (sync == null || validWallet) inventory.refreshed(paid)
        _practiceReload.value = null
        pet?.let { mochiAnimationController.syncFromPet(it) }
        return transition
    }

    private fun portableWork(block:suspend (KianiRoomSyncStore)->String) {
        val store=portableStore?:return
        if(_diagnostic.value.loading||_diagnostic.value.analyzing||!_busy.compareAndSet(false,true))return
        _syncStatus.value=null
        viewModelScope.launch {
            try {_syncStatus.value=block(store)}
            catch(e:CancellationException){throw e}
            catch(_:SyncConflict){_syncStatus.value="Hay otra cuenta o progreso distinto. No se sobrescribieron tus datos."}
            catch(_:PortableRecoveryKey.TooLarge){_syncStatus.value="Tu progreso supera el tamaño de una llave. Usa la copia por archivo en Opciones de archivo."}
            catch(_:Exception){_syncStatus.value="No se pudo completar. Comprueba tu llave o copia; no borres tus datos."}
            finally {_busy.value=false}
        }
    }
    internal fun copyRecoveryKey(copy:(String)->Unit)=portableWork {store ->
        val id=requireNotNull(accountId)
        require(store.activeId()==id)
        val raw=requireNotNull(store.snapshotForBackup())
        val key=kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default){PortableRecoveryKey.seal(raw)}
        copy(key)
        "Llave copiada. Guárdala en privado fuera de este teléfono."
    }
    internal fun recoverFromKey(key:String)=portableWork {store ->
        val raw=kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default){PortableRecoveryKey.open(key)}
        restorePortableProgress(store,raw)
        "Cuenta recuperada. Pulsa Volver para continuar."
    }
    internal fun exportPortable(resolver:android.content.ContentResolver,uri:android.net.Uri,key:String)=portableWork {store ->
        val id=requireNotNull(accountId)
        require(store.activeId()==id)
        val raw=requireNotNull(store.snapshotForBackup())
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val encrypted=PortableBackup.seal(key,raw)
            requireNotNull(resolver.openOutputStream(uri,"wt")).use {it.write(encrypted)}
            val readBack=requireNotNull(resolver.openInputStream(uri)).use {PortableBackup.readBounded(it)}
            check(encrypted.contentEquals(readBack))
        }
        "Copia cifrada guardada y comprobada. Conserva el archivo y la clave por separado."
    }
    internal fun importPortable(resolver:android.content.ContentResolver,uri:android.net.Uri,key:String)=portableWork {store ->
        val raw=kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val encrypted=requireNotNull(resolver.openInputStream(uri)).use {PortableBackup.readBounded(it)}
            PortableBackup.open(key,encrypted)
        }
        restorePortableProgress(store,raw)
        "Cuenta recuperada desde tu copia local. Pulsa Volver para continuar con tu progreso."
    }
    private suspend fun restorePortableProgress(store:KianiRoomSyncStore,raw:String) {
        education?.clear()
        val recovered=store.restorePortable(raw)
        accountId=recovered
        _registrationAvailable.value=false
        _dashboard.value=null;_syncConnected.value=false
        _diagnostic.value=DiagnosticUiState();_retaking.value=false;excluded.clear()
        _lesson.value=LessonSessionUiState();_minigame.value=MinigameUiState()
        refresh()
    }
    private fun syncWork(block:suspend (KianiSyncCoordinator)->Unit) {
        val client=sync ?: run { _syncStatus.value="Sincronización no configurada en esta versión.";return }
        if(!_busy.compareAndSet(false,true))return
        _syncStatus.value=null
        viewModelScope.launch {
            try { block(client); _syncStatus.value="Operación confirmada. Tu progreso local se conserva." }
            catch(e:CancellationException){throw e}
            catch(_:SyncConflict){_syncStatus.value="Hay cambios incompatibles. No se sobrescribió el progreso local."}
            catch(e:SyncHttpError){_syncStatus.value=when(e.status){401->"Sesión revocada o caducada. Recupera tu cuenta.";409->"Conflicto o beneficio no disponible.";429->"Límite temporal. Reintenta más tarde.";else->"El servicio rechazó la operación. No se modificará el saldo local sin confirmación."}}
            catch(_:Exception){_syncStatus.value="No se pudo confirmar la operación. Conserva tu código y vuelve a intentarlo."}
            finally {
                try { openSavedAccount() }
                catch(e:CancellationException){throw e}
                catch(_:Exception){_syncStatus.value="La lectura local necesita revisión; no se borraron datos."}
                finally { _busy.value=false }
            }
        }
    }
    internal fun enrollSync(kit:RecoveryKit,keyId:String)=syncWork { client ->
        val id=requireNotNull(accountId)
        if(client.connected(id))client.synchronize(id) else client.enroll(id,kit,keyId)
    }
    internal fun recoverSync(old:RecoveryKit,next:RecoveryKit)=syncWork { client ->
        education?.clear()
        val recovered=client.recover(old,next)
        if(accountId!=recovered){_dashboard.value=null;_syncConnected.value=false}
        accountId=recovered
        _diagnostic.value=DiagnosticUiState();_retaking.value=false;_lesson.value=LessonSessionUiState();_minigame.value=MinigameUiState()
        client.refreshWallet(requireNotNull(accountId))
    }
    fun synchronize()=syncWork { it.synchronize(requireNotNull(accountId)) }
    internal suspend fun academic(route:String,body:org.json.JSONObject):org.json.JSONObject {
        val client=requireNotNull(sync)
        val id=requireNotNull(accountId)
        check(_busy.compareAndSet(false,true))
        try { return client.academic(id,route,body) }
        finally { try { refresh() } finally { _busy.value=false } }
    }
    fun buy(item:ShopItem) {
        if(!EduCoinLedgerGuard.isCanonicalOffer(item)){_message.value="Artículo no válido.";return}
        if (sync != null && !_syncConnected.value) { remoteUnavailable(); return }
        val shown = _dashboard.value ?: return
        work {
            val id = requireNotNull(accountId)
            val owner = currentOwner() ?: return@work
            val confirmation = inventory.purchase(id) {
                val balance = if (sync == null) {
                    check(shown.profile?.userId == id)
                    val paid = repository.buyOffline(id, item.catalogId, shown.transactions.firstOrNull()?.id)
                    if (paid == null) {
                        refresh(requireInventory = true)
                        return@purchase PurchaseConfirmation(
                            "El saldo cambió. Revisa tus movimientos antes de volver a comprar. No se hizo otro cobro.", false)
                    }
                    paid
                } else {
                    sync.buy(id, item.catalogId)
                    null
                }
                purchaseConfirmation(item.name, balance) { refresh(requireInventory = true) }
            }
            if (owner != currentOwner()) return@work
            if (confirmation.needsReload) {
                val request = PracticeReload(owner, confirmation.message)
                _practiceReload.value = request
            } else {
                _message.value = confirmation.message
            }
        }
    }
    fun equip(item:InventoryItem) {
        if (item.userId != accountId) return
        if (sync != null && !_syncConnected.value) { remoteUnavailable(); return }
        work {
            val id = requireNotNull(accountId)
            val wallet = if (sync == null) repository.offlineWallet(id) else {
                sync.refreshWallet(id)
                repository.wallet(id)
            }
            _message.value = repository.equip(id, item.catalogId, wallet)
            refresh()
        }
    }

    private suspend fun openSavedAccount() {
        education?.clear()
        _registrationAvailable.value = false
        if (autoBackup != null) kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            autoBackup.restoreIfPresent()
        }
        val saved = repository.activeAccount()
        if (accountId != saved) {
            _recoveryNotice.value = null
            _dashboard.value = null
            _diagnostic.value = DiagnosticUiState()
            _retaking.value = false
            excluded.clear()
            _lesson.value = LessonSessionUiState()
            _minigame.value = MinigameUiState()
        }
        accountId = saved
        accountId?.let {
            repository.protectPreviousProgress(it)
            val notice = try {
                val report = repository.recoverPractices(it)
                if (report.pending == 0 && report.recovered == 0) null else RecoveryNotice(it, report)
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { RecoveryNotice(it, null) }
            if (accountId == it) _recoveryNotice.value = notice
        }
        if(accountId==null) {
            _dashboard.value=null
            _registrationAvailable.value=repository.registrationAvailable()
            if(!_registrationAvailable.value) _error.value="No se pudo identificar el perfil activo. Conservamos los datos guardados. Vuelve a intentar la lectura."
        } else refresh()
    }

    fun retryOpen() = work { openSavedAccount() }

    fun register(nickname: String, grade: String) = work {
        EducationLevels.requireValid(grade)
        check(_registrationAvailable.value)
        accountId = repository.register(nickname, grade)
        _registrationAvailable.value = false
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
        if (education != null && education.route.value != ProfileRoute.Classic) return
        val state = _diagnostic.value
        if (state.loading || state.analyzing || state.currentQuestion != null ||
            state.completedAnalysis != null || state.savedAnalysisAwaitingRefresh != null) return
        val id = accountId ?: return
        diagnosticWork {
            val answers = repository.loadAnswers(id)
            next(answers)
        }
    }

    fun openDiagnostic() {
        if (_busy.value || _diagnostic.value.loading || _diagnostic.value.analyzing) return
        education?.let { navigation ->
            if (navigation.route.value != ProfileRoute.Home) return
            val owner = currentOwner() ?: return
            navigation.open(owner, enableNew = true, retake = true)
            return
        }
        // Resume a paused test without discarding its durable checkpoint.
        if (_diagnostic.value.currentQuestion != null) { _retaking.value = true; return }
        if (_dashboard.value?.profile?.testCompleted == true) retake()
        else { _retaking.value = true; startDiagnostic() }
    }

    fun closeDiagnostic() {
        if (_diagnostic.value.loading || _diagnostic.value.analyzing) return
        _retaking.value = false
        if (education?.route?.value == ProfileRoute.Classic) {
            currentOwner()?.let { education.open(it, enableNew = true, afterExit = true) }
        }
    }

    fun retake() {
        if (education != null) return openDiagnostic()
        val id = accountId ?: return
        if (_busy.value || _diagnostic.value.loading || _diagnostic.value.analyzing) return
        if (_retaking.value) return
        _diagnostic.value = DiagnosticUiState()
        _retaking.value = true
        excluded.clear()
        diagnosticWork {
            val answers = repository.loadAnswers(id)
            next(answers)
        }
    }

    fun submit(option: DiagnosticOption) {
        if (education != null && education.route.value != ProfileRoute.Classic) return
        val state = _diagnostic.value
        if (state.loading || state.analyzing || state.completedAnalysis != null) return
        val question = state.currentQuestion ?: return
        val actual = question.options.firstOrNull { it == option } ?: return
        val record = DiagnosticAnswerRecord(question.stepIndex, question.categoryLabel, question.questionText,
            actual.text, actual.approachTag, actual.correctForMiniTask)
        if (!LocalDiagnosticQuestions.containsAnswer(record)) return
        val answers = controller.appendAnswerSafely(state.answers, record) ?: return
        val id = accountId ?: return
        _diagnostic.value = state.copy(pendingOption = actual)
        diagnosticWork {
            repository.saveAnswers(id, answers)
            _diagnostic.value = _diagnostic.value.copy(pendingOption = null)
            excluded.clear()
            next(answers)
        }
    }

    fun retryDiagnostic() {
        if (education != null && education.route.value != ProfileRoute.Classic) return
        val state = _diagnostic.value
        if (state.loading || state.analyzing) return
        val id = accountId ?: return
        if (state.savedAnalysisAwaitingRefresh != null) {
            diagnosticWork { refreshSavedAnalysis(id, state) }
            return
        }
        if (state.error != null && state.pendingOption != null) return submit(state.pendingOption)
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
                    error = if (_diagnostic.value.pendingOption != null)
                        "No se guardó tu respuesta. Vuelve a intentarlo antes de cerrar la aplicación."
                    else "No se pudo continuar el diagnóstico local. Reintenta.")
            }
        }
    }

    private suspend fun refreshSavedAnalysis(id: String, state: DiagnosticUiState) {
        val analysis = requireNotNull(state.savedAnalysisAwaitingRefresh)
        try {
            refresh()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            if (accountId == id) _diagnostic.value = state.copy(loading = false, analyzing = false,
                error = "Tu resultado ya está guardado. Vuelve a intentar cargar tu perfil.")
            return
        }
        if (accountId != id) return
        _diagnostic.value = DiagnosticUiState(completedAnalysis = analysis, answers = state.answers)
        _retaking.value = false
        enterEducation(retry = true)
    }

    private suspend fun next(answers: List<DiagnosticAnswerRecord>) {
        // Apply the same checkpoint validation on start, retake, submission and retry.
        // Fail closed without deleting or replacing persisted evidence.
        require(LocalDiagnosticQuestions.validCheckpoint(answers))
        val id = requireNotNull(accountId)
        val profile = requireNotNull(_dashboard.value?.profile)
        val decision = controller.evaluateNextStep(answers)
        if (decision.shouldFinalize) {
            _diagnostic.value = DiagnosticUiState(active = true, analyzing = true, answers = answers)
            val analysis = LocalLearningRecommendation.analyze(answers)
            try {
                repository.saveDiagnostic(id, analysis)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _diagnostic.value = DiagnosticUiState(active = true, answers = answers,
                    error = "Tus respuestas están guardadas. Vuelve a intentar guardar el resultado sin repetir las preguntas.")
                return
            }
            refreshSavedAnalysis(id, _diagnostic.value.copy(savedAnalysisAwaitingRefresh = analysis))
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
        if(item!=null) {
            if (sync != null && !_syncConnected.value) { remoteUnavailable(); return }
            val offer=ShopCatalog.byId(item.catalogId)?:return
            val expected=when(action){"feed_item"->ShopCategory.COMIDA;"give_gift"->ShopCategory.REGALO;"play_toy"->ShopCategory.JUGUETE;else->return}
            if(offer.category!=expected||item.userId!=accountId)return
            work {
                val id=requireNotNull(accountId)
                if (sync == null) {
                    val transition = repository.careWithOfflineItem(id, action, item.catalogId)
                    refresh()
                    presentCare(action, transition)
                } else if(action=="play_toy"){
                    sync.refreshWallet(id);val transition=repository.playOwnedToy(id,repository.wallet(id));refresh();presentCare(action,transition)
                } else {
                    sync.consume(id,item.catalogId)
                    val transition=refresh()
                    if(transition!=null)presentCare(action,transition) else _message.value="Consumo confirmado."
                }
            }
            return
        }
        work {
            val transition = repository.careTransition(requireNotNull(accountId), action)
            refresh()
            presentCare(action,transition)
        }
    }
    private fun presentCare(action:String,transition:MochiStateTransition){
        mochiAnimationController.dispatch(transition.animationEvent,transition.updatedPet)
        _mochiCareFeedback.value=MochiCareFeedback(action,++careAttempt,mochiAnimationState.value.eventSequenceId,transition.feedbackMessage)
        _message.value=transition.feedbackMessage
    }
    fun settings(nick: String, grade: String, goal: Int, passing: Double) = work {
        // Classic answer rows have no grade slot. Resume them at their original level.
        if (education?.homeEntry?.legacyInProgress == true && grade != currentOwner()?.grade) {
            _error.value = "Termina el diagnóstico pendiente antes de cambiar de nivel."
            return@work
        }
        repository.updateSettings(requireNotNull(accountId), nick, grade, goal, passing)
        refresh()
        _message.value = "Preferencias guardadas en este dispositivo."
    }
    fun addTopics(input: String, onDone: () -> Unit) = work {
        val count = repository.addTopics(requireNotNull(accountId), input)
        refresh()
        _message.value = if (count > 0) "Temas locales disponibles en Aprender." else
            "Contenido local disponible: " + OfflineLearningLibrary.cards.joinToString { it.title }
        if (count > 0) onDone()
    }
    fun restoreTopic(owner: String, topicId: String, onDone: () -> Unit) = work {
        if (accountId != owner) return@work
        val restored = repository.restoreTopic(owner, topicId)
        refresh()
        if (restored && accountId == owner) onDone()
    }

    fun hideTopic(id: String) = work { repository.hideTopic(requireNotNull(accountId), id); refresh() }

    internal suspend fun recordVerifiedPractice(
        owner: ProfileOwner,
        course: PracticeCourse, method: KaleMethod, correct: Int, total: Int, attemptId: String
    ): Result<Unit> {
        if (owner != currentOwner()) return Result.failure(IllegalStateException("El perfil o nivel de la práctica cambió."))
        return commitLocalPractice(
            write = {
                try {
                    repository.recordVerified(owner.account, VerifiedPracticeEvidence(course, method, correct, total, attemptId), owner.grade)
                } catch (full: android.database.sqlite.SQLiteFullException) {
                    throw com.example.ui.components.PracticeStorageFull(full)
                }
            },
            reload = { if (owner == currentOwner()) refresh() },
            onStaleDashboard = {
                if (owner == currentOwner()) {
                    _practiceReload.value = PracticeReload(owner)
                }
            }
        )
    }

    fun startLesson(topic: LearningTopic, index: Int, type: EvaluationType) {
        if (_lesson.value.loading || _minigame.value.loading || _lesson.value.lesson != null || _minigame.value.game != null) return
        val content = OfflineLearningLibrary.open(topic.id) ?: return remoteUnavailable()
        if (index != 0) return
        _lesson.value = content.privateSession(topic, type)
    }
    fun beginActivities(state: LessonSessionUiState) {
        if (state.lesson != null && state.showingIntro) _lesson.compareAndSet(state, state.copy(showingIntro = false))
    }
    fun hint(state: LessonSessionUiState) {
        state.revealHint(_lesson)
    }
    fun extraHint(state: LessonSessionUiState) {
        val id = accountId ?: return
        if (sync != null) return
        work {
            state.requestExtraHint(_lesson) { repository.useOfflineHint(id) }
            refresh()
        }
    }
    fun alternative(state: LessonSessionUiState) = state.toggleExample(_lesson)
    fun advanceLesson(state: LessonSessionUiState, correct: Boolean, score: Double, weak: String?) {
        val pending = state.submitActivity(_lesson, correct, score, weak) ?: return
        if (pending.loading) saveLesson(pending)
    }

    fun retryLessonSave(state: LessonSessionUiState) {
        state.retrySave(_lesson)?.let { saveLesson(it) }
    }

    private fun saveLesson(pending: LessonSessionUiState) {
        val lesson = requireNotNull(pending.lesson)
        val attempt = requireNotNull(pending.attemptId)
        viewModelScope.launch {
            val next = pending.finishPrivateSave(
                record = {
                    repository.saveFinalPractice(requireNotNull(accountId), attempt, lesson.topicId,
                        lesson.evaluationType, pending.correctCount, lesson.activities.size, pending.missedIndices)
                },
                refresh = { refresh() }
            )
            _lesson.compareAndSet(pending, next)
        }
    }
    fun closeLesson() {
        val current = _lesson.value
        if (!current.loading && !current.extraHintPending) _lesson.compareAndSet(current, LessonSessionUiState())
    }

    fun startGame(topic: LearningTopic) {
        if (_lesson.value.lesson != null || _minigame.value.game != null) return
        val content = OfflineLearningLibrary.open(topic.id) ?: return remoteUnavailable()
        _minigame.value = content.privateGame(topic)
    }
    fun advanceGame(submission: RoundSubmission) {
        val claimed = submission.claim(_minigame) ?: return
        if (claimed.loading) saveGame(claimed)
    }

    fun retryGame(state: MinigameUiState) {
        state.retryGameSave(_minigame)?.let { saveGame(it) }
    }

    private fun saveGame(claimed: MinigameUiState) {
        viewModelScope.launch {
            val next = claimed.finishGameSave({ attempt, game, correct ->
                repository.saveFinalPractice(requireNotNull(accountId), attempt, game.topicId,
                    EvaluationType.MINIJUEGO, correct, game.rounds.size, claimed.missedIndices)
            }, { refresh() })
            _minigame.compareAndSet(claimed, next)
        }
    }
    fun closeGame() { if (!_minigame.value.loading) { _minigame.value = MinigameUiState() } }
    fun onMochiAnimationCompleted(sequence: Long) {
        if (mochiAnimationState.value.eventSequenceId == sequence) mochiAnimationController.onClipCompleted()
    }
    fun remoteUnavailable() { _message.value = "Esta función necesita un servicio educativo autorizado; no se enviaron datos ni se modificaron Koins." }
    fun clearMessage() { _message.value = null }
}

internal class RecoveryNotice(val account: String, report: KianiEducationRepository.Recovery?) {
    val message = when {
        report == null -> "No pudimos comprobar tus resultados. Puedes seguir practicando. Lo intentaremos al abrir Kiani."
        report.pending > 0 -> "Resultados recuperados: ${report.recovered}. Pendientes: ${report.pending}. " +
            "Puedes seguir practicando. Reintentaremos al abrir Kiani."
        report.recovered == 1 -> "Recuperamos un resultado pendiente."
        else -> "Recuperamos ${report.recovered} resultados pendientes."
    }
}

internal data class PurchaseConfirmation(val message: String, val needsReload: Boolean)

internal suspend fun purchaseConfirmation(
    name: String, balance: Long?, refresh: suspend () -> Unit
): PurchaseConfirmation {
    val receipt = "Compra confirmada: $name." + when (balance) {
        null -> ""
        1L -> " Saldo: 1 Koin."
        else -> " Saldo: $balance Koins."
    }
    return try {
        refresh()
        PurchaseConfirmation(receipt, false)
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        PurchaseConfirmation("$receipt Actualiza el inventario. No repitas la compra.", true)
    }
}

internal suspend fun PracticeReload<ProfileOwner>.retryDashboard(
    current: () -> ProfileOwner?,
    sync: KianiSyncCoordinator?,
    reload: suspend (Boolean) -> Unit
): PracticeReload<ProfileOwner>? = retry(current) {
    val paid = purchaseReceipt != null
    if (paid) sync?.refreshWallet(owner.account)
    // A profile switch during the network request invalidates this dashboard update.
    if (current() == owner) reload(paid)
}

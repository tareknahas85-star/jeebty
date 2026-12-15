package com.jeebty.app.viewmodel

import android.Manifest
import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.jeebty.app.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant
import java.util.Locale
import java.util.UUID
import kotlin.math.abs

class JeebtyViewModel(application: Application) : AndroidViewModel(application) {
    private val db = JeebtyDatabase.getDatabase(application)
    private val dao = db.jeebtyDao()

    private val _transient = MutableStateFlow(TransientState())
    private var recorder: MediaRecorder? = null
    private var player: MediaPlayer? = null
    private var currentAudioFile: File? = null

    private data class TransientState(
        val fxChangePct1m: Double? = null,
        val fxLoading: Boolean = false,
        val isRecording: Boolean = false,
        val playingJobId: String? = null,
        val activeModal: ModalKind? = null,
        val modalSuggestion: ExpenseSuggestion? = null,
        val pendingJobToClearId: String? = null,
        val showSignInModal: Boolean = false,
        val showFxModal: Boolean = false,
        val showScanSourceDialog: Boolean = false,
        val toastMessage: String? = null,
        val toastIsError: Boolean = false,
        val undoTxId: String? = null,
        val displayCurrency: String = "USD",
        val reportMonth: String = LedgerUtils.currentMonthKey()
    )

    private val dbFlow = combine(
        dao.observeEnvelopes(),
        dao.observeTransactions(),
        dao.observeDebts(),
        dao.observeRules(),
        dao.observeJobs()
    ) { envs, txs, debts, rules, jobs -> DbBundle(envs, txs, debts, rules, jobs) }

    private val extraFlow = combine(
        dao.observeSharedEnvelope(),
        dao.observeSharedMembers(),
        dao.observePrefs(),
        FxRepository.observeOnline(application)
    ) { shared, members, prefs, online ->
        ExtraBundle(shared, members, prefs ?: UserPrefsEntity(), online)
    }

    val uiState: StateFlow<JeebtyUiState> = combine(dbFlow, extraFlow, _transient) { d, e, t ->
        JeebtyUiState(
            envelopes = d.envs,
            transactions = d.txs,
            debts = d.debts,
            rules = d.rules,
            jobs = d.jobs,
            sharedEnvelope = e.shared,
            sharedMembers = e.members,
            prefs = e.prefs,
            online = e.online,
            fxChangePct1m = t.fxChangePct1m,
            fxLoading = t.fxLoading,
            isRecording = t.isRecording,
            playingJobId = t.playingJobId,
            activeModal = t.activeModal,
            modalSuggestion = t.modalSuggestion,
            pendingJobToClearId = t.pendingJobToClearId,
            showSignInModal = t.showSignInModal,
            showFxModal = t.showFxModal,
            showScanSourceDialog = t.showScanSourceDialog,
            toastMessage = t.toastMessage,
            toastIsError = t.toastIsError,
            undoTxId = t.undoTxId,
            displayCurrency = t.displayCurrency,
            reportMonth = t.reportMonth
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), JeebtyUiState())

    private data class DbBundle(
        val envs: List<EnvelopeEntity>,
        val txs: List<TransactionEntity>,
        val debts: List<DebtEntity>,
        val rules: List<RuleEntity>,
        val jobs: List<JobEntity>
    )

    private data class ExtraBundle(
        val shared: SharedEnvelopeEntity?,
        val members: List<SharedMemberEntity>,
        val prefs: UserPrefsEntity,
        val online: Boolean
    )

    init {
        viewModelScope.launch {
            if (dao.getEnvelopesOnce().isEmpty()) {
                dao.upsertEnvelopes(JeebtyDatabase.DEFAULT_ENVELOPES)
            }
            if (dao.getPrefsOnce() == null) {
                dao.upsertPrefs(UserPrefsEntity())
            }
            refreshFx()
        }
        viewModelScope.launch {
            uiState.map { Triple(it.rules, it.prefs.fxMarket, it.transactions.size) }
                .distinctUntilChanged()
                .collect { (rules, fx, _) ->
                    if (fx != null && fx > 0 && rules.isNotEmpty()) {
                        applyRecurringRules(rules, fx)
                    }
                }
        }
    }

    fun showToast(msg: String, isError: Boolean = false) {
        _transient.update { it.copy(toastMessage = msg, toastIsError = isError) }
        viewModelScope.launch {
            delay(2800)
            _transient.update { if (it.toastMessage == msg) it.copy(toastMessage = null) else it }
        }
    }

    fun toggleDisplayCurrency(curr: String) = _transient.update { it.copy(displayCurrency = curr) }
    fun setReportMonth(month: String) = _transient.update { it.copy(reportMonth = month) }

    fun openModal(kind: ModalKind, suggestion: ExpenseSuggestion? = null, jobToClearId: String? = null) {
        _transient.update {
            it.copy(activeModal = kind, modalSuggestion = suggestion, pendingJobToClearId = jobToClearId)
        }
    }

    fun closeModal() = _transient.update {
        it.copy(activeModal = null, modalSuggestion = null, pendingJobToClearId = null)
    }

    fun openSignInModal() = _transient.update { it.copy(showSignInModal = true) }
    fun closeSignInModal() = _transient.update { it.copy(showSignInModal = false) }
    fun openFxModal() = _transient.update { it.copy(showFxModal = true) }
    fun closeFxModal() = _transient.update { it.copy(showFxModal = false) }
    fun openScanSourceDialog() = _transient.update { it.copy(showScanSourceDialog = true) }
    fun closeScanSourceDialog() = _transient.update { it.copy(showScanSourceDialog = false) }


    fun refreshFx() {
        viewModelScope.launch {
            _transient.update { it.copy(fxLoading = true) }
            val latest = FxRepository.fetchLatestFx()
            val change1m = FxRepository.fetchMonthlyChangePct()
            if (latest != null) {
                val curPrefs = dao.getPrefsOnce() ?: UserPrefsEntity()
                val oldMarket = curPrefs.fxMarket
                if (oldMarket != null && oldMarket > 0 && curPrefs.rateAlerts) {
                    val pct = (latest.market - oldMarket) / oldMarket * 100.0
                    if (abs(pct) >= curPrefs.alertThreshold) {
                        val dir = if (pct > 0) "طلع" else "نزل"
                        val msg = "سعر الدولار $dir ${String.format(Locale.US, "%.1f", abs(pct))}%"
                        showToast(msg)
                        postRateAlertNotification(msg)
                    }
                }
                dao.upsertPrefs(
                    curPrefs.copy(
                        fxMarket = latest.market,
                        fxOfficial = latest.official,
                        fxTimestamp = latest.timestamp,
                        fxFreshness = latest.freshness
                    )
                )
            }
            _transient.update { it.copy(fxChangePct1m = change1m ?: it.fxChangePct1m, fxLoading = false) }
        }
    }

    fun saveManualFx(marketStr: String, officialStr: String) {
        val m = marketStr.trim().replace(",", ".").toDoubleOrNull()
        if (m == null || m <= 0.0) {
            showToast("أدخل سعر سوق صحيح أكبر من صفر", true)
            return
        }
        val off = officialStr.trim().replace(",", ".").toDoubleOrNull()?.takeIf { it > 0.0 }
        viewModelScope.launch {
            val curPrefs = dao.getPrefsOnce() ?: UserPrefsEntity()
            val oldMarket = curPrefs.fxMarket
            if (oldMarket != null && oldMarket > 0 && curPrefs.rateAlerts) {
                val pct = (m - oldMarket) / oldMarket * 100.0
                if (abs(pct) >= curPrefs.alertThreshold) {
                    val dir = if (pct > 0) "طلع" else "نزل"
                    val msg = "سعر الدولار $dir ${String.format(Locale.US, "%.1f", abs(pct))}%"
                    showToast(msg)
                    postRateAlertNotification(msg)
                }
            }
            dao.upsertPrefs(
                curPrefs.copy(
                    fxMarket = m,
                    fxOfficial = off ?: curPrefs.fxOfficial,
                    fxTimestamp = Instant.now().toString(),
                    fxFreshness = "fresh"
                )
            )
            closeFxModal()
            showToast("انحفظ سعر الصرف")
        }
    }

    private fun postRateAlertNotification(msg: String) {
        val ctx = getApplication<Application>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val chId = "jeebty_fx_alerts"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(NotificationChannel(chId, "تنبيهات سعر الدولار", NotificationManager.IMPORTANCE_DEFAULT))
        }
        val notif = NotificationCompat.Builder(ctx, chId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("جيبتي · تنبيه السعر")
            .setContentText(msg)
            .setAutoCancel(true)
            .build()
        nm.notify(1001, notif)
    }

    private suspend fun applyRecurringRules(rules: List<RuleEntity>, fx: Double) {
        val month = LedgerUtils.currentMonthKey()
        val today = LedgerUtils.todayDateStr()
        val existingIds = dao.getTransactionsOnce().map { it.id }.toSet()
        val nowIso = Instant.now().toString()
        val toAdd = mutableListOf<TransactionEntity>()
        for (rule in rules) {
            val due = LedgerUtils.dueDateForRule(rule, month, today) ?: continue
            val txId = "recurring:${rule.id}:$month"
            if (txId in existingIds) continue
            toAdd += TransactionEntity(txId, "expense", rule.amount, rule.currency, fx, rule.envelopeId, note = rule.name, date = due, updatedAt = nowIso)
        }
        if (toAdd.isNotEmpty()) dao.upsertTransactions(toAdd)
    }

    fun saveTransactionModal(
        kind: ModalKind,
        amountStr: String,
        currency: String,
        fxStr: String,
        envelopeId: String,
        fromId: String,
        note: String,
        date: String,
        direction: String,
        dayStr: String,
        envKind: String,
        extraStr: String = ""
    ) {
        val amount = amountStr.trim().replace(",", ".").toDoubleOrNull()
        val rawFx = fxStr.trim().replace(",", ".").toDoubleOrNull()
        val marketFx = uiState.value.prefs.fxMarket ?: 0.0
        // fx = سعر الدولار بالليرة وقت العملية (للعرض المحوّل فقط)
        val fx = if (currency == "USD") (rawFx?.takeIf { it > 0.0 } ?: marketFx.takeIf { it > 0.0 } ?: 1.0)
                 else (rawFx?.takeIf { it > 0.0 } ?: marketFx.takeIf { it > 0.0 })
        if (kind != ModalKind.ENVELOPE && (amount == null || amount <= 0.0)) {
            showToast("اكتب مبلغ أكبر من صفر", true); return
        }
        val nowIso = Instant.now().toString()
        viewModelScope.launch {
            val txs = uiState.value.transactions
            var envs = uiState.value.envelopes
            // ظرف بعملة جديدة: يتنشأ تلقائياً بنفس اسم ونوع الظرف الأصلي
            suspend fun materialize(id: String, cur: String): String {
                if (!id.startsWith("new:")) return id
                val parts = id.split(":", limit = 3)
                val e = EnvelopeEntity(UUID.randomUUID().toString(), parts.getOrElse(1) { "" }, parts.getOrElse(2) { "variable" }, 0.0, nowIso, cur)
                dao.upsertEnvelope(e)
                envs = envs + e
                return e.id
            }
            val envelopeId = materialize(envelopeId, if (kind == ModalKind.EXCHANGE) LedgerUtils.otherCurrency(currency) else currency)
            fun envCur(id: String) = envs.firstOrNull { it.id == id }?.currency
            when (kind) {
                ModalKind.ALLOCATION -> {
                    val target = envs.firstOrNull { it.id == envelopeId }
                    if (target == null || target.currency != currency) { showToast("اختار ظرف بنفس العملة", true); return@launch }
                    if (amount!! > LedgerUtils.poolBalance(txs, currency) + 0.001) { showToast("المبلغ أكبر من الدخل غير الموزّع", true); return@launch }
                    dao.upsertTransaction(TransactionEntity(UUID.randomUUID().toString(), "allocation", amount, currency, fx ?: 0.0, envelopeId, note = note.trim(), date = date, updatedAt = nowIso))
                    showToast("توزّع المبلغ على الظرف")
                }
                ModalKind.TRANSFER -> {
                    if (fromId == envelopeId) { showToast("اختار ظرفين مختلفين", true); return@launch }
                    val fromEnv = envs.firstOrNull { it.id == fromId }
                    val toEnv = envs.firstOrNull { it.id == envelopeId }
                    if (fromEnv == null || toEnv == null || fromEnv.currency != toEnv.currency) { showToast("التحويل بين ظروف بنفس العملة. للعملة التانية استعمل «صرّفت»", true); return@launch }
                    if (amount!! > LedgerUtils.walletBalance(fromEnv, txs) + 0.001) { showToast("رصيد الظرف مو كافي", true); return@launch }
                    dao.upsertTransaction(TransactionEntity(UUID.randomUUID().toString(), "transfer", amount, fromEnv.currency, fx ?: 0.0, envelopeId, fromId = fromId, note = note.trim(), date = date, updatedAt = nowIso))
                    showToast("انحوّل المبلغ بين الظروف")
                }
                ModalKind.EXCHANGE -> {
                    val srcCur = currency
                    val dstCur = LedgerUtils.otherCurrency(srcCur)
                    val parsedReceived = extraStr.trim().replace(",", ".").toDoubleOrNull()?.takeIf { it > 0.0 }
                    val received = parsedReceived ?: rawFx?.takeIf { it > 0.0 }?.let { r ->
                        if (srcCur == "USD") amount!! * r else amount!! / r
                    }
                    if (received == null || received <= 0.0) { showToast("اكتب كم استلمت بالعملة التانية أو سعر الصرف", true); return@launch }
                    val srcOk = fromId == LedgerUtils.POOL || envCur(fromId) == srcCur
                    val dstOk = envelopeId == LedgerUtils.POOL || envCur(envelopeId) == dstCur
                    if (!srcOk || !dstOk) { showToast("اختار مصدر ووجهة بالعملات الصحيحة", true); return@launch }
                    val srcBal = if (fromId == LedgerUtils.POOL) LedgerUtils.poolBalance(txs, srcCur)
                                 else envs.firstOrNull { it.id == fromId }?.let { LedgerUtils.walletBalance(it, txs) } ?: 0.0
                    if (amount!! > srcBal + 0.001) { showToast("رصيدك من هالعملة مو كافي", true); return@launch }
                    // السعر الفعلي: ليرة لكل دولار (أو السعر المخصص إذا انكتب مباشرة)
                    val actualFx = if (parsedReceived != null) {
                        if (srcCur == "USD") received / amount else amount / received
                    } else rawFx!!
                    dao.upsertTransaction(TransactionEntity(UUID.randomUUID().toString(), "exchange", amount, srcCur, actualFx, envelopeId, fromId = fromId, note = note.trim(), date = date, updatedAt = nowIso, toAmount = received, marketFx = marketFx))
                    showToast("تم التصريف")
                }
                ModalKind.ENVELOPE -> {
                    if (note.isBlank()) { showToast("اكتب اسم الظرف", true); return@launch }
                    dao.upsertEnvelope(EnvelopeEntity(UUID.randomUUID().toString(), note.trim(), envKind, 0.0, nowIso, currency))
                    showToast("انضاف الظرف")
                }
                ModalKind.RULE -> {
                    if (note.isBlank()) { showToast("اكتب اسم المصروف", true); return@launch }
                    if (envCur(envelopeId) != currency) { showToast("اختار ظرف بنفس العملة", true); return@launch }
                    val day = (dayStr.toIntOrNull() ?: 1).coerceIn(1, 31)
                    dao.upsertRule(RuleEntity(UUID.randomUUID().toString(), note.trim(), amount!!, currency, day, envelopeId, true, nowIso, nowIso))
                    showToast("انضاف المصروف الثابت")
                }
                ModalKind.DEBT -> {
                    if (note.isBlank()) { showToast("اكتب اسم الشخص", true); return@launch }
                    val debtFx = rawFx?.takeIf { it > 0.0 } ?: marketFx.takeIf { it > 0.0 } ?: 1.0
                    dao.upsertDebt(DebtEntity(UUID.randomUUID().toString(), note.trim(), direction, amount!!, currency, debtFx, date, false, nowIso))
                    showToast("انسجّل الدين")
                }
                ModalKind.INCOME -> {
                    if (note.isBlank()) { showToast("اكتب اسم مصدر الدخل", true); return@launch }
                    dao.upsertTransaction(TransactionEntity(UUID.randomUUID().toString(), "income", amount!!, currency, fx ?: 0.0, LedgerUtils.POOL, note = note.trim(), date = date, updatedAt = nowIso))
                    showToast("انحفظ الدخل")
                }
                ModalKind.EXPENSE -> {
                    if (envCur(envelopeId) != currency) { showToast("اختار ظرف بنفس عملة المصروف", true); return@launch }
                    envs.firstOrNull { it.id == envelopeId }?.let { autoFund(it, amount!!, currency) }
                    dao.upsertTransaction(TransactionEntity(UUID.randomUUID().toString(), "expense", amount!!, currency, fx ?: 0.0, envelopeId, note = note.trim(), date = date, updatedAt = nowIso))
                    _transient.value.pendingJobToClearId?.let { dao.deleteJob(it) }
                    showToast("انحفظ المصروف")
                }
            }
            closeModal()
        }
    }
    fun editTransaction(id: String, amountStr: String, note: String, date: String, fxStr: String = "") {
        val amount = amountStr.trim().replace(",", ".").toDoubleOrNull()
        if (amount == null || amount <= 0.0) { showToast("اكتب مبلغ أكبر من صفر", true); return }
        val okDate = try { java.time.LocalDate.parse(date.trim()); true } catch (_: Exception) { false }
        if (!okDate) { showToast("التاريخ لازم يكون بهالشكل 2026-12-31", true); return }
        val parsedFx = if (fxStr.isBlank()) null else fxStr.trim().replace(",", ".").toDoubleOrNull()
        if (fxStr.isNotBlank() && (parsedFx == null || parsedFx <= 0.0)) {
            showToast("أدخل سعر صرف صحيح أكبر من صفر", true); return
        }
        viewModelScope.launch {
            val tx = dao.getTransactionsOnce().firstOrNull { it.id == id } ?: return@launch
            if (tx.kind == "income" && note.isBlank()) { showToast("اكتب اسم مصدر الدخل", true); return@launch }
            dao.upsertTransaction(tx.copy(amount = amount, note = note.trim(), date = date.trim(), fx = parsedFx ?: tx.fx, updatedAt = Instant.now().toString()))
            showToast("انحفظ التعديل")
            if (SupabaseClient.isSignedIn(getApplication())) syncNow(silent = true)
        }
    }

    fun editDebt(
        id: String,
        name: String,
        direction: String,
        amountStr: String,
        currency: String,
        fxStr: String,
        due: String,
        paid: Boolean
    ) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) { showToast("اكتب اسم الشخص", true); return }
        val amount = amountStr.trim().replace(",", ".").toDoubleOrNull()
        if (amount == null || amount <= 0.0) { showToast("اكتب مبلغ أكبر من صفر", true); return }
        val cleanDue = due.trim()
        if (cleanDue.isNotBlank()) {
            val okDue = try { java.time.LocalDate.parse(cleanDue); true } catch (_: Exception) { false }
            if (!okDue) { showToast("التاريخ لازم يكون بهالشكل 2026-12-31", true); return }
        }
        val parsedFx = if (fxStr.isBlank()) null else fxStr.trim().replace(",", ".").toDoubleOrNull()
        if (fxStr.isNotBlank() && (parsedFx == null || parsedFx <= 0.0)) {
            showToast("أدخل سعر صرف صحيح أكبر من صفر", true); return
        }
        viewModelScope.launch {
            val existing = dao.getDebtsOnce().firstOrNull { it.id == id } ?: return@launch
            val fallbackFx = uiState.value.prefs.fxMarket?.takeIf { it > 0.0 } ?: existing.fx
            dao.upsertDebt(
                existing.copy(
                    name = cleanName,
                    direction = direction,
                    amount = amount,
                    currency = currency,
                    fx = parsedFx ?: fallbackFx,
                    due = cleanDue,
                    paid = paid,
                    updatedAt = Instant.now().toString()
                )
            )
            showToast("انحفظ تعديل الدين")
            if (SupabaseClient.isSignedIn(getApplication())) syncNow(silent = true)
        }
    }

    fun deleteDebt(id: String) {
        viewModelScope.launch {
            val now = Instant.now().toString()
            dao.deleteDebt(id)
            SyncEngine.addDebtTombstones(getApplication(), listOf(id), now)
            showToast("انحذف الدين")
            if (SupabaseClient.isSignedIn(getApplication())) syncNow(silent = true)
        }
    }

    fun deleteTransaction(id: String) {
        viewModelScope.launch {
            val tx = dao.getTransactionsOnce().firstOrNull { it.id == id } ?: return@launch
            dao.upsertTransaction(tx.copy(deleted = true, updatedAt = Instant.now().toString()))
            showToast("انحذفت الحركة")
            if (SupabaseClient.isSignedIn(getApplication())) syncNow(silent = true)
        }
    }

    fun toggleRule(ruleId: String, enabled: Boolean) {
        viewModelScope.launch {
            val rule = uiState.value.rules.firstOrNull { it.id == ruleId } ?: return@launch
            dao.upsertRule(rule.copy(enabled = enabled, updatedAt = Instant.now().toString()))
        }
    }

    fun markDebtPaid(debtId: String) {
        viewModelScope.launch {
            val debt = uiState.value.debts.firstOrNull { it.id == debtId } ?: return@launch
            dao.upsertDebt(debt.copy(paid = true, updatedAt = Instant.now().toString()))
            showToast("انعلّم الدين كمسدّد")
        }
    }

    fun setDarkMode(dark: Boolean) {
        viewModelScope.launch {
            val cur = dao.getPrefsOnce() ?: UserPrefsEntity()
            dao.upsertPrefs(cur.copy(theme = if (dark) "dark" else "light"))
        }
    }

    fun setRateAlerts(enabled: Boolean) {
        viewModelScope.launch {
            val cur = dao.getPrefsOnce() ?: UserPrefsEntity()
            dao.upsertPrefs(cur.copy(rateAlerts = enabled))
        }
    }

    fun setAlertThreshold(value: Double) {
        if (value <= 0.0) return
        viewModelScope.launch {
            val cur = dao.getPrefsOnce() ?: UserPrefsEntity()
            dao.upsertPrefs(cur.copy(alertThreshold = value))
        }
    }

    fun signInAccount(name: String, email: String, password: String, isSignUp: Boolean) {
        val cleanName = name.trim()
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank() || password.length < 6) {
            showToast("اكتب البريد وكلمة سر (6 أحرف على الأقل)", true); return
        }
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            try {
                withContext(Dispatchers.IO) {
                    if (isSignUp) SupabaseClient.signUp(ctx, cleanEmail, password, cleanName)
                    else SupabaseClient.signIn(ctx, cleanEmail, password)
                }
            } catch (e: SbException) {
                showToast(e.userMessage, true); return@launch
            } catch (e: Exception) {
                showToast("ما في اتصال بالإنترنت", true); return@launch
            }
            val cur = dao.getPrefsOnce() ?: UserPrefsEntity()
            val displayName = cleanName.ifBlank { cur.name.ifBlank { cleanEmail.substringBefore("@") } }
            dao.upsertPrefs(cur.copy(account = cleanEmail, name = displayName, syncStatus = "جاري المزامنة…"))
            closeSignInModal()
            showToast("أهلاً $displayName")
            syncNow(silent = true)
        }
    }

    fun updateAccountName(newName: String) {
        viewModelScope.launch {
            val cur = dao.getPrefsOnce() ?: UserPrefsEntity()
            dao.upsertPrefs(cur.copy(name = newName))
        }
    }

    fun syncNow(silent: Boolean = false) {
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            val cur = dao.getPrefsOnce() ?: UserPrefsEntity()
            if (cur.account == "guest" || !SupabaseClient.isSignedIn(ctx)) {
                refreshFx(); showToast("سجّل دخولك لتتزامن بياناتك", true); return@launch
            }
            try {
                val res = withContext(Dispatchers.IO) { SyncEngine.sync(ctx, dao).also { SyncEngine.syncShared(ctx, dao) } }
                val nowIso = Instant.now().toString()
                val c2 = dao.getPrefsOnce() ?: cur
                dao.upsertPrefs(c2.copy(syncStatus = "متزامن مع حسابك · ${LedgerUtils.formatTimeAr(nowIso)}", lastSyncAt = nowIso))
                if (!silent) showToast("تمت المزامنة ($res)")
            } catch (e: SbException) {
                showToast(e.userMessage, true)
            } catch (e: Exception) {
                showToast("تعذّرت المزامنة: تأكد من الإنترنت", true)
            }
            refreshFx()
        }
    }

    fun deleteEnvelopes(ids: List<String>) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            val now = Instant.now().toString()
            dao.softDeleteTxForEnvelopes(ids, now)
            dao.deleteEnvelopes(ids)
            SyncEngine.addTombstones(getApplication<Application>(), ids, now)
            showToast("انحذف الظرف")
            if (SupabaseClient.isSignedIn(getApplication<Application>())) syncNow(silent = true)
        }
    }

    fun mergeGuestData() {
        viewModelScope.launch {
            val cur = dao.getPrefsOnce() ?: UserPrefsEntity()
            val nowIso = Instant.now().toString()
            dao.upsertPrefs(cur.copy(syncStatus = "متزامن مع حسابك · ${LedgerUtils.formatTimeAr(nowIso)}", lastSyncAt = nowIso))
            showToast("انضمّت بيانات الجهاز لحسابك")
        }
    }

    fun signOutAccount() {
        viewModelScope.launch {
            val cur = dao.getPrefsOnce() ?: UserPrefsEntity()
            SupabaseClient.clear(getApplication<Application>())
            dao.upsertPrefs(cur.copy(account = "guest", syncStatus = "محفوظ على الجهاز"))
            showToast("تم تسجيل الخروج")
        }
    }

    fun toggleSharedEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val cur = dao.getPrefsOnce() ?: UserPrefsEntity()
            dao.upsertPrefs(cur.copy(sharedEnabled = enabled))
        }
    }

    fun createLocalSharedEnvelope(name: String, budgetStr: String) {
        val budget = budgetStr.trim().replace(",", ".").toDoubleOrNull()
        if (name.isBlank() || budget == null || budget <= 0.0) {
            showToast("أدخل اسم الظرف وميزانية صالحة", true); return
        }
        val ctx = getApplication<Application>()
        if (!SupabaseClient.isSignedIn(ctx)) { showToast("سجّل دخولك أول لتنشئ ظرف مشترك", true); return }
        viewModelScope.launch {
            val ownerName = uiState.value.prefs.name.ifBlank { "أنا" }
            try {
                withContext(Dispatchers.IO) {
                    SupabaseClient.createShared(ctx, name.trim(), budget, "USD", ownerName)
                    SyncEngine.syncShared(ctx, dao)
                }
                showToast("صار الظرف جاهز، ابعت الكود لشريكك")
            } catch (e: SbException) { showToast(e.userMessage, true) }
            catch (e: Exception) { showToast("ما في اتصال بالإنترنت", true) }
        }
    }

    fun joinSharedByCode(code: String, memberName: String) {
        val trimmed = code.trim().uppercase()
        if (trimmed.length < 4) {
            showToast("أدخل رمز دعوة صحيح", true); return
        }
        val ctx = getApplication<Application>()
        if (!SupabaseClient.isSignedIn(ctx)) { showToast("سجّل دخولك أول لتنضم لظرف مشترك", true); return }
        viewModelScope.launch {
            val myName = memberName.trim().ifBlank { uiState.value.prefs.name.ifBlank { "شريك" } }
            try {
                withContext(Dispatchers.IO) {
                    SupabaseClient.joinShared(ctx, trimmed, myName)
                    SyncEngine.syncShared(ctx, dao)
                }
                showToast("انضمّيت للظرف المشترك")
            } catch (e: SbException) { showToast(e.userMessage, true) }
            catch (e: Exception) { showToast("ما في اتصال بالإنترنت", true) }
        }
    }

    fun updateSharedBudget(budgetStr: String) {
        val shared = uiState.value.sharedEnvelope ?: return
        val budget = budgetStr.trim().replace(",", ".").toDoubleOrNull()
        if (budget == null || budget < 0.0) {
            showToast("أدخل ميزانية صالحة", true); return
        }
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { SupabaseClient.updateBudget(ctx, shared.id, budget) }
                dao.upsertSharedEnvelope(shared.copy(budget = budget))
                showToast("انحفظت الميزانية")
            } catch (e: SbException) { showToast("بس صاحب الظرف بيعدّل الميزانية", true) }
            catch (e: Exception) { showToast("ما في اتصال بالإنترنت", true) }
        }
    }

    fun addSharedExpense(amountStr: String, currency: String, note: String) {
        val shared = uiState.value.sharedEnvelope ?: return
        val amount = amountStr.trim().replace(",", ".").toDoubleOrNull()
        if (amount == null || amount <= 0.0) {
            showToast("أدخل مبلغ أكبر من صفر", true); return
        }
        val fx = uiState.value.prefs.fxMarket ?: 1.0
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            val id = UUID.randomUUID().toString()
            val noteT = note.trim().ifBlank { shared.name }
            val date = LedgerUtils.todayDateStr()
            try {
                withContext(Dispatchers.IO) { SupabaseClient.addExpense(ctx, id, shared.id, amount, currency, noteT, date) }
            } catch (e: SbException) { showToast(e.userMessage, true); return@launch }
            catch (e: Exception) { showToast("ما في اتصال بالإنترنت", true); return@launch }
            dao.upsertTransaction(
                TransactionEntity(
                    id = id, kind = "expense", amount = amount, currency = currency, fx = fx,
                    envelopeId = "shared", note = noteT, date = date,
                    updatedAt = Instant.now().toString(), sharedId = shared.id
                )
            )
            showToast("انضاف المصروف للظرف المشترك")
        }
    }


    private fun queryDisplayName(uri: Uri): String {
        return try {
            val ctx = getApplication<Application>()
            ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) ?: "" else ""
            } ?: ""
        } catch (_: Exception) {
            ""
        }
    }

    fun queueReceiptFromUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val ctx = getApplication<Application>()
            val displayName = queryDisplayName(uri)
            val dir = File(ctx.filesDir, "media").apply { mkdirs() }
            val outFile = File(dir, "receipt_${System.currentTimeMillis()}.jpg")
            ctx.contentResolver.openInputStream(uri)?.use { inp ->
                outFile.outputStream().use { out -> inp.copyTo(out) }
            }
            enqueueAndAnalyzeMedia("receipt", outFile, "image/jpeg", displayName)
        }
    }

    fun queueReceiptFromFile(file: File) {
        viewModelScope.launch(Dispatchers.IO) {
            enqueueAndAnalyzeMedia("receipt", file, "image/jpeg", file.name)
        }
    }

    private suspend fun enqueueAndAnalyzeMedia(kind: String, file: File, mime: String, nameHint: String) {
        val jobId = UUID.randomUUID().toString()
        val initial = JobEntity(jobId, kind, file.absolutePath, mime, "processing")
        dao.upsertJob(initial)
        delay(220)
        val res = if (kind == "receipt") analyzeReceiptSmart(file, nameHint) else MediaAnalyzer.analyzeVoice(file)
        if (res.ok) {
            dao.upsertJob(
                initial.copy(
                    status = "ready",
                    resultAmount = res.amount,
                    resultCurrency = res.currency,
                    resultMerchant = res.merchant,
                    resultEnvelope = res.envelope,
                    resultDate = res.date,
                    resultItemsCount = res.itemsCount,
                    resultItemsJson = res.itemsJson,
                    error = ""
                )
            )
            withContext(Dispatchers.Main) {
                showToast(if (kind == "receipt") "انحفظت الفاتورة للمراجعة" else "انحفظ التسجيل للمراجعة")
            }
        } else {
            dao.upsertJob(initial.copy(status = "error", error = res.error))
            withContext(Dispatchers.Main) { showToast(res.error, true) }
        }
    }

    fun retryJob(jobId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = dao.getJobById(jobId) ?: return@launch
            dao.upsertJob(existing.copy(status = "processing", error = ""))
            delay(200)
            val file = File(existing.filePath)
            val res = if (existing.kind == "receipt") analyzeReceiptSmart(file, "") else MediaAnalyzer.analyzeVoice(file)
            if (res.ok) {
                dao.upsertJob(
                    existing.copy(
                        status = "ready",
                        resultAmount = res.amount,
                        resultCurrency = res.currency,
                        resultMerchant = res.merchant,
                        resultEnvelope = res.envelope,
                        resultDate = res.date,
                        resultItemsCount = res.itemsCount,
                        resultItemsJson = res.itemsJson,
                        error = ""
                    )
                )
                withContext(Dispatchers.Main) { showToast("تم تحليل الملف للمراجعة") }
            } else {
                dao.upsertJob(existing.copy(status = "error", error = res.error))
                withContext(Dispatchers.Main) { showToast(res.error, true) }
            }
        }
    }

    /** Gemini أولاً؛ وإذا ما توفر (بلا نت/حصة) منرجع للقراءة المحلية. */
    private fun analyzeReceiptSmart(file: File, hint: String): MediaAnalysisResult =
        GeminiReceipt.analyze(getApplication<Application>(), file) ?: MediaAnalyzer.analyzeReceipt(file, hint)

    /** إضافة أصناف الفاتورة كمصاريف، كل صنف بظرفو (مع سحب تلقائي من الدخل غير الموزّع إذا لزم). */
    fun addReceiptItems(jobId: String) {
        viewModelScope.launch {
            val job = dao.getJobById(jobId) ?: return@launch
            val cur = job.resultCurrency ?: "SYP"
            val arr = try { org.json.JSONArray(job.resultItemsJson) } catch (_: Exception) { org.json.JSONArray() }
            if (arr.length() == 0) { showToast("ما في أصناف واضحة؛ استعمل «أضف كمجموع».", true); return@launch }
            val market = uiState.value.prefs.fxMarket ?: 0.0
            val date = job.resultDate?.takeIf { it.isNotBlank() } ?: LedgerUtils.todayDateStr()
            var total = 0.0
            for (i in 0 until arr.length()) {
                val it = arr.getJSONObject(i)
                val amt = it.optDouble("amount", 0.0)
                if (amt <= 0.0) continue
                val envName = it.optString("category", "أخرى")
                val now = Instant.now().toString()
                var env = dao.getEnvelopesOnce().firstOrNull { e -> e.name == envName && e.currency == cur }
                if (env == null) {
                    val kind = if (envName == "إيجار") "fixed" else "variable"
                    env = EnvelopeEntity(UUID.randomUUID().toString(), envName, kind, 0.0, now, cur)
                    dao.upsertEnvelope(env)
                }
                autoFund(env, amt, cur)
                dao.upsertTransaction(TransactionEntity(UUID.randomUUID().toString(), "expense", amt, cur, market, env.id,
                    note = it.optString("name"), date = date, updatedAt = now))
                total += amt
            }
            dao.deleteJob(jobId)
            showToast("انضافت ${arr.length()} أصناف · ${LedgerUtils.formatMoney(total, cur)}")
        }
    }

    private var recognizer: android.speech.SpeechRecognizer? = null

    fun toggleVoiceRecording() {
        if (_transient.value.isRecording) {
            try { recognizer?.stopListening() } catch (_: Exception) {}
            return
        }
        val app = getApplication<Application>()
        if (!android.speech.SpeechRecognizer.isRecognitionAvailable(app)) {
            showToast("خدمة التعرّف على الصوت مو متوفرة على هالجهاز", true); return
        }
        try {
            recognizer?.destroy()
            val sr = android.speech.SpeechRecognizer.createSpeechRecognizer(app)
            sr.setRecognitionListener(object : android.speech.RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) { _transient.update { it.copy(isRecording = true) } }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
                override fun onError(error: Int) {
                    _transient.update { it.copy(isRecording = false) }
                    val msg = when (error) {
                        android.speech.SpeechRecognizer.ERROR_NO_MATCH, android.speech.SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "ما سمعت شي واضح، جرّب مرة تانية"
                        android.speech.SpeechRecognizer.ERROR_NETWORK, android.speech.SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "الصوت بحاجة نت هلأ"
                        android.speech.SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "اسمح بالميكروفون للتسجيل الصوتي"
                        else -> "تعذّر التعرّف على الصوت"
                    }
                    showToast(msg, true)
                }
                override fun onResults(results: Bundle?) {
                    _transient.update { it.copy(isRecording = false) }
                    val text = results?.getStringArrayList(android.speech.SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                    handleVoiceText(text)
                }
            })
            val intent = android.content.Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL, android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE, "ar-SY")
                putExtra(android.speech.RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            }
            recognizer = sr
            sr.startListening(intent)
            _transient.update { it.copy(isRecording = true) }
        } catch (_: Exception) {
            _transient.update { it.copy(isRecording = false) }
            showToast("تعذّر تشغيل الميكروفون", true)
        }
    }

    /** جملة صوتية → عملية مسجّلة مباشرة (مع زر تراجع). */
    fun handleVoiceText(text: String) {
        val r = VoiceParser.parse(text)
        if (r == null) { showToast("ما فهمت المبلغ من: «$text»", true); return }
        viewModelScope.launch {
            val cur = r.currency ?: "SYP"
            val envs = dao.getEnvelopesOnce()
            val market = uiState.value.prefs.fxMarket ?: 0.0
            val now = Instant.now().toString()
            val txId = UUID.randomUUID().toString()
            val today = LedgerUtils.todayDateStr()
            val label = LedgerUtils.formatMoney(r.amount, cur)
            if (r.isIncome) {
                dao.upsertTransaction(TransactionEntity(txId, "income", r.amount, cur, market, LedgerUtils.POOL, note = r.note.ifBlank { "دخل" }, date = today, updatedAt = now))
                showUndoToast("انسجّل دخل $label", txId)
                return@launch
            }
            var env = envs.firstOrNull { it.name == r.envelope && it.currency == cur }
            if (env == null) {
                val kind = envs.firstOrNull { it.name == r.envelope }?.kind ?: if (r.envelope == "إيجار") "fixed" else "variable"
                env = EnvelopeEntity(UUID.randomUUID().toString(), r.envelope, kind, 0.0, now, cur)
                dao.upsertEnvelope(env)
            }
            lastFundId = autoFund(env, r.amount, cur)
            dao.upsertTransaction(TransactionEntity(txId, "expense", r.amount, cur, market, env.id, note = r.note, date = today, updatedAt = now))
            val after = LedgerUtils.walletBalance(env, dao.getTransactionsOnce())
            val warn = if (after < -0.001) " (رصيد ظرف ${env.name} ناقص)" else ""
            showUndoToast("انسجّل $label · ${env.name}${if (r.note.isNotBlank()) " (${r.note})" else ""}$warn", txId)
        }
    }

    private var lastFundId: String? = null

    /** إذا رصيد الظرف ما بيكفي، منسحب الفرق من الدخل غير الموزّع (إن وُجد) كتوزيع تلقائي. */
    private suspend fun autoFund(env: EnvelopeEntity, amount: Double, cur: String): String? {
        val txs = dao.getTransactionsOnce()
        val shortfall = amount - LedgerUtils.walletBalance(env, txs)
        if (shortfall <= 0.0) return null
        val take = minOf(shortfall, LedgerUtils.poolBalance(txs, cur))
        if (take <= 0.0) return null
        val id = UUID.randomUUID().toString()
        dao.upsertTransaction(TransactionEntity(id, "allocation", take, cur, 0.0, env.id, note = "تلقائي", date = LedgerUtils.todayDateStr(), updatedAt = Instant.now().toString()))
        return id
    }

    private fun showUndoToast(msg: String, txId: String) {
        _transient.update { it.copy(toastMessage = msg, toastIsError = false, undoTxId = txId) }
        viewModelScope.launch {
            delay(5000)
            _transient.update { if (it.undoTxId == txId) it.copy(toastMessage = null, undoTxId = null) else it }
        }
    }

    fun undoLast() {
        val id = _transient.value.undoTxId ?: return
        viewModelScope.launch {
            val tx = dao.getTransactionsOnce().firstOrNull { it.id == id } ?: return@launch
            dao.upsertTransaction(tx.copy(deleted = true, updatedAt = Instant.now().toString()))
            lastFundId?.let { fid -> dao.getTransactionsOnce().firstOrNull { it.id == fid }?.let { f -> dao.upsertTransaction(f.copy(deleted = true, updatedAt = Instant.now().toString())) } }
            lastFundId = null
            _transient.update { it.copy(toastMessage = "تم التراجع", undoTxId = null) }
            delay(2000)
            _transient.update { if (it.toastMessage == "تم التراجع") it.copy(toastMessage = null) else it }
        }
    }
    fun togglePlayVoice(jobId: String) {
        if (_transient.value.playingJobId == jobId) {
            stopVoicePlayback()
            return
        }
        stopVoicePlayback()
        val job = uiState.value.jobs.firstOrNull { it.id == jobId } ?: return
        val file = File(job.filePath)
        if (!file.exists()) {
            showToast("ملف التسجيل غير موجود", true); return
        }
        try {
            val mp = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                prepare()
                setOnCompletionListener { stopVoicePlayback() }
                start()
            }
            player = mp
            _transient.update { it.copy(playingJobId = jobId) }
        } catch (_: Exception) {
            stopVoicePlayback()
            showToast("تعذّر تشغيل التسجيل", true)
        }
    }

    private fun stopVoicePlayback() {
        try {
            player?.stop()
            player?.release()
        } catch (_: Exception) {}
        player = null
        _transient.update { it.copy(playingJobId = null) }
    }

    fun deleteJob(id: String) {
        if (_transient.value.playingJobId == id) stopVoicePlayback()
        viewModelScope.launch { dao.deleteJob(id) }
    }

    fun exportExcel() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val s = uiState.value
                XlsxExporter.exportAndShare(getApplication(), LedgerUtils.todayDateStr(), s.transactions, s.envelopes, s.debts, s.rules)
                withContext(Dispatchers.Main) { showToast("تم تصدير ملف Excel") }
            } catch (_: Exception) {
                withContext(Dispatchers.Main) { showToast("تعذّر تصدير الملف", true) }
            }
        }
    }

    fun importExcel(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val imported = XlsxImporter.importFromUri(getApplication(), uri)
                if (imported.envelopes.isNotEmpty()) dao.upsertEnvelopes(imported.envelopes)
                if (imported.transactions.isNotEmpty()) dao.upsertTransactions(imported.transactions)
                if (imported.debts.isNotEmpty()) dao.upsertDebts(imported.debts)
                if (imported.rules.isNotEmpty()) dao.upsertRules(imported.rules)
                withContext(Dispatchers.Main) { showToast("رجعت بيانات النسخة الاحتياطية") }
            } catch (_: Exception) {
                withContext(Dispatchers.Main) { showToast("الملف مو نسخة جيبتي صالحة", true) }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopVoicePlayback()
        try { recorder?.release() } catch (_: Exception) {}
    }
}

package com.jeebty.app.viewmodel

import com.jeebty.app.data.*

enum class ModalKind {
    EXPENSE, INCOME, DEBT, ALLOCATION, TRANSFER, RULE, ENVELOPE, EXCHANGE
}

data class ExpenseSuggestion(
    val amount: Double? = null,
    val currency: String = "USD",
    val merchant: String = "",
    val envelope: String = "",
    val date: String = ""
)

data class JeebtyUiState(
    val envelopes: List<EnvelopeEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
    val debts: List<DebtEntity> = emptyList(),
    val rules: List<RuleEntity> = emptyList(),
    val jobs: List<JobEntity> = emptyList(),
    val sharedEnvelope: SharedEnvelopeEntity? = null,
    val sharedMembers: List<SharedMemberEntity> = emptyList(),
    val prefs: UserPrefsEntity = UserPrefsEntity(),
    val online: Boolean = true,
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

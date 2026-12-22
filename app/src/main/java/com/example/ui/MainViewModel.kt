package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccountStatus
import com.example.data.AdvisorMessage
import com.example.data.AiCreditRepository
import com.example.data.AppLanguage
import com.example.data.Bureau
import com.example.data.CredMitraRepository
import com.example.data.CreditAccount
import com.example.data.CreditHealthSummary
import com.example.data.CreditScoreEngine
import com.example.data.DisputeCase
import com.example.data.DisputeStatus
import com.example.data.IssueType
import com.example.data.ScoreSnapshot
import com.example.data.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "MainViewModel"

sealed interface DataUiState<out T> {
    data object Loading : DataUiState<Nothing>
    data class Success<T>(val data: T) : DataUiState<T>
    data class Error(val message: String) : DataUiState<Nothing>
}

sealed interface AiGenState {
    data object Idle : AiGenState
    data object Loading : AiGenState
    data class Streaming(val partialText: String) : AiGenState
    data class Success(val text: String) : AiGenState
    data class Error(val message: String) : AiGenState
}

class MainViewModel(
    private val repository: CredMitraRepository,
    private val aiRepository: AiCreditRepository = AiCreditRepository()
) : ViewModel() {

    init {
        val displayName = Firebase.auth.currentUser?.displayName.orEmpty()
        viewModelScope.launch {
            repository.ensureProfile(displayName)
        }
    }

    private fun unwrapFirestoreFlowError(
        error: Throwable,
        fallbackMessage: String
    ): DataUiState.Error {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        return DataUiState.Error(root.message ?: fallbackMessage)
    }

    val profileState: StateFlow<DataUiState<UserProfile?>> = repository.observeProfile()
        .map<UserProfile?, DataUiState<UserProfile?>> { DataUiState.Success(it) }
        .catch { emit(unwrapFirestoreFlowError(it, "Could not load profile.")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), DataUiState.Loading)

    val accountsState: StateFlow<DataUiState<List<CreditAccount>>> = repository.observeAccounts()
        .map<List<CreditAccount>, DataUiState<List<CreditAccount>>> { DataUiState.Success(it) }
        .catch { emit(unwrapFirestoreFlowError(it, "Could not load accounts.")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), DataUiState.Loading)

    val disputesState: StateFlow<DataUiState<List<DisputeCase>>> = repository.observeDisputes()
        .map<List<DisputeCase>, DataUiState<List<DisputeCase>>> { DataUiState.Success(it) }
        .catch { emit(unwrapFirestoreFlowError(it, "Could not load disputes.")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), DataUiState.Loading)

    val scoreHistoryState: StateFlow<DataUiState<List<ScoreSnapshot>>> = repository.observeScoreHistory()
        .map<List<ScoreSnapshot>, DataUiState<List<ScoreSnapshot>>> { DataUiState.Success(it) }
        .catch { emit(unwrapFirestoreFlowError(it, "Could not load score history.")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), DataUiState.Loading)

    val chatMessagesState: StateFlow<DataUiState<List<AdvisorMessage>>> = repository.observeChatMessages()
        .map<List<AdvisorMessage>, DataUiState<List<AdvisorMessage>>> { DataUiState.Success(it) }
        .catch { emit(unwrapFirestoreFlowError(it, "Could not load advisor chat.")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), DataUiState.Loading)

    val healthSummary: StateFlow<CreditHealthSummary> = accountsState
        .map { state ->
            when (state) {
                is DataUiState.Success -> CreditScoreEngine.calculate(state.data)
                else -> CreditScoreEngine.calculate(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), CreditScoreEngine.calculate(emptyList()))

    private val _selectedLanguage = MutableStateFlow(AppLanguage.HINGLISH)
    val selectedLanguage: StateFlow<AppLanguage> = _selectedLanguage.asStateFlow()

    private val _chatAiState = MutableStateFlow<AiGenState>(AiGenState.Idle)
    val chatAiState: StateFlow<AiGenState> = _chatAiState.asStateFlow()

    private val _disputeDraftState = MutableStateFlow<AiGenState>(AiGenState.Idle)
    val disputeDraftState: StateFlow<AiGenState> = _disputeDraftState.asStateFlow()

    private val _recoveryPlanState = MutableStateFlow<AiGenState>(AiGenState.Idle)
    val recoveryPlanState: StateFlow<AiGenState> = _recoveryPlanState.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    init {
        viewModelScope.launch {
            profileState.collect { st ->
                if (st is DataUiState.Success && st.data != null) {
                    _selectedLanguage.value = AppLanguage.safeValueOf(st.data.preferredLanguage)
                }
            }
        }
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    fun resetDisputeDraft() {
        _disputeDraftState.value = AiGenState.Idle
    }

    fun resetRecoveryPlan() {
        _recoveryPlanState.value = AiGenState.Idle
    }

    private fun currentProfile(): UserProfile? =
        (profileState.value as? DataUiState.Success)?.data

    private fun currentAccounts(): List<CreditAccount> =
        (accountsState.value as? DataUiState.Success)?.data.orEmpty()

    private fun currentMessages(): List<AdvisorMessage> =
        (chatMessagesState.value as? DataUiState.Success)?.data.orEmpty()

    fun setLanguage(language: AppLanguage) {
        _selectedLanguage.value = language
        val profile = currentProfile() ?: return
        viewModelScope.launch {
            repository.updateProfile(
                displayName = profile.displayName,
                panMasked = profile.panMasked,
                preferredLanguage = language,
                targetScore = profile.targetScore.toInt()
            )
        }
    }

    fun updateProfileDetails(name: String, panMasked: String, targetScore: Int, language: AppLanguage) {
        _selectedLanguage.value = language
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateProfile(name, panMasked, language, targetScore)
            _isBusy.value = false
            _snackbarMessage.value = if (res.isSuccess) "Profile updated" else "Failed: ${res.exceptionOrNull()?.message}"
        }
    }

    fun loadSamplePortfolio() {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.loadSampleIndianPortfolio()
            _isBusy.value = false
            _snackbarMessage.value = if (res.isSuccess) {
                "Sample credit report loaded! Try Error Scanner & AI Advisor."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to load sample report."
            }
        }
    }

    fun saveAccount(account: CreditAccount, existingId: String? = null) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.saveAccount(account, existingId)
            _isBusy.value = false
            if (res.isSuccess) {
                _snackbarMessage.value = if (existingId.isNullOrBlank()) "Account added" else "Account updated"
                recordLatestScorePoint()
            } else {
                _snackbarMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Could not save account."
            }
        }
    }

    fun markAccountPaid(account: CreditAccount) {
        viewModelScope.launch {
            val res = repository.markAccountPaid(account)
            if (res.isSuccess) {
                _snackbarMessage.value = "${account.lenderName} marked paid! Score refreshed."
                recordLatestScorePoint()
            } else {
                _snackbarMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Update failed."
            }
        }
    }

    fun deleteAccount(accountId: String) {
        viewModelScope.launch {
            val res = repository.deleteAccount(accountId)
            _snackbarMessage.value = if (res.isSuccess) "Account deleted" else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun recordCurrentScoreSnapshot() {
        viewModelScope.launch {
            val summary = healthSummary.value
            if (summary.score < 300) {
                _snackbarMessage.value = "Add at least one account to record a score snapshot."
                return@launch
            }
            val label = SimpleDateFormat("MMM yy", Locale.ENGLISH).format(Date())
            val res = repository.addScoreSnapshot(summary.score, label, summary.utilizationPct)
            _snackbarMessage.value = if (res.isSuccess) "Score ${summary.score} saved to trend!" else "Could not save snapshot."
        }
    }

    private suspend fun recordLatestScorePoint() {
        val accounts = currentAccounts()
        if (accounts.isEmpty()) return
        val summary = CreditScoreEngine.calculate(accounts)
        if (summary.score in 300..900) {
            val label = SimpleDateFormat("MMM yy", Locale.ENGLISH).format(Date())
            repository.addScoreSnapshot(summary.score, label, summary.utilizationPct)
        }
    }

    fun sendAdvisorMessage(rawPrompt: String) {
        val prompt = rawPrompt.trim()
        if (prompt.isEmpty() || _chatAiState.value is AiGenState.Loading || _chatAiState.value is AiGenState.Streaming) return

        val lang = _selectedLanguage.value
        val existingHistory = currentMessages()
        val portfolioContext = CreditScoreEngine.buildProfileSummaryContext(
            currentProfile(),
            healthSummary.value,
            currentAccounts()
        )

        viewModelScope.launch {
            _chatAiState.value = AiGenState.Loading
            repository.addChatMessage("USER", prompt, lang)
            try {
                val reply = aiRepository.streamAdvisorReply(
                    userMessage = prompt,
                    history = existingHistory,
                    portfolioContext = portfolioContext,
                    language = lang,
                    onPartial = { partial ->
                        _chatAiState.value = AiGenState.Streaming(partial)
                    }
                )
                if (reply.isNotBlank()) {
                    repository.addChatMessage("ASSISTANT", reply, lang)
                    _chatAiState.value = AiGenState.Idle
                } else {
                    _chatAiState.value = AiGenState.Error("AI returned an empty response. Please try again.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI advisor timed out", e)
                _chatAiState.value = AiGenState.Error("Response timed out. Please check your connection and try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI advisor failed", e)
                _chatAiState.value = AiGenState.Error(e.localizedMessage ?: "AI Advisor is unavailable right now.")
            }
        }
    }

    fun generateRecoveryPlan() {
        val lang = _selectedLanguage.value
        val profile = currentProfile()
        val target = profile?.targetScore?.toInt() ?: 780
        val context = CreditScoreEngine.buildProfileSummaryContext(profile, healthSummary.value, currentAccounts())

        viewModelScope.launch {
            _recoveryPlanState.value = AiGenState.Loading
            try {
                val plan = aiRepository.streamRecoveryPlan(
                    portfolioContext = context,
                    targetScore = target,
                    language = lang,
                    onPartial = { partial ->
                        _recoveryPlanState.value = AiGenState.Streaming(partial)
                    }
                )
                if (plan.isNotBlank()) {
                    _recoveryPlanState.value = AiGenState.Success(plan)
                } else {
                    _recoveryPlanState.value = AiGenState.Error("Could not generate recovery plan.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Recovery plan timed out", e)
                _recoveryPlanState.value = AiGenState.Error("Plan generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Recovery plan failed", e)
                _recoveryPlanState.value = AiGenState.Error(e.localizedMessage ?: "Failed to generate recovery plan.")
            }
        }
    }

    fun clearChat() {
        val msgs = currentMessages()
        if (msgs.isEmpty()) return
        viewModelScope.launch {
            val res = repository.clearChatMessages(msgs)
            _snackbarMessage.value = if (res.isSuccess) "Chat cleared" else "Could not clear chat"
        }
    }

    fun generateDisputeLetter(
        lenderName: String,
        accountMask: String,
        bureau: Bureau,
        issueType: IssueType,
        extraDetails: String
    ) {
        val profile = currentProfile()
        val lang = _selectedLanguage.value
        viewModelScope.launch {
            _disputeDraftState.value = AiGenState.Loading
            try {
                val letter = aiRepository.streamDisputeLetter(
                    userName = profile?.displayName.orEmpty(),
                    panMasked = profile?.panMasked.orEmpty(),
                    lenderName = lenderName,
                    accountMask = accountMask,
                    bureau = bureau,
                    issueType = issueType,
                    extraDetails = extraDetails,
                    language = lang,
                    onPartial = { partial ->
                        _disputeDraftState.value = AiGenState.Streaming(partial)
                    }
                )
                if (letter.isNotBlank()) {
                    _disputeDraftState.value = AiGenState.Success(letter)
                } else {
                    _disputeDraftState.value = AiGenState.Error("Could not generate dispute letter.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Dispute letter timed out", e)
                _disputeDraftState.value = AiGenState.Error("Dispute drafting timed out. Try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Dispute letter failed", e)
                _disputeDraftState.value = AiGenState.Error(e.localizedMessage ?: "Failed to draft letter.")
            }
        }
    }

    fun saveDisputeCase(
        accountId: String,
        lenderName: String,
        bureau: Bureau,
        issueType: IssueType,
        letterText: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.createDispute(accountId, lenderName, bureau, issueType, letterText)
            _isBusy.value = false
            _snackbarMessage.value = if (res.isSuccess) "Dispute saved to tracker" else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun advanceDisputeStatus(dispute: DisputeCase) {
        val next = when (dispute.parsedStatus) {
            DisputeStatus.DRAFT -> DisputeStatus.SUBMITTED
            DisputeStatus.SUBMITTED -> DisputeStatus.UNDER_REVIEW
            DisputeStatus.UNDER_REVIEW -> DisputeStatus.RESOLVED
            DisputeStatus.RESOLVED -> return
        }
        viewModelScope.launch {
            val res = repository.updateDisputeStatus(dispute.id, next)
            _snackbarMessage.value = if (res.isSuccess) "Status moved to ${next.label}" else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun deleteDispute(disputeId: String) {
        viewModelScope.launch {
            val res = repository.deleteDispute(disputeId)
            _snackbarMessage.value = if (res.isSuccess) "Dispute removed" else res.exceptionOrNull()?.localizedMessage
        }
    }
}

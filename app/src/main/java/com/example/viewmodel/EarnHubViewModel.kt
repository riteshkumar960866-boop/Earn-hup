package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccountStatus
import com.example.data.AppConfig
import com.example.data.CoinTransaction
import com.example.data.EarnHubRepository
import com.example.data.EarningTask
import com.example.data.PayoutMethod
import com.example.data.TaskClaim
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WithdrawalRequest
import com.example.data.friendlyMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class PanelMode {
    USER,
    ADMIN
}

@OptIn(ExperimentalCoroutinesApi::class)
class EarnHubViewModel(
    private val repository: EarnHubRepository,
    val currentUserId: String
) : ViewModel() {

    private val _panelMode = MutableStateFlow(PanelMode.USER)
    val panelMode: StateFlow<PanelMode> = _panelMode.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events: SharedFlow<String> = _events.asSharedFlow()

    val isAdmin: StateFlow<Boolean> = repository.observeAdminStatus(currentUserId)
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Admin check failed", error)
            emit(false)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = repository.isBootstrappedAdmin()
        )

    val appConfig: StateFlow<AppConfig> = repository.observeAppConfig()
        .catch { error ->
            val firestoreError = error.findFirestoreError()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Config stream error", firestoreError ?: error)
            emit(AppConfig())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = AppConfig()
        )

    val userProfile: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).toUiState("Failed to load profile")

    val activeTasks: StateFlow<UiState<List<EarningTask>>> =
        repository.observeActiveTasks().toUiState("Failed to load tasks")

    val myClaims: StateFlow<UiState<List<TaskClaim>>> =
        repository.observeMyClaims(currentUserId).toUiState("Failed to load task claims")

    val myWithdrawals: StateFlow<UiState<List<WithdrawalRequest>>> =
        repository.observeMyWithdrawals(currentUserId).toUiState("Failed to load withdrawals")

    val myTransactions: StateFlow<UiState<List<CoinTransaction>>> =
        repository.observeMyTransactions(currentUserId).toUiState("Failed to load coin history")

    // Admin-only streams gated behind isAdmin == true so regular users never hit PERMISSION_DENIED
    val adminTasks: StateFlow<UiState<List<EarningTask>>> =
        isAdmin.flatMapLatest { admin ->
            if (admin) repository.observeAllTasks().toUiStateFlow("Failed to load all tasks")
            else flowOf(UiState.Success(emptyList()))
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val adminUsers: StateFlow<UiState<List<UserProfile>>> =
        isAdmin.flatMapLatest { admin ->
            if (admin) repository.observeAllUsers().toUiStateFlow("Failed to load users")
            else flowOf(UiState.Success(emptyList()))
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val adminClaims: StateFlow<UiState<List<TaskClaim>>> =
        isAdmin.flatMapLatest { admin ->
            if (admin) repository.observeAllClaims().toUiStateFlow("Failed to load claims")
            else flowOf(UiState.Success(emptyList()))
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val adminWithdrawals: StateFlow<UiState<List<WithdrawalRequest>>> =
        isAdmin.flatMapLatest { admin ->
            if (admin) repository.observeAllWithdrawals().toUiStateFlow("Failed to load payouts")
            else flowOf(UiState.Success(emptyList()))
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val adminIds: StateFlow<Set<String>> =
        isAdmin.flatMapLatest { admin ->
            if (admin) {
                repository.observeAllAdmins().catch { error ->
                    if (error is CancellationException && error.findFirestoreError() == null) throw error
                    emit(emptySet())
                }
            } else {
                flowOf(emptySet())
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptySet())

    val todayDateKey: String
        get() = repository.todayDateKey()

    init {
        viewModelScope.launch {
            repository.ensureUserProfile()
                .onFailure { emitEvent(it.friendlyMessage("Could not initialize your wallet profile.")) }
            if (repository.isBootstrappedAdmin()) {
                repository.ensureDefaultAppConfig()
            }
        }
        viewModelScope.launch {
            isAdmin.collect { admin ->
                if (!admin && _panelMode.value == PanelMode.ADMIN) {
                    _panelMode.value = PanelMode.USER
                } else if (admin) {
                    repository.ensureDefaultAppConfig()
                }
            }
        }
    }

    fun switchPanel(mode: PanelMode) {
        if (mode == PanelMode.ADMIN && !isAdmin.value) return
        _panelMode.value = mode
    }

    // --- USER ACTIONS ---

    fun claimDailyBonus() {
        val bonus = appConfig.value.dailyBonusCoins
        if (bonus <= 0L) {
            emitEvent("Daily bonus is currently paused by Admin.")
            return
        }
        runAction(
            block = { repository.claimDailyBonus(bonus) },
            successMessage = "+$bonus coins added! Daily bonus claimed."
        )
    }

    fun submitTaskClaim(task: EarningTask, proofNote: String) {
        val profile = (userProfile.value as? UiState.Success)?.data ?: run {
            emitEvent("Profile is still loading. Please try again.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            try {
                repository.submitTaskClaim(task, profile, proofNote)
                    .onSuccess { autoApproved ->
                        val msg = if (autoApproved) {
                            "+${task.rewardCoins} coins credited instantly!"
                        } else {
                            "Claim submitted! Waiting for Admin approval."
                        }
                        emitEvent(msg)
                    }
                    .onFailure { emitEvent(it.friendlyMessage("Could not claim task.")) }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun requestWithdrawal(coins: Long, method: PayoutMethod, destination: String) {
        val profile = (userProfile.value as? UiState.Success)?.data ?: run {
            emitEvent("Profile is still loading. Please try again.")
            return
        }
        val minCoins = appConfig.value.minWithdrawalCoins
        runAction(
            block = { repository.requestWithdrawal(profile, coins, method, destination, minCoins) },
            successMessage = "Withdrawal request for $coins coins submitted!"
        )
    }

    fun updateProfile(displayName: String, payoutNote: String) {
        runAction(
            block = { repository.updateOwnProfile(displayName, payoutNote) },
            successMessage = "Profile updated."
        )
    }

    // --- ADMIN ACTIONS ---

    fun saveAppConfig(config: AppConfig) {
        runAction(
            block = { repository.saveAppConfig(config) },
            successMessage = "App settings saved and live for all users."
        )
    }

    fun toggleMaintenanceMode(enabled: Boolean) {
        val next = appConfig.value.copy(maintenanceMode = enabled)
        runAction(
            block = { repository.saveAppConfig(next) },
            successMessage = if (enabled) "Maintenance mode enabled." else "Maintenance mode disabled."
        )
    }

    fun upsertTask(task: EarningTask) {
        runAction(
            block = { repository.upsertTask(task) },
            successMessage = if (task.id.isBlank()) "New task published!" else "Task updated."
        )
    }

    fun toggleTaskActive(task: EarningTask, active: Boolean) {
        runAction(
            block = { repository.toggleTaskActive(task.id, active) },
            successMessage = if (active) "Task activated." else "Task paused."
        )
    }

    fun deleteTask(taskId: String) {
        runAction(
            block = { repository.deleteTask(taskId) },
            successMessage = "Task deleted."
        )
    }

    fun seedStarterTasks() {
        runAction(
            block = { repository.seedStarterTasks() },
            successMessage = "4 starter tasks added!"
        )
    }

    fun reviewClaim(claim: TaskClaim, approve: Boolean, note: String) {
        runAction(
            block = { repository.reviewClaim(claim, approve, note) },
            successMessage = if (approve) {
                "Approved! +${claim.rewardCoins} coins credited to ${claim.userName}."
            } else {
                "Claim rejected."
            }
        )
    }

    fun reviewWithdrawal(request: WithdrawalRequest, approve: Boolean, note: String) {
        runAction(
            block = { repository.reviewWithdrawal(request, approve, note) },
            successMessage = if (approve) {
                "Payout approved for ${request.userName}."
            } else {
                "Payout rejected and ${request.coins} coins refunded."
            }
        )
    }

    fun adjustUserCoins(user: UserProfile, delta: Long, reason: String) {
        runAction(
            block = { repository.adjustUserCoins(user, delta, reason) },
            successMessage = "Updated ${user.displayName}'s coin balance."
        )
    }

    fun setUserStatus(user: UserProfile, status: AccountStatus) {
        runAction(
            block = { repository.setUserStatus(user.effectiveId, status) },
            successMessage = "${user.displayName} marked ${status.displayLabel}."
        )
    }

    fun setAdminRole(user: UserProfile, grant: Boolean) {
        runAction(
            block = { repository.setAdminRole(user, grant) },
            successMessage = if (grant) {
                "${user.displayName} is now an Admin."
            } else {
                "Admin access removed from ${user.displayName}."
            }
        )
    }

    private fun runAction(
        block: suspend () -> Result<Unit>,
        successMessage: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                block()
                    .onSuccess { emitEvent(successMessage) }
                    .onFailure { emitEvent(it.friendlyMessage()) }
            } finally {
                _isBusy.value = false
            }
        }
    }

    private fun emitEvent(message: String) {
        _events.tryEmit(message)
    }

    private fun <T> Flow<T>.toUiStateFlow(fallbackMessage: String): Flow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = error.findFirestoreError()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, fallbackMessage, root)
                emit(UiState.Error(root.friendlyMessage(fallbackMessage)))
            }

    private fun <T> Flow<T>.toUiState(fallbackMessage: String): StateFlow<UiState<T>> =
        toUiStateFlow(fallbackMessage).stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    private fun Throwable.findFirestoreError(): FirebaseFirestoreException? =
        generateSequence(this) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    private companion object {
        const val TAG = "EarnHubVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}

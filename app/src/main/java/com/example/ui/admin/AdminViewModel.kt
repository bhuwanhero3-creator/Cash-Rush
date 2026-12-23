package com.example.ui.admin

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppSettings
import com.example.data.Participant
import com.example.data.Tournament
import com.example.data.TournamentRepository
import com.example.data.TournamentStatus
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WalletTransaction
import com.example.data.friendlyFirestoreMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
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

sealed interface AdminAccessState {
    data object Checking : AdminAccessState
    data object Authorized : AdminAccessState
    data object Denied : AdminAccessState
}

@OptIn(ExperimentalCoroutinesApi::class)
class AdminViewModel(
    private val repository: TournamentRepository,
    val currentUserId: String
) : ViewModel() {

    private val refreshTrigger = MutableStateFlow(0)

    private val _accessState = MutableStateFlow<AdminAccessState>(AdminAccessState.Checking)
    val accessState: StateFlow<AdminAccessState> = _accessState.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _busyAction = MutableStateFlow(false)
    val busyAction: StateFlow<Boolean> = _busyAction.asStateFlow()

    private val _selectedRosterTournamentId = MutableStateFlow<String?>(null)

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events: SharedFlow<String> = _events.asSharedFlow()

    init {
        verifyAdminAccess()
    }

    fun verifyAdminAccess() {
        viewModelScope.launch {
            _accessState.value = AdminAccessState.Checking
            val allowed = repository.checkIsAdmin()
            _accessState.value = if (allowed) AdminAccessState.Authorized else AdminAccessState.Denied
        }
    }

    val tournaments: StateFlow<UiState<List<Tournament>>> = refreshTrigger
        .flatMapLatest {
            repository.observeTournaments()
                .map<List<Tournament>, UiState<List<Tournament>>> { UiState.Success(it) }
                .catch { error -> emit(handleStreamError("tournaments", error)) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val allTransactions: StateFlow<UiState<List<WalletTransaction>>> = refreshTrigger
        .flatMapLatest {
            repository.observeAllTransactionsAdmin()
                .map<List<WalletTransaction>, UiState<List<WalletTransaction>>> { UiState.Success(it) }
                .catch { error -> emit(handleStreamError("transactions", error)) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val allUsers: StateFlow<UiState<List<UserProfile>>> = refreshTrigger
        .flatMapLatest {
            repository.observeAllUsersAdmin()
                .map<List<UserProfile>, UiState<List<UserProfile>>> { UiState.Success(it) }
                .catch { error -> emit(handleStreamError("players", error)) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val appSettings: StateFlow<AppSettings> = refreshTrigger
        .flatMapLatest {
            repository.observeAppSettings()
                .catch { error ->
                    val fs = findFirestoreError(error)
                    if (fs == null && error is CancellationException) throw error
                    Log.w(TAG, "Error observing app settings", fs ?: error)
                    emit(AppSettings())
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppSettings())

    val rosterParticipants: StateFlow<UiState<List<Participant>>> = _selectedRosterTournamentId
        .flatMapLatest { tid ->
            if (tid == null) flowOf(UiState.Success(emptyList()))
            else repository.observeParticipantsAdmin(tid)
                .map<List<Participant>, UiState<List<Participant>>> { UiState.Success(it) }
                .catch { error -> emit(handleStreamError("participants", error)) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    fun selectRosterTournament(tournamentId: String?) {
        _selectedRosterTournamentId.value = tournamentId
    }

    fun refreshAll() {
        if (_isRefreshing.value) return
        viewModelScope.launch {
            _isRefreshing.value = true
            refreshTrigger.value += 1
            delay(650L)
            _isRefreshing.value = false
            _events.tryEmit("Admin console refreshed")
        }
    }

    fun saveTournament(tournament: Tournament, existingId: String?, onSuccess: () -> Unit) {
        if (_busyAction.value) return
        viewModelScope.launch {
            _busyAction.value = true
            val result = repository.saveTournamentAdmin(tournament, existingId)
            _busyAction.value = false
            result.onSuccess {
                _events.tryEmit(if (existingId == null) "Custom room published!" else "Room updated!")
                onSuccess()
            }.onFailure { err ->
                _events.tryEmit(friendlyFirestoreMessage(err, "Failed to save room."))
            }
        }
    }

    fun updateTournamentStatus(tournamentId: String, status: TournamentStatus) {
        if (_busyAction.value) return
        viewModelScope.launch {
            _busyAction.value = true
            val result = repository.updateTournamentStatusAdmin(tournamentId, status)
            _busyAction.value = false
            result.onSuccess {
                _events.tryEmit("Room marked ${status.label}")
            }.onFailure { err ->
                _events.tryEmit(friendlyFirestoreMessage(err, "Status update failed."))
            }
        }
    }

    fun releaseRoomCredentials(
        tournamentId: String,
        roomId: String,
        roomPassword: String,
        note: String,
        onSuccess: () -> Unit
    ) {
        if (_busyAction.value) return
        viewModelScope.launch {
            _busyAction.value = true
            val result = repository.releaseRoomCredentialsAdmin(tournamentId, roomId, roomPassword, note)
            _busyAction.value = false
            result.onSuccess {
                _events.tryEmit("Room ID & Password released to joined players!")
                onSuccess()
            }.onFailure { err ->
                _events.tryEmit(friendlyFirestoreMessage(err, "Could not release credentials."))
            }
        }
    }

    fun deleteTournament(tournamentId: String) {
        if (_busyAction.value) return
        viewModelScope.launch {
            _busyAction.value = true
            val result = repository.deleteTournamentAdmin(tournamentId)
            _busyAction.value = false
            result.onSuccess {
                _events.tryEmit("Room deleted")
            }.onFailure { err ->
                _events.tryEmit(friendlyFirestoreMessage(err, "Failed to delete room."))
            }
        }
    }

    fun processTransaction(txId: String, approve: Boolean, note: String, onSuccess: () -> Unit = {}) {
        if (_busyAction.value) return
        viewModelScope.launch {
            _busyAction.value = true
            val result = repository.processTransactionAdmin(txId, approve, note)
            _busyAction.value = false
            result.onSuccess {
                _events.tryEmit(if (approve) "Transaction approved & balance updated!" else "Transaction rejected.")
                onSuccess()
            }.onFailure { err ->
                _events.tryEmit(friendlyFirestoreMessage(err, "Failed to process request."))
            }
        }
    }

    fun adjustUserWallet(
        user: UserProfile,
        isDepositWallet: Boolean,
        isCredit: Boolean,
        amountText: String,
        reason: String,
        onSuccess: () -> Unit
    ) {
        if (_busyAction.value) return
        val amount = amountText.trim().toLongOrNull() ?: 0L
        viewModelScope.launch {
            _busyAction.value = true
            val result = repository.adjustUserWalletAdmin(
                targetUserId = user.userId,
                targetDisplayName = user.displayName,
                isDepositWallet = isDepositWallet,
                isCredit = isCredit,
                amount = amount,
                reason = reason
            )
            _busyAction.value = false
            result.onSuccess {
                _events.tryEmit("Updated ${user.displayName}'s wallet.")
                onSuccess()
            }.onFailure { err ->
                _events.tryEmit(friendlyFirestoreMessage(err, "Wallet adjustment failed."))
            }
        }
    }

    fun toggleUserBan(user: UserProfile) {
        if (_busyAction.value) return
        viewModelScope.launch {
            _busyAction.value = true
            val next = !user.banned
            val result = repository.toggleUserBanAdmin(user.userId, next)
            _busyAction.value = false
            result.onSuccess {
                _events.tryEmit(if (next) "${user.displayName} banned." else "${user.displayName} unbanned.")
            }.onFailure { err ->
                _events.tryEmit(friendlyFirestoreMessage(err, "Could not update account status."))
            }
        }
    }

    fun awardParticipant(
        tournament: Tournament,
        participant: Participant,
        killsText: String,
        placementText: String,
        prizeText: String,
        isWinner: Boolean,
        onSuccess: () -> Unit
    ) {
        if (_busyAction.value) return
        val kills = killsText.trim().toLongOrNull() ?: 0L
        val placement = placementText.trim().toLongOrNull() ?: 0L
        val prize = prizeText.trim().toLongOrNull() ?: 0L
        viewModelScope.launch {
            _busyAction.value = true
            val result = repository.awardParticipantResultAdmin(
                tournamentId = tournament.id,
                tournamentTitle = tournament.title,
                participantUid = participant.userId,
                participantIgn = participant.freeFireName,
                kills = kills,
                placement = placement,
                prizeAmount = prize,
                isWinner = isWinner
            )
            _busyAction.value = false
            result.onSuccess {
                _events.tryEmit("Awarded Rs. $prize to ${participant.freeFireName}!")
                onSuccess()
            }.onFailure { err ->
                _events.tryEmit(friendlyFirestoreMessage(err, "Failed to save match result."))
            }
        }
    }

    fun saveAppSettings(settings: AppSettings) {
        if (_busyAction.value) return
        viewModelScope.launch {
            _busyAction.value = true
            val result = repository.saveAppSettings(settings)
            _busyAction.value = false
            result.onSuccess {
                _events.tryEmit("Settings saved live for all players!")
            }.onFailure { err ->
                _events.tryEmit(friendlyFirestoreMessage(err, "Failed to save settings."))
            }
        }
    }

    private fun handleStreamError(label: String, error: Throwable): UiState.Error {
        val fs = findFirestoreError(error)
        if (fs == null && error is CancellationException) throw error
        val root = fs ?: error
        Log.w(TAG, "Error observing $label", root)
        return UiState.Error(friendlyFirestoreMessage(root, "Failed to load $label."))
    }

    private fun findFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    private companion object {
        const val TAG = "AdminVM"
    }
}

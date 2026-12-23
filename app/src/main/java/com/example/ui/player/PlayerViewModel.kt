package com.example.ui.player

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppSettings
import com.example.data.JoinedMatch
import com.example.data.RoomSecret
import com.example.data.Tournament
import com.example.data.TournamentRepository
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class PlayerViewModel(
    private val repository: TournamentRepository,
    val currentUserId: String
) : ViewModel() {

    private val refreshTrigger = MutableStateFlow(0)

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _busyAction = MutableStateFlow(false)
    val busyAction: StateFlow<Boolean> = _busyAction.asStateFlow()

    private val _roomSecretCache = MutableStateFlow<Map<String, RoomSecret?>>(emptyMap())
    val roomSecretCache: StateFlow<Map<String, RoomSecret?>> = _roomSecretCache.asStateFlow()

    private val _secretLoadingIds = MutableStateFlow<Set<String>>(emptySet())
    val secretLoadingIds: StateFlow<Set<String>> = _secretLoadingIds.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events: SharedFlow<String> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            val profileResult = repository.ensureUserProfile()
            profileResult.onFailure { err ->
                _events.tryEmit(friendlyFirestoreMessage(err, "Unable to sync player profile."))
            }
            _isAdmin.value = repository.checkIsAdmin()
        }
    }

    val userProfile: StateFlow<UiState<UserProfile?>> = refreshTrigger
        .flatMapLatest {
            repository.observeUserProfile(currentUserId)
                .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
                .catch { error -> emit(handleStreamError("profile", error)) }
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

    val tournaments: StateFlow<UiState<List<Tournament>>> = refreshTrigger
        .flatMapLatest {
            repository.observeTournaments()
                .map<List<Tournament>, UiState<List<Tournament>>> { UiState.Success(it) }
                .catch { error -> emit(handleStreamError("tournaments", error)) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val joinedMatches: StateFlow<UiState<List<JoinedMatch>>> = refreshTrigger
        .flatMapLatest {
            repository.observeJoinedMatches(currentUserId)
                .map<List<JoinedMatch>, UiState<List<JoinedMatch>>> { UiState.Success(it) }
                .catch { error -> emit(handleStreamError("joined matches", error)) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val transactions: StateFlow<UiState<List<WalletTransaction>>> = refreshTrigger
        .flatMapLatest {
            repository.observeUserTransactions(currentUserId)
                .map<List<WalletTransaction>, UiState<List<WalletTransaction>>> { UiState.Success(it) }
                .catch { error -> emit(handleStreamError("transactions", error)) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    fun refreshAll() {
        if (_isRefreshing.value) return
        viewModelScope.launch {
            _isRefreshing.value = true
            repository.ensureUserProfile()
            _isAdmin.value = repository.checkIsAdmin()
            refreshTrigger.value += 1
            delay(650L)
            _isRefreshing.value = false
            _events.tryEmit("Arena data refreshed")
        }
    }

    fun joinTournament(
        tournamentId: String,
        freeFireName: String,
        freeFireUid: String,
        onSuccess: (Long) -> Unit
    ) {
        if (_busyAction.value) return
        viewModelScope.launch {
            _busyAction.value = true
            val result = repository.joinTournament(tournamentId, freeFireName, freeFireUid)
            _busyAction.value = false
            result.onSuccess { slot ->
                val currentProfile = (userProfile.value as? UiState.Success)?.data
                if (currentProfile != null &&
                    (currentProfile.freeFireName != freeFireName.trim() || currentProfile.freeFireUid != freeFireUid.trim())
                ) {
                    repository.updatePlayerProfile(
                        displayName = currentProfile.displayName.ifBlank { "Player" },
                        freeFireName = freeFireName.trim(),
                        freeFireUid = freeFireUid.trim(),
                        esewaId = currentProfile.esewaId
                    )
                }
                _events.tryEmit("Joined room successfully! Your slot is #$slot.")
                onSuccess(slot)
            }.onFailure { err ->
                _events.tryEmit(friendlyFirestoreMessage(err, "Could not join room."))
            }
        }
    }

    fun loadRoomSecret(tournamentId: String) {
        if (_secretLoadingIds.value.contains(tournamentId)) return
        viewModelScope.launch {
            _secretLoadingIds.value = _secretLoadingIds.value + tournamentId
            val result = repository.getRoomSecret(tournamentId)
            _secretLoadingIds.value = _secretLoadingIds.value - tournamentId
            result.onSuccess { secret ->
                _roomSecretCache.value = _roomSecretCache.value + (tournamentId to secret)
                if (secret == null) {
                    _events.tryEmit("Room ID & password have not been released yet.")
                }
            }.onFailure { err ->
                _events.tryEmit(friendlyFirestoreMessage(err, "Could not load room credentials."))
            }
        }
    }

    fun submitDeposit(
        amountText: String,
        esewaSenderId: String,
        referenceCode: String,
        onSuccess: () -> Unit
    ) {
        if (_busyAction.value) return
        val amount = amountText.trim().toLongOrNull() ?: 0L
        val minDeposit = appSettings.value.minDeposit
        viewModelScope.launch {
            _busyAction.value = true
            val result = repository.submitDepositRequest(amount, esewaSenderId, referenceCode, minDeposit)
            _busyAction.value = false
            result.onSuccess {
                _events.tryEmit("eSewa deposit submitted! Admin will verify & credit shortly.")
                onSuccess()
            }.onFailure { err ->
                _events.tryEmit(friendlyFirestoreMessage(err, "Deposit request failed."))
            }
        }
    }

    fun submitWithdraw(
        amountText: String,
        esewaReceiverId: String,
        availableWinning: Long,
        onSuccess: () -> Unit
    ) {
        if (_busyAction.value) return
        val amount = amountText.trim().toLongOrNull() ?: 0L
        val minWithdraw = appSettings.value.minWithdraw
        viewModelScope.launch {
            _busyAction.value = true
            val result = repository.submitWithdrawRequest(amount, esewaReceiverId, availableWinning, minWithdraw)
            _busyAction.value = false
            result.onSuccess {
                _events.tryEmit("eSewa withdrawal request submitted for Rs. $amount.")
                onSuccess()
            }.onFailure { err ->
                _events.tryEmit(friendlyFirestoreMessage(err, "Withdrawal request failed."))
            }
        }
    }

    fun saveProfile(
        displayName: String,
        freeFireName: String,
        freeFireUid: String,
        esewaId: String,
        onSuccess: () -> Unit = {}
    ) {
        if (_busyAction.value) return
        viewModelScope.launch {
            _busyAction.value = true
            val result = repository.updatePlayerProfile(displayName, freeFireName, freeFireUid, esewaId)
            _busyAction.value = false
            result.onSuccess {
                _events.tryEmit("Profile saved")
                onSuccess()
            }.onFailure { err ->
                _events.tryEmit(friendlyFirestoreMessage(err, "Could not save profile."))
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
        const val TAG = "PlayerVM"
    }
}

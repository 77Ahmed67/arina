package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.GameRepository
import com.example.data.model.GameMode
import com.example.data.model.GameRoom
import com.example.data.model.LeaderboardEntry
import com.example.data.model.LootRarity
import com.example.data.model.LootReward
import com.example.data.model.MatchRecord
import com.example.data.model.PowerUpType
import com.example.data.model.UserProfile
import com.example.data.model.WeaponConfig
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@OptIn(ExperimentalCoroutinesApi::class)
class GameViewModel(
    private val repository: GameRepository,
    val currentUserId: String,
    initialDisplayName: String?,
) : ViewModel() {

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _activeRoomCode = MutableStateFlow<String?>(null)
    val activeRoomCode: StateFlow<String?> = _activeRoomCode.asStateFlow()

    private val _revealedLoot = MutableStateFlow<LootReward?>(null)
    val revealedLoot: StateFlow<LootReward?> = _revealedLoot.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            Log.w(TAG, "Profile stream error", fsErr ?: error)
            emit(UiState.Error((fsErr ?: error).localizedMessage ?: "تعذر تحميل ملف اللاعب"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val weaponConfigs: StateFlow<Map<String, WeaponConfig>> = repository.observeWeaponConfigs(currentUserId)
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            Log.w(TAG, "Weapons stream error", fsErr ?: error)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

    val matchHistory: StateFlow<List<MatchRecord>> = repository.observeMatchHistory(currentUserId)
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            Log.w(TAG, "Matches stream error", fsErr ?: error)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> = repository.observeLeaderboard()
        .map<List<LeaderboardEntry>, UiState<List<LeaderboardEntry>>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            Log.w(TAG, "Leaderboard stream error", fsErr ?: error)
            emit(UiState.Error((fsErr ?: error).localizedMessage ?: "تعذر تحميل لوحة المتصدرين"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val activeRoom: StateFlow<GameRoom?> = _activeRoomCode
        .flatMapLatest { code ->
            if (code.isNullOrBlank()) flowOf(null)
            else repository.observeRoom(code)
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    Log.w(TAG, "Room stream error", fsErr ?: error)
                    emit(null)
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val myActiveRooms: StateFlow<List<GameRoom>> = repository.observeMyRooms(currentUserId)
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            Log.w(TAG, "My rooms stream error", fsErr ?: error)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    init {
        viewModelScope.launch {
            repository.ensureProfileExists(currentUserId, initialDisplayName)
                .onFailure { _toastMessage.value = it.localizedMessage ?: "خطأ في تهيئة الملف" }
        }
    }

    fun currentProfileOrNull(): UserProfile? = (profileState.value as? UiState.Success)?.data

    fun consumeToast() {
        _toastMessage.value = null
    }

    fun dismissLootReveal() {
        _revealedLoot.value = null
    }

    fun claimDailyReward() {
        val profile = currentProfileOrNull() ?: return
        viewModelScope.launch {
            _isBusy.value = true
            repository.claimDailyReward(profile)
                .onSuccess { _toastMessage.value = it }
                .onFailure { _toastMessage.value = it.localizedMessage }
            _isBusy.value = false
        }
    }

    fun equipWeapon(weaponId: String, isPrimary: Boolean) {
        viewModelScope.launch {
            repository.selectWeaponSlot(weaponId, isPrimary)
                .onSuccess {
                    _toastMessage.value = if (isPrimary) "تم تجهيز السلاح الأساسي" else "تم تجهيز السلاح الثانوي"
                }
                .onFailure { _toastMessage.value = it.localizedMessage }
        }
    }

    fun selectPowerUp(powerUp: PowerUpType) {
        viewModelScope.launch {
            repository.selectPowerUp(powerUp)
                .onSuccess { _toastMessage.value = "تم اختيار: ${powerUp.titleAr}" }
                .onFailure { _toastMessage.value = it.localizedMessage }
        }
    }

    fun unlockWeapon(weaponId: String) {
        val profile = currentProfileOrNull() ?: return
        viewModelScope.launch {
            _isBusy.value = true
            repository.unlockWeapon(profile, weaponId)
                .onSuccess { _toastMessage.value = "تم فتح السلاح بنجاح!" }
                .onFailure { _toastMessage.value = it.localizedMessage }
            _isBusy.value = false
        }
    }

    fun saveGunsmithConfig(weaponId: String, newConfig: WeaponConfig, costCoins: Long) {
        val profile = currentProfileOrNull() ?: return
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateWeaponConfig(profile, weaponId, newConfig, costCoins)
                .onSuccess { _toastMessage.value = "تم حفظ تعديلات السلاح" }
                .onFailure { _toastMessage.value = it.localizedMessage }
            _isBusy.value = false
        }
    }

    fun buyLootBox(rarity: LootRarity) {
        val profile = currentProfileOrNull() ?: return
        viewModelScope.launch {
            _isBusy.value = true
            repository.buyLootBox(profile, rarity)
                .onSuccess { _toastMessage.value = "تم شراء صندوق ${rarity.titleAr}" }
                .onFailure { _toastMessage.value = it.localizedMessage }
            _isBusy.value = false
        }
    }

    fun openLootBox(rarity: LootRarity) {
        val profile = currentProfileOrNull() ?: return
        viewModelScope.launch {
            _isBusy.value = true
            repository.openLootBox(profile, rarity, weaponConfigs.value)
                .onSuccess { reward -> _revealedLoot.value = reward }
                .onFailure { _toastMessage.value = it.localizedMessage }
            _isBusy.value = false
        }
    }

    fun createRoom(mode: GameMode, onReady: (String) -> Unit) {
        val profile = currentProfileOrNull() ?: return
        viewModelScope.launch {
            _isBusy.value = true
            repository.createRoom(profile, mode)
                .onSuccess { code ->
                    _activeRoomCode.value = code
                    onReady(code)
                }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "تعذر إنشاء الغرفة" }
            _isBusy.value = false
        }
    }

    fun joinRoom(code: String, onReady: (String) -> Unit) {
        val profile = currentProfileOrNull() ?: return
        viewModelScope.launch {
            _isBusy.value = true
            repository.joinRoom(profile, code)
                .onSuccess { joinedCode ->
                    _activeRoomCode.value = joinedCode
                    onReady(joinedCode)
                }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "تعذر الانضمام للغرفة" }
            _isBusy.value = false
        }
    }

    fun openExistingRoom(code: String) {
        _activeRoomCode.value = code
    }

    fun clearActiveRoom() {
        _activeRoomCode.value = null
    }

    fun switchTeam(team: String) {
        val room = activeRoom.value ?: return
        viewModelScope.launch {
            repository.switchTeam(room, team)
                .onFailure { _toastMessage.value = it.localizedMessage }
        }
    }

    fun startRoomMatch() {
        val room = activeRoom.value ?: return
        viewModelScope.launch {
            repository.startRoomMatch(room.id)
                .onFailure { _toastMessage.value = it.localizedMessage }
        }
    }

    fun leaveOrCloseRoom(onDone: () -> Unit) {
        val room = activeRoom.value
        if (room == null) {
            _activeRoomCode.value = null
            onDone()
            return
        }
        viewModelScope.launch {
            repository.leaveOrCloseRoom(room)
            _activeRoomCode.value = null
            onDone()
        }
    }

    fun reportRoomHit(targetUid: String, damage: Long, scoreAdd: Long, isElimination: Boolean) {
        val room = activeRoom.value ?: return
        viewModelScope.launch {
            repository.reportRoomHit(room, targetUid, damage, scoreAdd, isElimination)
        }
    }

    fun finishRoomMatch(winnerUid: String, winnerTeam: String) {
        val room = activeRoom.value ?: return
        viewModelScope.launch {
            repository.finishRoomMatch(room, winnerUid, winnerTeam)
        }
    }

    fun recordMatchResult(
        mode: GameMode,
        won: Boolean,
        kills: Int,
        score: Int,
        waveReached: Int,
        weaponUsed: String,
        roomCode: String = "",
    ) {
        val profile = currentProfileOrNull() ?: return
        viewModelScope.launch {
            repository.recordMatchResult(profile, mode, won, kills, score, waveReached, weaponUsed, roomCode)
                .onSuccess { _toastMessage.value = "نتائج المعركة: $it" }
                .onFailure { _toastMessage.value = it.localizedMessage }
        }
    }

    private companion object {
        const val TAG = "GameViewModel"
    }
}

package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CardGameRepository
import com.example.data.LocalPreferencesStore
import com.example.data.NotificationHelper
import com.example.game.GameTableState
import com.example.game.VietnameseCardEngine
import com.example.model.BotDifficulty
import com.example.model.DailyMissionDef
import com.example.model.FriendRequestRecord
import com.example.model.GameRoom
import com.example.model.GlobalGameConfig
import com.example.model.MatchLog
import com.example.model.MissionLog
import com.example.model.OpponentRecord
import com.example.model.PlayingCard
import com.example.model.PublicProfile
import com.example.model.RoomInviteRecord
import com.example.model.RoomMessage
import com.example.model.UserAccount
import com.example.model.VietnameseGameType
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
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

data class AdminGateUiState(
    val errorMessage: String? = null,
)

sealed interface GuardedRoomPendingAction {
    data class StartOfflineBot(val gameType: VietnameseGameType, val difficulty: BotDifficulty) : GuardedRoomPendingAction
    data class CreateRoom(
        val gameType: VietnameseGameType,
        val visibility: String,
        val maxPlayers: Int,
        val betPoints: Long,
    ) : GuardedRoomPendingAction
    data class JoinRoom(val roomCode: String) : GuardedRoomPendingAction
}

data class GuardedRoomConflict(
    val existingRoom: GameRoom,
    val action: GuardedRoomPendingAction,
)

private sealed interface InvitedRoomCheck {
    data class Alive(val room: GameRoom) : InvitedRoomCheck
    data object Missing : InvitedRoomCheck
    data object Unknown : InvitedRoomCheck
}

private const val ADMIN_PASSCODE = "11112026"

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val repository: CardGameRepository,
    private val prefsStore: LocalPreferencesStore,
    val currentUserId: String,
    private val initialDisplayName: String?,
    private val initialEmail: String?,
) : ViewModel() {

    private companion object {
        const val TAG = "MainViewModel"
        const val STOP_TIMEOUT_MS = 5000L
    }

    private fun Throwable.unwrapFirestoreError(): Throwable? {
        val firestoreError = generateSequence(this) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && this is CancellationException) throw this
        return firestoreError ?: this
    }

    val userAccountState: StateFlow<UiState<UserAccount?>> = repository.observeUserAccount(currentUserId)
        .map<UserAccount?, UiState<UserAccount?>> { UiState.Success(it) }
        .catch { err ->
            val root = err.unwrapFirestoreError() ?: return@catch
            Log.w(TAG, "Error observing user account", root)
            emit(UiState.Error(root.message ?: "Failed to load account"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val publicProfileState: StateFlow<UiState<PublicProfile?>> = repository.observePublicProfile(currentUserId)
        .map<PublicProfile?, UiState<PublicProfile?>> { UiState.Success(it) }
        .catch { err ->
            val root = err.unwrapFirestoreError() ?: return@catch
            Log.w(TAG, "Error observing profile", root)
            emit(UiState.Error(root.message ?: "Failed to load profile"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val leaderboardState: StateFlow<UiState<List<PublicProfile>>> = repository.observeLeaderboard()
        .map<List<PublicProfile>, UiState<List<PublicProfile>>> { UiState.Success(it) }
        .catch { err ->
            val root = err.unwrapFirestoreError() ?: return@catch
            Log.w(TAG, "Error observing leaderboard", root)
            emit(UiState.Error(root.message ?: "Failed to load leaderboard"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val matchLogsState: StateFlow<UiState<List<MatchLog>>> = repository.observeMatchLogs(currentUserId)
        .map<List<MatchLog>, UiState<List<MatchLog>>> { UiState.Success(it) }
        .catch { err ->
            val root = err.unwrapFirestoreError() ?: return@catch
            Log.w(TAG, "Error observing match logs", root)
            emit(UiState.Error(root.message ?: "Failed to load match logs"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val opponentsState: StateFlow<UiState<List<OpponentRecord>>> = repository.observeOpponents(currentUserId)
        .map<List<OpponentRecord>, UiState<List<OpponentRecord>>> { UiState.Success(it) }
        .catch { err ->
            val root = err.unwrapFirestoreError() ?: return@catch
            Log.w(TAG, "Error observing opponents", root)
            emit(UiState.Error(root.message ?: "Failed to load opponents"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val missionLogsState: StateFlow<UiState<List<MissionLog>>> = repository.observeMissionLogs(currentUserId)
        .map<List<MissionLog>, UiState<List<MissionLog>>> { UiState.Success(it) }
        .catch { err ->
            val root = err.unwrapFirestoreError() ?: return@catch
            Log.w(TAG, "Error observing mission logs", root)
            emit(UiState.Error(root.message ?: "Failed to load mission logs"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val friendRequestsState: StateFlow<UiState<List<FriendRequestRecord>>> = repository.observeFriendRequests(currentUserId)
        .map<List<FriendRequestRecord>, UiState<List<FriendRequestRecord>>> { UiState.Success(it) }
        .catch { err ->
            val root = err.unwrapFirestoreError() ?: return@catch
            Log.w(TAG, "Error observing friend requests", root)
            emit(UiState.Error(root.message ?: "Failed to load friend requests"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val roomInvitesState: StateFlow<UiState<List<RoomInviteRecord>>> = repository.observeRoomInvites(currentUserId)
        .map<List<RoomInviteRecord>, UiState<List<RoomInviteRecord>>> { UiState.Success(it) }
        .catch { err ->
            val root = err.unwrapFirestoreError() ?: return@catch
            Log.w(TAG, "Error observing room invites", root)
            emit(UiState.Error(root.message ?: "Failed to load room invites"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val globalGameConfig: StateFlow<GlobalGameConfig> = repository.observeGlobalGameConfig()
        .catch { err ->
            val root = err.unwrapFirestoreError() ?: return@catch
            Log.w(TAG, "Error observing global game config", root)
            emit(GlobalGameConfig())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), GlobalGameConfig())

    private val sweepTickMs = MutableStateFlow(System.currentTimeMillis())
    private val recentAutoDeleteAttempts = mutableMapOf<String, Long>()

    private fun isValidRoomDocId(id: String): Boolean =
        id.length in 1..128 && id.all { it.isLetterOrDigit() || it == '_' || it == '-' }

    val deletedInvitedRoomIds: StateFlow<Set<String>> = roomInvitesState
        .map { state ->
            val invites = (state as? UiState.Success)?.data ?: emptyList()
            invites
                .asSequence()
                .filter { it.toUid == currentUserId && it.status == "pending" }
                .map { it.roomId.trim() }
                .filter { isValidRoomDocId(it) }
                .distinct()
                .sorted()
                .toList()
        }
        .distinctUntilChanged()
        .flatMapLatest { roomIds ->
            if (roomIds.isEmpty()) {
                flowOf(emptySet())
            } else {
                val roomFlows = roomIds.map { roomId ->
                    repository.observeRoom(roomId)
                        .map<GameRoom?, Pair<String, InvitedRoomCheck>> { room ->
                            roomId to (if (room == null) InvitedRoomCheck.Missing else InvitedRoomCheck.Alive(room))
                        }
                        .catch { err ->
                            err.unwrapFirestoreError()
                            emit(roomId to InvitedRoomCheck.Unknown)
                        }
                }
                combine(
                    combine(roomFlows) { pairs -> pairs.toList() },
                    sweepTickMs,
                ) { roomPairs, nowMs ->
                    val expiredRooms = roomPairs.mapNotNull { (_, status) ->
                        (status as? InvitedRoomCheck.Alive)?.room?.takeIf { it.isEmptyAndExpired(nowMs) }
                    }
                    if (expiredRooms.isNotEmpty()) {
                        cleanupExpiredEmptyRooms(expiredRooms, nowMs)
                    }
                    roomPairs
                        .filter { (_, status) ->
                            status is InvitedRoomCheck.Missing ||
                                (status is InvitedRoomCheck.Alive && status.room.isEmptyAndExpired(nowMs))
                        }
                        .map { (id, _) -> id }
                        .toSet()
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptySet())

    val publicRoomsState: StateFlow<UiState<List<GameRoom>>> = combine(
        repository.observePublicRooms(),
        sweepTickMs,
    ) { rooms, nowMs ->
        cleanupExpiredEmptyRooms(rooms, nowMs)
        rooms.filterNot { it.isEmptyAndExpired(nowMs) }
    }
        .map<List<GameRoom>, UiState<List<GameRoom>>> { UiState.Success(it) }
        .catch { err ->
            val root = err.unwrapFirestoreError() ?: return@catch
            Log.w(TAG, "Error observing rooms", root)
            emit(UiState.Error(root.message ?: "Failed to load rooms"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val myRoomsState: StateFlow<UiState<List<GameRoom>>> = combine(
        repository.observeMyRooms(currentUserId),
        repository.observeCreatedRooms(currentUserId).catch { err ->
            val root = err.unwrapFirestoreError() ?: return@catch
            Log.w(TAG, "Error observing created rooms", root)
            emit(emptyList())
        },
        sweepTickMs,
    ) { joined, created, nowMs ->
        val merged = (joined + created).distinctBy { it.id }
            .sortedByDescending { it.updatedAt?.seconds ?: 0L }
        cleanupExpiredEmptyRooms(merged, nowMs)
        merged.filterNot { it.isEmptyAndExpired(nowMs) }
    }
        .map<List<GameRoom>, UiState<List<GameRoom>>> { UiState.Success(it) }
        .catch { err ->
            val root = err.unwrapFirestoreError() ?: return@catch
            Log.w(TAG, "Error observing my rooms", root)
            emit(UiState.Error(root.message ?: "Failed to load your rooms"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val pendingSyncCount: StateFlow<Int> = prefsStore.pendingSyncCountFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), 0)

    private val _activeRoomId = MutableStateFlow<String?>(null)
    val activeRoomId = _activeRoomId.asStateFlow()

    val activeRoomState: StateFlow<GameRoom?> = _activeRoomId
        .flatMapLatest { roomId ->
            if (roomId == null) flowOf(null)
            else repository.observeRoom(roomId).catch { err ->
                err.unwrapFirestoreError()
                emit(null)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val activeRoomMessages: StateFlow<List<RoomMessage>> = _activeRoomId
        .flatMapLatest { roomId ->
            if (roomId == null) flowOf(emptyList())
            else repository.observeRoomMessages(roomId, currentUserId).catch { err ->
                err.unwrapFirestoreError()
                emit(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private val _offlineTable = MutableStateFlow<GameTableState?>(null)
    val offlineTable = _offlineTable.asStateFlow()

    private val _awaitingDeal = MutableStateFlow(false)
    val awaitingDeal = _awaitingDeal.asStateFlow()

    private val _dealTriggerCount = MutableStateFlow(0)
    val dealTriggerCount = _dealTriggerCount.asStateFlow()

    private val _onlineHandOrderIds = MutableStateFlow<List<String>>(emptyList())
    val onlineHandOrderIds = _onlineHandOrderIds.asStateFlow()

    private val _selectedCardIds = MutableStateFlow<Set<String>>(emptySet())
    val selectedCardIds = _selectedCardIds.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage = _bannerMessage.asStateFlow()

    private val _adminGateState = MutableStateFlow(AdminGateUiState())
    val adminGateState = _adminGateState.asStateFlow()

    private val _guardedRoomConflict = MutableStateFlow<GuardedRoomConflict?>(null)
    val guardedRoomConflict = _guardedRoomConflict.asStateFlow()

    private val _inspectedPlayerProfile = MutableStateFlow<PublicProfile?>(null)
    val inspectedPlayerProfile = _inspectedPlayerProfile.asStateFlow()

    private val _directSearchedPlayer = MutableStateFlow<PublicProfile?>(null)
    val directSearchedPlayer = _directSearchedPlayer.asStateFlow()

    private var botTurnJob: Job? = null
    private var matchStartMillis: Long = 0L
    private var recordedWinnerMatchKey: String? = null

    init {
        viewModelScope.launch {
            val lang = "vi"
            repository.ensureUserInitialized(initialDisplayName, initialEmail, lang)
            repository.syncPendingOfflineMatches(prefsStore)
        }
        viewModelScope.launch {
            while (true) {
                delay(30_000L)
                sweepTickMs.value = System.currentTimeMillis()
            }
        }
    }

    private fun cleanupExpiredEmptyRooms(rooms: List<GameRoom>, nowMs: Long) {
        val expired = rooms.filter { it.isEmptyAndExpired(nowMs) }
        if (expired.isEmpty()) return
        expired.forEach { room ->
            val lastAttempt = recentAutoDeleteAttempts[room.id] ?: 0L
            if (nowMs - lastAttempt < 60_000L) return@forEach
            recentAutoDeleteAttempts[room.id] = nowMs
            viewModelScope.launch {
                repository.deleteExpiredEmptyRoom(room)
            }
        }
    }

    fun clearBanner() {
        _bannerMessage.value = null
    }

    fun showBanner(msg: String) {
        _bannerMessage.value = msg
    }

    fun setLanguage(lang: String) {
        viewModelScope.launch {
            prefsStore.setLanguage(lang)
            val enabled = (userAccountState.value as? UiState.Success)?.data?.notificationsEnabled ?: true
            repository.updateUserPreferences(lang, enabled)
        }
    }

    fun setNotificationsEnabled(enabled: Boolean, context: Context, isVietnamese: Boolean) {
        viewModelScope.launch {
            prefsStore.setNotificationsEnabled(enabled)
            val lang = (userAccountState.value as? UiState.Success)?.data?.language ?: "vi"
            repository.updateUserPreferences(lang, enabled)
            if (enabled) {
                NotificationHelper.showNotification(
                    context = context,
                    title = if (isVietnamese) "Đã bật thông báo Bài Việt" else "Bai Viet Alerts Enabled",
                    body = if (isVietnamese) {
                        "Bạn sẽ nhận thông báo nhiệm vụ, lời mời kết bạn & lời mời vào bàn chơi."
                    } else {
                        "You will receive daily mission, friend request, and table invite alerts."
                    },
                    isVietnamese = isVietnamese,
                )
            }
        }
    }

    fun sendTestNotification(context: Context, isVietnamese: Boolean) {
        NotificationHelper.showNotification(
            context = context,
            title = if (isVietnamese) "Nhiệm vụ & Sự kiện Bài Việt" else "Bai Viet Missions & Events",
            body = if (isVietnamese) "Đừng quên điểm danh nhận +25 điểm hôm nay!" else "Don't forget to claim your +25 daily points today!",
            isVietnamese = isVietnamese,
        )
    }

    fun syncNow() {
        viewModelScope.launch {
            val res = repository.syncPendingOfflineMatches(prefsStore)
            res.onSuccess { count ->
                _bannerMessage.value = if (count > 0) "Synced $count match(es) to cloud" else "Cloud synced"
            }.onFailure {
                _bannerMessage.value = it.localizedMessage ?: "Sync error"
            }
        }
    }

    fun inspectPlayerProfile(
        uid: String,
        fallbackName: String = "",
        fallbackAvatarId: String = "lac_hong",
        fallbackTitleId: String = "tan_thu",
    ) {
        val cleanUid = uid.trim()
        val leaderboardList = (leaderboardState.value as? UiState.Success)?.data ?: emptyList()
        val existing = if (cleanUid.isNotBlank()) {
            leaderboardList.firstOrNull { it.userId == cleanUid }
        } else {
            leaderboardList.firstOrNull { it.displayName.equals(fallbackName.trim(), ignoreCase = true) }
        }
        val seed = existing ?: PublicProfile(
            userId = cleanUid,
            displayName = fallbackName.ifBlank { "Người chơi" },
            avatarId = fallbackAvatarId,
            titleId = fallbackTitleId,
        )
        _inspectedPlayerProfile.value = seed

        val targetUid = seed.userId
        if (targetUid.isBlank() || targetUid.startsWith("bot_", ignoreCase = true)) return
        viewModelScope.launch {
            val remote = repository.getPublicProfile(targetUid)
            if (remote != null && _inspectedPlayerProfile.value?.userId == targetUid) {
                _inspectedPlayerProfile.value = remote
            }
        }
    }

    fun clearInspectedPlayerProfile() {
        _inspectedPlayerProfile.value = null
    }

    fun lookupPlayerByRawId(rawQuery: String) {
        val clean = rawQuery.trim().removePrefix("#")
        if (clean.length < 16 || clean == currentUserId || clean.startsWith("bot_", ignoreCase = true)) {
            _directSearchedPlayer.value = null
            return
        }
        if (!clean.matches(Regex("^[a-zA-Z0-9_-]{16,128}$"))) {
            _directSearchedPlayer.value = null
            return
        }
        viewModelScope.launch {
            val remote = repository.getPublicProfile(clean)
            _directSearchedPlayer.value = remote?.takeIf {
                it.userId.isNotBlank() && it.userId != currentUserId && !it.userId.startsWith("bot_", ignoreCase = true)
            }
        }
    }

    fun saveProfileCustomization(
        displayName: String,
        avatarId: String,
        frameId: String,
        titleId: String,
        showOnLeaderboard: Boolean,
    ) {
        viewModelScope.launch {
            repository.updateProfileCustomization(displayName, avatarId, frameId, titleId, showOnLeaderboard)
                .onFailure { _bannerMessage.value = it.localizedMessage }
        }
    }

    private fun currentOrFallbackProfile(): PublicProfile {
        return (publicProfileState.value as? UiState.Success)?.data ?: PublicProfile(
            userId = currentUserId,
            displayName = initialDisplayName ?: "Người chơi",
        )
    }

    fun sendFriendRequest(
        target: PublicProfile,
        sentMsg: String,
        alreadyFriendsMsg: String,
        alreadyPendingMsg: String,
    ) {
        val myProfile = currentOrFallbackProfile()
        viewModelScope.launch {
            repository.sendFriendRequest(myProfile, target)
                .onSuccess { outcome ->
                    _bannerMessage.value = when (outcome) {
                        "already_friends" -> alreadyFriendsMsg
                        "already_pending" -> alreadyPendingMsg
                        else -> sentMsg
                    }
                }
                .onFailure { _bannerMessage.value = it.localizedMessage }
        }
    }

    fun respondToFriendRequest(
        request: FriendRequestRecord,
        accept: Boolean,
        acceptedMsg: String,
        declinedMsg: String,
    ) {
        viewModelScope.launch {
            repository.respondToFriendRequest(request.id, accept)
                .onSuccess {
                    _bannerMessage.value = if (accept) acceptedMsg else declinedMsg
                }
                .onFailure { _bannerMessage.value = it.localizedMessage }
        }
    }

    fun removeFriendOrCancelRequest(requestId: String, removedMsg: String) {
        viewModelScope.launch {
            repository.removeFriendOrCancelRequest(requestId)
                .onSuccess { _bannerMessage.value = removedMsg }
                .onFailure { _bannerMessage.value = it.localizedMessage }
        }
    }

    fun claimDailyCheckIn(context: Context, isVietnamese: Boolean) {
        viewModelScope.launch {
            repository.claimDailyCheckIn(25L)
                .onSuccess {
                    val enabled = (userAccountState.value as? UiState.Success)?.data?.notificationsEnabled ?: true
                    if (enabled) {
                        NotificationHelper.showNotification(
                            context,
                            if (isVietnamese) "Điểm danh thành công!" else "Check-In Claimed!",
                            if (isVietnamese) "+25 điểm xếp hạng đã được cộng vào hồ sơ." else "+25 ranking points added to your profile.",
                            isVietnamese,
                        )
                    }
                }
                .onFailure { _bannerMessage.value = it.localizedMessage }
        }
    }

    fun claimDailyMission(missionId: String, rewardPoints: Long) {
        viewModelScope.launch {
            repository.claimDailyMission(missionId, rewardPoints)
                .onFailure { _bannerMessage.value = it.localizedMessage }
        }
    }

    fun claimRankUpMission(missionId: String) {
        viewModelScope.launch {
            repository.claimRankUpMission(missionId)
                .onFailure { _bannerMessage.value = it.localizedMessage }
        }
    }

    fun refreshDailyMissionsIfNewDay() {
        viewModelScope.launch {
            repository.resetDailyMissionsIfNewDay()
            repository.syncRankPromotionProgress()
        }
    }

    fun claimHolidayEvent(eventId: String, rewardPoints: Long) {
        viewModelScope.launch {
            repository.claimHolidayEvent(eventId, rewardPoints)
                .onFailure { _bannerMessage.value = it.localizedMessage }
        }
    }

    // --- OFFLINE BOT GAMEPLAY ---

    fun startOfflineBotMatch(gameType: VietnameseGameType, difficulty: BotDifficulty, bypassRoomGuard: Boolean = false) {
        if (!bypassRoomGuard && _offlineTable.value == null) {
            val cachedRoom = findCachedJoinedRoom()
            if (cachedRoom != null) {
                _guardedRoomConflict.value = GuardedRoomConflict(
                    existingRoom = cachedRoom,
                    action = GuardedRoomPendingAction.StartOfflineBot(gameType, difficulty),
                )
                return
            }
            viewModelScope.launch {
                val remoteRoom = repository.findActiveJoinedRoom(currentUserId)
                if (remoteRoom != null) {
                    _guardedRoomConflict.value = GuardedRoomConflict(
                        existingRoom = remoteRoom,
                        action = GuardedRoomPendingAction.StartOfflineBot(gameType, difficulty),
                    )
                } else {
                    launchOfflineBotMatchNow(gameType, difficulty)
                }
            }
            return
        }
        launchOfflineBotMatchNow(gameType, difficulty)
    }

    private fun launchOfflineBotMatchNow(gameType: VietnameseGameType, difficulty: BotDifficulty) {
        botTurnJob?.cancel()
        _activeRoomId.value = null
        _selectedCardIds.value = emptySet()
        _onlineHandOrderIds.value = emptyList()
        recordedWinnerMatchKey = null
        matchStartMillis = System.currentTimeMillis()

        val profile = (publicProfileState.value as? UiState.Success)?.data
        val playerName = profile?.displayName?.ifBlank { null } ?: initialDisplayName ?: "Bạn"
        val playerAvatar = profile?.avatarId ?: "lac_hong"

        val seats = listOf(
            Triple(currentUserId, playerName, playerAvatar to false),
            Triple("bot_1", "Máy 1", "trang_nguyen" to true),
            Triple("bot_2", "Máy 2", "hoa_sen" to true),
            Triple("bot_3", "Máy 3", "rong_vang" to true),
        )
        val initial = VietnameseCardEngine.createNewMatch(
            gameType = gameType,
            difficulty = difficulty,
            isOnline = false,
            seats = seats,
        )
        _offlineTable.value = initial
        _awaitingDeal.value = true
    }

    fun triggerDealCards() {
        val offline = _offlineTable.value
        if (offline != null) {
            if (_awaitingDeal.value) {
                _awaitingDeal.value = false
                _dealTriggerCount.value += 1
                viewModelScope.launch {
                    delay(850L)
                    handleOfflineWinnerIfNeeded(offline)
                    scheduleBotTurnsIfNeeded()
                }
            }
            return
        }
        _dealTriggerCount.value += 1
    }

    fun exitGameTable() {
        botTurnJob?.cancel()
        _offlineTable.value = null
        _awaitingDeal.value = false
        _activeRoomId.value = null
        _selectedCardIds.value = emptySet()
        _onlineHandOrderIds.value = emptyList()
    }

    fun toggleCardSelection(card: PlayingCard) {
        val current = _selectedCardIds.value
        _selectedCardIds.value = if (card.id in current) current - card.id else current + card.id
    }

    fun moveSelectedCard(delta: Int) {
        val selectedIds = _selectedCardIds.value
        if (selectedIds.size != 1) return
        val targetId = selectedIds.first()

        val offline = _offlineTable.value
        if (offline != null) {
            val card = offline.players.firstOrNull { it.uid == currentUserId }
                ?.hand?.firstOrNull { it.id == targetId } ?: return
            _offlineTable.value = VietnameseCardEngine.movePlayerCard(offline, currentUserId, card, delta)
            return
        }

        // Online hand local ordering
        val room = activeRoomState.value ?: return
        val online = VietnameseCardEngine.fromFirestoreMap(room.gameState) ?: return
        val hand = online.players.firstOrNull { it.uid == currentUserId }?.hand ?: return
        val currentOrder = _onlineHandOrderIds.value.let { saved ->
            val handIds = hand.map { it.id }
            val kept = saved.filter { it in handIds }
            kept + handIds.filterNot { it in kept }
        }
        val idx = currentOrder.indexOf(targetId)
        if (idx < 0) return
        val targetIdx = (idx + delta).coerceIn(0, currentOrder.lastIndex)
        if (targetIdx == idx) return
        val mutable = currentOrder.toMutableList()
        val moved = mutable.removeAt(idx)
        mutable.add(targetIdx, moved)
        _onlineHandOrderIds.value = mutable
    }

    fun reorderHumanCard(cardId: String, targetIndex: Int) {
        val offline = _offlineTable.value
        if (offline != null) {
            _offlineTable.value = VietnameseCardEngine.reorderPlayerCard(offline, currentUserId, cardId, targetIndex)
            return
        }

        val room = activeRoomState.value ?: return
        val online = VietnameseCardEngine.fromFirestoreMap(room.gameState) ?: return
        val hand = online.players.firstOrNull { it.uid == currentUserId }?.hand ?: return
        val currentOrder = _onlineHandOrderIds.value.let { saved ->
            val handIds = hand.map { it.id }
            val kept = saved.filter { it in handIds }
            kept + handIds.filterNot { it in kept }
        }
        val idx = currentOrder.indexOf(cardId)
        if (idx < 0) return
        val clamped = targetIndex.coerceIn(0, currentOrder.lastIndex)
        if (clamped == idx) return
        val mutable = currentOrder.toMutableList()
        val moved = mutable.removeAt(idx)
        mutable.add(clamped, moved)
        _onlineHandOrderIds.value = mutable
    }

    fun sortHumanHand() {
        val table = _offlineTable.value
        if (table != null) {
            _offlineTable.value = VietnameseCardEngine.sortPlayerHand(table, currentUserId)
            return
        }
        val room = activeRoomState.value ?: return
        val online = VietnameseCardEngine.fromFirestoreMap(room.gameState) ?: return
        val sorted = VietnameseCardEngine.sortPlayerHand(online, currentUserId)
        val sortedIds = sorted.players.firstOrNull { it.uid == currentUserId }?.hand?.map { it.id } ?: return
        _onlineHandOrderIds.value = sortedIds
    }

    fun declareSam() {
        val offline = _offlineTable.value
        if (offline != null) {
            val next = VietnameseCardEngine.declareSam(offline, currentUserId)
            if (next != offline) {
                _offlineTable.value = next
                scheduleBotTurnsIfNeeded()
            }
            return
        }
        val room = activeRoomState.value ?: return
        val online = VietnameseCardEngine.fromFirestoreMap(room.gameState) ?: return
        val next = VietnameseCardEngine.declareSam(online, currentUserId)
        if (next != online) {
            viewModelScope.launch {
                repository.submitOnlineGameState(room.id, next)
            }
        }
    }

    fun layPhomMelds(invalidMsg: String) {
        val offline = _offlineTable.value
        if (offline != null) {
            val curPlayer = offline.players[offline.currentTurnIndex]
            if (curPlayer.uid != currentUserId) return
            val selected = curPlayer.hand.filter { it.id in _selectedCardIds.value }
            val next = VietnameseCardEngine.layPhomMelds(offline, currentUserId, selected)
            if (next == offline) {
                _bannerMessage.value = invalidMsg
            } else {
                _offlineTable.value = next
                _selectedCardIds.value = emptySet()
                handleOfflineWinnerIfNeeded(next)
                scheduleBotTurnsIfNeeded()
            }
            return
        }

        val room = activeRoomState.value ?: return
        val online = VietnameseCardEngine.fromFirestoreMap(room.gameState) ?: return
        val curPlayer = online.players[online.currentTurnIndex]
        if (curPlayer.uid != currentUserId) return
        val selected = curPlayer.hand.filter { it.id in _selectedCardIds.value }
        val next = VietnameseCardEngine.layPhomMelds(online, currentUserId, selected)
        if (next == online) {
            _bannerMessage.value = invalidMsg
        } else {
            _selectedCardIds.value = emptySet()
            viewModelScope.launch {
                repository.submitOnlineGameState(room.id, next)
                recordOnlineWinnerIfNeeded(room.id, next)
                advanceOnlineBotTurnsIfHost(room, next)
            }
        }
    }

    fun attachToPhomMeld(meldId: String, invalidMsg: String) {
        val offline = _offlineTable.value
        if (offline != null) {
            val curPlayer = offline.players[offline.currentTurnIndex]
            if (curPlayer.uid != currentUserId) return
            val selected = curPlayer.hand.filter { it.id in _selectedCardIds.value }
            val next = VietnameseCardEngine.attachCardsToMeld(offline, currentUserId, meldId, selected)
            if (next == offline) {
                _bannerMessage.value = invalidMsg
            } else {
                _offlineTable.value = next
                _selectedCardIds.value = emptySet()
                handleOfflineWinnerIfNeeded(next)
                scheduleBotTurnsIfNeeded()
            }
            return
        }

        val room = activeRoomState.value ?: return
        val online = VietnameseCardEngine.fromFirestoreMap(room.gameState) ?: return
        val curPlayer = online.players[online.currentTurnIndex]
        if (curPlayer.uid != currentUserId) return
        val selected = curPlayer.hand.filter { it.id in _selectedCardIds.value }
        val next = VietnameseCardEngine.attachCardsToMeld(online, currentUserId, meldId, selected)
        if (next == online) {
            _bannerMessage.value = invalidMsg
        } else {
            _selectedCardIds.value = emptySet()
            viewModelScope.launch {
                repository.submitOnlineGameState(room.id, next)
                recordOnlineWinnerIfNeeded(room.id, next)
                advanceOnlineBotTurnsIfHost(room, next)
            }
        }
    }

    fun playSelectedCards(invalidMsg: String) {
        if (_awaitingDeal.value) return
        val offline = _offlineTable.value
        if (offline != null) {
            if (offline.winnerUid != null) return
            val curPlayer = offline.players[offline.currentTurnIndex]
            if (curPlayer.uid != currentUserId) return

            val selected = curPlayer.hand.filter { it.id in _selectedCardIds.value }
            if (offline.gameType == VietnameseGameType.PHOM) {
                if (offline.phomPhase == "DISCARD" && selected.size == 1) {
                    val next = VietnameseCardEngine.discardCardInPhom(offline, selected.first())
                    _offlineTable.value = next
                    _selectedCardIds.value = emptySet()
                    handleOfflineWinnerIfNeeded(next)
                    scheduleBotTurnsIfNeeded()
                } else {
                    _bannerMessage.value = invalidMsg
                }
                return
            }

            if (selected.isEmpty()) {
                _bannerMessage.value = invalidMsg
                return
            }
            val next = VietnameseCardEngine.playCards(offline, selected)
            if (next == offline) {
                _bannerMessage.value = invalidMsg
            } else {
                _offlineTable.value = next
                _selectedCardIds.value = emptySet()
                handleOfflineWinnerIfNeeded(next)
                scheduleBotTurnsIfNeeded()
            }
            return
        }

        // Online Room play
        val room = activeRoomState.value ?: return
        val online = VietnameseCardEngine.fromFirestoreMap(room.gameState) ?: return
        if (online.winnerUid != null) return
        val curPlayer = online.players[online.currentTurnIndex]
        if (curPlayer.uid != currentUserId) return

        val selected = curPlayer.hand.filter { it.id in _selectedCardIds.value }
        val next = if (online.gameType == VietnameseGameType.PHOM) {
            if (online.phomPhase == "DISCARD" && selected.size == 1) {
                VietnameseCardEngine.discardCardInPhom(online, selected.first())
            } else null
        } else {
            val res = VietnameseCardEngine.playCards(online, selected)
            if (res == online) null else res
        }

        if (next == null) {
            _bannerMessage.value = invalidMsg
        } else {
            _selectedCardIds.value = emptySet()
            viewModelScope.launch {
                repository.submitOnlineGameState(room.id, next)
                recordOnlineWinnerIfNeeded(room.id, next)
                advanceOnlineBotTurnsIfHost(room, next)
            }
        }
    }

    fun passCurrentTurn() {
        if (_awaitingDeal.value) return
        val offline = _offlineTable.value
        if (offline != null) {
            if (offline.players[offline.currentTurnIndex].uid != currentUserId) return
            val next = VietnameseCardEngine.passTurn(offline)
            _offlineTable.value = next
            _selectedCardIds.value = emptySet()
            scheduleBotTurnsIfNeeded()
            return
        }

        val room = activeRoomState.value ?: return
        val online = VietnameseCardEngine.fromFirestoreMap(room.gameState) ?: return
        if (online.players[online.currentTurnIndex].uid != currentUserId) return
        val next = VietnameseCardEngine.passTurn(online)
        if (next != online) {
            _selectedCardIds.value = emptySet()
            viewModelScope.launch {
                repository.submitOnlineGameState(room.id, next)
                advanceOnlineBotTurnsIfHost(room, next)
            }
        }
    }

    fun drawOrEatPhom(eatDiscard: Boolean) {
        if (_awaitingDeal.value) return
        val offline = _offlineTable.value
        if (offline != null) {
            if (offline.players[offline.currentTurnIndex].uid != currentUserId) return
            val next = VietnameseCardEngine.drawCardInPhom(offline, eatDiscard)
            _offlineTable.value = next
            handleOfflineWinnerIfNeeded(next)
            scheduleBotTurnsIfNeeded()
            return
        }

        val room = activeRoomState.value ?: return
        val online = VietnameseCardEngine.fromFirestoreMap(room.gameState) ?: return
        if (online.players[online.currentTurnIndex].uid != currentUserId) return
        val next = VietnameseCardEngine.drawCardInPhom(online, eatDiscard)
        viewModelScope.launch {
            repository.submitOnlineGameState(room.id, next)
            recordOnlineWinnerIfNeeded(room.id, next)
            advanceOnlineBotTurnsIfHost(room, next)
        }
    }

    fun revealBaCay() {
        if (_awaitingDeal.value) return
        val offline = _offlineTable.value
        if (offline != null) {
            val next = VietnameseCardEngine.revealBaCay(offline)
            _offlineTable.value = next
            handleOfflineWinnerIfNeeded(next)
            return
        }

        val room = activeRoomState.value ?: return
        val online = VietnameseCardEngine.fromFirestoreMap(room.gameState) ?: return
        val next = VietnameseCardEngine.revealBaCay(online)
        viewModelScope.launch {
            repository.submitOnlineGameState(room.id, next)
            recordOnlineWinnerIfNeeded(room.id, next)
        }
    }

    private fun scheduleBotTurnsIfNeeded() {
        if (_awaitingDeal.value) return
        botTurnJob?.cancel()
        botTurnJob = viewModelScope.launch {
            while (true) {
                val state = _offlineTable.value ?: break
                if (state.winnerUid != null) break
                if (state.gameType == VietnameseGameType.BA_CAY) break
                val cur = state.players[state.currentTurnIndex]
                if (!cur.bot) break

                val humanDone = state.players.firstOrNull { it.uid == currentUserId }?.finishRank?.let { it > 0 } == true
                delay(if (humanDone) 340L else 750L)
                val latest = _offlineTable.value ?: break
                if (latest.winnerUid != null) break
                val next = executeSingleBotStep(latest)
                _offlineTable.value = next
                handleOfflineWinnerIfNeeded(next)
            }
        }
    }

    private fun executeSingleBotStep(state: GameTableState): GameTableState {
        return when (state.gameType) {
            VietnameseGameType.TIEN_LEN_MN, VietnameseGameType.SAM_LOC -> {
                val move = VietnameseCardEngine.chooseBotTienLenOrSamMove(state)
                if (move != null) VietnameseCardEngine.playCards(state, move)
                else VietnameseCardEngine.passTurn(state)
            }
            VietnameseGameType.PHOM -> {
                if (state.phomPhase == "DRAW") {
                    val shouldEat = state.difficulty != BotDifficulty.EASY &&
                        VietnameseCardEngine.canEatTopDiscardInPhom(state)
                    VietnameseCardEngine.drawCardInPhom(state, shouldEat)
                } else {
                    VietnameseCardEngine.executeBotPhomPlayPhase(state)
                }
            }
            VietnameseGameType.BA_CAY -> state
        }
    }

    private fun handleOfflineWinnerIfNeeded(state: GameTableState) {
        val winner = state.winnerUid ?: return
        val matchKey = "offline_${matchStartMillis}_${state.turnCount}"
        if (recordedWinnerMatchKey == matchKey) return
        recordedWinnerMatchKey = matchKey

        val won = (winner == currentUserId) ||
            (state.players.firstOrNull { it.uid == currentUserId }?.finishRank == 1)

        // Do not save bot match history (nor queue offline bot logs); only update daily mission progress if signed in.
        viewModelScope.launch {
            repository.recordDailyMissionMatchProgress(won)
        }
    }

    private suspend fun advanceOnlineBotTurnsIfHost(room: GameRoom, initialState: GameTableState) {
        if (room.hostUid != currentUserId) return
        var state = initialState
        var steps = 0
        while (state.winnerUid == null && state.gameType != VietnameseGameType.BA_CAY && steps < 12) {
            val cur = state.players[state.currentTurnIndex]
            if (!cur.bot) break
            delay(650L)
            state = executeSingleBotStep(state)
            repository.submitOnlineGameState(room.id, state)
            steps++
        }
        if (state.winnerUid != null) {
            recordOnlineWinnerIfNeeded(room.id, state)
        }
    }

    private suspend fun recordOnlineWinnerIfNeeded(roomId: String, state: GameTableState) {
        val winner = state.winnerUid ?: return
        val key = "online_${roomId}_${state.turnCount}"
        if (recordedWinnerMatchKey == key) return
        recordedWinnerMatchKey = key

        val humanOpponents = state.players.filter {
            it.uid != currentUserId && !it.bot && !it.uid.startsWith("bot_", ignoreCase = true)
        }
        val botWon = winner.startsWith("bot_", ignoreCase = true) ||
            state.players.firstOrNull { it.uid == winner }?.bot == true
        val won = !botWon && ((winner == currentUserId) ||
            (state.players.firstOrNull { it.uid == currentUserId }?.finishRank == 1))
        // Do not save match history if there are only bot opponents.
        if (humanOpponents.isEmpty()) {
            repository.recordDailyMissionMatchProgress(won)
            return
        }
        val roomBet = activeRoomState.value?.takeIf { it.id == roomId }?.betPoints ?: 0L
        val pointsDelta = if (botWon) {
            0L
        } else if (roomBet > 0L) {
            if (won) roomBet.coerceIn(1L, 1000L) else 0L
        } else {
            if (won) state.gameType.pointsWin.toLong() + 15L else 10L
        }
        val opponents = state.players.filter { it.uid != currentUserId }.map {
            Triple(it.uid, it.name, it.avatarId)
        }
        repository.recordMatchResult(
            gameType = state.gameType,
            mode = "ONLINE",
            difficulty = BotDifficulty.MEDIUM,
            won = won,
            pointsDelta = pointsDelta,
            opponents = opponents,
            summaryNote = state.summaryNoteVi.ifBlank { state.statusLogVi },
            roundsPlayed = state.roundNumber.toLong(),
            durationSeconds = 60L,
        )
    }

    // --- ONLINE ROOM MANAGEMENT ---

    private fun findCachedJoinedRoom(): GameRoom? {
        val myRooms = (myRoomsState.value as? UiState.Success)?.data ?: emptyList()
        val pubRooms = (publicRoomsState.value as? UiState.Success)?.data ?: emptyList()
        return (myRooms + pubRooms).firstOrNull { currentUserId in it.memberUids }
    }

    fun dismissGuardedRoomConflict() {
        _guardedRoomConflict.value = null
    }

    fun stayInGuardedRoom() {
        val room = _guardedRoomConflict.value?.existingRoom ?: return
        _guardedRoomConflict.value = null
        openRoom(room.id)
    }

    fun leaveGuardedRoomAndProceed() {
        val conflict = _guardedRoomConflict.value ?: return
        _guardedRoomConflict.value = null
        leaveRoom(conflict.existingRoom) {
            when (val act = conflict.action) {
                is GuardedRoomPendingAction.StartOfflineBot -> {
                    startOfflineBotMatch(act.gameType, act.difficulty, bypassRoomGuard = true)
                }
                is GuardedRoomPendingAction.CreateRoom -> {
                    createOnlineRoom(act.gameType, act.visibility, act.maxPlayers, act.betPoints)
                }
                is GuardedRoomPendingAction.JoinRoom -> {
                    joinOnlineRoom(act.roomCode)
                }
            }
        }
    }

    fun createOnlineRoom(
        gameType: VietnameseGameType,
        visibility: String,
        maxPlayers: Int,
        betPoints: Long,
    ) {
        val cachedRoom = findCachedJoinedRoom()
        if (cachedRoom != null) {
            _guardedRoomConflict.value = GuardedRoomConflict(
                existingRoom = cachedRoom,
                action = GuardedRoomPendingAction.CreateRoom(gameType, visibility, maxPlayers, betPoints),
            )
            return
        }
        val profile = (publicProfileState.value as? UiState.Success)?.data ?: PublicProfile(
            userId = currentUserId,
            displayName = initialDisplayName ?: "Chủ bàn",
        )
        viewModelScope.launch {
            val remoteRoom = repository.findActiveJoinedRoom(currentUserId)
            if (remoteRoom != null) {
                _guardedRoomConflict.value = GuardedRoomConflict(
                    existingRoom = remoteRoom,
                    action = GuardedRoomPendingAction.CreateRoom(gameType, visibility, maxPlayers, betPoints),
                )
                return@launch
            }
            repository.createRoom(gameType, visibility, maxPlayers, betPoints, profile)
                .onSuccess { code ->
                    _offlineTable.value = null
                    _activeRoomId.value = code
                }
                .onFailure { err ->
                    if (err is CardGameRepository.AlreadyInRoomException) {
                        _guardedRoomConflict.value = GuardedRoomConflict(
                            existingRoom = err.room,
                            action = GuardedRoomPendingAction.CreateRoom(gameType, visibility, maxPlayers, betPoints),
                        )
                    } else {
                        _bannerMessage.value = err.localizedMessage
                    }
                }
        }
    }

    fun joinOnlineRoom(roomCode: String) {
        val cleanCode = roomCode.trim().uppercase()
        val cachedRoom = findCachedJoinedRoom()
        if (cachedRoom != null) {
            if (cachedRoom.id.equals(cleanCode, ignoreCase = true)) {
                openRoom(cachedRoom.id)
            } else {
                _guardedRoomConflict.value = GuardedRoomConflict(
                    existingRoom = cachedRoom,
                    action = GuardedRoomPendingAction.JoinRoom(cleanCode),
                )
            }
            return
        }
        val profile = (publicProfileState.value as? UiState.Success)?.data ?: PublicProfile(
            userId = currentUserId,
            displayName = initialDisplayName ?: "Người chơi",
        )
        viewModelScope.launch {
            repository.joinRoomByCode(roomCode, profile)
                .onSuccess { code ->
                    _offlineTable.value = null
                    _activeRoomId.value = code
                }
                .onFailure { err ->
                    if (err is CardGameRepository.AlreadyInRoomException) {
                        _guardedRoomConflict.value = GuardedRoomConflict(
                            existingRoom = err.room,
                            action = GuardedRoomPendingAction.JoinRoom(cleanCode),
                        )
                    } else {
                        _bannerMessage.value = err.localizedMessage ?: "Room error"
                    }
                }
        }
    }

    fun openRoom(roomId: String) {
        _offlineTable.value = null
        _activeRoomId.value = roomId
    }

    fun addBotToActiveRoom() {
        val room = activeRoomState.value ?: return
        viewModelScope.launch {
            repository.addBotToRoom(room).onFailure { _bannerMessage.value = it.localizedMessage }
        }
    }

    fun removeBotFromActiveRoom(botUid: String) {
        val room = activeRoomState.value ?: return
        viewModelScope.launch {
            repository.removeBotFromRoom(room, botUid)
                .onFailure { _bannerMessage.value = it.localizedMessage }
        }
    }

    fun invitePlayerToActiveRoom(player: PublicProfile, invitedSuccessMsg: String) {
        val room = activeRoomState.value ?: return
        val myProfile = currentOrFallbackProfile()
        viewModelScope.launch {
            repository.sendRoomInvite(room, myProfile, player)
                .onSuccess { _bannerMessage.value = invitedSuccessMsg }
                .onFailure { _bannerMessage.value = it.localizedMessage }
        }
    }

    fun acceptRoomInvite(invite: RoomInviteRecord, onJoined: () -> Unit = {}) {
        if (invite.roomId in deletedInvitedRoomIds.value) return
        val myProfile = currentOrFallbackProfile()
        viewModelScope.launch {
            repository.acceptRoomInvite(invite, myProfile)
                .onSuccess { code ->
                    _offlineTable.value = null
                    _activeRoomId.value = code
                    onJoined()
                }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Room unavailable" }
        }
    }

    fun declineRoomInvite(inviteId: String, declinedMsg: String) {
        val matchingInvite = ((roomInvitesState.value as? UiState.Success)?.data ?: emptyList())
            .firstOrNull { it.id == inviteId }
        if (matchingInvite != null && matchingInvite.roomId in deletedInvitedRoomIds.value) return
        viewModelScope.launch {
            repository.declineRoomInvite(inviteId)
                .onSuccess { _bannerMessage.value = declinedMsg }
                .onFailure { _bannerMessage.value = it.localizedMessage }
        }
    }

    fun startActiveOnlineRoom() {
        val room = activeRoomState.value ?: return
        _selectedCardIds.value = emptySet()
        _onlineHandOrderIds.value = emptyList()
        viewModelScope.launch {
            repository.startOnlineMatch(room)
                .onSuccess { _dealTriggerCount.value += 1 }
                .onFailure { _bannerMessage.value = it.localizedMessage }
        }
    }

    fun returnActiveRoomToWaiting() {
        val room = activeRoomState.value ?: return
        _selectedCardIds.value = emptySet()
        _onlineHandOrderIds.value = emptyList()
        viewModelScope.launch {
            repository.returnRoomToWaiting(room)
                .onFailure { _bannerMessage.value = it.localizedMessage }
        }
    }

    fun minimizeActiveRoom() {
        _activeRoomId.value = null
        _selectedCardIds.value = emptySet()
        _onlineHandOrderIds.value = emptyList()
    }

    fun leaveActiveRoom() {
        val room = activeRoomState.value
        minimizeActiveRoom()
        if (room != null) {
            viewModelScope.launch {
                repository.leaveRoom(room)
                    .onFailure { _bannerMessage.value = it.localizedMessage }
            }
        }
    }

    fun leaveRoom(room: GameRoom, onLeft: () -> Unit = {}) {
        if (_activeRoomId.value == room.id) {
            minimizeActiveRoom()
        }
        viewModelScope.launch {
            repository.leaveRoom(room)
                .onSuccess { onLeft() }
                .onFailure { _bannerMessage.value = it.localizedMessage }
        }
    }

    fun deleteRoom(room: GameRoom) {
        if (_activeRoomId.value == room.id) {
            _activeRoomId.value = null
        }
        viewModelScope.launch {
            repository.deleteRoom(room)
                .onFailure { _bannerMessage.value = it.localizedMessage }
        }
    }

    fun sendChatMessage(text: String) {
        val room = activeRoomState.value ?: return
        val profile = (publicProfileState.value as? UiState.Success)?.data ?: PublicProfile(
            userId = currentUserId,
            displayName = initialDisplayName ?: "Người chơi",
        )
        viewModelScope.launch {
            repository.sendRoomMessage(room, profile, text)
                .onFailure { _bannerMessage.value = it.localizedMessage }
        }
    }

    // --- ADMIN ACCESS & GLOBAL CONFIG ---

    fun resetAdminGateState() {
        _adminGateState.value = AdminGateUiState()
    }

    fun verifyAdminPassword(
        enteredPassword: String,
        wrongPasswordMsg: String,
        onUnlocked: () -> Unit,
    ) {
        val clean = enteredPassword.trim()
        if (clean == ADMIN_PASSCODE) {
            _adminGateState.value = AdminGateUiState()
            onUnlocked()
        } else {
            _adminGateState.value = AdminGateUiState(errorMessage = wrongPasswordMsg)
        }
    }

    fun addCustomMission(
        titleVi: String,
        titleEn: String,
        metric: String,
        target: Int,
        rewardPoints: Long,
        difficultyTier: Int,
        successMsg: String,
    ) {
        viewModelScope.launch {
            val newMission = DailyMissionDef(
                id = "custom_${System.currentTimeMillis()}",
                titleVi = titleVi.trim(),
                titleEn = titleEn.trim().ifBlank { titleVi.trim() },
                target = target.coerceIn(1, 1000),
                rewardPoints = rewardPoints.coerceIn(1L, 1000L),
                metric = metric,
                difficultyTier = difficultyTier.coerceIn(1, 4),
            )
            repository.addCustomDailyMission(newMission)
                .onSuccess { _bannerMessage.value = successMsg }
                .onFailure { _bannerMessage.value = it.localizedMessage }
        }
    }

    fun deleteCustomMission(missionId: String) {
        viewModelScope.launch {
            repository.deleteCustomDailyMission(missionId)
                .onFailure { _bannerMessage.value = it.localizedMessage }
        }
    }

    fun saveGlobalRankConditions(
        minWinRatePercent: Int,
        minWinStreak: Long,
        rankMinPoints: Map<String, Long>,
        successMsg: String,
    ) {
        viewModelScope.launch {
            repository.saveGlobalRankConditions(
                minWinRatePercent = minWinRatePercent,
                minWinStreak = minWinStreak,
                rankMinPoints = rankMinPoints,
            )
                .onSuccess { _bannerMessage.value = successMsg }
                .onFailure { _bannerMessage.value = it.localizedMessage }
        }
    }
}

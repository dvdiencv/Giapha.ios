package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.CardGameRepository
import com.example.data.LocalPreferencesStore
import com.example.data.NotificationHelper
import com.example.game.VietnameseCardEngine
import com.example.i18n.AppStringsEn
import com.example.i18n.AppStringsVi
import com.example.i18n.LocalAppStrings
import com.example.model.PublicProfile
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.components.AdminGameConfigDialog
import com.example.ui.components.AdminPasswordDialog
import com.example.ui.components.FloatingGlassNavBar
import com.example.ui.components.LocalReducedMotion
import com.example.ui.components.isSystemReducedMotionEnabled
import com.example.ui.screens.ActiveRoomGuardDialog
import com.example.ui.screens.FriendsScreen
import com.example.ui.screens.GameTableScreen
import com.example.ui.screens.HomeLobbyScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OfflineGuestLobbyScreen
import com.example.ui.screens.OnlineWaitingRoomScreen
import com.example.ui.screens.PlayerDetailScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RewardsEventsScreen
import com.example.ui.screens.SocialLeaderboardScreen
import com.example.ui.theme.BaiVietTheme
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.OfflineGuestViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
        )
        setContent {
            BaiVietTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    BaiVietAppRoot()
                }
            }
        }
    }
}

@Composable
fun BaiVietAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefsStore = remember(context) { LocalPreferencesStore(context) }
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val reducedMotion = remember(context) { isSystemReducedMotionEnabled(context) }

    val language by prefsStore.languageFlow.collectAsStateWithLifecycle(initialValue = "vi")
    val strings = if (language == "en") AppStringsEn else AppStringsVi

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var guestOfflineMode by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) {
                guestOfflineMode = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    CompositionLocalProvider(
        LocalAppStrings provides strings,
        LocalReducedMotion provides reducedMotion,
    ) {
        val user = currentUser
        if (user == null) {
            if (guestOfflineMode) {
                OfflineGuestShell(
                    prefsStore = prefsStore,
                    onExitGuest = { guestOfflineMode = false },
                )
            } else {
                AuthScreen(
                    currentLanguage = language,
                    onLanguageChange = { lang -> scope.launch { prefsStore.setLanguage(lang) } },
                    onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                    onOpenOfflineMode = { guestOfflineMode = true },
                )
            }
        } else {
            val uid = user.uid
            key(uid) {
                AuthenticatedAppShell(
                    currentUserId = uid,
                    displayName = user.displayName,
                    email = user.email,
                    currentLanguage = language,
                    prefsStore = prefsStore,
                    onSignOut = {
                        signOutUser(credentialManager, scope) {
                            currentUser = null
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun OfflineGuestShell(
    prefsStore: LocalPreferencesStore,
    onExitGuest: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val guestVm: OfflineGuestViewModel = viewModel(
        key = "offline_guest",
        factory = viewModelFactory {
            initializer { OfflineGuestViewModel(prefsStore) }
        }
    )

    val tableState by guestVm.tableState.collectAsStateWithLifecycle()
    val awaitingDeal by guestVm.awaitingDeal.collectAsStateWithLifecycle()
    val dealTriggerCount by guestVm.dealTriggerCount.collectAsStateWithLifecycle()
    val selectedCardIds by guestVm.selectedCardIds.collectAsStateWithLifecycle()
    val errorBanner by guestVm.errorBanner.collectAsStateWithLifecycle()
    val offlinePoints by guestVm.offlinePoints.collectAsStateWithLifecycle()
    val offlineWins by guestVm.offlineWins.collectAsStateWithLifecycle()
    val offlineMatches by guestVm.offlineMatches.collectAsStateWithLifecycle()

    val activeTable = tableState
    if (activeTable != null) {
        GameTableScreen(
            tableState = activeTable,
            currentUserId = "guest_local",
            selectedCardIds = selectedCardIds,
            bannerMessage = errorBanner,
            awaitingDeal = awaitingDeal,
            dealTriggerCount = dealTriggerCount,
            onDismissBanner = { guestVm.clearError() },
            onDealCards = { guestVm.triggerDealCards() },
            onToggleCard = { guestVm.toggleCard(it) },
            onMoveCard = { delta -> guestVm.moveSelectedCard(delta) },
            onReorderCard = { cardId, targetIdx -> guestVm.reorderCard(cardId, targetIdx) },
            onSortHand = { guestVm.sortHand() },
            onPlaySelected = { guestVm.playSelected(strings.invalidMoveMsg) },
            onPassTurn = { guestVm.passTurn() },
            onDrawOrEatPhom = { guestVm.drawOrEatPhom(it) },
            onLayPhomMelds = { guestVm.layPhomMelds(strings.invalidMoveMsg) },
            onAttachToMeld = { meldId -> guestVm.attachToPhomMeld(meldId, strings.invalidMoveMsg) },
            onDeclareSam = { guestVm.declareSam() },
            onRevealBaCay = { guestVm.revealBaCay() },
            onNewMatch = {
                guestVm.startMatch(
                    activeTable.gameType,
                    activeTable.difficulty,
                    if (strings.isVietnamese) "Bạn" else "You",
                )
            },
            onExitTable = { guestVm.exitMatch() },
        )
    } else {
        OfflineGuestLobbyScreen(
            offlinePoints = offlinePoints,
            offlineWins = offlineWins,
            offlineMatches = offlineMatches,
            onStartMatch = { game, diff ->
                guestVm.startMatch(game, diff, if (strings.isVietnamese) "Bạn" else "You")
            },
            onBackToAuth = onExitGuest,
        )
    }
}

@Composable
private fun AuthenticatedAppShell(
    currentUserId: String,
    displayName: String?,
    email: String?,
    currentLanguage: String,
    prefsStore: LocalPreferencesStore,
    onSignOut: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val viewModel: MainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MainViewModel(
                    repository = CardGameRepository(db),
                    prefsStore = prefsStore,
                    currentUserId = currentUserId,
                    initialDisplayName = displayName,
                    initialEmail = email,
                )
            }
        }
    )

    val userAccountState by viewModel.userAccountState.collectAsStateWithLifecycle()
    val profileState by viewModel.publicProfileState.collectAsStateWithLifecycle()
    val leaderboardState by viewModel.leaderboardState.collectAsStateWithLifecycle()
    val matchLogsState by viewModel.matchLogsState.collectAsStateWithLifecycle()
    val opponentsState by viewModel.opponentsState.collectAsStateWithLifecycle()
    val missionLogsState by viewModel.missionLogsState.collectAsStateWithLifecycle()
    val friendRequestsState by viewModel.friendRequestsState.collectAsStateWithLifecycle()
    val roomInvitesState by viewModel.roomInvitesState.collectAsStateWithLifecycle()
    val deletedInvitedRoomIds by viewModel.deletedInvitedRoomIds.collectAsStateWithLifecycle()
    val publicRoomsState by viewModel.publicRoomsState.collectAsStateWithLifecycle()
    val myRoomsState by viewModel.myRoomsState.collectAsStateWithLifecycle()
    val activeRoom by viewModel.activeRoomState.collectAsStateWithLifecycle()
    val activeRoomMessages by viewModel.activeRoomMessages.collectAsStateWithLifecycle()
    val offlineTable by viewModel.offlineTable.collectAsStateWithLifecycle()
    val awaitingDeal by viewModel.awaitingDeal.collectAsStateWithLifecycle()
    val dealTriggerCount by viewModel.dealTriggerCount.collectAsStateWithLifecycle()
    val onlineHandOrderIds by viewModel.onlineHandOrderIds.collectAsStateWithLifecycle()
    val selectedCardIds by viewModel.selectedCardIds.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()
    val pendingSyncCount by viewModel.pendingSyncCount.collectAsStateWithLifecycle()
    val globalConfig by viewModel.globalGameConfig.collectAsStateWithLifecycle()
    val adminGateState by viewModel.adminGateState.collectAsStateWithLifecycle()
    val guardedRoomConflict by viewModel.guardedRoomConflict.collectAsStateWithLifecycle()
    val inspectedPlayer by viewModel.inspectedPlayerProfile.collectAsStateWithLifecycle()
    val directSearchedPlayer by viewModel.directSearchedPlayer.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val userAccount = (userAccountState as? UiState.Success)?.data
    val lifecycleOwner = LocalLifecycleOwner.current

    val allFriendRequests = (friendRequestsState as? UiState.Success)?.data ?: emptyList()
    val allRoomInvites = (roomInvitesState as? UiState.Success)?.data ?: emptyList()
    val pendingFriendRequests = remember(allFriendRequests, currentUserId) {
        allFriendRequests.filter { it.toUid == currentUserId && it.status == "pending" }
    }
    val pendingRoomInvites = remember(allRoomInvites, currentUserId) {
        allRoomInvites.filter { it.toUid == currentUserId && it.status == "pending" }
    }
    val activePendingRoomInvites = remember(pendingRoomInvites, deletedInvitedRoomIds) {
        pendingRoomInvites.filterNot { it.roomId in deletedInvitedRoomIds }
    }
    val pendingNotificationCount = pendingFriendRequests.size + activePendingRoomInvites.size

    var seededInitialAlerts by remember { mutableStateOf(false) }
    val notifiedInviteIds = remember { mutableSetOf<String>() }
    LaunchedEffect(roomInvitesState, friendRequestsState, deletedInvitedRoomIds, userAccount?.notificationsEnabled) {
        if (roomInvitesState !is UiState.Success || friendRequestsState !is UiState.Success) return@LaunchedEffect
        val currentIds = (activePendingRoomInvites.map { "room_${it.id}" } + pendingFriendRequests.map { "friend_${it.id}" }).toSet()
        if (!seededInitialAlerts) {
            notifiedInviteIds.addAll(currentIds)
            seededInitialAlerts = true
            return@LaunchedEffect
        }
        val alertsEnabled = userAccount?.notificationsEnabled ?: true
        activePendingRoomInvites.forEach { inv ->
            val keyId = "room_${inv.id}"
            if (keyId !in notifiedInviteIds) {
                notifiedInviteIds.add(keyId)
                if (alertsEnabled) {
                    NotificationHelper.showNotification(
                        context = context,
                        title = strings.notificationsTitle,
                        body = "${inv.fromName} ${strings.notifRoomInviteDesc}: ${inv.roomName} (${inv.roomId})",
                        isVietnamese = strings.isVietnamese,
                    )
                }
            }
        }
        pendingFriendRequests.forEach { req ->
            val keyId = "friend_${req.id}"
            if (keyId !in notifiedInviteIds) {
                notifiedInviteIds.add(keyId)
                if (alertsEnabled) {
                    NotificationHelper.showNotification(
                        context = context,
                        title = strings.notificationsTitle,
                        body = "${req.fromName} ${strings.notifFriendInviteDesc}",
                        isVietnamese = strings.isVietnamese,
                    )
                }
            }
        }
    }

    DisposableEffect(lifecycleOwner, currentUserId) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshDailyMissionsIfNewDay()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Full-screen game table takes priority over tabs
    val currentOffline = offlineTable
    if (currentOffline != null) {
        GameTableScreen(
            tableState = currentOffline,
            currentUserId = currentUserId,
            selectedCardIds = selectedCardIds,
            bannerMessage = bannerMessage,
            awaitingDeal = awaitingDeal,
            dealTriggerCount = dealTriggerCount,
            onDismissBanner = { viewModel.clearBanner() },
            onDealCards = { viewModel.triggerDealCards() },
            onToggleCard = { viewModel.toggleCardSelection(it) },
            onMoveCard = { delta -> viewModel.moveSelectedCard(delta) },
            onReorderCard = { cardId, targetIdx -> viewModel.reorderHumanCard(cardId, targetIdx) },
            onSortHand = { viewModel.sortHumanHand() },
            onPlaySelected = { viewModel.playSelectedCards(strings.invalidMoveMsg) },
            onPassTurn = { viewModel.passCurrentTurn() },
            onDrawOrEatPhom = { viewModel.drawOrEatPhom(it) },
            onLayPhomMelds = { viewModel.layPhomMelds(strings.invalidMoveMsg) },
            onAttachToMeld = { meldId -> viewModel.attachToPhomMeld(meldId, strings.invalidMoveMsg) },
            onDeclareSam = { viewModel.declareSam() },
            onRevealBaCay = { viewModel.revealBaCay() },
            onNewMatch = {
                viewModel.startOfflineBotMatch(currentOffline.gameType, currentOffline.difficulty)
            },
            onExitTable = { viewModel.exitGameTable() },
        )
        return
    }

    val room = activeRoom
    if (room != null) {
        val onlineTable = remember(room.gameState) {
            VietnameseCardEngine.fromFirestoreMap(room.gameState)
        }
        if (room.status == "waiting" || onlineTable == null) {
            val publicPlayers = (leaderboardState as? UiState.Success)?.data ?: emptyList()
            val profilesByUid = remember(publicPlayers) { publicPlayers.associateBy { it.userId } }
            val confirmedFriendProfiles = remember(allFriendRequests, profilesByUid, currentUserId) {
                allFriendRequests
                    .filter { it.status == "accepted" }
                    .map { req ->
                        val partnerUid = req.partnerUid(currentUserId)
                        profilesByUid[partnerUid] ?: PublicProfile(
                            userId = partnerUid,
                            displayName = req.partnerName(currentUserId),
                            avatarId = req.partnerAvatarId(currentUserId),
                            titleId = req.partnerTitleId(currentUserId),
                        )
                    }
            }
            val pendingInvitedUids = remember(allRoomInvites, room.id) {
                allRoomInvites
                    .filter { it.roomId == room.id && it.status == "pending" }
                    .mapTo(HashSet()) { it.toUid }
            }
            val waitingSnackbar = remember { SnackbarHostState() }
            LaunchedEffect(bannerMessage) {
                val msg = bannerMessage
                if (msg != null) {
                    waitingSnackbar.showSnackbar(msg)
                    viewModel.clearBanner()
                }
            }
            Box(modifier = Modifier.fillMaxSize()) {
                OnlineWaitingRoomScreen(
                    room = room,
                    currentUserId = currentUserId,
                    messages = activeRoomMessages,
                    confirmedFriendProfiles = confirmedFriendProfiles,
                    publicPlayers = publicPlayers,
                    pendingInvitedUids = pendingInvitedUids,
                    onAddBot = { viewModel.addBotToActiveRoom() },
                    onRemoveBot = { botUid -> viewModel.removeBotFromActiveRoom(botUid) },
                    onInvitePlayer = { player ->
                        viewModel.invitePlayerToActiveRoom(
                            player = player,
                            invitedSuccessMsg = "${strings.invitedSuccessPrefix} ${player.displayName}",
                        )
                    },
                    onStartMatch = { viewModel.startActiveOnlineRoom() },
                    onLeaveRoom = { viewModel.leaveActiveRoom() },
                    onReturnHome = { viewModel.minimizeActiveRoom() },
                    onSendMessage = { viewModel.sendChatMessage(it) },
                )
                SnackbarHost(
                    hostState = waitingSnackbar,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(bottom = 68.dp),
                )
            }
        } else {
            GameTableScreen(
                tableState = onlineTable,
                currentUserId = currentUserId,
                selectedCardIds = selectedCardIds,
                bannerMessage = bannerMessage,
                dealTriggerCount = dealTriggerCount,
                isRoomHost = room.hostUid == currentUserId,
                roomBetPoints = room.betPoints,
                onlineHandOrderIds = onlineHandOrderIds,
                roomMessages = activeRoomMessages,
                onDismissBanner = { viewModel.clearBanner() },
                onToggleCard = { viewModel.toggleCardSelection(it) },
                onMoveCard = { delta -> viewModel.moveSelectedCard(delta) },
                onReorderCard = { cardId, targetIdx -> viewModel.reorderHumanCard(cardId, targetIdx) },
                onSortHand = { viewModel.sortHumanHand() },
                onPlaySelected = { viewModel.playSelectedCards(strings.invalidMoveMsg) },
                onPassTurn = { viewModel.passCurrentTurn() },
                onDrawOrEatPhom = { viewModel.drawOrEatPhom(it) },
                onLayPhomMelds = { viewModel.layPhomMelds(strings.invalidMoveMsg) },
                onAttachToMeld = { meldId -> viewModel.attachToPhomMeld(meldId, strings.invalidMoveMsg) },
                onDeclareSam = { viewModel.declareSam() },
                onRevealBaCay = { viewModel.revealBaCay() },
                onSendChat = { viewModel.sendChatMessage(it) },
                onReturnToWaitingRoom = { viewModel.returnActiveRoomToWaiting() },
                onNewMatch = { viewModel.startActiveOnlineRoom() },
                onExitTable = { viewModel.leaveActiveRoom() },
                onReturnHome = { viewModel.minimizeActiveRoom() },
            )
        }
        return
    }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showNotificationsScreen by rememberSaveable { mutableStateOf(false) }
    var showPlayerDetailScreen by rememberSaveable { mutableStateOf(false) }
    var settingsTapCount by remember { mutableIntStateOf(0) }
    var lastSettingsTapAtMs by remember { mutableLongStateOf(0L) }
    var showAdminPasswordDialog by remember { mutableStateOf(false) }
    var showAdminConfigDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(bannerMessage) {
        val msg = bannerMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    if (showNotificationsScreen) {
        Box(modifier = Modifier.fillMaxSize()) {
            NotificationsScreen(
                currentUserId = currentUserId,
                globalConfig = globalConfig,
                roomInvites = allRoomInvites,
                deletedRoomIds = deletedInvitedRoomIds,
                friendRequests = allFriendRequests,
                onAcceptRoomInvite = { invite ->
                    if (invite.roomId in deletedInvitedRoomIds) return@NotificationsScreen
                    val activeJoined = ((myRoomsState as? UiState.Success)?.data ?: emptyList())
                        .firstOrNull { currentUserId in it.memberUids && it.id != invite.roomId }
                    if (activeJoined != null) {
                        viewModel.leaveRoom(activeJoined) {
                            viewModel.acceptRoomInvite(invite) {
                                showNotificationsScreen = false
                            }
                        }
                    } else {
                        viewModel.acceptRoomInvite(invite) {
                            showNotificationsScreen = false
                        }
                    }
                },
                onDeclineRoomInvite = { inviteId ->
                    val inv = allRoomInvites.firstOrNull { it.id == inviteId }
                    if (inv != null && inv.roomId in deletedInvitedRoomIds) return@NotificationsScreen
                    viewModel.declineRoomInvite(inviteId, strings.notifInviteDeclinedToast)
                },
                onAcceptFriendRequest = { req ->
                    viewModel.respondToFriendRequest(
                        request = req,
                        accept = true,
                        acceptedMsg = strings.friendAcceptedToast,
                        declinedMsg = strings.friendDeclinedToast,
                    )
                },
                onDeclineFriendRequest = { req ->
                    viewModel.respondToFriendRequest(
                        request = req,
                        accept = false,
                        acceptedMsg = strings.friendAcceptedToast,
                        declinedMsg = strings.friendDeclinedToast,
                    )
                },
                onBack = { showNotificationsScreen = false },
            )
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(bottom = 16.dp),
            )
        }
        return
    }

    if (showPlayerDetailScreen) {
        Box(modifier = Modifier.fillMaxSize()) {
            PlayerDetailScreen(
                currentUserId = currentUserId,
                profile = profile,
                userAccount = userAccount,
                globalConfig = globalConfig,
                matchLogsState = matchLogsState,
                friendRequests = allFriendRequests,
                inspectedPlayer = inspectedPlayer,
                onInspectPlayer = { uid, name -> viewModel.inspectPlayerProfile(uid, name) },
                onDismissInspectedPlayer = { viewModel.clearInspectedPlayerProfile() },
                onSendFriendRequest = { target ->
                    viewModel.sendFriendRequest(
                        target = target,
                        sentMsg = strings.friendInviteSentToast,
                        alreadyFriendsMsg = strings.alreadyFriendsToast,
                        alreadyPendingMsg = strings.alreadyPendingToast,
                    )
                },
                onRespondFriendRequest = { req, accept ->
                    viewModel.respondToFriendRequest(
                        request = req,
                        accept = accept,
                        acceptedMsg = strings.friendAcceptedToast,
                        declinedMsg = strings.friendDeclinedToast,
                    )
                },
                onShowMessage = { msg -> viewModel.showBanner(msg) },
                onClaimDailyCheckIn = { viewModel.claimDailyCheckIn(context, strings.isVietnamese) },
                onClaimMission = { id, pts -> viewModel.claimDailyMission(id, pts) },
                onClaimRankMission = { missionId -> viewModel.claimRankUpMission(missionId) },
                onBack = {
                    viewModel.clearInspectedPlayerProfile()
                    showPlayerDetailScreen = false
                },
            )
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(bottom = 16.dp),
            )
        }
        return
    }

    val handleTabTap: (Int) -> Unit = { tappedIdx ->
        if (tappedIdx == 4) {
            val now = System.currentTimeMillis()
            settingsTapCount = if (now - lastSettingsTapAtMs <= 2500L) settingsTapCount + 1 else 1
            lastSettingsTapAtMs = now
            if (settingsTapCount >= 7) {
                settingsTapCount = 0
                showAdminPasswordDialog = true
            }
        } else {
            settingsTapCount = 0
        }
    }

    val navItems = listOf(
        Triple(strings.navPlay, Icons.Filled.Style, Icons.Outlined.Style),
        Triple(strings.navFriends, Icons.Filled.Group, Icons.Outlined.Group),
        Triple(strings.navSocial, Icons.Filled.EmojiEvents, Icons.Outlined.EmojiEvents),
        Triple(strings.navRewards, Icons.Filled.CardGiftcard, Icons.Outlined.CardGiftcard),
        Triple(strings.navProfile, Icons.Filled.Settings, Icons.Outlined.Settings),
    )

    val useRail = LocalConfiguration.current.screenWidthDp >= 600

    val tabContent: @Composable () -> Unit = {
        when (selectedTab) {
            0 -> HomeLobbyScreen(
                currentUserId = currentUserId,
                profile = profile,
                globalConfig = globalConfig,
                publicRoomsState = publicRoomsState,
                myRoomsState = myRoomsState,
                pendingNotificationCount = pendingNotificationCount,
                onOpenNotifications = { showNotificationsScreen = true },
                onOpenPlayerDetail = { showPlayerDetailScreen = true },
                onStartOfflineBot = { g, d -> viewModel.startOfflineBotMatch(g, d) },
                onCreateRoom = { game, vis, max, bet ->
                    viewModel.createOnlineRoom(game, vis, max, bet)
                },
                onJoinRoomByCode = { code -> viewModel.joinOnlineRoom(code) },
                onOpenRoom = { id -> viewModel.openRoom(id) },
                onLeaveRoomAndProceed = { roomToLeave, onLeft ->
                    viewModel.leaveRoom(roomToLeave, onLeft)
                },
                onDeleteRoom = { room -> viewModel.deleteRoom(room) },
            )
            1 -> FriendsScreen(
                currentUserId = currentUserId,
                globalConfig = globalConfig,
                friendRequestsState = friendRequestsState,
                leaderboardState = leaderboardState,
                opponentsState = opponentsState,
                directSearchedPlayer = directSearchedPlayer,
                onLookupPlayerById = { q -> viewModel.lookupPlayerByRawId(q) },
                onSendFriendRequest = { target ->
                    viewModel.sendFriendRequest(
                        target = target,
                        sentMsg = strings.friendInviteSentToast,
                        alreadyFriendsMsg = strings.alreadyFriendsToast,
                        alreadyPendingMsg = strings.alreadyPendingToast,
                    )
                },
                onRespondFriendRequest = { req, accept ->
                    viewModel.respondToFriendRequest(
                        request = req,
                        accept = accept,
                        acceptedMsg = strings.friendAcceptedToast,
                        declinedMsg = strings.friendDeclinedToast,
                    )
                },
                onRemoveFriendOrCancel = { reqId ->
                    viewModel.removeFriendOrCancelRequest(reqId, strings.friendRemovedToast)
                },
            )
            2 -> SocialLeaderboardScreen(
                currentUserId = currentUserId,
                globalConfig = globalConfig,
                leaderboardState = leaderboardState,
            )
            3 -> RewardsEventsScreen(
                userAccount = userAccount,
                publicProfile = profile,
                globalConfig = globalConfig,
                missionLogsState = missionLogsState,
                onCheckDailyReset = { viewModel.refreshDailyMissionsIfNewDay() },
                onClaimDailyCheckIn = { viewModel.claimDailyCheckIn(context, strings.isVietnamese) },
                onClaimMission = { id, pts -> viewModel.claimDailyMission(id, pts) },
                onClaimRankMission = { missionId -> viewModel.claimRankUpMission(missionId) },
                onClaimEvent = { id, pts -> viewModel.claimHolidayEvent(id, pts) },
            )
            4 -> ProfileScreen(
                profile = profile,
                userAccount = userAccount,
                globalConfig = globalConfig,
                currentLanguage = currentLanguage,
                pendingSyncCount = pendingSyncCount,
                onSaveCustomization = { name, av, fr, ti, show ->
                    viewModel.saveProfileCustomization(name, av, fr, ti, show)
                },
                onLanguageChange = { viewModel.setLanguage(it) },
                onNotificationsToggle = { viewModel.setNotificationsEnabled(it, context, strings.isVietnamese) },
                onTestNotification = { viewModel.sendTestNotification(context, strings.isVietnamese) },
                onSyncNow = { viewModel.syncNow() },
                onSignOut = onSignOut,
            )
        }
    }

    if (useRail) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                NavigationRail {
                    navItems.forEachIndexed { idx, item ->
                        NavigationRailItem(
                            selected = selectedTab == idx,
                            onClick = {
                                handleTabTap(idx)
                                selectedTab = idx
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selectedTab == idx) item.second else item.third,
                                    contentDescription = item.first,
                                )
                            },
                            label = { Text(item.first) },
                        )
                    }
                }
                Box(modifier = Modifier.fillMaxSize()) {
                    tabContent()
                }
            }
        }
    } else {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars),
            ) {
                tabContent()
            }

            FloatingGlassNavBar(
                items = navItems,
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it },
                onItemTap = handleTabTap,
                modifier = Modifier.align(Alignment.BottomCenter),
            )

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(bottom = 96.dp),
            )
        }
    }

    if (showAdminPasswordDialog) {
        AdminPasswordDialog(
            gateState = adminGateState,
            onVerify = { entered ->
                viewModel.verifyAdminPassword(entered, strings.adminWrongPassword) {
                    showAdminPasswordDialog = false
                    showAdminConfigDialog = true
                }
            },
            onDismiss = {
                showAdminPasswordDialog = false
                viewModel.resetAdminGateState()
            },
        )
    }

    if (showAdminConfigDialog) {
        AdminGameConfigDialog(
            globalConfig = globalConfig,
            onAddMission = { titleVi, titleEn, metric, target, reward, tier ->
                viewModel.addCustomMission(
                    titleVi = titleVi,
                    titleEn = titleEn,
                    metric = metric,
                    target = target,
                    rewardPoints = reward,
                    difficultyTier = tier,
                    successMsg = strings.adminMissionAddedMsg,
                )
            },
            onDeleteMission = { missionId ->
                viewModel.deleteCustomMission(missionId)
            },
            onSaveRankConditions = { rate, streak, rankMap ->
                viewModel.saveGlobalRankConditions(
                    minWinRatePercent = rate,
                    minWinStreak = streak,
                    rankMinPoints = rankMap,
                    successMsg = strings.adminRankSavedMsg,
                )
            },
            onDismiss = { showAdminConfigDialog = false },
        )
    }

    val roomConflict = guardedRoomConflict
    if (roomConflict != null) {
        ActiveRoomGuardDialog(
            room = roomConflict.existingRoom,
            onStayInRoom = { viewModel.stayInGuardedRoom() },
            onLeaveAndProceed = { viewModel.leaveGuardedRoomAndProceed() },
            onDismiss = { viewModel.dismissGuardedRoomConflict() },
        )
    }
}

package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.i18n.LocalAppStrings
import com.example.model.BotDifficulty
import com.example.model.GameCatalog
import com.example.model.GameRoom
import com.example.model.GlobalGameConfig
import com.example.model.PublicProfile
import com.example.model.VietnameseGameType
import com.example.ui.components.BeginnerGuideDialog
import com.example.ui.components.FluidMotion
import com.example.ui.components.LocalReducedMotion
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.components.TranslucentMaterialSurface
import com.example.ui.components.fluidPressScale
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.HairlineSlate
import com.example.ui.theme.JadePrimary
import com.example.ui.theme.LacquerCrimson
import com.example.ui.theme.MemberColors
import com.example.ui.theme.MintSecondary
import com.example.ui.theme.PureWhite
import com.example.ui.viewmodel.UiState
import kotlinx.coroutines.delay

private sealed interface LobbySubScreen {
    data object Main : LobbySubScreen
    data class CreateTable(val game: VietnameseGameType) : LobbySubScreen
}

private sealed interface PendingGuardedLobbyAction {
    data class ChooseGame(val game: VietnameseGameType) : PendingGuardedLobbyAction
    data class JoinRoomCode(val roomCode: String) : PendingGuardedLobbyAction
    data class StartOfflineBot(val game: VietnameseGameType, val difficulty: BotDifficulty) : PendingGuardedLobbyAction
    data class CreateRoom(
        val game: VietnameseGameType,
        val visibility: String,
        val maxPlayers: Int,
        val betPoints: Long,
    ) : PendingGuardedLobbyAction
}

@Composable
fun HomeLobbyScreen(
    currentUserId: String = "",
    profile: PublicProfile?,
    globalConfig: GlobalGameConfig = GlobalGameConfig(),
    publicRoomsState: UiState<List<GameRoom>>,
    myRoomsState: UiState<List<GameRoom>>,
    pendingNotificationCount: Int = 0,
    onOpenNotifications: () -> Unit = {},
    onOpenPlayerDetail: () -> Unit = {},
    onStartOfflineBot: (VietnameseGameType, BotDifficulty) -> Unit,
    onCreateRoom: (VietnameseGameType, String, Int, Long) -> Unit,
    onJoinRoomByCode: (String) -> Unit,
    onOpenRoom: (String) -> Unit,
    onLeaveRoomAndProceed: (GameRoom, () -> Unit) -> Unit = { _, onLeft -> onLeft() },
    onDeleteRoom: (GameRoom) -> Unit,
) {
    val strings = LocalAppStrings.current
    val reducedMotion = LocalReducedMotion.current
    var subScreen by remember { mutableStateOf<LobbySubScreen>(LobbySubScreen.Main) }
    var highlightedGame by remember { mutableStateOf(VietnameseGameType.TIEN_LEN_MN) }
    var guideGame by remember { mutableStateOf(VietnameseGameType.TIEN_LEN_MN) }
    var showGuide by remember { mutableStateOf(false) }
    var showRankDialog by remember { mutableStateOf(false) }
    var roomCode by remember { mutableStateOf("") }
    var pendingGuardedAction by remember { mutableStateOf<PendingGuardedLobbyAction?>(null) }

    val myRooms = (myRoomsState as? UiState.Success)?.data ?: emptyList()
    val publicRooms = (publicRoomsState as? UiState.Success)?.data ?: emptyList()
    val combinedRooms = (myRooms + publicRooms).distinctBy { it.id }
    val effectiveUid = currentUserId.ifBlank { profile?.userId.orEmpty() }
    val activeJoinedRoom = remember(combinedRooms, effectiveUid) {
        if (effectiveUid.isBlank()) null else combinedRooms.firstOrNull { effectiveUid in it.memberUids }
    }
    val joinOrGuardRoomCode: (String) -> Unit = { code ->
        val cleaned = code.trim()
        if (cleaned.isNotEmpty()) {
            if (activeJoinedRoom != null) {
                if (cleaned.equals(activeJoinedRoom.id, ignoreCase = true)) {
                    onOpenRoom(activeJoinedRoom.id)
                } else {
                    pendingGuardedAction = PendingGuardedLobbyAction.JoinRoomCode(cleaned)
                }
            } else {
                onJoinRoomByCode(cleaned)
            }
        }
    }

    AnimatedContent(
        targetState = subScreen,
        transitionSpec = {
            if (reducedMotion) {
                fadeIn() togetherWith fadeOut()
            } else {
                (fadeIn(FluidMotion.defaultSpring()) +
                    scaleIn(initialScale = 0.97f, animationSpec = FluidMotion.defaultSpring())) togetherWith fadeOut()
            }
        },
        label = "lobbySubScreen",
    ) { currentScreen ->
        when (currentScreen) {
            LobbySubScreen.Main -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    // Compact Header Pill with Rank & Progress Bar on the right
                    item {
                        val pts = profile?.points ?: 100L
                        val wins = profile?.wins ?: 0L
                        val totalMatches = profile?.totalMatches ?: 0L
                        val winStreak = profile?.winStreak ?: 0L
                        val rankProgress = GameCatalog.rankProgressFor(
                            points = pts,
                            wins = wins,
                            totalMatches = totalMatches,
                            winStreak = winStreak,
                            config = globalConfig,
                        )
                        val rankColor = GameCatalog.colorFromHex(rankProgress.currentTier.colorHex)
                        val rankName = if (strings.isVietnamese) rankProgress.currentTier.nameVi else rankProgress.currentTier.nameEn
                        val nextGoalText = rankProgress.nextTier?.let { next ->
                            when (rankProgress.activeSequentialStep) {
                                1 -> "$pts/${next.minPoints}"
                                2 -> "${rankProgress.winRatePercent}%/${rankProgress.requiredWinRatePercent}%"
                                3 -> "$winStreak/${rankProgress.requiredWinStreak}"
                                else -> next.badge
                            }
                        } ?: "$pts (${strings.maxRankLabel})"

                        TranslucentMaterialSurface(
                            shape = RoundedCornerShape(22.dp),
                            shadowElevation = 4.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onOpenPlayerDetail() }
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                        .testTag("lobby_player_detail_button"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    PlayerAvatarBadge(
                                        avatarId = profile?.avatarId ?: "lac_hong",
                                        frameId = profile?.frameId ?: "jade_classic",
                                        size = 44.dp,
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = profile?.displayName?.ifBlank { strings.appName } ?: strings.appName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "$pts ${if (strings.isVietnamese) "điểm" else "pts"} • $wins ${strings.winsLabel}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.End,
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier
                                            .width(96.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { showRankDialog = true }
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                            .testTag("lobby_rank_progress"),
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = rankColor.copy(alpha = 0.14f),
                                        ) {
                                            Text(
                                                text = "${rankProgress.currentTier.badge} $rankName",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = rankColor,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
                                        }
                                        LinearProgressIndicator(
                                            progress = { rankProgress.progress },
                                            color = rankColor,
                                            trackColor = rankColor.copy(alpha = 0.18f),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(5.dp)
                                                .clip(RoundedCornerShape(3.dp)),
                                        )
                                        Text(
                                            text = nextGoalText,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    IconButton(
                                        onClick = onOpenNotifications,
                                        modifier = Modifier
                                            .fluidPressScale()
                                            .testTag("lobby_notifications_button"),
                                    ) {
                                        BadgedBox(
                                            badge = {
                                                if (pendingNotificationCount > 0) {
                                                    Badge(containerColor = LacquerCrimson, contentColor = PureWhite) {
                                                        Text(pendingNotificationCount.coerceAtMost(99).toString())
                                                    }
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Notifications,
                                                contentDescription = strings.notificationsTitle,
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { showGuide = true },
                                        modifier = Modifier
                                            .fluidPressScale()
                                            .testTag("lobby_guide_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                                            contentDescription = strings.beginnerGuide,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (activeJoinedRoom != null) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = JadePrimary.copy(alpha = 0.11f),
                                border = BorderStroke(1.dp, JadePrimary.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 52.dp)
                                    .fluidPressScale(pressedScale = 0.98f)
                                    .clickable { onOpenRoom(activeJoinedRoom.id) }
                                    .testTag("active_room_reenter_banner"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Groups,
                                        contentDescription = null,
                                        tint = JadePrimary,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${strings.activeTableBannerLabel}: ${activeJoinedRoom.roomName}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${strings.roomCodeLabel}: ${activeJoinedRoom.id}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = JadePrimary,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = JadePrimary,
                                    ) {
                                        Text(
                                            text = strings.reenterTableBtn,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = PureWhite,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Header Row: "Chọn Trò Chơi"
                    item {
                        Text(
                            text = strings.chooseGameTitle,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp),
                        )
                    }

                    // 4 standalone game cards styled cleanly without points
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            val gameRows = VietnameseGameType.entries.chunked(2)
                            gameRows.forEachIndexed { rowIdx, rowGames ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    rowGames.forEachIndexed { colIdx, game ->
                                        val globalIdx = rowIdx * 2 + colIdx
                                        val accentColor = MemberColors[globalIdx % MemberColors.size]
                                        val isHighlighted = highlightedGame == game
                                        Surface(
                                            shape = RoundedCornerShape(20.dp),
                                            color = if (isHighlighted) accentColor else lerp(PureWhite, accentColor, 0.07f),
                                            border = BorderStroke(
                                                width = if (isHighlighted) 2.dp else 1.dp,
                                                color = if (isHighlighted) accentColor else HairlineSlate,
                                            ),
                                            shadowElevation = if (isHighlighted) 3.dp else 1.dp,
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 96.dp)
                                                .fluidPressScale(pressedScale = 0.96f)
                                                .clickable {
                                                    highlightedGame = game
                                                    guideGame = game
                                                    if (activeJoinedRoom != null) {
                                                        pendingGuardedAction = PendingGuardedLobbyAction.ChooseGame(game)
                                                    } else {
                                                        subScreen = LobbySubScreen.CreateTable(game)
                                                    }
                                                }
                                                .testTag("game_card_${game.code}"),
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 16.dp, vertical = 18.dp),
                                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Style,
                                                    contentDescription = null,
                                                    tint = if (isHighlighted) PureWhite else accentColor,
                                                    modifier = Modifier.size(26.dp),
                                                )
                                                Text(
                                                    text = if (strings.isVietnamese) game.titleVi else game.titleEn,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Medium,
                                                    color = if (isHighlighted) PureWhite else MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Room Code Input + Instant Join Button
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = PureWhite),
                            border = BorderStroke(1.dp, HairlineSlate),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(strings.joinByCode, style = MaterialTheme.typography.titleMedium)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    OutlinedTextField(
                                        value = roomCode,
                                        onValueChange = { roomCode = it },
                                        label = { Text(strings.enterRoomCode) },
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("join_room_code_input"),
                                    )
                                    Button(
                                        onClick = { joinOrGuardRoomCode(roomCode) },
                                        enabled = roomCode.isNotBlank(),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 52.dp)
                                            .fluidPressScale(enabled = roomCode.isNotBlank())
                                            .testTag("confirm_join_room"),
                                    ) {
                                        Text(strings.enterCodeAndPlay, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }

                    // Active Tables Section Header
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = strings.activeTablesTitle,
                                style = MaterialTheme.typography.titleMedium,
                            )
                            val hasCreatorRooms = effectiveUid.isNotBlank() &&
                                combinedRooms.any { it.resolvedCreatorUid() == effectiveUid }
                            if (hasCreatorRooms) {
                                Text(
                                    text = strings.swipeDeleteRoomHint,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    when {
                        publicRoomsState is UiState.Loading -> {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                                }
                            }
                        }
                        combinedRooms.isEmpty() -> {
                            item {
                                TranslucentMaterialSurface(
                                    shape = RoundedCornerShape(18.dp),
                                    shadowElevation = 2.dp,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(20.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Groups,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(32.dp),
                                        )
                                        Text(
                                            text = strings.emptyRooms,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                        else -> {
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    combinedRooms.forEach { room ->
                                        key(room.id) {
                                            ActiveLobbyRoomRow(
                                                room = room,
                                                currentUserId = effectiveUid,
                                                onOpenRoom = onOpenRoom,
                                                onJoinRoomByCode = joinOrGuardRoomCode,
                                                onDeleteRoom = onDeleteRoom,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            is LobbySubScreen.CreateTable -> {
                CreateTableSubScreen(
                    game = currentScreen.game,
                    onStartOfflineBot = { gameType, difficulty ->
                        if (activeJoinedRoom != null) {
                            pendingGuardedAction = PendingGuardedLobbyAction.StartOfflineBot(gameType, difficulty)
                        } else {
                            onStartOfflineBot(gameType, difficulty)
                        }
                    },
                    onCreateRoom = { gameType, visibility, maxPlayers, betPoints ->
                        if (activeJoinedRoom != null) {
                            pendingGuardedAction = PendingGuardedLobbyAction.CreateRoom(
                                game = gameType,
                                visibility = visibility,
                                maxPlayers = maxPlayers,
                                betPoints = betPoints,
                            )
                        } else {
                            onCreateRoom(gameType, visibility, maxPlayers, betPoints)
                        }
                    },
                    onBack = { subScreen = LobbySubScreen.Main },
                )
            }
        }
    }

    if (showGuide) {
        BeginnerGuideDialog(initialGame = guideGame, onDismiss = { showGuide = false })
    }

    if (showRankDialog) {
        val pts = profile?.points ?: 100L
        val wins = profile?.wins ?: 0L
        val totalMatches = profile?.totalMatches ?: 0L
        val winStreak = profile?.winStreak ?: 0L
        val rankProgress = GameCatalog.rankProgressFor(
            points = pts,
            wins = wins,
            totalMatches = totalMatches,
            winStreak = winStreak,
            config = globalConfig,
        )
        val curName = if (strings.isVietnamese) rankProgress.currentTier.nameVi else rankProgress.currentTier.nameEn
        val nextTier = rankProgress.nextTier
        val nextName = nextTier?.let { if (strings.isVietnamese) it.nameVi else it.nameEn }
        val winRateLabel = if (strings.isVietnamese) {
            "Tỉ lệ thắng ≥ ${rankProgress.requiredWinRatePercent}%"
        } else {
            "Win Rate ≥ ${rankProgress.requiredWinRatePercent}%"
        }
        val streakLabel = if (strings.isVietnamese) {
            "Thắng liên tiếp ≥ ${rankProgress.requiredWinStreak} trận"
        } else {
            "${rankProgress.requiredWinStreak}+ Win Streak"
        }

        Dialog(onDismissRequest = { showRankDialog = false }) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = PureWhite,
                border = BorderStroke(1.dp, HairlineSlate),
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = strings.rankCriteriaTitle,
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = if (nextName != null) {
                            "${rankProgress.currentTier.badge} $curName → ${nextTier.badge} $nextName"
                        } else {
                            "${rankProgress.currentTier.badge} $curName (${strings.maxRankLabel})"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = GameCatalog.colorFromHex(rankProgress.currentTier.colorHex),
                        fontWeight = FontWeight.Bold,
                    )
                    if (nextTier != null) {
                        val ptsDone = if (rankProgress.meetsPointsForNext) "✅" else "⏳"
                        val rateDone = when {
                            !rankProgress.meetsPointsForNext -> "🔒"
                            rankProgress.meetsWinRate -> "✅"
                            else -> "⏳"
                        }
                        val rateLockSuffix = if (!rankProgress.meetsPointsForNext) " (${strings.rankSeqWaitPrevStep})" else ""
                        Text(
                            text = "$ptsDone 1. ${strings.rankReqPoints}: $pts / ${nextTier.minPoints}",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            text = "$rateDone 2. $winRateLabel: ${rankProgress.winRatePercent}% ($wins/$totalMatches)$rateLockSuffix",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (rankProgress.meetsPointsForNext) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                        if (rankProgress.isNextMajorRank && rankProgress.requiredWinStreak > 0L) {
                            val streakDone = when {
                                !rankProgress.meetsWinRate -> "🔒"
                                rankProgress.meetsWinStreak -> "✅"
                                else -> "⏳"
                            }
                            val streakLockSuffix = if (!rankProgress.meetsWinRate) " (${strings.rankSeqWaitPrevStep})" else ""
                            Text(
                                text = "$streakDone 3. $streakLabel: $winStreak / ${rankProgress.requiredWinStreak}$streakLockSuffix",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (rankProgress.meetsWinRate) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        Button(onClick = { showRankDialog = false }) {
                            Text(strings.close)
                        }
                    }
                }
            }
        }
    }

    val guardedAction = pendingGuardedAction
    if (guardedAction != null && activeJoinedRoom != null) {
        ActiveRoomGuardDialog(
            room = activeJoinedRoom,
            onStayInRoom = {
                val roomId = activeJoinedRoom.id
                pendingGuardedAction = null
                subScreen = LobbySubScreen.Main
                onOpenRoom(roomId)
            },
            onLeaveAndProceed = {
                val roomToLeave = activeJoinedRoom
                val actionToRun = guardedAction
                pendingGuardedAction = null
                onLeaveRoomAndProceed(roomToLeave) {
                    when (actionToRun) {
                        is PendingGuardedLobbyAction.ChooseGame -> {
                            subScreen = LobbySubScreen.CreateTable(actionToRun.game)
                        }
                        is PendingGuardedLobbyAction.JoinRoomCode -> {
                            onJoinRoomByCode(actionToRun.roomCode)
                        }
                        is PendingGuardedLobbyAction.StartOfflineBot -> {
                            subScreen = LobbySubScreen.Main
                            onStartOfflineBot(actionToRun.game, actionToRun.difficulty)
                        }
                        is PendingGuardedLobbyAction.CreateRoom -> {
                            subScreen = LobbySubScreen.Main
                            onCreateRoom(
                                actionToRun.game,
                                actionToRun.visibility,
                                actionToRun.maxPlayers,
                                actionToRun.betPoints,
                            )
                        }
                    }
                }
            },
            onDismiss = { pendingGuardedAction = null },
        )
    }
}

@Composable
fun ActiveRoomGuardDialog(
    room: GameRoom,
    onStayInRoom: () -> Unit,
    onLeaveAndProceed: () -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = PureWhite,
            border = BorderStroke(1.dp, HairlineSlate),
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("active_room_guard_dialog"),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = strings.activeRoomGuardTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = String.format(
                        strings.activeRoomGuardBody,
                        room.roomName.ifBlank { room.id },
                        room.id,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onStayInRoom,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .fluidPressScale()
                            .testTag("guard_stay_in_room_button"),
                    ) {
                        Text(
                            text = strings.stayAndEnterTableBtn,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    OutlinedButton(
                        onClick = onLeaveAndProceed,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, LacquerCrimson.copy(alpha = 0.55f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = LacquerCrimson),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .fluidPressScale()
                            .testTag("guard_leave_room_button"),
                    ) {
                        Text(
                            text = strings.leaveTableToChooseBtn,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveLobbyRoomRow(
    room: GameRoom,
    currentUserId: String,
    onOpenRoom: (String) -> Unit,
    onJoinRoomByCode: (String) -> Unit,
    onDeleteRoom: (GameRoom) -> Unit,
) {
    val strings = LocalAppStrings.current
    val isCreator = currentUserId.isNotBlank() && room.resolvedCreatorUid() == currentUserId
    val gameType = VietnameseGameType.fromCode(room.gameType)
    val seats = room.parsedSeats()
    val statusLabel = when (room.status) {
        "playing" -> strings.roomStatusPlaying
        "finished" -> strings.roomStatusFinished
        else -> strings.roomStatusWaiting
    }
    val statusColor = when (room.status) {
        "playing" -> GoldAccent
        "finished" -> MintSecondary
        else -> MaterialTheme.colorScheme.primary
    }

    val roomCard: @Composable () -> Unit = {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhite),
            border = BorderStroke(1.dp, HairlineSlate),
            modifier = Modifier
                .fillMaxWidth()
                .fluidPressScale(pressedScale = 0.98f)
                .clickable {
                    if (currentUserId.isNotBlank() && currentUserId in room.memberUids) {
                        onOpenRoom(room.id)
                    } else {
                        onJoinRoomByCode(room.id)
                    }
                }
                .testTag("room_item_${room.id}"),
        ) {
            Row(
                modifier = Modifier.padding(14.dp).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(room.roomName, style = MaterialTheme.typography.titleMedium)
                        if (isCreator) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Text(
                                    text = strings.roomCreatorBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    val betLabel = if (room.betPoints > 0L) {
                        " • ${strings.betPointsLabel} ${room.betPoints}đ"
                    } else ""
                    Text(
                        text = "${if (strings.isVietnamese) gameType.titleVi else gameType.titleEn} • ${room.id}$betLabel",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = statusColor.copy(alpha = 0.14f),
                    ) {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = statusColor,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = "${seats.size}/${room.maxPlayers}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
            }
        }
    }

    if (isCreator) {
        val dismissState = rememberSwipeToDismissBoxState(
            confirmValueChange = { value ->
                if (value == SwipeToDismissBoxValue.EndToStart) {
                    onDeleteRoom(room)
                    true
                } else {
                    false
                }
            },
        )
        LaunchedEffect(dismissState.currentValue) {
            if (dismissState.currentValue == SwipeToDismissBoxValue.EndToStart) {
                delay(700L)
                dismissState.reset()
            }
        }
        SwipeToDismissBox(
            state = dismissState,
            enableDismissFromStartToEnd = false,
            enableDismissFromEndToStart = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("swipe_delete_room_${room.id}"),
            backgroundContent = {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(18.dp))
                        .background(LacquerCrimson)
                        .padding(horizontal = 18.dp),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = strings.deleteRoom,
                            tint = PureWhite,
                        )
                        Text(
                            text = strings.deleteRoom,
                            color = PureWhite,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            },
        ) {
            roomCard()
        }
    } else {
        roomCard()
    }
}

@Composable
private fun CreateTableSubScreen(
    game: VietnameseGameType,
    onStartOfflineBot: (VietnameseGameType, BotDifficulty) -> Unit,
    onCreateRoom: (VietnameseGameType, String, Int, Long) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }
    val strings = LocalAppStrings.current
    var playWithFriends by remember { mutableStateOf(false) }
    var selectedDifficulty by remember { mutableStateOf(BotDifficulty.MEDIUM) }
    var betPointsText by remember { mutableStateOf("25") }
    var isPublic by remember { mutableStateOf(true) }
    var maxPlayers by remember { mutableIntStateOf(4) }

    val gameIndex = VietnameseGameType.entries.indexOf(game).coerceAtLeast(0)
    val accentColor = MemberColors[gameIndex % MemberColors.size]

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.fluidPressScale().testTag("create_table_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.cancel)
                    }
                    Text(strings.createTableTitle, style = MaterialTheme.typography.titleLarge)
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = accentColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                ) {
                    Text(
                        text = if (strings.isVietnamese) game.titleVi else game.titleEn,
                        style = MaterialTheme.typography.labelLarge,
                        color = accentColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
        }

        // Mode Selection Boxes: Play vs Bot & Play with Friends
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (!playWithFriends) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else PureWhite,
                    border = BorderStroke(
                        width = if (!playWithFriends) 2.dp else 1.dp,
                        color = if (!playWithFriends) MaterialTheme.colorScheme.primary else HairlineSlate,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 112.dp)
                        .fluidPressScale(pressedScale = 0.96f)
                        .clickable { playWithFriends = false }
                        .testTag("mode_bot_option"),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SmartToy,
                            contentDescription = null,
                            tint = if (!playWithFriends) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = strings.playWithBotOption,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = strings.playWithBotDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (playWithFriends) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else PureWhite,
                    border = BorderStroke(
                        width = if (playWithFriends) 2.dp else 1.dp,
                        color = if (playWithFriends) MaterialTheme.colorScheme.primary else HairlineSlate,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 112.dp)
                        .fluidPressScale(pressedScale = 0.96f)
                        .clickable { playWithFriends = true }
                        .testTag("mode_friends_option"),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Groups,
                            contentDescription = null,
                            tint = if (playWithFriends) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = strings.playWithFriendsOption,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = strings.playWithFriendsDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Difficulty Selector Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite),
                border = BorderStroke(1.dp, HairlineSlate),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(strings.difficultyLabel, style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BotDifficulty.entries.forEach { diff ->
                            FilterChip(
                                selected = selectedDifficulty == diff,
                                onClick = { selectedDifficulty = diff },
                                label = { Text(if (strings.isVietnamese) diff.labelVi else diff.labelEn) },
                                modifier = Modifier
                                    .fluidPressScale()
                                    .testTag("diff_${diff.code}"),
                            )
                        }
                    }
                }
            }
        }

        // Online Friend Room Settings (shown when Play with Friends is selected)
        if (playWithFriends) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, HairlineSlate),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedTextField(
                            value = betPointsText,
                            onValueChange = { input ->
                                betPointsText = input.filter { it.isDigit() }.take(4)
                            },
                            label = { Text(strings.betPointsHint) },
                            suffix = {
                                Text(
                                    text = if (strings.isVietnamese) "điểm" else "pts",
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("create_room_bet_input"),
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = isPublic,
                                onClick = { isPublic = true },
                                label = { Text(strings.publicRoom) },
                            )
                            FilterChip(
                                selected = !isPublic,
                                onClick = { isPublic = false },
                                label = { Text(strings.privateRoom) },
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(strings.maxPlayers, style = MaterialTheme.typography.bodyMedium)
                            listOf(2, 3, 4).forEach { cnt ->
                                FilterChip(
                                    selected = maxPlayers == cnt,
                                    onClick = { maxPlayers = cnt },
                                    label = { Text("$cnt") },
                                )
                            }
                        }
                    }
                }
            }
        }

        // Confirm Start / Create Button
        item {
            Button(
                onClick = {
                    if (!playWithFriends) {
                        onStartOfflineBot(game, selectedDifficulty)
                    } else {
                        val bet = (betPointsText.toLongOrNull() ?: 0L).coerceIn(0L, 1000L)
                        onCreateRoom(
                            game,
                            if (isPublic) "public" else "private",
                            maxPlayers,
                            bet,
                        )
                    }
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp)
                    .fluidPressScale()
                    .testTag(if (!playWithFriends) "start_offline_bot_button" else "confirm_create_room"),
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (!playWithFriends) strings.playNow else strings.startFriendTable,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}


@Composable
fun OfflineGuestLobbyScreen(
    offlinePoints: Long,
    offlineWins: Long,
    offlineMatches: Long,
    onStartMatch: (VietnameseGameType, BotDifficulty) -> Unit,
    onBackToAuth: () -> Unit,
) {
    BackHandler { onBackToAuth() }
    val strings = LocalAppStrings.current
    var selectedGame by remember { mutableStateOf(VietnameseGameType.TIEN_LEN_MN) }
    var selectedDifficulty by remember { mutableStateOf(BotDifficulty.MEDIUM) }
    var showGuide by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBackToAuth,
                    modifier = Modifier.fluidPressScale().testTag("guest_back_button"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.cancel)
                }
                Text(strings.offlineVsBot, style = MaterialTheme.typography.titleLarge)
            }
            IconButton(
                onClick = { showGuide = true },
                modifier = Modifier.fluidPressScale(),
            ) {
                Icon(Icons.AutoMirrored.Outlined.HelpOutline, contentDescription = strings.beginnerGuide)
            }
        }

        Image(
            painter = painterResource(id = R.drawable.img_hero_cards),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .clip(RoundedCornerShape(22.dp)),
        )

        TranslucentMaterialSurface(
            shape = RoundedCornerShape(18.dp),
            shadowElevation = 3.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.SpaceAround,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$offlinePoints", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                    Text(if (strings.isVietnamese) "Điểm ngoại tuyến" else "Offline Pts", style = MaterialTheme.typography.labelSmall)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$offlineWins", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                    Text(strings.winsLabel, style = MaterialTheme.typography.labelSmall)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$offlineMatches", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                    Text(strings.matchesLabel, style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            VietnameseGameType.entries.chunked(2).forEachIndexed { rowIdx, rowGames ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    rowGames.forEachIndexed { colIdx, game ->
                        val globalIdx = rowIdx * 2 + colIdx
                        val accentColor = MemberColors[globalIdx % MemberColors.size]
                        val isSelected = selectedGame == game
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (isSelected) accentColor else accentColor.copy(alpha = 0.08f),
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) accentColor else HairlineSlate,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .fluidPressScale(pressedScale = 0.96f)
                                .clickable { selectedGame = game },
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Style,
                                    contentDescription = null,
                                    tint = if (isSelected) PureWhite else accentColor,
                                )
                                Text(
                                    text = if (strings.isVietnamese) game.titleVi else game.titleEn,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isSelected) PureWhite else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BotDifficulty.entries.forEach { diff ->
                FilterChip(
                    selected = selectedDifficulty == diff,
                    onClick = { selectedDifficulty = diff },
                    label = { Text(if (strings.isVietnamese) diff.labelVi else diff.labelEn) },
                    modifier = Modifier.fluidPressScale(),
                )
            }
        }

        Button(
            onClick = { onStartMatch(selectedGame, selectedDifficulty) },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .fluidPressScale()
                .testTag("guest_start_match_button"),
        ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(strings.playNow)
        }
    }

    if (showGuide) {
        BeginnerGuideDialog(initialGame = selectedGame, onDismiss = { showGuide = false })
    }
}

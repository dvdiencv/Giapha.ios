package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import com.example.game.GameTableState
import com.example.game.LaidMeld
import com.example.game.PlayerTableState
import com.example.game.VietnameseCardEngine
import com.example.i18n.LocalAppStrings
import com.example.model.GameRoom
import com.example.model.OpponentRecord
import com.example.model.PlayingCard
import com.example.model.PublicProfile
import com.example.model.RoomMessage
import com.example.model.VietnameseGameType
import com.example.ui.components.BeginnerGuideDialog
import com.example.ui.components.FluidMotion
import com.example.ui.components.LocalReducedMotion
import com.example.ui.components.MiniCardBack
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.components.PlayingCardBackView
import com.example.ui.components.PlayingCardView
import com.example.ui.components.TranslucentMaterialSurface
import com.example.ui.components.fluidPressScale
import com.example.ui.theme.CardBackRoyalBlue
import com.example.ui.theme.CoolCloudVariant
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.HairlineSlate
import com.example.ui.theme.JadePrimary
import com.example.ui.theme.LacquerCrimson
import com.example.ui.theme.MemberColors
import com.example.ui.theme.MintSecondary
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SlateInk
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SoftSnowSurface
import com.example.ui.theme.TableDarkChip
import com.example.ui.theme.TableMatBorder
import com.example.ui.theme.TableMatCenter
import com.example.ui.theme.TableMatEdge
import com.example.ui.theme.TableMatSurface
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private fun Modifier.rotateLayout(degrees: Float): Modifier =
    this
        .layout { measurable, constraints ->
            val swapped = Constraints(
                minWidth = constraints.minHeight,
                maxWidth = constraints.maxHeight,
                minHeight = constraints.minWidth,
                maxHeight = constraints.maxWidth,
            )
            val placeable = measurable.measure(swapped)
            layout(placeable.height, placeable.width) {
                placeable.place(
                    x = (placeable.height - placeable.width) / 2,
                    y = (placeable.width - placeable.height) / 2,
                )
            }
        }
        .graphicsLayer { rotationZ = degrees }

@Composable
fun OnlineWaitingRoomScreen(
    room: GameRoom,
    currentUserId: String,
    messages: List<RoomMessage>,
    confirmedFriendProfiles: List<PublicProfile> = emptyList(),
    publicPlayers: List<PublicProfile> = emptyList(),
    pendingInvitedUids: Set<String> = emptySet(),
    onAddBot: () -> Unit,
    onRemoveBot: (String) -> Unit = {},
    onInvitePlayer: (PublicProfile) -> Unit = {},
    onStartMatch: () -> Unit,
    onLeaveRoom: () -> Unit,
    onReturnHome: () -> Unit = onLeaveRoom,
    onSendMessage: (String) -> Unit,
) {
    BackHandler { onReturnHome() }
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val seats = room.parsedSeats()
    val gameType = VietnameseGameType.fromCode(room.gameType)
    var chatInput by remember { mutableStateOf("") }
    var showInviteDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PureWhite)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                IconButton(
                    onClick = onReturnHome,
                    modifier = Modifier.fluidPressScale().testTag("waiting_room_back_button"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.backToLobby)
                }
                Column {
                    Text(
                        text = room.roomName,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val gameLabel = if (strings.isVietnamese) gameType.titleVi else gameType.titleEn
                    val betSuffix = if (room.betPoints > 0L) " • ${strings.betPointsLabel} ${room.betPoints}đ" else ""
                    Text(
                        text = "$gameLabel$betSuffix",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fluidPressScale(),
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("RoomCode", room.id))
                        Toast.makeText(context, strings.copyCodeSuccess, Toast.LENGTH_SHORT).show()
                    },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(
                            text = room.id,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = strings.roomCodeLabel,
                            modifier = Modifier.size(15.dp),
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
                OutlinedButton(
                    onClick = onLeaveRoom,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, LacquerCrimson.copy(alpha = 0.45f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = LacquerCrimson),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.height(36.dp).fluidPressScale().testTag("leave_waiting_room_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                        contentDescription = strings.leaveRoom,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(strings.leaveRoom, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }
        }

        TranslucentMaterialSurface(
            shape = RoundedCornerShape(22.dp),
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${strings.waitingPlayers} (${seats.size}/${room.maxPlayers})",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (room.hostUid == currentUserId && seats.any { it.bot }) {
                        Text(
                            text = strings.swipeDeleteBotHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                seats.forEachIndexed { idx, seat ->
                    val seatColor = MemberColors[idx % MemberColors.size]
                    val canSwipeRemoveBot = room.hostUid == currentUserId &&
                        room.status == "waiting" &&
                        seat.bot

                    val seatCard: @Composable () -> Unit = {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = PureWhite,
                            border = BorderStroke(1.dp, HairlineSlate),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(seatColor),
                                    )
                                    PlayerAvatarBadge(avatarId = seat.avatarId, size = 38.dp)
                                    Column {
                                        Text(seat.displayName, style = MaterialTheme.typography.titleMedium)
                                        if (seat.uid == room.hostUid) {
                                            Text(
                                                text = if (strings.isVietnamese) "Chủ bàn" else "Host",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = seatColor,
                                            )
                                        }
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = seatColor.copy(alpha = 0.14f),
                                ) {
                                    Text(
                                        text = if (seat.bot) "AI" else "OK",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = seatColor,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    }

                    key(seat.uid) {
                        if (canSwipeRemoveBot) {
                            val dismissState = rememberSwipeToDismissBoxState(
                                confirmValueChange = { value ->
                                    if (value == SwipeToDismissBoxValue.EndToStart) {
                                        onRemoveBot(seat.uid)
                                        true
                                    } else {
                                        false
                                    }
                                },
                            )
                            SwipeToDismissBox(
                                state = dismissState,
                                enableDismissFromStartToEnd = false,
                                enableDismissFromEndToStart = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("swipe_remove_bot_${seat.uid}"),
                                backgroundContent = {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(LacquerCrimson)
                                            .padding(horizontal = 16.dp),
                                        contentAlignment = Alignment.CenterEnd,
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.DeleteOutline,
                                                contentDescription = strings.removeBotLabel,
                                                tint = PureWhite,
                                            )
                                            Text(
                                                text = strings.removeBotLabel,
                                                color = PureWhite,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                },
                            ) {
                                seatCard()
                            }
                        } else {
                            seatCard()
                        }
                    }
                }

                if (room.hostUid == currentUserId) {
                    if (seats.size < room.maxPlayers) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = { showInviteDialog = true },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .fluidPressScale()
                                    .testTag("invite_friends_button"),
                            ) {
                                Icon(Icons.Filled.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.inviteFriendsBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = onAddBot,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .fluidPressScale()
                                    .testTag("add_bot_button"),
                            ) {
                                Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.addBot, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    Button(
                        onClick = onStartMatch,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .fluidPressScale()
                            .testTag("start_online_match_button"),
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.startMatch)
                    }
                }
            }
        }

        Text(strings.chatTab, style = MaterialTheme.typography.titleMedium)
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(SoftSnowSurface, RoundedCornerShape(18.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(messages, key = { it.id }) { msg ->
                val isMine = msg.senderUid == currentUserId
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isMine) MaterialTheme.colorScheme.primary else PureWhite,
                        border = if (isMine) null else BorderStroke(1.dp, HairlineSlate),
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            if (!isMine) {
                                Text(
                                    text = msg.senderName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isMine) MaterialTheme.colorScheme.onPrimary else SlateInk,
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = chatInput,
                onValueChange = { chatInput = it },
                placeholder = { Text(strings.chatPlaceholder) },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("waiting_chat_input"),
            )
            IconButton(
                onClick = {
                    if (chatInput.isNotBlank()) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSendMessage(chatInput)
                        chatInput = ""
                    }
                },
                modifier = Modifier.fluidPressScale().testTag("waiting_chat_send"),
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = strings.send)
            }
        }
    }

    if (showInviteDialog) {
        InvitePlayersDialog(
            room = room,
            currentUserId = currentUserId,
            confirmedFriendProfiles = confirmedFriendProfiles,
            publicPlayers = publicPlayers,
            pendingInvitedUids = pendingInvitedUids,
            onInvite = { player -> onInvitePlayer(player) },
            onDismiss = { showInviteDialog = false },
        )
    }
}

@Composable
private fun InvitePlayersDialog(
    room: GameRoom,
    currentUserId: String,
    confirmedFriendProfiles: List<PublicProfile>,
    publicPlayers: List<PublicProfile>,
    pendingInvitedUids: Set<String>,
    onInvite: (PublicProfile) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    var searchQuery by remember { mutableStateOf("") }
    val excludedUids = remember(room.memberUids, currentUserId) {
        room.memberUids.toSet() + currentUserId
    }

    val friendProfiles = remember(confirmedFriendProfiles, excludedUids, searchQuery) {
        val q = searchQuery.trim()
        confirmedFriendProfiles
            .filter {
                it.userId.isNotBlank() &&
                    it.userId !in excludedUids &&
                    !it.userId.startsWith("bot_", ignoreCase = true) &&
                    (q.isEmpty() || it.displayName.contains(q, ignoreCase = true))
            }
            .distinctBy { it.userId }
    }
    val friendUids = remember(friendProfiles) {
        friendProfiles.mapTo(HashSet()) { it.userId }
    }
    val generalProfiles = remember(publicPlayers, excludedUids, friendUids, searchQuery) {
        val q = searchQuery.trim()
        publicPlayers.filter { p ->
            p.userId.isNotBlank() &&
                p.userId !in excludedUids &&
                p.userId !in friendUids &&
                !p.userId.startsWith("bot_", ignoreCase = true) &&
                (q.isEmpty() || p.displayName.contains(q, ignoreCase = true))
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = PureWhite,
            border = BorderStroke(1.dp, HairlineSlate),
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .height(540.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = strings.inviteDialogTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    TextButton(onClick = onDismiss) {
                        Text(strings.close)
                    }
                }

                Text(
                    text = strings.roomInviteNoteHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text(strings.inviteSearchHint) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("invite_player_search_input"),
                )

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (friendProfiles.isEmpty() && generalProfiles.isEmpty()) {
                        item {
                            Text(
                                text = strings.inviteEmptySearch,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 20.dp),
                            )
                        }
                    } else {
                        if (friendProfiles.isNotEmpty()) {
                            item {
                                Text(
                                    text = strings.inviteFriendsSection,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = JadePrimary,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            items(friendProfiles, key = { "friend_${it.userId}" }) { player ->
                                val alreadyInvited = player.userId in pendingInvitedUids
                                InvitePlayerRow(
                                    player = player,
                                    isFriend = true,
                                    alreadyInvited = alreadyInvited,
                                    actionLabel = if (alreadyInvited) strings.invitedPendingBadge else strings.inviteActionBtn,
                                    onInvite = { onInvite(player) },
                                )
                            }
                        }

                        if (friendProfiles.isNotEmpty() && generalProfiles.isNotEmpty()) {
                            item { HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp)) }
                        }

                        if (generalProfiles.isNotEmpty()) {
                            item {
                                Text(
                                    text = strings.invitePublicSection,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            items(generalProfiles, key = { "public_${it.userId}" }) { player ->
                                val alreadyInvited = player.userId in pendingInvitedUids
                                InvitePlayerRow(
                                    player = player,
                                    isFriend = false,
                                    alreadyInvited = alreadyInvited,
                                    actionLabel = if (alreadyInvited) strings.invitedPendingBadge else strings.inviteActionBtn,
                                    onInvite = { onInvite(player) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InvitePlayerRow(
    player: PublicProfile,
    isFriend: Boolean,
    alreadyInvited: Boolean,
    actionLabel: String,
    onInvite: () -> Unit,
) {
    val strings = LocalAppStrings.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SoftSnowSurface,
        border = BorderStroke(1.dp, HairlineSlate),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                PlayerAvatarBadge(avatarId = player.avatarId, size = 36.dp)
                Column {
                    Text(
                        text = player.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (isFriend) {
                        Text(
                            text = strings.friendBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = JadePrimary,
                        )
                    }
                }
            }
            Button(
                onClick = onInvite,
                enabled = !alreadyInvited,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier
                    .height(34.dp)
                    .fluidPressScale(enabled = !alreadyInvited)
                    .testTag("invite_player_${player.userId}"),
            ) {
                Text(actionLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameTableScreen(
    tableState: GameTableState,
    currentUserId: String,
    selectedCardIds: Set<String>,
    bannerMessage: String?,
    awaitingDeal: Boolean = false,
    dealTriggerCount: Int = 0,
    isRoomHost: Boolean = !tableState.isOnline,
    roomBetPoints: Long = 0L,
    onlineHandOrderIds: List<String> = emptyList(),
    roomMessages: List<RoomMessage> = emptyList(),
    onDismissBanner: () -> Unit,
    onDealCards: () -> Unit = {},
    onToggleCard: (PlayingCard) -> Unit,
    onMoveCard: (Int) -> Unit = {},
    onReorderCard: (String, Int) -> Unit = { _, _ -> },
    onSortHand: () -> Unit,
    onPlaySelected: () -> Unit,
    onPassTurn: () -> Unit,
    onDrawOrEatPhom: (Boolean) -> Unit,
    onLayPhomMelds: () -> Unit = {},
    onAttachToMeld: (String) -> Unit = {},
    onDeclareSam: () -> Unit = {},
    onRevealBaCay: () -> Unit,
    onSendChat: ((String) -> Unit)? = null,
    onReturnToWaitingRoom: (() -> Unit)? = null,
    onNewMatch: () -> Unit,
    onExitTable: () -> Unit,
    onReturnHome: (() -> Unit)? = null,
) {
    BackHandler { (onReturnHome ?: onExitTable).invoke() }
    val strings = LocalAppStrings.current
    val reducedMotion = LocalReducedMotion.current
    val haptics = LocalHapticFeedback.current
    var showGuide by remember { mutableStateOf(false) }
    var showChatSheet by remember { mutableStateOf(false) }

    val humanIndex = tableState.players.indexOfFirst { it.uid == currentUserId }.coerceAtLeast(0)
    val humanPlayer = tableState.players[humanIndex]
    val humanSeatColor = MemberColors[humanIndex % MemberColors.size]
    val totalPlayers = tableState.players.size

    // Clockwise opponent rotation starting after human seat
    val rotatedOpponents = remember(tableState.players, humanIndex) {
        (1 until totalPlayers).map { offset ->
            val seatIdx = (humanIndex + offset) % totalPlayers
            seatIdx to tableState.players[seatIdx]
        }
    }

    // Seat assignments around table edges: Left, Top, Right
    val leftSeat: Pair<Int, PlayerTableState>? = when (rotatedOpponents.size) {
        2 -> rotatedOpponents[0]
        3 -> rotatedOpponents[0]
        else -> null
    }
    val topSeat: Pair<Int, PlayerTableState>? = when (rotatedOpponents.size) {
        1 -> rotatedOpponents[0]
        3 -> rotatedOpponents[1]
        else -> null
    }
    val rightSeat: Pair<Int, PlayerTableState>? = when (rotatedOpponents.size) {
        2 -> rotatedOpponents[1]
        3 -> rotatedOpponents[2]
        else -> null
    }

    val isMyTurn = !awaitingDeal &&
        tableState.players.getOrNull(tableState.currentTurnIndex)?.uid == humanPlayer.uid &&
        humanPlayer.finishRank == 0
    val isFinished = tableState.winnerUid != null

    var dealFraction by remember { mutableFloatStateOf(if (awaitingDeal) 0f else 1f) }
    LaunchedEffect(awaitingDeal, dealTriggerCount, reducedMotion) {
        if (awaitingDeal) {
            dealFraction = 0f
        } else if (dealTriggerCount > 0) {
            if (reducedMotion) {
                dealFraction = 1f
            } else {
                dealFraction = 0f
                val steps = 7
                for (step in 1..steps) {
                    delay(95L)
                    dealFraction = step.toFloat() / steps.toFloat()
                    if (step % 2 == 1) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                }
            }
        } else {
            dealFraction = 1f
        }
    }

    var peekedBaCayIds by remember(tableState.roundNumber, dealTriggerCount) {
        mutableStateOf<Set<String>>(emptySet())
    }

    val orderedHumanHand = remember(humanPlayer.hand, onlineHandOrderIds, tableState.isOnline) {
        if (tableState.isOnline && onlineHandOrderIds.isNotEmpty()) {
            val byId = humanPlayer.hand.associateBy { it.id }
            val ordered = onlineHandOrderIds.mapNotNull { byId[it] }
            ordered + humanPlayer.hand.filterNot { it.id in onlineHandOrderIds }
        } else {
            humanPlayer.hand
        }
    }

    val visibleHumanHand = remember(orderedHumanHand, awaitingDeal, dealFraction) {
        if (awaitingDeal) emptyList()
        else if (dealFraction >= 0.99f) orderedHumanHand
        else orderedHumanHand.take((orderedHumanHand.size * dealFraction).roundToInt().coerceAtLeast(1))
    }

    val selectedCards = remember(orderedHumanHand, selectedCardIds) {
        orderedHumanHand.filter { it.id in selectedCardIds }
    }

    LaunchedEffect(isFinished) {
        if (isFinished) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PureWhite)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // 1. Clean Top HUD Pill
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SoftSnowSurface,
                border = BorderStroke(1.dp, HairlineSlate),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { (onReturnHome ?: onExitTable).invoke() },
                            modifier = Modifier.size(40.dp).fluidPressScale().testTag("exit_table_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = strings.backToLobby,
                                tint = SlateInk,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Column {
                            Text(
                                text = if (strings.isVietnamese) tableState.gameType.titleVi else tableState.gameType.titleEn,
                                style = MaterialTheme.typography.titleSmall,
                                color = SlateInk,
                                fontWeight = FontWeight.Bold,
                            )
                            val roundLabel = "${if (strings.isVietnamese) "Vòng" else "Round"} ${tableState.roundNumber}"
                            val hudSub = if (roomBetPoints > 0L) "$roundLabel • ${strings.betPointsLabel} ${roomBetPoints}đ" else roundLabel
                            Text(
                                text = hudSub,
                                style = MaterialTheme.typography.labelSmall,
                                color = JadePrimary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        if (tableState.samDeclarerUid != null && tableState.gameType == VietnameseGameType.SAM_LOC) {
                            val declarerName = tableState.players
                                .firstOrNull { it.uid == tableState.samDeclarerUid }?.name ?: ""
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = LacquerCrimson.copy(alpha = 0.14f),
                            ) {
                                Text(
                                    text = "${strings.declareSam}: $declarerName",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LacquerCrimson,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                )
                            }
                        }
                        if (tableState.isOnline && onSendChat != null) {
                            IconButton(
                                onClick = { showChatSheet = true },
                                modifier = Modifier.size(38.dp).fluidPressScale().testTag("table_chat_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ChatBubbleOutline,
                                    contentDescription = strings.chatTab,
                                    tint = SlateInk,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                        IconButton(
                            onClick = { showGuide = true },
                            modifier = Modifier.size(38.dp).fluidPressScale().testTag("table_help_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                                contentDescription = strings.beginnerGuide,
                                tint = SlateInk,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        if (tableState.isOnline) {
                            OutlinedButton(
                                onClick = onExitTable,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, LacquerCrimson.copy(alpha = 0.45f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = LacquerCrimson),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier
                                    .height(30.dp)
                                    .fluidPressScale()
                                    .testTag("leave_online_room_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                    contentDescription = strings.leaveRoom,
                                    modifier = Modifier.size(13.dp),
                                )
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = strings.leaveRoom,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }

            // 2. Unified Indigo Felt Table Arena (includes Opponent Seats, Center Play, & Integrated Human Hand Dock)
            UnifiedTableArena(
                tableState = tableState,
                humanPlayer = humanPlayer,
                humanSeatColor = humanSeatColor,
                leftSeat = leftSeat,
                topSeat = topSeat,
                rightSeat = rightSeat,
                visibleHumanHand = visibleHumanHand,
                selectedCardIds = selectedCardIds,
                selectedCards = selectedCards,
                peekedBaCayIds = peekedBaCayIds,
                bannerMessage = bannerMessage,
                awaitingDeal = awaitingDeal,
                dealTriggerCount = dealTriggerCount,
                dealFraction = dealFraction,
                isMyTurn = isMyTurn,
                isFinished = isFinished,
                isRoomHost = isRoomHost,
                onDismissBanner = onDismissBanner,
                onDealCards = onDealCards,
                onToggleCard = onToggleCard,
                onPeekBaCay = { cardId -> peekedBaCayIds = peekedBaCayIds + cardId },
                onMoveCard = onMoveCard,
                onReorderCard = onReorderCard,
                onSortHand = onSortHand,
                onPlaySelected = onPlaySelected,
                onPassTurn = onPassTurn,
                onDrawOrEatPhom = onDrawOrEatPhom,
                onLayPhomMelds = onLayPhomMelds,
                onAttachToMeld = onAttachToMeld,
                onDeclareSam = onDeclareSam,
                onRevealBaCay = onRevealBaCay,
                onReturnToWaitingRoom = onReturnToWaitingRoom,
                onNewMatch = onNewMatch,
                onExitTable = onExitTable,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
        }
    }

    if (showGuide) {
        BeginnerGuideDialog(initialGame = tableState.gameType, onDismiss = { showGuide = false })
    }

    if (showChatSheet && onSendChat != null) {
        var chatText by remember { mutableStateOf("") }
        ModalBottomSheet(onDismissRequest = { showChatSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(strings.chatTab, style = MaterialTheme.typography.titleLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    strings.quickChats.forEach { quick ->
                        AssistChip(
                            onClick = { onSendChat(quick) },
                            label = { Text(quick) },
                            modifier = Modifier.fluidPressScale(),
                        )
                    }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(200.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(roomMessages, key = { it.id }) { msg ->
                        Text(
                            text = "${msg.senderName}: ${msg.text}",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = chatText,
                        onValueChange = { chatText = it },
                        placeholder = { Text(strings.chatPlaceholder) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = {
                        if (chatText.isNotBlank()) {
                            onSendChat(chatText)
                            chatText = ""
                        }
                    }) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = strings.send)
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

private fun seatScoreText(
    player: PlayerTableState,
    tableState: GameTableState,
    isFinished: Boolean,
    isVi: Boolean,
): String = when (tableState.gameType) {
    VietnameseGameType.BA_CAY -> if (isFinished) {
        VietnameseCardEngine.baCayScoreLabel(player.hand, player.score, isVi)
    } else {
        if (isVi) "? đ" else "? pts"
    }
    VietnameseGameType.PHOM -> if (isFinished && !player.hasLaidDown) {
        if (isVi) "Cháy" else "Burn"
    } else if (player.score >= 999) {
        if (isVi) "Móm" else "Mom"
    } else {
        "${player.score}đ"
    }
    else -> {
        val hasOtherHumans = tableState.isOnline && tableState.players.any { !it.bot && it.uid != player.uid }
        if (player.finishRank == 1 && player.score == 0 && !player.bot && hasOtherHumans) {
            "+${tableState.gameType.pointsWin}đ"
        } else {
            "${player.score}đ"
        }
    }
}

@Composable
private fun UnifiedTableArena(
    tableState: GameTableState,
    humanPlayer: PlayerTableState,
    humanSeatColor: Color,
    leftSeat: Pair<Int, PlayerTableState>?,
    topSeat: Pair<Int, PlayerTableState>?,
    rightSeat: Pair<Int, PlayerTableState>?,
    visibleHumanHand: List<PlayingCard>,
    selectedCardIds: Set<String>,
    selectedCards: List<PlayingCard>,
    peekedBaCayIds: Set<String>,
    bannerMessage: String?,
    awaitingDeal: Boolean,
    dealTriggerCount: Int,
    dealFraction: Float,
    isMyTurn: Boolean,
    isFinished: Boolean,
    isRoomHost: Boolean,
    onDismissBanner: () -> Unit,
    onDealCards: () -> Unit,
    onToggleCard: (PlayingCard) -> Unit,
    onPeekBaCay: (String) -> Unit,
    onMoveCard: (Int) -> Unit,
    onReorderCard: (String, Int) -> Unit,
    onSortHand: () -> Unit,
    onPlaySelected: () -> Unit,
    onPassTurn: () -> Unit,
    onDrawOrEatPhom: (Boolean) -> Unit,
    onLayPhomMelds: () -> Unit,
    onAttachToMeld: (String) -> Unit,
    onDeclareSam: () -> Unit,
    onRevealBaCay: () -> Unit,
    onReturnToWaitingRoom: (() -> Unit)?,
    onNewMatch: () -> Unit,
    onExitTable: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val haptics = LocalHapticFeedback.current
    val reducedMotion = LocalReducedMotion.current
    val totalPlayers = tableState.players.size

    val topOwnerUid = topSeat?.second?.uid
    val leftOwnerUid = leftSeat?.second?.uid
    val rightOwnerUid = rightSeat?.second?.uid

    val topMelds = remember(tableState.laidMelds, topOwnerUid) {
        if (topOwnerUid == null) emptyList() else tableState.laidMelds.filter { it.ownerUid == topOwnerUid }
    }
    val leftMelds = remember(tableState.laidMelds, leftOwnerUid) {
        if (leftOwnerUid == null) emptyList() else tableState.laidMelds.filter { it.ownerUid == leftOwnerUid }
    }
    val rightMelds = remember(tableState.laidMelds, rightOwnerUid) {
        if (rightOwnerUid == null) emptyList() else tableState.laidMelds.filter { it.ownerUid == rightOwnerUid }
    }
    val humanMelds = remember(tableState.laidMelds, humanPlayer.uid) {
        tableState.laidMelds.filter { it.ownerUid == humanPlayer.uid }
    }

    val canAttachNow = tableState.gameType == VietnameseGameType.PHOM &&
        isMyTurn && tableState.phomPhase == "DISCARD" && !isFinished

    val watermarkTitle = remember(tableState.gameType, strings.isVietnamese) {
        (if (strings.isVietnamese) tableState.gameType.titleVi else tableState.gameType.titleEn).uppercase()
    }

    val dealAnim = remember(dealTriggerCount) { Animatable(0f) }
    LaunchedEffect(awaitingDeal, dealTriggerCount, reducedMotion) {
        if (!awaitingDeal && dealTriggerCount > 0 && !reducedMotion) {
            dealAnim.snapTo(0f)
            dealAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 760, easing = LinearEasing),
            )
        } else {
            dealAnim.snapTo(1f)
        }
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = TableMatSurface,
        border = BorderStroke(1.5.dp, TableMatBorder),
        shadowElevation = 6.dp,
        modifier = modifier,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(TableMatCenter, TableMatSurface, TableMatEdge),
                            center = Offset(size.width * 0.5f, size.height * 0.45f),
                            radius = size.maxDimension * 0.72f,
                        ),
                    )
                    // Subtle blossom / lotus watermark matching the reference felt table
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.43f
                    val petalLen = size.minDimension * 0.16f
                    val petalColor = Color(0xFF23243C).copy(alpha = 0.48f)
                    for (i in 0 until 5) {
                        val angle = -PI / 2.0 + i * (2.0 * PI / 5.0)
                        val tipX = cx + (cos(angle) * petalLen).toFloat()
                        val tipY = cy + (sin(angle) * petalLen).toFloat()
                        val leftAngle = angle - 0.38
                        val rightAngle = angle + 0.38
                        val ctrlR = petalLen * 0.72f
                        val path = Path().apply {
                            moveTo(cx, cy)
                            quadraticTo(
                                cx + (cos(leftAngle) * ctrlR).toFloat(),
                                cy + (sin(leftAngle) * ctrlR).toFloat(),
                                tipX,
                                tipY,
                            )
                            quadraticTo(
                                cx + (cos(rightAngle) * ctrlR).toFloat(),
                                cy + (sin(rightAngle) * ctrlR).toFloat(),
                                cx,
                                cy,
                            )
                            close()
                        }
                        drawPath(path = path, color = petalColor)
                    }
                    drawCircle(color = petalColor, radius = petalLen * 0.16f, center = Offset(cx, cy))
                },
        ) {
            val arenaWidthPx = constraints.maxWidth.toFloat()
            val arenaHeightPx = constraints.maxHeight.toFloat()

            // Subtle game title watermark in the center
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = (-26).dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = watermarkTitle,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.8.sp,
                    color = Color.White.copy(alpha = 0.14f),
                    textAlign = TextAlign.Center,
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // TOP EDGE SEAT: Row 1 = Name, Score, Rank | Row 2 = Cards (+ Phom melds)
                if (topSeat != null) {
                    val (topIdx, topOpp) = topSeat
                    TopSeatNode(
                        player = topOpp,
                        seatColor = MemberColors[topIdx % MemberColors.size],
                        totalPlayers = totalPlayers,
                        tableState = tableState,
                        isCurrentTurn = !awaitingDeal && !isFinished &&
                            tableState.players.getOrNull(tableState.currentTurnIndex)?.uid == topOpp.uid,
                        awaitingDeal = awaitingDeal,
                        dealFraction = dealFraction,
                        isFinished = isFinished,
                        melds = topMelds,
                        selectedCards = selectedCards,
                        canAttachNow = canAttachNow,
                        onAttachToMeld = { meldId ->
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onAttachToMeld(meldId)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                // MIDDLE ARENA: Left Seat | Center Play Area | Right Seat
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (leftSeat != null) {
                        val (leftIdx, leftOpp) = leftSeat
                        SideSeatNode(
                            player = leftOpp,
                            seatColor = MemberColors[leftIdx % MemberColors.size],
                            totalPlayers = totalPlayers,
                            tableState = tableState,
                            isCurrentTurn = !awaitingDeal && !isFinished &&
                                tableState.players.getOrNull(tableState.currentTurnIndex)?.uid == leftOpp.uid,
                            awaitingDeal = awaitingDeal,
                            dealFraction = dealFraction,
                            isFinished = isFinished,
                            isLeftEdge = true,
                            melds = leftMelds,
                            selectedCards = selectedCards,
                            canAttachNow = canAttachNow,
                            onAttachToMeld = { meldId ->
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onAttachToMeld(meldId)
                            },
                            modifier = Modifier
                                .width(if (leftMelds.isNotEmpty()) 110.dp else 88.dp)
                                .fillMaxHeight(),
                        )
                    }

                    // CENTER PLAY / RESULT FRAME
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isFinished) {
                            CompactFinishedCard(
                                tableState = tableState,
                                humanPlayer = humanPlayer,
                                isRoomHost = isRoomHost,
                                onNewMatch = onNewMatch,
                                onReturnToWaitingRoom = onReturnToWaitingRoom,
                                onExitTable = onExitTable,
                            )
                        } else {
                            ActiveCenterPlayZone(
                                tableState = tableState,
                                bannerMessage = bannerMessage,
                                awaitingDeal = awaitingDeal,
                                canAttachNow = canAttachNow,
                                onDismissBanner = onDismissBanner,
                                onDealCards = onDealCards,
                                onRevealBaCay = onRevealBaCay,
                            )
                        }
                    }

                    if (rightSeat != null) {
                        val (rightIdx, rightOpp) = rightSeat
                        SideSeatNode(
                            player = rightOpp,
                            seatColor = MemberColors[rightIdx % MemberColors.size],
                            totalPlayers = totalPlayers,
                            tableState = tableState,
                            isCurrentTurn = !awaitingDeal && !isFinished &&
                                tableState.players.getOrNull(tableState.currentTurnIndex)?.uid == rightOpp.uid,
                            awaitingDeal = awaitingDeal,
                            dealFraction = dealFraction,
                            isFinished = isFinished,
                            isLeftEdge = false,
                            melds = rightMelds,
                            selectedCards = selectedCards,
                            canAttachNow = canAttachNow,
                            onAttachToMeld = { meldId ->
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onAttachToMeld(meldId)
                            },
                            modifier = Modifier
                                .width(if (rightMelds.isNotEmpty()) 110.dp else 88.dp)
                                .fillMaxHeight(),
                        )
                    }
                }

                // HUMAN MELDS (if Phỏm laid melds exist)
                if (humanMelds.isNotEmpty()) {
                    EdgeMeldsRow(
                        tableState = tableState,
                        melds = humanMelds,
                        selectedCards = selectedCards,
                        canAttachNow = canAttachNow,
                        onAttachToMeld = { meldId ->
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onAttachToMeld(meldId)
                        },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp),
                    )
                }

                // INTEGRATED HUMAN BOTTOM ZONE INSIDE TABLE:
                // 1. Centered Name, Score, Rank above cards
                // 2. Auto-show/hide action buttons (Pass on Left, Lay Phom Center, Play on Right)
                // 3. Compact Human Card Row + Auto-Sort button on the Right
                HumanTableDock(
                    tableState = tableState,
                    humanPlayer = humanPlayer,
                    humanSeatColor = humanSeatColor,
                    totalPlayers = totalPlayers,
                    visibleHumanHand = visibleHumanHand,
                    selectedCardIds = selectedCardIds,
                    selectedCards = selectedCards,
                    peekedBaCayIds = peekedBaCayIds,
                    awaitingDeal = awaitingDeal,
                    isMyTurn = isMyTurn,
                    isFinished = isFinished,
                    onToggleCard = onToggleCard,
                    onPeekBaCay = onPeekBaCay,
                    onMoveCard = onMoveCard,
                    onReorderCard = onReorderCard,
                    onSortHand = onSortHand,
                    onPlaySelected = onPlaySelected,
                    onPassTurn = onPassTurn,
                    onDrawOrEatPhom = onDrawOrEatPhom,
                    onLayPhomMelds = onLayPhomMelds,
                    onDeclareSam = onDeclareSam,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // Balanced Center-to-Seat Card Dealing Animation Overlay
            if (!awaitingDeal && dealTriggerCount > 0 && dealAnim.value in 0.001f..0.995f && !reducedMotion) {
                BalancedDealingOverlay(
                    progress = dealAnim.value,
                    hasLeft = leftSeat != null,
                    hasTop = topSeat != null,
                    hasRight = rightSeat != null,
                    arenaWidthPx = arenaWidthPx,
                    arenaHeightPx = arenaHeightPx,
                )
            }
        }
    }
}

@Composable
private fun BalancedDealingOverlay(
    progress: Float,
    hasLeft: Boolean,
    hasTop: Boolean,
    hasRight: Boolean,
    arenaWidthPx: Float,
    arenaHeightPx: Float,
) {
    val density = LocalDensity.current
    val cardHalfW = with(density) { 14.dp.toPx() }
    val cardHalfH = with(density) { 19.5.dp.toPx() }

    val origin = Offset(arenaWidthPx * 0.5f, arenaHeightPx * 0.43f)
    val targets = remember(hasLeft, hasTop, hasRight, arenaWidthPx, arenaHeightPx) {
        buildList {
            add(Offset(arenaWidthPx * 0.50f, arenaHeightPx * 0.86f)) // Human (bottom)
            if (hasLeft) add(Offset(arenaWidthPx * 0.14f, arenaHeightPx * 0.44f))
            if (hasTop) add(Offset(arenaWidthPx * 0.50f, arenaHeightPx * 0.12f))
            if (hasRight) add(Offset(arenaWidthPx * 0.86f, arenaHeightPx * 0.44f))
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Center stack source during dealing
        if (progress < 0.88f) {
            MiniCardBack(
                accentColor = CardBackRoyalBlue,
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (origin.x - cardHalfW).roundToInt(),
                            (origin.y - cardHalfH).roundToInt(),
                        )
                    }
                    .graphicsLayer {
                        alpha = if (progress > 0.72f) (0.88f - progress) / 0.16f else 1f
                    },
            )
        }

        // Balanced round-robin waves flying symmetrically to each active seat
        val waves = 3
        for (wave in 0 until waves) {
            targets.forEachIndexed { seatIdx, target ->
                val startAt = wave * 0.20f + seatIdx * 0.045f
                val duration = 0.34f
                val rawT = ((progress - startAt) / duration).coerceIn(0f, 1f)
                if (rawT in 0.01f..0.99f) {
                    val eased = FastOutSlowInEasing.transform(rawT)
                    val curX = origin.x + (target.x - origin.x) * eased
                    val curY = origin.y + (target.y - origin.y) * eased
                    val scale = 0.78f + 0.22f * eased
                    val alpha = if (eased > 0.85f) (1f - eased) / 0.15f else 1f
                    val rot = (-14f + seatIdx * 9f) * (1f - eased)

                    MiniCardBack(
                        accentColor = CardBackRoyalBlue,
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (curX - cardHalfW).roundToInt(),
                                    (curY - cardHalfH).roundToInt(),
                                )
                            }
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                rotationZ = rot
                                this.alpha = alpha
                            },
                    )
                }
            }
        }
    }
}

@Composable
private fun HumanTableDock(
    tableState: GameTableState,
    humanPlayer: PlayerTableState,
    humanSeatColor: Color,
    totalPlayers: Int,
    visibleHumanHand: List<PlayingCard>,
    selectedCardIds: Set<String>,
    selectedCards: List<PlayingCard>,
    peekedBaCayIds: Set<String>,
    awaitingDeal: Boolean,
    isMyTurn: Boolean,
    isFinished: Boolean,
    onToggleCard: (PlayingCard) -> Unit,
    onPeekBaCay: (String) -> Unit,
    onMoveCard: (Int) -> Unit,
    onReorderCard: (String, Int) -> Unit,
    onSortHand: () -> Unit,
    onPlaySelected: () -> Unit,
    onPassTurn: () -> Unit,
    onDrawOrEatPhom: (Boolean) -> Unit,
    onLayPhomMelds: () -> Unit,
    onDeclareSam: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val reducedMotion = LocalReducedMotion.current
    val scoreText = seatScoreText(humanPlayer, tableState, isFinished, strings.isVietnamese)

    // Horizontal slot step in px = cardWidth (42dp) + spacing (-15dp) = 27dp
    val slotStepPx = with(density) { 27.dp.toPx() }
    var activeDragIndex by remember { mutableIntStateOf(-1) }
    var activeDragOffsetX by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        // 1. Centered Player Identity Pill above cards: Name, Score, Rank / Status
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = if (isMyTurn && !isFinished && !awaitingDeal) {
                humanSeatColor.copy(alpha = 0.28f)
            } else {
                TableDarkChip
            },
            border = BorderStroke(
                width = if (isMyTurn && !isFinished && !awaitingDeal) 1.5.dp else 1.dp,
                color = if (isMyTurn && !isFinished && !awaitingDeal) humanSeatColor else Color.White.copy(alpha = 0.24f),
            ),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                PlayerAvatarBadge(avatarId = humanPlayer.avatarId, size = 22.dp)
                Text(
                    text = humanPlayer.name,
                    fontSize = 11.sp,
                    color = PureWhite,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = GoldAccent.copy(alpha = 0.22f),
                ) {
                    Text(
                        text = scoreText,
                        fontSize = 10.sp,
                        color = GoldAccent,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                }
                SeatStatusBadges(
                    player = humanPlayer,
                    totalPlayers = totalPlayers,
                    tableState = tableState,
                    seatColor = humanSeatColor,
                    isCurrentTurn = isMyTurn,
                    isVi = strings.isVietnamese,
                )
            }
        }

        // 2. Auto-Show/Hide Action Row directly above cards:
        //    Left = Bỏ Lượt / Ăn Bài / Báo Sâm | Center = Hạ Phỏm | Right = Đánh Bài / Bốc Nọc
        val canAction = !awaitingDeal && !isFinished && humanPlayer.finishRank == 0
        val showDeclareSam = canAction && isMyTurn &&
            tableState.gameType == VietnameseGameType.SAM_LOC &&
            tableState.turnCount == 0 &&
            tableState.samDeclarerUid == null &&
            !humanPlayer.declaredSam
        val showPassTurn = canAction && isMyTurn &&
            (tableState.gameType == VietnameseGameType.TIEN_LEN_MN || tableState.gameType == VietnameseGameType.SAM_LOC) &&
            tableState.lastComboCards.isNotEmpty()
        val showEatPhom = canAction && isMyTurn &&
            tableState.gameType == VietnameseGameType.PHOM &&
            tableState.phomPhase == "DRAW" &&
            VietnameseCardEngine.canEatTopDiscardInPhom(tableState)
        val showLayPhom = canAction && isMyTurn &&
            tableState.gameType == VietnameseGameType.PHOM &&
            tableState.phomPhase == "DISCARD" &&
            (selectedCardIds.size >= 3 || (
                selectedCardIds.isEmpty() &&
                    VietnameseCardEngine.findBestPhomMelds(humanPlayer.hand).first.let { melds ->
                        melds.isNotEmpty() && (
                            tableState.roundNumber >= 4 ||
                                humanPlayer.hand.size - melds.flatten().size <= 1
                            )
                    }
                ))
        val showDrawPhom = canAction && isMyTurn &&
            tableState.gameType == VietnameseGameType.PHOM &&
            tableState.phomPhase == "DRAW"
        val showPlayCards = canAction && isMyTurn && when (tableState.gameType) {
            VietnameseGameType.TIEN_LEN_MN, VietnameseGameType.SAM_LOC -> selectedCardIds.isNotEmpty()
            VietnameseGameType.PHOM -> tableState.phomPhase == "DISCARD" && selectedCardIds.size == 1
            VietnameseGameType.BA_CAY -> false
        }

        val canEditHand = !awaitingDeal && !isFinished &&
            humanPlayer.finishRank == 0 &&
            tableState.gameType != VietnameseGameType.BA_CAY &&
            visibleHumanHand.size > 1
        val selectedCardIdx = if (canEditHand && selectedCardIds.size == 1) {
            val targetId = selectedCardIds.first()
            visibleHumanHand.indexOfFirst { it.id == targetId }
        } else -1
        val showMoveArrows = selectedCardIdx >= 0

        val showSortBtn = !awaitingDeal && !isFinished && humanPlayer.finishRank == 0 &&
            tableState.gameType != VietnameseGameType.BA_CAY && visibleHumanHand.size > 1

        // 2. Fixed-height Action Row above cards:
        //    Left = [Bỏ Lượt / Ăn Bài / Báo Sâm] [←] | Center = [Xếp Tự Động] | Right = [→] [Bốc Nọc / Đánh] [Hạ Phỏm]
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (tableState.gameType == VietnameseGameType.BA_CAY && canAction) {
                val allPeeked = humanPlayer.hand.all { it.id in peekedBaCayIds }
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (allPeeked) {
                            VietnameseCardEngine.baCayScoreLabel(humanPlayer.hand, humanPlayer.score, strings.isVietnamese)
                        } else {
                            strings.tapToPeek
                        },
                        fontSize = 11.5.sp,
                        color = if (allPeeked) GoldAccent else PureWhite.copy(alpha = 0.8f),
                        fontWeight = FontWeight.Bold,
                    )
                }
            } else {
                // LEFT SLOT: Bỏ Lượt / Báo Sâm / Ăn Bài + Left Arrow (nearest center)
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AnimatedVisibility(visible = showPassTurn, enter = fadeIn() + scaleIn(), exit = fadeOut() + scaleOut()) {
                        OutlinedButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onPassTurn()
                            },
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.65f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color(0xCC242642),
                                contentColor = PureWhite,
                            ),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier
                                .height(30.dp)
                                .fluidPressScale()
                                .testTag("pass_turn_button"),
                        ) {
                            Text(strings.passTurn, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                    AnimatedVisibility(visible = showDeclareSam, enter = fadeIn() + scaleIn(), exit = fadeOut() + scaleOut()) {
                        Button(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onDeclareSam()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = LacquerCrimson),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier
                                .height(30.dp)
                                .fluidPressScale()
                                .testTag("declare_sam_button"),
                        ) {
                            Text(strings.declareSam, color = PureWhite, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                    AnimatedVisibility(visible = showEatPhom, enter = fadeIn() + scaleIn(), exit = fadeOut() + scaleOut()) {
                        Button(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onDrawOrEatPhom(true)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MintSecondary),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier
                                .height(30.dp)
                                .fluidPressScale()
                                .testTag("eat_card_button"),
                        ) {
                            Text(strings.eatCard, color = PureWhite, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                    AnimatedVisibility(visible = showMoveArrows, enter = fadeIn() + scaleIn(), exit = fadeOut() + scaleOut()) {
                        val canMoveLeft = selectedCardIdx > 0
                        Surface(
                            onClick = {
                                if (canMoveLeft) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onMoveCard(-1)
                                }
                            },
                            enabled = canMoveLeft,
                            shape = CircleShape,
                            color = if (canMoveLeft) Color(0xCC242642) else Color(0x66242642),
                            border = BorderStroke(
                                1.dp,
                                if (canMoveLeft) Color.White.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.25f),
                            ),
                            modifier = Modifier
                                .size(30.dp)
                                .fluidPressScale(enabled = canMoveLeft)
                                .testTag("move_card_left_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = strings.moveLeft,
                                    tint = if (canMoveLeft) PureWhite else PureWhite.copy(alpha = 0.35f),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                // CENTER SLOT: Xếp Tự Động centered horizontally
                Box(
                    contentAlignment = Alignment.Center,
                ) {
                    if (showSortBtn) {
                        Surface(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSortHand()
                            },
                            shape = RoundedCornerShape(15.dp),
                            color = MintSecondary.copy(alpha = 0.24f),
                            border = BorderStroke(1.dp, MintSecondary.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .height(30.dp)
                                .fluidPressScale()
                                .testTag("sort_hand_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Sort,
                                    contentDescription = strings.sortHand,
                                    tint = Color(0xFF6EE7B7),
                                    modifier = Modifier.size(12.dp),
                                )
                                Text(
                                    text = strings.sortHand,
                                    fontSize = 9.5.sp,
                                    color = PureWhite,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                // RIGHT SLOT: Right Arrow (nearest center) + Đánh / Bốc Nọc + Hạ Phỏm
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.Start),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AnimatedVisibility(visible = showMoveArrows, enter = fadeIn() + scaleIn(), exit = fadeOut() + scaleOut()) {
                        val canMoveRight = selectedCardIdx in 0 until visibleHumanHand.lastIndex
                        Surface(
                            onClick = {
                                if (canMoveRight) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onMoveCard(1)
                                }
                            },
                            enabled = canMoveRight,
                            shape = CircleShape,
                            color = if (canMoveRight) Color(0xCC242642) else Color(0x66242642),
                            border = BorderStroke(
                                1.dp,
                                if (canMoveRight) Color.White.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.25f),
                            ),
                            modifier = Modifier
                                .size(30.dp)
                                .fluidPressScale(enabled = canMoveRight)
                                .testTag("move_card_right_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = strings.moveRight,
                                    tint = if (canMoveRight) PureWhite else PureWhite.copy(alpha = 0.35f),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                    AnimatedVisibility(visible = showDrawPhom, enter = fadeIn() + scaleIn(), exit = fadeOut() + scaleOut()) {
                        Button(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onDrawOrEatPhom(false)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = JadePrimary),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier
                                .height(30.dp)
                                .fluidPressScale()
                                .testTag("draw_card_button"),
                        ) {
                            Text(strings.drawCard, color = PureWhite, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                    AnimatedVisibility(visible = showPlayCards, enter = fadeIn() + scaleIn(), exit = fadeOut() + scaleOut()) {
                        Button(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onPlaySelected()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = humanSeatColor),
                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 2.dp),
                            modifier = Modifier
                                .height(30.dp)
                                .fluidPressScale()
                                .testTag(
                                    if (tableState.gameType == VietnameseGameType.PHOM) "discard_phom_button"
                                    else "play_cards_button"
                                ),
                        ) {
                            Text(strings.playCards, color = PureWhite, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                    AnimatedVisibility(visible = showLayPhom, enter = fadeIn() + scaleIn(), exit = fadeOut() + scaleOut()) {
                        Button(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onLayPhomMelds()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = GoldAccent),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier
                                .height(30.dp)
                                .fluidPressScale()
                                .testTag("lay_phom_button"),
                        ) {
                            Icon(
                                Icons.Filled.Layers,
                                contentDescription = null,
                                tint = SlateInk,
                                modifier = Modifier.size(12.dp),
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(strings.layPhom, color = SlateInk, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                        }
                    }
                }
            }
        }

        // 3. Full-width Human Card Row inside Table Arena
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(80.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (!awaitingDeal) {
                if (visibleHumanHand.isEmpty() && humanPlayer.finishRank > 0) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = GoldAccent.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f)),
                    ) {
                        val rankName = if (strings.isVietnamese) {
                            VietnameseCardEngine.rankTitleVi(humanPlayer.finishRank, totalPlayers)
                        } else {
                            VietnameseCardEngine.rankTitleEn(humanPlayer.finishRank, totalPlayers)
                        }
                        Text(
                            text = if (strings.isVietnamese) "🏅 Đã hết bài — Hạng $rankName" else "🏅 Empty hand — $rankName",
                            fontSize = 11.5.sp,
                            color = PureWhite,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                } else {
                    val previewTargetIdx = if (activeDragIndex >= 0) {
                        (activeDragIndex + (activeDragOffsetX / slotStepPx).roundToInt())
                            .coerceIn(0, (visibleHumanHand.size - 1).coerceAtLeast(0))
                    } else -1

                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy((-15).dp, Alignment.CenterHorizontally),
                        contentPadding = PaddingValues(start = 6.dp, end = 6.dp, top = 16.dp, bottom = 4.dp),
                    ) {
                        itemsIndexed(visibleHumanHand, key = { _, card -> card.id }) { idx, card ->
                            val shiftSlots = when {
                                activeDragIndex < 0 || idx == activeDragIndex -> 0
                                activeDragIndex < previewTargetIdx && idx in (activeDragIndex + 1)..previewTargetIdx -> -1
                                activeDragIndex > previewTargetIdx && idx in previewTargetIdx until activeDragIndex -> 1
                                else -> 0
                            }
                            val shiftX by animateDpAsState(
                                targetValue = (shiftSlots * 14).dp,
                                animationSpec = FluidMotion.defaultSpring(reducedMotion),
                                label = "cardNeighborShift",
                            )

                            if (tableState.gameType == VietnameseGameType.BA_CAY && !isFinished && card.id !in peekedBaCayIds) {
                                PlayingCardBackView(
                                    handCompact = true,
                                    accentColor = CardBackRoyalBlue,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onPeekBaCay(card.id)
                                    },
                                    modifier = Modifier.animateItem(),
                                )
                            } else {
                                val canEditHand = !isFinished &&
                                    humanPlayer.finishRank == 0 &&
                                    tableState.gameType != VietnameseGameType.BA_CAY
                                PlayingCardView(
                                    card = card,
                                    selected = card.id in selectedCardIds,
                                    handCompact = true,
                                    draggable = canEditHand,
                                    cardIndex = idx,
                                    totalCards = visibleHumanHand.size,
                                    slotStepPx = slotStepPx,
                                    onClick = {
                                        if (canEditHand) onToggleCard(card)
                                    },
                                    onFlickUp = {
                                        if (canEditHand) {
                                            if (card.id !in selectedCardIds) onToggleCard(card)
                                            if (isMyTurn) onPlaySelected()
                                        }
                                    },
                                    onDragPreview = { dIdx, dX ->
                                        activeDragIndex = dIdx
                                        activeDragOffsetX = dX
                                    },
                                    onReorderToIndex = { targetIdx ->
                                        activeDragIndex = -1
                                        activeDragOffsetX = 0f
                                        onReorderCard(card.id, targetIdx)
                                    },
                                    modifier = Modifier
                                        .animateItem()
                                        .offset(x = shiftX)
                                        .zIndex(if (activeDragIndex == idx) 30f else idx.toFloat() * 0.01f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Top Seat:
 * Row 1: Avatar + Name, Score, Rank
 * Row 2: Cards (+ Top player's Phỏm melds if any)
 */
@Composable
private fun TopSeatNode(
    player: PlayerTableState,
    seatColor: Color,
    totalPlayers: Int,
    tableState: GameTableState,
    isCurrentTurn: Boolean,
    awaitingDeal: Boolean,
    dealFraction: Float,
    isFinished: Boolean,
    melds: List<LaidMeld>,
    selectedCards: List<PlayingCard>,
    canAttachNow: Boolean,
    onAttachToMeld: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val visibleCardCount = if (awaitingDeal) 0 else (player.hand.size * dealFraction).roundToInt()
    val scoreText = seatScoreText(player, tableState, isFinished, strings.isVietnamese)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        // Row 1: Name, Score, Rank
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = if (isCurrentTurn) seatColor.copy(alpha = 0.28f) else TableDarkChip,
            border = BorderStroke(
                width = if (isCurrentTurn) 1.6.dp else 1.dp,
                color = if (isCurrentTurn) seatColor else Color.White.copy(alpha = 0.22f),
            ),
            shadowElevation = if (isCurrentTurn) 3.dp else 1.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                PlayerAvatarBadge(avatarId = player.avatarId, size = 24.dp)
                Text(
                    text = player.name,
                    fontSize = 11.sp,
                    color = PureWhite,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = GoldAccent.copy(alpha = 0.20f),
                ) {
                    Text(
                        text = scoreText,
                        fontSize = 9.sp,
                        color = GoldAccent,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                }
                SeatStatusBadges(
                    player = player,
                    totalPlayers = totalPlayers,
                    tableState = tableState,
                    seatColor = seatColor,
                    isCurrentTurn = isCurrentTurn,
                    isVi = strings.isVietnamese,
                )
            }
        }

        // Row 2: Cards (+ Phom melds side by side if laid)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        ) {
            CompactSeatCards(
                player = player,
                seatColor = seatColor,
                tableState = tableState,
                visibleCardCount = visibleCardCount,
                awaitingDeal = awaitingDeal,
                isFinished = isFinished,
                isVi = strings.isVietnamese,
            )
            if (melds.isNotEmpty()) {
                EdgeMeldsRow(
                    tableState = tableState,
                    melds = melds,
                    selectedCards = selectedCards,
                    canAttachNow = canAttachNow,
                    onAttachToMeld = onAttachToMeld,
                )
            }
        }
    }
}

/**
 * Upright Side Seat:
 * - Left edge (isLeftEdge = true): [Avatar + Name + Score & Rank below Name] -> [Cards (+ Melds)]
 * - Right edge (isLeftEdge = false): [(Melds +) Cards] -> [Avatar + Name + Score & Rank below Name]
 */
@Composable
private fun SideSeatNode(
    player: PlayerTableState,
    seatColor: Color,
    totalPlayers: Int,
    tableState: GameTableState,
    isCurrentTurn: Boolean,
    awaitingDeal: Boolean,
    dealFraction: Float,
    isFinished: Boolean,
    isLeftEdge: Boolean,
    melds: List<LaidMeld>,
    selectedCards: List<PlayingCard>,
    canAttachNow: Boolean,
    onAttachToMeld: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val visibleCardCount = if (awaitingDeal) 0 else (player.hand.size * dealFraction).roundToInt()
    val scoreText = seatScoreText(player, tableState, isFinished, strings.isVietnamese)

    val identityBlock: @Composable () -> Unit = {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.width(54.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = Color.Transparent,
                border = BorderStroke(
                    width = if (isCurrentTurn) 2.2.dp else 1.2.dp,
                    color = if (isCurrentTurn) seatColor else Color.White.copy(alpha = 0.35f),
                ),
                shadowElevation = if (isCurrentTurn) 4.dp else 1.dp,
            ) {
                PlayerAvatarBadge(
                    avatarId = player.avatarId,
                    size = 34.dp,
                    modifier = Modifier.padding(1.5.dp),
                )
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (isCurrentTurn) seatColor.copy(alpha = 0.28f) else TableDarkChip,
                border = BorderStroke(0.8.dp, if (isCurrentTurn) seatColor else Color.White.copy(alpha = 0.22f)),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    Text(
                        text = player.name,
                        fontSize = 9.sp,
                        lineHeight = 10.sp,
                        color = PureWhite,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = scoreText,
                        fontSize = 8.5.sp,
                        lineHeight = 10.sp,
                        color = GoldAccent,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        textAlign = TextAlign.Center,
                    )
                    SeatStatusBadges(
                        player = player,
                        totalPlayers = totalPlayers,
                        tableState = tableState,
                        seatColor = seatColor,
                        isCurrentTurn = isCurrentTurn,
                        isVi = strings.isVietnamese,
                    )
                }
            }
        }
    }

    val cardsAndMeldsBlock: @Composable () -> Unit = {
        Column(
            horizontalAlignment = if (isLeftEdge) Alignment.Start else Alignment.End,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            CompactSeatCards(
                player = player,
                seatColor = seatColor,
                tableState = tableState,
                visibleCardCount = visibleCardCount,
                awaitingDeal = awaitingDeal,
                isFinished = isFinished,
                isVi = strings.isVietnamese,
            )
            if (melds.isNotEmpty()) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    horizontalAlignment = if (isLeftEdge) Alignment.Start else Alignment.End,
                ) {
                    melds.forEach { meld ->
                        MeldChip(
                            tableState = tableState,
                            meld = meld,
                            selectedCards = selectedCards,
                            canAttachNow = canAttachNow,
                            onAttachToMeld = onAttachToMeld,
                        )
                    }
                }
            }
        }
    }

    Box(
        modifier = modifier,
        contentAlignment = if (isLeftEdge) Alignment.CenterStart else Alignment.CenterEnd,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (isLeftEdge) {
                identityBlock()
                cardsAndMeldsBlock()
            } else {
                cardsAndMeldsBlock()
                identityBlock()
            }
        }
    }
}

@Composable
private fun CompactSeatCards(
    player: PlayerTableState,
    seatColor: Color,
    tableState: GameTableState,
    visibleCardCount: Int,
    awaitingDeal: Boolean,
    isFinished: Boolean,
    isVi: Boolean,
) {
    if (awaitingDeal) {
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = TableDarkChip,
            border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.25f)),
        ) {
            Text(
                text = if (isVi) "Chờ" else "Wait",
                fontSize = 9.sp,
                color = PureWhite.copy(alpha = 0.8f),
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 3.dp),
            )
        }
        return
    }

    if (isFinished && (tableState.gameType == VietnameseGameType.BA_CAY || player.hand.isNotEmpty())) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy((-14).dp),
        ) {
            player.hand.take(3).forEach { card ->
                PlayingCardView(card = card, micro = true)
            }
            if (player.hand.size > 3) {
                Spacer(Modifier.width(16.dp))
                Text(
                    text = "+${player.hand.size - 3}",
                    fontSize = 8.5.sp,
                    color = PureWhite,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    } else if (visibleCardCount > 0) {
        MiniCardBack(count = visibleCardCount, accentColor = CardBackRoyalBlue)
    } else {
        Surface(
            modifier = Modifier.size(width = 26.dp, height = 34.dp),
            shape = RoundedCornerShape(6.dp),
            color = TableDarkChip,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "0",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = PureWhite.copy(alpha = 0.75f),
                )
            }
        }
    }
}

@Composable
private fun SeatStatusBadges(
    player: PlayerTableState,
    totalPlayers: Int,
    tableState: GameTableState,
    seatColor: Color,
    isCurrentTurn: Boolean,
    isVi: Boolean,
) {
    if (player.finishRank > 0) {
        val rankText = if (isVi) {
            VietnameseCardEngine.rankTitleVi(player.finishRank, totalPlayers)
        } else {
            VietnameseCardEngine.rankTitleEn(player.finishRank, totalPlayers)
        }
        val bg = when (player.finishRank) {
            1 -> GoldAccent
            2 -> JadePrimary
            3 -> MintSecondary
            else -> SlateMuted
        }
        Surface(shape = RoundedCornerShape(5.dp), color = bg) {
            Text(
                text = rankText,
                fontSize = 8.5.sp,
                lineHeight = 10.sp,
                color = PureWhite,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
            )
        }
        return
    }

    if (tableState.gameType == VietnameseGameType.BA_CAY && tableState.baCayDealerUid == player.uid) {
        Surface(shape = RoundedCornerShape(5.dp), color = GoldAccent) {
            Text(
                text = if (isVi) "Chương" else "Dealer",
                fontSize = 8.5.sp,
                lineHeight = 10.sp,
                color = SlateInk,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
            )
        }
        return
    }

    if (player.passedThisRound && tableState.lastComboCards.isNotEmpty()) {
        Surface(shape = RoundedCornerShape(5.dp), color = Color.White.copy(alpha = 0.16f)) {
            Text(
                text = if (isVi) "Bỏ" else "Pass",
                fontSize = 8.5.sp,
                lineHeight = 10.sp,
                color = PureWhite.copy(alpha = 0.85f),
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
            )
        }
    } else if (tableState.gameType == VietnameseGameType.SAM_LOC && player.hand.size == 1) {
        Surface(shape = RoundedCornerShape(5.dp), color = LacquerCrimson) {
            Text(
                text = if (isVi) "Báo 1" else "Last 1",
                fontSize = 8.5.sp,
                lineHeight = 10.sp,
                color = PureWhite,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
            )
        }
    } else if (player.declaredSam) {
        Surface(shape = RoundedCornerShape(5.dp), color = seatColor) {
            Text(
                text = if (isVi) "Sâm" else "Sam",
                fontSize = 8.5.sp,
                lineHeight = 10.sp,
                color = PureWhite,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
            )
        }
    } else if (isCurrentTurn) {
        Surface(shape = RoundedCornerShape(5.dp), color = seatColor) {
            Text(
                text = if (isVi) "Lượt" else "Turn",
                fontSize = 8.5.sp,
                lineHeight = 10.sp,
                color = PureWhite,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
            )
        }
    } else {
        Surface(shape = RoundedCornerShape(5.dp), color = Color.White.copy(alpha = 0.14f)) {
            Text(
                text = if (isVi) "Hạng –" else "Rank –",
                fontSize = 8.5.sp,
                lineHeight = 10.sp,
                color = PureWhite.copy(alpha = 0.72f),
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
            )
        }
    }
}

@Composable
private fun ActiveCenterPlayZone(
    tableState: GameTableState,
    bannerMessage: String?,
    awaitingDeal: Boolean,
    canAttachNow: Boolean,
    onDismissBanner: () -> Unit,
    onDealCards: () -> Unit,
    onRevealBaCay: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val haptics = LocalHapticFeedback.current

    // Auto-dismiss transient move errors after 0.3s so banner never stays stuck on screen
    LaunchedEffect(bannerMessage) {
        if (bannerMessage != null) {
            delay(300L)
            onDismissBanner()
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        modifier = Modifier.padding(horizontal = 4.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = TableDarkChip,
            border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.22f)),
        ) {
            Text(
                text = if (strings.isVietnamese) tableState.statusLogVi else tableState.statusLogEn,
                fontSize = 10.5.sp,
                lineHeight = 13.sp,
                color = PureWhite,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }

        AnimatedVisibility(
            visible = bannerMessage != null,
            enter = fadeIn(tween(100)),
            exit = fadeOut(tween(220)),
        ) {
            Surface(
                shape = RoundedCornerShape(9.dp),
                color = Color(0xFFFEE2E2),
                border = BorderStroke(1.dp, Color(0xFFEF4444)),
                onClick = onDismissBanner,
            ) {
                Text(
                    text = bannerMessage ?: "",
                    fontSize = 10.5.sp,
                    color = Color(0xFFB91C1C),
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }

        if (awaitingDeal) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy((-18).dp)) {
                    repeat(3) {
                        MiniCardBack(accentColor = CardBackRoyalBlue)
                    }
                }
                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onDealCards()
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent),
                    modifier = Modifier
                        .fluidPressScale()
                        .testTag("deal_cards_button"),
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = SlateInk, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = strings.dealCards,
                        style = MaterialTheme.typography.titleSmall,
                        color = SlateInk,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }
        } else {
            when (tableState.gameType) {
                VietnameseGameType.TIEN_LEN_MN, VietnameseGameType.SAM_LOC -> {
                    if (tableState.lastComboCards.isEmpty()) {
                        Text(
                            text = if (strings.isVietnamese) {
                                if (tableState.threeSpadeRequired) "Bắt đầu với bộ có 3♠" else "Bàn trống — đánh bộ mới"
                            } else {
                                if (tableState.threeSpadeRequired) "Must include 3♠ on first move" else "Open table — lead any combo"
                            },
                            color = PureWhite.copy(alpha = 0.78f),
                            fontSize = 10.5.sp,
                            textAlign = TextAlign.Center,
                        )
                    } else {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy((-12).dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            tableState.lastComboCards.forEach { card ->
                                PlayingCardView(card = card, compact = true)
                            }
                        }
                    }
                }

                VietnameseGameType.PHOM -> {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            MiniCardBack(count = tableState.deck.size, accentColor = CardBackRoyalBlue)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = if (strings.isVietnamese) "Nọc" else "Deck",
                                fontSize = 9.5.sp,
                                color = PureWhite.copy(alpha = 0.8f),
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            val recentDiscards = tableState.discardPile.takeLast(3)
                            if (recentDiscards.isNotEmpty()) {
                                Row(horizontalArrangement = Arrangement.spacedBy((-14).dp)) {
                                    recentDiscards.forEach { dCard ->
                                        PlayingCardView(card = dCard, compact = true)
                                    }
                                }
                            } else {
                                Surface(
                                    modifier = Modifier.size(width = 38.dp, height = 54.dp),
                                    shape = RoundedCornerShape(9.dp),
                                    color = Color.White.copy(alpha = 0.10f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                                ) {}
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = if (strings.isVietnamese) "Bài đánh" else "Discard",
                                fontSize = 9.5.sp,
                                color = PureWhite.copy(alpha = 0.8f),
                            )
                        }
                    }
                    if (canAttachNow && tableState.laidMelds.isNotEmpty()) {
                        Text(
                            text = strings.attachPhomHint,
                            fontSize = 9.5.sp,
                            color = Color(0xFF6EE7B7),
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                VietnameseGameType.BA_CAY -> {
                    Button(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onRevealBaCay()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GoldAccent),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fluidPressScale().testTag("reveal_ba_cay_button"),
                    ) {
                        Text(
                            text = strings.revealCards,
                            color = SlateInk,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactFinishedCard(
    tableState: GameTableState,
    humanPlayer: PlayerTableState,
    isRoomHost: Boolean,
    onNewMatch: () -> Unit,
    onReturnToWaitingRoom: (() -> Unit)?,
    onExitTable: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val won = tableState.winnerUid == humanPlayer.uid || humanPlayer.finishRank == 1
    val orderedStandings = remember(tableState.finishOrderUids, tableState.players) {
        if (tableState.finishOrderUids.isNotEmpty()) {
            val byUid = tableState.players.associateBy { it.uid }
            tableState.finishOrderUids.mapNotNull { byUid[it] } +
                tableState.players.filterNot { it.uid in tableState.finishOrderUids }
        } else {
            tableState.players.sortedWith(
                compareBy<PlayerTableState> { if (it.finishRank > 0) it.finishRank else Int.MAX_VALUE }
                    .thenByDescending { it.score }
            )
        }
    }

    TranslucentMaterialSurface(
        shape = RoundedCornerShape(16.dp),
        heavy = true,
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = null,
                    tint = if (won) GoldAccent else JadePrimary,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = if (won) strings.victory else strings.defeat,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = SlateInk,
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.5.dp),
            ) {
                orderedStandings.forEachIndexed { idx, p ->
                    val rank = if (p.finishRank > 0) p.finishRank else idx + 1
                    val rankLabel = if (strings.isVietnamese) {
                        VietnameseCardEngine.rankTitleVi(rank, orderedStandings.size)
                    } else {
                        VietnameseCardEngine.rankTitleEn(rank, orderedStandings.size)
                    }
                    val seatColor = MemberColors[
                        tableState.players.indexOfFirst { it.uid == p.uid }.coerceAtLeast(0) % MemberColors.size
                    ]
                    val scoreOrTail = when (tableState.gameType) {
                        VietnameseGameType.BA_CAY -> VietnameseCardEngine.baCayScoreLabel(p.hand, p.score, strings.isVietnamese)
                        VietnameseGameType.PHOM -> if (p.hasLaidDown) "${p.score}đ" else if (strings.isVietnamese) "Cháy" else "Burn"
                        else -> if (p.hand.isEmpty()) "0 ${if (strings.isVietnamese) "lá" else "c"}" else "${p.hand.size} ${if (strings.isVietnamese) "lá" else "c"}"
                    }
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = if (p.uid == humanPlayer.uid) seatColor.copy(alpha = 0.12f) else SoftSnowSurface,
                        border = BorderStroke(0.6.dp, HairlineSlate),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = when (rank) {
                                        1 -> GoldAccent
                                        2 -> JadePrimary
                                        3 -> MintSecondary
                                        else -> SlateMuted
                                    },
                                ) {
                                    Text(
                                        text = rankLabel,
                                        fontSize = 8.5.sp,
                                        color = PureWhite,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                    )
                                }
                                Text(
                                    text = p.name,
                                    fontSize = 9.5.sp,
                                    color = SlateInk,
                                    fontWeight = if (p.uid == humanPlayer.uid) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = scoreOrTail,
                                fontSize = 9.5.sp,
                                color = seatColor,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            if (tableState.isOnline && !isRoomHost) {
                Text(
                    text = strings.waitingHostRematch,
                    fontSize = 9.5.sp,
                    color = JadePrimary,
                    textAlign = TextAlign.Center,
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            ) {
                if (!tableState.isOnline || isRoomHost) {
                    Button(
                        onClick = onNewMatch,
                        contentPadding = PaddingValues(horizontal = 7.dp, vertical = 2.dp),
                        modifier = Modifier.height(28.dp).fluidPressScale().testTag("play_again_button"),
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(2.dp))
                        Text(strings.newMatch, fontSize = 9.5.sp)
                    }
                }
                if (tableState.isOnline && isRoomHost && onReturnToWaitingRoom != null) {
                    FilledTonalButton(
                        onClick = onReturnToWaitingRoom,
                        contentPadding = PaddingValues(horizontal = 7.dp, vertical = 2.dp),
                        modifier = Modifier.height(28.dp).fluidPressScale().testTag("return_waiting_room_button"),
                    ) {
                        Text(strings.waitingRoomBtn, fontSize = 9.5.sp)
                    }
                }
                OutlinedButton(
                    onClick = onExitTable,
                    border = BorderStroke(
                        1.dp,
                        if (tableState.isOnline) LacquerCrimson.copy(alpha = 0.5f) else HairlineSlate,
                    ),
                    colors = if (tableState.isOnline) {
                        ButtonDefaults.outlinedButtonColors(contentColor = LacquerCrimson)
                    } else {
                        ButtonDefaults.outlinedButtonColors()
                    },
                    contentPadding = PaddingValues(horizontal = 7.dp, vertical = 2.dp),
                    modifier = Modifier.height(28.dp).fluidPressScale().testTag("back_to_lobby_button"),
                ) {
                    Text(
                        text = if (tableState.isOnline) strings.leaveRoom else strings.backToLobby,
                        fontSize = 9.5.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun EdgeMeldsRow(
    tableState: GameTableState,
    melds: List<LaidMeld>,
    selectedCards: List<PlayingCard>,
    canAttachNow: Boolean,
    onAttachToMeld: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        melds.forEach { meld ->
            MeldChip(
                tableState = tableState,
                meld = meld,
                selectedCards = selectedCards,
                canAttachNow = canAttachNow,
                onAttachToMeld = onAttachToMeld,
            )
        }
    }
}

@Composable
private fun MeldChip(
    tableState: GameTableState,
    meld: LaidMeld,
    selectedCards: List<PlayingCard>,
    canAttachNow: Boolean,
    onAttachToMeld: (String) -> Unit,
) {
    val canAttachThis = canAttachNow &&
        selectedCards.isNotEmpty() &&
        selectedCards.all { VietnameseCardEngine.canAttachCardToMeld(meld.cards, it) }
    val ownerIdx = tableState.players.indexOfFirst { it.uid == meld.ownerUid }.coerceAtLeast(0)
    val ownerColor = MemberColors[ownerIdx % MemberColors.size]

    Surface(
        shape = RoundedCornerShape(7.dp),
        color = if (canAttachThis) MintSecondary.copy(alpha = 0.16f) else PureWhite,
        border = BorderStroke(
            width = if (canAttachThis) 1.5.dp else 1.dp,
            color = if (canAttachThis) MintSecondary else ownerColor.copy(alpha = 0.45f),
        ),
        shadowElevation = if (canAttachThis) 4.dp else 1.dp,
        modifier = if (canAttachThis) {
            Modifier.fluidPressScale().clickable { onAttachToMeld(meld.id) }
        } else Modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 3.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy((-11).dp),
        ) {
            meld.cards.forEach { card ->
                PlayingCardView(card = card, micro = true)
            }
            if (canAttachThis) {
                Spacer(Modifier.width(12.dp))
                Surface(shape = RoundedCornerShape(4.dp), color = MintSecondary) {
                    Text(
                        text = "+",
                        fontSize = 8.5.sp,
                        color = PureWhite,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                    )
                }
            }
        }
    }
}

package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.i18n.LocalAppStrings
import com.example.model.FriendRequestRecord
import com.example.model.GameCatalog
import com.example.model.GlobalGameConfig
import com.example.model.RoomInviteRecord
import com.example.model.VietnameseGameType
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.components.fluidPressScale
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.HairlineSlate
import com.example.ui.theme.JadePrimary
import com.example.ui.theme.LacquerCrimson
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftSnowSurface

@Composable
fun NotificationsScreen(
    currentUserId: String,
    globalConfig: GlobalGameConfig,
    roomInvites: List<RoomInviteRecord>,
    deletedRoomIds: Set<String> = emptySet(),
    friendRequests: List<FriendRequestRecord>,
    onAcceptRoomInvite: (RoomInviteRecord) -> Unit,
    onDeclineRoomInvite: (String) -> Unit,
    onAcceptFriendRequest: (FriendRequestRecord) -> Unit,
    onDeclineFriendRequest: (FriendRequestRecord) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }
    val strings = LocalAppStrings.current
    val haptics = LocalHapticFeedback.current
    var filterIndex by remember { mutableIntStateOf(0) } // 0=All, 1=RoomInvites, 2=FriendInvites, 3=News

    val pendingRoomInvites = remember(roomInvites, currentUserId) {
        roomInvites.filter { it.toUid == currentUserId && it.status == "pending" }
    }
    val pendingFriendRequests = remember(friendRequests, currentUserId) {
        friendRequests.filter { it.toUid == currentUserId && it.status == "pending" }
    }
    val activeEvents = remember { GameCatalog.currentHolidayEvents().filter { it.active } }
    val customMissions = remember(globalConfig) { globalConfig.parsedCustomMissions() }

    val showRoomSection = (filterIndex == 0 || filterIndex == 1) && pendingRoomInvites.isNotEmpty()
    val showFriendSection = (filterIndex == 0 || filterIndex == 2) && pendingFriendRequests.isNotEmpty()
    val showNewsSection = filterIndex == 0 || filterIndex == 3

    val hasAnyContent = showRoomSection || showFriendSection || showNewsSection

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SoftSnowSurface)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Surface(
            color = PureWhite,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .fluidPressScale()
                            .testTag("notifications_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.close)
                    }
                    Text(
                        text = strings.notificationsTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                }

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val chips = listOf(
                        strings.notifFilterAll,
                        "${strings.notifFilterRoomInvites} (${pendingRoomInvites.size})",
                        "${strings.notifFilterFriendInvites} (${pendingFriendRequests.size})",
                        strings.notifFilterGameNews,
                    )
                    items(chips.size) { idx ->
                        FilterChip(
                            selected = filterIndex == idx,
                            onClick = { filterIndex = idx },
                            label = { Text(chips[idx], maxLines = 1) },
                            modifier = Modifier.testTag("notif_filter_$idx"),
                        )
                    }
                }
                HorizontalDivider(color = HairlineSlate)
            }
        }

        if (!hasAnyContent) {
            Box(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.NotificationsNone,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(44.dp),
                    )
                    Text(
                        text = strings.notifEmptyAll,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (showRoomSection) {
                    item {
                        SectionLabel(
                            icon = Icons.Filled.GroupAdd,
                            title = "${strings.notifFilterRoomInvites} (${pendingRoomInvites.size})",
                            tint = JadePrimary,
                        )
                    }
                    items(pendingRoomInvites, key = { "room_${it.id}" }) { inv ->
                        val isRoomDeleted = inv.roomId in deletedRoomIds
                        val cardAlpha by animateFloatAsState(
                            targetValue = if (isRoomDeleted) 0.48f else 1f,
                            label = "room_invite_alpha_${inv.id}",
                        )
                        val game = VietnameseGameType.fromCode(inv.gameType)
                        val gameName = if (strings.isVietnamese) game.titleVi else game.titleEn
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isRoomDeleted) {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                } else {
                                    PureWhite
                                },
                            ),
                            border = BorderStroke(
                                width = if (isRoomDeleted) 1.dp else 1.2.dp,
                                color = if (isRoomDeleted) {
                                    HairlineSlate.copy(alpha = 0.65f)
                                } else {
                                    JadePrimary.copy(alpha = 0.4f)
                                },
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer { alpha = cardAlpha }
                                .testTag("room_invite_card_${inv.id}"),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    PlayerAvatarBadge(avatarId = inv.fromAvatarId, size = 44.dp)
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                text = "${inv.fromName} ${strings.notifRoomInviteDesc}",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isRoomDeleted) {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                },
                                                modifier = Modifier.weight(1f, fill = false),
                                            )
                                            if (isRoomDeleted) {
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.14f),
                                                ) {
                                                    Text(
                                                        text = strings.notifRoomDeletedBadge,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        fontWeight = FontWeight.Medium,
                                                        modifier = Modifier
                                                            .padding(horizontal = 7.dp, vertical = 2.dp)
                                                            .testTag("room_invite_deleted_badge_${inv.id}"),
                                                    )
                                                }
                                            }
                                        }
                                        val betText = if (inv.betPoints > 0L) " • ${strings.betPointsLabel} ${inv.betPoints}đ" else ""
                                        Text(
                                            text = "${inv.roomName} (${inv.roomId}) • $gameName$betText",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (isRoomDeleted) {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            } else {
                                                JadePrimary
                                            },
                                            fontWeight = FontWeight.Medium,
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    OutlinedButton(
                                        onClick = { if (!isRoomDeleted) onDeclineRoomInvite(inv.id) },
                                        enabled = !isRoomDeleted,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 48.dp)
                                            .fluidPressScale(enabled = !isRoomDeleted)
                                            .testTag("decline_room_invite_${inv.id}"),
                                    ) {
                                        Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(strings.declineBtn)
                                    }
                                    Button(
                                        onClick = {
                                            if (!isRoomDeleted) {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onAcceptRoomInvite(inv)
                                            }
                                        },
                                        enabled = !isRoomDeleted,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 48.dp)
                                            .fluidPressScale(enabled = !isRoomDeleted)
                                            .testTag("confirm_room_invite_${inv.id}"),
                                    ) {
                                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(strings.confirmBtn)
                                    }
                                }
                            }
                        }
                    }
                }

                if (showFriendSection) {
                    item {
                        SectionLabel(
                            icon = Icons.Filled.PersonAdd,
                            title = "${strings.notifFilterFriendInvites} (${pendingFriendRequests.size})",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    items(pendingFriendRequests, key = { "friend_${it.id}" }) { req ->
                        val titleDef = GameCatalog.titleById(req.fromTitleId)
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = PureWhite),
                            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    PlayerAvatarBadge(avatarId = req.fromAvatarId, size = 44.dp)
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "${req.fromName} ${strings.notifFriendInviteDesc}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = if (strings.isVietnamese) titleDef.nameVi else titleDef.nameEn,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    OutlinedButton(
                                        onClick = { onDeclineFriendRequest(req) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 48.dp)
                                            .fluidPressScale()
                                            .testTag("decline_friend_invite_${req.id}"),
                                    ) {
                                        Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(strings.declineBtn)
                                    }
                                    Button(
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onAcceptFriendRequest(req)
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 48.dp)
                                            .fluidPressScale()
                                            .testTag("confirm_friend_invite_${req.id}"),
                                    ) {
                                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(strings.confirmBtn)
                                    }
                                }
                            }
                        }
                    }
                }

                if (showNewsSection) {
                    item {
                        SectionLabel(
                            icon = Icons.Filled.Campaign,
                            title = strings.notifFilterGameNews,
                            tint = GoldAccent,
                        )
                    }

                    // Rank Promotion Rules Announcement
                    item {
                        val firstThreshold = GameCatalog.effectiveRanks(globalConfig).getOrNull(1)?.minPoints ?: 1000L
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = PureWhite),
                            border = BorderStroke(1.dp, HairlineSlate),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.EmojiEvents,
                                    contentDescription = null,
                                    tint = GoldAccent,
                                    modifier = Modifier.size(28.dp),
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = strings.gameNewsRankHeader,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    val body = if (strings.isVietnamese) {
                                        "Lên hạng tuần tự: 1. Đạt mốc điểm (từ ${firstThreshold}đ) → 2. Tỉ lệ thắng 30%–50% (hạng nhỏ chỉ cần 2 bước) → 3. Thắng liên tiếp 3–5 trận (cho thăng hạng lớn)."
                                    } else {
                                        "Sequential rank rules: 1. Reach points ($firstThreshold+ pts) → 2. Win rate 30%–50% (minor ranks need 2 steps) → 3. Win streak 3–5 (for major rank promotions)."
                                    }
                                    Text(
                                        text = body,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    // Active Custom Missions Added by Admin
                    items(customMissions, key = { "news_mission_${it.id}" }) { mission ->
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = PureWhite),
                            border = BorderStroke(1.dp, HairlineSlate),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Stars,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(26.dp),
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = strings.gameNewsMissionHeader,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = if (strings.isVietnamese) mission.titleVi else mission.titleEn,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = "+${mission.rewardPoints} ${if (strings.isVietnamese) "điểm thưởng" else "reward pts"} • ${mission.target}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    // Active Holiday / Seasonal Events
                    items(activeEvents, key = { "news_event_${it.id}" }) { ev ->
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = PureWhite),
                            border = BorderStroke(1.dp, HairlineSlate),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Celebration,
                                    contentDescription = null,
                                    tint = LacquerCrimson,
                                    modifier = Modifier.size(26.dp),
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = LacquerCrimson.copy(alpha = 0.12f),
                                    ) {
                                        Text(
                                            text = strings.gameNewsEventHeader,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = LacquerCrimson,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        )
                                    }
                                    Text(
                                        text = if (strings.isVietnamese) ev.titleVi else ev.titleEn,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = if (strings.isVietnamese) ev.descVi else ev.descEn,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}

@Composable
private fun SectionLabel(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    tint: androidx.compose.ui.graphics.Color,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.padding(top = 4.dp),
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.i18n.LocalAppStrings
import com.example.model.FriendRequestRecord
import com.example.model.GameCatalog
import com.example.model.GlobalGameConfig
import com.example.model.PublicProfile
import com.example.ui.theme.HairlineSlate
import com.example.ui.theme.JadePrimary
import com.example.ui.theme.MintSecondary
import com.example.ui.theme.PureWhite

@Composable
fun CoPlayerAccountDialog(
    player: PublicProfile,
    currentUserId: String,
    globalConfig: GlobalGameConfig,
    friendRequests: List<FriendRequestRecord>,
    onSendFriendRequest: (PublicProfile) -> Unit,
    onRespondFriendRequest: (FriendRequestRecord, Boolean) -> Unit,
    onCopyPlayerId: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val isBot = player.userId.isBlank() || player.userId.startsWith("bot_", ignoreCase = true)
    val isSelf = player.userId == currentUserId
    val title = GameCatalog.titleById(player.titleId)
    val rankProgress = GameCatalog.rankProgressFor(
        points = player.points,
        wins = player.wins,
        totalMatches = player.totalMatches,
        winStreak = player.winStreak,
        config = globalConfig,
    )
    val rankColor = GameCatalog.colorFromHex(rankProgress.currentTier.colorHex)
    val rankName = if (strings.isVietnamese) rankProgress.currentTier.nameVi else rankProgress.currentTier.nameEn
    val playerCode = player.playerCode()
    val existingRequest = friendRequests.firstOrNull {
        it.partnerUid(currentUserId) == player.userId && it.status != "declined"
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = PureWhite,
            border = BorderStroke(1.dp, HairlineSlate),
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("co_player_account_dialog"),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    rankColor.copy(alpha = 0.16f),
                                    JadePrimary.copy(alpha = 0.08f),
                                )
                            )
                        )
                        .padding(18.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        PlayerAvatarBadge(
                            avatarId = player.avatarId,
                            frameId = player.frameId,
                            size = 64.dp,
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = strings.coPlayerAccountTitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = player.displayName.ifBlank { strings.appName },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (!isBot) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = PureWhite.copy(alpha = 0.85f),
                                    modifier = Modifier.clickable {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("player_id", playerCode))
                                        onCopyPlayerId("${strings.copyIdSuccess}: $playerCode")
                                    },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Text(
                                            text = "${strings.playerIdLabel}: $playerCode",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = JadePrimary,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Icon(
                                            imageVector = Icons.Filled.ContentCopy,
                                            contentDescription = strings.copyIdSuccess,
                                            tint = JadePrimary,
                                            modifier = Modifier.size(13.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = rankColor.copy(alpha = 0.16f),
                        ) {
                            Text(
                                text = "${rankProgress.currentTier.badge} $rankName",
                                style = MaterialTheme.typography.labelLarge,
                                color = rankColor,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        ) {
                            Text(
                                text = "${title.badge} ${if (strings.isVietnamese) title.nameVi else title.nameEn}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        StatMiniBlock(
                            label = if (strings.isVietnamese) "Điểm" else "Points",
                            value = "${player.points}",
                        )
                        StatMiniBlock(
                            label = strings.rankReqWinRate,
                            value = "${rankProgress.winRatePercent}%",
                        )
                        StatMiniBlock(
                            label = "${strings.winsLabel} / ${strings.matchesLabel}",
                            value = "${player.wins}/${player.totalMatches}",
                        )
                    }

                    if (isBot) {
                        Text(
                            text = strings.botOpponentNoProfileNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        ) {
                            Text(strings.close)
                        }

                        if (!isBot && !isSelf) {
                            when {
                                existingRequest?.status == "accepted" -> {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MintSecondary.copy(alpha = 0.16f),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = null,
                                                tint = MintSecondary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(
                                                text = strings.friendBadge,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MintSecondary,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                }
                                existingRequest?.status == "pending" && existingRequest.fromUid == currentUserId -> {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                    ) {
                                        Text(
                                            text = strings.friendInviteSentBadge,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        )
                                    }
                                }
                                existingRequest?.status == "pending" && existingRequest.toUid == currentUserId -> {
                                    Button(
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onRespondFriendRequest(existingRequest, true)
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .fluidPressScale(),
                                    ) {
                                        Text(strings.confirmBtn)
                                    }
                                }
                                else -> {
                                    Button(
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onSendFriendRequest(player)
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .fluidPressScale()
                                            .testTag("co_player_send_friend_invite"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.PersonAdd,
                                            contentDescription = null,
                                            modifier = Modifier.size(17.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(strings.sendFriendRequestBtn)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatMiniBlock(
    label: String,
    value: String,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

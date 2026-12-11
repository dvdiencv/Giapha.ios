package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.i18n.LocalAppStrings
import com.example.model.GameCatalog
import com.example.model.GlobalGameConfig
import com.example.model.PublicProfile
import com.example.ui.components.FluidSegmentedControl
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.theme.GoldAccent
import com.example.ui.viewmodel.UiState

@Composable
fun SocialLeaderboardScreen(
    currentUserId: String,
    globalConfig: GlobalGameConfig = GlobalGameConfig(),
    leaderboardState: UiState<List<PublicProfile>>,
) {
    val strings = LocalAppStrings.current
    var weeklyLeaderboard by remember { mutableStateOf(true) }

    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            FluidSegmentedControl(
                options = listOf(strings.weeklyRank, strings.allTimeRank),
                selectedIndex = if (weeklyLeaderboard) 0 else 1,
                onSelect = { weeklyLeaderboard = it == 0 },
                testTagPrefix = "rank_scope",
            )
        }

        when (leaderboardState) {
            is UiState.Loading -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                Text(
                    text = leaderboardState.message,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(16.dp),
                )
            }
            is UiState.Success -> {
                val sorted = remember(leaderboardState.data, weeklyLeaderboard) {
                    val humanProfiles = leaderboardState.data.filterNot {
                        it.userId.startsWith("bot_", ignoreCase = true)
                    }
                    if (weeklyLeaderboard) humanProfiles.sortedByDescending { it.weeklyPoints }
                    else humanProfiles.sortedByDescending { it.points }
                }
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 110.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    itemsIndexed(sorted, key = { _, p -> p.userId }) { idx, player ->
                        val isMe = player.userId == currentUserId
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
                        val pts = if (weeklyLeaderboard) player.weeklyPoints else player.points
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isMe) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                            ),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isMe) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                                else MaterialTheme.colorScheme.surface,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp).fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    if (idx < 3) {
                                        Icon(
                                            imageVector = Icons.Filled.EmojiEvents,
                                            contentDescription = null,
                                            tint = when (idx) {
                                                0 -> GoldAccent
                                                1 -> MaterialTheme.colorScheme.outline
                                                else -> MaterialTheme.colorScheme.tertiary
                                            },
                                            modifier = Modifier.size(24.dp),
                                        )
                                    } else {
                                        Text(
                                            text = "#${idx + 1}",
                                            style = MaterialTheme.typography.titleMedium,
                                            modifier = Modifier.width(28.dp),
                                        )
                                    }
                                    PlayerAvatarBadge(
                                        avatarId = player.avatarId,
                                        frameId = player.frameId,
                                        size = 40.dp,
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = if (isMe) "${player.displayName} (${if (strings.isVietnamese) "Bạn" else "You"})" else player.displayName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = if (isMe) FontWeight.Bold else FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = rankColor.copy(alpha = 0.14f),
                                            ) {
                                                Text(
                                                    text = "${rankProgress.currentTier.badge} $rankName",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = rankColor,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                )
                                            }
                                            Text(
                                                text = if (strings.isVietnamese) title.nameVi else title.nameEn,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                ) {
                                    Text(
                                        text = "$pts",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.i18n.LocalAppStrings
import com.example.model.FriendRequestRecord
import com.example.model.GameCatalog
import com.example.model.GlobalGameConfig
import com.example.model.MatchLog
import com.example.model.PublicProfile
import com.example.model.RankProgress
import com.example.model.UserAccount
import com.example.model.VietnameseGameType
import com.example.ui.components.CoPlayerAccountDialog
import com.example.ui.components.FluidMotion
import com.example.ui.components.LocalReducedMotion
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.components.fluidPressScale
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.HairlineSlate
import com.example.ui.theme.JadePrimary
import com.example.ui.theme.LacquerCrimson
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftSnowSurface
import com.example.ui.viewmodel.UiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PlayerDetailScreen(
    currentUserId: String,
    profile: PublicProfile?,
    userAccount: UserAccount?,
    globalConfig: GlobalGameConfig,
    matchLogsState: UiState<List<MatchLog>>,
    friendRequests: List<FriendRequestRecord> = emptyList(),
    inspectedPlayer: PublicProfile? = null,
    onInspectPlayer: (uid: String, name: String) -> Unit = { _, _ -> },
    onDismissInspectedPlayer: () -> Unit = {},
    onSendFriendRequest: (PublicProfile) -> Unit = {},
    onRespondFriendRequest: (FriendRequestRecord, Boolean) -> Unit = { _, _ -> },
    onShowMessage: (String) -> Unit = {},
    onClaimDailyCheckIn: () -> Unit,
    onClaimMission: (String, Long) -> Unit,
    onClaimRankMission: (String) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler {
        if (inspectedPlayer != null) onDismissInspectedPlayer() else onBack()
    }

    val strings = LocalAppStrings.current
    val haptics = LocalHapticFeedback.current
    val reducedMotion = LocalReducedMotion.current
    val todayKey = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val dateFmt = remember { SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()) }

    val pts = profile?.points ?: 100L
    val wins = profile?.wins ?: 0L
    val totalMatches = profile?.totalMatches ?: 0L
    val winStreak = profile?.winStreak ?: 0L
    val savedName = profile?.displayName?.ifBlank { strings.appName } ?: strings.appName
    val savedTitle = GameCatalog.titleById(profile?.titleId ?: "tan_thu")

    val rankProgress = remember(pts, wins, totalMatches, winStreak, globalConfig) {
        GameCatalog.rankProgressFor(
            points = pts,
            wins = wins,
            totalMatches = totalMatches,
            winStreak = winStreak,
            config = globalConfig,
        )
    }
    val rankColor = GameCatalog.colorFromHex(rankProgress.currentTier.colorHex)
    val rankName = if (strings.isVietnamese) rankProgress.currentTier.nameVi else rankProgress.currentTier.nameEn

    val sameDayMissions = userAccount?.dailyMissionsDate == todayKey
    val checkInClaimed = userAccount?.lastDailyClaimDate == todayKey
    val gamesToday = if (sameDayMissions) userAccount.dailyGamesPlayed.toInt() else 0
    val winsToday = if (sameDayMissions) userAccount.dailyWins.toInt() else 0
    val chatsToday = if (sameDayMissions) userAccount.dailyChatsSent.toInt() else 0
    val claimedMissions = if (sameDayMissions) userAccount.claimedMissionIds else emptyList()
    val incompleteDailyMissions = remember(claimedMissions, globalConfig) {
        GameCatalog.effectiveMissions(globalConfig).filterNot { it.id in claimedMissions }
    }

    val activeRanks = remember(globalConfig) { GameCatalog.effectiveRanks(globalConfig) }
    val currentRankIdx = remember(rankProgress, activeRanks) {
        activeRanks.indexOfFirst { it.id == rankProgress.currentTier.id }.coerceAtLeast(0)
    }
    val rankMissions = remember(globalConfig) { GameCatalog.rankUpMissions(globalConfig) }
    val claimedRankMissionIds = userAccount?.claimedRankMissionIds ?: emptyList()
    val highestReachedIdx = maxOf((userAccount?.trackedRankIdx ?: 0L).toInt(), currentRankIdx)
    val relevantRankMissions = remember(rankMissions, claimedRankMissionIds, highestReachedIdx, currentRankIdx) {
        val claimable = rankMissions.filter { it.id !in claimedRankMissionIds && highestReachedIdx >= it.targetIdx }
        val nextMission = rankMissions.firstOrNull { it.targetIdx == currentRankIdx + 1 }
        (claimable + listOfNotNull(nextMission)).distinctBy { it.id }
    }

    val accountLogs = remember(matchLogsState, currentUserId) {
        val raw = (matchLogsState as? UiState.Success)?.data ?: emptyList()
        raw.filter { log ->
            val owned = log.userId.isBlank() || log.userId == currentUserId
            val notBotMode = !log.mode.equals("OFFLINE_BOT", ignoreCase = true)
            val hasHumanUid = log.opponentUids.isEmpty() || log.opponentUids.any { !it.startsWith("bot_", ignoreCase = true) }
            val hasHumanName = log.opponentNames.isEmpty() || log.opponentNames.any { name ->
                val trim = name.trim()
                !trim.startsWith("Máy ", ignoreCase = true) &&
                    !trim.equals("Máy", ignoreCase = true) &&
                    !trim.equals("Minh Máy", ignoreCase = true) &&
                    !trim.equals("Lan Máy", ignoreCase = true) &&
                    !trim.equals("Hùng Máy", ignoreCase = true)
            }
            owned && notBotMode && hasHumanUid && hasHumanName
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SoftSnowSurface)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        Surface(
            color = PureWhite,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("player_detail_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = strings.backToLobby,
                    )
                }
                Text(
                    text = strings.playerDetailTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // 1. Player Identity, Rank, Title & Met Rank Promotion Criteria
                item(key = "player_identity_and_rank") {
                    PlayerIdentityAndRankCard(
                        displayName = savedName,
                        playerCode = PublicProfile.playerCodeFor(profile?.userId?.ifBlank { currentUserId } ?: currentUserId),
                        avatarId = profile?.avatarId ?: "lac_hong",
                        frameId = profile?.frameId ?: "jade_classic",
                        titleBadge = savedTitle.badge,
                        titleName = if (strings.isVietnamese) savedTitle.nameVi else savedTitle.nameEn,
                        rankName = rankName,
                        rankColor = rankColor,
                        rankProgress = rankProgress,
                        reducedMotion = reducedMotion,
                        onShowMessage = onShowMessage,
                    )
                }

                // 2. Win Rate Donut Chart & Per-Game Breakdown
                item(key = "win_rate_chart") {
                    WinRateChartCard(
                        wins = wins,
                        totalMatches = totalMatches,
                        winStreak = winStreak,
                        winRatePercent = rankProgress.winRatePercent,
                        accountLogs = accountLogs,
                        reducedMotion = reducedMotion,
                    )
                }

                // 3. Personal Match History Table
                item(key = "match_history_table_header") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.History,
                            contentDescription = null,
                            tint = JadePrimary,
                        )
                        Text(
                            text = strings.matchHistoryTableTitle,
                            style = MaterialTheme.typography.titleLarge,
                        )
                    }
                }

                item(key = "match_history_table_card") {
                    PersonalMatchHistoryTable(
                        matchLogsState = matchLogsState,
                        accountLogs = accountLogs,
                        dateFmt = dateFmt,
                        onSelectCoPlayer = onInspectPlayer,
                    )
                }

                // 4A. Incomplete Daily Missions & New Missions
                item(key = "daily_missions_section_header") {
                    Spacer(Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.TaskAlt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = strings.incompleteDailyMissionsTitle,
                            style = MaterialTheme.typography.titleLarge,
                        )
                    }
                }

                if (!checkInClaimed) {
                    item(key = "detail_daily_checkin") {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = PureWhite),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CardGiftcard,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(strings.dailyCheckIn, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = strings.dailyCheckInDesc,
                                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
                                            fontWeight = FontWeight.Light,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                Button(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onClaimDailyCheckIn()
                                    },
                                    modifier = Modifier.fluidPressScale(),
                                ) {
                                    Text(strings.claim)
                                }
                            }
                        }
                    }
                }

                if (checkInClaimed && incompleteDailyMissions.isEmpty()) {
                    item(key = "detail_all_daily_done") {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = PureWhite),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = JadePrimary,
                                )
                                Text(
                                    text = strings.allDailyMissionsClaimed,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                } else {
                    items(incompleteDailyMissions, key = { "detail_mission_${it.id}" }) { mission ->
                        val currentProgress = when (mission.metric) {
                            "wins" -> winsToday
                            "chats" -> chatsToday
                            else -> gamesToday
                        }.coerceAtMost(mission.target)
                        val completed = currentProgress >= mission.target
                        val animatedProgress by animateFloatAsState(
                            targetValue = currentProgress.toFloat() / mission.target.toFloat(),
                            animationSpec = FluidMotion.defaultSpring(reducedMotion),
                            label = "detailMission_${mission.id}",
                        )
                        val (diffLabel, diffColor) = when (mission.difficultyTier) {
                            1 -> (if (strings.isVietnamese) "Dễ" else "Easy") to JadePrimary
                            2 -> (if (strings.isVietnamese) "Trung bình" else "Medium") to MaterialTheme.colorScheme.primary
                            3 -> (if (strings.isVietnamese) "Khó" else "Hard") to GoldAccent
                            else -> (if (strings.isVietnamese) "Thử thách" else "Challenge") to MaterialTheme.colorScheme.tertiary
                        }

                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = PureWhite),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = diffColor.copy(alpha = 0.14f),
                                            ) {
                                                Text(
                                                    text = diffLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = diffColor,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                )
                                            }
                                            Text(
                                                text = if (strings.isVietnamese) mission.titleVi else mission.titleEn,
                                                style = MaterialTheme.typography.titleMedium,
                                            )
                                        }
                                        Text(
                                            text = if (strings.isVietnamese) mission.resolvedDescVi() else mission.resolvedDescEn(),
                                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
                                            fontWeight = FontWeight.Light,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            text = "+${mission.rewardPoints} ${if (strings.isVietnamese) "điểm" else "pts"} ($currentProgress/${mission.target})",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Button(
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onClaimMission(mission.id, mission.rewardPoints)
                                        },
                                        enabled = completed,
                                        modifier = Modifier.fluidPressScale(enabled = completed),
                                    ) {
                                        Text(strings.claim)
                                    }
                                }
                                LinearProgressIndicator(
                                    progress = { animatedProgress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                )
                            }
                        }
                    }
                }

                // 4B. Current Rank Promotion Mission
                item(key = "current_rank_mission_header") {
                    Spacer(Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = null,
                            tint = GoldAccent,
                        )
                        Text(
                            text = strings.currentRankMissionTitle,
                            style = MaterialTheme.typography.titleLarge,
                        )
                    }
                }

                if (relevantRankMissions.isEmpty()) {
                    item(key = "detail_max_rank_mission") {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = PureWhite),
                            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.EmojiEvents,
                                    contentDescription = null,
                                    tint = GoldAccent,
                                )
                                Text(
                                    text = "${rankProgress.currentTier.badge} $rankName (${strings.maxRankLabel})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                } else {
                    items(relevantRankMissions, key = { "detail_rank_mission_${it.id}" }) { mission ->
                        val isClaimed = mission.id in claimedRankMissionIds
                        val isUnlocked = !isClaimed && highestReachedIdx >= mission.targetIdx
                        val isActiveNext = !isClaimed && !isUnlocked && mission.targetIdx == currentRankIdx + 1
                        val ptsUnit = if (strings.isVietnamese) "điểm" else "pts"
                        val totalSteps = if (mission.isMajor && mission.toTier.requiredWinStreak > 0L) 3 else 2
                        val statusText = when {
                            isClaimed -> "+${mission.rewardPoints} $ptsUnit • ${strings.claimed}"
                            isUnlocked -> "+${mission.rewardPoints} $ptsUnit • ${strings.rankUpQualifiedBadge}"
                            isActiveNext -> {
                                val stepDetail = when (rankProgress.activeSequentialStep) {
                                    1 -> if (strings.isVietnamese) {
                                        "Bước 1/$totalSteps: Điểm ${rankProgress.points}/${mission.toTier.minPoints}"
                                    } else {
                                        "Step 1/$totalSteps: Points ${rankProgress.points}/${mission.toTier.minPoints}"
                                    }
                                    2 -> if (strings.isVietnamese) {
                                        "Bước 2/$totalSteps: Tỉ lệ thắng ${rankProgress.winRatePercent}%/${mission.toTier.requiredWinRatePercent}%"
                                    } else {
                                        "Step 2/$totalSteps: Win rate ${rankProgress.winRatePercent}%/${mission.toTier.requiredWinRatePercent}%"
                                    }
                                    else -> if (strings.isVietnamese) {
                                        "Bước 3/$totalSteps: Thắng liên tiếp ${rankProgress.winStreak}/${mission.toTier.requiredWinStreak}"
                                    } else {
                                        "Step 3/$totalSteps: Win streak ${rankProgress.winStreak}/${mission.toTier.requiredWinStreak}"
                                    }
                                }
                                "+${mission.rewardPoints} $ptsUnit • $stepDetail"
                            }
                            else -> "+${mission.rewardPoints} $ptsUnit • ${strings.rankUpLockedPrevHint}"
                        }
                        val progressFraction = when {
                            isClaimed || isUnlocked -> 1f
                            isActiveNext -> rankProgress.progress
                            else -> 0f
                        }
                        val animatedProgress by animateFloatAsState(
                            targetValue = progressFraction.coerceIn(0f, 1f),
                            animationSpec = FluidMotion.defaultSpring(reducedMotion),
                            label = "detailRankMission_${mission.id}",
                        )
                        val badgeColor = if (mission.isMajor) GoldAccent else JadePrimary

                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = PureWhite),
                            border = BorderStroke(
                                width = if (isUnlocked) 1.3.dp else 1.dp,
                                color = if (isUnlocked) badgeColor.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = badgeColor.copy(alpha = 0.14f),
                                            ) {
                                                Text(
                                                    text = if (mission.isMajor) strings.majorRankUpBadge else strings.minorRankUpBadge,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = badgeColor,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                )
                                            }
                                            Text(
                                                text = "${mission.fromTier.badge} → ${mission.toTier.badge}",
                                                style = MaterialTheme.typography.labelMedium,
                                            )
                                        }
                                        Text(
                                            text = if (strings.isVietnamese) mission.titleVi() else mission.titleEn(),
                                            style = MaterialTheme.typography.titleMedium,
                                        )
                                        Text(
                                            text = if (strings.isVietnamese) mission.descVi() else mission.descEn(),
                                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
                                            fontWeight = FontWeight.Light,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            text = statusText,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Button(
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onClaimRankMission(mission.id)
                                        },
                                        enabled = isUnlocked,
                                        modifier = Modifier.fluidPressScale(enabled = isUnlocked),
                                    ) {
                                        Text(if (isClaimed) strings.claimed else strings.claim)
                                    }
                                }
                                LinearProgressIndicator(
                                    progress = { animatedProgress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (inspectedPlayer != null) {
        CoPlayerAccountDialog(
            player = inspectedPlayer,
            currentUserId = currentUserId,
            globalConfig = globalConfig,
            friendRequests = friendRequests,
            onSendFriendRequest = onSendFriendRequest,
            onRespondFriendRequest = onRespondFriendRequest,
            onCopyPlayerId = onShowMessage,
            onDismiss = onDismissInspectedPlayer,
        )
    }
}

@Composable
private fun PlayerIdentityAndRankCard(
    displayName: String,
    playerCode: String,
    avatarId: String,
    frameId: String,
    titleBadge: String,
    titleName: String,
    rankName: String,
    rankColor: Color,
    rankProgress: RankProgress,
    reducedMotion: Boolean,
    onShowMessage: (String) -> Unit,
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val nextTier = rankProgress.nextTier
    val nextName = nextTier?.let { if (strings.isVietnamese) it.nameVi else it.nameEn }
    val totalSteps = if (nextTier == null) 0 else if (rankProgress.isNextMajorRank && rankProgress.requiredWinStreak > 0L) 3 else 2
    val metSteps = if (nextTier == null) 0 else {
        var count = 0
        if (rankProgress.meetsPointsForNext) count++
        if (rankProgress.meetsWinRate) count++
        if (rankProgress.isNextMajorRank && rankProgress.requiredWinStreak > 0L && rankProgress.meetsWinStreak) count++
        count
    }
    val animatedRankProgress by animateFloatAsState(
        targetValue = rankProgress.progress.coerceIn(0f, 1f),
        animationSpec = FluidMotion.defaultSpring(reducedMotion),
        label = "detailRankOverall",
    )

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, HairlineSlate),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                rankColor.copy(alpha = 0.14f),
                                JadePrimary.copy(alpha = 0.08f),
                            )
                        )
                    )
                    .padding(16.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    PlayerAvatarBadge(
                        avatarId = avatarId,
                        frameId = frameId,
                        size = 72.dp,
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = rankColor.copy(alpha = 0.18f),
                            ) {
                                Text(
                                    text = "${rankProgress.currentTier.badge} $rankName",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = rankColor,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                            ) {
                                Text(
                                    text = "$titleBadge $titleName",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "${rankProgress.points} ${if (strings.isVietnamese) "điểm tích lũy" else "total points"}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = PureWhite.copy(alpha = 0.85f),
                                modifier = Modifier
                                    .clickable {
                                        val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                                        cm?.setPrimaryClip(android.content.ClipData.newPlainText("player_id", playerCode))
                                        onShowMessage("${strings.copyIdSuccess}: $playerCode")
                                    }
                                    .testTag("player_detail_id_chip"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = "${strings.playerIdLabel}: $playerCode",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = JadePrimary,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Icon(
                                        imageVector = Icons.Filled.ContentCopy,
                                        contentDescription = strings.copyIdSuccess,
                                        tint = JadePrimary,
                                        modifier = Modifier.size(12.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (nextTier != null) {
                            "${rankProgress.currentTier.badge} $rankName → ${nextTier.badge} ${nextName.orEmpty()}"
                        } else {
                            "${rankProgress.currentTier.badge} $rankName (${strings.maxRankLabel})"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    if (totalSteps > 0) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = JadePrimary.copy(alpha = 0.12f),
                        ) {
                            Text(
                                text = "${strings.rankCriteriaProgressLabel}: $metSteps/$totalSteps",
                                style = MaterialTheme.typography.labelSmall,
                                color = JadePrimary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                LinearProgressIndicator(
                    progress = { animatedRankProgress },
                    color = rankColor,
                    trackColor = rankColor.copy(alpha = 0.16f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp)),
                )

                if (nextTier != null) {
                    val step1Icon = if (rankProgress.meetsPointsForNext) "✅" else "⏳"
                    RankConditionRow(
                        icon = step1Icon,
                        label = "1. ${strings.rankReqPoints}",
                        value = "${rankProgress.points} / ${nextTier.minPoints}",
                        fraction = (rankProgress.points.toFloat() / nextTier.minPoints.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f),
                        enabled = true,
                        color = rankColor,
                    )

                    val step2Icon = when {
                        !rankProgress.meetsPointsForNext -> "🔒"
                        rankProgress.meetsWinRate -> "✅"
                        else -> "⏳"
                    }
                    val step2Suffix = if (!rankProgress.meetsPointsForNext) " (${strings.rankSeqWaitPrevStep})" else ""
                    RankConditionRow(
                        icon = step2Icon,
                        label = "2. ${strings.rankReqWinRate} (≥ ${rankProgress.requiredWinRatePercent}%)",
                        value = "${rankProgress.winRatePercent}% / ${rankProgress.requiredWinRatePercent}%$step2Suffix",
                        fraction = if (!rankProgress.meetsPointsForNext) 0f else {
                            (rankProgress.winRatePercent.toFloat() / rankProgress.requiredWinRatePercent.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                        },
                        enabled = rankProgress.meetsPointsForNext,
                        color = rankColor,
                    )

                    if (rankProgress.isNextMajorRank && rankProgress.requiredWinStreak > 0L) {
                        val step3Icon = when {
                            !rankProgress.meetsWinRate -> "🔒"
                            rankProgress.meetsWinStreak -> "✅"
                            else -> "⏳"
                        }
                        val step3Suffix = if (!rankProgress.meetsWinRate) " (${strings.rankSeqWaitPrevStep})" else ""
                        RankConditionRow(
                            icon = step3Icon,
                            label = "3. ${strings.rankReqStreak} (≥ ${rankProgress.requiredWinStreak})",
                            value = "${rankProgress.winStreak} / ${rankProgress.requiredWinStreak}$step3Suffix",
                            fraction = if (!rankProgress.meetsWinRate) 0f else {
                                (rankProgress.winStreak.toFloat() / rankProgress.requiredWinStreak.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
                            },
                            enabled = rankProgress.meetsWinRate,
                            color = rankColor,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RankConditionRow(
    icon: String,
    label: String,
    value: String,
    fraction: Float,
    enabled: Boolean,
    color: Color,
) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "$icon $label",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        LinearProgressIndicator(
            progress = { fraction },
            color = if (enabled) color else MaterialTheme.colorScheme.outlineVariant,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp)),
        )
    }
}

@Composable
private fun WinRateChartCard(
    wins: Long,
    totalMatches: Long,
    winStreak: Long,
    winRatePercent: Int,
    accountLogs: List<MatchLog>,
    reducedMotion: Boolean,
) {
    val strings = LocalAppStrings.current
    val losses = (totalMatches - wins).coerceAtLeast(0L)
    val winFraction = if (totalMatches > 0L) (wins.toFloat() / totalMatches.toFloat()).coerceIn(0f, 1f) else 0f
    val animatedWinFraction by animateFloatAsState(
        targetValue = winFraction,
        animationSpec = FluidMotion.defaultSpring(reducedMotion),
        label = "winRateDonut",
    )

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, HairlineSlate),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.PieChart,
                    contentDescription = null,
                    tint = JadePrimary,
                )
                Text(
                    text = strings.winRateChartTitle,
                    style = MaterialTheme.typography.titleLarge,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Box(
                    modifier = Modifier.size(126.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val trackColor = MaterialTheme.colorScheme.surfaceVariant
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = 16.dp.toPx()
                        val diameter = size.minDimension - strokeWidth
                        val topLeft = Offset(
                            (size.width - diameter) / 2f,
                            (size.height - diameter) / 2f,
                        )
                        val arcSize = Size(diameter, diameter)

                        if (totalMatches <= 0L) {
                            drawArc(
                                color = trackColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
                            )
                        } else {
                            val winSweep = animatedWinFraction * 360f
                            val lossSweep = (360f - winSweep).coerceAtLeast(0f)
                            val gap = if (wins > 0L && losses > 0L) 3f else 0f

                            if (winSweep > gap) {
                                drawArc(
                                    color = JadePrimary,
                                    startAngle = -90f + gap / 2f,
                                    sweepAngle = (winSweep - gap).coerceAtLeast(1f),
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
                                )
                            }
                            if (lossSweep > gap) {
                                drawArc(
                                    color = LacquerCrimson.copy(alpha = 0.85f),
                                    startAngle = -90f + winSweep + gap / 2f,
                                    sweepAngle = (lossSweep - gap).coerceAtLeast(1f),
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
                                )
                            }
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$winRatePercent%",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (totalMatches > 0L) JadePrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = strings.rankReqWinRate,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ChartLegendStatRow(
                        dotColor = MaterialTheme.colorScheme.primary,
                        label = strings.totalMatchesStat,
                        value = "$totalMatches",
                    )
                    ChartLegendStatRow(
                        dotColor = JadePrimary,
                        label = strings.winsStat,
                        value = "$wins",
                    )
                    ChartLegendStatRow(
                        dotColor = LacquerCrimson.copy(alpha = 0.85f),
                        label = strings.lossesStat,
                        value = "$losses",
                    )
                    ChartLegendStatRow(
                        dotColor = GoldAccent,
                        label = strings.winStreakStat,
                        value = "$winStreak",
                    )
                }
            }

            if (totalMatches <= 0L) {
                Text(
                    text = strings.noChartDataHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else if (accountLogs.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Text(
                    text = strings.winRateByGameTitle,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                val groupedByGame = remember(accountLogs) {
                    accountLogs.groupBy { VietnameseGameType.fromCode(it.gameType) }
                        .entries
                        .sortedByDescending { it.value.size }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    groupedByGame.forEach { (gameType, logs) ->
                        val gWins = logs.count { it.won }
                        val gRate = ((gWins * 100f) / logs.size.coerceAtLeast(1)).toInt()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = if (strings.isVietnamese) gameType.titleVi else gameType.titleEn,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.width(108.dp),
                            )
                            LinearProgressIndicator(
                                progress = { gRate / 100f },
                                color = JadePrimary,
                                trackColor = LacquerCrimson.copy(alpha = 0.2f),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                            )
                            Text(
                                text = "$gRate% ($gWins/${logs.size})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.End,
                                modifier = Modifier.width(64.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartLegendStatRow(
    dotColor: Color,
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PersonalMatchHistoryTable(
    matchLogsState: UiState<List<MatchLog>>,
    accountLogs: List<MatchLog>,
    dateFmt: SimpleDateFormat,
    onSelectCoPlayer: (uid: String, name: String) -> Unit,
) {
    val strings = LocalAppStrings.current

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, HairlineSlate),
        modifier = Modifier.fillMaxWidth(),
    ) {
        when (matchLogsState) {
            is UiState.Loading -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }

            is UiState.Error -> Text(
                text = matchLogsState.message,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(16.dp),
            )

            is UiState.Success -> {
                if (accountLogs.isEmpty()) {
                    Text(
                        text = strings.emptyMatchLogs,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(18.dp),
                    )
                } else {
                    val displayedLogs = remember(accountLogs) { accountLogs.take(15) }
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Table Header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = strings.tableColGame,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1.25f),
                            )
                            Text(
                                text = strings.tableColResult,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(0.7f),
                            )
                            Text(
                                text = strings.tableColPoints,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(0.6f),
                            )
                            Text(
                                text = strings.tableColTime,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(0.9f),
                            )
                        }
                        HorizontalDivider(color = HairlineSlate)

                        displayedLogs.forEachIndexed { idx, log ->
                            val game = VietnameseGameType.fromCode(log.gameType)
                            val timeStr = log.createdAt?.toDate()?.let { dateFmt.format(it) } ?: "--"
                            val ptsStr = if (log.pointsDelta > 0) "+${log.pointsDelta}" else "${log.pointsDelta}"
                            val coPlayers = log.opponentNames.mapIndexedNotNull { oppIdx, rawName ->
                                val cleanName = rawName.trim()
                                val uid = log.opponentUids.getOrNull(oppIdx)?.trim().orEmpty()
                                val isBotName = cleanName.startsWith("Máy ", ignoreCase = true) ||
                                    cleanName.equals("Máy", ignoreCase = true) ||
                                    cleanName in setOf("Minh Máy", "Lan Máy", "Hùng Máy")
                                if (cleanName.isBlank() || uid.startsWith("bot_", ignoreCase = true) || isBotName) null
                                else uid to cleanName
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (idx % 2 == 1) SoftSnowSurface.copy(alpha = 0.55f) else PureWhite)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1.25f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Text(
                                        text = if (strings.isVietnamese) game.titleVi else game.titleEn,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (coPlayers.isNotEmpty()) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            Text(
                                                text = "vs",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.align(Alignment.CenterVertically),
                                            )
                                            coPlayers.forEach { (oppUid, oppName) ->
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = JadePrimary.copy(alpha = 0.1f),
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .clickable { onSelectCoPlayer(oppUid, oppName) }
                                                        .testTag("history_coplayer_${oppUid.ifBlank { oppName }}"),
                                                ) {
                                                    Text(
                                                        text = oppName,
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontSize = 10.5.sp,
                                                            textDecoration = TextDecoration.Underline,
                                                        ),
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = JadePrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                Box(
                                    modifier = Modifier.weight(0.7f),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (log.won) JadePrimary.copy(alpha = 0.14f) else LacquerCrimson.copy(alpha = 0.12f),
                                    ) {
                                        Text(
                                            text = if (log.won) strings.resultWinBadge else strings.resultLossBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (log.won) JadePrimary else LacquerCrimson,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = ptsStr,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (log.won) JadePrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(0.6f),
                                )
                                Text(
                                    text = timeStr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.End,
                                    maxLines = 1,
                                    modifier = Modifier.weight(0.9f),
                                )
                            }
                            if (idx < displayedLogs.lastIndex) {
                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

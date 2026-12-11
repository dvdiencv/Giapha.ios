package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.i18n.LocalAppStrings
import com.example.model.GameCatalog
import com.example.model.GlobalGameConfig
import com.example.model.MissionLog
import com.example.model.PublicProfile
import com.example.model.UserAccount
import com.example.ui.components.FluidMotion
import com.example.ui.components.FluidSegmentedControl
import com.example.ui.components.LocalReducedMotion
import com.example.ui.components.fluidPressScale
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.JadePrimary
import com.example.ui.theme.PureWhite
import com.example.ui.viewmodel.UiState
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RewardsEventsScreen(
    userAccount: UserAccount?,
    publicProfile: PublicProfile? = null,
    globalConfig: GlobalGameConfig = GlobalGameConfig(),
    missionLogsState: UiState<List<MissionLog>>,
    onCheckDailyReset: () -> Unit,
    onClaimDailyCheckIn: () -> Unit,
    onClaimMission: (String, Long) -> Unit,
    onClaimRankMission: (String) -> Unit = {},
    onClaimEvent: (String, Long) -> Unit,
) {
    val strings = LocalAppStrings.current
    val haptics = LocalHapticFeedback.current
    val reducedMotion = LocalReducedMotion.current
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var todayKey by remember { mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())) }

    LaunchedEffect(Unit) {
        onCheckDailyReset()
        while (true) {
            delay(30_000L)
            val nowKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            if (nowKey != todayKey) {
                todayKey = nowKey
                onCheckDailyReset()
            }
        }
    }

    val checkInClaimed = userAccount?.lastDailyClaimDate == todayKey
    val sameDayMissions = userAccount?.dailyMissionsDate == todayKey
    val gamesToday = if (sameDayMissions) userAccount.dailyGamesPlayed.toInt() else 0
    val winsToday = if (sameDayMissions) userAccount.dailyWins.toInt() else 0
    val chatsToday = if (sameDayMissions) userAccount.dailyChatsSent.toInt() else 0
    val claimedMissions = if (sameDayMissions) userAccount.claimedMissionIds else emptyList()
    val claimedEvents = userAccount?.claimedEventIds ?: emptyList()
    val activeMissions = remember(claimedMissions, globalConfig) {
        GameCatalog.effectiveMissions(globalConfig).filterNot { it.id in claimedMissions }
    }
    val events = remember(todayKey, claimedEvents) {
        GameCatalog.currentHolidayEvents().filter { it.active && it.id !in claimedEvents }
    }

    val rankProgress = remember(publicProfile, globalConfig) {
        GameCatalog.rankProgressFor(
            points = publicProfile?.points ?: 0L,
            wins = publicProfile?.wins ?: 0L,
            totalMatches = publicProfile?.totalMatches ?: 0L,
            winStreak = publicProfile?.winStreak ?: 0L,
            config = globalConfig,
        )
    }
    val activeRanks = remember(globalConfig) { GameCatalog.effectiveRanks(globalConfig) }
    val currentRankIdx = remember(rankProgress, activeRanks) {
        activeRanks.indexOfFirst { it.id == rankProgress.currentTier.id }.coerceAtLeast(0)
    }
    val rankMissions = remember(globalConfig) { GameCatalog.rankUpMissions(globalConfig) }
    val claimedRankMissionIds = userAccount?.claimedRankMissionIds ?: emptyList()
    val highestReachedIdx = maxOf((userAccount?.trackedRankIdx ?: 0L).toInt(), currentRankIdx)

    Column(modifier = Modifier.fillMaxSize()) {
        FluidSegmentedControl(
            options = listOf(strings.missionsAndEventsTab, strings.missionHistoryTab),
            selectedIndex = selectedTab,
            onSelect = { selectedTab = it },
            testTagPrefix = "rewards_tab",
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        )

        if (selectedTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 110.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Daily Missions Header with Date & Reset Indicator
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(strings.dailyMissions, style = MaterialTheme.typography.titleLarge)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = JadePrimary.copy(alpha = 0.12f),
                        ) {
                            Text(
                                text = "${formatShortDate(todayKey)} • ${strings.dailyResetHint}",
                                style = MaterialTheme.typography.labelSmall,
                                color = JadePrimary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                // Daily Check-in Card (hidden once claimed & moved to Mission History)
                if (!checkInClaimed) {
                    item(key = "daily_checkin_card") {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = PureWhite),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp).fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CardGiftcard,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(strings.dailyCheckIn, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = strings.dailyCheckInDesc,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontSize = 12.sp,
                                                lineHeight = 16.sp,
                                            ),
                                            fontWeight = FontWeight.Light,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Spacer(Modifier.width(10.dp))
                                Button(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onClaimDailyCheckIn()
                                    },
                                    modifier = Modifier
                                        .fluidPressScale()
                                        .testTag("claim_daily_checkin_button"),
                                ) {
                                    Text(strings.claim)
                                }
                            }
                        }
                    }
                }

                if (checkInClaimed && activeMissions.isEmpty()) {
                    item(key = "all_missions_claimed") {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = PureWhite),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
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
                    items(activeMissions, key = { it.id }) { mission ->
                        val currentProgress = when (mission.metric) {
                            "wins" -> winsToday
                            "chats" -> chatsToday
                            else -> gamesToday
                        }.coerceAtMost(mission.target)
                        val completed = currentProgress >= mission.target
                        val animatedProgress by animateFloatAsState(
                            targetValue = currentProgress.toFloat() / mission.target.toFloat(),
                            animationSpec = FluidMotion.defaultSpring(reducedMotion),
                            label = "missionProgress",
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
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontSize = 12.sp,
                                                lineHeight = 16.sp,
                                            ),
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
                                        modifier = Modifier
                                            .fluidPressScale(enabled = completed)
                                            .testTag("claim_mission_${mission.id}"),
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

                // Rank Promotion Missions Section
                item(key = "rank_promotion_header") {
                    Spacer(Modifier.height(4.dp))
                    val curRankName = if (strings.isVietnamese) {
                        rankProgress.currentTier.nameVi
                    } else {
                        rankProgress.currentTier.nameEn
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = GoldAccent)
                            Text(strings.rankPromotionMissions, style = MaterialTheme.typography.titleLarge)
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = GameCatalog.colorFromHex(rankProgress.currentTier.colorHex).copy(alpha = 0.14f),
                        ) {
                            Text(
                                text = "${rankProgress.currentTier.badge} $curRankName",
                                style = MaterialTheme.typography.labelSmall,
                                color = GameCatalog.colorFromHex(rankProgress.currentTier.colorHex),
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                items(rankMissions, key = { it.id }) { mission ->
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
                    SpecificRankUpMissionCard(
                        missionId = mission.id,
                        badgeText = if (mission.isMajor) strings.majorRankUpBadge else strings.minorRankUpBadge,
                        badgeColor = if (mission.isMajor) GoldAccent else JadePrimary,
                        tierArrow = "${mission.fromTier.badge} → ${mission.toTier.badge}",
                        title = if (strings.isVietnamese) mission.titleVi() else mission.titleEn(),
                        completionHint = if (strings.isVietnamese) mission.descVi() else mission.descEn(),
                        statusText = statusText,
                        isClaimed = isClaimed,
                        canClaim = isUnlocked,
                        progressFraction = progressFraction,
                        reducedMotion = reducedMotion,
                        onClaim = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onClaimRankMission(mission.id)
                        },
                    )
                }

                // Seasonal & Holiday Events (only shown when active for current date)
                if (events.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Filled.Celebration, contentDescription = null, tint = GoldAccent)
                            Text(strings.holidayEvents, style = MaterialTheme.typography.titleLarge)
                        }
                    }

                    items(events, key = { it.id }) { event ->
                    val claimed = event.id in claimedEvents
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = PureWhite),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (strings.isVietnamese) event.titleVi else event.titleEn,
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f),
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (event.active) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                ) {
                                    Text(
                                        text = "+${event.rewardPoints}",
                                        style = MaterialTheme.typography.labelLarge,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            Text(
                                text = if (strings.isVietnamese) event.descVi else event.descEn,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (strings.isVietnamese) event.dateLabelVi else event.dateLabelEn,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Button(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onClaimEvent(event.id, event.rewardPoints)
                                    },
                                    enabled = event.active && !claimed,
                                    modifier = Modifier
                                        .fluidPressScale(enabled = event.active && !claimed)
                                        .testTag("claim_event_${event.id}"),
                                ) {
                                    Text(if (claimed) strings.claimed else strings.claim)
                                }
                            }
                        }
                    }
                }
                }
            }
        } else {
            MissionHistoryTabContent(
                missionLogsState = missionLogsState,
                todayKey = todayKey,
            )
        }
    }
}

@Composable
private fun MissionHistoryTabContent(
    missionLogsState: UiState<List<MissionLog>>,
    todayKey: String,
) {
    val strings = LocalAppStrings.current
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    when (missionLogsState) {
        is UiState.Loading -> Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            CircularProgressIndicator()
        }

        is UiState.Error -> Text(
            text = missionLogsState.message,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(16.dp),
        )

        is UiState.Success -> {
            val logs = remember(missionLogsState.data) {
                missionLogsState.data.sortedWith(
                    compareByDescending<MissionLog> { it.dateKey }
                        .thenByDescending { it.createdAt?.seconds ?: 0L }
                )
            }
            val grouped = remember(logs) { logs.groupBy { it.dateKey } }
            val totalEarned = remember(logs) { logs.filter { it.claimed }.sumOf { it.rewardPoints } }
            val activeDays = remember(grouped) { grouped.keys.size }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 110.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = PureWhite),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.History,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = strings.missionHistorySummaryTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                SummaryStatChip(
                                    value = "${logs.size}",
                                    label = strings.missionsCompletedLabel,
                                    modifier = Modifier.weight(1f),
                                )
                                SummaryStatChip(
                                    value = "+$totalEarned",
                                    label = if (strings.isVietnamese) "điểm" else "pts",
                                    modifier = Modifier.weight(1f),
                                )
                                SummaryStatChip(
                                    value = "$activeDays",
                                    label = strings.activeDaysLabel,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                if (logs.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = PureWhite),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.History,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(34.dp),
                                )
                                Text(
                                    text = strings.emptyMissionHistory,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                } else {
                    grouped.forEach { (dateKey, dayLogs) ->
                        item(key = "header_$dateKey") {
                            val dateDisplay = formatFullDate(dateKey)
                            val label = if (dateKey == todayKey) {
                                "${if (strings.isVietnamese) "Hôm nay" else "Today"} • $dateDisplay"
                            } else {
                                dateDisplay
                            }
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (dateKey == todayKey) JadePrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }

                        items(dayLogs, key = { it.id.ifBlank { "${it.dateKey}_${it.missionId}" } }) { log ->
                            val timeStr = log.createdAt?.toDate()?.let { timeFmt.format(it) }
                            val icon = when {
                                log.missionId == "daily_checkin" -> Icons.Filled.CardGiftcard
                                log.missionId.startsWith("rank_up_") -> Icons.Filled.EmojiEvents
                                log.claimed -> Icons.Filled.CheckCircle
                                else -> Icons.Filled.Schedule
                            }
                            val tint = when {
                                log.missionId.startsWith("rank_up_") -> GoldAccent
                                log.claimed -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = PureWhite),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp).fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = tint,
                                            modifier = Modifier.size(22.dp),
                                        )
                                        Column {
                                            Text(
                                                text = if (strings.isVietnamese) log.titleVi else log.titleEn,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                            val meta = buildString {
                                                append("${log.progress}/${log.target}")
                                                if (!timeStr.isNullOrBlank()) {
                                                    append(" • $timeStr")
                                                }
                                            }
                                            Text(
                                                text = meta,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (log.claimed) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        },
                                    ) {
                                        Text(
                                            text = if (log.claimed) {
                                                "+${log.rewardPoints} ${if (strings.isVietnamese) "điểm" else "pts"}"
                                            } else {
                                                strings.unclaimedExpiredLabel
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (log.claimed) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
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
}

@Composable
private fun SummaryStatChip(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SpecificRankUpMissionCard(
    missionId: String,
    badgeText: String,
    badgeColor: androidx.compose.ui.graphics.Color,
    tierArrow: String,
    title: String,
    completionHint: String,
    statusText: String,
    isClaimed: Boolean,
    canClaim: Boolean,
    progressFraction: Float,
    reducedMotion: Boolean,
    onClaim: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val animatedProgress by animateFloatAsState(
        targetValue = progressFraction.coerceIn(0f, 1f),
        animationSpec = FluidMotion.defaultSpring(reducedMotion),
        label = "rankUpProgress_$missionId",
    )

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(
            width = if (canClaim) 1.3.dp else 1.dp,
            color = if (canClaim) badgeColor.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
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
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = badgeColor,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                        Text(
                            text = tierArrow,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = completionHint,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                        ),
                        fontWeight = FontWeight.Light,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isClaimed) JadePrimary else MaterialTheme.colorScheme.primary,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = onClaim,
                    enabled = canClaim,
                    modifier = Modifier
                        .fluidPressScale(enabled = canClaim)
                        .testTag("claim_rank_mission_$missionId"),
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

private fun formatShortDate(dateKey: String): String {
    val parts = dateKey.split("-")
    return if (parts.size == 3) "${parts[2]}/${parts[1]}" else dateKey
}

private fun formatFullDate(dateKey: String): String {
    val parts = dateKey.split("-")
    return if (parts.size == 3) "${parts[2]}/${parts[1]}/${parts[0]}" else dateKey
}

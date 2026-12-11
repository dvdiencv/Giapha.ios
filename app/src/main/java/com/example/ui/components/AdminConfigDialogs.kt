package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddTask
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.i18n.LocalAppStrings
import com.example.model.GameCatalog
import com.example.model.GlobalGameConfig
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.HairlineSlate
import com.example.ui.theme.PureWhite
import com.example.ui.viewmodel.AdminGateUiState

@Composable
fun AdminPasswordDialog(
    gateState: AdminGateUiState,
    onVerify: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = PureWhite,
            border = BorderStroke(1.dp, HairlineSlate),
            shadowElevation = 10.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                    Column {
                        Text(
                            text = strings.adminPasswordTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = strings.adminPasswordDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                OutlinedTextField(
                    value = password,
                    onValueChange = { s -> password = s.filter { it.isDigit() }.take(12) },
                    label = { Text(strings.adminPasswordHint) },
                    singleLine = true,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = null,
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_password_input"),
                )

                val err = gateState.errorMessage
                if (!err.isNullOrBlank()) {
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(strings.cancel)
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onVerify(password) },
                        enabled = password.isNotBlank(),
                        modifier = Modifier.testTag("admin_unlock_button"),
                    ) {
                        Text(strings.adminUnlock)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminGameConfigDialog(
    globalConfig: GlobalGameConfig,
    onAddMission: (
        titleVi: String,
        titleEn: String,
        metric: String,
        target: Int,
        rewardPoints: Long,
        difficultyTier: Int,
    ) -> Unit,
    onDeleteMission: (String) -> Unit,
    onSaveRankConditions: (
        minWinRatePercent: Int,
        minWinStreak: Long,
        rankMinPoints: Map<String, Long>,
    ) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    var selectedTab by remember { mutableIntStateOf(0) }

    // Mission creator state
    var titleVi by remember { mutableStateOf("") }
    var titleEn by remember { mutableStateOf("") }
    var metric by remember { mutableStateOf("games") }
    var targetText by remember { mutableStateOf("3") }
    var rewardText by remember { mutableStateOf("50") }
    var difficultyTier by remember { mutableIntStateOf(2) }

    // Rank condition editor state
    var winRateText by remember(globalConfig.minWinRatePercent) {
        mutableStateOf(globalConfig.minWinRatePercent.toString())
    }
    var winStreakText by remember(globalConfig.minWinStreak) {
        mutableStateOf(globalConfig.minWinStreak.toString())
    }
    val rankPointsInputs = remember(globalConfig) {
        mutableStateMapOf<String, String>().apply {
            GameCatalog.effectiveRanks(globalConfig).drop(1).forEach { tier ->
                put(tier.id, tier.minPoints.toString())
            }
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
                .fillMaxWidth(0.94f)
                .heightIn(max = 640.dp),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = strings.adminPanelTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    TextButton(onClick = onDismiss) {
                        Text(strings.close)
                    }
                }

                FluidSegmentedControl(
                    options = listOf(strings.adminMissionsTab, strings.adminRankTab),
                    selectedIndex = selectedTab,
                    onSelect = { selectedTab = it },
                    testTagPrefix = "admin_config_tab",
                )

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (selectedTab == 0) {
                        OutlinedTextField(
                            value = titleVi,
                            onValueChange = { titleVi = it },
                            label = { Text(strings.adminMissionTitleViHint) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_mission_title_vi"),
                        )
                        OutlinedTextField(
                            value = titleEn,
                            onValueChange = { titleEn = it },
                            label = { Text(strings.adminMissionTitleEnHint) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Text(
                            text = strings.adminMissionMetricLabel,
                            style = MaterialTheme.typography.titleSmall,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listOf(
                                "games" to strings.adminMetricGames,
                                "wins" to strings.adminMetricWins,
                                "chats" to strings.adminMetricChats,
                            ).forEach { (code, label) ->
                                FilterChip(
                                    selected = metric == code,
                                    onClick = { metric = code },
                                    label = { Text(label) },
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedTextField(
                                value = targetText,
                                onValueChange = { s -> targetText = s.filter { it.isDigit() }.take(4) },
                                label = { Text(strings.adminMissionTargetHint) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = rewardText,
                                onValueChange = { s -> rewardText = s.filter { it.isDigit() }.take(4) },
                                label = { Text(strings.adminMissionRewardHint) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        Text(
                            text = strings.adminDifficultyLabel,
                            style = MaterialTheme.typography.titleSmall,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listOf(
                                1 to (if (strings.isVietnamese) "Dễ" else "Easy"),
                                2 to (if (strings.isVietnamese) "Trung bình" else "Medium"),
                                3 to (if (strings.isVietnamese) "Khó" else "Hard"),
                                4 to (if (strings.isVietnamese) "Thử thách" else "Challenge"),
                            ).forEach { (tier, label) ->
                                FilterChip(
                                    selected = difficultyTier == tier,
                                    onClick = { difficultyTier = tier },
                                    label = { Text(label) },
                                )
                            }
                        }

                        Button(
                            onClick = {
                                val tgt = targetText.toIntOrNull()?.coerceIn(1, 1000) ?: 1
                                val rew = rewardText.toLongOrNull()?.coerceIn(1L, 1000L) ?: 25L
                                onAddMission(titleVi, titleEn, metric, tgt, rew, difficultyTier)
                                titleVi = ""
                                titleEn = ""
                            },
                            enabled = titleVi.isNotBlank(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_add_mission_button"),
                        ) {
                            Icon(Icons.Filled.AddTask, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.adminAddMissionBtn)
                        }

                        HorizontalDivider()

                        Text(
                            text = strings.adminCustomMissionsHeader,
                            style = MaterialTheme.typography.titleSmall,
                        )
                        val customList = globalConfig.parsedCustomMissions()
                        if (customList.isEmpty()) {
                            Text(
                                text = strings.adminNoCustomMissions,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            customList.forEach { m ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (strings.isVietnamese) m.titleVi else m.titleEn,
                                                style = MaterialTheme.typography.titleSmall,
                                            )
                                            Text(
                                                text = "${m.metric} • ${m.target} • +${m.rewardPoints}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = GoldAccent,
                                            )
                                        }
                                        IconButton(onClick = { onDeleteMission(m.id) }) {
                                            Icon(
                                                imageVector = Icons.Filled.DeleteOutline,
                                                contentDescription = strings.deleteRoom,
                                                tint = MaterialTheme.colorScheme.error,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = winRateText,
                            onValueChange = { s -> winRateText = s.filter { it.isDigit() }.take(3) },
                            label = { Text(strings.adminMinWinRateHint) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_min_win_rate_input"),
                        )
                        OutlinedTextField(
                            value = winStreakText,
                            onValueChange = { s -> winStreakText = s.filter { it.isDigit() }.take(2) },
                            label = { Text(strings.adminMinWinStreakHint) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_min_win_streak_input"),
                        )

                        Text(
                            text = strings.adminRankThresholdsHeader,
                            style = MaterialTheme.typography.titleSmall,
                        )
                        GameCatalog.ranks.drop(1).forEach { tier ->
                            val label = if (strings.isVietnamese) tier.nameVi else tier.nameEn
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = "${tier.badge} $label",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = rankPointsInputs[tier.id] ?: tier.minPoints.toString(),
                                    onValueChange = { s ->
                                        rankPointsInputs[tier.id] = s.filter { it.isDigit() }.take(8)
                                    },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.width(124.dp),
                                )
                            }
                        }
                    }
                }

                if (selectedTab == 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                winRateText = "50"
                                winStreakText = "5"
                                GameCatalog.ranks.drop(1).forEach { tier ->
                                    rankPointsInputs[tier.id] = tier.minPoints.toString()
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(strings.adminResetDefaultsBtn)
                        }
                        Button(
                            onClick = {
                                val rate = winRateText.toIntOrNull()?.coerceIn(0, 100) ?: 50
                                val streak = winStreakText.toLongOrNull()?.coerceIn(0L, 50L) ?: 5L
                                val map = GameCatalog.ranks.drop(1).associate { tier ->
                                    val parsed = rankPointsInputs[tier.id]?.toLongOrNull()?.coerceAtLeast(0L)
                                        ?: tier.minPoints
                                    tier.id to parsed
                                }
                                onSaveRankConditions(rate, streak, map)
                                onDismiss()
                            },
                            modifier = Modifier
                                .weight(1.3f)
                                .testTag("admin_save_rank_button"),
                        ) {
                            Text(strings.adminSaveRankBtn)
                        }
                    }
                }
            }
        }
    }
}

package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.example.model.OpponentRecord
import com.example.model.PublicProfile
import com.example.ui.components.FluidSegmentedControl
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.components.fluidPressScale
import com.example.ui.theme.HairlineSlate
import com.example.ui.theme.JadePrimary
import com.example.ui.theme.LacquerCrimson
import com.example.ui.theme.MintSecondary
import com.example.ui.theme.PureWhite
import com.example.ui.viewmodel.UiState

@Composable
fun FriendsScreen(
    currentUserId: String,
    globalConfig: GlobalGameConfig,
    friendRequestsState: UiState<List<FriendRequestRecord>>,
    leaderboardState: UiState<List<PublicProfile>>,
    opponentsState: UiState<List<OpponentRecord>>,
    directSearchedPlayer: PublicProfile? = null,
    onLookupPlayerById: (String) -> Unit = {},
    onSendFriendRequest: (PublicProfile) -> Unit,
    onRespondFriendRequest: (FriendRequestRecord, Boolean) -> Unit,
    onRemoveFriendOrCancel: (String) -> Unit,
) {
    val strings = LocalAppStrings.current
    val haptics = LocalHapticFeedback.current
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }

    val allRequests = (friendRequestsState as? UiState.Success)?.data ?: emptyList()
    val confirmedFriends = remember(allRequests) {
        allRequests.filter { it.status == "accepted" }
    }
    val incomingPending = remember(allRequests, currentUserId) {
        allRequests.filter { it.status == "pending" && it.toUid == currentUserId }
    }
    val requestsByPartnerUid = remember(allRequests, currentUserId) {
        allRequests.associateBy { it.partnerUid(currentUserId) }
    }

    val publicPlayers = (leaderboardState as? UiState.Success)?.data ?: emptyList()
    val pastOpponents = (opponentsState as? UiState.Success)?.data ?: emptyList()
    val profilesByUid = remember(publicPlayers) {
        publicPlayers.associateBy { it.userId }
    }

    val searchablePlayers = remember(publicPlayers, pastOpponents, directSearchedPlayer, currentUserId, searchQuery) {
        val q = searchQuery.trim()
        val qCode = q.removePrefix("#")
        val combined = LinkedHashMap<String, PublicProfile>()
        publicPlayers.forEach { p ->
            if (p.userId.isNotBlank() && p.userId != currentUserId && !p.userId.startsWith("bot_", ignoreCase = true)) {
                combined[p.userId] = p
            }
        }
        pastOpponents.forEach { opp ->
            val uid = opp.opponentUid.ifBlank { opp.id }
            val name = opp.displayName.trim()
            val isBot = uid.startsWith("bot_", ignoreCase = true) ||
                name.startsWith("Máy ", ignoreCase = true) ||
                name in setOf("Minh Máy", "Lan Máy", "Hùng Máy", "Máy")
            if (uid.isNotBlank() && uid != currentUserId && !isBot && !combined.containsKey(uid)) {
                combined[uid] = PublicProfile(
                    userId = uid,
                    displayName = opp.displayName,
                    avatarId = opp.avatarId,
                    titleId = opp.titleId,
                )
            }
        }
        if (directSearchedPlayer != null &&
            directSearchedPlayer.userId.isNotBlank() &&
            directSearchedPlayer.userId != currentUserId &&
            !combined.containsKey(directSearchedPlayer.userId)
        ) {
            combined[directSearchedPlayer.userId] = directSearchedPlayer
        }
        combined.values
            .filter {
                q.isEmpty() ||
                    it.displayName.contains(q, ignoreCase = true) ||
                    it.playerCode().contains(qCode, ignoreCase = true) ||
                    it.userId.equals(qCode, ignoreCase = true)
            }
            .sortedBy { it.displayName.lowercase() }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        FluidSegmentedControl(
            options = listOf(
                "${strings.confirmedFriendsTab} (${confirmedFriends.size})",
                strings.findFriendsTab,
            ),
            selectedIndex = selectedTab,
            onSelect = { selectedTab = it },
            testTagPrefix = "friends_tab",
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        )

        if (selectedTab == 0) {
            if (friendRequestsState is UiState.Loading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 110.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (incomingPending.isNotEmpty()) {
                        items(incomingPending, key = { "pending_${it.id}" }) { req ->
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = PureWhite),
                                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        PlayerAvatarBadge(avatarId = req.fromAvatarId, size = 42.dp)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = req.fromName,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = strings.notifFriendInviteDesc,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        IconButton(
                                            onClick = { onRespondFriendRequest(req, false) },
                                            modifier = Modifier.fluidPressScale().testTag("decline_friend_inline_${req.id}"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Close,
                                                contentDescription = strings.declineBtn,
                                                tint = LacquerCrimson,
                                            )
                                        }
                                        Button(
                                            onClick = {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onRespondFriendRequest(req, true)
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 48.dp)
                                                .fluidPressScale()
                                                .testTag("confirm_friend_inline_${req.id}"),
                                        ) {
                                            Text(strings.confirmBtn)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (confirmedFriends.isEmpty()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = PureWhite),
                                border = BorderStroke(1.dp, HairlineSlate),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Group,
                                        contentDescription = null,
                                        tint = JadePrimary,
                                        modifier = Modifier.size(36.dp),
                                    )
                                    Text(
                                        text = strings.emptyConfirmedFriends,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Button(
                                        onClick = { selectedTab = 1 },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                    ) {
                                        Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(strings.findFriendsTab)
                                    }
                                }
                            }
                        }
                    } else {
                        items(confirmedFriends, key = { it.id }) { req ->
                            val partnerUid = req.partnerUid(currentUserId)
                            val liveProfile = profilesByUid[partnerUid]
                            val name = liveProfile?.displayName ?: req.partnerName(currentUserId)
                            val avatarId = liveProfile?.avatarId ?: req.partnerAvatarId(currentUserId)
                            val titleDef = GameCatalog.titleById(liveProfile?.titleId ?: req.partnerTitleId(currentUserId))
                            val rankProgress = liveProfile?.let {
                                GameCatalog.rankProgressFor(it.points, it.wins, it.totalMatches, it.winStreak, globalConfig)
                            }

                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = PureWhite),
                                border = BorderStroke(1.dp, HairlineSlate),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        PlayerAvatarBadge(
                                            avatarId = avatarId,
                                            frameId = liveProfile?.frameId ?: "jade_classic",
                                            size = 44.dp,
                                        )
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = name,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            val subtitle = if (rankProgress != null) {
                                                val rName = if (strings.isVietnamese) rankProgress.currentTier.nameVi else rankProgress.currentTier.nameEn
                                                "${rankProgress.currentTier.badge} $rName • ${liveProfile.points} ${if (strings.isVietnamese) "điểm" else "pts"}"
                                            } else {
                                                if (strings.isVietnamese) titleDef.nameVi else titleDef.nameEn
                                            }
                                            Text(
                                                text = subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = "${strings.playerIdLabel}: ${PublicProfile.playerCodeFor(partnerUid)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { onRemoveFriendOrCancel(req.id) },
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .fluidPressScale()
                                            .testTag("remove_friend_${partnerUid}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.PersonRemove,
                                            contentDescription = strings.removeFriendBtn,
                                            tint = LacquerCrimson,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = strings.removeFriendBtn,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = LacquerCrimson,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = {
                        searchQuery = it
                        onLookupPlayerById(it)
                    },
                    label = { Text(strings.searchPlayersHint) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = {
                                searchQuery = ""
                                onLookupPlayerById("")
                            }) {
                                Icon(Icons.Filled.Close, contentDescription = strings.cancel)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("friends_search_input"),
                )

                when {
                    leaderboardState is UiState.Loading -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    searchablePlayers.isEmpty() -> {
                        Box(
                            modifier = Modifier.fillMaxSize().padding(24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = strings.emptyFindFriends,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 110.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(searchablePlayers, key = { it.userId }) { player ->
                                val req = requestsByPartnerUid[player.userId]
                                val title = GameCatalog.titleById(player.titleId)
                                val rankProgress = GameCatalog.rankProgressFor(
                                    points = player.points,
                                    wins = player.wins,
                                    totalMatches = player.totalMatches,
                                    winStreak = player.winStreak,
                                    config = globalConfig,
                                )
                                val rankName = if (strings.isVietnamese) rankProgress.currentTier.nameVi else rankProgress.currentTier.nameEn

                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                                    border = BorderStroke(1.dp, HairlineSlate),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            PlayerAvatarBadge(
                                                avatarId = player.avatarId,
                                                frameId = player.frameId,
                                                size = 42.dp,
                                            )
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = player.displayName,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = "${rankProgress.currentTier.badge} $rankName • ${if (strings.isVietnamese) title.nameVi else title.nameEn}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = "${strings.playerIdLabel}: ${player.playerCode()}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    maxLines = 1,
                                                )
                                            }
                                        }

                                        Spacer(Modifier.width(8.dp))

                                        when {
                                            req?.status == "accepted" -> {
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = MintSecondary.copy(alpha = 0.16f),
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Filled.Check,
                                                            contentDescription = null,
                                                            tint = MintSecondary,
                                                            modifier = Modifier.size(16.dp),
                                                        )
                                                        Text(
                                                            text = strings.friendBadge,
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = MintSecondary,
                                                            fontWeight = FontWeight.Bold,
                                                        )
                                                    }
                                                }
                                            }
                                            req?.status == "pending" && req.fromUid == currentUserId -> {
                                                TextButton(
                                                    onClick = { onRemoveFriendOrCancel(req.id) },
                                                    modifier = Modifier
                                                        .defaultMinSize(minHeight = 48.dp)
                                                        .testTag("cancel_friend_req_${player.userId}"),
                                                ) {
                                                    Text(
                                                        text = "${strings.friendInviteSentBadge} • ${strings.cancelInviteBtn}",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                            }
                                            req?.status == "pending" && req.toUid == currentUserId -> {
                                                Button(
                                                    onClick = {
                                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        onRespondFriendRequest(req, true)
                                                    },
                                                    shape = RoundedCornerShape(12.dp),
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                                    modifier = Modifier
                                                        .defaultMinSize(minHeight = 48.dp)
                                                        .fluidPressScale()
                                                        .testTag("accept_friend_search_${player.userId}"),
                                                ) {
                                                    Text(strings.confirmBtn)
                                                }
                                            }
                                            else -> {
                                                Button(
                                                    onClick = {
                                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        onSendFriendRequest(player)
                                                    },
                                                    shape = RoundedCornerShape(12.dp),
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                                    modifier = Modifier
                                                        .defaultMinSize(minHeight = 48.dp)
                                                        .fluidPressScale()
                                                        .testTag("send_friend_invite_${player.userId}"),
                                                ) {
                                                    Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(strings.sendFriendInviteBtn)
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
        }
    }
}

package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val language: String = "vi",
    val notificationsEnabled: Boolean = true,
    val lastDailyClaimDate: String = "",
    val dailyMissionsDate: String = "",
    val dailyGamesPlayed: Long = 0L,
    val dailyWins: Long = 0L,
    val dailyChatsSent: Long = 0L,
    val claimedMissionIds: List<String> = emptyList(),
    val claimedEventIds: List<String> = emptyList(),
    val trackedRankIdx: Long = -1L,
    val minorRankUpsEarned: Long = 0L,
    val majorRankUpsEarned: Long = 0L,
    val minorRankUpsClaimed: Long = 0L,
    val majorRankUpsClaimed: Long = 0L,
    val claimedRankMissionIds: List<String> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PublicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val avatarId: String = "lac_hong",
    val frameId: String = "jade_classic",
    val titleId: String = "tan_thu",
    val points: Long = 100L,
    val weeklyPoints: Long = 100L,
    val weekKey: String = "",
    val wins: Long = 0L,
    val totalMatches: Long = 0L,
    val winStreak: Long = 0L,
    val achievements: List<String> = emptyList(),
    val showOnLeaderboard: Boolean = true,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    fun playerCode(): String = playerCodeFor(userId)

    companion object {
        private const val ID_ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ"

        fun playerCodeFor(uid: String): String {
            val clean = uid.trim()
            if (clean.isBlank()) return "BV000000"
            val digest = java.security.MessageDigest.getInstance("SHA-256")
                .digest(clean.toByteArray(Charsets.UTF_8))
            val sb = StringBuilder("BV")
            for (i in 0 until 6) {
                val byteVal = digest[i].toInt() and 0xFF
                sb.append(ID_ALPHABET[byteVal % ID_ALPHABET.length])
            }
            return sb.toString()
        }
    }
}

@Keep
@IgnoreExtraProperties
data class MatchLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val gameType: String = VietnameseGameType.TIEN_LEN_MN.code,
    val mode: String = "OFFLINE_BOT",
    val difficulty: String = BotDifficulty.MEDIUM.code,
    val won: Boolean = false,
    val pointsDelta: Long = 0L,
    val opponentNames: List<String> = emptyList(),
    val opponentUids: List<String> = emptyList(),
    val summaryNote: String = "",
    val roundsPlayed: Long = 1L,
    val durationSeconds: Long = 0L,
    val createdAt: Timestamp? = null,
) {
    fun toCreateMap(): Map<String, Any> = buildMap {
        if (userId.isNotBlank()) put("userId", userId)
        put("gameType", gameType)
        put("mode", mode)
        put("difficulty", difficulty)
        put("won", won)
        put("pointsDelta", pointsDelta)
        put("opponentNames", opponentNames.take(5))
        put("opponentUids", opponentUids.take(5))
        put("summaryNote", summaryNote.take(160))
        put("roundsPlayed", roundsPlayed.coerceAtLeast(1L))
        put("durationSeconds", durationSeconds.coerceAtLeast(0L))
        put("createdAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class OpponentRecord(
    @DocumentId val id: String = "",
    val opponentUid: String = "",
    val displayName: String = "",
    val avatarId: String = "lac_hong",
    val titleId: String = "tan_thu",
    val matchesPlayed: Long = 1L,
    val winsAgainst: Long = 0L,
    val friend: Boolean = false,
    val lastPlayedAt: Timestamp? = null,
    val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MissionLog(
    @DocumentId val id: String = "",
    val dateKey: String = "",
    val missionId: String = "",
    val titleVi: String = "",
    val titleEn: String = "",
    val rewardPoints: Long = 0L,
    val progress: Long = 0L,
    val target: Long = 1L,
    val claimed: Boolean = true,
    val createdAt: Timestamp? = null,
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "dateKey" to dateKey.take(20),
        "missionId" to missionId.take(64),
        "titleVi" to titleVi.ifBlank { missionId }.take(100),
        "titleEn" to titleEn.ifBlank { missionId }.take(100),
        "rewardPoints" to rewardPoints.coerceIn(0L, 1000L),
        "progress" to progress.coerceIn(0L, 10000L),
        "target" to target.coerceIn(1L, 10000L),
        "claimed" to claimed,
        "createdAt" to FieldValue.serverTimestamp(),
    )
}

data class RoomSeat(
    val uid: String = "",
    val displayName: String = "",
    val avatarId: String = "lac_hong",
    val titleId: String = "tan_thu",
    val ready: Boolean = false,
    val bot: Boolean = false,
) {
    fun toMap(): Map<String, Any> = mapOf(
        "uid" to uid,
        "displayName" to displayName.take(40),
        "avatarId" to avatarId,
        "titleId" to titleId,
        "ready" to ready,
        "bot" to bot,
    )

    companion object {
        fun fromRaw(raw: Any?): RoomSeat? {
            val map = raw as? Map<*, *> ?: return null
            val uid = map["uid"] as? String ?: return null
            return RoomSeat(
                uid = uid,
                displayName = map["displayName"] as? String ?: "Player",
                avatarId = map["avatarId"] as? String ?: "lac_hong",
                titleId = map["titleId"] as? String ?: "tan_thu",
                ready = map["ready"] as? Boolean ?: false,
                bot = map["bot"] as? Boolean ?: false,
            )
        }
    }
}

@Keep
@IgnoreExtraProperties
data class GameRoom(
    @DocumentId val id: String = "",
    val hostUid: String = "",
    val creatorUid: String = "",
    val roomName: String = "",
    val gameType: String = VietnameseGameType.TIEN_LEN_MN.code,
    val visibility: String = "public",
    val status: String = "waiting",
    val maxPlayers: Long = 4L,
    val betPoints: Long = 0L,
    val memberUids: List<String> = emptyList(),
    val seats: List<Map<String, Any>> = emptyList(),
    val gameState: Map<String, Any>? = null,
    val winnerUid: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    fun parsedSeats(): List<RoomSeat> = seats.mapNotNull { RoomSeat.fromRaw(it) }
    fun resolvedCreatorUid(): String = creatorUid.ifBlank { hostUid }
    fun isEmptyOfPlayers(): Boolean = memberUids.isEmpty() && seats.isEmpty()
    fun isEmptyAndExpired(nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (!isEmptyOfPlayers()) return false
        val emptySinceMillis = updatedAt?.toDate()?.time ?: return false
        return nowMillis - emptySinceMillis >= EMPTY_ROOM_TTL_MS
    }

    companion object {
        const val EMPTY_ROOM_TTL_MS = 30L * 60L * 1000L
    }
}

@Keep
@IgnoreExtraProperties
data class RoomMessage(
    @DocumentId val id: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val senderAvatarId: String = "lac_hong",
    val text: String = "",
    val memberUids: List<String> = emptyList(),
    val createdAt: Timestamp? = null,
)

data class PendingOfflineMatch(
    val userId: String = "",
    val gameType: String,
    val difficulty: String,
    val won: Boolean,
    val pointsDelta: Long,
    val opponentNames: List<String>,
    val summaryNote: String,
    val roundsPlayed: Long,
    val durationSeconds: Long,
)

@Keep
@IgnoreExtraProperties
data class GlobalGameConfig(
    @DocumentId val id: String = "global",
    val minWinRatePercent: Int = 50,
    val minWinStreak: Long = 5L,
    val rankMinPoints: Map<String, Long> = emptyMap(),
    val customMissions: List<Map<String, Any>> = emptyList(),
    val updatedByUid: String = "",
    val updatedAt: Timestamp? = null,
) {
    fun parsedCustomMissions(): List<DailyMissionDef> = customMissions.mapNotNull { raw ->
        val mId = (raw["id"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
        val titleVi = (raw["titleVi"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
        val titleEn = (raw["titleEn"] as? String)?.takeIf { it.isNotBlank() } ?: titleVi
        val metric = (raw["metric"] as? String)?.takeIf { it in listOf("games", "wins", "chats") } ?: "games"
        val target = ((raw["target"] as? Number)?.toInt() ?: 1).coerceIn(1, 1000)
        val rewardPoints = ((raw["rewardPoints"] as? Number)?.toLong() ?: 20L).coerceIn(1L, 1000L)
        val difficultyTier = ((raw["difficultyTier"] as? Number)?.toInt() ?: 2).coerceIn(1, 4)
        val descVi = (raw["descVi"] as? String).orEmpty()
        val descEn = (raw["descEn"] as? String).orEmpty()
        DailyMissionDef(
            id = mId,
            titleVi = titleVi,
            titleEn = titleEn,
            target = target,
            rewardPoints = rewardPoints,
            metric = metric,
            difficultyTier = difficultyTier,
            descVi = descVi,
            descEn = descEn,
        )
    }

    companion object {
        fun missionToMap(mission: DailyMissionDef): Map<String, Any> = buildMap {
            put("id", mission.id.take(64))
            put("titleVi", mission.titleVi.take(100))
            put("titleEn", mission.titleEn.take(100))
            put("metric", mission.metric)
            put("target", mission.target.coerceIn(1, 1000))
            put("rewardPoints", mission.rewardPoints.coerceIn(1L, 1000L))
            put("difficultyTier", mission.difficultyTier.coerceIn(1, 4))
            if (mission.descVi.isNotBlank()) put("descVi", mission.descVi.take(160))
            if (mission.descEn.isNotBlank()) put("descEn", mission.descEn.take(160))
        }
    }
}

@Keep
@IgnoreExtraProperties
data class FriendRequestRecord(
    @DocumentId val id: String = "",
    val fromUid: String = "",
    val fromName: String = "",
    val fromAvatarId: String = "lac_hong",
    val fromTitleId: String = "tan_thu",
    val toUid: String = "",
    val toName: String = "",
    val toAvatarId: String = "lac_hong",
    val toTitleId: String = "tan_thu",
    val participantUids: List<String> = emptyList(),
    val status: String = "pending", // pending | accepted | declined
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    fun partnerUid(myUid: String): String = if (fromUid == myUid) toUid else fromUid
    fun partnerName(myUid: String): String = if (fromUid == myUid) toName else fromName
    fun partnerAvatarId(myUid: String): String = if (fromUid == myUid) toAvatarId else fromAvatarId
    fun partnerTitleId(myUid: String): String = if (fromUid == myUid) toTitleId else fromTitleId
}

@Keep
@IgnoreExtraProperties
data class RoomInviteRecord(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val roomName: String = "",
    val gameType: String = VietnameseGameType.TIEN_LEN_MN.code,
    val betPoints: Long = 0L,
    val fromUid: String = "",
    val fromName: String = "",
    val fromAvatarId: String = "lac_hong",
    val toUid: String = "",
    val toName: String = "",
    val participantUids: List<String> = emptyList(),
    val status: String = "pending", // pending | accepted | declined
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
)

package com.example.data

import android.content.Context
import com.example.R
import com.example.game.GameTableState
import com.example.game.VietnameseCardEngine
import com.example.model.BotDifficulty
import com.example.model.DailyMissionDef
import com.example.model.FriendRequestRecord
import com.example.model.GameCatalog
import com.example.model.GameRoom
import com.example.model.GlobalGameConfig
import com.example.model.MatchLog
import com.example.model.MissionLog
import com.example.model.OpponentRecord
import com.example.model.PublicProfile
import com.example.model.RoomInviteRecord
import com.example.model.RoomMessage
import com.example.model.RoomSeat
import com.example.model.UserAccount
import com.example.model.VietnameseGameType
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

class CardGameRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun isBotParticipant(uid: String, name: String = ""): Boolean {
        val cleanName = name.trim()
        return uid.startsWith("bot_", ignoreCase = true) ||
            cleanName.equals("Minh Máy", ignoreCase = true) ||
            cleanName.equals("Lan Máy", ignoreCase = true) ||
            cleanName.equals("Hùng Máy", ignoreCase = true) ||
            cleanName.startsWith("Máy ", ignoreCase = true) ||
            cleanName.equals("Máy", ignoreCase = true)
    }

    private fun isBotOnlyMatchLog(log: MatchLog): Boolean {
        if (log.mode.equals("OFFLINE_BOT", ignoreCase = true)) return true
        if (log.opponentUids.isNotEmpty()) {
            return log.opponentUids.all { isBotParticipant(it) }
        }
        if (log.opponentNames.isNotEmpty()) {
            return log.opponentNames.all { isBotParticipant("", it) }
        }
        return false
    }

    fun currentWeekKey(): String {
        val cal = Calendar.getInstance()
        val year = cal.get(Calendar.YEAR)
        val week = cal.get(Calendar.WEEK_OF_YEAR)
        return "$year-W${week.toString().padStart(2, '0')}"
    }

    fun currentDateKey(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }

    suspend fun ensureUserInitialized(
        displayName: String?,
        email: String?,
        preferredLanguage: String,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val userPath = "users/$uid"
        val publicPath = "public_profiles/$uid"
        val today = currentDateKey()
        val weekKey = currentWeekKey()

        return try {
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            if (!userSnap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "email" to (email ?: "").take(160),
                    "language" to (if (preferredLanguage == "en") "en" else "vi"),
                    "notificationsEnabled" to true,
                    "lastDailyClaimDate" to "",
                    "dailyMissionsDate" to today,
                    "dailyGamesPlayed" to 0L,
                    "dailyWins" to 0L,
                    "dailyChatsSent" to 0L,
                    "claimedMissionIds" to emptyList<String>(),
                    "claimedEventIds" to emptyList<String>(),
                    "trackedRankIdx" to 0L,
                    "minorRankUpsEarned" to 0L,
                    "majorRankUpsEarned" to 0L,
                    "minorRankUpsClaimed" to 0L,
                    "majorRankUpsClaimed" to 0L,
                    "claimedRankMissionIds" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                userRef.set(payload).await()
            } else {
                resetDailyMissionsIfNewDay()
                val freshSnap = userRef.get().await()
                if (freshSnap.getString("dailyMissionsDate") == today) {
                    val claimedToday = (freshSnap.get("claimedMissionIds") as? List<*>)
                        ?.mapNotNull { it as? String } ?: emptyList()
                    val gamesToday = freshSnap.getLong("dailyGamesPlayed") ?: 0L
                    val winsToday = freshSnap.getLong("dailyWins") ?: 0L
                    val chatsToday = freshSnap.getLong("dailyChatsSent") ?: 0L
                    val allMissions = GameCatalog.effectiveMissions(fetchGlobalGameConfigSafe())
                    claimedToday.forEach { mid ->
                        val def = allMissions.firstOrNull { it.id == mid }
                        if (def != null) {
                            val prog = missionProgressForMetric(def.metric, gamesToday, winsToday, chatsToday)
                                .coerceAtLeast(def.target.toLong())
                            writeMissionLogIfMissing(
                                uid = uid,
                                dateKey = today,
                                missionId = def.id,
                                titleVi = def.titleVi,
                                titleEn = def.titleEn,
                                rewardPoints = def.rewardPoints,
                                progress = prog,
                                target = def.target.toLong(),
                                claimed = true,
                            )
                        }
                    }
                    if (freshSnap.getString("lastDailyClaimDate") == today) {
                        writeMissionLogIfMissing(
                            uid = uid,
                            dateKey = today,
                            missionId = "daily_checkin",
                            titleVi = "Điểm Danh Hằng Ngày",
                            titleEn = "Daily Check-In",
                            rewardPoints = 25L,
                            progress = 1L,
                            target = 1L,
                            claimed = true,
                        )
                    }
                }
            }

            val publicRef = db.collection("public_profiles").document(uid)
            val publicSnap = publicRef.get().await()
            val safeName = (displayName?.takeIf { it.isNotBlank() } ?: "Người chơi").take(40)
            if (!publicSnap.exists()) {
                val profilePayload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "avatarId" to "lac_hong",
                    "frameId" to "jade_classic",
                    "titleId" to "tan_thu",
                    "points" to 100L,
                    "weeklyPoints" to 100L,
                    "weekKey" to weekKey,
                    "wins" to 0L,
                    "totalMatches" to 0L,
                    "winStreak" to 0L,
                    "achievements" to emptyList<String>(),
                    "showOnLeaderboard" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                publicRef.set(profilePayload).await()
            } else {
                val existingWeek = publicSnap.getString("weekKey") ?: ""
                if (existingWeek != weekKey) {
                    publicRef.update(
                        mapOf(
                            "weekKey" to weekKey,
                            "weeklyPoints" to 0L,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
            }
            syncRankPromotionProgress(uid)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "$userPath / $publicPath")
            Result.failure(e)
        }
    }

    fun observeUserAccount(userId: String): Flow<UserAccount?> = flow {
        require(userId.isNotBlank())
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap -> snap.toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        )
    }

    fun observePublicProfile(userId: String): Flow<PublicProfile?> = flow {
        require(userId.isNotBlank())
        emitAll(
            db.collection("public_profiles").document(userId)
                .snapshots()
                .map { snap -> snap.toObject(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        )
    }

    suspend fun getPublicProfile(userId: String): PublicProfile? {
        if (userId.isBlank() || userId.startsWith("bot_", ignoreCase = true)) return null
        return try {
            val snap = db.collection("public_profiles").document(userId).get().await()
            snap.toObject(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }

    fun observeLeaderboard(): Flow<List<PublicProfile>> = flow {
        requireUserId()
        emitAll(
            db.collection("public_profiles")
                .whereEqualTo("showOnLeaderboard", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filterNot { isBotParticipant(it.userId, it.displayName) }
                }
        )
    }

    fun observeMatchLogs(userId: String): Flow<List<MatchLog>> = flow {
        require(userId.isNotBlank())
        val signedInUid = auth.currentUser?.uid
        if (signedInUid.isNullOrBlank() || signedInUid != userId) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("users").document(signedInUid).collection("match_logs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(MatchLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { (it.userId.isBlank() || it.userId == signedInUid) && !isBotOnlyMatchLog(it) }
                }
        )
    }

    fun observeOpponents(userId: String): Flow<List<OpponentRecord>> = flow {
        require(userId.isNotBlank())
        val signedInUid = auth.currentUser?.uid
        if (signedInUid.isNullOrBlank() || signedInUid != userId) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("users").document(signedInUid).collection("opponents")
                .orderBy("lastPlayedAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(OpponentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filterNot {
                            isBotParticipant(it.opponentUid, it.displayName) ||
                                isBotParticipant(it.id, it.displayName)
                        }
                }
        )
    }

    fun observeMissionLogs(userId: String): Flow<List<MissionLog>> = flow {
        require(userId.isNotBlank())
        emitAll(
            db.collection("users").document(userId).collection("mission_logs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(MissionLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
        )
    }

    fun observeFriendRequests(userId: String): Flow<List<FriendRequestRecord>> = flow {
        require(userId.isNotBlank())
        val signedInUid = auth.currentUser?.uid
        if (signedInUid.isNullOrBlank() || signedInUid != userId) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("friend_requests")
                .whereArrayContains("participantUids", signedInUid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FriendRequestRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
        )
    }

    fun observeRoomInvites(userId: String): Flow<List<RoomInviteRecord>> = flow {
        require(userId.isNotBlank())
        val signedInUid = auth.currentUser?.uid
        if (signedInUid.isNullOrBlank() || signedInUid != userId) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("room_invites")
                .whereArrayContains("participantUids", signedInUid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(RoomInviteRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
        )
    }

    fun observeGlobalGameConfig(): Flow<GlobalGameConfig> = flow {
        requireUserId()
        emitAll(
            db.collection("game_config").document("global")
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) GlobalGameConfig()
                    else snap.toObject(GlobalGameConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: GlobalGameConfig()
                }
        )
    }

    private suspend fun fetchGlobalGameConfigSafe(): GlobalGameConfig {
        return try {
            val snap = db.collection("game_config").document("global").get().await()
            if (!snap.exists()) GlobalGameConfig()
            else snap.toObject(GlobalGameConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: GlobalGameConfig()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            GlobalGameConfig()
        }
    }

    private fun missionProgressForMetric(metric: String, games: Long, wins: Long, chats: Long): Long = when (metric) {
        "wins" -> wins
        "chats" -> chats
        else -> games
    }

    private suspend fun writeMissionLogIfMissing(
        uid: String,
        dateKey: String,
        missionId: String,
        titleVi: String,
        titleEn: String,
        rewardPoints: Long,
        progress: Long,
        target: Long,
        claimed: Boolean,
    ) {
        val safeDate = dateKey.takeIf { it.isNotBlank() } ?: currentDateKey()
        val rawId = "${safeDate}_$missionId".replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
        if (rawId.isBlank()) return
        val logRef = db.collection("users").document(uid)
            .collection("mission_logs").document(rawId)
        val snap = logRef.get().await()
        if (!snap.exists()) {
            val payload = MissionLog(
                dateKey = safeDate,
                missionId = missionId,
                titleVi = titleVi,
                titleEn = titleEn,
                rewardPoints = rewardPoints,
                progress = progress,
                target = target,
                claimed = claimed,
            ).toCreateMap()
            logRef.set(payload).await()
        }
    }

    suspend fun resetDailyMissionsIfNewDay(): Result<Boolean> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val userRef = db.collection("users").document(uid)
        val path = "users/$uid"
        val today = currentDateKey()
        return try {
            val allMissions = GameCatalog.effectiveMissions(fetchGlobalGameConfigSafe())
            val toArchive = db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                if (!userSnap.exists()) return@runTransaction null
                val existingDate = userSnap.getString("dailyMissionsDate") ?: ""
                if (existingDate == today) return@runTransaction emptyList<MissionLog>()

                val oldGames = userSnap.getLong("dailyGamesPlayed") ?: 0L
                val oldWins = userSnap.getLong("dailyWins") ?: 0L
                val oldChats = userSnap.getLong("dailyChatsSent") ?: 0L
                val oldClaimed = (userSnap.get("claimedMissionIds") as? List<*>)
                    ?.mapNotNull { it as? String }?.toSet() ?: emptySet()

                val completedUnclaimed = if (existingDate.isNotBlank()) {
                    allMissions.mapNotNull { mission ->
                        val prog = missionProgressForMetric(mission.metric, oldGames, oldWins, oldChats)
                        if (prog >= mission.target && mission.id !in oldClaimed) {
                            MissionLog(
                                dateKey = existingDate,
                                missionId = mission.id,
                                titleVi = mission.titleVi,
                                titleEn = mission.titleEn,
                                rewardPoints = mission.rewardPoints,
                                progress = prog.coerceAtMost(mission.target.toLong()),
                                target = mission.target.toLong(),
                                claimed = false,
                            )
                        } else null
                    }
                } else emptyList()

                tx.update(
                    userRef,
                    mapOf(
                        "dailyMissionsDate" to today,
                        "dailyGamesPlayed" to 0L,
                        "dailyWins" to 0L,
                        "dailyChatsSent" to 0L,
                        "claimedMissionIds" to emptyList<String>(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                completedUnclaimed
            }.await()

            toArchive?.forEach { log ->
                writeMissionLogIfMissing(
                    uid = uid,
                    dateKey = log.dateKey,
                    missionId = log.missionId,
                    titleVi = log.titleVi,
                    titleEn = log.titleEn,
                    rewardPoints = log.rewardPoints,
                    progress = log.progress,
                    target = log.target,
                    claimed = log.claimed,
                )
            }
            Result.success(toArchive != null && toArchive.isNotEmpty())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observePublicRooms(): Flow<List<GameRoom>> = flow {
        requireUserId()
        emitAll(
            db.collection("rooms")
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snap ->
                    snap.toObjects(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
        )
    }

    fun observeMyRooms(userId: String): Flow<List<GameRoom>> = flow {
        require(userId.isNotBlank())
        emitAll(
            db.collection("rooms")
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
        )
    }

    fun observeCreatedRooms(userId: String): Flow<List<GameRoom>> = flow {
        require(userId.isNotBlank())
        emitAll(
            db.collection("rooms")
                .whereEqualTo("creatorUid", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
        )
    }

    fun observeRoom(roomId: String): Flow<GameRoom?> = flow {
        requireUserId()
        emitAll(
            db.collection("rooms").document(roomId)
                .snapshots()
                .map { snap -> snap.toObject(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        )
    }

    fun observeRoomMessages(roomId: String, currentUserId: String): Flow<List<RoomMessage>> = flow {
        require(currentUserId.isNotBlank())
        emitAll(
            db.collection("rooms").document(roomId).collection("messages")
                .whereArrayContains("memberUids", currentUserId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(RoomMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
        )
    }

    suspend fun updateProfileCustomization(
        displayName: String,
        avatarId: String,
        frameId: String,
        titleId: String,
        showOnLeaderboard: Boolean,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "public_profiles/$uid"
        return try {
            val cleanName = displayName.trim().take(40)
            require(cleanName.isNotEmpty()) { "Display name cannot be blank" }
            db.collection("public_profiles").document(uid).update(
                mapOf(
                    "displayName" to cleanName,
                    "avatarId" to avatarId,
                    "frameId" to frameId,
                    "titleId" to titleId,
                    "showOnLeaderboard" to showOnLeaderboard,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserPreferences(language: String, notificationsEnabled: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "users/$uid"
        return try {
            val lang = if (language == "en") "en" else "vi"
            db.collection("users").document(uid).update(
                mapOf(
                    "language" to lang,
                    "notificationsEnabled" to notificationsEnabled,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordMatchResult(
        gameType: VietnameseGameType,
        mode: String,
        difficulty: BotDifficulty,
        won: Boolean,
        pointsDelta: Long,
        opponents: List<Triple<String, String, String>>, // (uid, displayName, avatarId)
        summaryNote: String,
        roundsPlayed: Long,
        durationSeconds: Long,
    ): Result<List<String>> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val matchId = UUID.randomUUID().toString().replace("-", "").take(20)
        val matchPath = "users/$uid/match_logs/$matchId"
        val humanOpponents = opponents.filterNot { isBotParticipant(it.first, it.second) }
        val isHumanMatch = (mode != "OFFLINE_BOT") && humanOpponents.isNotEmpty()
        val countsForRanking = isHumanMatch
        val effectivePointsDelta = if (countsForRanking) pointsDelta.coerceIn(0L, 1000L) else 0L
        return try {
            // Do not save match history when playing against bots
            if (isHumanMatch) {
                val logPayload = MatchLog(
                    userId = uid,
                    gameType = gameType.code,
                    mode = mode,
                    difficulty = if (mode == "ONLINE") "NONE" else difficulty.code,
                    won = won,
                    pointsDelta = effectivePointsDelta,
                    opponentNames = opponents.map { it.second.take(40) }.take(5),
                    opponentUids = opponents.map { it.first.take(128) }.take(5),
                    summaryNote = summaryNote.take(160),
                    roundsPlayed = roundsPlayed.coerceAtLeast(1L),
                    durationSeconds = durationSeconds.coerceAtLeast(0L),
                ).toCreateMap()

                db.collection("users").document(uid)
                    .collection("match_logs").document(matchId)
                    .set(logPayload).await()
            }

            val unlockedNow = mutableListOf<String>()
            // Points and ranking exclude bot matches
            if (countsForRanking) {
                val profileRef = db.collection("public_profiles").document(uid)
                val profileSnap = profileRef.get().await()
                val curPoints = profileSnap.getLong("points") ?: 0L
                val curWeekly = profileSnap.getLong("weeklyPoints") ?: 0L
                val curWins = profileSnap.getLong("wins") ?: 0L
                val curMatches = profileSnap.getLong("totalMatches") ?: 0L
                val curStreak = profileSnap.getLong("winStreak") ?: 0L
                val existingAch = (profileSnap.get("achievements") as? List<*>)
                    ?.mapNotNull { it as? String }?.toMutableSet() ?: mutableSetOf()

                val newPoints = curPoints + effectivePointsDelta
                val newWeekly = curWeekly + effectivePointsDelta
                val newWins = if (won) curWins + 1L else curWins
                val newMatches = curMatches + 1L
                val newStreak = if (won) curStreak + 1L else 0L

                fun unlock(id: String) {
                    if (existingAch.add(id)) unlockedNow.add(id)
                }
                if (newWins >= 1L) unlock("first_win")
                if (newStreak >= 3L) unlock("streak_3")
                if (newStreak >= 5L) unlock("streak_5")
                if (mode == "ONLINE") unlock("online_social")
                if (newPoints >= 500L) unlock("point_500")
                if (newPoints >= 2000L) unlock("point_2000")
                if (newPoints >= 5000L) unlock("point_5000")
                if (newMatches >= 20L) unlock("veteran_20")
                if (newMatches >= 50L) unlock("veteran_50")

                profileRef.update(
                    mapOf(
                        "points" to newPoints,
                        "weeklyPoints" to newWeekly,
                        "weekKey" to currentWeekKey(),
                        "wins" to newWins,
                        "totalMatches" to newMatches,
                        "winStreak" to newStreak,
                        "achievements" to existingAch.toList().take(30),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                syncRankPromotionProgress(uid)
            }

            // Reset if new day (archiving completed-unclaimed history), then update daily mission counters
            resetDailyMissionsIfNewDay()
            val userRef = db.collection("users").document(uid)
            val today = currentDateKey()
            val userSnap = userRef.get().await()
            val isSameDay = userSnap.getString("dailyMissionsDate") == today
            val gamesToday = if (isSameDay) (userSnap.getLong("dailyGamesPlayed") ?: 0L) + 1L else 1L
            val winsToday = if (isSameDay) (userSnap.getLong("dailyWins") ?: 0L) + (if (won) 1L else 0L) else (if (won) 1L else 0L)
            val chatsToday = if (isSameDay) (userSnap.getLong("dailyChatsSent") ?: 0L) else 0L
            val claimedToday = if (isSameDay) {
                (userSnap.get("claimedMissionIds") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
            } else emptyList()

            userRef.update(
                mapOf(
                    "dailyMissionsDate" to today,
                    "dailyGamesPlayed" to gamesToday,
                    "dailyWins" to winsToday,
                    "dailyChatsSent" to chatsToday,
                    "claimedMissionIds" to claimedToday,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            // Update opponent records (human players only — bots never shown in Players & Friends)
            humanOpponents.forEach { (oppUid, oppName, oppAvatar) ->
                val cleanOppId = oppUid.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(64)
                if (cleanOppId.isNotBlank()) {
                    val oppRef = db.collection("users").document(uid)
                        .collection("opponents").document(cleanOppId)
                    val oppSnap = oppRef.get().await()
                    if (oppSnap.exists()) {
                        val prevMatches = oppSnap.getLong("matchesPlayed") ?: 0L
                        val prevWinsAgainst = oppSnap.getLong("winsAgainst") ?: 0L
                        oppRef.update(
                            mapOf(
                                "displayName" to oppName.take(40),
                                "avatarId" to oppAvatar.take(40),
                                "matchesPlayed" to (prevMatches + 1L),
                                "winsAgainst" to (prevWinsAgainst + if (won) 1L else 0L),
                                "lastPlayedAt" to FieldValue.serverTimestamp(),
                            )
                        ).await()
                    } else {
                        oppRef.set(
                            mapOf(
                                "opponentUid" to cleanOppId,
                                "displayName" to oppName.take(40),
                                "avatarId" to oppAvatar.take(40),
                                "titleId" to "tan_thu",
                                "matchesPlayed" to 1L,
                                "winsAgainst" to (if (won) 1L else 0L),
                                "friend" to false,
                                "lastPlayedAt" to FieldValue.serverTimestamp(),
                                "createdAt" to FieldValue.serverTimestamp(),
                            )
                        ).await()
                    }
                }
            }

            Result.success(unlockedNow)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, matchPath)
            Result.failure(e)
        }
    }

    suspend fun recordDailyMissionMatchProgress(won: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val userPath = "users/$uid"
        return try {
            resetDailyMissionsIfNewDay()
            val userRef = db.collection("users").document(uid)
            val today = currentDateKey()
            val userSnap = userRef.get().await()
            val isSameDay = userSnap.getString("dailyMissionsDate") == today
            val gamesToday = if (isSameDay) (userSnap.getLong("dailyGamesPlayed") ?: 0L) + 1L else 1L
            val winsToday = if (isSameDay) (userSnap.getLong("dailyWins") ?: 0L) + (if (won) 1L else 0L) else (if (won) 1L else 0L)
            val chatsToday = if (isSameDay) (userSnap.getLong("dailyChatsSent") ?: 0L) else 0L
            val claimedToday = if (isSameDay) {
                (userSnap.get("claimedMissionIds") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
            } else emptyList()

            userRef.update(
                mapOf(
                    "dailyMissionsDate" to today,
                    "dailyGamesPlayed" to gamesToday,
                    "dailyWins" to winsToday,
                    "dailyChatsSent" to chatsToday,
                    "claimedMissionIds" to claimedToday,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userPath)
            Result.failure(e)
        }
    }

    suspend fun syncPendingOfflineMatches(store: LocalPreferencesStore): Result<Int> {
        // Offline bot matches are no longer recorded in match history; clear any stale queued items.
        val pending = store.getPendingMatches()
        for ((rawKey, _) in pending) {
            store.removePendingMatch(rawKey)
        }
        return Result.success(0)
    }

    suspend fun toggleOpponentFriend(opponentId: String, currentFriend: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "users/$uid/opponents/$opponentId"
        return try {
            db.collection("users").document(uid)
                .collection("opponents").document(opponentId)
                .update("friend", !currentFriend)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendFriendRequest(
        myProfile: PublicProfile,
        targetProfile: PublicProfile,
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val targetUid = targetProfile.userId.trim()
        if (targetUid.isBlank() || targetUid == uid || isBotParticipant(targetUid, targetProfile.displayName)) {
            return Result.failure(IllegalArgumentException("Invalid player"))
        }
        val requestId = listOf(uid, targetUid).sorted()
            .joinToString("_")
            .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            .take(128)
        val path = "friend_requests/$requestId"
        return try {
            val docRef = db.collection("friend_requests").document(requestId)
            val snap = docRef.get().await()
            val myName = myProfile.displayName.ifBlank { "Người chơi" }.take(40)
            val myAvatar = myProfile.avatarId.ifBlank { "lac_hong" }.take(40)
            val myTitle = myProfile.titleId.ifBlank { "tan_thu" }.take(50)
            val targetName = targetProfile.displayName.ifBlank { "Người chơi" }.take(40)
            val targetAvatar = targetProfile.avatarId.ifBlank { "lac_hong" }.take(40)
            val targetTitle = targetProfile.titleId.ifBlank { "tan_thu" }.take(50)

            if (snap.exists()) {
                val existing = snap.toObject(FriendRequestRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                when (existing?.status) {
                    "accepted" -> return Result.success("already_friends")
                    "pending" -> return Result.success("already_pending")
                    else -> {
                        docRef.update(
                            mapOf(
                                "fromUid" to uid,
                                "fromName" to myName,
                                "fromAvatarId" to myAvatar,
                                "fromTitleId" to myTitle,
                                "toUid" to targetUid,
                                "toName" to targetName,
                                "toAvatarId" to targetAvatar,
                                "toTitleId" to targetTitle,
                                "status" to "pending",
                                "updatedAt" to FieldValue.serverTimestamp(),
                            )
                        ).await()
                        return Result.success("sent")
                    }
                }
            } else {
                docRef.set(
                    mapOf(
                        "fromUid" to uid,
                        "fromName" to myName,
                        "fromAvatarId" to myAvatar,
                        "fromTitleId" to myTitle,
                        "toUid" to targetUid,
                        "toName" to targetName,
                        "toAvatarId" to targetAvatar,
                        "toTitleId" to targetTitle,
                        "participantUids" to listOf(uid, targetUid).sorted(),
                        "status" to "pending",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                Result.success("sent")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun respondToFriendRequest(requestId: String, accept: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "friend_requests/$requestId"
        return try {
            val docRef = db.collection("friend_requests").document(requestId)
            val snap = docRef.get().await()
            val req = snap.toObject(FriendRequestRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Friend request not found"))
            if (req.toUid != uid) {
                return Result.failure(IllegalStateException("Only recipient can confirm friend request"))
            }
            if (req.status != "pending") {
                return Result.success(Unit)
            }
            docRef.update(
                mapOf(
                    "status" to if (accept) "accepted" else "declined",
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeFriendOrCancelRequest(requestId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "friend_requests/$requestId"
        return try {
            val docRef = db.collection("friend_requests").document(requestId)
            val snap = docRef.get().await()
            if (!snap.exists()) return Result.success(Unit)
            val req = snap.toObject(FriendRequestRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            if (req != null && uid !in req.participantUids) {
                return Result.failure(IllegalStateException("Unauthorized"))
            }
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun claimDailyCheckIn(bonusPoints: Long = 25L): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val today = currentDateKey()
        val path = "users/$uid"
        return try {
            val userRef = db.collection("users").document(uid)
            val snap = userRef.get().await()
            if (snap.getString("lastDailyClaimDate") == today) {
                return Result.failure(IllegalStateException("Already claimed today"))
            }
            userRef.update(
                mapOf(
                    "lastDailyClaimDate" to today,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            awardPoints(uid, bonusPoints)
            writeMissionLogIfMissing(
                uid = uid,
                dateKey = today,
                missionId = "daily_checkin",
                titleVi = "Điểm Danh Hằng Ngày",
                titleEn = "Daily Check-In",
                rewardPoints = bonusPoints,
                progress = 1L,
                target = 1L,
                claimed = true,
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun claimDailyMission(missionId: String, rewardPoints: Long): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "users/$uid"
        val today = currentDateKey()
        return try {
            resetDailyMissionsIfNewDay()
            val userRef = db.collection("users").document(uid)
            val snap = userRef.get().await()
            val sameDay = snap.getString("dailyMissionsDate") == today
            val claimed = if (sameDay) {
                (snap.get("claimedMissionIds") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
            } else emptyList()
            if (missionId in claimed) return Result.failure(IllegalStateException("Already claimed"))

            val gamesToday = if (sameDay) snap.getLong("dailyGamesPlayed") ?: 0L else 0L
            val winsToday = if (sameDay) snap.getLong("dailyWins") ?: 0L else 0L
            val chatsToday = if (sameDay) snap.getLong("dailyChatsSent") ?: 0L else 0L
            val allMissions = GameCatalog.effectiveMissions(fetchGlobalGameConfigSafe())
            val missionDef = allMissions.firstOrNull { it.id == missionId }
            val actualProgress = if (missionDef != null) {
                missionProgressForMetric(missionDef.metric, gamesToday, winsToday, chatsToday)
            } else 1L
            if (missionDef != null && actualProgress < missionDef.target) {
                return Result.failure(IllegalStateException("Mission not completed yet today"))
            }

            val updated = (claimed + missionId).distinct().take(100)
            userRef.update(
                mapOf(
                    "dailyMissionsDate" to today,
                    "claimedMissionIds" to updated,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            val pts = missionDef?.rewardPoints ?: rewardPoints
            awardPoints(uid, pts)
            writeMissionLogIfMissing(
                uid = uid,
                dateKey = today,
                missionId = missionId,
                titleVi = missionDef?.titleVi ?: missionId,
                titleEn = missionDef?.titleEn ?: missionId,
                rewardPoints = pts,
                progress = actualProgress.coerceAtLeast(missionDef?.target?.toLong() ?: 1L),
                target = missionDef?.target?.toLong() ?: 1L,
                claimed = true,
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun claimHolidayEvent(eventId: String, rewardPoints: Long): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "users/$uid"
        return try {
            val userRef = db.collection("users").document(uid)
            val snap = userRef.get().await()
            val claimed = (snap.get("claimedEventIds") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
            if (eventId in claimed) return Result.failure(IllegalStateException("Already claimed"))
            val updated = (claimed + eventId).take(30)
            userRef.update(
                mapOf(
                    "claimedEventIds" to updated,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            awardPoints(uid, rewardPoints)
            val eventDef = GameCatalog.currentHolidayEvents().firstOrNull { it.id == eventId }
            writeMissionLogIfMissing(
                uid = uid,
                dateKey = currentDateKey(),
                missionId = eventId,
                titleVi = eventDef?.titleVi ?: eventId,
                titleEn = eventDef?.titleEn ?: eventId,
                rewardPoints = rewardPoints,
                progress = 1L,
                target = 1L,
                claimed = true,
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncRankPromotionProgress(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        return try {
            syncRankPromotionProgress(uid)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    private suspend fun syncRankPromotionProgress(uid: String) {
        val userRef = db.collection("users").document(uid)
        val profileRef = db.collection("public_profiles").document(uid)
        val profileSnap = profileRef.get().await()
        if (!profileSnap.exists()) return

        val points = profileSnap.getLong("points") ?: 0L
        val wins = profileSnap.getLong("wins") ?: 0L
        val totalMatches = profileSnap.getLong("totalMatches") ?: 0L
        val winStreak = profileSnap.getLong("winStreak") ?: 0L
        val config = fetchGlobalGameConfigSafe()
        val currentIdx = GameCatalog.rankIndexFor(
            points = points,
            wins = wins,
            totalMatches = totalMatches,
            winStreak = winStreak,
            config = config,
        )

        db.runTransaction { tx ->
            val userSnap = tx.get(userRef)
            if (!userSnap.exists()) return@runTransaction
            val rawTracked = userSnap.getLong("trackedRankIdx")
            if (rawTracked == null || rawTracked < 0L) {
                tx.update(
                    userRef,
                    mapOf(
                        "trackedRankIdx" to currentIdx.toLong(),
                        "minorRankUpsEarned" to (userSnap.getLong("minorRankUpsEarned") ?: 0L).coerceAtLeast(0L),
                        "majorRankUpsEarned" to (userSnap.getLong("majorRankUpsEarned") ?: 0L).coerceAtLeast(0L),
                        "minorRankUpsClaimed" to (userSnap.getLong("minorRankUpsClaimed") ?: 0L).coerceAtLeast(0L),
                        "majorRankUpsClaimed" to (userSnap.getLong("majorRankUpsClaimed") ?: 0L).coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                return@runTransaction
            }
            val delta = GameCatalog.calculateRankPromotionDelta(
                previousHighestIdx = rawTracked.toInt(),
                currentIdx = currentIdx,
                config = config,
            )
            if (delta.minorCount > 0 || delta.majorCount > 0 || delta.newHighestIdx > rawTracked.toInt()) {
                val curMinor = userSnap.getLong("minorRankUpsEarned") ?: 0L
                val curMajor = userSnap.getLong("majorRankUpsEarned") ?: 0L
                tx.update(
                    userRef,
                    mapOf(
                        "trackedRankIdx" to delta.newHighestIdx.toLong(),
                        "minorRankUpsEarned" to (curMinor + delta.minorCount.toLong()).coerceIn(0L, 10000L),
                        "majorRankUpsEarned" to (curMajor + delta.majorCount.toLong()).coerceIn(0L, 10000L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
        }.await()
    }

    suspend fun claimRankUpMission(missionId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "users/$uid"
        return try {
            val config = fetchGlobalGameConfigSafe()
            val def = GameCatalog.rankUpMissions(config).firstOrNull { it.id == missionId }
                ?: return Result.failure(IllegalArgumentException("Unknown rank mission"))
            syncRankPromotionProgress(uid)
            val userRef = db.collection("users").document(uid)
            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                if (!snap.exists()) throw IllegalStateException("User not initialized")
                val claimedList = (snap.get("claimedRankMissionIds") as? List<*>)
                    ?.mapNotNull { it as? String } ?: emptyList()
                if (missionId in claimedList) {
                    throw IllegalStateException("Bạn đã nhận thưởng nhiệm vụ này rồi.")
                }
                val highestIdx = (snap.getLong("trackedRankIdx") ?: 0L).toInt()
                if (highestIdx < def.targetIdx) {
                    throw IllegalStateException("Chưa đạt mốc ${def.toTier.nameVi} để nhận thưởng.")
                }
                tx.update(
                    userRef,
                    mapOf(
                        "claimedRankMissionIds" to (claimedList + missionId),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }.await()

            awardPoints(uid, def.rewardPoints)
            writeMissionLogIfMissing(
                uid = uid,
                dateKey = currentDateKey(),
                missionId = def.id,
                titleVi = def.titleVi(),
                titleEn = def.titleEn(),
                rewardPoints = def.rewardPoints,
                progress = 1L,
                target = 1L,
                claimed = true,
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun awardPoints(uid: String, delta: Long) {
        val profileRef = db.collection("public_profiles").document(uid)
        val snap = profileRef.get().await()
        val pts = snap.getLong("points") ?: 0L
        val wk = snap.getLong("weeklyPoints") ?: 0L
        profileRef.update(
            mapOf(
                "points" to (pts + delta),
                "weeklyPoints" to (wk + delta),
                "weekKey" to currentWeekKey(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        syncRankPromotionProgress(uid)
    }

    // --- ONLINE ROOMS & REALTIME CHAT ---

    suspend fun findActiveJoinedRoom(userId: String = requireUserId()): GameRoom? {
        return try {
            val snap = db.collection("rooms")
                .whereArrayContains("memberUids", userId)
                .limit(1)
                .get()
                .await()
            snap.toObjects(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .firstOrNull()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    class AlreadyInRoomException(val room: GameRoom) :
        IllegalStateException("Bạn đang ở trong bàn ${room.roomName} (${room.id})")

    suspend fun createRoom(
        gameType: VietnameseGameType,
        visibility: String,
        maxPlayers: Int,
        betPoints: Long,
        profile: PublicProfile,
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val existingRoom = findActiveJoinedRoom(uid)
        if (existingRoom != null) {
            return Result.failure(AlreadyInRoomException(existingRoom))
        }
        val roomCode = "BV" + (1000..9999).random()
        val path = "rooms/$roomCode"
        return try {
            val seat = RoomSeat(
                uid = uid,
                displayName = profile.displayName.ifBlank { "Chủ bàn" },
                avatarId = profile.avatarId,
                titleId = profile.titleId,
                ready = true,
                bot = false,
            )
            val safeBet = betPoints.coerceIn(0L, 1000L)
            val payload = mapOf(
                "hostUid" to uid,
                "creatorUid" to uid,
                "roomName" to "Bàn ${gameType.titleVi}".take(40),
                "gameType" to gameType.code,
                "visibility" to (if (visibility == "private") "private" else "public"),
                "status" to "waiting",
                "maxPlayers" to maxPlayers.coerceIn(2, 4).toLong(),
                "betPoints" to safeBet,
                "memberUids" to listOf(uid),
                "seats" to listOf(seat.toMap()),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.collection("rooms").document(roomCode).set(payload).await()
            Result.success(roomCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinRoomByCode(roomCodeInput: String, profile: PublicProfile): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val code = roomCodeInput.trim().uppercase(Locale.US).replace(Regex("[^A-Z0-9_\\-]"), "")
        if (code.isBlank()) return Result.failure(IllegalArgumentException("Invalid room code"))
        val existingRoom = findActiveJoinedRoom(uid)
        if (existingRoom != null && existingRoom.id != code) {
            return Result.failure(AlreadyInRoomException(existingRoom))
        }
        val path = "rooms/$code"
        return try {
            val docRef = db.collection("rooms").document(code)
            val snap = docRef.get().await()
            if (!snap.exists()) return Result.failure(IllegalStateException("Room not found"))
            val room = snap.toObject(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Invalid room data"))

            if (room.isEmptyAndExpired()) {
                deleteExpiredEmptyRoom(room)
                return Result.failure(IllegalStateException("Bàn đã tự động xóa do trống người chơi quá 30 phút."))
            }

            if (uid in room.memberUids) return Result.success(code)
            if (room.status !in listOf("waiting", "finished")) {
                return Result.failure(IllegalStateException("Match already started"))
            }
            if (room.memberUids.size >= room.maxPlayers) return Result.failure(IllegalStateException("Room is full"))

            val newSeat = RoomSeat(
                uid = uid,
                displayName = profile.displayName.ifBlank { "Người chơi" },
                avatarId = profile.avatarId,
                titleId = profile.titleId,
                ready = true,
                bot = false,
            )
            val updatedMembers = room.memberUids + uid
            val updatedSeats = room.seats + newSeat.toMap()
            val nextHost = if (room.memberUids.isEmpty()) uid else room.hostUid
            docRef.update(
                mapOf(
                    "hostUid" to nextHost,
                    "memberUids" to updatedMembers,
                    "seats" to updatedSeats,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addBotToRoom(room: GameRoom): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "rooms/${room.id}"
        return try {
            if (uid != room.hostUid) return Result.failure(IllegalStateException("Only host can add bots"))
            val currentSeats = room.parsedSeats()
            if (currentSeats.size >= room.maxPlayers) return Result.failure(IllegalStateException("Room is full"))
            val botNum = currentSeats.count { it.bot } + 1
            val botAvatar = GameCatalog.avatars[(botNum + 2) % GameCatalog.avatars.size].id
            val botSeat = RoomSeat(
                uid = "bot_${room.id}_$botNum",
                displayName = "Máy $botNum",
                avatarId = botAvatar,
                titleId = "nguoi_choi_cham",
                ready = true,
                bot = true,
            )
            db.collection("rooms").document(room.id).update(
                mapOf(
                    "seats" to (room.seats + botSeat.toMap()),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeBotFromRoom(room: GameRoom, botUid: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "rooms/${room.id}"
        return try {
            if (uid != room.hostUid) return Result.failure(IllegalStateException("Only host can remove bots"))
            if (room.status != "waiting") return Result.failure(IllegalStateException("Room is not waiting"))
            val updatedSeats = room.parsedSeats()
                .filterNot { it.uid == botUid && it.bot }
                .map { it.toMap() }
            db.collection("rooms").document(room.id).update(
                mapOf(
                    "seats" to updatedSeats,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendRoomInvite(
        room: GameRoom,
        myProfile: PublicProfile,
        player: PublicProfile,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val targetUid = player.userId.trim()
        val inviteId = "${room.id}_${uid}_${targetUid}".replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
        val path = "room_invites/$inviteId"
        return try {
            if (uid != room.hostUid) return Result.failure(IllegalStateException("Only host can invite players"))
            if (room.status != "waiting") return Result.failure(IllegalStateException("Room is not waiting"))
            if (targetUid.isBlank() || targetUid == uid || isBotParticipant(targetUid, player.displayName)) {
                return Result.failure(IllegalArgumentException("Invalid player"))
            }
            if (targetUid in room.memberUids) return Result.success(Unit)
            val currentSeats = room.parsedSeats()
            if (currentSeats.size >= room.maxPlayers) {
                return Result.failure(IllegalStateException("Room is full"))
            }

            val docRef = db.collection("room_invites").document(inviteId)
            val existingSnap = docRef.get().await()
            val myName = myProfile.displayName.ifBlank { "Chủ bàn" }.take(40)
            val myAvatar = myProfile.avatarId.ifBlank { "lac_hong" }.take(40)
            val targetName = player.displayName.ifBlank { "Người chơi" }.take(40)
            if (existingSnap.exists()) {
                docRef.update(
                    mapOf(
                        "roomName" to room.roomName.ifBlank { "Bàn ${room.id}" }.take(40),
                        "gameType" to room.gameType,
                        "betPoints" to room.betPoints.coerceIn(0L, 1000L),
                        "fromName" to myName,
                        "fromAvatarId" to myAvatar,
                        "toName" to targetName,
                        "status" to "pending",
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "roomId" to room.id.take(64),
                        "roomName" to room.roomName.ifBlank { "Bàn ${room.id}" }.take(40),
                        "gameType" to room.gameType,
                        "betPoints" to room.betPoints.coerceIn(0L, 1000L),
                        "fromUid" to uid,
                        "fromName" to myName,
                        "fromAvatarId" to myAvatar,
                        "toUid" to targetUid,
                        "toName" to targetName,
                        "participantUids" to listOf(uid, targetUid),
                        "status" to "pending",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun isRoomMissingOrExpired(roomId: String): Boolean {
        val cleanId = roomId.trim()
        if (cleanId.isBlank() || cleanId.length > 128 || !cleanId.all { it.isLetterOrDigit() || it == '_' || it == '-' }) {
            return true
        }
        val roomSnap = db.collection("rooms").document(cleanId).get().await()
        if (!roomSnap.exists()) return true
        val room = roomSnap.toObject(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?: return true
        if (room.isEmptyAndExpired()) {
            deleteExpiredEmptyRoom(room)
            return true
        }
        return false
    }

    suspend fun acceptRoomInvite(invite: RoomInviteRecord, profile: PublicProfile): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        if (invite.toUid != uid) return Result.failure(IllegalStateException("Unauthorized"))
        try {
            if (isRoomMissingOrExpired(invite.roomId)) {
                return Result.failure(IllegalStateException("Bàn đã bị xóa."))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
        val joinResult = joinRoomByCode(invite.roomId, profile)
        if (joinResult.isSuccess) {
            try {
                db.collection("room_invites").document(invite.id)
                    .update(
                        mapOf(
                            "status" to "accepted",
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
            } catch (_: Exception) {
            }
            return joinResult
        } else {
            return joinResult
        }
    }

    suspend fun declineRoomInvite(inviteId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "room_invites/$inviteId"
        return try {
            val docRef = db.collection("room_invites").document(inviteId)
            val snap = docRef.get().await()
            val inv = snap.toObject(RoomInviteRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.success(Unit)
            if (inv.toUid != uid) return Result.failure(IllegalStateException("Unauthorized"))
            if (isRoomMissingOrExpired(inv.roomId)) {
                return Result.failure(IllegalStateException("Bàn đã bị xóa."))
            }
            if (inv.status == "pending") {
                docRef.update(
                    mapOf(
                        "status" to "declined",
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun startOnlineMatch(room: GameRoom): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "rooms/${room.id}"
        return try {
            if (uid != room.hostUid) return Result.failure(IllegalStateException("Only host can start"))
            val currentSeats = room.parsedSeats().toMutableList()
            // Auto-fill at least 2 seats if solo host starts immediately
            while (currentSeats.size < 2) {
                val botNum = currentSeats.count { it.bot } + 1
                currentSeats.add(
                    RoomSeat(
                        uid = "bot_${room.id}_$botNum",
                        displayName = "Máy $botNum",
                        avatarId = "tre_xanh",
                        titleId = "nguoi_choi_cham",
                        ready = true,
                        bot = true,
                    )
                )
            }
            val gameType = VietnameseGameType.fromCode(room.gameType)
            val engineSeats = currentSeats.map { s ->
                Triple(s.uid, s.displayName, s.avatarId to s.bot)
            }
            val initialState = VietnameseCardEngine.createNewMatch(
                gameType = gameType,
                difficulty = BotDifficulty.MEDIUM,
                isOnline = true,
                seats = engineSeats,
            )
            db.collection("rooms").document(room.id).update(
                mapOf(
                    "status" to "playing",
                    "winnerUid" to "",
                    "seats" to currentSeats.map { it.toMap() },
                    "gameState" to VietnameseCardEngine.toFirestoreMap(initialState),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitOnlineGameState(roomId: String, newState: GameTableState): Result<Unit> {
        requireUserId()
        val path = "rooms/$roomId"
        return try {
            val winner = newState.winnerUid ?: ""
            val nextStatus = if (winner.isNotBlank()) "finished" else "playing"
            val payload = mutableMapOf<String, Any>(
                "status" to nextStatus,
                "gameState" to VietnameseCardEngine.toFirestoreMap(newState),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (winner.isNotBlank()) {
                payload["winnerUid"] = winner
            }
            db.collection("rooms").document(roomId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun returnRoomToWaiting(room: GameRoom): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "rooms/${room.id}"
        return try {
            if (uid != room.hostUid) return Result.failure(IllegalStateException("Only host can reset room"))
            db.collection("rooms").document(room.id).update(
                mapOf(
                    "status" to "waiting",
                    "winnerUid" to "",
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun leaveRoom(room: GameRoom): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "rooms/${room.id}"
        return try {
            val updatedMembers = room.memberUids.filterNot { it == uid }
            if (updatedMembers.isEmpty()) {
                // Keep room alive in lobby with 0 players; only the creator may delete it
                db.collection("rooms").document(room.id).update(
                    mapOf(
                        "hostUid" to room.resolvedCreatorUid(),
                        "status" to "waiting",
                        "winnerUid" to "",
                        "memberUids" to emptyList<String>(),
                        "seats" to emptyList<Map<String, Any>>(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                val updatedSeats = room.parsedSeats().filterNot { it.uid == uid }.map { it.toMap() }
                val nextHost = if (uid == room.hostUid) updatedMembers.first() else room.hostUid
                db.collection("rooms").document(room.id).update(
                    mapOf(
                        "hostUid" to nextHost,
                        "memberUids" to updatedMembers,
                        "seats" to updatedSeats,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteExpiredEmptyRoom(room: GameRoom): Result<Unit> {
        auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        if (!room.isEmptyOfPlayers()) return Result.success(Unit)
        return try {
            db.collection("rooms").document(room.id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteRoom(room: GameRoom): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "rooms/${room.id}"
        return try {
            if (uid != room.resolvedCreatorUid()) {
                return Result.failure(IllegalStateException("Only the room creator can delete this room"))
            }
            db.collection("rooms").document(room.id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun sendRoomMessage(
        room: GameRoom,
        profile: PublicProfile,
        text: String,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val cleanText = text.trim().take(240)
        if (cleanText.isEmpty()) return Result.failure(IllegalArgumentException("Empty message"))
        val msgId = UUID.randomUUID().toString().replace("-", "").take(20)
        val path = "rooms/${room.id}/messages/$msgId"
        return try {
            val payload = mapOf(
                "senderUid" to uid,
                "senderName" to profile.displayName.ifBlank { "Người chơi" }.take(40),
                "senderAvatarId" to profile.avatarId,
                "text" to cleanText,
                "memberUids" to room.memberUids,
                "createdAt" to FieldValue.serverTimestamp(),
            )
            db.collection("rooms").document(room.id)
                .collection("messages").document(msgId)
                .set(payload).await()

            // Reset if new day (archiving completed-unclaimed history), then increment daily chat counter
            resetDailyMissionsIfNewDay()
            val userRef = db.collection("users").document(uid)
            val today = currentDateKey()
            val snap = userRef.get().await()
            val sameDay = snap.getString("dailyMissionsDate") == today
            val curChats = if (sameDay) (snap.getLong("dailyChatsSent") ?: 0L) + 1L else 1L
            userRef.update(
                mapOf(
                    "dailyMissionsDate" to today,
                    "dailyChatsSent" to curChats,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- GLOBAL CONFIG ---

    suspend fun saveGlobalRankConditions(
        minWinRatePercent: Int,
        minWinStreak: Long,
        rankMinPoints: Map<String, Long>,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "game_config/global"
        return try {
            val existing = fetchGlobalGameConfigSafe()
            val sanitizedRankPoints = rankMinPoints.mapValues { (_, pts) -> pts.coerceIn(0L, 100_000_000L) }
            db.collection("game_config").document("global").set(
                mapOf(
                    "minWinRatePercent" to minWinRatePercent.coerceIn(0, 100),
                    "minWinStreak" to minWinStreak.coerceIn(0L, 50L),
                    "rankMinPoints" to sanitizedRankPoints,
                    "customMissions" to existing.customMissions.take(50),
                    "updatedByUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addCustomDailyMission(mission: DailyMissionDef): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "game_config/global"
        return try {
            val existing = fetchGlobalGameConfigSafe()
            val cleanMission = mission.copy(
                id = mission.id.ifBlank { "custom_${System.currentTimeMillis()}" }.take(64),
                titleVi = mission.titleVi.trim().take(100),
                titleEn = mission.titleEn.trim().ifBlank { mission.titleVi.trim() }.take(100),
                target = mission.target.coerceIn(1, 1000),
                rewardPoints = mission.rewardPoints.coerceIn(1L, 1000L),
                metric = mission.metric.takeIf { it in listOf("games", "wins", "chats") } ?: "games",
                difficultyTier = mission.difficultyTier.coerceIn(1, 4),
            )
            if (cleanMission.titleVi.isBlank()) {
                return Result.failure(IllegalArgumentException("Mission title required"))
            }
            val updatedList = (existing.customMissions + GlobalGameConfig.missionToMap(cleanMission)).take(50)
            db.collection("game_config").document("global").set(
                mapOf(
                    "minWinRatePercent" to existing.minWinRatePercent.coerceIn(0, 100),
                    "minWinStreak" to existing.minWinStreak.coerceIn(0L, 50L),
                    "rankMinPoints" to existing.rankMinPoints,
                    "customMissions" to updatedList,
                    "updatedByUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomDailyMission(missionId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "game_config/global"
        return try {
            val existing = fetchGlobalGameConfigSafe()
            val updatedList = existing.customMissions.filterNot { (it["id"] as? String) == missionId }
            db.collection("game_config").document("global").set(
                mapOf(
                    "minWinRatePercent" to existing.minWinRatePercent.coerceIn(0, 100),
                    "minWinStreak" to existing.minWinStreak.coerceIn(0L, 50L),
                    "rankMinPoints" to existing.rankMinPoints,
                    "customMissions" to updatedList,
                    "updatedByUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}

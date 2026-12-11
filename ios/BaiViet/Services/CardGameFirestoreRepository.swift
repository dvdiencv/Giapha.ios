import BaiVietCore
import FirebaseAuth
import FirebaseCore
import FirebaseFirestore
import Foundation

public struct AlreadyInRoomError: LocalizedError {
    public let room: GameRoom
    public var errorDescription: String? {
        "Bạn đang ở trong bàn \(room.roomName) (\(room.id))"
    }
}

public final class CardGameFirestoreRepository {
    public static let databaseId = "ai-studio-android-bivit-7304d724-5ac3-4277-a050-141ea4c9f853"

    private var db: Firestore? {
        guard FirebaseApp.app() != nil else { return nil }
        return Firestore.firestore(database: Self.databaseId)
    }

    public var currentUserId: String? {
        guard FirebaseApp.app() != nil else { return nil }
        let uid = Auth.auth().currentUser?.uid
        return (uid?.isEmpty == false) ? uid : nil
    }

    private func requireDB() throws -> Firestore {
        guard let db else {
            throw NSError(
                domain: "BaiVietFirestore",
                code: -1,
                userInfo: [NSLocalizedDescriptionKey: "Firebase chưa được cấu hình (thiếu GoogleService-Info.plist)."]
            )
        }
        return db
    }

    private func requireUid() throws -> String {
        guard let uid = currentUserId else {
            throw NSError(
                domain: "BaiVietAuth",
                code: 401,
                userInfo: [NSLocalizedDescriptionKey: "Vui lòng đăng nhập Google trước khi truy cập dữ liệu trực tuyến."]
            )
        }
        return uid
    }

    public func isBotParticipant(uid: String, name: String = "") -> Bool {
        let cleanName = name.trimmingCharacters(in: .whitespacesAndNewlines)
        let lowerName = cleanName.lowercased()
        return uid.lowercased().hasPrefix("bot_") ||
            lowerName == "minh máy" ||
            lowerName == "lan máy" ||
            lowerName == "hùng máy" ||
            lowerName.hasPrefix("máy ") ||
            lowerName == "máy"
    }

    private func isBotOnlyMatchLog(_ log: MatchLog) -> Bool {
        if log.mode.caseInsensitiveCompare("OFFLINE_BOT") == .orderedSame { return true }
        if !log.opponentUids.isEmpty {
            return log.opponentUids.allSatisfy { isBotParticipant(uid: $0) }
        }
        if !log.opponentNames.isEmpty {
            return log.opponentNames.allSatisfy { isBotParticipant(uid: "", name: $0) }
        }
        return false
    }

    public func currentWeekKey(date: Date = Date()) -> String {
        let cal = Calendar.current
        let year = cal.component(.year, from: date)
        let week = cal.component(.weekOfYear, from: date)
        return String(format: "%d-W%02d", year, week)
    }

    public func currentDateKey(date: Date = Date()) -> String {
        let fmt = DateFormatter()
        fmt.locale = Locale(identifier: "en_US_POSIX")
        fmt.dateFormat = "yyyy-MM-dd"
        return fmt.string(from: date)
    }

    // MARK: - Initialization & Observers

    public func ensureUserInitialized(
        displayName: String?,
        email: String?,
        preferredLanguage: String
    ) async throws {
        let db = try requireDB()
        let uid = try requireUid()
        let today = currentDateKey()
        let weekKey = currentWeekKey()

        let userRef = db.collection("users").document(uid)
        let userSnap = try await userRef.getDocument()
        if !userSnap.exists {
            let payload: [String: Any] = [
                "userId": uid,
                "email": String((email ?? "").prefix(160)),
                "language": preferredLanguage == "en" ? "en" : "vi",
                "notificationsEnabled": true,
                "lastDailyClaimDate": "",
                "dailyMissionsDate": today,
                "dailyGamesPlayed": Int64(0),
                "dailyWins": Int64(0),
                "dailyChatsSent": Int64(0),
                "claimedMissionIds": [String](),
                "claimedEventIds": [String](),
                "trackedRankIdx": Int64(0),
                "minorRankUpsEarned": Int64(0),
                "majorRankUpsEarned": Int64(0),
                "minorRankUpsClaimed": Int64(0),
                "majorRankUpsClaimed": Int64(0),
                "claimedRankMissionIds": [String](),
                "createdAt": FieldValue.serverTimestamp(),
                "updatedAt": FieldValue.serverTimestamp(),
            ]
            try await userRef.setData(payload)
        } else {
            _ = try? await resetDailyMissionsIfNewDay()
            let freshSnap = try await userRef.getDocument()
            let data = freshSnap.data(with: .estimate) ?? [:]
            if (data["dailyMissionsDate"] as? String) == today {
                let claimedToday = data["claimedMissionIds"] as? [String] ?? []
                let gamesToday = (data["dailyGamesPlayed"] as? NSNumber)?.int64Value ?? 0
                let winsToday = (data["dailyWins"] as? NSNumber)?.int64Value ?? 0
                let chatsToday = (data["dailyChatsSent"] as? NSNumber)?.int64Value ?? 0
                let config = await fetchGlobalGameConfigSafe()
                let allMissions = GameCatalog.effectiveMissions(config: config)
                for mid in claimedToday {
                    if let def = allMissions.first(where: { $0.id == mid }) {
                        let prog = max(missionProgressForMetric(def.metric, games: gamesToday, wins: winsToday, chats: chatsToday), Int64(def.target))
                        try? await writeMissionLogIfMissing(
                            uid: uid,
                            dateKey: today,
                            missionId: def.id,
                            titleVi: def.titleVi,
                            titleEn: def.titleEn,
                            rewardPoints: def.rewardPoints,
                            progress: prog,
                            target: Int64(def.target),
                            claimed: true
                        )
                    }
                }
                if (data["lastDailyClaimDate"] as? String) == today {
                    try? await writeMissionLogIfMissing(
                        uid: uid,
                        dateKey: today,
                        missionId: "daily_checkin",
                        titleVi: "Điểm Danh Hằng Ngày",
                        titleEn: "Daily Check-In",
                        rewardPoints: 25,
                        progress: 1,
                        target: 1,
                        claimed: true
                    )
                }
            }
        }

        let publicRef = db.collection("public_profiles").document(uid)
        let publicSnap = try await publicRef.getDocument()
        let cleanDisplay = (displayName?.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty == false)
            ? displayName!.trimmingCharacters(in: .whitespacesAndNewlines)
            : "Người chơi"
        let safeName = String(cleanDisplay.prefix(40))
        if !publicSnap.exists {
            let profilePayload: [String: Any] = [
                "userId": uid,
                "displayName": safeName,
                "avatarId": "lac_hong",
                "frameId": "jade_classic",
                "titleId": "tan_thu",
                "points": Int64(100),
                "weeklyPoints": Int64(100),
                "weekKey": weekKey,
                "wins": Int64(0),
                "totalMatches": Int64(0),
                "winStreak": Int64(0),
                "achievements": [String](),
                "showOnLeaderboard": true,
                "createdAt": FieldValue.serverTimestamp(),
                "updatedAt": FieldValue.serverTimestamp(),
            ]
            try await publicRef.setData(profilePayload)
        } else {
            let data = publicSnap.data(with: .estimate) ?? [:]
            if (data["weekKey"] as? String ?? "") != weekKey {
                try await publicRef.updateData([
                    "weekKey": weekKey,
                    "weeklyPoints": Int64(0),
                    "updatedAt": FieldValue.serverTimestamp(),
                ])
            }
        }
        try? await syncRankPromotionProgress(uid: uid)
    }

    public func observeUserAccount(userId: String, onChange: @escaping (UserAccount?) -> Void) -> ListenerRegistration? {
        guard let db, !userId.isEmpty else { return nil }
        return db.collection("users").document(userId).addSnapshotListener { snap, _ in
            guard let snap, snap.exists else {
                onChange(nil)
                return
            }
            onChange(Self.parseUserAccount(docId: snap.documentID, data: snap.data(with: .estimate) ?? [:]))
        }
    }

    public func observePublicProfile(userId: String, onChange: @escaping (PublicProfile?) -> Void) -> ListenerRegistration? {
        guard let db, !userId.isEmpty else { return nil }
        return db.collection("public_profiles").document(userId).addSnapshotListener { snap, _ in
            guard let snap, snap.exists else {
                onChange(nil)
                return
            }
            onChange(Self.parsePublicProfile(docId: snap.documentID, data: snap.data(with: .estimate) ?? [:]))
        }
    }

    public func getPublicProfile(userId: String) async -> PublicProfile? {
        guard let db, !userId.isEmpty, !userId.lowercased().hasPrefix("bot_") else { return nil }
        guard let snap = try? await db.collection("public_profiles").document(userId).getDocument(),
              snap.exists else { return nil }
        return Self.parsePublicProfile(docId: snap.documentID, data: snap.data(with: .estimate) ?? [:])
    }

    public func observeLeaderboard(onChange: @escaping ([PublicProfile]) -> Void) -> ListenerRegistration? {
        guard let db, currentUserId != nil else { return nil }
        return db.collection("public_profiles")
            .whereField("showOnLeaderboard", isEqualTo: true)
            .addSnapshotListener { snap, _ in
                let list = (snap?.documents ?? []).map {
                    Self.parsePublicProfile(docId: $0.documentID, data: $0.data(with: .estimate))
                }.filter { !self.isBotParticipant(uid: $0.userId, name: $0.displayName) }
                onChange(list)
            }
    }

    public func observeMatchLogs(userId: String, onChange: @escaping ([MatchLog]) -> Void) -> ListenerRegistration? {
        guard let db, let signedIn = currentUserId, signedIn == userId else {
            onChange([])
            return nil
        }
        return db.collection("users").document(signedIn).collection("match_logs")
            .order(by: "createdAt", descending: true)
            .limit(to: 50)
            .addSnapshotListener { snap, _ in
                let list = (snap?.documents ?? []).map {
                    Self.parseMatchLog(docId: $0.documentID, data: $0.data(with: .estimate))
                }.filter { ($0.userId.isEmpty || $0.userId == signedIn) && !self.isBotOnlyMatchLog($0) }
                onChange(list)
            }
    }

    public func observeOpponents(userId: String, onChange: @escaping ([OpponentRecord]) -> Void) -> ListenerRegistration? {
        guard let db, let signedIn = currentUserId, signedIn == userId else {
            onChange([])
            return nil
        }
        return db.collection("users").document(signedIn).collection("opponents")
            .order(by: "lastPlayedAt", descending: true)
            .limit(to: 50)
            .addSnapshotListener { snap, _ in
                let list = (snap?.documents ?? []).map {
                    Self.parseOpponent(docId: $0.documentID, data: $0.data(with: .estimate))
                }.filter {
                    !self.isBotParticipant(uid: $0.opponentUid, name: $0.displayName) &&
                        !self.isBotParticipant(uid: $0.id, name: $0.displayName)
                }
                onChange(list)
            }
    }

    public func observeMissionLogs(userId: String, onChange: @escaping ([MissionLog]) -> Void) -> ListenerRegistration? {
        guard let db, !userId.isEmpty else { return nil }
        return db.collection("users").document(userId).collection("mission_logs")
            .order(by: "createdAt", descending: true)
            .limit(to: 100)
            .addSnapshotListener { snap, _ in
                let list = (snap?.documents ?? []).map {
                    Self.parseMissionLog(docId: $0.documentID, data: $0.data(with: .estimate))
                }
                onChange(list)
            }
    }

    public func observeFriendRequests(userId: String, onChange: @escaping ([FriendRequestRecord]) -> Void) -> ListenerRegistration? {
        guard let db, let signedIn = currentUserId, signedIn == userId else {
            onChange([])
            return nil
        }
        return db.collection("friend_requests")
            .whereField("participantUids", arrayContains: signedIn)
            .addSnapshotListener { snap, _ in
                let list = (snap?.documents ?? []).map {
                    Self.parseFriendRequest(docId: $0.documentID, data: $0.data(with: .estimate))
                }.sorted {
                    ($0.updatedAt ?? $0.createdAt ?? .distantPast) > ($1.updatedAt ?? $1.createdAt ?? .distantPast)
                }
                onChange(list)
            }
    }

    public func observeRoomInvites(userId: String, onChange: @escaping ([RoomInviteRecord]) -> Void) -> ListenerRegistration? {
        guard let db, let signedIn = currentUserId, signedIn == userId else {
            onChange([])
            return nil
        }
        return db.collection("room_invites")
            .whereField("participantUids", arrayContains: signedIn)
            .addSnapshotListener { snap, _ in
                let list = (snap?.documents ?? []).map {
                    Self.parseRoomInvite(docId: $0.documentID, data: $0.data(with: .estimate))
                }.sorted {
                    ($0.updatedAt ?? $0.createdAt ?? .distantPast) > ($1.updatedAt ?? $1.createdAt ?? .distantPast)
                }
                onChange(list)
            }
    }

    public func observeGlobalGameConfig(onChange: @escaping (GlobalGameConfig) -> Void) -> ListenerRegistration? {
        guard let db, currentUserId != nil else { return nil }
        return db.collection("game_config").document("global").addSnapshotListener { snap, _ in
            guard let snap, snap.exists else {
                onChange(GlobalGameConfig())
                return
            }
            onChange(Self.parseGlobalGameConfig(docId: snap.documentID, data: snap.data(with: .estimate) ?? [:]))
        }
    }

    public func fetchGlobalGameConfigSafe() async -> GlobalGameConfig {
        guard let db else { return GlobalGameConfig() }
        guard let snap = try? await db.collection("game_config").document("global").getDocument(),
              snap.exists else {
            return GlobalGameConfig()
        }
        return Self.parseGlobalGameConfig(docId: snap.documentID, data: snap.data(with: .estimate) ?? [:])
    }

    private func missionProgressForMetric(_ metric: String, games: Int64, wins: Int64, chats: Int64) -> Int64 {
        switch metric {
        case "wins": return wins
        case "chats": return chats
        default: return games
        }
    }

    private func writeMissionLogIfMissing(
        uid: String,
        dateKey: String,
        missionId: String,
        titleVi: String,
        titleEn: String,
        rewardPoints: Int64,
        progress: Int64,
        target: Int64,
        claimed: Bool
    ) async throws {
        let db = try requireDB()
        let safeDate = dateKey.isEmpty ? currentDateKey() : dateKey
        let rawId = String("\(safeDate)_\(missionId)".replacingOccurrences(of: "[^a-zA-Z0-9_\\-]", with: "_", options: .regularExpression).prefix(128))
        guard !rawId.isEmpty else { return }
        let logRef = db.collection("users").document(uid).collection("mission_logs").document(rawId)
        let snap = try await logRef.getDocument()
        if !snap.exists {
            let payload: [String: Any] = [
                "dateKey": String(safeDate.prefix(20)),
                "missionId": String(missionId.prefix(64)),
                "titleVi": String(titleVi.prefix(100)),
                "titleEn": String(titleEn.prefix(100)),
                "rewardPoints": min(max(rewardPoints, 0), 1000),
                "progress": min(max(progress, 0), 10_000),
                "target": min(max(target, 1), 10_000),
                "claimed": claimed,
                "createdAt": FieldValue.serverTimestamp(),
            ]
            try await logRef.setData(payload)
        }
    }

    @discardableResult
    public func resetDailyMissionsIfNewDay() async throws -> Bool {
        let db = try requireDB()
        let uid = try requireUid()
        let userRef = db.collection("users").document(uid)
        let today = currentDateKey()
        let allMissions = GameCatalog.effectiveMissions(config: await fetchGlobalGameConfigSafe())

        let resultAny = try await db.runTransaction { tx, errorPointer -> Any? in
            let snap: DocumentSnapshot
            do {
                snap = try tx.getDocument(userRef)
            } catch let err as NSError {
                errorPointer?.pointee = err
                return nil
            }
            guard snap.exists, let data = snap.data(with: .estimate) else { return [MissionLog]() }
            let existingDate = data["dailyMissionsDate"] as? String ?? ""
            if existingDate == today { return [MissionLog]() }

            let oldGames = (data["dailyGamesPlayed"] as? NSNumber)?.int64Value ?? 0
            let oldWins = (data["dailyWins"] as? NSNumber)?.int64Value ?? 0
            let oldChats = (data["dailyChatsSent"] as? NSNumber)?.int64Value ?? 0
            let oldClaimed = Set(data["claimedMissionIds"] as? [String] ?? [])

            var completedUnclaimed: [MissionLog] = []
            if !existingDate.isEmpty {
                for m in allMissions {
                    let prog = self.missionProgressForMetric(m.metric, games: oldGames, wins: oldWins, chats: oldChats)
                    if prog >= Int64(m.target) && !oldClaimed.contains(m.id) {
                        completedUnclaimed.append(
                            MissionLog(
                                dateKey: existingDate,
                                missionId: m.id,
                                titleVi: m.titleVi,
                                titleEn: m.titleEn,
                                rewardPoints: m.rewardPoints,
                                progress: min(prog, Int64(m.target)),
                                target: Int64(m.target),
                                claimed: false
                            )
                        )
                    }
                }
            }

            tx.updateData([
                "dailyMissionsDate": today,
                "dailyGamesPlayed": Int64(0),
                "dailyWins": Int64(0),
                "dailyChatsSent": Int64(0),
                "claimedMissionIds": [String](),
                "updatedAt": FieldValue.serverTimestamp(),
            ], forDocument: userRef)
            return completedUnclaimed
        }

        let toArchive = (resultAny as? [MissionLog]) ?? []
        for log in toArchive {
            try? await writeMissionLogIfMissing(
                uid: uid,
                dateKey: log.dateKey,
                missionId: log.missionId,
                titleVi: log.titleVi,
                titleEn: log.titleEn,
                rewardPoints: log.rewardPoints,
                progress: log.progress,
                target: log.target,
                claimed: log.claimed
            )
        }
        return !toArchive.isEmpty
    }

    // MARK: - Rooms Observers

    public func observePublicRooms(onChange: @escaping ([GameRoom]) -> Void) -> ListenerRegistration? {
        guard let db, currentUserId != nil else { return nil }
        return db.collection("rooms")
            .whereField("visibility", isEqualTo: "public")
            .addSnapshotListener { snap, _ in
                let list = (snap?.documents ?? []).map {
                    Self.parseGameRoom(docId: $0.documentID, data: $0.data(with: .estimate))
                }.sorted { ($0.updatedAt ?? .distantPast) > ($1.updatedAt ?? .distantPast) }
                onChange(list)
            }
    }

    public func observeMyRooms(userId: String, onChange: @escaping ([GameRoom]) -> Void) -> ListenerRegistration? {
        guard let db, !userId.isEmpty else { return nil }
        return db.collection("rooms")
            .whereField("memberUids", arrayContains: userId)
            .addSnapshotListener { snap, _ in
                let list = (snap?.documents ?? []).map {
                    Self.parseGameRoom(docId: $0.documentID, data: $0.data(with: .estimate))
                }.sorted { ($0.updatedAt ?? .distantPast) > ($1.updatedAt ?? .distantPast) }
                onChange(list)
            }
    }

    public func observeCreatedRooms(userId: String, onChange: @escaping ([GameRoom]) -> Void) -> ListenerRegistration? {
        guard let db, !userId.isEmpty else { return nil }
        return db.collection("rooms")
            .whereField("creatorUid", isEqualTo: userId)
            .addSnapshotListener { snap, _ in
                let list = (snap?.documents ?? []).map {
                    Self.parseGameRoom(docId: $0.documentID, data: $0.data(with: .estimate))
                }.sorted { ($0.updatedAt ?? .distantPast) > ($1.updatedAt ?? .distantPast) }
                onChange(list)
            }
    }

    public func observeRoom(roomId: String, onChange: @escaping (GameRoom?) -> Void) -> ListenerRegistration? {
        guard let db, currentUserId != nil, !roomId.isEmpty else { return nil }
        return db.collection("rooms").document(roomId).addSnapshotListener { snap, _ in
            guard let snap, snap.exists else {
                onChange(nil)
                return
            }
            onChange(Self.parseGameRoom(docId: snap.documentID, data: snap.data(with: .estimate) ?? [:]))
        }
    }

    public func observeRoomMessages(roomId: String, currentUserId: String, onChange: @escaping ([RoomMessage]) -> Void) -> ListenerRegistration? {
        guard let db, !roomId.isEmpty, !currentUserId.isEmpty else { return nil }
        return db.collection("rooms").document(roomId).collection("messages")
            .whereField("memberUids", arrayContains: currentUserId)
            .addSnapshotListener { snap, _ in
                let list = (snap?.documents ?? []).map {
                    Self.parseRoomMessage(docId: $0.documentID, data: $0.data(with: .estimate))
                }.sorted { ($0.createdAt ?? .distantFuture) < ($1.createdAt ?? .distantFuture) }
                onChange(list)
            }
    }

    // MARK: - Profile & Match Recording

    public func updateProfileCustomization(
        displayName: String,
        avatarId: String,
        frameId: String,
        titleId: String,
        showOnLeaderboard: Bool
    ) async throws {
        let db = try requireDB()
        let uid = try requireUid()
        let cleanName = String(displayName.trimmingCharacters(in: .whitespacesAndNewlines).prefix(40))
        guard !cleanName.isEmpty else {
            throw NSError(domain: "BaiViet", code: 400, userInfo: [NSLocalizedDescriptionKey: "Tên hiển thị không được để trống"])
        }
        try await db.collection("public_profiles").document(uid).updateData([
            "displayName": cleanName,
            "avatarId": avatarId,
            "frameId": frameId,
            "titleId": titleId,
            "showOnLeaderboard": showOnLeaderboard,
            "updatedAt": FieldValue.serverTimestamp(),
        ])
    }

    public func updateUserPreferences(language: String, notificationsEnabled: Bool) async throws {
        let db = try requireDB()
        let uid = try requireUid()
        try await db.collection("users").document(uid).updateData([
            "language": language == "en" ? "en" : "vi",
            "notificationsEnabled": notificationsEnabled,
            "updatedAt": FieldValue.serverTimestamp(),
        ])
    }

    @discardableResult
    public func recordMatchResult(
        gameType: VietnameseGameType,
        mode: String,
        difficulty: BotDifficulty,
        won: Bool,
        pointsDelta: Int64,
        opponents: [(uid: String, name: String, avatarId: String)],
        summaryNote: String,
        roundsPlayed: Int64,
        durationSeconds: Int64
    ) async throws -> [String] {
        let db = try requireDB()
        let uid = try requireUid()
        let matchId = String(UUID().uuidString.replacingOccurrences(of: "-", with: "").prefix(20))
        let humanOpponents = opponents.filter { !isBotParticipant(uid: $0.uid, name: $0.name) }
        let isHumanMatch = (mode != "OFFLINE_BOT") && !humanOpponents.isEmpty
        let countsForRanking = isHumanMatch
        let effectivePointsDelta: Int64 = countsForRanking ? min(max(pointsDelta, 0), 1000) : 0

        if isHumanMatch {
            let logPayload: [String: Any] = [
                "userId": uid,
                "gameType": gameType.code,
                "mode": mode,
                "difficulty": mode == "ONLINE" ? "NONE" : difficulty.code,
                "won": won,
                "pointsDelta": effectivePointsDelta,
                "opponentNames": Array(opponents.map { String($0.name.prefix(40)) }.prefix(5)),
                "opponentUids": Array(opponents.map { String($0.uid.prefix(128)) }.prefix(5)),
                "summaryNote": String(summaryNote.prefix(160)),
                "roundsPlayed": max(roundsPlayed, 1),
                "durationSeconds": max(durationSeconds, 0),
                "createdAt": FieldValue.serverTimestamp(),
            ]
            try await db.collection("users").document(uid).collection("match_logs").document(matchId).setData(logPayload)
        }

        var unlockedNow: [String] = []
        if countsForRanking {
            let profileRef = db.collection("public_profiles").document(uid)
            let snap = try await profileRef.getDocument()
            let data = snap.data(with: .estimate) ?? [:]
            let curPoints = (data["points"] as? NSNumber)?.int64Value ?? 0
            let curWeekly = (data["weeklyPoints"] as? NSNumber)?.int64Value ?? 0
            let curWins = (data["wins"] as? NSNumber)?.int64Value ?? 0
            let curMatches = (data["totalMatches"] as? NSNumber)?.int64Value ?? 0
            let curStreak = (data["winStreak"] as? NSNumber)?.int64Value ?? 0
            var existingAch = Set(data["achievements"] as? [String] ?? [])

            let newPoints = curPoints + effectivePointsDelta
            let newWeekly = curWeekly + effectivePointsDelta
            let newWins = won ? curWins + 1 : curWins
            let newMatches = curMatches + 1
            let newStreak = won ? curStreak + 1 : 0

            func unlock(_ id: String) {
                if existingAch.insert(id).inserted { unlockedNow.append(id) }
            }
            if newWins >= 1 { unlock("first_win") }
            if newStreak >= 3 { unlock("streak_3") }
            if newStreak >= 5 { unlock("streak_5") }
            if mode == "ONLINE" { unlock("online_social") }
            if newPoints >= 500 { unlock("point_500") }
            if newPoints >= 2000 { unlock("point_2000") }
            if newPoints >= 5000 { unlock("point_5000") }
            if newMatches >= 20 { unlock("veteran_20") }
            if newMatches >= 50 { unlock("veteran_50") }

            try await profileRef.updateData([
                "points": newPoints,
                "weeklyPoints": newWeekly,
                "weekKey": currentWeekKey(),
                "wins": newWins,
                "totalMatches": newMatches,
                "winStreak": newStreak,
                "achievements": Array(existingAch.prefix(30)),
                "updatedAt": FieldValue.serverTimestamp(),
            ])
            try? await syncRankPromotionProgress(uid: uid)
        }

        try? await recordDailyMissionMatchProgress(won: won)

        for opp in humanOpponents {
            let cleanOppId = String(opp.uid.replacingOccurrences(of: "[^a-zA-Z0-9_\\-]", with: "_", options: .regularExpression).prefix(64))
            guard !cleanOppId.isEmpty else { continue }
            let oppRef = db.collection("users").document(uid).collection("opponents").document(cleanOppId)
            let oppSnap = try await oppRef.getDocument()
            if oppSnap.exists {
                let d = oppSnap.data(with: .estimate) ?? [:]
                let prevMatches = (d["matchesPlayed"] as? NSNumber)?.int64Value ?? 0
                let prevWins = (d["winsAgainst"] as? NSNumber)?.int64Value ?? 0
                try await oppRef.updateData([
                    "displayName": String(opp.name.prefix(40)),
                    "avatarId": String(opp.avatarId.prefix(40)),
                    "matchesPlayed": prevMatches + 1,
                    "winsAgainst": prevWins + (won ? 1 : 0),
                    "lastPlayedAt": FieldValue.serverTimestamp(),
                ])
            } else {
                try await oppRef.setData([
                    "opponentUid": cleanOppId,
                    "displayName": String(opp.name.prefix(40)),
                    "avatarId": String(opp.avatarId.prefix(40)),
                    "titleId": "tan_thu",
                    "matchesPlayed": Int64(1),
                    "winsAgainst": Int64(won ? 1 : 0),
                    "friend": false,
                    "lastPlayedAt": FieldValue.serverTimestamp(),
                    "createdAt": FieldValue.serverTimestamp(),
                ])
            }
        }
        return unlockedNow
    }

    public func recordDailyMissionMatchProgress(won: Bool) async throws {
        let db = try requireDB()
        let uid = try requireUid()
        _ = try? await resetDailyMissionsIfNewDay()
        let userRef = db.collection("users").document(uid)
        let today = currentDateKey()
        let snap = try await userRef.getDocument()
        let data = snap.data(with: .estimate) ?? [:]
        let isSameDay = (data["dailyMissionsDate"] as? String) == today
        let gamesToday = isSameDay ? ((data["dailyGamesPlayed"] as? NSNumber)?.int64Value ?? 0) + 1 : 1
        let winsToday = isSameDay ? ((data["dailyWins"] as? NSNumber)?.int64Value ?? 0) + (won ? 1 : 0) : (won ? 1 : 0)
        let chatsToday = isSameDay ? ((data["dailyChatsSent"] as? NSNumber)?.int64Value ?? 0) : 0
        let claimedToday = isSameDay ? (data["claimedMissionIds"] as? [String] ?? []) : []

        try await userRef.updateData([
            "dailyMissionsDate": today,
            "dailyGamesPlayed": gamesToday,
            "dailyWins": winsToday,
            "dailyChatsSent": chatsToday,
            "claimedMissionIds": claimedToday,
            "updatedAt": FieldValue.serverTimestamp(),
        ])
    }

    // MARK: - Friends & Opponents

    public func sendFriendRequest(myProfile: PublicProfile, targetProfile: PublicProfile) async throws -> String {
        let db = try requireDB()
        let uid = try requireUid()
        let targetUid = targetProfile.userId.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !targetUid.isEmpty, targetUid != uid, !isBotParticipant(uid: targetUid, name: targetProfile.displayName) else {
            throw NSError(domain: "BaiViet", code: 400, userInfo: [NSLocalizedDescriptionKey: "Người chơi không hợp lệ"])
        }
        let sortedIds = [uid, targetUid].sorted()
        let requestId = String(
            sortedIds.joined(separator: "_")
                .replacingOccurrences(of: "[^a-zA-Z0-9_\\-]", with: "_", options: .regularExpression)
                .prefix(128)
        )
        let docRef = db.collection("friend_requests").document(requestId)
        let snap = try await docRef.getDocument()

        let myName = String((myProfile.displayName.isEmpty ? "Người chơi" : myProfile.displayName).prefix(40))
        let myAvatar = String((myProfile.avatarId.isEmpty ? "lac_hong" : myProfile.avatarId).prefix(40))
        let myTitle = String((myProfile.titleId.isEmpty ? "tan_thu" : myProfile.titleId).prefix(50))
        let targetName = String((targetProfile.displayName.isEmpty ? "Người chơi" : targetProfile.displayName).prefix(40))
        let targetAvatar = String((targetProfile.avatarId.isEmpty ? "lac_hong" : targetProfile.avatarId).prefix(40))
        let targetTitle = String((targetProfile.titleId.isEmpty ? "tan_thu" : targetProfile.titleId).prefix(50))

        if snap.exists {
            let status = (snap.data(with: .estimate)?["status"] as? String) ?? "pending"
            if status == "accepted" { return "already_friends" }
            if status == "pending" { return "already_pending" }
            try await docRef.updateData([
                "fromUid": uid,
                "fromName": myName,
                "fromAvatarId": myAvatar,
                "fromTitleId": myTitle,
                "toUid": targetUid,
                "toName": targetName,
                "toAvatarId": targetAvatar,
                "toTitleId": targetTitle,
                "status": "pending",
                "updatedAt": FieldValue.serverTimestamp(),
            ])
            return "sent"
        } else {
            try await docRef.setData([
                "fromUid": uid,
                "fromName": myName,
                "fromAvatarId": myAvatar,
                "fromTitleId": myTitle,
                "toUid": targetUid,
                "toName": targetName,
                "toAvatarId": targetAvatar,
                "toTitleId": targetTitle,
                "participantUids": sortedIds,
                "status": "pending",
                "createdAt": FieldValue.serverTimestamp(),
                "updatedAt": FieldValue.serverTimestamp(),
            ])
            return "sent"
        }
    }

    public func respondToFriendRequest(requestId: String, accept: Bool) async throws {
        let db = try requireDB()
        let uid = try requireUid()
        let docRef = db.collection("friend_requests").document(requestId)
        let snap = try await docRef.getDocument()
        let data = snap.data(with: .estimate) ?? [:]
        guard snap.exists, (data["toUid"] as? String) == uid else {
            throw NSError(domain: "BaiViet", code: 403, userInfo: [NSLocalizedDescriptionKey: "Chỉ người nhận mới có thể phản hồi lời mời."])
        }
        guard (data["status"] as? String) == "pending" else { return }
        try await docRef.updateData([
            "status": accept ? "accepted" : "declined",
            "updatedAt": FieldValue.serverTimestamp(),
        ])
    }

    public func removeFriendOrCancelRequest(requestId: String) async throws {
        let db = try requireDB()
        let uid = try requireUid()
        let docRef = db.collection("friend_requests").document(requestId)
        let snap = try await docRef.getDocument()
        guard snap.exists else { return }
        let participants = snap.data(with: .estimate)?["participantUids"] as? [String] ?? []
        guard participants.contains(uid) else {
            throw NSError(domain: "BaiViet", code: 403, userInfo: [NSLocalizedDescriptionKey: "Không có quyền thao tác"])
        }
        try await docRef.delete()
    }

    // MARK: - Missions, Events & Rank Promotion

    public func claimDailyCheckIn(bonusPoints: Int64 = 25) async throws {
        let db = try requireDB()
        let uid = try requireUid()
        let today = currentDateKey()
        let userRef = db.collection("users").document(uid)
        let snap = try await userRef.getDocument()
        if (snap.data(with: .estimate)?["lastDailyClaimDate"] as? String) == today {
            throw NSError(domain: "BaiViet", code: 409, userInfo: [NSLocalizedDescriptionKey: "Hôm nay bạn đã điểm danh rồi."])
        }
        try await userRef.updateData([
            "lastDailyClaimDate": today,
            "updatedAt": FieldValue.serverTimestamp(),
        ])
        try await awardPoints(uid: uid, delta: bonusPoints)
        try? await writeMissionLogIfMissing(
            uid: uid,
            dateKey: today,
            missionId: "daily_checkin",
            titleVi: "Điểm Danh Hằng Ngày",
            titleEn: "Daily Check-In",
            rewardPoints: bonusPoints,
            progress: 1,
            target: 1,
            claimed: true
        )
    }

    public func claimDailyMission(missionId: String, rewardPoints: Int64) async throws {
        let db = try requireDB()
        let uid = try requireUid()
        let today = currentDateKey()
        _ = try? await resetDailyMissionsIfNewDay()
        let userRef = db.collection("users").document(uid)
        let snap = try await userRef.getDocument()
        let data = snap.data(with: .estimate) ?? [:]
        let sameDay = (data["dailyMissionsDate"] as? String) == today
        let claimed = sameDay ? (data["claimedMissionIds"] as? [String] ?? []) : []
        if claimed.contains(missionId) {
            throw NSError(domain: "BaiViet", code: 409, userInfo: [NSLocalizedDescriptionKey: "Đã nhận thưởng nhiệm vụ này."])
        }
        let gamesToday = sameDay ? ((data["dailyGamesPlayed"] as? NSNumber)?.int64Value ?? 0) : 0
        let winsToday = sameDay ? ((data["dailyWins"] as? NSNumber)?.int64Value ?? 0) : 0
        let chatsToday = sameDay ? ((data["dailyChatsSent"] as? NSNumber)?.int64Value ?? 0) : 0
        let allMissions = GameCatalog.effectiveMissions(config: await fetchGlobalGameConfigSafe())
        let missionDef = allMissions.first(where: { $0.id == missionId })
        let actualProgress = missionDef.map { missionProgressForMetric($0.metric, games: gamesToday, wins: winsToday, chats: chatsToday) } ?? 1
        if let missionDef, actualProgress < Int64(missionDef.target) {
            throw NSError(domain: "BaiViet", code: 400, userInfo: [NSLocalizedDescriptionKey: "Nhiệm vụ chưa đủ tiến độ hôm nay."])
        }
        let updated = Array(Set(claimed + [missionId]).prefix(100))
        try await userRef.updateData([
            "dailyMissionsDate": today,
            "claimedMissionIds": updated,
            "updatedAt": FieldValue.serverTimestamp(),
        ])
        let pts = missionDef?.rewardPoints ?? rewardPoints
        try await awardPoints(uid: uid, delta: pts)
        try? await writeMissionLogIfMissing(
            uid: uid,
            dateKey: today,
            missionId: missionId,
            titleVi: missionDef?.titleVi ?? missionId,
            titleEn: missionDef?.titleEn ?? missionId,
            rewardPoints: pts,
            progress: max(actualProgress, Int64(missionDef?.target ?? 1)),
            target: Int64(missionDef?.target ?? 1),
            claimed: true
        )
    }

    public func claimHolidayEvent(eventId: String, rewardPoints: Int64) async throws {
        let db = try requireDB()
        let uid = try requireUid()
        let userRef = db.collection("users").document(uid)
        let snap = try await userRef.getDocument()
        let claimed = snap.data(with: .estimate)?["claimedEventIds"] as? [String] ?? []
        if claimed.contains(eventId) {
            throw NSError(domain: "BaiViet", code: 409, userInfo: [NSLocalizedDescriptionKey: "Bạn đã nhận quà sự kiện này."])
        }
        let updated = Array((claimed + [eventId]).prefix(30))
        try await userRef.updateData([
            "claimedEventIds": updated,
            "updatedAt": FieldValue.serverTimestamp(),
        ])
        try await awardPoints(uid: uid, delta: rewardPoints)
        let eventDef = GameCatalog.currentHolidayEvents().first(where: { $0.id == eventId })
        try? await writeMissionLogIfMissing(
            uid: uid,
            dateKey: currentDateKey(),
            missionId: eventId,
            titleVi: eventDef?.titleVi ?? eventId,
            titleEn: eventDef?.titleEn ?? eventId,
            rewardPoints: rewardPoints,
            progress: 1,
            target: 1,
            claimed: true
        )
    }

    public func syncRankPromotionProgress(uid passedUid: String? = nil) async throws {
        let db = try requireDB()
        let uid = try passedUid ?? requireUid()
        let userRef = db.collection("users").document(uid)
        let profileRef = db.collection("public_profiles").document(uid)
        let profileSnap = try await profileRef.getDocument()
        guard profileSnap.exists, let pData = profileSnap.data(with: .estimate) else { return }

        let points = (pData["points"] as? NSNumber)?.int64Value ?? 0
        let wins = (pData["wins"] as? NSNumber)?.int64Value ?? 0
        let totalMatches = (pData["totalMatches"] as? NSNumber)?.int64Value ?? 0
        let winStreak = (pData["winStreak"] as? NSNumber)?.int64Value ?? 0
        let config = await fetchGlobalGameConfigSafe()
        let currentIdx = GameCatalog.rankIndexFor(
            points: points,
            wins: wins,
            totalMatches: totalMatches,
            winStreak: winStreak,
            config: config
        )

        _ = try await db.runTransaction { tx, errorPointer -> Any? in
            let userSnap: DocumentSnapshot
            do {
                userSnap = try tx.getDocument(userRef)
            } catch let err as NSError {
                errorPointer?.pointee = err
                return nil
            }
            guard userSnap.exists, let uData = userSnap.data(with: .estimate) else { return nil }
            let rawTracked = (uData["trackedRankIdx"] as? NSNumber)?.int64Value
            if rawTracked == nil || rawTracked! < 0 {
                let curMinor = max((uData["minorRankUpsEarned"] as? NSNumber)?.int64Value ?? 0, 0)
                let curMajor = max((uData["majorRankUpsEarned"] as? NSNumber)?.int64Value ?? 0, 0)
                let curMinorClaim = max((uData["minorRankUpsClaimed"] as? NSNumber)?.int64Value ?? 0, 0)
                let curMajorClaim = max((uData["majorRankUpsClaimed"] as? NSNumber)?.int64Value ?? 0, 0)
                tx.updateData([
                    "trackedRankIdx": Int64(currentIdx),
                    "minorRankUpsEarned": curMinor,
                    "majorRankUpsEarned": curMajor,
                    "minorRankUpsClaimed": curMinorClaim,
                    "majorRankUpsClaimed": curMajorClaim,
                    "updatedAt": FieldValue.serverTimestamp(),
                ], forDocument: userRef)
                return nil
            }
            let trackedInt = Int(rawTracked!)
            let delta = GameCatalog.calculateRankPromotionDelta(
                previousHighestIdx: trackedInt,
                currentIdx: currentIdx,
                config: config
            )
            if delta.minorCount > 0 || delta.majorCount > 0 || delta.newHighestIdx > trackedInt {
                let curMinor = (uData["minorRankUpsEarned"] as? NSNumber)?.int64Value ?? 0
                let curMajor = (uData["majorRankUpsEarned"] as? NSNumber)?.int64Value ?? 0
                tx.updateData([
                    "trackedRankIdx": Int64(delta.newHighestIdx),
                    "minorRankUpsEarned": min(max(curMinor + Int64(delta.minorCount), 0), 10_000),
                    "majorRankUpsEarned": min(max(curMajor + Int64(delta.majorCount), 0), 10_000),
                    "updatedAt": FieldValue.serverTimestamp(),
                ], forDocument: userRef)
            }
            return nil
        }
    }

    public func claimRankUpMission(missionId: String) async throws {
        let db = try requireDB()
        let uid = try requireUid()
        let config = await fetchGlobalGameConfigSafe()
        guard let def = GameCatalog.rankUpMissions(config: config).first(where: { $0.id == missionId }) else {
            throw NSError(domain: "BaiViet", code: 404, userInfo: [NSLocalizedDescriptionKey: "Không tìm thấy nhiệm vụ thăng hạng."])
        }
        try await syncRankPromotionProgress(uid: uid)
        let userRef = db.collection("users").document(uid)

        _ = try await db.runTransaction { tx, errorPointer -> Any? in
            let snap: DocumentSnapshot
            do {
                snap = try tx.getDocument(userRef)
            } catch let err as NSError {
                errorPointer?.pointee = err
                return nil
            }
            guard snap.exists, let uData = snap.data(with: .estimate) else {
                errorPointer?.pointee = NSError(domain: "BaiViet", code: 404, userInfo: [NSLocalizedDescriptionKey: "Tài khoản chưa được khởi tạo."])
                return nil
            }
            let claimedList = uData["claimedRankMissionIds"] as? [String] ?? []
            if claimedList.contains(missionId) {
                errorPointer?.pointee = NSError(domain: "BaiViet", code: 409, userInfo: [NSLocalizedDescriptionKey: "Bạn đã nhận thưởng nhiệm vụ này rồi."])
                return nil
            }
            let highestIdx = (uData["trackedRankIdx"] as? NSNumber)?.intValue ?? 0
            if highestIdx < def.targetIdx {
                errorPointer?.pointee = NSError(domain: "BaiViet", code: 400, userInfo: [NSLocalizedDescriptionKey: "Chưa đạt mốc \(def.toTier.nameVi) để nhận thưởng."])
                return nil
            }
            tx.updateData([
                "claimedRankMissionIds": claimedList + [missionId],
                "updatedAt": FieldValue.serverTimestamp(),
            ], forDocument: userRef)
            return nil
        }

        try await awardPoints(uid: uid, delta: def.rewardPoints)
        try? await writeMissionLogIfMissing(
            uid: uid,
            dateKey: currentDateKey(),
            missionId: def.id,
            titleVi: def.titleVi(),
            titleEn: def.titleEn(),
            rewardPoints: def.rewardPoints,
            progress: 1,
            target: 1,
            claimed: true
        )
    }

    private func awardPoints(uid: String, delta: Int64) async throws {
        let db = try requireDB()
        let profileRef = db.collection("public_profiles").document(uid)
        let snap = try await profileRef.getDocument()
        let data = snap.data(with: .estimate) ?? [:]
        let pts = (data["points"] as? NSNumber)?.int64Value ?? 0
        let wk = (data["weeklyPoints"] as? NSNumber)?.int64Value ?? 0
        try await profileRef.updateData([
            "points": pts + delta,
            "weeklyPoints": wk + delta,
            "weekKey": currentWeekKey(),
            "updatedAt": FieldValue.serverTimestamp(),
        ])
        try? await syncRankPromotionProgress(uid: uid)
    }

    // MARK: - Online Rooms & Realtime Chat

    public func findActiveJoinedRoom(userId: String? = nil) async -> GameRoom? {
        guard let db else { return nil }
        guard let uid = userId ?? currentUserId, !uid.isEmpty else { return nil }
        guard let snap = try? await db.collection("rooms")
            .whereField("memberUids", arrayContains: uid)
            .limit(to: 1)
            .getDocuments(),
              let doc = snap.documents.first else {
            return nil
        }
        return Self.parseGameRoom(docId: doc.documentID, data: doc.data(with: .estimate))
    }

    public func createRoom(
        gameType: VietnameseGameType,
        visibility: String,
        maxPlayers: Int,
        betPoints: Int64,
        profile: PublicProfile
    ) async throws -> String {
        let db = try requireDB()
        let uid = try requireUid()
        if let existing = await findActiveJoinedRoom(userId: uid) {
            throw AlreadyInRoomError(room: existing)
        }
        let roomCode = "BV\(Int.random(in: 1000...9999))"
        let seat = RoomSeat(
            uid: uid,
            displayName: profile.displayName.isEmpty ? "Chủ bàn" : profile.displayName,
            avatarId: profile.avatarId,
            titleId: profile.titleId,
            ready: true,
            bot: false
        )
        let safeBet = min(max(betPoints, 0), 1000)
        let payload: [String: Any] = [
            "hostUid": uid,
            "creatorUid": uid,
            "roomName": String("Bàn \(gameType.titleVi)".prefix(40)),
            "gameType": gameType.code,
            "visibility": visibility == "private" ? "private" : "public",
            "status": "waiting",
            "maxPlayers": Int64(min(max(maxPlayers, 2), 4)),
            "betPoints": safeBet,
            "memberUids": [uid],
            "seats": [seat.toMap()],
            "createdAt": FieldValue.serverTimestamp(),
            "updatedAt": FieldValue.serverTimestamp(),
        ]
        try await db.collection("rooms").document(roomCode).setData(payload)
        return roomCode
    }

    public func joinRoomByCode(roomCodeInput: String, profile: PublicProfile) async throws -> String {
        let db = try requireDB()
        let uid = try requireUid()
        let clean = roomCodeInput
            .trimmingCharacters(in: .whitespacesAndNewlines)
            .uppercased(with: Locale(identifier: "en_US_POSIX"))
            .replacingOccurrences(of: "[^A-Z0-9_\\-]", with: "", options: .regularExpression)
        guard !clean.isEmpty else {
            throw NSError(domain: "BaiViet", code: 400, userInfo: [NSLocalizedDescriptionKey: "Mã bàn không hợp lệ"])
        }
        if let existing = await findActiveJoinedRoom(userId: uid), existing.id != clean {
            throw AlreadyInRoomError(room: existing)
        }
        let docRef = db.collection("rooms").document(clean)
        let snap = try await docRef.getDocument()
        guard snap.exists else {
            throw NSError(domain: "BaiViet", code: 404, userInfo: [NSLocalizedDescriptionKey: "Không tìm thấy bàn chơi \(clean)"])
        }
        let room = Self.parseGameRoom(docId: snap.documentID, data: snap.data(with: .estimate) ?? [:])
        if room.isEmptyAndExpired() {
            try? await deleteExpiredEmptyRoom(room: room)
            throw NSError(domain: "BaiViet", code: 410, userInfo: [NSLocalizedDescriptionKey: "Bàn đã tự động xóa do trống người chơi quá 30 phút."])
        }
        if room.memberUids.contains(uid) { return clean }
        if room.status != "waiting" && room.status != "finished" {
            throw NSError(domain: "BaiViet", code: 409, userInfo: [NSLocalizedDescriptionKey: "Ván đấu đã bắt đầu"])
        }
        if Int64(room.memberUids.count) >= room.maxPlayers {
            throw NSError(domain: "BaiViet", code: 409, userInfo: [NSLocalizedDescriptionKey: "Bàn đã đủ người"])
        }

        let newSeat = RoomSeat(
            uid: uid,
            displayName: profile.displayName.isEmpty ? "Người chơi" : profile.displayName,
            avatarId: profile.avatarId,
            titleId: profile.titleId,
            ready: true,
            bot: false
        )
        let updatedMembers = room.memberUids + [uid]
        let updatedSeats = room.rawSeats + [newSeat.toMap()]
        let nextHost = room.memberUids.isEmpty ? uid : room.hostUid
        try await docRef.updateData([
            "hostUid": nextHost,
            "memberUids": updatedMembers,
            "seats": updatedSeats,
            "updatedAt": FieldValue.serverTimestamp(),
        ])
        return clean
    }

    public func addBotToRoom(room: GameRoom) async throws {
        let db = try requireDB()
        let uid = try requireUid()
        guard uid == room.hostUid else {
            throw NSError(domain: "BaiViet", code: 403, userInfo: [NSLocalizedDescriptionKey: "Chỉ chủ bàn mới thêm được Máy"])
        }
        let currentSeats = room.parsedSeats()
        guard Int64(currentSeats.count) < room.maxPlayers else {
            throw NSError(domain: "BaiViet", code: 409, userInfo: [NSLocalizedDescriptionKey: "Bàn đã đầy"])
        }
        let botNum = currentSeats.filter(\.bot).count + 1
        let botAvatar = GameCatalog.avatars[(botNum + 2) % GameCatalog.avatars.count].id
        let botSeat = RoomSeat(
            uid: "bot_\(room.id)_\(botNum)",
            displayName: "Máy \(botNum)",
            avatarId: botAvatar,
            titleId: "nguoi_choi_cham",
            ready: true,
            bot: true
        )
        try await db.collection("rooms").document(room.id).updateData([
            "seats": room.rawSeats + [botSeat.toMap()],
            "updatedAt": FieldValue.serverTimestamp(),
        ])
    }

    public func removeBotFromRoom(room: GameRoom, botUid: String) async throws {
        let db = try requireDB()
        let uid = try requireUid()
        guard uid == room.hostUid, room.status == "waiting" else { return }
        let updatedSeats = room.parsedSeats()
            .filter { !($0.uid == botUid && $0.bot) }
            .map { $0.toMap() }
        try await db.collection("rooms").document(room.id).updateData([
            "seats": updatedSeats,
            "updatedAt": FieldValue.serverTimestamp(),
        ])
    }

    public func sendRoomInvite(room: GameRoom, myProfile: PublicProfile, player: PublicProfile) async throws {
        let db = try requireDB()
        let uid = try requireUid()
        let targetUid = player.userId.trimmingCharacters(in: .whitespacesAndNewlines)
        guard uid == room.hostUid else {
            throw NSError(domain: "BaiViet", code: 403, userInfo: [NSLocalizedDescriptionKey: "Chỉ chủ bàn mới mời được người chơi"])
        }
        guard room.status == "waiting" else {
            throw NSError(domain: "BaiViet", code: 409, userInfo: [NSLocalizedDescriptionKey: "Bàn đang chơi"])
        }
        guard !targetUid.isEmpty, targetUid != uid, !isBotParticipant(uid: targetUid, name: player.displayName) else {
            throw NSError(domain: "BaiViet", code: 400, userInfo: [NSLocalizedDescriptionKey: "Người chơi không hợp lệ"])
        }
        if room.memberUids.contains(targetUid) { return }
        guard Int64(room.parsedSeats().count) < room.maxPlayers else {
            throw NSError(domain: "BaiViet", code: 409, userInfo: [NSLocalizedDescriptionKey: "Bàn đã đầy"])
        }

        let inviteId = String("\(room.id)_\(uid)_\(targetUid)".replacingOccurrences(of: "[^a-zA-Z0-9_\\-]", with: "_", options: .regularExpression).prefix(128))
        let docRef = db.collection("room_invites").document(inviteId)
        let existing = try await docRef.getDocument()
        let myName = String((myProfile.displayName.isEmpty ? "Chủ bàn" : myProfile.displayName).prefix(40))
        let myAvatar = String((myProfile.avatarId.isEmpty ? "lac_hong" : myProfile.avatarId).prefix(40))
        let targetName = String((player.displayName.isEmpty ? "Người chơi" : player.displayName).prefix(40))
        let safeRoomName = String((room.roomName.isEmpty ? "Bàn \(room.id)" : room.roomName).prefix(40))

        if existing.exists {
            try await docRef.updateData([
                "roomName": safeRoomName,
                "gameType": room.gameType,
                "betPoints": min(max(room.betPoints, 0), 1000),
                "fromName": myName,
                "fromAvatarId": myAvatar,
                "toName": targetName,
                "status": "pending",
                "updatedAt": FieldValue.serverTimestamp(),
            ])
        } else {
            try await docRef.setData([
                "roomId": String(room.id.prefix(64)),
                "roomName": safeRoomName,
                "gameType": room.gameType,
                "betPoints": min(max(room.betPoints, 0), 1000),
                "fromUid": uid,
                "fromName": myName,
                "fromAvatarId": myAvatar,
                "toUid": targetUid,
                "toName": targetName,
                "participantUids": [uid, targetUid],
                "status": "pending",
                "createdAt": FieldValue.serverTimestamp(),
                "updatedAt": FieldValue.serverTimestamp(),
            ])
        }
    }

    private func isRoomMissingOrExpired(_ roomId: String) async -> Bool {
        guard let db else { return true }
        let cleanId = roomId.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !cleanId.isEmpty, cleanId.count <= 128 else { return true }
        guard let snap = try? await db.collection("rooms").document(cleanId).getDocument(), snap.exists else {
            return true
        }
        let room = Self.parseGameRoom(docId: snap.documentID, data: snap.data(with: .estimate) ?? [:])
        if room.isEmptyAndExpired() {
            try? await deleteExpiredEmptyRoom(room: room)
            return true
        }
        return false
    }

    public func acceptRoomInvite(invite: RoomInviteRecord, profile: PublicProfile) async throws -> String {
        let db = try requireDB()
        let uid = try requireUid()
        guard invite.toUid == uid else {
            throw NSError(domain: "BaiViet", code: 403, userInfo: [NSLocalizedDescriptionKey: "Không có quyền"])
        }
        if await isRoomMissingOrExpired(invite.roomId) {
            throw NSError(domain: "BaiViet", code: 410, userInfo: [NSLocalizedDescriptionKey: "Bàn đã bị xóa."])
        }
        let code = try await joinRoomByCode(roomCodeInput: invite.roomId, profile: profile)
        try? await db.collection("room_invites").document(invite.id).updateData([
            "status": "accepted",
            "updatedAt": FieldValue.serverTimestamp(),
        ])
        return code
    }

    public func declineRoomInvite(inviteId: String) async throws {
        let db = try requireDB()
        let uid = try requireUid()
        let docRef = db.collection("room_invites").document(inviteId)
        let snap = try await docRef.getDocument()
        guard snap.exists else { return }
        let inv = Self.parseRoomInvite(docId: snap.documentID, data: snap.data(with: .estimate) ?? [:])
        guard inv.toUid == uid else {
            throw NSError(domain: "BaiViet", code: 403, userInfo: [NSLocalizedDescriptionKey: "Không có quyền"])
        }
        if await isRoomMissingOrExpired(inv.roomId) {
            throw NSError(domain: "BaiViet", code: 410, userInfo: [NSLocalizedDescriptionKey: "Bàn đã bị xóa."])
        }
        if inv.status == "pending" {
            try await docRef.updateData([
                "status": "declined",
                "updatedAt": FieldValue.serverTimestamp(),
            ])
        }
    }

    public func startOnlineMatch(room: GameRoom) async throws {
        let db = try requireDB()
        let uid = try requireUid()
        guard uid == room.hostUid else {
            throw NSError(domain: "BaiViet", code: 403, userInfo: [NSLocalizedDescriptionKey: "Chỉ chủ bàn mới bắt đầu được"])
        }
        var currentSeats = room.parsedSeats()
        while currentSeats.count < 2 {
            let botNum = currentSeats.filter(\.bot).count + 1
            currentSeats.append(
                RoomSeat(
                    uid: "bot_\(room.id)_\(botNum)",
                    displayName: "Máy \(botNum)",
                    avatarId: "tre_xanh",
                    titleId: "nguoi_choi_cham",
                    ready: true,
                    bot: true
                )
            )
        }
        let gameType = VietnameseGameType.fromCode(room.gameType)
        let engineSeats = currentSeats.map {
            TableSeatSeed(uid: $0.uid, name: $0.displayName, avatarId: $0.avatarId, bot: $0.bot)
        }
        let initialState = VietnameseCardEngine.createNewMatch(
            gameType: gameType,
            difficulty: .medium,
            isOnline: true,
            seats: engineSeats
        )
        try await db.collection("rooms").document(room.id).updateData([
            "status": "playing",
            "winnerUid": "",
            "seats": currentSeats.map { $0.toMap() },
            "gameState": VietnameseCardEngine.toFirestoreMap(initialState),
            "updatedAt": FieldValue.serverTimestamp(),
        ])
    }

    public func submitOnlineGameState(roomId: String, newState: GameTableState) async throws {
        let db = try requireDB()
        _ = try requireUid()
        let winner = newState.winnerUid ?? ""
        let nextStatus = winner.isEmpty ? "playing" : "finished"
        var payload: [String: Any] = [
            "status": nextStatus,
            "gameState": VietnameseCardEngine.toFirestoreMap(newState),
            "updatedAt": FieldValue.serverTimestamp(),
        ]
        if !winner.isEmpty {
            payload["winnerUid"] = winner
        }
        try await db.collection("rooms").document(roomId).updateData(payload)
    }

    public func returnRoomToWaiting(room: GameRoom) async throws {
        let db = try requireDB()
        let uid = try requireUid()
        guard uid == room.hostUid else {
            throw NSError(domain: "BaiViet", code: 403, userInfo: [NSLocalizedDescriptionKey: "Chỉ chủ bàn mới đưa về phòng chờ"])
        }
        try await db.collection("rooms").document(room.id).updateData([
            "status": "waiting",
            "winnerUid": "",
            "updatedAt": FieldValue.serverTimestamp(),
        ])
    }

    public func leaveRoom(room: GameRoom) async throws {
        let db = try requireDB()
        let uid = try requireUid()
        let updatedMembers = room.memberUids.filter { $0 != uid }
        if updatedMembers.isEmpty {
            try await db.collection("rooms").document(room.id).updateData([
                "hostUid": room.resolvedCreatorUid(),
                "status": "waiting",
                "winnerUid": "",
                "memberUids": [String](),
                "seats": [[String: Any]](),
                "updatedAt": FieldValue.serverTimestamp(),
            ])
        } else {
            let updatedSeats = room.parsedSeats().filter { $0.uid != uid }.map { $0.toMap() }
            let nextHost = uid == room.hostUid ? updatedMembers[0] : room.hostUid
            try await db.collection("rooms").document(room.id).updateData([
                "hostUid": nextHost,
                "memberUids": updatedMembers,
                "seats": updatedSeats,
                "updatedAt": FieldValue.serverTimestamp(),
            ])
        }
    }

    public func deleteExpiredEmptyRoom(room: GameRoom) async throws {
        let db = try requireDB()
        _ = try requireUid()
        guard room.isEmptyOfPlayers() else { return }
        try await db.collection("rooms").document(room.id).delete()
    }

    public func deleteRoom(room: GameRoom) async throws {
        let db = try requireDB()
        let uid = try requireUid()
        guard uid == room.resolvedCreatorUid() else {
            throw NSError(domain: "BaiViet", code: 403, userInfo: [NSLocalizedDescriptionKey: "Chỉ người tạo bàn mới được xóa bàn này."])
        }
        try await db.collection("rooms").document(room.id).delete()
    }

    public func sendRoomMessage(room: GameRoom, profile: PublicProfile, text: String) async throws {
        let db = try requireDB()
        let uid = try requireUid()
        let cleanText = String(text.trimmingCharacters(in: .whitespacesAndNewlines).prefix(240))
        guard !cleanText.isEmpty else { return }
        let msgId = String(UUID().uuidString.replacingOccurrences(of: "-", with: "").prefix(20))
        try await db.collection("rooms").document(room.id).collection("messages").document(msgId).setData([
            "senderUid": uid,
            "senderName": String((profile.displayName.isEmpty ? "Người chơi" : profile.displayName).prefix(40)),
            "senderAvatarId": profile.avatarId,
            "text": cleanText,
            "memberUids": room.memberUids,
            "createdAt": FieldValue.serverTimestamp(),
        ])

        _ = try? await resetDailyMissionsIfNewDay()
        let userRef = db.collection("users").document(uid)
        let today = currentDateKey()
        let snap = try await userRef.getDocument()
        let data = snap.data(with: .estimate) ?? [:]
        let sameDay = (data["dailyMissionsDate"] as? String) == today
        let curChats = sameDay ? ((data["dailyChatsSent"] as? NSNumber)?.int64Value ?? 0) + 1 : 1
        try await userRef.updateData([
            "dailyMissionsDate": today,
            "dailyChatsSent": curChats,
            "updatedAt": FieldValue.serverTimestamp(),
        ])
    }

    // MARK: - Global Config

    public func saveGlobalRankConditions(
        minWinRatePercent: Int,
        minWinStreak: Int64,
        rankMinPoints: [String: Int64]
    ) async throws {
        let db = try requireDB()
        let uid = try requireUid()
        let existing = await fetchGlobalGameConfigSafe()
        let sanitized = rankMinPoints.mapValues { min(max($0, 0), 100_000_000) }
        try await db.collection("game_config").document("global").setData([
            "minWinRatePercent": min(max(minWinRatePercent, 0), 100),
            "minWinStreak": min(max(minWinStreak, 0), 50),
            "rankMinPoints": sanitized,
            "customMissions": Array(existing.customMissions.prefix(50)),
            "updatedByUid": uid,
            "updatedAt": FieldValue.serverTimestamp(),
        ])
    }

    public func addCustomDailyMission(_ mission: DailyMissionDef) async throws {
        let db = try requireDB()
        let uid = try requireUid()
        let existing = await fetchGlobalGameConfigSafe()
        let cleanTitleVi = String(mission.titleVi.trimmingCharacters(in: .whitespacesAndNewlines).prefix(100))
        guard !cleanTitleVi.isEmpty else {
            throw NSError(domain: "BaiViet", code: 400, userInfo: [NSLocalizedDescriptionKey: "Vui lòng nhập tên nhiệm vụ."])
        }
        let cleanTitleEnRaw = mission.titleEn.trimmingCharacters(in: .whitespacesAndNewlines)
        let cleanMission = DailyMissionDef(
            id: String((mission.id.isEmpty ? "custom_\(Int(Date().timeIntervalSince1970 * 1000))" : mission.id).prefix(64)),
            titleVi: cleanTitleVi,
            titleEn: String((cleanTitleEnRaw.isEmpty ? cleanTitleVi : cleanTitleEnRaw).prefix(100)),
            target: min(max(mission.target, 1), 1000),
            rewardPoints: min(max(mission.rewardPoints, 1), 1000),
            metric: ["games", "wins", "chats"].contains(mission.metric) ? mission.metric : "games",
            difficultyTier: min(max(mission.difficultyTier, 1), 4),
            descVi: mission.descVi,
            descEn: mission.descEn
        )
        let updated = Array((existing.customMissions + [GlobalGameConfig.missionToMap(cleanMission)]).prefix(50))
        try await db.collection("game_config").document("global").setData([
            "minWinRatePercent": min(max(existing.minWinRatePercent, 0), 100),
            "minWinStreak": min(max(existing.minWinStreak, 0), 50),
            "rankMinPoints": existing.rankMinPoints,
            "customMissions": updated,
            "updatedByUid": uid,
            "updatedAt": FieldValue.serverTimestamp(),
        ])
    }

    public func deleteCustomDailyMission(missionId: String) async throws {
        let db = try requireDB()
        let uid = try requireUid()
        let existing = await fetchGlobalGameConfigSafe()
        let updated = existing.customMissions.filter { ($0["id"] as? String) != missionId }
        try await db.collection("game_config").document("global").setData([
            "minWinRatePercent": min(max(existing.minWinRatePercent, 0), 100),
            "minWinStreak": min(max(existing.minWinStreak, 0), 50),
            "rankMinPoints": existing.rankMinPoints,
            "customMissions": updated,
            "updatedByUid": uid,
            "updatedAt": FieldValue.serverTimestamp(),
        ])
    }

    // MARK: - Snapshot Parsers

    private static func dateFrom(_ raw: Any?) -> Date? {
        if let ts = raw as? Timestamp { return ts.dateValue() }
        if let d = raw as? Date { return d }
        return nil
    }

    private static func parseUserAccount(docId: String, data: [String: Any]) -> UserAccount {
        UserAccount(
            id: docId,
            userId: data["userId"] as? String ?? docId,
            email: data["email"] as? String ?? "",
            language: data["language"] as? String ?? "vi",
            notificationsEnabled: data["notificationsEnabled"] as? Bool ?? true,
            lastDailyClaimDate: data["lastDailyClaimDate"] as? String ?? "",
            dailyMissionsDate: data["dailyMissionsDate"] as? String ?? "",
            dailyGamesPlayed: (data["dailyGamesPlayed"] as? NSNumber)?.int64Value ?? 0,
            dailyWins: (data["dailyWins"] as? NSNumber)?.int64Value ?? 0,
            dailyChatsSent: (data["dailyChatsSent"] as? NSNumber)?.int64Value ?? 0,
            claimedMissionIds: data["claimedMissionIds"] as? [String] ?? [],
            claimedEventIds: data["claimedEventIds"] as? [String] ?? [],
            trackedRankIdx: (data["trackedRankIdx"] as? NSNumber)?.int64Value ?? -1,
            minorRankUpsEarned: (data["minorRankUpsEarned"] as? NSNumber)?.int64Value ?? 0,
            majorRankUpsEarned: (data["majorRankUpsEarned"] as? NSNumber)?.int64Value ?? 0,
            minorRankUpsClaimed: (data["minorRankUpsClaimed"] as? NSNumber)?.int64Value ?? 0,
            majorRankUpsClaimed: (data["majorRankUpsClaimed"] as? NSNumber)?.int64Value ?? 0,
            claimedRankMissionIds: data["claimedRankMissionIds"] as? [String] ?? [],
            createdAt: dateFrom(data["createdAt"]),
            updatedAt: dateFrom(data["updatedAt"])
        )
    }

    private static func parsePublicProfile(docId: String, data: [String: Any]) -> PublicProfile {
        PublicProfile(
            id: docId,
            userId: data["userId"] as? String ?? docId,
            displayName: data["displayName"] as? String ?? "",
            avatarId: data["avatarId"] as? String ?? "lac_hong",
            frameId: data["frameId"] as? String ?? "jade_classic",
            titleId: data["titleId"] as? String ?? "tan_thu",
            points: (data["points"] as? NSNumber)?.int64Value ?? 100,
            weeklyPoints: (data["weeklyPoints"] as? NSNumber)?.int64Value ?? 100,
            weekKey: data["weekKey"] as? String ?? "",
            wins: (data["wins"] as? NSNumber)?.int64Value ?? 0,
            totalMatches: (data["totalMatches"] as? NSNumber)?.int64Value ?? 0,
            winStreak: (data["winStreak"] as? NSNumber)?.int64Value ?? 0,
            achievements: data["achievements"] as? [String] ?? [],
            showOnLeaderboard: data["showOnLeaderboard"] as? Bool ?? true,
            createdAt: dateFrom(data["createdAt"]),
            updatedAt: dateFrom(data["updatedAt"])
        )
    }

    private static func parseMatchLog(docId: String, data: [String: Any]) -> MatchLog {
        MatchLog(
            id: docId,
            userId: data["userId"] as? String ?? "",
            gameType: data["gameType"] as? String ?? VietnameseGameType.tienLenMN.code,
            mode: data["mode"] as? String ?? "OFFLINE_BOT",
            difficulty: data["difficulty"] as? String ?? BotDifficulty.medium.code,
            won: data["won"] as? Bool ?? false,
            pointsDelta: (data["pointsDelta"] as? NSNumber)?.int64Value ?? 0,
            opponentNames: data["opponentNames"] as? [String] ?? [],
            opponentUids: data["opponentUids"] as? [String] ?? [],
            summaryNote: data["summaryNote"] as? String ?? "",
            roundsPlayed: (data["roundsPlayed"] as? NSNumber)?.int64Value ?? 1,
            durationSeconds: (data["durationSeconds"] as? NSNumber)?.int64Value ?? 0,
            createdAt: dateFrom(data["createdAt"])
        )
    }

    private static func parseOpponent(docId: String, data: [String: Any]) -> OpponentRecord {
        OpponentRecord(
            id: docId,
            opponentUid: data["opponentUid"] as? String ?? docId,
            displayName: data["displayName"] as? String ?? "",
            avatarId: data["avatarId"] as? String ?? "lac_hong",
            titleId: data["titleId"] as? String ?? "tan_thu",
            matchesPlayed: (data["matchesPlayed"] as? NSNumber)?.int64Value ?? 1,
            winsAgainst: (data["winsAgainst"] as? NSNumber)?.int64Value ?? 0,
            friend: data["friend"] as? Bool ?? false,
            lastPlayedAt: dateFrom(data["lastPlayedAt"]),
            createdAt: dateFrom(data["createdAt"])
        )
    }

    private static func parseMissionLog(docId: String, data: [String: Any]) -> MissionLog {
        MissionLog(
            id: docId,
            dateKey: data["dateKey"] as? String ?? "",
            missionId: data["missionId"] as? String ?? "",
            titleVi: data["titleVi"] as? String ?? "",
            titleEn: data["titleEn"] as? String ?? "",
            rewardPoints: (data["rewardPoints"] as? NSNumber)?.int64Value ?? 0,
            progress: (data["progress"] as? NSNumber)?.int64Value ?? 0,
            target: (data["target"] as? NSNumber)?.int64Value ?? 1,
            claimed: data["claimed"] as? Bool ?? true,
            createdAt: dateFrom(data["createdAt"])
        )
    }

    private static func parseGameRoom(docId: String, data: [String: Any]) -> GameRoom {
        GameRoom(
            id: docId,
            hostUid: data["hostUid"] as? String ?? "",
            creatorUid: data["creatorUid"] as? String ?? "",
            roomName: data["roomName"] as? String ?? "",
            gameType: data["gameType"] as? String ?? VietnameseGameType.tienLenMN.code,
            visibility: data["visibility"] as? String ?? "public",
            status: data["status"] as? String ?? "waiting",
            maxPlayers: (data["maxPlayers"] as? NSNumber)?.int64Value ?? 4,
            betPoints: (data["betPoints"] as? NSNumber)?.int64Value ?? 0,
            memberUids: data["memberUids"] as? [String] ?? [],
            rawSeats: data["seats"] as? [[String: Any]] ?? [],
            rawGameState: data["gameState"] as? [String: Any],
            winnerUid: data["winnerUid"] as? String ?? "",
            createdAt: dateFrom(data["createdAt"]),
            updatedAt: dateFrom(data["updatedAt"])
        )
    }

    private static func parseRoomMessage(docId: String, data: [String: Any]) -> RoomMessage {
        RoomMessage(
            id: docId,
            senderUid: data["senderUid"] as? String ?? "",
            senderName: data["senderName"] as? String ?? "",
            senderAvatarId: data["senderAvatarId"] as? String ?? "lac_hong",
            text: data["text"] as? String ?? "",
            memberUids: data["memberUids"] as? [String] ?? [],
            createdAt: dateFrom(data["createdAt"])
        )
    }

    private static func parseGlobalGameConfig(docId: String, data: [String: Any]) -> GlobalGameConfig {
        let rawMap = data["rankMinPoints"] as? [String: Any] ?? [:]
        var rankMinPoints: [String: Int64] = [:]
        for (k, v) in rawMap {
            if let num = (v as? NSNumber)?.int64Value {
                rankMinPoints[k] = num
            }
        }
        return GlobalGameConfig(
            id: docId,
            minWinRatePercent: (data["minWinRatePercent"] as? NSNumber)?.intValue ?? 50,
            minWinStreak: (data["minWinStreak"] as? NSNumber)?.int64Value ?? 5,
            rankMinPoints: rankMinPoints,
            customMissions: data["customMissions"] as? [[String: Any]] ?? [],
            updatedByUid: data["updatedByUid"] as? String ?? "",
            updatedAt: dateFrom(data["updatedAt"])
        )
    }

    private static func parseFriendRequest(docId: String, data: [String: Any]) -> FriendRequestRecord {
        FriendRequestRecord(
            id: docId,
            fromUid: data["fromUid"] as? String ?? "",
            fromName: data["fromName"] as? String ?? "",
            fromAvatarId: data["fromAvatarId"] as? String ?? "lac_hong",
            fromTitleId: data["fromTitleId"] as? String ?? "tan_thu",
            toUid: data["toUid"] as? String ?? "",
            toName: data["toName"] as? String ?? "",
            toAvatarId: data["toAvatarId"] as? String ?? "lac_hong",
            toTitleId: data["toTitleId"] as? String ?? "tan_thu",
            participantUids: data["participantUids"] as? [String] ?? [],
            status: data["status"] as? String ?? "pending",
            createdAt: dateFrom(data["createdAt"]),
            updatedAt: dateFrom(data["updatedAt"])
        )
    }

    private static func parseRoomInvite(docId: String, data: [String: Any]) -> RoomInviteRecord {
        RoomInviteRecord(
            id: docId,
            roomId: data["roomId"] as? String ?? "",
            roomName: data["roomName"] as? String ?? "",
            gameType: data["gameType"] as? String ?? VietnameseGameType.tienLenMN.code,
            betPoints: (data["betPoints"] as? NSNumber)?.int64Value ?? 0,
            fromUid: data["fromUid"] as? String ?? "",
            fromName: data["fromName"] as? String ?? "",
            fromAvatarId: data["fromAvatarId"] as? String ?? "lac_hong",
            toUid: data["toUid"] as? String ?? "",
            toName: data["toName"] as? String ?? "",
            participantUids: data["participantUids"] as? [String] ?? [],
            status: data["status"] as? String ?? "pending",
            createdAt: dateFrom(data["createdAt"]),
            updatedAt: dateFrom(data["updatedAt"])
        )
    }
}

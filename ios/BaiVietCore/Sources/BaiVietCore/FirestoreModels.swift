import CryptoKit
import Foundation

public struct UserAccount: Identifiable, Equatable, Sendable {
    public var id: String
    public var userId: String
    public var email: String
    public var language: String
    public var notificationsEnabled: Bool
    public var lastDailyClaimDate: String
    public var dailyMissionsDate: String
    public var dailyGamesPlayed: Int64
    public var dailyWins: Int64
    public var dailyChatsSent: Int64
    public var claimedMissionIds: [String]
    public var claimedEventIds: [String]
    public var trackedRankIdx: Int64
    public var minorRankUpsEarned: Int64
    public var majorRankUpsEarned: Int64
    public var minorRankUpsClaimed: Int64
    public var majorRankUpsClaimed: Int64
    public var claimedRankMissionIds: [String]
    public var createdAt: Date?
    public var updatedAt: Date?

    public init(
        id: String = "",
        userId: String = "",
        email: String = "",
        language: String = "vi",
        notificationsEnabled: Bool = true,
        lastDailyClaimDate: String = "",
        dailyMissionsDate: String = "",
        dailyGamesPlayed: Int64 = 0,
        dailyWins: Int64 = 0,
        dailyChatsSent: Int64 = 0,
        claimedMissionIds: [String] = [],
        claimedEventIds: [String] = [],
        trackedRankIdx: Int64 = -1,
        minorRankUpsEarned: Int64 = 0,
        majorRankUpsEarned: Int64 = 0,
        minorRankUpsClaimed: Int64 = 0,
        majorRankUpsClaimed: Int64 = 0,
        claimedRankMissionIds: [String] = [],
        createdAt: Date? = nil,
        updatedAt: Date? = nil
    ) {
        self.id = id
        self.userId = userId
        self.email = email
        self.language = language
        self.notificationsEnabled = notificationsEnabled
        self.lastDailyClaimDate = lastDailyClaimDate
        self.dailyMissionsDate = dailyMissionsDate
        self.dailyGamesPlayed = dailyGamesPlayed
        self.dailyWins = dailyWins
        self.dailyChatsSent = dailyChatsSent
        self.claimedMissionIds = claimedMissionIds
        self.claimedEventIds = claimedEventIds
        self.trackedRankIdx = trackedRankIdx
        self.minorRankUpsEarned = minorRankUpsEarned
        self.majorRankUpsEarned = majorRankUpsEarned
        self.minorRankUpsClaimed = minorRankUpsClaimed
        self.majorRankUpsClaimed = majorRankUpsClaimed
        self.claimedRankMissionIds = claimedRankMissionIds
        self.createdAt = createdAt
        self.updatedAt = updatedAt
    }
}

public struct PublicProfile: Identifiable, Equatable, Hashable, Sendable {
    public var id: String
    public var userId: String
    public var displayName: String
    public var avatarId: String
    public var frameId: String
    public var titleId: String
    public var points: Int64
    public var weeklyPoints: Int64
    public var weekKey: String
    public var wins: Int64
    public var totalMatches: Int64
    public var winStreak: Int64
    public var achievements: [String]
    public var showOnLeaderboard: Bool
    public var createdAt: Date?
    public var updatedAt: Date?

    public init(
        id: String = "",
        userId: String = "",
        displayName: String = "",
        avatarId: String = "lac_hong",
        frameId: String = "jade_classic",
        titleId: String = "tan_thu",
        points: Int64 = 100,
        weeklyPoints: Int64 = 100,
        weekKey: String = "",
        wins: Int64 = 0,
        totalMatches: Int64 = 0,
        winStreak: Int64 = 0,
        achievements: [String] = [],
        showOnLeaderboard: Bool = true,
        createdAt: Date? = nil,
        updatedAt: Date? = nil
    ) {
        self.id = id.isEmpty ? userId : id
        self.userId = userId
        self.displayName = displayName
        self.avatarId = avatarId
        self.frameId = frameId
        self.titleId = titleId
        self.points = points
        self.weeklyPoints = weeklyPoints
        self.weekKey = weekKey
        self.wins = wins
        self.totalMatches = totalMatches
        self.winStreak = winStreak
        self.achievements = achievements
        self.showOnLeaderboard = showOnLeaderboard
        self.createdAt = createdAt
        self.updatedAt = updatedAt
    }

    public func playerCode() -> String {
        Self.playerCodeFor(userId)
    }

    private static let idAlphabet: [Character] = Array("23456789ABCDEFGHJKLMNPQRSTUVWXYZ")

    public static func playerCodeFor(_ uid: String) -> String {
        let clean = uid.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !clean.isEmpty else { return "BV000000" }
        let digest = Array(SHA256.hash(data: Data(clean.utf8)))
        var result = "BV"
        for i in 0..<6 {
            let byteVal = Int(digest[i])
            result.append(idAlphabet[byteVal % idAlphabet.count])
        }
        return result
    }
}

public struct MatchLog: Identifiable, Equatable, Sendable {
    public var id: String
    public var userId: String
    public var gameType: String
    public var mode: String
    public var difficulty: String
    public var won: Bool
    public var pointsDelta: Int64
    public var opponentNames: [String]
    public var opponentUids: [String]
    public var summaryNote: String
    public var roundsPlayed: Int64
    public var durationSeconds: Int64
    public var createdAt: Date?

    public init(
        id: String = "",
        userId: String = "",
        gameType: String = VietnameseGameType.tienLenMN.code,
        mode: String = "OFFLINE_BOT",
        difficulty: String = BotDifficulty.medium.code,
        won: Bool = false,
        pointsDelta: Int64 = 0,
        opponentNames: [String] = [],
        opponentUids: [String] = [],
        summaryNote: String = "",
        roundsPlayed: Int64 = 1,
        durationSeconds: Int64 = 0,
        createdAt: Date? = nil
    ) {
        self.id = id
        self.userId = userId
        self.gameType = gameType
        self.mode = mode
        self.difficulty = difficulty
        self.won = won
        self.pointsDelta = pointsDelta
        self.opponentNames = opponentNames
        self.opponentUids = opponentUids
        self.summaryNote = summaryNote
        self.roundsPlayed = roundsPlayed
        self.durationSeconds = durationSeconds
        self.createdAt = createdAt
    }
}

public struct OpponentRecord: Identifiable, Equatable, Sendable {
    public var id: String
    public var opponentUid: String
    public var displayName: String
    public var avatarId: String
    public var titleId: String
    public var matchesPlayed: Int64
    public var winsAgainst: Int64
    public var friend: Bool
    public var lastPlayedAt: Date?
    public var createdAt: Date?

    public init(
        id: String = "",
        opponentUid: String = "",
        displayName: String = "",
        avatarId: String = "lac_hong",
        titleId: String = "tan_thu",
        matchesPlayed: Int64 = 1,
        winsAgainst: Int64 = 0,
        friend: Bool = false,
        lastPlayedAt: Date? = nil,
        createdAt: Date? = nil
    ) {
        self.id = id
        self.opponentUid = opponentUid
        self.displayName = displayName
        self.avatarId = avatarId
        self.titleId = titleId
        self.matchesPlayed = matchesPlayed
        self.winsAgainst = winsAgainst
        self.friend = friend
        self.lastPlayedAt = lastPlayedAt
        self.createdAt = createdAt
    }
}

public struct MissionLog: Identifiable, Equatable, Sendable {
    public var id: String
    public var dateKey: String
    public var missionId: String
    public var titleVi: String
    public var titleEn: String
    public var rewardPoints: Int64
    public var progress: Int64
    public var target: Int64
    public var claimed: Bool
    public var createdAt: Date?

    public init(
        id: String = "",
        dateKey: String = "",
        missionId: String = "",
        titleVi: String = "",
        titleEn: String = "",
        rewardPoints: Int64 = 0,
        progress: Int64 = 0,
        target: Int64 = 1,
        claimed: Bool = true,
        createdAt: Date? = nil
    ) {
        self.id = id
        self.dateKey = dateKey
        self.missionId = missionId
        self.titleVi = titleVi
        self.titleEn = titleEn
        self.rewardPoints = rewardPoints
        self.progress = progress
        self.target = target
        self.claimed = claimed
        self.createdAt = createdAt
    }
}

public struct RoomSeat: Identifiable, Equatable, Sendable {
    public var id: String { uid }
    public var uid: String
    public var displayName: String
    public var avatarId: String
    public var titleId: String
    public var ready: Bool
    public var bot: Bool

    public init(
        uid: String = "",
        displayName: String = "",
        avatarId: String = "lac_hong",
        titleId: String = "tan_thu",
        ready: Bool = false,
        bot: Bool = false
    ) {
        self.uid = uid
        self.displayName = displayName
        self.avatarId = avatarId
        self.titleId = titleId
        self.ready = ready
        self.bot = bot
    }

    public func toMap() -> [String: Any] {
        [
            "uid": uid,
            "displayName": String(displayName.prefix(40)),
            "avatarId": avatarId,
            "titleId": titleId,
            "ready": ready,
            "bot": bot,
        ]
    }

    public static func fromRaw(_ raw: Any?) -> RoomSeat? {
        guard let map = raw as? [String: Any],
              let uid = map["uid"] as? String else {
            return nil
        }
        return RoomSeat(
            uid: uid,
            displayName: map["displayName"] as? String ?? "Player",
            avatarId: map["avatarId"] as? String ?? "lac_hong",
            titleId: map["titleId"] as? String ?? "tan_thu",
            ready: map["ready"] as? Bool ?? false,
            bot: map["bot"] as? Bool ?? false
        )
    }
}

public struct GameRoom: Identifiable, Sendable {
    public static let emptyRoomTTLSeconds: TimeInterval = 30 * 60

    public var id: String
    public var hostUid: String
    public var creatorUid: String
    public var roomName: String
    public var gameType: String
    public var visibility: String
    public var status: String
    public var maxPlayers: Int64
    public var betPoints: Int64
    public var memberUids: [String]
    public var rawSeats: [[String: Any]]
    public var rawGameState: [String: Any]?
    public var winnerUid: String
    public var createdAt: Date?
    public var updatedAt: Date?

    public init(
        id: String = "",
        hostUid: String = "",
        creatorUid: String = "",
        roomName: String = "",
        gameType: String = VietnameseGameType.tienLenMN.code,
        visibility: String = "public",
        status: String = "waiting",
        maxPlayers: Int64 = 4,
        betPoints: Int64 = 0,
        memberUids: [String] = [],
        rawSeats: [[String: Any]] = [],
        rawGameState: [String: Any]? = nil,
        winnerUid: String = "",
        createdAt: Date? = nil,
        updatedAt: Date? = nil
    ) {
        self.id = id
        self.hostUid = hostUid
        self.creatorUid = creatorUid
        self.roomName = roomName
        self.gameType = gameType
        self.visibility = visibility
        self.status = status
        self.maxPlayers = maxPlayers
        self.betPoints = betPoints
        self.memberUids = memberUids
        self.rawSeats = rawSeats
        self.rawGameState = rawGameState
        self.winnerUid = winnerUid
        self.createdAt = createdAt
        self.updatedAt = updatedAt
    }

    public func parsedSeats() -> [RoomSeat] {
        rawSeats.compactMap { RoomSeat.fromRaw($0) }
    }

    public func resolvedCreatorUid() -> String {
        creatorUid.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? hostUid : creatorUid
    }

    public func isEmptyOfPlayers() -> Bool {
        memberUids.isEmpty && rawSeats.isEmpty
    }

    public func isEmptyAndExpired(now: Date = Date()) -> Bool {
        guard isEmptyOfPlayers(), let emptySince = updatedAt else { return false }
        return now.timeIntervalSince(emptySince) >= Self.emptyRoomTTLSeconds
    }
}

public struct RoomMessage: Identifiable, Equatable, Sendable {
    public var id: String
    public var senderUid: String
    public var senderName: String
    public var senderAvatarId: String
    public var text: String
    public var memberUids: [String]
    public var createdAt: Date?

    public init(
        id: String = "",
        senderUid: String = "",
        senderName: String = "",
        senderAvatarId: String = "lac_hong",
        text: String = "",
        memberUids: [String] = [],
        createdAt: Date? = nil
    ) {
        self.id = id
        self.senderUid = senderUid
        self.senderName = senderName
        self.senderAvatarId = senderAvatarId
        self.text = text
        self.memberUids = memberUids
        self.createdAt = createdAt
    }
}

public struct GlobalGameConfig: Identifiable, Sendable {
    public var id: String
    public var minWinRatePercent: Int
    public var minWinStreak: Int64
    public var rankMinPoints: [String: Int64]
    public var customMissions: [[String: Any]]
    public var updatedByUid: String
    public var updatedAt: Date?

    public init(
        id: String = "global",
        minWinRatePercent: Int = 50,
        minWinStreak: Int64 = 5,
        rankMinPoints: [String: Int64] = [:],
        customMissions: [[String: Any]] = [],
        updatedByUid: String = "",
        updatedAt: Date? = nil
    ) {
        self.id = id
        self.minWinRatePercent = minWinRatePercent
        self.minWinStreak = minWinStreak
        self.rankMinPoints = rankMinPoints
        self.customMissions = customMissions
        self.updatedByUid = updatedByUid
        self.updatedAt = updatedAt
    }

    public func parsedCustomMissions() -> [DailyMissionDef] {
        customMissions.compactMap { raw in
            guard let mId = raw["id"] as? String, !mId.isEmpty,
                  let titleVi = raw["titleVi"] as? String, !titleVi.isEmpty else {
                return nil
            }
            let titleEn = (raw["titleEn"] as? String).flatMap { $0.isEmpty ? nil : $0 } ?? titleVi
            let rawMetric = raw["metric"] as? String ?? "games"
            let metric = ["games", "wins", "chats"].contains(rawMetric) ? rawMetric : "games"
            let target = min(max((raw["target"] as? NSNumber)?.intValue ?? 1, 1), 1000)
            let rewardPoints = min(max((raw["rewardPoints"] as? NSNumber)?.int64Value ?? 20, 1), 1000)
            let difficultyTier = min(max((raw["difficultyTier"] as? NSNumber)?.intValue ?? 2, 1), 4)
            let descVi = raw["descVi"] as? String ?? ""
            let descEn = raw["descEn"] as? String ?? ""
            return DailyMissionDef(
                id: mId,
                titleVi: titleVi,
                titleEn: titleEn,
                target: target,
                rewardPoints: rewardPoints,
                metric: metric,
                difficultyTier: difficultyTier,
                descVi: descVi,
                descEn: descEn
            )
        }
    }

    public static func missionToMap(_ mission: DailyMissionDef) -> [String: Any] {
        var map: [String: Any] = [
            "id": String(mission.id.prefix(64)),
            "titleVi": String(mission.titleVi.prefix(100)),
            "titleEn": String(mission.titleEn.prefix(100)),
            "metric": mission.metric,
            "target": min(max(mission.target, 1), 1000),
            "rewardPoints": min(max(mission.rewardPoints, 1), 1000),
            "difficultyTier": min(max(mission.difficultyTier, 1), 4),
        ]
        if !mission.descVi.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
            map["descVi"] = String(mission.descVi.prefix(160))
        }
        if !mission.descEn.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
            map["descEn"] = String(mission.descEn.prefix(160))
        }
        return map
    }
}

public struct FriendRequestRecord: Identifiable, Equatable, Sendable {
    public var id: String
    public var fromUid: String
    public var fromName: String
    public var fromAvatarId: String
    public var fromTitleId: String
    public var toUid: String
    public var toName: String
    public var toAvatarId: String
    public var toTitleId: String
    public var participantUids: [String]
    public var status: String // pending | accepted | declined
    public var createdAt: Date?
    public var updatedAt: Date?

    public init(
        id: String = "",
        fromUid: String = "",
        fromName: String = "",
        fromAvatarId: String = "lac_hong",
        fromTitleId: String = "tan_thu",
        toUid: String = "",
        toName: String = "",
        toAvatarId: String = "lac_hong",
        toTitleId: String = "tan_thu",
        participantUids: [String] = [],
        status: String = "pending",
        createdAt: Date? = nil,
        updatedAt: Date? = nil
    ) {
        self.id = id
        self.fromUid = fromUid
        self.fromName = fromName
        self.fromAvatarId = fromAvatarId
        self.fromTitleId = fromTitleId
        self.toUid = toUid
        self.toName = toName
        self.toAvatarId = toAvatarId
        self.toTitleId = toTitleId
        self.participantUids = participantUids
        self.status = status
        self.createdAt = createdAt
        self.updatedAt = updatedAt
    }

    public func partnerUid(myUid: String) -> String { fromUid == myUid ? toUid : fromUid }
    public func partnerName(myUid: String) -> String { fromUid == myUid ? toName : fromName }
    public func partnerAvatarId(myUid: String) -> String { fromUid == myUid ? toAvatarId : fromAvatarId }
    public func partnerTitleId(myUid: String) -> String { fromUid == myUid ? toTitleId : fromTitleId }
}

public struct RoomInviteRecord: Identifiable, Equatable, Sendable {
    public var id: String
    public var roomId: String
    public var roomName: String
    public var gameType: String
    public var betPoints: Int64
    public var fromUid: String
    public var fromName: String
    public var fromAvatarId: String
    public var toUid: String
    public var toName: String
    public var participantUids: [String]
    public var status: String // pending | accepted | declined
    public var createdAt: Date?
    public var updatedAt: Date?

    public init(
        id: String = "",
        roomId: String = "",
        roomName: String = "",
        gameType: String = VietnameseGameType.tienLenMN.code,
        betPoints: Int64 = 0,
        fromUid: String = "",
        fromName: String = "",
        fromAvatarId: String = "lac_hong",
        toUid: String = "",
        toName: String = "",
        participantUids: [String] = [],
        status: String = "pending",
        createdAt: Date? = nil,
        updatedAt: Date? = nil
    ) {
        self.id = id
        self.roomId = roomId
        self.roomName = roomName
        self.gameType = gameType
        self.betPoints = betPoints
        self.fromUid = fromUid
        self.fromName = fromName
        self.fromAvatarId = fromAvatarId
        self.toUid = toUid
        self.toName = toName
        self.participantUids = participantUids
        self.status = status
        self.createdAt = createdAt
        self.updatedAt = updatedAt
    }
}

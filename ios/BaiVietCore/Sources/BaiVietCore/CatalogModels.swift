import Foundation

public struct AvatarPreset: Identifiable, Equatable, Sendable {
    public let id: String
    public let nameVi: String
    public let nameEn: String
    public let glyph: String
    public let bgHex: UInt32
}

public struct FramePreset: Identifiable, Equatable, Sendable {
    public let id: String
    public let nameVi: String
    public let nameEn: String
    public let borderHex: UInt32
    public let requiredPoints: Int64
}

public enum TitleUnlockType: Sendable {
    case wins
    case streak
    case points
    case matches
    case onlineSocial
}

public struct TitlePreset: Identifiable, Equatable, Sendable {
    public let id: String
    public let nameVi: String
    public let nameEn: String
    public let requiredWins: Int64
    public let badge: String
    public let unlockHintVi: String
    public let unlockHintEn: String
    public let unlockType: TitleUnlockType
    public let threshold: Int64
    public let legacyAchievementId: String?

    public init(
        id: String,
        nameVi: String,
        nameEn: String,
        requiredWins: Int64 = 0,
        badge: String = "🎴",
        unlockHintVi: String = "Mặc định",
        unlockHintEn: String = "Starter",
        unlockType: TitleUnlockType = .wins,
        threshold: Int64? = nil,
        legacyAchievementId: String? = nil
    ) {
        self.id = id
        self.nameVi = nameVi
        self.nameEn = nameEn
        self.requiredWins = requiredWins
        self.badge = badge
        self.unlockHintVi = unlockHintVi
        self.unlockHintEn = unlockHintEn
        self.unlockType = unlockType
        self.threshold = threshold ?? requiredWins
        self.legacyAchievementId = legacyAchievementId
    }

    public func isUnlocked(profile: PublicProfile?) -> Bool {
        let wins = profile?.wins ?? 0
        let streak = profile?.winStreak ?? 0
        let points = profile?.points ?? 0
        let matches = profile?.totalMatches ?? 0
        let ach = profile?.achievements ?? []
        if let legacyAchievementId, ach.contains(legacyAchievementId) {
            return true
        }
        switch unlockType {
        case .wins: return wins >= threshold
        case .streak: return streak >= threshold
        case .points: return points >= threshold
        case .matches: return matches >= threshold
        case .onlineSocial: return matches >= threshold || ach.contains("online_social")
        }
    }
}

public struct RankTier: Identifiable, Equatable, Sendable {
    public let id: String
    public let nameVi: String
    public let nameEn: String
    public let badge: String
    public let minPoints: Int64
    public let colorHex: UInt32
    public let requiredWinRatePercent: Int
    public let requiredWinStreak: Int64

    public init(
        id: String,
        nameVi: String,
        nameEn: String,
        badge: String,
        minPoints: Int64,
        colorHex: UInt32,
        requiredWinRatePercent: Int = 30,
        requiredWinStreak: Int64 = 0
    ) {
        self.id = id
        self.nameVi = nameVi
        self.nameEn = nameEn
        self.badge = badge
        self.minPoints = minPoints
        self.colorHex = colorHex
        self.requiredWinRatePercent = requiredWinRatePercent
        self.requiredWinStreak = requiredWinStreak
    }
}

public struct RankProgress: Equatable, Sendable {
    public let currentTier: RankTier
    public let nextTier: RankTier?
    public let points: Int64
    public let wins: Int64
    public let totalMatches: Int64
    public let winStreak: Int64
    public let winRatePercent: Int
    public let requiredWinRatePercent: Int
    public let requiredWinStreak: Int64
    public let isNextMajorRank: Bool
    public let meetsPointsForNext: Bool
    public let meetsWinRate: Bool
    public let meetsWinStreak: Bool
    public let activeSequentialStep: Int
    public let progress: Double
}

public struct RankUpMissionDef: Identifiable, Equatable, Sendable {
    public let id: String
    public let fromTier: RankTier
    public let toTier: RankTier
    public let targetIdx: Int
    public let isMajor: Bool
    public let rewardPoints: Int64

    public func titleVi() -> String {
        "Thăng cấp từ \(fromTier.nameVi) lên \(toTier.nameVi)"
    }

    public func titleEn() -> String {
        "Promote from \(fromTier.nameEn) to \(toTier.nameEn)"
    }

    public func descVi() -> String {
        var out = "1. Đạt \(toTier.minPoints) điểm → 2. Tỉ lệ thắng ≥ \(toTier.requiredWinRatePercent)%"
        if isMajor && toTier.requiredWinStreak > 0 {
            out += " → 3. Thắng liên tiếp ≥ \(toTier.requiredWinStreak) trận"
        }
        return out + "."
    }

    public func descEn() -> String {
        var out = "1. Reach \(toTier.minPoints) pts → 2. Win rate ≥ \(toTier.requiredWinRatePercent)%"
        if isMajor && toTier.requiredWinStreak > 0 {
            out += " → 3. Win streak ≥ \(toTier.requiredWinStreak)"
        }
        return out + "."
    }
}

public struct DailyMissionDef: Identifiable, Equatable, Sendable {
    public let id: String
    public let titleVi: String
    public let titleEn: String
    public let target: Int
    public let rewardPoints: Int64
    public let metric: String
    public let difficultyTier: Int
    public let descVi: String
    public let descEn: String

    public init(
        id: String,
        titleVi: String,
        titleEn: String,
        target: Int,
        rewardPoints: Int64,
        metric: String,
        difficultyTier: Int = 1,
        descVi: String = "",
        descEn: String = ""
    ) {
        self.id = id
        self.titleVi = titleVi
        self.titleEn = titleEn
        self.target = target
        self.rewardPoints = rewardPoints
        self.metric = metric
        self.difficultyTier = difficultyTier
        self.descVi = descVi
        self.descEn = descEn
    }

    public func resolvedDescVi() -> String {
        if !descVi.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty { return descVi }
        switch metric {
        case "wins": return "Giành chiến thắng \(target) ván bài trong ngày."
        case "chats": return "Gửi \(target) tin nhắn trong bàn chơi trực tuyến."
        default: return "Chơi đủ \(target) ván bài trong ngày."
        }
    }

    public func resolvedDescEn() -> String {
        if !descEn.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty { return descEn }
        switch metric {
        case "wins": return "Win \(target) matches today."
        case "chats": return "Send \(target) chat messages in an online table."
        default: return "Play \(target) matches today."
        }
    }
}

public struct RankPromotionDelta: Equatable, Sendable {
    public let newHighestIdx: Int
    public let minorCount: Int
    public let majorCount: Int
}

public struct HolidayEventDef: Identifiable, Equatable, Sendable {
    public let id: String
    public let titleVi: String
    public let titleEn: String
    public let descVi: String
    public let descEn: String
    public let dateLabelVi: String
    public let dateLabelEn: String
    public let rewardPoints: Int64
    public let active: Bool
}

public enum GameCatalog {
    public static let minorRankUpRewardPoints: Int64 = 50
    public static let majorRankUpRewardPoints: Int64 = 100

    public static let avatars: [AvatarPreset] = [
        AvatarPreset(id: "lac_hong", nameVi: "Lạc Hồng", nameEn: "Lac Hong", glyph: "🪷", bgHex: 0xFF10B981),
        AvatarPreset(id: "trang_nguyen", nameVi: "Trạng Nguyên", nameEn: "Scholar", glyph: "📜", bgHex: 0xFF0EA5E9),
        AvatarPreset(id: "rong_vang", nameVi: "Rồng Vàng", nameEn: "Golden Dragon", glyph: "🐉", bgHex: 0xFFF59E0B),
        AvatarPreset(id: "phuong_hoang", nameVi: "Phượng Hoàng", nameEn: "Phoenix", glyph: "🪶", bgHex: 0xFFF43F5E),
        AvatarPreset(id: "hoa_sen", nameVi: "Hoa Sen", nameEn: "Lotus", glyph: "🌸", bgHex: 0xFFEC4899),
        AvatarPreset(id: "tre_xanh", nameVi: "Tre Xanh", nameEn: "Bamboo", glyph: "🎋", bgHex: 0xFF14B8A6),
        AvatarPreset(id: "non_la", nameVi: "Nón Lá", nameEn: "Conical Hat", glyph: "👒", bgHex: 0xFF06B6D4),
        AvatarPreset(id: "den_long", nameVi: "Đèn Lồng", nameEn: "Lantern", glyph: "🏮", bgHex: 0xFFF97316),
        AvatarPreset(id: "tu_quy", nameVi: "Tứ Quý", nameEn: "Four Aces", glyph: "♠️", bgHex: 0xFF8B5CF6),
        AvatarPreset(id: "lan_su", nameVi: "Lân Sư", nameEn: "Lion Dance", glyph: "🦁", bgHex: 0xFF6366F1),
        AvatarPreset(id: "than_bai", nameVi: "Cao Thủ", nameEn: "Card Master", glyph: "👑", bgHex: 0xFFA855F7),
        AvatarPreset(id: "ao_dai", nameVi: "Áo Dài", nameEn: "Ao Dai", glyph: "✨", bgHex: 0xFF22C55E),
    ]

    public static let frames: [FramePreset] = [
        FramePreset(id: "jade_classic", nameVi: "Xanh Biển", nameEn: "Sky Cobalt", borderHex: 0xFF3B82F6, requiredPoints: 0),
        FramePreset(id: "bronze_bamboo", nameVi: "Bạc Hà Tươi", nameEn: "Fresh Mint", borderHex: 0xFF10B981, requiredPoints: 150),
        FramePreset(id: "silver_mist", nameVi: "Tím Năng Động", nameEn: "Vibrant Violet", borderHex: 0xFF8B5CF6, requiredPoints: 300),
        FramePreset(id: "crimson_lacquer", nameVi: "San Hô Rực", nameEn: "Coral Pop", borderHex: 0xFFF43F5E, requiredPoints: 500),
        FramePreset(id: "imperial_gold", nameVi: "Nắng Vàng", nameEn: "Sunburst Gold", borderHex: 0xFFF59E0B, requiredPoints: 1000),
    ]

    public static let titles: [TitlePreset] = [
        TitlePreset(id: "tan_thu", nameVi: "Tân Thủ", nameEn: "Newcomer", requiredWins: 0, badge: "🎴", unlockHintVi: "Mở khóa mặc định", unlockHintEn: "Starter title"),
        TitlePreset(id: "khoi_dau_suon_se", nameVi: "Khởi Đầu Suôn Sẻ", nameEn: "First Victory", requiredWins: 1, badge: "🏆", unlockHintVi: "Thắng trận đầu tiên", unlockHintEn: "Win 1st match", unlockType: .wins, threshold: 1, legacyAchievementId: "first_win"),
        TitlePreset(id: "hoi_quan_ban_be", nameVi: "Hội Quán Bạn Bè", nameEn: "Social Regular", requiredWins: 0, badge: "🤝", unlockHintVi: "Chơi 1 ván trực tuyến", unlockHintEn: "Play 1 online match", unlockType: .onlineSocial, threshold: 1, legacyAchievementId: "online_social"),
        TitlePreset(id: "nguoi_choi_cham", nameVi: "Kỳ Thủ Tre", nameEn: "Bamboo Player", requiredWins: 3, badge: "🎋", unlockHintVi: "Đạt 3 trận thắng", unlockHintEn: "Win 3 matches"),
        TitlePreset(id: "phong_do_dinh_cao", nameVi: "Phong Độ Đỉnh Cao", nameEn: "Hot Streak", requiredWins: 3, badge: "🔥", unlockHintVi: "Thắng liên tiếp 3 trận", unlockHintEn: "3-match win streak", unlockType: .streak, threshold: 3, legacyAchievementId: "streak_3"),
        TitlePreset(id: "tich_tieu_thanh_dai", nameVi: "Ngôi Sao Tích Điểm", nameEn: "500 Pts Star", requiredWins: 0, badge: "⭐", unlockHintVi: "Đạt 500 điểm xếp hạng", unlockHintEn: "Reach 500 pts", unlockType: .points, threshold: 500, legacyAchievementId: "point_500"),
        TitlePreset(id: "cao_thu_mien_nam", nameVi: "Cao Thủ Miền Nam", nameEn: "Southern Ace", requiredWins: 8, badge: "♠️", unlockHintVi: "Đạt 8 trận thắng", unlockHintEn: "Win 8 matches"),
        TitlePreset(id: "khac_tinh_may_kho", nameVi: "Chiến Thần Sới Bài", nameEn: "Table Conqueror", requiredWins: 10, badge: "🧠", unlockHintVi: "Đạt 10 trận thắng", unlockHintEn: "Win 10 matches", unlockType: .wins, threshold: 10, legacyAchievementId: "hard_bot_slayer"),
        TitlePreset(id: "bat_bai_lien_hoan", nameVi: "Bất Bại Liên Hoàn", nameEn: "Unstoppable 5", requiredWins: 5, badge: "💫", unlockHintVi: "Thắng liên tiếp 5 trận", unlockHintEn: "5-match win streak", unlockType: .streak, threshold: 5, legacyAchievementId: "streak_5"),
        TitlePreset(id: "vua_phom", nameVi: "Bậc Thầy Phỏm", nameEn: "Phom Tactician", requiredWins: 15, badge: "🃏", unlockHintVi: "Đạt 15 trận thắng", unlockHintEn: "Win 15 matches"),
        TitlePreset(id: "ky_cuu_soi_bai", nameVi: "Kỳ Cựu Sới Bài", nameEn: "Table Veteran", requiredWins: 0, badge: "🎖️", unlockHintVi: "Hoàn thành 20 ván bài", unlockHintEn: "Complete 20 matches", unlockType: .matches, threshold: 20, legacyAchievementId: "veteran_20"),
        TitlePreset(id: "thien_tai_sam_loc", nameVi: "Thần Tốc Sâm Lốc", nameEn: "Sam Loc Blitz", requiredWins: 22, badge: "⚡", unlockHintVi: "Đạt 22 trận thắng", unlockHintEn: "Win 22 matches"),
        TitlePreset(id: "trieu_phu_diem_so", nameVi: "Bá Chủ Bảng Vàng", nameEn: "2000 Pts Titan", requiredWins: 0, badge: "💎", unlockHintVi: "Đạt 2.000 điểm xếp hạng", unlockHintEn: "Reach 2,000 pts", unlockType: .points, threshold: 2000, legacyAchievementId: "point_2000"),
        TitlePreset(id: "doc_co_cau_bai", nameVi: "Độc Cô Cầu Bại", nameEn: "Unbeaten Sage", requiredWins: 30, badge: "⚔️", unlockHintVi: "Đạt 30 trận thắng", unlockHintEn: "Win 30 matches"),
        TitlePreset(id: "bach_chien_ky_thu", nameVi: "Bách Chiến Kỳ Thủ", nameEn: "50-Match Veteran", requiredWins: 0, badge: "🏅", unlockHintVi: "Hoàn thành 50 ván bài", unlockHintEn: "Complete 50 matches", unlockType: .matches, threshold: 50, legacyAchievementId: "veteran_50"),
        TitlePreset(id: "huyen_thoai_bai_viet", nameVi: "Huyền Thoại Bài Việt", nameEn: "Bai Viet Legend", requiredWins: 50, badge: "👑", unlockHintVi: "Đạt 50 trận thắng", unlockHintEn: "Win 50 matches"),
        TitlePreset(id: "vuong_gia_diem_so", nameVi: "Chí Tôn Sới Bài", nameEn: "5000 Pts Grand", requiredWins: 0, badge: "🌟", unlockHintVi: "Đạt 5.000 điểm xếp hạng", unlockHintEn: "Reach 5,000 pts", unlockType: .points, threshold: 5000, legacyAchievementId: "point_5000"),
        TitlePreset(id: "de_nhat_ky_thu", nameVi: "Đệ Nhất Sới Bài", nameEn: "Supreme Master", requiredWins: 80, badge: "🐉", unlockHintVi: "Đạt 80 trận thắng", unlockHintEn: "Win 80 matches"),
    ]

    public static let ranks: [RankTier] = [
        RankTier(id: "bronze_3", nameVi: "Đồng III", nameEn: "Bronze III", badge: "🥉", minPoints: 0, colorHex: 0xFFB45309, requiredWinRatePercent: 0, requiredWinStreak: 0),
        RankTier(id: "bronze_2", nameVi: "Đồng II", nameEn: "Bronze II", badge: "🥉", minPoints: 1000, colorHex: 0xFFB45309, requiredWinRatePercent: 30, requiredWinStreak: 0),
        RankTier(id: "bronze_1", nameVi: "Đồng I", nameEn: "Bronze I", badge: "🥉", minPoints: 1500, colorHex: 0xFFB45309, requiredWinRatePercent: 30, requiredWinStreak: 0),
        RankTier(id: "silver_3", nameVi: "Bạc III", nameEn: "Silver III", badge: "🥈", minPoints: 2100, colorHex: 0xFF64748B, requiredWinRatePercent: 35, requiredWinStreak: 3),
        RankTier(id: "silver_2", nameVi: "Bạc II", nameEn: "Silver II", badge: "🥈", minPoints: 2800, colorHex: 0xFF64748B, requiredWinRatePercent: 35, requiredWinStreak: 0),
        RankTier(id: "silver_1", nameVi: "Bạc I", nameEn: "Silver I", badge: "🥈", minPoints: 3600, colorHex: 0xFF64748B, requiredWinRatePercent: 35, requiredWinStreak: 0),
        RankTier(id: "gold_3", nameVi: "Vàng III", nameEn: "Gold III", badge: "🥇", minPoints: 4500, colorHex: 0xFFD97706, requiredWinRatePercent: 40, requiredWinStreak: 3),
        RankTier(id: "gold_2", nameVi: "Vàng II", nameEn: "Gold II", badge: "🥇", minPoints: 5500, colorHex: 0xFFD97706, requiredWinRatePercent: 40, requiredWinStreak: 0),
        RankTier(id: "gold_1", nameVi: "Vàng I", nameEn: "Gold I", badge: "🥇", minPoints: 6700, colorHex: 0xFFD97706, requiredWinRatePercent: 40, requiredWinStreak: 0),
        RankTier(id: "platinum_2", nameVi: "Bạch Kim II", nameEn: "Platinum II", badge: "💠", minPoints: 8100, colorHex: 0xFF0284C7, requiredWinRatePercent: 45, requiredWinStreak: 4),
        RankTier(id: "platinum_1", nameVi: "Bạch Kim I", nameEn: "Platinum I", badge: "💠", minPoints: 9700, colorHex: 0xFF0284C7, requiredWinRatePercent: 45, requiredWinStreak: 0),
        RankTier(id: "diamond_2", nameVi: "Kim Cương II", nameEn: "Diamond II", badge: "💎", minPoints: 11500, colorHex: 0xFF7C3AED, requiredWinRatePercent: 45, requiredWinStreak: 4),
        RankTier(id: "diamond_1", nameVi: "Kim Cương I", nameEn: "Diamond I", badge: "💎", minPoints: 13500, colorHex: 0xFF7C3AED, requiredWinRatePercent: 50, requiredWinStreak: 0),
        RankTier(id: "master", nameVi: "Cao Thủ", nameEn: "Master", badge: "👑", minPoints: 15800, colorHex: 0xFFDB2777, requiredWinRatePercent: 50, requiredWinStreak: 5),
        RankTier(id: "grandmaster", nameVi: "Thách Đấu", nameEn: "Grandmaster", badge: "🐉", minPoints: 18500, colorHex: 0xFFE11D48, requiredWinRatePercent: 50, requiredWinStreak: 5),
    ]

    public static let dailyMissions: [DailyMissionDef] = [
        DailyMissionDef(id: "daily_easy_play_3", titleVi: "Khởi Động Hôm Nay", titleEn: "Warm Up Today", target: 3, rewardPoints: 10, metric: "games", difficultyTier: 1, descVi: "Chơi đủ 3 ván bài bất kỳ (đấu với máy hoặc trực tuyến).", descEn: "Play 3 matches in any mode (vs AI or online)."),
        DailyMissionDef(id: "daily_easy_chat_3", titleVi: "Giao Lưu Bàn Bài", titleEn: "Table Chatter", target: 3, rewardPoints: 10, metric: "chats", difficultyTier: 1, descVi: "Gửi 3 tin nhắn trò chuyện trong bàn chơi trực tuyến.", descEn: "Send 3 chat messages in an online table."),
        DailyMissionDef(id: "daily_easy_win_3", titleVi: "Thắng Trận Mở Màn", titleEn: "Opening Wins", target: 3, rewardPoints: 10, metric: "wins", difficultyTier: 1, descVi: "Giành chiến thắng trong 3 ván bài hôm nay.", descEn: "Win 3 matches today."),
        DailyMissionDef(id: "daily_medium_play_5", titleVi: "Chăm Chỉ Rèn Luyện", titleEn: "Steady Practice", target: 5, rewardPoints: 20, metric: "games", difficultyTier: 2, descVi: "Chơi đủ 5 ván bài trong ngày hôm nay.", descEn: "Play 5 matches today."),
        DailyMissionDef(id: "daily_medium_win_5", titleVi: "Chuỗi Thắng Ấn Tượng", titleEn: "Impressive Wins", target: 5, rewardPoints: 20, metric: "wins", difficultyTier: 2, descVi: "Giành chiến thắng 5 ván bài trong ngày hôm nay.", descEn: "Win 5 matches today."),
        DailyMissionDef(id: "daily_hard_play_10", titleVi: "Chinh Chiến Bền Bỉ", titleEn: "Endurance Player", target: 10, rewardPoints: 30, metric: "games", difficultyTier: 3, descVi: "Chơi đủ 10 ván bài trong ngày hôm nay.", descEn: "Play 10 matches today."),
        DailyMissionDef(id: "daily_hard_win_10", titleVi: "Cao Thủ Sới Bài", titleEn: "Table Ace", target: 10, rewardPoints: 30, metric: "wins", difficultyTier: 3, descVi: "Giành chiến thắng 10 ván bài trong ngày hôm nay.", descEn: "Win 10 matches today."),
        DailyMissionDef(id: "daily_challenge_play_20", titleVi: "Thử Thách Trường Kỳ", titleEn: "Marathon Challenge", target: 20, rewardPoints: 50, metric: "games", difficultyTier: 4, descVi: "Chơi đủ 20 ván bài trong một ngày để nhận thưởng lớn.", descEn: "Play 20 matches in a single day to earn a big bonus."),
    ]

    public static func currentHolidayEvents(date: Date = Date()) -> [HolidayEventDef] {
        let cal = Calendar.current
        let month = cal.component(.month, from: date)
        let day = cal.component(.day, from: date)
        let year = cal.component(.year, from: date)
        return [
            HolidayEventDef(id: "event_winter_\(year)", titleVi: "Lễ Hội Cuối Năm \(year)", titleEn: "Year-End Festival \(year)", descVi: "Quà tri ân người chơi tháng 12 — nhận điểm thưởng xếp hạng miễn phí!", descEn: "December player appreciation — claim free seasonal ranking points!", dateLabelVi: "Tháng 12 • Đang diễn ra", dateLabelEn: "December • Active Now", rewardPoints: 80, active: month == 12),
            HolidayEventDef(id: "event_weekly_welcome", titleVi: "Sự Kiện Hội Ngộ Bài Việt", titleEn: "Bai Viet Gathering Bonus", descVi: "Thưởng chào mừng thành viên chơi Tiến Lên, Phỏm, Sâm Lốc & Ba Cây.", descEn: "Welcome bonus for playing Vietnamese traditional card games.", dateLabelVi: "Sự kiện thường niên • Đang mở", dateLabelEn: "Special Event • Open", rewardPoints: 60, active: true),
            HolidayEventDef(id: "event_tet_\(year)", titleVi: "Lì Xì Điểm Tết Nguyên Đán", titleEn: "Lunar New Year Bonus", descVi: "Mừng xuân sum vầy — nhận điểm may mắn đầu năm (không tiền ảo).", descEn: "Celebrate Tet together with lucky ranking points.", dateLabelVi: "Tháng 1 - 2 Âm/Dương lịch", dateLabelEn: "Jan - Feb", rewardPoints: 120, active: month == 1 || month == 2),
            HolidayEventDef(id: "event_reunification_\(year)", titleVi: "Chào Mừng Đại Lễ 30/4 - 1/5", titleEn: "Spring Holiday 30/4 - 1/5", descVi: "Điểm thưởng kỳ nghỉ lễ dành cho các ván đấu giao lưu.", descEn: "Holiday ranking bonus for friendly matches.", dateLabelVi: "30/04 - 01/05", dateLabelEn: "Apr 30 - May 1", rewardPoints: 90, active: (month == 4 && day >= 28) || (month == 5 && day <= 3)),
            HolidayEventDef(id: "event_national_day_\(year)", titleVi: "Mừng Quốc Khánh 2/9", titleEn: "National Day 2/9", descVi: "Quà tặng điểm kỷ niệm Quốc Khánh Việt Nam.", descEn: "Commemorative National Day points gift.", dateLabelVi: "01/09 - 03/09", dateLabelEn: "Sep 1 - Sep 3", rewardPoints: 100, active: month == 9 && (1...5).contains(day)),
            HolidayEventDef(id: "event_mid_autumn_\(year)", titleVi: "Đêm Hội Trăng Rằm Trung Thu", titleEn: "Mid-Autumn Moon Festival", descVi: "Thưởng điểm phá cỗ Trung Thu cùng bạn bè.", descEn: "Mid-Autumn bonus points for playing with friends.", dateLabelVi: "Tháng 9 - 10", dateLabelEn: "Sep - Oct", rewardPoints: 85, active: month == 9 && (10...28).contains(day)),
        ].filter { $0.active }
    }

    public static func avatarById(_ id: String) -> AvatarPreset {
        avatars.first { $0.id == id } ?? avatars[0]
    }

    public static func frameById(_ id: String) -> FramePreset {
        frames.first { $0.id == id } ?? frames[0]
    }

    public static func titleById(_ id: String) -> TitlePreset {
        titles.first { $0.id == id } ?? titles[0]
    }

    public static func majorRankGroup(_ tierId: String) -> String {
        if tierId.hasPrefix("bronze_") { return "bronze" }
        if tierId.hasPrefix("silver_") { return "silver" }
        if tierId.hasPrefix("gold_") { return "gold" }
        if tierId.hasPrefix("platinum_") { return "platinum" }
        if tierId.hasPrefix("diamond_") { return "diamond" }
        return tierId
    }

    public static func effectiveRanks(config: GlobalGameConfig = GlobalGameConfig()) -> [RankTier] {
        ranks.enumerated().map { idx, tier in
            if idx == 0 { return tier }
            let overridePts = config.rankMinPoints[tier.id]
            let pts = (overridePts != nil && overridePts! >= 0) ? overridePts! : tier.minPoints
            let effWinRate: Int
            if config.minWinRatePercent == 50 {
                effWinRate = tier.requiredWinRatePercent
            } else {
                effWinRate = min(max(Int(Double(tier.requiredWinRatePercent * config.minWinRatePercent) / 50.0), 0), 100)
            }
            let isMajor = majorRankGroup(tier.id) != majorRankGroup(ranks[idx - 1].id)
            let effStreak: Int64
            if !isMajor {
                effStreak = 0
            } else if config.minWinStreak == 5 {
                effStreak = tier.requiredWinStreak
            } else if config.minWinStreak == 0 {
                effStreak = 0
            } else {
                effStreak = max(Int64((Double(tier.requiredWinStreak) * Double(config.minWinStreak) / 5.0).rounded()), 1)
            }
            return RankTier(
                id: tier.id,
                nameVi: tier.nameVi,
                nameEn: tier.nameEn,
                badge: tier.badge,
                minPoints: pts,
                colorHex: tier.colorHex,
                requiredWinRatePercent: effWinRate,
                requiredWinStreak: effStreak
            )
        }
    }

    public static func rankUpMissions(config: GlobalGameConfig = GlobalGameConfig()) -> [RankUpMissionDef] {
        let activeRanks = effectiveRanks(config: config)
        return (1..<activeRanks.count).map { idx in
            let from = activeRanks[idx - 1]
            let to = activeRanks[idx]
            let isMajor = majorRankGroup(to.id) != majorRankGroup(from.id)
            return RankUpMissionDef(
                id: "rank_up_\(to.id)",
                fromTier: from,
                toTier: to,
                targetIdx: idx,
                isMajor: isMajor,
                rewardPoints: isMajor ? majorRankUpRewardPoints : minorRankUpRewardPoints
            )
        }
    }

    public static func effectiveMissions(config: GlobalGameConfig = GlobalGameConfig()) -> [DailyMissionDef] {
        let custom = config.parsedCustomMissions()
        if custom.isEmpty { return dailyMissions }
        let existingIds = Set(dailyMissions.map { $0.id })
        return dailyMissions + custom.filter { !existingIds.contains($0.id) }
    }

    public static func rankProgressFor(
        points: Int64,
        wins: Int64 = 0,
        totalMatches: Int64 = 0,
        winStreak: Int64 = 0,
        config: GlobalGameConfig = GlobalGameConfig()
    ) -> RankProgress {
        let safePts = max(points, 0)
        let safeWins = max(wins, 0)
        let safeMatches = max(totalMatches, 0)
        let safeStreak = max(winStreak, 0)

        let activeRanks = effectiveRanks(config: config)
        let winRatePct = safeMatches > 0 ? Int((Double(safeWins) * 100.0) / Double(safeMatches)) : 0

        var currentIdx = 0
        for idx in 1..<activeRanks.count {
            let candidate = activeRanks[idx]
            if safePts < candidate.minPoints { break }
            let reqRate = candidate.requiredWinRatePercent
            let passRate = reqRate <= 0 || (safeMatches > 0 && (safeWins * 100 >= safeMatches * Int64(reqRate)))
            if !passRate { break }
            let reqStreak = candidate.requiredWinStreak
            let passStreak = reqStreak <= 0 || safeStreak >= reqStreak
            if !passStreak { break }
            currentIdx = idx
        }

        let current = activeRanks[currentIdx]
        let next = (currentIdx + 1 < activeRanks.count) ? activeRanks[currentIdx + 1] : nil
        let isNextMajor = next != nil && majorRankGroup(next!.id) != majorRankGroup(current.id)
        let nextReqWinRate = next?.requiredWinRatePercent ?? 0
        let nextReqWinStreak = isNextMajor ? (next?.requiredWinStreak ?? 0) : 0

        let meetsPointsForNext = next == nil || safePts >= next!.minPoints
        let rawMeetsWinRate = next == nil || nextReqWinRate <= 0 ||
            (safeMatches > 0 && (safeWins * 100 >= safeMatches * Int64(nextReqWinRate)))
        let rawMeetsWinStreak = next == nil || !isNextMajor || nextReqWinStreak <= 0 || safeStreak >= nextReqWinStreak

        let meetsWinRate = meetsPointsForNext && rawMeetsWinRate
        let meetsWinStreak = meetsWinRate && rawMeetsWinStreak

        let activeStep: Int
        if next == nil {
            activeStep = 4
        } else if !meetsPointsForNext {
            activeStep = 1
        } else if !meetsWinRate {
            activeStep = 2
        } else if isNextMajor && !meetsWinStreak {
            activeStep = 3
        } else {
            activeStep = 4
        }

        let progress: Double
        if let next {
            let stageCount: Double = (isNextMajor && nextReqWinStreak > 0) ? 3.0 : 2.0
            let span = max(next.minPoints - current.minPoints, 1)
            let ptsRatio: Double = meetsPointsForNext ? 1.0 : Double(min(max(safePts - current.minPoints, 0), span)) / Double(span)
            let winRatio: Double
            if !meetsPointsForNext {
                winRatio = 0.0
            } else if meetsWinRate || nextReqWinRate <= 0 {
                winRatio = 1.0
            } else if safeMatches > 0 {
                winRatio = min(max((Double(safeWins) / Double(safeMatches)) / (Double(nextReqWinRate) / 100.0), 0.0), 0.99)
            } else {
                winRatio = 0.0
            }
            let streakRatio: Double
            if !isNextMajor || nextReqWinStreak <= 0 {
                streakRatio = 1.0
            } else if !meetsWinRate {
                streakRatio = 0.0
            } else if meetsWinStreak {
                streakRatio = 1.0
            } else {
                streakRatio = min(max(Double(safeStreak) / Double(nextReqWinStreak), 0.0), 0.99)
            }
            let raw: Double
            switch activeStep {
            case 1: raw = ptsRatio / stageCount
            case 2: raw = (1.0 + winRatio) / stageCount
            case 3: raw = (2.0 + streakRatio) / stageCount
            default: raw = 1.0
            }
            progress = min(max(raw, 0.0), 1.0)
        } else {
            progress = 1.0
        }

        return RankProgress(
            currentTier: current,
            nextTier: next,
            points: safePts,
            wins: safeWins,
            totalMatches: safeMatches,
            winStreak: safeStreak,
            winRatePercent: winRatePct,
            requiredWinRatePercent: nextReqWinRate,
            requiredWinStreak: nextReqWinStreak,
            isNextMajorRank: isNextMajor,
            meetsPointsForNext: meetsPointsForNext,
            meetsWinRate: meetsWinRate,
            meetsWinStreak: meetsWinStreak,
            activeSequentialStep: activeStep,
            progress: progress
        )
    }

    public static func rankIndexFor(
        points: Int64,
        wins: Int64 = 0,
        totalMatches: Int64 = 0,
        winStreak: Int64 = 0,
        config: GlobalGameConfig = GlobalGameConfig()
    ) -> Int {
        let activeRanks = effectiveRanks(config: config)
        let progress = rankProgressFor(points: points, wins: wins, totalMatches: totalMatches, winStreak: winStreak, config: config)
        return activeRanks.firstIndex(where: { $0.id == progress.currentTier.id }) ?? 0
    }

    public static func calculateRankPromotionDelta(
        previousHighestIdx: Int,
        currentIdx: Int,
        config: GlobalGameConfig = GlobalGameConfig()
    ) -> RankPromotionDelta {
        let activeRanks = effectiveRanks(config: config)
        let safePrev = min(max(previousHighestIdx, 0), max(activeRanks.count - 1, 0))
        let safeCur = min(max(currentIdx, 0), max(activeRanks.count - 1, 0))
        if safeCur <= safePrev {
            return RankPromotionDelta(newHighestIdx: safePrev, minorCount: 0, majorCount: 0)
        }
        var minor = 0
        var major = 0
        for idx in (safePrev + 1)...safeCur {
            let prevGroup = majorRankGroup(activeRanks[idx - 1].id)
            let curGroup = majorRankGroup(activeRanks[idx].id)
            if prevGroup != curGroup {
                major += 1
            } else {
                minor += 1
            }
        }
        return RankPromotionDelta(newHighestIdx: safeCur, minorCount: minor, majorCount: major)
    }
}

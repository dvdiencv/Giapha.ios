package com.example.model

import androidx.compose.ui.graphics.Color
import java.util.Calendar

data class AvatarPreset(
    val id: String,
    val nameVi: String,
    val nameEn: String,
    val glyph: String,
    val bgHex: Long,
)

data class FramePreset(
    val id: String,
    val nameVi: String,
    val nameEn: String,
    val borderHex: Long,
    val requiredPoints: Long,
)

enum class TitleUnlockType {
    WINS,
    STREAK,
    POINTS,
    MATCHES,
    ONLINE_SOCIAL,
}

data class TitlePreset(
    val id: String,
    val nameVi: String,
    val nameEn: String,
    val requiredWins: Long = 0L,
    val badge: String = "🎴",
    val unlockHintVi: String = "Mặc định",
    val unlockHintEn: String = "Starter",
    val unlockType: TitleUnlockType = TitleUnlockType.WINS,
    val threshold: Long = requiredWins,
    val legacyAchievementId: String? = null,
) {
    fun isUnlocked(profile: PublicProfile?): Boolean {
        val wins = profile?.wins ?: 0L
        val streak = profile?.winStreak ?: 0L
        val points = profile?.points ?: 0L
        val matches = profile?.totalMatches ?: 0L
        val ach = profile?.achievements ?: emptyList()
        if (legacyAchievementId != null && legacyAchievementId in ach) return true
        return when (unlockType) {
            TitleUnlockType.WINS -> wins >= threshold
            TitleUnlockType.STREAK -> streak >= threshold
            TitleUnlockType.POINTS -> points >= threshold
            TitleUnlockType.MATCHES -> matches >= threshold
            TitleUnlockType.ONLINE_SOCIAL -> matches >= threshold || "online_social" in ach
        }
    }
}

data class RankTier(
    val id: String,
    val nameVi: String,
    val nameEn: String,
    val badge: String,
    val minPoints: Long,
    val colorHex: Long,
    val requiredWinRatePercent: Int = 30,
    val requiredWinStreak: Long = 0L,
)

data class RankProgress(
    val currentTier: RankTier,
    val nextTier: RankTier?,
    val points: Long,
    val wins: Long,
    val totalMatches: Long,
    val winStreak: Long,
    val winRatePercent: Int,
    val requiredWinRatePercent: Int,
    val requiredWinStreak: Long,
    val isNextMajorRank: Boolean,
    val meetsPointsForNext: Boolean,
    val meetsWinRate: Boolean,
    val meetsWinStreak: Boolean,
    val activeSequentialStep: Int, // 1=Points, 2=WinRate, 3=Streak, 4=Max
    val progress: Float,
)

data class RankUpMissionDef(
    val id: String,
    val fromTier: RankTier,
    val toTier: RankTier,
    val targetIdx: Int,
    val isMajor: Boolean,
    val rewardPoints: Long,
) {
    fun titleVi(): String = "Thăng cấp từ ${fromTier.nameVi} lên ${toTier.nameVi}"
    fun titleEn(): String = "Promote from ${fromTier.nameEn} to ${toTier.nameEn}"

    fun descVi(): String = buildString {
        append("1. Đạt ${toTier.minPoints} điểm")
        append(" → 2. Tỉ lệ thắng ≥ ${toTier.requiredWinRatePercent}%")
        if (isMajor && toTier.requiredWinStreak > 0L) {
            append(" → 3. Thắng liên tiếp ≥ ${toTier.requiredWinStreak} trận")
        }
        append(".")
    }

    fun descEn(): String = buildString {
        append("1. Reach ${toTier.minPoints} pts")
        append(" → 2. Win rate ≥ ${toTier.requiredWinRatePercent}%")
        if (isMajor && toTier.requiredWinStreak > 0L) {
            append(" → 3. Win streak ≥ ${toTier.requiredWinStreak}")
        }
        append(".")
    }
}

data class DailyMissionDef(
    val id: String,
    val titleVi: String,
    val titleEn: String,
    val target: Int,
    val rewardPoints: Long,
    val metric: String,
    val difficultyTier: Int = 1, // 1=Easy, 2=Medium, 3=Hard, 4=Challenge
    val descVi: String = "",
    val descEn: String = "",
) {
    fun resolvedDescVi(): String = descVi.ifBlank {
        when (metric) {
            "wins" -> "Giành chiến thắng $target ván bài trong ngày."
            "chats" -> "Gửi $target tin nhắn trong bàn chơi trực tuyến."
            else -> "Chơi đủ $target ván bài trong ngày."
        }
    }

    fun resolvedDescEn(): String = descEn.ifBlank {
        when (metric) {
            "wins" -> "Win $target matches today."
            "chats" -> "Send $target chat messages in an online table."
            else -> "Play $target matches today."
        }
    }
}

data class RankPromotionDelta(
    val newHighestIdx: Int,
    val minorCount: Int,
    val majorCount: Int,
)

data class HolidayEventDef(
    val id: String,
    val titleVi: String,
    val titleEn: String,
    val descVi: String,
    val descEn: String,
    val dateLabelVi: String,
    val dateLabelEn: String,
    val rewardPoints: Long,
    val active: Boolean,
)

object GameCatalog {
    val avatars = listOf(
        AvatarPreset("lac_hong", "Lạc Hồng", "Lac Hong", "🪷", 0xFF10B981),
        AvatarPreset("trang_nguyen", "Trạng Nguyên", "Scholar", "📜", 0xFF0EA5E9),
        AvatarPreset("rong_vang", "Rồng Vàng", "Golden Dragon", "🐉", 0xFFF59E0B),
        AvatarPreset("phuong_hoang", "Phượng Hoàng", "Phoenix", "🪶", 0xFFF43F5E),
        AvatarPreset("hoa_sen", "Hoa Sen", "Lotus", "🌸", 0xFFEC4899),
        AvatarPreset("tre_xanh", "Tre Xanh", "Bamboo", "🎋", 0xFF14B8A6),
        AvatarPreset("non_la", "Nón Lá", "Conical Hat", "👒", 0xFF06B6D4),
        AvatarPreset("den_long", "Đèn Lồng", "Lantern", "🏮", 0xFFF97316),
        AvatarPreset("tu_quy", "Tứ Quý", "Four Aces", "♠️", 0xFF8B5CF6),
        AvatarPreset("lan_su", "Lân Sư", "Lion Dance", "🦁", 0xFF6366F1),
        AvatarPreset("than_bai", "Cao Thủ", "Card Master", "👑", 0xFFA855F7),
        AvatarPreset("ao_dai", "Áo Dài", "Ao Dai", "✨", 0xFF22C55E),
    )

    val frames = listOf(
        FramePreset("jade_classic", "Xanh Biển", "Sky Cobalt", 0xFF3B82F6, 0L),
        FramePreset("bronze_bamboo", "Bạc Hà Tươi", "Fresh Mint", 0xFF10B981, 150L),
        FramePreset("silver_mist", "Tím Năng Động", "Vibrant Violet", 0xFF8B5CF6, 300L),
        FramePreset("crimson_lacquer", "San Hô Rực", "Coral Pop", 0xFFF43F5E, 500L),
        FramePreset("imperial_gold", "Nắng Vàng", "Sunburst Gold", 0xFFF59E0B, 1000L),
    )

    val titles = listOf(
        TitlePreset(
            id = "tan_thu",
            nameVi = "Tân Thủ",
            nameEn = "Newcomer",
            requiredWins = 0L,
            badge = "🎴",
            unlockHintVi = "Mở khóa mặc định",
            unlockHintEn = "Starter title",
        ),
        TitlePreset(
            id = "khoi_dau_suon_se",
            nameVi = "Khởi Đầu Suôn Sẻ",
            nameEn = "First Victory",
            requiredWins = 1L,
            badge = "🏆",
            unlockHintVi = "Thắng trận đầu tiên",
            unlockHintEn = "Win 1st match",
            unlockType = TitleUnlockType.WINS,
            threshold = 1L,
            legacyAchievementId = "first_win",
        ),
        TitlePreset(
            id = "hoi_quan_ban_be",
            nameVi = "Hội Quán Bạn Bè",
            nameEn = "Social Regular",
            requiredWins = 0L,
            badge = "🤝",
            unlockHintVi = "Chơi 1 ván trực tuyến",
            unlockHintEn = "Play 1 online match",
            unlockType = TitleUnlockType.ONLINE_SOCIAL,
            threshold = 1L,
            legacyAchievementId = "online_social",
        ),
        TitlePreset(
            id = "nguoi_choi_cham",
            nameVi = "Kỳ Thủ Tre",
            nameEn = "Bamboo Player",
            requiredWins = 3L,
            badge = "🎋",
            unlockHintVi = "Đạt 3 trận thắng",
            unlockHintEn = "Win 3 matches",
        ),
        TitlePreset(
            id = "phong_do_dinh_cao",
            nameVi = "Phong Độ Đỉnh Cao",
            nameEn = "Hot Streak",
            requiredWins = 3L,
            badge = "🔥",
            unlockHintVi = "Thắng liên tiếp 3 trận",
            unlockHintEn = "3-match win streak",
            unlockType = TitleUnlockType.STREAK,
            threshold = 3L,
            legacyAchievementId = "streak_3",
        ),
        TitlePreset(
            id = "tich_tieu_thanh_dai",
            nameVi = "Ngôi Sao Tích Điểm",
            nameEn = "500 Pts Star",
            requiredWins = 0L,
            badge = "⭐",
            unlockHintVi = "Đạt 500 điểm xếp hạng",
            unlockHintEn = "Reach 500 pts",
            unlockType = TitleUnlockType.POINTS,
            threshold = 500L,
            legacyAchievementId = "point_500",
        ),
        TitlePreset(
            id = "cao_thu_mien_nam",
            nameVi = "Cao Thủ Miền Nam",
            nameEn = "Southern Ace",
            requiredWins = 8L,
            badge = "♠️",
            unlockHintVi = "Đạt 8 trận thắng",
            unlockHintEn = "Win 8 matches",
        ),
        TitlePreset(
            id = "khac_tinh_may_kho",
            nameVi = "Chiến Thần Sới Bài",
            nameEn = "Table Conqueror",
            requiredWins = 10L,
            badge = "🧠",
            unlockHintVi = "Đạt 10 trận thắng",
            unlockHintEn = "Win 10 matches",
            unlockType = TitleUnlockType.WINS,
            threshold = 10L,
            legacyAchievementId = "hard_bot_slayer",
        ),
        TitlePreset(
            id = "bat_bai_lien_hoan",
            nameVi = "Bất Bại Liên Hoàn",
            nameEn = "Unstoppable 5",
            requiredWins = 5L,
            badge = "💫",
            unlockHintVi = "Thắng liên tiếp 5 trận",
            unlockHintEn = "5-match win streak",
            unlockType = TitleUnlockType.STREAK,
            threshold = 5L,
            legacyAchievementId = "streak_5",
        ),
        TitlePreset(
            id = "vua_phom",
            nameVi = "Bậc Thầy Phỏm",
            nameEn = "Phom Tactician",
            requiredWins = 15L,
            badge = "🃏",
            unlockHintVi = "Đạt 15 trận thắng",
            unlockHintEn = "Win 15 matches",
        ),
        TitlePreset(
            id = "ky_cuu_soi_bai",
            nameVi = "Kỳ Cựu Sới Bài",
            nameEn = "Table Veteran",
            requiredWins = 0L,
            badge = "🎖️",
            unlockHintVi = "Hoàn thành 20 ván bài",
            unlockHintEn = "Complete 20 matches",
            unlockType = TitleUnlockType.MATCHES,
            threshold = 20L,
            legacyAchievementId = "veteran_20",
        ),
        TitlePreset(
            id = "thien_tai_sam_loc",
            nameVi = "Thần Tốc Sâm Lốc",
            nameEn = "Sam Loc Blitz",
            requiredWins = 22L,
            badge = "⚡",
            unlockHintVi = "Đạt 22 trận thắng",
            unlockHintEn = "Win 22 matches",
        ),
        TitlePreset(
            id = "trieu_phu_diem_so",
            nameVi = "Bá Chủ Bảng Vàng",
            nameEn = "2000 Pts Titan",
            requiredWins = 0L,
            badge = "💎",
            unlockHintVi = "Đạt 2.000 điểm xếp hạng",
            unlockHintEn = "Reach 2,000 pts",
            unlockType = TitleUnlockType.POINTS,
            threshold = 2000L,
            legacyAchievementId = "point_2000",
        ),
        TitlePreset(
            id = "doc_co_cau_bai",
            nameVi = "Độc Cô Cầu Bại",
            nameEn = "Unbeaten Sage",
            requiredWins = 30L,
            badge = "⚔️",
            unlockHintVi = "Đạt 30 trận thắng",
            unlockHintEn = "Win 30 matches",
        ),
        TitlePreset(
            id = "bach_chien_ky_thu",
            nameVi = "Bách Chiến Kỳ Thủ",
            nameEn = "50-Match Veteran",
            requiredWins = 0L,
            badge = "🏅",
            unlockHintVi = "Hoàn thành 50 ván bài",
            unlockHintEn = "Complete 50 matches",
            unlockType = TitleUnlockType.MATCHES,
            threshold = 50L,
            legacyAchievementId = "veteran_50",
        ),
        TitlePreset(
            id = "huyen_thoai_bai_viet",
            nameVi = "Huyền Thoại Bài Việt",
            nameEn = "Bai Viet Legend",
            requiredWins = 50L,
            badge = "👑",
            unlockHintVi = "Đạt 50 trận thắng",
            unlockHintEn = "Win 50 matches",
        ),
        TitlePreset(
            id = "vuong_gia_diem_so",
            nameVi = "Chí Tôn Sới Bài",
            nameEn = "5000 Pts Grand",
            requiredWins = 0L,
            badge = "🌟",
            unlockHintVi = "Đạt 5.000 điểm xếp hạng",
            unlockHintEn = "Reach 5,000 pts",
            unlockType = TitleUnlockType.POINTS,
            threshold = 5000L,
            legacyAchievementId = "point_5000",
        ),
        TitlePreset(
            id = "de_nhat_ky_thu",
            nameVi = "Đệ Nhất Sới Bài",
            nameEn = "Supreme Master",
            requiredWins = 80L,
            badge = "🐉",
            unlockHintVi = "Đạt 80 trận thắng",
            unlockHintEn = "Win 80 matches",
        ),
    )

    val ranks = listOf(
        RankTier("bronze_3", "Đồng III", "Bronze III", "🥉", 0L, 0xFFB45309, requiredWinRatePercent = 0, requiredWinStreak = 0L),
        RankTier("bronze_2", "Đồng II", "Bronze II", "🥉", 1000L, 0xFFB45309, requiredWinRatePercent = 30, requiredWinStreak = 0L),
        RankTier("bronze_1", "Đồng I", "Bronze I", "🥉", 1500L, 0xFFB45309, requiredWinRatePercent = 30, requiredWinStreak = 0L),
        RankTier("silver_3", "Bạc III", "Silver III", "🥈", 2100L, 0xFF64748B, requiredWinRatePercent = 35, requiredWinStreak = 3L),
        RankTier("silver_2", "Bạc II", "Silver II", "🥈", 2800L, 0xFF64748B, requiredWinRatePercent = 35, requiredWinStreak = 0L),
        RankTier("silver_1", "Bạc I", "Silver I", "🥈", 3600L, 0xFF64748B, requiredWinRatePercent = 35, requiredWinStreak = 0L),
        RankTier("gold_3", "Vàng III", "Gold III", "🥇", 4500L, 0xFFD97706, requiredWinRatePercent = 40, requiredWinStreak = 3L),
        RankTier("gold_2", "Vàng II", "Gold II", "🥇", 5500L, 0xFFD97706, requiredWinRatePercent = 40, requiredWinStreak = 0L),
        RankTier("gold_1", "Vàng I", "Gold I", "🥇", 6700L, 0xFFD97706, requiredWinRatePercent = 40, requiredWinStreak = 0L),
        RankTier("platinum_2", "Bạch Kim II", "Platinum II", "💠", 8100L, 0xFF0284C7, requiredWinRatePercent = 45, requiredWinStreak = 4L),
        RankTier("platinum_1", "Bạch Kim I", "Platinum I", "💠", 9700L, 0xFF0284C7, requiredWinRatePercent = 45, requiredWinStreak = 0L),
        RankTier("diamond_2", "Kim Cương II", "Diamond II", "💎", 11500L, 0xFF7C3AED, requiredWinRatePercent = 45, requiredWinStreak = 4L),
        RankTier("diamond_1", "Kim Cương I", "Diamond I", "💎", 13500L, 0xFF7C3AED, requiredWinRatePercent = 50, requiredWinStreak = 0L),
        RankTier("master", "Cao Thủ", "Master", "👑", 15800L, 0xFFDB2777, requiredWinRatePercent = 50, requiredWinStreak = 5L),
        RankTier("grandmaster", "Thách Đấu", "Grandmaster", "🐉", 18500L, 0xFFE11D48, requiredWinRatePercent = 50, requiredWinStreak = 5L),
    )

    val dailyMissions = listOf(
        DailyMissionDef(
            id = "daily_easy_play_3",
            titleVi = "Khởi Động Hôm Nay",
            titleEn = "Warm Up Today",
            target = 3,
            rewardPoints = 10L,
            metric = "games",
            difficultyTier = 1,
            descVi = "Chơi đủ 3 ván bài bất kỳ (đấu với máy hoặc trực tuyến).",
            descEn = "Play 3 matches in any mode (vs AI or online).",
        ),
        DailyMissionDef(
            id = "daily_easy_chat_3",
            titleVi = "Giao Lưu Bàn Bài",
            titleEn = "Table Chatter",
            target = 3,
            rewardPoints = 10L,
            metric = "chats",
            difficultyTier = 1,
            descVi = "Gửi 3 tin nhắn trò chuyện trong bàn chơi trực tuyến.",
            descEn = "Send 3 chat messages in an online table.",
        ),
        DailyMissionDef(
            id = "daily_easy_win_3",
            titleVi = "Thắng Trận Mở Màn",
            titleEn = "Opening Wins",
            target = 3,
            rewardPoints = 10L,
            metric = "wins",
            difficultyTier = 1,
            descVi = "Giành chiến thắng trong 3 ván bài hôm nay.",
            descEn = "Win 3 matches today.",
        ),
        DailyMissionDef(
            id = "daily_medium_play_5",
            titleVi = "Chăm Chỉ Rèn Luyện",
            titleEn = "Steady Practice",
            target = 5,
            rewardPoints = 20L,
            metric = "games",
            difficultyTier = 2,
            descVi = "Chơi đủ 5 ván bài trong ngày hôm nay.",
            descEn = "Play 5 matches today.",
        ),
        DailyMissionDef(
            id = "daily_medium_win_5",
            titleVi = "Chuỗi Thắng Ấn Tượng",
            titleEn = "Impressive Wins",
            target = 5,
            rewardPoints = 20L,
            metric = "wins",
            difficultyTier = 2,
            descVi = "Giành chiến thắng 5 ván bài trong ngày hôm nay.",
            descEn = "Win 5 matches today.",
        ),
        DailyMissionDef(
            id = "daily_hard_play_10",
            titleVi = "Chinh Chiến Bền Bỉ",
            titleEn = "Endurance Player",
            target = 10,
            rewardPoints = 30L,
            metric = "games",
            difficultyTier = 3,
            descVi = "Chơi đủ 10 ván bài trong ngày hôm nay.",
            descEn = "Play 10 matches today.",
        ),
        DailyMissionDef(
            id = "daily_hard_win_10",
            titleVi = "Cao Thủ Sới Bài",
            titleEn = "Table Ace",
            target = 10,
            rewardPoints = 30L,
            metric = "wins",
            difficultyTier = 3,
            descVi = "Giành chiến thắng 10 ván bài trong ngày hôm nay.",
            descEn = "Win 10 matches today.",
        ),
        DailyMissionDef(
            id = "daily_challenge_play_20",
            titleVi = "Thử Thách Trường Kỳ",
            titleEn = "Marathon Challenge",
            target = 20,
            rewardPoints = 50L,
            metric = "games",
            difficultyTier = 4,
            descVi = "Chơi đủ 20 ván bài trong một ngày để nhận thưởng lớn.",
            descEn = "Play 20 matches in a single day to earn a big bonus.",
        ),
    )

    fun currentHolidayEvents(calendar: Calendar = Calendar.getInstance()): List<HolidayEventDef> {
        val month = calendar.get(Calendar.MONTH) + 1 // 1..12
        val day = calendar.get(Calendar.DAY_OF_MONTH)
        val year = calendar.get(Calendar.YEAR)
        return listOf(
            HolidayEventDef(
                id = "event_winter_$year",
                titleVi = "Lễ Hội Cuối Năm $year",
                titleEn = "Year-End Festival $year",
                descVi = "Quà tri ân người chơi tháng 12 — nhận điểm thưởng xếp hạng miễn phí!",
                descEn = "December player appreciation — claim free seasonal ranking points!",
                dateLabelVi = "Tháng 12 • Đang diễn ra",
                dateLabelEn = "December • Active Now",
                rewardPoints = 80L,
                active = month == 12,
            ),
            HolidayEventDef(
                id = "event_weekly_welcome",
                titleVi = "Sự Kiện Hội Ngộ Bài Việt",
                titleEn = "Bai Viet Gathering Bonus",
                descVi = "Thưởng chào mừng thành viên chơi Tiến Lên, Phỏm, Sâm Lốc & Ba Cây.",
                descEn = "Welcome bonus for playing Vietnamese traditional card games.",
                dateLabelVi = "Sự kiện thường niên • Đang mở",
                dateLabelEn = "Special Event • Open",
                rewardPoints = 60L,
                active = true,
            ),
            HolidayEventDef(
                id = "event_tet_$year",
                titleVi = "Lì Xì Điểm Tết Nguyên Đán",
                titleEn = "Lunar New Year Bonus",
                descVi = "Mừng xuân sum vầy — nhận điểm may mắn đầu năm (không tiền ảo).",
                descEn = "Celebrate Tet together with lucky ranking points.",
                dateLabelVi = "Tháng 1 - 2 Âm/Dương lịch",
                dateLabelEn = "Jan - Feb",
                rewardPoints = 120L,
                active = month == 1 || month == 2,
            ),
            HolidayEventDef(
                id = "event_reunification_$year",
                titleVi = "Chào Mừng Đại Lễ 30/4 - 1/5",
                titleEn = "Spring Holiday 30/4 - 1/5",
                descVi = "Điểm thưởng kỳ nghỉ lễ dành cho các ván đấu giao lưu.",
                descEn = "Holiday ranking bonus for friendly matches.",
                dateLabelVi = "30/04 - 01/05",
                dateLabelEn = "Apr 30 - May 1",
                rewardPoints = 90L,
                active = (month == 4 && day >= 28) || (month == 5 && day <= 3),
            ),
            HolidayEventDef(
                id = "event_national_day_$year",
                titleVi = "Mừng Quốc Khánh 2/9",
                titleEn = "National Day 2/9",
                descVi = "Quà tặng điểm kỷ niệm Quốc Khánh Việt Nam.",
                descEn = "Commemorative National Day points gift.",
                dateLabelVi = "01/09 - 03/09",
                dateLabelEn = "Sep 1 - Sep 3",
                rewardPoints = 100L,
                active = month == 9 && day in 1..5,
            ),
            HolidayEventDef(
                id = "event_mid_autumn_$year",
                titleVi = "Đêm Hội Trăng Rằm Trung Thu",
                titleEn = "Mid-Autumn Moon Festival",
                descVi = "Thưởng điểm phá cỗ Trung Thu cùng bạn bè.",
                descEn = "Mid-Autumn bonus points for playing with friends.",
                dateLabelVi = "Tháng 9 - 10",
                dateLabelEn = "Sep - Oct",
                rewardPoints = 85L,
                active = month == 9 && day in 10..28,
            ),
        ).filter { it.active }
    }

    fun avatarById(id: String): AvatarPreset =
        avatars.firstOrNull { it.id == id } ?: avatars.first()

    fun frameById(id: String): FramePreset =
        frames.firstOrNull { it.id == id } ?: frames.first()

    fun titleById(id: String): TitlePreset =
        titles.firstOrNull { it.id == id } ?: titles.first()

    fun effectiveRanks(config: GlobalGameConfig = GlobalGameConfig()): List<RankTier> {
        return ranks.mapIndexed { idx, tier ->
            if (idx == 0) {
                tier
            } else {
                val overridePts = config.rankMinPoints[tier.id]
                val pts = if (overridePts != null && overridePts >= 0L) overridePts else tier.minPoints
                val effWinRate = if (config.minWinRatePercent == 50) {
                    tier.requiredWinRatePercent
                } else {
                    ((tier.requiredWinRatePercent * config.minWinRatePercent) / 50.0)
                        .toInt()
                        .coerceIn(0, 100)
                }
                val isMajor = majorRankGroup(tier.id) != majorRankGroup(ranks[idx - 1].id)
                val effStreak = if (!isMajor) {
                    0L
                } else if (config.minWinStreak == 5L) {
                    tier.requiredWinStreak
                } else if (config.minWinStreak == 0L) {
                    0L
                } else {
                    kotlin.math.round((tier.requiredWinStreak.toDouble() * config.minWinStreak.toDouble()) / 5.0)
                        .toLong()
                        .coerceAtLeast(1L)
                }
                tier.copy(
                    minPoints = pts,
                    requiredWinRatePercent = effWinRate,
                    requiredWinStreak = effStreak,
                )
            }
        }
    }

    fun rankUpMissions(config: GlobalGameConfig = GlobalGameConfig()): List<RankUpMissionDef> {
        val activeRanks = effectiveRanks(config)
        return (1 until activeRanks.size).map { idx ->
            val from = activeRanks[idx - 1]
            val to = activeRanks[idx]
            val isMajor = majorRankGroup(to.id) != majorRankGroup(from.id)
            RankUpMissionDef(
                id = "rank_up_${to.id}",
                fromTier = from,
                toTier = to,
                targetIdx = idx,
                isMajor = isMajor,
                rewardPoints = if (isMajor) MAJOR_RANK_UP_REWARD_POINTS else MINOR_RANK_UP_REWARD_POINTS,
            )
        }
    }

    fun effectiveMissions(config: GlobalGameConfig = GlobalGameConfig()): List<DailyMissionDef> {
        val custom = config.parsedCustomMissions()
        if (custom.isEmpty()) return dailyMissions
        val existingIds = dailyMissions.mapTo(HashSet()) { it.id }
        return dailyMissions + custom.filter { it.id !in existingIds }
    }

    fun rankProgressFor(
        points: Long,
        wins: Long = 0L,
        totalMatches: Long = 0L,
        winStreak: Long = 0L,
        config: GlobalGameConfig = GlobalGameConfig(),
    ): RankProgress {
        val safePts = points.coerceAtLeast(0L)
        val safeWins = wins.coerceAtLeast(0L)
        val safeMatches = totalMatches.coerceAtLeast(0L)
        val safeStreak = winStreak.coerceAtLeast(0L)

        val activeRanks = effectiveRanks(config)
        val winRatePct = if (safeMatches > 0L) ((safeWins * 100.0) / safeMatches.toDouble()).toInt() else 0

        // Sequential evaluation across each rank transition: 1. Points -> 2. Win Rate -> 3. Win Streak (Major only)
        var currentIdx = 0
        for (idx in 1 until activeRanks.size) {
            val candidate = activeRanks[idx]
            if (safePts < candidate.minPoints) break
            val reqRate = candidate.requiredWinRatePercent
            val passRate = reqRate <= 0 || (safeMatches > 0L && (safeWins * 100L >= safeMatches * reqRate.toLong()))
            if (!passRate) break
            val reqStreak = candidate.requiredWinStreak
            val passStreak = reqStreak <= 0L || safeStreak >= reqStreak
            if (!passStreak) break
            currentIdx = idx
        }

        val current = activeRanks[currentIdx]
        val next = activeRanks.getOrNull(currentIdx + 1)
        val isNextMajor = next != null && majorRankGroup(next.id) != majorRankGroup(current.id)
        val nextReqWinRate = next?.requiredWinRatePercent ?: 0
        val nextReqWinStreak = if (isNextMajor) (next?.requiredWinStreak ?: 0L) else 0L

        val meetsPointsForNext = next == null || safePts >= next.minPoints
        val rawMeetsWinRate = next == null || nextReqWinRate <= 0 ||
            (safeMatches > 0L && (safeWins * 100L >= safeMatches * nextReqWinRate.toLong()))
        val rawMeetsWinStreak = next == null || !isNextMajor || nextReqWinStreak <= 0L || safeStreak >= nextReqWinStreak

        // Strict sequential gates: stage 2 cannot complete before stage 1; stage 3 cannot complete before stage 2
        val meetsWinRate = meetsPointsForNext && rawMeetsWinRate
        val meetsWinStreak = meetsWinRate && rawMeetsWinStreak

        val activeStep = when {
            next == null -> 4
            !meetsPointsForNext -> 1
            !meetsWinRate -> 2
            isNextMajor && !meetsWinStreak -> 3
            else -> 4
        }

        val progress = if (next == null) {
            1f
        } else {
            val stageCount = if (isNextMajor && nextReqWinStreak > 0L) 3f else 2f
            val span = (next.minPoints - current.minPoints).coerceAtLeast(1L)
            val ptsRatio = if (meetsPointsForNext) 1f else {
                ((safePts - current.minPoints).coerceIn(0L, span)).toFloat() / span.toFloat()
            }
            val winRatio = when {
                !meetsPointsForNext -> 0f
                meetsWinRate -> 1f
                nextReqWinRate <= 0 -> 1f
                safeMatches > 0L -> ((safeWins.toDouble() / safeMatches.toDouble()) / (nextReqWinRate / 100.0))
                    .toFloat().coerceIn(0f, 0.99f)
                else -> 0f
            }
            val streakRatio = when {
                !isNextMajor || nextReqWinStreak <= 0L -> 1f
                !meetsWinRate -> 0f
                meetsWinStreak -> 1f
                else -> (safeStreak.toFloat() / nextReqWinStreak.toFloat()).coerceIn(0f, 0.99f)
            }
            when (activeStep) {
                1 -> (ptsRatio / stageCount)
                2 -> ((1f + winRatio) / stageCount)
                3 -> ((2f + streakRatio) / stageCount)
                else -> 1f
            }.coerceIn(0f, 1f)
        }

        return RankProgress(
            currentTier = current,
            nextTier = next,
            points = safePts,
            wins = safeWins,
            totalMatches = safeMatches,
            winStreak = safeStreak,
            winRatePercent = winRatePct,
            requiredWinRatePercent = nextReqWinRate,
            requiredWinStreak = nextReqWinStreak,
            isNextMajorRank = isNextMajor,
            meetsPointsForNext = meetsPointsForNext,
            meetsWinRate = meetsWinRate,
            meetsWinStreak = meetsWinStreak,
            activeSequentialStep = activeStep,
            progress = progress,
        )
    }

    const val MINOR_RANK_UP_REWARD_POINTS = 50L
    const val MAJOR_RANK_UP_REWARD_POINTS = 100L

    fun majorRankGroup(tierId: String): String = when {
        tierId.startsWith("bronze_") -> "bronze"
        tierId.startsWith("silver_") -> "silver"
        tierId.startsWith("gold_") -> "gold"
        tierId.startsWith("platinum_") -> "platinum"
        tierId.startsWith("diamond_") -> "diamond"
        else -> tierId
    }

    fun rankIndexFor(
        points: Long,
        wins: Long = 0L,
        totalMatches: Long = 0L,
        winStreak: Long = 0L,
        config: GlobalGameConfig = GlobalGameConfig(),
    ): Int {
        val activeRanks = effectiveRanks(config)
        val progress = rankProgressFor(points, wins, totalMatches, winStreak, config)
        return activeRanks.indexOfFirst { it.id == progress.currentTier.id }.coerceAtLeast(0)
    }

    fun calculateRankPromotionDelta(
        previousHighestIdx: Int,
        currentIdx: Int,
        config: GlobalGameConfig = GlobalGameConfig(),
    ): RankPromotionDelta {
        val activeRanks = effectiveRanks(config)
        val safePrev = previousHighestIdx.coerceIn(0, activeRanks.lastIndex)
        val safeCur = currentIdx.coerceIn(0, activeRanks.lastIndex)
        if (safeCur <= safePrev) {
            return RankPromotionDelta(newHighestIdx = safePrev, minorCount = 0, majorCount = 0)
        }
        var minor = 0
        var major = 0
        for (idx in (safePrev + 1)..safeCur) {
            val prevGroup = majorRankGroup(activeRanks[idx - 1].id)
            val curGroup = majorRankGroup(activeRanks[idx].id)
            if (prevGroup != curGroup) {
                major += 1
            } else {
                minor += 1
            }
        }
        return RankPromotionDelta(
            newHighestIdx = safeCur,
            minorCount = minor,
            majorCount = major,
        )
    }

    fun colorFromHex(hex: Long): Color = Color(hex)
}

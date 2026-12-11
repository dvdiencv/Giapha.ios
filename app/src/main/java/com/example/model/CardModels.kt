package com.example.model

enum class Suit(val symbol: String, val order: Int, val isRed: Boolean) {
    SPADE("♠", 0, false),
    CLUB("♣", 1, false),
    DIAMOND("♦", 2, true),
    HEART("♥", 3, true);

    companion object {
        fun fromCode(code: String): Suit =
            entries.firstOrNull { it.name == code } ?: SPADE
    }
}

enum class Rank(val label: String, val tienLenPower: Int, val phomValue: Int, val baCayValue: Int) {
    R3("3", 3, 3, 3),
    R4("4", 4, 4, 4),
    R5("5", 5, 5, 5),
    R6("6", 6, 6, 6),
    R7("7", 7, 7, 7),
    R8("8", 8, 8, 8),
    R9("9", 9, 9, 9),
    R10("10", 10, 10, 0),
    RJ("J", 11, 11, 0),
    RQ("Q", 12, 12, 0),
    RK("K", 13, 13, 0),
    RA("A", 14, 1, 1),
    R2("2", 15, 2, 2);

    companion object {
        fun fromCode(code: String): Rank =
            entries.firstOrNull { it.name == code } ?: R3
    }
}

data class PlayingCard(
    val rank: Rank,
    val suit: Suit,
) : Comparable<PlayingCard> {
    val id: String get() = "${rank.name}_${suit.name}"

    val tienLenScore: Int get() = rank.tienLenPower * 4 + suit.order

    override fun compareTo(other: PlayingCard): Int = tienLenScore.compareTo(other.tienLenScore)

    fun toToken(): String = "${rank.name}:${suit.name}"

    companion object {
        fun fromToken(token: String): PlayingCard? {
            val parts = token.split(":")
            if (parts.size != 2) return null
            val r = Rank.entries.firstOrNull { it.name == parts[0] } ?: return null
            val s = Suit.entries.firstOrNull { it.name == parts[1] } ?: return null
            return PlayingCard(r, s)
        }

        fun standardDeck(): List<PlayingCard> =
            Rank.entries.flatMap { r -> Suit.entries.map { s -> PlayingCard(r, s) } }

        fun baCayDeck(): List<PlayingCard> =
            Rank.entries
                .filter { it in listOf(Rank.RA, Rank.R2, Rank.R3, Rank.R4, Rank.R5, Rank.R6, Rank.R7, Rank.R8, Rank.R9) }
                .flatMap { r -> Suit.entries.map { s -> PlayingCard(r, s) } }
    }
}

enum class VietnameseGameType(
    val code: String,
    val titleVi: String,
    val titleEn: String,
    val defaultPlayers: Int,
    val pointsWin: Int,
) {
    TIEN_LEN_MN("TIEN_LEN_MN", "Tiến Lên Miền Nam", "Southern Thirteen", 4, 35),
    SAM_LOC("SAM_LOC", "Sâm Lốc", "Sam Loc", 4, 35),
    PHOM("PHOM", "Phỏm (Tá Lả)", "Phom (Ta La)", 4, 40),
    BA_CAY("BA_CAY", "Ba Cây", "Three Cards", 4, 25);

    companion object {
        fun fromCode(code: String?): VietnameseGameType =
            entries.firstOrNull { it.name == code || it.code == code } ?: TIEN_LEN_MN
    }
}

enum class BotDifficulty(val code: String, val labelVi: String, val labelEn: String) {
    EASY("EASY", "Dễ", "Easy"),
    MEDIUM("MEDIUM", "Trung bình", "Medium"),
    HARD("HARD", "Khó", "Hard");

    companion object {
        fun fromCode(code: String?): BotDifficulty =
            entries.firstOrNull { it.name == code } ?: MEDIUM
    }
}

enum class ComboType {
    INVALID,
    SINGLE,
    PAIR,
    TRIPLE,
    STRAIGHT,
    CONSECUTIVE_PAIRS,
    FOUR_OF_A_KIND,
}

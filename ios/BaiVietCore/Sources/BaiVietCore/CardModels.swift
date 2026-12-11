import Foundation

public enum Suit: String, CaseIterable, Codable, Hashable, Sendable {
    case spade = "SPADE"
    case club = "CLUB"
    case diamond = "DIAMOND"
    case heart = "HEART"

    public var symbol: String {
        switch self {
        case .spade: return "♠"
        case .club: return "♣"
        case .diamond: return "♦"
        case .heart: return "♥"
        }
    }

    public var order: Int {
        switch self {
        case .spade: return 0
        case .club: return 1
        case .diamond: return 2
        case .heart: return 3
        }
    }

    public var isRed: Bool {
        self == .diamond || self == .heart
    }

    public static func fromCode(_ code: String) -> Suit {
        Suit(rawValue: code) ?? .spade
    }
}

public enum Rank: String, CaseIterable, Codable, Hashable, Sendable {
    case r3 = "R3"
    case r4 = "R4"
    case r5 = "R5"
    case r6 = "R6"
    case r7 = "R7"
    case r8 = "R8"
    case r9 = "R9"
    case r10 = "R10"
    case rJ = "RJ"
    case rQ = "RQ"
    case rK = "RK"
    case rA = "RA"
    case r2 = "R2"

    public var label: String {
        switch self {
        case .r3: return "3"
        case .r4: return "4"
        case .r5: return "5"
        case .r6: return "6"
        case .r7: return "7"
        case .r8: return "8"
        case .r9: return "9"
        case .r10: return "10"
        case .rJ: return "J"
        case .rQ: return "Q"
        case .rK: return "K"
        case .rA: return "A"
        case .r2: return "2"
        }
    }

    public var tienLenPower: Int {
        switch self {
        case .r3: return 3
        case .r4: return 4
        case .r5: return 5
        case .r6: return 6
        case .r7: return 7
        case .r8: return 8
        case .r9: return 9
        case .r10: return 10
        case .rJ: return 11
        case .rQ: return 12
        case .rK: return 13
        case .rA: return 14
        case .r2: return 15
        }
    }

    public var phomValue: Int {
        switch self {
        case .r3: return 3
        case .r4: return 4
        case .r5: return 5
        case .r6: return 6
        case .r7: return 7
        case .r8: return 8
        case .r9: return 9
        case .r10: return 10
        case .rJ: return 11
        case .rQ: return 12
        case .rK: return 13
        case .rA: return 1
        case .r2: return 2
        }
    }

    public var baCayValue: Int {
        switch self {
        case .r3: return 3
        case .r4: return 4
        case .r5: return 5
        case .r6: return 6
        case .r7: return 7
        case .r8: return 8
        case .r9: return 9
        case .r10, .rJ, .rQ, .rK: return 0
        case .rA: return 1
        case .r2: return 2
        }
    }

    public static func fromCode(_ code: String) -> Rank {
        Rank(rawValue: code) ?? .r3
    }
}

public struct PlayingCard: Identifiable, Comparable, Codable, Hashable, Sendable {
    public let rank: Rank
    public let suit: Suit

    public init(rank: Rank, suit: Suit) {
        self.rank = rank
        self.suit = suit
    }

    public var id: String { "\(rank.rawValue)_\(suit.rawValue)" }

    public var tienLenScore: Int {
        rank.tienLenPower * 4 + suit.order
    }

    public static func < (lhs: PlayingCard, rhs: PlayingCard) -> Bool {
        lhs.tienLenScore < rhs.tienLenScore
    }

    public func toToken() -> String {
        "\(rank.rawValue):\(suit.rawValue)"
    }

    public static func fromToken(_ token: String) -> PlayingCard? {
        let parts = token.split(separator: ":")
        guard parts.count == 2,
              let r = Rank(rawValue: String(parts[0])),
              let s = Suit(rawValue: String(parts[1])) else {
            return nil
        }
        return PlayingCard(rank: r, suit: s)
    }

    public static func standardDeck() -> [PlayingCard] {
        Rank.allCases.flatMap { r in Suit.allCases.map { s in PlayingCard(rank: r, suit: s) } }
    }

    public static func baCayDeck() -> [PlayingCard] {
        let allowed: Set<Rank> = [.rA, .r2, .r3, .r4, .r5, .r6, .r7, .r8, .r9]
        return Rank.allCases
            .filter { allowed.contains($0) }
            .flatMap { r in Suit.allCases.map { s in PlayingCard(rank: r, suit: s) } }
    }
}

public enum VietnameseGameType: String, CaseIterable, Codable, Hashable, Sendable {
    case tienLenMN = "TIEN_LEN_MN"
    case samLoc = "SAM_LOC"
    case phom = "PHOM"
    case baCay = "BA_CAY"

    public var code: String { rawValue }

    public var titleVi: String {
        switch self {
        case .tienLenMN: return "Tiến Lên Miền Nam"
        case .samLoc: return "Sâm Lốc"
        case .phom: return "Phỏm (Tá Lả)"
        case .baCay: return "Ba Cây"
        }
    }

    public var titleEn: String {
        switch self {
        case .tienLenMN: return "Southern Thirteen"
        case .samLoc: return "Sam Loc"
        case .phom: return "Phom (Ta La)"
        case .baCay: return "Three Cards"
        }
    }

    public var defaultPlayers: Int { 4 }

    public var pointsWin: Int {
        switch self {
        case .tienLenMN: return 35
        case .samLoc: return 35
        case .phom: return 40
        case .baCay: return 25
        }
    }

    public static func fromCode(_ code: String?) -> VietnameseGameType {
        guard let code else { return .tienLenMN }
        return VietnameseGameType(rawValue: code) ?? .tienLenMN
    }
}

public enum BotDifficulty: String, CaseIterable, Codable, Hashable, Sendable {
    case easy = "EASY"
    case medium = "MEDIUM"
    case hard = "HARD"

    public var code: String { rawValue }

    public var labelVi: String {
        switch self {
        case .easy: return "Dễ"
        case .medium: return "Trung bình"
        case .hard: return "Khó"
        }
    }

    public var labelEn: String {
        switch self {
        case .easy: return "Easy"
        case .medium: return "Medium"
        case .hard: return "Hard"
        }
    }

    public static func fromCode(_ code: String?) -> BotDifficulty {
        guard let code else { return .medium }
        return BotDifficulty(rawValue: code) ?? .medium
    }
}

public enum ComboType: String, Codable, Hashable, Sendable {
    case invalid = "INVALID"
    case single = "SINGLE"
    case pair = "PAIR"
    case triple = "TRIPLE"
    case straight = "STRAIGHT"
    case consecutivePairs = "CONSECUTIVE_PAIRS"
    case fourOfAKind = "FOUR_OF_A_KIND"
}

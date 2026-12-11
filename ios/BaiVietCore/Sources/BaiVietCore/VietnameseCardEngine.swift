import Foundation

public struct ComboInfo: Equatable, Sendable {
    public let type: ComboType
    public let cards: [PlayingCard]
    public let highCard: PlayingCard
    public let length: Int
    public let straightPower: Int

    public init(
        type: ComboType,
        cards: [PlayingCard],
        highCard: PlayingCard,
        length: Int? = nil,
        straightPower: Int? = nil
    ) {
        self.type = type
        self.cards = cards
        self.highCard = highCard
        self.length = length ?? cards.sizeOrZero
        self.straightPower = straightPower ?? highCard.tienLenScore
    }
}

private extension Array {
    var sizeOrZero: Int { count }
}

public struct LaidMeld: Identifiable, Equatable, Hashable, Sendable {
    public let id: String
    public let ownerUid: String
    public let ownerName: String
    public let cards: [PlayingCard]

    public init(id: String, ownerUid: String, ownerName: String, cards: [PlayingCard]) {
        self.id = id
        self.ownerUid = ownerUid
        self.ownerName = ownerName
        self.cards = cards
    }
}

public struct PlayerTableState: Identifiable, Equatable, Hashable, Sendable {
    public var id: String { uid }
    public let uid: String
    public let name: String
    public let avatarId: String
    public let bot: Bool
    public var hand: [PlayingCard]
    public var passedThisRound: Bool
    public var eatenCards: [PlayingCard]
    public var melds: [[PlayingCard]]
    public var score: Int
    public var hasLaidDown: Bool
    public var declaredSam: Bool
    public var finishRank: Int // 0 = still playing, 1 = Nhất, 2 = Nhì, 3 = Ba, 4 = Bét

    public init(
        uid: String,
        name: String,
        avatarId: String,
        bot: Bool,
        hand: [PlayingCard],
        passedThisRound: Bool = false,
        eatenCards: [PlayingCard] = [],
        melds: [[PlayingCard]] = [],
        score: Int = 0,
        hasLaidDown: Bool = false,
        declaredSam: Bool = false,
        finishRank: Int = 0
    ) {
        self.uid = uid
        self.name = name
        self.avatarId = avatarId
        self.bot = bot
        self.hand = hand
        self.passedThisRound = passedThisRound
        self.eatenCards = eatenCards
        self.melds = melds
        self.score = score
        self.hasLaidDown = hasLaidDown
        self.declaredSam = declaredSam
        self.finishRank = finishRank
    }
}

public struct GameTableState: Equatable, Sendable {
    public var gameType: VietnameseGameType
    public var difficulty: BotDifficulty
    public var isOnline: Bool
    public var players: [PlayerTableState]
    public var currentTurnIndex: Int
    public var lastPlayerIndex: Int?
    public var lastComboCards: [PlayingCard]
    public var deck: [PlayingCard]
    public var discardPile: [PlayingCard]
    public var phomPhase: String // "DRAW", "DISCARD", "REVEAL"
    public var roundNumber: Int
    public var turnCount: Int
    public var winnerUid: String?
    public var summaryNoteVi: String
    public var summaryNoteEn: String
    public var statusLogVi: String
    public var statusLogEn: String
    public var laidMelds: [LaidMeld]
    public var samDeclarerUid: String?
    public var threeSpadeRequired: Bool
    public var baCayDealerUid: String?
    public var finishOrderUids: [String]

    public init(
        gameType: VietnameseGameType,
        difficulty: BotDifficulty,
        isOnline: Bool,
        players: [PlayerTableState],
        currentTurnIndex: Int,
        lastPlayerIndex: Int?,
        lastComboCards: [PlayingCard],
        deck: [PlayingCard],
        discardPile: [PlayingCard],
        phomPhase: String = "DRAW",
        roundNumber: Int = 1,
        turnCount: Int = 0,
        winnerUid: String? = nil,
        summaryNoteVi: String = "",
        summaryNoteEn: String = "",
        statusLogVi: String = "",
        statusLogEn: String = "",
        laidMelds: [LaidMeld] = [],
        samDeclarerUid: String? = nil,
        threeSpadeRequired: Bool = false,
        baCayDealerUid: String? = nil,
        finishOrderUids: [String] = []
    ) {
        self.gameType = gameType
        self.difficulty = difficulty
        self.isOnline = isOnline
        self.players = players
        self.currentTurnIndex = currentTurnIndex
        self.lastPlayerIndex = lastPlayerIndex
        self.lastComboCards = lastComboCards
        self.deck = deck
        self.discardPile = discardPile
        self.phomPhase = phomPhase
        self.roundNumber = roundNumber
        self.turnCount = turnCount
        self.winnerUid = winnerUid
        self.summaryNoteVi = summaryNoteVi
        self.summaryNoteEn = summaryNoteEn
        self.statusLogVi = statusLogVi
        self.statusLogEn = statusLogEn
        self.laidMelds = laidMelds
        self.samDeclarerUid = samDeclarerUid
        self.threeSpadeRequired = threeSpadeRequired
        self.baCayDealerUid = baCayDealerUid
        self.finishOrderUids = finishOrderUids
    }
}

public struct TableSeatSeed: Sendable {
    public let uid: String
    public let name: String
    public let avatarId: String
    public let bot: Bool

    public init(uid: String, name: String, avatarId: String, bot: Bool) {
        self.uid = uid
        self.name = name
        self.avatarId = avatarId
        self.bot = bot
    }
}

public enum VietnameseCardEngine {

    public static func rankTitleVi(rank: Int, totalPlayers: Int) -> String {
        if rank == 1 { return "Nhất" }
        if rank == totalPlayers { return "Bét" }
        if rank == 2 { return "Nhì" }
        if rank == 3 { return "Ba" }
        return "Hạng \(rank)"
    }

    public static func rankTitleEn(rank: Int, totalPlayers: Int) -> String {
        if rank == 1 { return "1st" }
        if rank == totalPlayers { return "Last" }
        if rank == 2 { return "2nd" }
        if rank == 3 { return "3rd" }
        return "#\(rank)"
    }

    public static func createNewMatch(
        gameType: VietnameseGameType,
        difficulty: BotDifficulty,
        isOnline: Bool,
        seats: [TableSeatSeed]
    ) -> GameTableState {
        let count = min(max(seats.count, 2), 4)
        let activeSeats = Array(seats.prefix(count))

        switch gameType {
        case .tienLenMN:
            return createTienLenOrSam(
                gameType: gameType,
                cardsPerPlayer: 13,
                difficulty: difficulty,
                isOnline: isOnline,
                seats: activeSeats
            )
        case .samLoc:
            return createTienLenOrSam(
                gameType: gameType,
                cardsPerPlayer: 10,
                difficulty: difficulty,
                isOnline: isOnline,
                seats: activeSeats
            )
        case .phom:
            return createPhom(
                difficulty: difficulty,
                isOnline: isOnline,
                seats: activeSeats
            )
        case .baCay:
            return createBaCay(
                difficulty: difficulty,
                isOnline: isOnline,
                seats: activeSeats
            )
        }
    }

    private static func createTienLenOrSam(
        gameType: VietnameseGameType,
        cardsPerPlayer: Int,
        difficulty: BotDifficulty,
        isOnline: Bool,
        seats: [TableSeatSeed]
    ) -> GameTableState {
        let shuffled = PlayingCard.standardDeck().shuffled()
        let players: [PlayerTableState] = seats.enumerated().map { idx, seat in
            let start = idx * cardsPerPlayer
            let end = start + cardsPerPlayer
            let hand = Array(shuffled[start..<end]).sorted()
            return PlayerTableState(
                uid: seat.uid,
                name: seat.name,
                avatarId: seat.avatarId,
                bot: seat.bot,
                hand: hand
            )
        }

        if gameType == .tienLenMN {
            if let instantWinner = players.first(where: { checkTienLenToiTrang($0.hand) != nil }),
               let reason = checkTienLenToiTrang(instantWinner.hand) {
                let firstIdx = players.firstIndex(where: { $0.uid == instantWinner.uid }) ?? 0
                let othersSorted = players
                    .filter { $0.uid != instantWinner.uid }
                    .sorted { $0.hand.reduce(0) { $0 + $1.rank.tienLenPower } < $1.hand.reduce(0) { $0 + $1.rank.tienLenPower } }
                let orderedUids = [instantWinner.uid] + othersSorted.map(\.uid)
                let rankedPlayers = players.map { p in
                    var copy = p
                    copy.finishRank = (orderedUids.firstIndex(of: p.uid) ?? 0) + 1
                    return copy
                }
                return GameTableState(
                    gameType: gameType,
                    difficulty: difficulty,
                    isOnline: isOnline,
                    players: rankedPlayers,
                    currentTurnIndex: firstIdx,
                    lastPlayerIndex: firstIdx,
                    lastComboCards: [],
                    deck: [],
                    discardPile: [],
                    roundNumber: 1,
                    turnCount: 1,
                    winnerUid: instantWinner.uid,
                    summaryNoteVi: "\(instantWinner.name) Tới Trắng (\(reason.0))!",
                    summaryNoteEn: "\(instantWinner.name) Instant Win (\(reason.1))!",
                    statusLogVi: "\(instantWinner.name) Tới Trắng (\(reason.0))!",
                    statusLogEn: "\(instantWinner.name) Instant Win (\(reason.1))!",
                    finishOrderUids: orderedUids
                )
            }
        }

        let threeSpade = PlayingCard(rank: .r3, suit: .spade)
        let threeSpadeIdx: Int? = gameType == .tienLenMN
            ? players.firstIndex(where: { $0.hand.contains(threeSpade) })
            : nil

        let firstIndex: Int
        if let threeSpadeIdx {
            firstIndex = threeSpadeIdx
        } else {
            firstIndex = players.indices.min { a, b in
                let minA = players[a].hand.map(\.tienLenScore).min() ?? Int.max
                let minB = players[b].hand.map(\.tienLenScore).min() ?? Int.max
                return minA < minB
            } ?? 0
        }

        let mustPlayThreeSpade = gameType == .tienLenMN && threeSpadeIdx != nil
        let starterName = players[firstIndex].name
        let logVi: String
        let logEn: String
        if mustPlayThreeSpade {
            logVi = "Ván mới! \(starterName) cầm 3♠ đi trước."
            logEn = "New match! \(starterName) holds 3♠ and leads."
        } else if gameType == .samLoc {
            logVi = "Sâm Lốc bắt đầu! \(starterName) đi trước (có thể Báo Sâm)."
            logEn = "Sam Loc started! \(starterName) leads (Declare Sam available)."
        } else {
            logVi = "Ván mới bắt đầu! \(starterName) đi trước."
            logEn = "Match started! \(starterName) goes first."
        }

        return GameTableState(
            gameType: gameType,
            difficulty: difficulty,
            isOnline: isOnline,
            players: players,
            currentTurnIndex: firstIndex,
            lastPlayerIndex: nil,
            lastComboCards: [],
            deck: [],
            discardPile: [],
            roundNumber: 1,
            turnCount: 0,
            statusLogVi: logVi,
            statusLogEn: logEn,
            threeSpadeRequired: mustPlayThreeSpade
        )
    }

    public static func checkTienLenToiTrang(_ hand: [PlayingCard]) -> (String, String)? {
        guard hand.count >= 13 else { return nil }
        let byRank = Dictionary(grouping: hand, by: \.rank)
        if byRank[.r2]?.count == 4 {
            return ("Tứ quý Heo", "Four 2s")
        }
        let dragonRanks = Rank.allCases.filter { $0 != .r2 }
        if dragonRanks.allSatisfy({ (byRank[$0]?.count ?? 0) >= 1 }) {
            return ("Sảnh rồng", "Dragon Straight")
        }
        let pairCount = byRank.values.reduce(0) { $0 + $1.count / 2 }
        if pairCount >= 6 {
            return ("6 Đôi", "6 Pairs")
        }
        let pairPowers = byRank
            .filter { $0.key != .r2 && $0.value.count >= 2 }
            .keys
            .map(\.tienLenPower)
            .sorted()
        var consecutive = 1
        if pairPowers.count > 1 {
            for i in 1..<pairPowers.count {
                if pairPowers[i] == pairPowers[i - 1] + 1 {
                    consecutive += 1
                    if consecutive >= 5 {
                        return ("5 Đôi thông", "5 Consecutive Pairs")
                    }
                } else {
                    consecutive = 1
                }
            }
        }
        return nil
    }

    private static func createPhom(
        difficulty: BotDifficulty,
        isOnline: Bool,
        seats: [TableSeatSeed]
    ) -> GameTableState {
        let shuffled = PlayingCard.standardDeck().shuffled()
        var offset = 0
        var players: [PlayerTableState] = []
        for (idx, seat) in seats.enumerated() {
            let count = idx == 0 ? 10 : 9
            let hand = Array(shuffled[offset..<(offset + count)]).sorted()
            offset += count
            players.append(
                PlayerTableState(
                    uid: seat.uid,
                    name: seat.name,
                    avatarId: seat.avatarId,
                    bot: seat.bot,
                    hand: hand
                )
            )
        }
        let remainingDeck = Array(shuffled.dropFirst(offset))
        return GameTableState(
            gameType: .phom,
            difficulty: difficulty,
            isOnline: isOnline,
            players: players,
            currentTurnIndex: 0,
            lastPlayerIndex: nil,
            lastComboCards: [],
            deck: remainingDeck,
            discardPile: [],
            phomPhase: "DISCARD",
            roundNumber: 1,
            turnCount: 0,
            statusLogVi: "Phỏm bắt đầu! \(players[0].name) đánh lá đầu tiên.",
            statusLogEn: "Phom started! \(players[0].name) discards first."
        )
    }

    private static func createBaCay(
        difficulty: BotDifficulty,
        isOnline: Bool,
        seats: [TableSeatSeed]
    ) -> GameTableState {
        let shuffled = PlayingCard.baCayDeck().shuffled()
        let players: [PlayerTableState] = seats.enumerated().map { idx, seat in
            let start = idx * 3
            let hand = Array(shuffled[start..<(start + 3)]).sorted()
            let total = hand.reduce(0) { $0 + $1.rank.baCayValue }
            let modScore = total % 10
            let displayScore = modScore == 0 ? 10 : modScore
            return PlayerTableState(
                uid: seat.uid,
                name: seat.name,
                avatarId: seat.avatarId,
                bot: seat.bot,
                hand: hand,
                score: displayScore
            )
        }
        return GameTableState(
            gameType: .baCay,
            difficulty: difficulty,
            isOnline: isOnline,
            players: players,
            currentTurnIndex: 0,
            lastPlayerIndex: nil,
            lastComboCards: [],
            deck: [],
            discardPile: [],
            phomPhase: "REVEAL",
            roundNumber: 1,
            turnCount: 1,
            statusLogVi: "Đã chia 3 lá! Chạm từng lá để nặn hoặc Lật Bài.",
            statusLogEn: "3 cards dealt! Tap cards or press Reveal to compare.",
            baCayDealerUid: players.first?.uid
        )
    }

    public static func isBaCaySap(_ hand: [PlayingCard]) -> Bool {
        hand.count == 3 && hand.allSatisfy { $0.rank == hand[0].rank }
    }

    public static func baCayScoreLabel(hand: [PlayingCard], score: Int, isVi: Bool) -> String {
        if isBaCaySap(hand) {
            return isVi ? "Sáp \(hand[0].rank.label)" : "Trips \(hand[0].rank.label)"
        }
        if score == 10 {
            return isVi ? "10 điểm (Mười)" : "10 pts (Perfect)"
        }
        return isVi ? "\(score) điểm" : "\(score) pts"
    }

    private static func baCayHandStrength(_ player: PlayerTableState) -> Int {
        let hand = player.hand
        if isBaCaySap(hand) {
            let sapRank = hand[0].rank == .rA ? 14 : hand[0].rank.baCayValue
            return 10_000 + sapRank * 100
        }
        let maxCard = hand.map { baCayCardRank($0) }.max() ?? 0
        return player.score * 100 + maxCard
    }

    public static func revealBaCay(_ state: GameTableState) -> GameTableState {
        guard state.gameType == .baCay, state.winnerUid == nil else { return state }
        let sortedByStrength = state.players.sorted { baCayHandStrength($0) > baCayHandStrength($1) }
        let orderedUids = sortedByStrength.map(\.uid)
        let rankedPlayers = state.players.map { p in
            var copy = p
            copy.finishRank = (orderedUids.firstIndex(of: p.uid) ?? 0) + 1
            return copy
        }
        guard let winner = sortedByStrength.first else { return state }
        let labelVi = baCayScoreLabel(hand: winner.hand, score: winner.score, isVi: true)
        let labelEn = baCayScoreLabel(hand: winner.hand, score: winner.score, isVi: false)

        var next = state
        next.players = rankedPlayers
        next.winnerUid = winner.uid
        next.finishOrderUids = orderedUids
        next.summaryNoteVi = "\(winner.name) Nhất với \(labelVi)!"
        next.summaryNoteEn = "\(winner.name) 1st with \(labelEn)!"
        next.statusLogVi = "Kết quả Ba Cây: \(winner.name) (\(labelVi)) về Nhất!"
        next.statusLogEn = "Three Cards result: \(winner.name) (\(labelEn)) places 1st!"
        return next
    }

    private static func baCayCardRank(_ card: PlayingCard) -> Int {
        let suitOrder: Int
        switch card.suit {
        case .diamond: suitOrder = 3
        case .heart: suitOrder = 2
        case .club: suitOrder = 1
        case .spade: suitOrder = 0
        }
        let rankOrder = card.rank == .rA ? 14 : card.rank.baCayValue
        return suitOrder * 20 + rankOrder
    }

    // MARK: - Hand Arrangement

    public static func movePlayerCard(
        state: GameTableState,
        uid: String,
        card: PlayingCard,
        delta: Int
    ) -> GameTableState {
        guard delta != 0 else { return state }
        var next = state
        next.players = state.players.map { p in
            guard p.uid == uid, let idx = p.hand.firstIndex(where: { $0.id == card.id }) else {
                return p
            }
            let target = min(max(idx + delta, 0), p.hand.count - 1)
            guard target != idx else { return p }
            var copy = p
            var hand = copy.hand
            let item = hand.remove(at: idx)
            hand.insert(item, at: target)
            copy.hand = hand
            return copy
        }
        return next
    }

    public static func reorderPlayerCard(
        state: GameTableState,
        uid: String,
        cardId: String,
        targetIndex: Int
    ) -> GameTableState {
        var next = state
        next.players = state.players.map { p in
            guard p.uid == uid, let idx = p.hand.firstIndex(where: { $0.id == cardId }) else {
                return p
            }
            let clamped = min(max(targetIndex, 0), p.hand.count - 1)
            guard clamped != idx else { return p }
            var copy = p
            var hand = copy.hand
            let item = hand.remove(at: idx)
            hand.insert(item, at: clamped)
            copy.hand = hand
            return copy
        }
        return next
    }

    public static func sortPlayerHand(state: GameTableState, uid: String) -> GameTableState {
        var next = state
        next.players = state.players.map { p in
            guard p.uid == uid else { return p }
            var copy = p
            if state.gameType == .phom {
                let (melds, deadwood) = findBestPhomMelds(p.hand)
                let sortedDead = deadwood.sorted {
                    phomSeqRank($0.rank) * 4 + $0.suit.order < phomSeqRank($1.rank) * 4 + $1.suit.order
                }
                copy.hand = melds.flatMap { $0 } + sortedDead
            } else {
                copy.hand = p.hand.sorted()
            }
            return copy
        }
        return next
    }

    // MARK: - Tiến Lên & Sâm Lốc

    public static func detectCombo(_ cards: [PlayingCard], gameType: VietnameseGameType) -> ComboInfo {
        guard !cards.isEmpty else {
            return ComboInfo(type: .invalid, cards: [], highCard: PlayingCard(rank: .r3, suit: .spade))
        }
        let sorted = cards.sorted()
        let n = sorted.count

        if n == 1 {
            return ComboInfo(type: .single, cards: sorted, highCard: sorted[0], straightPower: sorted[0].tienLenScore)
        }
        if n == 2 && sorted[0].rank == sorted[1].rank {
            return ComboInfo(type: .pair, cards: sorted, highCard: sorted[1], straightPower: sorted[1].tienLenScore)
        }
        if n == 3 && sorted.allSatisfy({ $0.rank == sorted[0].rank }) {
            return ComboInfo(type: .triple, cards: sorted, highCard: sorted[2], straightPower: sorted[2].tienLenScore)
        }
        if n == 4 && sorted.allSatisfy({ $0.rank == sorted[0].rank }) {
            return ComboInfo(type: .fourOfAKind, cards: sorted, highCard: sorted[3], straightPower: sorted[3].tienLenScore)
        }

        if n >= 6 && n % 2 == 0 && sorted.none({ $0.rank == .r2 }) {
            var isPairs = true
            var i = 0
            while i < n {
                if sorted[i].rank != sorted[i + 1].rank {
                    isPairs = false
                    break
                }
                if i >= 2 && sorted[i].rank.tienLenPower != sorted[i - 2].rank.tienLenPower + 1 {
                    isPairs = false
                    break
                }
                i += 2
            }
            if isPairs, let last = sorted.last {
                return ComboInfo(
                    type: .consecutivePairs,
                    cards: sorted,
                    highCard: last,
                    length: n / 2,
                    straightPower: last.tienLenScore
                )
            }
        }

        if n >= 3 {
            if gameType == .samLoc {
                let standardNo2 = sorted.none({ $0.rank == .r2 }) && isConsecutive(sorted.map(\.rank.tienLenPower))
                if standardNo2, let last = sorted.last {
                    return ComboInfo(
                        type: .straight,
                        cards: sorted,
                        highCard: last,
                        length: n,
                        straightPower: last.rank.tienLenPower
                    )
                }
                let lowSorted = sorted.sorted { phomSeqRank($0.rank) < phomSeqRank($1.rank) }
                if isConsecutive(lowSorted.map { phomSeqRank($0.rank) }), let last = lowSorted.last {
                    return ComboInfo(
                        type: .straight,
                        cards: lowSorted,
                        highCard: last,
                        length: n,
                        straightPower: phomSeqRank(last.rank)
                    )
                }
            } else {
                if sorted.none({ $0.rank == .r2 }) && isConsecutive(sorted.map(\.rank.tienLenPower)),
                   let last = sorted.last {
                    return ComboInfo(
                        type: .straight,
                        cards: sorted,
                        highCard: last,
                        length: n,
                        straightPower: last.tienLenScore
                    )
                }
            }
        }

        return ComboInfo(type: .invalid, cards: sorted, highCard: sorted.last ?? sorted[0])
    }

    private static func isConsecutive(_ values: [Int]) -> Bool {
        guard values.count > 1 else { return true }
        for i in 1..<values.count {
            if values[i] != values[i - 1] + 1 { return false }
        }
        return true
    }

    public static func canBeat(
        selected: [PlayingCard],
        tableCards: [PlayingCard],
        gameType: VietnameseGameType,
        remainingHandCountAfterPlay: Int,
        requireThreeSpade: Bool = false
    ) -> Bool {
        let next = detectCombo(selected, gameType: gameType)
        guard next.type != .invalid else { return false }

        if requireThreeSpade && tableCards.isEmpty {
            let threeSpade = PlayingCard(rank: .r3, suit: .spade)
            if !selected.contains(threeSpade) { return false }
        }

        if gameType == .samLoc && remainingHandCountAfterPlay == 0 && selected.contains(where: { $0.rank == .r2 }) {
            return false
        }

        if tableCards.isEmpty { return true }
        let prev = detectCombo(tableCards, gameType: gameType)
        if prev.type == .invalid { return true }

        if gameType == .tienLenMN {
            if next.type == .consecutivePairs && next.length == 3 &&
                prev.type == .single && prev.highCard.rank == .r2 {
                return true
            }
            if next.type == .fourOfAKind {
                if prev.highCard.rank == .r2 && (prev.type == .single || prev.type == .pair) {
                    return true
                }
                if prev.type == .consecutivePairs && prev.length == 3 {
                    return true
                }
            }
            if next.type == .consecutivePairs && next.length >= 4 {
                if prev.highCard.rank == .r2 && (prev.type == .single || prev.type == .pair) {
                    return true
                }
                if prev.type == .fourOfAKind { return true }
                if prev.type == .consecutivePairs && prev.length < next.length { return true }
            }
        } else if gameType == .samLoc {
            if next.type == .fourOfAKind && prev.type == .single && prev.highCard.rank == .r2 {
                return true
            }
        }

        if next.type != prev.type || next.length != prev.length { return false }

        if gameType == .samLoc {
            if next.type == .straight {
                return next.straightPower > prev.straightPower
            } else {
                return next.highCard.rank.tienLenPower > prev.highCard.rank.tienLenPower
            }
        } else {
            return next.highCard.tienLenScore > prev.highCard.tienLenScore
        }
    }

    public static func declareSam(state: GameTableState, uid: String) -> GameTableState {
        guard state.gameType == .samLoc,
              state.turnCount == 0,
              state.winnerUid == nil,
              let idx = state.players.firstIndex(where: { $0.uid == uid }) else {
            return state
        }
        let player = state.players[idx]
        var next = state
        next.players = state.players.enumerated().map { i, p in
            var copy = p
            if i == idx {
                copy.declaredSam = true
                copy.passedThisRound = false
            }
            return copy
        }
        next.currentTurnIndex = idx
        next.lastPlayerIndex = nil
        next.lastComboCards = []
        next.samDeclarerUid = uid
        next.statusLogVi = "⚡ \(player.name) Báo Sâm! Ai chặn được sẽ thắng ngay."
        next.statusLogEn = "⚡ \(player.name) declared Sam! Block once to win."
        return next
    }

    public static func playCards(state: GameTableState, cards: [PlayingCard]) -> GameTableState {
        guard state.winnerUid == nil else { return state }
        let player = state.players[state.currentTurnIndex]
        guard player.finishRank == 0 else { return state }
        let detected = detectCombo(cards, gameType: state.gameType)
        let sortedPlay = detected.cards.isEmpty ? cards.sorted() : detected.cards
        guard containsAllCards(player.hand, subset: sortedPlay) else { return state }
        let remaining = removingCards(player.hand, cardsToRemove: sortedPlay)

        let mustThreeSpade = state.gameType == .tienLenMN && state.threeSpadeRequired && state.turnCount == 0
        guard canBeat(
            selected: sortedPlay,
            tableCards: state.lastComboCards,
            gameType: state.gameType,
            remainingHandCountAfterPlay: remaining.count,
            requireThreeSpade: mustThreeSpade
        ) else {
            return state
        }

        let cardText = sortedPlay.map { "\($0.rank.label)\($0.suit.symbol)" }.joined(separator: " ")

        if state.gameType == .samLoc,
           let declarer = state.samDeclarerUid,
           declarer != player.uid,
           !state.lastComboCards.isEmpty {
            let updatedPlayers = state.players.enumerated().map { idx, p in
                var copy = p
                if idx == state.currentTurnIndex { copy.hand = remaining }
                return copy
            }
            let declarerName = updatedPlayers.first(where: { $0.uid == declarer })?.name ?? "Player"
            let orderedUids = [player.uid] +
                updatedPlayers.filter { $0.uid != player.uid && $0.uid != declarer }.map(\.uid) +
                [declarer]
            let rankedPlayers = updatedPlayers.map { p in
                var copy = p
                copy.finishRank = (orderedUids.firstIndex(of: p.uid) ?? 0) + 1
                return copy
            }
            let noteVi = "\(player.name) Bắt Sâm của \(declarerName) (\(cardText))!"
            let noteEn = "\(player.name) caught \(declarerName)'s Sam (\(cardText))!"
            var next = state
            next.players = rankedPlayers
            next.lastPlayerIndex = state.currentTurnIndex
            next.lastComboCards = sortedPlay
            next.turnCount = state.turnCount + 1
            next.winnerUid = player.uid
            next.finishOrderUids = orderedUids
            next.summaryNoteVi = noteVi
            next.summaryNoteEn = noteEn
            next.statusLogVi = noteVi
            next.statusLogEn = noteEn
            return next
        }

        if remaining.isEmpty {
            let newFinishRank = state.finishOrderUids.count + 1
            let updatedOrder = state.finishOrderUids + [player.uid]
            let updatedPlayers = state.players.enumerated().map { idx, p in
                var copy = p
                if idx == state.currentTurnIndex {
                    copy.hand = []
                    copy.finishRank = newFinishRank
                    copy.passedThisRound = true
                }
                return copy
            }
            let stillPlaying = updatedPlayers.filter { $0.finishRank == 0 }
            let rankLabelVi = rankTitleVi(rank: newFinishRank, totalPlayers: updatedPlayers.count)
            let rankLabelEn = rankTitleEn(rank: newFinishRank, totalPlayers: updatedPlayers.count)

            if stillPlaying.count <= 1 {
                let finalOrder = stillPlaying.count == 1 ? updatedOrder + [stillPlaying[0].uid] : updatedOrder
                let finalPlayers = updatedPlayers.map { p in
                    var copy = p
                    copy.finishRank = (finalOrder.firstIndex(of: p.uid) ?? 0) + 1
                    return copy
                }
                let firstPlace = finalPlayers.first(where: { $0.finishRank == 1 }) ?? player
                let isSamWin = state.gameType == .samLoc && state.samDeclarerUid == firstPlace.uid
                let podiumVi = finalOrder.enumerated().map { i, uid in
                    let name = finalPlayers.first(where: { $0.uid == uid })?.name ?? "Player"
                    return "\(rankTitleVi(rank: i + 1, totalPlayers: finalPlayers.count)): \(name)"
                }.joined(separator: " • ")
                let podiumEn = finalOrder.enumerated().map { i, uid in
                    let name = finalPlayers.first(where: { $0.uid == uid })?.name ?? "Player"
                    return "\(rankTitleEn(rank: i + 1, totalPlayers: finalPlayers.count)): \(name)"
                }.joined(separator: " • ")

                var next = state
                next.players = finalPlayers
                next.lastPlayerIndex = state.currentTurnIndex
                next.lastComboCards = sortedPlay
                next.turnCount = state.turnCount + 1
                next.winnerUid = firstPlace.uid
                next.finishOrderUids = finalOrder
                next.threeSpadeRequired = false
                next.summaryNoteVi = isSamWin ? "\(firstPlace.name) Báo Sâm thành công! \(podiumVi)" : podiumVi
                next.summaryNoteEn = isSamWin ? "\(firstPlace.name) Sam Sweep! \(podiumEn)" : podiumEn
                next.statusLogVi = "Kết thúc ván! \(podiumVi)"
                next.statusLogEn = "Match complete! \(podiumEn)"
                return next
            }

            let nextIdx = nextActivePlayerIndex(players: updatedPlayers, fromIdx: state.currentTurnIndex)
            let activeStillInRound = stillPlaying.filter { !$0.passedThisRound }
            let resetForNextTurn = activeStillInRound.isEmpty
            let nextPlayers: [PlayerTableState] = resetForNextTurn
                ? updatedPlayers.map { p in
                    var copy = p
                    if copy.finishRank == 0 { copy.passedThisRound = false }
                    return copy
                }
                : updatedPlayers

            var next = state
            next.players = nextPlayers
            next.currentTurnIndex = nextIdx
            next.lastPlayerIndex = resetForNextTurn ? nil : state.currentTurnIndex
            next.lastComboCards = resetForNextTurn ? [] : sortedPlay
            next.roundNumber = resetForNextTurn ? state.roundNumber + 1 : state.roundNumber
            next.turnCount = state.turnCount + 1
            next.finishOrderUids = updatedOrder
            next.threeSpadeRequired = false
            next.statusLogVi = "🏅 \(player.name) về \(rankLabelVi)! Tiếp tục chơi phân hạng tiếp theo."
            next.statusLogEn = "🏅 \(player.name) finished \(rankLabelEn)! Play continues for remaining places."
            return next
        }

        let updatedPlayers = state.players.enumerated().map { idx, p in
            var copy = p
            if idx == state.currentTurnIndex { copy.hand = remaining }
            return copy
        }
        let nextIdx = nextActivePlayerIndex(players: updatedPlayers, fromIdx: state.currentTurnIndex)
        let prevCombo = detectCombo(state.lastComboCards, gameType: state.gameType)
        let nextCombo = detectCombo(sortedPlay, gameType: state.gameType)
        let wasBomb = !state.lastComboCards.isEmpty &&
            prevCombo.highCard.rank == .r2 &&
            (nextCombo.type == .fourOfAKind || nextCombo.type == .consecutivePairs)

        let baoOneVi = (state.gameType == .samLoc && remaining.count == 1) ? " ⚠️ Báo 1!" : ""
        let baoOneEn = (state.gameType == .samLoc && remaining.count == 1) ? " ⚠️ 1 card left!" : ""
        let bombVi = wasBomb ? " 💥 Chặt Heo!" : ""
        let bombEn = wasBomb ? " 💥 Bomb!" : ""

        var next = state
        next.players = updatedPlayers
        next.currentTurnIndex = nextIdx
        next.lastPlayerIndex = state.currentTurnIndex
        next.lastComboCards = sortedPlay
        next.turnCount = state.turnCount + 1
        next.threeSpadeRequired = false
        next.statusLogVi = "\(player.name) đánh \(cardText)\(bombVi)\(baoOneVi)"
        next.statusLogEn = "\(player.name) played \(cardText)\(bombEn)\(baoOneEn)"
        return next
    }

    public static func passTurn(_ state: GameTableState) -> GameTableState {
        guard state.winnerUid == nil, !state.lastComboCards.isEmpty else { return state }
        let player = state.players[state.currentTurnIndex]
        let updatedPlayers = state.players.enumerated().map { idx, p in
            var copy = p
            if idx == state.currentTurnIndex { copy.passedThisRound = true }
            return copy
        }

        let activeUnpassed = updatedPlayers.indices.filter { idx in
            let p = updatedPlayers[idx]
            return p.finishRank == 0 && !p.passedThisRound
        }
        let lastPlayerStillInGame: Bool = {
            guard let lpi = state.lastPlayerIndex, updatedPlayers.indices.contains(lpi) else { return false }
            return updatedPlayers[lpi].finishRank == 0
        }()

        let shouldStartNewRound: Bool
        if lastPlayerStillInGame {
            shouldStartNewRound = activeUnpassed.count <= 1
        } else {
            shouldStartNewRound = activeUnpassed.isEmpty ||
                (activeUnpassed.count == 1 && updatedPlayers.filter { $0.finishRank == 0 }.count > 1)
        }

        if shouldStartNewRound {
            let rawLeaderIdx: Int
            if lastPlayerStillInGame, let lpi = state.lastPlayerIndex {
                rawLeaderIdx = lpi
            } else {
                rawLeaderIdx = nextUnfinishedPlayerIndex(
                    players: updatedPlayers,
                    fromIdx: state.lastPlayerIndex ?? state.currentTurnIndex
                )
            }
            let resetPlayers = updatedPlayers.map { p in
                var copy = p
                if copy.finishRank == 0 { copy.passedThisRound = false }
                return copy
            }
            let leader = resetPlayers[rawLeaderIdx]
            var next = state
            next.players = resetPlayers
            next.currentTurnIndex = rawLeaderIdx
            next.lastPlayerIndex = nil
            next.lastComboCards = []
            next.roundNumber = state.roundNumber + 1
            next.turnCount = state.turnCount + 1
            next.statusLogVi = "\(player.name) bỏ lượt. \(leader.name) bắt đầu vòng mới!"
            next.statusLogEn = "\(player.name) passed. \(leader.name) leads a new round!"
            return next
        }

        let nextIdx = nextActivePlayerIndex(players: updatedPlayers, fromIdx: state.currentTurnIndex)
        var next = state
        next.players = updatedPlayers
        next.currentTurnIndex = nextIdx
        next.turnCount = state.turnCount + 1
        next.statusLogVi = "\(player.name) bỏ lượt."
        next.statusLogEn = "\(player.name) passed."
        return next
    }

    private static func nextUnfinishedPlayerIndex(players: [PlayerTableState], fromIdx: Int) -> Int {
        let n = players.count
        for step in 1...n {
            let candidate = (fromIdx + step) % n
            if players[candidate].finishRank == 0 { return candidate }
        }
        return (fromIdx + 1) % n
    }

    private static func nextActivePlayerIndex(players: [PlayerTableState], fromIdx: Int) -> Int {
        let n = players.count
        for step in 1...n {
            let candidate = (fromIdx + step) % n
            if players[candidate].finishRank == 0 && !players[candidate].passedThisRound {
                return candidate
            }
        }
        return nextUnfinishedPlayerIndex(players: players, fromIdx: fromIdx)
    }

    public static func chooseBotTienLenOrSamMove(_ state: GameTableState) -> [PlayingCard]? {
        let hand = state.players[state.currentTurnIndex].hand.sorted()
        guard !hand.isEmpty else { return nil }
        let table = state.lastComboCards
        let gameType = state.gameType
        let mustThreeSpade = gameType == .tienLenMN && state.threeSpadeRequired && state.turnCount == 0

        let candidates = generateCandidateCombos(hand: hand, gameType: gameType).filter {
            canBeat(
                selected: $0,
                tableCards: table,
                gameType: gameType,
                remainingHandCountAfterPlay: hand.count - $0.count,
                requireThreeSpade: mustThreeSpade
            )
        }
        guard !candidates.isEmpty else { return nil }

        let nextActiveIdx = nextActivePlayerIndex(players: state.players, fromIdx: state.currentTurnIndex)
        let nextHasOneCard = gameType == .samLoc &&
            state.players[nextActiveIdx].hand.count == 1 &&
            state.difficulty != .easy

        if nextHasOneCard && (table.isEmpty || table.count == 1) {
            let nonSingle = candidates.filter { $0.count > 1 }
            if table.isEmpty, let best = nonSingle.max(by: { $0.count < $1.count }) {
                return best
            }
            let singles = candidates.filter { $0.count == 1 }
            if let high = singles.max(by: { $0[0].rank.tienLenPower < $1[0].rank.tienLenPower }) {
                return high
            }
        }

        switch state.difficulty {
        case .easy:
            return candidates.min {
                detectCombo($0, gameType: gameType).highCard.tienLenScore <
                    detectCombo($1, gameType: gameType).highCard.tienLenScore
            }
        case .medium:
            if table.isEmpty {
                let nonTwo = candidates.filter { $0.none { $0.rank == .r2 } }
                if let best = nonTwo.max(by: { compareComboSizeThenLowCard($0, $1) }) {
                    return best
                }
                return candidates.first
            } else {
                return candidates.min {
                    detectCombo($0, gameType: gameType).highCard.tienLenScore <
                        detectCombo($1, gameType: gameType).highCard.tienLenScore
                }
            }
        case .hard:
            let minOpponentCards = state.players.enumerated()
                .filter { idx, p in idx != state.currentTurnIndex && p.finishRank == 0 }
                .map(\.element.hand.count)
                .min() ?? 13

            let nonTwo = candidates.filter { $0.none { $0.rank == .r2 } }
            if table.isEmpty {
                if minOpponentCards <= 3 && !nonTwo.isEmpty {
                    return nonTwo.max {
                        ($0.count * 100 + ($0.last?.tienLenScore ?? 0)) <
                            ($1.count * 100 + ($1.last?.tienLenScore ?? 0))
                    }
                } else {
                    return nonTwo.max(by: { compareComboSizeThenLowCard($0, $1) })
                        ?? candidates.min { ($0.last?.tienLenScore ?? 0) < ($1.last?.tienLenScore ?? 0) }
                }
            } else {
                if !nonTwo.isEmpty {
                    return nonTwo.min { ($0.last?.tienLenScore ?? 0) < ($1.last?.tienLenScore ?? 0) }
                } else if minOpponentCards <= 5 || hand.count <= 4 {
                    return candidates.min { ($0.last?.tienLenScore ?? 0) < ($1.last?.tienLenScore ?? 0) }
                } else {
                    return nil
                }
            }
        }
    }

    private static func compareComboSizeThenLowCard(_ a: [PlayingCard], _ b: [PlayingCard]) -> Bool {
        if a.count != b.count { return a.count < b.count }
        return (a.last?.tienLenScore ?? 0) > (b.last?.tienLenScore ?? 0)
    }

    private static func generateCandidateCombos(hand: [PlayingCard], gameType: VietnameseGameType) -> [[PlayingCard]] {
        var result: [[PlayingCard]] = []
        for card in hand {
            result.append([card])
        }
        let byRank = Dictionary(grouping: hand, by: \.rank)
        for group in byRank.values {
            if group.count >= 2 { result.append(Array(group.prefix(2))) }
            if group.count >= 3 { result.append(Array(group.prefix(3))) }
            if group.count == 4 { result.append(group) }
        }

        let uniqueRanks = Dictionary(grouping: hand.filter { $0.rank != .r2 }, by: \.rank)
            .sorted { $0.key.tienLenPower < $1.key.tienLenPower }
        for start in uniqueRanks.indices {
            guard let first = uniqueRanks[start].value.first else { continue }
            var seq = [first]
            var prevPower = uniqueRanks[start].key.tienLenPower
            for nextIdx in (start + 1)..<uniqueRanks.count {
                let curPower = uniqueRanks[nextIdx].key.tienLenPower
                if curPower == prevPower + 1, let pick = uniqueRanks[nextIdx].value.first {
                    seq.append(pick)
                    prevPower = curPower
                    if seq.count >= 3 {
                        result.append(seq)
                    }
                } else {
                    break
                }
            }
        }

        if gameType == .samLoc && hand.contains(where: { $0.rank == .r2 }) {
            let lowRanks = Dictionary(grouping: hand, by: \.rank)
                .sorted { phomSeqRank($0.key) < phomSeqRank($1.key) }
            for start in lowRanks.indices {
                guard let first = lowRanks[start].value.first else { continue }
                var seq = [first]
                var prevPower = phomSeqRank(lowRanks[start].key)
                for nextIdx in (start + 1)..<lowRanks.count {
                    let curPower = phomSeqRank(lowRanks[nextIdx].key)
                    if curPower == prevPower + 1, let pick = lowRanks[nextIdx].value.first {
                        seq.append(pick)
                        prevPower = curPower
                        if seq.count >= 3 && seq.contains(where: { $0.rank == .r2 }) {
                            result.append(seq)
                        }
                    } else {
                        break
                    }
                }
            }
        }

        let pairRanks = byRank
            .filter { $0.key != .r2 && $0.value.count >= 2 }
            .sorted { $0.key.tienLenPower < $1.key.tienLenPower }
        if pairRanks.count >= 3 {
            for i in 0...(pairRanks.count - 3) {
                let p0 = pairRanks[i].key.tienLenPower
                let p1 = pairRanks[i + 1].key.tienLenPower
                let p2 = pairRanks[i + 2].key.tienLenPower
                if p1 == p0 + 1 && p2 == p1 + 1 {
                    let threePairs = Array(pairRanks[i].value.prefix(2)) +
                        Array(pairRanks[i + 1].value.prefix(2)) +
                        Array(pairRanks[i + 2].value.prefix(2))
                    result.append(threePairs)
                    if i + 3 < pairRanks.count && pairRanks[i + 3].key.tienLenPower == p2 + 1 {
                        result.append(threePairs + Array(pairRanks[i + 3].value.prefix(2)))
                    }
                }
            }
        }

        return result.filter { detectCombo($0, gameType: gameType).type != .invalid }
    }

    // MARK: - Phỏm (Tá Lả)

    public static func isValidPhomMeld(_ cards: [PlayingCard]) -> Bool {
        guard cards.count >= 3 else { return false }
        var seenIds = Set<String>()
        let unique = cards.filter { seenIds.insert($0.id).inserted }
        guard unique.count == cards.count else { return false }
        if unique.allSatisfy({ $0.rank == unique[0].rank }) {
            return (3...4).contains(unique.count)
        }
        if unique.allSatisfy({ $0.suit == unique[0].suit }) {
            let sorted = unique.sorted { phomSeqRank($0.rank) < phomSeqRank($1.rank) }
            return isConsecutive(sorted.map { phomSeqRank($0.rank) })
        }
        return false
    }

    public static func sortPhomMeld(_ cards: [PlayingCard]) -> [PlayingCard] {
        if let firstSuit = cards.first?.suit, cards.allSatisfy({ $0.suit == firstSuit }) {
            return cards.sorted { phomSeqRank($0.rank) < phomSeqRank($1.rank) }
        }
        return cards.sorted()
    }

    public static func canAttachCardToMeld(meldCards: [PlayingCard], card: PlayingCard) -> Bool {
        guard !meldCards.contains(card) else { return false }
        return isValidPhomMeld(meldCards + [card])
    }

    public static func canEatTopDiscardInPhom(_ state: GameTableState) -> Bool {
        guard state.gameType == .phom,
              state.phomPhase == "DRAW",
              let topCard = state.discardPile.last else {
            return false
        }
        let hand = state.players[state.currentTurnIndex].hand
        let melds = findBestPhomMelds(hand + [topCard]).0
        return melds.contains { $0.contains(topCard) }
    }

    public static func drawCardInPhom(state: GameTableState, eatDiscard: Bool) -> GameTableState {
        guard state.gameType == .phom, state.phomPhase == "DRAW", state.winnerUid == nil else {
            return state
        }
        let player = state.players[state.currentTurnIndex]
        if eatDiscard && canEatTopDiscardInPhom(state), let eaten = state.discardPile.last {
            let newDiscard = Array(state.discardPile.dropLast())
            let newHand = player.hand + [eaten]
            var next = state
            next.players = state.players.enumerated().map { idx, p in
                var copy = p
                if idx == state.currentTurnIndex {
                    copy.hand = newHand
                    copy.eatenCards = p.eatenCards + [eaten]
                }
                return copy
            }
            next.discardPile = newDiscard
            next.phomPhase = "DISCARD"
            next.statusLogVi = "\(player.name) ăn \(eaten.rank.label)\(eaten.suit.symbol)!"
            next.statusLogEn = "\(player.name) claimed \(eaten.rank.label)\(eaten.suit.symbol)!"
            return next
        }

        guard let drawn = state.deck.first else {
            return finalizePhomMatch(state)
        }
        let newDeck = Array(state.deck.dropFirst())
        let newHand = player.hand + [drawn]
        var next = state
        next.players = state.players.enumerated().map { idx, p in
            var copy = p
            if idx == state.currentTurnIndex {
                copy.hand = newHand
            }
            return copy
        }
        next.deck = newDeck
        next.phomPhase = "DISCARD"
        next.statusLogVi = "\(player.name) bốc 1 lá từ nọc."
        next.statusLogEn = "\(player.name) drew a card from deck."
        return next
    }

    public static func layPhomMelds(
        state: GameTableState,
        uid: String,
        selectedCards: [PlayingCard] = []
    ) -> GameTableState {
        guard state.gameType == .phom,
              state.winnerUid == nil,
              let playerIdx = state.players.firstIndex(where: { $0.uid == uid }),
              playerIdx == state.currentTurnIndex,
              state.phomPhase == "DISCARD" else {
            return state
        }
        let player = state.players[playerIdx]
        guard player.finishRank == 0 else { return state }

        let meldsToLay: [[PlayingCard]]
        if !selectedCards.isEmpty {
            guard containsAllCards(player.hand, subset: selectedCards), isValidPhomMeld(selectedCards) else {
                return state
            }
            meldsToLay = [sortPhomMeld(selectedCards)]
        } else {
            let (found, _) = findBestPhomMelds(player.hand)
            guard !found.isEmpty else { return state }
            meldsToLay = found.map { sortPhomMeld($0) }
        }

        let laidCards = meldsToLay.flatMap { $0 }
        let remainingHand = removingCards(player.hand, cardsToRemove: laidCards)
        if state.roundNumber < 4 && remainingHand.count > 1 {
            return state
        }

        let baseIndex = state.laidMelds.count
        let newLaid = meldsToLay.enumerated().map { idx, cards in
            LaidMeld(
                id: "meld_\(player.uid)_\(state.turnCount)_\(baseIndex + idx)",
                ownerUid: player.uid,
                ownerName: player.name,
                cards: cards
            )
        }
        let updatedLaidMelds = state.laidMelds + newLaid

        if remainingHand.isEmpty {
            let newFinishRank = state.finishOrderUids.count + 1
            let updatedOrder = state.finishOrderUids + [player.uid]
            let updatedPlayers = state.players.enumerated().map { idx, p in
                var copy = p
                if idx == playerIdx {
                    copy.hand = []
                    copy.melds = p.melds + meldsToLay
                    copy.hasLaidDown = true
                    copy.score = 0
                    copy.finishRank = newFinishRank
                }
                return copy
            }
            let stillPlaying = updatedPlayers.filter { $0.finishRank == 0 }
            if stillPlaying.count <= 1 {
                var mid = state
                mid.players = updatedPlayers
                mid.laidMelds = updatedLaidMelds
                mid.finishOrderUids = updatedOrder
                return finalizePhomMatch(mid)
            }
            let nextIdx = nextUnfinishedPlayerIndex(players: updatedPlayers, fromIdx: playerIdx)
            let nextRound = nextIdx <= playerIdx ? state.roundNumber + 1 : state.roundNumber
            var advanced = state
            advanced.players = updatedPlayers
            advanced.laidMelds = updatedLaidMelds
            advanced.currentTurnIndex = nextIdx
            advanced.phomPhase = "DRAW"
            advanced.roundNumber = nextRound
            advanced.turnCount = state.turnCount + 1
            advanced.finishOrderUids = updatedOrder
            advanced.statusLogVi = "🏅 \(player.name) Ù (\(rankTitleVi(rank: newFinishRank, totalPlayers: updatedPlayers.count)))! Các nhà còn lại chơi tiếp tính Nhì-Ba-Bét."
            advanced.statusLogEn = "🏅 \(player.name) achieved U (\(rankTitleEn(rank: newFinishRank, totalPlayers: updatedPlayers.count)))! Others play on for remaining ranks."
            return (nextRound > 4 || advanced.deck.isEmpty) ? finalizePhomMatch(advanced) : advanced
        }

        let updatedPlayers = state.players.enumerated().map { idx, p in
            var copy = p
            if idx == playerIdx {
                copy.hand = remainingHand
                copy.melds = p.melds + meldsToLay
                copy.hasLaidDown = true
                copy.score = remainingHand.reduce(0) { $0 + $1.rank.phomValue }
            }
            return copy
        }
        var next = state
        next.players = updatedPlayers
        next.laidMelds = updatedLaidMelds
        next.statusLogVi = "\(player.name) hạ \(meldsToLay.count) phỏm xuống bàn."
        next.statusLogEn = "\(player.name) laid down \(meldsToLay.count) meld(s)."
        return next
    }

    public static func attachCardsToMeld(
        state: GameTableState,
        uid: String,
        meldId: String,
        cardsToAttach: [PlayingCard]
    ) -> GameTableState {
        guard state.gameType == .phom,
              state.winnerUid == nil,
              let playerIdx = state.players.firstIndex(where: { $0.uid == uid }),
              playerIdx == state.currentTurnIndex,
              state.phomPhase == "DISCARD" else {
            return state
        }
        let player = state.players[playerIdx]
        guard player.finishRank == 0,
              !cardsToAttach.isEmpty,
              containsAllCards(player.hand, subset: cardsToAttach),
              let targetMeld = state.laidMelds.first(where: { $0.id == meldId }) else {
            return state
        }

        var workingCards = targetMeld.cards
        var remainingToTry = cardsToAttach
        var attached: [PlayingCard] = []

        var progress = true
        while progress && !remainingToTry.isEmpty {
            progress = false
            if let matchIdx = remainingToTry.firstIndex(where: { canAttachCardToMeld(meldCards: workingCards, card: $0) }) {
                let match = remainingToTry.remove(at: matchIdx)
                workingCards = sortPhomMeld(workingCards + [match])
                attached.append(match)
                progress = true
            }
        }

        guard !attached.isEmpty && remainingToTry.isEmpty else { return state }

        let newHand = removingCards(player.hand, cardsToRemove: attached)
        let updatedLaid = state.laidMelds.map { m in
            m.id == meldId ? LaidMeld(id: m.id, ownerUid: m.ownerUid, ownerName: m.ownerName, cards: workingCards) : m
        }
        let attachedText = attached.map { "\($0.rank.label)\($0.suit.symbol)" }.joined(separator: " ")

        if newHand.isEmpty {
            let newFinishRank = state.finishOrderUids.count + 1
            let updatedOrder = state.finishOrderUids + [player.uid]
            let updatedPlayers = state.players.enumerated().map { idx, p in
                var copy = p
                if idx == playerIdx {
                    copy.hand = []
                    copy.hasLaidDown = true
                    copy.score = 0
                    copy.finishRank = newFinishRank
                }
                return copy
            }
            let stillPlaying = updatedPlayers.filter { $0.finishRank == 0 }
            if stillPlaying.count <= 1 {
                var mid = state
                mid.players = updatedPlayers
                mid.laidMelds = updatedLaid
                mid.finishOrderUids = updatedOrder
                return finalizePhomMatch(mid)
            }
            let nextIdx = nextUnfinishedPlayerIndex(players: updatedPlayers, fromIdx: playerIdx)
            let nextRound = nextIdx <= playerIdx ? state.roundNumber + 1 : state.roundNumber
            var advanced = state
            advanced.players = updatedPlayers
            advanced.laidMelds = updatedLaid
            advanced.currentTurnIndex = nextIdx
            advanced.phomPhase = "DRAW"
            advanced.roundNumber = nextRound
            advanced.turnCount = state.turnCount + 1
            advanced.finishOrderUids = updatedOrder
            advanced.statusLogVi = "🏅 \(player.name) gửi \(attachedText) và về \(rankTitleVi(rank: newFinishRank, totalPlayers: updatedPlayers.count))! Tiếp tục phân hạng còn lại."
            advanced.statusLogEn = "🏅 \(player.name) attached \(attachedText) for \(rankTitleEn(rank: newFinishRank, totalPlayers: updatedPlayers.count))! Continuing for remaining ranks."
            return (nextRound > 4 || advanced.deck.isEmpty) ? finalizePhomMatch(advanced) : advanced
        }

        let updatedPlayers = state.players.enumerated().map { idx, p in
            var copy = p
            if idx == playerIdx {
                copy.hand = newHand
                copy.hasLaidDown = true
                copy.score = newHand.reduce(0) { $0 + $1.rank.phomValue }
            }
            return copy
        }
        var next = state
        next.players = updatedPlayers
        next.laidMelds = updatedLaid
        next.statusLogVi = "\(player.name) gửi \(attachedText) vào phỏm của \(targetMeld.ownerName)."
        next.statusLogEn = "\(player.name) attached \(attachedText) to \(targetMeld.ownerName)'s meld."
        return next
    }

    public static func discardCardInPhom(state: GameTableState, card: PlayingCard) -> GameTableState {
        guard state.gameType == .phom, state.phomPhase == "DISCARD", state.winnerUid == nil else {
            return state
        }
        let player = state.players[state.currentTurnIndex]
        guard player.finishRank == 0, player.hand.contains(card) else { return state }

        let newHand = player.hand.filter { $0 != card }
        let (handMelds, deadwood) = findBestPhomMelds(newHand)
        let hasAnyMeld = player.hasLaidDown || !player.melds.isEmpty || !handMelds.isEmpty
        let deadwoodScore = deadwood.reduce(0) { $0 + $1.rank.phomValue }

        let updatedPlayers = state.players.enumerated().map { idx, p in
            var copy = p
            if idx == state.currentTurnIndex {
                copy.hand = newHand
                copy.melds = p.melds.isEmpty ? handMelds : p.melds
                copy.score = deadwoodScore
            }
            return copy
        }
        let newDiscard = state.discardPile + [card]

        if deadwood.isEmpty && hasAnyMeld {
            let extraLaid = handMelds.enumerated().map { i, m in
                LaidMeld(id: "meld_\(player.uid)_u_\(state.turnCount)_\(i)", ownerUid: player.uid, ownerName: player.name, cards: sortPhomMeld(m))
            }
            let newFinishRank = state.finishOrderUids.count + 1
            let updatedOrder = state.finishOrderUids + [player.uid]
            let finishedPlayers = updatedPlayers.enumerated().map { idx, p in
                var copy = p
                if idx == state.currentTurnIndex {
                    copy.hand = []
                    copy.hasLaidDown = true
                    copy.score = 0
                    copy.finishRank = newFinishRank
                }
                return copy
            }
            let stillPlaying = finishedPlayers.filter { $0.finishRank == 0 }
            if stillPlaying.count <= 1 {
                var mid = state
                mid.players = finishedPlayers
                mid.laidMelds = state.laidMelds + extraLaid
                mid.discardPile = newDiscard
                mid.finishOrderUids = updatedOrder
                return finalizePhomMatch(mid)
            }
            let nextIdx = nextUnfinishedPlayerIndex(players: finishedPlayers, fromIdx: state.currentTurnIndex)
            let nextRound = nextIdx <= state.currentTurnIndex ? state.roundNumber + 1 : state.roundNumber
            var advanced = state
            advanced.players = finishedPlayers
            advanced.laidMelds = state.laidMelds + extraLaid
            advanced.currentTurnIndex = nextIdx
            advanced.discardPile = newDiscard
            advanced.phomPhase = "DRAW"
            advanced.roundNumber = nextRound
            advanced.turnCount = state.turnCount + 1
            advanced.finishOrderUids = updatedOrder
            advanced.statusLogVi = "🏅 \(player.name) Ù (\(rankTitleVi(rank: newFinishRank, totalPlayers: finishedPlayers.count)))! Tiếp tục phân hạng còn lại."
            advanced.statusLogEn = "🏅 \(player.name) achieved U (\(rankTitleEn(rank: newFinishRank, totalPlayers: finishedPlayers.count)))! Play continues for remaining places."
            return (nextRound > 4 || advanced.deck.isEmpty) ? finalizePhomMatch(advanced) : advanced
        }

        let nextIdx = nextUnfinishedPlayerIndex(players: updatedPlayers, fromIdx: state.currentTurnIndex)
        let nextRound = nextIdx <= state.currentTurnIndex ? state.roundNumber + 1 : state.roundNumber
        var next = state
        next.players = updatedPlayers
        next.currentTurnIndex = nextIdx
        next.discardPile = newDiscard
        next.phomPhase = "DRAW"
        next.roundNumber = nextRound
        next.turnCount = state.turnCount + 1
        next.statusLogVi = "\(player.name) đánh \(card.rank.label)\(card.suit.symbol)."
        next.statusLogEn = "\(player.name) discarded \(card.rank.label)\(card.suit.symbol)."

        if nextRound > 4 || next.deck.isEmpty {
            return finalizePhomMatch(next)
        }
        return next
    }

    private static func finalizePhomMatch(_ state: GameTableState) -> GameTableState {
        var allLaid = state.laidMelds
        let evaluated: [PlayerTableState] = state.players.map { p in
            if p.finishRank > 0 { return p }
            let (handMelds, deadwood) = findBestPhomMelds(p.hand)
            let combinedMelds = p.melds + handMelds
            for (i, m) in handMelds.enumerated() {
                allLaid.append(
                    LaidMeld(
                        id: "meld_\(p.uid)_final_\(i)",
                        ownerUid: p.uid,
                        ownerName: p.name,
                        cards: sortPhomMeld(m)
                    )
                )
            }
            let remainingAfterMelds = handMelds.isEmpty ? p.hand : deadwood
            let hasMeld = p.hasLaidDown || !combinedMelds.isEmpty
            let rawScore = hasMeld ? remainingAfterMelds.reduce(0) { $0 + $1.rank.phomValue } : 999
            var copy = p
            copy.hand = remainingAfterMelds
            copy.melds = combinedMelds
            copy.hasLaidDown = hasMeld
            copy.score = rawScore
            return copy
        }

        let alreadyOrdered = state.finishOrderUids.filter { uid in evaluated.contains { $0.uid == uid } }
        let remainingSorted = evaluated
            .filter { !alreadyOrdered.contains($0.uid) }
            .sorted { $0.score < $1.score }
            .map(\.uid)
        let finalOrder = alreadyOrdered + remainingSorted
        let rankedPlayers = evaluated.map { p in
            var copy = p
            copy.finishRank = (finalOrder.firstIndex(of: p.uid) ?? 0) + 1
            return copy
        }
        let winnerUid = finalOrder.first ?? rankedPlayers.first?.uid
        let podiumVi = finalOrder.enumerated().map { i, uid in
            let p = rankedPlayers.first(where: { $0.uid == uid })!
            let ptsText = p.score >= 999 ? "Móm" : "\(p.score)đ"
            return "\(rankTitleVi(rank: i + 1, totalPlayers: rankedPlayers.count)): \(p.name) (\(ptsText))"
        }.joined(separator: " • ")
        let podiumEn = finalOrder.enumerated().map { i, uid in
            let p = rankedPlayers.first(where: { $0.uid == uid })!
            let ptsText = p.score >= 999 ? "Mom" : "\(p.score)pts"
            return "\(rankTitleEn(rank: i + 1, totalPlayers: rankedPlayers.count)): \(p.name) (\(ptsText))"
        }.joined(separator: " • ")

        var next = state
        next.players = rankedPlayers
        next.laidMelds = allLaid
        next.winnerUid = winnerUid
        next.finishOrderUids = finalOrder
        next.summaryNoteVi = podiumVi
        next.summaryNoteEn = podiumEn
        next.statusLogVi = "Hạ phỏm! \(podiumVi)"
        next.statusLogEn = "Showdown! \(podiumEn)"
        return next
    }

    public static func executeBotPhomPlayPhase(_ state: GameTableState) -> GameTableState {
        guard state.gameType == .phom, state.phomPhase == "DISCARD", state.winnerUid == nil else {
            return state
        }
        var working = state
        let botUid = working.players[working.currentTurnIndex].uid
        if working.roundNumber >= 4 {
            working = layPhomMelds(state: working, uid: botUid)
            if working.winnerUid != nil || (working.players.first(where: { $0.uid == botUid })?.finishRank ?? 0) != 0 {
                return working
            }
            var attachedAny = true
            while attachedAny && working.winnerUid == nil && (working.players.first(where: { $0.uid == botUid })?.finishRank ?? 0) == 0 {
                attachedAny = false
                let hand = working.players[working.currentTurnIndex].hand
                for meld in working.laidMelds {
                    if let match = hand.first(where: { canAttachCardToMeld(meldCards: meld.cards, card: $0) }) {
                        working = attachCardsToMeld(state: working, uid: botUid, meldId: meld.id, cardsToAttach: [match])
                        attachedAny = true
                        break
                    }
                }
            }
            if working.winnerUid != nil || (working.players.first(where: { $0.uid == botUid })?.finishRank ?? 0) != 0 {
                return working
            }
        }
        let cardToDiscard = chooseBotPhomDiscard(working)
        return discardCardInPhom(state: working, card: cardToDiscard)
    }

    public static func chooseBotPhomDiscard(_ state: GameTableState) -> PlayingCard {
        let hand = state.players[state.currentTurnIndex].hand
        let (_, deadwood) = findBestPhomMelds(hand)
        let pool = deadwood.isEmpty ? hand : deadwood
        switch state.difficulty {
        case .easy:
            return pool.first!
        case .medium, .hard:
            return pool.max { a, b in
                scorePhomDiscardCandidate(a, pool: pool) < scorePhomDiscardCandidate(b, pool: pool)
            } ?? pool.last!
        }
    }

    private static func scorePhomDiscardCandidate(_ card: PlayingCard, pool: [PlayingCard]) -> Int {
        let nearNeighbors = pool.filter { other in
            other != card && (other.rank == card.rank ||
                (other.suit == card.suit && abs(phomSeqRank(other.rank) - phomSeqRank(card.rank)) <= 2))
        }.count
        return card.rank.phomValue * 10 - nearNeighbors * 25
    }

    public static func findBestPhomMelds(_ hand: [PlayingCard]) -> ([[PlayingCard]], [PlayingCard]) {
        var remaining = hand
        var melds: [[PlayingCard]] = []

        let byRank = Dictionary(grouping: remaining, by: \.rank)
        for group in byRank.values where group.count >= 3 {
            melds.append(group)
            remaining = removingCards(remaining, cardsToRemove: group)
        }

        for suit in Suit.allCases {
            let suited = remaining
                .filter { $0.suit == suit }
                .sorted { phomSeqRank($0.rank) < phomSeqRank($1.rank) }
            if suited.count >= 3 {
                var idx = 0
                while idx < suited.count {
                    var run = [suited[idx]]
                    var j = idx + 1
                    while j < suited.count && phomSeqRank(suited[j].rank) == phomSeqRank(run.last!.rank) + 1 {
                        run.append(suited[j])
                        j += 1
                    }
                    if run.count >= 3 {
                        melds.append(run)
                        remaining = removingCards(remaining, cardsToRemove: run)
                        idx = j
                    } else {
                        idx += 1
                    }
                }
            }
        }

        return (melds, remaining.sorted())
    }

    private static func phomSeqRank(_ rank: Rank) -> Int {
        switch rank {
        case .rA: return 1
        case .r2: return 2
        default: return rank.tienLenPower
        }
    }

    // MARK: - Helpers

    private static func containsAllCards(_ hand: [PlayingCard], subset: [PlayingCard]) -> Bool {
        var pool = hand
        for c in subset {
            guard let idx = pool.firstIndex(of: c) else { return false }
            pool.remove(at: idx)
        }
        return true
    }

    private static func removingCards(_ hand: [PlayingCard], cardsToRemove: [PlayingCard]) -> [PlayingCard] {
        var pool = hand
        for c in cardsToRemove {
            if let idx = pool.firstIndex(of: c) {
                pool.remove(at: idx)
            }
        }
        return pool
    }

    // MARK: - Firestore Serialization (1:1 Schema Parity with Android)

    public static func toFirestoreMap(_ state: GameTableState) -> [String: Any] {
        let playerMaps: [[String: Any]] = state.players.map { p in
            [
                "uid": p.uid,
                "name": p.name,
                "avatarId": p.avatarId,
                "bot": p.bot,
                "hand": p.hand.map { $0.toToken() },
                "passed": p.passedThisRound,
                "score": p.score,
                "hasLaidDown": p.hasLaidDown,
                "declaredSam": p.declaredSam,
                "finishRank": p.finishRank,
            ]
        }
        let laidMaps: [[String: Any]] = state.laidMelds.map { m in
            [
                "id": m.id,
                "ownerUid": m.ownerUid,
                "ownerName": m.ownerName,
                "cards": m.cards.map { $0.toToken() },
            ]
        }
        return [
            "gameType": state.gameType.code,
            "difficulty": state.difficulty.code,
            "players": playerMaps,
            "currentTurnIndex": state.currentTurnIndex,
            "lastPlayerIndex": state.lastPlayerIndex ?? -1,
            "lastComboCards": state.lastComboCards.map { $0.toToken() },
            "deck": state.deck.map { $0.toToken() },
            "discardPile": state.discardPile.map { $0.toToken() },
            "phomPhase": state.phomPhase,
            "roundNumber": state.roundNumber,
            "turnCount": state.turnCount,
            "winnerUid": state.winnerUid ?? "",
            "summaryNoteVi": state.summaryNoteVi,
            "summaryNoteEn": state.summaryNoteEn,
            "statusLogVi": state.statusLogVi,
            "statusLogEn": state.statusLogEn,
            "laidMelds": laidMaps,
            "samDeclarerUid": state.samDeclarerUid ?? "",
            "threeSpadeRequired": state.threeSpadeRequired,
            "baCayDealerUid": state.baCayDealerUid ?? "",
            "finishOrderUids": state.finishOrderUids,
        ]
    }

    public static func fromFirestoreMap(_ raw: [String: Any]?) -> GameTableState? {
        guard let raw else { return nil }
        let gameType = VietnameseGameType.fromCode(raw["gameType"] as? String)
        let difficulty = BotDifficulty.fromCode(raw["difficulty"] as? String)
        guard let rawPlayersList = raw["players"] as? [[String: Any]] else { return nil }

        let parsedPlayers: [PlayerTableState] = rawPlayersList.compactMap { m in
            guard let uid = m["uid"] as? String else { return nil }
            let handTokens = m["hand"] as? [String] ?? []
            let hand = handTokens.compactMap { PlayingCard.fromToken($0) }
            let melds = gameType == .phom ? findBestPhomMelds(hand).0 : []
            return PlayerTableState(
                uid: uid,
                name: m["name"] as? String ?? "Player",
                avatarId: m["avatarId"] as? String ?? "lac_hong",
                bot: m["bot"] as? Bool ?? false,
                hand: hand,
                passedThisRound: m["passed"] as? Bool ?? false,
                melds: melds,
                score: (m["score"] as? NSNumber)?.intValue ?? 0,
                hasLaidDown: m["hasLaidDown"] as? Bool ?? false,
                declaredSam: m["declaredSam"] as? Bool ?? false,
                finishRank: (m["finishRank"] as? NSNumber)?.intValue ?? 0
            )
        }
        guard !parsedPlayers.isEmpty else { return nil }

        let lastPlayerRaw = (raw["lastPlayerIndex"] as? NSNumber)?.intValue ?? -1
        let winnerRaw = (raw["winnerUid"] as? String ?? "").trimmingCharacters(in: .whitespacesAndNewlines)
        let samRaw = (raw["samDeclarerUid"] as? String ?? "").trimmingCharacters(in: .whitespacesAndNewlines)
        let dealerRaw = (raw["baCayDealerUid"] as? String ?? "").trimmingCharacters(in: .whitespacesAndNewlines)
        let finishOrder = raw["finishOrderUids"] as? [String] ?? []

        let laidMelds: [LaidMeld] = (raw["laidMelds"] as? [[String: Any]] ?? []).compactMap { m in
            guard let id = m["id"] as? String else { return nil }
            let ownerUid = m["ownerUid"] as? String ?? ""
            let ownerName = m["ownerName"] as? String ?? ""
            let cards = (m["cards"] as? [String] ?? []).compactMap { PlayingCard.fromToken($0) }
            return cards.isEmpty ? nil : LaidMeld(id: id, ownerUid: ownerUid, ownerName: ownerName, cards: cards)
        }

        let currentTurnRaw = (raw["currentTurnIndex"] as? NSNumber)?.intValue ?? 0
        let safeTurn = min(max(currentTurnRaw, 0), parsedPlayers.count - 1)

        return GameTableState(
            gameType: gameType,
            difficulty: difficulty,
            isOnline: true,
            players: parsedPlayers,
            currentTurnIndex: safeTurn,
            lastPlayerIndex: parsedPlayers.indices.contains(lastPlayerRaw) ? lastPlayerRaw : nil,
            lastComboCards: (raw["lastComboCards"] as? [String] ?? []).compactMap { PlayingCard.fromToken($0) },
            deck: (raw["deck"] as? [String] ?? []).compactMap { PlayingCard.fromToken($0) },
            discardPile: (raw["discardPile"] as? [String] ?? []).compactMap { PlayingCard.fromToken($0) },
            phomPhase: raw["phomPhase"] as? String ?? "DRAW",
            roundNumber: (raw["roundNumber"] as? NSNumber)?.intValue ?? 1,
            turnCount: (raw["turnCount"] as? NSNumber)?.intValue ?? 0,
            winnerUid: winnerRaw.isEmpty ? nil : winnerRaw,
            summaryNoteVi: raw["summaryNoteVi"] as? String ?? "",
            summaryNoteEn: raw["summaryNoteEn"] as? String ?? "",
            statusLogVi: raw["statusLogVi"] as? String ?? "",
            statusLogEn: raw["statusLogEn"] as? String ?? "",
            laidMelds: laidMelds,
            samDeclarerUid: samRaw.isEmpty ? nil : samRaw,
            threeSpadeRequired: raw["threeSpadeRequired"] as? Bool ?? false,
            baCayDealerUid: dealerRaw.isEmpty ? nil : dealerRaw,
            finishOrderUids: finishOrder
        )
    }
}

private extension Sequence {
    func none(_ predicate: (Element) -> Bool) -> Bool {
        !contains(where: predicate)
    }
}

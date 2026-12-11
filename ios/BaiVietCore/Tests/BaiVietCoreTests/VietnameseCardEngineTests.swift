import XCTest
@testable import BaiVietCore

final class VietnameseCardEngineTests: XCTestCase {
    private func card(_ rank: Rank, _ suit: Suit) -> PlayingCard {
        PlayingCard(rank: rank, suit: suit)
    }

    func testTienLenBombsAndFinishProhibition() {
        let threePairs = [
            card(.r4, .spade), card(.r4, .club),
            card(.r5, .spade), card(.r5, .heart),
            card(.r6, .diamond), card(.r6, .club),
        ]
        let singleTwo = [card(.r2, .heart)]
        XCTAssertTrue(
            VietnameseCardEngine.canBeat(
                selected: threePairs,
                tableCards: singleTwo,
                gameType: .tienLenMN,
                remainingHandCountAfterPlay: 7
            )
        )

        let fourOfAKind = [
            card(.r7, .spade), card(.r7, .club), card(.r7, .diamond), card(.r7, .heart),
        ]
        let pairOfTwos = [card(.r2, .spade), card(.r2, .heart)]
        XCTAssertTrue(
            VietnameseCardEngine.canBeat(
                selected: fourOfAKind,
                tableCards: pairOfTwos,
                gameType: .tienLenMN,
                remainingHandCountAfterPlay: 5
            )
        )
    }

    func testTienLenToiTrangDetection() {
        let fourTwos = [
            card(.r2, .spade), card(.r2, .club), card(.r2, .diamond), card(.r2, .heart),
            card(.r3, .spade), card(.r4, .club), card(.r5, .diamond), card(.r6, .heart),
            card(.r7, .spade), card(.r8, .club), card(.r9, .diamond), card(.r10, .heart),
            card(.rJ, .spade),
        ]
        XCTAssertEqual(VietnameseCardEngine.checkTienLenToiTrang(fourTwos)?.0, "Tứ quý Heo")
    }

    func testSamLocLowStraightAndNoFinishOnTwo() {
        let lowStraight = [card(.rA, .spade), card(.r2, .club), card(.r3, .diamond)]
        let combo = VietnameseCardEngine.detectCombo(lowStraight, gameType: .samLoc)
        XCTAssertEqual(combo.type, .straight)
        XCTAssertEqual(combo.length, 3)

        XCTAssertFalse(
            VietnameseCardEngine.canBeat(
                selected: [card(.r2, .spade)],
                tableCards: [],
                gameType: .samLoc,
                remainingHandCountAfterPlay: 0
            )
        )
    }

    func testPhomPreservesHandOrderAfterDraw() {
        let customOrder = [
            card(.rK, .heart), card(.r3, .spade), card(.r9, .diamond),
        ]
        let p1 = PlayerTableState(uid: "u1", name: "An", avatarId: "lac_hong", bot: false, hand: customOrder)
        let p2 = PlayerTableState(uid: "u2", name: "Binh", avatarId: "hoa_sen", bot: true, hand: [card(.r4, .club)])
        let drawnCard = card(.r5, .spade)
        let state = GameTableState(
            gameType: .phom,
            difficulty: .medium,
            isOnline: false,
            players: [p1, p2],
            currentTurnIndex: 0,
            lastPlayerIndex: nil,
            lastComboCards: [],
            deck: [drawnCard],
            discardPile: [],
            phomPhase: "DRAW"
        )
        let afterDraw = VietnameseCardEngine.drawCardInPhom(state: state, eatDiscard: false)
        XCTAssertEqual(afterDraw.players[0].hand, customOrder + [drawnCard])
    }

    func testBaCaySapBeatsTenPoints() {
        let sap = [card(.r3, .spade), card(.r3, .club), card(.r3, .heart)]
        let ten = [card(.rA, .spade), card(.r4, .heart), card(.r5, .diamond)]
        let pSap = PlayerTableState(uid: "u1", name: "An", avatarId: "lac_hong", bot: false, hand: sap, score: 9)
        let pTen = PlayerTableState(uid: "u2", name: "Binh", avatarId: "hoa_sen", bot: true, hand: ten, score: 10)
        let state = GameTableState(
            gameType: .baCay,
            difficulty: .medium,
            isOnline: false,
            players: [pTen, pSap],
            currentTurnIndex: 0,
            lastPlayerIndex: nil,
            lastComboCards: [],
            deck: [],
            discardPile: [],
            phomPhase: "REVEAL"
        )
        let revealed = VietnameseCardEngine.revealBaCay(state)
        XCTAssertEqual(revealed.winnerUid, "u1")
    }

    func testPlayerCodeAndRankProgress() {
        let code = PublicProfile.playerCodeFor("abc123firebaseuid")
        XCTAssertTrue(code.hasPrefix("BV"))
        XCTAssertEqual(code.count, 8)
        XCTAssertEqual(code, PublicProfile.playerCodeFor("abc123firebaseuid"))

        // Enough points for Bronze II (1000) & Win Rate 40% (>=30%), so promoted to Bronze II (idx 1)
        let rp = GameCatalog.rankProgressFor(points: 1200, wins: 4, totalMatches: 10, winStreak: 1)
        XCTAssertEqual(rp.currentTier.id, "bronze_2")
        XCTAssertEqual(rp.nextTier?.id, "bronze_1")

        // Enough points for Silver III (2100) + win rate 50% (>=35%) + streak 1 (<3) -> stays Gold/Silver blocked at Bronze I
        let blockedMajor = GameCatalog.rankProgressFor(points: 2500, wins: 5, totalMatches: 10, winStreak: 1)
        XCTAssertEqual(blockedMajor.currentTier.id, "bronze_1")
        XCTAssertTrue(blockedMajor.isNextMajorRank)
        XCTAssertFalse(blockedMajor.meetsWinStreak)
    }

    func testFirestoreRoundTrip() {
        let seeds = [
            TableSeatSeed(uid: "u1", name: "Minh", avatarId: "lac_hong", bot: false),
            TableSeatSeed(uid: "bot_1", name: "Máy 1", avatarId: "tre_xanh", bot: true),
        ]
        let original = VietnameseCardEngine.createNewMatch(
            gameType: .tienLenMN,
            difficulty: .hard,
            isOnline: true,
            seats: seeds
        )
        let map = VietnameseCardEngine.toFirestoreMap(original)
        let decoded = VietnameseCardEngine.fromFirestoreMap(map)
        XCTAssertNotNil(decoded)
        XCTAssertEqual(decoded?.gameType, original.gameType)
        XCTAssertEqual(decoded?.players.count, 2)
        XCTAssertEqual(decoded?.players[0].hand, original.players[0].hand)
    }
}

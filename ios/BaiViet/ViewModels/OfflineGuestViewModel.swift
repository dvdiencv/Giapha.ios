import BaiVietCore
import Foundation
import SwiftUI

@MainActor
public final class OfflineGuestViewModel: ObservableObject {
    private let prefs: LocalPreferencesStore

    @Published public var points: Int64
    @Published public var wins: Int64
    @Published public var totalMatches: Int64
    @Published public var winStreak: Int64
    @Published public var tableState: GameTableState?
    @Published public var selectedCardIds: Set<String> = []
    @Published public var baCayRevealedIds: Set<String> = []
    @Published public var toastMessage: String?

    private var botTask: Task<Void, Never>?
    private var recordedWinnerKey: String?

    public static let guestUid = "offline_guest"

    public init(prefs: LocalPreferencesStore) {
        self.prefs = prefs
        self.points = prefs.offlinePoints
        self.wins = prefs.offlineWins
        self.totalMatches = prefs.offlineMatches
        self.winStreak = prefs.offlineWinStreak
    }

    public func startMatch(gameType: VietnameseGameType, difficulty: BotDifficulty, isVietnamese: Bool) {
        botTask?.cancel()
        selectedCardIds.removeAll()
        baCayRevealedIds.removeAll()
        recordedWinnerKey = nil
        let seeds: [TableSeatSeed] = [
            TableSeatSeed(uid: Self.guestUid, name: isVietnamese ? "Bạn" : "You", avatarId: "lac_hong", bot: false),
            TableSeatSeed(uid: "bot_1", name: "Minh Máy", avatarId: "rong_vang", bot: true),
            TableSeatSeed(uid: "bot_2", name: "Lan Máy", avatarId: "hoa_sen", bot: true),
            TableSeatSeed(uid: "bot_3", name: "Hùng Máy", avatarId: "tre_xanh", bot: true),
        ]
        let state = VietnameseCardEngine.createNewMatch(
            gameType: gameType,
            difficulty: difficulty,
            isOnline: false,
            seats: seeds
        )
        tableState = state
        if state.winnerUid != nil {
            handleFinished(state)
        } else {
            scheduleBotIfNeeded(state)
        }
    }

    public func toggleCard(_ card: PlayingCard) {
        if selectedCardIds.contains(card.id) {
            selectedCardIds.remove(card.id)
        } else {
            selectedCardIds.insert(card.id)
        }
    }

    public func toggleBaCayPeek(_ card: PlayingCard) {
        if baCayRevealedIds.contains(card.id) {
            baCayRevealedIds.remove(card.id)
        } else {
            baCayRevealedIds.insert(card.id)
        }
    }

    public func moveSelectedCard(delta: Int) {
        guard let state = tableState, selectedCardIds.count == 1, let selId = selectedCardIds.first,
              let player = state.players.first(where: { $0.uid == Self.guestUid }),
              let card = player.hand.first(where: { $0.id == selId }) else { return }
        tableState = VietnameseCardEngine.movePlayerCard(state: state, uid: Self.guestUid, card: card, delta: delta)
    }

    public func reorderCard(cardId: String, targetIndex: Int) {
        guard let state = tableState else { return }
        tableState = VietnameseCardEngine.reorderPlayerCard(state: state, uid: Self.guestUid, cardId: cardId, targetIndex: targetIndex)
    }

    public func sortHand() {
        guard let state = tableState else { return }
        tableState = VietnameseCardEngine.sortPlayerHand(state: state, uid: Self.guestUid)
    }

    public func playSelected(invalidMessage: String) {
        guard let state = tableState, state.winnerUid == nil else { return }
        let cur = state.players[state.currentTurnIndex]
        guard cur.uid == Self.guestUid else { return }
        let cards = cur.hand.filter { selectedCardIds.contains($0.id) }
        guard !cards.isEmpty else { return }

        if state.gameType == .phom {
            guard cards.count == 1 else { showToast(invalidMessage); return }
            let next = VietnameseCardEngine.discardCardInPhom(state: state, card: cards[0])
            if next == state { showToast(invalidMessage); return }
            selectedCardIds.removeAll()
            apply(next)
            return
        }

        let next = VietnameseCardEngine.playCards(state: state, cards: cards)
        if next == state { showToast(invalidMessage); return }
        selectedCardIds.removeAll()
        apply(next)
    }

    public func passTurn() {
        guard let state = tableState, state.winnerUid == nil else { return }
        guard state.players[state.currentTurnIndex].uid == Self.guestUid else { return }
        let next = VietnameseCardEngine.passTurn(state)
        if next != state {
            selectedCardIds.removeAll()
            apply(next)
        }
    }

    public func declareSam() {
        guard let state = tableState else { return }
        let next = VietnameseCardEngine.declareSam(state: state, uid: Self.guestUid)
        if next != state { apply(next) }
    }

    public func drawPhom(eat: Bool) {
        guard let state = tableState, state.players[state.currentTurnIndex].uid == Self.guestUid else { return }
        let next = VietnameseCardEngine.drawCardInPhom(state: state, eatDiscard: eat)
        if next != state { apply(next) }
    }

    public func layPhom(invalidMessage: String) {
        guard let state = tableState, state.players[state.currentTurnIndex].uid == Self.guestUid else { return }
        let selected = state.players[state.currentTurnIndex].hand.filter { selectedCardIds.contains($0.id) }
        var next = VietnameseCardEngine.layPhomMelds(state: state, uid: Self.guestUid, selectedCards: selected)
        if next == state && !selected.isEmpty {
            next = VietnameseCardEngine.layPhomMelds(state: state, uid: Self.guestUid, selectedCards: [])
        }
        if next != state {
            selectedCardIds.removeAll()
            apply(next)
        } else {
            showToast(invalidMessage)
        }
    }

    public func attachToMeld(_ meldId: String, invalidMessage: String, hintMessage: String) {
        guard let state = tableState, state.players[state.currentTurnIndex].uid == Self.guestUid else { return }
        let selected = state.players[state.currentTurnIndex].hand.filter { selectedCardIds.contains($0.id) }
        guard !selected.isEmpty else { showToast(hintMessage); return }
        let next = VietnameseCardEngine.attachCardsToMeld(state: state, uid: Self.guestUid, meldId: meldId, cardsToAttach: selected)
        if next != state {
            selectedCardIds.removeAll()
            apply(next)
        } else {
            showToast(invalidMessage)
        }
    }

    public func revealBaCay() {
        guard let state = tableState, state.gameType == .baCay, state.winnerUid == nil else { return }
        baCayRevealedIds = Set(state.players.flatMap(\.hand).map(\.id))
        apply(VietnameseCardEngine.revealBaCay(state))
    }

    public func exitMatch() {
        botTask?.cancel()
        tableState = nil
        selectedCardIds.removeAll()
        baCayRevealedIds.removeAll()
    }

    private func apply(_ next: GameTableState) {
        tableState = next
        if next.winnerUid != nil {
            handleFinished(next)
        } else {
            scheduleBotIfNeeded(next)
        }
    }

    private func scheduleBotIfNeeded(_ state: GameTableState) {
        botTask?.cancel()
        guard state.winnerUid == nil, state.gameType != .baCay else { return }
        let cur = state.players[state.currentTurnIndex]
        guard cur.bot && cur.finishRank == 0 else { return }
        botTask = Task { [weak self] in
            try? await Task.sleep(nanoseconds: 800_000_000)
            guard !Task.isCancelled, let self, let live = self.tableState, live.winnerUid == nil else { return }
            let liveCur = live.players[live.currentTurnIndex]
            guard liveCur.bot && liveCur.finishRank == 0 else { return }
            let next: GameTableState
            if live.gameType == .phom {
                if live.phomPhase == "DRAW" {
                    let eat = VietnameseCardEngine.canEatTopDiscardInPhom(live) && live.difficulty != .easy
                    next = VietnameseCardEngine.drawCardInPhom(state: live, eatDiscard: eat)
                } else {
                    next = VietnameseCardEngine.executeBotPhomPlayPhase(live)
                }
            } else {
                if let move = VietnameseCardEngine.chooseBotTienLenOrSamMove(live) {
                    next = VietnameseCardEngine.playCards(state: live, cards: move)
                } else {
                    next = VietnameseCardEngine.passTurn(live)
                }
            }
            if next != live { self.apply(next) }
        }
    }

    private func handleFinished(_ state: GameTableState) {
        guard let winner = state.winnerUid else { return }
        let key = "\(winner)_\(state.turnCount)"
        guard recordedWinnerKey != key else { return }
        recordedWinnerKey = key
        let won = winner == Self.guestUid
        let delta: Int64 = won ? Int64(state.gameType.pointsWin) : 0
        prefs.recordOfflineMatch(won: won, delta: delta)
        points = prefs.offlinePoints
        wins = prefs.offlineWins
        totalMatches = prefs.offlineMatches
        winStreak = prefs.offlineWinStreak
    }

    private func showToast(_ msg: String) {
        toastMessage = msg
        Task {
            try? await Task.sleep(nanoseconds: 2_500_000_000)
            if toastMessage == msg { toastMessage = nil }
        }
    }
}

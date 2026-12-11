import BaiVietCore
import SwiftUI

public struct GameTableView: View {
    @ObservedObject public var session: AppSessionViewModel
    @ObservedObject public var guestVM: OfflineGuestViewModel
    public let isGuestMode: Bool

    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var chatInput: String = ""

    public init(
        session: AppSessionViewModel,
        guestVM: OfflineGuestViewModel,
        isGuestMode: Bool = false
    ) {
        self.session = session
        self.guestVM = guestVM
        self.isGuestMode = isGuestMode
    }

    private var state: GameTableState? {
        isGuestMode ? guestVM.tableState : session.tableState
    }

    private var myUid: String {
        isGuestMode ? OfflineGuestViewModel.guestUid : (session.currentUid ?? "")
    }

    private var selectedIds: Set<String> {
        isGuestMode ? guestVM.selectedCardIds : session.selectedCardIds
    }

    private var baCayRevealedIds: Set<String> {
        isGuestMode ? guestVM.baCayRevealedIds : session.baCayRevealedIds
    }

    public var body: some View {
        let s = session.strings
        guard let table = state else {
            return AnyView(
                ProgressView()
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                    .background(BaiVietColors.tableFeltDark.ignoresSafeArea())
            )
        }

        let meIdx = table.players.firstIndex(where: { $0.uid == myUid }) ?? 0
        let me = table.players[meIdx]
        let opponents = table.players.enumerated().filter { $0.offset != meIdx }.map(\.element)
        let isMyTurn = table.winnerUid == nil && table.currentTurnIndex == meIdx && me.finishRank == 0

        return AnyView(
            VStack(spacing: 0) {
                topHudBar(table: table, s: s)

                ZStack {
                    feltTableBackground

                    VStack(spacing: 10) {
                        opponentsRow(opponents: opponents, table: table, s: s)
                        Spacer(minLength: 4)
                        centerArena(table: table, me: me, isMyTurn: isMyTurn, s: s)
                        Spacer(minLength: 4)
                        statusBanner(table: table, s: s)
                    }
                    .padding(.horizontal, 12)
                    .padding(.vertical, 10)

                    if table.winnerUid != nil {
                        winnerOverlay(table: table, s: s)
                    }
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity)

                humanControlDock(table: table, me: me, isMyTurn: isMyTurn, s: s)
            }
            .background(BaiVietColors.tableFeltDark.ignoresSafeArea())
            .navigationBarBackButtonHidden(true)
            .sheet(isPresented: $session.showTableChat) {
                tableChatSheet(s: s)
            }
        )
    }

    private var feltTableBackground: some View {
        ZStack {
            RadialGradient(
                colors: [BaiVietColors.tableFeltMid, BaiVietColors.tableFeltDark],
                center: .center,
                startRadius: 20,
                endRadius: 360
            )
            RoundedRectangle(cornerRadius: 32, style: .continuous)
                .stroke(
                    LinearGradient(
                        colors: [BaiVietColors.warmGold.opacity(0.35), BaiVietColors.tableFeltRim],
                        startPoint: .topLeading,
                        endPoint: .bottomTrailing
                    ),
                    lineWidth: 2
                )
                .padding(8)

            Circle()
                .stroke(BaiVietColors.warmGold.opacity(0.10), lineWidth: 1.5)
                .frame(width: 170, height: 170)
        }
    }

    private func topHudBar(table: GameTableState, s: AppStrings) -> some View {
        HStack(spacing: 10) {
            Button {
                if isGuestMode {
                    guestVM.exitMatch()
                } else if table.isOnline {
                    session.leaveActiveRoom()
                } else {
                    session.exitBotTableToLobby()
                }
            } label: {
                HStack(spacing: 4) {
                    Image(systemName: "chevron.left")
                    Text(table.isOnline ? s.leaveRoom : s.backToLobby)
                }
                .font(BaiVietFonts.body(size: 12.5, weight: .bold))
                .foregroundStyle(.white)
                .padding(.horizontal, 11)
                .padding(.vertical, 8)
                .background(Color.white.opacity(0.14), in: Capsule())
            }
            .buttonStyle(PressScaleButtonStyle())
            .accessibilityIdentifier("exit_table_button")

            VStack(alignment: .leading, spacing: 1) {
                Text(s.isVietnamese ? table.gameType.titleVi : table.gameType.titleEn)
                    .font(BaiVietFonts.heading(size: 14.5))
                    .foregroundStyle(.white)
                    .lineLimit(1)
                Text(table.isOnline
                     ? "\(s.roomCodeLabel): \(session.activeRoom?.id ?? "")"
                     : "\(s.difficultyLabel): \(s.isVietnamese ? table.difficulty.labelVi : table.difficulty.labelEn)")
                    .font(BaiVietFonts.mono(size: 11))
                    .foregroundStyle(Color.white.opacity(0.75))
            }

            Spacer()

            if table.isOnline {
                Button {
                    session.showTableChat = true
                } label: {
                    Image(systemName: "bubble.left.and.bubble.right.fill")
                        .font(.system(size: 16))
                        .foregroundStyle(.white)
                        .frame(width: 38, height: 38)
                        .background(Color.white.opacity(0.14), in: Circle())
                }
            }

            Button {
                session.showBeginnerGuide = true
            } label: {
                Image(systemName: "questionmark.circle.fill")
                    .font(.system(size: 17))
                    .foregroundStyle(BaiVietColors.warmGold)
                    .frame(width: 38, height: 38)
                    .background(Color.white.opacity(0.14), in: Circle())
            }
        }
        .padding(.horizontal, 12)
        .padding(.vertical, 8)
        .background(Color.black.opacity(0.25))
    }

    private func opponentsRow(opponents: [PlayerTableState], table: GameTableState, s: AppStrings) -> some View {
        HStack(spacing: 8) {
            ForEach(opponents) { opp in
                let isTurn = table.winnerUid == nil && table.players[table.currentTurnIndex].uid == opp.uid && opp.finishRank == 0
                VStack(spacing: 4) {
                    ZStack(alignment: .bottomTrailing) {
                        PlayerAvatarBadge(avatarId: opp.avatarId, size: 38)
                            .overlay(
                                Circle()
                                    .stroke(isTurn ? BaiVietColors.warmGold : Color.clear, lineWidth: 2.5)
                            )
                        if opp.finishRank > 0 {
                            Text(s.isVietnamese
                                 ? VietnameseCardEngine.rankTitleVi(rank: opp.finishRank, totalPlayers: table.players.count)
                                 : VietnameseCardEngine.rankTitleEn(rank: opp.finishRank, totalPlayers: table.players.count))
                                .font(BaiVietFonts.body(size: 9.5, weight: .bold))
                                .foregroundStyle(.white)
                                .padding(.horizontal, 5)
                                .padding(.vertical, 2)
                                .background(opp.finishRank == 1 ? BaiVietColors.vividMint : BaiVietColors.primaryBlue, in: Capsule())
                                .offset(x: 6, y: 4)
                        }
                    }

                    Text(opp.name)
                        .font(BaiVietFonts.body(size: 11.5, weight: .bold))
                        .foregroundStyle(.white)
                        .lineLimit(1)

                    if table.gameType == .baCay {
                        if table.winnerUid != nil {
                            HStack(spacing: -14) {
                                ForEach(opp.hand) { card in
                                    PlayingCardView(card: card, width: 32)
                                }
                            }
                            Text(VietnameseCardEngine.baCayScoreLabel(hand: opp.hand, score: opp.score, isVi: s.isVietnamese))
                                .font(BaiVietFonts.body(size: 10, weight: .bold))
                                .foregroundStyle(BaiVietColors.warmGold)
                        } else {
                            HStack(spacing: 2) {
                                ForEach(0..<3, id: \.self) { _ in MiniCardBack() }
                            }
                        }
                    } else {
                        HStack(spacing: 4) {
                            MiniCardBack()
                            Text("×\(opp.hand.count)")
                                .font(BaiVietFonts.mono(size: 12, weight: .bold))
                                .foregroundStyle(opp.hand.count == 1 ? BaiVietColors.warmGold : .white)
                        }
                        if opp.declaredSam {
                            Text("⚡ Sâm")
                                .font(BaiVietFonts.body(size: 10, weight: .bold))
                                .foregroundStyle(BaiVietColors.warmGold)
                        } else if opp.passedThisRound && opp.finishRank == 0 {
                            Text(s.passTurn)
                                .font(BaiVietFonts.body(size: 10))
                                .foregroundStyle(Color.white.opacity(0.65))
                        }
                    }
                }
                .frame(maxWidth: .infinity)
                .padding(.vertical, 7)
                .padding(.horizontal, 6)
                .background(
                    isTurn ? Color.white.opacity(0.14) : Color.black.opacity(0.22),
                    in: RoundedRectangle(cornerRadius: 14, style: .continuous)
                )
            }
        }
    }

    @ViewBuilder
    private func centerArena(table: GameTableState, me: PlayerTableState, isMyTurn: Bool, s: AppStrings) -> some View {
        switch table.gameType {
        case .tienLenMN, .samLoc:
            if table.lastComboCards.isEmpty {
                VStack(spacing: 6) {
                    Text("♠ ♥ ♦ ♣")
                        .font(.system(size: 24))
                        .foregroundStyle(Color.white.opacity(0.25))
                    Text(isMyTurn ? (s.isVietnamese ? "Lượt của bạn — tự do đánh!" : "Your lead!") : (s.isVietnamese ? "Đang chờ ra bài..." : "Waiting for play..."))
                        .font(BaiVietFonts.body(size: 13, weight: .semibold))
                        .foregroundStyle(Color.white.opacity(0.75))
                }
            } else {
                HStack(spacing: -18) {
                    ForEach(table.lastComboCards) { card in
                        PlayingCardView(card: card, width: 58)
                    }
                }
                .transition(.scale(scale: 0.88).combined(with: .opacity))
            }

        case .phom:
            VStack(spacing: 10) {
                HStack(spacing: 18) {
                    Button {
                        if isMyTurn && table.phomPhase == "DRAW" {
                            if isGuestMode { guestVM.drawPhom(eat: false) }
                            else { session.drawPhomCard(eatDiscard: false) }
                        }
                    } label: {
                        VStack(spacing: 4) {
                            ZStack {
                                CardBackView(width: 54, height: 76)
                                Text("\(table.deck.count)")
                                    .font(BaiVietFonts.mono(size: 14, weight: .bold))
                                    .foregroundStyle(.white)
                                    .padding(6)
                                    .background(Color.black.opacity(0.55), in: Circle())
                            }
                            Text(s.drawCard)
                                .font(BaiVietFonts.body(size: 11, weight: .bold))
                                .foregroundStyle(.white)
                        }
                    }
                    .disabled(!(isMyTurn && table.phomPhase == "DRAW"))

                    let canEat = isMyTurn && table.phomPhase == "DRAW" && VietnameseCardEngine.canEatTopDiscardInPhom(table)
                    Button {
                        if canEat {
                            if isGuestMode { guestVM.drawPhom(eat: true) }
                            else { session.drawPhomCard(eatDiscard: true) }
                        }
                    } label: {
                        VStack(spacing: 4) {
                            if let top = table.discardPile.last {
                                PlayingCardView(card: top, width: 54)
                                    .overlay(
                                        RoundedRectangle(cornerRadius: 8)
                                            .stroke(canEat ? BaiVietColors.vividMint : Color.clear, lineWidth: 2.5)
                                    )
                            } else {
                                RoundedRectangle(cornerRadius: 8)
                                    .stroke(Color.white.opacity(0.25), style: StrokeStyle(lineWidth: 1.5, dash: [4]))
                                    .frame(width: 54, height: 76)
                            }
                            Text(canEat ? s.eatCard : (s.isVietnamese ? "Rác (\(table.discardPile.count))" : "Discard (\(table.discardPile.count))"))
                                .font(BaiVietFonts.body(size: 11, weight: .bold))
                                .foregroundStyle(canEat ? BaiVietColors.vividMint : Color.white.opacity(0.75))
                        }
                    }
                    .disabled(!canEat)
                }

                if !table.laidMelds.isEmpty {
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: 10) {
                            ForEach(table.laidMelds) { meld in
                                Button {
                                    if isMyTurn && table.phomPhase == "DISCARD" {
                                        if isGuestMode {
                                            guestVM.attachToMeld(meld.id, invalidMessage: s.invalidMoveMsg, hintMessage: s.attachPhomHint)
                                        } else {
                                            session.attachSelectedToMeld(meld.id)
                                        }
                                    }
                                } label: {
                                    VStack(spacing: 3) {
                                        HStack(spacing: -14) {
                                            ForEach(meld.cards) { card in
                                                PlayingCardView(card: card, width: 38)
                                            }
                                        }
                                        Text(meld.ownerName)
                                            .font(BaiVietFonts.body(size: 10, weight: .semibold))
                                            .foregroundStyle(.white)
                                    }
                                    .padding(6)
                                    .background(Color.black.opacity(0.28), in: RoundedRectangle(cornerRadius: 10))
                                }
                                .buttonStyle(.plain)
                            }
                        }
                        .padding(.horizontal, 8)
                    }
                }
            }

        case .baCay:
            VStack(spacing: 8) {
                Text(table.winnerUid == nil ? s.tapToPeek : VietnameseCardEngine.baCayScoreLabel(hand: me.hand, score: me.score, isVi: s.isVietnamese))
                    .font(BaiVietFonts.heading(size: 16))
                    .foregroundStyle(BaiVietColors.warmGold)
            }
        }
    }

    private func statusBanner(table: GameTableState, s: AppStrings) -> some View {
        let log = s.isVietnamese ? table.statusLogVi : table.statusLogEn
        return Text(log)
            .font(BaiVietFonts.body(size: 12.5, weight: .semibold))
            .foregroundStyle(.white)
            .multilineTextAlignment(.center)
            .padding(.horizontal, 14)
            .padding(.vertical, 7)
            .background(Color.black.opacity(0.35), in: Capsule())
    }

    private func humanControlDock(table: GameTableState, me: PlayerTableState, isMyTurn: Bool, s: AppStrings) -> some View {
        let handCount = me.hand.count
        let cardWidth: CGFloat = handCount >= 11 ? 50 : (handCount >= 7 ? 56 : 64)
        let cardOverlap: CGFloat = handCount >= 11 ? -22 : (handCount >= 7 ? -16 : 6)

        return VStack(spacing: 8) {
            // Card Arrangement & Turn Status Row
            HStack {
                HStack(spacing: 6) {
                    Text(me.name)
                        .font(BaiVietFonts.body(size: 13, weight: .bold))
                        .foregroundStyle(.white)
                    if isMyTurn {
                        Text(s.isVietnamese ? "• LƯỢT BẠN" : "• YOUR TURN")
                            .font(BaiVietFonts.body(size: 11.5, weight: .heavy))
                            .foregroundStyle(BaiVietColors.warmGold)
                    }
                }

                Spacer()

                if selectedIds.count == 1 && table.gameType != .baCay {
                    Button {
                        if isGuestMode { guestVM.moveSelectedCard(delta: -1) }
                        else { session.moveSelectedCard(delta: -1) }
                    } label: {
                        Image(systemName: "arrow.left")
                            .font(.system(size: 13, weight: .bold))
                            .foregroundStyle(.white)
                            .frame(width: 32, height: 32)
                            .background(Color.white.opacity(0.16), in: Circle())
                    }
                    .accessibilityLabel(s.moveLeft)

                    Button {
                        if isGuestMode { guestVM.moveSelectedCard(delta: 1) }
                        else { session.moveSelectedCard(delta: 1) }
                    } label: {
                        Image(systemName: "arrow.right")
                            .font(.system(size: 13, weight: .bold))
                            .foregroundStyle(.white)
                            .frame(width: 32, height: 32)
                            .background(Color.white.opacity(0.16), in: Circle())
                    }
                    .accessibilityLabel(s.moveRight)
                }

                if table.gameType != .baCay {
                    Button {
                        if isGuestMode { guestVM.sortHand() }
                        else { session.sortMyHand() }
                    } label: {
                        Label(s.sortHand, systemImage: "arrow.up.arrow.down")
                            .font(BaiVietFonts.body(size: 12, weight: .bold))
                            .foregroundStyle(.white)
                            .padding(.horizontal, 11)
                            .padding(.vertical, 7)
                            .background(Color.white.opacity(0.16), in: Capsule())
                    }
                }
            }
            .padding(.horizontal, 12)

            // Hand Cards Scroll / Fan
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: cardOverlap) {
                    ForEach(me.hand) { card in
                        let isFaceDown = table.gameType == .baCay && table.winnerUid == nil && !baCayRevealedIds.contains(card.id)
                        let isSel = selectedIds.contains(card.id)
                        PlayingCardView(
                            card: card,
                            isSelected: isSel,
                            isFaceDown: isFaceDown,
                            width: cardWidth,
                            onTap: {
                                if table.gameType == .baCay {
                                    if isGuestMode { guestVM.toggleBaCayPeek(card) }
                                    else { session.toggleBaCayPeek(card) }
                                } else {
                                    if isGuestMode { guestVM.toggleCard(card) }
                                    else { session.toggleCardSelection(card) }
                                }
                            },
                            onFlickUpPlay: (isMyTurn && table.gameType != .baCay) ? {
                                if isGuestMode {
                                    if !selectedIds.contains(card.id) { guestVM.toggleCard(card) }
                                    guestVM.playSelected(invalidMessage: s.invalidMoveMsg)
                                } else {
                                    if !selectedIds.contains(card.id) { session.toggleCardSelection(card) }
                                    session.playSelectedCards()
                                }
                            } : nil
                        )
                    }
                }
                .padding(.horizontal, 16)
                .padding(.top, 20)
                .padding(.bottom, 6)
            }

            // Action Buttons
            actionButtonsRow(table: table, isMyTurn: isMyTurn, s: s)
                .padding(.horizontal, 12)
                .padding(.bottom, 10)
        }
        .padding(.top, 8)
        .background(Color.black.opacity(0.32))
    }

    @ViewBuilder
    private func actionButtonsRow(table: GameTableState, isMyTurn: Bool, s: AppStrings) -> some View {
        switch table.gameType {
        case .tienLenMN, .samLoc:
            HStack(spacing: 10) {
                if table.gameType == .samLoc && table.turnCount == 0 && table.samDeclarerUid == nil {
                    Button {
                        if isGuestMode { guestVM.declareSam() }
                        else { session.declareSam() }
                    } label: {
                        Text(s.declareSam)
                            .font(BaiVietFonts.body(size: 13.5, weight: .bold))
                            .foregroundStyle(.white)
                            .padding(.horizontal, 14)
                            .frame(minHeight: 46)
                            .background(BaiVietColors.warmGold, in: RoundedRectangle(cornerRadius: 13))
                    }
                }

                Button {
                    if isGuestMode { guestVM.passTurn() }
                    else { session.passMyTurn() }
                } label: {
                    Text(s.passTurn)
                        .font(BaiVietFonts.body(size: 14, weight: .bold))
                        .foregroundStyle(.white)
                        .frame(maxWidth: .infinity, minHeight: 46)
                        .background(
                            (isMyTurn && !table.lastComboCards.isEmpty) ? BaiVietColors.crimsonPop : Color.white.opacity(0.14),
                            in: RoundedRectangle(cornerRadius: 13)
                        )
                }
                .disabled(!(isMyTurn && !table.lastComboCards.isEmpty))

                Button {
                    if isGuestMode { guestVM.playSelected(invalidMessage: s.invalidMoveMsg) }
                    else { session.playSelectedCards() }
                } label: {
                    Text(s.playCards)
                        .font(BaiVietFonts.body(size: 14, weight: .bold))
                        .foregroundStyle(.white)
                        .frame(maxWidth: .infinity, minHeight: 46)
                        .background(
                            (isMyTurn && !selectedIds.isEmpty) ? BaiVietColors.vividMint : Color.white.opacity(0.14),
                            in: RoundedRectangle(cornerRadius: 13)
                        )
                }
                .disabled(!(isMyTurn && !selectedIds.isEmpty))
                .accessibilityIdentifier("play_cards_button")
            }

        case .phom:
            let canEat = isMyTurn && table.phomPhase == "DRAW" && VietnameseCardEngine.canEatTopDiscardInPhom(table)
            HStack(spacing: 8) {
                if table.phomPhase == "DRAW" {
                    Button {
                        if isGuestMode { guestVM.drawPhom(eat: false) }
                        else { session.drawPhomCard(eatDiscard: false) }
                    } label: {
                        Text(s.drawCard)
                            .font(BaiVietFonts.body(size: 14, weight: .bold))
                            .foregroundStyle(.white)
                            .frame(maxWidth: .infinity, minHeight: 46)
                            .background(isMyTurn ? BaiVietColors.primaryBlue : Color.white.opacity(0.14), in: RoundedRectangle(cornerRadius: 13))
                    }
                    .disabled(!isMyTurn)

                    if canEat {
                        Button {
                            if isGuestMode { guestVM.drawPhom(eat: true) }
                            else { session.drawPhomCard(eatDiscard: true) }
                        } label: {
                            Text(s.eatCard)
                                .font(BaiVietFonts.body(size: 14, weight: .bold))
                                .foregroundStyle(.white)
                                .frame(maxWidth: .infinity, minHeight: 46)
                                .background(BaiVietColors.vividMint, in: RoundedRectangle(cornerRadius: 13))
                        }
                    }
                } else {
                    Button {
                        if isGuestMode { guestVM.layPhom(invalidMessage: s.invalidMoveMsg) }
                        else { session.layPhomMelds() }
                    } label: {
                        Text(s.layPhom)
                            .font(BaiVietFonts.body(size: 13.5, weight: .bold))
                            .foregroundStyle(.white)
                            .frame(maxWidth: .infinity, minHeight: 46)
                            .background(isMyTurn ? BaiVietColors.warmGold : Color.white.opacity(0.14), in: RoundedRectangle(cornerRadius: 13))
                    }
                    .disabled(!isMyTurn)

                    Button {
                        if isGuestMode { guestVM.playSelected(invalidMessage: s.invalidMoveMsg) }
                        else { session.playSelectedCards() }
                    } label: {
                        Text(s.playCards)
                            .font(BaiVietFonts.body(size: 14, weight: .bold))
                            .foregroundStyle(.white)
                            .frame(maxWidth: .infinity, minHeight: 46)
                            .background((isMyTurn && selectedIds.count == 1) ? BaiVietColors.vividMint : Color.white.opacity(0.14), in: RoundedRectangle(cornerRadius: 13))
                    }
                    .disabled(!(isMyTurn && selectedIds.count == 1))
                }
            }

        case .baCay:
            Button {
                if isGuestMode { guestVM.revealBaCay() }
                else { session.revealBaCayCards() }
            } label: {
                Text(s.revealCards)
                    .font(BaiVietFonts.body(size: 15, weight: .bold))
                    .foregroundStyle(.white)
                    .frame(maxWidth: .infinity, minHeight: 48)
                    .background(table.winnerUid == nil ? BaiVietColors.warmGold : Color.white.opacity(0.14), in: RoundedRectangle(cornerRadius: 14))
            }
            .disabled(table.winnerUid != nil)
        }
    }

    private func winnerOverlay(table: GameTableState, s: AppStrings) -> some View {
        let didWin = table.winnerUid == myUid
        let summary = s.isVietnamese ? table.summaryNoteVi : table.summaryNoteEn
        let isOnlineHost = table.isOnline && session.activeRoom?.hostUid == myUid

        return ZStack {
            Color.black.opacity(0.55).ignoresSafeArea()
            VStack(spacing: 14) {
                Text(didWin ? "🏆 \(s.victory)" : "🎴 \(s.defeat)")
                    .font(BaiVietFonts.heading(size: 22))
                    .foregroundStyle(didWin ? BaiVietColors.vividMint : BaiVietColors.inkPrimary)

                if !summary.isEmpty {
                    Text(summary)
                        .font(BaiVietFonts.body(size: 13.5, weight: .semibold))
                        .foregroundStyle(BaiVietColors.inkSecondary)
                        .multilineTextAlignment(.center)
                }

                VStack(spacing: 6) {
                    ForEach(table.players.sorted { $0.finishRank < $1.finishRank }) { p in
                        HStack {
                            Text(s.isVietnamese
                                 ? VietnameseCardEngine.rankTitleVi(rank: max(p.finishRank, 1), totalPlayers: table.players.count)
                                 : VietnameseCardEngine.rankTitleEn(rank: max(p.finishRank, 1), totalPlayers: table.players.count))
                                .font(BaiVietFonts.body(size: 12.5, weight: .bold))
                                .foregroundStyle(p.finishRank == 1 ? BaiVietColors.vividMint : BaiVietColors.inkSecondary)
                                .frame(width: 52, alignment: .leading)
                            Text(p.name)
                                .font(BaiVietFonts.body(size: 13.5, weight: .semibold))
                            Spacer()
                            if table.gameType == .baCay {
                                Text(VietnameseCardEngine.baCayScoreLabel(hand: p.hand, score: p.score, isVi: s.isVietnamese))
                                    .font(BaiVietFonts.mono(size: 12, weight: .bold))
                            }
                        }
                        .padding(.horizontal, 10)
                        .padding(.vertical, 6)
                        .background(BaiVietColors.surfaceSoft, in: RoundedRectangle(cornerRadius: 10))
                    }
                }

                HStack(spacing: 10) {
                    Button {
                        if isGuestMode {
                            guestVM.exitMatch()
                        } else if table.isOnline {
                            session.leaveActiveRoom()
                        } else {
                            session.exitBotTableToLobby()
                        }
                    } label: {
                        Text(s.backToLobby)
                            .font(BaiVietFonts.body(size: 13.5, weight: .semibold))
                            .foregroundStyle(BaiVietColors.inkSecondary)
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 12)
                            .background(BaiVietColors.surfaceSoft, in: RoundedRectangle(cornerRadius: 12))
                    }

                    if !table.isOnline || isOnlineHost {
                        Button {
                            if isGuestMode {
                                guestVM.startMatch(gameType: table.gameType, difficulty: table.difficulty, isVietnamese: s.isVietnamese)
                            } else if table.isOnline {
                                session.startOnlineMatch()
                            } else {
                                session.startSignedInBotMatch(gameType: table.gameType, difficulty: table.difficulty)
                            }
                        } label: {
                            Text(s.newMatch)
                                .font(BaiVietFonts.body(size: 13.5, weight: .bold))
                                .foregroundStyle(.white)
                                .frame(maxWidth: .infinity)
                                .padding(.vertical, 12)
                                .background(BaiVietColors.primaryBlue, in: RoundedRectangle(cornerRadius: 12))
                        }
                    } else if table.isOnline {
                        Text(s.waitingHostRematch)
                            .font(BaiVietFonts.body(size: 12))
                            .foregroundStyle(BaiVietColors.inkMuted)
                            .frame(maxWidth: .infinity)
                    }
                }
            }
            .padding(20)
            .frame(maxWidth: 380)
            .baiVietCard(cornerRadius: 24)
            .padding(20)
        }
        .transition(.opacity.combined(with: .scale(scale: 0.94)))
    }

    private func tableChatSheet(s: AppStrings) -> some View {
        NavigationStack {
            VStack(spacing: 10) {
                ScrollView {
                    LazyVStack(alignment: .leading, spacing: 8) {
                        ForEach(session.roomMessages) { msg in
                            HStack(alignment: .top, spacing: 8) {
                                PlayerAvatarBadge(avatarId: msg.senderAvatarId, size: 30)
                                VStack(alignment: .leading, spacing: 2) {
                                    Text(msg.senderName)
                                        .font(BaiVietFonts.body(size: 12, weight: .bold))
                                        .foregroundStyle(msg.senderUid == myUid ? BaiVietColors.primaryBlue : BaiVietColors.inkPrimary)
                                    Text(msg.text)
                                        .font(BaiVietFonts.body(size: 13.5))
                                }
                            }
                        }
                    }
                    .padding(14)
                }

                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 8) {
                        ForEach(s.quickChats, id: \.self) { qc in
                            Button {
                                session.sendRoomChatMessage(qc)
                            } label: {
                                Text(qc)
                                    .font(BaiVietFonts.body(size: 12, weight: .semibold))
                                    .foregroundStyle(BaiVietColors.primaryBlue)
                                    .padding(.horizontal, 12)
                                    .padding(.vertical, 7)
                                    .background(BaiVietColors.primaryBlue.opacity(0.10), in: Capsule())
                            }
                        }
                    }
                    .padding(.horizontal, 14)
                }

                HStack(spacing: 8) {
                    TextField(s.chatPlaceholder, text: $chatInput)
                        .padding(11)
                        .background(BaiVietColors.surfaceSoft, in: RoundedRectangle(cornerRadius: 12))
                    Button {
                        let txt = chatInput.trimmingCharacters(in: .whitespacesAndNewlines)
                        guard !txt.isEmpty else { return }
                        chatInput = ""
                        session.sendRoomChatMessage(txt)
                    } label: {
                        Text(s.send)
                            .font(BaiVietFonts.body(size: 13, weight: .bold))
                            .foregroundStyle(.white)
                            .padding(.horizontal, 15)
                            .padding(.vertical, 11)
                            .background(BaiVietColors.primaryBlue, in: RoundedRectangle(cornerRadius: 12))
                    }
                }
                .padding(.horizontal, 14)
                .padding(.bottom, 12)
            }
            .navigationTitle(s.chatTab)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button(s.close) { session.showTableChat = false }
                }
            }
        }
        .presentationDetents([.medium, .large])
    }
}

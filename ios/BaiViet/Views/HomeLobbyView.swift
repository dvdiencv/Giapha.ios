import BaiVietCore
import SwiftUI

public struct HomeLobbyView: View {
    @ObservedObject public var session: AppSessionViewModel

    @State private var roomCodeInput: String = ""
    @State private var selectedGameForSheet: VietnameseGameType?
    @State private var showRankCriteriaSheet: Bool = false

    public init(session: AppSessionViewModel) {
        self.session = session
    }

    public var body: some View {
        let s = session.strings
        let profile = session.myProfile
        let rankProgress = GameCatalog.rankProgressFor(
            points: profile?.points ?? 100,
            wins: profile?.wins ?? 0,
            totalMatches: profile?.totalMatches ?? 0,
            winStreak: profile?.winStreak ?? 0,
            config: session.globalConfig
        )

        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                headerPlayerCard(s: s, profile: profile, rankProgress: rankProgress)
                joinRoomBar(s: s)
                gamesSection(s: s)
                openTablesSection(s: s)
            }
            .frame(maxWidth: 660)
            .padding(.horizontal, 16)
            .padding(.top, 10)
            .padding(.bottom, 96)
            .frame(maxWidth: .infinity)
        }
        .background(BaiVietColors.canvas.ignoresSafeArea())
        .sheet(item: $selectedGameForSheet) { game in
            CreateTableSheet(
                gameType: game,
                strings: s,
                onPlayBot: { difficulty in
                    selectedGameForSheet = nil
                    if let conflict = session.activeJoinedRoom {
                        session.activeRoomConflict = conflict
                    } else {
                        session.startSignedInBotMatch(gameType: game, difficulty: difficulty)
                    }
                },
                onCreateOnline: { visibility, maxPlayers, betPoints in
                    selectedGameForSheet = nil
                    session.createOnlineRoom(
                        gameType: game,
                        visibility: visibility,
                        maxPlayers: maxPlayers,
                        betPoints: betPoints
                    )
                }
            )
        }
        .sheet(isPresented: $showRankCriteriaSheet) {
            RankCriteriaSheet(rankProgress: rankProgress, strings: s)
        }
        .alert(
            s.activeRoomGuardTitle,
            isPresented: Binding(
                get: { session.activeRoomConflict != nil },
                set: { if !$0 { session.activeRoomConflict = nil } }
            ),
            presenting: session.activeRoomConflict
        ) { conflict in
            Button(s.stayAndEnterTableBtn) {
                session.activeRoomConflict = nil
                session.enterRoom(
                    roomId: conflict.id,
                    preferGameTable: conflict.status == "playing" || conflict.status == "finished"
                )
            }
            Button(s.leaveTableToChooseBtn, role: .destructive) {
                session.activeRoomConflict = nil
                Task {
                    try? await session.repository.leaveRoom(room: conflict)
                }
            }
            Button(s.cancel, role: .cancel) {
                session.activeRoomConflict = nil
            }
        } message: { conflict in
            Text(String(format: s.activeRoomGuardBody, conflict.roomName, conflict.id))
        }
    }

    private func headerPlayerCard(s: AppStrings, profile: PublicProfile?, rankProgress: RankProgress) -> some View {
        let name = profile?.displayName.isEmpty == false ? profile!.displayName : "Người chơi"
        let titleDef = GameCatalog.titleById(profile?.titleId ?? "tan_thu")

        return VStack(alignment: .leading, spacing: 12) {
            HStack(spacing: 12) {
                Button {
                    session.navigationPath.append(.playerDetail)
                } label: {
                    HStack(spacing: 12) {
                        PlayerAvatarBadge(
                            avatarId: profile?.avatarId ?? "lac_hong",
                            frameId: profile?.frameId ?? "jade_classic",
                            size: 56
                        )
                        VStack(alignment: .leading, spacing: 3) {
                            Text(name)
                                .font(BaiVietFonts.heading(size: 18))
                                .foregroundStyle(BaiVietColors.inkPrimary)
                                .lineLimit(1)
                            HStack(spacing: 6) {
                                Text("\(rankProgress.currentTier.badge) \(s.isVietnamese ? rankProgress.currentTier.nameVi : rankProgress.currentTier.nameEn)")
                                    .font(BaiVietFonts.body(size: 12.5, weight: .bold))
                                    .foregroundStyle(Color(hex: rankProgress.currentTier.colorHex))
                                Text("•")
                                    .foregroundStyle(BaiVietColors.inkMuted)
                                Text("\(titleDef.badge) \(s.isVietnamese ? titleDef.nameVi : titleDef.nameEn)")
                                    .font(BaiVietFonts.body(size: 12, weight: .medium))
                                    .foregroundStyle(BaiVietColors.inkSecondary)
                                    .lineLimit(1)
                            }
                        }
                    }
                }
                .buttonStyle(PressScaleButtonStyle())
                .accessibilityIdentifier("player_detail_header_button")

                Spacer()

                HStack(spacing: 8) {
                    Button {
                        session.navigationPath.append(.notifications)
                    } label: {
                        ZStack(alignment: .topTrailing) {
                            Image(systemName: "bell.fill")
                                .font(.system(size: 17))
                                .foregroundStyle(BaiVietColors.inkPrimary)
                                .frame(width: 40, height: 40)
                                .background(BaiVietColors.surfaceSoft, in: Circle())
                            if session.pendingNotificationBadgeCount > 0 {
                                Text("\(min(session.pendingNotificationBadgeCount, 99))")
                                    .font(.system(size: 10, weight: .bold))
                                    .foregroundStyle(.white)
                                    .padding(.horizontal, 5)
                                    .padding(.vertical, 1)
                                    .background(BaiVietColors.crimsonPop, in: Capsule())
                                    .offset(x: 3, y: -3)
                            }
                        }
                    }
                    .accessibilityLabel(s.notificationsBadgeDesc)

                    Button {
                        session.showBeginnerGuide = true
                    } label: {
                        Image(systemName: "book.closed.fill")
                            .font(.system(size: 17))
                            .foregroundStyle(BaiVietColors.primaryBlue)
                            .frame(width: 40, height: 40)
                            .background(BaiVietColors.primaryBlue.opacity(0.10), in: Circle())
                    }
                    .accessibilityLabel(s.beginnerGuide)
                }
            }

            Button {
                showRankCriteriaSheet = true
            } label: {
                VStack(alignment: .leading, spacing: 6) {
                    HStack {
                        Text("\(s.rankProgressLabel): \(Int((rankProgress.progress * 100).rounded()))%")
                            .font(BaiVietFonts.body(size: 12, weight: .semibold))
                            .foregroundStyle(BaiVietColors.inkSecondary)
                        Spacer()
                        Text("\(rankProgress.points) pts")
                            .font(BaiVietFonts.mono(size: 12, weight: .bold))
                            .foregroundStyle(BaiVietColors.primaryBlue)
                    }
                    GeometryReader { geo in
                        ZStack(alignment: .leading) {
                            Capsule().fill(BaiVietColors.surfaceSoft)
                            Capsule()
                                .fill(
                                    LinearGradient(
                                        colors: [BaiVietColors.primaryBlue, BaiVietColors.vividMint],
                                        startPoint: .leading,
                                        endPoint: .trailing
                                    )
                                )
                                .frame(width: max(8, geo.size.width * rankProgress.progress))
                        }
                    }
                    .frame(height: 8)
                }
            }
            .buttonStyle(.plain)
        }
        .padding(16)
        .baiVietCard(cornerRadius: 22)
    }

    private func joinRoomBar(s: AppStrings) -> some View {
        HStack(spacing: 10) {
            TextField(s.roomCodeHint, text: $roomCodeInput)
                .textInputAutocapitalization(.characters)
                .autocorrectionDisabled()
                .font(BaiVietFonts.mono(size: 14, weight: .semibold))
                .padding(.horizontal, 14)
                .padding(.vertical, 12)
                .background(BaiVietColors.cardWhite, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
                .overlay(RoundedRectangle(cornerRadius: 14, style: .continuous).stroke(BaiVietColors.borderLight, lineWidth: 1))

            Button {
                let code = roomCodeInput.trimmingCharacters(in: .whitespacesAndNewlines)
                guard !code.isEmpty else { return }
                session.joinRoomByCode(code)
            } label: {
                Text(s.join)
                    .font(BaiVietFonts.body(size: 14, weight: .bold))
                    .foregroundStyle(.white)
                    .padding(.horizontal, 18)
                    .padding(.vertical, 13)
                    .background(BaiVietColors.primaryBlue, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
            }
            .buttonStyle(PressScaleButtonStyle())
            .accessibilityIdentifier("join_room_code_button")
        }
    }

    private func gamesSection(s: AppStrings) -> some View {
        VStack(alignment: .leading, spacing: 10) {
            Text(s.selectGame)
                .font(BaiVietFonts.heading(size: 17))
                .foregroundStyle(BaiVietColors.inkPrimary)

            LazyVGrid(columns: [GridItem(.adaptive(minimum: 158), spacing: 12)], spacing: 12) {
                ForEach(VietnameseGameType.allCases, id: \.self) { game in
                    Button {
                        selectedGameForSheet = game
                    } label: {
                        VStack(alignment: .leading, spacing: 8) {
                            HStack {
                                Text(gameEmoji(game))
                                    .font(.system(size: 28))
                                Spacer()
                                Image(systemName: "plus.circle.fill")
                                    .font(.system(size: 18))
                                    .foregroundStyle(BaiVietColors.primaryBlue)
                            }
                            Text(s.isVietnamese ? game.titleVi : game.titleEn)
                                .font(BaiVietFonts.heading(size: 15))
                                .foregroundStyle(BaiVietColors.inkPrimary)
                                .multilineTextAlignment(.leading)
                            Text("2–4 • +\(game.pointsWin) pts")
                                .font(BaiVietFonts.mono(size: 11.5, weight: .semibold))
                                .foregroundStyle(BaiVietColors.inkMuted)
                        }
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .padding(14)
                        .baiVietCard(cornerRadius: 18)
                    }
                    .buttonStyle(PressScaleButtonStyle())
                    .accessibilityIdentifier("game_card_\(game.code)")
                }
            }
        }
    }

    private func openTablesSection(s: AppStrings) -> some View {
        let rooms = session.combinedRooms
        let uid = session.currentUid ?? ""
        return VStack(alignment: .leading, spacing: 10) {
            HStack {
                Text(s.activeRooms)
                    .font(BaiVietFonts.heading(size: 17))
                    .foregroundStyle(BaiVietColors.inkPrimary)
                Spacer()
                if rooms.contains(where: { $0.resolvedCreatorUid() == uid }) {
                    Text(s.swipeDeleteHint)
                        .font(BaiVietFonts.body(size: 11))
                        .foregroundStyle(BaiVietColors.inkMuted)
                }
            }

            if rooms.isEmpty {
                Text(s.emptyRooms)
                    .font(BaiVietFonts.body(size: 13))
                    .foregroundStyle(BaiVietColors.inkMuted)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(16)
                    .baiVietCard(cornerRadius: 16)
            } else {
                ForEach(rooms) { room in
                    roomRowCard(room: room, s: s, myUid: uid)
                }
            }
        }
    }

    private func roomRowCard(room: GameRoom, s: AppStrings, myUid: String) -> some View {
        let gt = VietnameseGameType.fromCode(room.gameType)
        let isCreator = room.resolvedCreatorUid() == myUid
        let isJoined = room.memberUids.contains(myUid)
        let statusText: String = {
            switch room.status {
            case "playing": return s.roomStatusPlaying
            case "finished": return s.roomStatusFinished
            default: return s.roomStatusWaiting
            }
        }()

        return HStack(spacing: 12) {
            VStack(alignment: .leading, spacing: 4) {
                HStack(spacing: 6) {
                    Text(room.roomName.isEmpty ? (s.isVietnamese ? gt.titleVi : gt.titleEn) : room.roomName)
                        .font(BaiVietFonts.heading(size: 14.5))
                        .foregroundStyle(BaiVietColors.inkPrimary)
                        .lineLimit(1)
                    if isCreator {
                        Text(s.roomCreatorBadge)
                            .font(BaiVietFonts.body(size: 10.5, weight: .bold))
                            .foregroundStyle(BaiVietColors.primaryBlue)
                            .padding(.horizontal, 7)
                            .padding(.vertical, 2)
                            .background(BaiVietColors.primaryBlue.opacity(0.10), in: Capsule())
                    }
                }
                HStack(spacing: 8) {
                    Text(room.id)
                        .font(BaiVietFonts.mono(size: 12, weight: .bold))
                        .foregroundStyle(BaiVietColors.primaryBlue)
                    Text("• \(room.parsedSeats().count)/\(room.maxPlayers)")
                        .font(BaiVietFonts.body(size: 12, weight: .medium))
                        .foregroundStyle(BaiVietColors.inkSecondary)
                    Text("• \(statusText)")
                        .font(BaiVietFonts.body(size: 12, weight: .semibold))
                        .foregroundStyle(room.status == "playing" ? BaiVietColors.warmGold : BaiVietColors.vividMint)
                    if room.betPoints > 0 {
                        Text("• \(s.betPointsLabel) \(room.betPoints)")
                            .font(BaiVietFonts.body(size: 12, weight: .semibold))
                            .foregroundStyle(BaiVietColors.sunAmber)
                    }
                }
            }

            Spacer()

            if isCreator {
                Button {
                    session.deleteOwnRoom(room)
                } label: {
                    Image(systemName: "trash")
                        .font(.system(size: 14))
                        .foregroundStyle(BaiVietColors.crimsonPop)
                        .padding(9)
                        .background(BaiVietColors.crimsonPop.opacity(0.10), in: Circle())
                }
                .accessibilityLabel(s.deleteRoom)
            }

            Button {
                if isJoined {
                    session.enterRoom(
                        roomId: room.id,
                        preferGameTable: room.status == "playing" || room.status == "finished"
                    )
                } else {
                    session.joinRoomByCode(room.id)
                }
            } label: {
                Text(isJoined ? s.stayAndEnterTableBtn : s.join)
                    .font(BaiVietFonts.body(size: 12.5, weight: .bold))
                    .foregroundStyle(.white)
                    .padding(.horizontal, 12)
                    .padding(.vertical, 9)
                    .background(BaiVietColors.primaryBlue, in: RoundedRectangle(cornerRadius: 11, style: .continuous))
            }
            .buttonStyle(PressScaleButtonStyle())
        }
        .padding(14)
        .baiVietCard(cornerRadius: 16)
    }

    private func gameEmoji(_ game: VietnameseGameType) -> String {
        switch game {
        case .tienLenMN: return "♠️"
        case .samLoc: return "⚡"
        case .phom: return "🃏"
        case .baCay: return "🎴"
        }
    }
}

extension VietnameseGameType: Identifiable {
    public var id: String { rawValue }
}

private struct CreateTableSheet: View {
    let gameType: VietnameseGameType
    let strings: AppStrings
    let onPlayBot: (BotDifficulty) -> Void
    let onCreateOnline: (String, Int, Int64) -> Void
    @Environment(\.dismiss) private var dismiss

    @State private var modeTab: Int = 0
    @State private var difficulty: BotDifficulty = .medium
    @State private var visibility: String = "public"
    @State private var maxPlayers: Int = 4
    @State private var betText: String = "0"

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    FluidSegmentedControl(
                        options: [
                            (0, strings.playWithBotOption),
                            (1, strings.playWithFriendsOption),
                        ],
                        selection: $modeTab
                    )

                    if modeTab == 0 {
                        VStack(alignment: .leading, spacing: 12) {
                            Text(strings.playWithBotDesc)
                                .font(BaiVietFonts.body(size: 13.5))
                                .foregroundStyle(BaiVietColors.inkSecondary)

                            Text(strings.difficultyLabel)
                                .font(BaiVietFonts.body(size: 13, weight: .bold))

                            FluidSegmentedControl(
                                options: BotDifficulty.allCases.map {
                                    ($0, strings.isVietnamese ? $0.labelVi : $0.labelEn)
                                },
                                selection: $difficulty
                            )

                            Button {
                                onPlayBot(difficulty)
                            } label: {
                                Text(strings.playVsBot)
                                    .font(BaiVietFonts.body(size: 15, weight: .bold))
                                    .foregroundStyle(.white)
                                    .frame(maxWidth: .infinity)
                                    .padding(.vertical, 14)
                                    .background(BaiVietColors.primaryBlue, in: RoundedRectangle(cornerRadius: 14))
                            }
                            .buttonStyle(PressScaleButtonStyle())
                            .padding(.top, 6)
                        }
                    } else {
                        VStack(alignment: .leading, spacing: 12) {
                            Text(strings.playWithFriendsDesc)
                                .font(BaiVietFonts.body(size: 13.5))
                                .foregroundStyle(BaiVietColors.inkSecondary)

                            FluidSegmentedControl(
                                options: [
                                    ("public", strings.publicRoom),
                                    ("private", strings.privateRoom),
                                ],
                                selection: $visibility
                            )

                            Stepper("\(strings.maxPlayers): \(maxPlayers)", value: $maxPlayers, in: 2...4)
                                .font(BaiVietFonts.body(size: 14, weight: .semibold))

                            VStack(alignment: .leading, spacing: 4) {
                                Text(strings.betPointsHint)
                                    .font(BaiVietFonts.body(size: 12.5, weight: .semibold))
                                    .foregroundStyle(BaiVietColors.inkSecondary)
                                TextField("0", text: $betText)
                                    .keyboardType(.numberPad)
                                    .padding(11)
                                    .background(BaiVietColors.surfaceSoft, in: RoundedRectangle(cornerRadius: 11))
                            }

                            Button {
                                let bet = min(max(Int64(betText) ?? 0, 0), 1000)
                                onCreateOnline(visibility, maxPlayers, bet)
                            } label: {
                                Text(strings.startFriendTable)
                                    .font(BaiVietFonts.body(size: 15, weight: .bold))
                                    .foregroundStyle(.white)
                                    .frame(maxWidth: .infinity)
                                    .padding(.vertical, 14)
                                    .background(BaiVietColors.vividMint, in: RoundedRectangle(cornerRadius: 14))
                            }
                            .buttonStyle(PressScaleButtonStyle())
                            .padding(.top, 6)
                        }
                    }
                }
                .padding(18)
            }
            .navigationTitle("\(strings.createTableTitle) • \(strings.isVietnamese ? gameType.titleVi : gameType.titleEn)")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(strings.cancel) { dismiss() }
                }
            }
        }
        .presentationDetents([.medium, .large])
    }
}

private struct RankCriteriaSheet: View {
    let rankProgress: RankProgress
    let strings: AppStrings
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            VStack(alignment: .leading, spacing: 14) {
                HStack {
                    Text("\(rankProgress.currentTier.badge) \(strings.isVietnamese ? rankProgress.currentTier.nameVi : rankProgress.currentTier.nameEn)")
                        .font(BaiVietFonts.heading(size: 19))
                        .foregroundStyle(Color(hex: rankProgress.currentTier.colorHex))
                    Spacer()
                    if let next = rankProgress.nextTier {
                        Text("→ \(next.badge) \(strings.isVietnamese ? next.nameVi : next.nameEn)")
                            .font(BaiVietFonts.body(size: 14, weight: .bold))
                            .foregroundStyle(BaiVietColors.primaryBlue)
                    } else {
                        Text(strings.maxRankLabel)
                            .font(BaiVietFonts.body(size: 13, weight: .bold))
                            .foregroundStyle(BaiVietColors.vividMint)
                    }
                }

                if let next = rankProgress.nextTier {
                    criterionRow(
                        step: 1,
                        title: strings.rankReqPoints,
                        detail: "\(rankProgress.points) / \(next.minPoints)",
                        met: rankProgress.meetsPointsForNext,
                        unlocked: true
                    )
                    criterionRow(
                        step: 2,
                        title: strings.rankReqWinRate,
                        detail: "\(rankProgress.winRatePercent)% / \(next.requiredWinRatePercent)%",
                        met: rankProgress.meetsWinRate,
                        unlocked: rankProgress.meetsPointsForNext
                    )
                    if rankProgress.isNextMajorRank && next.requiredWinStreak > 0 {
                        criterionRow(
                            step: 3,
                            title: strings.rankReqWinStreak,
                            detail: "\(rankProgress.winStreak) / \(next.requiredWinStreak)",
                            met: rankProgress.meetsWinStreak,
                            unlocked: rankProgress.meetsWinRate
                        )
                    }
                }
                Spacer()
            }
            .padding(20)
            .navigationTitle(strings.rankCriteriaTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button(strings.close) { dismiss() }
                }
            }
        }
        .presentationDetents([.height(340)])
    }

    private func criterionRow(step: Int, title: String, detail: String, met: Bool, unlocked: Bool) -> some View {
        HStack(spacing: 12) {
            Image(systemName: met ? "checkmark.circle.fill" : (unlocked ? "circle.dashed" : "lock.fill"))
                .foregroundStyle(met ? BaiVietColors.vividMint : (unlocked ? BaiVietColors.primaryBlue : BaiVietColors.inkMuted))
                .font(.system(size: 19))
            VStack(alignment: .leading, spacing: 2) {
                Text("\(step). \(title)")
                    .font(BaiVietFonts.body(size: 14, weight: .semibold))
                Text(unlocked ? detail : strings.rankSeqWaitPrevStep)
                    .font(BaiVietFonts.body(size: 12.5))
                    .foregroundStyle(BaiVietColors.inkSecondary)
            }
            Spacer()
        }
        .padding(12)
        .baiVietCard(cornerRadius: 14)
    }
}

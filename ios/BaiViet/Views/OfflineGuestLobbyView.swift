import BaiVietCore
import SwiftUI

public struct OfflineGuestLobbyView: View {
    @ObservedObject public var session: AppSessionViewModel
    @ObservedObject public var guestVM: OfflineGuestViewModel
    @State private var selectedDifficulty: BotDifficulty = .medium
    @State private var showGuide: Bool = false

    public init(session: AppSessionViewModel, guestVM: OfflineGuestViewModel) {
        self.session = session
        self.guestVM = guestVM
    }

    public var body: some View {
        let s = session.strings
        let rankProgress = GameCatalog.rankProgressFor(
            points: guestVM.points,
            wins: guestVM.wins,
            totalMatches: guestVM.totalMatches,
            winStreak: guestVM.winStreak
        )

        if guestVM.tableState != nil {
            GameTableView(
                session: session,
                guestVM: guestVM,
                isGuestMode: true
            )
        } else {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    HStack {
                        Button {
                            session.signOut()
                        } label: {
                            Label(s.isVietnamese ? "Đăng nhập Google" : "Google Sign-In", systemImage: "chevron.left")
                                .font(BaiVietFonts.body(size: 13, weight: .semibold))
                                .foregroundStyle(BaiVietColors.primaryBlue)
                        }
                        Spacer()
                        Button {
                            showGuide = true
                        } label: {
                            Image(systemName: "book.closed.fill")
                                .font(.system(size: 18))
                                .foregroundStyle(BaiVietColors.primaryBlue)
                                .padding(10)
                                .background(BaiVietColors.cardWhite, in: Circle())
                                .overlay(Circle().stroke(BaiVietColors.borderLight, lineWidth: 1))
                        }
                    }

                    VStack(alignment: .leading, spacing: 10) {
                        HStack(spacing: 12) {
                            PlayerAvatarBadge(avatarId: "lac_hong", frameId: "jade_classic", size: 54)
                            VStack(alignment: .leading, spacing: 2) {
                                Text(s.offlineVsBot)
                                    .font(BaiVietFonts.heading(size: 18))
                                    .foregroundStyle(BaiVietColors.inkPrimary)
                                Text("\(rankProgress.currentTier.badge) \(s.isVietnamese ? rankProgress.currentTier.nameVi : rankProgress.currentTier.nameEn) • \(guestVM.points) pts")
                                    .font(BaiVietFonts.body(size: 13, weight: .semibold))
                                    .foregroundStyle(Color(hex: rankProgress.currentTier.colorHex))
                            }
                            Spacer()
                        }

                        Text(s.offlineModeNotice)
                            .font(BaiVietFonts.body(size: 12))
                            .foregroundStyle(BaiVietColors.inkMuted)
                    }
                    .padding(16)
                    .baiVietCard(cornerRadius: 20)

                    VStack(alignment: .leading, spacing: 8) {
                        Text(s.difficultyLabel)
                            .font(BaiVietFonts.heading(size: 15))
                            .foregroundStyle(BaiVietColors.inkPrimary)
                        FluidSegmentedControl(
                            options: BotDifficulty.allCases.map {
                                ($0, s.isVietnamese ? $0.labelVi : $0.labelEn)
                            },
                            selection: $selectedDifficulty
                        )
                    }

                    Text(s.selectGame)
                        .font(BaiVietFonts.heading(size: 16))
                        .foregroundStyle(BaiVietColors.inkPrimary)

                    LazyVGrid(columns: [GridItem(.adaptive(minimum: 158), spacing: 12)], spacing: 12) {
                        ForEach(VietnameseGameType.allCases, id: \.self) { game in
                            Button {
                                guestVM.startMatch(
                                    gameType: game,
                                    difficulty: selectedDifficulty,
                                    isVietnamese: s.isVietnamese
                                )
                            } label: {
                                VStack(alignment: .leading, spacing: 8) {
                                    HStack {
                                        Text(gameEmoji(game))
                                            .font(.system(size: 28))
                                        Spacer()
                                        Text("+\(game.pointsWin) pts")
                                            .font(BaiVietFonts.mono(size: 11, weight: .bold))
                                            .foregroundStyle(BaiVietColors.vividMint)
                                            .padding(.horizontal, 8)
                                            .padding(.vertical, 3)
                                            .background(BaiVietColors.vividMint.opacity(0.12), in: Capsule())
                                    }
                                    Text(s.isVietnamese ? game.titleVi : game.titleEn)
                                        .font(BaiVietFonts.heading(size: 15))
                                        .foregroundStyle(BaiVietColors.inkPrimary)
                                        .multilineTextAlignment(.leading)
                                    Text(s.playVsBot)
                                        .font(BaiVietFonts.body(size: 12, weight: .semibold))
                                        .foregroundStyle(BaiVietColors.primaryBlue)
                                }
                                .frame(maxWidth: .infinity, alignment: .leading)
                                .padding(14)
                                .baiVietCard(cornerRadius: 18)
                            }
                            .buttonStyle(PressScaleButtonStyle())
                        }
                    }
                }
                .frame(maxWidth: 640)
                .padding(.horizontal, 16)
                .padding(.vertical, 12)
                .frame(maxWidth: .infinity)
            }
            .background(BaiVietColors.canvas.ignoresSafeArea())
            .sheet(isPresented: $showGuide) {
                BeginnerGuideSheet(strings: s)
            }
        }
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

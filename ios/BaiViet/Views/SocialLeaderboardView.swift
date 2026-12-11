import BaiVietCore
import SwiftUI

public struct SocialLeaderboardView: View {
    @ObservedObject public var session: AppSessionViewModel

    @State private var boardFilter: Int = 0
    @State private var selectedProfile: PublicProfile?

    public init(session: AppSessionViewModel) {
        self.session = session
    }

    public var body: some View {
        let s = session.strings
        let uid = session.currentUid ?? ""
        let sortedList: [PublicProfile] = {
            if boardFilter == 0 {
                return session.leaderboard.sorted { $0.weeklyPoints > $1.weeklyPoints }
            } else {
                return session.leaderboard.sorted { $0.points > $1.points }
            }
        }()

        VStack(spacing: 12) {
            FluidSegmentedControl(
                options: [
                    (0, s.leaderboardWeekly),
                    (1, s.leaderboardAllTime),
                ],
                selection: $boardFilter
            )
            .padding(.horizontal, 16)
            .padding(.top, 10)

            ScrollView {
                VStack(alignment: .leading, spacing: 10) {
                    Text(s.weeklyLeaderboard)
                        .font(BaiVietFonts.heading(size: 16))
                        .foregroundStyle(BaiVietColors.inkPrimary)
                        .padding(.bottom, 2)

                    if sortedList.isEmpty {
                        Text(s.emptyRooms)
                            .font(BaiVietFonts.body(size: 13.5))
                            .foregroundStyle(BaiVietColors.inkMuted)
                            .frame(maxWidth: .infinity)
                            .padding(24)
                            .baiVietCard(cornerRadius: 16)
                    } else {
                        ForEach(Array(sortedList.enumerated()), id: \.element.id) { index, player in
                            leaderboardRow(rank: index + 1, player: player, isMe: player.userId == uid, s: s)
                        }
                    }
                }
                .frame(maxWidth: 660)
                .padding(.horizontal, 16)
                .padding(.bottom, 96)
                .frame(maxWidth: .infinity)
            }
        }
        .background(BaiVietColors.canvas.ignoresSafeArea())
        .sheet(item: $selectedProfile) { player in
            let friendIds = Set(
                session.friendRequests
                    .filter { $0.status == "accepted" }
                    .map { $0.partnerUid(myUid: uid) }
            )
            let pendingIds = Set(
                session.friendRequests
                    .filter { $0.status == "pending" }
                    .map { $0.partnerUid(myUid: uid) }
            )
            CoPlayerAccountSheet(
                profile: player,
                fallbackName: player.displayName,
                fallbackUid: player.userId,
                isLoading: false,
                isSelf: player.userId == uid,
                isFriend: friendIds.contains(player.userId),
                isPendingRequest: pendingIds.contains(player.userId),
                strings: s,
                globalConfig: session.globalConfig,
                onSendFriendRequest: { target in
                    session.sendFriendRequest(to: target)
                },
                onCopyPlayerId: { _ in
                    session.showToast(s.copyIdSuccess)
                }
            )
        }
    }

    private func leaderboardRow(rank: Int, player: PublicProfile, isMe: Bool, s: AppStrings) -> some View {
        let rp = GameCatalog.rankProgressFor(
            points: player.points,
            wins: player.wins,
            totalMatches: player.totalMatches,
            winStreak: player.winStreak,
            config: session.globalConfig
        )
        let displayedPoints = boardFilter == 0 ? player.weeklyPoints : player.points
        let medal: String = {
            switch rank {
            case 1: return "🥇"
            case 2: return "🥈"
            case 3: return "🥉"
            default: return "#\(rank)"
            }
        }()

        return Button {
            selectedProfile = player
        } label: {
            HStack(spacing: 12) {
                Text(medal)
                    .font(BaiVietFonts.heading(size: rank <= 3 ? 20 : 14))
                    .foregroundStyle(rank <= 3 ? BaiVietColors.warmGold : BaiVietColors.inkSecondary)
                    .frame(width: 34)

                PlayerAvatarBadge(avatarId: player.avatarId, frameId: player.frameId, size: 46)

                VStack(alignment: .leading, spacing: 3) {
                    HStack(spacing: 6) {
                        Text(player.displayName.isEmpty ? "Người chơi" : player.displayName)
                            .font(BaiVietFonts.heading(size: 14.5))
                            .foregroundStyle(BaiVietColors.inkPrimary)
                            .lineLimit(1)
                        if isMe {
                            Text(s.isVietnamese ? "Bạn" : "You")
                                .font(BaiVietFonts.body(size: 10.5, weight: .bold))
                                .foregroundStyle(BaiVietColors.primaryBlue)
                                .padding(.horizontal, 6)
                                .padding(.vertical, 2)
                                .background(BaiVietColors.primaryBlue.opacity(0.12), in: Capsule())
                        }
                    }
                    Text("\(rp.currentTier.badge) \(s.isVietnamese ? rp.currentTier.nameVi : rp.currentTier.nameEn)")
                        .font(BaiVietFonts.body(size: 12, weight: .semibold))
                        .foregroundStyle(Color(hex: rp.currentTier.colorHex))
                }

                Spacer()

                Text("\(displayedPoints)")
                    .font(BaiVietFonts.mono(size: 15, weight: .bold))
                    .foregroundStyle(BaiVietColors.primaryBlue)
            }
            .padding(13)
            .baiVietCard(
                cornerRadius: 16,
                background: isMe ? BaiVietColors.primaryBlue.opacity(0.05) : BaiVietColors.cardWhite,
                borderColor: isMe ? BaiVietColors.primaryBlue.opacity(0.4) : BaiVietColors.borderLight
            )
        }
        .buttonStyle(PressScaleButtonStyle())
    }
}

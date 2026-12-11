import BaiVietCore
import SwiftUI
import UIKit

public struct PlayerDetailView: View {
    @ObservedObject public var session: AppSessionViewModel

    @State private var inspectedProfile: PublicProfile?
    @State private var inspectedFallbackName: String = ""
    @State private var inspectedFallbackUid: String = ""
    @State private var isLoadingCoPlayer: Bool = false
    @State private var showCoPlayerSheet: Bool = false

    public init(session: AppSessionViewModel) {
        self.session = session
    }

    public var body: some View {
        let s = session.strings
        let profile = session.myProfile
        let account = session.userAccount
        let uid = session.currentUid ?? ""
        let rp = GameCatalog.rankProgressFor(
            points: profile?.points ?? 100,
            wins: profile?.wins ?? 0,
            totalMatches: profile?.totalMatches ?? 0,
            winStreak: profile?.winStreak ?? 0,
            config: session.globalConfig
        )

        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                identityAndRankCard(s: s, profile: profile, uid: uid, rp: rp)
                winRateChartCard(s: s, rp: rp)
                matchHistoryTableCard(s: s)
                missionsOverviewCard(s: s, account: account, rp: rp)
            }
            .frame(maxWidth: 680)
            .padding(16)
            .frame(maxWidth: .infinity)
        }
        .background(BaiVietColors.canvas.ignoresSafeArea())
        .navigationTitle(s.playerDetailTitle)
        .navigationBarTitleDisplayMode(.inline)
        .sheet(isPresented: $showCoPlayerSheet) {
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
                profile: inspectedProfile,
                fallbackName: inspectedFallbackName,
                fallbackUid: inspectedFallbackUid,
                isLoading: isLoadingCoPlayer,
                isSelf: inspectedFallbackUid == uid,
                isFriend: friendIds.contains(inspectedFallbackUid),
                isPendingRequest: pendingIds.contains(inspectedFallbackUid),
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

    private func identityAndRankCard(s: AppStrings, profile: PublicProfile?, uid: String, rp: RankProgress) -> some View {
        let name = profile?.displayName.isEmpty == false ? profile!.displayName : "Người chơi"
        let titleDef = GameCatalog.titleById(profile?.titleId ?? "tan_thu")
        let playerCode = PublicProfile.playerCodeFor(uid)

        let totalCriteria: Int = rp.nextTier == nil ? 0 : ((rp.isNextMajorRank && (rp.nextTier?.requiredWinStreak ?? 0) > 0) ? 3 : 2)
        let metCriteria: Int = {
            guard rp.nextTier != nil else { return 0 }
            var c = 0
            if rp.meetsPointsForNext { c += 1 }
            if rp.meetsWinRate { c += 1 }
            if totalCriteria == 3 && rp.meetsWinStreak { c += 1 }
            return c
        }()

        return VStack(alignment: .leading, spacing: 14) {
            HStack(spacing: 14) {
                PlayerAvatarBadge(
                    avatarId: profile?.avatarId ?? "lac_hong",
                    frameId: profile?.frameId ?? "jade_classic",
                    size: 70
                )
                VStack(alignment: .leading, spacing: 5) {
                    Text(name)
                        .font(BaiVietFonts.heading(size: 20))
                        .foregroundStyle(BaiVietColors.inkPrimary)

                    HStack(spacing: 6) {
                        Text("\(rp.currentTier.badge) \(s.isVietnamese ? rp.currentTier.nameVi : rp.currentTier.nameEn)")
                            .font(BaiVietFonts.body(size: 13.5, weight: .bold))
                            .foregroundStyle(Color(hex: rp.currentTier.colorHex))
                        Text("• \(rp.points) pts")
                            .font(BaiVietFonts.mono(size: 12.5, weight: .bold))
                            .foregroundStyle(BaiVietColors.primaryBlue)
                    }

                    Text("\(s.titleLabel): \(titleDef.badge) \(s.isVietnamese ? titleDef.nameVi : titleDef.nameEn)")
                        .font(BaiVietFonts.body(size: 12.5, weight: .semibold))
                        .foregroundStyle(BaiVietColors.inkSecondary)

                    Button {
                        UIPasteboard.general.string = playerCode
                        session.showToast("\(s.copyIdSuccess): \(playerCode)")
                    } label: {
                        HStack(spacing: 5) {
                            Text("\(s.playerIdLabel): \(playerCode)")
                                .font(BaiVietFonts.mono(size: 11.5, weight: .bold))
                            Image(systemName: "doc.on.doc")
                                .font(.system(size: 10.5))
                        }
                        .foregroundStyle(BaiVietColors.primaryBlue)
                        .padding(.horizontal, 10)
                        .padding(.vertical, 5)
                        .background(BaiVietColors.primaryBlue.opacity(0.10), in: Capsule())
                    }
                    .buttonStyle(PressScaleButtonStyle())
                }
                Spacer()
            }

            Divider()

            VStack(alignment: .leading, spacing: 8) {
                HStack {
                    Text(s.rankConditionsMetLabel)
                        .font(BaiVietFonts.body(size: 13, weight: .bold))
                        .foregroundStyle(BaiVietColors.inkPrimary)
                    Spacer()
                    if let next = rp.nextTier {
                        Text("\(metCriteria)/\(totalCriteria) • → \(next.badge) \(s.isVietnamese ? next.nameVi : next.nameEn)")
                            .font(BaiVietFonts.body(size: 12.5, weight: .bold))
                            .foregroundStyle(BaiVietColors.primaryBlue)
                    } else {
                        Text(s.maxRankLabel)
                            .font(BaiVietFonts.body(size: 12.5, weight: .bold))
                            .foregroundStyle(BaiVietColors.vividMint)
                    }
                }

                if let next = rp.nextTier {
                    rankCheckChip(
                        label: "\(s.rankReqPoints): \(rp.points)/\(next.minPoints)",
                        met: rp.meetsPointsForNext
                    )
                    rankCheckChip(
                        label: "\(s.rankReqWinRate): \(rp.winRatePercent)% / \(next.requiredWinRatePercent)%",
                        met: rp.meetsWinRate
                    )
                    if totalCriteria == 3 {
                        rankCheckChip(
                            label: "\(s.rankReqWinStreak): \(rp.winStreak)/\(next.requiredWinStreak)",
                            met: rp.meetsWinStreak
                        )
                    }
                }
            }
        }
        .padding(16)
        .baiVietCard(cornerRadius: 20)
    }

    private func rankCheckChip(label: String, met: Bool) -> some View {
        HStack(spacing: 8) {
            Image(systemName: met ? "checkmark.circle.fill" : "circle")
                .foregroundStyle(met ? BaiVietColors.vividMint : BaiVietColors.inkMuted)
            Text(label)
                .font(BaiVietFonts.body(size: 13, weight: met ? .semibold : .regular))
                .foregroundStyle(met ? BaiVietColors.inkPrimary : BaiVietColors.inkSecondary)
        }
    }

    private func winRateChartCard(s: AppStrings, rp: RankProgress) -> some View {
        let losses = max(rp.totalMatches - rp.wins, 0)
        let ratio = rp.totalMatches > 0 ? Double(rp.wins) / Double(rp.totalMatches) : 0.0

        return VStack(alignment: .leading, spacing: 14) {
            Text(s.winRateChartTitle)
                .font(BaiVietFonts.heading(size: 16))
                .foregroundStyle(BaiVietColors.inkPrimary)

            HStack(spacing: 20) {
                ZStack {
                    Circle()
                        .stroke(BaiVietColors.crimsonPop.opacity(rp.totalMatches > 0 ? 0.25 : 0.12), lineWidth: 16)
                    Circle()
                        .trim(from: 0, to: ratio)
                        .stroke(
                            AngularGradient(
                                colors: [BaiVietColors.vividMint, BaiVietColors.primaryBlue],
                                center: .center
                            ),
                            style: StrokeStyle(lineWidth: 16, lineCap: .round)
                        )
                        .rotationEffect(.degrees(-90))
                        .animation(BaiVietMotion.uiSpring, value: ratio)
                    VStack(spacing: 1) {
                        Text("\(rp.winRatePercent)%")
                            .font(BaiVietFonts.heading(size: 22))
                            .foregroundStyle(BaiVietColors.inkPrimary)
                        Text(s.rankReqWinRate)
                            .font(BaiVietFonts.body(size: 11))
                            .foregroundStyle(BaiVietColors.inkMuted)
                    }
                }
                .frame(width: 116, height: 116)

                VStack(alignment: .leading, spacing: 8) {
                    legendRow(color: BaiVietColors.vividMint, label: s.winsLabel, value: "\(rp.wins)")
                    legendRow(color: BaiVietColors.crimsonPop.opacity(0.7), label: s.lossesLabel, value: "\(losses)")
                    legendRow(color: BaiVietColors.primaryBlue, label: s.matchesLabel, value: "\(rp.totalMatches)")
                    legendRow(color: BaiVietColors.warmGold, label: s.rankReqWinStreak, value: "\(rp.winStreak)")
                }
                Spacer()
            }
        }
        .padding(16)
        .baiVietCard(cornerRadius: 20)
    }

    private func legendRow(color: Color, label: String, value: String) -> some View {
        HStack(spacing: 8) {
            Circle().fill(color).frame(width: 10, height: 10)
            Text(label)
                .font(BaiVietFonts.body(size: 13))
                .foregroundStyle(BaiVietColors.inkSecondary)
            Spacer()
            Text(value)
                .font(BaiVietFonts.mono(size: 13, weight: .bold))
                .foregroundStyle(BaiVietColors.inkPrimary)
        }
    }

    private func matchHistoryTableCard(s: AppStrings) -> some View {
        VStack(alignment: .leading, spacing: 10) {
            Text(s.personalMatchHistoryTitle)
                .font(BaiVietFonts.heading(size: 16))
                .foregroundStyle(BaiVietColors.inkPrimary)

            if session.matchLogs.isEmpty {
                Text(s.emptyMatches)
                    .font(BaiVietFonts.body(size: 13))
                    .foregroundStyle(BaiVietColors.inkMuted)
                    .padding(.vertical, 8)
            } else {
                VStack(spacing: 0) {
                    HStack {
                        Text(s.tableColTime).frame(width: 58, alignment: .leading)
                        Text(s.tableColGame).frame(width: 78, alignment: .leading)
                        Text(s.tableColCoPlayers).frame(maxWidth: .infinity, alignment: .leading)
                        Text(s.tableColResult).frame(width: 56, alignment: .trailing)
                    }
                    .font(BaiVietFonts.body(size: 11.5, weight: .bold))
                    .foregroundStyle(BaiVietColors.inkMuted)
                    .padding(.vertical, 8)
                    .padding(.horizontal, 10)
                    .background(BaiVietColors.surfaceSoft)

                    ForEach(session.matchLogs.prefix(25)) { log in
                        matchLogRow(log: log, s: s)
                        Divider()
                    }
                }
                .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
                .overlay(RoundedRectangle(cornerRadius: 12, style: .continuous).stroke(BaiVietColors.borderLight, lineWidth: 1))
            }
        }
        .padding(16)
        .baiVietCard(cornerRadius: 20)
    }

    private func matchLogRow(log: MatchLog, s: AppStrings) -> some View {
        let gt = VietnameseGameType.fromCode(log.gameType)
        let shortDate = formatShortDate(log.createdAt)
        return HStack(alignment: .top, spacing: 6) {
            Text(shortDate)
                .font(BaiVietFonts.mono(size: 11))
                .foregroundStyle(BaiVietColors.inkMuted)
                .frame(width: 58, alignment: .leading)

            Text(s.isVietnamese ? gt.titleVi : gt.titleEn)
                .font(BaiVietFonts.body(size: 12, weight: .semibold))
                .foregroundStyle(BaiVietColors.inkPrimary)
                .frame(width: 78, alignment: .leading)
                .lineLimit(2)

            VStack(alignment: .leading, spacing: 3) {
                if log.opponentNames.isEmpty {
                    Text("—")
                        .font(BaiVietFonts.body(size: 12))
                        .foregroundStyle(BaiVietColors.inkMuted)
                } else {
                    ForEach(Array(log.opponentNames.enumerated()), id: \.offset) { idx, oppName in
                        let oppUid = idx < log.opponentUids.count ? log.opponentUids[idx] : ""
                        let isBot = session.repository.isBotParticipant(uid: oppUid, name: oppName)
                        if isBot {
                            Text(oppName)
                                .font(BaiVietFonts.body(size: 12))
                                .foregroundStyle(BaiVietColors.inkSecondary)
                        } else {
                            Button {
                                inspectCoPlayer(uid: oppUid, name: oppName)
                            } label: {
                                Text(oppName)
                                    .font(BaiVietFonts.body(size: 12, weight: .semibold))
                                    .foregroundStyle(BaiVietColors.primaryBlue)
                                    .underline()
                            }
                            .buttonStyle(.plain)
                        }
                    }
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)

            VStack(alignment: .trailing, spacing: 2) {
                Text(log.won ? (s.isVietnamese ? "Thắng" : "Win") : (s.isVietnamese ? "Thua" : "Loss"))
                    .font(BaiVietFonts.body(size: 11.5, weight: .bold))
                    .foregroundStyle(log.won ? BaiVietColors.vividMint : BaiVietColors.crimsonPop)
                if log.pointsDelta > 0 {
                    Text("+\(log.pointsDelta)")
                        .font(BaiVietFonts.mono(size: 11, weight: .bold))
                        .foregroundStyle(BaiVietColors.primaryBlue)
                }
            }
            .frame(width: 56, alignment: .trailing)
        }
        .padding(.vertical, 9)
        .padding(.horizontal, 10)
    }

    private func missionsOverviewCard(s: AppStrings, account: UserAccount?, rp: RankProgress) -> some View {
        let today = session.repository.currentDateKey()
        let sameDay = account?.dailyMissionsDate == today
        let games = sameDay ? Int(account?.dailyGamesPlayed ?? 0) : 0
        let wins = sameDay ? Int(account?.dailyWins ?? 0) : 0
        let chats = sameDay ? Int(account?.dailyChatsSent ?? 0) : 0
        let claimedSet = sameDay ? Set(account?.claimedMissionIds ?? []) : Set<String>()

        let allDaily = GameCatalog.effectiveMissions(config: session.globalConfig)
        let incompleteDaily = allDaily.filter { !claimedSet.contains($0.id) }

        let allRankMissions = GameCatalog.rankUpMissions(config: session.globalConfig)
        let claimedRankSet = Set(account?.claimedRankMissionIds ?? [])
        let currentRankMission = allRankMissions.first { $0.toTier.id == rp.nextTier?.id && !claimedRankSet.contains($0.id) }
            ?? allRankMissions.first { !claimedRankSet.contains($0.id) }

        return VStack(alignment: .leading, spacing: 12) {
            Text(s.incompleteMissionsSectionTitle)
                .font(BaiVietFonts.heading(size: 16))
                .foregroundStyle(BaiVietColors.inkPrimary)

            if let rMission = currentRankMission {
                VStack(alignment: .leading, spacing: 6) {
                    Text(s.currentRankUpMissionTitle)
                        .font(BaiVietFonts.body(size: 12, weight: .bold))
                        .foregroundStyle(BaiVietColors.primaryBlue)
                    Text(s.isVietnamese ? rMission.titleVi() : rMission.titleEn())
                        .font(BaiVietFonts.body(size: 14, weight: .bold))
                    Text(s.isVietnamese ? rMission.descVi() : rMission.descEn())
                        .font(BaiVietFonts.body(size: 12))
                        .foregroundStyle(BaiVietColors.inkSecondary)
                }
                .padding(12)
                .frame(maxWidth: .infinity, alignment: .leading)
                .background(BaiVietColors.primaryBlue.opacity(0.08), in: RoundedRectangle(cornerRadius: 14))
            }

            if incompleteDaily.isEmpty {
                Text(s.noIncompleteMissionsHint)
                    .font(BaiVietFonts.body(size: 13))
                    .foregroundStyle(BaiVietColors.vividMint)
            } else {
                ForEach(incompleteDaily) { m in
                    let cur: Int = m.metric == "wins" ? wins : (m.metric == "chats" ? chats : games)
                    let done = cur >= m.target
                    HStack {
                        VStack(alignment: .leading, spacing: 3) {
                            Text(s.isVietnamese ? m.titleVi : m.titleEn)
                                .font(BaiVietFonts.body(size: 13.5, weight: .semibold))
                            Text("\(min(cur, m.target))/\(m.target) • +\(m.rewardPoints) pts")
                                .font(BaiVietFonts.mono(size: 11.5))
                                .foregroundStyle(BaiVietColors.inkSecondary)
                        }
                        Spacer()
                        if done {
                            Button {
                                session.claimDailyMission(m)
                            } label: {
                                Text(s.claim)
                                    .font(BaiVietFonts.body(size: 12, weight: .bold))
                                    .foregroundStyle(.white)
                                    .padding(.horizontal, 12)
                                    .padding(.vertical, 7)
                                    .background(BaiVietColors.vividMint, in: Capsule())
                            }
                        }
                    }
                    .padding(10)
                    .background(BaiVietColors.surfaceSoft, in: RoundedRectangle(cornerRadius: 12))
                }
            }
        }
        .padding(16)
        .baiVietCard(cornerRadius: 20)
    }

    private func inspectCoPlayer(uid: String, name: String) {
        inspectedFallbackUid = uid
        inspectedFallbackName = name
        inspectedProfile = nil
        isLoadingCoPlayer = true
        showCoPlayerSheet = true
        Task {
            let loaded = await session.repository.getPublicProfile(userId: uid)
            inspectedProfile = loaded
            isLoadingCoPlayer = false
        }
    }

    private func formatShortDate(_ date: Date?) -> String {
        guard let date else { return "--/--" }
        let fmt = DateFormatter()
        fmt.dateFormat = "dd/MM HH:mm"
        return fmt.string(from: date)
    }
}

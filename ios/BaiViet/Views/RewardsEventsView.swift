import BaiVietCore
import SwiftUI

public struct RewardsEventsView: View {
    @ObservedObject public var session: AppSessionViewModel
    @State private var subTab: Int = 0

    public init(session: AppSessionViewModel) {
        self.session = session
    }

    public var body: some View {
        let s = session.strings
        VStack(spacing: 12) {
            FluidSegmentedControl(
                options: [
                    (0, s.missionsAndEventsTab),
                    (1, s.missionHistoryTab),
                ],
                selection: $subTab
            )
            .padding(.horizontal, 16)
            .padding(.top, 10)

            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    if subTab == 0 {
                        todayAndEventsContent(s: s)
                    } else {
                        missionHistoryContent(s: s)
                    }
                }
                .frame(maxWidth: 660)
                .padding(.horizontal, 16)
                .padding(.bottom, 96)
                .frame(maxWidth: .infinity)
            }
        }
        .background(BaiVietColors.canvas.ignoresSafeArea())
    }

    private func todayAndEventsContent(s: AppStrings) -> some View {
        let account = session.userAccount
        let profile = session.myProfile
        let today = session.repository.currentDateKey()
        let sameDay = account?.dailyMissionsDate == today
        let games = sameDay ? Int(account?.dailyGamesPlayed ?? 0) : 0
        let wins = sameDay ? Int(account?.dailyWins ?? 0) : 0
        let chats = sameDay ? Int(account?.dailyChatsSent ?? 0) : 0
        let claimedDaily = sameDay ? Set(account?.claimedMissionIds ?? []) : Set<String>()
        let claimedEvents = Set(account?.claimedEventIds ?? [])
        let checkedInToday = account?.lastDailyClaimDate == today

        let allMissions = GameCatalog.effectiveMissions(config: session.globalConfig)
        let activeDaily = allMissions.filter { !claimedDaily.contains($0.id) }

        let currentRankIdx = GameCatalog.rankIndexFor(
            points: profile?.points ?? 100,
            wins: profile?.wins ?? 0,
            totalMatches: profile?.totalMatches ?? 0,
            winStreak: profile?.winStreak ?? 0,
            config: session.globalConfig
        )
        let highestRankIdx = max(Int(account?.trackedRankIdx ?? 0), currentRankIdx)
        let claimedRankSet = Set(account?.claimedRankMissionIds ?? [])
        let rankQuests = GameCatalog.rankUpMissions(config: session.globalConfig)

        return VStack(alignment: .leading, spacing: 16) {
            // Daily Check-in Card
            HStack(spacing: 12) {
                Image(systemName: checkedInToday ? "checkmark.seal.fill" : "calendar.badge.plus")
                    .font(.system(size: 28))
                    .foregroundStyle(checkedInToday ? BaiVietColors.vividMint : BaiVietColors.primaryBlue)
                VStack(alignment: .leading, spacing: 3) {
                    Text(s.dailyCheckIn)
                        .font(BaiVietFonts.heading(size: 16))
                    Text(s.dailyCheckInDesc)
                        .font(BaiVietFonts.body(size: 12.5))
                        .foregroundStyle(BaiVietColors.inkSecondary)
                }
                Spacer()
                Button {
                    session.claimDailyCheckIn()
                } label: {
                    Text(checkedInToday ? s.claimed : s.claim)
                        .font(BaiVietFonts.body(size: 12.5, weight: .bold))
                        .foregroundStyle(.white)
                        .padding(.horizontal, 14)
                        .padding(.vertical, 9)
                        .background(checkedInToday ? BaiVietColors.inkMuted : BaiVietColors.primaryBlue, in: Capsule())
                }
                .disabled(checkedInToday)
                .buttonStyle(PressScaleButtonStyle())
            }
            .padding(16)
            .baiVietCard(cornerRadius: 18)

            // Daily Missions
            HStack {
                Text(s.dailyMissions)
                    .font(BaiVietFonts.heading(size: 16))
                Spacer()
                Text(s.dailyResetHint)
                    .font(BaiVietFonts.body(size: 11.5, weight: .semibold))
                    .foregroundStyle(BaiVietColors.inkMuted)
            }

            if activeDaily.isEmpty {
                Text(s.allDailyMissionsClaimed)
                    .font(BaiVietFonts.body(size: 13.5))
                    .foregroundStyle(BaiVietColors.vividMint)
                    .padding(14)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .baiVietCard(cornerRadius: 16)
            } else {
                ForEach(activeDaily) { m in
                    let cur = m.metric == "wins" ? wins : (m.metric == "chats" ? chats : games)
                    let ready = cur >= m.target
                    VStack(alignment: .leading, spacing: 8) {
                        HStack {
                            VStack(alignment: .leading, spacing: 2) {
                                Text(s.isVietnamese ? m.titleVi : m.titleEn)
                                    .font(BaiVietFonts.heading(size: 14.5))
                                Text(s.isVietnamese ? m.resolvedDescVi() : m.resolvedDescEn())
                                    .font(BaiVietFonts.body(size: 12))
                                    .foregroundStyle(BaiVietColors.inkSecondary)
                            }
                            Spacer()
                            Button {
                                session.claimDailyMission(m)
                            } label: {
                                Text(ready ? "+\(m.rewardPoints) pts" : "\(min(cur, m.target))/\(m.target)")
                                    .font(BaiVietFonts.mono(size: 12, weight: .bold))
                                    .foregroundStyle(ready ? .white : BaiVietColors.primaryBlue)
                                    .padding(.horizontal, 12)
                                    .padding(.vertical, 7)
                                    .background(ready ? BaiVietColors.vividMint : BaiVietColors.primaryBlue.opacity(0.10), in: Capsule())
                            }
                            .disabled(!ready)
                        }
                        ProgressView(value: Double(min(cur, m.target)), total: Double(max(m.target, 1)))
                            .tint(ready ? BaiVietColors.vividMint : BaiVietColors.primaryBlue)
                    }
                    .padding(14)
                    .baiVietCard(cornerRadius: 16)
                }
            }

            // Seasonal Holiday Events
            Text(s.holidayEvents)
                .font(BaiVietFonts.heading(size: 16))
            ForEach(GameCatalog.currentHolidayEvents()) { ev in
                let claimed = claimedEvents.contains(ev.id)
                HStack(spacing: 12) {
                    VStack(alignment: .leading, spacing: 4) {
                        Text(s.isVietnamese ? ev.titleVi : ev.titleEn)
                            .font(BaiVietFonts.heading(size: 14.5))
                        Text(s.isVietnamese ? ev.descVi : ev.descEn)
                            .font(BaiVietFonts.body(size: 12))
                            .foregroundStyle(BaiVietColors.inkSecondary)
                        Text(s.isVietnamese ? ev.dateLabelVi : ev.dateLabelEn)
                            .font(BaiVietFonts.body(size: 11, weight: .semibold))
                            .foregroundStyle(BaiVietColors.sunAmber)
                    }
                    Spacer()
                    Button {
                        session.claimHolidayEvent(ev)
                    } label: {
                        Text(claimed ? s.claimed : "+\(ev.rewardPoints)")
                            .font(BaiVietFonts.mono(size: 12, weight: .bold))
                            .foregroundStyle(.white)
                            .padding(.horizontal, 12)
                            .padding(.vertical, 8)
                            .background(claimed ? BaiVietColors.inkMuted : BaiVietColors.sunAmber, in: Capsule())
                    }
                    .disabled(claimed)
                }
                .padding(14)
                .baiVietCard(cornerRadius: 16)
            }

            // Rank Promotion Quests
            Text(s.rankPromotionMissions)
                .font(BaiVietFonts.heading(size: 16))
            ForEach(rankQuests) { rq in
                let isClaimed = claimedRankSet.contains(rq.id)
                let qualified = highestRankIdx >= rq.targetIdx
                HStack(spacing: 12) {
                    Text(rq.toTier.badge)
                        .font(.system(size: 26))
                    VStack(alignment: .leading, spacing: 3) {
                        HStack(spacing: 6) {
                            Text(s.isVietnamese ? rq.titleVi() : rq.titleEn())
                                .font(BaiVietFonts.heading(size: 13.5))
                            Text(rq.isMajor ? s.majorRankUpBadge : s.minorRankUpBadge)
                                .font(BaiVietFonts.body(size: 10, weight: .bold))
                                .foregroundStyle(rq.isMajor ? BaiVietColors.crimsonPop : BaiVietColors.primaryBlue)
                                .padding(.horizontal, 6)
                                .padding(.vertical, 2)
                                .background((rq.isMajor ? BaiVietColors.crimsonPop : BaiVietColors.primaryBlue).opacity(0.10), in: Capsule())
                        }
                        Text(s.isVietnamese ? rq.descVi() : rq.descEn())
                            .font(BaiVietFonts.body(size: 11.5))
                            .foregroundStyle(BaiVietColors.inkSecondary)
                    }
                    Spacer()
                    Button {
                        session.claimRankUpMission(rq)
                    } label: {
                        Text(isClaimed ? s.claimed : "+\(rq.rewardPoints)")
                            .font(BaiVietFonts.mono(size: 12, weight: .bold))
                            .foregroundStyle(.white)
                            .padding(.horizontal, 12)
                            .padding(.vertical, 8)
                            .background(isClaimed ? BaiVietColors.inkMuted : (qualified ? BaiVietColors.vividMint : BaiVietColors.borderLight), in: Capsule())
                    }
                    .disabled(isClaimed || !qualified)
                }
                .padding(13)
                .baiVietCard(cornerRadius: 16)
            }
        }
    }

    private func missionHistoryContent(s: AppStrings) -> some View {
        let logs = session.missionLogs
        let uniqueDays = Set(logs.map(\.dateKey)).count
        return VStack(alignment: .leading, spacing: 12) {
            HStack(spacing: 12) {
                VStack(alignment: .leading, spacing: 2) {
                    Text(s.missionsCompletedLabel)
                        .font(BaiVietFonts.body(size: 12))
                        .foregroundStyle(BaiVietColors.inkMuted)
                    Text("\(logs.count)")
                        .font(BaiVietFonts.heading(size: 20))
                        .foregroundStyle(BaiVietColors.primaryBlue)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(14)
                .baiVietCard(cornerRadius: 16)

                VStack(alignment: .leading, spacing: 2) {
                    Text(s.activeDaysLabel)
                        .font(BaiVietFonts.body(size: 12))
                        .foregroundStyle(BaiVietColors.inkMuted)
                    Text("\(uniqueDays)")
                        .font(BaiVietFonts.heading(size: 20))
                        .foregroundStyle(BaiVietColors.vividMint)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(14)
                .baiVietCard(cornerRadius: 16)
            }

            if logs.isEmpty {
                Text(s.emptyMissionHistory)
                    .font(BaiVietFonts.body(size: 13.5))
                    .foregroundStyle(BaiVietColors.inkMuted)
                    .frame(maxWidth: .infinity)
                    .padding(24)
                    .baiVietCard(cornerRadius: 16)
            } else {
                ForEach(logs) { log in
                    HStack {
                        VStack(alignment: .leading, spacing: 3) {
                            Text(s.isVietnamese ? log.titleVi : log.titleEn)
                                .font(BaiVietFonts.body(size: 14, weight: .semibold))
                            Text("\(log.dateKey) • \(log.progress)/\(log.target)")
                                .font(BaiVietFonts.mono(size: 11.5))
                                .foregroundStyle(BaiVietColors.inkMuted)
                        }
                        Spacer()
                        Text(log.claimed ? "+\(log.rewardPoints) pts" : s.unclaimedExpiredLabel)
                            .font(BaiVietFonts.mono(size: 12, weight: .bold))
                            .foregroundStyle(log.claimed ? BaiVietColors.vividMint : BaiVietColors.crimsonPop)
                    }
                    .padding(13)
                    .baiVietCard(cornerRadius: 14)
                }
            }
        }
    }
}

import BaiVietCore
import SwiftUI

public struct NotificationsView: View {
    @ObservedObject public var session: AppSessionViewModel

    @State private var filterIdx: Int = 0
    @State private var missingRoomIds: Set<String> = []

    public init(session: AppSessionViewModel) {
        self.session = session
    }

    public var body: some View {
        let s = session.strings
        let friendInvites = session.incomingPendingFriendRequests
        let roomInvites = session.incomingPendingRoomInvites
        let customMissions = session.globalConfig.parsedCustomMissions()
        let activeEvents = GameCatalog.currentHolidayEvents()

        VStack(spacing: 12) {
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 8) {
                    filterChip(index: 0, title: s.notifFilterAll)
                    filterChip(index: 1, title: s.notifFilterRoomInvites)
                    filterChip(index: 2, title: s.notifFilterFriendInvites)
                    filterChip(index: 3, title: s.notifFilterGameNews)
                }
                .padding(.horizontal, 16)
            }
            .padding(.top, 8)

            ScrollView {
                VStack(alignment: .leading, spacing: 12) {
                    if filterIdx == 0 || filterIdx == 1 {
                        ForEach(roomInvites) { inv in
                            let isMissing = missingRoomIds.contains(inv.roomId) ||
                                !session.combinedRooms.contains(where: { $0.id == inv.roomId })
                            roomInviteCard(inv: inv, isDeleted: isMissing, s: s)
                        }
                    }

                    if filterIdx == 0 || filterIdx == 2 {
                        ForEach(friendInvites) { req in
                            friendInviteCard(req: req, s: s)
                        }
                    }

                    if filterIdx == 0 || filterIdx == 3 {
                        newsSection(s: s, customMissions: customMissions, events: activeEvents)
                    }

                    if filterIdx == 1 && roomInvites.isEmpty {
                        emptyBox(s.notifEmptyAll)
                    } else if filterIdx == 2 && friendInvites.isEmpty {
                        emptyBox(s.notifEmptyAll)
                    }
                }
                .frame(maxWidth: 660)
                .padding(16)
                .frame(maxWidth: .infinity)
            }
        }
        .background(BaiVietColors.canvas.ignoresSafeArea())
        .navigationTitle(s.notificationsTitle)
        .navigationBarTitleDisplayMode(.inline)
    }

    private func filterChip(index: Int, title: String) -> some View {
        let active = filterIdx == index
        return Button {
            filterIdx = index
        } label: {
            Text(title)
                .font(BaiVietFonts.body(size: 13, weight: active ? .bold : .medium))
                .foregroundStyle(active ? .white : BaiVietColors.inkSecondary)
                .padding(.horizontal, 14)
                .padding(.vertical, 8)
                .background(active ? BaiVietColors.primaryBlue : BaiVietColors.cardWhite, in: Capsule())
                .overlay(Capsule().stroke(BaiVietColors.borderLight, lineWidth: active ? 0 : 1))
        }
        .buttonStyle(PressScaleButtonStyle())
    }

    private func roomInviteCard(inv: RoomInviteRecord, isDeleted: Bool, s: AppStrings) -> some View {
        let gt = VietnameseGameType.fromCode(inv.gameType)
        return VStack(alignment: .leading, spacing: 10) {
            HStack(spacing: 12) {
                PlayerAvatarBadge(avatarId: inv.fromAvatarId, size: 44)
                VStack(alignment: .leading, spacing: 2) {
                    Text("\(inv.fromName) \(s.notifRoomInviteDesc)")
                        .font(BaiVietFonts.body(size: 14, weight: .bold))
                        .foregroundStyle(BaiVietColors.inkPrimary)
                    Text("\(inv.roomName) (\(inv.roomId)) • \(s.isVietnamese ? gt.titleVi : gt.titleEn)")
                        .font(BaiVietFonts.body(size: 12.5))
                        .foregroundStyle(BaiVietColors.inkSecondary)
                }
                Spacer()
                if isDeleted {
                    Text(s.notifRoomDeletedBadge)
                        .font(BaiVietFonts.body(size: 11, weight: .bold))
                        .foregroundStyle(BaiVietColors.inkMuted)
                        .padding(.horizontal, 8)
                        .padding(.vertical, 4)
                        .background(BaiVietColors.surfaceSoft, in: Capsule())
                }
            }

            HStack(spacing: 10) {
                Button {
                    session.declineRoomInvite(inv)
                } label: {
                    Text(s.declineBtn)
                        .font(BaiVietFonts.body(size: 13, weight: .semibold))
                        .foregroundStyle(BaiVietColors.inkSecondary)
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 9)
                        .background(BaiVietColors.surfaceSoft, in: RoundedRectangle(cornerRadius: 11))
                }
                Button {
                    if isDeleted {
                        missingRoomIds.insert(inv.roomId)
                        session.showToast(s.notifRoomDeletedMessage)
                    } else {
                        session.acceptRoomInvite(inv)
                    }
                } label: {
                    Text(s.confirmBtn)
                        .font(BaiVietFonts.body(size: 13, weight: .bold))
                        .foregroundStyle(.white)
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 9)
                        .background(isDeleted ? BaiVietColors.inkMuted : BaiVietColors.primaryBlue, in: RoundedRectangle(cornerRadius: 11))
                }
            }
        }
        .opacity(isDeleted ? 0.65 : 1.0)
        .padding(14)
        .baiVietCard(cornerRadius: 16)
    }

    private func friendInviteCard(req: FriendRequestRecord, s: AppStrings) -> some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack(spacing: 12) {
                PlayerAvatarBadge(avatarId: req.fromAvatarId, size: 44)
                VStack(alignment: .leading, spacing: 2) {
                    Text(req.fromName)
                        .font(BaiVietFonts.heading(size: 15))
                        .foregroundStyle(BaiVietColors.inkPrimary)
                    Text(s.notifFriendInviteDesc)
                        .font(BaiVietFonts.body(size: 12.5))
                        .foregroundStyle(BaiVietColors.inkSecondary)
                }
                Spacer()
            }

            HStack(spacing: 10) {
                Button {
                    session.respondToFriendRequest(req, accept: false)
                } label: {
                    Text(s.declineBtn)
                        .font(BaiVietFonts.body(size: 13, weight: .semibold))
                        .foregroundStyle(BaiVietColors.inkSecondary)
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 9)
                        .background(BaiVietColors.surfaceSoft, in: RoundedRectangle(cornerRadius: 11))
                }
                Button {
                    session.respondToFriendRequest(req, accept: true)
                } label: {
                    Text(s.confirmBtn)
                        .font(BaiVietFonts.body(size: 13, weight: .bold))
                        .foregroundStyle(.white)
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 9)
                        .background(BaiVietColors.vividMint, in: RoundedRectangle(cornerRadius: 11))
                }
            }
        }
        .padding(14)
        .baiVietCard(cornerRadius: 16)
    }

    private func newsSection(s: AppStrings, customMissions: [DailyMissionDef], events: [HolidayEventDef]) -> some View {
        VStack(alignment: .leading, spacing: 10) {
            VStack(alignment: .leading, spacing: 4) {
                Text(s.gameNewsRankHeader)
                    .font(BaiVietFonts.body(size: 13, weight: .bold))
                    .foregroundStyle(BaiVietColors.primaryBlue)
                Text("\(s.adminMinWinRateHint): \(session.globalConfig.minWinRatePercent)% • \(s.adminMinWinStreakHint): \(session.globalConfig.minWinStreak)")
                    .font(BaiVietFonts.body(size: 12.5))
                    .foregroundStyle(BaiVietColors.inkSecondary)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(14)
            .baiVietCard(cornerRadius: 16)

            ForEach(customMissions) { m in
                VStack(alignment: .leading, spacing: 4) {
                    Text(s.gameNewsMissionHeader)
                        .font(BaiVietFonts.body(size: 12, weight: .bold))
                        .foregroundStyle(BaiVietColors.vividMint)
                    Text(s.isVietnamese ? m.titleVi : m.titleEn)
                        .font(BaiVietFonts.body(size: 14, weight: .semibold))
                    Text("+\(m.rewardPoints) pts")
                        .font(BaiVietFonts.mono(size: 12))
                        .foregroundStyle(BaiVietColors.inkSecondary)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(14)
                .baiVietCard(cornerRadius: 16)
            }

            ForEach(events) { ev in
                VStack(alignment: .leading, spacing: 4) {
                    Text(s.gameNewsEventHeader)
                        .font(BaiVietFonts.body(size: 12, weight: .bold))
                        .foregroundStyle(BaiVietColors.sunAmber)
                    Text(s.isVietnamese ? ev.titleVi : ev.titleEn)
                        .font(BaiVietFonts.body(size: 14, weight: .semibold))
                    Text(s.isVietnamese ? ev.descVi : ev.descEn)
                        .font(BaiVietFonts.body(size: 12.5))
                        .foregroundStyle(BaiVietColors.inkSecondary)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(14)
                .baiVietCard(cornerRadius: 16)
            }
        }
    }

    private func emptyBox(_ text: String) -> some View {
        Text(text)
            .font(BaiVietFonts.body(size: 13.5))
            .foregroundStyle(BaiVietColors.inkMuted)
            .frame(maxWidth: .infinity)
            .padding(24)
            .baiVietCard(cornerRadius: 16)
    }
}

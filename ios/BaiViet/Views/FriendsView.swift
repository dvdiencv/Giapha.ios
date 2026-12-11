import BaiVietCore
import SwiftUI

public struct FriendsView: View {
    @ObservedObject public var session: AppSessionViewModel

    @State private var subTab: Int = 0
    @State private var searchQuery: String = ""

    public init(session: AppSessionViewModel) {
        self.session = session
    }

    public var body: some View {
        let s = session.strings
        let uid = session.currentUid ?? ""
        let incoming = session.friendRequests.filter { $0.status == "pending" && $0.toUid == uid }
        let outgoing = session.friendRequests.filter { $0.status == "pending" && $0.fromUid == uid }
        let accepted = session.friendRequests.filter { $0.status == "accepted" }

        let acceptedPartnerUids = Set(accepted.map { $0.partnerUid(myUid: uid) })
        let outgoingMap = Dictionary(uniqueKeysWithValues: outgoing.map { ($0.partnerUid(myUid: uid), $0) })
        let incomingMap = Dictionary(uniqueKeysWithValues: incoming.map { ($0.partnerUid(myUid: uid), $0) })

        VStack(spacing: 12) {
            FluidSegmentedControl(
                options: [
                    (0, s.friendsListTab),
                    (1, s.findFriendsTab),
                ],
                selection: $subTab
            )
            .padding(.horizontal, 16)
            .padding(.top, 10)

            if subTab == 0 {
                friendsListContent(s: s, uid: uid, incoming: incoming, accepted: accepted)
            } else {
                findFriendsContent(
                    s: s,
                    uid: uid,
                    acceptedUids: acceptedPartnerUids,
                    outgoingMap: outgoingMap,
                    incomingMap: incomingMap
                )
            }
        }
        .background(BaiVietColors.canvas.ignoresSafeArea())
    }

    private func friendsListContent(
        s: AppStrings,
        uid: String,
        incoming: [FriendRequestRecord],
        accepted: [FriendRequestRecord]
    ) -> some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                if !incoming.isEmpty {
                    Text(s.friendRequestsSection)
                        .font(BaiVietFonts.heading(size: 15))
                        .foregroundStyle(BaiVietColors.inkPrimary)
                    ForEach(incoming) { req in
                        HStack(spacing: 12) {
                            PlayerAvatarBadge(avatarId: req.fromAvatarId, size: 46)
                            VStack(alignment: .leading, spacing: 2) {
                                Text(req.fromName)
                                    .font(BaiVietFonts.heading(size: 15))
                                Text(PublicProfile.playerCodeFor(req.fromUid))
                                    .font(BaiVietFonts.mono(size: 11.5))
                                    .foregroundStyle(BaiVietColors.inkMuted)
                            }
                            Spacer()
                            Button {
                                session.respondToFriendRequest(req, accept: false)
                            } label: {
                                Text(s.declineBtn)
                                    .font(BaiVietFonts.body(size: 12, weight: .semibold))
                                    .foregroundStyle(BaiVietColors.inkSecondary)
                                    .padding(.horizontal, 10)
                                    .padding(.vertical, 8)
                                    .background(BaiVietColors.surfaceSoft, in: Capsule())
                            }
                            Button {
                                session.respondToFriendRequest(req, accept: true)
                            } label: {
                                Text(s.confirmBtn)
                                    .font(BaiVietFonts.body(size: 12, weight: .bold))
                                    .foregroundStyle(.white)
                                    .padding(.horizontal, 12)
                                    .padding(.vertical, 8)
                                    .background(BaiVietColors.vividMint, in: Capsule())
                            }
                        }
                        .padding(13)
                        .baiVietCard(cornerRadius: 16)
                    }
                }

                Text(s.confirmedFriendsSection)
                    .font(BaiVietFonts.heading(size: 15))
                    .foregroundStyle(BaiVietColors.inkPrimary)

                if accepted.isEmpty {
                    Text(s.emptyFriendsHint)
                        .font(BaiVietFonts.body(size: 13.5))
                        .foregroundStyle(BaiVietColors.inkMuted)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .padding(16)
                        .baiVietCard(cornerRadius: 16)
                } else {
                    ForEach(accepted) { rec in
                        let partnerUid = rec.partnerUid(myUid: uid)
                        let partnerName = rec.partnerName(myUid: uid)
                        let titleDef = GameCatalog.titleById(rec.partnerTitleId(myUid: uid))
                        HStack(spacing: 12) {
                            PlayerAvatarBadge(avatarId: rec.partnerAvatarId(myUid: uid), size: 48)
                            VStack(alignment: .leading, spacing: 3) {
                                Text(partnerName)
                                    .font(BaiVietFonts.heading(size: 15))
                                    .foregroundStyle(BaiVietColors.inkPrimary)
                                HStack(spacing: 6) {
                                    Text("\(titleDef.badge) \(s.isVietnamese ? titleDef.nameVi : titleDef.nameEn)")
                                        .font(BaiVietFonts.body(size: 12))
                                        .foregroundStyle(BaiVietColors.inkSecondary)
                                    Text("• \(PublicProfile.playerCodeFor(partnerUid))")
                                        .font(BaiVietFonts.mono(size: 11))
                                        .foregroundStyle(BaiVietColors.inkMuted)
                                }
                            }
                            Spacer()
                            Button(role: .destructive) {
                                session.removeFriendOrCancel(rec.id)
                            } label: {
                                Text(s.unfriendBtn)
                                    .font(BaiVietFonts.body(size: 12, weight: .semibold))
                                    .foregroundStyle(BaiVietColors.crimsonPop)
                                    .padding(.horizontal, 10)
                                    .padding(.vertical, 7)
                                    .background(BaiVietColors.crimsonPop.opacity(0.10), in: Capsule())
                            }
                        }
                        .padding(13)
                        .baiVietCard(cornerRadius: 16)
                    }
                }
            }
            .frame(maxWidth: 660)
            .padding(.horizontal, 16)
            .padding(.bottom, 96)
            .frame(maxWidth: .infinity)
        }
    }

    private func findFriendsContent(
        s: AppStrings,
        uid: String,
        acceptedUids: Set<String>,
        outgoingMap: [String: FriendRequestRecord],
        incomingMap: [String: FriendRequestRecord]
    ) -> some View {
        let q = searchQuery.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        let oppUids = Set(session.opponents.map(\.opponentUid))
        let lbMap = Dictionary(uniqueKeysWithValues: session.leaderboard.map { ($0.userId, $0) })

        let recentProfiles: [PublicProfile] = session.opponents.compactMap { opp in
            guard opp.opponentUid != uid else { return nil }
            return lbMap[opp.opponentUid] ?? PublicProfile(
                id: opp.opponentUid,
                userId: opp.opponentUid,
                displayName: opp.displayName,
                avatarId: opp.avatarId,
                titleId: opp.titleId
            )
        }
        let otherProfiles = session.leaderboard.filter { $0.userId != uid && !oppUids.contains($0.userId) }

        func matchesQuery(_ p: PublicProfile) -> Bool {
            if q.isEmpty { return true }
            return p.displayName.lowercased().contains(q) || p.playerCode().lowercased().contains(q)
        }

        let filteredRecent = recentProfiles.filter(matchesQuery)
        let filteredOther = otherProfiles.filter(matchesQuery)

        return VStack(spacing: 10) {
            HStack(spacing: 8) {
                Image(systemName: "magnifyingglass")
                    .foregroundStyle(BaiVietColors.inkMuted)
                TextField(s.findFriendHint, text: $searchQuery)
                    .autocorrectionDisabled()
                    .textInputAutocapitalization(.never)
                if !searchQuery.isEmpty {
                    Button { searchQuery = "" } label: {
                        Image(systemName: "xmark.circle.fill")
                            .foregroundStyle(BaiVietColors.inkMuted)
                    }
                }
            }
            .padding(.horizontal, 14)
            .padding(.vertical, 11)
            .background(BaiVietColors.cardWhite, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
            .overlay(RoundedRectangle(cornerRadius: 14, style: .continuous).stroke(BaiVietColors.borderLight, lineWidth: 1))
            .padding(.horizontal, 16)

            ScrollView {
                VStack(alignment: .leading, spacing: 12) {
                    if !filteredRecent.isEmpty {
                        Text(s.recentOpponentsSection)
                            .font(BaiVietFonts.heading(size: 14.5))
                        ForEach(filteredRecent) { p in
                            playerCandidateCard(
                                profile: p,
                                s: s,
                                isFriend: acceptedUids.contains(p.userId),
                                outgoing: outgoingMap[p.userId],
                                incoming: incomingMap[p.userId]
                            )
                        }
                    }

                    if !filteredOther.isEmpty {
                        Text(s.otherPlayersSection)
                            .font(BaiVietFonts.heading(size: 14.5))
                        ForEach(filteredOther) { p in
                            playerCandidateCard(
                                profile: p,
                                s: s,
                                isFriend: acceptedUids.contains(p.userId),
                                outgoing: outgoingMap[p.userId],
                                incoming: incomingMap[p.userId]
                            )
                        }
                    }

                    if filteredRecent.isEmpty && filteredOther.isEmpty {
                        Text(s.emptyFindFriendsHint)
                            .font(BaiVietFonts.body(size: 13.5))
                            .foregroundStyle(BaiVietColors.inkMuted)
                            .frame(maxWidth: .infinity)
                            .padding(24)
                            .baiVietCard(cornerRadius: 16)
                    }
                }
                .frame(maxWidth: 660)
                .padding(.horizontal, 16)
                .padding(.bottom, 96)
                .frame(maxWidth: .infinity)
            }
        }
    }

    private func playerCandidateCard(
        profile: PublicProfile,
        s: AppStrings,
        isFriend: Bool,
        outgoing: FriendRequestRecord?,
        incoming: FriendRequestRecord?
    ) -> some View {
        let rp = GameCatalog.rankProgressFor(
            points: profile.points,
            wins: profile.wins,
            totalMatches: profile.totalMatches,
            winStreak: profile.winStreak,
            config: session.globalConfig
        )

        return HStack(spacing: 12) {
            PlayerAvatarBadge(avatarId: profile.avatarId, frameId: profile.frameId, size: 46)
            VStack(alignment: .leading, spacing: 2) {
                Text(profile.displayName.isEmpty ? "Người chơi" : profile.displayName)
                    .font(BaiVietFonts.heading(size: 14.5))
                HStack(spacing: 6) {
                    Text("\(rp.currentTier.badge) \(s.isVietnamese ? rp.currentTier.nameVi : rp.currentTier.nameEn)")
                        .font(BaiVietFonts.body(size: 11.5, weight: .semibold))
                        .foregroundStyle(Color(hex: rp.currentTier.colorHex))
                    Text("• \(profile.playerCode())")
                        .font(BaiVietFonts.mono(size: 11))
                        .foregroundStyle(BaiVietColors.inkMuted)
                }
            }
            Spacer()

            if isFriend {
                Text(s.friendBadge)
                    .font(BaiVietFonts.body(size: 12, weight: .bold))
                    .foregroundStyle(BaiVietColors.vividMint)
            } else if let outgoing {
                Button {
                    session.removeFriendOrCancel(outgoing.id)
                } label: {
                    Text(s.cancelInviteBtn)
                        .font(BaiVietFonts.body(size: 12, weight: .semibold))
                        .foregroundStyle(BaiVietColors.warmGold)
                        .padding(.horizontal, 10)
                        .padding(.vertical, 7)
                        .background(BaiVietColors.warmGold.opacity(0.14), in: Capsule())
                }
            } else if let incoming {
                Button {
                    session.respondToFriendRequest(incoming, accept: true)
                } label: {
                    Text(s.confirmBtn)
                        .font(BaiVietFonts.body(size: 12, weight: .bold))
                        .foregroundStyle(.white)
                        .padding(.horizontal, 12)
                        .padding(.vertical, 7)
                        .background(BaiVietColors.vividMint, in: Capsule())
                }
            } else {
                Button {
                    session.sendFriendRequest(to: profile)
                } label: {
                    Text(s.addFriendBtn)
                        .font(BaiVietFonts.body(size: 12, weight: .bold))
                        .foregroundStyle(.white)
                        .padding(.horizontal, 12)
                        .padding(.vertical, 7)
                        .background(BaiVietColors.primaryBlue, in: Capsule())
                }
                .buttonStyle(PressScaleButtonStyle())
            }
        }
        .padding(13)
        .baiVietCard(cornerRadius: 16)
    }
}

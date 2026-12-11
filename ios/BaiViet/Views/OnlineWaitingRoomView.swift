import BaiVietCore
import SwiftUI
import UIKit

public struct OnlineWaitingRoomView: View {
    @ObservedObject public var session: AppSessionViewModel

    @State private var chatInput: String = ""
    @State private var showInviteSheet: Bool = false

    public init(session: AppSessionViewModel) {
        self.session = session
    }

    public var body: some View {
        let s = session.strings
        guard let room = session.activeRoom else {
            return AnyView(ProgressView().frame(maxWidth: .infinity, maxHeight: .infinity))
        }
        let uid = session.currentUid ?? ""
        let isHost = room.hostUid == uid
        let seats = room.parsedSeats()
        let gt = VietnameseGameType.fromCode(room.gameType)

        return AnyView(
            VStack(spacing: 12) {
                // Room Info Card
                VStack(alignment: .leading, spacing: 8) {
                    HStack {
                        VStack(alignment: .leading, spacing: 2) {
                            Text(room.roomName.isEmpty ? (s.isVietnamese ? gt.titleVi : gt.titleEn) : room.roomName)
                                .font(BaiVietFonts.heading(size: 18))
                            HStack(spacing: 8) {
                                Text("\(s.roomCodeLabel): \(room.id)")
                                    .font(BaiVietFonts.mono(size: 13, weight: .bold))
                                    .foregroundStyle(BaiVietColors.primaryBlue)
                                if room.betPoints > 0 {
                                    Text("• \(s.betPointsLabel) \(room.betPoints) pts")
                                        .font(BaiVietFonts.body(size: 12.5, weight: .bold))
                                        .foregroundStyle(BaiVietColors.sunAmber)
                                }
                            }
                        }
                        Spacer()
                        Button {
                            UIPasteboard.general.string = room.id
                            session.showToast(s.copyCodeSuccess)
                        } label: {
                            Image(systemName: "doc.on.doc")
                                .foregroundStyle(BaiVietColors.primaryBlue)
                                .padding(10)
                                .background(BaiVietColors.primaryBlue.opacity(0.10), in: Circle())
                        }
                    }

                    Text("\(s.waitingPlayers): \(seats.count)/\(room.maxPlayers)")
                        .font(BaiVietFonts.body(size: 12.5, weight: .semibold))
                        .foregroundStyle(BaiVietColors.inkSecondary)

                    if isHost {
                        Text(s.roomInviteNoteHint)
                            .font(BaiVietFonts.body(size: 11.5))
                            .foregroundStyle(BaiVietColors.inkMuted)
                    }
                }
                .padding(14)
                .baiVietCard(cornerRadius: 18)
                .padding(.horizontal, 16)

                // Seats List
                List {
                    ForEach(seats) { seat in
                        HStack(spacing: 12) {
                            PlayerAvatarBadge(avatarId: seat.avatarId, size: 42)
                            VStack(alignment: .leading, spacing: 2) {
                                HStack(spacing: 6) {
                                    Text(seat.displayName)
                                        .font(BaiVietFonts.heading(size: 14.5))
                                    if seat.uid == room.hostUid {
                                        Text(s.isVietnamese ? "Chủ bàn" : "Host")
                                            .font(BaiVietFonts.body(size: 10.5, weight: .bold))
                                            .foregroundStyle(BaiVietColors.primaryBlue)
                                            .padding(.horizontal, 6)
                                            .padding(.vertical, 2)
                                            .background(BaiVietColors.primaryBlue.opacity(0.10), in: Capsule())
                                    }
                                    if seat.bot {
                                        Text("AI")
                                            .font(BaiVietFonts.mono(size: 10.5, weight: .bold))
                                            .foregroundStyle(BaiVietColors.softViolet)
                                            .padding(.horizontal, 6)
                                            .padding(.vertical, 2)
                                            .background(BaiVietColors.softViolet.opacity(0.12), in: Capsule())
                                    }
                                }
                            }
                            Spacer()
                            if isHost && seat.bot {
                                Button(role: .destructive) {
                                    session.removeBotFromActiveRoom(botUid: seat.uid)
                                } label: {
                                    Text(s.removeBotLabel)
                                        .font(BaiVietFonts.body(size: 11.5, weight: .semibold))
                                        .foregroundStyle(BaiVietColors.crimsonPop)
                                }
                            }
                        }
                        .listRowBackground(BaiVietColors.cardWhite)
                    }
                }
                .listStyle(.insetGrouped)
                .frame(maxHeight: 220)

                // Realtime Table Chat
                VStack(alignment: .leading, spacing: 8) {
                    Text(s.chatTab)
                        .font(BaiVietFonts.heading(size: 14))
                    ScrollView {
                        LazyVStack(alignment: .leading, spacing: 6) {
                            ForEach(session.roomMessages) { msg in
                                HStack(alignment: .top, spacing: 6) {
                                    Text("\(msg.senderName):")
                                        .font(BaiVietFonts.body(size: 12.5, weight: .bold))
                                        .foregroundStyle(msg.senderUid == uid ? BaiVietColors.primaryBlue : BaiVietColors.inkPrimary)
                                    Text(msg.text)
                                        .font(BaiVietFonts.body(size: 12.5))
                                        .foregroundStyle(BaiVietColors.inkSecondary)
                                }
                            }
                        }
                    }
                    .frame(maxHeight: 110)

                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: 6) {
                            ForEach(s.quickChats, id: \.self) { qc in
                                Button {
                                    session.sendRoomChatMessage(qc)
                                } label: {
                                    Text(qc)
                                        .font(BaiVietFonts.body(size: 11.5, weight: .medium))
                                        .foregroundStyle(BaiVietColors.primaryBlue)
                                        .padding(.horizontal, 10)
                                        .padding(.vertical, 6)
                                        .background(BaiVietColors.primaryBlue.opacity(0.10), in: Capsule())
                                }
                            }
                        }
                    }

                    HStack(spacing: 8) {
                        TextField(s.chatPlaceholder, text: $chatInput)
                            .padding(10)
                            .background(BaiVietColors.surfaceSoft, in: RoundedRectangle(cornerRadius: 11))
                        Button {
                            let txt = chatInput.trimmingCharacters(in: .whitespacesAndNewlines)
                            guard !txt.isEmpty else { return }
                            chatInput = ""
                            session.sendRoomChatMessage(txt)
                        } label: {
                            Text(s.send)
                                .font(BaiVietFonts.body(size: 13, weight: .bold))
                                .foregroundStyle(.white)
                                .padding(.horizontal, 14)
                                .padding(.vertical, 10)
                                .background(BaiVietColors.primaryBlue, in: RoundedRectangle(cornerRadius: 11))
                        }
                    }
                }
                .padding(12)
                .baiVietCard(cornerRadius: 16)
                .padding(.horizontal, 16)

                // Action Buttons
                VStack(spacing: 8) {
                    if isHost {
                        HStack(spacing: 10) {
                            Button {
                                showInviteSheet = true
                            } label: {
                                Label(s.inviteFriendsBtn, systemImage: "person.badge.plus")
                                    .font(BaiVietFonts.body(size: 13, weight: .bold))
                                    .foregroundStyle(BaiVietColors.primaryBlue)
                                    .frame(maxWidth: .infinity)
                                    .padding(.vertical, 12)
                                    .background(BaiVietColors.primaryBlue.opacity(0.10), in: RoundedRectangle(cornerRadius: 13))
                            }

                            Button {
                                session.addBotToActiveRoom()
                            } label: {
                                Label(s.addBot, systemImage: "cpu")
                                    .font(BaiVietFonts.body(size: 13, weight: .bold))
                                    .foregroundStyle(BaiVietColors.softViolet)
                                    .frame(maxWidth: .infinity)
                                    .padding(.vertical, 12)
                                    .background(BaiVietColors.softViolet.opacity(0.12), in: RoundedRectangle(cornerRadius: 13))
                            }
                            .disabled(Int64(seats.count) >= room.maxPlayers)
                        }

                        Button {
                            session.startOnlineMatch()
                        } label: {
                            Text(s.startMatch)
                                .font(BaiVietFonts.body(size: 15, weight: .bold))
                                .foregroundStyle(.white)
                                .frame(maxWidth: .infinity)
                                .padding(.vertical, 14)
                                .background(BaiVietColors.vividMint, in: RoundedRectangle(cornerRadius: 14))
                        }
                        .buttonStyle(PressScaleButtonStyle())
                    }

                    Button(role: .destructive) {
                        session.leaveActiveRoom()
                    } label: {
                        Text(s.leaveRoom)
                            .font(BaiVietFonts.body(size: 14, weight: .semibold))
                            .foregroundStyle(BaiVietColors.crimsonPop)
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 11)
                            .background(BaiVietColors.crimsonPop.opacity(0.08), in: RoundedRectangle(cornerRadius: 13))
                    }
                }
                .padding(.horizontal, 16)
                .padding(.bottom, 12)
            }
            .background(BaiVietColors.canvas.ignoresSafeArea())
            .navigationTitle(s.waitingRoomBtn)
            .navigationBarTitleDisplayMode(.inline)
            .sheet(isPresented: $showInviteSheet) {
                InvitePlayersSheet(session: session, room: room)
            }
        )
    }
}

private struct InvitePlayersSheet: View {
    @ObservedObject var session: AppSessionViewModel
    let room: GameRoom
    @State private var query: String = ""
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        let s = session.strings
        let uid = session.currentUid ?? ""
        let friendUids = Set(
            session.friendRequests
                .filter { $0.status == "accepted" }
                .map { $0.partnerUid(myUid: uid) }
        )
        let pendingInviteTargetUids = Set(
            session.roomInvites
                .filter { $0.roomId == room.id && $0.fromUid == uid && $0.status == "pending" }
                .map(\.toUid)
        )
        let q = query.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        let candidates = session.leaderboard.filter {
            $0.userId != uid && !room.memberUids.contains($0.userId) &&
            (q.isEmpty || $0.displayName.lowercased().contains(q) || $0.playerCode().lowercased().contains(q))
        }
        let friends = candidates.filter { friendUids.contains($0.userId) }
        let others = candidates.filter { !friendUids.contains($0.userId) }

        return NavigationStack {
            VStack(spacing: 12) {
                TextField(s.inviteSearchHint, text: $query)
                    .padding(11)
                    .background(BaiVietColors.surfaceSoft, in: RoundedRectangle(cornerRadius: 12))
                    .padding(.horizontal, 16)

                ScrollView {
                    VStack(alignment: .leading, spacing: 10) {
                        if !friends.isEmpty {
                            Text(s.inviteFriendsSection).font(BaiVietFonts.heading(size: 14))
                            ForEach(friends) { p in
                                inviteRow(p, isInvited: pendingInviteTargetUids.contains(p.userId), s: s)
                            }
                        }
                        if !others.isEmpty {
                            Text(s.invitePublicSection).font(BaiVietFonts.heading(size: 14))
                            ForEach(others) { p in
                                inviteRow(p, isInvited: pendingInviteTargetUids.contains(p.userId), s: s)
                            }
                        }
                        if friends.isEmpty && others.isEmpty {
                            Text(s.inviteEmptySearch)
                                .font(BaiVietFonts.body(size: 13))
                                .foregroundStyle(BaiVietColors.inkMuted)
                                .padding(.vertical, 20)
                        }
                    }
                    .padding(.horizontal, 16)
                }
            }
            .navigationTitle(s.inviteDialogTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button(s.close) { dismiss() }
                }
            }
        }
    }

    private func inviteRow(_ player: PublicProfile, isInvited: Bool, s: AppStrings) -> some View {
        HStack(spacing: 10) {
            PlayerAvatarBadge(avatarId: player.avatarId, frameId: player.frameId, size: 42)
            VStack(alignment: .leading, spacing: 2) {
                Text(player.displayName)
                    .font(BaiVietFonts.body(size: 14, weight: .bold))
                Text(player.playerCode())
                    .font(BaiVietFonts.mono(size: 11))
                    .foregroundStyle(BaiVietColors.inkMuted)
            }
            Spacer()
            Button {
                session.sendRoomInvite(to: player)
            } label: {
                Text(isInvited ? s.invitedPendingBadge : s.inviteActionBtn)
                    .font(BaiVietFonts.body(size: 12, weight: .bold))
                    .foregroundStyle(.white)
                    .padding(.horizontal, 12)
                    .padding(.vertical, 7)
                    .background(isInvited ? BaiVietColors.inkMuted : BaiVietColors.primaryBlue, in: Capsule())
            }
            .disabled(isInvited)
        }
        .padding(11)
        .baiVietCard(cornerRadius: 14)
    }
}

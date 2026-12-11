import BaiVietCore
import SwiftUI
import UIKit

public struct CoPlayerAccountSheet: View {
    public let profile: PublicProfile?
    public let fallbackName: String
    public let fallbackUid: String
    public let isLoading: Bool
    public let isSelf: Bool
    public let isFriend: Bool
    public let isPendingRequest: Bool
    public let strings: AppStrings
    public let globalConfig: GlobalGameConfig
    public let onSendFriendRequest: (PublicProfile) -> Void
    public let onCopyPlayerId: (String) -> Void
    @Environment(\.dismiss) private var dismiss

    public init(
        profile: PublicProfile?,
        fallbackName: String,
        fallbackUid: String,
        isLoading: Bool,
        isSelf: Bool,
        isFriend: Bool,
        isPendingRequest: Bool,
        strings: AppStrings,
        globalConfig: GlobalGameConfig,
        onSendFriendRequest: @escaping (PublicProfile) -> Void,
        onCopyPlayerId: @escaping (String) -> Void
    ) {
        self.profile = profile
        self.fallbackName = fallbackName
        self.fallbackUid = fallbackUid
        self.isLoading = isLoading
        self.isSelf = isSelf
        self.isFriend = isFriend
        self.isPendingRequest = isPendingRequest
        self.strings = strings
        self.globalConfig = globalConfig
        self.onSendFriendRequest = onSendFriendRequest
        self.onCopyPlayerId = onCopyPlayerId
    }

    private var isBot: Bool {
        fallbackUid.lowercased().hasPrefix("bot_") || fallbackName.lowercased().contains("máy")
    }

    public var body: some View {
        NavigationStack {
            VStack(spacing: 16) {
                if isLoading {
                    ProgressView()
                        .padding(.vertical, 36)
                } else {
                    let displayName = profile?.displayName.isEmpty == false ? profile!.displayName : fallbackName
                    let avatarId = profile?.avatarId ?? "lac_hong"
                    let frameId = profile?.frameId ?? "jade_classic"
                    let titleDef = GameCatalog.titleById(profile?.titleId ?? "tan_thu")
                    let code = PublicProfile.playerCodeFor(profile?.userId ?? fallbackUid)
                    let rp = GameCatalog.rankProgressFor(
                        points: profile?.points ?? 100,
                        wins: profile?.wins ?? 0,
                        totalMatches: profile?.totalMatches ?? 0,
                        winStreak: profile?.winStreak ?? 0,
                        config: globalConfig
                    )

                    PlayerAvatarBadge(avatarId: avatarId, frameId: frameId, size: 78)

                    VStack(spacing: 6) {
                        Text(displayName)
                            .font(BaiVietFonts.heading(size: 20))
                            .foregroundStyle(BaiVietColors.inkPrimary)

                        Text("\(titleDef.badge) \(strings.isVietnamese ? titleDef.nameVi : titleDef.nameEn)")
                            .font(BaiVietFonts.body(size: 13, weight: .semibold))
                            .foregroundStyle(BaiVietColors.primaryBlue)

                        if !isBot {
                            Button {
                                UIPasteboard.general.string = code
                                onCopyPlayerId(code)
                            } label: {
                                HStack(spacing: 6) {
                                    Text("\(strings.playerIdLabel): \(code)")
                                        .font(BaiVietFonts.mono(size: 12, weight: .bold))
                                    Image(systemName: "doc.on.doc")
                                        .font(.system(size: 11))
                                }
                                .foregroundStyle(BaiVietColors.primaryBlue)
                                .padding(.horizontal, 12)
                                .padding(.vertical, 6)
                                .background(BaiVietColors.primaryBlue.opacity(0.10), in: Capsule())
                            }
                            .buttonStyle(PressScaleButtonStyle())
                        }
                    }

                    HStack(spacing: 12) {
                        statTile(
                            title: strings.rankLabel,
                            value: "\(rp.currentTier.badge) \(strings.isVietnamese ? rp.currentTier.nameVi : rp.currentTier.nameEn)",
                            tint: Color(hex: rp.currentTier.colorHex)
                        )
                        statTile(
                            title: strings.tableColPoints,
                            value: "\(rp.points)",
                            tint: BaiVietColors.primaryBlue
                        )
                        statTile(
                            title: strings.winsLabel,
                            value: "\(rp.wins)/\(rp.totalMatches)",
                            tint: BaiVietColors.vividMint
                        )
                    }

                    if isBot {
                        Text(strings.botOpponentNoProfileNote)
                            .font(BaiVietFonts.body(size: 13))
                            .foregroundStyle(BaiVietColors.inkSecondary)
                            .padding(.top, 4)
                    } else if !isSelf, let profile {
                        if isFriend {
                            Label(strings.friendBadge, systemImage: "checkmark.seal.fill")
                                .font(BaiVietFonts.body(size: 14, weight: .bold))
                                .foregroundStyle(BaiVietColors.vividMint)
                                .padding(.vertical, 10)
                        } else if isPendingRequest {
                            Label(strings.friendInviteSentBadge, systemImage: "clock.fill")
                                .font(BaiVietFonts.body(size: 14, weight: .bold))
                                .foregroundStyle(BaiVietColors.warmGold)
                                .padding(.vertical, 10)
                        } else {
                            Button {
                                onSendFriendRequest(profile)
                            } label: {
                                Label(strings.sendFriendRequestBtn, systemImage: "person.badge.plus")
                                    .font(BaiVietFonts.body(size: 14, weight: .bold))
                                    .foregroundStyle(.white)
                                    .frame(maxWidth: .infinity)
                                    .padding(.vertical, 13)
                                    .background(BaiVietColors.primaryBlue, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
                            }
                            .buttonStyle(PressScaleButtonStyle())
                        }
                    }
                }
                Spacer(minLength: 0)
            }
            .padding(20)
            .navigationTitle(strings.coPlayerAccountTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button(strings.close) { dismiss() }
                }
            }
        }
        .presentationDetents([.medium])
    }

    private func statTile(title: String, value: String, tint: Color) -> some View {
        VStack(spacing: 4) {
            Text(title)
                .font(BaiVietFonts.body(size: 11, weight: .medium))
                .foregroundStyle(BaiVietColors.inkMuted)
            Text(value)
                .font(BaiVietFonts.body(size: 13, weight: .bold))
                .foregroundStyle(tint)
                .lineLimit(1)
                .minimumScaleFactor(0.8)
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 10)
        .padding(.horizontal, 6)
        .background(BaiVietColors.surfaceSoft, in: RoundedRectangle(cornerRadius: 12, style: .continuous))
    }
}

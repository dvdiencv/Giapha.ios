import BaiVietCore
import SwiftUI
import UIKit

public struct PlayerAvatarBadge: View {
    public let avatarId: String
    public let frameId: String
    public let size: CGFloat

    public init(avatarId: String, frameId: String = "jade_classic", size: CGFloat = 48) {
        self.avatarId = avatarId
        self.frameId = frameId
        self.size = size
    }

    public var body: some View {
        let frame = GameCatalog.frameById(frameId)
        let preset = GameCatalog.avatarById(avatarId)
        let customImage = AvatarImageStorage.loadUIImage(avatarId: avatarId)

        ZStack {
            Circle()
                .fill(Color(hex: preset.bgHex).opacity(0.18))
                .frame(width: size, height: size)

            if let uiImage = customImage {
                Image(uiImage: uiImage)
                    .resizable()
                    .scaledToFill()
                    .frame(width: size - 6, height: size - 6)
                    .clipShape(Circle())
            } else if AvatarImageStorage.isCustomPhotoAvatar(avatarId) {
                Image(systemName: "person.fill")
                    .font(.system(size: size * 0.44, weight: .semibold))
                    .foregroundStyle(Color(hex: frame.borderHex))
            } else {
                Text(preset.glyph)
                    .font(.system(size: size * 0.48))
            }
        }
        .frame(width: size, height: size)
        .overlay(
            Circle()
                .stroke(
                    LinearGradient(
                        colors: [Color(hex: frame.borderHex), Color(hex: frame.borderHex).opacity(0.65)],
                        startPoint: .topLeading,
                        endPoint: .bottomTrailing
                    ),
                    lineWidth: size >= 60 ? 3.5 : 2.5
                )
        )
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(preset.nameVi)
    }
}

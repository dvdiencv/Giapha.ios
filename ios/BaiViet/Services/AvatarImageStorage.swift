import Foundation
import UIKit

public enum AvatarImageStorage {
    public static let customPhotoPrefix = "photo_"

    public static func isCustomPhotoAvatar(_ avatarId: String) -> Bool {
        avatarId.hasPrefix(customPhotoPrefix)
    }

    private static func avatarsDirectory() -> URL {
        let base = FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask).first
            ?? FileManager.default.temporaryDirectory
        let dir = base.appendingPathComponent("avatars", isDirectory: true)
        if !FileManager.default.fileExists(atPath: dir.path) {
            try? FileManager.default.createDirectory(at: dir, withIntermediateDirectories: true)
        }
        return dir
    }

    public static func avatarFileURL(avatarId: String) -> URL? {
        guard isCustomPhotoAvatar(avatarId) else { return nil }
        let safe = avatarId.replacingOccurrences(of: "[^a-zA-Z0-9_\\-]", with: "_", options: .regularExpression)
        guard !safe.isEmpty else { return nil }
        return avatarsDirectory().appendingPathComponent("\(safe).jpg")
    }

    public static func loadUIImage(avatarId: String) -> UIImage? {
        guard let url = avatarFileURL(avatarId: avatarId),
              FileManager.default.fileExists(atPath: url.path) else {
            return nil
        }
        return UIImage(contentsOfFile: url.path)
    }

    public static func saveCustomAvatar(image: UIImage, uid: String) -> String? {
        let scaled = downscaleSquareIfNeeded(image, maxDimension: 420)
        guard let data = scaled.jpegData(compressionQuality: 0.88) else { return nil }
        let cleanUid = String(uid.replacingOccurrences(of: "[^a-zA-Z0-9_\\-]", with: "", options: .regularExpression).prefix(12))
        let ts = Int(Date().timeIntervalSince1970 * 1000) % 1_000_000_000
        let avatarId = "\(customPhotoPrefix)\(cleanUid.isEmpty ? "u" : cleanUid)_\(ts)"
        let prefixForUid = "\(customPhotoPrefix)\(cleanUid)_"

        let dir = avatarsDirectory()
        if let existing = try? FileManager.default.contentsOfDirectory(at: dir, includingPropertiesForKeys: nil) {
            for url in existing where url.lastPathComponent.hasPrefix(prefixForUid) {
                try? FileManager.default.removeItem(at: url)
            }
        }

        guard let dest = avatarFileURL(avatarId: avatarId) else { return nil }
        do {
            try data.write(to: dest, options: .atomic)
            return avatarId
        } catch {
            return nil
        }
    }

    private static func downscaleSquareIfNeeded(_ image: UIImage, maxDimension: CGFloat) -> UIImage {
        let size = image.size
        guard size.width > 0, size.height > 0 else { return image }
        let side = min(size.width, size.height)
        let targetSide = min(side, maxDimension)
        let scale = targetSide / side
        let drawSize = CGSize(width: size.width * scale, height: size.height * scale)
        let canvasSize = CGSize(width: targetSide, height: targetSide)
        let origin = CGPoint(
            x: (canvasSize.width - drawSize.width) / 2.0,
            y: (canvasSize.height - drawSize.height) / 2.0
        )

        let renderer = UIGraphicsImageRenderer(size: canvasSize)
        return renderer.image { _ in
            image.draw(in: CGRect(origin: origin, size: drawSize))
        }
    }
}

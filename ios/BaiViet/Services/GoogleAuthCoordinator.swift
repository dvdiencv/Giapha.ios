import FirebaseAuth
import FirebaseCore
import Foundation
import GoogleSignIn
import UIKit

@MainActor
public final class GoogleAuthCoordinator {
    public static let shared = GoogleAuthCoordinator()

    private init() {}

    public var isFirebaseConfigured: Bool {
        FirebaseApp.app() != nil
    }

    public static func hasValidGoogleServicePlist() -> Bool {
        guard let path = Bundle.main.path(forResource: "GoogleService-Info", ofType: "plist"),
              let dict = NSDictionary(contentsOfFile: path) as? [String: Any],
              let clientId = dict["CLIENT_ID"] as? String,
              let apiKey = dict["API_KEY"] as? String,
              let googleAppId = dict["GOOGLE_APP_ID"] as? String else {
            return false
        }
        let c = clientId.trimmingCharacters(in: .whitespacesAndNewlines)
        let k = apiKey.trimmingCharacters(in: .whitespacesAndNewlines)
        let g = googleAppId.trimmingCharacters(in: .whitespacesAndNewlines)
        return !c.isEmpty &&
            !k.isEmpty &&
            !g.isEmpty &&
            !c.contains("REPLACE_WITH") &&
            !k.contains("REPLACE_WITH") &&
            !g.contains("REPLACE_WITH")
    }

    public func configureFirebaseIfAvailable() {
        guard FirebaseApp.app() == nil, Self.hasValidGoogleServicePlist() else { return }
        FirebaseApp.configure()
    }

    public func signInWithGoogle() async throws -> AuthDataResult {
        configureFirebaseIfAvailable()
        guard isFirebaseConfigured,
              let rawClientId = FirebaseApp.app()?.options.clientID,
              !rawClientId.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty else {
            throw NSError(
                domain: "BaiVietAuth",
                code: -1,
                userInfo: [NSLocalizedDescriptionKey: "GoogleService-Info.plist chưa có CLIENT_ID hợp lệ cho bản build iOS."]
            )
        }
        let clientID = rawClientId.trimmingCharacters(in: .whitespacesAndNewlines)

        // Guard against GIDSignIn throwing an uncatchable Objective-C NSInvalidArgumentException
        // if CFBundleURLTypes is missing the reversed client ID URL scheme.
        let expectedScheme = Self.reversedClientID(for: clientID)
        let registeredSchemes = Self.registeredURLSchemes()
        guard registeredSchemes.contains(expectedScheme.lowercased()) else {
            throw NSError(
                domain: "BaiVietAuth",
                code: -4,
                userInfo: [
                    NSLocalizedDescriptionKey: "Info.plist thiếu URL Scheme \(expectedScheme). Hãy chạy lại workflow Build BaiViet iOS IPA sau khi cập nhật GoogleService-Info.plist có REVERSED_CLIENT_ID."
                ]
            )
        }

        let config = GIDConfiguration(clientID: clientID)
        GIDSignIn.sharedInstance.configuration = config

        guard let presentingVC = topViewController() else {
            throw NSError(
                domain: "BaiVietAuth",
                code: -2,
                userInfo: [NSLocalizedDescriptionKey: "Không tìm thấy cửa sổ hiển thị Google Sign-In."]
            )
        }

        let signInResult: GIDSignInResult = try await withCheckedThrowingContinuation { continuation in
            GIDSignIn.sharedInstance.signIn(withPresenting: presentingVC) { result, error in
                if let error {
                    continuation.resume(throwing: error)
                } else if let result {
                    continuation.resume(returning: result)
                } else {
                    continuation.resume(
                        throwing: NSError(
                            domain: "BaiVietAuth",
                            code: -5,
                            userInfo: [NSLocalizedDescriptionKey: "Đăng nhập Google bị hủy hoặc không có kết quả."]
                        )
                    )
                }
            }
        }

        guard let idToken = signInResult.user.idToken?.tokenString else {
            throw NSError(
                domain: "BaiVietAuth",
                code: -3,
                userInfo: [NSLocalizedDescriptionKey: "Google Sign-In thiếu ID token."]
            )
        }
        let accessToken = signInResult.user.accessToken.tokenString
        let credential = GoogleAuthProvider.credential(withIDToken: idToken, accessToken: accessToken)
        return try await Auth.auth().signIn(with: credential)
    }

    public func signOut() {
        GIDSignIn.sharedInstance.signOut()
        if isFirebaseConfigured {
            try? Auth.auth().signOut()
        }
    }

    private static func reversedClientID(for clientID: String) -> String {
        clientID.split(separator: ".").reversed().joined(separator: ".")
    }

    private static func registeredURLSchemes() -> Set<String> {
        guard let urlTypes = Bundle.main.object(forInfoDictionaryKey: "CFBundleURLTypes") as? [[String: Any]] else {
            return []
        }
        var schemes: Set<String> = []
        for entry in urlTypes {
            if let list = entry["CFBundleURLSchemes"] as? [String] {
                for s in list {
                    schemes.insert(s.trimmingCharacters(in: .whitespacesAndNewlines).lowercased())
                }
            }
        }
        return schemes
    }

    private func topViewController() -> UIViewController? {
        let scenes = UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }
        let activeWindow = scenes
            .filter { $0.activationState == .foregroundActive }
            .flatMap(\.windows)
            .first(where: \.isKeyWindow)
            ?? scenes.flatMap(\.windows).first(where: \.isKeyWindow)
            ?? scenes.flatMap(\.windows).first
        return topMost(from: activeWindow?.rootViewController)
    }

    private func topMost(from vc: UIViewController?) -> UIViewController? {
        if let nav = vc as? UINavigationController {
            return topMost(from: nav.visibleViewController)
        }
        if let tab = vc as? UITabBarController {
            return topMost(from: tab.selectedViewController)
        }
        if let presented = vc?.presentedViewController {
            return topMost(from: presented)
        }
        return vc
    }
}

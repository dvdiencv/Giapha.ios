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
              let apiKey = dict["API_KEY"] as? String else {
            return false
        }
        return !clientId.contains("REPLACE_WITH") &&
            !apiKey.contains("REPLACE_WITH") &&
            !clientId.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
    }

    public func configureFirebaseIfAvailable() {
        guard FirebaseApp.app() == nil, Self.hasValidGoogleServicePlist() else { return }
        FirebaseApp.configure()
    }

    public func signInWithGoogle() async throws -> AuthDataResult {
        guard isFirebaseConfigured, let clientID = FirebaseApp.app()?.options.clientID else {
            throw NSError(
                domain: "BaiVietAuth",
                code: -1,
                userInfo: [NSLocalizedDescriptionKey: "GoogleService-Info.plist chưa được cấu hình cho bản build iOS."]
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

        let result = try await GIDSignIn.sharedInstance.signIn(withPresenting: presentingVC)
        guard let idToken = result.user.idToken?.tokenString else {
            throw NSError(
                domain: "BaiVietAuth",
                code: -3,
                userInfo: [NSLocalizedDescriptionKey: "Google Sign-In thiếu ID token."]
            )
        }
        let accessToken = result.user.accessToken.tokenString
        let credential = GoogleAuthProvider.credential(withIDToken: idToken, accessToken: accessToken)
        return try await Auth.auth().signIn(with: credential)
    }

    public func signOut() {
        GIDSignIn.sharedInstance.signOut()
        if isFirebaseConfigured {
            try? Auth.auth().signOut()
        }
    }

    private func topViewController() -> UIViewController? {
        let scenes = UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }
        let root = scenes
            .flatMap(\.windows)
            .first(where: \.isKeyWindow)?
            .rootViewController
        return topMost(from: root)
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

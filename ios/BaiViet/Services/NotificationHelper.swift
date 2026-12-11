import Foundation
import UserNotifications

@MainActor
public final class NotificationHelper {
    public static let shared = NotificationHelper()

    private init() {}

    public func requestPermissionIfNeeded() async -> Bool {
        let center = UNUserNotificationCenter.current()
        let settings = await center.notificationSettings()
        switch settings.authorizationStatus {
        case .authorized, .provisional, .ephemeral:
            return true
        case .notDetermined:
            return (try? await center.requestAuthorization(options: [.alert, .sound, .badge])) ?? false
        case .denied:
            return false
        @unknown default:
            return false
        }
    }

    public func sendLocalNotification(title: String, body: String, enabled: Bool) {
        guard enabled else { return }
        Task {
            let granted = await requestPermissionIfNeeded()
            guard granted else { return }
            let content = UNMutableNotificationContent()
            content.title = title
            content.body = body
            content.sound = .default

            let trigger = UNTimeIntervalNotificationTrigger(timeInterval: 0.4, repeats: false)
            let req = UNNotificationRequest(
                identifier: "bv_alert_\(UUID().uuidString)",
                content: content,
                trigger: trigger
            )
            try? await UNUserNotificationCenter.current().add(req)
        }
    }
}

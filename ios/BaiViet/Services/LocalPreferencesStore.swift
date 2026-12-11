import Foundation

@MainActor
public final class LocalPreferencesStore {
    private enum Keys {
        static let language = "bv_preferred_language"
        static let notificationsEnabled = "bv_notifications_enabled"
        static let offlinePoints = "bv_offline_points"
        static let offlineWins = "bv_offline_wins"
        static let offlineMatches = "bv_offline_matches"
        static let offlineWinStreak = "bv_offline_win_streak"
        static let lastUserUid = "bv_last_user_uid"
        static let customAvatarPrefix = "bv_local_avatar_"
    }

    private let defaults: UserDefaults

    public init(defaults: UserDefaults = .standard) {
        self.defaults = defaults
    }

    public var preferredLanguage: String {
        get { defaults.string(forKey: Keys.language) ?? "vi" }
        set { defaults.set(newValue == "en" ? "en" : "vi", forKey: Keys.language) }
    }

    public var notificationsEnabled: Bool {
        get {
            if defaults.object(forKey: Keys.notificationsEnabled) == nil { return true }
            return defaults.bool(forKey: Keys.notificationsEnabled)
        }
        set { defaults.set(newValue, forKey: Keys.notificationsEnabled) }
    }

    public var offlinePoints: Int64 {
        get {
            if defaults.object(forKey: Keys.offlinePoints) == nil { return 100 }
            return Int64(defaults.integer(forKey: Keys.offlinePoints))
        }
        set { defaults.set(Int(newValue), forKey: Keys.offlinePoints) }
    }

    public var offlineWins: Int64 {
        get { Int64(defaults.integer(forKey: Keys.offlineWins)) }
        set { defaults.set(Int(newValue), forKey: Keys.offlineWins) }
    }

    public var offlineMatches: Int64 {
        get { Int64(defaults.integer(forKey: Keys.offlineMatches)) }
        set { defaults.set(Int(newValue), forKey: Keys.offlineMatches) }
    }

    public var offlineWinStreak: Int64 {
        get { Int64(defaults.integer(forKey: Keys.offlineWinStreak)) }
        set { defaults.set(Int(newValue), forKey: Keys.offlineWinStreak) }
    }

    public func recordOfflineMatch(won: Bool, delta: Int64) {
        offlineMatches += 1
        if won {
            offlineWins += 1
            offlineWinStreak += 1
            offlinePoints = max(0, offlinePoints + delta)
        } else {
            offlineWinStreak = 0
        }
    }
}

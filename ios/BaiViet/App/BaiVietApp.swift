import BaiVietCore
import GoogleSignIn
import SwiftUI
import UIKit

@MainActor
public final class BaiVietAppDelegate: NSObject, UIApplicationDelegate {
    public func application(
        _ application: UIApplication,
        didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil
    ) -> Bool {
        GoogleAuthCoordinator.shared.configureFirebaseIfAvailable()
        return true
    }

    public func application(
        _ app: UIApplication,
        open url: URL,
        options: [UIApplication.OpenURLOptionsKey: Any] = [:]
    ) -> Bool {
        GIDSignIn.sharedInstance.handle(url)
    }
}

@main
public struct BaiVietApp: App {
    @UIApplicationDelegateAdaptor(BaiVietAppDelegate.self) private var appDelegate
    @StateObject private var session = AppSessionViewModel()
    @StateObject private var guestVM: OfflineGuestViewModel

    public init() {
        GoogleAuthCoordinator.shared.configureFirebaseIfAvailable()
        let sharedPrefs = LocalPreferencesStore()
        _guestVM = StateObject(wrappedValue: OfflineGuestViewModel(prefs: sharedPrefs))
    }

    public var body: some Scene {
        WindowGroup {
            RootContentView(session: session, guestVM: guestVM)
                .onOpenURL { url in
                    GIDSignIn.sharedInstance.handle(url)
                }
        }
    }
}

private struct RootContentView: View {
    @ObservedObject var session: AppSessionViewModel
    @ObservedObject var guestVM: OfflineGuestViewModel
    @Environment(\.horizontalSizeClass) private var horizontalSizeClass

    var body: some View {
        ZStack(alignment: .top) {
            switch session.authState {
            case .checking:
                VStack(spacing: 12) {
                    ProgressView()
                    Text(session.strings.appName)
                        .font(BaiVietFonts.heading(size: 18))
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .background(BaiVietColors.canvas.ignoresSafeArea())

            case .unauthenticated:
                AuthView(session: session)

            case .offlineGuest:
                OfflineGuestLobbyView(session: session, guestVM: guestVM)

            case .authenticated:
                NavigationStack(path: $session.navigationPath) {
                    mainShell
                        .navigationDestination(for: GameRoute.self) { route in
                            switch route {
                            case .mainTabs:
                                mainShell
                            case .playerDetail:
                                PlayerDetailView(session: session)
                            case .notifications:
                                NotificationsView(session: session)
                            case .waitingRoom:
                                OnlineWaitingRoomView(session: session)
                            case .gameTable:
                                GameTableView(session: session, guestVM: guestVM, isGuestMode: false)
                            }
                        }
                }
            }

            if let toast = session.toastMessage ?? guestVM.toastMessage {
                SnackbarToastBanner(message: toast)
                    .padding(.top, 10)
                    .zIndex(999)
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(BaiVietColors.canvas.ignoresSafeArea())
        .sheet(isPresented: $session.showBeginnerGuide) {
            BeginnerGuideSheet(strings: session.strings)
        }
        .sheet(isPresented: $session.showAdminPasswordPrompt) {
            AdminPasswordSheet(strings: session.strings) {
                session.showAdminPanel = true
            }
        }
        .sheet(isPresented: $session.showAdminPanel) {
            AdminPanelSheet(
                globalConfig: session.globalConfig,
                strings: session.strings,
                onAddMission: { session.addAdminCustomMission($0) },
                onDeleteMission: { session.deleteAdminCustomMission($0) },
                onSaveRankRules: { wr, ws, pts in
                    session.saveAdminRankRules(minWinRate: wr, minWinStreak: ws, rankMinPoints: pts)
                }
            )
        }
    }

    @ViewBuilder
    private var mainShell: some View {
        if horizontalSizeClass == .regular {
            HStack(spacing: 0) {
                sideNavigationRail
                Divider()
                activeTabView
            }
            .background(BaiVietColors.canvas.ignoresSafeArea())
        } else {
            ZStack(alignment: .bottom) {
                activeTabView
                FloatingGlassTabBar(
                    selectedTab: $session.selectedTab,
                    strings: session.strings,
                    friendsBadgeCount: session.incomingPendingFriendRequests.count
                )
            }
            .background(BaiVietColors.canvas.ignoresSafeArea())
        }
    }

    @ViewBuilder
    private var activeTabView: some View {
        switch session.selectedTab {
        case .lobby:
            HomeLobbyView(session: session)
        case .friends:
            FriendsView(session: session)
        case .rankings:
            SocialLeaderboardView(session: session)
        case .quests:
            RewardsEventsView(session: session)
        case .profile:
            ProfileView(session: session)
        }
    }

    private var sideNavigationRail: some View {
        let s = session.strings
        return VStack(spacing: 12) {
            Image("ic_baiviet_fg")
                .resizable()
                .scaledToFill()
                .frame(width: 46, height: 46)
                .clipShape(RoundedRectangle(cornerRadius: 12))
                .padding(.top, 16)

            ForEach(AppNavTab.allCases, id: \.self) { tab in
                let active = session.selectedTab == tab
                Button {
                    session.selectedTab = tab
                } label: {
                    VStack(spacing: 4) {
                        Image(systemName: railIcon(tab, active: active))
                            .font(.system(size: 19, weight: active ? .bold : .medium))
                        Text(railTitle(tab, s: s))
                            .font(BaiVietFonts.body(size: 11, weight: active ? .bold : .medium))
                    }
                    .foregroundStyle(active ? BaiVietColors.primaryBlue : BaiVietColors.inkSecondary)
                    .frame(width: 78, height: 60)
                    .background(active ? BaiVietColors.primaryBlue.opacity(0.12) : Color.clear, in: RoundedRectangle(cornerRadius: 14))
                }
                .buttonStyle(PressScaleButtonStyle())
            }
            Spacer()
        }
        .frame(width: 92)
        .background(BaiVietColors.cardWhite)
    }

    private func railIcon(_ tab: AppNavTab, active: Bool) -> String {
        switch tab {
        case .lobby: return active ? "suit.spade.fill" : "suit.spade"
        case .friends: return active ? "person.2.fill" : "person.2"
        case .rankings: return active ? "trophy.fill" : "trophy"
        case .quests: return active ? "gift.fill" : "gift"
        case .profile: return active ? "gearshape.fill" : "gearshape"
        }
    }

    private func railTitle(_ tab: AppNavTab, s: AppStrings) -> String {
        switch tab {
        case .lobby: return s.navPlay
        case .friends: return s.navFriends
        case .rankings: return s.navSocial
        case .quests: return s.navRewards
        case .profile: return s.navProfile
        }
    }
}

import BaiVietCore
import SwiftUI

public struct FloatingGlassTabBar: View {
    @Binding public var selectedTab: AppNavTab
    public let strings: AppStrings
    public let friendsBadgeCount: Int
    @Namespace private var tabNamespace
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    public init(selectedTab: Binding<AppNavTab>, strings: AppStrings, friendsBadgeCount: Int = 0) {
        self._selectedTab = selectedTab
        self.strings = strings
        self.friendsBadgeCount = friendsBadgeCount
    }

    public var body: some View {
        HStack(spacing: 4) {
            ForEach(AppNavTab.allCases, id: \.self) { tab in
                let active = selectedTab == tab
                Button {
                    withAnimation(BaiVietMotion.preferred(BaiVietMotion.uiSpring, reduceMotion: reduceMotion)) {
                        selectedTab = tab
                    }
                } label: {
                    VStack(spacing: 3) {
                        ZStack(alignment: .topTrailing) {
                            Image(systemName: iconName(for: tab, active: active))
                                .font(.system(size: 17, weight: active ? .bold : .medium))
                            if tab == .friends && friendsBadgeCount > 0 {
                                Text("\(min(friendsBadgeCount, 99))")
                                    .font(.system(size: 9, weight: .bold))
                                    .foregroundStyle(.white)
                                    .padding(.horizontal, 4)
                                    .padding(.vertical, 1)
                                    .background(BaiVietColors.crimsonPop, in: Capsule())
                                    .offset(x: 9, y: -5)
                            }
                        }
                        Text(label(for: tab))
                            .font(BaiVietFonts.body(size: 10.5, weight: active ? .bold : .medium))
                            .lineLimit(1)
                            .minimumScaleFactor(0.8)
                    }
                    .foregroundStyle(active ? BaiVietColors.primaryBlue : BaiVietColors.inkSecondary)
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 8)
                    .background {
                        if active {
                            Capsule()
                                .fill(BaiVietColors.primaryBlue.opacity(0.13))
                                .matchedGeometryEffect(id: "ACTIVE_TAB_PILL", in: tabNamespace)
                        }
                    }
                }
                .buttonStyle(PressScaleButtonStyle())
                .frame(minHeight: 48)
                .accessibilityIdentifier("tab_\(tab.rawValue)")
            }
        }
        .padding(.horizontal, 8)
        .padding(.vertical, 6)
        .background(.ultraThinMaterial, in: Capsule())
        .overlay(
            Capsule()
                .stroke(Color.white.opacity(0.75), lineWidth: 1)
        )
        .shadow(color: BaiVietColors.inkPrimary.opacity(0.12), radius: 18, x: 0, y: 8)
        .padding(.horizontal, 14)
        .padding(.bottom, 8)
    }

    private func iconName(for tab: AppNavTab, active: Bool) -> String {
        switch tab {
        case .lobby: return active ? "suit.spade.fill" : "suit.spade"
        case .friends: return active ? "person.2.fill" : "person.2"
        case .rankings: return active ? "trophy.fill" : "trophy"
        case .quests: return active ? "gift.fill" : "gift"
        case .profile: return active ? "gearshape.fill" : "gearshape"
        }
    }

    private func label(for tab: AppNavTab) -> String {
        switch tab {
        case .lobby: return strings.navPlay
        case .friends: return strings.navFriends
        case .rankings: return strings.navSocial
        case .quests: return strings.navRewards
        case .profile: return strings.navProfile
        }
    }
}

public struct FluidSegmentedControl<Option: Hashable>: View {
    public let options: [(value: Option, title: String)]
    @Binding public var selection: Option
    @Namespace private var segNamespace
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    public init(options: [(value: Option, title: String)], selection: Binding<Option>) {
        self.options = options
        self._selection = selection
    }

    public var body: some View {
        HStack(spacing: 4) {
            ForEach(Array(options.enumerated()), id: \.offset) { _, option in
                let isSelected = option.value == selection
                Button {
                    withAnimation(BaiVietMotion.preferred(BaiVietMotion.uiSpring, reduceMotion: reduceMotion)) {
                        selection = option.value
                    }
                } label: {
                    Text(option.title)
                        .font(BaiVietFonts.body(size: 13, weight: isSelected ? .bold : .medium))
                        .foregroundStyle(isSelected ? BaiVietColors.primaryBlue : BaiVietColors.inkSecondary)
                        .lineLimit(1)
                        .minimumScaleFactor(0.85)
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 9)
                        .padding(.horizontal, 8)
                        .background {
                            if isSelected {
                                RoundedRectangle(cornerRadius: 12, style: .continuous)
                                    .fill(Color.white)
                                    .shadow(color: BaiVietColors.inkPrimary.opacity(0.08), radius: 6, x: 0, y: 2)
                                    .matchedGeometryEffect(id: "SEGMENT_PILL", in: segNamespace)
                            }
                        }
                }
                .buttonStyle(.plain)
            }
        }
        .padding(4)
        .background(BaiVietColors.surfaceSoft, in: RoundedRectangle(cornerRadius: 15, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: 15, style: .continuous)
                .stroke(BaiVietColors.borderLight, lineWidth: 1)
        )
    }
}

public struct SnackbarToastBanner: View {
    public let message: String

    public init(message: String) {
        self.message = message
    }

    public var body: some View {
        Text(message)
            .font(BaiVietFonts.body(size: 13, weight: .semibold))
            .foregroundStyle(.white)
            .multilineTextAlignment(.center)
            .padding(.horizontal, 18)
            .padding(.vertical, 12)
            .background(BaiVietColors.inkPrimary.opacity(0.92), in: Capsule())
            .shadow(color: Color.black.opacity(0.22), radius: 12, x: 0, y: 6)
            .padding(.horizontal, 24)
            .transition(.move(edge: .top).combined(with: .opacity))
    }
}

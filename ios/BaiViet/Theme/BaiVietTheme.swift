import SwiftUI

public enum BaiVietColors {
    public static let primaryBlue = Color(hex: 0xFF2563EB)
    public static let deepCobalt = Color(hex: 0xFF1D4ED8)
    public static let electricCyan = Color(hex: 0xFF0EA5E9)
    public static let vividMint = Color(hex: 0xFF10B981)
    public static let warmGold = Color(hex: 0xFFF59E0B)
    public static let sunAmber = Color(hex: 0xFFD97706)
    public static let crimsonPop = Color(hex: 0xFFE11D48)
    public static let coralAccent = Color(hex: 0xFFF43F5E)
    public static let softViolet = Color(hex: 0xFF8B5CF6)

    public static let tableFeltDark = Color(hex: 0xFF0F1D3A)
    public static let tableFeltMid = Color(hex: 0xFF162D56)
    public static let tableFeltRim = Color(hex: 0xFF234580)

    public static let canvas = Color(hex: 0xFFF8FAFC)
    public static let cardWhite = Color(hex: 0xFFFFFFFF)
    public static let surfaceSoft = Color(hex: 0xFFF1F5F9)
    public static let inkPrimary = Color(hex: 0xFF0F172A)
    public static let inkSecondary = Color(hex: 0xFF475569)
    public static let inkMuted = Color(hex: 0xFF64748B)
    public static let borderLight = Color(hex: 0xFFE2E8F0)

    public static let cardRed = Color(hex: 0xFFDC2626)
    public static let cardBlack = Color(hex: 0xFF0F172A)
}

public extension Color {
    init(hex: UInt32) {
        let a = Double((hex >> 24) & 0xFF) / 255.0
        let r = Double((hex >> 16) & 0xFF) / 255.0
        let g = Double((hex >> 8) & 0xFF) / 255.0
        let b = Double(hex & 0xFF) / 255.0
        self.init(.sRGB, red: r, green: g, blue: b, opacity: a)
    }
}

public enum BaiVietFonts {
    public static func body(size: CGFloat, weight: Font.Weight = .regular) -> Font {
        Font.custom("BeVietnamPro-Regular", size: size).weight(weight)
    }

    public static func heading(size: CGFloat) -> Font {
        Font.custom("BeVietnamPro-Regular", size: size).weight(.bold)
    }

    public static func mono(size: CGFloat, weight: Font.Weight = .semibold) -> Font {
        Font.custom("JetBrainsMono-Regular", size: size).weight(weight)
    }
}

public enum BaiVietMotion {
    /// Critically damped default spring (Apple Fluid Interfaces: response 0.35, damping 0.88)
    public static let uiSpring = Animation.spring(response: 0.35, dampingFraction: 0.88)
    /// Momentum / card flick spring (Apple Fluid Interfaces: bounce ~0.2)
    public static let cardFlickSpring = Animation.spring(response: 0.36, dampingFraction: 0.80)
    /// Snappy tactile press response
    public static let pressSpring = Animation.spring(response: 0.22, dampingFraction: 0.90)
    /// Reduced-motion gentle opacity cross-fade
    public static let reducedFade = Animation.easeOut(duration: 0.20)

    public static func preferred(_ animation: Animation, reduceMotion: Bool) -> Animation {
        reduceMotion ? reducedFade : animation
    }

    /// Apple's exponential-decay momentum projection: current + (v / 1000) * d / (1 - d)
    public static func projectMomentum(velocityPointsPerSecond v: CGFloat, decelerationRate d: CGFloat = 0.996) -> CGFloat {
        (v / 1000.0) * d / (1.0 - d)
    }

    /// Soft boundary rubber-banding
    public static func rubberband(overshoot: CGFloat, dimension: CGFloat = 180, constant: CGFloat = 0.55) -> CGFloat {
        (overshoot * dimension * constant) / (dimension + constant * abs(overshoot))
    }
}

public struct PressScaleButtonStyle: ButtonStyle {
    public var pressedScale: CGFloat

    public init(pressedScale: CGFloat = 0.965) {
        self.pressedScale = pressedScale
    }

    public func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .scaleEffect(configuration.isPressed ? pressedScale : 1.0)
            .opacity(configuration.isPressed ? 0.92 : 1.0)
            .animation(BaiVietMotion.pressSpring, value: configuration.isPressed)
    }
}

public struct ElevatedCardModifier: ViewModifier {
    public var cornerRadius: CGFloat
    public var background: Color
    public var borderColor: Color

    public init(
        cornerRadius: CGFloat = 20,
        background: Color = BaiVietColors.cardWhite,
        borderColor: Color = BaiVietColors.borderLight
    ) {
        self.cornerRadius = cornerRadius
        self.background = background
        self.borderColor = borderColor
    }

    public func body(content: Content) -> some View {
        content
            .background(background, in: RoundedRectangle(cornerRadius: cornerRadius, style: .continuous))
            .overlay(
                RoundedRectangle(cornerRadius: cornerRadius, style: .continuous)
                    .stroke(borderColor, lineWidth: 1)
            )
            .shadow(color: BaiVietColors.inkPrimary.opacity(0.05), radius: 10, x: 0, y: 4)
    }
}

public extension View {
    func baiVietCard(
        cornerRadius: CGFloat = 20,
        background: Color = BaiVietColors.cardWhite,
        borderColor: Color = BaiVietColors.borderLight
    ) -> some View {
        modifier(ElevatedCardModifier(cornerRadius: cornerRadius, background: background, borderColor: borderColor))
    }
}

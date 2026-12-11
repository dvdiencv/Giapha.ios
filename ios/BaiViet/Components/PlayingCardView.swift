import BaiVietCore
import SwiftUI

public struct PlayingCardView: View {
    public let card: PlayingCard
    public let isSelected: Bool
    public let isFaceDown: Bool
    public let width: CGFloat
    public let onTap: (() -> Void)?
    public let onFlickUpPlay: (() -> Void)?

    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var dragOffset: CGSize = .zero
    @State private var isPressed: Bool = false

    public init(
        card: PlayingCard,
        isSelected: Bool = false,
        isFaceDown: Bool = false,
        width: CGFloat = 56,
        onTap: (() -> Void)? = nil,
        onFlickUpPlay: (() -> Void)? = nil
    ) {
        self.card = card
        self.isSelected = isSelected
        self.isFaceDown = isFaceDown
        self.width = width
        self.onTap = onTap
        self.onFlickUpPlay = onFlickUpPlay
    }

    private var height: CGFloat { width * 1.42 }

    public var body: some View {
        Group {
            if isFaceDown {
                CardBackView(width: width, height: height)
            } else {
                faceUpView
            }
        }
        .offset(y: isSelected ? -16 : 0)
        .offset(dragOffset)
        .scaleEffect(isPressed ? 0.96 : 1.0)
        .animation(BaiVietMotion.preferred(BaiVietMotion.cardFlickSpring, reduceMotion: reduceMotion), value: isSelected)
        .animation(BaiVietMotion.preferred(BaiVietMotion.cardFlickSpring, reduceMotion: reduceMotion), value: dragOffset)
        .contentShape(Rectangle())
        .onTapGesture {
            onTap?()
        }
        .simultaneousGesture(flickGesture)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(isFaceDown ? "Lá bài úp" : "\(card.rank.label) \(card.suit.symbol)")
        .accessibilityAddTraits(.isButton)
    }

    private var faceUpView: some View {
        let suitColor = card.suit.isRed ? BaiVietColors.cardRed : BaiVietColors.cardBlack
        return ZStack {
            RoundedRectangle(cornerRadius: max(8, width * 0.14), style: .continuous)
                .fill(Color.white)
                .overlay(
                    RoundedRectangle(cornerRadius: max(8, width * 0.14), style: .continuous)
                        .stroke(
                            isSelected ? BaiVietColors.primaryBlue : Color(hex: 0xFFCBD5E1),
                            lineWidth: isSelected ? 2.4 : 1.1
                        )
                )
                .shadow(
                    color: isSelected
                        ? BaiVietColors.primaryBlue.opacity(0.35)
                        : Color.black.opacity(0.18),
                    radius: isSelected ? 8 : 4,
                    x: 0,
                    y: isSelected ? 6 : 2
                )

            VStack(spacing: 0) {
                HStack {
                    VStack(alignment: .leading, spacing: -1) {
                        Text(card.rank.label)
                            .font(.system(size: width * 0.28, weight: .heavy, design: .rounded))
                            .foregroundStyle(suitColor)
                        Text(card.suit.symbol)
                            .font(.system(size: width * 0.24))
                            .foregroundStyle(suitColor)
                    }
                    Spacer()
                }
                .padding(.top, width * 0.08)
                .padding(.horizontal, width * 0.10)

                Spacer(minLength: 0)

                Text(card.suit.symbol)
                    .font(.system(size: width * 0.44))
                    .foregroundStyle(suitColor.opacity(0.88))

                Spacer(minLength: 0)

                HStack {
                    Spacer()
                    Text(card.rank.label)
                        .font(.system(size: width * 0.20, weight: .bold, design: .rounded))
                        .foregroundStyle(suitColor.opacity(0.75))
                        .rotationEffect(.degrees(180))
                }
                .padding(.bottom, width * 0.07)
                .padding(.horizontal, width * 0.10)
            }
        }
        .frame(width: width, height: height)
    }

    private var flickGesture: some Gesture {
        DragGesture(minimumDistance: 12)
            .onChanged { value in
                guard onFlickUpPlay != nil, !isFaceDown else { return }
                let rawY = value.translation.height
                if rawY < 0 {
                    dragOffset = CGSize(width: value.translation.width * 0.22, height: max(rawY, -110))
                } else {
                    dragOffset = CGSize(
                        width: value.translation.width * 0.15,
                        height: BaiVietMotion.rubberband(overshoot: rawY, dimension: 80)
                    )
                }
            }
            .onEnded { value in
                guard let onFlickUpPlay, !isFaceDown else {
                    dragOffset = .zero
                    return
                }
                let projected = value.translation.height +
                    BaiVietMotion.projectMomentum(velocityPointsPerSecond: value.velocity.height, decelerationRate: 0.992)
                dragOffset = .zero
                if projected < -72 || value.translation.height < -48 {
                    onFlickUpPlay()
                }
            }
    }
}

public struct CardBackView: View {
    public let width: CGFloat
    public let height: CGFloat

    public init(width: CGFloat = 56, height: CGFloat = 79) {
        self.width = width
        self.height = height
    }

    public var body: some View {
        ZStack {
            RoundedRectangle(cornerRadius: max(7, width * 0.14), style: .continuous)
                .fill(
                    LinearGradient(
                        colors: [Color(hex: 0xFFB91C1C), Color(hex: 0xFF7F1D1D)],
                        startPoint: .topLeading,
                        endPoint: .bottomTrailing
                    )
                )
                .overlay(
                    RoundedRectangle(cornerRadius: max(7, width * 0.14), style: .continuous)
                        .stroke(Color.white.opacity(0.88), lineWidth: 1.5)
                )
                .shadow(color: Color.black.opacity(0.24), radius: 3, x: 0, y: 2)

            Canvas { ctx, size in
                let step = max(8.0, size.width / 6.0)
                var path = Path()
                var x = -size.height
                while x < size.width + size.height {
                    path.move(to: CGPoint(x: x, y: 0))
                    path.addLine(to: CGPoint(x: x + size.height, y: size.height))
                    path.move(to: CGPoint(x: x + size.height, y: 0))
                    path.addLine(to: CGPoint(x: x, y: size.height))
                    x += step
                }
                ctx.stroke(path, with: .color(Color.white.opacity(0.16)), lineWidth: 1)
            }
            .clipShape(RoundedRectangle(cornerRadius: max(5, width * 0.11), style: .continuous))
            .padding(4)

            RoundedRectangle(cornerRadius: max(4, width * 0.08), style: .continuous)
                .stroke(BaiVietColors.warmGold.opacity(0.6), lineWidth: 1)
                .padding(5)
        }
        .frame(width: width, height: height)
    }
}

public struct MiniCardBack: View {
    public init() {}

    public var body: some View {
        CardBackView(width: 20, height: 28)
    }
}

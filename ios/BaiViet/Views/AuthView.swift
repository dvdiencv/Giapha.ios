import BaiVietCore
import SwiftUI

public struct AuthView: View {
    @ObservedObject public var session: AppSessionViewModel

    public init(session: AppSessionViewModel) {
        self.session = session
    }

    public var body: some View {
        let s = session.strings
        ScrollView {
            VStack(spacing: 20) {
                HStack {
                    Spacer()
                    languagePills
                }

                VStack(spacing: 14) {
                    Image("img_hero_cards")
                        .resizable()
                        .scaledToFill()
                        .frame(height: 190)
                        .clipShape(RoundedRectangle(cornerRadius: 24, style: .continuous))
                        .overlay(
                            RoundedRectangle(cornerRadius: 24, style: .continuous)
                                .stroke(Color.white.opacity(0.6), lineWidth: 1.5)
                        )
                        .shadow(color: BaiVietColors.primaryBlue.opacity(0.18), radius: 16, x: 0, y: 8)

                    HStack(spacing: 10) {
                        Image("ic_baiviet_fg")
                            .resizable()
                            .scaledToFill()
                            .frame(width: 52, height: 52)
                            .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
                        VStack(alignment: .leading, spacing: 2) {
                            Text(s.appName)
                                .font(BaiVietFonts.heading(size: 26))
                                .foregroundStyle(BaiVietColors.inkPrimary)
                            Text(s.tagline)
                                .font(BaiVietFonts.body(size: 13))
                                .foregroundStyle(BaiVietColors.inkSecondary)
                        }
                        Spacer()
                    }
                }
                .padding(16)
                .baiVietCard(cornerRadius: 26)

                if !session.isFirebaseConfigured {
                    HStack(alignment: .top, spacing: 10) {
                        Image(systemName: "info.circle.fill")
                            .foregroundStyle(BaiVietColors.sunAmber)
                            .font(.system(size: 18))
                        Text(s.googleSignInMissingConfig)
                            .font(BaiVietFonts.body(size: 13))
                            .foregroundStyle(BaiVietColors.inkPrimary)
                    }
                    .padding(14)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .background(BaiVietColors.warmGold.opacity(0.14), in: RoundedRectangle(cornerRadius: 16, style: .continuous))
                    .overlay(
                        RoundedRectangle(cornerRadius: 16, style: .continuous)
                            .stroke(BaiVietColors.warmGold.opacity(0.4), lineWidth: 1)
                    )
                }

                if let err = session.authError, !err.isEmpty {
                    Text(err)
                        .font(BaiVietFonts.body(size: 13, weight: .semibold))
                        .foregroundStyle(BaiVietColors.crimsonPop)
                        .padding(12)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .background(BaiVietColors.crimsonPop.opacity(0.08), in: RoundedRectangle(cornerRadius: 12))
                }

                VStack(spacing: 12) {
                    Button {
                        session.signInWithGoogle()
                    } label: {
                        HStack(spacing: 10) {
                            if session.authBusy {
                                ProgressView()
                                    .tint(.white)
                            } else {
                                Image(systemName: "g.circle.fill")
                                    .font(.system(size: 20))
                            }
                            Text(s.signInWithGoogle)
                                .font(BaiVietFonts.body(size: 15, weight: .bold))
                        }
                        .foregroundStyle(.white)
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 15)
                        .background(
                            session.isFirebaseConfigured ? BaiVietColors.primaryBlue : BaiVietColors.inkMuted,
                            in: RoundedRectangle(cornerRadius: 16, style: .continuous)
                        )
                    }
                    .buttonStyle(PressScaleButtonStyle())
                    .disabled(session.authBusy || !session.isFirebaseConfigured)
                    .accessibilityIdentifier("google_signin_button")

                    Button {
                        session.enterOfflineGuestMode()
                    } label: {
                        HStack(spacing: 10) {
                            Image(systemName: "cpu.fill")
                                .font(.system(size: 18))
                            Text(s.offlineVsBot)
                                .font(BaiVietFonts.body(size: 15, weight: .bold))
                        }
                        .foregroundStyle(BaiVietColors.primaryBlue)
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 15)
                        .background(BaiVietColors.primaryBlue.opacity(0.10), in: RoundedRectangle(cornerRadius: 16, style: .continuous))
                        .overlay(
                            RoundedRectangle(cornerRadius: 16, style: .continuous)
                                .stroke(BaiVietColors.primaryBlue.opacity(0.30), lineWidth: 1)
                        )
                    }
                    .buttonStyle(PressScaleButtonStyle())
                    .accessibilityIdentifier("offline_guest_button")
                }

                Text(s.authDisclaimer)
                    .font(BaiVietFonts.body(size: 12))
                    .foregroundStyle(BaiVietColors.inkMuted)
                    .multilineTextAlignment(.center)
                    .padding(.top, 4)
            }
            .frame(maxWidth: 560)
            .padding(.horizontal, 18)
            .padding(.vertical, 20)
            .frame(maxWidth: .infinity)
        }
        .background(BaiVietColors.canvas.ignoresSafeArea())
    }

    private var languagePills: some View {
        HStack(spacing: 6) {
            langChip(code: "vi", label: "🇻🇳 Tiếng Việt")
            langChip(code: "en", label: "🇺🇸 EN")
        }
    }

    private func langChip(code: String, label: String) -> some View {
        let active = session.languageCode == code
        return Button {
            session.setLanguage(code)
        } label: {
            Text(label)
                .font(BaiVietFonts.body(size: 12, weight: active ? .bold : .medium))
                .foregroundStyle(active ? .white : BaiVietColors.inkSecondary)
                .padding(.horizontal, 12)
                .padding(.vertical, 7)
                .background(active ? BaiVietColors.primaryBlue : BaiVietColors.cardWhite, in: Capsule())
                .overlay(Capsule().stroke(BaiVietColors.borderLight, lineWidth: active ? 0 : 1))
        }
        .buttonStyle(PressScaleButtonStyle())
    }
}

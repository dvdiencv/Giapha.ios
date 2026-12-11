import AVFoundation
import BaiVietCore
import PhotosUI
import SwiftUI
import UIKit

public struct ProfileView: View {
    @ObservedObject public var session: AppSessionViewModel

    @State private var displayNameInput: String = ""
    @State private var selectedAvatarId: String = "lac_hong"
    @State private var selectedFrameId: String = "jade_classic"
    @State private var selectedTitleId: String = "tan_thu"
    @State private var showOnLeaderboard: Bool = true
    @State private var didSeedInitialProfile: Bool = false

    @State private var pickedPhotoItem: PhotosPickerItem?
    @State private var showCameraPicker: Bool = false
    @State private var adminTapCount: Int = 0

    public init(session: AppSessionViewModel) {
        self.session = session
    }

    public var body: some View {
        let s = session.strings
        let profile = session.myProfile
        let uid = session.currentUid ?? ""
        let playerCode = PublicProfile.playerCodeFor(uid)

        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                HStack {
                    Text(s.settings)
                        .font(BaiVietFonts.heading(size: 22))
                        .foregroundStyle(BaiVietColors.inkPrimary)
                        .onTapGesture {
                            adminTapCount += 1
                            if adminTapCount >= 7 {
                                adminTapCount = 0
                                session.showAdminPasswordPrompt = true
                            }
                        }
                    Spacer()
                }

                // Identity & Avatar Customization
                VStack(alignment: .leading, spacing: 14) {
                    HStack(spacing: 14) {
                        PlayerAvatarBadge(avatarId: selectedAvatarId, frameId: selectedFrameId, size: 68)
                        VStack(alignment: .leading, spacing: 4) {
                            Text(profile?.displayName.isEmpty == false ? profile!.displayName : "Người chơi")
                                .font(BaiVietFonts.heading(size: 18))
                            Text(session.currentEmail)
                                .font(BaiVietFonts.body(size: 12))
                                .foregroundStyle(BaiVietColors.inkSecondary)
                            Button {
                                UIPasteboard.general.string = playerCode
                                session.showToast("\(s.copyIdSuccess): \(playerCode)")
                            } label: {
                                HStack(spacing: 5) {
                                    Text("\(s.playerIdLabel): \(playerCode)")
                                        .font(BaiVietFonts.mono(size: 11.5, weight: .bold))
                                    Image(systemName: "doc.on.doc")
                                        .font(.system(size: 10.5))
                                }
                                .foregroundStyle(BaiVietColors.primaryBlue)
                                .padding(.horizontal, 10)
                                .padding(.vertical, 5)
                                .background(BaiVietColors.primaryBlue.opacity(0.10), in: Capsule())
                            }
                        }
                        Spacer()
                    }

                    Text(s.displayNameLabel)
                        .font(BaiVietFonts.body(size: 12.5, weight: .bold))
                    TextField(s.displayNameLabel, text: $displayNameInput)
                        .padding(11)
                        .background(BaiVietColors.surfaceSoft, in: RoundedRectangle(cornerRadius: 12))

                    Text(s.chooseAvatar)
                        .font(BaiVietFonts.body(size: 12.5, weight: .bold))

                    HStack(spacing: 10) {
                        PhotosPicker(selection: $pickedPhotoItem, matching: .images) {
                            Label(s.pickPhotoFromDevice, systemImage: "photo.on.rectangle")
                                .font(BaiVietFonts.body(size: 12.5, weight: .semibold))
                                .foregroundStyle(BaiVietColors.primaryBlue)
                                .frame(maxWidth: .infinity)
                                .padding(.vertical, 10)
                                .background(BaiVietColors.primaryBlue.opacity(0.10), in: RoundedRectangle(cornerRadius: 12))
                        }

                        Button {
                            openCameraWithPermissionCheck(s: s)
                        } label: {
                            Label(s.takePhoto, systemImage: "camera.fill")
                                .font(BaiVietFonts.body(size: 12.5, weight: .semibold))
                                .foregroundStyle(BaiVietColors.vividMint)
                                .frame(maxWidth: .infinity)
                                .padding(.vertical, 10)
                                .background(BaiVietColors.vividMint.opacity(0.12), in: RoundedRectangle(cornerRadius: 12))
                        }
                    }

                    LazyVGrid(columns: Array(repeating: GridItem(.flexible(), spacing: 8), count: 6), spacing: 8) {
                        ForEach(GameCatalog.avatars) { av in
                            let chosen = selectedAvatarId == av.id
                            Button {
                                selectedAvatarId = av.id
                            } label: {
                                Text(av.glyph)
                                    .font(.system(size: 24))
                                    .frame(height: 44)
                                    .frame(maxWidth: .infinity)
                                    .background(Color(hex: av.bgHex).opacity(chosen ? 0.25 : 0.10), in: RoundedRectangle(cornerRadius: 12))
                                    .overlay(
                                        RoundedRectangle(cornerRadius: 12)
                                            .stroke(chosen ? BaiVietColors.primaryBlue : Color.clear, lineWidth: 2)
                                    )
                            }
                            .buttonStyle(PressScaleButtonStyle())
                        }
                    }

                    Text(s.chooseFrame)
                        .font(BaiVietFonts.body(size: 12.5, weight: .bold))
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: 8) {
                            ForEach(GameCatalog.frames) { frame in
                                let unlocked = (profile?.points ?? 0) >= frame.requiredPoints
                                let active = selectedFrameId == frame.id
                                Button {
                                    if unlocked { selectedFrameId = frame.id }
                                } label: {
                                    VStack(spacing: 3) {
                                        Circle()
                                            .stroke(Color(hex: frame.borderHex), lineWidth: 3)
                                            .frame(width: 24, height: 24)
                                        Text(s.isVietnamese ? frame.nameVi : frame.nameEn)
                                            .font(BaiVietFonts.body(size: 11, weight: .semibold))
                                        Text(unlocked ? (s.isVietnamese ? "Mở" : "Open") : "\(frame.requiredPoints) pts")
                                            .font(BaiVietFonts.mono(size: 10))
                                            .foregroundStyle(BaiVietColors.inkMuted)
                                    }
                                    .padding(.horizontal, 10)
                                    .padding(.vertical, 8)
                                    .background(active ? Color(hex: frame.borderHex).opacity(0.14) : BaiVietColors.surfaceSoft, in: RoundedRectangle(cornerRadius: 12))
                                    .overlay(RoundedRectangle(cornerRadius: 12).stroke(active ? Color(hex: frame.borderHex) : Color.clear, lineWidth: 1.5))
                                }
                                .disabled(!unlocked)
                                .opacity(unlocked ? 1 : 0.55)
                            }
                        }
                    }

                    Text(s.chooseTitle)
                        .font(BaiVietFonts.body(size: 12.5, weight: .bold))
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: 8) {
                            ForEach(GameCatalog.titles) { t in
                                let unlocked = t.isUnlocked(profile: profile)
                                let active = selectedTitleId == t.id
                                Button {
                                    if unlocked { selectedTitleId = t.id }
                                } label: {
                                    VStack(alignment: .leading, spacing: 2) {
                                        Text("\(t.badge) \(s.isVietnamese ? t.nameVi : t.nameEn)")
                                            .font(BaiVietFonts.body(size: 12, weight: .bold))
                                        Text(s.isVietnamese ? t.unlockHintVi : t.unlockHintEn)
                                            .font(BaiVietFonts.body(size: 10.5))
                                            .foregroundStyle(BaiVietColors.inkMuted)
                                    }
                                    .padding(.horizontal, 11)
                                    .padding(.vertical, 8)
                                    .background(active ? BaiVietColors.primaryBlue.opacity(0.14) : BaiVietColors.surfaceSoft, in: RoundedRectangle(cornerRadius: 12))
                                    .overlay(RoundedRectangle(cornerRadius: 12).stroke(active ? BaiVietColors.primaryBlue : Color.clear, lineWidth: 1.5))
                                }
                                .disabled(!unlocked)
                                .opacity(unlocked ? 1 : 0.52)
                            }
                        }
                    }

                    Toggle(s.showOnLeaderboard, isOn: $showOnLeaderboard)
                        .font(BaiVietFonts.body(size: 14, weight: .medium))

                    Button {
                        session.saveProfile(
                            displayName: displayNameInput,
                            avatarId: selectedAvatarId,
                            frameId: selectedFrameId,
                            titleId: selectedTitleId,
                            showOnLeaderboard: showOnLeaderboard
                        )
                    } label: {
                        Text(s.saveProfile)
                            .font(BaiVietFonts.body(size: 15, weight: .bold))
                            .foregroundStyle(.white)
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 13)
                            .background(BaiVietColors.primaryBlue, in: RoundedRectangle(cornerRadius: 14))
                    }
                    .buttonStyle(PressScaleButtonStyle())
                }
                .padding(16)
                .baiVietCard(cornerRadius: 20)

                // Preferences & Sync Card
                VStack(alignment: .leading, spacing: 12) {
                    Text(s.languageLabel)
                        .font(BaiVietFonts.body(size: 13, weight: .bold))
                    FluidSegmentedControl(
                        options: [
                            ("vi", "🇻🇳 Tiếng Việt"),
                            ("en", "🇺🇸 English"),
                        ],
                        selection: Binding(
                            get: { session.languageCode },
                            set: { session.setLanguage($0) }
                        )
                    )

                    Toggle(isOn: Binding(
                        get: { session.userAccount?.notificationsEnabled ?? session.prefs.notificationsEnabled },
                        set: { session.setNotificationsEnabled($0) }
                    )) {
                        VStack(alignment: .leading, spacing: 2) {
                            Text(s.notificationsLabel)
                                .font(BaiVietFonts.body(size: 14, weight: .semibold))
                            Text(s.notificationsDesc)
                                .font(BaiVietFonts.body(size: 12))
                                .foregroundStyle(BaiVietColors.inkSecondary)
                        }
                    }

                    HStack(spacing: 10) {
                        Button {
                            session.sendTestNotification()
                        } label: {
                            Text(s.testNotification)
                                .font(BaiVietFonts.body(size: 13, weight: .semibold))
                                .foregroundStyle(BaiVietColors.primaryBlue)
                                .frame(maxWidth: .infinity)
                                .padding(.vertical, 11)
                                .background(BaiVietColors.primaryBlue.opacity(0.10), in: RoundedRectangle(cornerRadius: 12))
                        }

                        Button {
                            session.syncNow()
                        } label: {
                            Text(s.syncNow)
                                .font(BaiVietFonts.body(size: 13, weight: .semibold))
                                .foregroundStyle(BaiVietColors.vividMint)
                                .frame(maxWidth: .infinity)
                                .padding(.vertical, 11)
                                .background(BaiVietColors.vividMint.opacity(0.12), in: RoundedRectangle(cornerRadius: 12))
                        }
                    }
                }
                .padding(16)
                .baiVietCard(cornerRadius: 20)

                Button(role: .destructive) {
                    session.signOut()
                } label: {
                    Text(s.signOut)
                        .font(BaiVietFonts.body(size: 15, weight: .bold))
                        .foregroundStyle(BaiVietColors.crimsonPop)
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 14)
                        .background(BaiVietColors.crimsonPop.opacity(0.10), in: RoundedRectangle(cornerRadius: 16))
                }
                .buttonStyle(PressScaleButtonStyle())
            }
            .frame(maxWidth: 660)
            .padding(.horizontal, 16)
            .padding(.top, 10)
            .padding(.bottom, 96)
            .frame(maxWidth: .infinity)
        }
        .background(BaiVietColors.canvas.ignoresSafeArea())
        .onAppear { seedProfileIfNeeded() }
        .onChange(of: session.myProfile) { _ in seedProfileIfNeeded() }
        .onChange(of: pickedPhotoItem) { newItem in
            guard let newItem else { return }
            Task {
                if let data = try? await newItem.loadTransferable(type: Data.self),
                   let uiImage = UIImage(data: data),
                   let savedId = AvatarImageStorage.saveCustomAvatar(image: uiImage, uid: uid) {
                    selectedAvatarId = savedId
                    session.showToast(s.avatarUpdatedHint)
                } else {
                    session.showToast(s.photoLoadError)
                }
            }
        }
        .sheet(isPresented: $showCameraPicker) {
            CameraCapturePicker { uiImage in
                if let savedId = AvatarImageStorage.saveCustomAvatar(image: uiImage, uid: uid) {
                    selectedAvatarId = savedId
                    session.showToast(s.avatarUpdatedHint)
                }
            }
        }
    }

    private func seedProfileIfNeeded() {
        guard !didSeedInitialProfile, let p = session.myProfile else { return }
        displayNameInput = p.displayName
        selectedAvatarId = p.avatarId
        selectedFrameId = p.frameId
        selectedTitleId = p.titleId
        showOnLeaderboard = p.showOnLeaderboard
        didSeedInitialProfile = true
    }

    private func openCameraWithPermissionCheck(s: AppStrings) {
        guard UIImagePickerController.isSourceTypeAvailable(.camera) else {
            session.showToast(s.cameraPermissionDenied)
            return
        }
        let status = AVCaptureDevice.authorizationStatus(for: .video)
        switch status {
        case .authorized:
            showCameraPicker = true
        case .notDetermined:
            AVCaptureDevice.requestAccess(for: .video) { granted in
                Task { @MainActor in
                    if granted {
                        showCameraPicker = true
                    } else {
                        session.showToast(s.cameraPermissionDenied)
                    }
                }
            }
        default:
            session.showToast(s.cameraPermissionDenied)
        }
    }
}

private struct CameraCapturePicker: UIViewControllerRepresentable {
    let onCapture: (UIImage) -> Void
    @Environment(\.dismiss) private var dismiss

    func makeCoordinator() -> Coordinator {
        Coordinator(parent: self)
    }

    func makeUIViewController(context: Context) -> UIImagePickerController {
        let picker = UIImagePickerController()
        picker.sourceType = .camera
        picker.delegate = context.coordinator
        return picker
    }

    func updateUIViewController(_ uiViewController: UIImagePickerController, context: Context) {}

    final class Coordinator: NSObject, UINavigationControllerDelegate, UIImagePickerControllerDelegate {
        let parent: CameraCapturePicker
        init(parent: CameraCapturePicker) { self.parent = parent }

        func imagePickerController(_ picker: UIImagePickerController, didFinishPickingMediaWithInfo info: [UIImagePickerController.InfoKey: Any]) {
            if let img = info[.originalImage] as? UIImage {
                parent.onCapture(img)
            }
            parent.dismiss()
        }

        func imagePickerControllerDidCancel(_ picker: UIImagePickerController) {
            parent.dismiss()
        }
    }
}

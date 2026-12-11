import BaiVietCore
import SwiftUI

public struct AdminPasswordSheet: View {
    public let strings: AppStrings
    public let onUnlocked: () -> Void
    @Environment(\.dismiss) private var dismiss

    @State private var passcode: String = ""
    @State private var wrongPasscode: Bool = false

    public init(strings: AppStrings, onUnlocked: @escaping () -> Void) {
        self.strings = strings
        self.onUnlocked = onUnlocked
    }

    public var body: some View {
        NavigationStack {
            VStack(alignment: .leading, spacing: 14) {
                Text(strings.adminPasswordDesc)
                    .font(BaiVietFonts.body(size: 14))
                    .foregroundStyle(BaiVietColors.inkSecondary)

                SecureField(strings.adminPasswordHint, text: $passcode)
                    .keyboardType(.numberPad)
                    .padding(12)
                    .background(BaiVietColors.surfaceSoft, in: RoundedRectangle(cornerRadius: 12, style: .continuous))
                    .overlay(
                        RoundedRectangle(cornerRadius: 12, style: .continuous)
                            .stroke(wrongPasscode ? BaiVietColors.crimsonPop : BaiVietColors.borderLight, lineWidth: 1)
                    )

                if wrongPasscode {
                    Text(strings.adminWrongPassword)
                        .font(BaiVietFonts.body(size: 12.5, weight: .semibold))
                        .foregroundStyle(BaiVietColors.crimsonPop)
                }

                Button {
                    if passcode.trimmingCharacters(in: .whitespacesAndNewlines) == "11112026" {
                        dismiss()
                        onUnlocked()
                    } else {
                        wrongPasscode = true
                    }
                } label: {
                    Text(strings.adminUnlock)
                        .font(BaiVietFonts.body(size: 15, weight: .bold))
                        .foregroundStyle(.white)
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 13)
                        .background(BaiVietColors.primaryBlue, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
                }
                .buttonStyle(PressScaleButtonStyle())
                Spacer()
            }
            .padding(20)
            .navigationTitle(strings.adminPasswordTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(strings.cancel) { dismiss() }
                }
            }
        }
        .presentationDetents([.height(300)])
    }
}

public struct AdminPanelSheet: View {
    public let globalConfig: GlobalGameConfig
    public let strings: AppStrings
    public let onAddMission: (DailyMissionDef) -> Void
    public let onDeleteMission: (String) -> Void
    public let onSaveRankRules: (Int, Int64, [String: Int64]) -> Void
    @Environment(\.dismiss) private var dismiss

    @State private var tabIndex: Int = 0
    @State private var titleVi: String = ""
    @State private var titleEn: String = ""
    @State private var metric: String = "games"
    @State private var targetCount: String = "5"
    @State private var rewardPts: String = "30"
    @State private var difficultyTier: Int = 2

    @State private var minWinRate: String = ""
    @State private var minWinStreak: String = ""
    @State private var rankPointInputs: [String: String] = [:]

    public init(
        globalConfig: GlobalGameConfig,
        strings: AppStrings,
        onAddMission: @escaping (DailyMissionDef) -> Void,
        onDeleteMission: @escaping (String) -> Void,
        onSaveRankRules: @escaping (Int, Int64, [String: Int64]) -> Void
    ) {
        self.globalConfig = globalConfig
        self.strings = strings
        self.onAddMission = onAddMission
        self.onDeleteMission = onDeleteMission
        self.onSaveRankRules = onSaveRankRules
    }

    public var body: some View {
        NavigationStack {
            VStack(spacing: 12) {
                FluidSegmentedControl(
                    options: [
                        (0, strings.adminMissionsTab),
                        (1, strings.adminRankTab),
                    ],
                    selection: $tabIndex
                )
                .padding(.horizontal, 16)

                ScrollView {
                    if tabIndex == 0 {
                        missionsTabContent
                    } else {
                        rankRulesTabContent
                    }
                }
            }
            .background(BaiVietColors.canvas)
            .navigationTitle(strings.adminPanelTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button(strings.close) { dismiss() }
                }
            }
            .onAppear {
                minWinRate = "\(globalConfig.minWinRatePercent)"
                minWinStreak = "\(globalConfig.minWinStreak)"
                for tier in GameCatalog.ranks.dropFirst() {
                    let eff = globalConfig.rankMinPoints[tier.id] ?? tier.minPoints
                    rankPointInputs[tier.id] = "\(eff)"
                }
            }
        }
    }

    private var missionsTabContent: some View {
        VStack(alignment: .leading, spacing: 14) {
            VStack(alignment: .leading, spacing: 10) {
                TextField(strings.adminMissionTitleViHint, text: $titleVi)
                    .padding(10)
                    .background(BaiVietColors.surfaceSoft, in: RoundedRectangle(cornerRadius: 10))
                TextField(strings.adminMissionTitleEnHint, text: $titleEn)
                    .padding(10)
                    .background(BaiVietColors.surfaceSoft, in: RoundedRectangle(cornerRadius: 10))

                Text(strings.adminMissionMetricLabel)
                    .font(BaiVietFonts.body(size: 12, weight: .semibold))
                    .foregroundStyle(BaiVietColors.inkSecondary)

                Picker("", selection: $metric) {
                    Text(strings.adminMetricGames).tag("games")
                    Text(strings.adminMetricWins).tag("wins")
                    Text(strings.adminMetricChats).tag("chats")
                }
                .pickerStyle(.segmented)

                HStack(spacing: 10) {
                    TextField(strings.adminMissionTargetHint, text: $targetCount)
                        .keyboardType(.numberPad)
                        .padding(10)
                        .background(BaiVietColors.surfaceSoft, in: RoundedRectangle(cornerRadius: 10))
                    TextField(strings.adminMissionRewardHint, text: $rewardPts)
                        .keyboardType(.numberPad)
                        .padding(10)
                        .background(BaiVietColors.surfaceSoft, in: RoundedRectangle(cornerRadius: 10))
                }

                Stepper("\(strings.adminDifficultyLabel): \(difficultyTier)", value: $difficultyTier, in: 1...4)
                    .font(BaiVietFonts.body(size: 13, weight: .medium))

                Button {
                    let cleanVi = titleVi.trimmingCharacters(in: .whitespacesAndNewlines)
                    guard !cleanVi.isEmpty else { return }
                    let t = min(max(Int(targetCount) ?? 5, 1), 1000)
                    let r = min(max(Int64(rewardPts) ?? 30, 1), 1000)
                    let def = DailyMissionDef(
                        id: "custom_\(Int(Date().timeIntervalSince1970 * 1000))",
                        titleVi: cleanVi,
                        titleEn: titleEn.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? cleanVi : titleEn,
                        target: t,
                        rewardPoints: r,
                        metric: metric,
                        difficultyTier: difficultyTier
                    )
                    onAddMission(def)
                    titleVi = ""
                    titleEn = ""
                } label: {
                    Text(strings.adminAddMissionBtn)
                        .font(BaiVietFonts.body(size: 14, weight: .bold))
                        .foregroundStyle(.white)
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 12)
                        .background(BaiVietColors.primaryBlue, in: RoundedRectangle(cornerRadius: 12))
                }
                .buttonStyle(PressScaleButtonStyle())
            }
            .padding(14)
            .baiVietCard(cornerRadius: 16)

            Text(strings.adminCustomMissionsHeader)
                .font(BaiVietFonts.heading(size: 15))
                .foregroundStyle(BaiVietColors.inkPrimary)

            let existing = globalConfig.parsedCustomMissions()
            if existing.isEmpty {
                Text(strings.adminNoCustomMissions)
                    .font(BaiVietFonts.body(size: 13))
                    .foregroundStyle(BaiVietColors.inkMuted)
            } else {
                ForEach(existing) { m in
                    HStack {
                        VStack(alignment: .leading, spacing: 2) {
                            Text(strings.isVietnamese ? m.titleVi : m.titleEn)
                                .font(BaiVietFonts.body(size: 14, weight: .semibold))
                            Text("\(m.metric) • \(m.target) • +\(m.rewardPoints) pts")
                                .font(BaiVietFonts.body(size: 12))
                                .foregroundStyle(BaiVietColors.inkMuted)
                        }
                        Spacer()
                        Button(role: .destructive) {
                            onDeleteMission(m.id)
                        } label: {
                            Image(systemName: "trash")
                                .foregroundStyle(BaiVietColors.crimsonPop)
                                .padding(8)
                        }
                    }
                    .padding(12)
                    .baiVietCard(cornerRadius: 14)
                }
            }
        }
        .padding(16)
    }

    private var rankRulesTabContent: some View {
        VStack(alignment: .leading, spacing: 14) {
            VStack(alignment: .leading, spacing: 10) {
                Text(strings.adminMinWinRateHint)
                    .font(BaiVietFonts.body(size: 12.5, weight: .semibold))
                TextField("50", text: $minWinRate)
                    .keyboardType(.numberPad)
                    .padding(10)
                    .background(BaiVietColors.surfaceSoft, in: RoundedRectangle(cornerRadius: 10))

                Text(strings.adminMinWinStreakHint)
                    .font(BaiVietFonts.body(size: 12.5, weight: .semibold))
                TextField("5", text: $minWinStreak)
                    .keyboardType(.numberPad)
                    .padding(10)
                    .background(BaiVietColors.surfaceSoft, in: RoundedRectangle(cornerRadius: 10))

                Text(strings.adminRankThresholdsHeader)
                    .font(BaiVietFonts.heading(size: 14))
                    .padding(.top, 4)

                ForEach(Array(GameCatalog.ranks.dropFirst())) { tier in
                    HStack {
                        Text("\(tier.badge) \(strings.isVietnamese ? tier.nameVi : tier.nameEn)")
                            .font(BaiVietFonts.body(size: 13, weight: .medium))
                        Spacer()
                        TextField("\(tier.minPoints)", text: Binding(
                            get: { rankPointInputs[tier.id] ?? "\(tier.minPoints)" },
                            set: { rankPointInputs[tier.id] = $0 }
                        ))
                        .keyboardType(.numberPad)
                        .multilineTextAlignment(.trailing)
                        .frame(width: 96)
                        .padding(8)
                        .background(BaiVietColors.surfaceSoft, in: RoundedRectangle(cornerRadius: 8))
                    }
                }

                HStack(spacing: 10) {
                    Button {
                        minWinRate = "50"
                        minWinStreak = "5"
                        for tier in GameCatalog.ranks.dropFirst() {
                            rankPointInputs[tier.id] = "\(tier.minPoints)"
                        }
                        onSaveRankRules(50, 5, [:])
                    } label: {
                        Text(strings.adminResetDefaultsBtn)
                            .font(BaiVietFonts.body(size: 13, weight: .semibold))
                            .foregroundStyle(BaiVietColors.inkSecondary)
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 12)
                            .background(BaiVietColors.surfaceSoft, in: RoundedRectangle(cornerRadius: 12))
                    }

                    Button {
                        let wr = min(max(Int(minWinRate) ?? 50, 0), 100)
                        let ws = min(max(Int64(minWinStreak) ?? 5, 0), 50)
                        var overrides: [String: Int64] = [:]
                        for tier in GameCatalog.ranks.dropFirst() {
                            if let parsed = Int64(rankPointInputs[tier.id] ?? ""), parsed != tier.minPoints {
                                overrides[tier.id] = parsed
                            }
                        }
                        onSaveRankRules(wr, ws, overrides)
                    } label: {
                        Text(strings.adminSaveRankBtn)
                            .font(BaiVietFonts.body(size: 13, weight: .bold))
                            .foregroundStyle(.white)
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 12)
                            .background(BaiVietColors.primaryBlue, in: RoundedRectangle(cornerRadius: 12))
                    }
                }
                .padding(.top, 6)
            }
            .padding(14)
            .baiVietCard(cornerRadius: 16)
        }
        .padding(16)
    }
}

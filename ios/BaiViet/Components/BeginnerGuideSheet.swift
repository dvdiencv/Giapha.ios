import BaiVietCore
import SwiftUI

public struct BeginnerGuideSheet: View {
    public let strings: AppStrings
    @Environment(\.dismiss) private var dismiss

    public init(strings: AppStrings) {
        self.strings = strings
    }

    public var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 14) {
                    ruleSection(
                        title: strings.isVietnamese ? "1. Tiến Lên Miền Nam (13 lá)" : "1. Southern Thirteen (13 cards)",
                        body: strings.isVietnamese
                            ? "• Thứ tự nhỏ → lớn: 3 < 4 < ... < K < A < 2 (Heo), chất ♠ < ♣ < ♦ < ♥.\n• Bộ hợp lệ: Rác, Đôi, Sám (3 lá), Sảnh (≥3 lá, không chứa 2), Đôi thông (≥3 đôi liên tiếp), Tứ quý.\n• Chặt Heo: 3 đôi thông chặt 1 Heo; Tứ quý hoặc 4 đôi thông chặt đôi Heo.\n• Tới Trắng: Tứ quý Heo, Sảnh rồng 3→A, 6 Đôi, hoặc 5 Đôi thông.\n• Hỗ trợ phân hạng Nhất → Nhì → Ba → Bét đến khi còn 1 người."
                            : "• Rank order: 3 < ... < A < 2, suits ♠ < ♣ < ♦ < ♥.\n• Combos: Single, Pair, Triple, Straight (3+ cards without 2), Consecutive Pairs (3+ pairs), Four of a Kind.\n• Bombs beat 2s: 3 Consecutive Pairs beats one 2; Four of a Kind / 4 Consecutive Pairs beats a pair of 2s.\n• Match continues for 1st, 2nd, 3rd & Last."
                    )

                    ruleSection(
                        title: strings.isVietnamese ? "2. Sâm Lốc (10 lá)" : "2. Sam Loc (10 cards)",
                        body: strings.isVietnamese
                            ? "• So sánh theo giá trị bài (không phân biệt chất).\n• Sảnh cho phép A-2-3 hoặc Q-K-A; không được về cuối bằng lá 2 (Thối Heo).\n• Báo Sâm ở đầu ván: đánh hết bài mà không bị chặn sẽ thắng toàn bàn; bị chặn mất lượt ngay.\n• Tứ quý chặt được 1 lá Heo. Tự động cảnh báo Báo 1!"
                            : "• Compares strictly by card rank (suits ignored).\n• Straights allow A-2-3 or Q-K-A. Finishing on a 2 is prohibited.\n• Declare Sam on turn 0 to sweep the table, or get caught if any player blocks.\n• Four of a Kind bombs a single 2."
                    )

                    ruleSection(
                        title: strings.isVietnamese ? "3. Phỏm / Tá Lả (9–10 lá)" : "3. Phom / Ta La (9–10 cards)",
                        body: strings.isVietnamese
                            ? "• Mỗi lượt: Bốc nọc hoặc Ăn bài rác của người trước nếu ghép thành Phỏm (Sám cô 3–4 lá đồng hạng hoặc Sảnh đồng chất ≥3 lá, A tính 1 điểm).\n• Chọn bài trên tay và nhấn Hạ Phỏm hoặc chạm Phỏm trên bàn để Gửi bài.\n• Sau 4 vòng (hoặc hết nọc): tính tổng điểm bài rác, ai ít điểm nhất (trừ Móm) xếp hạng cao nhất."
                            : "• Each turn: Draw from deck or Claim the top discard if it completes a meld (3–4 same rank or 3+ suited sequence with Ace = 1).\n• Select cards to Lay Melds or tap an existing meld to Attach cards.\n• Lowest deadwood score after 4 rounds wins (Mom = no melds)."
                    )

                    ruleSection(
                        title: strings.isVietnamese ? "4. Ba Cây (3 lá 1–9)" : "4. Three Cards (3 cards 1–9)",
                        body: strings.isVietnamese
                            ? "• Dùng bộ bài 36 lá từ A (1) đến 9.\n• Tổng điểm lấy hàng đơn vị (10 hoặc 0 tròn là 10 điểm).\n• Sáp (3 lá cùng số) thắng mọi điểm thường. Bằng điểm xét chất ♦ > ♥ > ♣ > ♠.\n• Chạm vào từng lá bài úp để nặn bài hoặc nhấn Lật Bài ngay."
                            : "• Uses 36-card deck (A = 1 through 9).\n• Sum modulo 10 (0 counts as 10 pts). Trips (Sáp) beat all numeric totals; ties break by suit ♦ > ♥ > ♣ > ♠.\n• Tap face-down cards to peek one-by-one or press Reveal Cards."
                    )
                }
                .padding(16)
            }
            .background(BaiVietColors.canvas)
            .navigationTitle(strings.beginnerGuide)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button(strings.close) { dismiss() }
                }
            }
        }
    }

    private func ruleSection(title: String, body: String) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(title)
                .font(BaiVietFonts.heading(size: 16))
                .foregroundStyle(BaiVietColors.primaryBlue)
            Text(body)
                .font(BaiVietFonts.body(size: 13.5))
                .foregroundStyle(BaiVietColors.inkPrimary)
                .lineSpacing(4)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(14)
        .baiVietCard(cornerRadius: 16)
    }
}

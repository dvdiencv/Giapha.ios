# Bài Việt cho iOS (SwiftUI + XcodeGen + GitHub Actions)

Phiên bản iOS gốc (`ios/`) dùng chung **100% cơ sở dữ liệu Firebase Firestore, luật bài, xếp hạng và tài khoản** với bản Android (`project-519a8470-986b-467f-93e`, database `ai-studio-android-bivit-7304d724-5ac3-4277-a050-141ea4c9f853`).

---

## 1. Cấu trúc thư mục iOS

- `ios/BaiVietCore/` — Swift Package chứa toàn bộ logic thuần Swift (bộ bài, Tiến Lên Miền Nam, Sâm Lốc, Phỏm, Ba Cây, bot AI, Catalog hạng/nhiệm vụ/danh hiệu, SHA-256 `BVxxxxxx`, Song ngữ Việt/Anh) + XCTest.
- `ios/BaiViet/` — Ứng dụng SwiftUI iOS 16+ đầy đủ các màn hình: Đăng nhập Google, Chơi ngoại tuyến với Máy, Sới Bài, Chi tiết người chơi (biểu đồ tròn, lịch sử đấu dạng bảng, nhiệm vụ), Bạn bè (tìm theo ID/Tên), Bảng xếp hạng, Nhiệm vụ & Sự kiện, Hồ sơ & Cài đặt (7 chạm mở Bảng Quản Trị), Thông báo, Phòng chờ & Bàn chơi trực tuyến.
- `ios/project.yml` — File cấu hình XcodeGen tự sinh `BaiViet.xcodeproj`.
- `.github/workflows/ios-build.yml` — Quy trình GitHub Actions chạy trên máy ảo macOS (`macos-15`) để build ra file `.ipa` mà **không cần máy Mac**.

---

## 2. Cách tạo file `.ipa` khi bạn chưa có máy Mac

### Bước A — Bật ứng dụng iOS trên Firebase Console (để đăng nhập Google & chơi Online chung với Android)
1. Mở [Firebase Console](https://console.firebase.google.com/) → chọn dự án **`project-519a8470-986b-467f-93e`**.
2. Nhấn **Add app (Thêm ứng dụng) → iOS+**:
   - **Apple bundle ID:** `com.aistudio.baiviet.ios`
   - Tên gợi ý: `Bài Việt iOS`
3. Tải file **`GoogleService-Info.plist`** về máy.
4. Đặt file vừa tải vào đường dẫn `ios/BaiViet/GoogleService-Info.plist` *(hoặc mã hóa Base64 và lưu vào GitHub Secrets tên `IOS_GOOGLE_SERVICE_INFO_PLIST_B64` để không cần commit file cấu hình lên repo công khai)*.

> Lưu ý: Nếu bạn chưa thêm `GoogleService-Info.plist`, ứng dụng vẫn build ra `.ipa` thành công và **chơi Ngoại tuyến với Máy (4 trò chơi)** bình thường. Khi có `GoogleService-Info.plist`, đăng nhập Google & chơi Online chung với Android sẽ hoạt động đầy đủ.

### Bước B — Build `.ipa` tự động trên GitHub Actions (miễn phí trên máy ảo macOS)
1. Đẩy toàn bộ mã nguồn lên kho GitHub cá nhân của bạn (**Settings → Export / Push to GitHub** trong AI Studio hoặc `git push`).
2. Vào tab **Actions** trên GitHub → chọn workflow **`Build BaiViet iOS IPA`** → nhấn **Run workflow**.
3. Sau khoảng 5–8 phút, tải artifact **`BaiViet-iOS-unsigned-ipa`** (chứa `BaiViet-iOS-unsigned.ipa`).

### Bước C — Cài lên iPhone / iPad
Vì file từ cloud là `.ipa` chưa ký chứng chỉ Apple Developer trả phí, bạn có 2 cách cài từ máy Windows/Linux/Mac:
- **Sideloadly** hoặc **AltStore** (Windows/macOS, dùng Apple ID miễn phí, cắm cáp USB cài trực tiếp lên iPhone/iPad).
- Hoặc nếu bạn có **Apple Developer Account ($99/năm)**, thêm chứng chỉ `.p12` + Provisioning Profile để phát hành qua **TestFlight** hoặc **App Store**.

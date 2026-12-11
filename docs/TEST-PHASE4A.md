# Kiểm thử 0.4.0-alpha -> 0.4.1-alpha

Chỉ dùng hai bộ APK trong cùng ZIP. Không gỡ hoặc thay đổi DexAdvanced chính thức.
1. Gỡ Lab 0.3.0 nếu khác chữ ký. Cài 0.4.0-alpha/DexAdvancedLab-base.apk.
2. Settings > Create upgrade marker. Chụp lại marker và SHA-256 chữ ký.
3. Modules: cài A từ GitHub, mở thử, rồi gỡ A. Thử chọn APK B cho A: phải từ chối. Chọn 0.4.1-alpha/DexAdvancedLab-testmodule.apk cho A: Android phải từ chối vì sai versionCode. Chọn negative/DexAdvancedLab-testmodule-wrong-signer.apk cho A: Android phải từ chối dù package, split và versionCode đúng.
4. Ngắt mạng rồi cài A từ GitHub: báo lỗi, A vẫn chưa cài. Kết nối lại, cài A, hủy hộp thoại Android rồi cài lại. Nếu phiên còn treo, dùng Cancel pending session và thử lại.
5. Gỡ tất cả module A/B/C trước khi nâng cấp (không gỡ app chủ). Cài đè 0.4.1-alpha/DexAdvancedLab-base.apk qua trình quản lý tệp. Android phải hiện cập nhật ứng dụng; không gỡ Lab để ép cài.
6. Mở Settings: versionCode 5, marker giữ nguyên, chữ ký SHA-256 giữ nguyên. Cài lại A/B/C từ GitHub phiên bản mới.
7. Gỡ Lab bằng Android Settings khi A còn cài, kiểm tra Classic còn hoạt động. Thử cài riêng split A bằng trình cài đặt hệ thống khi không có Lab: phải từ chối.
Không tắt bảo vệ Android hoặc cấp Shizuku. Báo từng trường hợp lỗi. Chữ ký cố định giữa các lần build vẫn cần chủ repo cấu hình; bản này chỉ chứng minh hai phiên bản ký cùng khóa trong một lần CI.

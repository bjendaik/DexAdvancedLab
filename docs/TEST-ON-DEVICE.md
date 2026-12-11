# Hướng dẫn kiểm thử Phase 1 — DexAdvanced Lab

Đây là bản thử nghiệm, không phải DexAdvanced chính thức. Hai APK trong cùng artifact phải đi cùng nhau: cùng package, versionCode và chữ ký Lab. Chữ ký tạm thời thay đổi ở mỗi build; nếu đã cài Lab từ build khác, gỡ **chỉ Lab** trước khi cài mới. Giữ nguyên DexAdvanced Classic.

1. Tải và giải nén artifact. Cài DexAdvancedLab-base.apk từ trình quản lý tập tin Android. Chấp nhận quyền cài từ nguồn này nếu Android yêu cầu.
2. Mở DexAdvanced Lab. Overview phải hiện 0 module đã cài; menu không có Test Module.
3. Vào Modules > Cài đặt. Cho phép Lab cài APK từ nguồn này nếu được yêu cầu, quay lại và chọn DexAdvancedLab-testmodule.apk.
4. Khi trạng thái yêu cầu xác nhận xuất hiện, nhấn Xác nhận cài/gỡ và chấp nhận hộp thoại Android. Nếu Lab bị đóng do cập nhật package, mở lại.
5. Kiểm tra trạng thái Đã cài đặt, mở Test Module. Không có biểu tượng Test Module riêng trong launcher.
6. Quay về Lab > Modules > Gỡ cài đặt. Xác nhận thao tác. Mở lại Lab nếu cần. Test Module phải biến mất; Lab vẫn mở bình thường.
7. Gỡ Lab từ Settings Android; không gỡ Classic. Kiểm tra Classic vẫn hoạt động. Thử split một mình chỉ khi cần xác nhận Android từ chối.
8. Gửi lại ảnh chụp hoặc nội dung lỗi, phiên bản Android/One UI và bước xảy ra lỗi. Không tắt bảo vệ bảo mật của máy để ép cài.

Không cấp Shizuku; nguyên mẫu không dùng quyền này. Chưa kiểm thử trên thiết bị thật. Không sử dụng APK cho mục đích chính thức.

# Phase 2 — Kiểm thử trên Galaxy S24 Ultra

- Gỡ **chỉ DexAdvanced Lab 0.1.0-alpha** trước khi cài 0.2.0-alpha: bản trước dùng chữ ký tạm thời khác. Không gỡ DexAdvanced chính thức.
- Tải ZIP artifact phase2-test và cài DexAdvancedLab-base.apk.
- Vào Modules > Cài đặt từ GitHub. Cấp quyền cài APK từ Lab nếu cần rồi thử lại. Sau khi tải xong nhấn xác nhận và chấp nhận hộp thoại Android. Mở lại Lab nếu Android đóng app.
- Test Module phải xuất hiện trong Lab và mở được, không có biểu tượng riêng.
- Gỡ Test Module và thử cài lại từ GitHub; kiểm tra trạng thái cập nhật đúng.
- Ngắt mạng rồi thử cài: phải báo lỗi và không thay đổi module đã cài. Sau đó kết nối lại.
- Nếu tải GitHub không thành công, dùng Chọn APK thủ công với split cùng ZIP.
- Thử hủy xác nhận Android, rồi thử lại. Nếu tiến trình bị đóng lúc chờ, mở Lab và dùng Hủy phiên cài/gỡ nếu cần.
- Thử APK base hoặc APK khác qua chức năng chọn thủ công: phải bị từ chối.
- Gỡ Lab khi Test Module vẫn đang cài; kiểm tra không còn Lab. Không gỡ Classic. Thử cài split riêng không có Lab: Android phải từ chối.
- Không cấp Shizuku, không tắt bảo vệ hệ thống để ép cài. Báo lại kết quả và nội dung lỗi.

Online installation requires the separate catalog job to succeed. This is a public test module only, not a production release. Persistent Lab signing and cross-build updates are not verified yet.

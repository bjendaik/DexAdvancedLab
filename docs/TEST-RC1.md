# RC1 — DexAdvanced Lab 1.0.0-beta01 (versionCode 10)

Bản beta mô-đun hoá đầy đủ 7 module thật, **chưa được kiểm thử trên thiết bị bởi agent**. Chỉ coi là đạt khi chủ dự án xác nhận từng mục dưới đây trên Galaxy S24 Ultra/One UI.

## Chuẩn bị
- Giữ nguyên DexAdvanced Classic; không cài đè hoặc gỡ Classic.
- Gỡ bản Lab cũ nếu chữ ký khác build trước. APK trong cùng artifact phải cùng package, versionCode 10 và cùng chữ ký Lab.
- Bật Shizuku (ADB shell mode), cấp quyền cho Lab; kiểm tra Settings > Core hiển thị READY với UID 2000.
- APK tải từ artifact CI/catalog; không dùng file lẻ từ build khác.

## Cài đặt và vòng đời module
1. Cài `DexAdvancedLab-base.apk`; mở Lab. Overview phải báo chưa có module nào; menu chỉ hiện module đã cài.
2. Cài lần lượt `bypass`, `displaycontrol`, `phonemirror`, `multimonitor`, `dexweb`, `batterymonitor`, `displayinventory` trong Modules > Cài đặt.
3. Xác nhận từng module xuất hiện trong menu, không có biểu tượng launcher riêng.
4. Gỡ một module bất kỳ; module biến mất, host và các module còn lại vẫn chạy.
5. Force-stop Lab rồi mở lại; danh sách module đã cài và trạng thái Core phải đúng.
6. Khởi động lại máy; kiểm tra module không tự chạy quyền đặc biệt ngoài ý muốn.
7. Chỉ khi cần: thử cài một split đơn lẻ để xác nhận Android từ chối; gỡ Lab phải gỡ toàn bộ split.

## Kiểm tra từng module
- **Bypass (Battery Protection)**: đọc được mức pin/dòng sạc; bật và tắt giới hạn bảo vệ pin; theo dõi sạc có dây; trạng thái phục hồi sau khi rời màn hình và mở lại.
- **Display Control**: đọc mode/tần số quét hiện tại của màn hình ngoài và màn hình điện thoại; đổi độ sáng/DDC, tần số quét và tỉ lệ hiển thị; kiểm tra khôi phục giá trị khi dừng module hoặc rút cáp.
- **PhoneMirror**: bật mirror màn hình điện thoại; kiểm tra cử chỉ/chuột; PiP overlay; tắt màn hình DeX và đánh thức bằng sinh trắc học nếu có.
- **Multi Monitor**: quét và kết nối Miracast; bố trí con trỏ giữa hai màn hình; ngắt/kết nối lại không làm host crash.
- **DeX Web**: mở phiên web; kiểm tra truyền tệp và stream LAN; nút cấu hình màn hình ảo chỉ hoạt động khi đã cài Display Control, và báo rõ nếu thiếu.
- **Battery Monitor**: mở từ menu, dữ liệu pin cập nhật, không có foreground service tồn dư sau khi thoát.
- **Display Inventory**: liệt kê màn hình và mode; cắm/rút màn hình ngoài tự cập nhật; mở lại không lỗi.

## Xung đột và phục hồi
- Mở đồng thời hai module cùng yêu cầu một tài nguyên (ví dụ display mode và mirror); host phải từ chối hoặc nhường tài nguyên theo ResourceManager, không crash.
- Tắt Shizuku khi module đang chạy; module phải báo mất kết nối, không treo host.
- Thu hồi quyền Shizuku/thông báo; trạng thái phải cập nhật sau khi làm mới.
- Kiểm tra thông báo của Lab không lẫn với thông báo Classic.

## Cổng phát hành còn lại
- Chữ ký Lab cố định do chủ dự án quản lý và cập nhật chéo build giữ nguyên split.
- Kiểm thử thiết bị cho từng module quyền đặc biệt và xung đột tài nguyên.
- Không có mock module trong gói phát hành.
- Không merge `main`/phát hành chính thức nếu chưa có phê duyệt của chủ dự án.

# 1.0.0-beta02 — Module Center danh mục, tự mở và ghim

`versionCode 11`, nhánh `integration`.

## Thay đổi
- **Danh mục trong Module Center**: bộ lọc `Tất cả`, `Màn hình`, `Pin`, `S Pen`, `Khác`. Chế độ `Tất cả` nhóm module theo tiêu đề danh mục. Module chỉ đọc (Battery Monitor, Display Inventory) nằm trong danh mục tương ứng.
- **Tự mở sau khi cài**: sau khi Android xác nhận cài thành công, host tự mở module vừa cài. Với module chỉ đọc, host mở activity tương ứng. Nếu split chưa nạp được vào tiến trình hiện tại, host báo cần khởi động lại ứng dụng thay vì im lặng.
- **Tự ghim**: module vừa cài được thêm vào danh sách ghim để xuất hiện ngay trên thanh điều hướng.
- **Nút Ghim / Bỏ ghim**: mỗi module có giao diện hiển thị nút ghim (hoặc bỏ ghim) cạnh nút Mở và Gỡ.
- **Thanh điều hướng chỉ hiện module đã ghim**: module đã cài nhưng bỏ ghim vẫn dùng được từ Module Center, chỉ không chiếm chỗ trên thanh điều hướng. Lần đầu nâng cấp, các module đang cài được ghim một lần để giữ nguyên menu cũ.
- Trạng thái ghim lưu cục bộ trong SharedPreferences `lab`, không phụ thuộc catalog hay chữ ký.

## Kiểm tra cục bộ
- `:app:compileDebugJavaWithJavac`: thành công.
- `:app:assembleDebug -PincludeMockModules=false`: thành công.
- `:app:testDebugUnitTest`: thành công, gồm `ModuleCategoryTest` kiểm tra ánh xạ danh mục.
- `:app:lintDebug -PincludeMockModules=false`: thành công.
- `scripts/package-local.ps1`: tạo đủ 8 APK `versionCode 11`.

## Cần kiểm tra trên thiết bị thật
1. Cài bản beta02 và mở Module Center: thấy đủ 5 chip danh mục; chọn từng chip chỉ hiện module thuộc nhóm.
2. Cài một module còn thiếu: sau khi xác nhận Android, module tự mở, tự xuất hiện trên thanh điều hướng và hiện nhãn `Đã ghim`.
3. Bỏ ghim một module: mục đó biến mất khỏi thanh điều hướng nhưng vẫn mở được bằng nút `Mở` trong Module Center.
4. Ghim lại: mục xuất hiện lại trên thanh điều hướng.
5. Force-stop rồi mở lại: trạng thái ghim và danh mục còn đúng.
6. Cài Battery Monitor hoặc Display Inventory khi chưa có: activity tự mở sau khi cài.
7. Nếu module không tự mở do split chưa nạp, xác nhận thông báo yêu cầu khởi động lại và module có mặt sau khi mở lại.

## Kết quả emulator (Android 16 AVD, không phải thiết bị Samsung)
- Module Center hiển thị đủ chip `All / Display / Battery / S Pen`; chọn `Battery` chỉ còn card Battery protection.
- Card hiện nhãn `Installed · Pinned`; bỏ ghim thì thanh điều hướng mất mục `Battery protection`, nhãn đổi thành `Installed`, nút đổi thành `Pin`; ghim lại thì mục xuất hiện lại.
- Base-only hiển thị `0/8`; cài `dexweb` bằng `Choose local APK`, xác nhận với Android, tiến trình bị hệ thống dừng khi cài split; mở lại Lab thì trang DeX Web tự mở và mục DeX Web có trên thanh điều hướng. Không có fatal exception/ANR.
- Lỗi phát hiện và đã sửa trong quá trình test: yêu cầu tự mở bị `resolveRequestedPage(intent)` ghi đè bằng `null` trong `onCreate`; nay chỉ ghi đè khi intent thực sự chỉ định trang.
- Play Protect trên emulator chặn cài đặt cục bộ; đây là hạn chế môi trường test, không phải lỗi ứng dụng.

## CI (github.com/bjendaik/DexAdvancedLab)
- Run `48969336206`, commit `2376036`, kết quả `success`; job `build` và `catalog` đều đạt.
- Artifact `DexAdvancedLab-1.0.0-beta02`.
- Catalog: `lab-catalog/catalog/23760360d6553203beb7ca038e17773fe7c69db1-48969336206-1`; `hostVersionCode 11`, 7 module `1.0.0-beta02` (bypass, displaycontrol, phonemirror, multimonitor, dexweb, batterymonitor, displayinventory).
- Chữ ký host trong catalog beta02: `59eda6cdc006ca752fb5f7769a382bab90e11d2af4adee1fb8c2e31916961c54`. Khác với catalog beta01 (`2a1fbca6...`), nên bản cài beta01 từ CI phải gỡ trước khi cài beta02; cần xác nhận đây là chữ ký Lab cố định hiện hành.


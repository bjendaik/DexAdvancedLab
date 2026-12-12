# DexAdvancedLab

Môi trường nghiên cứu kiến trúc module của DexAdvanced. Không phải bản phát hành chính thức.

- Nguồn tham chiếu: [DexAdvanced 0.4.28](https://github.com/bjendaik/DexAdvanced/tree/4d8746107f163fc431af7ddc2b6485b7839d454d).
- Repository chính `bjendaik/DexAdvanced` và các nhánh, release, khóa ký của nó không được thay đổi bởi công việc trong Lab.
- Application ID dự kiến: `com.dexadvanced.app.lab`. Tên: DexAdvanced Lab.
- Giai đoạn đầu: thử nghiệm host và một Android Dynamic Feature tối giản, không yêu cầu Shizuku hoặc Samsung SDK. Chỉ khi kiểm thử cài/gỡ split thành công trên thiết bị thật mới chuyển các chức năng hiện có.
- Không tự phát hành APK; Lab chỉ tạo artifact thử nghiệm, dùng chữ ký thử nghiệm riêng.
- Nhánh main của Lab lưu nền tảng và tài liệu; core, standards, module/test, integration và baseline được quản lý riêng. Không tự merge vào main của dự án gốc.

Trạng thái: `1.0.0-beta02` (versionCode 11) đã hợp nhất 7 module thật trên nhánh `integration`; build, lint, unit test và smoke test emulator Android 16 đạt (`docs/RC1-EMULATOR.md`). Module Center có bộ lọc danh mục (Tất cả/Màn hình/Pin/S Pen/Khác), tự mở và tự ghim module vừa cài; chỉ module được ghim hiện trên thanh điều hướng. CI đã tạo artifact ký bằng khóa Lab cố định và ghi catalog (`docs/RC1-RESULTS.md`). **Chưa kiểm thử trên thiết bị Samsung**; checklist ở `docs/TEST-RC1.md`.

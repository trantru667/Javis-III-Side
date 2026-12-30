# Javis III Side

Trợ lý AI cho Android 14 trở lên, kiến trúc ARM64. Bản Side dùng mã gói `vn.javis.iii.side`, có thể cài song song với Javis III. Dự án phát triển độc lập từ [Eta 4.0.3 của Mangi-11](https://github.com/Mangi-11/Eta/tree/35bacb1b00c5e8303b7651d520c2c5b86ccdecdf) theo [GNU GPL v3](LICENSE).

[Hướng dẫn tiếng Việt](README-VI.md) · [Đánh phiên bản và đóng gói](.github/RELEASING.md) · [Tài liệu Eta](README_ETA.md) · [English](README_EN.md)

## Chọn cách điều khiển

- **Màn hình chính**. Trong Cài đặt, tìm nhóm Công cụ và tắt **Màn hình ảo chạy nền**. Bật **Trợ lý Javis III Side** trong Trợ năng của Android. Giao việc trong chat khi sẵn sàng để Agent tương tác với ứng dụng ở phía trước. Tránh chạm đồng thời với Agent.
- **Màn hình ảo**. Trên máy hỗ trợ root hoặc LSPosed, mở chat, vuốt từ cạnh trái và chọn **Màn hình ảo**. Mở ứng dụng, thao tác tay, rồi giao việc trong cùng chat. Khả năng chạy và cách ly ứng dụng phụ thuộc vào Android và ROM. Bản 4.2.8 chưa hỗ trợ Shizuku.

Quyền Trợ năng cho phép đọc giao diện và thực hiện cử chỉ. Khi giao việc, nội dung quan sát được có thể gửi đến nhà cung cấp AI bạn chọn. Đóng nội dung nhạy cảm trước khi thử.

## Kiểm tra và phát hành

Xem phiên bản trong [version.properties](version.properties). GitHub Actions kiểm tra APK và tự tạo tag khi bản trên `main` đạt kiểm tra. Pull request chỉ chạy kiểm tra. Tải báo cáo ngắn và APK thử ở mục **Actions** của kho. APK thử dùng khóa tạm cho từng lần chạy. Giữ nguyên ứng dụng có dữ liệu đang dùng và chỉ cài APK cập nhật đã ký bằng đúng khóa Side.

Đường đóng gói Side biên dịch phần Java, áp dụng các thay đổi trong `javis/` lên APK Eta 4.0.3 đã kiểm tra SHA-256 và xác minh đầu ra. Nếu sửa Kotlin, cần kiểm tra thêm bản Gradle và cập nhật đường đóng gói tương ứng. Xem [quy trình kiểm tra](README-VI.md#tự-động-kiểm-tra-với-github-actions).

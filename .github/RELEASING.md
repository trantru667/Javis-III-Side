# Phát hành Javis III Side

Nguồn ban đầu là Side 4.2.8, mã Android 2026123009. Tệp `version.properties` cung cấp số phiên bản cho tên APK, nhãn trong ứng dụng, manifest và kiểm tra đầu ra.

## GitHub Actions

1. Khi thay đổi trong `app/`, `javis/`, `version.properties` hoặc workflow được đẩy lên `main`, tác vụ `build` tính phiên bản, kiểm thử và đóng gói. Có thể dùng **Actions → Javis III Side → Run workflow** trên `main` để khởi động thủ công. Các pull request vào `main` cũng được kiểm tra.
2. Sau khi kiểm tra đạt, riêng tác vụ `tag` trên `main` của `trantru667/Javis-III-Side` mới có quyền ghi. Lần đầu tạo `v4.2.8`. Mỗi lần tiếp theo tăng số cuối và mã Android lên một, ví dụ `v4.2.9` và `2026123010`. Khi cần nâng phiên bản lớn hơn, sửa `versionName` trước khi hợp nhất. Có thể giữ nguyên `versionCode` để quy trình tự tăng.
3. Tác vụ kiểm tra lại phiên bản đã đóng gói và đầu nhánh trước khi ghi. Nếu cần đổi tệp, Git tạo một commit chỉ chứa `version.properties`, rồi đẩy commit và tag cùng lúc. Sau đó cập nhật bản cục bộ bằng `git pull --ff-only`. Không dùng force push. Chạy lại trên commit đã có tag sẽ giữ số cũ. Tác vụ lỗi, pull request và bản đã bị thay thế không ghi tag. Nếu bỏ qua do có commit tài liệu mới, chạy lại trên đầu nhánh từ **Actions**.
4. Nếu chính sách kho chặn bot đẩy lên `main`, kiểm tra quyền ghi của GitHub Actions và quy tắc bảo vệ nhánh. Phiên bản chỉ được ghi nhận khi tag đã xuất hiện. Khôi phục mã bằng một commit mới, giữ nguyên tệp phiên bản và lịch sử tag.

## Kiểm tra tại máy

Từ thư mục gốc, chạy `python3 javis/test-versioning.py` để mô phỏng Git bằng hai kho tạm cục bộ. Chạy `bash javis/ci.sh` trên Linux x86-64 có Java 21, Python 3, lxml, ripgrep, curl và unzip. Đầu ra ở `ci-result/`. Quy trình tải các phụ thuộc có mã băm cố định. Có thể đặt `JAVIS_OFFLINE_INPUTS` tới thư mục chứa đủ năm tệp khớp với `javis/ci.sh`.

## Ký APK

Báo cáo, mã SHA-256, APK chưa ký và APK dùng khóa thử được lưu 5 ngày trong Actions. Kho công khai có thể cho người khác tải các tệp này. Khóa phát hành, tài khoản AI và dữ liệu trên điện thoại không cần cho CI. Tag ghi nhận bản mã vượt kiểm tra tự động. Việc ký APK cập nhật bằng khóa Side cũ và kiểm tra trên điện thoại được thực hiện riêng. Không cài đè bản đang dùng bằng tệp `CI-only.apk`.

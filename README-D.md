# Javis III Side 4.2.9-D — Experimental branch

Base: the published 4.2.8 Side source. This branch does not rewrite `main`, and its CI never creates main release tags. Increment the patch number with the `-D` suffix for subsequent D trials. App ID `vn.javis.iii.side.d` allows a separate installation; use a consistent D signing key for updates. CI's temporary test key is **not** an update key.

## Tiếng Việt — kiểm tra trên điện thoại

1. Mở Javis III Side D, bật chức năng màn hình ảo và **Trợ năng riêng của bản D**. Không yêu cầu root để thử API chuẩn.
2. Vuốt mở thanh bên → **Màn hình ảo** → **Kiểm tra bằng Javis**. Thử chạm nút đếm trên màn hình phụ; so sánh số đếm, thu nhỏ/phóng lại. Không dùng tài khoản, Gemini hay GPT cho phép thử này.
3. Nếu thành công, chọn **Thử không root**, mở một ứng dụng thông thường do bạn chọn. Android có thể từ chối ứng dụng khác trên màn hình không đáng tin cậy; `APP_LAUNCH_DENIED` / `APP_LAUNCH_FAILED` khác với `STANDARD_CREATE_FAILED`. `TARGET_NOT_OBSERVED` nghĩa là đã tạo màn hình nhưng không xác nhận được cửa sổ ứng dụng qua Trợ năng.
4. Bản thử chỉ cho phép quan sát Agent khi đúng display ID, phiên và cửa sổ gói đích được xác nhận; các thao tác tự động (nhập, bấm, mở app, chuyển màn hình) bị khóa cho phiên không root. Chạm thủ công trên khung gốc chỉ gửi qua Trợ năng tới màn hình đã xác nhận. Không có đường tự động sang màn hình chính. Nếu màn hình biến mất, mở lại chế độ gốc hoặc thử lại; không đưa dữ liệu nhạy cảm vào bài thử.

Chế độ gốc Root/LSPosed vẫn dùng đường code cũ. API Android thông thường không bảo đảm focus hoặc bàn phím riêng; ROM có thể từ chối hiển thị, cảm ứng hoặc đưa ứng dụng ra nơi khác. Ghi nhận test thực tế tách biệt với các bài mô phỏng CI.

### Build

The D workflow uses the existing pinned Eta 4.0.3 repack and the same versioned dependencies. It runs package/signature/resource and legacy session checks plus the rootless adapter mock tests. No credential is included. CI signs with a temporary test key and provides an unsigned APK for a separately controlled signing key. No automated publishing/merge into main.

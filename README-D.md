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

## 4.2.10-D · Shizuku ADB experiment
- Branch-only signed upgrade from D; main/Root/LSPosed and previous standard API experiments stay intact.
- In the chat sidebar choose **Màn hình ảo → Shizuku · ADB không root → Kiểm tra bằng Javis → Kết nối & kiểm tra**. Start Shizuku (or a compatible Shizuku+ service) via user-authorised Wireless Debugging first. The provider uses the pinned official 13.1.5 API; Sui/root is disabled and UID 0 rejected.
- Test panel is a manual live TextureView, independent of the pinned Agent stage; it requires actual shell permission and verified trusted / own-focus / no-steal flags. Android must approve the launch, and Accessibility must confirm that the selected package is visible on that exact positive display ID. Tap the benign counter first; third-party app trials only unlock after this succeeds within the same app process. No model calls. No keyboard/IME claim and no agent GUI actions while the test panel is active.
- No system file, secure settings, AppOps, or root commands are issued by the Shizuku service. It accepts only its own app, uses no arbitrary command interface, releases on close/client death and at a 10-minute limit, and does not request always-unlocked or secure/mirroring flags. Permission denial is reported without falling back to display 0 or requesting su.
- Side dialogs use one rounded palette and follow the live host bars for dark/light + system accent; this native approximation is not a full Compose rewrite. Android's exact runtime appearance and actual Shizuku+ compatibility on API 37 need handset testing.
- Codes: `SHIZUKU_OFFLINE`, `SHIZUKU_NOT_ADB`, `SHIZUKU_DENIED`, `SERVICE_TIMEOUT`, `SHELL_NO_TRUSTED_PERMISSION`, `ANDROID_DENIED_DISPLAY`, `FOCUS_ISOLATION_UNVERIFIED`, `APP_LAUNCH_DENIED`, `TARGET_NOT_OBSERVED`. Report the literal code.
- Dependency upstream: https://github.com/RikkaApps/Shizuku-API (MIT). The official API, provider, aidl and shared Maven AARs are hash-pinned in javis/pilot-build.sh; no manager APK or privileged shell files are bundled.

## 4.2.11-D · Keep the selected backend and detach preview
- Saves the last explicitly selected Root / API standard / Shizuku backend to app preferences. Default for fresh installs is Root/LSPosed; the preference is only a radio choice, never a root grant, permission request, or auto-launch. Reopening or process restart restores selection.
- Shizuku uses the same proven ADB display creation flags and counter-checked input policy as 4.2.10-D. The image producer now belongs to the session (persistent ImageReader surface, bounded draining and sampled local bitmap preview), not the window. Home / hide stops preview interaction, leaves the display alive, and shows the newest sampled frame on return. The sidebar restores the manual panel. Explicit Close releases the display. No agent or IME automation yet.
- While the user-initiated session runs, a visible foreground service requests process retention and provides a notification with a Close action. If not allowed, the panel reports that background hold is unavailable. Keep within the existing ten-minute server lease; display loss, Shizuku revocation or service loss stops the session. Process loss releases the display through the existing binder death lease. No secure settings edits, root, new permission request, or lockscreen bypass.
- Do not stop a valid display merely because accessibility windows temporarily disappear during Home/return. Mark input paused until the exact display and target package are confirmed again. Intentional teardown no longer overwrites the first fault with SERVICE_DISCONNECTED; stale connection callbacks are fenced by Attempt identity. No retry to the phone's default display.
- Real device 4.2.10-D evidence: Display #19 rendered and counter received seven manual taps; preview became blank after Home/return. 4.2.11-D fixes the identified lifecycle coupling. New hold/restoration still requires on-device verification.

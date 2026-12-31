# Javis III Side 4.2.17-D — Experimental branch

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

## 4.2.12-D · Landscape preset and explicit HyperOS launch-dialog handoff
- Select **Dọc 720×1280** or **Ngang 1280×720** before connecting. Initially infer declared landscape orientation from the selected Activity; user choice is stored per component. Screen dimensions are immutable within the opened display; close and reconnect to change preset. Preview FIT_CENTER and touch mapping use actual selected dimensions; taps outside letterbox or if logical size/rotation cannot be verified are refused, not remapped to the phone. This remains a tap-only trial, not full game controls, keyboard or agent.
- HyperOS 4 device evidence: third-party launch of SAHHT SL reached a system "Đã kích hoạt khởi chạy" question on Display #24 while target verification was paused. In **Xử lý popup quyền**, explicitly arm one manual tap for up to 20 seconds, only if Accessibility identifies the actual system launch dialog on the positive session display, initiating app and selected target are present, and exact user-selected action bounds are verified. Revalidate window, package, coordinates and occlusion before dispatch. The user chooses the button physically; no automatic acceptance, no blanket grants, no commands, no bypass of an Android rejection. Agent remains locked. Unsupported/unexposed prompts stay blocked.
- **Quyền HyperOS** offers official app details for Javis or the selected app, plus the standard manage-applications page. Choosing one is an explicit user handoff on the primary screen so the user can manage official ROM settings. No claim of a global allow-all setting and no private AppOps changes. If manual gesture is rejected, open the settings handoff; do not circumvent system protections.
- ADB backend, persistent frames and bounded foreground session from 4.2.11-D are preserved. On-device HyperOS dialog recognition and landscape game rendering/input remain to be tested.

## 4.2.13-D · Separate the launch question from the preview
- On a third-party launch, validate the selected positive display, dismiss only the Javis preview panel, then start the selected activity with its original display ID. The persistent Surface/foreground session remains alive. The phone stays on Javis; if HyperOS asks on the physical display, the user handles it there directly, then opens **Màn hình ảo** again. Do not press Home merely to expose the question. The internal Javis counter test still stays visible.
- For the first 30 seconds while the initiating Javis activity remains started, observe the primary display and selected virtual display separately through Accessibility. Read only known installed system-package windows, recognize the exact source/target launch question and known action labels; record only display ID, recognized package/window ID, window counts and whether the question matched. No screenshot, text log, other app content or main-screen input is collected/injected. Missing Accessibility evidence is unknown, not proof of no popup. The panel presents the latest observed location and first observed match for each display.
- Use **Quyền HyperOS → Xem màn chính** (or the header minimize icon) to expose the physical screen without ending the virtual session. Official Javis/target app settings remain available. The header minus and cross icons replace the large Hide/Close buttons, retaining accessible labels and original session actions.
- No new permissions, no automatic acceptance or denial, no launch on display zero and no change to Shizuku, landscape mapping, the ten-minute lease or original root mode. The OEM prompt location requires a real HyperOS 4 test; an image embedded in the virtual preview cannot establish its Android window ID.

## 4.2.14-D · Shizuku Agent backend (bounded first integration)
- Selecting Shizuku/ADB in the existing sidebar now selects the Agent route as well. Root/LSPosed remains the original path when explicitly chosen; a selected or active Shizuku session never falls back to display 0 for GUI tools.
- First run after process restart: test the internal counter in Shizuku mode, tap successfully, close the test. In the same chat, ask Agent to open an installed app by name/package. If no session exists and Javis is foreground, a local app-specific panel appears; **Kết nối cho Agent** grants session-local read/tap consent, then creates the same bounded positive-display Shizuku session. The user handles any native HyperOS permission question directly. Alternatively open the app manually from the sidebar and check **Cho Agent đọc nội dung và chạm trong ứng dụng này**. Reuse only the exact app/session/chat, without launching another app or granting any system permissions. If the user does not confirm in 25s, the tool returns confirmation required; after confirmation, send a follow-up task in the same chat.
- The post-authorization GUI adapter routes launch_app, get_current_context, observe_screen (bounded target-window accessibility nodes, not screenshot), tap/tap_element (fresh observed clickable node, unchanged bounds/label, exact positive display, checked occlusion and completion). Password/editable values are excluded. A manual touch, release_gui, consent revocation or session loss invalidates the previous observation. Each tap requires a new observation. No main-screen fallback, permission clicks from Agent, keyboard, clipboard, swipe, app handoff or automatic system changes; unsupported visual operations return an explicit error. Original non-GUI tools unchanged. Positive display and target window must be verified even when the preview is hidden.
- Session stays alive with the existing hold notification and ten-minute lease; close/minimize controls retained. Backend selection and per-app orientation settings are preserved. Actual Agent launch and touch must be tested on Android 17/HyperOS 4; build checks do not establish device behavior.

## 4.2.15-D · Kiểm tra Agent trên màn hình Shizuku

1. Sau khi kết nối như bản 4.2.14-D, dùng một ứng dụng thử có nút bấm đơn giản. Trong cùng chat, yêu cầu Agent quan sát và chạm một nút. Kết quả `observe_screen` có `ui_nodes` và `observation_id`. Lệnh `tap_element` dùng đúng cặp ID và chỉ số nút. Lệnh `tap` nhận tọa độ `screen` hoặc `normalized` từ 0 đến 999.
2. Chạm tay, đổi lượt điều khiển hoặc gọi `release_gui`. Thử dùng lại kết quả quan sát cũ. Agent phải từ chối và yêu cầu quan sát lại. Sau `release_gui`, tác vụ khác có thể nhận quyền điều khiển, còn màn ảo vẫn thuộc chat ban đầu.
3. Thử cả dọc và ngang, ẩn bảng, mở lại và đóng phiên khi Agent đang đọc. Kiểm tra hình ảnh và độ trễ trên máy. Bản này duyệt cây Trợ năng trên luồng Agent, dùng lại bitmap trung gian và bỏ bước chép từng hàng khi dữ liệu ảnh liền nhau.

APK từ CI dùng khóa tạm. Chỉ cài cập nhật lên bản D cũ khi chữ ký trùng khớp.

## 4.2.16-D · Mở Gemini trên màn ảo

1. Trong đúng bản Javis đang dùng, bật Trợ năng và **Màn hình ảo chạy nền**. Chọn **Màn hình ảo → Shizuku · ADB không root → Kiểm tra bằng Javis**. Kết nối, chạm bộ đếm rồi đóng phiên kiểm tra. Mỗi bản cài riêng có dữ liệu và quyền riêng.
2. Trong chat hiện tại, yêu cầu Agent mở Gemini trên màn ảo. Chọn **Kết nối cho Agent** nếu được hỏi. Xử lý popup HyperOS bằng tay. Có thể mở Gemini từ thanh bên và bật quyền cho Agent trong cùng chat.
3. Kiểm tra kết quả gốc của `launch_app`. Chỉ xác nhận khi có `backend=shizuku_adb`, `display_id>0` và `launch_status=window_observed`. Nếu Google hiển thị Gemini, cửa sổ của gói Google trên chính màn đó phải có tiêu đề chính xác `Gemini` hoặc `Google Gemini`. Đổi gói, cửa sổ hoặc thao tác tay làm mất hiệu lực của lần chạm đã chuẩn bị.

| Mã trả về | Cách xử lý |
| --- | --- |
| `SHIZUKU_CHAT_REQUIRED` | Mở lại đúng cuộc trò chuyện trước khi giao tác vụ. |
| `SHIZUKU_SELF_TEST_REQUIRED` | Chạm bộ đếm trong phiên kiểm tra rồi đóng phiên đó. |
| `SHIZUKU_CONFIRMATION_REQUIRED` | Xác nhận kết nối và quyền cho Agent trong bảng Shizuku. |
| `SHIZUKU_LAUNCH_UNCONFIRMED` | Kiểm tra cửa sổ, Trợ năng, thông báo giữ phiên và popup HyperOS. Không gửi lại lệnh mở khi chưa kiểm tra. |
| `VIRTUAL_LAUNCH_BLOCKED` | Xem `canvas_reason`. Đường Root / LSPosed đã dừng trước khi mở trên màn chính. Kiểm tra chế độ đã chọn trong bản cài này. |

Chế độ Shizuku từ chối yêu cầu `main`. Trên đường Root / LSPosed, lệnh `virtual` không tự chuyển về màn chính. Với `auto`, Javis dừng khi thiếu backend hoặc khi mở màn ảo thất bại. Chế độ này vẫn cho phép các trường hợp chủ động dùng màn chính như tắt màn ảo, gói chỉ hỗ trợ màn chính hoặc ứng dụng đã ở trước mặt người dùng.

## 4.2.17-D · Kiểm tra popup HyperOS

1. Chọn **Shizuku · ADB không root → Kiểm tra bằng Javis → Kết nối & kiểm tra**. Nếu có hình nhưng thiếu cửa sổ, bấm **Đọc lại cửa sổ**. Nút này chỉ làm mới dữ liệu Trợ năng. Chạm **Chạm thử**, kiểm tra số đếm tăng rồi đóng phiên.
2. Mở Gemini trong cùng chat. Javis giữ bảng trên màn chính và tạo một cửa sổ riêng trên màn ảo. Nếu sau 6 giây Trợ năng chưa xác nhận được cửa sổ Javis trên đúng màn đó, Javis dừng trước khi gửi lệnh mở Gemini.
3. Nếu HyperOS hỏi trên màn ảo, bấm **Xử lý popup quyền** rồi tự chạm lựa chọn trong 20 giây. Nếu câu hỏi xuất hiện trên điện thoại, tự xử lý trực tiếp. Agent không chọn quyền. Khi chưa xác minh được nút, Javis giữ khóa cảm ứng.
4. Kiểm tra màn chính có còn ở Javis, cửa sổ Gemini có được xác nhận và số lần mở có đúng một lần. Ẩn rồi hiện lại bảng để kiểm tra trạng thái hiện tại. Đóng phiên để giải phóng màn ảo.

`SHIZUKU_WINDOWS_UNAVAILABLE` báo thiếu dữ liệu cửa sổ. `SHIZUKU_USER_ACTION_REQUIRED` báo đã nhận diện câu hỏi của hệ thống. Không gửi lại lệnh mở khi còn popup. Cần kiểm chứng vị trí popup và thao tác chạm trên ROM của máy thật.

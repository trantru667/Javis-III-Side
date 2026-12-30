# Javis III Side 4.2.8 · Kiểm tra lỗi mở màn hình ảo

Bản sửa đổi ngày 30/12/2026 trên nền [Mangi-11/Eta 4.0.3](https://github.com/Mangi-11/Eta/releases/tag/v4.0.3), từ commit `35bacb1b00c5e8303b7651d520c2c5b86ccdecdf`. Xem [GNU GPL v3](LICENSE), [tài liệu gốc](README_ETA.md) và [tài liệu tiếng Anh](README_EN.md). Đây là bản độc lập, không phải bản phát hành của Google hay của tác giả Eta.

## Cập nhật từ Side 4.2.7

Cài đè **Javis III Side 4.2.8** lên **Side 4.2.7**. Hai bản này có cùng mã gói và chữ ký. Không gỡ ứng dụng đang có dữ liệu. Bản Javis III 4.2.6 vẫn hoạt động riêng.

1. Mở trình quản lý root và kiểm tra đúng mục Javis III Side, gói `vn.javis.iii.side`. Nếu dùng LSPosed, kiểm tra kết nối của bản Side.
2. Trong Side, mở thanh bên → **Màn hình ảo** → chọn **Máy tính**. Khi hộp quyền đang xử lý, Side chờ tối đa khoảng 33 giây ở luồng nền. Có thể hủy mở mà không cần đóng chat.
3. Nếu chưa tạo được màn hình, xem mã ngay trong hộp thoại. Bấm **Yêu cầu root** nếu muốn gửi lại yêu cầu cho trình quản lý root. Javis kiểm tra lại và thử mở đúng ứng dụng đã chọn. **Thử lại** dùng quyền hiện có. Tác vụ mở thủ công không gọi mô hình.
4. Kiểm tra với Máy tính trước. Nếu vẫn lỗi, chỉ cần gửi mã, trạng thái Root và LSPosed để chẩn đoán. Không gửi nhật ký chứa thông tin đăng nhập.

| Mã | Điểm cần kiểm tra |
| --- | --- |
| ROOT_DENIED, ROOT_NOT_GRANTED, ROOT_UNAVAILABLE, ROOT_TIMED_OUT | Trạng thái của bản Side trong trình quản lý root. Thử yêu cầu lại sau khi cấp quyền cho đúng gói. |
| BRIDGE_TIMEOUT, BRIDGE_EXIT, PROCESS_START_FAILED | Tiến trình phụ khởi động chậm, đã thoát hoặc chưa chạy được. Thử lại một lần sau khi máy khởi động ổn định. |
| SURFACE_UNAVAILABLE, DISPLAY_NOT_VISIBLE | Vùng hiển thị hoặc màn hình mới chưa xuất hiện. Đóng rồi mở lại Side. |
| DISPLAY_FLAGS, IME_ISOLATION, DISPLAY_NOT_USABLE | Android chưa xác nhận cách ly màn hình hoặc bàn phím. Javis dừng để tránh thao tác nhầm màn hình chính. |
| SESSION_BUSY | Phiên đang có người dùng. Đóng phiên cũ khi đã xong việc. |
| LS_DISPLAY_FAILED | Có kết nối LSPosed nhưng tạo màn hình thất bại. Kiểm tra cấu hình của bản Side. |

Riêng khi mở từ thanh bên, Side đợi tiến trình phụ tối đa 8 giây và chờ Android đăng ký màn hình trong tối đa 0,5 giây. Khi mọi thứ sẵn sàng, ứng dụng tiếp tục ngay. Mỗi lần mở chỉ hiện trạng thái và mã lỗi đã phân loại.

## Cài song song

APK này mang tên **Javis III Side** và có mã gói `vn.javis.iii.side`. Khóa ký của bản 4.2.6 không còn trong môi trường đóng gói, nên bản thử dùng khóa riêng và hoạt động độc lập. Giữ nguyên Javis III 4.2.6 trên máy. Đăng nhập hoặc cấu hình nhà cung cấp cho Side. Chat, khóa API và các quyền Android của bản trước không được tự chuyển sang. Kho khóa ký không nằm trong mã nguồn.

## Mở trước, giao việc sau

1. Mở một chat mới hoặc chọn chat có sẵn. Vuốt từ mép trái để mở thanh bên, chạm **Màn hình ảo** bên dưới hai lối tắt đầu tiên.
2. Tìm ứng dụng bằng tên, tên không dấu hoặc mã gói. Chạm ứng dụng để mở trên cửa sổ nổi gốc. Cửa sổ tự ghim cho phiên này. Bạn có thể thao tác trước khi gửi tin nhắn đầu tiên.
3. Ví dụ, mở Máy tính, tự nhập 50, trở về chat và hỏi “Đọc số đang hiện rồi cộng thêm 7”. Kết quả mong đợi là 57. Agent nhận được dấu hiệu có màn hình sẵn trong ngữ cảnh của lượt chat được phép. Agent có thể gọi `observe_screen` trực tiếp. Mô hình vẫn quyết định gọi công cụ nào.
4. Chạm lại **Màn hình ảo** để hiện lại cửa sổ, đổi ứng dụng hoặc đóng phiên. Trong khi Agent chạy, nút này chỉ hiện lại chính cửa sổ của chat đó, nếu đang có. Khi chuyển chat, màn hình cũ vẫn thuộc chat cũ. Bản nháp chưa gửi chỉ nhận phiên khi chính bản nháp đó được gửi.
5. Việc mở và tìm ứng dụng diễn ra trên máy. Khi bạn giao việc, một ghi chú trạng thái ngắn có thể được thêm vào ngữ cảnh lượt đó. Quan sát giao diện qua công cụ có thể gửi nội dung hoặc ảnh màn hình đến nhà cung cấp đã chọn và tiêu tốn token. Không có luồng tự động gửi ảnh liên tục.

Một số ứng dụng hoặc ROM có thể từ chối màn hình phụ, di chuyển cửa sổ ra màn hình chính hoặc chỉ hiện màn hình trống. Kiểm tra cửa sổ trước khi giao việc. Khi Android hủy tiến trình, mở lại từ thanh bên để tạo phiên mới.

## Điều khiển tay và bàn giao cho Agent

1. Ghim cửa sổ gốc. Bấm **Tiếp quản** trước khi kéo nếu Agent còn chạy. Bản 4.2.8 dùng Trợ năng và truyền các đoạn vuốt một ngón trong lúc di chuyển. Khi đang chờ Android xử lý một đoạn, Javis chỉ giữ điểm mới nhất. Thao tác đầu tiên để chuyển từ tự động sang thủ công vẫn đi qua cơ chế 4.2.5. Nếu Android từ chối ngay từ đầu, ứng dụng có thể dùng cơ chế cũ. Khi một đoạn đã được chấp nhận, ứng dụng tránh phát lại cử chỉ.
2. Khi đã thao tác xong, nhấc tay và cho Agent tiếp tục trong cùng chat. Nếu có lệnh chạm, vuốt, nhập chữ hoặc bấm phím dựa trên trạng thái cũ, Javis chặn lệnh đó và yêu cầu `observe_screen`. Trong khi bạn đang chạm, Agent nhận `USER_CONTROLLING`. Lần quan sát thành công sau khi bàn giao có thêm `manual_handoff=true`. Nếu bạn chạm trong lúc quan sát, kết quả đó không cho phép chạy lệnh tiếp theo dựa trên trạng thái cũ. Lệnh đã được Android nhận trước khi bạn chạm vẫn có thể hoàn tất.
3. Thử với Máy tính. Ghim, nhập 123, tự xóa và nhập 50. Nhắn “Đọc số đang hiển thị rồi cộng thêm 7”. Kiểm tra Agent dùng màn hình hiện tại và máy tính ra 57. Sau đó phóng to, thu nhỏ và kiểm tra phiên còn nguyên.

Khi Agent nghỉ, nhịp xử lý ảnh thay đổi theo tương tác. Mục tiêu là 16 ms giữa hai lần xử lý lúc thao tác, 40 ms sau 0,8 giây và 150 ms sau 2,6 giây. Chế độ tiết kiệm pin của hệ thống lần lượt dùng 32, 66 và 220 ms. Khi thu gọn, khoảng cách tăng đến 800 ms, khi màn hình thiết bị tắt là 1.200 ms. Ứng dụng giữ một khung chờ mới nhất, bỏ khung thừa trước khi giải mã. Khi Agent chạy, đường chụp ảnh đầy đủ tiếp tục hoạt động. Không tự gửi ảnh lên mạng khi cửa sổ thay đổi. Việc quan sát lại theo yêu cầu của Agent có thể dùng thêm lượt công cụ.

## Nền 4.2.1 và màn hình đã ghim

Bản 4.2.8 kế thừa 4.2.7 trên lõi 4.2.1. Mã phiên bản Android là 2026123009. Các thay đổi nằm ở thanh bên, quản lý màn hình, ngữ cảnh của lượt đang chạy và tên gói cài đặt. Javis giữ nguyên nhà cung cấp, cách chọn mức suy luận và danh sách công cụ.

Khi đã ghim, **Toàn màn hình** phóng to ngay trong cửa sổ gốc. Bấm **Thu nhỏ** hoặc Quay lại để trở về cửa sổ. Javis giữ phiên khi Agent gọi `present_to_user` và trả về `DISPLAY_PINNED` để báo việc chuyển màn hình chưa diễn ra. Để chuyển ứng dụng ra màn hình chính như 4.2.1, hãy bỏ ghim trước.

## Giữ cửa sổ sau khi Agent trả lời

Bản Side dành cho ARM64 và Android 14 trở lên. Màn hình ảo vẫn cần môi trường root hoặc LSPosed tương thích. Cách mở qua Agent vẫn dùng được.

1. Bật **Cài đặt → Công cụ → Màn hình ảo chạy nền**.
2. Yêu cầu Agent mở Máy tính trên màn hình ảo, nhập 123 + 45 và dừng trước khi bấm bằng. Trong khi tác vụ chạy, mở rộng cửa sổ gốc, chạm **Ghim** cạnh **Toàn màn hình**. Nếu đã thấy **Bỏ ghim**, chế độ ghim đang bật.
3. Khi Agent kết thúc, thử chạm trực tiếp vào Máy tính hoặc nhắn “Bấm bằng” trong cùng chat. Kết quả mong đợi là 168. Lượt sau dùng lại cùng màn hình khi phiên Android vẫn còn hiệu lực.
4. **Dừng** hủy tác vụ khi đang chạy và đóng phiên khi Agent đã nghỉ. Khi đã ghim, thử **Toàn màn hình** rồi **Thu nhỏ** và kiểm tra kết quả 168 vẫn còn. Khi chưa ghim, **Toàn màn hình** chuyển ứng dụng ra màn hình chính và kết thúc phiên ảo. **Bỏ ghim** chuyển sang chế độ Giữ phiên. Các cử chỉ kéo, thu gọn và mở rộng vẫn do cửa sổ gốc của Eta xử lý.
5. Nhấn giữ biểu tượng Javis III và chọn **Màn hình ảo** để đặt chế độ mặc định hoặc đóng phiên đang nghỉ nếu launcher hỗ trợ. Tắt công tắc màn hình ảo sẽ đóng phiên đang nghỉ.

| Chế độ | Khi hết lượt |
| --- | --- |
| Tự động (mặc định) | Giải phóng màn hình theo quy trình cũ. |
| Giữ phiên | Duy trì màn hình ảo, ẩn cửa sổ xem trước. |
| Ghim cửa sổ | Duy trì màn hình ảo và giữ cửa sổ tương tác gốc. |

Javis chỉ nối lại cho cùng chat khi phiên Android còn hiệu lực và quyền vẫn được bật. Một chat khác muốn dùng màn hình ảo phải chờ đóng phiên cũ. Nếu dùng thử Gemini App, hãy đóng phiên đang ghim trước vì hai tính năng dùng chung bộ điều khiển. Phần sửa lỗi Gemini đang tạm dừng.

Việc ghim, thu gọn và xem trước khi nghỉ không gửi yêu cầu cho mô hình. Các lượt Agent, kể cả khi quan sát màn hình, vẫn có thể tiêu thụ token. Màn hình ảo và ứng dụng trong đó vẫn tiêu thụ RAM, pin và có thể dùng mạng. Không lưu khung hình xuống đĩa. Android hoặc ROM có thể thu hồi tiến trình và kết thúc phiên. Javis lưu chế độ ghim cho lần khởi động mới.

## Phần được giữ từ 4.1.1

Ở bản 4.1.0, đoạn mã bổ sung Gemini App vào danh sách mô hình trong APK ghi đè thanh ghi v10. Hai mục OpenAI và Doubao tiếp tục dùng thanh ghi đó làm nhãn tài nguyên kiểu Integer nhưng nhận chuỗi văn bản. Bản 4.1.1 tạo mục Gemini App trong phương thức riêng, giữ nguyên dữ liệu khởi tạo của các mục cũ. Không cần gỡ ứng dụng, xóa dữ liệu, thay khóa API hay đăng nhập lại để sửa lỗi này.

Sau khi cập nhật, mở **Cài đặt → Công cụ → Tạo ảnh**. Kiểm tra danh sách mô hình trước khi thử tạo ảnh. Bạn có thể thực hiện bước kiểm tra màn hình cài đặt mà chưa cần cấp quyền Trợ năng hoặc root.

## Thử Gemini App trên điện thoại

1. Cài Javis III Side, thiết lập Trợ năng và quyền chạy màn hình ảo cho bản này. Đóng phiên ảo đang ghim trước khi thử chế độ tạo ảnh tự động dùng Gemini App.
2. Trong ứng dụng Gemini chính thức, chọn tài khoản muốn sử dụng. Thử tạo ảnh trực tiếp để chắc chắn tài khoản có quyền. Tạo một đoạn chat trống rồi quay lại Javis III. Không để Gemini mở ở màn hình chia đôi.
3. Javis cần dịch vụ **Trợ lý Javis III Side** trong phần Trợ năng của Android và chức năng **Cài đặt → Công cụ → Màn hình ảo chạy nền**. Chức năng này của Eta cần root đã được cấp cho ứng dụng hoặc LSPosed tương thích. Bản thử không tự cấp quyền và không thêm quyền vào manifest. Trợ năng cho phép ứng dụng đọc giao diện và thao tác trên điện thoại. Chỉ bật khi tin tưởng ứng dụng.
4. Vào **Cài đặt → Công cụ → Tạo ảnh**. Bật tính năng, chọn nhà cung cấp **Gemini**, mở **Chọn mô hình** rồi chọn **Gemini App · Màn hình ảo**. Giữ nguyên nhà cung cấp chat và nguồn khóa hiện có. Không cần thêm khóa Gemini. Có thể vẫn thấy các trường API của màn hình cũ. Khi chọn chế độ ứng dụng, phần tạo ảnh không dùng khóa hoặc URL Gemini.
5. Nhấn **Tạo ảnh thử**, đọc mô tả rồi chọn **Kiểm tra màn hình ảo**. Chỉ khi thấy số màn hình và thông báo tìm được ô trống mới có thể **Gửi một lần**. Chọn **Dừng** nếu chỉ muốn kiểm tra. Tài khoản và hạn mức tạo ảnh do Gemini quản lý. Mô tả mẫu là một chú mèo cam đeo khăn xanh.
6. Khi dùng trong cuộc trò chuyện, bật **Tạo ảnh bằng AI** trong danh sách công cụ. API chat phải hỗ trợ gọi công cụ. Giữ Javis III ở trước cho tới khi duyệt. Ví dụ “Hãy dùng generate_image tạo một ảnh ngọn hải đăng lúc bình minh, tỉ lệ 3:4, không dùng ảnh tham chiếu”.

## Giới hạn và khắc phục

- Chỉ hỗ trợ một ảnh từ văn bản mỗi lần. Tỉ lệ được gửi trong mô tả. Kích thước tệp, chất lượng và model thực do ứng dụng Gemini quyết định. Không tự nối phiên chỉnh sửa, không đính kèm ảnh tham chiếu. Có thể chọn lại các model API cũ để dùng chức năng đó.
- Gemini phải mở trên màn hình ảo của Javis và cung cấp các nút qua Trợ năng. Nếu ROM chuyển cửa sổ ra màn hình chính, thiếu ô nhập hoặc có bản nháp, quy trình dừng trước khi gửi. Không tự thao tác đăng nhập. Mỗi yêu cầu cần được duyệt. Dừng sau khi gửi chỉ dừng theo dõi, Gemini có thể tiếp tục tạo ảnh.
- Thử nghiệm đọc các nhãn tiếng Việt và tiếng Anh. Quy trình dùng nút tải xuống hoặc nhấn giữ ảnh đã tạo và chọn **Lưu**. Không dùng **Chia sẻ**. Tệp tự nhận phải mới, có tên và chủ sở hữu phù hợp. Khi không xác nhận được, hãy lưu ảnh từ Gemini và dùng **Chọn ảnh đã lưu** trong vòng 3 phút. Chỉ chọn ảnh đúng yêu cầu. Nếu hết thời gian, có thể đính kèm tệp vào hội thoại thủ công. Không gửi lại khi chưa kiểm tra Gemini.
- Ảnh được chuyển qua luồng kết quả của `generate_image` hoặc phần xem trước thử nghiệm. Tệp do Gemini lưu có thể vẫn tồn tại ngoài Javis. API chat tùy chỉnh vẫn nhận nội dung bạn nhập theo cấu hình của ứng dụng. Nếu gửi ảnh lại cho mô hình chat, ảnh đó cũng có thể được chuyển đến nhà cung cấp chat.
- Một số phiên bản của Gemini và Google dùng cửa sổ, ngôn ngữ hoặc nhãn khác. Nếu kiểm tra thất bại, ghi lại bước và thông báo, phiên bản Android, Gemini và Google. Không gửi khóa API hay mã đăng nhập.
- Mục cập nhật Eta vẫn trỏ đến dự án gốc. Khi cập nhật Javis III dùng APK có cùng mã gói và khóa ký. Bản này giữ nguyên biểu tượng, các ngôn ngữ và cơ chế dữ liệu của Javis III 4.0.3. Một số câu dịch và thông báo hệ thống chưa Việt hóa trọn vẹn.

## Tự động kiểm tra với GitHub Actions

Xem [quy tắc đánh phiên bản](.github/RELEASING.md). Workflow `.github/workflows/javis-side.yml` chạy khi thay đổi mã liên quan trên main, khi có pull request vào main hoặc khi chọn **Run workflow**. Hai workflow Eta cũ nằm ở `.github/eta-reference` để tránh chạy trùng. Không đưa tệp khóa, mật khẩu hoặc cấu hình cá nhân lên kho.

Quy trình dùng Java 21, kiểm tra SHA-256 của bộ công cụ và APK đầu vào, rồi chạy `javis/ci.sh`. Nếu chỉ sửa Kotlin, hãy lưu ý bước đóng gói hiện áp dụng mã Java và các thay đổi DEX trong `javis` trên nền Eta 4.0.3. Cần cập nhật cả hai đường mã tương ứng. Đây chưa phải quy trình Gradle biên dịch lại toàn bộ Kotlin.

- **summary.txt** chứa kết quả ngắn hoặc 32 dòng cuối của bước lỗi. Chỉ cần đưa đoạn lỗi liên quan cho Astra khi cần phân tích.
- **CI-only.apk** dùng khóa tạm riêng cho mỗi lần kiểm tra. Chỉ dùng trong môi trường thử tách biệt. Không gỡ bản Side có dữ liệu để cài tệp này.
- **unsigned.apk** đã căn chỉnh và cần được ký bằng khóa phát hành trước khi cài. Khóa phát hành Side và tài khoản GPT đều không được đưa vào workflow.
- Với mỗi bản phát hành, kiểm tra trên máy Android thật việc mở ứng dụng, chạm và bàn giao màn hình. Các bài mô phỏng không xác nhận khả năng tương thích ROM hay trạng thái quyền của máy.

## Mã nguồn và đóng gói

Mã chính ở `app/src/main/java/vn/javis/iii`. Bản Gradle dùng `GeminiAppHost.kt` để gọi công cụ màn hình ảo trên Android. Theo cấu hình `.github/actions/setup-build/action.yml`, dùng JDK 25, Android SDK 37.2 và NDK của dự án. Lệnh kiểm tra nguồn Gradle là `./gradlew --no-configuration-cache :app:testDebugUnitTest :app:assembleDebug`. Bản debug mang hậu tố `.debug`. Chưa biên dịch toàn bộ Gradle trong phiên này.

APK Side 4.2.8 được đóng gói từ [Eta 4.0.3 gốc](https://github.com/Mangi-11/Eta/releases/download/v4.0.3/Eta-v4.0.3.apk). Script xác minh mã băm và chữ ký đầu vào. Mã Java mới được biên dịch bằng ECJ và D8 thành classes2.dex. Để nối với classes.dex đã tối ưu, bản này dùng `javis/EtaHost.smali`, `javis/DisplayHost.smali`, `javis/DisplayPin.smali`, `javis/display.py` và `javis/pilot.py` tương ứng với tên lớp của đúng bản 4.0.3. Không áp dụng các tên này cho bản Eta khác. Script giữ tệp dịch vụ giọng nói API 37, bỏ hồ sơ tối ưu DEX cũ, căn chỉnh và ký lại. Không có mật khẩu hoặc khóa ký trong tệp nguồn.

Để tạo lại APK trên Linux, cần Java 21, Apktool 2.12.1, Android Build Tools 36.0.0, Android SDK Platform 36, Eclipse ECJ 3.40, ripgrep, unzip và Python 3 có lxml. Dùng kho PKCS12 riêng có một khóa với mật khẩu trùng mật khẩu kho. Từ thư mục gốc chỉnh đường dẫn rồi chạy các lệnh sau.

```bash
export APKTOOL_JAR=/opt/apktool.jar
export BUILD_TOOLS="$ANDROID_HOME/build-tools/36.0.0"
export ANDROID_JAR="$ANDROID_HOME/platforms/android-36/android.jar"
export ECJ_JAR=/opt/ecj.jar
export J3_KEYSTORE="$HOME/javis.p12"
read -rsp 'Mật khẩu kho khóa: ' J3PASS
export J3PASS
bash javis/repack.sh Eta-v4.0.3.apk Javis-III.apk
unset J3PASS
python3 javis/test-pilot.py
python3 javis/test-side.py
python3 javis/test-touch.py
python3 javis/test-display.py Javis-III.apk
python3 javis/check-bindings.py Javis-III.apk
python3 javis/test-presets.py Eta-v4.0.3.apk Javis-III.apk
python3 javis/verify.py Eta-v4.0.3.apk Javis-III.apk
```

Tự ký bằng kho khác tạo ra chữ ký khác và không thể cài đè lên APK Side 4.2.8.

## Kiểm tra bản 4.2.8 Side

Chạy `python3 javis/test-side.py` để kiểm tra 41 tình huống khởi tạo màn hình và 150 điều kiện về chat mới, chat cũ, chuyển quyền và khôi phục cửa sổ. Chạy `python3 javis/test-touch.py` để mô phỏng bộ hẹn giờ, cảm ứng, xử lý khung hình và đổi quyền điều khiển. 71 kiểm tra đã qua. Với 600 khung đầu vào trong 6 giây khi Agent nghỉ và không tương tác, bộ xử lý nhận 41 khung khi cửa sổ mở và 9 khi thu gọn, bao gồm khung cuối. Các số này đến từ mô phỏng JVM. Tốc độ, độ trễ và pin thực tế phụ thuộc thiết bị, ROM và ứng dụng được điều khiển.

Các bài thử JVM kiểm tra vòng đời phiên, bàn giao, cảm ứng và chính sách giữ cửa sổ. Để đối chiếu hai APK, dùng cùng phiên bản apktool với lệnh `d -r` để giải mã từng bản rồi chạy `python3 javis/test-side-dex.py thu-muc-426 thu-muc-428`. Bài `test-rollback.py` cũ chỉ so 4.2.1 với 4.2.6. Bản thử dùng APK gốc và bộ mã điều chỉnh trong javis. Chưa chạy trên điện thoại hoặc trình giả lập và chưa xác minh build Gradle đầy đủ.

SHA-256 của Javis-III-4.2.8-Side-arm64.apk

```
b1f78553253ec826c18f8e27862c126b4ca0ae1c7114f3dc4399a6b20a42368c
```

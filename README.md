# ios broad 1.1.9

Bàn phím Android gọn, giao diện lấy cảm hứng từ iPhone, hỗ trợ Telex và VI/EN. Android 6 trở lên; bản này nhắm Android 10 trên Huawei MAR-LX2J.

## Cài đặt

1. Mở `ios-broad-1.1.9.apk`, cho phép ứng dụng đang mở tệp cài APK nếu Android yêu cầu, rồi xác nhận Cài đặt.
2. Mở **ios broad** → **1. Bật bàn phím**, bật ios broad trong cài đặt Android.
3. Quay lại → **2. Chọn bàn phím** → ios broad.
4. Thử nhập trong ô của ứng dụng. Giữ Gboard để có thể quay lại.

Android hiện cảnh báo chung về quyền đọc văn bản cho mọi bàn phím khi bật. Ứng dụng này không xin quyền mạng, danh bạ hoặc lưu trữ; không ghi log, lưu lịch sử nhập hay chạy tác vụ nền riêng. Bản cài được ký bằng chứng chỉ phát triển riêng của dự án.

## Sử dụng

- Bản 1.1.9 sửa Telex khi viết liền: `anhday`, `facebook`, `google` giữ nguyên chữ gốc khi chuỗi không còn cấu trúc âm tiết tiếng Việt. Xóa phần dư về âm tiết hợp lệ sẽ bật lại Telex; giữ cách gõ dấu muộn như `vietej → việt`, `duongwfd → đường`.
- Bản 1.1.8 sửa khung emoji chiếm hết màn hình: mỗi lần đo bố cục, khung lấy trực tiếp chiều cao bàn phím hiện tại, theo cả mức chỉnh chiều cao. Kiểm tra đo kích thước dùng lớp Android giả lập; cần xác nhận trên máy.
- Phím `☺` ngay bên phải `123`, trước Space mở bảng emoji 9 nhóm. Chạm emoji để nhập; cuộn ngang hàng biểu tượng để chọn nhóm; `ABC` quay về chữ. Bảng emoji không mở trong ô mật khẩu hoặc ô không phải văn bản.
- Quả địa cầu ở góc dưới bên trái: chạm để đổi VI/EN; giữ để chọn Tiếng Việt, English, Emoji hoặc **Bàn phím khác…** (bộ chọn hệ thống). VI/EN hiện trên phím cách.
- Shift: viết hoa chữ kế tiếp; chạm hai lần để khóa chữ hoa.
- Giữ xóa để xóa liên tục. Kéo ngang phím cách để dịch con trỏ. Chạm cách hai lần sau chữ hoặc số để thêm `. `.
- `123` mở ký hiệu, `#+=` mở trang ký hiệu khác, `ABC` quay về chữ.
- Trang ứng dụng có thanh chỉnh chiều cao và tùy chọn rung. Màu sáng/tối theo hệ thống.
- Telex: `aa â`, `aw ă`, `ee ê`, `oo ô`, `ow ơ`, `uw ư`, `dd đ`; dấu `s f r x j`; `z` bỏ dấu thanh. `w` riêng tạo `ư`; `ww` trả về `w`. Lặp lại phím biến đổi để nhập lại ký tự đó.
- Ví dụ: `tieengs → tiếng`, `Vieetj → Việt`, `dduwowngf → đường`, `quyeenf → quyền`, `thuaw → thưa`, `duongwf → dường`, `daua → dâu`.
- Dấu thanh với đuôi mở `oa`, `uy` đặt ở nguyên âm cuối: `hoaf → hoà`, `thuyf → thuỳ`; `khoef → khòe`. Tham khảo các quan sát trong [KeyboardKit #894](https://github.com/KeyboardKit/KeyboardKit/issues/894), không phải đặc tả chính thức của Apple hay cam kết khớp mọi cách gõ iOS.
- Bản 1.1 dùng chữ sans-serif, biểu tượng Shift/Xóa tự vẽ, gạch dưới khi khóa chữ hoa và màu nhấn phím rõ hơn. Chưa xác nhận hình thức hiển thị trên máy.
- Bản 1.1.6 đổi tên ứng dụng và tên trong bộ chọn bàn phím thành **ios broad**. Giữ package `vn.banphim.nhe` và chứng chỉ ký để cập nhật đè các bản Bàn phím Nhẹ trước đó; các thao tác gõ không thay đổi.
- Bản 1.1.5: phím cách không hiện ô nổi khi nhấn hoặc khi rê từ chữ sang phím cách. Nhãn `dấu cách · VI` / `space · EN`, mô tả TalkBack, kéo con trỏ và chạm cách hai lần vẫn giữ nguyên. Các phím chức năng không có ô xem trước; chữ và dấu câu vẫn có, trừ ô mật khẩu và bàn phím số. Chưa kiểm chứng hiển thị trên điện thoại.
- Bản 1.1.4 tăng chiều cao phím khoảng 5% so với 1.1.3 tại cùng mức chỉnh 85–125%; gồm cả bàn phím chữ, ký hiệu và số. Ở 100%, mặt phím chữ cao khoảng 1,05 lần bề rộng mặt phím.
- Ô nổi dùng PopupWindow tái sử dụng, cao đúng `key.height` của phím đang nhấn. Độ rộng giữ phép tính `max(độ rộng chữ đo được, độ rộng ô phím + padding ngang)` của [KeyboardView Android 10](https://raw.githubusercontent.com/aosp-mirror/platform_frameworks_base/android-10.0.0_r1/core/java/android/inputmethodservice/KeyboardView.java). Cỡ chữ ban đầu vẫn 34sp để đo độ rộng; chỉ thu chữ theo chiều cao nếu cần. Phím cách không có ô nổi, mặt phím giữ `dấu cách · VI` / `space · EN`. Thả phím ẩn popup sau 70ms; nhấn phím tiếp hủy lượt ẩn đó. Kéo phím cách, đổi bố cục và đóng bàn phím dọn popup.
- Xử lý chạm và giữ phím vẫn do Android đảm nhiệm. Khi có thêm ngón tay chạm, thao tác kéo con trỏ bằng phím cách dừng để ngón còn lại không kế thừa trạng thái kéo. Kiểm tra hồi quy chạy chính hàm xử lý chạm với lớp Android giả lập tối thiểu; chưa xác nhận hình thức, thời gian popup, đa chạm hoặc xoay màn hình trên thiết bị; không cam kết hoạt ảnh iOS từng khung hình.
- Ô mật khẩu nhập nguyên ký tự, tắt Telex và hình xem trước. Nội dung ô thử không được ứng dụng lưu chủ động.

## Giới hạn

Không có dự đoán, tự sửa, vuốt tạo từ, giọng nói hay lịch sử clipboard/emoji. Emoji dùng phông hệ thống Android, không dùng ảnh Apple; hình dạng và khả năng ghép emoji phụ thuộc máy. Bộ Telex xử lý âm tiết đang soạn tối đa 64 ký tự; không phải bộ phân tích mọi cách gõ hoặc mọi từ tiếng Việt. Xóa một ký tự Unicode, không bảo đảm xóa cả cụm emoji ghép thành một lần.

Kiểm tra JVM và chữ ký APK không thay thế kiểm tra trên máy. Việc bật bàn phím, gõ trong ứng dụng khác, TalkBack, giữ xóa, quay màn hình, cùng RAM/CPU thực tế cần xác nhận sau cài đặt. Đặc biệt, thử di chuyển con trỏ hoặc chọn chữ giữa từ đang gõ, rồi nhập tiếp: chữ cũ phải còn nguyên, ký tự mới phải vào đúng vị trí. Thử cả đổi ô nhập và ứng dụng khởi động lại phiên nhập; các đường vòng đời này chưa được kiểm chứng trên máy. Nếu ô nhập không báo vùng đang soạn, việc ghép Telex có thể bị ngắt sớm.

## Build trên Linux ARM64

Cần Java 17+, Python 3, `aapt`, `apksigner`, và các JAR dưới `tools/`: Android API 29 (`android.jar`), Kotlin compiler 1.9.24 (`compiler.jar`, `kotlin-stdlib.jar`, `kotlin-script-runtime.jar`, `reflect.jar`, `trove.jar`, `annotations.jar`) và R8 8.3.37 (`r8.jar`). Các tệp công cụ lớn không nằm trong ZIP mã nguồn.

Đặt biến môi trường `KEYSTORE_PASSWORD` bằng mật khẩu khóa của bạn rồi chạy `bash build.sh`. Script yêu cầu biến này, không có mật khẩu mặc định trong mã nguồn; chạy kiểm tra JVM và routing, tạo tài nguyên, biên dịch, tạo DEX và ký `build/ios-broad-1.1.9.apk`. Lần đầu tạo khóa `signing.p12`; khóa không nằm trong ZIP. Bản build lại với khóa khác cần gỡ bản cũ trước khi cài. Giữ khóa gốc để nâng cấp bản cài hiện tại.

API nền tảng: [InputMethodService](https://developer.android.com/reference/android/inputmethodservice/InputMethodService), [KeyboardView](https://developer.android.com/reference/android/inputmethodservice/KeyboardView). KeyboardView đã bị đánh dấu deprecated từ API 29 nhưng còn được cung cấp trên Android 10; bản này tái sử dụng xử lý chạm và giữ phím của nền tảng, tự vẽ mặt phím bằng Canvas.

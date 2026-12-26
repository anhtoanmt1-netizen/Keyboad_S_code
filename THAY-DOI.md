# Keyboard Scan - SPX 2.0: danh sách thay đổi

Quét mã không đổi: `BarcodeAnalyzer`, `ScanOverlayView`, `onCode()` (chống trùng, độ trễ sau quét, gửi Enter), cấu hình camera 1280x720
và toàn bộ giá trị độ nhạy đều giữ nguyên từng dòng. Các file `BarcodeAnalyzer.kt`, `ScanOverlayView.kt`, `KeySound.kt`,
`TelexEngine.kt`, `ClipStore.kt`, `App.kt` không bị sửa.

## Yêu cầu nâng cấp
1. **Thao tác bàn phím**: vuốt ngang phím Space để dời con trỏ (độ nhạy, rung chỉnh được); phím Xóa rung nhẹ từng ký tự, giữ thì xóa nhanh dần (~120 ms xuống ~28 ms trong 2,2 giây). Áp dụng cho cả phím Xóa ở bảng Scan.
2. **Clipboard**: nút con mắt trên mỗi thẻ mở bảng nổi giữa màn hình (`ClipViewer`): văn bản cuộn được, ảnh zoom (hai ngón, chạm đúp, nút − / + / Vừa khung); nút Dán, Sao chép, Ghim, Xóa (chạm hai lần).
3. **Thanh điều chỉnh**: mọi thanh trượt (Giao diện, Tùy chỉnh nút Scan, Cài đặt, bảng chọn màu) có nút − / + (giữ để lặp) và rung nhẹ mỗi khi giá trị đổi.
4. **Phím Space riêng**: tab "Space" trong Tùy chỉnh giao diện (nền, viền, 3D, bóng, ảnh tải lên, chữ, độ rộng, vuốt con trỏ), lưu theo từng giao diện.
5. **Xuất / Nhập**: màn hình riêng cho Giao diện và Cài đặt, bằng File `.spx` (kèm ảnh) hoặc mã QR (tự chia nhiều mã, quét bằng camera hoặc từ ảnh).
6. **Tùy chỉnh nút Scan**: hàng trên và hàng dưới, tối đa 10 nút mỗi hàng, chuyển nút giữa hàng trên / hàng dưới / nhóm Công cụ, thêm nút vào Công cụ.
7. **Bố cục**: hàng trên = Công cụ, Quét, Bàn phím, Clipboard, Cài đặt, Đổi bàn phím (dùng chung, đã bỏ khỏi dưới bàn phím), Ẩn. Hàng dưới = Camera, Flash, Luôn sáng, Giảm sáng, Xóa, Enter. Công cụ = Tự Enter, Bật / tắt âm thanh phím, Chọn nhanh âm thanh.
8. **Tùy chọn nhà phát triển**: nhấn liên tiếp 5 lần vào logo SPX ở cài đặt để mở / ẩn; chỉnh nội dung, định dạng, 13 hiệu ứng chữ, viền phát sáng, cầu vồng, vệt sáng...

## Dọn dẹp
- Rung có hai đường riêng nay dùng chung `Haptics` (hành vi rung khi quét thành công giữ nguyên).
- Phiên bản 2.0 (versionCode 2). Thêm thư viện `com.google.zxing:core:3.5.3` (chỉ để tạo mã QR).
- Cài đặt bố cục nút cũ vẫn đọc được: kích thước, căn lề và ảnh nút riêng được giữ; nút mới nằm đúng vị trí mặc định.

## Đợt bổ sung (bản 2.1)
1. **Nhóm Công cụ nổi phía trên bàn phím**: mở thành bảng nổi (cửa sổ riêng) ngay trên bàn phím, canh giữa theo nút Công cụ; không nằm trong layout nên không làm bàn phím cao thêm; một hàng gọn, tự thu lại sau khi dùng. Nếu máy không cho cửa sổ nổi thì tự chuyển sang hiện ngay dưới hàng trên (phương án dự phòng).
2. **Bo góc nút Scan**: thanh "Bo góc nút" (0 - 30 dp, hoặc "theo giao diện") trong Tùy chỉnh nút Scan, áp dụng đồng bộ cho hàng trên, hàng dưới và nhóm Công cụ; xem trước dùng đúng giao diện thật.
3. **Hướng dẫn nhanh có hình minh họa**: 6 nhóm, 17 mục, mỗi mục một khung hình cố định cùng kích thước; hình dựng từ chính nút / bàn phím / phím Space thật theo giao diện hiện tại, tự dựng lại khi quay về từ màn tùy chỉnh. Mở / thu gọn bằng một nút nên màn cài đặt vẫn nhẹ.
4. **Chỉnh sửa nút**: thêm mục "CHỈNH SỬA NÚT" chọn trực tiếp từng nút ở cả ba khu vực (ô nút đúng hình thật), mỗi nút có hình ảnh riêng (THÊM / ĐỔI HÌNH ẢNH, kích thước, vị trí, thu phóng).
5. **Danh sách chọn nút**: thiết kế lại cho danh sách "thêm vào Công cụ", danh sách nút đang có trong Công cụ (và hai hàng còn lại), hộp thoại chuyển khu vực: mỗi nút có hình thật, tên, mô tả, vị trí hiện tại, cùng phong cách thẻ của ứng dụng.

## Sửa lỗi build
- Guide.kt: hàm `lp` nhận thêm tham số trọng số (sửa lỗi "Too many arguments" ở 4 chỗ khiến không build được APK).

## Đợt sửa lỗi và bổ sung (bản 2.2)
- **Bảng Công cụ nổi không hiển thị**: nguyên nhân là tọa độ cửa sổ nổi tính theo màn hình trong khi hệ thống tính theo cửa sổ bàn phím, làm bảng bị đặt ra ngoài màn hình. Đã sửa tọa độ; thêm bước tự kiểm tra, nếu máy vẫn không hiển thị đúng thì tự chuyển sang hiện ngay dưới hàng trên.
- **Xem trước trong Tùy chỉnh nút Scan** nay đúng thứ tự thật: Công cụ nổi phía trên, hàng trên, khung camera / bàn phím, hàng dưới; chạm một nút trong xem trước để chọn chỉnh nút đó.
- **Chọn nút ở giữa không được**: các ô nút chỉ để hiển thị nên không còn chặn chạm; chạm vào giữa nút là chọn được (cả bảng chọn, danh sách và ô hướng dẫn).
- **Khoảng cách giữa các hàng**: 3 thanh mới (hàng trên ↔ bàn phím / camera, bàn phím / camera ↔ hàng dưới, giữa các hàng nút trong cùng khu vực), mặc định giữ đúng khoảng cách cũ.
- **Đồng bộ tùy chỉnh**:
  - Bàn phím nay lắng nghe thay đổi giao diện và cài đặt ngay cả khi đang hiện, không phải ẩn / mở lại.
  - Tùy chỉnh nút Scan tự động lưu (sau 0,35 giây hoặc khi thoát), không còn mất thay đổi nếu quên bấm Áp dụng.
  - Màn Cài đặt chính lưu ngay khi đổi công tắc hoặc ngừng gõ ô số (trước đây chỉ lưu khi thoát màn hình).

## Đợt xem trước chính xác (bản 2.3) - ĐÃ ĐƯỢC THAY THẾ ở bản 2.5 (xem bên dưới)
- **Xem trước ghim cố định**: ở Tùy chỉnh nút Scan, khung xem trước nay nằm cố định phía trên, danh sách tùy chỉnh cuộn bên dưới (Tùy chỉnh giao diện vốn đã ghim). Có nút PHÓNG TO / THU NHỎ khung xem trước.
- **Đồng bộ tức thì**: mỗi thay đổi cập nhật xem trước ngay trong cùng khung hình (gộp nhiều thay đổi liên tiếp khi kéo thanh trượt).
- **Khớp 100% với bàn phím thật**: trước đây xem trước là bản vẽ lại gần giống nên lệch (hàng phím bị giới hạn 44dp, thiếu hàng số, khung camera 50dp, hàng dưới mặc định...). Nay bản xem trước dùng đúng:
  - layout `keyboard_view.xml` của bàn phím thật,
  - bộ dựng nút (`ScanButtons.assemble`: kích thước, bo góc, ảnh riêng, khoảng cách hàng),
  - bộ dựng các hàng phím (`TypePanelBuilder`: hàng số, phím Space riêng, chiều cao hàng theo cài đặt),
  - hàm áp giao diện (`KbLook`: nền, chiều rộng, căn lề, nâng đáy) và hiệu ứng ánh sáng / chạm.
  Bàn phím thật cũng gọi lại cùng các hàm đó, nên không thể lệch nhau. Xem trước dựng ở bề rộng thật của màn hình rồi thu nhỏ đều.
- Xem trước nút Scan hiển thị cả bảng Công cụ nổi (nút Công cụ sáng lên), canh theo vị trí nút Công cụ như bàn phím thật. Chạm một nút trong xem trước để chọn chỉnh nút đó.

## Sửa lỗi build (2.3.1)
- ScannerKeyboardService.kt: khi chuyển bàn phím sang mã dựng chung, mình đã xóa nhầm các hàm finishComposing, handleDelete, type, typeChar, telexKey, toggleShift và khai báo keyBinder (lỗi "Unresolved reference"). Đã khôi phục từ bản gốc và đối chiếu lại toàn bộ lời gọi hàm.

## Đợt tách độc lập và ổn định (bản 2.4)
1. **Giao diện bàn phím**: bỏ hẳn mục "Phạm vi áp dụng" (kể cả "Cả hai bảng"). Bảng Scan và Bảng Bàn phím là hai hệ thống tùy chỉnh riêng (chọn bằng hai nút BẢNG SCAN / BẢNG BÀN PHÍM); mỗi bảng giữ đủ các tab và giá trị cũ (Phím, Nền, Chữ, Chạm, Sáng, Động, Bố cục; Space chỉ có ở Bàn phím). Thay đổi ở bảng nào chỉ áp dụng cho bảng đó.
2. **Ổn định ở Tùy chỉnh nút Scan**:
   - Khung xem trước có chiều cao CỐ ĐỊNH và tỉ lệ thu nhỏ cố định (chỉ thu thêm khi nội dung vượt khung), nên không nhảy và không đẩy vùng điều chỉnh khi đổi thông số.
   - Vùng điều chỉnh dùng ScrollView ổn định: không tự cuộn / trượt lên khi dựng lại nội dung hay khi thanh trượt nhận tiêu điểm; mọi lần dựng lại đều giữ nguyên vị trí cuộn.
   - Nếu dựng xem trước gặp lỗi, khung vẫn giữ chỗ và báo lý do thay vì biến mất.
3. **Bố cục chung tách thành 3 nhóm độc lập**: Hàng trên, Hàng dưới, Nhóm Công cụ, mỗi nhóm một bộ thông số riêng: số nút mỗi hàng (tối đa 10), chiều rộng / cao, thu phóng, bo góc, khoảng cách ngang, khoảng cách giữa các hàng, căn lề, căn theo cột (hàng trên / dưới), khoảng cách phía trên và phía dưới, dịch ngang; riêng Nhóm Công cụ có vị trí ngang (sát trái / theo nút / sát phải / giữa) và khoảng cách tới mép trên bàn phím. Có nút đặt lại riêng từng nhóm. Cài đặt bố cục cũ được tự chuyển sang bộ thông số mới, giao diện giữ nguyên.
4. (Đã thay ở 2.5: khung xem trước nay là bản mô phỏng nhẹ.)

## Bản 2.5: xem trước mô phỏng nhẹ + rà soát tổng thể mã
**Xem trước** (Tùy chỉnh nút Scan và Tùy chỉnh giao diện)
- Bỏ khung xem trước "khớp bàn phím thật" (mỗi lần chỉnh phải dựng lại cả layout bàn phím, dễ gây nhảy / giật). Thay bằng `KbSimView` (file `KbSim.kt`): MỘT View vẽ trực tiếp bằng Canvas theo đúng giá trị đang chỉnh (màu, bo góc, viền, khoảng cách, số nút mỗi hàng, căn lề, dịch ngang, bảng Công cụ nổi, phím Space riêng...). Kích thước khung CỐ ĐỊNH, đổi giá trị chỉ vẽ lại.
- Bỏ nút PHÓNG TO / THU NHỎ. Tỉ lệ vẽ cố định theo từng bảng (không đổi khi chỉnh).
- Hiệu ứng ánh sáng / chuyển động / chạm không có trong bản mô phỏng; chỉ chạy trên bàn phím thật.
- Chạm một nút trong mô phỏng Scan vẫn chọn nút đó để chỉnh.

**Mã đã gỡ (không còn dùng)**: `KbPreview`, `ScaledBox`, toàn bộ khối xem trước cũ của `ThemeRender` (`previewKeyboard`, `previewScan`, `previewKey`, `previewSpace`, `attachFx`...), `ScanButtons.buildStrip`, `ButtonLayoutActivity.areaNames`; 24 dòng import thừa; tài nguyên không dùng: nhóm style `Kb*` (6 style), màu `success`, `ic_check.xml`, `ic_trash.xml`.
**Gộp mã lặp**: 7 hàm dựng dòng màu / công tắc giống nhau ở ThemeActivity, DevOptions, ButtonLayoutActivity nay dùng chung `UiKit` (trong `Widgets.kt`).
**Ổn định / rò rỉ**: ScrollView ổn định (`StableScrollView`) cho cả màn Cài đặt chính; hướng dẫn nhanh chỉ dựng lại khi giao diện / bố cục thật sự đổi (trước đây dựng lại mỗi lần quay về màn hình, làm trang nhảy); danh sách giao diện giữ vị trí cuộn khi dựng lại; gỡ bộ hẹn giờ khi đóng màn hình (Cài đặt chính, Tùy chỉnh nút Scan, Xuất / Nhập); dừng lặp phím Xóa khi bàn phím ẩn.

## Bản 2.6: bảng chọn màu theo đặc tả `bảng_màu.txt`
Mọi bảng chọn màu trong ứng dụng (Giao diện: phím, nền, chữ, viền, ánh sáng...; Tùy chọn nhà phát triển) đều đi qua một hộp thoại duy nhất `ColorPickerDialog.show(...)`, nên được dựng lại ở đúng một chỗ (`ColorPickerDialog.kt`). Chữ ký hàm, cách gọi và hành vi Hủy / Chọn / xem trước trực tiếp giữ nguyên.
- **Bố cục**: thẻ rộng 284dp, bo 20dp, đệm 14dp; ô Bão hòa - Độ sáng cao 140dp bo 12dp; thanh Sắc độ cao 14dp bo 7dp; hàng dưới gồm chip xem trước 44x32dp, ô HEX và 4 màu mẫu tròn 21dp (#FF5A5F, #FFB020, #16C784, #2F80ED).
- **Tay cầm tròn 22dp** (viền trắng 3dp, viền mờ, bóng đổ): phình 1,28 lần khi nhấn (450 ms), chạm chỗ khác hoặc đổi từ HEX / màu mẫu thì lướt có độ nảy (550 ms); đang kéo (xa hơn 3dp) thì bám sát ngón tay. Các đường cong lò xo là đúng giá trị trong đặc tả: (.34, 1.45, .5, 1), (.34, 1.9, .5, 1), (.34, 1.8, .5, 1).
- **Chip xem trước**: chữ "Aa" tự đổi trắng / đen (#16151B) theo độ tương phản WCAG, chuyển màu 250 ms.
- **Ô HEX**: dấu # cố định bên trái, nhận 3 hoặc 6 chữ số (có hoặc không có #); gõ đủ 6 chữ số là cập nhật ngay; Enter hoặc rời ô thì chốt; mã sai thì ô rung 380 ms, viền đỏ và trả về màu hiện tại; khi lấy nét có viền màu nhấn và vòng sáng 3dp. Giữ nguyên sắc độ khi chọn màu xám / đen.
- **Màu mẫu**: nhún khi nhấn (0,9 lần, thả ra nảy 400 ms); màu đang chọn có vòng viền hiện ra (mờ dần 200 ms, nảy 400 ms).
- **Bàn phím / trợ năng**: phím mũi tên di chuyển tay cầm, giữ Shift đi 10 bước, Home / End về hai đầu; có mô tả và giá trị cho trình đọc màn hình (TalkBack có thể tăng / giảm Sắc độ và Độ trong suốt).
- **Giảm hiệu ứng**: nếu hệ thống tắt hoạt ảnh (thang thời lượng = 0) thì mọi chuyển động bị bỏ, giá trị đổi tức thì.
- **Giữ lại**: thanh Độ trong suốt (chỉ hiện khi chỗ gọi cần, cùng kiểu thanh Sắc độ), ô HEX nhận thêm AARRGGBB khi có độ trong suốt, rung nhẹ khi giá trị đổi, `askNumber(...)`.
- **Khác biệt so với đặc tả (do là ứng dụng Android)**: bỏ phần CSS / HTML; ứng dụng chỉ có bảng màu tối nên dùng giá trị của giao diện tối (nền thẻ = surface2, nền ô HEX = surface, chữ = text, mờ = muted, nhấn = accent); hiệu ứng "rê chuột phóng 1,15" không có trên cảm ứng; bảng 18 màu có sẵn trước đây được thay bằng 4 màu mẫu như đặc tả.

## Bản 2.7: chỉnh kích thước, bền dữ liệu "Created by", chọn loại mã, khóa chiều cao
1. **Kích thước bảng**: bản xem trước bàn phím (cả bảng Scan và Bàn phím) có bề ngang bằng 85% bề ngang màn hình, chiều dọc theo cùng tỉ lệ (khung xem trước cao hơn để đủ chỗ, vẫn cố định nên không nhảy). Bảng chọn màu rộng 85% màn hình, ô Bão hòa - Độ sáng cao theo đúng tỉ lệ 284 : 140 của thiết kế gốc.
2. **"Created by" không còn mất nội dung**: ghi đồng bộ (`commit`) thay vì `apply`; đọc dữ liệu không còn quay về mặc định chỉ vì một trường hỏng (vẫn giữ lại nội dung chữ); mỗi thay đổi áp lên dữ liệu ĐÃ LƯU (không ghi đè bằng bản nhớ tạm cũ, ví dụ sau khi nhập từ Xuất / Nhập); ẩn rồi mở lại bảng nhà phát triển luôn dựng lại từ dữ liệu đã lưu; hộp nhập nội dung chỉ bỏ thay đổi khi bấm "Hủy" (chạm ra ngoài, Back, nút Xong đều lưu). Giới hạn nội dung nâng lên 200 ký tự.
3. **Loại mã được quét**: mục "LOẠI MÃ ĐƯỢC QUÉT" trong Cài đặt, 13 loại (QR, Code 128, Code 39, Code 93, EAN-13, EAN-8, UPC-A, UPC-E, ITF, Codabar, Data Matrix, PDF417, Aztec), mỗi loại một công tắc, luôn giữ ít nhất một loại. Bật đủ 13 loại thì bộ quét giữ đúng cấu hình mặc định như cũ; đổi lựa chọn thì bộ quét được tạo lại ở khung hình kế tiếp. Có trong Xuất / Nhập cài đặt (`scanFormats`).
4. **Chiều cao bảng**: hàng trên cùng của bàn phím nay gồm giá trị px, thanh kéo, biểu tượng khóa. px cập nhật liên tục khi kéo; nhấn đúp vào px mở bàn phím số nhỏ nổi để nhập chính xác (không dùng ô nhập chữ vì bàn phím này chính là bộ gõ). Khóa riêng cho bảng Scan (`lockScanH`) và bảng Bàn phím (`lockKbH`), có trong Xuất / Nhập. Bảng Scan hiển thị chiều cao khung camera, bảng Bàn phím hiển thị tổng chiều cao các hàng phím. Bảng Clipboard giữ nguyên (không có px và khóa).
5. **Căn hàng trong Tùy chỉnh nút Scan**: nguyên nhân lệch là hàng chip căn theo đường cơ sở chữ nên ô có chữ xuống dòng ("Nhóm công cụ", "Cách đều") bị đẩy thấp. Đã tắt căn theo đường cơ sở, căn giữa theo chiều dọc, giới hạn 2 dòng và thu nhỏ chữ ở hàng 5 ô. Áp dụng luôn cho các hàng chip ở Giao diện và Nhà phát triển.

Chưa biên dịch trong môi trường soạn thảo (không có Android SDK): hãy build bằng GitHub Actions.

## Lưu ý
- Hàng trên có thêm nút Clipboard (danh sách yêu cầu không nhắc, nhưng bỏ đi sẽ mất chức năng hiện có).
- Phiên bản này chưa được biên dịch hay chạy thử trong môi trường soạn thảo (không có Android SDK). Hãy build bằng GitHub Actions và thử các mục ở trên.

## Bản 2.7.1: tinh chỉnh thanh kéo chiều cao
- Thanh kéo dài thêm 25% (52dp lên 65dp) và nằm đúng GIỮA bàn phím: hai bên (ô px và nút khóa) chiếm đúng 52dp mỗi bên.
- Ô hiển thị px thu nhỏ khoảng 30% (43x14dp, chữ 7sp) và bàn phím số nhập chiều cao thu nhỏ khoảng 30%.

## Bản 2.8
- **Rung khi kéo chiều cao**: rung nhẹ mỗi khi giá trị đổi thêm ~3dp (theo công tắc và cường độ trong mục "Rung khi chạm / gõ phím"), cũng rung khi nhập px xong.
- **Bảng Clipboard** có đủ px, nhấn đúp nhập, khóa riêng (`lockClipH`, có trong Xuất / Nhập). Giờ cả 3 bảng đều dùng chung hàng điều khiển; px của Clipboard là chiều cao vùng danh sách.
- **Cài đặt**: hai mục "Loại mã được quét" và "Âm thanh gõ phím" có mũi tên thu gọn / mở rộng (nhớ trạng thái; khi thu gọn hiện tóm tắt, vd "Đang bật 13/13 loại").
- **Hai cột đối xứng**: các loại mã thành lưới 2 cột (tên + công tắc, mô tả ngắn bên dưới, mô tả đã rút gọn); các kiểu âm thanh cũng 2 cột. Số lẻ thì cột phải để ô trống nên hai cột luôn bằng nhau. Mọi chức năng giữ nguyên.

## Bản 2.9
- **Xem văn bản Clipboard**: chữ trong bảng xem giờ chọn được (giữ vào chữ, kéo hai mốc để chọn đoạn tùy ý, dùng thanh công cụ nổi để Sao chép). Nút "Sao chép" của bảng chỉ chép đoạn đang chọn; không chọn gì thì chép cả nội dung như trước.
- **Thống nhất chiều cao 3 bảng**: trước đây px của Scan = khung camera, Bàn phím = 5 hàng phím, Clipboard = vùng danh sách, nên cùng số nhưng bảng cao thấp khác nhau (phần cố định xung quanh khác nhau). Nay giá trị px là TỔNG chiều cao thực tế của bàn phím, đo trực tiếp từ mép dưới đến mép trên, và cập nhật theo layout thật. Nhập một số thì phần cố định được trừ đi rồi phần còn lại giao cho bảng đang hiện, nên cùng số thì cả ba bảng cao bằng nhau. Khoảng cho phép trong bàn phím số nhập là tổng (phần cố định + giới hạn của bảng). Bàn phím chia đều và rải phần dư 1px để tổng đúng từng px. Cách lưu và giới hạn của từng bảng giữ nguyên.

## Bản 2.9.1
- **Chọn chữ ở bảng xem văn bản Clipboard**: cách dùng chọn chữ của hệ thống (`setTextIsSelectable`) không hiện hai mốc và thanh công cụ trong cửa sổ phụ của bộ gõ. Đã thay bằng `SelectTextView`, tự vẽ vùng chọn và hai mốc kéo được ngay trong view: giữ vào chữ để chọn một từ (kéo tiếp để mở rộng), kéo mốc trái / phải để chỉnh đoạn tùy ý (mốc có thể vượt qua nhau, tự cuộn khi kéo sát mép), chạm ra chỗ khác để bỏ chọn; vuốt nhanh vẫn cuộn bình thường. Có thêm nút "Chọn hết" và "Bỏ chọn". "Sao chép" chép đoạn đang chọn, không chọn thì chép cả nội dung.

## 2.10 — Cài đặt & giao diện gốc mới
Lấy từ 2 file xuất (SPX-caidat-20261202-1325, SPX-giaodien-20261202-1324) làm mặc định của ứng dụng:
- Cài đặt: chống trùng 800ms, trễ quét 200ms, rung 80ms, trễ Enter 40ms, cao camera 214dp, cao hàng phím 54dp, cao Clipboard 225dp, âm phím kiểu 3 âm lượng 30%, khóa cả 3 chiều cao, loại mã quét mặc định: QR + Code 128 + Aztec.
- Bố cục nút SCAN: cột trên/dưới/công cụ theo bản xuất (thứ tự dưới: cam, flash, keepOn, dim, enter, del).
- "Created by": văn bản, màu, hiệu ứng (anim 12, sáng quét) theo bản xuất.
- Giao diện "Giao diện 1 (gốc)" gồm 2 bảng Scan/Bàn phím riêng và phím Space có ảnh "SPX" (res/raw/default_space.jpg).
- Áp dụng khi cài mới, chưa lưu giao diện, hoặc bấm "Khôi phục mặc định". Máy đã cài giữ giá trị đang lưu.

## 2.10.1
- Ba khóa chiều cao (Scan, Bàn phím, Clipboard) mặc định TẮT.
- Chiều cao mặc định đồng bộ cho cả 3 bảng: tổng 1250 px (đo từ mép dưới đến mép trên). Cài mới, mỗi bảng tự đặt về mức này một lần khi hiện lần đầu; "Khôi phục mặc định" bàn phím cũng xóa giá trị cũ để về 1250 px. Máy đã lưu chiều cao thì giữ nguyên.
- Nếu màn hình quá nhỏ/lớn khiến 1250 px vượt giới hạn kéo của bảng thì tự giới hạn ở mức tối đa/tối thiểu.

## 2.11.0: thanh dock đèn rọi cho Hàng trên, Hàng dưới và nhóm Công cụ
- **Mới `Dock.kt`**: `DockStyle` (cấu hình), `DockLook` (màu suy ra từ giao diện), `DockPaint` (bộ vẽ kính, đèn rọi, nhãn dùng chung cho bàn phím thật, xem trước và hướng dẫn), `DockDrawable` (lớp nền có hoạt ảnh).
- Mỗi khu vực là một thanh kính; đèn rọi (vệt sáng, chùm sáng, quầng sàn) sáng ở mọi nút đang bật / đang chọn: chế độ Quét / Gõ phím / Clipboard, Camera, Flash, Luôn sáng, Giảm sáng, Tự Enter, Âm thanh, nút Công cụ khi bảng đang mở, ô âm thanh đang dùng trong dải chọn nhanh. Bám trực tiếp `isSelected` do `updateUi()` đặt nên không có trạng thái thứ hai.
- Hai kiểu đèn: "Tắt rồi sáng" (đèn cũ mờ dần, đèn mới sáng và bung ra) và "Trượt" (một đèn trượt, đường cong Nảy / Êm / Tức thì). Biểu tượng đổi từ xám sang màu nhấn có quầng sáng; nhãn ngắn dưới biểu tượng (luôn hiện / nút đang sáng / ẩn); ánh sáng nhẹ đi theo ngón tay; nút hành động (Xóa, Enter, Cài đặt...) sáng thoáng khi chạm.
- **Màn hình riêng `DockActivity`** (lối vào là nút "TÙY CHỈNH HIỆU ỨNG DOCK" nằm trong **Tùy chọn cho nhà phát triển**, mục ẩn: nhấn liên tiếp 5 lần vào logo SPX để mở / ẩn; không còn thẻ riêng ở màn hình cài đặt chính): xem trước ghim phía trên, ba tab theo nhóm, mỗi nhóm có nút LƯU VÀ ÁP DỤNG riêng (chỉ ghi phần dock của nhóm đó, đọc lại bố cục mới nhất nên không đụng bố cục / kích thước / ảnh nút), HỦY THAY ĐỔI, ĐẶT LẠI MẶC ĐỊNH; có nút lưu cả ba nhóm; thoát khi còn thay đổi chưa lưu thì hỏi. Tùy chỉnh nút Scan không còn phần dock, và "Đặt lại nhóm này" ở đó giữ nguyên dock.
- **Tùy chỉnh riêng từng nhóm**: bật / tắt, hình dạng, cạnh phát sáng, nhãn, hiệu ứng đổi biểu tượng, kiểu đèn, đường cong, thời gian, vệt / chùm / quầng, cường độ, độ đậm kính, màu đèn (theo giao diện hoặc riêng), sáng theo ngón tay, sáng thoáng khi chạm, đặt lại dock.
- Cấu hình nằm trong `AreaStyle.dock` nên tự đi theo lưu / đọc, Xuất / Nhập `.spx`, mã QR. Bố cục cũ chưa có dock đọc được bình thường (dùng mặc định của khu vực).
- **Giữ nguyên chức năng**: nút vẫn là các `ImageView` cũ với đúng thao tác (chạm, giữ lâu xem hướng dẫn, giữ để xóa nhanh dần), bố cục, ảnh PNG riêng, hiệu ứng chạm / ánh sáng của giao diện đều còn. Tắt dock ở một nhóm thì nhóm đó trở lại đúng kiểu nút cũ. Nút dùng ảnh PNG riêng giữ nguyên ảnh (không đổi màu, không nhãn).
- Xem trước mô phỏng (`KbSim`) và Hướng dẫn nhanh (mục mới "Thanh dock đèn rọi") vẽ bằng cùng bộ vẽ `DockPaint`.
- Hệ thống tắt hoạt ảnh (thang thời lượng 0) thì dock chuyển trạng thái tức thì. Hoạt ảnh chỉ chạy khi có thay đổi, không tốn pin lúc nghỉ.
- Không sửa: `BarcodeAnalyzer`, `ScanOverlayView`, `onCode()`, `KeySound`, `TelexEngine`, `ClipStore`, `App`.
- Phiên bản 2.11.0 (versionCode 17).
- **Mặc định TẮT dock ở cả ba nhóm**: cài mới, nâng cấp từ bản cũ và "Đặt lại mặc định" đều giữ nguyên kiểu nút cũ; chỉ khi bật trong Tùy chọn cho nhà phát triển › Tùy chỉnh hiệu ứng dock thì nhóm đó mới dùng dock.

## 2.11.1
- **Luôn mở ở bàn phím**: mỗi lần cửa sổ bàn phím hiện ra đều vào bảng GÕ PHÍM, không nhớ bảng Quét / Clipboard của lần dùng trước (`mode` mặc định 1; `onWindowShown` đưa về 1). Chuyển sang ô nhập khác mà bàn phím không ẩn thì không bị đổi bảng, nên đang quét liên tục vẫn giữ chế độ Quét. Camera không tự bật khi mở bàn phím.
- **Bánh răng Cài đặt hỏi xác nhận**: bấm biểu tượng bánh răng hiện hộp "Mở cài đặt?" (Hủy / Mở cài đặt), đồng ý mới ẩn bàn phím và mở cài đặt. Hộp là cửa sổ phụ của bàn phím (`ConfirmDialog.kt`, cùng cách dựng với `HeightKeypad`), tự đóng khi bàn phím ẩn.
- **Nhóm Công cụ nằm TRÊN Hàng trên**: bảng nổi vẫn đặt phía trên bàn phím; phương án dự phòng (máy không cho cửa sổ nổi) trước đây chèn DƯỚI hàng trên, nay chèn TRÊN hàng trên và canh theo nút Công cụ bằng cùng hàm `toolsPanelX` với bảng nổi và bản xem trước.
- **Xem văn bản Clipboard**: giữ vào chữ rồi kéo để mở rộng vùng chọn từng ký tự, mỗi ký tự mới đi qua rung nhẹ một nhịp (theo công tắc và cường độ "rung khi chạm / gõ phím"; giãn nhịp khi kéo rất nhanh); kéo hai mốc cũng rung theo từng ký tự.
- Phiên bản 2.11.1 (versionCode 18).


## Bản 2.12.0: bảng Scan-Qr-SPX (WebView) trong bàn phím
Thêm bảng thứ tư **Scan-Qr-SPX**: nhúng nguyên web app SPX Express (Order Pool) vào bàn phím. Hai tính năng quét độc lập: nút **Quét** vẫn dùng camera
quét mã gốc và gõ vào ô của ứng dụng khác; nút **SPX** (hàng trên) mở web app, dữ liệu nằm trong danh sách riêng của web app rồi xuất Excel.
Mô tả đầy đủ nội dung bảng này trong `SPX-MOTA.md`.

1. **Nút SPX ở hàng trên** (sau nút Clipboard). Bố cục đã lưu từ bản cũ vẫn đọc được: nút mới tự chèn sau Clipboard, và nếu hàng trên đang vừa khít thì tự nới thêm 1 cột để nút không bị đẩy xuống dòng. Bố cục mới mặc định 8 nút một hàng.
2. **Chuyển bảng mượt**: WebView được giữ sống khi chuyển sang Quét / Bàn phím / Clipboard rồi quay lại, trạng thái trang không mất (danh sách hàng, DATA lưu trong localStorage). Rời bảng SPX hoặc ẩn bàn phím thì camera của trang tự tắt để nhường camera cho bảng Quét.
3. **Gõ trong trang bằng chính bàn phím**: chạm vào ô nhập của trang thì hàng phím gõ ghép ngay bên dưới (cùng giao diện, font, âm thanh, rung, vuốt Space dời con trỏ), WebView co lại chừa chỗ, tổng chiều cao bàn phím không đổi. Phím gõ được gửi vào đúng ô đang chọn, Enter chạy đúng xử lý Enter của trang (máy bắn mã / nhập tay). Ở bảng SPX gõ Telex bị tắt (tra Ward không cần dấu).
4. **Đồng bộ màu sắc, giao diện, font**: lấy từ giao diện bảng "Bàn phím" (màu nền, màu phím, màu nhấn, màu chữ, bo góc, kiểu font; font Montserrat dùng chung file `assets/fonts/Montserrat.ttf`). Tự cập nhật khi đổi giao diện. Công tắc **Đồng bộ màu & font với bàn phím** trong Cài đặt của trang (mặc định bật); tắt thì trang trở về giao diện sáng / tối riêng.
5. **Chiều cao riêng của bảng SPX**: kéo thanh chiều cao, nhập px (nhấn đúp số px), khóa chiều cao, giống các bảng khác. Cài đặt `spxHeightDp`, `lockSpxH` được Xuất / Nhập cùng cài đặt.
6. **Cầu nối Android cho phần web không chạy được trong cửa sổ bàn phím**: chọn Tỉnh (hộp chọn riêng thay hộp chọn gốc), chọn file Excel / CSV để cập nhật DATA (`SpxFilePickerActivity`), chia sẻ và tải file Excel (bảng chia sẻ Android hoặc thư mục Tải xuống), sao chép mã, dán link Google Sheet từ Clipboard.
7. **Bỏ khỏi bản nhúng** (theo yêu cầu): game Ocean Life, hiệu ứng mascot, giao diện động, chế độ trò chơi, khóa mật khẩu cho các tính năng đó; cài đặt xoay màn hình, nút cài app và chia sẻ app, service worker (bản nhúng đã tự chạy offline từ bộ nhớ ứng dụng). Giữ nguyên toàn bộ nghiệp vụ SPX.
8. Thư viện html5-qrcode 2.3.8 và xlsx 0.18.5 nay nằm trong app (`assets/spx/lib`), không cần mạng.

**Thay đổi kỹ thuật**: thêm `androidx.webkit:webkit:1.11.0`; thêm quyền `INTERNET` (chỉ web app SPX dùng, khi cập nhật DATA từ link Google Sheet hoặc đồng bộ Firebase nếu bật); thêm `SpxPanel.kt`, `SpxFilePickerActivity.kt`, `assets/spx/*`, `ic_spx.xml`; sửa `ScannerKeyboardService.kt`, `ScanLayout.kt`, `Prefs.kt`, `Transfer.kt`, layout `keyboard_view.xml`, `AndroidManifest.xml`. Phiên bản 2.12.0 (versionCode 19).
Không sửa: `BarcodeAnalyzer.kt`, `ScanOverlayView.kt`, `KeySound.kt`, `TelexEngine.kt`, `ClipStore.kt`, `App.kt` và `onCode()`.

**Cần thử trên máy thật** (môi trường soạn thảo không có Android SDK nên chưa chạy thử được):
- Camera quét trong trang (Html5Qrcode trong WebView của bàn phím) và quyền Camera.
- Chạm ô nhập, gõ, Enter, thu bàn phím; con trỏ trong ô có thể không nhấp nháy, ô đang gõ được viền sáng thay thế.
- Chọn file DATA, xuất / chia sẻ Excel, âm báo, tải DATA từ link Google Sheet.


## Bản 2.12.1: điều chỉnh bảng Scan-Qr-SPX
1. **Phóng to toàn màn hình**: bảng SPX mở ra cao gần hết màn hình như một ứng dụng (mặc định). Nút **phóng to / thu nhỏ** ở đầu trang (cạnh nút Sáng/Tối) chuyển qua lại giữa toàn màn hình và mức thu nhỏ đã lưu; vẫn kéo thanh chiều cao hoặc nhập px (nhấn đúp số px) để chọn mức bất kỳ, kéo tay thì bảng chuyển sang chế độ thu nhỏ theo mức đó. Khi gõ, hàng phím ghép bên dưới và trang co lại, tổng chiều cao không đổi. Cài đặt `spxFull` được Xuất / Nhập cùng cài đặt.
2. **Màu sắc về lại như file gốc**: bỏ đồng bộ màu với bàn phím; trang dùng đúng màu cam / navy ban đầu và nút Sáng/Tối riêng. Chỉ còn đồng bộ **font chữ** theo bàn phím (công tắc "Đồng bộ font chữ với bàn phím" trong Cài đặt của trang, mặc định bật; tắt thì dùng Montserrat gốc).
3. **Bỏ nút Quét mã nổi** và mục "Vị trí nút Quét mã (bên trái / bên phải)" trong Cài đặt. Quét vẫn dùng nút camera trên từng hàng và quét liên tục.
4. **Telex bật ở bảng SPX**: gõ tiếng Việt có dấu trong ô Ward / mã ngay trong trang (từ đang gõ dở được thay tại chỗ, Space / Enter / ô khác chốt từ).
5. **Xuất Excel hoạt động lại**: nguyên nhân là hộp xác nhận "N hàng chưa có Hub/Sort code. Vẫn xuất?" của trình duyệt không hiện được trong WebView nên lệnh xuất bị hủy ngầm. Giờ hộp xác nhận nằm trong trang; toàn bộ logic xuất giữ nguyên bản gốc: cột `SPX Tracking Number`, `Hub Name`, `Sort Code`, `Ward(Optional)`, trang tính `Sheet1`, tên file `order_pool_mass_update_template_vn_with_optional_ward_<yyyymmdd_hhmmss>.xlsx`, tự lưu vào Tải xuống rồi hiện bảng Tải lại / Chia sẻ / Sao chép / Làm mới. Đã kiểm tra bằng cách chạy luồng xuất và đọc lại file .xlsx tạo ra.
Phiên bản 2.12.1 (versionCode 20).


## Bản 2.13.0: Scan-Qr-SPX tách thành màn hình riêng biệt
Thay đổi kiến trúc (thay cho cách "bảng SPX nằm trong bàn phím" của 2.12.x): Scan-Qr-SPX nay là **một màn hình hoạt động riêng biệt** (`SpxActivity`, toàn màn hình, như một ứng dụng). Nút **SPX** ở hàng trên bàn phím giữ nguyên vị trí và chỉ còn là đường dẫn mở màn hình này.
1. **Tách rời hoàn toàn khỏi bàn phím**: không còn bảng SPX, hàng phím ghép, định tuyến phím hay chế độ thứ tư trong `ScannerKeyboardService`; bàn phím trở lại đúng như 2.11.1 (chỉ thêm nút SPX mở `SpxActivity`). Bỏ các cài đặt chiều cao bảng SPX. Màn hình SPX có cửa sổ thật nên ô nhập, chọn Tỉnh, cuộn, thu phóng... dùng cơ chế gốc của Android; gõ chữ dùng bàn phím đang chọn của máy (kể cả bàn phím này, có Telex tiếng Việt). Nút Back đóng lần lượt các lớp phủ (quét, cài đặt, bảng xuất) rồi mới thoát; camera được nhả khi rời màn hình.
2. **"Xong & xuất Excel" hiện bảng chọn vị trí lưu**: sau khi xuất, Android mở bảng chọn thư mục và tên file (`ACTION_CREATE_DOCUMENT`, mặc định đúng tên file gốc); nút Tải lại trong lịch sử cũng vậy. Hủy bảng chọn thì báo "Đã hủy lưu file" và vẫn dùng được nút Tải / Chia sẻ / Sao chép trong bảng kết quả. Nội dung và tên file giữ đúng bản gốc (cột `SPX Tracking Number`, `Hub Name`, `Sort Code`, `Ward(Optional)`, trang tính `Sheet1`).
3. Giữ từ 2.12.x: màu sắc như bản gốc (cam / navy, nút Sáng/Tối), font chữ theo bàn phím (tắt được trong Cài đặt của trang), không có nút Quét mã nổi, hộp xác nhận xuất Excel nằm trong trang, bỏ game / mascot.
4. Màn hình SPX khóa chiều dọc, xin quyền Camera ngay khi trang cần quét, chọn file DATA bằng bộ chọn file Android. Dữ liệu (hàng đã nhập, DATA, lịch sử file) vẫn lưu trong bộ nhớ ứng dụng.

**Kỹ thuật**: thêm `SpxActivity.kt`; bỏ `SpxPanel.kt`, `SpxFilePickerActivity.kt`, `panelSpx` trong layout; `spx_native.js` rút gọn (xuất file, sao chép, hộp xác nhận, font, Back); `AndroidManifest.xml` khai báo `SpxActivity`. Phiên bản 2.13.0 (versionCode 21).
**Cần thử trên máy thật**: camera quét trong trang, bảng chọn vị trí lưu và file lưu ra mở được bằng Excel, chọn file DATA, Telex khi gõ Ward.


## Bản 2.13.1: nút Thu về bàn phím và hoạt ảnh mở / thu bảng SPX
1. **Nút "Thu về bàn phím"** (biểu tượng bàn phím) ở đầu trang Scan-Qr-SPX, ngay cạnh nút Cài đặt. Bấm vào thì bảng SPX thu lại và bàn phím hiện lại cho ứng dụng bên dưới. Nút Back khi không còn lớp phủ nào để đóng cũng thu về bàn phím theo cách này.
2. **Hoạt ảnh**: bấm nút SPX trên bàn phím thì bảng bung ra từ đáy màn hình (chỗ bàn phím) lên toàn màn hình (`spx_open`); thu về thì bảng co lại xuống đáy rồi mờ dần (`spx_close`), màn hình bên dưới đứng yên (`spx_hold`).
3. Bàn phím tự hiện lại sau khi thu (`ScannerKeyboardService.reshow()`, gọi `requestShowSelf`); phần còn lại của bàn phím không đổi.
Phiên bản 2.13.1 (versionCode 22). Cần thử trên máy thật: hoạt ảnh mượt, bàn phím hiện lại đúng ứng dụng đang soạn (một số máy / ứng dụng có thể cần chạm lại ô nhập).


## Bản 2.13.2: sửa lỗi đang quét bị nhảy về bảng Gõ phím
**Lỗi**: đang ở bảng Quét, sau mỗi lần quét (mã được gõ vào ô và gửi Enter) bàn phím tự nhảy về bảng Gõ phím. Nguyên nhân: ứng dụng bên dưới thường ẩn rồi hiện lại cửa sổ bàn phím khi nhận Enter / chuyển sang ô nhập kế tiếp, mà mỗi lần cửa sổ hiện lại (`onWindowShown`) bàn phím đều đặt lại bảng Gõ phím.
**Sửa**: vẫn giữ quy tắc "tắt rồi mở lại bàn phím thì mặc định vào bảng Gõ phím, không nhớ bảng Quét / Clipboard của lần trước". Chỉ thêm ngoại lệ cho trường hợp cửa sổ chớp tắt / hiện lại do hệ quả của lần quét:
- cửa sổ ẩn rồi hiện lại trong vòng 1,5 giây, hoặc
- cửa sổ ẩn trong vòng 10 giây sau lần quét cuối và hiện lại trong vòng 6 giây
thì giữ nguyên bảng đang dùng; nếu camera đang chạy lúc cửa sổ ẩn thì tự bật lại (kể cả khi tắt "tự bật camera"). Ẩn bàn phím chủ động rồi mở lại sau đó (quá các mốc trên) vẫn vào bảng Gõ phím. Lõi quét (`onCode`, `BarcodeAnalyzer`) không sửa; chỉ ghi lại thời điểm nhận mã ở chỗ gọi.
Phiên bản 2.13.2 (versionCode 23). Cần thử trên máy thật với đúng ứng dụng bạn đang quét vào; nếu ứng dụng đó ẩn bàn phím lâu hơn các mốc trên thì cho mình biết thời gian để chỉnh.


## Bản 2.14.0: thanh gợi ý văn bản (học theo thói quen gõ + gợi ý sửa lỗi)
Thanh gợi ý 3 ô nằm **giữa hàng nút trên và dãy phím**, chỉ hiện ở bảng Gõ phím. Tất cả dựa trên thói quen gõ của chính bạn, chạy hoàn toàn trong máy.
1. **Gợi ý từ kế tiếp**: sau mỗi từ, gợi ý từ hay đi liền theo thói quen của bạn (cặp từ), kể cả từ mở đầu câu (tự viết hoa sau dấu chấm / xuống dòng).
2. **Hoàn tất từ đang gõ**, khớp cả chữ không dấu: gõ `toi` gợi ý `tôi`, `xin chao` gợi ý `chào`. Hoạt động cùng Telex: từ đang soạn cũng được tính.
3. **Gợi ý sửa lỗi**: chữ trông như gõ sai (không có từ nào bắt đầu bằng nó) hiện ở ô đầu dạng nghiêng trong ngoặc kép (chạm để giữ nguyên và ghi nhận từ mới), kèm các từ gần nhất (sai 1 đến 2 ký tự, đảo chữ) màu nhấn, đậm. Nếu bạn từng chọn sửa đúng chữ đó thành từ nào, lần sau từ đó được xếp đầu. **Chỉ gợi ý, không tự sửa**: chạm ô gợi ý mới thay.
4. **Học**: ghi nhận từ khi bạn gõ xong (dấu cách, dấu câu, Enter) hoặc chọn gợi ý. Từ mới gõ lần đầu chỉ được nửa điểm (phòng lỗi gõ sai bị học nhầm), lần thứ hai mới tính là "đã biết". Điểm cũ giảm nhẹ theo thời gian để thói quen gần đây nặng hơn. Có sẵn bộ từ phổ biến nhỏ (`assets/vi_seed.txt`, khoảng 380 âm tiết, 110 cặp từ, 28 từ mở câu) để dùng được ngay.
5. **Riêng tư**: dữ liệu chỉ lưu ở `filesDir/suggest_v1.json` trong bộ nhớ ứng dụng; không dùng mạng, không nằm trong tệp Xuất cài đặt. Không gợi ý và không học ở ô mật khẩu, email, URL, bộ lọc, ô số / điện thoại; không học khi ứng dụng yêu cầu chế độ không cá nhân hóa (`IME_FLAG_NO_PERSONALIZED_LEARNING`). Mã quét, nội dung dán từ Clipboard và nội dung ở màn hình SPX không được học.
6. **Cài đặt** (màn hình chính của ứng dụng, thẻ "Gợi ý văn bản"): công tắc bật / tắt, số từ đã lưu, nút **Xóa dữ liệu đã học** (về lại bộ từ khởi đầu; bàn phím đang chạy cũng bỏ dữ liệu đang giữ trong bộ nhớ). Công tắc được Xuất / Nhập cùng cài đặt (`suggestOn`).
Giao diện thanh gợi ý theo giao diện bảng Bàn phím (màu phím, màu chữ, màu nhấn, font). Chạm ô gợi ý có âm thanh / rung như phím. Chiều cao thanh 40dp, cộng thêm vào tổng chiều cao bàn phím khi ở bảng Gõ phím.
**Kỹ thuật**: thêm `Suggest.kt` (`SuggestStore`, `ViText`), `assets/vi_seed.txt`; sửa `ScannerKeyboardService.kt` (nối vào gõ / xóa / Enter / Telex, `onUpdateSelection`, vòng đời cửa sổ), `keyboard_view.xml`, `activity_main.xml`, `MainActivity.kt`, `Prefs.kt`, `Transfer.kt`. Tính toán chạy ở luồng riêng (khoảng 1 ms mỗi lần gợi ý). Lõi quét, Telex và Clipboard không đổi. Phiên bản 2.14.0 (versionCode 24).
**Giới hạn đã biết**: gợi ý theo từng âm tiết (chưa gợi ý cả cụm); chữ hoa / thường lưu dạng thường rồi viết hoa theo cách bạn đang gõ (chữ đầu hoặc cả từ), nên tên riêng hay viết tắt có thể cần gõ hoa chữ đầu; cần thử trên máy thật với từng ứng dụng vì một số ứng dụng không báo đúng vị trí con trỏ.


## Bản 2.15.0: Scan gửi mã như súng scan (keyboard wedge / Intent), phím kết thúc tùy chọn
**Trước đây**: quét xong, mã được chèn cả chuỗi một lần bằng `commitText` (giống dán chữ) rồi gửi Enter, nên ứng dụng bên dưới coi đó là văn bản được nhập chứ không phải mã từ súng scan.
**Nay** có 3 cách gửi, chọn trong Cài đặt (thẻ **Cách gửi mã quét**), mặc định là cách 1:
1. **Phím như súng scan (keyboard wedge)**: mã được phát thành chuỗi sự kiện phím từng ký tự (nhấn / nhả, tự kèm Shift cho chữ hoa và ký hiệu) từ thiết bị bàn phím, rồi tới phím kết thúc. Ứng dụng nhận `keydown` / `keyup` từng ký tự như khi dùng súng bắn mã kiểu bàn phím; trang web có xử lý phím Enter cũng nhận đúng. Ký tự không có phím tương ứng (ví dụ chữ có dấu) được chèn dạng chữ để mã không bao giờ mất ký tự. Không đi qua gợi ý / tự sửa / học của thanh gợi ý văn bản.
2. **Intent / Broadcast (kiểu DataWedge, Zebra)**: mã gửi bằng broadcast, không cần ô nhập đang chọn. Action mặc định `com.inventory.scannerkeyboard.SCAN`; mã nằm trong khóa dữ liệu tùy chọn (mặc định `com.symbol.datawedge.data_string`) và luôn kèm khóa mặc định của DataWedge, `com.symbol.datawedge.source` = `scanner`, `com.symbol.datawedge.decode_data_string`. Có thể giới hạn gói ứng dụng nhận. Ứng dụng nhận cần đăng ký BroadcastReceiver lúc chạy với đúng action. Không gửi phím kết thúc.
3. **Văn bản chèn một lần**: chế độ cũ, giữ để tương thích.
**Phím kết thúc mã**: công tắc "Tự động gửi phím kết thúc" (trước là "Tự động gửi Enter", nút nhanh trong Công cụ vẫn bật / tắt như cũ) kết hợp lựa chọn **Enter** hoặc **Tab**; tắt công tắc = không gửi phím nào. Vẫn dùng "Độ trễ giữa mã và phím" cũ. Mỗi mã đúng một phím kết thúc.
Cài đặt `scanOutput`, `scanEndKey` được Xuất / Nhập cùng cài đặt (chuỗi Intent thì không).
**Kỹ thuật**: sửa `ScannerKeyboardService.onCode` (chỉ phần gửi mã, mới có `deliverScan`, `sendScanKeys`, `sendScanBroadcast`, `scheduleScanEnd`); chống trùng, rung, độ nhạy, `BarcodeAnalyzer` giữ nguyên. Thêm cài đặt trong `Prefs.kt`, `Transfer.kt`, `activity_main.xml`, `MainActivity.kt`. Phiên bản 2.15.0 (versionCode 25).
**Giới hạn đã biết**: ứng dụng bên dưới thấy sự kiện phím đến từ bàn phím ảo của hệ thống (không phải thiết bị scanner thật có mã nhà sản xuất riêng); ứng dụng chỉ nhận máy quét theo mã thiết bị cụ thể thì dùng cách 2 (Intent). Cần thử trên máy thật với đúng ứng dụng bạn quét vào (cả cách 1 và cách 2).


## Bản 2.16.0: Scan trong màn hình SPX dùng chung bộ quét của bàn phím (đọc được mã vạch)
**Lỗi**: màn hình SPX quét bằng Html5Qrcode (giải mã bằng ZXing JavaScript trong WebView) nên gần như chỉ đọc được mã QR, mã vạch 1 chiều (Code 128...) hầu như không đọc được.
**Sửa**: khi quét trong màn hình SPX, camera và bộ giải mã dùng đúng bộ quét của bàn phím (**CameraX + ML Kit**, `BarcodeAnalyzer` nguyên bản):
1. Khung camera gốc đặt chồng lên đúng vùng quét của trang (kèm khung và tia quét như phần Quét của bàn phím); mã đọc được gửi vào trang để xử lý như trước: điền vào hàng, báo trùng, quét liên tục với Ward chung, đếm số mã, tự đóng khung khi quét đơn.
2. **Dùng chung cài đặt Scan của bàn phím**: danh sách loại mã được quét (mặc định QR, Code 128, Aztec; bật thêm EAN, Code 39... trong Cài đặt, mục chọn loại mã), chống trùng theo thời gian, độ dài rung, cấu hình camera (1280x720, lấy nét liên tục).
3. Nút Đèn, Zoom và chạm lấy nét của khung quét trong trang vẫn dùng được, nay điều khiển camera gốc (nút chỉ hiện khi máy có đèn / zoom).
4. Camera gốc được nhả khi đóng khung quét, rời màn hình, hoặc thu về bàn phím; xin quyền Camera ngay khi cần nếu chưa có. Nếu không mở được camera gốc, khung quét tự đóng và báo lỗi.
5. Chỉ áp dụng trong ứng dụng; mở trang bằng trình duyệt thường vẫn dùng Html5Qrcode như cũ.
**Kỹ thuật**: sửa `SpxActivity.kt` (thêm `LifecycleOwner`, `ensureScanViews`, `beginNativeScan`, `bindScanCamera`, `onNativeCode`, cầu nối `startScan/moveScan/stopScan/setTorch/setZoom/focusAt`), `assets/spx/spx_native.js`, `index.html` (nhánh quét gốc trong `openScanner`, `closeScanner`, `vidTrack`, `applyCam`, mở `__spxOnScan`). `BarcodeAnalyzer`, `ScanOverlayView` và phần Quét của bàn phím không đổi. Phiên bản 2.16.0 (versionCode 26).
**Cần thử trên máy thật**: khung camera gốc nằm đúng và đứng yên trên vùng quét của trang (khung đặt theo vị trí đo từ trang, có đo lại 0,35 s và 0,9 s sau khi mở), quét mã vạch Code 128 và QR, đèn / zoom / lấy nét, quét liên tục, và việc quay lại quét lần hai.


## Bản 2.17.0: chip nội dung vừa sao chép, thanh Công cụ phẳng đồng bộ với hàng trên, hàng trên sát hai mép
1. **Nội dung vừa sao chép hiện trên thanh gợi ý**: khi bạn sao chép chữ ở bất kỳ ứng dụng nào, ô đầu của thanh gợi ý hiện `📋` kèm 16 ký tự đầu của nội dung (rút gọn bằng `…`); chạm để dán nguyên văn vào ô đang nhập rồi chip biến mất. Hai ô còn lại vẫn là gợi ý từ. Chip chỉ hiện khi chưa gõ chữ nào của từ mới, tự hết sau 3 phút hoặc khi đã dán (kể cả dán từ bảng Clipboard). Không hiện với nội dung ứng dụng đánh dấu nhạy cảm (Android 13+), không hiện ở ô mật khẩu, email, URL, số. Nội dung sao chép do chính bàn phím tạo ra (dán ảnh...) không tạo chip. Công tắc **Hiện nội dung vừa sao chép** trong thẻ "Gợi ý văn bản" (mặc định bật, `clipChip`); tắt gợi ý chữ thì chip vẫn hiện riêng một mình nếu công tắc này bật.
2. **Thanh nhóm Công cụ**: bỏ khung viền bo góc, nay là một thanh phẳng cùng màu nền với vùng hàng trên, rộng đủ bề ngang bàn phím, nút canh giữa đối xứng (nhiều hàng thì mỗi hàng đều canh giữa). Vị trí vẫn nằm ngay phía trên hàng trên như cũ. **Đồng bộ kích thước**: nút Công cụ dùng đúng cỡ nút, khoảng cách, số nút mỗi hàng, bo góc và dock của hàng trên (`ScanLayout.toolsEffective`); riêng "cách mép" (padBottom) vẫn theo thông số của nhóm. Bản xem trước trong Tùy chỉnh nút Scan không còn vẽ khung viền.
3. **Hàng trên sát hai mép**: bỏ đệm 4dp mỗi bên và phần trừ lề; nút ngoài cùng sát mép màn hình, các nút chia đều tối đa chiều ngang (ví dụ 8 nút trên màn 392dp: mỗi nút 49dp thay vì 46dp, tổng đúng bằng bề ngang). Chỉ áp dụng cho hàng trên (và thanh Công cụ); hàng dưới giữ nguyên.
Phiên bản 2.17.0 (versionCode 27). Cần thử trên máy thật: chip (sao chép ở ứng dụng khác rồi mở bàn phím ở ô nhập), thanh Công cụ mở / đóng, nút hàng trên có chạm sát mép hay bị cắt ở màn hình bo cong.


## Bản 2.18.0: chip hình ảnh vừa sao chép, bảng Emoji, bảng Lịch âm dương (trong thanh nhóm Công cụ)
1. **Chip hình ảnh vừa sao chép**: ngoài chữ, khi bạn sao chép một **ảnh** thì ô đầu của thanh gợi ý hiện hình thu nhỏ kèm chữ "Ảnh"; chạm để dán (đưa thẳng vào ô nhập nếu ô nhận được ảnh, không thì đặt ảnh lên khay nhớ tạm và báo bạn dán bằng thao tác của ứng dụng, giống dán ảnh từ bảng Clipboard). Quy tắc như chip chữ: chỉ hiện khi chưa gõ chữ nào của từ mới, hết sau 3 phút hoặc khi đã dán, chỉ một chip mới nhất (chữ hoặc ảnh), tắt / bật bằng công tắc "Hiện nội dung vừa sao chép". Ảnh cũng được lưu vào bảng Clipboard như trước.
2. **Bảng Emoji** (nút Emoji trong thanh nhóm Công cụ): khoảng 1.900 emoji theo 9 nhóm chuẩn Unicode (mặt cười, con người, động vật, đồ ăn, hoạt động, du lịch, đồ vật, biểu tượng, cờ) kèm mục **Gần đây** (40 emoji mới dùng, lưu trong máy). Thanh nhóm ở trên, lưới cuộn ở giữa (cột tự chia theo bề ngang), hàng dưới có phím **ABC** (về bàn phím chữ) và phím xóa (giữ để xóa liên tục). Chỉ hiện emoji mà phiên bản Android của máy vẽ được (tránh ô vuông). Nguồn dữ liệu `assets/emoji.txt` (unicode-emoji-json, MIT). Chưa có chọn tông màu da và tìm kiếm.
3. **Bảng Lịch** (nút Lịch trong thanh nhóm Công cụ): lịch tháng **dương lịch quốc tế** (tuần bắt đầu Thứ Hai) với **âm lịch Việt Nam** ngay dưới mỗi ngày (mùng 1 hiện "1/tháng", tháng nhuận có chữ n), đánh dấu hôm nay, ngày lễ dương lịch (Tết Dương lịch, 8/3, 30/4, 1/5, 1/6, 2/9, 20/10, 20/11, Giáng sinh...) và âm lịch (Tết Nguyên Đán, Giao thừa, Nguyên Tiêu, Giỗ Tổ, Phật Đản, Đoan Ngọ, Vu Lan, Trung Thu, Ông Táo...), mùng 1 và Rằm. Chạm một ngày để xem thứ, ngày dương, ngày âm kèm năm Can Chi, ngày Can Chi và tên ngày lễ; nút **Chèn dương** (vd `25/12/2026`) và **Chèn dương + âm** (vd `25/12/2026 (17/11 ÂL)`) đưa ngày vào ô nhập; vuốt ngang hoặc nút ◀ ▶ đổi tháng, nút Hôm nay về hiện tại. Thuật toán âm lịch (`LunarCalendar.kt`, múi giờ UTC+7, tính tháng nhuận theo Trung khí) đã kiểm tra với các ngày Tết 2020 đến 2026, Trung Thu 2024 và 2025, tháng nhuận 2020 và 2023; riêng các ngày trước năm 1976 có thể lệch một ngày do miền Nam từng dùng múi giờ UTC+8.
4. Hai bảng mở bằng nút trong thanh nhóm Công cụ (nút mới `emoji`, `cal`, tự thêm vào nhóm Công cụ cho bố cục cũ; vẫn kéo qua lại giữa các nhóm trong Tùy chỉnh nút Scan), **cao đúng bằng dãy phím gõ** nên đổi qua lại không bị giật chiều cao và chỉnh chiều cao cùng một thanh kéo. Mở lại bàn phím luôn vào bảng Gõ phím như trước. Giao diện (màu phím, màu chữ, bo góc, font) theo bảng Bàn phím.
**Kỹ thuật**: thêm `EmojiPanel.kt`, `CalendarPanel.kt`, `LunarCalendar.kt`, `assets/emoji.txt`, `ic_emoji.xml`, `ic_calendar.xml`; sửa `ScannerKeyboardService.kt` (chế độ 3 / 4, `showExtra`, `syncExtraHeight`, chip ảnh), `ScanLayout.kt`, `Prefs.kt` (`emojiRecent`), `keyboard_view.xml` (`panelExtra`). Phiên bản 2.18.0 (versionCode 28).
**Cần thử trên máy thật**: hình thu nhỏ của chip ảnh và dán ảnh vào ứng dụng bạn dùng, danh sách emoji trên máy Android đời cũ, bảng Lịch (vuốt, chèn ngày), chiều cao hai bảng so với dãy phím.

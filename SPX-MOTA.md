# Scan-Qr-SPX (SPX Express – Order Pool)

Màn hình riêng biệt (như một ứng dụng toàn màn hình), mở bằng nút **SPX** ở hàng trên của bàn phím. Là web app `assets/spx/index.html` chạy trong WebView của `SpxActivity`, hoạt động offline.
Dùng để nhập nhanh **mã vận đơn SPX** và tự điền nơi giao hàng; **không** gõ vào ô của ứng dụng khác (việc đó là của bảng Quét).

## Mỗi hàng nhập gồm 4 trường
`SPX Tracking Number` → `Ward` → `Hub (Deli station)` → `Sort code`.
Nhập mã (gõ, quét camera, hoặc máy bắn mã), chọn Tỉnh và Ward thì Hub và Sort code tự điền. Báo lỗi và kêu bíp khi mã trùng.

## Chức năng
- **Quét camera** trong trang (nút camera trên từng hàng): dùng đúng bộ quét của bàn phím (CameraX + ML Kit, cùng lựa chọn loại mã và cài đặt chống trùng / rung) nên đọc được cả QR lẫn mã vạch; đèn pin, zoom, chạm để lấy nét. Có thể quét liên tục. Không còn nút Quét mã nổi.
- **Ward chung**: đặt một Ward cho cả đợt quét; mỗi mã quét xong tự điền và tự sang hàng mới. Tự nhảy hàng khi nhập đủ (bật / tắt trong Cài đặt).
- **Gợi ý Ward** gõ không dấu; tra ngược theo Hub.
- **Xong & xuất Excel**: chia sẻ (bảng chia sẻ Android) hoặc lưu vào Tải xuống; sao chép tất cả mã; lịch sử các file đã xuất.
- **DATA** (6.134 dòng Tỉnh, Ward, Deli station, Sort code): cập nhật bằng file `.xlsx` / `.csv` hoặc link Google Sheet, có xem trước, gộp hoặc thay thế, xử lý trùng. Cần mật khẩu 6 số. Áp dụng riêng cho máy này, hoặc cho mọi người nếu cấu hình đồng bộ Firebase (`config.js`, `SYNC_URL`, hiện để trống).
- **Cài đặt**: ngôn ngữ Việt / English, âm báo và âm lượng, tự nhảy hàng, đồng bộ font chữ với bàn phím.

## Cách hoạt động
- Tách rời hoàn toàn khỏi bàn phím: nút SPX chỉ mở màn hình này, bàn phím không chứa gì của SPX.
- Gõ chữ dùng bàn phím đang chọn của điện thoại (kể cả bàn phím này, có Telex tiếng Việt để tra Ward có dấu).
- **Xong & xuất Excel**: hiện bảng chọn vị trí lưu của điện thoại (chọn thư mục, đổi tên); Chia sẻ dùng bảng chia sẻ của Android.
- Màu sắc giữ nguyên như bản gốc (cam / navy, có nút Sáng/Tối); font chữ theo bàn phím (tắt được trong Cài đặt).
- Nút **Thu về bàn phím** (biểu tượng bàn phím, cạnh nút Cài đặt) thu bảng về bàn phím có hoạt ảnh; bấm nút SPX trên bàn phím thì bảng bung ra từ bàn phím.
- Nút Back đóng lần lượt các lớp phủ rồi thu về bàn phím; camera tự nhả khi rời màn hình; dữ liệu đã nhập được giữ.

## Đã bỏ
Game Ocean Life, hiệu ứng mascot, giao diện động, chế độ trò chơi, xoay màn hình, cài app / chia sẻ app, service worker.

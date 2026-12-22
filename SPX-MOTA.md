# Bảng Scan-Qr-SPX (SPX Express – Order Pool)

Bảng thứ tư của bàn phím, mở bằng nút **SPX** ở hàng trên. Là web app `assets/spx/index.html` chạy trong WebView, hoạt động offline.
Dùng để nhập nhanh **mã vận đơn SPX** và tự điền nơi giao hàng; **không** gõ vào ô của ứng dụng khác (việc đó là của bảng Quét).

## Mỗi hàng nhập gồm 4 trường
`SPX Tracking Number` → `Ward` → `Hub (Deli station)` → `Sort code`.
Nhập mã (gõ, quét camera, hoặc máy bắn mã), chọn Tỉnh và Ward thì Hub và Sort code tự điền. Báo lỗi và kêu bíp khi mã trùng.

## Chức năng
- **Quét camera** trong trang (nút camera trên từng hàng): đèn pin, zoom, chạm để lấy nét. Có thể quét liên tục. Không còn nút Quét mã nổi.
- **Ward chung**: đặt một Ward cho cả đợt quét; mỗi mã quét xong tự điền và tự sang hàng mới. Tự nhảy hàng khi nhập đủ (bật / tắt trong Cài đặt).
- **Gợi ý Ward** gõ không dấu; tra ngược theo Hub.
- **Xong & xuất Excel**: chia sẻ (bảng chia sẻ Android) hoặc lưu vào Tải xuống; sao chép tất cả mã; lịch sử các file đã xuất.
- **DATA** (6.134 dòng Tỉnh, Ward, Deli station, Sort code): cập nhật bằng file `.xlsx` / `.csv` hoặc link Google Sheet, có xem trước, gộp hoặc thay thế, xử lý trùng. Cần mật khẩu 6 số. Áp dụng riêng cho máy này, hoặc cho mọi người nếu cấu hình đồng bộ Firebase (`config.js`, `SYNC_URL`, hiện để trống).
- **Cài đặt**: ngôn ngữ Việt / English, âm báo và âm lượng, tự nhảy hàng, đồng bộ font chữ với bàn phím.

## Trong bàn phím
- Mở ra toàn màn hình như một ứng dụng; nút phóng to / thu nhỏ ở đầu trang, kéo thanh chiều cao để chọn mức khác.
- Chạm ô nhập: hàng phím gõ của bàn phím hiện bên dưới, trang co lại; tổng chiều cao không đổi. Telex bật (gõ tiếng Việt có dấu). Chạm ra ngoài hoặc Enter (không có xử lý riêng) để thu phím.
- Màu sắc giữ nguyên như bản gốc (cam / navy, có nút Sáng/Tối); font chữ theo bàn phím (tắt được trong Cài đặt).
- Rời bảng hoặc ẩn bàn phím: camera của trang tắt; dữ liệu đã nhập được giữ.

## Đã bỏ khỏi bản nhúng
Game Ocean Life, hiệu ứng mascot, giao diện động, chế độ trò chơi, xoay màn hình, cài app / chia sẻ app, service worker.

# Nhật ký thay đổi

Chỉ ghi những gì **phiên bản hiện tại** đang làm được. Lịch sử các bản trước không còn được lưu ở đây.

## [1.4.0] — đang phát triển (chưa phát hành, chưa chạy thử trên Windows: `NOT_RUN`)

### Giao diện (đã làm, chạy thử trên Linux/Xvfb; Windows `NOT_RUN`)
- **Bố cục Mới (dạng Tab, mặc định):** danh sách tab bên trái (dải màu, chấm và chip trạng thái, proxy, khóa), game ở giữa, bảng **Thông tin tab** bên phải (ghi chú, màu, proxy, khóa, đồng bộ, xem log, khởi động lại game). Cửa sổ hẹp thì tự thu gọn bảng. Chuyển về **Cổ điển** ở Xem → Bố cục. Chưa làm: thanh trượt FPS/tốc độ theo từng tab (V2 chỉ có FPS/tốc độ toàn cục trong Options).
- Hộp thoại Proxy Management có nút **Dán từ clipboard**.
- Menu mới **Xem** (Dạng Tab/Lưới, Kích thước màn hình tab, **Phóng**, **Nội suy ảnh**, Toàn màn hình **F11**, Phóng to/Khôi phục). Hai mục Phóng/Nội suy mặc định "Tự động" = đúng cách vẽ của 1.3.1; chọn "Số nguyên" + "Gần nhất" để hình luôn nét. Lựa chọn được nhớ trong `tabs.txt`.
- Menu **File**: Xuất/Nhập bộ dữ liệu (.zip, mật khẩu proxy mã hóa lại bằng cụm mật khẩu; để trống = không xuất mật khẩu), Khôi phục từ sao lưu, Mở thư mục dữ liệu. Menu **Help**: Mở thư mục dữ liệu, Xuất báo cáo lỗi (không chứa proxy).
- Menu **Xem → Giao diện**: Tối (mặc định) hoặc Sáng; áp dụng khi mở lại chương trình.
- Chuột phải vào tiêu đề tab: **Ghi chú tab**, **Màu tab** (dải màu bên trái), **Khóa tab** (chặn đóng/xóa nhầm, kể cả "Đóng tất cả game"). Lưu trong `tabs.txt` (dòng `meta|`).
- Cửa sổ nhớ vị trí, kích thước, trạng thái phóng to. Toàn màn hình chưa kiểm chứng trên Windows thật.

### Dữ liệu (đã làm, kiểm thử `BUILD_VERIFIED` trên Linux)
- `tabs.txt`, `proxies.txt`, `tab_proxies.txt` có dòng đầu `#che779 schema=2`; tệp cũ tự chuyển đổi khi mở.
- Mật khẩu proxy được mã hóa AES-GCM (khóa ngẫu nhiên trong `.key`); mật khẩu cũ dạng chữ thường tự được mã hóa lần ghi đầu.
- Ghi nguyên tử cho cả ba tệp; lần ghi đầu mỗi phiên sao lưu bản cũ vào `backup/<ngày-giờ>/` (giữ 5 bản).
- Linux/Termux: mỗi bản một thư mục `~/.che779/Che779-EmulatorV2`; dữ liệu cũ ở `~/.che779` được **chép** sang (không xóa bản cũ).

## [1.3.1] — Bản phát hành (chỉ Windows)

- **Nhật ký build:** CI đăng log mỗi lần push main lên Release `buildlog`; Phát hành kiểm tra thẻ khớp `VERSION`.
So với 1.3.0: sửa an toàn luồng khi đổi proxy theo tab (chạy trên luồng giao diện), ghi `tabs.txt` qua tệp tạm rồi thay thế, ngắt các luồng còn sót của game khi đóng tab, giãn tối thiểu 30 giây giữa hai lần dọn RAM tự động. Chưa chạy thử trên Windows (`NOT_RUN`).

> Từ 1.3.0 repo này chỉ dành cho Windows. Bản Linux nằm ở Che779-Linux.

### Che779 Emulator V2
- Nhiều tab trong **một cửa sổ, một tiến trình Java**; mở sẵn 12 tab ở lần chạy đầu. Chủ dự án xác nhận chạy tốt với đủ 12 tab trên Windows.
- Mỗi tab có thiết bị, RMS (dữ liệu lưu game), class loader và proxy riêng; tab lỗi hoặc thoát không kéo sập tab khác, có nút **Khởi động lại game** và **Xem log**.
- Chế độ **Tab** và **Lưới**; kích thước màn hình tab từ 176×208 đến 360×640; game tự thu phóng vừa ô.
- Đồng bộ phím và chuột (kể cả cuộn chuột) giữa các tab được chọn.
- Proxy HTTP/SOCKS5 riêng từng tab hoặc chia vòng từ kho proxy; lưu và khôi phục khi mở lại.
- Thay IP máy chủ: `server.txt` trong jar game, rồi máy chủ chọn từ `servers.txt`, rồi tự nhập.
- Thanh dưới hiện CPU và HEAP; dọn RAM ngay hoặc tự dọn theo ngưỡng HEAP 60–90%.
- Menu **Che779**: Sleep, tự Sleep, giảm FPS, tốc độ game, giảm đồ họa, màu.
- IPC TCP `127.0.0.1` (có giới hạn 16 kết nối, 64 KiB mỗi dòng, chờ đọc 10 giây, bộ đọc JSON chặt), thêm lệnh `add_tab`, `open`, `slots`.
- Dữ liệu lưu ngoài thư mục chương trình (`%APPDATA%\Che779\Che779-EmulatorV2` hoặc `~/.che779`).

### Phát hành và build
- Mỗi lần gắn thẻ `vX.Y.Z`, GitHub tự build, chạy kiểm thử và tạo `Che779-EmulatorV2-<phiên bản>.zip` cùng `SHA256SUMS.txt`.
- Script build Windows (`.cmd`, `.ps1`); không cần `unzip`. Gắn thẻ `vX.Y.Z` → Actions build trên Windows, đóng zip và tạo `SHA256SUMS.txt` (mã băm tính sau cùng trên đúng file zip).

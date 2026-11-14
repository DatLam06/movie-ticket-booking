# Giao thức TCP Socket Server Quét Vé — CineVerse (Phiên bản 2)

## 1. Thông số kết nối
- **Giao thức truyền tải:** TCP Socket, văn bản thuần mã hóa **UTF-8**.
- **Cổng mặc định:** `9090` (cấu hình `ticket.server.port` trong `application.properties`).
- **Quy tắc bản tin:** Mỗi yêu cầu và phản hồi nằm trên **một dòng** kết thúc bằng xuống dòng (`\n` hoặc `\r\n`); các trường ngăn cách bởi dấu `|`.
- **Ràng buộc & Bảo mật phiên:**
    - Độ dài tối đa mỗi dòng: **256 ký tự** (vượt quá trả về `ERR|BAD_REQUEST`).
    - Thời gian chờ phía Client: tối đa **3 giây** để kết nối, **10 giây** để chờ phản hồi từ server.
    - Thời gian chờ phía Server (Idle Timeout): **60 giây** không nhận lệnh sẽ gửi `ERR|TIMEOUT` và đóng kết nối.
    - Giới hạn đăng nhập sai: tối đa **3 lần liên tiếp**, sau lần thứ 3 server tự đóng kết nối.

## 2. Danh sách lệnh (Client -> Server)
- **Đăng nhập:** `LOGIN|<email>|<mật_khẩu>` $\rightarrow$ Thành công: `OK|STAFF` | Lỗi: `ERR|AUTH_FAILED`, `ERR|FORBIDDEN`, `ERR|BAD_REQUEST`.
- **Soát vé:** `VERIFY|<mã_vé>` $\rightarrow$ Thành công: `OK|<tên_phim>|<ghế>|<dd/MM/yyyy HH:mm>` | Lỗi (kiểm tra tuần tự): `ERR|NOT_LOGGED_IN`, `ERR|BAD_REQUEST`, `ERR|NOT_FOUND`, `ERR|NOT_PAID`, `ERR|SHOW_ENDED`, `ERR|ALREADY_USED`.
- **Ngắt kết nối:** `QUIT` $\rightarrow$ Thành công: `BYE` (server đóng socket ngay sau khi gửi).

## 3. Bảng mã lỗi đầy đủ
| Mã lỗi | Ý nghĩa kỹ thuật | Thông báo gợi ý hiển thị trên Client |
| :--- | :--- | :--- |
| `AUTH_FAILED` | Sai email/mật khẩu hoặc tài khoản bị khóa (`LOCKED`) | Sai thông tin đăng nhập |
| `FORBIDDEN` | Đăng nhập đúng nhưng vai trò không phải `STAFF` | Tài khoản không có quyền soát vé |
| `NOT_LOGGED_IN` | Gửi `VERIFY` khi chưa `LOGIN` thành công | Vui lòng đăng nhập trước |
| `NOT_FOUND` | Không tìm thấy mã vé trong hệ thống | Không tìm thấy vé |
| `NOT_PAID` | Đơn đặt vé chưa thanh toán (`CONFIRMED`) hoặc đã hủy | Vé chưa thanh toán |
| `SHOW_ENDED` | Suất chiếu đã hủy, đã kết thúc hoặc quá giờ chiếu | Suất chiếu đã kết thúc |
| `ALREADY_USED` | Vé đã được quét trước đó (`checked_in_at IS NOT NULL`) | Vé đã được sử dụng |
| `BAD_REQUEST` | Lệnh không hợp lệ, thiếu tham số hoặc dài quá 256 ký tự | Yêu cầu không hợp lệ |
| `TIMEOUT` | Client không gửi lệnh quá 60 giây | Kết nối đã đóng do không hoạt động |
| `SERVER_ERROR` | Lỗi hệ thống hoặc mất kết nối CSDL đột xuất (Bổ sung V2) | Lỗi hệ thống máy chủ, vui lòng thử lại |
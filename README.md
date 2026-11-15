# CineVerse - Hệ thống đặt vé xem phim trực tuyến

Đồ án môn Công nghệ Java. Ứng dụng web Spring Boot (Controller - Service - Repository), giao diện Thymeleaf + Bootstrap 5, cơ sở dữ liệu MySQL qua Spring Data JPA. Có xử lý đồng thời (khóa ghế, tự hủy đơn quá hạn) và lập trình mạng (Socket server trong ứng dụng + chương trình client quét vé riêng).

## 1. Yêu cầu cài đặt

| Công cụ | Phiên bản |
|---|---|
| JDK | 17 trở lên (ghi đúng theo `pom.xml` của nhóm: `<java.version>`) |
| MySQL Server + MySQL Workbench | MySQL 8.0.16 trở lên (cần cho ràng buộc `CHECK`) |
| Maven | Dùng sẵn trong IntelliJ, hoặc `mvnw` kèm theo dự án |
| IDE | IntelliJ IDEA (Community cũng được) |
| Git | bản mới |

## 2. Lấy mã nguồn

```bash
git clone <URL-REPO>
cd movie-ticket-booking
```

Mở thư mục `movie-ticket-booking` bằng IntelliJ (File > Open > chọn file `pom.xml` > Open as Project), chờ Maven tải thư viện xong.

## 3. Tạo cơ sở dữ liệu (MySQL Workbench)

1. Mở MySQL Workbench, kết nối vào MySQL Server (thường là `Local instance MySQL80`, user `root`).
2. Mở cửa sổ query mới (nút `SQL+` hoặc `Ctrl+T`) và chạy lệnh tạo database:

```sql
CREATE DATABASE IF NOT EXISTS movie_ticket_booking
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;
USE movie_ticket_booking;
```

3. Chạy **lần lượt** hai file script (đều nằm trong `src/main/resources`):
    - `schema.sql`: tạo 12 bảng. Mở bằng `File > Open SQL Script`, chọn `schema.sql`, bảo đảm góc trên đang chọn schema `movie_ticket_booking` (nếu chưa, chạy `USE movie_ticket;` ở dòng đầu), rồi bấm biểu tượng tia sét để chạy.
    - `data.sql`: nạp dữ liệu mẫu (tài khoản, phim, rạp, suất chiếu, đơn đặt vé...).
4. Kiểm tra nhanh: chạy `SELECT COUNT(*) FROM Movie;` phải ra 25 dòng.

> Muốn nạp lại từ đầu: chạy `DROP DATABASE movie_ticket_booking;` rồi làm lại bước 2 và 3. Không chạy `data.sql` hai lần trên cùng một database (sẽ báo lỗi trùng khóa).

## 4. Cấu hình kết nối (đổi mật khẩu MySQL)

Mỗi người có mật khẩu MySQL khác nhau, nên **không sửa mật khẩu trực tiếp trong `application.properties`** (sẽ bị đẩy lên Git và gây xung đột). Làm như sau:

1. Trong thư mục `src/main/resources`, tạo file mới tên `application-local.properties` (file này đã được `.gitignore` bỏ qua):

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/movie_ticket?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Ho_Chi_Minh&allowPublicKeyRetrieval=true&useSSL=false
spring.datasource.username=root
spring.datasource.password=MAT_KHAU_MYSQL_CUA_BAN
```

2. Đảm bảo `application.properties` chung của nhóm có các dòng sau (TV1 giữ file này):

```properties
spring.config.import=optional:classpath:application-local.properties
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver
spring.jpa.hibernate.ddl-auto=validate
spring.jpa.open-in-view=false
spring.sql.init.mode=never
spring.thymeleaf.cache=false
server.port=8080
ticket.server.port=9090
booking.hold-minutes=10
```

- `ddl-auto=validate`: Hibernate chỉ kiểm tra bảng khớp entity, **không** tự tạo hay sửa bảng (bảng do `schema.sql` tạo).
- `spring.sql.init.mode=never`: Spring không tự chạy `data.sql` mỗi lần khởi động.

3. Nếu MySQL chạy cổng khác `3306` hoặc đặt tên database khác, sửa trong `application-local.properties`.

## 5. Chạy ứng dụng web

**Cách 1 - IntelliJ:** mở `MovieTicketBookingApplication.java`, bấm nút chạy (Run) bên cạnh `main`.

**Cách 2 - dòng lệnh:**

```bash
./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
```

Khi console có dòng `Started MovieTicketBookingApplication`, mở trình duyệt vào <http://localhost:8080>. Trang quản trị: <http://localhost:8080/admin/dashboard>.

## 6. Tài khoản mẫu (mật khẩu chung: `123456`)

| Vai trò | Email |
|---|---|
| Quản trị viên (ADMIN) | `admin@movie.vn` |
| Nhân viên soát vé (STAFF) | `staff1@movie.vn`, `staff2@movie.vn` |
| Khách hàng (CUSTOMER) | `an.nguyen@gmail.com`, `linhmai@gmail.com` và các email còn lại trong `data.sql` |
| Tài khoản bị khóa (để thử) | `yen.cao@gmail.com`, `khoa.ho@gmail.com` |

## 7. Chương trình quét vé (Socket)

- **Server** tự khởi động cùng ứng dụng web, lắng nghe cổng `ticket.server.port` (mặc định `9090`). Cần chạy ứng dụng web trước.
- **Client** là project riêng `ticket-scanner-client`:

```bash
cd ticket-scanner-client
mvn clean package
java -jar target/ticket-scanner-client.jar localhost 9090
```

Hoặc mở project trong IntelliJ rồi chạy lớp `Main`. Đăng nhập bằng tài khoản STAFF (`staff1@movie.vn` / `123456`), nhập mã vé (ví dụ `TK0001-1`, xem trong bảng `BookingDetail`) để kiểm tra.
- Chạy cùng lúc 3 client: mở 3 cửa sổ terminal và chạy lệnh trên ở mỗi cửa sổ (hoặc dùng script `run-3-clients` nếu nhóm đã viết).

## 8. Chạy kiểm thử đa luồng

```bash
./mvnw test -Dtest=BookingConcurrencyTest
```

Kết quả mong đợi: nhiều luồng cùng đặt một ghế, chỉ đúng một luồng thành công.

## 9. Ảnh poster

Ảnh nằm ở `src/main/resources/static/images/posters/`, tên file phải trùng cột `poster_url` trong `data.sql` (ví dụ `/images/posters/mai.jpg`). Thiếu ảnh nào thì trang phim đó hiện ô trống.

## 10. Lỗi thường gặp

| Thông báo | Nguyên nhân và cách xử lý |
|---|---|
| `Access denied for user 'root'@'localhost'` | Sai mật khẩu trong `application-local.properties`. |
| `Communications link failure` | MySQL chưa chạy. Windows: mở `Services`, khởi động `MySQL80`. Kiểm tra đúng cổng `3306`. |
| `Unknown database 'movie_ticket'` | Chưa chạy lệnh `CREATE DATABASE` ở mục 3. |
| `Public Key Retrieval is not allowed` | Thiếu `allowPublicKeyRetrieval=true` trong chuỗi kết nối. |
| `Schema-validation: missing table [...]` hoặc `wrong column type` | Chưa chạy `schema.sql`, hoặc `schema.sql` lệch entity. Chạy lại script, kiểm tra tên bảng và cột. |
| `Duplicate entry '1' for key 'PRIMARY'` | Đã chạy `data.sql` hai lần. Xóa database và làm lại mục 3. |
| `Port 8080 was already in use` | Đổi `server.port=8081` trong `application-local.properties` hoặc tắt chương trình đang chiếm cổng. |
| Chữ tiếng Việt bị lỗi (`?` hoặc ký tự lạ) | Tạo database bằng `utf8mb4` (mục 3), file `.sql` lưu UTF-8, chuỗi kết nối có `characterEncoding=UTF-8`. |
| Mất icon, menu thả xuống không mở | Thiếu `bootstrap-icons.css` và thư mục `fonts`, hoặc đang dùng Bootstrap 4. Dùng Bootstrap 5.3 (`bootstrap.min.css` và `bootstrap.bundle.min.js`), build lại và `Ctrl+F5`. |
| `Check constraint ... is not supported` hoặc lệnh `CHECK` bị bỏ qua | MySQL thấp hơn 8.0.16. Nâng cấp MySQL. |
| Lỗi `release version 17 not supported` | JDK đang chọn thấp hơn yêu cầu. IntelliJ: File > Project Structure > SDK. |

## 11. Quy trình Git cho thành viên

```bash
git config user.name  "Họ tên của bạn"
git config user.email "email-dang-ky-github@..."

git switch main && git pull                 # luôn cập nhật trước khi làm
git switch -c feature/tv2-movie-crud        # mỗi chức năng một nhánh riêng
# ... viết code, commit thường xuyên ...
git add .
git commit -m "feat(movie): thêm form sửa phim"
git push -u origin feature/tv2-movie-crud   # rồi mở Pull Request vào main trên GitHub
```

- Không đẩy thẳng lên `main`. Mỗi Pull Request cần ít nhất một người khác xem; nhóm trưởng bấm merge (chọn "Create a merge commit" hoặc "Rebase and merge", không chọn "Squash").
- Không commit: `target/`, `.idea/`, `application-local.properties`, mật khẩu thật.

## 12. Cấu trúc thư mục chính

```
movie-ticket-booking/
├── pom.xml
├── README.md
├── ticket-scanner-client/            # chương trình client quét vé (Socket), project riêng
└── src/
    ├── main/java/com/example/movieticketbooking/
    │   ├── config/  controller/  dto/  entity/  exception/
    │   ├── network/                  # Socket server
    │   ├── repository/  schedule/  service/
    └── main/resources/
        ├── application.properties
        ├── schema.sql  data.sql
        ├── static/ (css, js, images/posters)
        └── templates/ (layout, admin, customer, auth, error)
```

## 13. Thành viên

| Thành viên                         | Phụ trách chính |
|------------------------------------|---|
| Thành viên 1 (Lâm Tấn Đạt)         | Nền tảng, bảo mật, Socket server |
| Thành viên 2 (Đoàn Tô Gia Bảo)     | Phim, trang khách hàng, thống kê |
| Thành viên 3 (Nguyễn Trung Kiên)   | Rạp, phòng, ghế, suất chiếu, CSDL |
| Thành viên 4 (Nguyễn Thị Hồng Diễm) | Đặt vé, xử lý đồng thời |
| Thành viên 5 (Phạm Minh Hưng)      | Thanh toán, tài khoản, client quét vé |

(Điền họ tên và mã sinh viên vào bảng khi nộp.)


## Hướng dẫn chạy Client Soát Vé (TCP Socket - Port 9090)

1. **Khởi động Server chính:** Chạy ứng dụng Spring Boot (`MovieTicketBookingApplication`) để mở cổng TCP Socket `9090`.
2. **Chạy 1 Client đơn lẻ (qua file JAR):**
   ```bash
   cd ticket-scanner-client
   mvnw.cmd clean package -q
   java -Dfile.encoding=UTF-8 -jar target/ticket-scanner-client-1.0.0.jar 127.0.0.1 9090
   ```
   *(Có thể cấu hình sẵn `server.host` và `server.port` trong `ticket-scanner-client/src/main/resources/config.properties`).*
3. **Chạy kiểm thử 3 Client đồng thời (Windows):**
   Chạy trực tiếp file script `ticket-scanner-client/run-3-clients.bat` để tự động đóng gói và mở 3 cửa sổ Client cùng lúc.
4. **Tài khoản soát vé mẫu (`STAFF`):** `staff1@movie.vn` / `123456`.



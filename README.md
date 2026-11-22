# CineVerse - Hệ thống đặt vé xem phim trực tuyến

Đồ án môn Công nghệ Java. Ứng dụng web Spring Boot (Controller - Service - Repository), giao diện Thymeleaf + Bootstrap 5.3, cơ sở dữ liệu MySQL 8.0 qua Spring Data JPA. Có xử lý đồng thời (khóa bi quan giữ ghế, tác vụ nền tự hủy đơn quá hạn) và lập trình mạng (TCP Socket Server tích hợp + chương trình Client quét vé độc lập).

## 1. Yêu cầu cài đặt

| Công cụ | Phiên bản |
|---|---|
| JDK | 17 |
| MySQL Server + MySQL Workbench | MySQL 8.0.16 trở lên (cần cho ràng buộc `CHECK`) |
| Maven | Dùng sẵn trong IntelliJ, hoặc `mvnw` kèm theo dự án |
| IDE | IntelliJ IDEA (Community hoặc Ultimate) |
| Git | Bản mới nhất |

## 2. Lấy mã nguồn

```bash
git clone https://github.com/DatLam06/movie-ticket-booking
cd movie-ticket-booking
```

Mở thư mục `movie-ticket-booking` bằng IntelliJ (`File > Open` → chọn file `pom.xml` → `Open as Project`), chờ Maven tải thư viện xong.

## 3. Tạo cơ sở dữ liệu (MySQL Workbench)

1. Mở MySQL Workbench, kết nối vào MySQL Server (thường là `Local instance MySQL80`, user `root`).
2. Mở cửa sổ query mới (`Ctrl+T`) và chạy lệnh tạo database:

```sql
CREATE DATABASE IF NOT EXISTS movie_ticket_booking
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;
USE movie_ticket_booking;
```

3. Chạy **lần lượt** hai file script (nằm trong `src/main/resources`):
    - `schema.sql`: tạo 12 bảng (`ENGINE=InnoDB`) và 7 chỉ mục (Index). Bảo đảm đang chọn schema `movie_ticket_booking` (hoặc chạy `USE movie_ticket_booking;` ở dòng đầu), rồi bấm biểu tượng tia sét để chạy.
    - `data.sql`: nạp dữ liệu mẫu (tài khoản, phim, rạp, phòng, ghế, suất chiếu, đơn đặt vé...).
4. Kiểm tra nhanh: chạy `SELECT COUNT(*) FROM Movie;` phải ra 25 dòng.

> Muốn nạp lại từ đầu: chạy `DROP DATABASE movie_ticket_booking;` rồi làm lại bước 2 và 3. Không chạy `data.sql` hai lần trên cùng một database (sẽ báo lỗi trùng khóa).

## 4. Cấu hình kết nối (đổi mật khẩu MySQL)

Mỗi máy có mật khẩu MySQL khác nhau, nên **không sửa mật khẩu trực tiếp trong `application.properties`** (tránh xung đột Git). Làm như sau:

1. Trong thư mục `src/main/resources`, tạo file mới tên `application-local.properties` (đã được `.gitignore` bỏ qua):

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/movie_ticket_booking?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Ho_Chi_Minh&allowPublicKeyRetrieval=true&useSSL=false
spring.datasource.username=root
spring.datasource.password=MAT_KHAU_MYSQL_CUA_BAN
```

2. File `application.properties` chung của nhóm đã cấu hình sẵn:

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

- `ddl-auto=validate`: Hibernate chỉ kiểm tra bảng khớp entity, **không** tự tạo hay sửa bảng.
- `spring.sql.init.mode=never`: Spring không tự chạy `data.sql` mỗi lần khởi động.

## 5. Chạy ứng dụng web

**Cách 1 - IntelliJ:** Mở `MovieTicketBookingApplication.java`, bấm nút **Run** bên cạnh hàm `main`.

**Cách 2 - Dòng lệnh:**

```bash
./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
```

Khi console có dòng `Started MovieTicketBookingApplication`, mở trình duyệt vào <http://localhost:8080>. Trang quản trị: <http://localhost:8080/admin/dashboard>.

## 6. Tài khoản mẫu (mật khẩu chung: `123456`)

| Vai trò | Email |
|---|---|
| Quản trị viên (ADMIN) | `admin@movie.vn` |
| Nhân viên soát vé (STAFF) | `staff1@movie.vn`, `staff2@movie.vn` |
| Khách hàng (CUSTOMER) | `an.nguyen@gmail.com`, `linhmai@gmail.com` và các email khác trong `data.sql` |
| Tài khoản bị khóa (LOCKED) | `yen.cao@gmail.com`, `khoa.ho@gmail.com` |

## 7. Chương trình quét vé (TCP Socket - Port 9090)

1. **Khởi động Server chính:** Chạy ứng dụng Spring Boot (`MovieTicketBookingApplication`) trước để mở cổng TCP Socket `9090`.
2. **Chạy 1 Client đơn lẻ (project riêng `ticket-scanner-client`):**

```bash
cd ticket-scanner-client
..\mvnw.cmd clean package -q        # Mac/Linux: ../mvnw clean package -q
java -Dfile.encoding=UTF-8 -jar target/ticket-scanner-client-1.0.0.jar 127.0.0.1 9090
```

*(Có thể cấu hình sẵn `server.host` và `server.port` trong `ticket-scanner-client/src/main/resources/config.properties`, hoặc mở project trong IntelliJ rồi chạy lớp `Main`.)*

3. **Chạy kiểm thử 3 Client đồng thời (Windows):**
   Chạy trực tiếp file script `ticket-scanner-client/run-3-clients.bat` để tự động đóng gói và mở 3 cửa sổ Client cùng lúc.
4. **Đăng nhập soát vé (`STAFF`):** `staff1@movie.vn` / `123456` (hoặc `staff2@movie.vn` / `123456`), sau đó nhập mã vé (xem trong bảng `BookingDetail`) để kiểm tra.

## 8. Chạy kiểm thử đa luồng

```bash
./mvnw test -Dtest=BookingConcurrencyTest
```

Kết quả mong đợi: 20 luồng cùng đặt một ghế A1, chỉ đúng 1 luồng thành công (`PENDING`), 19 luồng còn lại nhận `SeatAlreadyBookedException`.

## 9. Ảnh poster

Ảnh nằm ở `src/main/resources/static/images/posters/`, tên file phải trùng cột `poster_url` trong `data.sql` (ví dụ `/images/posters/mai.jpg`).

## 10. Lỗi thường gặp

| Thông báo | Nguyên nhân và cách xử lý |
|---|---|
| `Access denied for user 'root'@'localhost'` | Sai mật khẩu trong `application-local.properties`. |
| `Communications link failure` | MySQL chưa chạy. Windows: mở `Services`, khởi động `MySQL80`. Kiểm tra cổng `3306`. |
| `Unknown database 'movie_ticket_booking'` | Chưa chạy lệnh `CREATE DATABASE` ở mục 3. |
| `Public Key Retrieval is not allowed` | Thiếu `allowPublicKeyRetrieval=true` trong chuỗi kết nối. |
| `Schema-validation: missing table [...]` | Chưa chạy `schema.sql`, hoặc `schema.sql` lệch entity. |
| `Duplicate entry '1' for key 'PRIMARY'` | Đã chạy `data.sql` hai lần. Xóa database và làm lại mục 3. |
| `Port 8080 was already in use` | Đổi `server.port=8081` trong `application-local.properties` hoặc tắt tiến trình đang chiếm cổng. |
| Chữ tiếng Việt bị lỗi (`?` hoặc ký tự lạ) | Tạo database bằng `utf8mb4` (mục 3), chuỗi kết nối có `characterEncoding=UTF-8`. |
| `Check constraint ... is not supported` | MySQL thấp hơn 8.0.16. Cần nâng cấp MySQL. |
| Lỗi `release version 17 not supported` | JDK đang chọn thấp hơn 17. IntelliJ: `File > Project Structure > SDK`. |

## 11. Quy trình Git cho thành viên

```bash
git config user.name  "Họ tên của bạn"
git config user.email "email-dang-ky-github@..."

git switch main && git pull
git switch -c feature/tv2-movie-crud
git add .
git commit -m "feat(movie): thêm form sửa phim"
git push -u origin feature/tv2-movie-crud
```

- Không đẩy thẳng lên `main`. Mỗi Pull Request cần ít nhất 1 thành viên duyệt trước khi merge.
- Không commit: `target/`, `.idea/`, `application-local.properties`, mật khẩu thật.

## 12. Cấu trúc thư mục chính

```
movie-ticket-booking/
├── pom.xml
├── README.md
├── ticket-scanner-client/            # Chương trình Client quét vé (TCP Socket), project Maven riêng
└── src/
    ├── main/java/com/example/movieticketbooking/
    │   ├── config/      controller/  dto/       entity/    exception/
    │   ├── repository/  schedule/    security/  service/   socket/
    └── main/resources/
        ├── application.properties
        ├── schema.sql  data.sql
        ├── static/ (css, js, images/posters)
        └── templates/ (layout, fragments, admin, customer, auth, error)
```

## 13. Thành viên thực hiện

| STT | Họ và tên | MSSV | Phụ trách chính |
|---|---|---|---|
| 1 | Lâm Tấn Đạt | 2001240068 | Nền tảng, Spring Security, Global Exception, TCP Socket Server |
| 2 | Đoàn Tô Gia Bảo | 2001240026 | Use Case, Phim & Thể loại, Trang khách hàng, Thống kê |
| 3 | Nguyễn Trung Kiên | 2001240223 | CSDL 12 bảng, Rạp, Phòng, Ghế, Suất chiếu |
| 4 | Nguyễn Thị Hồng Diễm | 2001240078 | Sơ đồ ghế, Khóa đồng thời `PESSIMISTIC_WRITE`, `@Scheduled`, Test JUnit |
| 5 | Phạm Minh Hưng | 2001240163 | Thanh toán, Hoàn tiền, Vé điện tử, Admin User, TCP Scanner Client |
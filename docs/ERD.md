# Sơ đồ ERD - CineVerse (12 bảng)

Bản Mermaid này xem trực tiếp trên GitHub (mở file `docs/ERD.md`). Muốn chèn vào báo cáo: dán nội dung khối
`erDiagram` vào https://mermaid.live hoặc https://dbdiagram.io, xuất ảnh PNG rồi chèn vào Hình 1 của mục 2.2.

```mermaid
erDiagram
    Role ||--o{ Users : "1-N"
    Movie ||--o{ Movie_Genre : "N-N qua bảng trung gian"
    Genre ||--o{ Movie_Genre : ""
    Cinema ||--o{ Room : "1-N"
    Room ||--o{ Seat : "1-N"
    Movie ||--o{ Showtime : "1-N"
    Room ||--o{ Showtime : "1-N"
    Users ||--o{ Booking : "1-N"
    Showtime ||--o{ Booking : "1-N"
    Booking ||--o{ BookingDetail : "1-N"
    Seat ||--o{ BookingDetail : "1-N"
    Booking ||--o{ Payment : "1-N"

    Role { int role_id PK
           string role_name UK }
    Users { int user_id PK
            int role_id FK
            string full_name
            string email UK
            string password
            string phone
            datetime created_at
            string status }
    Movie { int movie_id PK
            string title
            text description
            int duration
            date release_date
            string director
            text actors
            string age_rating
            string poster_url
            string status }
    Genre { int genre_id PK
            string genre_name UK }
    Movie_Genre { int movie_id PK, FK
                  int genre_id PK, FK }
    Cinema { int cinema_id PK
             string cinema_name
             string address
             string city
             string phone
             string status }
    Room { int room_id PK
           int cinema_id FK
           string room_name
           int total_rows
           int seats_per_row
           int capacity
           string room_type }
    Seat { int seat_id PK
           int room_id FK
           string seat_number
           string row_label
           int col_number
           string seat_type
           string status }
    Showtime { int showtime_id PK
               int movie_id FK
               int room_id FK
               datetime start_time
               datetime end_time
               decimal ticket_price
               string status }
    Booking { int booking_id PK
              int user_id FK
              int showtime_id FK
              string booking_code UK
              datetime booking_time
              decimal total_amount
              string status
              datetime expires_at }
    BookingDetail { int booking_detail_id PK
                    int booking_id FK
                    int seat_id FK
                    decimal price
                    string ticket_code UK
                    datetime checked_in_at }
    Payment { int payment_id PK
              int booking_id FK
              string payment_method
              datetime payment_time
              decimal amount
              string transaction_code
              string status }
```

## Ràng buộc duy nhất (UNIQUE) đáng nhớ khi vấn đáp
- `Room(cinema_id, room_name)`: một rạp không có hai phòng trùng tên.
- `Seat(room_id, seat_number)` và `Seat(room_id, row_label, col_number)`: không trùng ghế trong một phòng.
- `BookingDetail(booking_id, seat_id)`: một ghế chỉ xuất hiện một lần trong một đơn.

## Chỉ mục (INDEX)
| Chỉ mục | Phục vụ |
|---|---|
| `Showtime(room_id, start_time)` | Kiểm tra chồng giờ chiếu trong cùng phòng |
| `Showtime(movie_id, start_time)` | Trang chọn suất chiếu theo phim và ngày |
| `Booking(showtime_id, status)` | Tìm ghế đang bị chiếm của một suất |
| `Booking(status, expires_at)` | Tác vụ nền tự hủy đơn PENDING quá hạn |

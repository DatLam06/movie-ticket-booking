package com.example.movieticketbooking.repository;

import com.example.movieticketbooking.entity.Movie;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface StatisticsRepository extends JpaRepository<Movie, Integer> {

    // Danh sách rạp cho dropdown lọc (không cần chạm vào CinemaRepository của TV3)
    @Query(value = "SELECT cinema_id, cinema_name FROM Cinema ORDER BY cinema_name ASC", nativeQuery = true)
    List<Object[]> findCinemaOptions();

    // Danh sách phim cho dropdown lọc
    @Query(value = "SELECT movie_id, title FROM Movie ORDER BY title ASC", nativeQuery = true)
    List<Object[]> findMovieOptions();

    // 1. Tổng doanh thu: chỉ tính Payment có status = 'SUCCESS'
    @Query(value = """
            SELECT COALESCE(SUM(p.amount), 0)
            FROM Payment p
            JOIN Booking b ON p.booking_id = b.booking_id
            JOIN Showtime s ON b.showtime_id = s.showtime_id
            JOIN Room r ON s.room_id = r.room_id
            WHERE p.status = 'SUCCESS'
              AND (:fromDate IS NULL OR p.payment_time >= :fromDate)
              AND (:toDate IS NULL OR p.payment_time <= :toDate)
              AND (:cinemaId IS NULL OR r.cinema_id = :cinemaId)
              AND (:movieId IS NULL OR s.movie_id = :movieId)
            """, nativeQuery = true)
    Double getTotalRevenue(@Param("fromDate") LocalDateTime fromDate,
                           @Param("toDate") LocalDateTime toDate,
                           @Param("cinemaId") Integer cinemaId,
                           @Param("movieId") Integer movieId);

    // 2. Tổng số đơn đã thanh toán (CONFIRMED)
    @Query(value = """
            SELECT COUNT(DISTINCT b.booking_id)
            FROM Booking b
            JOIN Showtime s ON b.showtime_id = s.showtime_id
            JOIN Room r ON s.room_id = r.room_id
            JOIN Payment p ON p.booking_id = b.booking_id AND p.status = 'SUCCESS'
            WHERE b.status = 'CONFIRMED'
              AND (:fromDate IS NULL OR p.payment_time >= :fromDate)
              AND (:toDate IS NULL OR p.payment_time <= :toDate)
              AND (:cinemaId IS NULL OR r.cinema_id = :cinemaId)
              AND (:movieId IS NULL OR s.movie_id = :movieId)
            """, nativeQuery = true)
    Long getTotalConfirmedBookings(@Param("fromDate") LocalDateTime fromDate,
                                   @Param("toDate") LocalDateTime toDate,
                                   @Param("cinemaId") Integer cinemaId,
                                   @Param("movieId") Integer movieId);

    // 3. Tổng số ghế/vé đã bán (BookingDetail của đơn CONFIRMED)
    @Query(value = """
            SELECT COUNT(bd.booking_detail_id)
            FROM BookingDetail bd
            JOIN Booking b ON bd.booking_id = b.booking_id
            JOIN Showtime s ON b.showtime_id = s.showtime_id
            JOIN Room r ON s.room_id = r.room_id
            JOIN Payment p ON p.booking_id = b.booking_id AND p.status = 'SUCCESS'
            WHERE b.status = 'CONFIRMED'
              AND (:fromDate IS NULL OR p.payment_time >= :fromDate)
              AND (:toDate IS NULL OR p.payment_time <= :toDate)
              AND (:cinemaId IS NULL OR r.cinema_id = :cinemaId)
              AND (:movieId IS NULL OR s.movie_id = :movieId)
            """, nativeQuery = true)
    Long getTotalTicketsSold(@Param("fromDate") LocalDateTime fromDate,
                             @Param("toDate") LocalDateTime toDate,
                             @Param("cinemaId") Integer cinemaId,
                             @Param("movieId") Integer movieId);

    // 4. Tổng sức chứa của các suất chiếu (dùng tính tỷ lệ lấp đầy chung)
    @Query(value = """
            SELECT COALESCE(SUM(r.capacity), 0)
            FROM Showtime s
            JOIN Room r ON s.room_id = r.room_id
            WHERE s.status <> 'CANCELLED'
              AND (:fromDate IS NULL OR s.start_time >= :fromDate)
              AND (:toDate IS NULL OR s.start_time <= :toDate)
              AND (:cinemaId IS NULL OR r.cinema_id = :cinemaId)
              AND (:movieId IS NULL OR s.movie_id = :movieId)
            """, nativeQuery = true)
    Long getTotalShowtimeCapacity(@Param("fromDate") LocalDateTime fromDate,
                                  @Param("toDate") LocalDateTime toDate,
                                  @Param("cinemaId") Integer cinemaId,
                                  @Param("movieId") Integer movieId);

    // 5. Doanh thu theo ngày (Biểu đồ cột - tab Ngày)
    @Query(value = """
            SELECT DATE_FORMAT(p.payment_time, '%d/%m') AS label,
                   DATE(p.payment_time) AS sort_key,
                   COALESCE(SUM(p.amount), 0) AS revenue
            FROM Payment p
            JOIN Booking b ON p.booking_id = b.booking_id
            JOIN Showtime s ON b.showtime_id = s.showtime_id
            JOIN Room r ON s.room_id = r.room_id
            WHERE p.status = 'SUCCESS'
              AND (:fromDate IS NULL OR p.payment_time >= :fromDate)
              AND (:toDate IS NULL OR p.payment_time <= :toDate)
              AND (:cinemaId IS NULL OR r.cinema_id = :cinemaId)
              AND (:movieId IS NULL OR s.movie_id = :movieId)
            GROUP BY DATE(p.payment_time), DATE_FORMAT(p.payment_time, '%d/%m')
            ORDER BY sort_key ASC
            """, nativeQuery = true)
    List<Object[]> getRevenueByDate(@Param("fromDate") LocalDateTime fromDate,
                                    @Param("toDate") LocalDateTime toDate,
                                    @Param("cinemaId") Integer cinemaId,
                                    @Param("movieId") Integer movieId);

    // 6. Doanh thu theo tháng (Biểu đồ cột - tab Tháng)
    @Query(value = """
            SELECT DATE_FORMAT(p.payment_time, '%m/%Y') AS label,
                   DATE_FORMAT(p.payment_time, '%Y-%m') AS sort_key,
                   COALESCE(SUM(p.amount), 0) AS revenue
            FROM Payment p
            JOIN Booking b ON p.booking_id = b.booking_id
            JOIN Showtime s ON b.showtime_id = s.showtime_id
            JOIN Room r ON s.room_id = r.room_id
            WHERE p.status = 'SUCCESS'
              AND (:fromDate IS NULL OR p.payment_time >= :fromDate)
              AND (:toDate IS NULL OR p.payment_time <= :toDate)
              AND (:cinemaId IS NULL OR r.cinema_id = :cinemaId)
              AND (:movieId IS NULL OR s.movie_id = :movieId)
            GROUP BY DATE_FORMAT(p.payment_time, '%Y-%m'), DATE_FORMAT(p.payment_time, '%m/%Y')
            ORDER BY sort_key ASC
            """, nativeQuery = true)
    List<Object[]> getRevenueByMonth(@Param("fromDate") LocalDateTime fromDate,
                                     @Param("toDate") LocalDateTime toDate,
                                     @Param("cinemaId") Integer cinemaId,
                                     @Param("movieId") Integer movieId);

    // 7. Doanh thu theo rạp (GROUP BY Cinema)
    @Query(value = """
            SELECT c.cinema_name,
                   COALESCE(SUM(p.amount), 0) AS revenue
            FROM Payment p
            JOIN Booking b ON p.booking_id = b.booking_id
            JOIN Showtime s ON b.showtime_id = s.showtime_id
            JOIN Room r ON s.room_id = r.room_id
            JOIN Cinema c ON r.cinema_id = c.cinema_id
            WHERE p.status = 'SUCCESS'
              AND (:fromDate IS NULL OR p.payment_time >= :fromDate)
              AND (:toDate IS NULL OR p.payment_time <= :toDate)
              AND (:cinemaId IS NULL OR c.cinema_id = :cinemaId)
              AND (:movieId IS NULL OR s.movie_id = :movieId)
            GROUP BY c.cinema_id, c.cinema_name
            ORDER BY revenue DESC
            """, nativeQuery = true)
    List<Object[]> getRevenueByCinema(@Param("fromDate") LocalDateTime fromDate,
                                      @Param("toDate") LocalDateTime toDate,
                                      @Param("cinemaId") Integer cinemaId,
                                      @Param("movieId") Integer movieId);

    // 8. Hiệu suất theo phim: số suất, vé đã bán, tổng sức chứa, doanh thu (GROUP BY Movie)
    @Query(value = """
            SELECT m.movie_id,
                   m.title,
                   COUNT(DISTINCT s.showtime_id) AS showtime_count,
                   COALESCE(SUM(st_stats.tickets_sold), 0) AS tickets_sold,
                   COALESCE(SUM(r.capacity), 0) AS total_capacity,
                   COALESCE(SUM(st_stats.revenue), 0) AS revenue
            FROM Movie m
            JOIN Showtime s ON s.movie_id = m.movie_id AND s.status <> 'CANCELLED'
            JOIN Room r ON s.room_id = r.room_id
            LEFT JOIN (
                SELECT b.showtime_id,
                       COUNT(bd.booking_detail_id) AS tickets_sold,
                       COALESCE(SUM(bd.price), 0) AS revenue
                FROM Booking b
                JOIN BookingDetail bd ON bd.booking_id = b.booking_id
                JOIN Payment p ON p.booking_id = b.booking_id AND p.status = 'SUCCESS'
                WHERE b.status = 'CONFIRMED'
                  AND (:fromDate IS NULL OR p.payment_time >= :fromDate)
                  AND (:toDate IS NULL OR p.payment_time <= :toDate)
                GROUP BY b.showtime_id
            ) st_stats ON st_stats.showtime_id = s.showtime_id
            WHERE (:cinemaId IS NULL OR r.cinema_id = :cinemaId)
              AND (:movieId IS NULL OR m.movie_id = :movieId)
            GROUP BY m.movie_id, m.title
            HAVING COALESCE(SUM(st_stats.tickets_sold), 0) > 0
            ORDER BY revenue DESC
            """, nativeQuery = true)
    List<Object[]> getMoviePerformance(@Param("fromDate") LocalDateTime fromDate,
                                       @Param("toDate") LocalDateTime toDate,
                                       @Param("cinemaId") Integer cinemaId,
                                       @Param("movieId") Integer movieId);

    // Tổng số suất chiếu (không tính suất đã hủy)
    @Query(value = """
            SELECT COUNT(*)
            FROM Showtime s
            WHERE s.status <> 'CANCELLED'
              AND (:fromDate IS NULL OR s.start_time >= :fromDate)
              AND (:toDate IS NULL OR s.start_time <= :toDate)
            """, nativeQuery = true)
    Long getTotalShowtimes(@Param("fromDate") LocalDateTime fromDate,
                           @Param("toDate") LocalDateTime toDate);

    // Tổng số khách hàng (vai trò CUSTOMER)
    @Query(value = """
            SELECT COUNT(*)
            FROM Users u
            JOIN Role r ON u.role_id = r.role_id
            WHERE r.role_name = 'CUSTOMER'
            """, nativeQuery = true)
    Long getTotalCustomers();

    // Đếm số lượng đơn theo 4 trạng thái (CONFIRMED, PENDING, CANCELLED, EXPIRED)
    @Query(value = """
            SELECT b.status, COUNT(*)
            FROM Booking b
            WHERE (:fromDate IS NULL OR b.booking_time >= :fromDate)
              AND (:toDate IS NULL OR b.booking_time <= :toDate)
            GROUP BY b.status
            """, nativeQuery = true)
    List<Object[]> getBookingStatusCounts(@Param("fromDate") LocalDateTime fromDate,
                                          @Param("toDate") LocalDateTime toDate);

    // 5 đơn đặt vé gần nhất cho bảng Dashboard
    @Query(value = """
            SELECT b.booking_id,
                   b.booking_code,
                   u.full_name,
                   m.title,
                   s.start_time,
                   b.total_amount,
                   b.status
            FROM Booking b
            JOIN Users u ON b.user_id = u.user_id
            JOIN Showtime s ON b.showtime_id = s.showtime_id
            JOIN Movie m ON s.movie_id = m.movie_id
            ORDER BY b.booking_time DESC
            LIMIT 5
            """, nativeQuery = true)
    List<Object[]> getRecentBookings();

    // 13. Doanh thu riêng từ Bắp & Nước (chỉ tính đơn CONFIRMED có Payment SUCCESS)
    @Query(value = """
            SELECT COALESCE(SUM(bc.subtotal), 0)
            FROM BookingCombo bc
            JOIN Booking b ON bc.booking_id = b.booking_id
            JOIN Showtime s ON b.showtime_id = s.showtime_id
            JOIN Room r ON s.room_id = r.room_id
            JOIN Payment p ON p.booking_id = b.booking_id AND p.status = 'SUCCESS'
            WHERE b.status = 'CONFIRMED'
              AND COALESCE(p.payment_time, b.booking_time) >= :fromDate
              AND COALESCE(p.payment_time, b.booking_time) < :toDate
              AND (:cinemaId = 0 OR r.cinema_id = :cinemaId)
              AND (:movieId = 0 OR s.movie_id = :movieId)
            """, nativeQuery = true)
    Double getComboRevenue(@Param("fromDate") LocalDateTime fromDate,
                           @Param("toDate") LocalDateTime toDate,
                           @Param("cinemaId") int cinemaId,
                           @Param("movieId") int movieId);

    // 14. Tổng số lượng combo bắp nước đã bán
    @Query(value = """
            SELECT COALESCE(SUM(bc.quantity), 0)
            FROM BookingCombo bc
            JOIN Booking b ON bc.booking_id = b.booking_id
            JOIN Showtime s ON b.showtime_id = s.showtime_id
            JOIN Room r ON s.room_id = r.room_id
            JOIN Payment p ON p.booking_id = b.booking_id AND p.status = 'SUCCESS'
            WHERE b.status = 'CONFIRMED'
              AND COALESCE(p.payment_time, b.booking_time) >= :fromDate
              AND COALESCE(p.payment_time, b.booking_time) < :toDate
              AND (:cinemaId = 0 OR r.cinema_id = :cinemaId)
              AND (:movieId = 0 OR s.movie_id = :movieId)
            """, nativeQuery = true)
    Long getTotalCombosSold(@Param("fromDate") LocalDateTime fromDate,
                            @Param("toDate") LocalDateTime toDate,
                            @Param("cinemaId") int cinemaId,
                            @Param("movieId") int movieId);

    // 15. Hiệu suất theo từng Combo Bắp & Nước (GROUP BY Combo)
    @Query(value = """
            SELECT c.name,
                   COALESCE(SUM(bc.quantity), 0) AS qty_sold,
                   COALESCE(SUM(bc.subtotal), 0) AS revenue
            FROM BookingCombo bc
            JOIN Combo c ON bc.combo_id = c.combo_id
            JOIN Booking b ON bc.booking_id = b.booking_id
            JOIN Showtime s ON b.showtime_id = s.showtime_id
            JOIN Room r ON s.room_id = r.room_id
            JOIN Payment p ON p.booking_id = b.booking_id AND p.status = 'SUCCESS'
            WHERE b.status = 'CONFIRMED'
              AND COALESCE(p.payment_time, b.booking_time) >= :fromDate
              AND COALESCE(p.payment_time, b.booking_time) < :toDate
              AND (:cinemaId = 0 OR r.cinema_id = :cinemaId)
              AND (:movieId = 0 OR s.movie_id = :movieId)
            GROUP BY c.combo_id, c.name
            ORDER BY revenue DESC
            """, nativeQuery = true)
    List<Object[]> getComboPerformance(@Param("fromDate") LocalDateTime fromDate,
                                       @Param("toDate") LocalDateTime toDate,
                                       @Param("cinemaId") int cinemaId,
                                       @Param("movieId") int movieId);
}
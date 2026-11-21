package com.example.movieticketbooking.repository;

import com.example.movieticketbooking.entity.Booking;
import com.example.movieticketbooking.entity.Movie;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AdminBookingRepository extends JpaRepository<Booking, Integer> {

    // Danh sách đơn đặt vé cho Admin: tìm theo mã đơn hoặc tên khách, lọc trạng thái, phân trang
    @Query(value = """
            SELECT b.booking_id,
                   b.booking_code,
                   u.full_name,
                   m.title,
                   b.total_amount,
                   b.status,
                   b.booking_time
            FROM Booking b
            JOIN Users u ON b.user_id = u.user_id
            JOIN Showtime s ON b.showtime_id = s.showtime_id
            JOIN Movie m ON s.movie_id = m.movie_id
            WHERE (:keyword = ''
                   OR LOWER(b.booking_code) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(u.full_name) LIKE LOWER(CONCAT('%', :keyword, '%')))
              AND (:status = '' OR b.status = :status)
            """,
            countQuery = """
            SELECT COUNT(*)
            FROM Booking b
            JOIN Users u ON b.user_id = u.user_id
            WHERE (:keyword = ''
                   OR LOWER(b.booking_code) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(u.full_name) LIKE LOWER(CONCAT('%', :keyword, '%')))
              AND (:status = '' OR b.status = :status)
            """,
            nativeQuery = true)
    Page<Object[]> searchAdminBookings(@Param("keyword") String keyword,
                                       @Param("status") String status,
                                       Pageable pageable);

    // Thông tin tổng quan của 1 đơn đặt vé
    @Query(value = """
            SELECT b.booking_id,
                   b.booking_code,
                   u.full_name,
                   m.title,
                   s.start_time,
                   c.cinema_name,
                   r.room_name,
                   b.total_amount,
                   b.status
            FROM Booking b
            JOIN Users u ON b.user_id = u.user_id
            JOIN Showtime s ON b.showtime_id = s.showtime_id
            JOIN Movie m ON s.movie_id = m.movie_id
            JOIN Room r ON s.room_id = r.room_id
            JOIN Cinema c ON r.cinema_id = c.cinema_id
            WHERE b.booking_id = :bookingId
            """, nativeQuery = true)
    List<Object[]> findBookingHeader(@Param("bookingId") Integer bookingId);

    // Danh sách ghế và trạng thái từng vé trong đơn
    @Query(value = """
            SELECT st.seat_number,
                   st.seat_type,
                   bd.price,
                   bd.ticket_code,
                   bd.checked_in_at
            FROM BookingDetail bd
            JOIN Seat st ON bd.seat_id = st.seat_id
            WHERE bd.booking_id = :bookingId
            ORDER BY st.row_label ASC, st.col_number ASC
            """, nativeQuery = true)
    List<Object[]> findBookingTickets(@Param("bookingId") Integer bookingId);

    // Lịch sử các lần thanh toán của đơn
    @Query(value = """
            SELECT p.payment_time,
                   p.payment_method,
                   p.amount,
                   p.status,
                   p.transaction_code
            FROM Payment p
            WHERE p.booking_id = :bookingId
            ORDER BY p.payment_time DESC, p.payment_id DESC
            """, nativeQuery = true)
    List<Object[]> findBookingPayments(@Param("bookingId") Integer bookingId);
}
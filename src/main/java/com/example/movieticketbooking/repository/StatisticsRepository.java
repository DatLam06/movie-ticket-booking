package com.example.movieticketbooking.repository;

import com.example.movieticketbooking.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface StatisticsRepository extends JpaRepository<Payment, Integer> {

    // 1. Tổng doanh thu (Chỉ tính Payment có status = 'SUCCESS')
    @Query("SELECT SUM(p.amount) FROM Payment p JOIN p.booking b JOIN b.showtime s " +
            "WHERE p.status = 'SUCCESS' AND " +
            "(:cinemaId IS NULL OR s.room.cinema.id = :cinemaId) AND " +
            "(:movieId IS NULL OR s.movie.id = :movieId)")
    Double getTotalRevenue(@Param("cinemaId") Integer cinemaId, @Param("movieId") Integer movieId);

    // 2. Tổng số vé đã bán (Dựa vào BookingDetail của đơn CONFIRMED)
    @Query("SELECT COUNT(bd.id) FROM BookingDetail bd JOIN bd.booking b JOIN b.showtime s " +
            "WHERE b.status = 'CONFIRMED' AND " +
            "(:cinemaId IS NULL OR s.room.cinema.id = :cinemaId) AND " +
            "(:movieId IS NULL OR s.movie.id = :movieId)")
    Long getTotalTicketsSold(@Param("cinemaId") Integer cinemaId, @Param("movieId") Integer movieId);

    // 3. Doanh thu theo ngày để vẽ biểu đồ Chart.js[cite: 59]
    @Query("SELECT DATE(p.paymentTime) as date, SUM(p.amount) as revenue " +
            "FROM Payment p JOIN p.booking b JOIN b.showtime s " +
            "WHERE p.status = 'SUCCESS' AND " +
            "(:cinemaId IS NULL OR s.room.cinema.id = :cinemaId) " +
            "GROUP BY DATE(p.paymentTime) ORDER BY date ASC")
    List<Object[]> getRevenueByDate(@Param("cinemaId") Integer cinemaId);

    // 4. Bảng hiệu suất theo phim[cite: 59]
    @Query("SELECT m.title, COUNT(bd.id) as tickets, SUM(bd.price) as revenue " +
            "FROM BookingDetail bd JOIN bd.booking b JOIN b.showtime s JOIN s.movie m " +
            "WHERE b.status = 'CONFIRMED' " +
            "GROUP BY m.id, m.title ORDER BY revenue DESC")
    List<Object[]> getMoviePerformance();
}
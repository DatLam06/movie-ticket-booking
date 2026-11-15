package com.example.movieticketbooking.repository;

import com.example.movieticketbooking.entity.Showtime;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * TV3 - Truy vấn suất chiếu. (TV4 có ShowtimeLockRepository riêng để khóa dòng PESSIMISTIC_WRITE.)
 * Tham số rỗng ("") hoặc 0 nghĩa là không lọc theo tham số đó.
 */
public interface ShowtimeRepository extends JpaRepository<Showtime, Integer> {

    /**
     * Kiểm tra chồng giờ: hai khoảng [s1,e1] và [s2,e2] giao nhau khi s1 < e2 và e1 > s2.
     * Ở đây: start_cũ < end_mới VÀ end_cũ > start_mới. excludeId = 0 khi tạo mới, = id đang sửa khi cập nhật.
     */
    @Query("select count(s) from Showtime s where s.room.id = :roomId and s.status = 'AVAILABLE' " +
           "and s.startTime < :newEnd and s.endTime > :newStart " +
           "and (:excludeId = 0 or s.id <> :excludeId)")
    long countOverlapping(@Param("roomId") Integer roomId,
                          @Param("newStart") LocalDateTime newStart,
                          @Param("newEnd") LocalDateTime newEnd,
                          @Param("excludeId") Integer excludeId);

    /** Trang quản trị: tìm theo tên phim, trạng thái, rạp, khoảng thời gian bắt đầu. */
    @Query(value = "select s from Showtime s join fetch s.movie m join fetch s.room r join fetch r.cinema c where " +
                   "(:q = '' or lower(m.title) like lower(concat('%', :q, '%'))) " +
                   "and (:status = '' or s.status = :status) " +
                   "and (:cinemaId = 0 or c.id = :cinemaId) " +
                   "and s.startTime >= :from and s.startTime < :to",
           countQuery = "select count(s) from Showtime s where " +
                   "(:q = '' or lower(s.movie.title) like lower(concat('%', :q, '%'))) " +
                   "and (:status = '' or s.status = :status) " +
                   "and (:cinemaId = 0 or s.room.cinema.id = :cinemaId) " +
                   "and s.startTime >= :from and s.startTime < :to")
    Page<Showtime> searchAdmin(@Param("q") String q,
                               @Param("status") String status,
                               @Param("cinemaId") Integer cinemaId,
                               @Param("from") LocalDateTime from,
                               @Param("to") LocalDateTime to,
                               Pageable pageable);

    /**
     * Trang khách: suất AVAILABLE của một ngày, rạp ACTIVE, lọc theo phim, thành phố, tên rạp.
     * Sắp xếp sẵn theo rạp -> loại phòng -> giờ chiếu để Service nhóm lại.
     */
    @Query("select s from Showtime s join fetch s.movie m join fetch s.room r join fetch r.cinema c where " +
           "s.status = 'AVAILABLE' and c.status = 'ACTIVE' and m.status <> 'ENDED' " +
           "and s.startTime >= :from and s.startTime < :to " +
           "and (:movieId = 0 or m.id = :movieId) " +
           "and (:city = '' or c.city = :city) " +
           "and (:q = '' or lower(c.cinemaName) like lower(concat('%', :q, '%'))) " +
           "order by c.cinemaName, r.roomType, s.startTime")
    List<Showtime> findForDay(@Param("movieId") Integer movieId,
                              @Param("city") String city,
                              @Param("q") String q,
                              @Param("from") LocalDateTime from,
                              @Param("to") LocalDateTime to);

    long countByRoom_Id(Integer roomId);

    /** Số đơn đặt vé đã phát sinh trên suất chiếu (mọi trạng thái). */
    @Query("select count(b) from Booking b where b.showtime.id = :showtimeId")
    long countBookings(@Param("showtimeId") Integer showtimeId);
}

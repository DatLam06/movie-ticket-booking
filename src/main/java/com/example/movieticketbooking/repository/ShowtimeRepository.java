package com.example.movieticketbooking.repository;

import com.example.movieticketbooking.entity.Showtime;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;


public interface ShowtimeRepository extends JpaRepository<Showtime, Integer> {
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

    /** Các suất AVAILABLE của một phòng bắt đầu trong khoảng [from, to), theo giờ chiếu; dùng để chia khung giờ. */
    @Query("select s from Showtime s join fetch s.movie where s.room.id = :roomId and s.status = 'AVAILABLE' " +
           "and s.startTime < :to and s.endTime > :from and (:excludeId = 0 or s.id <> :excludeId) " +
           "order by s.startTime")
    List<Showtime> findActiveInRoom(@Param("roomId") Integer roomId,
                                    @Param("from") LocalDateTime from,
                                    @Param("to") LocalDateTime to,
                                    @Param("excludeId") Integer excludeId);

    long countByRoom_Id(Integer roomId);

    /** Số đơn đặt vé đã phát sinh trên suất chiếu (mọi trạng thái). */
    @Query("select count(b) from Booking b where b.showtime.id = :showtimeId")
    long countBookings(@Param("showtimeId") Integer showtimeId);

    /** Số suất đang chiếu của phòng: đã bắt đầu nhưng chưa kết thúc. */
    @Query("select count(s) from Showtime s where s.room.id = :roomId and s.status = 'AVAILABLE' " +
            "and s.startTime <= :now and s.endTime > :now")
    long countRunning(@Param("roomId") Integer roomId, @Param("now") LocalDateTime now);
}

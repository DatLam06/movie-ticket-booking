package com.example.movieticketbooking.repository;

import com.example.movieticketbooking.entity.Seat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

/** TV3 - Truy vấn ghế vật lý của phòng. (Sơ đồ ghế theo suất chiếu do TV4 làm trong SeatBookingRepository.) */
public interface SeatRepository extends JpaRepository<Seat, Integer> {

    List<Seat> findByRoom_IdOrderByRowLabelAscColNumberAsc(Integer roomId);

    long countByRoom_Id(Integer roomId);

    List<Seat> findByRoom_IdAndRowLabel(Integer roomId, String rowLabel);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from Seat s where s.room.id = :roomId")
    int deleteAllByRoomId(@Param("roomId") Integer roomId);

    /** Số vé còn hiệu lực (đã thanh toán hoặc đang giữ chỗ) của ghế ở các suất chưa chiếu. */
    @Query("select count(d) from BookingDetail d where d.seat.id = :seatId " +
           "and d.booking.showtime.startTime > :now " +
           "and (d.booking.status = 'CONFIRMED' or (d.booking.status = 'PENDING' and d.booking.expiresAt > :now))")
    long countLiveTickets(@Param("seatId") Integer seatId, @Param("now") LocalDateTime now);
}

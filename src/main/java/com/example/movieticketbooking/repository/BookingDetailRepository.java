package com.example.movieticketbooking.repository;

import com.example.movieticketbooking.entity.BookingDetail;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** TV4 - Week 1. Uses the original BookingDetail and Seat entities. */
public interface BookingDetailRepository extends JpaRepository<BookingDetail, Integer> {
    List<BookingDetail> findByBooking_Id(Integer bookingId);
    Optional<BookingDetail> findByTicketCode(String ticketCode);
    boolean existsByBooking_IdAndSeat_Id(Integer bookingId, Integer seatId);

    @Query("select d.seat.id from BookingDetail d where d.booking.showtime.id = :showtimeId " +
           "and (d.booking.status = 'CONFIRMED' or " +
           "(d.booking.status = 'PENDING' and d.booking.expiresAt > :now))")
    List<Integer> findOccupiedSeatIds(@Param("showtimeId") Integer showtimeId,
                                      @Param("now") LocalDateTime now);
    @Query("select d.seat.id from BookingDetail d where d.booking.showtime.id = :showtimeId and d.booking.status = 'CONFIRMED'")
    List<Integer> findBookedSeatIds(@Param("showtimeId") Integer showtimeId);



    // TV1 - Cập nhật check-in có điều kiện chống quét trùng
    @Modifying
    @Query("update BookingDetail d set d.checkedInAt = :now where d.id = :id and d.checkedInAt is null")
    int markCheckedIn(@Param("id") Integer id, @Param("now") LocalDateTime now);
}

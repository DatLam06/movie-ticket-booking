package com.example.movieticketbooking.repository;

import com.example.movieticketbooking.entity.Booking;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** TV4 - Week 1. Status is String in the shared Booking entity. */
public interface BookingRepository extends JpaRepository<Booking, Integer> {
    Optional<Booking> findByBookingCode(String bookingCode);
    Page<Booking> findByUser_IdOrderByBookingTimeDesc(Integer userId, Pageable pageable);
    Page<Booking> findByUser_IdAndStatusOrderByBookingTimeDesc(Integer userId, String status, Pageable pageable);
    List<Booking> findByStatusAndExpiresAtBefore(String status, LocalDateTime time);

    @Query("select b from Booking b where b.showtime.id = :showtimeId " +
           "and (b.status = 'CONFIRMED' or (b.status = 'PENDING' and b.expiresAt > :now))")
    List<Booking> findOccupyingBookings(@Param("showtimeId") Integer showtimeId,
                                        @Param("now") LocalDateTime now);
}

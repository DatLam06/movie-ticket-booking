package com.example.movieticketbooking.repository;

import com.example.movieticketbooking.entity.BookingCombo;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface BookingComboRepository extends JpaRepository<BookingCombo, Integer> {

    @EntityGraph(attributePaths = {"combo"})
    List<BookingCombo> findByBooking_Id(Integer bookingId);

    @Modifying
    @Query("delete from BookingCombo bc where bc.booking.id = :bookingId")
    void deleteByBookingId(@Param("bookingId") Integer bookingId);

    boolean existsByCombo_Id(Integer comboId);
}
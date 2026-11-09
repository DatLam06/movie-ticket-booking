package com.example.movieticketbooking.repository;

import com.example.movieticketbooking.entity.Seat;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SeatBookingRepository extends JpaRepository<Seat, Integer> {
    List<Seat> findByRoom_IdOrderByRowLabelAscColNumberAsc(Integer roomId);
}

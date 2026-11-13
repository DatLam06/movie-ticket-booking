package com.example.movieticketbooking.repository;

import com.example.movieticketbooking.entity.Showtime;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
import java.util.List;
import java.time.LocalDateTime;

/** Lock one showtime so competing reservations serialize across app instances. */
public interface ShowtimeLockRepository extends JpaRepository<Showtime, Integer> {
    List<Showtime> findByStatusIgnoreCaseAndStartTimeAfterOrderByStartTimeAsc(String status, LocalDateTime now);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Showtime s where s.id = :id")
    Optional<Showtime> lockById(@Param("id") Integer id);
}

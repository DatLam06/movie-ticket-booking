package com.example.movieticketbooking.repository;

import com.example.movieticketbooking.entity.Room;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface RoomRepository extends JpaRepository<Room, Integer> {

    @Query(value = "select r from Room r join fetch r.cinema c where " +
                   "(:cinemaId = 0 or c.id = :cinemaId) " +
                   "and (:type = '' or r.roomType = :type) " +
                   "and (:q = '' or lower(r.roomName) like lower(concat('%', :q, '%')))",
           countQuery = "select count(r) from Room r where " +
                   "(:cinemaId = 0 or r.cinema.id = :cinemaId) " +
                   "and (:type = '' or r.roomType = :type) " +
                   "and (:q = '' or lower(r.roomName) like lower(concat('%', :q, '%')))")
    Page<Room> search(@Param("cinemaId") Integer cinemaId,
                      @Param("type") String type,
                      @Param("q") String q,
                      Pageable pageable);

    @Query("select r from Room r join fetch r.cinema c order by c.cinemaName, r.roomName")
    List<Room> findAllWithCinema();


    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Room r where r.id = :id")
    Optional<Room> findByIdForUpdate(@Param("id") Integer id);

    boolean existsByCinema_IdAndRoomNameIgnoreCaseAndIdNot(Integer cinemaId, String roomName, Integer id);

    long countByCinema_Id(Integer cinemaId);

    @Query("select r.cinema.id, count(r) from Room r where r.cinema.id in :ids group by r.cinema.id")
    List<Object[]> countRoomsByCinemaIds(@Param("ids") Collection<Integer> ids);
}

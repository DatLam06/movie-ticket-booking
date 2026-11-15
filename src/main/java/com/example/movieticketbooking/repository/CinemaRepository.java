package com.example.movieticketbooking.repository;

import com.example.movieticketbooking.entity.Cinema;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/** TV3 - Truy vấn rạp chiếu. Tham số tìm kiếm rỗng ("") nghĩa là không lọc. */
public interface CinemaRepository extends JpaRepository<Cinema, Integer> {

    @Query("select c from Cinema c where " +
           "(:q = '' or lower(c.cinemaName) like lower(concat('%', :q, '%')) " +
           "   or lower(c.address) like lower(concat('%', :q, '%'))) " +
           "and (:status = '' or c.status = :status) " +
           "and (:city = '' or c.city = :city)")
    Page<Cinema> search(@Param("q") String q,
                        @Param("status") String status,
                        @Param("city") String city,
                        Pageable pageable);

    /** Danh sách thành phố của các rạp đang hoạt động (cho ô chọn thành phố). */
    @Query("select distinct c.city from Cinema c where c.status = 'ACTIVE' and c.city is not null order by c.city")
    List<String> findActiveCities();

    boolean existsByCinemaNameIgnoreCaseAndIdNot(String cinemaName, Integer id);
}

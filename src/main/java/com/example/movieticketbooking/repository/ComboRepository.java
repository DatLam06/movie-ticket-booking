package com.example.movieticketbooking.repository;

import com.example.movieticketbooking.entity.Combo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface ComboRepository extends JpaRepository<Combo, Integer> {
    List<Combo> findByStatusOrderByPriceAsc(String status);

    @Query("SELECT c FROM Combo c WHERE " +
            "(:keyword = '' OR LOWER(c.name) LIKE LOWER(CONCAT('%', :keyword, '%'))) AND " +
            "(:status = '' OR c.status = :status)")
    Page<Combo> searchAdminCombos(@Param("keyword") String keyword,
                                  @Param("status") String status,
                                  Pageable pageable);
}
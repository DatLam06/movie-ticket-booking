package com.example.movieticketbooking.repository;

import com.example.movieticketbooking.entity.Combo;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ComboRepository extends JpaRepository<Combo, Integer> {
    List<Combo> findByStatusOrderByPriceAsc(String status);
}
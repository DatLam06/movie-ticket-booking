package com.example.movieticketbooking.repository;

import com.example.movieticketbooking.entity.Movie;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;


public interface MovieLookupRepository extends JpaRepository<Movie, Integer> {
    List<Movie> findByStatusInOrderByTitleAsc(Collection<String> statuses);
}

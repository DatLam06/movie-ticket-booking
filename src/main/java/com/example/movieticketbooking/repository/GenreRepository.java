package com.example.movieticketbooking.repository;

import com.example.movieticketbooking.entity.Genre;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface GenreRepository extends JpaRepository<Genre, Integer> {

    @Override
    @EntityGraph(attributePaths = {"movies"})
    List<Genre> findAll();

    @Override
    @EntityGraph(attributePaths = {"movies"})
    Optional<Genre> findById(Integer id);

    boolean existsByName(String name);
}
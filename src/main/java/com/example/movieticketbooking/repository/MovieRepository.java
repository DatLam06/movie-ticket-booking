package com.example.movieticketbooking.repository;

import com.example.movieticketbooking.entity.Movie;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface MovieRepository extends JpaRepository<Movie, Integer> {
    // Hàm cũ dùng cho Admin
    @Query("SELECT m FROM Movie m WHERE " +
            "(:title IS NULL OR :title = '' OR LOWER(m.title) LIKE LOWER(CONCAT('%', :title, '%'))) AND " +
            "(:status IS NULL OR :status = '' OR m.status = :status)")
    Page<Movie> searchMovies(@Param("title") String title,
                             @Param("status") String status,
                             Pageable pageable);

    // Hàm mới cho Khách hàng: Lọc thêm Thể loại (Genre) và Phân trang + Sắp xếp
    @Query("SELECT DISTINCT m FROM Movie m LEFT JOIN m.genres g WHERE " +
            "(:title IS NULL OR :title = '' OR LOWER(m.title) LIKE LOWER(CONCAT('%', :title, '%'))) AND " +
            "(:status IS NULL OR :status = '' OR m.status = :status) AND " +
            "(:genreId IS NULL OR g.id = :genreId)")
    Page<Movie> searchPublicMovies(@Param("title") String title,
                                   @Param("status") String status,
                                   @Param("genreId") Integer genreId,
                                   Pageable pageable);
}
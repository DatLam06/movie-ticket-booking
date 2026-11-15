package com.example.movieticketbooking.repository;

import com.example.movieticketbooking.entity.Movie;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

/**
 * TV3 - Chỉ để tra cứu phim cho form suất chiếu và bộ lọc trang khách.
 * Đặt tên riêng để không đụng MovieRepository của TV2; khi cả nhóm ghép xong có thể gộp lại.
 */
public interface MovieLookupRepository extends JpaRepository<Movie, Integer> {
    List<Movie> findByStatusInOrderByTitleAsc(Collection<String> statuses);
}

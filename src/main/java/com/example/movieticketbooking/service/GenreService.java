package com.example.movieticketbooking.service;

import com.example.movieticketbooking.entity.Genre;
import com.example.movieticketbooking.repository.GenreRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class GenreService {
    @Autowired
    private GenreRepository genreRepository;

    public List<Genre> findAll() {
        return genreRepository.findAll();
    }

    public Genre findById(Integer id) {
        return genreRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy thể loại"));
    }

    public void save(Genre genre) {
        genreRepository.save(genre);
    }

    public void delete(Integer id) {
        Genre genre = findById(id);
        // Kiểm tra không xóa thể loại đã gán cho phim[cite: 5]
        if (genre.getMovies() != null && !genre.getMovies().isEmpty()) {
            throw new IllegalStateException("Không thể xóa thể loại đang được gán cho phim.");
        }
        genreRepository.delete(genre);
    }
}
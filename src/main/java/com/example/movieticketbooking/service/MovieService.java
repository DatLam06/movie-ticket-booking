package com.example.movieticketbooking.service;

import com.example.movieticketbooking.dto.MovieDTO;
import com.example.movieticketbooking.entity.Genre;
import com.example.movieticketbooking.entity.Movie;
import com.example.movieticketbooking.repository.GenreRepository;
import com.example.movieticketbooking.repository.MovieRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;

@Service
public class MovieService {

    @Autowired
    private MovieRepository movieRepository;

    @Autowired
    private GenreRepository genreRepository;

    // Đường dẫn lưu poster
    private final String UPLOAD_DIR = "src/main/resources/static/images/posters/";

    public Page<Movie> searchMovies(String title, String status, Pageable pageable) {
        return movieRepository.searchMovies(title, status, pageable);
    }

    public Movie findById(Integer id) {
        return movieRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Invalid movie Id:" + id));
    }

    public void saveMovie(MovieDTO dto) throws IOException {
        Movie movie;
        boolean isNew = (dto.getMovieId() == null);

        if (isNew) {
            movie = new Movie();
        } else {
            movie = findById(dto.getMovieId());
        }

        movie.setTitle(dto.getTitle());
        movie.setDescription(dto.getDescription());
        movie.setDuration(dto.getDuration());
        movie.setReleaseDate(dto.getReleaseDate());
        movie.setDirector(dto.getDirector());
        movie.setActors(dto.getActors());
        movie.setAgeRating(dto.getAgeRating());
        movie.setStatus(dto.getStatus());

        // Map list ID thể loại sang List<Genre>
        if (dto.getGenreIds() != null) {
            List<Genre> genres = genreRepository.findAllById(dto.getGenreIds());
            movie.setGenres(genres);
        }

        // Xử lý upload poster
        MultipartFile posterFile = dto.getPosterFile();
        if (posterFile != null && !posterFile.isEmpty()) {
            String fileName = UUID.randomUUID().toString() + "_" + posterFile.getOriginalFilename();
            Path path = Paths.get(UPLOAD_DIR + fileName);
            Files.createDirectories(path.getParent());
            Files.write(path, posterFile.getBytes());
            movie.setPosterUrl("/images/posters/" + fileName);
        } else if (isNew) {
            // Chỉ gán default.jpg nếu đây là phim tạo mới và không up ảnh
            movie.setPosterUrl("/images/posters/default.jpg");
        }
        // Nếu là phim cũ (isNew == false) và không up ảnh mới, hệ thống tự động giữ nguyên url cũ đang có trong entity.

        movieRepository.save(movie);
    }

    public void deleteMovie(Integer id) {
        // Lỗi DataIntegrityViolationException do vướng khóa ngoại suất chiếu sẽ được bắt ở Controller
        movieRepository.deleteById(id);
    }

    public Page<Movie> searchPublicMovies(String title, String status, Integer genreId, Pageable pageable) {
        return movieRepository.searchPublicMovies(title, status, genreId, pageable);
    }
}
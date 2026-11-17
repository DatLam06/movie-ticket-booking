package com.example.movieticketbooking.controller.web;

import com.example.movieticketbooking.entity.Movie;
import com.example.movieticketbooking.service.GenreService;
import com.example.movieticketbooking.service.MovieService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ModelAttribute;

@Controller
@RequestMapping("/movies")
public class MovieController {

    @Autowired
    private MovieService movieService;

    @Autowired
    private GenreService genreService;

    @ModelAttribute("activeMenu")
    public String activeMenu() {
        return "movies";
    }

    // 1. Trang danh sách phim (Tìm kiếm, Lọc, Phân trang)
    @GetMapping
    public String listMovies(
            @RequestParam(defaultValue = "") String q,
            @RequestParam(required = false) Integer genreId,
            @RequestParam(defaultValue = "") String status,

            @RequestParam(defaultValue = "releaseDate") String sort,
            @RequestParam(defaultValue = "0") int page,
            Model model) {

        Sort.Direction direction = Sort.Direction.DESC;
        String sortProperty = "releaseDate";

        if ("name_asc".equals(sort)) {
            direction = Sort.Direction.ASC;
            sortProperty = "title";
        } else if ("duration_desc".equals(sort)) {
            sortProperty = "duration";
        }

        Pageable pageable = PageRequest.of(page, 8, Sort.by(direction, sortProperty));

        // Gọi xuống Service với chuỗi rỗng "" thay vì null
        Page<Movie> moviePage = movieService.searchMovies(q, status, genreId, pageable);

        model.addAttribute("movies", moviePage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", moviePage.getTotalPages());
        model.addAttribute("allGenres", genreService.findAll());

        model.addAttribute("keyword", q);
        model.addAttribute("selectedGenre", genreId);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("selectedSort", sort);

        return "customer/movie_list";
    }

    // 2. Trang chi tiết 1 bộ phim
    @GetMapping("/{id}")
    public String movieDetail(@PathVariable Integer id, Model model) {
        try {
            Movie movie = movieService.findById(id);
            model.addAttribute("movie", movie);
            return "customer/movie_detail";
        } catch (IllegalArgumentException e) {
            return "redirect:/movies"; // Phim không tồn tại thì đá về trang danh sách
        }
    }
}
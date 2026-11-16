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
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class MovieController {

    @Autowired
    private MovieService movieService;

    @Autowired
    private GenreService genreService;

    @GetMapping("/movies")
    public String listMovies(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Integer genreId,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "releaseDate") String sort, // Mặc định xếp Mới nhất
            @RequestParam(defaultValue = "0") int page,
            Model model) {

        // Xử lý tiêu chí sắp xếp
        Sort sortOrder;
        if ("title".equals(sort)) {
            sortOrder = Sort.by(Sort.Direction.ASC, "title"); // Tên A-Z
        } else if ("duration".equals(sort)) {
            sortOrder = Sort.by(Sort.Direction.ASC, "duration"); // Thời lượng
        } else {
            sortOrder = Sort.by(Sort.Direction.DESC, "releaseDate"); // Mới nhất
        }

        // Phân trang 8 phim mỗi trang[cite: 60]
        Pageable pageable = PageRequest.of(page, 8, sortOrder);
        Page<Movie> moviePage = movieService.searchPublicMovies(q, status, genreId, pageable);

        model.addAttribute("movies", moviePage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", moviePage.getTotalPages());
        model.addAttribute("allGenres", genreService.findAll()); // Để làm dropdown lọc thể loại

        // Giữ lại trạng thái bộ lọc trên view
        model.addAttribute("keyword", q);
        model.addAttribute("selectedGenre", genreId);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("selectedSort", sort);
        model.addAttribute("activeMenu", "movies"); // Highligh menu

        return "customer/movie_list";
    }

    @GetMapping("/movies/{id}")
    public String movieDetail(@PathVariable Integer id, Model model) {
        try {
            Movie movie = movieService.findById(id);
            model.addAttribute("movie", movie);
            model.addAttribute("activeMenu", "movies");
            return "customer/movie_detail";
        } catch (IllegalArgumentException e) {
            return "redirect:/movies"; // Hoặc trang 404
        }
    }
}
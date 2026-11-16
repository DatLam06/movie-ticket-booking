package com.example.movieticketbooking.controller.web;

import com.example.movieticketbooking.entity.Movie;
import com.example.movieticketbooking.service.MovieService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    @Autowired
    private MovieService movieService;

    @GetMapping("/")
    public String home(Model model) {
        // Lấy 4 phim Đang chiếu mới nhất
        Page<Movie> nowShowing = movieService.searchPublicMovies(null, "NOW_SHOWING", null,
                PageRequest.of(0, 4, Sort.by(Sort.Direction.DESC, "releaseDate")));

        // Lấy 4 phim Sắp chiếu mới nhất
        Page<Movie> comingSoon = movieService.searchPublicMovies(null, "COMING_SOON", null,
                PageRequest.of(0, 4, Sort.by(Sort.Direction.DESC, "releaseDate")));

        model.addAttribute("nowShowingMovies", nowShowing.getContent());
        model.addAttribute("comingSoonMovies", comingSoon.getContent());

        // Chọn phim đang chiếu đầu tiên làm phim nổi bật (Hero section)
        if (!nowShowing.getContent().isEmpty()) {
            model.addAttribute("heroMovie", nowShowing.getContent().get(0));
        }

        model.addAttribute("activeMenu", "home"); // Highlight thanh điều hướng

        return "customer/home";
    }

    @GetMapping("/403")
    public String accessDeniedPage() {
        return "error/403";
    }
}
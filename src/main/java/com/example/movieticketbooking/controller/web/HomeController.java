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
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.List;

@Controller
public class HomeController {
    @Autowired
    private MovieService movieService;

    @ModelAttribute("activeMenu")
    public String activeMenu() {
        return "home";
    }

    @GetMapping("/")
    public String home(Model model) {
        // SỬA Ở ĐÂY: Truyền chuỗi rỗng "" thay vì null cho tham số title
        Page<Movie> nowShowingPage = movieService.searchMovies("", "NOW_SHOWING", null, PageRequest.of(0, 8, Sort.by(Sort.Direction.DESC, "releaseDate")));

        List<Movie> nowShowingMovies = nowShowingPage.getContent();
        model.addAttribute("nowShowingMovies", nowShowingMovies);

        if (!nowShowingMovies.isEmpty()) {
            model.addAttribute("heroMovie", nowShowingMovies.get(0));
        }

        return "customer/home";
    }

    @GetMapping("/403")
    public String accessDeniedPage() {
        return "error/403";
    }
}
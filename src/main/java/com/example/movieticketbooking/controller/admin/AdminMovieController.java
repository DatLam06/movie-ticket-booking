package com.example.movieticketbooking.controller.admin;

import com.example.movieticketbooking.dto.MovieDTO;
import com.example.movieticketbooking.entity.Genre;
import com.example.movieticketbooking.entity.Movie;
import com.example.movieticketbooking.service.GenreService;
import com.example.movieticketbooking.service.MovieService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.util.ArrayList;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/admin/movie")
public class AdminMovieController {

    @Autowired
    private MovieService movieService;

    @Autowired
    private GenreService genreService;

    @ModelAttribute("activeMenu")
    public String activeMenu() {
        return "movies";
    }

    @GetMapping("/list")
    public String listMovies(
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "") String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "id") String sortBy,
            Model model) {

        Pageable pageable = PageRequest.of(page, 8, Sort.by(Sort.Direction.DESC, sortBy));
        Page<Movie> moviePage = movieService.searchMovies(q, status, null, pageable);

        model.addAttribute("movies", moviePage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", moviePage.getTotalPages());
        model.addAttribute("keyword", q);
        model.addAttribute("statusFilter", status);

        return "admin/movie/list";
    }

    @GetMapping("/create")
    public String showCreateForm(Model model) {
        MovieDTO dto = new MovieDTO();
        dto.setStatus("COMING_SOON");
        dto.setAgeRating("P");
        dto.setGenreIds(new ArrayList<>());

        model.addAttribute("movieDTO", dto);
        model.addAttribute("allGenres", genreService.findAll());
        model.addAttribute("isEdit", false); // Bắt buộc truyền để không bị null
        model.addAttribute("currentPoster", null);
        return "admin/movie/form";
    }

    @GetMapping("/edit/{id}")
    public String showEditForm(@PathVariable Integer id, Model model, RedirectAttributes redirectAttributes) {
        try {
            Movie movie = movieService.findById(id);

            MovieDTO dto = new MovieDTO();
            dto.setMovieId(movie.getId());
            dto.setTitle(movie.getTitle());
            dto.setDescription(movie.getDescription());
            dto.setDuration(movie.getDuration());
            dto.setReleaseDate(movie.getReleaseDate());
            dto.setDirector(movie.getDirector());
            dto.setActors(movie.getActors());
            dto.setAgeRating(movie.getAgeRating());
            dto.setStatus(movie.getStatus());

            if (movie.getGenres() != null) {
                dto.setGenreIds(movie.getGenres().stream().map(Genre::getId).collect(Collectors.toList()));
            } else {
                dto.setGenreIds(new ArrayList<>());
            }

            model.addAttribute("movieDTO", dto);
            model.addAttribute("currentPoster", movie.getPosterUrl());
            model.addAttribute("allGenres", genreService.findAll());
            model.addAttribute("isEdit", true);

            return "admin/movie/form";
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy phim!");
            return "redirect:/admin/movie/list";
        }
    }

    @PostMapping("/save")
    public String saveMovie(@Valid @ModelAttribute("movieDTO") MovieDTO movieDTO,
                            BindingResult result,
                            Model model,
                            RedirectAttributes redirectAttributes) {

        boolean isEdit = (movieDTO.getMovieId() != null);

        if (result.hasErrors()) {
            populateFormFallback(model, movieDTO, isEdit);
            return "admin/movie/form";
        }

        try {
            movieService.saveMovie(movieDTO);
            redirectAttributes.addFlashAttribute("successMessage",
                    isEdit ? "Cập nhật phim thành công!" : "Thêm phim mới thành công!");
            return "redirect:/admin/movie/list";
        } catch (IOException e) {
            model.addAttribute("errorMessage", "Lỗi upload ảnh poster: " + e.getMessage());
            populateFormFallback(model, movieDTO, isEdit);
            return "admin/movie/form";
        }
    }

    @PostMapping("/delete/{id}")
    public String deleteMovie(@PathVariable Integer id, RedirectAttributes redirectAttributes) {
        try {
            movieService.deleteMovie(id);
            redirectAttributes.addFlashAttribute("successMessage", "Xóa phim thành công!");
        } catch (DataIntegrityViolationException e) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Không thể xóa phim vì dữ liệu đang được sử dụng (đã có suất chiếu). Hãy chuyển trạng thái sang ENDED.");
        }
        return "redirect:/admin/movie/list";
    }

    private void populateFormFallback(Model model, MovieDTO movieDTO, boolean isEdit) {
        model.addAttribute("allGenres", genreService.findAll());
        model.addAttribute("isEdit", isEdit);
        if (isEdit) {
            Movie existing = movieService.findById(movieDTO.getMovieId());
            model.addAttribute("currentPoster", existing.getPosterUrl());
        } else {
            model.addAttribute("currentPoster", null);
        }
    }
}
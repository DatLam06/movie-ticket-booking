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
            // SỬA LỖI 500: Đổi required = false thành defaultValue = "" để tránh truyền tham số Null
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "") String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "id") String sortBy,
            Model model) {

        // Phân trang 8 phim mỗi trang[cite: 5]
        Pageable pageable = PageRequest.of(page, 8, Sort.by(Sort.Direction.DESC, sortBy));

        // SỬA LỖI BIÊN DỊCH: Truyền null vào vị trí của genreId vì Admin không lọc theo thể loại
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
        model.addAttribute("movieDTO", new MovieDTO());
        model.addAttribute("allGenres", genreService.findAll());
        return "admin/movie/form";
    }

    @PostMapping("/delete/{id}")
    public String deleteMovie(@PathVariable Integer id, RedirectAttributes redirectAttributes) {
        try {
            movieService.deleteMovie(id);
            redirectAttributes.addFlashAttribute("successMessage", "Xóa phim thành công!");
        } catch (DataIntegrityViolationException e) {
            // Xóa phim đã có suất chiếu thì báo lỗi và gợi ý chuyển sang ENDED[cite: 5]
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Không thể xóa phim vì dữ liệu đang được sử dụng (đã có suất chiếu). Hãy chuyển trạng thái sang ENDED.");
        }
        return "redirect:/admin/movie/list";
    }

    @GetMapping("/edit/{id}")
    public String showEditForm(@PathVariable Integer id, Model model, RedirectAttributes redirectAttributes) {
        try {
            Movie movie = movieService.findById(id);

            // Chuyển đổi Entity sang DTO để hiển thị lên form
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
            }

            model.addAttribute("movieDTO", dto);
            model.addAttribute("currentPoster", movie.getPosterUrl()); // Giữ ảnh cũ để hiển thị preview
            model.addAttribute("allGenres", genreService.findAll());
            model.addAttribute("isEdit", true); // Báo cho form biết đây là Edit

            return "admin/movie/form";
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy phim!");
            return "redirect:/admin/movie/list";
        }
    }

    // Đổi @PostMapping("/create") cũ thành xử lý chung cho cả Create và Edit
    @PostMapping("/save")
    public String saveMovie(@Valid @ModelAttribute("movieDTO") MovieDTO movieDTO,
                            BindingResult result,
                            Model model,
                            RedirectAttributes redirectAttributes) {

        if (result.hasErrors()) {
            model.addAttribute("allGenres", genreService.findAll());
            model.addAttribute("isEdit", movieDTO.getMovieId() != null);
            if(movieDTO.getMovieId() != null) {
                Movie movie = movieService.findById(movieDTO.getMovieId());
                model.addAttribute("currentPoster", movie.getPosterUrl());
            }
            return "admin/movie/form";
        }

        try {
            movieService.saveMovie(movieDTO);
            redirectAttributes.addFlashAttribute("successMessage", "Lưu thông tin phim thành công!");
        } catch (IOException e) {
            model.addAttribute("errorMessage", "Lỗi upload ảnh poster.");
            model.addAttribute("allGenres", genreService.findAll());
            return "admin/movie/form";
        }

        return "redirect:/admin/movie/list";
    }
}
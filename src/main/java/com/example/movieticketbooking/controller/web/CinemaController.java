package com.example.movieticketbooking.controller.web;

import com.example.movieticketbooking.entity.Cinema;
import com.example.movieticketbooking.entity.Movie;
import com.example.movieticketbooking.service.CinemaService;
import com.example.movieticketbooking.service.ShowtimeService;
import com.example.movieticketbooking.util.PageUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

/** TV3 - Hai trang công khai: danh sách rạp (/cinemas) và chọn suất chiếu (/booking/showtimes). */
@Controller
public class CinemaController {
    private static final int PAGE_SIZE = 6;

    private final CinemaService cinemaService;
    private final ShowtimeService showtimeService;

    public CinemaController(CinemaService cinemaService, ShowtimeService showtimeService) {
        this.cinemaService = cinemaService;
        this.showtimeService = showtimeService;
    }

    @GetMapping("/cinemas")
    public String cinemas(@RequestParam(defaultValue = "") String q,
                          @RequestParam(defaultValue = "") String city,
                          @RequestParam(defaultValue = "0") int page,
                          Model model) {
        Page<Cinema> result = cinemaService.search(q, "ACTIVE", city,
                PageRequest.of(Math.max(page, 0), PAGE_SIZE, Sort.by("cinemaName").ascending()));

        Map<String, Object> filters = new LinkedHashMap<>();
        filters.put("q", q);
        filters.put("city", city);

        model.addAttribute("activeMenu", "cinemas");
        model.addAttribute("page", result);
        model.addAttribute("roomCounts", cinemaService.roomCounts(result.getContent()));
        model.addAttribute("cities", cinemaService.activeCities());
        model.addAttribute("q", q);
        model.addAttribute("city", city);
        model.addAttribute("pageBase", PageUtils.link("/cinemas", filters));
        return "customer/cinema_list";
    }

    /** Ví dụ: /booking/showtimes?movieId=5&date=2026-11-15&city=Hà Nội&q=Landmark */
    @GetMapping("/booking/showtimes")
    public String showtimes(@RequestParam(required = false) Integer movieId,
                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                            @RequestParam(defaultValue = "") String city,
                            @RequestParam(defaultValue = "") String q,
                            Model model) {
        LocalDate day = showtimeService.normalizeDate(date);
        Movie movie = showtimeService.findMovie(movieId);

        model.addAttribute("activeMenu", "movies");
        model.addAttribute("movie", movie);
        model.addAttribute("movieId", movie == null ? null : movie.getId());
        model.addAttribute("movies", showtimeService.publicMovieOptions(movieId));
        model.addAttribute("days", showtimeService.dayTabs(day));
        model.addAttribute("date", day.toString());
        model.addAttribute("city", city);
        model.addAttribute("q", q);
        model.addAttribute("cities", cinemaService.activeCities());
        model.addAttribute("schedule", showtimeService.schedule(movie == null ? null : movie.getId(), city, q, day));
        return "customer/booking/showtime_select";
    }
}

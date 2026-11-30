package com.example.movieticketbooking.controller.admin;

import com.example.movieticketbooking.dto.ShowtimeDTO;
import com.example.movieticketbooking.dto.ShowtimeScheduleDTO.RoomDayPlan;
import com.example.movieticketbooking.entity.Showtime;
import com.example.movieticketbooking.exception.BusinessRuleException;
import com.example.movieticketbooking.service.CinemaService;
import com.example.movieticketbooking.service.RoomService;
import com.example.movieticketbooking.service.ShowtimeService;
import com.example.movieticketbooking.util.PageUtils;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

@Controller
@RequestMapping("/admin/showtime")
public class AdminShowtimeController {
    private static final String PATH = "/admin/showtime";
    private static final Map<String, String> SORTS = Map.of(
            "id", "id", "movie", "movie.title", "room", "room.roomName",
            "start", "startTime", "price", "ticketPrice", "status", "status");

    private final ShowtimeService showtimeService;
    private final CinemaService cinemaService;
    private final RoomService roomService;

    public AdminShowtimeController(ShowtimeService showtimeService, CinemaService cinemaService,
                                   RoomService roomService) {
        this.showtimeService = showtimeService;
        this.cinemaService = cinemaService;
        this.roomService = roomService;
    }

    @ModelAttribute("activeMenu")
    public String activeMenu() {
        return "showtimes";
    }

    @GetMapping({"", "/list"})
    public String list(@RequestParam(defaultValue = "") String q,
                       @RequestParam(defaultValue = "") String status,
                       @RequestParam(defaultValue = "0") int cinemaId,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                       @RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "10") int size,
                       @RequestParam(defaultValue = "start") String sort,
                       @RequestParam(defaultValue = "desc") String dir,
                       Model model) {
        size = Math.min(Math.max(size, 5), 50);
        String sortKey = PageUtils.safeKey(sort, SORTS, "start");
        String sortDir = PageUtils.safeDir(dir);
        Page<Showtime> result = showtimeService.search(q, status, cinemaId, date,
                PageUtils.of(page, size, sortKey, sortDir, SORTS, "start"));

        Map<String, Object> filters = new LinkedHashMap<>();
        filters.put("q", q);
        filters.put("status", status);
        filters.put("cinemaId", cinemaId);
        filters.put("date", date == null ? "" : date.toString());
        filters.put("size", size);
        Map<String, Object> withSort = new LinkedHashMap<>(filters);
        withSort.put("sort", sortKey);
        withSort.put("dir", sortDir);

        model.addAttribute("page", result);
        model.addAttribute("cinemas", cinemaService.findAll());
        model.addAttribute("q", q);
        model.addAttribute("status", status);
        model.addAttribute("cinemaId", cinemaId);
        model.addAttribute("date", date == null ? "" : date.toString());
        model.addAttribute("sort", sortKey);
        model.addAttribute("dir", sortDir);
        model.addAttribute("sortBase", PageUtils.link(PATH, filters) + "&");
        model.addAttribute("pageBase", PageUtils.link(PATH, withSort));
        return "admin/showtime/list";
    }

    /** JSON cho form: các suất đã có và khung giờ còn trống của một phòng trong một ngày. */
    @GetMapping("/slots")
    @ResponseBody
    public RoomDayPlan slots(@RequestParam Integer roomId,
                             @RequestParam(required = false) Integer movieId,
                             @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                             @RequestParam(required = false) Integer excludeId) {
        return showtimeService.planRoomDay(roomId, movieId, date, excludeId);
    }

    @GetMapping("/create")
    public String createForm(Model model) {
        prepareForm(model, new ShowtimeDTO(), "Thêm suất chiếu");
        return "admin/showtime/form";
    }

    @PostMapping("/create")
    public String create(@Valid @ModelAttribute("showtime") ShowtimeDTO dto, BindingResult result,
                         Model model, RedirectAttributes flash) {
        return saveAndRedirect(null, dto, result, model, flash, "Thêm suất chiếu");
    }

    @GetMapping("/edit/{id}")
    public String editForm(@PathVariable Integer id, Model model) {
        prepareForm(model, showtimeService.toDto(id), "Sửa suất chiếu");
        return "admin/showtime/form";
    }

    @PostMapping("/edit/{id}")
    public String update(@PathVariable Integer id, @Valid @ModelAttribute("showtime") ShowtimeDTO dto,
                         BindingResult result, Model model, RedirectAttributes flash) {
        dto.setId(id);
        return saveAndRedirect(id, dto, result, model, flash, "Sửa suất chiếu");
    }

    private String saveAndRedirect(Integer id, ShowtimeDTO dto, BindingResult result, Model model,
                                   RedirectAttributes flash, String title) {
        if (!result.hasErrors()) {
            try {
                showtimeService.save(id, dto);
                flash.addFlashAttribute("successMessage",
                        id == null ? "Đã thêm suất chiếu mới" : "Đã cập nhật suất chiếu");
                return "redirect:" + PATH;
            } catch (BusinessRuleException ex) {
                if (ex.getField() != null) {
                    result.rejectValue(ex.getField(), "business", ex.getMessage());
                } else {
                    model.addAttribute("errorMessage", ex.getMessage());
                }
            }
        }
        prepareForm(model, dto, title);
        return "admin/showtime/form";
    }

    private void prepareForm(Model model, ShowtimeDTO dto, String title) {
        model.addAttribute("showtime", dto);
        model.addAttribute("movies", showtimeService.movieOptions(dto.getMovieId()));
        model.addAttribute("rooms", roomService.findAllWithCinema());
        model.addAttribute("cleaningMinutes", showtimeService.cleaningMinutesByType());
        model.addAttribute("formTitle", title);
    }

    @PostMapping("/delete/{id}")
    public String delete(@PathVariable Integer id, RedirectAttributes flash) {
        try {
            showtimeService.delete(id);
            flash.addFlashAttribute("successMessage", "Đã xóa suất chiếu");
        } catch (BusinessRuleException ex) {
            flash.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:" + PATH;
    }
}

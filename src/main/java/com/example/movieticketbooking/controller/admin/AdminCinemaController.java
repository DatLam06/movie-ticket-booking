package com.example.movieticketbooking.controller.admin;

import com.example.movieticketbooking.dto.CinemaDTO;
import com.example.movieticketbooking.entity.Cinema;
import com.example.movieticketbooking.exception.BusinessRuleException;
import com.example.movieticketbooking.service.CinemaService;
import com.example.movieticketbooking.util.PageUtils;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.LinkedHashMap;
import java.util.Map;

/** TV3 - CRUD Rạp chiếu: /admin/cinema/list, /create, /edit/{id}, /delete/{id}. */
@Controller
@RequestMapping("/admin/cinema")
public class AdminCinemaController {
    private static final String PATH = "/admin/cinema/list";
    private static final Map<String, String> SORTS = Map.of(
            "id", "id", "name", "cinemaName", "city", "city", "status", "status");

    private final CinemaService cinemaService;

    public AdminCinemaController(CinemaService cinemaService) {
        this.cinemaService = cinemaService;
    }

    @ModelAttribute("activeMenu")
    public String activeMenu() {
        return "cinemas";
    }

    @GetMapping("/list")
    public String list(@RequestParam(defaultValue = "") String q,
                       @RequestParam(defaultValue = "") String status,
                       @RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "10") int size,
                       @RequestParam(defaultValue = "id") String sort,
                       @RequestParam(defaultValue = "asc") String dir,
                       Model model) {
        size = Math.min(Math.max(size, 5), 50);
        String sortKey = PageUtils.safeKey(sort, SORTS, "id");
        String sortDir = PageUtils.safeDir(dir);
        Page<Cinema> result = cinemaService.search(q, status, "", PageUtils.of(page, size, sortKey, sortDir, SORTS, "id"));

        Map<String, Object> filters = new LinkedHashMap<>();
        filters.put("q", q);
        filters.put("status", status);
        filters.put("size", size);
        Map<String, Object> withSort = new LinkedHashMap<>(filters);
        withSort.put("sort", sortKey);
        withSort.put("dir", sortDir);

        model.addAttribute("page", result);
        model.addAttribute("roomCounts", cinemaService.roomCounts(result.getContent()));
        model.addAttribute("q", q);
        model.addAttribute("status", status);
        model.addAttribute("sort", sortKey);
        model.addAttribute("dir", sortDir);
        model.addAttribute("sortBase", PageUtils.link(PATH, filters) + "&");
        model.addAttribute("pageBase", PageUtils.link(PATH, withSort));
        return "admin/cinema/list";
    }

    @GetMapping("/create")
    public String createForm(Model model) {
        model.addAttribute("cinema", new CinemaDTO());
        model.addAttribute("formTitle", "Thêm rạp chiếu");
        return "admin/cinema/form";
    }

    @PostMapping("/create")
    public String create(@Valid @ModelAttribute("cinema") CinemaDTO dto, BindingResult result,
                         Model model, RedirectAttributes flash) {
        return saveAndRedirect(null, dto, result, model, flash, "Thêm rạp chiếu");
    }

    @GetMapping("/edit/{id}")
    public String editForm(@PathVariable Integer id, Model model) {
        model.addAttribute("cinema", cinemaService.toDto(id));
        model.addAttribute("formTitle", "Sửa rạp chiếu");
        return "admin/cinema/form";
    }

    @PostMapping("/edit/{id}")
    public String update(@PathVariable Integer id, @Valid @ModelAttribute("cinema") CinemaDTO dto,
                         BindingResult result, Model model, RedirectAttributes flash) {
        dto.setId(id);
        return saveAndRedirect(id, dto, result, model, flash, "Sửa rạp chiếu");
    }

    private String saveAndRedirect(Integer id, CinemaDTO dto, BindingResult result, Model model,
                                   RedirectAttributes flash, String title) {
        if (!result.hasErrors()) {
            try {
                cinemaService.save(id, dto);
                flash.addFlashAttribute("successMessage",
                        (id == null ? "Đã thêm rạp " : "Đã cập nhật rạp ") + dto.getCinemaName().trim());
                return "redirect:" + PATH;
            } catch (BusinessRuleException ex) {
                if (ex.getField() != null) {
                    result.rejectValue(ex.getField(), "business", ex.getMessage());
                } else {
                    model.addAttribute("errorMessage", ex.getMessage());
                }
            }
        }
        model.addAttribute("formTitle", title);
        return "admin/cinema/form";
    }

    @PostMapping("/delete/{id}")
    public String delete(@PathVariable Integer id, RedirectAttributes flash) {
        try {
            cinemaService.delete(id);
            flash.addFlashAttribute("successMessage", "Đã xóa rạp chiếu");
        } catch (BusinessRuleException ex) {
            flash.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:" + PATH;
    }
}

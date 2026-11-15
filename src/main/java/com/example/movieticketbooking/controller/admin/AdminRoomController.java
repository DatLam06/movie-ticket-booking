package com.example.movieticketbooking.controller.admin;

import com.example.movieticketbooking.dto.RoomDTO;
import com.example.movieticketbooking.entity.Room;
import com.example.movieticketbooking.exception.BusinessRuleException;
import com.example.movieticketbooking.service.CinemaService;
import com.example.movieticketbooking.service.RoomService;
import com.example.movieticketbooking.util.PageUtils;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** TV3 - CRUD Phòng chiếu (tạo phòng thì tự sinh ghế): /admin/room/list, /create, /edit/{id}, /delete/{id}. */
@Controller
@RequestMapping("/admin/room")
public class AdminRoomController {
    private static final String PATH = "/admin/room/list";
    private static final Map<String, String> SORTS = Map.of(
            "id", "id", "name", "roomName", "cinema", "cinema.cinemaName",
            "capacity", "capacity", "type", "roomType");

    private final RoomService roomService;
    private final CinemaService cinemaService;

    public AdminRoomController(RoomService roomService, CinemaService cinemaService) {
        this.roomService = roomService;
        this.cinemaService = cinemaService;
    }

    @ModelAttribute("activeMenu")
    public String activeMenu() {
        return "rooms";
    }

    @GetMapping("/list")
    public String list(@RequestParam(defaultValue = "") String q,
                       @RequestParam(defaultValue = "0") int cinemaId,
                       @RequestParam(defaultValue = "") String type,
                       @RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "10") int size,
                       @RequestParam(defaultValue = "id") String sort,
                       @RequestParam(defaultValue = "asc") String dir,
                       Model model) {
        size = Math.min(Math.max(size, 5), 50);
        String sortKey = PageUtils.safeKey(sort, SORTS, "id");
        String sortDir = PageUtils.safeDir(dir);
        Page<Room> result = roomService.search(cinemaId, type, q, PageUtils.of(page, size, sortKey, sortDir, SORTS, "id"));

        Map<String, Object> filters = new LinkedHashMap<>();
        filters.put("q", q);
        filters.put("cinemaId", cinemaId);
        filters.put("type", type);
        filters.put("size", size);
        Map<String, Object> withSort = new LinkedHashMap<>(filters);
        withSort.put("sort", sortKey);
        withSort.put("dir", sortDir);

        model.addAttribute("page", result);
        model.addAttribute("cinemas", cinemaService.findAll());
        model.addAttribute("q", q);
        model.addAttribute("cinemaId", cinemaId);
        model.addAttribute("type", type);
        model.addAttribute("sort", sortKey);
        model.addAttribute("dir", sortDir);
        model.addAttribute("sortBase", PageUtils.link(PATH, filters) + "&");
        model.addAttribute("pageBase", PageUtils.link(PATH, withSort));
        return "admin/room/list";
    }

    @GetMapping("/create")
    public String createForm(@RequestParam(required = false) Integer cinemaId, Model model) {
        RoomDTO dto = new RoomDTO();
        dto.setCinemaId(cinemaId);
        dto.setTotalRows(8);
        dto.setSeatsPerRow(12);
        prepareForm(model, dto, "Thêm phòng chiếu", false);
        return "admin/room/form";
    }

    @PostMapping("/create")
    public String create(@Valid @ModelAttribute("room") RoomDTO dto, BindingResult result,
                         Model model, RedirectAttributes flash) {
        return saveAndRedirect(null, dto, result, model, flash, "Thêm phòng chiếu");
    }

    @GetMapping("/edit/{id}")
    public String editForm(@PathVariable Integer id, Model model) {
        prepareForm(model, roomService.toDto(id), "Sửa phòng chiếu", roomService.hasShowtimes(id));
        return "admin/room/form";
    }

    @PostMapping("/edit/{id}")
    public String update(@PathVariable Integer id, @Valid @ModelAttribute("room") RoomDTO dto,
                         BindingResult result, Model model, RedirectAttributes flash) {
        dto.setId(id);
        return saveAndRedirect(id, dto, result, model, flash, "Sửa phòng chiếu");
    }

    private String saveAndRedirect(Integer id, RoomDTO dto, BindingResult result, Model model,
                                   RedirectAttributes flash, String title) {
        if (!result.hasErrors()) {
            try {
                Room saved = roomService.save(id, dto);
                flash.addFlashAttribute("successMessage", id == null
                        ? "Đã tạo phòng " + saved.getRoomName() + " cùng " + saved.getCapacity() + " ghế"
                        : "Đã cập nhật phòng " + saved.getRoomName());
                return "redirect:" + PATH;
            } catch (BusinessRuleException ex) {
                if (ex.getField() != null) {
                    result.rejectValue(ex.getField(), "business", ex.getMessage());
                } else {
                    model.addAttribute("errorMessage", ex.getMessage());
                }
            }
        }
        prepareForm(model, dto, title, id != null && roomService.hasShowtimes(id));
        return "admin/room/form";
    }

    private void prepareForm(Model model, RoomDTO dto, String title, boolean locked) {
        model.addAttribute("room", dto);
        model.addAttribute("cinemas", cinemaService.findAll());
        model.addAttribute("formTitle", title);
        model.addAttribute("locked", locked);
    }

    @PostMapping("/delete/{id}")
    public String delete(@PathVariable Integer id, RedirectAttributes flash) {
        try {
            roomService.delete(id);
            flash.addFlashAttribute("successMessage", "Đã xóa phòng chiếu và các ghế của phòng");
        } catch (BusinessRuleException ex) {
            flash.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:" + PATH;
    }
}

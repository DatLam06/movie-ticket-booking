package com.example.movieticketbooking.controller.admin;

import com.example.movieticketbooking.entity.Genre;
import com.example.movieticketbooking.service.GenreService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/genre")
public class AdminGenreController {

    @Autowired
    private GenreService genreService;

    // SỬA LỖI MENU: Đổi thành 'genres' để khớp với admin_layout
    @ModelAttribute("activeMenu")
    public String activeMenu() {
        return "genres";
    }

    @GetMapping("/list")
    public String listGenres(Model model) {
        model.addAttribute("genres", genreService.findAll());
        return "admin/genre/list";
    }

    // Hiển thị form Thêm mới
    @GetMapping("/create")
    public String showCreateForm(Model model) {
        model.addAttribute("genre", new Genre());
        model.addAttribute("isEdit", false);
        return "admin/genre/form";
    }

    // Xử lý lưu khi Thêm mới
    @PostMapping("/create")
    public String createGenre(@ModelAttribute Genre genre, RedirectAttributes redirectAttributes) {
        genreService.save(genre);
        redirectAttributes.addFlashAttribute("successMessage", "Thêm thể loại thành công!");
        return "redirect:/admin/genre/list";
    }

    // Hiển thị form Sửa
    @GetMapping("/edit/{id}")
    public String showEditForm(@PathVariable Integer id, Model model, RedirectAttributes redirectAttributes) {
        try {
            Genre genre = genreService.findById(id);
            model.addAttribute("genre", genre);
            model.addAttribute("isEdit", true);
            return "admin/genre/form";
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy thể loại!");
            return "redirect:/admin/genre/list";
        }
    }

    // Xử lý lưu khi Sửa
    @PostMapping("/edit/{id}")
    public String editGenre(@PathVariable Integer id, @ModelAttribute Genre genre, RedirectAttributes redirectAttributes) {
        try {
            Genre existingGenre = genreService.findById(id);
            existingGenre.setName(genre.getName());
            genreService.save(existingGenre);
            redirectAttributes.addFlashAttribute("successMessage", "Cập nhật thể loại thành công!");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy thể loại!");
        }
        return "redirect:/admin/genre/list";
    }

    // Xóa thể loại
    @PostMapping("/delete/{id}")
    public String deleteGenre(@PathVariable Integer id, RedirectAttributes redirectAttributes) {
        try {
            genreService.delete(id);
            redirectAttributes.addFlashAttribute("successMessage", "Xóa thể loại thành công!");
        } catch (IllegalStateException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/admin/genre/list";
    }
}
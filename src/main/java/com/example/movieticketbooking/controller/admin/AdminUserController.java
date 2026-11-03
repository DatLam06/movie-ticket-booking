package com.example.movieticketbooking.controller.admin;

import com.example.movieticketbooking.dto.SessionUser;
import com.example.movieticketbooking.service.UserAdminService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

//TV5 - Tuần 02

@Controller
@RequestMapping("/admin/user")
public class AdminUserController {

    @Autowired
    private UserAdminService userAdminService;

    @GetMapping
    public String listUsers(@RequestParam(defaultValue = "") String keyword,
                            @RequestParam(defaultValue = "0") int page,
                            @RequestParam(defaultValue = "10") int size,
                            Model model) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("id").descending());
        model.addAttribute("userPage", userAdminService.getAllUsers(keyword, pageable));
        model.addAttribute("keyword", keyword);
        model.addAttribute("activeMenu", "user");
        return "admin/user/list";
    }

    @PostMapping("/lock/{id}")
    public String lockUser(@PathVariable Integer id, HttpSession session, RedirectAttributes redirectAttributes) {
        SessionUser currentUser = (SessionUser) session.getAttribute("user");

        if (currentUser != null && currentUser.getId().equals(id)) {
            redirectAttributes.addFlashAttribute("errorMessage", "Hành động bị từ chối: Bạn không thể tự khóa tài khoản của chính mình!");
            return "redirect:/admin/user";
        }

        userAdminService.lockUser(id);
        redirectAttributes.addFlashAttribute("successMessage", "Đã khóa tài khoản thành công!");
        return "redirect:/admin/user";
    }

    @PostMapping("/unlock/{id}")
    public String unlockUser(@PathVariable Integer id, RedirectAttributes redirectAttributes) {
        userAdminService.unlockUser(id);
        redirectAttributes.addFlashAttribute("successMessage", "Đã mở khóa tài khoản!");
        return "redirect:/admin/user";
    }
}
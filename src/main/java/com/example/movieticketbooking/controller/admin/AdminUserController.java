package com.example.movieticketbooking.controller.admin;

import com.example.movieticketbooking.entity.Users;
import com.example.movieticketbooking.exception.BusinessRuleException;
import com.example.movieticketbooking.service.UserAdminService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.util.Set;

@Controller
@RequestMapping("/admin/user")
public class AdminUserController {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("id", "fullName", "email", "status", "createdAt");

    private final UserAdminService userAdminService;

    public AdminUserController(UserAdminService userAdminService) {
        this.userAdminService = userAdminService;
    }

    @ModelAttribute("activeMenu")
    public String activeMenu() {
        return "user";
    }

    @GetMapping
    public String listUsers(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "asc") String dir,
            Model model
    ) {
        String safeSortField = ALLOWED_SORT_FIELDS.contains(sortBy) ? sortBy : "id";
        Sort sort = "desc".equalsIgnoreCase(dir)
                ? Sort.by(safeSortField).descending()
                : Sort.by(safeSortField).ascending();
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.max(size, 1), sort);

        Page<Users> userPage = userAdminService.searchUsers(keyword, role, status, pageable);

        model.addAttribute("userPage", userPage);
        model.addAttribute("roles", userAdminService.getAllRoles());
        model.addAttribute("keyword", keyword);
        model.addAttribute("role", role);
        model.addAttribute("status", status);
        model.addAttribute("sortBy", safeSortField);
        model.addAttribute("dir", dir);

        return "admin/user/list";
    }

    @PostMapping("/lock/{id}")
    public String lockUser(@PathVariable Integer id, Principal principal, RedirectAttributes ra) {
        try {
            userAdminService.lockUser(id, principal != null ? principal.getName() : "");
            ra.addFlashAttribute("successMessage", "Đã khóa tài khoản thành công.");
        } catch (BusinessRuleException ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/user";
    }

    @PostMapping("/unlock/{id}")
    public String unlockUser(@PathVariable Integer id, RedirectAttributes ra) {
        try {
            userAdminService.unlockUser(id);
            ra.addFlashAttribute("successMessage", "Đã mở khóa tài khoản thành công.");
        } catch (BusinessRuleException ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/user";
    }

    @PostMapping("/role/{id}")
    public String changeRole(
            @PathVariable Integer id,
            @RequestParam Integer roleId,
            Principal principal,
            RedirectAttributes ra
    ) {
        try {
            userAdminService.changeRole(id, roleId, principal != null ? principal.getName() : "");
            ra.addFlashAttribute("successMessage", "Đã cập nhật vai trò tài khoản.");
        } catch (BusinessRuleException ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/user";
    }
}
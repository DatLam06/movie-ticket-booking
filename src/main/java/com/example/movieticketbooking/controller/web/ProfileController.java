package com.example.movieticketbooking.controller.web;

import com.example.movieticketbooking.dto.SessionUser;
import com.example.movieticketbooking.entity.Users;
import com.example.movieticketbooking.repository.UsersRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder; // Từ TV1
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.HttpSession;

@Controller
@RequestMapping("/customer")
public class ProfileController {

    @Autowired
    private UsersRepository userRepository; // Cần có UserRepository

    @Autowired
    private PasswordEncoder passwordEncoder; // TV1 cung cấp

    @GetMapping("/profile")
    public String showProfile(HttpSession session, Model model) {
        SessionUser userSession = (SessionUser) session.getAttribute("user");
        if (userSession == null) return "redirect:/auth/login";

        // Lấy dữ liệu mới nhất từ DB
        Users user = userRepository.findById(userSession.getId()).orElse(null);
        if (user == null) return "redirect:/auth/logout";

        model.addAttribute("userProfile", user);
        return "customer/profile";
    }

    // Xử lý cập nhật họ tên, số điện thoại
    @PostMapping("/profile")
    public String updateProfile(
            @RequestParam String fullName,
            @RequestParam String phone,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        SessionUser userSession = (SessionUser) session.getAttribute("user");
        if (userSession == null) return "redirect:/auth/login";

        Users user = userRepository.findById(userSession.getId()).orElse(null);
        if (user != null) {
            user.setFullName(fullName);
            user.setPhone(phone);
            userRepository.save(user);

            // Cập nhật lại session
            userSession.setFullName(fullName);
            session.setAttribute("user", userSession);

            redirectAttributes.addFlashAttribute("successMessage", "Cập nhật thông tin thành công!");
        }
        return "redirect:/customer/profile";
    }

    // Xử lý đổi mật khẩu
    @PostMapping("/profile/password")
    public String changePassword(
            @RequestParam String currentPassword,
            @RequestParam String newPassword,
            @RequestParam String confirmPassword,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        SessionUser userSession = (SessionUser) session.getAttribute("user");
        if (userSession == null) return "redirect:/auth/login";

        Users user = userRepository.findById(userSession.getId()).orElse(null);
        if (user == null) return "redirect:/auth/login";

        // Kiểm tra mật khẩu hiện tại
        if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
            redirectAttributes.addFlashAttribute("errorMessage", "Mật khẩu hiện tại không đúng!");
            return "redirect:/customer/profile";
        }

        // Kiểm tra khớp mật khẩu mới
        if (!newPassword.equals(confirmPassword)) {
            redirectAttributes.addFlashAttribute("errorMessage", "Mật khẩu mới không khớp!");
            return "redirect:/customer/profile";
        }

        // Lưu mật khẩu mới đã băm
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        redirectAttributes.addFlashAttribute("successMessage", "Đổi mật khẩu thành công! Vui lòng dùng mật khẩu mới cho lần đăng nhập sau.");
        return "redirect:/customer/profile";
    }
}
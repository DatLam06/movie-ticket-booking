package com.example.movieticketbooking.controller;

import com.example.movieticketbooking.dto.RegisterDTO;
import com.example.movieticketbooking.repository.UsersRepository;
import com.example.movieticketbooking.service.UserService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/auth")
public class AuthController {

    private final UsersRepository usersRepository;
    private final UserService userService; // Tiêm UserService mới tạo vào đây

    // Giờ Controller chỉ cần UsersRepository (để check trùng email) và UserService thôi
    public AuthController(UsersRepository usersRepository, UserService userService) {
        this.usersRepository = usersRepository;
        this.userService = userService;
    }

    // 1. Hiển thị form Đăng nhập
    @GetMapping("/login")
    public String showLoginPage() {
        return "auth/login";
    }

    // 2. Hiển thị form Đăng ký
    @GetMapping("/register")
    public String showRegisterPage(Model model) {
        // Truyền một đối tượng rỗng xuống form để hứng dữ liệu
        model.addAttribute("registerDTO", new RegisterDTO());
        return "auth/register";
    }

    @PostMapping("/register")
    public String processRegister(@Valid @ModelAttribute("registerDTO") RegisterDTO registerDTO,
                                  BindingResult result,
                                  Model model) {

        if (!registerDTO.getPassword().equals(registerDTO.getConfirmPassword())) {
            result.rejectValue("confirmPassword", "error.registerDTO", "Mật khẩu xác nhận không khớp!");
        }

        if (usersRepository.existsByEmail(registerDTO.getEmail())) {
            result.rejectValue("email", "error.registerDTO", "Email này đã được sử dụng!");
        }

        if (result.hasErrors()) {
            return "auth/register";
        }

        userService.register(registerDTO);

        return "redirect:/auth/login?registered=true";
    }

}
package com.example.movieticketbooking.controller;

import com.example.movieticketbooking.dto.RegisterDTO;
import com.example.movieticketbooking.entity.Role;
import com.example.movieticketbooking.entity.Users;
import com.example.movieticketbooking.repository.RoleRepository;
import com.example.movieticketbooking.repository.UsersRepository;
import jakarta.validation.Valid;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/auth")
public class AuthController {

    private final UsersRepository usersRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    // Tiêm các dependency cần thiết
    public AuthController(UsersRepository usersRepository, RoleRepository roleRepository, PasswordEncoder passwordEncoder) {
        this.usersRepository = usersRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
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

    // 3. Xử lý dữ liệu Đăng ký gửi lên
    @PostMapping("/register")
    public String processRegister(@Valid @ModelAttribute("registerDTO") RegisterDTO registerDTO,
                                  BindingResult result,
                                  Model model) {

        // Kiểm tra hai mật khẩu có khớp không
        if (!registerDTO.getPassword().equals(registerDTO.getConfirmPassword())) {
            result.rejectValue("confirmPassword", "error.registerDTO", "Mật khẩu xác nhận không khớp!");
        }

        // Kiểm tra email đã tồn tại trong DB chưa
        if (usersRepository.existsByEmail(registerDTO.getEmail())) {
            result.rejectValue("email", "error.registerDTO", "Email này đã được sử dụng!");
        }

        // Nếu có bất kỳ lỗi nào (bỏ trống, sai email, mk ko khớp...), trả lại trang đăng ký kèm thông báo lỗi
        if (result.hasErrors()) {
            return "auth/register";
        }

        // Tạo tài khoản mới
        Users newUser = new Users();
        newUser.setFullName(registerDTO.getFullName());
        newUser.setEmail(registerDTO.getEmail());

        // BĂM MẬT KHẨU trước khi lưu (Bắt buộc với Spring Security)
        newUser.setPassword(passwordEncoder.encode(registerDTO.getPassword()));

        // Gán quyền mặc định là Khách hàng (CUSTOMER)
        Role customerRole = roleRepository.findByRoleName("CUSTOMER")
                .orElseThrow(() -> new RuntimeException("Chưa cấu hình quyền CUSTOMER trong Database"));
        newUser.setRole(customerRole);

        // Lưu xuống DB
        usersRepository.save(newUser);

        // Đăng ký thành công, chuyển hướng về trang đăng nhập kèm thông báo
        return "redirect:/auth/login?registered=true";
    }
}
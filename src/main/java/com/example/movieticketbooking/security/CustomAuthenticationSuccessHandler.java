package com.example.movieticketbooking.security;

import com.example.movieticketbooking.dto.SessionUser;
import com.example.movieticketbooking.entity.Users;
import com.example.movieticketbooking.repository.UsersRepository;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class CustomAuthenticationSuccessHandler extends SavedRequestAwareAuthenticationSuccessHandler {

    private final UsersRepository usersRepository;

    public CustomAuthenticationSuccessHandler(UsersRepository usersRepository) {
        this.usersRepository = usersRepository;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response, Authentication authentication) throws IOException, ServletException {

        // 1. Tìm thông tin user trong DB theo email đăng nhập
        Users user = usersRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("Không tìm thấy người dùng trong hệ thống"));

        // 2. Lấy roleName từ Spring Security
        String roleName = authentication.getAuthorities().iterator().next().getAuthority();

        // 3. Đưa thông tin chuẩn vào SessionUser
        SessionUser sessionUser = new SessionUser(
                Long.valueOf(user.getId()),// Nếu trong Users.java hàm lấy ID tên khác (ví dụ getUserId), bạn đổi lại cho khớp nhé
                user.getFullName(),
                user.getEmail(),
                roleName
        );
        request.getSession().setAttribute("user", sessionUser);

        // 4. Phân luồng điều hướng: Admin vào Dashboard, Khách hàng quay lại trang đang làm dở
        if ("ADMIN".equals(roleName)) {
            response.sendRedirect(request.getContextPath() + "/admin/dashboard");
            return;
        }

        super.onAuthenticationSuccess(request, response, authentication);
    }
}
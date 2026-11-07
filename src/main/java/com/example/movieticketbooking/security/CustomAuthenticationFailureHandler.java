package com.example.movieticketbooking.security;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class CustomAuthenticationFailureHandler implements AuthenticationFailureHandler {

    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
                                        AuthenticationException exception) throws IOException, ServletException {

        // Kiểm tra xem lỗi có phải do tài khoản bị khóa không
        if (exception instanceof LockedException) {
            // Chuyển hướng kèm tham số 'locked'
            response.sendRedirect(request.getContextPath() + "/auth/login?locked=true");
        } else {
            // Các lỗi khác (sai email/mật khẩu) thì chuyển hướng kèm tham số 'error'
            response.sendRedirect(request.getContextPath() + "/auth/login?error=true");
        }
    }
}
package com.example.movieticketbooking.security;

import com.example.movieticketbooking.entity.Users;
import com.example.movieticketbooking.repository.UsersRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class AccountStatusFilter extends OncePerRequestFilter {

    private final UsersRepository usersRepository;

    public AccountStatusFilter(UsersRepository usersRepository) {
        this.usersRepository = usersRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        String uri = request.getRequestURI();
        if (uri.startsWith("/css/") || uri.startsWith("/js/") || uri.startsWith("/images/") || uri.startsWith("/webjars/") || uri.startsWith("/auth/")) {
            filterChain.doFilter(request, response);
            return;
        }

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal())) {
            Users user = usersRepository.findByEmail(auth.getName()).orElse(null);

            if (user == null || "LOCKED".equalsIgnoreCase(user.getStatus())) {
                SecurityContextHolder.clearContext();

                HttpSession session = request.getSession(false);
                if (session != null) {
                    session.invalidate();
                }

                // Xóa cookie JSESSIONID và remember-me để tránh tự đăng nhập lại
                for (String cookieName : new String[]{"JSESSIONID", "remember-me"}) {
                    Cookie cookie = new Cookie(cookieName, null);
                    cookie.setPath("/");
                    cookie.setMaxAge(0);
                    response.addCookie(cookie);
                }

                response.sendRedirect(request.getContextPath() + "/auth/login?locked=true");
                return;
            }
        }

        filterChain.doFilter(request, response);
    }
}
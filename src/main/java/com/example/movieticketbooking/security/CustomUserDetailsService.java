package com.example.movieticketbooking.security;

import com.example.movieticketbooking.entity.Users;
import com.example.movieticketbooking.repository.UsersRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UsersRepository usersRepository;

    public CustomUserDetailsService(UsersRepository usersRepository) {
        this.usersRepository = usersRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        Users u = usersRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("Không tìm thấy email: " + email));

        boolean isLocked = u.getStatus() != null && u.getStatus().trim().equalsIgnoreCase("LOCKED");

        return User.withUsername(u.getEmail())
                .password(u.getPassword())
                .authorities(u.getRole().getRoleName())
                .accountLocked(isLocked) // Gắn cờ khóa tài khoản
                .build();
    }
}
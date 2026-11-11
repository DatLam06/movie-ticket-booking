package com.example.movieticketbooking.service;

import com.example.movieticketbooking.dto.RegisterDTO;
import com.example.movieticketbooking.entity.Role;
import com.example.movieticketbooking.entity.Users;
import com.example.movieticketbooking.repository.RoleRepository;
import com.example.movieticketbooking.repository.UsersRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {
    private final UsersRepository usersRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UsersRepository usersRepository, RoleRepository roleRepository, PasswordEncoder passwordEncoder) {
        this.usersRepository = usersRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public void register(RegisterDTO dto) {
        Role customer = roleRepository.findByRoleName("CUSTOMER")
                .orElseThrow(() -> new RuntimeException("Không tìm thấy Role CUSTOMER"));

        Users u = new Users();
        u.setFullName(dto.getFullName());
        u.setEmail(dto.getEmail());
        u.setPhone(dto.getPhone());
        u.setPassword(passwordEncoder.encode(dto.getPassword()));
        u.setRole(customer);
        u.setStatus("ACTIVE");

        usersRepository.save(u);
    }
}
package com.example.movieticketbooking.service;

import com.example.movieticketbooking.entity.Users;
import com.example.movieticketbooking.entity.Role;
import com.example.movieticketbooking.repository.UserRepository;
import com.example.movieticketbooking.repository.RoleRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


//TV5 - Tuần 02

@Service
public class UserAdminService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    public Page<Users> getAllUsers(String keyword, Pageable pageable) {
        if (keyword != null && !keyword.isEmpty()) {
            return userRepository.findByFullNameContainingIgnoreCaseOrEmailContainingIgnoreCase(keyword, keyword, pageable);
        }
        return userRepository.findAll(pageable);
    }

    @Transactional
    public void lockUser(Integer id) {
        Users user = userRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản"));
        user.setStatus("LOCKED");
        userRepository.save(user);
    }

    @Transactional
    public void unlockUser(Integer id) {
        Users user = userRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản"));
        user.setStatus("ACTIVE");
        userRepository.save(user);
    }

    @Transactional
    public void changeRole(Integer userId, Long roleId) {
        Users user = userRepository.findById(userId).orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản"));
        Role role = roleRepository.findById(roleId).orElseThrow(() -> new IllegalArgumentException("Không tìm thấy vai trò"));
        user.setRole(role);
        userRepository.save(user);
    }
}
package com.example.movieticketbooking.service;

import com.example.movieticketbooking.entity.Role;
import com.example.movieticketbooking.entity.Users;
import com.example.movieticketbooking.exception.BusinessRuleException;
import com.example.movieticketbooking.repository.RoleRepository;
import com.example.movieticketbooking.repository.UsersRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UserAdminService {

    private final UsersRepository usersRepository;
    private final RoleRepository roleRepository;

    public UserAdminService(UsersRepository usersRepository, RoleRepository roleRepository) {
        this.usersRepository = usersRepository;
        this.roleRepository = roleRepository;
    }

    public Page<Users> searchUsers(String keyword, String roleName, String status, Pageable pageable) {
        String cleanKeyword = keyword != null ? keyword.trim() : "";
        String cleanRole = roleName != null ? roleName.trim() : "";
        String cleanStatus = status != null ? status.trim() : "";
        return usersRepository.searchUsers(cleanKeyword, cleanRole, cleanStatus, pageable);
    }

    public List<Role> getAllRoles() {
        return roleRepository.findAll();
    }

    @Transactional
    public void lockUser(Integer targetUserId, String currentAdminEmail) {
        Users target = usersRepository.findById(targetUserId)
                .orElseThrow(() -> new BusinessRuleException("Không tìm thấy tài khoản người dùng."));

        if (target.getEmail() != null && target.getEmail().equalsIgnoreCase(currentAdminEmail)) {
            throw new BusinessRuleException("Không thể tự khóa chính tài khoản quản trị đang đăng nhập.");
        }

        target.setStatus("LOCKED");
        usersRepository.save(target);
    }

    @Transactional
    public void unlockUser(Integer targetUserId) {
        Users target = usersRepository.findById(targetUserId)
                .orElseThrow(() -> new BusinessRuleException("Không tìm thấy tài khoản người dùng."));

        target.setStatus("ACTIVE");
        usersRepository.save(target);
    }

    @Transactional
    public void changeRole(Integer targetUserId, Integer roleId, String currentAdminEmail) {
        Users target = usersRepository.findById(targetUserId)
                .orElseThrow(() -> new BusinessRuleException("Không tìm thấy tài khoản người dùng."));
        Role role = roleRepository.findById(roleId.longValue())
                .orElseThrow(() -> new BusinessRuleException("Vai trò không hợp lệ."));

        if (target.getEmail() != null && target.getEmail().equalsIgnoreCase(currentAdminEmail)) {
            throw new BusinessRuleException("Không thể tự thay đổi quyền của tài khoản đang đăng nhập.");
        }

        target.setRole(role);
        usersRepository.save(target);
    }
}
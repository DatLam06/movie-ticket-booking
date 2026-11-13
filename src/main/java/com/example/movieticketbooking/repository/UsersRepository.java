package com.example.movieticketbooking.repository;

import com.example.movieticketbooking.entity.Users;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UsersRepository extends JpaRepository<Users, Integer> {

    // Tìm người dùng theo Email để phục vụ Đăng nhập
    Optional<Users> findByEmail(String email);

    // Kiểm tra Email đã tồn tại chưa để phục vụ Đăng ký
    boolean existsByEmail(String email);
}
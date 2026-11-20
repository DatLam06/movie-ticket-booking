package com.example.movieticketbooking.repository;

import com.example.movieticketbooking.entity.Users;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UsersRepository extends JpaRepository<Users, Integer> {

    // Tìm người dùng theo Email để phục vụ Đăng nhập
    Optional<Users> findByEmail(String email);

    // Kiểm tra Email đã tồn tại chưa để phục vụ Đăng ký
    boolean existsByEmail(String email);

    @Query("""
            SELECT u FROM Users u
            JOIN u.role r
            WHERE (:keyword IS NULL OR :keyword = ''
                   OR LOWER(u.fullName) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(u.email) LIKE LOWER(CONCAT('%', :keyword, '%')))
              AND (:roleName IS NULL OR :roleName = '' OR r.roleName = :roleName)
              AND (:status IS NULL OR :status = '' OR u.status = :status)
            """)
    Page<Users> searchUsers(
            @Param("keyword") String keyword,
            @Param("roleName") String roleName,
            @Param("status") String status,
            Pageable pageable
    );
}
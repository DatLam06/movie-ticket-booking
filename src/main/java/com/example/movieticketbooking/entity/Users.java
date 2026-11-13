package com.example.movieticketbooking.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "Users")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Users {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "user_id")
    private Integer id;

    @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

    @Column(nullable = false, length = 100, unique = true)
    private String email;

    @Column(nullable = false, length = 255)
    private String password;

    @Column(length = 20)
    private String phone;

    // Bổ sung nullable = false
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    // Sửa length thành 30 và bổ sung nullable = false để khớp Schema
    @Column(length = 30, nullable = false)
    private String status = "ACTIVE";

    @ManyToOne
    @JoinColumn(name = "role_id", nullable = false)
    // Chặn lỗi đệ quy vô hạn khi in log hoặc trả dữ liệu
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Role role;
}
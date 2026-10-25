package com.example.movieticketbooking.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "Booking")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "booking_id")
    private Integer id;

    @Column(name = "booking_code", nullable = false, length = 50, unique = true)
    private String bookingCode;

    @Column(name = "booking_time")
    private LocalDateTime bookingTime = LocalDateTime.now();

    @Column(name = "total_amount", nullable = false, precision = 12, scale = 0)
    private BigDecimal totalAmount;

    @Column(length = 30)
    private String status = "PENDING"; // PENDING, CONFIRMED, CANCELLED

    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    // Khóa ngoại trỏ về Users
    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private Users user;

    // Khóa ngoại trỏ về Showtime
    @ManyToOne
    @JoinColumn(name = "showtime_id", nullable = false)
    private Showtime showtime;

    // 1 Đơn đặt vé có nhiều Chi tiết vé (Ghế)
    @OneToMany(mappedBy = "booking", cascade = CascadeType.ALL)
    private List<BookingDetail> bookingDetails;

    // Quan hệ 1-1 với bảng Payment
    @OneToMany(mappedBy = "booking")
    private List<Payment> payments;
}
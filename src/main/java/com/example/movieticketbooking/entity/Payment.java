package com.example.movieticketbooking.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "Payment")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "payment_id")
    private Integer id;

    @Column(name = "payment_method", nullable = false, length = 50)
    private String paymentMethod; // Ví dụ: VNPay, Momo, Tiền mặt

    @Column(name = "payment_time")
    private LocalDateTime paymentTime;

    @Column(nullable = false, precision = 12, scale = 0)
    private BigDecimal amount;

    @Column(name = "transaction_code", length = 100)
    private String transactionCode;

    @Column(length = 30)
    private String status = "PENDING"; // Trạng thái thanh toán

    // Quan hệ 1-N trỏ về Booking
    @ManyToOne
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;
}
package com.example.movieticketbooking.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "BookingDetail")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class BookingDetail {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "booking_detail_id")
    private Integer id; // Tương ứng booking_detail_id

    @Column(nullable = false, precision = 12, scale = 0)
    private BigDecimal price; // Giá vé của ghế lúc đặt

    @Column(name = "ticket_code", nullable = false, unique = true, length = 50)
    private String ticketCode;

    @Column(name = "checked_in_at")
    private LocalDateTime checkedInAt;


    // Khóa ngoại trỏ về Booking
    @ManyToOne
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    // Khóa ngoại trỏ về Seat
    @ManyToOne
    @JoinColumn(name = "seat_id", nullable = false)
    private Seat seat;
}
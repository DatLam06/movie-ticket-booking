package com.example.movieticketbooking.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "Showtime")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Showtime {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "showtime_id")
    private Integer id;

    @Column(name = "start_time", nullable = false)
    private LocalDateTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalDateTime endTime; // Giờ kết thúc

    // ticket_price trong DB là DECIMAL(10,2), Java nên dùng BigDecimal để tính tiền chính xác nhất
    @Column(name = "ticket_price", nullable = false, precision = 12, scale = 0)
    private BigDecimal ticketPrice;

    @Column(length = 30)
    private String status = "AVAILABLE";

    // Khóa ngoại trỏ về bảng Movie
    @ManyToOne
    @JoinColumn(name = "movie_id", nullable = false)
    private Movie movie;

    // Khóa ngoại trỏ về bảng Room
    @ManyToOne
    @JoinColumn(name = "room_id", nullable = false)
    private Room room;
}
package com.example.movieticketbooking.entity;

import jakarta.persistence.*;
import lombok.*;


@Entity
// Khai báo ràng buộc UNIQUE cho cặp (room_id, seat_number)
@Table(name = "Seat", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"room_id", "seat_number"})
})
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Seat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "seat_id")
    private Integer id;

    @Column(name = "seat_number", nullable = false, length = 10)
    private String seatNumber; // Ví dụ: A1, B2

    @Column(name = "seat_type", length = 30)
    private String seatType = "NORMAL";

    @Column(length = 30)
    private String status = "ACTIVE";

    @Column(name = "row_label", nullable = false, length = 10)
    private String rowLabel;


    @Column(name = "col_number", nullable = false)
    private Integer colNumber;

    // Khóa ngoại trỏ về bảng Room
    @ManyToOne
    @JoinColumn(name = "room_id", nullable = false)
    private Room room;
}
package com.example.movieticketbooking.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import lombok.NoArgsConstructor;

import java.util.List;

@Entity
@Table(name = "Cinema")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Cinema {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "cinema_id")
    private Integer id;

    @Column(name = "cinema_name", nullable = false, length = 150)
    private String cinemaName;

    @Column(nullable = false, length = 255)
    private String address;

    @Column(length = 100)
    private String city;

    @Column(length = 20)
    private String phone;

    @Column(length = 30)
    private String status = "ACTIVE"; // Trạng thái rạp

    // Mối quan hệ 1-N: 1 Rạp có nhiều Phòng.
    // LAZY (mặc định của @OneToMany); loại khỏi toString/equals/hashCode để không bị vòng lặp vô hạn Cinema <-> Room.
    // Không dùng cascade REMOVE: rạp đã có phòng thì không cho xóa (xem CinemaService.delete).
    @OneToMany(mappedBy = "cinema", cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<Room> rooms;
}

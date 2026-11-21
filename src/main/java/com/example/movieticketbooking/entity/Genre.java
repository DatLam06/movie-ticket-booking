package com.example.movieticketbooking.entity;

import jakarta.persistence.*;
import lombok.*;
import java.util.List;

@Entity
@Table(name = "Genre")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Genre {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "genre_id")
    private Integer id;

    @Column(name = "genre_name", nullable = false, length = 100, unique = true)
    private String name;

    @ManyToMany(mappedBy = "genres")
    // Chặn vòng lặp vô hạn khi in toString hoặc so sánh
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<Movie> movies;
}
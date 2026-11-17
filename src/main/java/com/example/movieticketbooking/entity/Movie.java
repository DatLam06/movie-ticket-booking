package com.example.movieticketbooking.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;
import java.util.List;

@Entity
@Table(name = "Movie")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Movie {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "movie_id")
    private Integer id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "poster_url", length = 500)
    private String posterUrl;

    @Column(nullable = false)
    private Integer duration; // Thời lượng (phút)

    @Column(name = "release_date")
    private LocalDate releaseDate;

    @Column(length = 100)
    private String director;

    @Column(columnDefinition = "TEXT")
    private String actors;

    @Column(name = "age_rating", length = 20)
    private String ageRating;

    // Bổ sung nullable = false để khớp với schema[cite: 1]
    @Column(length = 30, nullable = false)
    private String status = "COMING_SOON";

    @ManyToMany
    @JoinTable(
            name = "Movie_Genre",
            joinColumns = @JoinColumn(name = "movie_id"),
            inverseJoinColumns = @JoinColumn(name = "genre_id")
    )
    // Chặn vòng lặp vô hạn khi in toString hoặc so sánh
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<Genre> genres;
}
package com.example.movieticketbooking.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.List;

@Entity
@Table(name = "Genre")
// @Data: Lombok tự động sinh ra tất cả hàm Getter, Setter cho các biến. Tự sinh luôn hàm toString(), equals() và hashCode().
@Data
// @NoArgsConstructor: Lombok tự động tạo hàm khởi tạo rỗng (không có tham số). Bắt buộc phải có để Hibernate/JPA có thể đổ dữ liệu từ Database lên.
@NoArgsConstructor
// @AllArgsConstructor: Lombok tự tạo hàm khởi tạo chứa đầy đủ tất cả các tham số. Giúp khởi tạo nhanh đối tượng khi cần test.
@AllArgsConstructor
public class Genre {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "genre_id")
    private Integer id;

    @Column(name = "genre_name", nullable = false, length = 100, unique = true)
    private String name;

    @ManyToMany(mappedBy = "genres")
    // THÊM 2 DÒNG NÀY ĐỂ TRÁNH LỖI TRÀN BỘ NHỚ
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<Movie> movies;
}
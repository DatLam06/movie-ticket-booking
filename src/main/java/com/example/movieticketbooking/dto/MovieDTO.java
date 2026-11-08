package com.example.movieticketbooking.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.web.multipart.MultipartFile;
import java.time.LocalDate;
import java.util.List;

@Data
public class MovieDTO {
    private Integer movieId;

    @NotBlank(message = "Tên phim không được để trống")
    private String title;

    private String description;

    @NotNull(message = "Thời lượng không được để trống")
    @Min(value = 1, message = "Thời lượng phải lớn hơn 0")
    private Integer duration;

    private LocalDate releaseDate;

    private String director;

    private String actors;

    @NotBlank(message = "Vui lòng chọn phân loại độ tuổi")
    private String ageRating;

    @NotBlank(message = "Vui lòng chọn trạng thái phim")
    private String status;

    // Sử dụng class MultipartFile chuẩn của Spring Web
    private MultipartFile posterFile;

    @NotEmpty(message = "Vui lòng chọn ít nhất một thể loại")
    private List<Integer> genreIds;
}
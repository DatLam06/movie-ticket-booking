package com.example.movieticketbooking.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Dữ liệu form Suất chiếu (TV3). Giờ kết thúc không nhập: end = start + thời lượng phim. */
@Data
public class ShowtimeDTO {
    private Integer id;

    @NotNull(message = "Vui lòng chọn phim")
    private Integer movieId;

    @NotNull(message = "Vui lòng chọn phòng chiếu")
    private Integer roomId;

    @NotNull(message = "Vui lòng chọn giờ bắt đầu")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime startTime;

    @NotNull(message = "Vui lòng nhập giá vé")
    @DecimalMin(value = "0", message = "Giá vé không được âm")
    @DecimalMax(value = "99999999", message = "Giá vé quá lớn")
    private BigDecimal ticketPrice;

    @NotBlank(message = "Vui lòng chọn trạng thái")
    @Pattern(regexp = "AVAILABLE|CANCELLED|ENDED", message = "Trạng thái không hợp lệ")
    private String status = "AVAILABLE";
}

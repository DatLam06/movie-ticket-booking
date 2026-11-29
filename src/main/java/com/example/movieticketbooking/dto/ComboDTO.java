package com.example.movieticketbooking.dto;

import jakarta.validation.constraints.*;
import lombok.Data;
import org.springframework.web.multipart.MultipartFile;
import java.math.BigDecimal;

@Data
public class ComboDTO {
    private Integer comboId;

    @NotBlank(message = "Tên combo không được để trống")
    @Size(max = 120, message = "Tên combo tối đa 120 ký tự")
    private String name;

    @Size(max = 255, message = "Mô tả tối đa 255 ký tự")
    private String description;

    @NotNull(message = "Giá combo không được để trống")
    @DecimalMin(value = "0", message = "Giá combo phải lớn hơn hoặc bằng 0")
    private BigDecimal price;

    @NotBlank(message = "Vui lòng chọn trạng thái")
    private String status = "ACTIVE";

    private MultipartFile imageFile;
}
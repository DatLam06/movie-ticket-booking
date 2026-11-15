package com.example.movieticketbooking.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** Dữ liệu form Rạp chiếu (TV3). */
@Data
public class CinemaDTO {
    private Integer id;

    @NotBlank(message = "Tên rạp không được để trống")
    @Size(max = 150, message = "Tên rạp tối đa 150 ký tự")
    private String cinemaName;

    @NotBlank(message = "Địa chỉ không được để trống")
    @Size(max = 255, message = "Địa chỉ tối đa 255 ký tự")
    private String address;

    @NotBlank(message = "Thành phố không được để trống")
    @Size(max = 100, message = "Thành phố tối đa 100 ký tự")
    private String city;

    @Pattern(regexp = "^$|^0\\d{9,10}$", message = "Số điện thoại gồm 10 hoặc 11 chữ số, bắt đầu bằng 0")
    private String phone;

    @NotBlank(message = "Vui lòng chọn trạng thái")
    @Pattern(regexp = "ACTIVE|INACTIVE", message = "Trạng thái không hợp lệ")
    private String status = "ACTIVE";
}

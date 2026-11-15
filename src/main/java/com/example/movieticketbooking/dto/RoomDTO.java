package com.example.movieticketbooking.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** Dữ liệu form Phòng chiếu (TV3). Sức chứa không nhập tay: capacity = totalRows x seatsPerRow. */
@Data
public class RoomDTO {
    private Integer id;

    @NotNull(message = "Vui lòng chọn rạp")
    private Integer cinemaId;

    @NotBlank(message = "Tên phòng không được để trống")
    @Size(max = 100, message = "Tên phòng tối đa 100 ký tự")
    private String roomName;

    @NotNull(message = "Vui lòng nhập số hàng ghế")
    @Min(value = 1, message = "Số hàng tối thiểu là 1")
    @Max(value = 26, message = "Số hàng tối đa là 26 (nhãn A-Z)")
    private Integer totalRows;

    @NotNull(message = "Vui lòng nhập số ghế mỗi hàng")
    @Min(value = 1, message = "Số ghế mỗi hàng tối thiểu là 1")
    @Max(value = 30, message = "Số ghế mỗi hàng tối đa là 30")
    private Integer seatsPerRow;

    @NotBlank(message = "Vui lòng chọn loại phòng")
    @Pattern(regexp = "2D|3D|IMAX", message = "Loại phòng chỉ có thể là 2D, 3D hoặc IMAX")
    private String roomType = "2D";
}

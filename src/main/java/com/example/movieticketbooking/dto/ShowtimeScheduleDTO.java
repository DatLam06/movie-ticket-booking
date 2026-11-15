package com.example.movieticketbooking.dto;

import com.example.movieticketbooking.entity.Cinema;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Các lớp hiển thị cho trang "Chọn suất chiếu" (TV3): ngày -> rạp -> loại phòng -> giờ chiếu.
 * Dùng class thường có getter (thay vì record) để Thymeleaf/SpEL đọc thuộc tính chắc chắn.
 */
public class ShowtimeScheduleDTO {
    private ShowtimeScheduleDTO() {
    }

    /** Một ô ngày trong dải 5 ngày. */
    @Getter
    @AllArgsConstructor
    public static class DayTab {
        private LocalDate date;
        private String label;   // HÔM NAY, NGÀY MAI, TH 7...
        private int day;        // 18
        private String sub;     // "Th 5" hoặc "Tháng 07"
        private boolean active;
    }

    /** Một nút giờ chiếu. started = true thì làm mờ, không bấm được. */
    @Getter
    @AllArgsConstructor
    public static class Slot {
        private Integer id;
        private String movieTitle;
        private LocalDateTime startTime;
        private BigDecimal price;
        private boolean started;
    }

    /** Nhóm các giờ chiếu cùng loại phòng (2D/3D/IMAX) trong một rạp. */
    @Getter
    @AllArgsConstructor
    public static class FormatGroup {
        private String roomType;
        private List<Slot> slots;
    }

    /** Một rạp và các nhóm loại phòng của nó. */
    @Getter
    @AllArgsConstructor
    public static class CinemaSchedule {
        private Cinema cinema;
        private List<FormatGroup> groups;
    }
}

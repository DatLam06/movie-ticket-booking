package com.example.movieticketbooking.dto;

import com.example.movieticketbooking.entity.Cinema;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;


public class ShowtimeScheduleDTO {
    private ShowtimeScheduleDTO() {
    }

    /** Một khung giờ còn trống có thể xếp suất mới (start/end dạng ISO yyyy-MM-ddTHH:mm). */
    public record FreeSlot(String start, String end, String label, boolean ok, String reason) {
    }

    /** Một suất đã có trong phòng, hiển thị cạnh danh sách khung giờ trống. */
    public record BusySlot(Integer id, String movieTitle, String start, String end) {
    }

    /** Kết quả chia lịch của một phòng trong một ngày. */
    public record RoomDayPlan(int cleaningMinutes, String openTime, String closeTime, List<BusySlot> busy,
                              List<FreeSlot> standard, List<FreeSlot> free) {
    }

    @Getter
    @AllArgsConstructor
    public static class DayTab {
        private LocalDate date;
        private String label;   // HÔM NAY, NGÀY MAI, TH 7...
        private int day;        // 18
        private String sub;     // "Th 5" hoặc "Tháng 07"
        private boolean active;
    }

    @Getter
    @AllArgsConstructor
    public static class Slot {
        private Integer id;
        private String movieTitle;
        private LocalDateTime startTime;
        private BigDecimal price;
        private boolean started;
    }

    @Getter
    @AllArgsConstructor
    public static class FormatGroup {
        private String roomType;
        private List<Slot> slots;
    }

    @Getter
    @AllArgsConstructor
    public static class CinemaSchedule {
        private Cinema cinema;
        private List<FormatGroup> groups;
    }
}

package com.example.movieticketbooking.service;

import com.example.movieticketbooking.entity.Seat;
import com.example.movieticketbooking.exception.BusinessRuleException;
import com.example.movieticketbooking.exception.ResourceNotFoundException;
import com.example.movieticketbooking.repository.SeatRepository;
import com.example.movieticketbooking.repository.ShowtimeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class SeatService {
    private static final Set<String> TYPES = Set.of("NORMAL", "VIP", "COUPLE");
    private static final Set<String> STATUSES = Set.of("ACTIVE", "INACTIVE");

    private final SeatRepository seats;
    private final ShowtimeRepository showtimes;

    public SeatService(SeatRepository seats, ShowtimeRepository showtimes) {
        this.seats = seats;
        this.showtimes = showtimes;
    }

    private void ensureRoomNotRunning(Integer roomId) {
        if (showtimes.countRunning(roomId, LocalDateTime.now()) > 0) {
            throw new BusinessRuleException(
                    "Phòng đang có suất chiếu diễn ra nên chưa thể chỉnh sửa ghế. Hãy thử lại khi suất kết thúc.");
        }
    }

    /** Hàng -> danh sách ghế (đã sắp theo cột), giữ đúng thứ tự A, B, C... */
    @Transactional(readOnly = true)
    public Map<String, List<Seat>> grid(Integer roomId) {
        Map<String, List<Seat>> rows = new LinkedHashMap<>();
        for (Seat s : seats.findByRoom_IdOrderByRowLabelAscColNumberAsc(roomId)) {
            rows.computeIfAbsent(s.getRowLabel(), k -> new java.util.ArrayList<>()).add(s);
        }
        return rows;
    }

    @Transactional
    public Seat update(Integer seatId, String type, String status) {
        validate(type, status);
        Seat seat = seats.findById(seatId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy ghế có mã " + seatId));

        ensureRoomNotRunning(seat.getRoom().getId());

        if ("INACTIVE".equals(status) && "ACTIVE".equals(seat.getStatus())
                && seats.countLiveTickets(seatId, LocalDateTime.now()) > 0) {
            throw new BusinessRuleException("Ghế " + seat.getSeatNumber()
                    + " đang có vé còn hiệu lực ở suất chưa chiếu nên chưa thể ngừng sử dụng.");
        }
        seat.setSeatType(type);
        seat.setStatus(status);
        return seats.save(seat);
    }

    /** Đổi loại ghế cho cả một hàng (ví dụ hàng H thành COUPLE). Không đụng tới trạng thái. */
    @Transactional
    public int updateRowType(Integer roomId, String rowLabel, String type) {
        validate(type, "ACTIVE");
        ensureRoomNotRunning(roomId);
        List<Seat> row = seats.findByRoom_IdAndRowLabel(roomId, rowLabel);
        if (row.isEmpty()) {
            throw new ResourceNotFoundException("Không tìm thấy hàng ghế " + rowLabel);
        }
        row.forEach(s -> s.setSeatType(type));
        seats.saveAll(row);
        return row.size();
    }

    private void validate(String type, String status) {
        if (!TYPES.contains(type)) {
            throw new BusinessRuleException("Loại ghế không hợp lệ");
        }
        if (!STATUSES.contains(status)) {
            throw new BusinessRuleException("Trạng thái ghế không hợp lệ");
        }
    }
}

package com.example.movieticketbooking.service;

import com.example.movieticketbooking.entity.Seat;
import com.example.movieticketbooking.exception.BusinessRuleException;
import com.example.movieticketbooking.exception.ResourceNotFoundException;
import com.example.movieticketbooking.repository.SeatRepository;
import com.example.movieticketbooking.repository.ShowtimeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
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

    /**
     * Sửa loại/trạng thái ghế. Ghế đôi (COUPLE) luôn đi theo cặp nên không được chỉnh riêng một ghế:
     * nếu ghế đang là COUPLE, hoặc đang được đổi thành COUPLE, thì ghế cặp (cột 1-2, 3-4... cùng hàng)
     * được chỉnh cùng lúc với cùng loại và trạng thái. Trả về danh sách ghế đã được cập nhật (ghế được chọn đứng đầu).
     */
    @Transactional
    public List<Seat> update(Integer seatId, String type, String status) {
        validate(type, status);
        Seat seat = seats.findById(seatId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy ghế có mã " + seatId));

        ensureRoomNotRunning(seat.getRoom().getId());

        List<Seat> targets = new ArrayList<>();
        targets.add(seat);
        if ("COUPLE".equals(seat.getSeatType()) || "COUPLE".equals(type)) {
            Seat partner = findPartner(seat);
            if (partner != null) {
                targets.add(partner);
            } else if ("COUPLE".equals(type)) {
                throw new BusinessRuleException("Ghế " + seat.getSeatNumber()
                        + " không có ghế cặp (hàng có số ghế lẻ) nên không thể đặt thành ghế đôi.");
            }
        }

        for (Seat s : targets) {
            if ("INACTIVE".equals(status) && "ACTIVE".equals(s.getStatus())
                    && seats.countLiveTickets(s.getId(), LocalDateTime.now()) > 0) {
                throw new BusinessRuleException("Ghế " + s.getSeatNumber()
                        + " đang có vé còn hiệu lực ở suất chưa chiếu nên chưa thể ngừng sử dụng"
                        + (targets.size() > 1 ? " (ghế đôi phải chỉnh cả cặp)." : "."));
            }
        }
        targets.forEach(s -> {
            s.setSeatType(type);
            s.setStatus(status);
        });
        return seats.saveAll(targets);
    }

    /** Ghế cặp của một ghế đôi: cùng hàng, cột lẻ ghép với cột chẵn liền sau (1-2, 3-4...). Không có thì trả về null. */
    private Seat findPartner(Seat seat) {
        int partnerCol = (seat.getColNumber() % 2 == 1) ? seat.getColNumber() + 1 : seat.getColNumber() - 1;
        return seats.findByRoom_IdAndRowLabel(seat.getRoom().getId(), seat.getRowLabel()).stream()
                .filter(s -> s.getColNumber() == partnerCol)
                .findFirst()
                .orElse(null);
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
        if ("COUPLE".equals(type)) {
            // Cả hàng thành ghế đôi thì mọi ghế phải ghép được cặp và hai ghế trong cặp phải cùng trạng thái
            Map<Integer, Seat> byCol = new HashMap<>();
            row.forEach(s -> byCol.put(s.getColNumber(), s));
            for (Seat s : row) {
                Seat partner = byCol.get(s.getColNumber() % 2 == 1 ? s.getColNumber() + 1 : s.getColNumber() - 1);
                if (partner == null) {
                    throw new BusinessRuleException("Hàng " + rowLabel + " có ghế không ghép được thành cặp"
                            + " (số ghế lẻ) nên không thể đặt thành hàng ghế đôi.");
                }
                if (!s.getStatus().equals(partner.getStatus())) {
                    throw new BusinessRuleException("Ghế " + s.getSeatNumber() + " và ghế " + partner.getSeatNumber()
                            + " đang khác trạng thái (một ghế ngừng sử dụng). Hãy đưa cả hai về cùng trạng thái"
                            + " trước khi đổi thành ghế đôi.");
                }
            }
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

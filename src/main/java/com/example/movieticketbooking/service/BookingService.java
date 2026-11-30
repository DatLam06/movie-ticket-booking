package com.example.movieticketbooking.service;

import com.example.movieticketbooking.dto.SeatBookingDTO;
import com.example.movieticketbooking.entity.*;
import com.example.movieticketbooking.exception.SeatAlreadyBookedException;
import com.example.movieticketbooking.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class BookingService {
    private final ShowtimeLockRepository showtimes;
    private final SeatBookingRepository seats;
    private final BookingRepository bookings;
    private final BookingDetailRepository details;
    private final PaymentService payments;

    public BookingService(ShowtimeLockRepository showtimes, SeatBookingRepository seats,
                          BookingRepository bookings, BookingDetailRepository details, PaymentService payments) {
        this.showtimes = showtimes; this.seats = seats;
        this.bookings = bookings; this.details = details; this.payments = payments;
    }

    @Transactional(readOnly = true)
    public List<SeatBookingDTO> getSeatMap(Integer showtimeId) {
        Showtime showtime = showtimes.findById(showtimeId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy suất chiếu"));
        Set<Integer> occupied = new HashSet<>(details.findOccupiedSeatIds(showtimeId, LocalDateTime.now()));
        Set<Integer> booked = new HashSet<>(details.findBookedSeatIds(showtimeId));
        return seats.findByRoom_IdOrderByRowLabelAscColNumberAsc(showtime.getRoom().getId()).stream()
                .map(seat -> new SeatBookingDTO(seat.getId(), seat.getSeatNumber(), seat.getSeatType(),
                        !"ACTIVE".equalsIgnoreCase(seat.getStatus()) ? "INACTIVE" :
                        booked.contains(seat.getId()) ? "BOOKED" :
                        occupied.contains(seat.getId()) ? "HELD" : "AVAILABLE"))
                .toList();
    }

    @Transactional
    public Booking createPendingBooking(Integer showtimeId, List<Integer> seatIds, Users user) {
        if (seatIds == null || seatIds.isEmpty() || seatIds.size() > 8 ||
                new HashSet<>(seatIds).size() != seatIds.size()) {
            throw new IllegalArgumentException("Vui lòng chọn từ 1 đến 8 ghế khác nhau");
        }
        // Lock first, then inspect occupancy and write booking in the SAME transaction.
        Showtime showtime = showtimes.lockById(showtimeId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy suất chiếu"));
        if (!showtime.getStartTime().isAfter(LocalDateTime.now()))
            throw new IllegalArgumentException("Suất chiếu đã bắt đầu");
        if (!"AVAILABLE".equalsIgnoreCase(showtime.getStatus()))
            throw new IllegalArgumentException("Suất chiếu không khả dụng");
        List<Seat> selected = seats.findAllById(seatIds);
        if (selected.size() != seatIds.size() || selected.stream().anyMatch(s ->
                !s.getRoom().getId().equals(showtime.getRoom().getId()) ||
                !"ACTIVE".equalsIgnoreCase(s.getStatus())))
            throw new IllegalArgumentException("Ghế không hợp lệ hoặc không thuộc phòng chiếu");
        Set<Integer> occupied = new HashSet<>(details.findOccupiedSeatIds(showtimeId, LocalDateTime.now()));
        if (seatIds.stream().anyMatch(occupied::contains))
            throw new SeatAlreadyBookedException("Ghế vừa có người đặt, vui lòng chọn ghế khác");
        validateSeatRules(showtime.getRoom().getId(), selected, occupied);
        String token = UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
        Booking booking = new Booking();
        booking.setUser(user);
        booking.setShowtime(showtime);
        booking.setBookingCode("CN" + java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.BASIC_ISO_DATE) + token);
        booking.setBookingTime(LocalDateTime.now());
        booking.setExpiresAt(LocalDateTime.now().plusMinutes(10));
        booking.setStatus("PENDING");
        booking.setTotalAmount(showtime.getTicketPrice().multiply(BigDecimal.valueOf(selected.size())));
        booking = bookings.saveAndFlush(booking);
        int i = 0;
        for (Seat seat : selected) {
            BookingDetail detail = new BookingDetail();
            detail.setBooking(booking); detail.setSeat(seat);
            detail.setPrice(showtime.getTicketPrice());
            detail.setTicketCode("TK" + token + String.format("%02d", ++i));
            details.save(detail);
        }
        return booking;
    }

    // ======================= QUY TẮC CHỌN GHẾ =======================

    /**
     * Quy tắc chọn ghế như rạp thật (chạy phía server, trong transaction đã khóa suất chiếu):
     * 1. Ghế đôi (COUPLE) phải chọn theo cặp: (cột 1-2), (cột 3-4)... của cùng một hàng.
     * 2. Không để lại đúng 1 ghế trống kẹp giữa ghế mới chọn và tường / ghế đã đặt / ghế hỏng (ghế lẻ - orphan seat).
     */
    private void validateSeatRules(Integer roomId, List<Seat> selected, Set<Integer> occupied) {
        Set<Integer> selectedIds = selected.stream().map(Seat::getId).collect(Collectors.toSet());
        Map<String, TreeMap<Integer, Seat>> rows = new LinkedHashMap<>();
        for (Seat seat : seats.findByRoom_IdOrderByRowLabelAscColNumberAsc(roomId)) {
            rows.computeIfAbsent(seat.getRowLabel(), k -> new TreeMap<>()).put(seat.getColNumber(), seat);
        }

        // Quy tắc 1: ghế đôi phải đi theo cặp
        for (Seat seat : selected) {
            if (!"COUPLE".equalsIgnoreCase(seat.getSeatType())) continue;
            int partnerCol = (seat.getColNumber() % 2 == 1) ? seat.getColNumber() + 1 : seat.getColNumber() - 1;
            Seat partner = rows.get(seat.getRowLabel()).get(partnerCol);
            if (partner != null && "COUPLE".equalsIgnoreCase(partner.getSeatType())
                    && !selectedIds.contains(partner.getId())) {
                throw new IllegalArgumentException("Ghế đôi phải chọn theo cặp: vui lòng chọn cả ghế "
                        + seat.getSeatNumber() + " và ghế " + partner.getSeatNumber());
            }
        }

        // Quy tắc 2: không chừa ghế lẻ
        for (TreeMap<Integer, Seat> row : rows.values()) {
            int minCol = row.firstKey(), maxCol = row.lastKey();
            for (int col = minCol; col <= maxCol; col++) {
                Seat seat = row.get(col);
                if (!isFree(seat, selectedIds, occupied)) continue;
                // ghế trống nằm một mình: hai bên đều là tường / ghế đã đặt / ghế hỏng / ghế đang chọn
                boolean leftBlocked = !isFree(row.get(col - 1), selectedIds, occupied);
                boolean rightBlocked = !isFree(row.get(col + 1), selectedIds, occupied);
                if (!leftBlocked || !rightBlocked) continue;
                // chỉ báo lỗi khi chính lượt chọn này tạo ra ghế lẻ (có ghế đang chọn ngay sát bên)
                boolean createdByThisBooking = isSelected(row.get(col - 1), selectedIds)
                        || isSelected(row.get(col + 1), selectedIds);
                if (createdByThisBooking) {
                    throw new IllegalArgumentException("Không được để trống đúng 1 ghế lẻ (ghế "
                            + seat.getSeatNumber() + ") giữa các ghế đã chọn/đã đặt hoặc sát tường. "
                            + "Vui lòng chọn lại để không chừa ghế lẻ.");
                }
            }
        }
    }

    /** Ghế còn trống sau khi tính cả lượt chọn hiện tại: tồn tại, đang ACTIVE, chưa bị giữ/đặt, chưa được chọn. */
    private boolean isFree(Seat seat, Set<Integer> selectedIds, Set<Integer> occupied) {
        return seat != null && "ACTIVE".equalsIgnoreCase(seat.getStatus())
                && !occupied.contains(seat.getId()) && !selectedIds.contains(seat.getId());
    }

    private boolean isSelected(Seat seat, Set<Integer> selectedIds) {
        return seat != null && selectedIds.contains(seat.getId());
    }

    @Transactional(readOnly = true)
    public Booking getOwnedBooking(Integer bookingId, Integer userId) {
        Booking booking = bookings.findById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn"));
        if (!booking.getUser().getId().equals(userId))
            throw new org.springframework.security.access.AccessDeniedException("Không có quyền xem đơn này");
        return booking;
    }

    @Transactional(readOnly = true)
    public List<String> getBookingSeatNumbers(Integer bookingId) {
        return details.findByBooking_Id(bookingId).stream()
                .map(d -> d.getSeat().getSeatNumber()).toList();
    }

    @Transactional(readOnly = true)
    public Page<Booking> getHistory(Integer userId, String status) {
        var page = PageRequest.of(0, 100);
        if (status == null || status.isBlank() || "ALL".equalsIgnoreCase(status))
            return bookings.findByUser_IdOrderByBookingTimeDesc(userId, page);
        return bookings.findByUser_IdAndStatusOrderByBookingTimeDesc(userId, status.toUpperCase(), page);
    }

    /** Cancel a pending reservation without payment. The showtime lock serializes this
     * operation with other seat reservations for the same showtime. */
    @Transactional
    public void cancelPending(Integer bookingId, Integer userId) {
        Booking current = getOwnedBooking(bookingId, userId);
        showtimes.lockById(current.getShowtime().getId())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy suất chiếu"));
        Booking booking = getOwnedBooking(bookingId, userId);
        if (!"PENDING".equals(booking.getStatus()))
            throw new IllegalArgumentException("Chỉ có thể hủy giữ ghế đang chờ thanh toán");
        booking.setStatus("CANCELLED");
        bookings.save(booking);
    }

    /** Cancel a confirmed booking and refund its successful payment atomically. */
    @Transactional
    public void cancel(Integer bookingId, Integer userId) {
        Booking current = getOwnedBooking(bookingId, userId);
        showtimes.lockById(current.getShowtime().getId())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy suất chiếu"));
        Booking booking = getOwnedBooking(bookingId, userId);
        if (!"CONFIRMED".equals(booking.getStatus()))
            throw new IllegalArgumentException("Chỉ có thể hủy vé đã xác nhận");
        if (LocalDateTime.now().plusHours(2).isAfter(booking.getShowtime().getStartTime()))
            throw new IllegalArgumentException("Chỉ được hủy trước giờ chiếu ít nhất 2 giờ");
        boolean anyCheckedIn = details.findByBooking_Id(bookingId).stream()
                .anyMatch(d -> d.getCheckedInAt() != null);
        if (anyCheckedIn) {
            throw new IllegalArgumentException("Không thể hủy đơn vì đã có vé được soát vào rạp");
        }
        // Both operations run in this transaction: if refund fails, cancellation rolls back.
        payments.refund(bookingId);
        booking.setStatus("CANCELLED");
        bookings.save(booking);
    }

    @Transactional
    public int expirePendingBookings() {
        List<Booking> expired = bookings.findByStatusAndExpiresAtBefore("PENDING", LocalDateTime.now());
        for (Booking booking : expired) booking.setStatus("EXPIRED");
        bookings.saveAll(expired);
        return expired.size();
    }
}

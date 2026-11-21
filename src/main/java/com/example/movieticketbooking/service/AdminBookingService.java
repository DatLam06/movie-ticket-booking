package com.example.movieticketbooking.service;

import com.example.movieticketbooking.entity.Booking;
import com.example.movieticketbooking.repository.AdminBookingRepository;
import com.example.movieticketbooking.repository.BookingRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
public class AdminBookingService {

    @Autowired
    private AdminBookingRepository adminBookingRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private PaymentService paymentService;

    // DTO Record Java 17 gọn nhẹ, tránh lỗi Lazy Loading ở Thymeleaf
    public record BookingRow(
            Integer id,
            String bookingCode,
            String customerName,
            String movieTitle,
            Double totalAmount,
            String status,
            LocalDateTime bookingTime
    ) {}

    public record BookingHeader(
            Integer id,
            String bookingCode,
            String customerName,
            String movieTitle,
            LocalDateTime showtimeStart,
            String cinemaName,
            String roomName,
            Double totalAmount,
            String status
    ) {}

    public record TicketRow(
            String seatNumber,
            String seatType,
            Double price,
            String ticketCode,
            LocalDateTime checkedInAt
    ) {}

    public record PaymentRow(
            LocalDateTime paymentTime,
            String paymentMethod,
            Double amount,
            String status,
            String transactionCode
    ) {}

    private static final Map<String, String> SORT_COLUMN_MAP = Map.of(
            "code", "booking_code",
            "customer", "full_name",
            "movie", "title",
            "amount", "total_amount",
            "status", "status",
            "time", "booking_time"
    );

    public Page<BookingRow> searchBookings(String keyword, String status, int page, String sortBy, String sortDir) {
        String column = SORT_COLUMN_MAP.getOrDefault(sortBy, "booking_time");
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        Pageable pageable = PageRequest.of(page, 10, Sort.by(direction, column));

        return adminBookingRepository.searchAdminBookings(keyword.trim(), status.trim(), pageable)
                .map(r -> new BookingRow(
                        ((Number) r[0]).intValue(),
                        str(r[1]),
                        str(r[2]),
                        str(r[3]),
                        toDouble(r[4]),
                        str(r[5]),
                        toLocalDateTime(r[6])
                ));
    }

    public BookingHeader getBookingHeader(Integer bookingId) {
        List<Object[]> rows = adminBookingRepository.findBookingHeader(bookingId);
        if (rows.isEmpty()) {
            throw new IllegalArgumentException("Không tìm thấy đơn đặt vé #" + bookingId);
        }
        Object[] r = rows.get(0);
        return new BookingHeader(
                ((Number) r[0]).intValue(),
                str(r[1]),
                str(r[2]),
                str(r[3]),
                toLocalDateTime(r[4]),
                str(r[5]),
                str(r[6]),
                toDouble(r[7]),
                str(r[8])
        );
    }

    public List<TicketRow> getBookingTickets(Integer bookingId) {
        return adminBookingRepository.findBookingTickets(bookingId).stream()
                .map(r -> new TicketRow(
                        str(r[0]),
                        str(r[1]),
                        toDouble(r[2]),
                        str(r[3]),
                        toLocalDateTime(r[4])
                ))
                .toList();
    }

    public List<PaymentRow> getBookingPayments(Integer bookingId) {
        return adminBookingRepository.findBookingPayments(bookingId).stream()
                .map(r -> new PaymentRow(
                        toLocalDateTime(r[0]),
                        str(r[1]),
                        toDouble(r[2]),
                        str(r[3]),
                        str(r[4])
                ))
                .toList();
    }

    private String str(Object obj) {
        return obj == null ? "" : obj.toString();
    }

    private Double toDouble(Object obj) {
        return obj == null ? 0.0 : ((Number) obj).doubleValue();
    }

    private LocalDateTime toLocalDateTime(Object obj) {
        if (obj == null) return null;
        if (obj instanceof LocalDateTime ldt) return ldt;
        if (obj instanceof Timestamp ts) return ts.toLocalDateTime();
        return null;
    }

    @Transactional
    public void cancelByAdmin(Integer bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn đặt vé #" + bookingId));

        if ("CONFIRMED".equalsIgnoreCase(booking.getStatus())) {
            // Hoàn tiền giao dịch SUCCESS -> REFUNDED trước khi hủy đơn
            paymentService.refund(bookingId);
            booking.setStatus("CANCELLED");
            bookingRepository.save(booking);
        } else if ("PENDING".equalsIgnoreCase(booking.getStatus())) {
            // Đơn chưa thanh toán chỉ cần chuyển sang CANCELLED để nhả ghế
            booking.setStatus("CANCELLED");
            bookingRepository.save(booking);
        } else {
            throw new IllegalArgumentException("Chỉ có thể hủy đơn đang chờ thanh toán hoặc đã thanh toán.");
        }
    }
}
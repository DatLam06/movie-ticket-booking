package com.example.movieticketbooking.service;

import com.example.movieticketbooking.entity.Booking;
import com.example.movieticketbooking.entity.BookingCombo;
import com.example.movieticketbooking.entity.BookingDetail;
import com.example.movieticketbooking.entity.Combo;
import com.example.movieticketbooking.repository.BookingComboRepository;
import com.example.movieticketbooking.repository.BookingDetailRepository;
import com.example.movieticketbooking.repository.BookingRepository;
import com.example.movieticketbooking.repository.ComboRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ComboBookingService {

    private final ComboRepository comboRepository;
    private final BookingComboRepository bookingComboRepository;
    private final BookingRepository bookingRepository;
    private final BookingDetailRepository bookingDetailRepository;

    public ComboBookingService(ComboRepository comboRepository,
                               BookingComboRepository bookingComboRepository,
                               BookingRepository bookingRepository,
                               BookingDetailRepository bookingDetailRepository) {
        this.comboRepository = comboRepository;
        this.bookingComboRepository = bookingComboRepository;
        this.bookingRepository = bookingRepository;
        this.bookingDetailRepository = bookingDetailRepository;
    }

    @Transactional(readOnly = true)
    public List<Combo> getActiveCombos() {
        return comboRepository.findByStatusOrderByPriceAsc("ACTIVE");
    }

    @Transactional(readOnly = true)
    public List<BookingCombo> getBookingCombos(Integer bookingId) {
        return bookingComboRepository.findByBooking_Id(bookingId);
    }

    @Transactional(readOnly = true)
    public Map<Integer, Integer> getSelectedQuantityMap(Integer bookingId) {
        Map<Integer, Integer> map = new HashMap<>();
        for (BookingCombo bc : bookingComboRepository.findByBooking_Id(bookingId)) {
            map.put(bc.getCombo().getId(), bc.getQuantity());
        }
        return map;
    }

    @Transactional(readOnly = true)
    public BigDecimal getTicketSubtotal(Integer bookingId) {
        return bookingDetailRepository.findByBooking_Id(bookingId).stream()
                .map(BookingDetail::getPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Transactional(readOnly = true)
    public BigDecimal getComboSubtotal(Integer bookingId) {
        return bookingComboRepository.findByBooking_Id(bookingId).stream()
                .map(BookingCombo::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Transactional
    public void saveCombosForBooking(Integer bookingId, Integer userId, Map<Integer, Integer> quantities) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn đặt vé"));

        if (!booking.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("Bạn không có quyền thao tác trên đơn này");
        }
        if (!"PENDING".equalsIgnoreCase(booking.getStatus())) {
            throw new IllegalArgumentException("Chỉ có thể thêm bắp nước cho đơn đang chờ thanh toán");
        }
        if (booking.getExpiresAt() != null && !LocalDateTime.now().isBefore(booking.getExpiresAt())) {
            throw new IllegalArgumentException("Đơn giữ ghế đã hết hạn, vui lòng đặt lại");
        }

        // Xóa lựa chọn cũ (nếu khách quay lại chỉnh sửa) và đẩy xuống DB trước khi ghi mới
        bookingComboRepository.deleteByBookingId(bookingId);
        bookingComboRepository.flush();

        BigDecimal comboTotal = BigDecimal.ZERO;
        if (quantities != null && !quantities.isEmpty()) {
            List<Combo> activeCombos = comboRepository.findByStatusOrderByPriceAsc("ACTIVE");
            for (Combo combo : activeCombos) {
                int qty = quantities.getOrDefault(combo.getId(), 0);
                if (qty < 0 || qty > 10) {
                    throw new IllegalArgumentException("Số lượng mỗi combo chỉ từ 0 đến 10");
                }
                if (qty > 0) {
                    BigDecimal subtotal = combo.getPrice().multiply(BigDecimal.valueOf(qty));
                    BookingCombo bc = new BookingCombo();
                    bc.setBooking(booking);
                    bc.setCombo(combo);
                    bc.setQuantity(qty);
                    bc.setUnitPrice(combo.getPrice());
                    bc.setSubtotal(subtotal);
                    bookingComboRepository.save(bc);
                    comboTotal = comboTotal.add(subtotal);
                }
            }
        }

        // Cập nhật lại tổng tiền Booking = tiền vé + tiền bắp nước
        BigDecimal ticketTotal = getTicketSubtotal(bookingId);
        booking.setTotalAmount(ticketTotal.add(comboTotal));
        bookingRepository.save(booking);
    }
}
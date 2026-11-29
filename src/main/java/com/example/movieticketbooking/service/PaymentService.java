package com.example.movieticketbooking.service;

import com.example.movieticketbooking.dto.PaymentRequestDTO;
import com.example.movieticketbooking.entity.Booking;
import com.example.movieticketbooking.entity.Payment;
import com.example.movieticketbooking.repository.BookingRepository;
import com.example.movieticketbooking.repository.PaymentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.example.movieticketbooking.entity.PaymentStatus;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class PaymentService {

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Transactional
    public boolean processPayment(Integer bookingId, PaymentRequestDTO dto) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn hàng."));


        if (booking.getExpiresAt() != null && LocalDateTime.now().isAfter(booking.getExpiresAt())) {
            booking.setStatus("EXPIRED");
            bookingRepository.save(booking);
            throw new IllegalStateException("Đơn đặt vé đã hết hạn thanh toán.");
        }


        boolean isSuccess = dto.getCardNumber() == null || !dto.getCardNumber().replaceAll("\\s+", "").endsWith("0000");

        Payment payment = new Payment();
        payment.setBooking(booking);
        payment.setAmount(booking.getTotalAmount());
        payment.setPaymentMethod(dto.getPaymentMethod() != null ? dto.getPaymentMethod() : "CARD");
        payment.setTransactionCode("TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        payment.setPaymentTime(LocalDateTime.now());


        if (isSuccess) {
            payment.setStatus("SUCCESS");
            paymentRepository.save(payment);


            booking.setStatus("CONFIRMED");
            bookingRepository.save(booking);
            return true;
        } else {
            payment.setStatus("FAILED");
            paymentRepository.save(payment);
            return false;
        }
    }


    @Transactional
    public void refund(Integer bookingId) {

        Payment payment = paymentRepository.findByBooking_IdAndStatus(bookingId, "SUCCESS")
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy giao dịch hợp lệ để hoàn tiền."));


        payment.setStatus("REFUNDED");
        paymentRepository.save(payment);
    }


    @Transactional(readOnly = true)
    public Booking getBookingWithDetails(Integer bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Đơn hàng không tồn tại."));


        if (booking.getBookingDetails() != null) {
            booking.getBookingDetails().size();
            for (var detail : booking.getBookingDetails()) {
                if (detail.getSeat() != null) {
                    detail.getSeat().getSeatNumber();
                }
            }
        }
        if (booking.getShowtime() != null) {
            if (booking.getShowtime().getMovie() != null) {
                booking.getShowtime().getMovie().getTitle();
            }
            if (booking.getShowtime().getRoom() != null) {
                booking.getShowtime().getRoom().getRoomName();
                if (booking.getShowtime().getRoom().getCinema() != null) {
                    booking.getShowtime().getRoom().getCinema().getCinemaName();
                }
            }
        }

        if (booking.getUser() != null) {
            booking.getUser().getFullName();
            booking.getUser().getEmail();
        }

        return booking;
    }


    @Transactional(readOnly = true)
    public Payment getSuccessfulPayment(Integer bookingId) {
        return paymentRepository.findByBooking_IdAndStatus(bookingId, "SUCCESS")
                .orElseThrow(() -> new IllegalStateException("Đơn hàng chưa thanh toán thành công nên không thể xuất hóa đơn."));
    }

}
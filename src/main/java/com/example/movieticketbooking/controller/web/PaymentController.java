package com.example.movieticketbooking.controller.web;

import com.example.movieticketbooking.dto.PaymentRequestDTO;
import com.example.movieticketbooking.entity.Booking;
import com.example.movieticketbooking.entity.BookingStatus;
import com.example.movieticketbooking.repository.BookingRepository;
import com.example.movieticketbooking.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;

@Controller
@RequestMapping("/booking")
public class PaymentController {

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private BookingRepository bookingRepository;

    @GetMapping("/payment/{bookingId}")
    public String showPaymentPage(@PathVariable Integer bookingId, Model model) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Đơn hàng không tồn tại."));


        if (booking.getExpiresAt() != null && LocalDateTime.now().isAfter(booking.getExpiresAt())) {
            booking.setStatus("EXPIRED");
            bookingRepository.save(booking);
            model.addAttribute("errorMessage", "Đơn đặt vé đã hết hạn thanh toán.");
            return "customer/booking/expired";
        }


        if ("CONFIRMED".equals(booking.getStatus())) {
            return "redirect:/booking/ticket/" + bookingId;
        }

        model.addAttribute("booking", booking);
        model.addAttribute("paymentRequestDTO", new PaymentRequestDTO());
        return "customer/booking/payment";
    }

    @PostMapping("/payment/{bookingId}")
    public String handlePayment(@PathVariable Integer bookingId,
                                @Valid @ModelAttribute("paymentRequestDTO") PaymentRequestDTO dto,
                                BindingResult bindingResult,
                                Model model,
                                RedirectAttributes redirectAttributes) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Đơn hàng không tồn tại."));

        if (bindingResult.hasErrors()) {
            model.addAttribute("booking", booking);
            return "customer/booking/payment";
        }

        try {
            boolean success = paymentService.processPayment(bookingId, dto);
            if (success) {
                redirectAttributes.addFlashAttribute("successMessage", "Thanh toán thành công!");
                return "redirect:/booking/ticket/" + bookingId;
            } else {
                model.addAttribute("booking", booking);
                model.addAttribute("errorMessage", "Thanh toán thất bại. Số thẻ kết thúc bằng 0000 bị từ chối hoặc thông tin không hợp lệ.");
                return "customer/booking/payment";
            }
        } catch (IllegalStateException e) {
            model.addAttribute("errorMessage", e.getMessage());
            return "customer/booking/expired";
        }
    }

    @GetMapping("/ticket/{bookingId}")
    public String showTicketPage(@PathVariable Integer bookingId, Model model) {

        Booking booking = paymentService.getBookingWithDetails(bookingId);

        model.addAttribute("booking", booking);
        return "customer/booking/ticket";
    }
}
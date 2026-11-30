package com.example.movieticketbooking.controller.web;

import com.example.movieticketbooking.entity.Booking;
import com.example.movieticketbooking.entity.BookingCombo;
import com.example.movieticketbooking.entity.Payment;
import com.example.movieticketbooking.entity.Users;
import com.example.movieticketbooking.repository.BookingComboRepository;
import com.example.movieticketbooking.repository.UsersRepository;
import com.example.movieticketbooking.service.PaymentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

@Controller
public class InvoiceController {

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private UsersRepository usersRepository;

    @Autowired
    private BookingComboRepository bookingComboRepository;

    @GetMapping("/booking/{id}/invoice")
    public String viewInvoice(@PathVariable("id") Integer bookingId,
                              Authentication authentication,
                              Model model) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/auth/login";
        }

        Users currentUser = usersRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new AccessDeniedException("Không tìm thấy tài khoản."));

        Booking booking = paymentService.getBookingWithDetails(bookingId);
        if (!"CONFIRMED".equals(booking.getStatus())) {
            throw new IllegalStateException("Chỉ có thể in hóa đơn cho đơn đặt vé đã xác nhận thanh toán.");
        }

        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().contains("ADMIN"));
        boolean isOwner = booking.getUser() != null && booking.getUser().getId().equals(currentUser.getId());
        if (!isAdmin && !isOwner) {
            throw new AccessDeniedException("Bạn không có quyền truy cập hóa đơn này.");
        }

        Payment payment = paymentService.getSuccessfulPayment(bookingId);
        List<BookingCombo> bookingCombos = bookingComboRepository.findByBooking_Id(bookingId);

        model.addAttribute("booking", booking);
        model.addAttribute("payment", payment);
        model.addAttribute("bookingCombos", bookingCombos);
        return "customer/booking/invoice";
    }
}
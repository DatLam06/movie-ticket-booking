package com.example.movieticketbooking.controller.web;

import com.example.movieticketbooking.entity.Booking;
import com.example.movieticketbooking.entity.Users;
import com.example.movieticketbooking.repository.UsersRepository;
import com.example.movieticketbooking.service.BookingService;
import com.example.movieticketbooking.service.ComboBookingService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Controller
@RequestMapping("/booking/combos")
public class BookingComboController {

    private final BookingService bookingService;
    private final ComboBookingService comboBookingService;
    private final UsersRepository usersRepository;

    public BookingComboController(BookingService bookingService,
                                  ComboBookingService comboBookingService,
                                  UsersRepository usersRepository) {
        this.bookingService = bookingService;
        this.comboBookingService = comboBookingService;
        this.usersRepository = usersRepository;
    }

    private Users currentUser(Authentication authentication) {
        if (authentication == null) {
            throw new AccessDeniedException("Cần đăng nhập");
        }
        return usersRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new AccessDeniedException("Không tìm thấy tài khoản"));
    }

    @GetMapping("/{bookingId}")
    public String showComboPage(@PathVariable Integer bookingId,
                                Authentication auth,
                                Model model,
                                RedirectAttributes flash) {
        Users user = currentUser(auth);
        Booking booking = bookingService.getOwnedBooking(bookingId, user.getId());

        if (!"PENDING".equalsIgnoreCase(booking.getStatus())
                || (booking.getExpiresAt() != null && !LocalDateTime.now().isBefore(booking.getExpiresAt()))) {
            flash.addFlashAttribute("errorMessage", "Đơn đặt vé không ở trạng thái chờ thanh toán hoặc đã hết hạn.");
            return "redirect:/booking/confirm/" + bookingId;
        }

        long remainingSeconds = booking.getExpiresAt() != null
                ? Math.max(0, Duration.between(LocalDateTime.now(), booking.getExpiresAt()).getSeconds())
                : 0;

        model.addAttribute("booking", booking);
        model.addAttribute("bookingSeats", bookingService.getBookingSeatNumbers(bookingId));
        model.addAttribute("ticketSubtotal", comboBookingService.getTicketSubtotal(bookingId));
        model.addAttribute("combos", comboBookingService.getActiveCombos());
        model.addAttribute("selectedQuantities", comboBookingService.getSelectedQuantityMap(bookingId));
        model.addAttribute("remainingSeconds", remainingSeconds);

        return "customer/booking/combos";
    }

    @PostMapping("/{bookingId}")
    public String saveCombos(@PathVariable Integer bookingId,
                             @RequestParam Map<String, String> allParams,
                             Authentication auth,
                             RedirectAttributes flash) {
        Users user = currentUser(auth);
        Map<Integer, Integer> quantities = new HashMap<>();

        // Đọc các input có name="qty_<comboId>"
        for (Map.Entry<String, String> entry : allParams.entrySet()) {
            if (entry.getKey().startsWith("qty_")) {
                try {
                    Integer comboId = Integer.valueOf(entry.getKey().substring(4));
                    int qty = Integer.parseInt(entry.getValue());
                    if (qty > 0) {
                        quantities.put(comboId, qty);
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        }

        try {
            comboBookingService.saveCombosForBooking(bookingId, user.getId(), quantities);
            return "redirect:/booking/confirm/" + bookingId;
        } catch (IllegalArgumentException ex) {
            flash.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/booking/confirm/" + bookingId;
        }
    }
}
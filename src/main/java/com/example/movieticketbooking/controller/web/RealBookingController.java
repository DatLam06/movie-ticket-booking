package com.example.movieticketbooking.controller.web;

import com.example.movieticketbooking.entity.Booking;
import com.example.movieticketbooking.entity.Users;
import com.example.movieticketbooking.repository.UsersRepository;
import com.example.movieticketbooking.repository.ShowtimeLockRepository;
import java.time.LocalDateTime;
import com.example.movieticketbooking.service.BookingService;
import com.example.movieticketbooking.service.ComboBookingService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.List;
import java.util.Map;

@Controller
public class RealBookingController {
    private final BookingService service;
    private final UsersRepository users;
    private final ShowtimeLockRepository showtimes;
    private final ComboBookingService comboService;

    public RealBookingController(BookingService service, UsersRepository users, ShowtimeLockRepository showtimes, ComboBookingService comboService) {
        this.service = service; this.users = users; this.showtimes = showtimes; this.comboService = comboService;
    }
    private Users currentUser(Authentication authentication) {
        if (authentication == null) throw new org.springframework.security.access.AccessDeniedException("Cần đăng nhập");
        return users.findByEmail(authentication.getName())
                .orElseThrow(() -> new org.springframework.security.access.AccessDeniedException("Không tìm thấy tài khoản"));
    }
    // /booking/showtimes đã chuyển sang CinemaController (TV3: chọn suất chiếu theo ngày, rạp, thành phố).

    @GetMapping("/booking/seats/{showtimeId}")
    public String seatMap(@PathVariable Integer showtimeId, Model model) {
        var showtime = showtimes.findById(showtimeId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy suất chiếu"));
        if (!"AVAILABLE".equalsIgnoreCase(showtime.getStatus()) || !showtime.getStartTime().isAfter(LocalDateTime.now()))
            throw new IllegalArgumentException("Suất chiếu không còn khả dụng");
        model.addAttribute("showtimeId", showtimeId);
        model.addAttribute("showtime", showtime);
        model.addAttribute("seats", service.getSeatMap(showtimeId));
        return "customer/booking/real_seats";
    }
    @PostMapping("/booking/hold")
    public String hold(@RequestParam Integer showtimeId, @RequestParam(required = false) List<Integer> seatIds,
                       Authentication authentication, RedirectAttributes flash) {
        try {
            Users user = currentUser(authentication);
            Booking booking = service.createPendingBooking(showtimeId, seatIds, user);
            return "redirect:/booking/combos/" + booking.getId();
        } catch (IllegalArgumentException | com.example.movieticketbooking.exception.SeatAlreadyBookedException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
            return "redirect:/booking/seats/" + showtimeId;
        }
    }
    @GetMapping("/booking/confirm/{bookingId}")
    public String confirm(@PathVariable Integer bookingId, Authentication auth, Model model) {
        Booking booking = service.getOwnedBooking(bookingId, currentUser(auth).getId());
        model.addAttribute("booking", booking);
        addDetailDisplay(model, booking);
        model.addAttribute("bookingSeats", service.getBookingSeatNumbers(bookingId));
        model.addAttribute("bookingCombos", comboService.getBookingCombos(booking.getId()));
        model.addAttribute("ticketSubtotal", comboService.getTicketSubtotal(booking.getId()));
        model.addAttribute("comboSubtotal", comboService.getComboSubtotal(booking.getId()));
        return "customer/booking/real_confirm";
    }
    @GetMapping("/customer/booking-history")
    public String history(@RequestParam(defaultValue = "ALL") String tab, Authentication auth, Model model) {
        model.addAttribute("bookings", service.getHistory(currentUser(auth).getId(), tab));
        model.addAttribute("tab", tab);
        model.addAttribute("tabs", List.of("ALL", "PENDING", "CONFIRMED", "CANCELLED", "EXPIRED"));
        model.addAttribute("tabLabels", Map.of(
                "ALL", "Tất cả", "PENDING", "Chờ thanh toán",
                "CONFIRMED", "Đã xác nhận", "CANCELLED", "Đã hủy",
                "EXPIRED", "Hết hạn"));
        return "customer/booking/history";
    }
    @GetMapping("/customer/booking/{id}")
    public String detail(@PathVariable Integer id, Authentication auth, Model model) {
        Booking booking = service.getOwnedBooking(id, currentUser(auth).getId());
        model.addAttribute("booking", booking);
        addDetailDisplay(model, booking);
        model.addAttribute("bookingSeats", service.getBookingSeatNumbers(id));
        model.addAttribute("bookingCombos", comboService.getBookingCombos(booking.getId()));
        model.addAttribute("ticketSubtotal", comboService.getTicketSubtotal(booking.getId()));
        model.addAttribute("comboSubtotal", comboService.getComboSubtotal(booking.getId()));
        return "customer/booking/real_confirm";
    }
    private void addDetailDisplay(Model model, Booking booking) {
        model.addAttribute("canCancelConfirmed", "CONFIRMED".equals(booking.getStatus())
                && !LocalDateTime.now().plusHours(2).isAfter(booking.getShowtime().getStartTime()));
        model.addAttribute("canPayPending", "PENDING".equals(booking.getStatus())
                && booking.getExpiresAt() != null && LocalDateTime.now().isBefore(booking.getExpiresAt()));
        model.addAttribute("statusLabels", Map.of(
                "PENDING", "Chờ thanh toán", "CONFIRMED", "Đã xác nhận",
                "CANCELLED", "Đã hủy", "EXPIRED", "Hết hạn"));
    }

    @PostMapping("/customer/booking/{id}/cancel-pending")
    public String cancelPending(@PathVariable Integer id, Authentication auth, RedirectAttributes flash) {
        try { service.cancelPending(id, currentUser(auth).getId()); flash.addFlashAttribute("successMessage", "Đã hủy giữ ghế"); }
        catch (IllegalArgumentException ex) { flash.addFlashAttribute("errorMessage", ex.getMessage()); }
        return "redirect:/customer/booking/" + id;
    }

    @PostMapping("/customer/booking/{id}/cancel")
    public String cancel(@PathVariable Integer id, Authentication auth, RedirectAttributes flash) {
        try { service.cancel(id, currentUser(auth).getId()); flash.addFlashAttribute("successMessage", "Đã hủy vé và hoàn tiền"); }
        catch (IllegalArgumentException | UnsupportedOperationException ex) { flash.addFlashAttribute("errorMessage", ex.getMessage()); }
        return "redirect:/customer/booking/" + id;
    }
}

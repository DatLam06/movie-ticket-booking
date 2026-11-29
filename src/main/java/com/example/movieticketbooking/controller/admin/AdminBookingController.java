package com.example.movieticketbooking.controller.admin;

import com.example.movieticketbooking.service.AdminBookingService;
import com.example.movieticketbooking.service.BookingService;
import com.example.movieticketbooking.service.ComboBookingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/booking")
public class AdminBookingController {

    @Autowired
    private AdminBookingService adminBookingService;

    // Gọi sang BookingService.cancel(id) của TV4 mà không cần sửa code của TV4
    @Autowired
    private BookingService bookingService;

    @Autowired
    private ComboBookingService comboBookingService;

    @ModelAttribute("activeMenu")
    public String activeMenu() {
        return "bookings";
    }

    @GetMapping("/list")
    public String listBookings(
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "") String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "time") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir,
            Model model) {

        Page<AdminBookingService.BookingRow> bookingPage =
                adminBookingService.searchBookings(q, status, page, sortBy, sortDir);

        long totalElements = bookingPage.getTotalElements();
        long fromIndex = totalElements == 0 ? 0 : (long) page * bookingPage.getSize() + 1;
        long toIndex = Math.min((long) (page + 1) * bookingPage.getSize(), totalElements);

        model.addAttribute("bookings", bookingPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", bookingPage.getTotalPages());
        model.addAttribute("totalElements", totalElements);
        model.addAttribute("fromIndex", fromIndex);
        model.addAttribute("toIndex", toIndex);
        model.addAttribute("keyword", q);
        model.addAttribute("statusFilter", status);
        model.addAttribute("sortBy", sortBy);
        model.addAttribute("sortDir", sortDir);

        return "admin/booking/list";
    }

    @GetMapping("/{id}")
    public String bookingDetail(@PathVariable Integer id, Model model, RedirectAttributes redirectAttributes) {
        try {
            model.addAttribute("booking", adminBookingService.getBookingHeader(id));
            model.addAttribute("tickets", adminBookingService.getBookingTickets(id));
            model.addAttribute("payments", adminBookingService.getBookingPayments(id));
            // Bổ sung Bắp & Nước + tách tổng tiền
            model.addAttribute("combos", comboBookingService.getBookingCombos(id));
            model.addAttribute("ticketSubtotal", comboBookingService.getTicketSubtotal(id));
            model.addAttribute("comboSubtotal", comboBookingService.getComboSubtotal(id));
            return "admin/booking/detail";
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/admin/booking/list";
        }
    }

    @PostMapping("/{id}/cancel")
    public String cancelBooking(@PathVariable Integer id, RedirectAttributes redirectAttributes) {
        try {
            adminBookingService.cancelByAdmin(id);
            redirectAttributes.addFlashAttribute("successMessage", "Đã hủy đơn đặt vé và hoàn tiền thành công!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Không thể hủy đơn: " + e.getMessage());
        }
        return "redirect:/admin/booking/" + id;
    }
}
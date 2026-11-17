package com.example.movieticketbooking.controller.admin;

import com.example.movieticketbooking.entity.Booking;
import com.example.movieticketbooking.repository.BookingRepository;
import com.example.movieticketbooking.service.BookingService; // Của TV4[cite: 59]
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/booking")
public class AdminBookingController {

    @Autowired
    private BookingService bookingService;

    @Autowired
    private BookingRepository bookingRepository;

    @ModelAttribute("activeMenu")
    public String activeMenu() { return "bookings"; }

    @GetMapping("/list")
    public String listBookings(
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "") String status,
            @RequestParam(defaultValue = "0") int page,
            Model model) {

        Pageable pageable = PageRequest.of(page, 10, Sort.by(Sort.Direction.DESC, "bookingTime"));
        Page<Booking> bookingPage = bookingRepository.searchAdminBookings(q, status, pageable);

        model.addAttribute("bookings", bookingPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", bookingPage.getTotalPages());
        model.addAttribute("keyword", q);
        model.addAttribute("statusFilter", status);

        return "admin/booking/list";
    }

    @GetMapping("/{id}")
    public String bookingDetail(@PathVariable Integer id, Model model, RedirectAttributes redirectAttributes) {
        try {
            Booking booking = bookingRepository.findById(id).orElseThrow();
            model.addAttribute("booking", booking);
            return "admin/booking/detail";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy đơn đặt vé!");
            return "redirect:/admin/booking/list";
        }
    }

    @PostMapping("/{id}/cancel")
    public String cancelBooking(@PathVariable Integer id, RedirectAttributes redirectAttributes) {
        try {
            bookingService.cancel(id); // Gọi hàm của TV4
            redirectAttributes.addFlashAttribute("successMessage", "Đã hủy đơn đặt vé thành công!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Lỗi hủy đơn: " + e.getMessage());
        }
        return "redirect:/admin/booking/" + id;
    }
}
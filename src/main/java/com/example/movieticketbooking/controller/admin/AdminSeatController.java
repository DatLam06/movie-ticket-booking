package com.example.movieticketbooking.controller.admin;

import com.example.movieticketbooking.entity.Room;
import com.example.movieticketbooking.exception.BusinessRuleException;
import com.example.movieticketbooking.service.RoomService;
import com.example.movieticketbooking.service.SeatService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/seat")
public class AdminSeatController {
    private final SeatService seatService;
    private final RoomService roomService;

    public AdminSeatController(SeatService seatService, RoomService roomService) {
        this.seatService = seatService;
        this.roomService = roomService;
    }

    @ModelAttribute("activeMenu")
    public String activeMenu() {
        return "seats";
    }

    @GetMapping("/list")
    public String list(@RequestParam(required = false) Integer roomId, Model model) {
        model.addAttribute("rooms", roomService.findAllWithCinema());
        if (roomId != null) {
            Room room = roomService.get(roomId);
            model.addAttribute("room", room);
            model.addAttribute("rows", seatService.grid(roomId));
        }
        model.addAttribute("roomId", roomId);
        return "admin/seat/list";
    }

    @PostMapping("/update")
    public String update(@RequestParam Integer seatId, @RequestParam Integer roomId,
                         @RequestParam String seatType, @RequestParam String status,
                         RedirectAttributes flash) {
        try {
            var updated = seatService.update(seatId, seatType, status);
            String names = updated.stream().map(s -> s.getSeatNumber())
                    .collect(java.util.stream.Collectors.joining(" và "));
            flash.addFlashAttribute("successMessage", "Đã cập nhật ghế " + names);
        } catch (BusinessRuleException ex) {
            flash.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/seat/list?roomId=" + roomId;
    }

    @PostMapping("/row-type")
    public String rowType(@RequestParam Integer roomId, @RequestParam String rowLabel,
                          @RequestParam String seatType, RedirectAttributes flash) {
        try {
            int n = seatService.updateRowType(roomId, rowLabel, seatType);
            flash.addFlashAttribute("successMessage", "Đã đổi loại " + n + " ghế ở hàng " + rowLabel);
        } catch (BusinessRuleException ex) {
            flash.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/seat/list?roomId=" + roomId;
    }
}

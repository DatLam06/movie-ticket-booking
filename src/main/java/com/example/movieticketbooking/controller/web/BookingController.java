package com.example.movieticketbooking.controller.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** TV4 Week 1: static preview only; no reservation is saved. */
@Controller
public class BookingController {
    /** Week 1 demo navigation: these pages do not fetch showtimes or create bookings. */
    @GetMapping("/movies/demo/dune-2")
    public String demoMovieDetail() { return "customer/movie_detail"; }

    @GetMapping("/booking/demo/showtimes")
    public String demoShowtimes() { return "customer/booking/showtime"; }

    @GetMapping("/booking/demo/seats")
    public String demoSeats() { return "customer/booking/seat"; }

    @GetMapping("/booking/demo/confirm")
    public String demoConfirm(@RequestParam(value = "seats", required = false) String seats,
                              @RequestParam(value = "price", required = false, defaultValue = "75000") Double price,
                              Model model) {

        int count = (seats != null && !seats.isEmpty()) ? seats.split(",").length : 0;
        double total = count * price;


        model.addAttribute("seats", seats != null ? seats : "Chưa chọn");
        model.addAttribute("seatCount", count);
        model.addAttribute("totalAmount", total);

        return "customer/booking/confirm";
    }


    @GetMapping("/booking/demo/payment")
    public String demoPayment(@RequestParam(value = "seats", required = false) String seats,
                              @RequestParam(value = "total", required = false, defaultValue = "75000") Integer total,
                              Model model) {
        model.addAttribute("seats", seats);
        model.addAttribute("totalAmount", total);
        return "customer/booking/payment";
    }
}

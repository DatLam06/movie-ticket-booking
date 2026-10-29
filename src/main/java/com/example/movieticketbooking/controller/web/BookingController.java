package com.example.movieticketbooking.controller.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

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
    public String demoConfirm() { return "customer/booking/confirm"; }
}

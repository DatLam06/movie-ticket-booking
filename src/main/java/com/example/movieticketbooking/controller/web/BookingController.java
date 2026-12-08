package com.example.movieticketbooking.controller.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class BookingController {
    @GetMapping("/movies/demo/dune-2")
    public String demoMovieDetail() { return "customer/movie_detail"; }

    @GetMapping("/booking/demo/showtimes")
    public String demoShowtimes() { return "customer/booking/showtime"; }

    @GetMapping("/booking/demo/seats")
    public String demoSeats() { return "customer/booking/seat"; }

    @GetMapping("/booking/demo/confirm")
    public String demoConfirm() { return "customer/booking/confirm"; }
}

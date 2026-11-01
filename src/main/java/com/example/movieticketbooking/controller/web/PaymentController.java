package com.example.movieticketbooking.controller.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@Controller
public class PaymentController {


    @GetMapping("/booking/payment/{bookingId}")
    public String showPaymentPage(@PathVariable String bookingId) {
        return "customer/booking/payment";
    }


    @GetMapping("/booking/ticket/{bookingId}")
    public String showTicketPage(@PathVariable String bookingId) {
        return "customer/booking/ticket";
    }
}
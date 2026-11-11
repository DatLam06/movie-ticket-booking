package com.example.movieticketbooking.controller.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    @GetMapping("/")
    public String home() {
        return "customer/home";
    }

    @GetMapping("/403")
    public String accessDeniedPage() {
        return "error/403";
    }
}
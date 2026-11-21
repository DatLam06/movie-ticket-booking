package com.example.movieticketbooking.controller.admin;

import com.example.movieticketbooking.service.StatisticsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AdminDashboardController {

    @Autowired
    private StatisticsService statisticsService;

    @ModelAttribute("activeMenu")
    public String activeMenu() {
        return "dashboard";
    }

    @GetMapping("/admin/dashboard")
    public String dashboard(@RequestParam(defaultValue = "30days") String period, Model model) {
        model.addAttribute("dashboard", statisticsService.getDashboardData(period));
        model.addAttribute("period", period);
        return "admin/dashboard";
    }
}
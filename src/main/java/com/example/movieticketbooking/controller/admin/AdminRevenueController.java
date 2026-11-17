package com.example.movieticketbooking.controller.admin;

import com.example.movieticketbooking.repository.StatisticsRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.stream.Collectors;

@Controller
public class AdminRevenueController {

    @Autowired
    private StatisticsRepository statsRepo;

    @ModelAttribute("activeMenu")
    public String activeMenu() { return "revenue"; }

    @GetMapping("/admin/revenue")
    public String showRevenue(
            @RequestParam(required = false) Integer cinemaId,
            @RequestParam(required = false) Integer movieId,
            Model model) {

        Double totalRevenue = statsRepo.getTotalRevenue(cinemaId, movieId);
        Long totalTickets = statsRepo.getTotalTicketsSold(cinemaId, movieId);

        totalRevenue = (totalRevenue != null) ? totalRevenue : 0.0;
        totalTickets = (totalTickets != null) ? totalTickets : 0L;

        // Tính giá vé trung bình
        Double avgTicketValue = (totalTickets > 0) ? totalRevenue / totalTickets : 0.0;

        List<Object[]> revenueByDate = statsRepo.getRevenueByDate(cinemaId);

        model.addAttribute("totalRevenue", totalRevenue);
        model.addAttribute("totalTickets", totalTickets);
        model.addAttribute("avgTicketValue", avgTicketValue);
        model.addAttribute("moviePerformance", statsRepo.getMoviePerformance());

        // Trích xuất mảng Labels và Data cho Chart.js[cite: 59]
        model.addAttribute("chartLabels", revenueByDate.stream().map(obj -> obj[0].toString()).collect(Collectors.toList()));
        model.addAttribute("chartData", revenueByDate.stream().map(obj -> obj[1]).collect(Collectors.toList()));

        return "admin/revenue/index";
    }
}
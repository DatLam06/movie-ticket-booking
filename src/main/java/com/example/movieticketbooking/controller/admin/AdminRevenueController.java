package com.example.movieticketbooking.controller.admin;

import com.example.movieticketbooking.service.StatisticsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AdminRevenueController {

    @Autowired
    private StatisticsService statisticsService;

    @ModelAttribute("activeMenu")
    public String activeMenu() {
        return "revenue";
    }

    @GetMapping("/admin/revenue")
    public String showRevenue(
            @RequestParam(defaultValue = "month") String period,
            @RequestParam(required = false) Integer cinemaId,
            @RequestParam(required = false) Integer movieId,
            @RequestParam(defaultValue = "day") String groupBy,
            Model model) {

        StatisticsService.RevenueReport report =
                statisticsService.getRevenueReport(period, cinemaId, movieId, groupBy);

        model.addAttribute("report", report);
        model.addAttribute("cinemas", statisticsService.getCinemaOptions());
        model.addAttribute("movies", statisticsService.getMovieOptions());

        model.addAttribute("period", period);
        model.addAttribute("cinemaId", cinemaId);
        model.addAttribute("movieId", movieId);
        model.addAttribute("groupBy", groupBy);

        return "admin/revenue";
    }
}
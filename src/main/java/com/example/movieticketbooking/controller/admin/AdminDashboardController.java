package com.example.movieticketbooking.controller.admin;

import com.example.movieticketbooking.service.StatisticsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.text.NumberFormat;
import java.util.Locale;

@Controller
public class AdminDashboardController {

    @Autowired
    private StatisticsService statisticsService;

    @ModelAttribute("activeMenu")
    public String activeMenu() {
        return "dashboard";
    }

    @GetMapping("/admin/dashboard")
    public String dashboard(Model model) {
        // Đẩy 4 thẻ số liệu ra Model
        model.addAttribute("totalMovies", statisticsService.getTotalMovies());
        model.addAttribute("totalUsers", statisticsService.getTotalUsers());
        model.addAttribute("totalBookings", statisticsService.getTotalBookings());

        // Định dạng tiền tệ VNĐ cho doanh thu
        NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(new Locale("vi", "VN"));
        String revenueString = currencyFormat.format(statisticsService.getTotalRevenue());
        model.addAttribute("totalRevenue", revenueString);

        // Biểu đồ:  dùng DTO lấy mảng số liệu cho Chart.js ở bước tiếp theo.
        return "admin/dashboard";
    }
}
package com.example.movieticketbooking.service;

import com.example.movieticketbooking.repository.StatisticsRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class StatisticsService {

    @Autowired
    private StatisticsRepository statsRepo;

    public record OptionItem(Integer id, String name) {}

    public record CinemaRevenueItem(String cinemaName, Double revenue, int percentWidth) {}

    public record MoviePerformanceItem(
            String movieTitle,
            long showtimeCount,
            long ticketsSold,
            double occupancyRate,
            Double revenue,
            double revenueShare
    ) {}

    public record RevenueReport(
            Double totalRevenue,
            long totalBookings,
            long totalTickets,
            Double avgOrderValue,
            double overallOccupancy,
            String dateRangeLabel,
            List<String> chartLabels,
            List<Double> chartData,
            List<CinemaRevenueItem> cinemaRevenues,
            List<MoviePerformanceItem> moviePerformances
    ) {}

    public List<OptionItem> getCinemaOptions() {
        return statsRepo.findCinemaOptions().stream()
                .map(r -> new OptionItem(((Number) r[0]).intValue(), r[1].toString()))
                .toList();
    }

    public List<OptionItem> getMovieOptions() {
        return statsRepo.findMovieOptions().stream()
                .map(r -> new OptionItem(((Number) r[0]).intValue(), r[1].toString()))
                .toList();
    }

    public RevenueReport getRevenueReport(String period, Integer cinemaId, Integer movieId, String groupBy) {
        LocalDate today = LocalDate.now();
        LocalDateTime fromDate = null;
        LocalDateTime toDate = null;
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        String dateRangeLabel;

        switch (period) {
            case "7days" -> {
                LocalDate start = today.minusDays(6);
                fromDate = start.atStartOfDay();
                toDate = today.atTime(LocalTime.MAX);
                dateRangeLabel = start.format(fmt) + " — " + today.format(fmt);
            }
            case "30days" -> {
                LocalDate start = today.minusDays(29);
                fromDate = start.atStartOfDay();
                toDate = today.atTime(LocalTime.MAX);
                dateRangeLabel = start.format(fmt) + " — " + today.format(fmt);
            }
            case "all" -> dateRangeLabel = "Toàn thời gian";
            default -> { // "month" - Tháng này
                LocalDate start = today.withDayOfMonth(1);
                LocalDate end = today.withDayOfMonth(today.lengthOfMonth());
                fromDate = start.atStartOfDay();
                toDate = end.atTime(LocalTime.MAX);
                dateRangeLabel = start.format(fmt) + " — " + end.format(fmt);
            }
        }

        double totalRevenue = toDouble(statsRepo.getTotalRevenue(fromDate, toDate, cinemaId, movieId));
        long totalBookings = toLong(statsRepo.getTotalConfirmedBookings(fromDate, toDate, cinemaId, movieId));
        long totalTickets = toLong(statsRepo.getTotalTicketsSold(fromDate, toDate, cinemaId, movieId));
        long totalCapacity = toLong(statsRepo.getTotalShowtimeCapacity(fromDate, toDate, cinemaId, movieId));

        // Giá trị trung bình = doanh thu / số đơn CONFIRMED
        double avgOrderValue = totalBookings > 0 ? totalRevenue / totalBookings : 0.0;
        double overallOccupancy = totalCapacity > 0 ? Math.min(100.0, (totalTickets * 100.0) / totalCapacity) : 0.0;

        // Dữ liệu biểu đồ cột theo Ngày hoặc Tháng
        List<Object[]> chartRows = "month".equalsIgnoreCase(groupBy)
                ? statsRepo.getRevenueByMonth(fromDate, toDate, cinemaId, movieId)
                : statsRepo.getRevenueByDate(fromDate, toDate, cinemaId, movieId);

        List<String> chartLabels = chartRows.stream().map(r -> r[0].toString()).toList();
        List<Double> chartData = chartRows.stream().map(r -> toDouble(r[2])).toList();

        // Doanh thu theo rạp (tính % độ rộng thanh ngang theo rạp cao nhất)
        List<Object[]> cinemaRows = statsRepo.getRevenueByCinema(fromDate, toDate, cinemaId, movieId);
        double maxCinemaRev = cinemaRows.stream().mapToDouble(r -> toDouble(r[1])).max().orElse(0.0);
        List<CinemaRevenueItem> cinemaRevenues = cinemaRows.stream()
                .map(r -> {
                    double rev = toDouble(r[1]);
                    int width = maxCinemaRev > 0 ? (int) Math.round((rev * 100.0) / maxCinemaRev) : 0;
                    return new CinemaRevenueItem(r[0].toString(), rev, Math.max(width, 4));
                })
                .toList();

        // Hiệu suất theo phim
        List<MoviePerformanceItem> moviePerformances = statsRepo.getMoviePerformance(fromDate, toDate, cinemaId, movieId)
                .stream()
                .map(r -> {
                    long showtimes = toLong(r[2]);
                    long tickets = toLong(r[3]);
                    long cap = toLong(r[4]);
                    double rev = toDouble(r[5]);
                    double occ = cap > 0 ? Math.min(100.0, (tickets * 100.0) / cap) : 0.0;
                    double share = totalRevenue > 0 ? (rev * 100.0) / totalRevenue : 0.0;
                    return new MoviePerformanceItem(r[1].toString(), showtimes, tickets, occ, rev, share);
                })
                .toList();

        return new RevenueReport(
                totalRevenue,
                totalBookings,
                totalTickets,
                avgOrderValue,
                overallOccupancy,
                dateRangeLabel,
                chartLabels,
                chartData,
                cinemaRevenues,
                moviePerformances
        );
    }

    private double toDouble(Object obj) {
        return obj == null ? 0.0 : ((Number) obj).doubleValue();
    }

    private long toLong(Object obj) {
        return obj == null ? 0L : ((Number) obj).longValue();
    }
}
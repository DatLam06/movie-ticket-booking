package com.example.movieticketbooking.service;

import com.example.movieticketbooking.repository.StatisticsRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.sql.Timestamp;
import java.util.HashMap;
import java.util.Map;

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

    public record ComboPerformanceItem(
            String comboName,
            long quantitySold,
            Double revenue,
            double revenueShare
    ) {}

    public record RevenueReport(
            Double totalRevenue,
            Double ticketRevenue,
            Double comboRevenue,
            double ticketRevenuePercent,
            double comboRevenuePercent,
            long totalCombosSold,
            long totalBookings,
            long totalTickets,
            Double avgOrderValue,
            double overallOccupancy,
            String dateRangeLabel,
            List<String> chartLabels,
            List<Double> chartData,
            List<CinemaRevenueItem> cinemaRevenues,
            List<MoviePerformanceItem> moviePerformances,
            List<ComboPerformanceItem> comboPerformances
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

        int cId = (cinemaId != null) ? cinemaId : 0;
        int mId = (movieId != null) ? movieId : 0;

        double comboRevenue = toDouble(statsRepo.getComboRevenue(fromDate, toDate, cId, mId));
        long totalCombosSold = toLong(statsRepo.getTotalCombosSold(fromDate, toDate, cId, mId));
        double ticketRevenue = Math.max(0.0, totalRevenue - comboRevenue);

        double comboRevenuePercent = totalRevenue > 0 ? (comboRevenue * 100.0) / totalRevenue : 0.0;
        double ticketRevenuePercent = totalRevenue > 0 ? Math.max(0.0, 100.0 - comboRevenuePercent) : 0.0;

        List<ComboPerformanceItem> comboPerformances = statsRepo.getComboPerformance(fromDate, toDate, cId, mId)
                .stream()
                .map(r -> {
                    long qty = toLong(r[1]);
                    double rev = toDouble(r[2]);
                    double share = comboRevenue > 0 ? (rev * 100.0) / comboRevenue : 0.0;
                    return new ComboPerformanceItem(r[0] != null ? r[0].toString() : "N/A", qty, rev, share);
                })
                .toList();

        return new RevenueReport(
                totalRevenue,
                ticketRevenue,
                comboRevenue,
                ticketRevenuePercent,
                comboRevenuePercent,
                totalCombosSold,
                totalBookings,
                totalTickets,
                avgOrderValue,
                overallOccupancy,
                dateRangeLabel,
                chartLabels,
                chartData,
                cinemaRevenues,
                moviePerformances,
                comboPerformances
        );
    }

    private double toDouble(Object obj) {
        return obj == null ? 0.0 : ((Number) obj).doubleValue();
    }

    private long toLong(Object obj) {
        return obj == null ? 0L : ((Number) obj).longValue();
    }

    public record RecentBookingItem(
            Integer id,
            String bookingCode,
            String customerName,
            String movieTitle,
            LocalDateTime showtimeStart,
            Double totalAmount,
            String status
    ) {}

    public record DashboardData(
            Double totalRevenue,
            long totalTicketsSold,
            long totalShowtimes,
            long totalCustomers,
            long confirmedCount,
            long pendingCount,
            long cancelledCount,
            long expiredCount,
            long totalBookingsAllStatus,
            int confirmedPercent,
            int pendingPercent,
            int cancelledPercent,
            int expiredPercent,
            String periodLabel,
            List<String> revenueLabels,
            List<Double> revenueValues,
            List<RecentBookingItem> recentBookings
    ) {}

    public DashboardData getDashboardData(String period) {
        LocalDate today = LocalDate.now();
        LocalDateTime fromDate = null;
        LocalDateTime toDate = null;
        String periodLabel;

        switch (period) {
            case "today" -> {
                fromDate = today.atStartOfDay();
                toDate = today.atTime(LocalTime.MAX);
                periodLabel = "Hôm nay";
            }
            case "7days" -> {
                fromDate = today.minusDays(6).atStartOfDay();
                toDate = today.atTime(LocalTime.MAX);
                periodLabel = "7 ngày qua";
            }
            case "all" -> periodLabel = "Toàn thời gian";
            default -> { // "30days"
                fromDate = today.minusDays(29).atStartOfDay();
                toDate = today.atTime(LocalTime.MAX);
                periodLabel = "30 ngày qua";
            }
        }

        double totalRevenue = toDouble(statsRepo.getTotalRevenue(fromDate, toDate, null, null));
        long totalTickets = toLong(statsRepo.getTotalTicketsSold(fromDate, toDate, null, null));
        long totalShowtimes = toLong(statsRepo.getTotalShowtimes(fromDate, toDate));
        long totalCustomers = toLong(statsRepo.getTotalCustomers());

        // Đếm 4 trạng thái đơn
        Map<String, Long> statusMap = new HashMap<>();
        for (Object[] row : statsRepo.getBookingStatusCounts(fromDate, toDate)) {
            statusMap.put(row[0].toString(), toLong(row[1]));
        }
        long confirmed = statusMap.getOrDefault("CONFIRMED", 0L);
        long pending = statusMap.getOrDefault("PENDING", 0L);
        long cancelled = statusMap.getOrDefault("CANCELLED", 0L);
        long expired = statusMap.getOrDefault("EXPIRED", 0L);
        long totalOrders = confirmed + pending + cancelled + expired;

        int confirmedPct = totalOrders > 0 ? (int) Math.round(confirmed * 100.0 / totalOrders) : 0;
        int pendingPct = totalOrders > 0 ? (int) Math.round(pending * 100.0 / totalOrders) : 0;
        int cancelledPct = totalOrders > 0 ? (int) Math.round(cancelled * 100.0 / totalOrders) : 0;
        int expiredPct = totalOrders > 0 ? (int) Math.round(expired * 100.0 / totalOrders) : 0;

        // Biểu đồ doanh thu theo ngày
        List<Object[]> revRows = statsRepo.getRevenueByDate(fromDate, toDate, null, null);
        List<String> revLabels = revRows.stream().map(r -> r[0].toString()).toList();
        List<Double> revValues = revRows.stream().map(r -> toDouble(r[2])).toList();

        // 5 đơn đặt vé gần nhất
        List<RecentBookingItem> recentBookings = statsRepo.getRecentBookings().stream()
                .map(r -> new RecentBookingItem(
                        ((Number) r[0]).intValue(),
                        r[1] == null ? "" : r[1].toString(),
                        r[2] == null ? "" : r[2].toString(),
                        r[3] == null ? "" : r[3].toString(),
                        r[4] instanceof LocalDateTime ldt ? ldt : (r[4] instanceof Timestamp ts ? ts.toLocalDateTime() : null),
                        toDouble(r[5]),
                        r[6] == null ? "" : r[6].toString()
                ))
                .toList();

        return new DashboardData(
                totalRevenue, totalTickets, totalShowtimes, totalCustomers,
                confirmed, pending, cancelled, expired, totalOrders,
                confirmedPct, pendingPct, cancelledPct, expiredPct,
                periodLabel, revLabels, revValues, recentBookings
        );
    }
}
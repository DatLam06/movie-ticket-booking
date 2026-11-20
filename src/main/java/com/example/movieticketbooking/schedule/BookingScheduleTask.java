package com.example.movieticketbooking.schedule;

import com.example.movieticketbooking.service.BookingService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class BookingScheduleTask {
    private final BookingService bookingService;
    public BookingScheduleTask(BookingService bookingService) { this.bookingService = bookingService; }
    @Scheduled(fixedDelay = 60000)
    public void expireBookings() {
        int count = bookingService.expirePendingBookings();
        if (count > 0) {
            org.slf4j.LoggerFactory.getLogger(BookingScheduleTask.class)
                    .info("[{}] Expired {} pending booking(s)", Thread.currentThread().getName(), count);
        }
    }
}

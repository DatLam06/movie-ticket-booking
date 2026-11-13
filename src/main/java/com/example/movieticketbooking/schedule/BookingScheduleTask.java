package com.example.movieticketbooking.schedule;

import com.example.movieticketbooking.service.BookingService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class BookingScheduleTask {
    private final BookingService bookingService;
    public BookingScheduleTask(BookingService bookingService) { this.bookingService = bookingService; }
    @Scheduled(fixedDelay = 60000)
    public void expireBookings() { bookingService.expirePendingBookings(); }
}

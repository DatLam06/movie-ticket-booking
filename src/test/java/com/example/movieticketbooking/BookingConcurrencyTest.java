package com.example.movieticketbooking;

import com.example.movieticketbooking.dto.SeatBookingDTO;
import com.example.movieticketbooking.entity.Booking;
import com.example.movieticketbooking.entity.Showtime;
import com.example.movieticketbooking.entity.Users;
import com.example.movieticketbooking.exception.SeatAlreadyBookedException;
import com.example.movieticketbooking.repository.BookingDetailRepository;
import com.example.movieticketbooking.repository.BookingRepository;
import com.example.movieticketbooking.repository.ShowtimeLockRepository;
import com.example.movieticketbooking.repository.UsersRepository;
import com.example.movieticketbooking.service.BookingService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class BookingConcurrencyTest {
    private static final java.util.Map<String, String[]> report = new java.util.LinkedHashMap<>();

    @org.junit.jupiter.api.AfterAll
    static void exportReport() throws java.io.IOException {
        ConcurrencyReport.write(report);
    }


    @Autowired private javax.sql.DataSource qaDataSource;
    @org.junit.jupiter.api.BeforeEach
    void verifyDatabase() throws java.sql.SQLException {
        try (var connection = qaDataSource.getConnection()) {
            String catalog = connection.getCatalog();
            ConcurrencyReport.database = catalog == null ? "Không xác định" : catalog;
            if ("true".equalsIgnoreCase(System.getenv("QA_CONCURRENCY_REQUIRE_TEST_DB")) && !"movie_ticket_booking_test".equalsIgnoreCase(catalog)) {
                throw new IllegalStateException("Kiểm thử từ web chỉ được chạy trên movie_ticket_booking_test");
            }
        }
    }

    @Autowired
    private BookingService bookingService;

    @Autowired
    private ShowtimeLockRepository showtimeRepository;

    @Autowired
    private UsersRepository userRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private BookingDetailRepository bookingDetailRepository;

    @Test
    @DisplayName("20 luồng cùng đặt 1 ghế - Chỉ 1 luồng thành công")
    void

    testConcurrentSeatBooking_20Threads_OnlyOneSucceeds() throws InterruptedException {
        // 1. Tìm một suất chiếu AVAILABLE trong tương lai
        Showtime targetShowtime = showtimeRepository.findAll().stream()
                .filter(s -> "AVAILABLE".equalsIgnoreCase(s.getStatus())
                        && s.getStartTime().isAfter(LocalDateTime.now()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Không tìm thấy suất chiếu khả dụng trong tương lai để test"));

        // 2. Lấy 1 ghế AVAILABLE bất kỳ của suất chiếu đó
        SeatBookingDTO targetSeat = bookingService.getSeatMap(targetShowtime.getId()).stream()
                .filter(seat -> "AVAILABLE".equalsIgnoreCase(seat.state()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Không tìm thấy ghế trống để test"));

        // 3. Lấy 1 tài khoản khách hàng hợp lệ
        Users customer = userRepository.findAll().stream()
                .filter(u -> "ACTIVE".equalsIgnoreCase(u.getStatus()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Không tìm thấy user ACTIVE để test"));

        int threadCount = 20;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch readyLatch = new CountDownLatch(threadCount);
        CountDownLatch startLatch = new CountDownLatch(1);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger conflictCount = new AtomicInteger(0);
        List<Booking> createdBookings = Collections.synchronizedList(new ArrayList<>());

        // 4. Chuẩn bị 20 luồng cùng tranh 1 ghế
        for (int i = 0; i < threadCount; i++) {
            executor.submit(() -> {
                readyLatch.countDown();
                try {
                    startLatch.await();
                    Booking booking = bookingService.createPendingBooking(
                            targetShowtime.getId(),
                            List.of(targetSeat.id()),
                            customer
                    );
                    createdBookings.add(booking);
                    successCount.incrementAndGet();
                    System.out.println("[" + Thread.currentThread().getName() + "] THÀNH CÔNG - Mã đơn: " + booking.getBookingCode());
                } catch (SeatAlreadyBookedException e) {
                    conflictCount.incrementAndGet();
                    System.out.println("[" + Thread.currentThread().getName() + "] BỊ CHẶN: " + e.getMessage());
                } catch (Exception e) {
                    System.err.println("[" + Thread.currentThread().getName() + "] Lỗi khác: " + e.getMessage());
                }
            });
        }

        readyLatch.await();
        startLatch.countDown();
        executor.shutdown();
        executor.awaitTermination(15, TimeUnit.SECONDS);

        System.out.println("=== KẾT QUẢ TEST ĐỒNG THỜI (20 LUỒNG) ===");
        System.out.println("Suất chiếu ID: " + targetShowtime.getId() + " | Ghế tranh chấp: " + targetSeat.number());
        System.out.println("Số luồng đặt thành công : " + successCount.get());
        System.out.println("Số luồng bị từ chối    : " + conflictCount.get());

        report.put("same", new String[]{String.valueOf(targetShowtime.getId()), targetSeat.number(), String.valueOf(successCount.get()), String.valueOf(conflictCount.get())});
        try {
            assertEquals(1, successCount.get(), "Phải có đúng 1 luồng đặt ghế thành công");
            assertEquals(threadCount - 1, conflictCount.get(), "19 luồng còn lại phải nhận SeatAlreadyBookedException");
        } finally {
            for (Booking b : createdBookings) {
                bookingDetailRepository.deleteAll(bookingDetailRepository.findByBooking_Id(b.getId()));
                bookingRepository.deleteById(b.getId());
            }
        }
    }

    @Test
    @DisplayName("2 luồng đặt 2 ghế khác nhau - Cả 2 thành công")
    void


    testConcurrentBooking_TwoDifferentSeats_BothSucceed() throws InterruptedException {
        Showtime targetShowtime = showtimeRepository.findAll().stream()
                .filter(s -> "AVAILABLE".equalsIgnoreCase(s.getStatus())
                        && s.getStartTime().isAfter(LocalDateTime.now()))
                .filter(s -> bookingService.getSeatMap(s.getId()).stream()
                        .filter(seat -> "AVAILABLE".equalsIgnoreCase(seat.state()))
                        .count() >= 2)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Không tìm thấy suất chiếu tương lai có ít nhất 2 ghế trống"));

        List<SeatBookingDTO> seats = bookingService.getSeatMap(targetShowtime.getId()).stream()
                .filter(seat -> "AVAILABLE".equalsIgnoreCase(seat.state()))
                .limit(2)
                .toList();

        Users customer = userRepository.findAll().stream()
                .filter(u -> "ACTIVE".equalsIgnoreCase(u.getStatus()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Không tìm thấy user ACTIVE để test"));

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch readyLatch = new CountDownLatch(2);
        CountDownLatch startLatch = new CountDownLatch(1);
        AtomicInteger successCount = new AtomicInteger();
        List<Booking> createdBookings = Collections.synchronizedList(new ArrayList<>());
        List<Future<?>> futures = new ArrayList<>();

        try {
            for (SeatBookingDTO seat : seats) {
                futures.add(executor.submit(() -> {
                    readyLatch.countDown();
                    startLatch.await();
                    Booking booking = bookingService.createPendingBooking(
                            targetShowtime.getId(), List.of(seat.id()), customer);
                    createdBookings.add(booking);
                    successCount.incrementAndGet();
                    System.out.println("Đặt thành công ghế " + seat.number()
                            + " - Mã đơn: " + booking.getBookingCode());
                    return null;
                }));
            }

            assertTrue(readyLatch.await(10, TimeUnit.SECONDS),
                    "Hai luồng không sẵn sàng trong 10 giây");
            startLatch.countDown();
            for (Future<?> future : futures) {
                try {
                    future.get(30, TimeUnit.SECONDS);
                } catch (ExecutionException e) {
                    throw new AssertionError("Một luồng đặt ghế bị lỗi", e.getCause());
                } catch (TimeoutException e) {
                    throw new AssertionError("Quá thời gian chờ đặt ghế", e);
                }
            }

            System.out.println("\n=== KẾT QUẢ TEST ĐỒNG THỜI (2 LUỒNG) ===");
            System.out.println("Suất chiếu ID: " + targetShowtime.getId()
                    + " | Hai ghế: " + seats.get(0).number() + " và " + seats.get(1).number());
            System.out.println("Số luồng đặt thành công : " + successCount.get());
            System.out.println("Số luồng thất bại      : " + (2 - successCount.get()));

            report.put("different", new String[]{String.valueOf(targetShowtime.getId()), seats.get(0).number() + " / " + seats.get(1).number(), String.valueOf(successCount.get()), String.valueOf(2 - successCount.get())});
            assertEquals(2, successCount.get(),
                    "Hai luồng đặt hai ghế khác nhau đều phải thành công");
        } finally {
            startLatch.countDown();
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(30, TimeUnit.SECONDS),
                    "Luồng đặt vé chưa kết thúc, không thể dọn dữ liệu an toàn");
            for (Booking booking : createdBookings) {
                bookingDetailRepository.deleteAll(
                        bookingDetailRepository.findByBooking_Id(booking.getId()));
                bookingRepository.deleteById(booking.getId());
            }
        }
    }
}
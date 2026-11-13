package com.example.movieticketbooking.service;

import com.example.movieticketbooking.entity.Payment;
import com.example.movieticketbooking.repository.BookingRepository;
import com.example.movieticketbooking.repository.MovieRepository;
import com.example.movieticketbooking.repository.PaymentRepository;
import com.example.movieticketbooking.repository.UsersRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
public class StatisticsService {

    @Autowired
    private MovieRepository movieRepository;

    @Autowired
    private UsersRepository usersRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    // 1. Tổng số Phim
    public long getTotalMovies() {
        return movieRepository.count();
    }

    // 2. Tổng số Khách hàng (Chỉ tính role CUSTOMER - có thể cần thêm hàm bên UsersRepository, nhưng đếm chung tạm thời)
    public long getTotalUsers() {
        return usersRepository.count();
    }

    // 3. Tổng Đơn hàng
    public long getTotalBookings() {
        return bookingRepository.count();
    }

    // 4. Tổng Doanh Thu (Lấy các Payment có status = 'SUCCESS')
    public BigDecimal getTotalRevenue() {
        List<Payment> successPayments = paymentRepository.findByStatus("SUCCESS");
        BigDecimal total = BigDecimal.ZERO;
        for (Payment p : successPayments) {
            if (p.getAmount() != null) {
                total = total.add(p.getAmount());
            }
        }
        return total;
    }
}
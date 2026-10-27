package com.example.movieticketbooking.repository;

import com.example.movieticketbooking.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Integer> {

    //Tìm giao dịch theo mã tham chiếu
    Optional<Payment> findByTransactionCode(String transactionCode);

    //Tìm thông tin thanh toán theo ID đơn đặt vé
    Optional<Payment> findByBookingId(Integer bookingId);

    //Danh sách giao dịch theo trạng thái
    List<Payment> findByStatus(String status);
}
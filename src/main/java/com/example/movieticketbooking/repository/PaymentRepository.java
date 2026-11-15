package com.example.movieticketbooking.repository;

import com.example.movieticketbooking.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.example.movieticketbooking.entity.PaymentStatus;

import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {


    Optional<Payment> findByTransactionCode(String transactionCode);


    Optional<Payment> findByBooking_Id(Long bookingId);

    Optional<Payment> findByBookingIdAndStatus(Integer bookingId, PaymentStatus status);


    List<Payment> findByStatus(String status);
}
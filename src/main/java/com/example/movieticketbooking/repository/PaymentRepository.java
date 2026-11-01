package com.example.movieticketbooking.repository;

import com.example.movieticketbooking.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {


    Optional<Payment> findByTransactionCode(String transactionCode);


    Optional<Payment> findByBooking_Id(Long bookingId);


    List<Payment> findByStatus(String status);
}
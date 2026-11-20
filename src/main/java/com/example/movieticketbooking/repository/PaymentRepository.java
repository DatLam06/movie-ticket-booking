package com.example.movieticketbooking.repository;

import com.example.movieticketbooking.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.example.movieticketbooking.entity.PaymentStatus;

import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Integer> {


    Optional<Payment> findByTransactionCode(String transactionCode);


    Optional<Payment> findByBooking_Id(Integer bookingId);

    Optional<Payment> findByBooking_IdAndStatus(Integer bookingId, String status);


    List<Payment> findByStatus(String status);
}
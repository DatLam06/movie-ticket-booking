package com.example.movieticketbooking.service;

import com.example.movieticketbooking.dto.PaymentRequestDTO;
import org.springframework.stereotype.Service;

import java.time.YearMonth;
import java.time.format.DateTimeFormatter;

//TV5 - Tuần 02

@Service
public class PaymentService {


    public boolean processMockPayment(PaymentRequestDTO requestDTO) {

        if (!"CARD".equalsIgnoreCase(requestDTO.getPaymentMethod())) {
            return true;
        }


        if (isCardExpired(requestDTO.getExpiryDate())) {
            return false;
        }


        if (requestDTO.getCardNumber() != null && requestDTO.getCardNumber().endsWith("0000")) {
            return false;
        }


        return true;
    }


    private boolean isCardExpired(String expiryDate) {
        try {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MM/yy");
            YearMonth expiry = YearMonth.parse(expiryDate, formatter);
            YearMonth currentMonth = YearMonth.now();
            return expiry.isBefore(currentMonth);
        } catch (Exception e) {
            return true;
        }
    }
}
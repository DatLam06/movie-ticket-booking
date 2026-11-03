package com.example.movieticketbooking.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

//TV5 - Tuần 02

@Data
public class PaymentRequestDTO {

    @NotBlank(message = "Phương thức thanh toán không hợp lệ")
    private String paymentMethod;



    @Pattern(regexp = "^\\d{16}$", message = "Số thẻ phải bao gồm chính xác 16 chữ số")
    private String cardNumber;


    @Pattern(regexp = "^[A-Z\\s]+$", message = "Tên chủ thẻ chỉ bao gồm chữ cái in hoa và khoảng trắng")
    private String cardHolder;


    @Pattern(regexp = "^(0[1-9]|1[0-2])/\\d{2}$", message = "Ngày hết hạn phải đúng định dạng MM/YY")
    private String expiryDate;


    @Pattern(regexp = "^\\d{3}$", message = "Mã CVV phải bao gồm chính xác 3 chữ số")
    private String cvv;
}
package com.example.movieticketbooking.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class PaymentRequestDTO {

    private String paymentMethod;

    @NotBlank(message = "Số thẻ không được để trống")
    @Size(min = 15, max = 19, message = "Số thẻ không hợp lệ")
    private String cardNumber;

    @NotBlank(message = "Tên chủ thẻ không được để trống")
    private String cardHolderName;

    @NotBlank(message = "Ngày hết hạn không được để trống")
    @Pattern(regexp = "^(0[1-9]|1[0-2])/([0-9]{2})$", message = "Định dạng MM/YY không hợp lệ")
    private String expiryDate;

    @NotBlank(message = "Mã CVV không được để trống")
    @Size(min = 3, max = 4, message = "CVV phải có 3 hoặc 4 chữ số")
    private String cvv;


    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }

    public String getCardNumber() { return cardNumber; }
    public void setCardNumber(String cardNumber) { this.cardNumber = cardNumber; }

    public String getCardHolderName() { return cardHolderName; }
    public void setCardHolderName(String cardHolderName) { this.cardHolderName = cardHolderName; }

    public String getExpiryDate() { return expiryDate; }
    public void setExpiryDate(String expiryDate) { this.expiryDate = expiryDate; }

    public String getCvv() { return cvv; }
    public void setCvv(String cvv) { this.cvv = cvv; }
}
package com.example.movieticketbooking.exception;

/**
 * Lỗi vi phạm quy tắc nghiệp vụ (trùng tên, chồng giờ chiếu, xóa dữ liệu đang được dùng...).
 * - field != null  : lỗi gắn với một ô nhập, Controller đẩy vào BindingResult để hiện cạnh ô (th:errors).
 * - field == null  : lỗi chung, Controller đưa vào flash "errorMessage".
 */
public class BusinessRuleException extends RuntimeException {
    private final String field;

    public BusinessRuleException(String message) {
        this(null, message);
    }

    public BusinessRuleException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}

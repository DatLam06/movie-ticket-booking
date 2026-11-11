package com.example.movieticketbooking.exception;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;

@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(NoResourceFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String handleNoResourceFound(NoResourceFoundException ex, Model model) {
        model.addAttribute("errorMessage", "Đường dẫn bạn tìm không có thật hoặc đã bị xóa.");
        return "error/404";
    }

    // 1. Lỗi ràng buộc dữ liệu (Ví dụ: Xóa Rạp đang có Phòng chiếu)
    @ExceptionHandler(DataIntegrityViolationException.class)
    public String handleDataIntegrityViolation(DataIntegrityViolationException ex, Model model) {
        model.addAttribute("errorMessage", "Không thể xóa vì dữ liệu đang được sử dụng!");
        return "error/500";
    }

    // 2. Lỗi không tìm thấy tài nguyên (ResourceNotFoundException - Bạn cần tự tạo class Exception này)
    @ExceptionHandler(ResourceNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String handleResourceNotFound(ResourceNotFoundException ex, Model model) {
        model.addAttribute("errorMessage", ex.getMessage());
        return "error/404";
    }

    // 3. Hứng toàn bộ các lỗi rớt mạng, null pointer, v.v...
    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public String handleGlobalException(Exception ex, Model model) {
        // Có thể in log lỗi ra console để dev debug
        ex.printStackTrace();
        model.addAttribute("errorMessage", "Đã có lỗi hệ thống xảy ra. Vui lòng thử lại sau!");
        return "error/500";
    }

}
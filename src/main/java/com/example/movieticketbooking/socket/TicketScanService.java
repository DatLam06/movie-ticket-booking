package com.example.movieticketbooking.socket;

import com.example.movieticketbooking.entity.Booking;
import com.example.movieticketbooking.entity.BookingDetail;
import com.example.movieticketbooking.entity.Showtime;
import com.example.movieticketbooking.entity.Users;
import com.example.movieticketbooking.repository.BookingDetailRepository;
import com.example.movieticketbooking.repository.UsersRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Nghiệp vụ của Socket server quét vé (TV1).
 * Luồng Socket không nằm trong request web nên không có sẵn transaction: mọi truy cập CSDL
 * đi qua service này (có @Transactional). Giao thức: docs/PROTOCOL.md.
 */
@Service
public class TicketScanService {

    private static final DateTimeFormatter SHOW_TIME_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public enum LoginResult { OK, AUTH_FAILED, FORBIDDEN }

    /** Kết quả quét vé: thành công (kèm thông tin) hoặc một mã lỗi theo giao thức. */
    public static final class ScanResult {
        private final String errorCode;          // null nếu thành công
        private final String movieTitle;
        private final String seat;
        private final String showTime;

        private ScanResult(String errorCode, String movieTitle, String seat, String showTime) {
            this.errorCode = errorCode; this.movieTitle = movieTitle; this.seat = seat; this.showTime = showTime;
        }
        static ScanResult ok(String movieTitle, String seat, String showTime) { return new ScanResult(null, movieTitle, seat, showTime); }
        static ScanResult error(String code) { return new ScanResult(code, null, null, null); }

        public boolean isOk() { return errorCode == null; }
        public String getErrorCode() { return errorCode; }
        public String getMovieTitle() { return movieTitle; }
        public String getSeat() { return seat; }
        public String getShowTime() { return showTime; }
    }

    private final UsersRepository usersRepository;
    private final BookingDetailRepository bookingDetailRepository;
    private final PasswordEncoder passwordEncoder;

    public TicketScanService(UsersRepository usersRepository,
                             BookingDetailRepository bookingDetailRepository,
                             PasswordEncoder passwordEncoder) {
        this.usersRepository = usersRepository;
        this.bookingDetailRepository = bookingDetailRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /** LOGIN: sai thông tin hoặc tài khoản bị khóa thì AUTH_FAILED; đúng nhưng không phải STAFF thì FORBIDDEN. */
    @Transactional(readOnly = true)
    public LoginResult login(String email, String rawPassword) {
        Users u = usersRepository.findByEmail(email).orElse(null);
        if (u == null
                || "LOCKED".equalsIgnoreCase(u.getStatus())
                || !passwordEncoder.matches(rawPassword, u.getPassword())) {
            return LoginResult.AUTH_FAILED;
        }
        return "STAFF".equals(u.getRole().getRoleName()) ? LoginResult.OK : LoginResult.FORBIDDEN;
    }

    /**
     * VERIFY: kiểm tra theo đúng thứ tự trong docs/PROTOCOL.md rồi đánh dấu đã dùng.
     * Bước cuối là câu UPDATE có điều kiện (checked_in_at IS NULL): nếu hai client quét cùng một vé
     * cùng lúc thì chỉ một bên cập nhật được 1 dòng, bên còn lại nhận ALREADY_USED.
     */
    @Transactional
    public ScanResult verify(String ticketCode) {
        BookingDetail detail = bookingDetailRepository.findByTicketCode(ticketCode).orElse(null);
        if (detail == null) return ScanResult.error("NOT_FOUND");

        Booking booking = detail.getBooking();
        if (!"CONFIRMED".equals(booking.getStatus())) return ScanResult.error("NOT_PAID");

        Showtime showtime = booking.getShowtime();
        LocalDateTime now = LocalDateTime.now();
        if ("CANCELLED".equals(showtime.getStatus()) || "ENDED".equals(showtime.getStatus())
                || showtime.getEndTime().isBefore(now)) {
            return ScanResult.error("SHOW_ENDED");
        }

        if (detail.getCheckedInAt() != null) return ScanResult.error("ALREADY_USED");

        int updated = bookingDetailRepository.markCheckedIn(detail.getId(), now);
        if (updated == 0) return ScanResult.error("ALREADY_USED");     // client khác vừa quét trước

        return ScanResult.ok(clean(showtime.getMovie().getTitle()),
                clean(detail.getSeat().getSeatNumber()),
                showtime.getStartTime().format(SHOW_TIME_FORMAT));
    }

    /** Giá trị trả về không được chứa '|' hoặc xuống dòng (sẽ làm sai giao thức). */
    private static String clean(String s) {
        return s == null ? "" : s.replace('|', ' ').replace('\r', ' ').replace('\n', ' ');
    }
}
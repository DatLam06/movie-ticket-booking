package com.example.movieticketbooking.service;

import com.example.movieticketbooking.dto.ShowtimeDTO;
import com.example.movieticketbooking.dto.ShowtimeScheduleDTO.BusySlot;
import com.example.movieticketbooking.dto.ShowtimeScheduleDTO.CinemaSchedule;
import com.example.movieticketbooking.dto.ShowtimeScheduleDTO.DayTab;
import com.example.movieticketbooking.dto.ShowtimeScheduleDTO.FormatGroup;
import com.example.movieticketbooking.dto.ShowtimeScheduleDTO.FreeSlot;
import com.example.movieticketbooking.dto.ShowtimeScheduleDTO.RoomDayPlan;
import com.example.movieticketbooking.dto.ShowtimeScheduleDTO.Slot;
import com.example.movieticketbooking.entity.Cinema;
import com.example.movieticketbooking.entity.Movie;
import com.example.movieticketbooking.entity.Room;
import com.example.movieticketbooking.entity.Showtime;
import com.example.movieticketbooking.exception.BusinessRuleException;
import com.example.movieticketbooking.exception.ResourceNotFoundException;
import com.example.movieticketbooking.repository.MovieLookupRepository;
import com.example.movieticketbooking.repository.RoomRepository;
import com.example.movieticketbooking.repository.ShowtimeRepository;
import com.example.movieticketbooking.util.PageUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
public class ShowtimeService {
    private static final DateTimeFormatter FULL = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
    private static final List<String> FORMAT_ORDER = List.of("2D", "3D", "IMAX");
    private static final int DAYS_AHEAD = 5;
    /** Khoảng nghỉ tối thiểu (phút) giữa hai suất liên tiếp để nhân viên dọn dẹp, tùy loại phòng. */
    private static final Map<String, Integer> CLEANING_MINUTES_BY_TYPE = java.util.Collections.unmodifiableMap(
            new LinkedHashMap<>(java.util.Map.of("2D", 15)) {{ put("3D", 20); put("IMAX", 30); }});
    private static final int DEFAULT_CLEANING_MINUTES = 15;
    /**
     * Khung giờ chuẩn theo loại phòng (khớp lịch dữ liệu mẫu); là lựa chọn chính trên form,
     * giờ khác vẫn nhập được nếu hợp lệ.
     */
    private static final Map<String, List<LocalTime>> STANDARD_SLOTS = Map.of(
            "IMAX", List.of(LocalTime.of(10, 15), LocalTime.of(14, 30), LocalTime.of(19, 30)),
            "2D", List.of(LocalTime.of(9, 30), LocalTime.of(14, 0), LocalTime.of(19, 0)),
            "3D", List.of(LocalTime.of(9, 30), LocalTime.of(14, 0), LocalTime.of(19, 0)));
    private static final List<LocalTime> DEFAULT_SLOTS =
            List.of(LocalTime.of(9, 30), LocalTime.of(14, 0), LocalTime.of(19, 0));
    /** Bước nhảy giữa hai giờ bắt đầu gợi ý (phút). */
    private static final int SLOT_STEP_MINUTES = 15;

    private final ShowtimeRepository showtimes;
    private final RoomRepository rooms;
    private final MovieLookupRepository movies;
    /** Giờ mở cửa / đóng cửa của rạp: suất phải bắt đầu từ giờ mở cửa và kết thúc trước giờ đóng cửa (cùng ngày). */
    private final LocalTime openTime;
    private final LocalTime closeTime;

    public ShowtimeService(ShowtimeRepository showtimes, RoomRepository rooms, MovieLookupRepository movies,
                           @Value("${showtime.open-time:08:00}") LocalTime openTime,
                           @Value("${showtime.close-time:23:59}") LocalTime closeTime) {
        this.showtimes = showtimes;
        this.rooms = rooms;
        this.movies = movies;
        this.openTime = openTime;
        this.closeTime = closeTime;
    }

    /** Suất [start, end] có nằm trong giờ mở cửa của rạp (cùng một ngày) không. */
    private boolean withinOpeningHours(LocalDateTime start, LocalDateTime end) {
        return !start.toLocalTime().isBefore(openTime) && !end.isAfter(start.toLocalDate().atTime(closeTime));
    }

    /** Số phút dọn dẹp cần nghỉ giữa hai suất của một loại phòng (loại lạ thì lấy mặc định). */
    public static int cleaningMinutes(String roomType) {
        return CLEANING_MINUTES_BY_TYPE.getOrDefault(roomType, DEFAULT_CLEANING_MINUTES);
    }

    /** Bảng loại phòng -> phút dọn dẹp, để form quản trị hiển thị gợi ý. */
    public Map<String, Integer> cleaningMinutesByType() {
        return CLEANING_MINUTES_BY_TYPE;
    }

    // ======================= QUẢN TRỊ =======================

    @Transactional(readOnly = true)
    public Page<Showtime> search(String q, String status, Integer cinemaId, LocalDate date, Pageable pageable) {
        LocalDateTime from = (date == null) ? LocalDateTime.of(2000, 1, 1, 0, 0) : date.atStartOfDay();
        LocalDateTime to = (date == null) ? LocalDateTime.of(2100, 1, 1, 0, 0) : date.plusDays(1).atStartOfDay();
        return showtimes.searchAdmin(PageUtils.clean(q), PageUtils.clean(status),
                cinemaId == null ? 0 : cinemaId, from, to, pageable);
    }

    @Transactional(readOnly = true)
    public Showtime get(Integer id) {
        return showtimes.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy suất chiếu có mã " + id));
    }

    @Transactional(readOnly = true)
    public ShowtimeDTO toDto(Integer id) {
        Showtime s = get(id);
        ShowtimeDTO dto = new ShowtimeDTO();
        dto.setId(s.getId());
        dto.setMovieId(s.getMovie().getId());
        dto.setRoomId(s.getRoom().getId());
        dto.setStartTime(s.getStartTime());
        dto.setTicketPrice(s.getTicketPrice());
        dto.setStatus(s.getStatus());
        return dto;
    }

    @Transactional(readOnly = true)
    public List<Movie> movieOptions(Integer currentMovieId) {
        List<Movie> list = new ArrayList<>(movies.findByStatusInOrderByTitleAsc(List.of("NOW_SHOWING")));
        if (currentMovieId != null && list.stream().noneMatch(m -> m.getId().equals(currentMovieId))) {
            movies.findById(currentMovieId).ifPresent(list::add);
        }
        return list;
    }

    @Transactional
    public Showtime save(Integer id, ShowtimeDTO dto) {
        Movie movie = movies.findById(dto.getMovieId())
                .orElseThrow(() -> new BusinessRuleException("movieId", "Phim được chọn không tồn tại"));
        // Khóa dòng phòng đến hết transaction để hai lần lưu song song vào cùng phòng không cùng "qua" bước kiểm tra trùng giờ.
        Room room = rooms.findByIdForUpdate(dto.getRoomId())
                .orElseThrow(() -> new BusinessRuleException("roomId", "Phòng được chọn không tồn tại"));

        boolean isNew = (id == null);
        Showtime st = isNew ? new Showtime() : get(id);
        LocalDateTime start = dto.getStartTime().truncatedTo(ChronoUnit.MINUTES);
        LocalDateTime end = start.plusMinutes(movie.getDuration()); // end_time = start_time + thời lượng phim

        boolean movieChanged = isNew || !st.getMovie().getId().equals(movie.getId());
        boolean roomChanged = isNew || !st.getRoom().getId().equals(room.getId());
        boolean startChanged = isNew || !st.getStartTime().truncatedTo(ChronoUnit.MINUTES).equals(start);

        if (!isNew && (movieChanged || roomChanged || startChanged) && showtimes.countBookings(id) > 0) {
            throw new BusinessRuleException("startTime",
                    "Suất chiếu đã có đơn đặt vé nên không được đổi phim, phòng hoặc giờ chiếu. "
                            );
        }

        if ("AVAILABLE".equals(dto.getStatus())) {
            if (movieChanged && "ENDED".equals(movie.getStatus())) {
                throw new BusinessRuleException("movieId", "Phim này đã ngừng chiếu (ENDED), không thể tạo suất mới");
            }
            if (startChanged && !start.isAfter(LocalDateTime.now())) {
                throw new BusinessRuleException("startTime", "Giờ bắt đầu phải nằm trong tương lai");
            }
            if ((isNew || movieChanged || roomChanged || startChanged) && !withinOpeningHours(start, end)) {
                throw new BusinessRuleException("startTime", "Suất " + start.format(FULL) + " - " + end.format(FULL)
                        + " nằm ngoài giờ mở cửa của rạp (" + openTime + " - " + closeTime
                        + "). Suất phải bắt đầu từ giờ mở cửa và kết thúc trong cùng ngày trước giờ đóng cửa.");
            }
            // Hai suất AVAILABLE trong cùng phòng không được giao nhau về thời gian.
            Integer excludeId = isNew ? 0 : id;
            if (showtimes.countOverlapping(room.getId(), start, end, excludeId) > 0) {
                throw new BusinessRuleException("startTime", "Phòng \"" + room.getRoomName() + "\" ("
                        + room.getCinema().getCinemaName() + ") đã có suất chiếu trùng khoảng "
                        + start.format(FULL) + " - " + end.format(FULL));
            }
            // Giữa hai suất liền kề phải cách nhau tối thiểu số phút dọn dẹp của loại phòng (2D/3D/IMAX):
            // mở rộng khoảng kiểm tra về hai phía rồi dùng lại truy vấn kiểm tra giao nhau.
            int cleaning = cleaningMinutes(room.getRoomType());
            if (showtimes.countOverlapping(room.getId(), start.minusMinutes(cleaning),
                    end.plusMinutes(cleaning), excludeId) > 0) {
                throw new BusinessRuleException("startTime", "Phòng \"" + room.getRoomName() + "\" ("
                        + room.getCinema().getCinemaName() + ") cần nghỉ tối thiểu " + cleaning
                        + " phút giữa hai suất để nhân viên dọn dẹp. Suất " + start.format(FULL) + " - "
                        + end.format(FULL) + " đang quá sát suất chiếu liền kề.");
            }
        }

        st.setMovie(movie);
        st.setRoom(room);
        st.setStartTime(start);
        st.setEndTime(end);
        st.setTicketPrice(dto.getTicketPrice());
        st.setStatus(dto.getStatus());
        return showtimes.save(st);
    }

    /**
     * Chia khung giờ của một phòng trong một ngày: trả về các suất đã có và các giờ bắt đầu còn trống (bước 15 phút).
     * Giờ bắt đầu được gợi ý khi cả suất mới lẫn thời gian dọn dẹp hai phía đều không chạm suất nào khác trong phòng,
     * nằm trong giờ mở cửa và chưa qua. Dùng đúng quy tắc của {@link #save}, nên gợi ý nào cũng lưu được.
     */
    @Transactional(readOnly = true)
    public RoomDayPlan planRoomDay(Integer roomId, Integer movieId, LocalDate date, Integer excludeId) {
        Room room = rooms.findById(roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phòng có mã " + roomId));
        int cleaning = cleaningMinutes(room.getRoomType());
        int exclude = excludeId == null ? 0 : excludeId;

        LocalDateTime dayStart = date.atStartOfDay();
        LocalDateTime dayEnd = date.plusDays(1).atStartOfDay();
        // Lấy rộng thêm 2 phía để bắt cả suất kéo qua nửa đêm và suất sát ngày hôm sau.
        List<Showtime> existing = showtimes.findActiveInRoom(roomId,
                dayStart.minusDays(1), dayEnd.plusDays(1), exclude);

        List<BusySlot> busy = new ArrayList<>();
        for (Showtime s : existing) {
            if (s.getStartTime().isBefore(dayEnd) && s.getEndTime().isAfter(dayStart)) {
                busy.add(new BusySlot(s.getId(), s.getMovie().getTitle(),
                        s.getStartTime().toString(), s.getEndTime().toString()));
            }
        }

        List<FreeSlot> free = new ArrayList<>();
        List<FreeSlot> standard = new ArrayList<>();
        Movie movie = movieId == null ? null : movies.findById(movieId).orElse(null);
        if (movie != null && movie.getDuration() != null && movie.getDuration() > 0) {
            LocalDateTime now = LocalDateTime.now();
            for (LocalTime t : STANDARD_SLOTS.getOrDefault(room.getRoomType(), DEFAULT_SLOTS)) {
                LocalDateTime start = date.atTime(t);
                LocalDateTime end = start.plusMinutes(movie.getDuration());
                String reason = slotProblem(existing, start, end, cleaning, now);
                standard.add(new FreeSlot(start.toString(), end.toString(), t + " - " + end.toLocalTime(),
                        reason == null, reason));
            }
            LocalDateTime close = date.atTime(closeTime);
            for (LocalDateTime start = date.atTime(openTime); ; start = start.plusMinutes(SLOT_STEP_MINUTES)) {
                LocalDateTime end = start.plusMinutes(movie.getDuration());
                if (end.isAfter(close)) {
                    break;
                }
                if (slotProblem(existing, start, end, cleaning, now) == null) {
                    free.add(new FreeSlot(start.toString(), end.toString(),
                            start.toLocalTime() + " - " + end.toLocalTime(), true, null));
                }
            }
        }
        return new RoomDayPlan(cleaning, openTime.toString(), closeTime.toString(), busy, standard, free);
    }

    /** Lý do suất [start, end] không xếp được vào phòng; null nếu xếp được (cùng quy tắc với {@link #save}). */
    private String slotProblem(List<Showtime> existing, LocalDateTime start, LocalDateTime end, int cleaning,
                               LocalDateTime now) {
        if (!start.isAfter(now)) {
            return "Đã qua giờ";
        }
        if (!withinOpeningHours(start, end)) {
            return "Ngoài giờ mở cửa";
        }
        LocalDateTime from = start.minusMinutes(cleaning);
        LocalDateTime to = end.plusMinutes(cleaning);
        boolean clash = existing.stream()
                .anyMatch(s -> s.getStartTime().isBefore(to) && s.getEndTime().isAfter(from));
        return clash ? "Trùng suất/giờ dọn dẹp" : null;
    }

    @Transactional
    public void delete(Integer id) {
        Showtime st = get(id);
        long bookingCount = showtimes.countBookings(id);
        if (bookingCount > 0) {
            throw new BusinessRuleException("Không thể xóa vì suất chiếu đã có " + bookingCount
                    + " đơn đặt vé.");
        }
        showtimes.delete(st);
    }

    // ======================= TRANG KHÁCH: CHỌN SUẤT CHIẾU =======================

    /** Chỉ cho chọn trong 5 ngày kể từ hôm nay; ngoài khoảng đó (hoặc không truyền) thì lấy hôm nay. */
    public LocalDate normalizeDate(LocalDate date) {
        LocalDate today = LocalDate.now();
        if (date == null || date.isBefore(today) || !date.isBefore(today.plusDays(DAYS_AHEAD))) {
            return today;
        }
        return date;
    }

    public List<DayTab> dayTabs(LocalDate selected) {
        LocalDate today = LocalDate.now();
        List<DayTab> tabs = new ArrayList<>();
        for (int i = 0; i < DAYS_AHEAD; i++) {
            LocalDate d = today.plusDays(i);
            String weekday = weekdayShort(d.getDayOfWeek());
            String label = (i == 0) ? "HÔM NAY" : (i == 1) ? "NGÀY MAI" : weekday.toUpperCase();
            String sub = (i < 2) ? weekday : String.format("Tháng %02d", d.getMonthValue());
            tabs.add(new DayTab(d, label, d.getDayOfMonth(), sub, d.equals(selected)));
        }
        return tabs;
    }

    private String weekdayShort(DayOfWeek dow) {
        return dow == DayOfWeek.SUNDAY ? "CN" : "Th " + (dow.getValue() + 1);
    }

    /** Gom suất chiếu của một ngày theo rạp, rồi theo loại phòng (2D, 3D, IMAX). */
    @Transactional(readOnly = true)
    public List<CinemaSchedule> schedule(Integer movieId, String city, String q, LocalDate date) {
        LocalDateTime from = date.atStartOfDay();
        List<Showtime> list = showtimes.findForDay(movieId == null ? 0 : movieId,
                PageUtils.clean(city), PageUtils.clean(q), from, from.plusDays(1));

        LocalDateTime now = LocalDateTime.now();
        Map<Integer, Cinema> cinemaById = new LinkedHashMap<>();
        Map<Integer, Map<String, List<Slot>>> byCinema = new LinkedHashMap<>();
        Comparator<String> formatOrder = Comparator.comparingInt((String f) -> {
            int idx = FORMAT_ORDER.indexOf(f);
            return idx < 0 ? FORMAT_ORDER.size() : idx;
        }).thenComparing(Comparator.naturalOrder());

        for (Showtime s : list) {
            Cinema c = s.getRoom().getCinema();
            cinemaById.putIfAbsent(c.getId(), c);
            byCinema.computeIfAbsent(c.getId(), k -> new TreeMap<>(formatOrder))
                    .computeIfAbsent(s.getRoom().getRoomType(), k -> new ArrayList<>())
                    .add(new Slot(s.getId(), s.getMovie().getTitle(), s.getStartTime(),
                            s.getTicketPrice(), !s.getStartTime().isAfter(now)));
        }

        List<CinemaSchedule> result = new ArrayList<>();
        byCinema.forEach((cinemaId, formats) -> {
            List<FormatGroup> groups = new ArrayList<>();
            formats.forEach((type, slots) -> groups.add(new FormatGroup(type, slots)));
            result.add(new CinemaSchedule(cinemaById.get(cinemaId), groups));
        });
        return result;
    }

    @Transactional(readOnly = true)
    public List<Movie> publicMovieOptions(Integer selectedMovieId) {
        List<Movie> list = new ArrayList<>(movies.findByStatusInOrderByTitleAsc(List.of("NOW_SHOWING")));
        if (selectedMovieId != null && list.stream().noneMatch(m -> m.getId().equals(selectedMovieId))) {
            movies.findById(selectedMovieId).ifPresent(list::add);
        }
        return list;
    }

    @Transactional(readOnly = true)
    public Movie findMovie(Integer movieId) {
        return movieId == null ? null : movies.findById(movieId).orElse(null);
    }
}

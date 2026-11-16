package com.example.movieticketbooking.service;

import com.example.movieticketbooking.dto.ShowtimeDTO;
import com.example.movieticketbooking.dto.ShowtimeScheduleDTO.CinemaSchedule;
import com.example.movieticketbooking.dto.ShowtimeScheduleDTO.DayTab;
import com.example.movieticketbooking.dto.ShowtimeScheduleDTO.FormatGroup;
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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** TV3 - Nghiệp vụ Suất chiếu (quản trị) và dữ liệu cho trang "Chọn suất chiếu" (khách). */
@Service
public class ShowtimeService {
    private static final DateTimeFormatter FULL = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
    private static final List<String> FORMAT_ORDER = List.of("2D", "3D", "IMAX");
    private static final int DAYS_AHEAD = 5;

    private final ShowtimeRepository showtimes;
    private final RoomRepository rooms;
    private final MovieLookupRepository movies;

    public ShowtimeService(ShowtimeRepository showtimes, RoomRepository rooms, MovieLookupRepository movies) {
        this.showtimes = showtimes;
        this.rooms = rooms;
        this.movies = movies;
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

    /** Phim cho ô chọn ở form: phim chưa ENDED, cộng thêm phim hiện tại của suất đang sửa (nếu đã ENDED). */
    @Transactional(readOnly = true)
    public List<Movie> movieOptions(Integer currentMovieId) {
        List<Movie> list = new ArrayList<>(movies.findByStatusInOrderByTitleAsc(List.of("NOW_SHOWING", "COMING_SOON")));
        if (currentMovieId != null && list.stream().noneMatch(m -> m.getId().equals(currentMovieId))) {
            movies.findById(currentMovieId).ifPresent(list::add);
        }
        return list;
    }

    @Transactional
    public Showtime save(Integer id, ShowtimeDTO dto) {
        Movie movie = movies.findById(dto.getMovieId())
                .orElseThrow(() -> new BusinessRuleException("movieId", "Phim được chọn không tồn tại"));
        Room room = rooms.findById(dto.getRoomId())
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
                            + "Hãy chuyển suất này sang CANCELLED rồi tạo suất mới.");
        }

        if ("AVAILABLE".equals(dto.getStatus())) {
            if (movieChanged && "ENDED".equals(movie.getStatus())) {
                throw new BusinessRuleException("movieId", "Phim này đã ngừng chiếu (ENDED), không thể tạo suất mới");
            }
            if (startChanged && !start.isAfter(LocalDateTime.now())) {
                throw new BusinessRuleException("startTime", "Giờ bắt đầu phải nằm trong tương lai");
            }
            // Hai suất AVAILABLE trong cùng phòng không được giao nhau về thời gian.
            if (showtimes.countOverlapping(room.getId(), start, end, isNew ? 0 : id) > 0) {
                throw new BusinessRuleException("startTime", "Phòng \"" + room.getRoomName() + "\" ("
                        + room.getCinema().getCinemaName() + ") đã có suất chiếu trùng khoảng "
                        + start.format(FULL) + " - " + end.format(FULL));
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

    @Transactional
    public void delete(Integer id) {
        Showtime st = get(id);
        long bookingCount = showtimes.countBookings(id);
        if (bookingCount > 0) {
            throw new BusinessRuleException("Không thể xóa vì suất chiếu đã có " + bookingCount
                    + " đơn đặt vé. Hãy chuyển sang trạng thái CANCELLED.");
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

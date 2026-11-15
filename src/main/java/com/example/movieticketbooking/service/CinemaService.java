package com.example.movieticketbooking.service;

import com.example.movieticketbooking.dto.CinemaDTO;
import com.example.movieticketbooking.entity.Cinema;
import com.example.movieticketbooking.exception.BusinessRuleException;
import com.example.movieticketbooking.exception.ResourceNotFoundException;
import com.example.movieticketbooking.repository.CinemaRepository;
import com.example.movieticketbooking.repository.RoomRepository;
import com.example.movieticketbooking.util.PageUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** TV3 - Nghiệp vụ Rạp chiếu. */
@Service
public class CinemaService {
    private final CinemaRepository cinemas;
    private final RoomRepository rooms;

    public CinemaService(CinemaRepository cinemas, RoomRepository rooms) {
        this.cinemas = cinemas;
        this.rooms = rooms;
    }

    @Transactional(readOnly = true)
    public Page<Cinema> search(String q, String status, String city, Pageable pageable) {
        return cinemas.search(PageUtils.clean(q), PageUtils.clean(status), PageUtils.clean(city), pageable);
    }

    @Transactional(readOnly = true)
    public List<String> activeCities() {
        return cinemas.findActiveCities();
    }

    @Transactional(readOnly = true)
    public List<Cinema> findAll() {
        return cinemas.findAll();
    }

    /** cinemaId -> số phòng, gom bằng 1 câu GROUP BY thay vì đếm từng rạp (tránh N+1). */
    @Transactional(readOnly = true)
    public Map<Integer, Long> roomCounts(Collection<Cinema> list) {
        Map<Integer, Long> result = new HashMap<>();
        if (list.isEmpty()) {
            return result;
        }
        List<Integer> ids = list.stream().map(Cinema::getId).toList();
        for (Object[] row : rooms.countRoomsByCinemaIds(ids)) {
            result.put((Integer) row[0], (Long) row[1]);
        }
        return result;
    }

    @Transactional(readOnly = true)
    public Cinema get(Integer id) {
        return cinemas.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy rạp chiếu có mã " + id));
    }

    @Transactional(readOnly = true)
    public CinemaDTO toDto(Integer id) {
        Cinema c = get(id);
        CinemaDTO dto = new CinemaDTO();
        dto.setId(c.getId());
        dto.setCinemaName(c.getCinemaName());
        dto.setAddress(c.getAddress());
        dto.setCity(c.getCity());
        dto.setPhone(c.getPhone());
        dto.setStatus(c.getStatus());
        return dto;
    }

    @Transactional
    public Cinema save(Integer id, CinemaDTO dto) {
        String name = dto.getCinemaName().trim();
        if (cinemas.existsByCinemaNameIgnoreCaseAndIdNot(name, id == null ? -1 : id)) {
            throw new BusinessRuleException("cinemaName", "Tên rạp này đã tồn tại");
        }
        Cinema c = (id == null) ? new Cinema() : get(id);
        c.setCinemaName(name);
        c.setAddress(dto.getAddress().trim());
        c.setCity(dto.getCity().trim());
        c.setPhone(PageUtils.clean(dto.getPhone()).isEmpty() ? null : dto.getPhone().trim());
        c.setStatus(dto.getStatus());
        return cinemas.save(c);
    }

    /** Không xóa rạp đã có phòng: báo lỗi thân thiện và gợi ý chuyển sang INACTIVE. */
    @Transactional
    public void delete(Integer id) {
        Cinema c = get(id);
        long roomCount = rooms.countByCinema_Id(id);
        if (roomCount > 0) {
            throw new BusinessRuleException("Không thể xóa vì rạp \"" + c.getCinemaName() + "\" đang có "
                    + roomCount + " phòng chiếu. Hãy chuyển rạp sang trạng thái ngừng hoạt động (INACTIVE).");
        }
        cinemas.delete(c);
    }
}

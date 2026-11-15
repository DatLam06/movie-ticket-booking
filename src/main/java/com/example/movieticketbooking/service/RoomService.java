package com.example.movieticketbooking.service;

import com.example.movieticketbooking.dto.RoomDTO;
import com.example.movieticketbooking.entity.Cinema;
import com.example.movieticketbooking.entity.Room;
import com.example.movieticketbooking.entity.Seat;
import com.example.movieticketbooking.exception.BusinessRuleException;
import com.example.movieticketbooking.exception.ResourceNotFoundException;
import com.example.movieticketbooking.repository.CinemaRepository;
import com.example.movieticketbooking.repository.RoomRepository;
import com.example.movieticketbooking.repository.SeatRepository;
import com.example.movieticketbooking.repository.ShowtimeRepository;
import com.example.movieticketbooking.util.PageUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/** TV3 - Nghiệp vụ Phòng chiếu và sinh ghế tự động. */
@Service
public class RoomService {
    private final RoomRepository rooms;
    private final CinemaRepository cinemas;
    private final SeatRepository seats;
    private final ShowtimeRepository showtimes;

    public RoomService(RoomRepository rooms, CinemaRepository cinemas,
                       SeatRepository seats, ShowtimeRepository showtimes) {
        this.rooms = rooms;
        this.cinemas = cinemas;
        this.seats = seats;
        this.showtimes = showtimes;
    }

    @Transactional(readOnly = true)
    public Page<Room> search(Integer cinemaId, String type, String q, Pageable pageable) {
        return rooms.search(cinemaId == null ? 0 : cinemaId, PageUtils.clean(type), PageUtils.clean(q), pageable);
    }

    @Transactional(readOnly = true)
    public List<Room> findAllWithCinema() {
        return rooms.findAllWithCinema();
    }

    @Transactional(readOnly = true)
    public Room get(Integer id) {
        return rooms.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phòng chiếu có mã " + id));
    }

    /** Phòng đã có suất chiếu thì khóa ô số hàng / số ghế trên form. */
    @Transactional(readOnly = true)
    public boolean hasShowtimes(Integer roomId) {
        return roomId != null && showtimes.countByRoom_Id(roomId) > 0;
    }

    @Transactional(readOnly = true)
    public RoomDTO toDto(Integer id) {
        Room r = get(id);
        RoomDTO dto = new RoomDTO();
        dto.setId(r.getId());
        dto.setCinemaId(r.getCinema().getId());
        dto.setRoomName(r.getRoomName());
        dto.setTotalRows(r.getTotalRows());
        dto.setSeatsPerRow(r.getSeatsPerRow());
        dto.setRoomType(r.getRoomType());
        return dto;
    }

    @Transactional
    public Room save(Integer id, RoomDTO dto) {
        Cinema cinema = cinemas.findById(dto.getCinemaId())
                .orElseThrow(() -> new BusinessRuleException("cinemaId", "Rạp được chọn không tồn tại"));
        String name = dto.getRoomName().trim();
        if (rooms.existsByCinema_IdAndRoomNameIgnoreCaseAndIdNot(cinema.getId(), name, id == null ? -1 : id)) {
            throw new BusinessRuleException("roomName", "Rạp này đã có phòng tên \"" + name + "\"");
        }

        boolean regenerateSeats = false;
        Room room;
        if (id == null) {
            room = new Room();
            regenerateSeats = true;
        } else {
            room = get(id);
            boolean sizeChanged = !room.getTotalRows().equals(dto.getTotalRows())
                    || !room.getSeatsPerRow().equals(dto.getSeatsPerRow());
            if (sizeChanged) {
                if (showtimes.countByRoom_Id(id) > 0) {
                    throw new BusinessRuleException("totalRows",
                            "Phòng đã có suất chiếu nên không được đổi số hàng và số ghế mỗi hàng");
                }
                // Chưa có suất chiếu thì chưa có vé nào trỏ tới ghế, xóa và sinh lại an toàn.
                seats.deleteAllByRoomId(id);
                room = get(id); // deleteAllByRoomId làm sạch persistence context nên nạp lại
                regenerateSeats = true;
            }
        }

        room.setCinema(cinema);
        room.setRoomName(name);
        room.setRoomType(dto.getRoomType());
        room.setTotalRows(dto.getTotalRows());
        room.setSeatsPerRow(dto.getSeatsPerRow());
        room.setCapacity(dto.getTotalRows() * dto.getSeatsPerRow()); // capacity = hàng x ghế mỗi hàng
        room = rooms.save(room);

        if (regenerateSeats) {
            generateSeats(room);
        }
        return room;
    }

    /** Hàng A, B, C... cột 1, 2, 3...; hàng A-D là NORMAL, từ hàng E trở đi là VIP. */
    private void generateSeats(Room room) {
        List<Seat> list = new ArrayList<>();
        for (int r = 0; r < room.getTotalRows(); r++) {
            String rowLabel = String.valueOf((char) ('A' + r));
            String type = (r < 4) ? "NORMAL" : "VIP";
            for (int c = 1; c <= room.getSeatsPerRow(); c++) {
                Seat s = new Seat();
                s.setRoom(room);
                s.setRowLabel(rowLabel);
                s.setColNumber(c);
                s.setSeatNumber(rowLabel + c);
                s.setSeatType(type);
                s.setStatus("ACTIVE");
                list.add(s);
            }
        }
        seats.saveAll(list);
    }

    @Transactional
    public void delete(Integer id) {
        Room room = get(id);
        long showtimeCount = showtimes.countByRoom_Id(id);
        if (showtimeCount > 0) {
            throw new BusinessRuleException("Không thể xóa vì phòng \"" + room.getRoomName() + "\" đã có "
                    + showtimeCount + " suất chiếu. Hãy hủy các suất chiếu (CANCELLED) và ngừng dùng phòng này.");
        }
        seats.deleteAllByRoomId(id);
        rooms.deleteById(id);
    }
}

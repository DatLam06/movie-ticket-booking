package com.example.movieticketbooking.service;

import com.example.movieticketbooking.dto.ComboDTO;
import com.example.movieticketbooking.entity.Combo;
import com.example.movieticketbooking.repository.BookingComboRepository;
import com.example.movieticketbooking.repository.ComboRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

@Service
public class ComboService {

    private static final long MAX_IMAGE_BYTES = 2 * 1024 * 1024; // 2MB
    private static final Set<String> ALLOWED_EXT = Set.of("jpg", "jpeg", "png", "webp");

    private final ComboRepository comboRepository;
    private final BookingComboRepository bookingComboRepository;

    public ComboService(ComboRepository comboRepository, BookingComboRepository bookingComboRepository) {
        this.comboRepository = comboRepository;
        this.bookingComboRepository = bookingComboRepository;
    }

    public Page<Combo> searchCombos(String keyword, String status, Pageable pageable) {
        return comboRepository.searchAdminCombos(
                keyword == null ? "" : keyword.trim(),
                status == null ? "" : status.trim(),
                pageable
        );
    }

    public Combo findById(Integer id) {
        return comboRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy combo #" + id));
    }

    @Transactional
    public Combo saveCombo(ComboDTO dto) throws IOException {
        Combo combo = (dto.getComboId() != null) ? findById(dto.getComboId()) : new Combo();
        combo.setName(dto.getName().trim());
        combo.setDescription(dto.getDescription() != null ? dto.getDescription().trim() : null);
        combo.setPrice(dto.getPrice());
        combo.setStatus(dto.getStatus());

        MultipartFile file = dto.getImageFile();
        if (file != null && !file.isEmpty()) {
            combo.setImageUrl(storeImage(file));
        }
        return comboRepository.save(combo);
    }

    @Transactional
    public void deleteCombo(Integer id) {
        Combo combo = findById(id);
        if (bookingComboRepository.existsByCombo_Id(id)) {
            throw new IllegalStateException(
                    "Không thể xóa combo \"" + combo.getName() + "\" vì đã có đơn đặt vé sử dụng. Hãy chuyển trạng thái sang Ngừng bán (INACTIVE).");
        }
        comboRepository.delete(combo);
    }

    private String storeImage(MultipartFile file) throws IOException {
        if (file.getSize() > MAX_IMAGE_BYTES) {
            throw new IOException("Ảnh vượt quá dung lượng tối đa 2MB.");
        }
        String original = file.getOriginalFilename();
        String ext = (original != null && original.contains("."))
                ? original.substring(original.lastIndexOf('.') + 1).toLowerCase()
                : "";
        if (!ALLOWED_EXT.contains(ext)) {
            throw new IOException("Chỉ chấp nhận ảnh định dạng JPG, PNG hoặc WEBP.");
        }

        String fileName = UUID.randomUUID() + "." + ext;
        Path staticDir = Paths.get("src/main/resources/static/images/combos");
        Files.createDirectories(staticDir);
        Files.copy(file.getInputStream(), staticDir.resolve(fileName), StandardCopyOption.REPLACE_EXISTING);

        // Đồng bộ vào thư mục target để hiển thị ngay không cần restart server
        Path targetDir = Paths.get("target/classes/static/images/combos");
        if (Files.exists(Paths.get("target/classes/static"))) {
            Files.createDirectories(targetDir);
            Files.copy(staticDir.resolve(fileName), targetDir.resolve(fileName), StandardCopyOption.REPLACE_EXISTING);
        }
        return "/images/combos/" + fileName;
    }
}
package com.example.movieticketbooking.util;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.Map;

/** Tiện ích dùng chung cho các trang danh sách: phân trang + sắp xếp an toàn + dựng link phân trang. */
public final class PageUtils {
    private PageUtils() {
    }

    /**
     * Tạo Pageable. sortKey chỉ được nhận các khóa nằm trong allowed (tránh người dùng truyền tên cột bậy).
     *
     * @param allowed khóa trên URL -> tên thuộc tính của entity (ví dụ "name" -> "cinemaName")
     */
    public static Pageable of(int page, int size, String sortKey, String dir,
                              Map<String, String> allowed, String defaultKey) {
        String key = allowed.containsKey(sortKey) ? sortKey : defaultKey;
        Sort.Direction direction = "desc".equalsIgnoreCase(dir) ? Sort.Direction.DESC : Sort.Direction.ASC;
        return PageRequest.of(Math.max(page, 0), size, Sort.by(direction, allowed.get(key)));
    }

    /** null -> "" và cắt khoảng trắng hai đầu; "" nghĩa là "không lọc" trong các câu @Query. */
    public static String clean(String s) {
        return s == null ? "" : s.trim();
    }

    public static String safeKey(String sortKey, Map<String, String> allowed, String defaultKey) {
        return allowed.containsKey(sortKey) ? sortKey : defaultKey;
    }

    public static String safeDir(String dir) {
        return "desc".equalsIgnoreCase(dir) ? "desc" : "asc";
    }

    /**
     * Dựng chuỗi "/path?k1=v1&k2=v2" (đã mã hóa tiếng Việt). Luôn có ít nhất một tham số
     * nên template chỉ việc nối thêm "&page=N" hoặc "&sort=..".
     * Giá trị null hoặc rỗng vẫn được giữ lại (k=) để chuỗi luôn hợp lệ.
     */
    public static String link(String path, Map<String, ?> params) {
        UriComponentsBuilder b = UriComponentsBuilder.fromPath(path);
        params.forEach((k, v) -> b.queryParam(k, v == null ? "" : v));
        return b.build().encode().toUriString();
    }
}

package com.example.movieticketbooking;

import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.Map;

final class ConcurrencyReport {
    static String database = "Không xác định";
    private static String esc(String s) { return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;"); }
    static void write(Map<String,String[]> results) throws java.io.IOException {
        StringBuilder cards = new StringBuilder();
        int passed = 0;
        for (String key : new String[]{"same", "different"}) {
            boolean same = key.equals("same");
            String[] r = results.get(key);
            boolean ok = r != null && r[2].equals(same ? "1" : "2") && r[3].equals(same ? "19" : "0");
            if(ok) passed++;
            cards.append("<section><div class='eyebrow'>KỊCH BẢN ").append(same?"01":"02").append("</div><h2>").append(same?"20 luồng cùng đặt một ghế":"2 luồng đặt hai ghế khác nhau").append("</h2>");
            if(r==null) { cards.append("<p>Không có kết quả đo. Kiểm tra lỗi JUnit hoặc dữ liệu kiểm thử.</p></section>"); continue; }
            cards.append("<p>Suất chiếu #").append(esc(r[0])).append(" · Ghế ").append(esc(r[1])).append("</p><div class='metrics'><div><small>THÀNH CÔNG</small><strong class='green'>").append(esc(r[2])).append("</strong></div><div><small>").append(same?"BỊ TỪ CHỐI DO TRÙNG GHẾ":"KHÔNG THÀNH CÔNG").append("</small><strong>").append(esc(r[3])).append("</strong></div></div><p class='status'>").append(ok?"Đạt tiêu chí số lượt":"Không đạt tiêu chí số lượt").append("</p></section>");
        }
        String html = """
            <!doctype html><html lang="vi"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>CineVerse | Kiểm thử đồng thời</title><style>
            *{box-sizing:border-box}body{margin:0;background:#101522;color:#eef2ff;font:16px system-ui,sans-serif}main{max-width:1100px;margin:auto;padding:48px 24px}header{display:flex;justify-content:space-between;align-items:center;border-bottom:1px solid #344058;padding-bottom:24px}.brand{font-weight:800;color:#ff6575;letter-spacing:2px}h1{font-size:36px;margin:30px 0 8px}p{color:#aebbd1;line-height:1.6}.grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(280px,1fr));gap:20px;margin:24px 0}section{background:#1b2435;border:1px solid #344058;border-radius:18px;padding:26px}.eyebrow,small{font-size:12px;color:#aebbd1;letter-spacing:1px}h2{font-size:23px}.metrics{display:grid;grid-template-columns:1fr 1fr;gap:12px}.metrics div{background:#111827;padding:16px;border-radius:12px}strong{display:block;font-size:48px;margin-top:10px}.green{color:#5ee5a4}.status{font-weight:700;color:#dce7ff}footer{font-size:13px;color:#aebbd1}button{background:#ff6575;color:#101522;border:0;border-radius:8px;padding:12px 18px;font-weight:700;cursor:pointer}@media print{body{background:white;color:black}section,.metrics div{background:white;color:black}p,small,footer,.eyebrow,.status{color:#333}button{display:none}}
            </style></head><body><main><header><div class="brand">CINEVERSE / QA LAB</div><button onclick="window.print()">In báo cáo</button></header><h1>Kiểm thử đặt ghế đồng thời</h1><p>Kết quả đo từ BookingConcurrencyTest · %s</p><h2>%d / 2 kịch bản đạt tiêu chí số lượt</h2><div class="grid">%s</div><footer>Kết quả được ghi từ lần chạy kiểm thử, không phải dữ liệu mô phỏng. Trạng thái JUnit chính thức xem trong báo cáo Surefire. Tải lại trang sau khi chạy lại kiểm thử.</footer></main></body></html>
            """.formatted(java.time.LocalDateTime.now().toString(),passed,cards);
        Path path = Path.of("target", "concurrency-report.html");
        Files.createDirectories(path.getParent());
        Files.writeString(path, html, StandardCharsets.UTF_8);
        java.util.Properties data = new java.util.Properties();
        data.setProperty("time", java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")));
        data.setProperty("database", database);
        for (String key : new String[]{"same", "different"}) {
            String[] r = results.get(key);
            if (r == null) continue;
            String[] fields = {"showtime", "seats", "success", "failure"};
            for (int i=0;i<fields.length;i++) data.setProperty(key+"."+fields[i], r[i]);
        }
        Path dest = path.resolveSibling("concurrency-report.properties");
        Path tmp = Files.createTempFile(path.getParent(), "concurrency-", ".tmp");
        try {
            try (var writer = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) { data.store(writer, "CineVerse measured results"); }
            Files.move(tmp, dest, StandardCopyOption.REPLACE_EXISTING);
        } finally { Files.deleteIfExists(tmp); }
    }
}

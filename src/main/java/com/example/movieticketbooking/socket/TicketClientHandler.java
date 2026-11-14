package com.example.movieticketbooking.socket;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * Xử lý MỘT client quét vé (chạy trong một luồng của thread pool).
 * Giao thức: docs/PROTOCOL.md (mỗi lệnh một dòng, các trường cách nhau bằng '|').
 */
public class TicketClientHandler implements Runnable {

    private static final Logger log = LoggerFactory.getLogger(TicketClientHandler.class);
    private static final int MAX_LINE = 256;
    private static final int IDLE_TIMEOUT_MS = 60_000;
    private static final int MAX_FAILED_LOGINS = 3;
    private static final String TOO_LONG = "\u0000TOO_LONG";

    private final Socket socket;
    private final TicketScanService scanService;

    public TicketClientHandler(Socket socket, TicketScanService scanService) {
        this.socket = socket;
        this.scanService = scanService;
    }

    @Override
    public void run() {
        String who = String.valueOf(socket.getRemoteSocketAddress());
        // try-with-resources: socket và các luồng luôn được đóng, kể cả khi có lỗi
        try (socket;
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter out = new PrintWriter(new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8)))) {

            socket.setSoTimeout(IDLE_TIMEOUT_MS);
            try {
                conversation(in, out, who);
            } catch (SocketTimeoutException e) {
                send(out, "ERR|TIMEOUT");
                log.info("[{}] {} bị ngắt do không hoạt động quá {} giây", Thread.currentThread().getName(), who, IDLE_TIMEOUT_MS / 1000);
            }
        } catch (IOException e) {
            log.warn("[{}] Lỗi kết nối với {}: {}", Thread.currentThread().getName(), who, e.getMessage());
        } finally {
            log.info("[{}] Đã đóng kết nối {}", Thread.currentThread().getName(), who);
        }
    }

    private void conversation(BufferedReader in, PrintWriter out, String who) throws IOException {
        boolean loggedIn = false;
        int failedLogins = 0;
        String line;

        while ((line = readBoundedLine(in)) != null) {
            if (TOO_LONG.equals(line)) { send(out, "ERR|BAD_REQUEST"); continue; }

            String command = line.split("\\|", 2)[0].trim().toUpperCase(Locale.ROOT);
            try {
                switch (command) {
                    case "LOGIN": {
                        String[] p = line.split("\\|", 3);
                        if (p.length != 3) { send(out, "ERR|BAD_REQUEST"); break; }
                        String email = p[1].trim();
                        loggedIn = false;
                        TicketScanService.LoginResult r = scanService.login(email, p[2]);
                        log.info("[{}] LOGIN {} -> {}", Thread.currentThread().getName(), email, r);   // không bao giờ ghi mật khẩu
                        if (r == TicketScanService.LoginResult.OK) {
                            loggedIn = true; failedLogins = 0;
                            send(out, "OK|STAFF");
                        } else {
                            send(out, "ERR|" + r.name());
                            if (++failedLogins >= MAX_FAILED_LOGINS) return;      // sai 3 lần liên tiếp: đóng kết nối
                        }
                        break;
                    }
                    case "VERIFY": {
                        if (!loggedIn) { send(out, "ERR|NOT_LOGGED_IN"); break; }
                        String[] p = line.split("\\|", 2);
                        if (p.length != 2 || p[1].isBlank()) { send(out, "ERR|BAD_REQUEST"); break; }
                        String code = p[1].trim().toUpperCase(Locale.ROOT);
                        TicketScanService.ScanResult r = scanService.verify(code);
                        log.info("[{}] VERIFY {} -> {}", Thread.currentThread().getName(), code, r.isOk() ? "OK" : r.getErrorCode());
                        if (r.isOk()) send(out, "OK|" + r.getMovieTitle() + "|" + r.getSeat() + "|" + r.getShowTime());
                        else send(out, "ERR|" + r.getErrorCode());
                        break;
                    }
                    case "QUIT":
                        send(out, "BYE");
                        return;
                    default:
                        send(out, "ERR|BAD_REQUEST");
                }
            } catch (RuntimeException e) {
                log.error("[{}] Lỗi xử lý lệnh {} từ {}", Thread.currentThread().getName(), command, who, e);
                send(out, "ERR|SERVER_ERROR");
            }
        }
    }

    /** Mỗi phản hồi đúng một dòng kết thúc bằng '\n' (không phụ thuộc hệ điều hành) và được đẩy đi ngay. */
    private static void send(PrintWriter out, String message) {
        out.print(message + "\n");
        out.flush();
    }

    /**
     * Đọc một dòng, tối đa MAX_LINE ký tự. Dòng dài hơn bị bỏ qua đến hết dòng và trả về TOO_LONG,
     * để client không thể gửi một dòng khổng lồ làm tràn bộ nhớ (BufferedReader.readLine không giới hạn).
     * Trả về null khi client đóng kết nối.
     */
    private static String readBoundedLine(BufferedReader in) throws IOException {
        StringBuilder sb = new StringBuilder();
        boolean tooLong = false;
        int c;
        while ((c = in.read()) != -1) {
            if (c == '\n') {
                if (tooLong) return TOO_LONG;
                int n = sb.length();
                if (n > 0 && sb.charAt(n - 1) == '\r') sb.setLength(n - 1);
                return sb.toString();
            }
            if (!tooLong) {
                sb.append((char) c);
                if (sb.length() > MAX_LINE + 1) { tooLong = true; sb.setLength(0); }
            }
        }
        return null;
    }
}
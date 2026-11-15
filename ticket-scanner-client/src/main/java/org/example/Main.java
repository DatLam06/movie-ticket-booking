package org.example;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.Properties;
import java.util.Scanner;

public class Main {

    private static final int CONNECT_TIMEOUT_MS = 3000; // Tối đa 3s kết nối
    private static final int READ_TIMEOUT_MS = 10000;   // Tối đa 10s chờ phản hồi
    private static final int MAX_LINE_LENGTH = 256;     // Giới hạn 256 ký tự/dòng

    public static void main(String[] args) {
        try {
            System.setOut(new PrintStream(System.out, true, StandardCharsets.UTF_8));
        } catch (Exception ignored) {}

        String host = "127.0.0.1";
        int port = 9090;

        Properties props = new Properties();
        try (InputStream is = Main.class.getClassLoader().getResourceAsStream("config.properties")) {
            if (is != null) {
                props.load(is);
                host = props.getProperty("server.host", host).trim();
                port = Integer.parseInt(props.getProperty("server.port", String.valueOf(port)).trim());
            }
        } catch (Exception e) {
            System.out.println("[Cảnh báo] Không đọc được config.properties, dùng mặc định 127.0.0.1:9090");
        }


        if (args.length >= 1) {
            host = args[0];
        }
        if (args.length >= 2) {
            try {
                port = Integer.parseInt(args[1]);
            } catch (NumberFormatException e) {
                System.out.println("[Cảnh báo] Cổng tham số không hợp lệ, dùng cổng: " + port);
            }
        }

        Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8);
        System.out.println("====================================================");
        System.out.println("   CINEVERSE - CHƯƠNG TRÌNH CLIENT SOÁT VÉ (TCP)    ");
        System.out.println("====================================================");

        while (true) {
            System.out.println("\nĐang kết nối tới Server " + host + ":" + port + " ...");

            try (Socket socket = new Socket()) {
                socket.connect(new InetSocketAddress(host, port), CONNECT_TIMEOUT_MS);
                socket.setSoTimeout(READ_TIMEOUT_MS);

                try (PrintWriter out = new PrintWriter(
                        new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
                     BufferedReader in = new BufferedReader(
                             new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {

                    System.out.println("[OK] Đã kết nối tới máy chủ soát vé!");

                    // Đăng nhập tài khoản STAFF
                    if (!handleLogin(scanner, out, in)) {
                        break;
                    }

                    // Vòng lặp quét vé
                    if (handleScanLoop(scanner, out, in)) {
                        break;
                    }
                }

            } catch (ConnectException e) {
                System.err.println("[Lỗi kết nối] Không thể kết nối tới Server (Server chưa bật hoặc sai cổng).");
            } catch (SocketTimeoutException e) {
                System.err.println("[Lỗi Timeout] Quá thời gian chờ kết nối hoặc phản hồi từ Server.");
            } catch (IOException e) {
                System.err.println("[Mất kết nối] Kết nối tới Server bị ngắt giữa chừng: " + e.getMessage());
            }

            System.out.print("\nBạn có muốn thử kết nối lại không? (Y/N): ");
            String retry = scanner.nextLine().trim();
            if (!retry.equalsIgnoreCase("Y")) {
                System.out.println("Đã thoát chương trình soát vé.");
                break;
            }
        }
    }

    private static boolean handleLogin(Scanner scanner, PrintWriter out, BufferedReader in) throws IOException {
        System.out.println("\n--- ĐĂNG NHẬP NHÂN VIÊN (STAFF) ---");
        while (true) {
            System.out.print("Email (hoặc gõ QUIT để thoát): ");
            String email = scanner.nextLine().trim();
            if (email.equalsIgnoreCase("QUIT")) {
                sendQuit(out, in);
                return false;
            }

            System.out.print("Mật khẩu: ");
            String password = scanner.nextLine().trim();

            String command = "LOGIN|" + email + "|" + password;
            if (command.length() > MAX_LINE_LENGTH) {
                System.out.println("[Lỗi] Dữ liệu nhập vượt quá 256 ký tự.");
                continue;
            }

            out.println(command);
            String response = in.readLine();

            if (response == null) {
                throw new IOException("Server đã đóng kết nối (do đăng nhập sai quá 3 lần hoặc quá thời gian chờ).");
            }

            if (response.equals("OK|STAFF")) {
                System.out.println("[Thành công] Đăng nhập thành công với quyền STAFF!");
                return true;
            } else {
                printFriendlyError(response);
            }
        }
    }

    private static boolean handleScanLoop(Scanner scanner, PrintWriter out, BufferedReader in) throws IOException {
        System.out.println("\n--- SẴN SÀNG QUÉT VÉ ---");
        System.out.println("Nhập mã vé để kiểm tra, hoặc gõ 'QUIT' để thoát.");

        while (true) {
            System.out.print("\nNhập mã vé: ");
            String ticketCode = scanner.nextLine().trim();

            if (ticketCode.isEmpty()) {
                System.out.println("[Cảnh báo] Vui lòng không để trống mã vé.");
                continue;
            }

            if (ticketCode.equalsIgnoreCase("QUIT")) {
                sendQuit(out, in);
                return true;
            }

            String command = "VERIFY|" + ticketCode;
            if (command.length() > MAX_LINE_LENGTH) {
                System.out.println("[Lỗi] Lệnh vượt quá 256 ký tự.");
                continue;
            }

            out.println(command);
            String response = in.readLine();

            if (response == null) {
                throw new IOException("Server đã ngắt kết nối đột ngột.");
            }

            if (response.startsWith("OK|")) {
                String[] parts = response.split("\\|");
                System.out.println("==========================================");
                System.out.println("  [VÉ HỢP LỆ - CHO PHÉP VÀO RẠP]");
                if (parts.length >= 4) {
                    System.out.println("  Phim      : " + parts[1]);
                    System.out.println("  Ghế       : " + parts[2]);
                    System.out.println("  Suất chiếu: " + parts[3]);
                } else {
                    System.out.println("  Chi tiết  : " + response);
                }
                System.out.println("==========================================");
            } else {
                printFriendlyError(response);
                if (response.equals("ERR|TIMEOUT")) {
                    throw new IOException("Phiên làm việc hết hạn do không hoạt động quá 60 giây.");
                }
            }
        }
    }

    private static void sendQuit(PrintWriter out, BufferedReader in) {
        try {
            out.println("QUIT");
            String bye = in.readLine();
            System.out.println("Server phản hồi: " + (bye != null ? bye : "Đã ngắt kết nối") + ". Tạm biệt!");
        } catch (IOException ignored) {
            System.out.println("Đã đóng kết nối.");
        }
    }

    private static void printFriendlyError(String response) {
        String code = response.startsWith("ERR|") ? response.substring(4) : response;
        String message = switch (code) {
            case "AUTH_FAILED"   -> "Sai thông tin đăng nhập (hoặc tài khoản đã bị khóa).";
            case "FORBIDDEN"     -> "Tài khoản không có quyền soát vé (yêu cầu vai trò STAFF).";
            case "NOT_LOGGED_IN" -> "Vui lòng đăng nhập trước khi quét vé.";
            case "NOT_FOUND"     -> "Không tìm thấy vé trong hệ thống.";
            case "NOT_PAID"      -> "Vé chưa thanh toán hoặc đơn đã bị hủy.";
            case "SHOW_ENDED"    -> "Suất chiếu đã kết thúc hoặc bị hủy.";
            case "ALREADY_USED"  -> "CẢNH BÁO: Vé này đã được sử dụng trước đó!";
            case "BAD_REQUEST"   -> "Yêu cầu không hợp lệ hoặc vượt quá 256 ký tự.";
            case "TIMEOUT"       -> "Kết nối đã đóng do không hoạt động quá 60 giây.";
            case "SERVER_ERROR"  -> "Lỗi hệ thống máy chủ (CSDL gặp sự cố), vui lòng thử lại.";
            default              -> "Lỗi không xác định từ máy chủ (" + response + ")";
        };
        System.out.println("[Từ chối] " + message);
    }
}
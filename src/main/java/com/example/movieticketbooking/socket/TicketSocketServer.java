package com.example.movieticketbooking.socket;

import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Socket server quét vé: khởi động cùng ứng dụng, mỗi client chạy trong một luồng của thread pool.
 * Tắt bằng ticket.server.enabled=false (ví dụ khi chạy test, hoặc cổng đang bị chương trình khác chiếm).
 */
@Component
@ConditionalOnProperty(name = "ticket.server.enabled", havingValue = "true", matchIfMissing = true)
public class TicketSocketServer implements SmartLifecycle {

    private static final Logger log = LoggerFactory.getLogger(TicketSocketServer.class);

    private final int port;
    private final int poolSize;
    private final TicketScanService scanService;

    private ServerSocket serverSocket;
    private ExecutorService pool;
    private volatile boolean running;

    public TicketSocketServer(@Value("${ticket.server.port:9090}") int port,
                              @Value("${ticket.server.pool-size:10}") int poolSize,
                              TicketScanService scanService) {
        this.port = port;
        this.poolSize = poolSize;
        this.scanService = scanService;
    }

    @Override
    public void start() {
        try {
            serverSocket = new ServerSocket(port);
        } catch (IOException e) {
            // Báo lỗi rõ ràng và dừng ứng dụng, thay vì nuốt lỗi rồi chạy tiếp mà không có server
            throw new IllegalStateException("Không mở được cổng Socket " + port
                    + " (đang bị chiếm? có thể đặt ticket.server.enabled=false hoặc đổi ticket.server.port)", e);
        }
        AtomicInteger counter = new AtomicInteger(1);
        pool = Executors.newFixedThreadPool(poolSize, r -> {
            Thread t = new Thread(r, "scan-worker-" + counter.getAndIncrement());   // tên luồng hiện trong log khi demo
            t.setDaemon(true);
            return t;
        });
        running = true;
        Thread acceptor = new Thread(this::acceptLoop, "scan-acceptor");
        acceptor.setDaemon(true);
        acceptor.start();
        log.info("SOCKET SERVER đã chạy ở cổng {} (thread pool {} luồng)", port, poolSize);
    }

    private void acceptLoop() {
        while (running) {
            try {
                Socket client = serverSocket.accept();
                log.info("Máy quét vừa kết nối: {}", client.getRemoteSocketAddress());
                pool.execute(new TicketClientHandler(client, scanService));
            } catch (SocketException e) {
                if (!running) break;                       // stop() đã đóng ServerSocket
                log.warn("Lỗi socket khi chờ kết nối: {}", e.getMessage());
            } catch (IOException e) {
                log.warn("Lỗi khi chờ kết nối: {}", e.getMessage());   // một lỗi không làm dừng cả server
            } catch (RuntimeException e) {
                if (!running) break;
                log.error("Lỗi không mong đợi khi nhận kết nối", e);
            }
        }
    }

    @Override
    @PreDestroy
    public void stop() {
        if (!running) return;
        running = false;
        try { if (serverSocket != null) serverSocket.close(); } catch (IOException ignored) { }
        if (pool != null) pool.shutdownNow();
        log.info("SOCKET SERVER đã dừng");
    }

    @Override
    public boolean isRunning() { return running; }
}
package org.example;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.datatransfer.DataFlavor;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.*;
import java.net.ConnectException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Properties;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Main extends JFrame {

    private static final int CONNECT_TIMEOUT_MS = 3000;
    private static final int READ_TIMEOUT_MS = 10000;
    private static final int MAX_LINE_LENGTH = 256;

    private static final Color BG_DARK      = new Color(11, 15, 25);
    private static final Color CARD_BG      = new Color(22, 29, 45);
    private static final Color INPUT_BG     = new Color(30, 41, 59);
    private static final Color BORDER_COLOR = new Color(51, 65, 85);
    private static final Color GOLD_ACCENT  = new Color(212, 163, 89);
    private static final Color TEXT_PRIMARY = new Color(248, 250, 252);
    private static final Color TEXT_MUTED   = new Color(148, 163, 184);

    private static final Color VALID_BG     = new Color(6, 78, 59);
    private static final Color VALID_BORDER = new Color(16, 185, 129);
    private static final Color ERROR_BG     = new Color(127, 29, 29);
    private static final Color ERROR_BORDER = new Color(239, 68, 68);

    private final ExecutorService networkExecutor = Executors.newSingleThreadExecutor();
    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel rootContainer = new JPanel(cardLayout);

    private JPanel serverConfigPanel;
    private JButton toggleConfigButton;
    private JTextField hostField;
    private JTextField portField;
    private JTextField emailField;
    private JPasswordField passwordField;
    private JLabel loginStatusLabel;
    private JButton loginButton;
    private JButton testConnButton;

    private JLabel connectionBadgeLabel;
    private JLabel staffInfoLabel;
    private JTextField ticketInputField;
    private JButton scanButton;
    private JPanel resultCardPanel;
    private JLabel resultBadgeLabel;
    private JLabel resultTitleLabel;
    private JLabel resultDetailLabel;
    private DefaultTableModel historyTableModel;

    private final String gateName;
    private String currentHost;
    private int currentPort;

    public Main(String defaultHost, int defaultPort, String gateName) {
        this.currentHost = defaultHost;
        this.currentPort = defaultPort;
        this.gateName = gateName;

        setTitle("CineVerse Scanner - " + gateName);
        setSize(560, 720);
        setMinimumSize(new Dimension(520, 660));
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        getContentPane().setBackground(BG_DARK);

        rootContainer.setBackground(BG_DARK);
        rootContainer.add(buildLoginPanel(), "LOGIN");
        rootContainer.add(buildScannerPanel(), "SCANNER");
        add(rootContainer);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                disconnectAndExit();
            }
        });
    }

    private JPanel buildLoginPanel() {
        JPanel wrapper = new JPanel(new GridBagLayout());
        wrapper.setBackground(BG_DARK);
        wrapper.setBorder(new EmptyBorder(20, 24, 20, 24));

        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(CARD_BG);
        card.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(28, 30, 28, 30)
        ));
        card.setPreferredSize(new Dimension(450, 560));

        JLabel brandLabel = new JLabel("CINEVERSE");
        brandLabel.setFont(new Font("Segoe UI", Font.BOLD, 28));
        brandLabel.setForeground(GOLD_ACCENT);
        brandLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel subtitleLabel = new JLabel("TRẠM SOÁT VÉ ĐIỆN TỬ - " + gateName.toUpperCase());
        subtitleLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));
        subtitleLabel.setForeground(TEXT_MUTED);
        subtitleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        card.add(brandLabel);
        card.add(Box.createVerticalStrut(4));
        card.add(subtitleLabel);
        card.add(Box.createVerticalStrut(20));

        JPanel quickStaffRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        quickStaffRow.setBackground(CARD_BG);
        quickStaffRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        quickStaffRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel quickLbl = new JLabel("Chọn nhanh ca trực:");
        quickLbl.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        quickLbl.setForeground(TEXT_MUTED);

        JButton staff1Btn = createSecondaryButton("Staff 1");
        staff1Btn.addActionListener(e -> {
            emailField.setText("staff1@movie.vn");
            passwordField.setText("123456");
        });

        JButton staff2Btn = createSecondaryButton("Staff 2");
        staff2Btn.addActionListener(e -> {
            emailField.setText("staff2@movie.vn");
            passwordField.setText("123456");
        });

        quickStaffRow.add(quickLbl);
        quickStaffRow.add(staff1Btn);
        quickStaffRow.add(staff2Btn);
        card.add(quickStaffRow);
        card.add(Box.createVerticalStrut(14));

        emailField = createStyledTextField("staff1@movie.vn");
        JPanel emailBox = wrapField("Email nhân viên soát vé (STAFF)", emailField);
        emailBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        emailBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(emailBox);
        card.add(Box.createVerticalStrut(14));

        passwordField = new JPasswordField("123456");
        styleInputComponent(passwordField);
        JPanel passBox = wrapField("Mật khẩu đăng nhập", passwordField);
        passBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        passBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(passBox);
        card.add(Box.createVerticalStrut(14));

        toggleConfigButton = createSecondaryButton("Cấu hình máy chủ (" + currentHost + ":" + currentPort + ")");
        toggleConfigButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        toggleConfigButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        toggleConfigButton.addActionListener(e -> {
            boolean nextState = !serverConfigPanel.isVisible();
            serverConfigPanel.setVisible(nextState);
            toggleConfigButton.setText(nextState
                    ? "Ẩn cấu hình máy chủ"
                    : "Cấu hình máy chủ (" + hostField.getText().trim() + ":" + portField.getText().trim() + ")");
            card.revalidate();
        });
        card.add(toggleConfigButton);
        card.add(Box.createVerticalStrut(8));

        serverConfigPanel = new JPanel(new GridLayout(1, 2, 10, 0));
        serverConfigPanel.setBackground(CARD_BG);
        serverConfigPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        serverConfigPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        serverConfigPanel.setVisible(false);

        hostField = createStyledTextField(currentHost);
        portField = createStyledTextField(String.valueOf(currentPort));
        serverConfigPanel.add(wrapField("Địa chỉ IP Server", hostField));
        serverConfigPanel.add(wrapField("Cổng TCP", portField));
        card.add(serverConfigPanel);
        card.add(Box.createVerticalStrut(16));

        JPanel actionRow = new JPanel(new BorderLayout(10, 0));
        actionRow.setBackground(CARD_BG);
        actionRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        actionRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        loginButton = new JButton("VÀO CA SOÁT VÉ");
        loginButton.setFont(new Font("Segoe UI", Font.BOLD, 13));
        loginButton.setBackground(GOLD_ACCENT);
        loginButton.setForeground(new Color(17, 24, 39));
        loginButton.setFocusPainted(false);
        loginButton.setBorder(new EmptyBorder(12, 16, 12, 16));
        loginButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        loginButton.addActionListener(e -> performConnectAndLogin());
        passwordField.addActionListener(e -> performConnectAndLogin());

        testConnButton = createSecondaryButton("Kiểm tra kết nối");
        testConnButton.setPreferredSize(new Dimension(135, 46));
        testConnButton.addActionListener(e -> performPingServer());

        actionRow.add(loginButton, BorderLayout.CENTER);
        actionRow.add(testConnButton, BorderLayout.EAST);
        card.add(actionRow);
        card.add(Box.createVerticalStrut(16));

        loginStatusLabel = new JLabel("<html>Sẵn sàng kết nối tới hệ thống CineVerse.</html>");
        loginStatusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        loginStatusLabel.setForeground(TEXT_MUTED);
        loginStatusLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(loginStatusLabel);

        wrapper.add(card);
        return wrapper;
    }

    private JPanel buildScannerPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setBackground(BG_DARK);
        panel.setBorder(new EmptyBorder(14, 16, 14, 16));

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(CARD_BG);
        topBar.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(10, 14, 10, 14)
        ));

        JPanel leftInfo = new JPanel();
        leftInfo.setLayout(new BoxLayout(leftInfo, BoxLayout.Y_AXIS));
        leftInfo.setBackground(CARD_BG);

        connectionBadgeLabel = new JLabel("ĐÃ KẾT NỐI TCP");
        connectionBadgeLabel.setFont(new Font("Segoe UI", Font.BOLD, 11));
        connectionBadgeLabel.setForeground(VALID_BORDER);

        staffInfoLabel = new JLabel(gateName + " - staff@movie.vn");
        staffInfoLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        staffInfoLabel.setForeground(TEXT_PRIMARY);

        leftInfo.add(connectionBadgeLabel);
        leftInfo.add(Box.createVerticalStrut(2));
        leftInfo.add(staffInfoLabel);

        JPanel topActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        topActions.setBackground(CARD_BG);

        JButton reconnectBtn = createSecondaryButton("Kết nối lại");
        reconnectBtn.addActionListener(e -> performQuickReconnect());

        JButton logoutBtn = createSecondaryButton("Thoát ca");
        logoutBtn.addActionListener(e -> performLogout());

        topActions.add(reconnectBtn);
        topActions.add(logoutBtn);

        topBar.add(leftInfo, BorderLayout.CENTER);
        topBar.add(topActions, BorderLayout.EAST);
        panel.add(topBar, BorderLayout.NORTH);

        JPanel centerStack = new JPanel();
        centerStack.setLayout(new BoxLayout(centerStack, BoxLayout.Y_AXIS));
        centerStack.setBackground(BG_DARK);

        JPanel scanBox = new JPanel(new BorderLayout(8, 8));
        scanBox.setBackground(CARD_BG);
        scanBox.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(12, 14, 12, 14)
        ));
        scanBox.setAlignmentX(Component.CENTER_ALIGNMENT);
        scanBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 105));

        JPanel scanHeader = new JPanel(new BorderLayout());
        scanHeader.setBackground(CARD_BG);
        JLabel scanPrompt = new JLabel("NHẬP HOẶC QUÉT MÃ VÉ (NHẤN ENTER)");
        scanPrompt.setFont(new Font("Segoe UI", Font.BOLD, 11));
        scanPrompt.setForeground(GOLD_ACCENT);

        JPanel inputTools = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        inputTools.setBackground(CARD_BG);

        JButton pasteBtn = createSecondaryButton("Dán mã");
        pasteBtn.addActionListener(e -> pasteTicketFromClipboard());

        JButton clearInputBtn = createSecondaryButton("Xóa ô");
        clearInputBtn.addActionListener(e -> {
            ticketInputField.setText("");
            ticketInputField.requestFocusInWindow();
        });

        inputTools.add(pasteBtn);
        inputTools.add(clearInputBtn);

        scanHeader.add(scanPrompt, BorderLayout.WEST);
        scanHeader.add(inputTools, BorderLayout.EAST);

        ticketInputField = new JTextField();
        ticketInputField.setFont(new Font("Consolas", Font.BOLD, 18));
        ticketInputField.setBackground(INPUT_BG);
        ticketInputField.setForeground(TEXT_PRIMARY);
        ticketInputField.setCaretColor(GOLD_ACCENT);
        ticketInputField.setHorizontalAlignment(SwingConstants.CENTER);
        ticketInputField.setBorder(new CompoundBorder(
                new LineBorder(GOLD_ACCENT, 1, true),
                new EmptyBorder(8, 12, 8, 12)
        ));
        ticketInputField.addActionListener(e -> performVerifyTicket());

        scanButton = new JButton("SOÁT VÉ");
        scanButton.setFont(new Font("Segoe UI", Font.BOLD, 13));
        scanButton.setBackground(GOLD_ACCENT);
        scanButton.setForeground(new Color(17, 24, 39));
        scanButton.setFocusPainted(false);
        scanButton.setBorder(new EmptyBorder(10, 20, 10, 20));
        scanButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        scanButton.addActionListener(e -> performVerifyTicket());

        scanBox.add(scanHeader, BorderLayout.NORTH);
        scanBox.add(ticketInputField, BorderLayout.CENTER);
        scanBox.add(scanButton, BorderLayout.EAST);

        resultCardPanel = new JPanel(new GridBagLayout());
        resultCardPanel.setBackground(CARD_BG);
        resultCardPanel.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 2, true),
                new EmptyBorder(16, 18, 16, 18)
        ));
        resultCardPanel.setAlignmentX(Component.CENTER_ALIGNMENT);
        resultCardPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 165));
        resultCardPanel.setPreferredSize(new Dimension(520, 165));

        JPanel resultInner = new JPanel();
        resultInner.setLayout(new BoxLayout(resultInner, BoxLayout.Y_AXIS));
        resultInner.setOpaque(false);

        resultBadgeLabel = new JLabel("CHỜ QUÉT MÃ VÉ", SwingConstants.CENTER);
        resultBadgeLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));
        resultBadgeLabel.setForeground(TEXT_MUTED);
        resultBadgeLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        resultTitleLabel = new JLabel("Sẵn sàng kiểm tra vé tại " + gateName, SwingConstants.CENTER);
        resultTitleLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
        resultTitleLabel.setForeground(TEXT_PRIMARY);
        resultTitleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        resultDetailLabel = new JLabel("<html><div style='text-align:center;'>Nhập hoặc dán mã vé <b>TK...</b> vào ô phía trên để xác thực.</div></html>", SwingConstants.CENTER);
        resultDetailLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        resultDetailLabel.setForeground(TEXT_MUTED);
        resultDetailLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        resultInner.add(resultBadgeLabel);
        resultInner.add(Box.createVerticalStrut(6));
        resultInner.add(resultTitleLabel);
        resultInner.add(Box.createVerticalStrut(8));
        resultInner.add(resultDetailLabel);
        resultCardPanel.add(resultInner);

        JPanel historyPanel = new JPanel(new BorderLayout(0, 6));
        historyPanel.setBackground(BG_DARK);
        historyPanel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JPanel historyHeader = new JPanel(new BorderLayout());
        historyHeader.setBackground(BG_DARK);

        JLabel historyTitle = new JLabel("LỊCH SỬ SOÁT VÉ TRONG CA");
        historyTitle.setFont(new Font("Segoe UI", Font.BOLD, 11));
        historyTitle.setForeground(TEXT_MUTED);

        JButton clearHistoryBtn = createSecondaryButton("Xóa lịch sử");
        clearHistoryBtn.addActionListener(e -> {
            historyTableModel.setRowCount(0);
            resetResultCard();
        });

        historyHeader.add(historyTitle, BorderLayout.WEST);
        historyHeader.add(clearHistoryBtn, BorderLayout.EAST);

        String[] columns = {"Giờ", "Mã vé", "Trạng thái", "Chi tiết vé / Lý do"};
        historyTableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JTable historyTable = new JTable(historyTableModel) {
            @Override
            public String getToolTipText(java.awt.event.MouseEvent e) {
                Point p = e.getPoint();
                int row = rowAtPoint(p);
                int col = columnAtPoint(p);
                if (row >= 0 && col >= 0) {
                    Object val = getValueAt(row, col);
                    return val != null ? val.toString() : null;
                }
                return null;
            }
        };
        historyTable.setBackground(CARD_BG);
        historyTable.setForeground(TEXT_PRIMARY);
        historyTable.setGridColor(BORDER_COLOR);
        historyTable.setRowHeight(28);
        historyTable.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        historyTable.setAutoResizeMode(JTable.AUTO_RESIZE_LAST_COLUMN);
        historyTable.getColumnModel().getColumn(0).setPreferredWidth(65);
        historyTable.getColumnModel().getColumn(1).setPreferredWidth(145);
        historyTable.getColumnModel().getColumn(2).setPreferredWidth(80);
        historyTable.getColumnModel().getColumn(3).setPreferredWidth(230);

        JTableHeader header = historyTable.getTableHeader();
        header.setBackground(INPUT_BG);
        header.setForeground(GOLD_ACCENT);
        header.setFont(new Font("Segoe UI", Font.BOLD, 11));
        ((DefaultTableCellRenderer) header.getDefaultRenderer()).setHorizontalAlignment(SwingConstants.CENTER);

        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(SwingConstants.CENTER);
        historyTable.getColumnModel().getColumn(0).setCellRenderer(centerRenderer);
        historyTable.getColumnModel().getColumn(1).setCellRenderer(centerRenderer);
        historyTable.getColumnModel().getColumn(3).setCellRenderer(centerRenderer);

        historyTable.getColumnModel().getColumn(2).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                setHorizontalAlignment(SwingConstants.CENTER);
                String status = String.valueOf(value);
                c.setForeground("HỢP LỆ".equals(status) ? VALID_BORDER : ERROR_BORDER);
                setFont(getFont().deriveFont(Font.BOLD));
                return c;
            }
        });

        JScrollPane scrollPane = new JScrollPane(historyTable);
        scrollPane.getViewport().setBackground(CARD_BG);
        scrollPane.setBorder(new LineBorder(BORDER_COLOR, 1, true));

        historyPanel.add(historyHeader, BorderLayout.NORTH);
        historyPanel.add(scrollPane, BorderLayout.CENTER);

        centerStack.add(scanBox);
        centerStack.add(Box.createVerticalStrut(12));
        centerStack.add(resultCardPanel);
        centerStack.add(Box.createVerticalStrut(12));
        centerStack.add(historyPanel);

        panel.add(centerStack, BorderLayout.CENTER);
        return panel;
    }

    private void pasteTicketFromClipboard() {
        try {
            String clip = (String) Toolkit.getDefaultToolkit()
                    .getSystemClipboard().getData(DataFlavor.stringFlavor);
            if (clip != null && !clip.isBlank()) {
                ticketInputField.setText(clip.trim().toUpperCase());
                ticketInputField.requestFocusInWindow();
            }
        } catch (Exception ignored) {
            ticketInputField.requestFocusInWindow();
        }
    }

    private void performPingServer() {
        String host = hostField.getText().trim();
        int port;
        try {
            port = Integer.parseInt(portField.getText().trim());
        } catch (NumberFormatException ex) {
            setLoginStatus("Cổng (Port) phải là số nguyên hợp lệ.", true);
            return;
        }

        testConnButton.setEnabled(false);
        setLoginStatus("Đang kiểm tra kết nối tới " + host + ":" + port + " ...", false);

        networkExecutor.submit(() -> {
            try (Socket testSocket = new Socket()) {
                testSocket.connect(new InetSocketAddress(host, port), CONNECT_TIMEOUT_MS);
                SwingUtilities.invokeLater(() -> {
                    testConnButton.setEnabled(true);
                    setLoginStatus("Máy chủ " + host + ":" + port + " đang hoạt động tốt!", false);
                });
            } catch (IOException ex) {
                SwingUtilities.invokeLater(() -> {
                    testConnButton.setEnabled(true);
                    setLoginStatus("Không thể kết nối tới " + host + ":" + port + " (Server chưa bật).", true);
                });
            }
        });
    }

    private void performQuickReconnect() {
        connectionBadgeLabel.setText("ĐANG KẾT NỐI LẠI...");
        connectionBadgeLabel.setForeground(GOLD_ACCENT);
        performConnectAndLogin();
    }

    private void performConnectAndLogin() {
        String host = hostField.getText().trim();
        String portText = portField.getText().trim();
        String email = emailField.getText().trim();
        String password = new String(passwordField.getPassword()).trim();

        if (host.isEmpty() || portText.isEmpty() || email.isEmpty() || password.isEmpty()) {
            setLoginStatus("Vui lòng nhập đầy đủ thông tin tài khoản STAFF.", true);
            return;
        }

        int port;
        try {
            port = Integer.parseInt(portText);
        } catch (NumberFormatException ex) {
            setLoginStatus("Cổng (Port) phải là số nguyên hợp lệ.", true);
            return;
        }

        String command = "LOGIN|" + email + "|" + password;
        if (command.length() > MAX_LINE_LENGTH) {
            setLoginStatus("Dữ liệu nhập vượt quá 256 ký tự.", true);
            return;
        }

        loginButton.setEnabled(false);
        setLoginStatus("Đang kết nối tới " + host + ":" + port + " ...", false);

        networkExecutor.submit(() -> {
            try {
                closeSocketQuietly();
                Socket s = new Socket();
                s.connect(new InetSocketAddress(host, port), CONNECT_TIMEOUT_MS);
                s.setSoTimeout(READ_TIMEOUT_MS);

                PrintWriter writer = new PrintWriter(
                        new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8), true);
                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));

                writer.println(command);
                String response = reader.readLine();

                if (response == null) {
                    closeSocketQuietly();
                    SwingUtilities.invokeLater(() -> {
                        loginButton.setEnabled(true);
                        setLoginStatus("Server đã đóng kết nối (sai quá 3 lần hoặc quá thời gian chờ).", true);
                    });
                    return;
                }

                if ("OK|STAFF".equals(response)) {
                    this.socket = s;
                    this.out = writer;
                    this.in = reader;
                    this.currentHost = host;
                    this.currentPort = port;

                    SwingUtilities.invokeLater(() -> {
                        loginButton.setEnabled(true);
                        connectionBadgeLabel.setText("ĐÃ KẾT NỐI " + host + ":" + port);
                        connectionBadgeLabel.setForeground(VALID_BORDER);
                        staffInfoLabel.setText(gateName + " - " + email);
                        resetResultCard();
                        cardLayout.show(rootContainer, "SCANNER");
                        ticketInputField.requestFocusInWindow();
                    });
                } else {
                    this.socket = s;
                    this.out = writer;
                    this.in = reader;
                    String friendlyErr = mapFriendlyError(response);
                    SwingUtilities.invokeLater(() -> {
                        loginButton.setEnabled(true);
                        setLoginStatus(friendlyErr, true);
                    });
                }
            } catch (ConnectException ex) {
                SwingUtilities.invokeLater(() -> {
                    loginButton.setEnabled(true);
                    setLoginStatus("Không thể kết nối tới Server (Server chưa bật hoặc sai cổng).", true);
                });
            } catch (SocketTimeoutException ex) {
                SwingUtilities.invokeLater(() -> {
                    loginButton.setEnabled(true);
                    setLoginStatus("Quá thời gian chờ phản hồi từ máy chủ.", true);
                });
            } catch (IOException ex) {
                SwingUtilities.invokeLater(() -> {
                    loginButton.setEnabled(true);
                    setLoginStatus("Lỗi kết nối mạng: " + ex.getMessage(), true);
                });
            }
        });
    }

    private void performVerifyTicket() {
        String ticketCode = ticketInputField.getText().trim().toUpperCase();
        if (ticketCode.isEmpty()) {
            ticketInputField.requestFocusInWindow();
            return;
        }

        String command = "VERIFY|" + ticketCode;
        if (command.length() > MAX_LINE_LENGTH) {
            showRejectedResult(ticketCode, "Mã vé vượt quá 256 ký tự.");
            return;
        }

        scanButton.setEnabled(false);
        ticketInputField.setText("");

        networkExecutor.submit(() -> {
            try {
                if (out == null || in == null || socket == null || socket.isClosed()) {
                    throw new IOException("Kết nối tới Server đã bị ngắt.");
                }

                out.println(command);
                String response = in.readLine();

                if (response == null) {
                    throw new IOException("Server đã đóng kết nối (hết phiên chờ 60 giây).");
                }

                SwingUtilities.invokeLater(() -> {
                    scanButton.setEnabled(true);
                    if (response.startsWith("OK|")) {
                        String[] parts = response.split("\\|");
                        String movie = parts.length >= 2 ? parts[1] : "N/A";
                        String seat  = parts.length >= 3 ? parts[2] : "N/A";
                        String time  = parts.length >= 4 ? parts[3] : "N/A";
                        showValidResult(ticketCode, movie, seat, time);
                    } else {
                        String errMsg = mapFriendlyError(response);
                        showRejectedResult(ticketCode, errMsg);
                        if ("ERR|TIMEOUT".equals(response)) {
                            handleUnexpectedDisconnect("Phiên làm việc hết hạn do không hoạt động quá 60 giây.");
                        }
                    }
                    ticketInputField.requestFocusInWindow();
                });

            } catch (IOException ex) {
                SwingUtilities.invokeLater(() -> {
                    scanButton.setEnabled(true);
                    handleUnexpectedDisconnect(ex.getMessage());
                });
            }
        });
    }

    private void performLogout() {
        networkExecutor.submit(() -> {
            try {
                if (out != null && socket != null && !socket.isClosed()) {
                    out.println("QUIT");
                    in.readLine();
                }
            } catch (IOException ignored) {
            } finally {
                closeSocketQuietly();
                SwingUtilities.invokeLater(() -> {
                    setLoginStatus("Đã đăng xuất khỏi trạm soát vé.", false);
                    cardLayout.show(rootContainer, "LOGIN");
                });
            }
        });
    }

    private void handleUnexpectedDisconnect(String reason) {
        closeSocketQuietly();
        connectionBadgeLabel.setText("MẤT KẾT NỐI SERVER");
        connectionBadgeLabel.setForeground(ERROR_BORDER);

        int choice = JOptionPane.showConfirmDialog(
                this,
                "Kết nối tới Server bị gián đoạn:\n" + reason + "\n\nBạn có muốn kết nối lại ngay không?",
                "Mất kết nối TCP",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (choice == JOptionPane.YES_OPTION) {
            performQuickReconnect();
        }
    }

    private void showValidResult(String ticketCode, String movie, String seat, String time) {
        resultCardPanel.setBackground(VALID_BG);
        resultCardPanel.setBorder(new CompoundBorder(
                new LineBorder(VALID_BORDER, 2, true),
                new EmptyBorder(16, 18, 16, 18)
        ));
        resultBadgeLabel.setText("VÉ HỢP LỆ - CHO PHÉP VÀO RẠP");
        resultBadgeLabel.setForeground(new Color(167, 243, 208));

        resultTitleLabel.setText("Ghế " + seat + " - " + movie);
        resultTitleLabel.setForeground(Color.WHITE);

        resultDetailLabel.setText("<html><div style='text-align:center;'>Suất chiếu: <b>" + time + "</b> &nbsp;|&nbsp; Mã vé: <span style='font-family:Consolas;'>" + ticketCode + "</span></div></html>");
        resultDetailLabel.setForeground(new Color(209, 250, 229));

        addHistoryRow(ticketCode, "HỢP LỆ", "Ghế " + seat + " - " + movie);
    }

    private void showRejectedResult(String ticketCode, String message) {
        resultCardPanel.setBackground(ERROR_BG);
        resultCardPanel.setBorder(new CompoundBorder(
                new LineBorder(ERROR_BORDER, 2, true),
                new EmptyBorder(16, 18, 16, 18)
        ));
        resultBadgeLabel.setText("TỪ CHỐI VÀO RẠP");
        resultBadgeLabel.setForeground(new Color(254, 202, 202));

        resultTitleLabel.setText(message);
        resultTitleLabel.setForeground(Color.WHITE);

        resultDetailLabel.setText("<html><div style='text-align:center;'>Mã vé kiểm tra: <b style='font-family:Consolas;'>" + ticketCode + "</b></div></html>");
        resultDetailLabel.setForeground(new Color(254, 226, 226));

        addHistoryRow(ticketCode, "TỪ CHỐI", message);
    }

    private void resetResultCard() {
        resultCardPanel.setBackground(CARD_BG);
        resultCardPanel.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 2, true),
                new EmptyBorder(16, 18, 16, 18)
        ));
        resultBadgeLabel.setText("CHỜ QUÉT MÃ VÉ");
        resultBadgeLabel.setForeground(TEXT_MUTED);
        resultTitleLabel.setText("Sẵn sàng kiểm tra vé tại " + gateName);
        resultTitleLabel.setForeground(TEXT_PRIMARY);
        resultDetailLabel.setText("<html><div style='text-align:center;'>Nhập hoặc dán mã vé <b>TK...</b> vào ô phía trên để xác thực.</div></html>");
        resultDetailLabel.setForeground(TEXT_MUTED);
    }

    private void addHistoryRow(String ticketCode, String status, String info) {
        String now = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        historyTableModel.insertRow(0, new Object[]{now, ticketCode, status, info});
    }

    private void setLoginStatus(String msg, boolean isError) {
        loginStatusLabel.setText("<html>" + msg + "</html>");
        loginStatusLabel.setForeground(isError ? ERROR_BORDER : VALID_BORDER);
    }

    private JButton createSecondaryButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 11));
        btn.setBackground(INPUT_BG);
        btn.setForeground(TEXT_PRIMARY);
        btn.setFocusPainted(false);
        btn.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(5, 10, 5, 10)
        ));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private JTextField createStyledTextField(String initialText) {
        JTextField tf = new JTextField(initialText);
        styleInputComponent(tf);
        return tf;
    }

    private void styleInputComponent(JTextField field) {
        field.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        field.setBackground(INPUT_BG);
        field.setForeground(TEXT_PRIMARY);
        field.setCaretColor(GOLD_ACCENT);
        field.setBorder(new CompoundBorder(
                new LineBorder(BORDER_COLOR, 1, true),
                new EmptyBorder(8, 10, 8, 10)
        ));
    }

    private JPanel wrapField(String labelText, JComponent field) {
        JPanel p = new JPanel(new BorderLayout(0, 4));
        p.setBackground(CARD_BG);
        JLabel lbl = new JLabel(labelText);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lbl.setForeground(TEXT_MUTED);
        p.add(lbl, BorderLayout.NORTH);
        p.add(field, BorderLayout.CENTER);
        return p;
    }

    private String mapFriendlyError(String response) {
        String code = response.startsWith("ERR|") ? response.substring(4) : response;
        return switch (code) {
            case "AUTH_FAILED"   -> "Sai thông tin đăng nhập (hoặc tài khoản đã bị khóa).";
            case "FORBIDDEN"     -> "Tài khoản không có quyền soát vé (yêu cầu STAFF).";
            case "NOT_LOGGED_IN" -> "Vui lòng đăng nhập trước khi quét vé.";
            case "NOT_FOUND"     -> "Không tìm thấy vé trong hệ thống.";
            case "NOT_PAID"      -> "Vé chưa thanh toán hoặc đơn đã bị hủy.";
            case "SHOW_ENDED"    -> "Suất chiếu đã kết thúc hoặc bị hủy.";
            case "ALREADY_USED"  -> "Vé này đã được sử dụng trước đó!";
            case "BAD_REQUEST"   -> "Yêu cầu không hợp lệ hoặc vượt quá 256 ký tự.";
            case "TIMEOUT"       -> "Kết nối đã đóng do không hoạt động quá 60 giây.";
            case "SERVER_ERROR"  -> "Lỗi hệ thống máy chủ (CSDL gặp sự cố).";
            default              -> "Lỗi từ máy chủ: " + response;
        };
    }

    private void closeSocketQuietly() {
        try { if (in != null) in.close(); } catch (IOException ignored) {}
        try { if (out != null) out.close(); } catch (Exception ignored) {}
        try { if (socket != null) socket.close(); } catch (IOException ignored) {}
        in = null;
        out = null;
        socket = null;
    }

    private void disconnectAndExit() {
        networkExecutor.submit(() -> {
            try {
                if (out != null && socket != null && !socket.isClosed()) {
                    out.println("QUIT");
                }
            } catch (Exception ignored) {
            } finally {
                closeSocketQuietly();
                networkExecutor.shutdownNow();
                System.exit(0);
            }
        });
    }

    public static void main(String[] args) {
        String host = "127.0.0.1";
        int port = 9090;
        String gateName = "Cổng 1";
        int clientIndex = 0;

        Properties props = new Properties();
        try (InputStream is = Main.class.getClassLoader().getResourceAsStream("config.properties")) {
            if (is != null) {
                props.load(is);
                host = props.getProperty("server.host", host).trim();
                port = Integer.parseInt(props.getProperty("server.port", String.valueOf(port)).trim());
            }
        } catch (Exception ignored) {}

        if (args.length >= 1 && !args[0].isBlank()) {
            host = args[0].trim();
        }
        if (args.length >= 2) {
            try {
                port = Integer.parseInt(args[1].trim());
            } catch (NumberFormatException ignored) {}
        }
        if (args.length >= 3 && !args[2].isBlank()) {
            gateName = args[2].trim();
            if (gateName.endsWith("2")) clientIndex = 1;
            else if (gateName.endsWith("3")) clientIndex = 2;
        }

        final String finalHost = host;
        final int finalPort = port;
        final String finalGate = gateName;
        final int finalIndex = clientIndex;

        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            } catch (Exception ignored) {}

            Main app = new Main(finalHost, finalPort, finalGate);
            Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
            int availableWidth = screen.width - 40;
            int stepX = Math.max(220, (availableWidth - app.getWidth()) / 2);
            int x = 20 + finalIndex * stepX;
            int y = Math.max(30, (screen.height - app.getHeight()) / 2);
            app.setLocation(x, y);
            app.setVisible(true);
        });
    }
}
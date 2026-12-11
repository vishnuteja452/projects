package com.droplink.ui;

import com.droplink.model.Device;
import com.droplink.model.TransferRequest;
import com.droplink.network.FileTransferServer;
import com.droplink.service.DeviceService;
import com.droplink.service.HistoryService;
import com.droplink.service.SettingsService;
import com.droplink.service.TransferService;
import com.droplink.ui.components.IconFactory;
import com.droplink.util.NetworkUtils;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.RoundRectangle2D;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Main application window with dark navy sidebar navigation and CardLayout content panels.
 */
public class MainFrame extends JFrame implements TransferService.TransferObserver {

    private static final String PAGE_DASHBOARD = "Dashboard";
    private static final String PAGE_SEND = "Send Files";
    private static final String PAGE_RECEIVE = "Receive Files";
    private static final String PAGE_DEVICES = "Nearby Devices";
    private static final String PAGE_HISTORY = "Transfer History";
    private static final String PAGE_SETTINGS = "Settings";

    private final TransferService transferService;
    private final DeviceService deviceService;

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentArea = new JPanel(cardLayout);
    private final Map<String, NavButton> navButtons = new LinkedHashMap<>();

    private final DashboardPanel dashboardPanel;
    private final SendPanel sendPanel;
    private final ReceivePanel receivePanel;
    private final DevicesPanel devicesPanel;
    private final HistoryPanel historyPanel;
    private final SettingsPanel settingsPanel;

    private final JLabel sidebarServerStatus = new JLabel();
    private final JLabel sidebarIpLabel = new JLabel();
    private String activePage = PAGE_DASHBOARD;

    public MainFrame(SettingsService settingsService,
                     HistoryService historyService,
                     DeviceService deviceService,
                     TransferService transferService) {
        super("DropLink");
        this.transferService = transferService;
        this.deviceService = deviceService;

        setSize(1200, 760);
        setMinimumSize(new Dimension(960, 640));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);

        dashboardPanel = new DashboardPanel(
                transferService, historyService, settingsService,
                () -> showPage(PAGE_SEND),
                () -> showPage(PAGE_RECEIVE)
        );
        sendPanel = new SendPanel(transferService, deviceService);
        receivePanel = new ReceivePanel(transferService, settingsService);
        devicesPanel = new DevicesPanel(deviceService, transferService, this::openSendForDevice);
        historyPanel = new HistoryPanel(historyService);
        settingsPanel = new SettingsPanel(settingsService, transferService, this::applyThemeAcrossPanels);

        contentArea.add(dashboardPanel, PAGE_DASHBOARD);
        contentArea.add(sendPanel, PAGE_SEND);
        contentArea.add(receivePanel, PAGE_RECEIVE);
        contentArea.add(devicesPanel, PAGE_DEVICES);
        contentArea.add(historyPanel, PAGE_HISTORY);
        contentArea.add(settingsPanel, PAGE_SETTINGS);

        JPanel root = new JPanel(new BorderLayout());
        root.add(buildSidebar(), BorderLayout.WEST);
        root.add(contentArea, BorderLayout.CENTER);
        setContentPane(root);

        transferService.addObserver(this);
        deviceService.addListener(() -> SwingUtilities.invokeLater(() -> {
            devicesPanel.refreshData();
            sendPanel.refreshDevices();
        }));
        historyService.addListener(() -> SwingUtilities.invokeLater(() -> {
            historyPanel.refreshData();
            dashboardPanel.refreshData();
        }));
        transferService.setIncomingTransferHandler(this::promptIncomingTransfer);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                transferService.shutdown();
                dispose();
                System.exit(0);
            }
        });

        showPage(PAGE_DASHBOARD);
        updateSidebarStatus();
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(ThemeManager.SIDEBAR_BG);
        sidebar.setPreferredSize(new Dimension(232, 760));
        sidebar.setBorder(new EmptyBorder(18, 14, 18, 14));

        // Logo header
        JPanel brandPanel = new JPanel(new BorderLayout(10, 0));
        brandPanel.setOpaque(false);
        brandPanel.setBorder(new EmptyBorder(4, 6, 20, 6));
        JLabel logoIcon = new JLabel(IconFactory.create(IconFactory.Kind.LOGO, 32, ThemeManager.ACCENT_BLUE));
        JPanel brandText = new JPanel(new GridLayout(2, 1));
        brandText.setOpaque(false);
        JLabel appTitle = new JLabel("DropLink");
        appTitle.setFont(ThemeManager.fontSemiBold(18));
        appTitle.setForeground(Color.WHITE);
        JLabel appSub = new JLabel("LAN File Sharing");
        appSub.setFont(ThemeManager.fontRegular(11));
        appSub.setForeground(ThemeManager.SIDEBAR_MUTED);
        brandText.add(appTitle);
        brandText.add(appSub);
        brandPanel.add(logoIcon, BorderLayout.WEST);
        brandPanel.add(brandText, BorderLayout.CENTER);

        // Navigation items
        JPanel navList = new JPanel();
        navList.setLayout(new BoxLayout(navList, BoxLayout.Y_AXIS));
        navList.setOpaque(false);

        addNavButton(navList, PAGE_DASHBOARD, IconFactory.Kind.DASHBOARD);
        addNavButton(navList, PAGE_SEND, IconFactory.Kind.SEND);
        addNavButton(navList, PAGE_RECEIVE, IconFactory.Kind.RECEIVE);
        addNavButton(navList, PAGE_DEVICES, IconFactory.Kind.DEVICES);
        addNavButton(navList, PAGE_HISTORY, IconFactory.Kind.HISTORY);
        addNavButton(navList, PAGE_SETTINGS, IconFactory.Kind.SETTINGS);

        // Bottom live status card
        JPanel statusFooter = new JPanel(new GridLayout(2, 1, 0, 3));
        statusFooter.setBackground(new Color(31, 41, 55));
        statusFooter.setBorder(new EmptyBorder(10, 12, 10, 12));
        sidebarServerStatus.setFont(ThemeManager.fontSemiBold(12));
        sidebarIpLabel.setFont(ThemeManager.fontRegular(11));
        sidebarIpLabel.setForeground(ThemeManager.SIDEBAR_MUTED);
        statusFooter.add(sidebarServerStatus);
        statusFooter.add(sidebarIpLabel);

        sidebar.add(brandPanel, BorderLayout.NORTH);
        sidebar.add(navList, BorderLayout.CENTER);
        sidebar.add(statusFooter, BorderLayout.SOUTH);
        return sidebar;
    }

    private void addNavButton(JPanel container, String name, IconFactory.Kind iconKind) {
        NavButton btn = new NavButton(name, iconKind);
        btn.addActionListener(e -> showPage(name));
        navButtons.put(name, btn);
        container.add(btn);
        container.add(Box.createVerticalStrut(6));
    }

    public void showPage(String pageName) {
        this.activePage = pageName;
        for (Map.Entry<String, NavButton> entry : navButtons.entrySet()) {
            entry.getValue().setActive(entry.getKey().equals(pageName));
        }
        cardLayout.show(contentArea, pageName);
        refreshAllViews();
    }

    private void openSendForDevice(Device device) {
        sendPanel.selectDevice(device);
        showPage(PAGE_SEND);
    }

    private void refreshAllViews() {
        dashboardPanel.refreshData();
        sendPanel.refreshTransfers();
        receivePanel.refreshData();
        devicesPanel.refreshData();
        if (PAGE_HISTORY.equals(activePage)) {
            historyPanel.refreshData();
        }
        if (PAGE_SETTINGS.equals(activePage)) {
            settingsPanel.refreshData();
        }
        updateSidebarStatus();
    }

    private void applyThemeAcrossPanels() {
        dashboardPanel.refreshTheme();
        sendPanel.refreshTheme();
        receivePanel.refreshTheme();
        devicesPanel.refreshTheme();
        historyPanel.refreshTheme();
        settingsPanel.refreshTheme();
        refreshAllViews();
        SwingUtilities.updateComponentTreeUI(this);
    }

    private void updateSidebarStatus() {
        boolean running = transferService.isServerRunning();
        sidebarServerStatus.setText(running
                ? "● Receiver ON  :" + transferService.getServerPort()
                : "● Receiver OFF");
        sidebarServerStatus.setForeground(running ? new Color(74, 222, 128) : new Color(248, 113, 113));
        sidebarIpLabel.setText("IP: " + NetworkUtils.getPrimaryLocalIpAddress());
    }

    private FileTransferServer.ApprovalDecision promptIncomingTransfer(TransferRequest request, Path defaultDest) {
        AtomicReference<FileTransferServer.ApprovalDecision> ref =
                new AtomicReference<>(FileTransferServer.ApprovalDecision.rejected());
        try {
            SwingUtilities.invokeAndWait(() -> {
                toFront();
                ref.set(IncomingTransferDialog.showDialog(this, request, defaultDest));
            });
        } catch (Exception e) {
            return FileTransferServer.ApprovalDecision.rejected();
        }
        return ref.get();
    }

    @Override
    public void onTransfersChanged() {
        SwingUtilities.invokeLater(() -> {
            dashboardPanel.refreshData();
            sendPanel.refreshTransfers();
            receivePanel.refreshData();
            updateSidebarStatus();
        });
    }

    @Override
    public void onServerStatusChanged(boolean running, int port) {
        SwingUtilities.invokeLater(() -> {
            dashboardPanel.refreshData();
            receivePanel.refreshData();
            settingsPanel.refreshData();
            updateSidebarStatus();
        });
    }

    @Override
    public void onDiscoveryMessage(String message) {
        SwingUtilities.invokeLater(() -> devicesPanel.setDiscoveryNote(message));
    }

    private static final class NavButton extends JButton {
        private boolean active = false;
        private boolean hovered = false;

        NavButton(String text, IconFactory.Kind kind) {
            super(text, IconFactory.create(kind, 16, ThemeManager.SIDEBAR_TEXT));
            setHorizontalAlignment(SwingConstants.LEFT);
            setIconTextGap(12);
            setFont(ThemeManager.fontSemiBold(13));
            setForeground(ThemeManager.SIDEBAR_TEXT);
            setBorder(new EmptyBorder(10, 14, 10, 14));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
            setFocusPainted(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseEntered(java.awt.event.MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(java.awt.event.MouseEvent e) {
                    hovered = false;
                    repaint();
                }
            });
        }

        void setActive(boolean active) {
            this.active = active;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (active || hovered) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(active ? ThemeManager.SIDEBAR_ACTIVE : ThemeManager.SIDEBAR_HOVER);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 10, 10));
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }
}

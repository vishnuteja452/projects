package com.droplink.ui;

import com.droplink.model.HistoryEntry;
import com.droplink.model.Transfer;
import com.droplink.service.HistoryService;
import com.droplink.service.SettingsService;
import com.droplink.service.TransferService;
import com.droplink.ui.components.IconFactory;
import com.droplink.ui.components.ModernButton;
import com.droplink.ui.components.RoundedPanel;
import com.droplink.ui.components.TransferCard;
import com.droplink.util.FormatUtils;
import com.droplink.util.NetworkUtils;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.List;

/**
 * Dashboard screen displaying live network status, server state, statistics, quick actions, and recent transfers.
 */
public class DashboardPanel extends JPanel {

    private final TransferService transferService;
    private final HistoryService historyService;
    private final SettingsService settingsService;
    private final Runnable onQuickSend;
    private final Runnable onQuickReceive;

    private final JLabel titleLabel = new JLabel("DropLink Dashboard");
    private final JLabel subtitleLabel = new JLabel();
    private final RoundedPanel noticeBanner = new RoundedPanel(new BorderLayout(10, 0), 10);
    private final JLabel noticeText = new JLabel(
            "Security Notice: Transfers use plain TCP on your local network and are unencrypted in v1.0. Accept transfers only from trusted devices.");

    private final JLabel ipValueLabel = new JLabel();
    private final JLabel netStatusLabel = new JLabel();
    private final JLabel serverValueLabel = new JLabel();
    private final JLabel serverSubLabel = new JLabel();
    private final JLabel activeValueLabel = new JLabel();
    private final JLabel completedValueLabel = new JLabel();

    private final ModernButton toggleServerBtn = new ModernButton("Stop Server", ModernButton.Style.SECONDARY);
    private final JPanel recentListPanel = new JPanel();
    private final JLabel recentHeaderLabel = new JLabel("Recent & Active Transfers");

    private final RoundedPanel[] statCards = new RoundedPanel[4];

    public DashboardPanel(TransferService transferService,
                          HistoryService historyService,
                          SettingsService settingsService,
                          Runnable onQuickSend,
                          Runnable onQuickReceive) {
        this.transferService = transferService;
        this.historyService = historyService;
        this.settingsService = settingsService;
        this.onQuickSend = onQuickSend;
        this.onQuickReceive = onQuickReceive;

        setLayout(new BorderLayout(16, 16));
        setBorder(new EmptyBorder(20, 24, 20, 24));

        // Top header + quick action buttons
        JPanel topSection = new JPanel(new BorderLayout(12, 12));
        topSection.setOpaque(false);

        JPanel titleBox = new JPanel(new GridLayout(2, 1, 0, 2));
        titleBox.setOpaque(false);
        titleLabel.setFont(ThemeManager.fontSemiBold(22));
        subtitleLabel.setFont(ThemeManager.fontRegular(13));
        titleBox.add(titleLabel);
        titleBox.add(subtitleLabel);

        JPanel quickActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        quickActions.setOpaque(false);

        ModernButton sendBtn = new ModernButton("Quick Send", ModernButton.Style.PRIMARY);
        sendBtn.addActionListener(e -> onQuickSend.run());

        ModernButton receiveBtn = new ModernButton("Quick Receive", ModernButton.Style.SECONDARY);
        receiveBtn.addActionListener(e -> onQuickReceive.run());

        toggleServerBtn.addActionListener(e -> toggleServer());

        quickActions.add(toggleServerBtn);
        quickActions.add(receiveBtn);
        quickActions.add(sendBtn);

        JPanel headerRow = new JPanel(new BorderLayout(12, 0));
        headerRow.setOpaque(false);
        headerRow.add(titleBox, BorderLayout.CENTER);
        headerRow.add(quickActions, BorderLayout.EAST);

        // Security banner
        noticeBanner.setBorder(new EmptyBorder(10, 14, 10, 14));
        JLabel shieldIcon = new JLabel(IconFactory.create(IconFactory.Kind.SHIELD, 18, ThemeManager.ACCENT_BLUE));
        noticeText.setFont(ThemeManager.fontRegular(12));
        noticeBanner.add(shieldIcon, BorderLayout.WEST);
        noticeBanner.add(noticeText, BorderLayout.CENTER);

        // Stat cards grid
        JPanel statsGrid = new JPanel(new GridLayout(1, 4, 14, 0));
        statsGrid.setOpaque(false);
        statCards[0] = createStatCard("Local IP Address", ipValueLabel, netStatusLabel);
        statCards[1] = createStatCard("Receiving Server", serverValueLabel, serverSubLabel);
        statCards[2] = createStatCard("Active Transfers", activeValueLabel, new JLabel("Live sessions"));
        statCards[3] = createStatCard("Completed Transfers", completedValueLabel, new JLabel("Verified via SHA-256"));
        for (RoundedPanel card : statCards) {
            statsGrid.add(card);
        }

        topSection.add(headerRow, BorderLayout.NORTH);
        topSection.add(noticeBanner, BorderLayout.CENTER);
        topSection.add(statsGrid, BorderLayout.SOUTH);

        // Recent transfers area
        JPanel centerSection = new JPanel(new BorderLayout(0, 10));
        centerSection.setOpaque(false);
        recentHeaderLabel.setFont(ThemeManager.fontSemiBold(15));

        recentListPanel.setLayout(new BoxLayout(recentListPanel, BoxLayout.Y_AXIS));
        recentListPanel.setOpaque(false);

        JScrollPane scrollPane = new JScrollPane(recentListPanel);
        scrollPane.setBorder(null);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);

        centerSection.add(recentHeaderLabel, BorderLayout.NORTH);
        centerSection.add(scrollPane, BorderLayout.CENTER);

        add(topSection, BorderLayout.NORTH);
        add(centerSection, BorderLayout.CENTER);

        refreshTheme();
        refreshData();
    }

    private RoundedPanel createStatCard(String caption, JLabel valueLabel, JLabel subLabel) {
        RoundedPanel card = new RoundedPanel(new GridLayout(3, 1, 0, 4), 12);
        card.setBorder(new EmptyBorder(14, 16, 14, 16));
        JLabel cap = new JLabel(caption);
        cap.setFont(ThemeManager.fontRegular(12));
        cap.setForeground(ThemeManager.textSecondary());

        valueLabel.setFont(ThemeManager.fontSemiBold(18));
        subLabel.setFont(ThemeManager.fontRegular(12));

        card.add(cap);
        card.add(valueLabel);
        card.add(subLabel);
        return card;
    }

    private void toggleServer() {
        try {
            if (transferService.isServerRunning()) {
                transferService.stopServer();
            } else {
                transferService.startServer();
            }
            refreshData();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Server Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    public void refreshData() {
        String deviceName = settingsService.getConfig().getDeviceName();
        subtitleLabel.setText("Device: " + deviceName + "  •  Direct peer-to-peer LAN file sharing");

        boolean connected = NetworkUtils.isNetworkConnected();
        String localIp = NetworkUtils.getPrimaryLocalIpAddress();
        ipValueLabel.setText(localIp);
        netStatusLabel.setText(connected ? "LAN Connected" : "Local / Offline");
        netStatusLabel.setForeground(connected ? ThemeManager.SUCCESS_GREEN : ThemeManager.WARNING_AMBER);

        boolean serverRunning = transferService.isServerRunning();
        serverValueLabel.setText(serverRunning ? "Listening" : "Stopped");
        serverValueLabel.setForeground(serverRunning ? ThemeManager.SUCCESS_GREEN : ThemeManager.DANGER_RED);
        serverSubLabel.setText(serverRunning
                ? "TCP Port " + transferService.getServerPort()
                : "Not accepting incoming files");
        toggleServerBtn.setText(serverRunning ? "Stop Receiver" : "Start Receiver");

        int activeCount = transferService.getActiveTransferCount();
        activeValueLabel.setText(String.valueOf(activeCount));
        activeValueLabel.setForeground(activeCount > 0 ? ThemeManager.ACCENT_BLUE : ThemeManager.textPrimary());

        long completedCount = historyService.getCompletedCount();
        completedValueLabel.setText(String.valueOf(completedCount));
        completedValueLabel.setForeground(ThemeManager.textPrimary());

        rebuildRecentTransfers();
    }

    private void rebuildRecentTransfers() {
        recentListPanel.removeAll();
        List<Transfer> sessionTransfers = transferService.getTransfers();

        if (!sessionTransfers.isEmpty()) {
            int limit = Math.min(8, sessionTransfers.size());
            for (int i = 0; i < limit; i++) {
                Transfer t = sessionTransfers.get(i);
                TransferCard card = new TransferCard(t, () -> transferService.cancelTransfer(t.getTransferId()));
                recentListPanel.add(card);
                recentListPanel.add(Box.createVerticalStrut(10));
            }
        } else {
            List<HistoryEntry> history = historyService.getAllEntries();
            if (history.isEmpty()) {
                RoundedPanel emptyCard = new RoundedPanel(new BorderLayout(), 12);
                emptyCard.setBorder(new EmptyBorder(24, 18, 24, 18));
                JLabel emptyLabel = new JLabel("No transfers yet. Use Quick Send or Quick Receive to get started.");
                emptyLabel.setForeground(ThemeManager.textSecondary());
                emptyCard.add(emptyLabel, BorderLayout.CENTER);
                recentListPanel.add(emptyCard);
            } else {
                int limit = Math.min(6, history.size());
                for (int i = 0; i < limit; i++) {
                    HistoryEntry entry = history.get(i);
                    recentListPanel.add(createHistorySummaryCard(entry));
                    recentListPanel.add(Box.createVerticalStrut(8));
                }
            }
        }

        recentListPanel.revalidate();
        recentListPanel.repaint();
    }

    private RoundedPanel createHistorySummaryCard(HistoryEntry entry) {
        RoundedPanel card = new RoundedPanel(new BorderLayout(10, 4), 12);
        card.setBorder(new EmptyBorder(10, 14, 10, 14));
        card.setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE, 66));

        String filesSummary = entry.getFileNames().isEmpty()
                ? entry.getFileCount() + " file(s)"
                : entry.getFileNames().get(0) + (entry.getFileCount() > 1 ? " +" + (entry.getFileCount() - 1) : "");
        JLabel leftTop = new JLabel(entry.getDirection().getDisplayName() + ": " + filesSummary);
        leftTop.setFont(ThemeManager.fontSemiBold(13));
        leftTop.setForeground(ThemeManager.textPrimary());

        JLabel leftBottom = new JLabel(entry.getRemoteDeviceName() + " (" + entry.getRemoteIpAddress() + ")  •  "
                + FormatUtils.formatBytes(entry.getTotalSizeBytes()) + "  •  "
                + FormatUtils.formatTimestamp(entry.getTimestamp()));
        leftBottom.setFont(ThemeManager.fontRegular(12));
        leftBottom.setForeground(ThemeManager.textSecondary());

        JPanel leftBox = new JPanel(new GridLayout(2, 1, 0, 2));
        leftBox.setOpaque(false);
        leftBox.add(leftTop);
        leftBox.add(leftBottom);

        JLabel status = new JLabel(entry.getFinalStatus().getDisplayName());
        status.setFont(ThemeManager.fontSemiBold(12));
        Color c = ThemeManager.statusColor(entry.getFinalStatus());
        status.setForeground(c);

        card.add(leftBox, BorderLayout.CENTER);
        card.add(status, BorderLayout.EAST);
        return card;
    }

    public void refreshTheme() {
        setBackground(ThemeManager.contentBg());
        titleLabel.setForeground(ThemeManager.textPrimary());
        subtitleLabel.setForeground(ThemeManager.textSecondary());
        recentHeaderLabel.setForeground(ThemeManager.textPrimary());
        noticeBanner.setCardColors(ThemeManager.noticeBg(), ThemeManager.noticeBorder());
        noticeText.setForeground(ThemeManager.textPrimary());
        ipValueLabel.setForeground(ThemeManager.textPrimary());
        for (RoundedPanel card : statCards) {
            if (card != null) {
                card.setCardColors(null, null);
                card.repaint();
            }
        }
        repaint();
    }
}

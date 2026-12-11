package com.droplink.ui;

import com.droplink.model.Transfer;
import com.droplink.model.TransferDirection;
import com.droplink.service.SettingsService;
import com.droplink.service.TransferService;
import com.droplink.ui.components.ModernButton;
import com.droplink.ui.components.RoundedPanel;
import com.droplink.ui.components.TransferCard;
import com.droplink.util.NetworkUtils;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.List;

/**
 * Receive Files screen showing receiver server controls, destination path, and live incoming transfers.
 */
public class ReceivePanel extends JPanel {

    private final TransferService transferService;
    private final SettingsService settingsService;

    private final JLabel titleLabel = new JLabel("Receive Files");
    private final RoundedPanel statusCard = new RoundedPanel(new BorderLayout(12, 6), 12);
    private final JLabel serverStatusLabel = new JLabel();
    private final JLabel endpointInfoLabel = new JLabel();
    private final JLabel downloadDirLabel = new JLabel();
    private final ModernButton toggleServerBtn = new ModernButton("Stop Server", ModernButton.Style.SECONDARY);
    private final JPanel incomingListPanel = new JPanel();

    public ReceivePanel(TransferService transferService, SettingsService settingsService) {
        this.transferService = transferService;
        this.settingsService = settingsService;

        setLayout(new BorderLayout(14, 14));
        setBorder(new EmptyBorder(20, 24, 20, 24));

        titleLabel.setFont(ThemeManager.fontSemiBold(22));

        statusCard.setBorder(new EmptyBorder(14, 16, 14, 16));
        JPanel infoGrid = new JPanel(new GridLayout(3, 1, 0, 4));
        infoGrid.setOpaque(false);
        serverStatusLabel.setFont(ThemeManager.fontSemiBold(15));
        endpointInfoLabel.setFont(ThemeManager.fontRegular(13));
        downloadDirLabel.setFont(ThemeManager.fontRegular(12));
        infoGrid.add(serverStatusLabel);
        infoGrid.add(endpointInfoLabel);
        infoGrid.add(downloadDirLabel);

        JPanel btnGroup = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 6));
        btnGroup.setOpaque(false);
        ModernButton clearBtn = new ModernButton("Clear Finished", ModernButton.Style.SECONDARY);
        clearBtn.addActionListener(e -> transferService.clearCompletedTransfersFromView());
        toggleServerBtn.addActionListener(e -> toggleServer());
        btnGroup.add(clearBtn);
        btnGroup.add(toggleServerBtn);

        statusCard.add(infoGrid, BorderLayout.CENTER);
        statusCard.add(btnGroup, BorderLayout.EAST);

        JPanel top = new JPanel(new BorderLayout(0, 12));
        top.setOpaque(false);
        top.add(titleLabel, BorderLayout.NORTH);
        top.add(statusCard, BorderLayout.CENTER);

        incomingListPanel.setLayout(new BoxLayout(incomingListPanel, BoxLayout.Y_AXIS));
        incomingListPanel.setOpaque(false);
        JScrollPane scroll = new JScrollPane(incomingListPanel);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);

        add(top, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);

        refreshTheme();
        refreshData();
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
        boolean running = transferService.isServerRunning();
        String localIp = NetworkUtils.getPrimaryLocalIpAddress();
        int port = transferService.getServerPort();

        serverStatusLabel.setText(running ? "Receiver Active — Ready for Incoming Transfers" : "Receiver Stopped");
        serverStatusLabel.setForeground(running ? ThemeManager.SUCCESS_GREEN : ThemeManager.DANGER_RED);

        endpointInfoLabel.setText(running
                ? "Share this address with senders: " + localIp + " : " + port
                : "Start the receiving server to allow peers on your LAN to connect.");
        endpointInfoLabel.setForeground(ThemeManager.textSecondary());

        downloadDirLabel.setText("Default Download Folder: " + settingsService.getConfig().getDownloadDirectory()
                + "  (Incoming files always require explicit approval and are never auto-opened)");
        downloadDirLabel.setForeground(ThemeManager.textSecondary());

        toggleServerBtn.setText(running ? "Stop Receiver" : "Start Receiver");

        incomingListPanel.removeAll();
        List<Transfer> received = transferService.getTransfers().stream()
                .filter(t -> t.getDirection() == TransferDirection.RECEIVED)
                .toList();

        if (received.isEmpty()) {
            RoundedPanel emptyCard = new RoundedPanel(new BorderLayout(), 12);
            emptyCard.setBorder(new EmptyBorder(24, 18, 24, 18));
            JLabel empty = new JLabel("No incoming transfers yet. Incoming requests will prompt for your approval.");
            empty.setForeground(ThemeManager.textSecondary());
            emptyCard.add(empty, BorderLayout.CENTER);
            incomingListPanel.add(emptyCard);
        } else {
            for (Transfer t : received) {
                incomingListPanel.add(new TransferCard(t, () -> transferService.cancelTransfer(t.getTransferId())));
                incomingListPanel.add(Box.createVerticalStrut(8));
            }
        }
        incomingListPanel.revalidate();
        incomingListPanel.repaint();
    }

    public void refreshTheme() {
        setBackground(ThemeManager.contentBg());
        titleLabel.setForeground(ThemeManager.textPrimary());
        statusCard.repaint();
        repaint();
    }
}

package com.droplink.ui.components;

import com.droplink.model.Transfer;
import com.droplink.model.TransferDirection;
import com.droplink.model.TransferStatus;
import com.droplink.ui.ThemeManager;
import com.droplink.util.FormatUtils;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;

/**
 * Displays live state, byte progress, speed, ETA, and cancel control for a Transfer.
 */
public class TransferCard extends RoundedPanel {

    private final Transfer transfer;
    private final JLabel titleLabel = new JLabel();
    private final JLabel peerLabel = new JLabel();
    private final JLabel statusLabel = new JLabel();
    private final JLabel metricsLabel = new JLabel();
    private final JLabel detailLabel = new JLabel();
    private final ProgressPanel progressPanel = new ProgressPanel();
    private final ModernButton cancelButton = new ModernButton("Cancel", ModernButton.Style.DANGER);

    public TransferCard(Transfer transfer, Runnable onCancel) {
        super(new BorderLayout(12, 8), 12);
        this.transfer = transfer;
        setBorder(new EmptyBorder(12, 14, 12, 14));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 122));

        JPanel topRow = new JPanel(new BorderLayout(8, 0));
        topRow.setOpaque(false);

        JPanel titleGroup = new JPanel(new GridLayout(2, 1, 0, 2));
        titleGroup.setOpaque(false);
        titleLabel.setFont(ThemeManager.fontSemiBold(14));
        peerLabel.setFont(ThemeManager.fontRegular(12));
        titleGroup.add(titleLabel);
        titleGroup.add(peerLabel);

        JPanel rightTop = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightTop.setOpaque(false);
        statusLabel.setFont(ThemeManager.fontSemiBold(12));
        cancelButton.setBorder(new EmptyBorder(5, 12, 5, 12));
        cancelButton.addActionListener(e -> {
            cancelButton.setEnabled(false);
            if (onCancel != null) {
                onCancel.run();
            }
        });
        rightTop.add(statusLabel);
        rightTop.add(cancelButton);

        topRow.add(titleGroup, BorderLayout.CENTER);
        topRow.add(rightTop, BorderLayout.EAST);

        JPanel bottomRow = new JPanel(new BorderLayout(8, 0));
        bottomRow.setOpaque(false);
        metricsLabel.setFont(ThemeManager.fontRegular(12));
        detailLabel.setFont(ThemeManager.fontRegular(12));
        bottomRow.add(metricsLabel, BorderLayout.WEST);
        bottomRow.add(detailLabel, BorderLayout.EAST);

        add(topRow, BorderLayout.NORTH);
        add(progressPanel, BorderLayout.CENTER);
        add(bottomRow, BorderLayout.SOUTH);

        refresh();
    }

    public void refresh() {
        String dirPrefix = transfer.getDirection() == TransferDirection.SENT ? "Sending: " : "Receiving: ";
        titleLabel.setText(dirPrefix + transfer.getSummaryTitle()
                + (transfer.getFileCount() > 1 ? " (" + transfer.getFileCount() + " files)" : ""));
        titleLabel.setForeground(ThemeManager.textPrimary());

        String peerRole = transfer.getDirection() == TransferDirection.SENT ? "To: " : "From: ";
        peerLabel.setText(peerRole + transfer.getRemoteDeviceName() + " (" + transfer.getRemoteIpAddress() + ")");
        peerLabel.setForeground(ThemeManager.textSecondary());

        TransferStatus status = transfer.getStatus();
        Color statusColor = ThemeManager.statusColor(status);
        statusLabel.setText(status.getDisplayName());
        statusLabel.setForeground(statusColor);

        int pct = transfer.getProgressPercent();
        progressPanel.setProgress(pct, statusColor);

        String bytesText = FormatUtils.formatBytes(transfer.getTransferredBytes())
                + " / " + FormatUtils.formatBytes(transfer.getTotalBytes())
                + " (" + pct + "%)";
        metricsLabel.setText(bytesText);
        metricsLabel.setForeground(ThemeManager.textSecondary());

        if (status == TransferStatus.TRANSFERRING) {
            detailLabel.setText(FormatUtils.formatSpeed(transfer.getSpeedBytesPerSec())
                    + "  |  ETA: " + FormatUtils.formatEta(transfer.getEstimatedRemainingSeconds()));
            detailLabel.setForeground(ThemeManager.textSecondary());
        } else if (status == TransferStatus.VERIFYING) {
            detailLabel.setText("Verifying SHA-256: " + transfer.getCurrentFileName());
            detailLabel.setForeground(ThemeManager.WARNING_AMBER);
        } else if (status == TransferStatus.COMPLETED) {
            detailLabel.setText("SHA-256 Verified  |  " + FormatUtils.formatDurationMillis(transfer.getDurationMillis()));
            detailLabel.setForeground(ThemeManager.SUCCESS_GREEN);
        } else if (transfer.getErrorMessage() != null && !transfer.getErrorMessage().isBlank()) {
            detailLabel.setText(transfer.getErrorMessage());
            detailLabel.setForeground(statusColor);
        } else {
            detailLabel.setText("");
        }

        cancelButton.setVisible(status.isActive());
        cancelButton.setEnabled(status.isActive() && !transfer.isCancelRequested());
        repaint();
    }
}

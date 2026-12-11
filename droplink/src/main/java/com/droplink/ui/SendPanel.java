package com.droplink.ui;

import com.droplink.config.NetworkConfig;
import com.droplink.model.Device;
import com.droplink.model.Transfer;
import com.droplink.model.TransferDirection;
import com.droplink.service.DeviceService;
import com.droplink.service.TransferService;
import com.droplink.ui.components.ModernButton;
import com.droplink.ui.components.RoundedPanel;
import com.droplink.ui.components.TransferCard;
import com.droplink.util.FormatUtils;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Send Files panel supporting discovered devices, manual IP:port entry, multi-file & folder selection, and live progress.
 */
public class SendPanel extends JPanel {

    private final TransferService transferService;
    private final DeviceService deviceService;

    private final JLabel headerLabel = new JLabel("Send Files & Folders");
    private final RoundedPanel targetCard = new RoundedPanel(new GridBagLayout(), 12);
    private final RoundedPanel filesCard = new RoundedPanel(new BorderLayout(10, 10), 12);

    private final JComboBox<Object> deviceCombo = new JComboBox<>();
    private final JTextField ipField = new JTextField(16);
    private final JTextField portField = new JTextField(String.valueOf(NetworkConfig.DEFAULT_TCP_PORT), 6);
    private final JLabel connectionStatusLabel = new JLabel(" ");

    private final List<Path> selectedPaths = new ArrayList<>();
    private final DefaultTableModel filesTableModel = new DefaultTableModel(
            new Object[]{"Name", "Type", "Path", "Size"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable filesTable = new JTable(filesTableModel);
    private final JLabel selectionSummaryLabel = new JLabel("No items selected");
    private final JPanel activeTransfersPanel = new JPanel();
    private final JLabel activeHeaderLabel = new JLabel("Outgoing Transfers");

    private boolean updatingCombo = false;

    public SendPanel(TransferService transferService, DeviceService deviceService) {
        this.transferService = transferService;
        this.deviceService = deviceService;

        setLayout(new BorderLayout(14, 14));
        setBorder(new EmptyBorder(20, 24, 20, 24));

        headerLabel.setFont(ThemeManager.fontSemiBold(22));

        // Target device card
        targetCard.setBorder(new EmptyBorder(12, 14, 12, 14));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 6, 4, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel deviceLabel = new JLabel("Target Device:");
        JLabel ipLabel = new JLabel("IP Address:");
        JLabel portLabel = new JLabel("Port:");

        deviceCombo.addActionListener(e -> {
            if (!updatingCombo && deviceCombo.getSelectedItem() instanceof Device d) {
                ipField.setText(d.getIpAddress());
                portField.setText(String.valueOf(d.getListeningPort()));
                connectionStatusLabel.setText("Selected: " + d.getDeviceName());
                connectionStatusLabel.setForeground(ThemeManager.textSecondary());
            }
        });

        ModernButton testConnBtn = new ModernButton("Test Connection", ModernButton.Style.SECONDARY);
        testConnBtn.setBorder(new EmptyBorder(6, 12, 6, 12));
        testConnBtn.addActionListener(e -> testTargetConnection(testConnBtn));

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0;
        targetCard.add(deviceLabel, gbc);
        gbc.gridx = 1; gbc.gridwidth = 4; gbc.weightx = 1.0;
        targetCard.add(deviceCombo, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.gridwidth = 1; gbc.weightx = 0;
        targetCard.add(ipLabel, gbc);
        gbc.gridx = 1; gbc.weightx = 0.7;
        targetCard.add(ipField, gbc);
        gbc.gridx = 2; gbc.weightx = 0;
        targetCard.add(portLabel, gbc);
        gbc.gridx = 3; gbc.weightx = 0.2;
        targetCard.add(portField, gbc);
        gbc.gridx = 4; gbc.weightx = 0;
        targetCard.add(testConnBtn, gbc);

        gbc.gridx = 1; gbc.gridy = 2; gbc.gridwidth = 4; gbc.weightx = 1.0;
        connectionStatusLabel.setFont(ThemeManager.fontRegular(12));
        targetCard.add(connectionStatusLabel, gbc);

        // Files selection card
        filesCard.setBorder(new EmptyBorder(12, 14, 12, 14));
        JPanel fileToolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        fileToolbar.setOpaque(false);

        ModernButton addFilesBtn = new ModernButton("Add Files...", ModernButton.Style.SECONDARY);
        addFilesBtn.addActionListener(e -> chooseFiles());

        ModernButton addFolderBtn = new ModernButton("Add Folder...", ModernButton.Style.SECONDARY);
        addFolderBtn.addActionListener(e -> chooseFolder());

        ModernButton removeBtn = new ModernButton("Remove Selected", ModernButton.Style.SECONDARY);
        removeBtn.addActionListener(e -> removeSelectedRows());

        ModernButton clearBtn = new ModernButton("Clear", ModernButton.Style.SECONDARY);
        clearBtn.addActionListener(e -> clearSelection());

        fileToolbar.add(addFilesBtn);
        fileToolbar.add(addFolderBtn);
        fileToolbar.add(removeBtn);
        fileToolbar.add(clearBtn);

        filesTable.setRowHeight(26);
        filesTable.setFillsViewportHeight(true);
        JScrollPane tableScroll = new JScrollPane(filesTable);
        tableScroll.setPreferredSize(new Dimension(600, 170));

        JPanel sendFooter = new JPanel(new BorderLayout(10, 0));
        sendFooter.setOpaque(false);
        selectionSummaryLabel.setFont(ThemeManager.fontRegular(13));
        ModernButton sendBtn = new ModernButton("Send Files", ModernButton.Style.PRIMARY);
        sendBtn.addActionListener(e -> initiateTransfer());

        sendFooter.add(selectionSummaryLabel, BorderLayout.CENTER);
        sendFooter.add(sendBtn, BorderLayout.EAST);

        filesCard.add(fileToolbar, BorderLayout.NORTH);
        filesCard.add(tableScroll, BorderLayout.CENTER);
        filesCard.add(sendFooter, BorderLayout.SOUTH);

        JPanel upperArea = new JPanel(new BorderLayout(0, 12));
        upperArea.setOpaque(false);
        upperArea.add(headerLabel, BorderLayout.NORTH);
        upperArea.add(targetCard, BorderLayout.CENTER);
        upperArea.add(filesCard, BorderLayout.SOUTH);

        // Outgoing transfers list
        JPanel transfersSection = new JPanel(new BorderLayout(0, 8));
        transfersSection.setOpaque(false);
        activeHeaderLabel.setFont(ThemeManager.fontSemiBold(15));

        activeTransfersPanel.setLayout(new BoxLayout(activeTransfersPanel, BoxLayout.Y_AXIS));
        activeTransfersPanel.setOpaque(false);

        JScrollPane transferScroll = new JScrollPane(activeTransfersPanel);
        transferScroll.setBorder(null);
        transferScroll.setOpaque(false);
        transferScroll.getViewport().setOpaque(false);

        transfersSection.add(activeHeaderLabel, BorderLayout.NORTH);
        transfersSection.add(transferScroll, BorderLayout.CENTER);

        add(upperArea, BorderLayout.NORTH);
        add(transfersSection, BorderLayout.CENTER);

        refreshTheme();
        refreshDevices();
        refreshTransfers();
    }

    public void selectDevice(Device device) {
        if (device == null) {
            return;
        }
        refreshDevices();
        for (int i = 0; i < deviceCombo.getItemCount(); i++) {
            Object item = deviceCombo.getItemAt(i);
            if (item instanceof Device d && d.getInstanceId().equals(device.getInstanceId())) {
                deviceCombo.setSelectedIndex(i);
                break;
            }
        }
        ipField.setText(device.getIpAddress());
        portField.setText(String.valueOf(device.getListeningPort()));
        connectionStatusLabel.setText("Ready to send to " + device.getDeviceName());
        connectionStatusLabel.setForeground(ThemeManager.ACCENT_BLUE);
    }

    public void refreshDevices() {
        Object previous = deviceCombo.getSelectedItem();
        updatingCombo = true;
        deviceCombo.removeAllItems();
        deviceCombo.addItem("-- Enter IP manually or pick discovered device --");
        for (Device d : deviceService.getDevices()) {
            deviceCombo.addItem(d);
            if (previous instanceof Device prev && prev.getInstanceId().equals(d.getInstanceId())) {
                deviceCombo.setSelectedItem(d);
            }
        }
        updatingCombo = false;
    }

    private void testTargetConnection(ModernButton btn) {
        String host = ipField.getText().trim();
        int port;
        try {
            port = Integer.parseInt(portField.getText().trim());
        } catch (NumberFormatException ex) {
            connectionStatusLabel.setText("Invalid port number.");
            connectionStatusLabel.setForeground(ThemeManager.DANGER_RED);
            return;
        }
        if (host.isEmpty()) {
            connectionStatusLabel.setText("Enter an IP address or hostname first.");
            connectionStatusLabel.setForeground(ThemeManager.DANGER_RED);
            return;
        }

        btn.setEnabled(false);
        connectionStatusLabel.setText("Testing TCP connection to " + host + ":" + port + "...");
        connectionStatusLabel.setForeground(ThemeManager.textSecondary());

        new SwingWorker<Boolean, Void>() {
            @Override
            protected Boolean doInBackground() {
                return deviceService.testConnection(host, port, 2500);
            }

            @Override
            protected void done() {
                btn.setEnabled(true);
                try {
                    boolean ok = get();
                    connectionStatusLabel.setText(ok
                            ? "Connection succeeded: DropLink receiver reachable at " + host + ":" + port
                            : "Unable to reach " + host + ":" + port + ". Verify receiver is started and firewall allows TCP.");
                    connectionStatusLabel.setForeground(ok ? ThemeManager.SUCCESS_GREEN : ThemeManager.DANGER_RED);
                } catch (Exception ex) {
                    connectionStatusLabel.setText("Connection check failed.");
                    connectionStatusLabel.setForeground(ThemeManager.DANGER_RED);
                }
            }
        }.execute();
    }

    private void chooseFiles() {
        JFileChooser chooser = new JFileChooser();
        chooser.setMultiSelectionEnabled(true);
        chooser.setFileSelectionMode(JFileChooser.FILES_ONLY);
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            Set<Path> unique = new LinkedHashSet<>(selectedPaths);
            for (File f : chooser.getSelectedFiles()) {
                unique.add(f.toPath());
            }
            selectedPaths.clear();
            selectedPaths.addAll(unique);
            rebuildSelectionTable();
        }
    }

    private void chooseFolder() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            Path folder = chooser.getSelectedFile().toPath();
            if (!selectedPaths.contains(folder)) {
                selectedPaths.add(folder);
                rebuildSelectionTable();
            }
        }
    }

    private void removeSelectedRows() {
        int[] rows = filesTable.getSelectedRows();
        if (rows.length == 0) {
            return;
        }
        for (int i = rows.length - 1; i >= 0; i--) {
            int idx = rows[i];
            if (idx >= 0 && idx < selectedPaths.size()) {
                selectedPaths.remove(idx);
            }
        }
        rebuildSelectionTable();
    }

    private void clearSelection() {
        selectedPaths.clear();
        rebuildSelectionTable();
    }

    private void rebuildSelectionTable() {
        filesTableModel.setRowCount(0);
        long totalSize = 0L;
        int folderCount = 0;
        int fileCount = 0;

        for (Path p : selectedPaths) {
            boolean isDir = Files.isDirectory(p);
            String type = isDir ? "Folder" : "File";
            String sizeStr;
            if (isDir) {
                folderCount++;
                sizeStr = "Recursive folder";
            } else {
                fileCount++;
                try {
                    long sz = Files.size(p);
                    totalSize += sz;
                    sizeStr = FormatUtils.formatBytes(sz);
                } catch (Exception e) {
                    sizeStr = "Unknown";
                }
            }
            filesTableModel.addRow(new Object[]{
                    p.getFileName() != null ? p.getFileName().toString() : p.toString(),
                    type,
                    p.toAbsolutePath().toString(),
                    sizeStr
            });
        }

        if (selectedPaths.isEmpty()) {
            selectionSummaryLabel.setText("No items selected");
        } else {
            selectionSummaryLabel.setText(fileCount + " file(s), " + folderCount + " folder(s) selected"
                    + (totalSize > 0 ? "  (" + FormatUtils.formatBytes(totalSize) + " in direct files)" : ""));
        }
    }

    private void initiateTransfer() {
        String host = ipField.getText().trim();
        int port;
        try {
            port = Integer.parseInt(portField.getText().trim());
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Please enter a valid TCP port (1024-65535).",
                    "Invalid Port", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String remoteName = host;
        if (deviceCombo.getSelectedItem() instanceof Device d && d.getIpAddress().equals(host)) {
            remoteName = d.getDeviceName();
        }

        try {
            transferService.sendPaths(host, port, remoteName, new ArrayList<>(selectedPaths));
            clearSelection();
            refreshTransfers();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Cannot Start Transfer", JOptionPane.ERROR_MESSAGE);
        }
    }

    public void refreshTransfers() {
        activeTransfersPanel.removeAll();
        List<Transfer> sent = transferService.getTransfers().stream()
                .filter(t -> t.getDirection() == TransferDirection.SENT)
                .toList();

        if (sent.isEmpty()) {
            JLabel empty = new JLabel("No outgoing transfers in this session.");
            empty.setForeground(ThemeManager.textSecondary());
            empty.setBorder(new EmptyBorder(12, 4, 12, 4));
            activeTransfersPanel.add(empty);
        } else {
            for (Transfer t : sent) {
                activeTransfersPanel.add(new TransferCard(t, () -> transferService.cancelTransfer(t.getTransferId())));
                activeTransfersPanel.add(Box.createVerticalStrut(8));
            }
        }
        activeTransfersPanel.revalidate();
        activeTransfersPanel.repaint();
    }

    public void refreshTheme() {
        setBackground(ThemeManager.contentBg());
        headerLabel.setForeground(ThemeManager.textPrimary());
        activeHeaderLabel.setForeground(ThemeManager.textPrimary());
        selectionSummaryLabel.setForeground(ThemeManager.textSecondary());
        ipField.setBackground(ThemeManager.inputBg());
        ipField.setForeground(ThemeManager.textPrimary());
        portField.setBackground(ThemeManager.inputBg());
        portField.setForeground(ThemeManager.textPrimary());
        filesTable.setBackground(ThemeManager.cardBg());
        filesTable.setForeground(ThemeManager.textPrimary());
        targetCard.repaint();
        filesCard.repaint();
        repaint();
    }
}

package com.droplink.ui;

import com.droplink.config.NetworkConfig;
import com.droplink.model.Device;
import com.droplink.service.DeviceService;
import com.droplink.service.TransferService;
import com.droplink.ui.components.DeviceCard;
import com.droplink.ui.components.ModernButton;
import com.droplink.ui.components.RoundedPanel;
import com.droplink.util.NetworkUtils;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.List;
import java.util.function.Consumer;

/**
 * Nearby Devices panel displaying UDP-discovered peers and manual IP/port connection fallback.
 */
public class DevicesPanel extends JPanel {

    private final DeviceService deviceService;
    private final TransferService transferService;
    private final Consumer<Device> onSendToDevice;

    private final JLabel titleLabel = new JLabel("Nearby Devices");
    private final JLabel discoveryStatusLabel = new JLabel();
    private final RoundedPanel manualCard = new RoundedPanel(new GridBagLayout(), 12);
    private final JTextField manualNameField = new JTextField(14);
    private final JTextField manualIpField = new JTextField(14);
    private final JTextField manualPortField = new JTextField(String.valueOf(NetworkConfig.DEFAULT_TCP_PORT), 6);
    private final JPanel devicesListPanel = new JPanel();

    public DevicesPanel(DeviceService deviceService,
                        TransferService transferService,
                        Consumer<Device> onSendToDevice) {
        this.deviceService = deviceService;
        this.transferService = transferService;
        this.onSendToDevice = onSendToDevice;

        setLayout(new BorderLayout(14, 14));
        setBorder(new EmptyBorder(20, 24, 20, 24));

        JPanel headerRow = new JPanel(new BorderLayout());
        headerRow.setOpaque(false);
        titleLabel.setFont(ThemeManager.fontSemiBold(22));
        discoveryStatusLabel.setFont(ThemeManager.fontRegular(12));

        JPanel headerLeft = new JPanel(new java.awt.GridLayout(2, 1, 0, 2));
        headerLeft.setOpaque(false);
        headerLeft.add(titleLabel);
        headerLeft.add(discoveryStatusLabel);

        ModernButton refreshBtn = new ModernButton("Scan / Refresh", ModernButton.Style.SECONDARY);
        refreshBtn.addActionListener(e -> {
            transferService.refreshDiscovery();
            refreshData();
        });

        JPanel headerRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 4));
        headerRight.setOpaque(false);
        headerRight.add(refreshBtn);

        headerRow.add(headerLeft, BorderLayout.CENTER);
        headerRow.add(headerRight, BorderLayout.EAST);

        // Manual IP add card
        manualCard.setBorder(new EmptyBorder(12, 14, 12, 14));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 6, 4, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel manualTitle = new JLabel("Manual IP Connection (use if UDP discovery is blocked on your network):");
        manualTitle.setFont(ThemeManager.fontSemiBold(13));
        manualTitle.setForeground(ThemeManager.textPrimary());

        ModernButton addBtn = new ModernButton("Add & Test", ModernButton.Style.PRIMARY);
        addBtn.addActionListener(e -> addManualDevice(addBtn));

        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 7; gbc.weightx = 1.0;
        manualCard.add(manualTitle, gbc);

        gbc.gridy = 1; gbc.gridwidth = 1; gbc.weightx = 0;
        manualCard.add(new JLabel("Name (opt):"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.35;
        manualCard.add(manualNameField, gbc);
        gbc.gridx = 2; gbc.weightx = 0;
        manualCard.add(new JLabel("IP / Host:"), gbc);
        gbc.gridx = 3; gbc.weightx = 0.45;
        manualCard.add(manualIpField, gbc);
        gbc.gridx = 4; gbc.weightx = 0;
        manualCard.add(new JLabel("Port:"), gbc);
        gbc.gridx = 5; gbc.weightx = 0.15;
        manualCard.add(manualPortField, gbc);
        gbc.gridx = 6; gbc.weightx = 0;
        manualCard.add(addBtn, gbc);

        JPanel top = new JPanel(new BorderLayout(0, 12));
        top.setOpaque(false);
        top.add(headerRow, BorderLayout.NORTH);
        top.add(manualCard, BorderLayout.CENTER);

        devicesListPanel.setLayout(new BoxLayout(devicesListPanel, BoxLayout.Y_AXIS));
        devicesListPanel.setOpaque(false);

        JScrollPane scroll = new JScrollPane(devicesListPanel);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);

        add(top, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);

        refreshTheme();
        refreshData();
    }

    private void addManualDevice(ModernButton btn) {
        String name = manualNameField.getText().trim();
        String host = manualIpField.getText().trim();
        int port;
        try {
            port = Integer.parseInt(manualPortField.getText().trim());
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Enter a valid port number (1024-65535).",
                    "Invalid Port", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!NetworkUtils.isValidIpOrHost(host) || !NetworkUtils.isValidPort(port)) {
            JOptionPane.showMessageDialog(this, "Enter a valid IPv4 address or hostname and port (1024-65535).",
                    "Invalid Address", JOptionPane.WARNING_MESSAGE);
            return;
        }

        btn.setEnabled(false);
        new SwingWorker<Device, Void>() {
            @Override
            protected Device doInBackground() {
                return deviceService.addManualDevice(name, host, port);
            }

            @Override
            protected void done() {
                btn.setEnabled(true);
                try {
                    Device added = get();
                    manualNameField.setText("");
                    manualIpField.setText("");
                    refreshData();
                    if (!added.isAvailable()) {
                        JOptionPane.showMessageDialog(DevicesPanel.this,
                                "Device added, but TCP port " + port + " on " + host
                                        + " did not respond right now. Check receiver status and firewall.",
                                "Device Added (Unreachable)", JOptionPane.INFORMATION_MESSAGE);
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(DevicesPanel.this, "Failed to add device: " + ex.getMessage(),
                            "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    public void setDiscoveryNote(String note) {
        discoveryStatusLabel.setText(note);
    }

    public void refreshData() {
        boolean discoveryOn = transferService.isDiscoveryRunning();
        if (discoveryOn) {
            discoveryStatusLabel.setText("UDP LAN Discovery Active  •  Broadcasting & listening for DropLink peers");
            discoveryStatusLabel.setForeground(ThemeManager.SUCCESS_GREEN);
        } else {
            discoveryStatusLabel.setText("Discovery Disabled in Settings  •  Use Manual IP Connection below");
            discoveryStatusLabel.setForeground(ThemeManager.textSecondary());
        }

        devicesListPanel.removeAll();
        List<Device> devices = deviceService.getDevices();
        if (devices.isEmpty()) {
            RoundedPanel empty = new RoundedPanel(new BorderLayout(), 12);
            empty.setBorder(new EmptyBorder(24, 18, 24, 18));
            JLabel msg = new JLabel("No nearby DropLink devices detected yet. Ensure DropLink is running on the peer or add its IP manually above.");
            msg.setForeground(ThemeManager.textSecondary());
            empty.add(msg, BorderLayout.CENTER);
            devicesListPanel.add(empty);
        } else {
            for (Device d : devices) {
                DeviceCard card = new DeviceCard(
                        d,
                        onSendToDevice,
                        this::testDevice,
                        dev -> {
                            deviceService.removeManualDevice(dev.getInstanceId());
                            refreshData();
                        }
                );
                devicesListPanel.add(card);
                devicesListPanel.add(Box.createVerticalStrut(8));
            }
        }
        devicesListPanel.revalidate();
        devicesListPanel.repaint();
    }

    private void testDevice(Device device) {
        new SwingWorker<Boolean, Void>() {
            @Override
            protected Boolean doInBackground() {
                boolean ok = deviceService.testConnection(device.getIpAddress(), device.getListeningPort(), 2000);
                device.setAvailable(ok);
                return ok;
            }

            @Override
            protected void done() {
                refreshData();
                try {
                    boolean ok = get();
                    JOptionPane.showMessageDialog(DevicesPanel.this,
                            ok ? device.getDeviceName() + " is reachable at " + device.getIpAddress() + ":" + device.getListeningPort()
                               : device.getDeviceName() + " did not respond at " + device.getIpAddress() + ":" + device.getListeningPort(),
                            "Connection Check",
                            ok ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.WARNING_MESSAGE);
                } catch (Exception ignored) {
                    // Handled via refreshData.
                }
            }
        }.execute();
    }

    public void refreshTheme() {
        setBackground(ThemeManager.contentBg());
        titleLabel.setForeground(ThemeManager.textPrimary());
        manualNameField.setBackground(ThemeManager.inputBg());
        manualNameField.setForeground(ThemeManager.textPrimary());
        manualIpField.setBackground(ThemeManager.inputBg());
        manualIpField.setForeground(ThemeManager.textPrimary());
        manualPortField.setBackground(ThemeManager.inputBg());
        manualPortField.setForeground(ThemeManager.textPrimary());
        manualCard.repaint();
        repaint();
    }
}

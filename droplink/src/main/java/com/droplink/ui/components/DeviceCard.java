package com.droplink.ui.components;

import com.droplink.model.Device;
import com.droplink.ui.ThemeManager;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.function.Consumer;

/**
 * Card displaying a discovered or manually added DropLink device with quick actions.
 */
public class DeviceCard extends RoundedPanel {

    public DeviceCard(Device device,
                      Consumer<Device> onSendToDevice,
                      Consumer<Device> onTestConnection,
                      Consumer<Device> onRemoveManual) {
        super(new BorderLayout(12, 6), 12);
        setBorder(new EmptyBorder(12, 14, 12, 14));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 84));

        JPanel infoPanel = new JPanel(new GridLayout(2, 1, 0, 3));
        infoPanel.setOpaque(false);

        String tag = device.isManualEntry() ? " [Manual]" : " [LAN Discovery]";
        JLabel nameLabel = new JLabel(device.getDeviceName() + tag);
        nameLabel.setFont(ThemeManager.fontSemiBold(14));
        nameLabel.setForeground(ThemeManager.textPrimary());

        JLabel addrLabel = new JLabel(device.getIpAddress() + ":" + device.getListeningPort()
                + "  •  Protocol v" + device.getProtocolVersion()
                + "  •  " + (device.isAvailable() ? "Available" : "Unreachable"));
        addrLabel.setFont(ThemeManager.fontRegular(12));
        addrLabel.setForeground(device.isAvailable() ? ThemeManager.textSecondary() : ThemeManager.DANGER_RED);

        infoPanel.add(nameLabel);
        infoPanel.add(addrLabel);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        actions.setOpaque(false);

        ModernButton testBtn = new ModernButton("Test", ModernButton.Style.SECONDARY);
        testBtn.setBorder(new EmptyBorder(6, 12, 6, 12));
        testBtn.addActionListener(e -> onTestConnection.accept(device));

        ModernButton sendBtn = new ModernButton("Send Files", ModernButton.Style.PRIMARY);
        sendBtn.setBorder(new EmptyBorder(6, 14, 6, 14));
        sendBtn.addActionListener(e -> onSendToDevice.accept(device));

        actions.add(testBtn);
        actions.add(sendBtn);

        if (device.isManualEntry() && onRemoveManual != null) {
            ModernButton removeBtn = new ModernButton("Remove", ModernButton.Style.DANGER);
            removeBtn.setBorder(new EmptyBorder(6, 12, 6, 12));
            removeBtn.addActionListener(e -> onRemoveManual.accept(device));
            actions.add(removeBtn);
        }

        add(infoPanel, BorderLayout.CENTER);
        add(actions, BorderLayout.EAST);
    }
}

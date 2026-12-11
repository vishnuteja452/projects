package com.droplink.ui;

import com.droplink.config.AppConfig;
import com.droplink.service.SettingsService;
import com.droplink.service.TransferService;
import com.droplink.ui.components.ModernButton;
import com.droplink.ui.components.RoundedPanel;

import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ScrollPaneConstants;
import javax.swing.Scrollable;
import javax.swing.SpinnerNumberModel;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Rectangle;

/**
 * Settings screen allowing configuration and persistence of device, network, security, and UI options.
 */
public class SettingsPanel extends JPanel {

    private final SettingsService settingsService;
    private final TransferService transferService;
    private final Runnable onThemeChanged;

    private final JLabel titleLabel = new JLabel("Settings");
    private final RoundedPanel formCard = new RoundedPanel(new GridBagLayout(), 12);
    private final RoundedPanel securityCard = new RoundedPanel(new BorderLayout(8, 6), 12);

    private final JTextField deviceNameField = new JTextField(16);
    private final JTextField downloadDirField = new JTextField(16);
    private final JSpinner tcpPortSpinner = new JSpinner(new SpinnerNumberModel(48555, 1024, 65535, 1));
    private final JSpinner discoveryPortSpinner = new JSpinner(new SpinnerNumberModel(48556, 1024, 65535, 1));
    private final JCheckBox discoveryEnabledCheck = new JCheckBox("Enable UDP Local Device Discovery");
    private final JCheckBox autoStartServerCheck = new JCheckBox("Automatically start receiving server on launch");
    private final JSpinner maxSimultaneousSpinner = new JSpinner(new SpinnerNumberModel(4, 1, 16, 1));
    private final JSpinner maxFileSizeMbSpinner = new JSpinner(new SpinnerNumberModel(10240, 1, 102400, 128));
    private final JSpinner maxFileCountSpinner = new JSpinner(new SpinnerNumberModel(5000, 1, 100000, 100));
    private final JComboBox<Integer> bufferSizeKbCombo = new JComboBox<>(new Integer[]{16, 32, 64, 128, 256, 512});
    private final JComboBox<String> themeCombo = new JComboBox<>(new String[]{AppConfig.THEME_LIGHT, AppConfig.THEME_DARK});

    private final ModernButton toggleServerBtn = new ModernButton("Stop Server", ModernButton.Style.SECONDARY);
    private final JTextArea securityText = new JTextArea();

    public SettingsPanel(SettingsService settingsService,
                         TransferService transferService,
                         Runnable onThemeChanged) {
        this.settingsService = settingsService;
        this.transferService = transferService;
        this.onThemeChanged = onThemeChanged;

        setLayout(new BorderLayout(14, 14));
        setBorder(new EmptyBorder(20, 24, 20, 24));

        titleLabel.setFont(ThemeManager.fontSemiBold(22));

        formCard.setBorder(new EmptyBorder(16, 18, 16, 18));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 8, 6, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        int row = 0;
        addRow(gbc, row++, "Device Name:", deviceNameField, null);

        ModernButton browseBtn = new ModernButton("Browse...", ModernButton.Style.SECONDARY);
        browseBtn.setBorder(new EmptyBorder(6, 12, 6, 12));
        browseBtn.addActionListener(e -> browseDownloadDir());
        addRow(gbc, row++, "Download Directory:", downloadDirField, browseBtn);

        addRow(gbc, row++, "Listening TCP Port:", tcpPortSpinner, null);
        addRow(gbc, row++, "Discovery UDP Port:", discoveryPortSpinner, null);
        addRow(gbc, row++, "Max Simultaneous Transfers:", maxSimultaneousSpinner, null);
        addRow(gbc, row++, "Max Incoming File Size (MB):", maxFileSizeMbSpinner, null);
        addRow(gbc, row++, "Max Incoming File Count:", maxFileCountSpinner, null);
        addRow(gbc, row++, "Stream Buffer Size (KB):", bufferSizeKbCombo, null);
        addRow(gbc, row++, "Theme Preference:", themeCombo, null);

        gbc.gridx = 1;
        gbc.gridy = row++;
        gbc.gridwidth = 2;
        discoveryEnabledCheck.setOpaque(false);
        formCard.add(discoveryEnabledCheck, gbc);

        gbc.gridy = row++;
        autoStartServerCheck.setOpaque(false);
        formCard.add(autoStartServerCheck, gbc);

        // Action buttons
        JPanel actionsRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actionsRow.setOpaque(false);

        toggleServerBtn.addActionListener(e -> toggleServer());

        ModernButton resetBtn = new ModernButton("Restore Defaults", ModernButton.Style.SECONDARY);
        resetBtn.addActionListener(e -> loadIntoFields(new AppConfig()));

        ModernButton saveBtn = new ModernButton("Save & Apply Settings", ModernButton.Style.PRIMARY);
        saveBtn.addActionListener(e -> saveSettings());

        actionsRow.add(toggleServerBtn);
        actionsRow.add(resetBtn);
        actionsRow.add(saveBtn);

        // Security note card
        securityCard.setBorder(new EmptyBorder(12, 14, 12, 14));
        securityText.setText("Security & Network Exposure Notice: DropLink uses unencrypted plain TCP on your local network in v1.0. "
                + "When the receiving server is running, it listens on your machine's network interfaces on the configured TCP port so LAN peers can connect. "
                + "All incoming transfers require your explicit approval, strict path traversal protection is enforced, and downloaded files are never executed or opened automatically.");
        securityText.setFont(ThemeManager.fontRegular(12));
        securityText.setLineWrap(true);
        securityText.setWrapStyleWord(true);
        securityText.setEditable(false);
        securityText.setOpaque(false);
        securityText.setBorder(null);
        securityCard.add(securityText, BorderLayout.CENTER);

        JPanel contentStack = new ScrollableStackPanel();
        contentStack.setLayout(new BorderLayout(0, 14));
        contentStack.setOpaque(false);
        contentStack.add(formCard, BorderLayout.NORTH);
        contentStack.add(securityCard, BorderLayout.CENTER);
        contentStack.add(actionsRow, BorderLayout.SOUTH);

        JScrollPane scroll = new JScrollPane(contentStack);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);

        add(titleLabel, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);

        refreshTheme();
        refreshData();
    }

    private void addRow(GridBagConstraints gbc, int row, String labelText, java.awt.Component field, java.awt.Component trailing) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.gridwidth = 1;
        gbc.weightx = 0;
        JLabel label = new JLabel(labelText);
        label.setForeground(ThemeManager.textPrimary());
        formCard.add(label, gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        gbc.gridwidth = (trailing == null) ? 2 : 1;
        formCard.add(field, gbc);

        if (trailing != null) {
            gbc.gridx = 2;
            gbc.weightx = 0;
            gbc.gridwidth = 1;
            formCard.add(trailing, gbc);
        }
    }

    private void browseDownloadDir() {
        JFileChooser chooser = new JFileChooser(downloadDirField.getText());
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            downloadDirField.setText(chooser.getSelectedFile().getAbsolutePath());
        }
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

    private void saveSettings() {
        try {
            AppConfig updated = new AppConfig();
            updated.setDeviceName(deviceNameField.getText().trim());
            updated.setDownloadDirectory(downloadDirField.getText().trim());
            updated.setListeningPort(((Number) tcpPortSpinner.getValue()).intValue());
            updated.setDiscoveryPort(((Number) discoveryPortSpinner.getValue()).intValue());
            updated.setDiscoveryEnabled(discoveryEnabledCheck.isSelected());
            updated.setAutoStartServer(autoStartServerCheck.isSelected());
            updated.setMaxSimultaneousTransfers(((Number) maxSimultaneousSpinner.getValue()).intValue());
            long mb = ((Number) maxFileSizeMbSpinner.getValue()).longValue();
            updated.setMaxIncomingFileSizeBytes(mb * 1024L * 1024L);
            updated.setMaxIncomingFileCount(((Number) maxFileCountSpinner.getValue()).intValue());
            Integer kb = (Integer) bufferSizeKbCombo.getSelectedItem();
            updated.setBufferSizeBytes((kb != null ? kb : 64) * 1024);
            updated.setTheme((String) themeCombo.getSelectedItem());

            String previousTheme = settingsService.getConfig().getTheme();
            transferService.applyUpdatedSettings(updated, false);

            if (!previousTheme.equals(updated.getTheme())) {
                ThemeManager.applyTheme(updated.getTheme());
                onThemeChanged.run();
            }
            refreshData();
            JOptionPane.showMessageDialog(this, "Settings saved and applied.",
                    "Settings Saved", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Invalid Settings", JOptionPane.ERROR_MESSAGE);
        }
    }

    public void refreshData() {
        loadIntoFields(settingsService.getConfig());
        toggleServerBtn.setText(transferService.isServerRunning() ? "Stop Receiving Server" : "Start Receiving Server");
    }

    private void loadIntoFields(AppConfig cfg) {
        deviceNameField.setText(cfg.getDeviceName());
        downloadDirField.setText(cfg.getDownloadDirectory());
        tcpPortSpinner.setValue(cfg.getListeningPort());
        discoveryPortSpinner.setValue(cfg.getDiscoveryPort());
        discoveryEnabledCheck.setSelected(cfg.isDiscoveryEnabled());
        autoStartServerCheck.setSelected(cfg.isAutoStartServer());
        maxSimultaneousSpinner.setValue(cfg.getMaxSimultaneousTransfers());
        long mb = Math.max(1L, cfg.getMaxIncomingFileSizeBytes() / (1024L * 1024L));
        maxFileSizeMbSpinner.setValue((int) Math.min(102400L, mb));
        maxFileCountSpinner.setValue(cfg.getMaxIncomingFileCount());
        int kb = cfg.getBufferSizeBytes() / 1024;
        bufferSizeKbCombo.setSelectedItem(kb);
        themeCombo.setSelectedItem(cfg.getTheme());
    }

    public void refreshTheme() {
        setBackground(ThemeManager.contentBg());
        titleLabel.setForeground(ThemeManager.textPrimary());
        deviceNameField.setBackground(ThemeManager.inputBg());
        deviceNameField.setForeground(ThemeManager.textPrimary());
        downloadDirField.setBackground(ThemeManager.inputBg());
        downloadDirField.setForeground(ThemeManager.textPrimary());
        discoveryEnabledCheck.setForeground(ThemeManager.textPrimary());
        autoStartServerCheck.setForeground(ThemeManager.textPrimary());
        securityCard.setCardColors(ThemeManager.noticeBg(), ThemeManager.noticeBorder());
        securityText.setForeground(ThemeManager.textPrimary());
        formCard.repaint();
        repaint();
    }

    private static final class ScrollableStackPanel extends JPanel implements Scrollable {
        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 64;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }
}

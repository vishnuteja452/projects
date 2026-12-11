package com.droplink.ui;

import com.droplink.model.ConflictResolution;
import com.droplink.model.TransferFile;
import com.droplink.model.TransferRequest;
import com.droplink.network.FileTransferServer;
import com.droplink.ui.components.ModernButton;
import com.droplink.ui.components.RoundedPanel;
import com.droplink.util.FormatUtils;

import javax.swing.DefaultListModel;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Modal dialog requiring explicit user approval before writing any incoming files to disk.
 */
public class IncomingTransferDialog extends JDialog {

    private FileTransferServer.ApprovalDecision decision = FileTransferServer.ApprovalDecision.rejected();

    public IncomingTransferDialog(JFrame owner, TransferRequest request, Path defaultDestination) {
        super(owner, "Incoming File Transfer Request", true);
        setSize(580, 500);
        setMinimumSize(new Dimension(500, 440));
        setLocationRelativeTo(owner);

        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBackground(ThemeManager.contentBg());
        root.setBorder(new EmptyBorder(16, 18, 16, 18));

        // Sender summary card
        RoundedPanel headerCard = new RoundedPanel(new BorderLayout(8, 6), 12);
        headerCard.setBorder(new EmptyBorder(12, 14, 12, 14));

        JLabel title = new JLabel(request.getSenderDeviceName() + " wants to send you files");
        title.setFont(ThemeManager.fontSemiBold(16));
        title.setForeground(ThemeManager.textPrimary());

        JLabel meta = new JLabel("Sender IP: " + request.getSenderIpAddress()
                + "   |   Files: " + request.getFileCount()
                + "   |   Total Size: " + FormatUtils.formatBytes(request.getTotalSizeBytes()));
        meta.setFont(ThemeManager.fontRegular(13));
        meta.setForeground(ThemeManager.textSecondary());

        JLabel securityNote = new JLabel("Notice: Local TCP transfer is unencrypted in v1.0. Accept only from trusted peers.");
        securityNote.setFont(ThemeManager.fontRegular(12));
        securityNote.setForeground(ThemeManager.WARNING_AMBER);

        headerCard.add(title, BorderLayout.NORTH);
        headerCard.add(meta, BorderLayout.CENTER);
        headerCard.add(securityNote, BorderLayout.SOUTH);

        // File list
        DefaultListModel<String> listModel = new DefaultListModel<>();
        for (TransferFile f : request.getFiles()) {
            listModel.addElement(f.getRelativePath() + "  (" + FormatUtils.formatBytes(f.getSizeBytes()) + ")");
        }
        JList<String> fileList = new JList<>(listModel);
        fileList.setFont(ThemeManager.fontRegular(12));
        fileList.setBackground(ThemeManager.cardBg());
        fileList.setForeground(ThemeManager.textPrimary());
        JScrollPane scrollPane = new JScrollPane(fileList);
        scrollPane.setBorder(javax.swing.BorderFactory.createTitledBorder("Files to Receive"));

        // Destination and conflict controls
        RoundedPanel optionsCard = new RoundedPanel(new GridBagLayout(), 12);
        optionsCard.setBorder(new EmptyBorder(10, 12, 10, 12));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel destLabel = new JLabel("Destination Folder:");
        destLabel.setForeground(ThemeManager.textPrimary());
        JTextField destField = new JTextField(defaultDestination.toAbsolutePath().toString());
        destField.setBackground(ThemeManager.inputBg());
        destField.setForeground(ThemeManager.textPrimary());

        ModernButton browseBtn = new ModernButton("Browse...", ModernButton.Style.SECONDARY);
        browseBtn.setBorder(new EmptyBorder(6, 12, 6, 12));
        browseBtn.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser(destField.getText());
            chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                destField.setText(chooser.getSelectedFile().getAbsolutePath());
            }
        });

        JLabel conflictLabel = new JLabel("If File Exists:");
        conflictLabel.setForeground(ThemeManager.textPrimary());
        JComboBox<ConflictResolution> conflictBox = new JComboBox<>(ConflictResolution.values());
        conflictBox.setSelectedItem(ConflictResolution.AUTO_RENAME);

        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 0;
        optionsCard.add(destLabel, gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        optionsCard.add(destField, gbc);

        gbc.gridx = 2;
        gbc.weightx = 0;
        optionsCard.add(browseBtn, gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.weightx = 0;
        optionsCard.add(conflictLabel, gbc);

        gbc.gridx = 1;
        gbc.gridwidth = 2;
        gbc.weightx = 1.0;
        optionsCard.add(conflictBox, gbc);

        JPanel centerPanel = new JPanel(new BorderLayout(0, 10));
        centerPanel.setOpaque(false);
        centerPanel.add(scrollPane, BorderLayout.CENTER);
        centerPanel.add(optionsCard, BorderLayout.SOUTH);

        // Action buttons
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setOpaque(false);

        ModernButton rejectBtn = new ModernButton("Reject", ModernButton.Style.DANGER);
        rejectBtn.addActionListener(e -> {
            this.decision = FileTransferServer.ApprovalDecision.rejected();
            dispose();
        });

        ModernButton acceptBtn = new ModernButton("Accept & Receive", ModernButton.Style.PRIMARY);
        acceptBtn.addActionListener(e -> {
            Path chosen = Paths.get(destField.getText().trim());
            ConflictResolution res = (ConflictResolution) conflictBox.getSelectedItem();
            this.decision = new FileTransferServer.ApprovalDecision(true, chosen, res);
            dispose();
        });

        buttons.add(rejectBtn);
        buttons.add(acceptBtn);

        root.add(headerCard, BorderLayout.NORTH);
        root.add(centerPanel, BorderLayout.CENTER);
        root.add(buttons, BorderLayout.SOUTH);

        setContentPane(root);
    }

    public static FileTransferServer.ApprovalDecision showDialog(JFrame owner, TransferRequest request, Path defaultDest) {
        IncomingTransferDialog dialog = new IncomingTransferDialog(owner, request, defaultDest);
        dialog.setVisible(true);
        return dialog.decision;
    }
}

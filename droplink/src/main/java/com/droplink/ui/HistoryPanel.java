package com.droplink.ui;

import com.droplink.model.HistoryEntry;
import com.droplink.model.TransferStatus;
import com.droplink.service.HistoryService;
import com.droplink.ui.components.ModernButton;
import com.droplink.ui.components.RoundedPanel;
import com.droplink.util.FormatUtils;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Transfer History panel with search, status/date filtering, detail viewer, and confirmed clear action.
 */
public class HistoryPanel extends JPanel {

    private final HistoryService historyService;

    private final JLabel titleLabel = new JLabel("Transfer History");
    private final RoundedPanel filterCard = new RoundedPanel(new FlowLayout(FlowLayout.LEFT, 10, 8), 12);
    private final JTextField searchField = new JTextField(16);
    private final JComboBox<Object> statusCombo = new JComboBox<>();
    private final JTextField dateField = new JTextField(10);

    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"Date & Time", "Direction", "Files", "Count", "Size", "Remote Device", "Remote IP", "Status", "Duration"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable historyTable = new JTable(tableModel);
    private List<HistoryEntry> displayedEntries = new ArrayList<>();

    public HistoryPanel(HistoryService historyService) {
        this.historyService = historyService;

        setLayout(new BorderLayout(14, 14));
        setBorder(new EmptyBorder(20, 24, 20, 24));

        JPanel headerRow = new JPanel(new BorderLayout());
        headerRow.setOpaque(false);
        titleLabel.setFont(ThemeManager.fontSemiBold(22));

        JPanel headerActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        headerActions.setOpaque(false);
        ModernButton detailsBtn = new ModernButton("View Details", ModernButton.Style.SECONDARY);
        detailsBtn.addActionListener(e -> showSelectedDetails());
        ModernButton clearBtn = new ModernButton("Clear History", ModernButton.Style.DANGER);
        clearBtn.addActionListener(e -> confirmAndClear());
        headerActions.add(detailsBtn);
        headerActions.add(clearBtn);

        headerRow.add(titleLabel, BorderLayout.WEST);
        headerRow.add(headerActions, BorderLayout.EAST);

        // Filter bar
        filterCard.setBorder(new EmptyBorder(6, 10, 6, 10));
        statusCombo.addItem("All Statuses");
        for (TransferStatus s : TransferStatus.values()) {
            if (s.isTerminal()) {
                statusCombo.addItem(s);
            }
        }
        dateField.setToolTipText("Optional date filter: YYYY-MM-DD");

        ModernButton applyBtn = new ModernButton("Filter", ModernButton.Style.PRIMARY);
        applyBtn.setBorder(new EmptyBorder(6, 12, 6, 12));
        applyBtn.addActionListener(e -> refreshData());

        ModernButton resetBtn = new ModernButton("Reset", ModernButton.Style.SECONDARY);
        resetBtn.setBorder(new EmptyBorder(6, 12, 6, 12));
        resetBtn.addActionListener(e -> {
            searchField.setText("");
            statusCombo.setSelectedIndex(0);
            dateField.setText("");
            refreshData();
        });

        searchField.addActionListener(e -> refreshData());

        filterCard.add(new JLabel("Search:"));
        filterCard.add(searchField);
        filterCard.add(new JLabel("Status:"));
        filterCard.add(statusCombo);
        filterCard.add(new JLabel("Date (YYYY-MM-DD):"));
        filterCard.add(dateField);
        filterCard.add(applyBtn);
        filterCard.add(resetBtn);

        JPanel top = new JPanel(new BorderLayout(0, 12));
        top.setOpaque(false);
        top.add(headerRow, BorderLayout.NORTH);
        top.add(filterCard, BorderLayout.CENTER);

        historyTable.setRowHeight(28);
        historyTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        historyTable.setFillsViewportHeight(true);
        historyTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && historyTable.getSelectedRow() >= 0) {
                    showSelectedDetails();
                }
            }
        });

        JScrollPane scroll = new JScrollPane(historyTable);
        add(top, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);

        refreshTheme();
        refreshData();
    }

    public void refreshData() {
        TransferStatus statusFilter = statusCombo.getSelectedItem() instanceof TransferStatus ts ? ts : null;
        LocalDate dateFilter = null;
        String dateText = dateField.getText().trim();
        if (!dateText.isEmpty()) {
            try {
                dateFilter = LocalDate.parse(dateText);
            } catch (DateTimeParseException e) {
                JOptionPane.showMessageDialog(this,
                        "Invalid date format. Please use YYYY-MM-DD (e.g., 2026-12-11).",
                        "Invalid Date", JOptionPane.WARNING_MESSAGE);
                return;
            }
        }

        displayedEntries = historyService.searchAndFilter(searchField.getText(), statusFilter, dateFilter);
        tableModel.setRowCount(0);

        for (HistoryEntry entry : displayedEntries) {
            String summary = entry.getFileNames().isEmpty()
                    ? "-"
                    : entry.getFileNames().get(0)
                      + (entry.getFileCount() > 1 ? " (+" + (entry.getFileCount() - 1) + ")" : "");
            tableModel.addRow(new Object[]{
                    FormatUtils.formatTimestamp(entry.getTimestamp()),
                    entry.getDirection() != null ? entry.getDirection().getDisplayName() : "-",
                    summary,
                    entry.getFileCount(),
                    FormatUtils.formatBytes(entry.getTotalSizeBytes()),
                    entry.getRemoteDeviceName(),
                    entry.getRemoteIpAddress(),
                    entry.getFinalStatus() != null ? entry.getFinalStatus().getDisplayName() : "-",
                    FormatUtils.formatDurationMillis(entry.getDurationMillis())
            });
        }
    }

    private void showSelectedDetails() {
        int row = historyTable.getSelectedRow();
        if (row < 0 || row >= displayedEntries.size()) {
            JOptionPane.showMessageDialog(this, "Select a transfer row to inspect its details.",
                    "No Row Selected", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        HistoryEntry entry = displayedEntries.get(row);
        StringBuilder sb = new StringBuilder();
        sb.append("Transfer ID: ").append(entry.getTransferId()).append("\n");
        sb.append("Timestamp: ").append(FormatUtils.formatTimestamp(entry.getTimestamp())).append("\n");
        sb.append("Direction: ").append(entry.getDirection()).append("\n");
        sb.append("Status: ").append(entry.getFinalStatus()).append("\n");
        sb.append("Remote Device: ").append(entry.getRemoteDeviceName())
                .append(" (").append(entry.getRemoteIpAddress()).append(")\n");
        sb.append("Total Size: ").append(FormatUtils.formatBytes(entry.getTotalSizeBytes()))
                .append(" across ").append(entry.getFileCount()).append(" file(s)\n");
        sb.append("Duration: ").append(FormatUtils.formatDurationMillis(entry.getDurationMillis())).append("\n");
        if (entry.getErrorMessage() != null && !entry.getErrorMessage().isBlank()) {
            sb.append("Notes / Error: ").append(entry.getErrorMessage()).append("\n");
        }
        sb.append("\nFiles:\n");
        for (String name : entry.getFileNames()) {
            sb.append("  • ").append(name).append("\n");
        }

        JTextArea area = new JTextArea(sb.toString());
        area.setEditable(false);
        area.setFont(ThemeManager.fontMono(12));
        JScrollPane sp = new JScrollPane(area);
        sp.setPreferredSize(new Dimension(520, 320));
        JOptionPane.showMessageDialog(this, sp, "Transfer Details", JOptionPane.INFORMATION_MESSAGE);
    }

    private void confirmAndClear() {
        int confirm = JOptionPane.showConfirmDialog(this,
                "Are you sure you want to permanently clear all transfer history?",
                "Clear Transfer History",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (confirm == JOptionPane.YES_OPTION) {
            historyService.clearHistory();
            refreshData();
        }
    }

    public void refreshTheme() {
        setBackground(ThemeManager.contentBg());
        titleLabel.setForeground(ThemeManager.textPrimary());
        searchField.setBackground(ThemeManager.inputBg());
        searchField.setForeground(ThemeManager.textPrimary());
        dateField.setBackground(ThemeManager.inputBg());
        dateField.setForeground(ThemeManager.textPrimary());
        historyTable.setBackground(ThemeManager.cardBg());
        historyTable.setForeground(ThemeManager.textPrimary());
        filterCard.repaint();
        repaint();
    }
}

package com.droplink.ui;

import com.droplink.config.AppConfig;
import com.droplink.model.TransferStatus;

import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Font;

/**
 * Centralizes color palette, typography, and Light/Dark theme switching for DropLink.
 */
public final class ThemeManager {

    public static final Color SIDEBAR_BG = new Color(17, 24, 39);       // #111827
    public static final Color SIDEBAR_HOVER = new Color(31, 41, 55);    // #1F2937
    public static final Color SIDEBAR_ACTIVE = new Color(37, 99, 235);  // #2563EB
    public static final Color SIDEBAR_TEXT = new Color(226, 232, 240);
    public static final Color SIDEBAR_MUTED = new Color(148, 163, 184);

    public static final Color ACCENT_BLUE = new Color(37, 99, 235);     // #2563EB
    public static final Color ACCENT_BLUE_HOVER = new Color(29, 78, 216);
    public static final Color SUCCESS_GREEN = new Color(22, 163, 74);
    public static final Color WARNING_AMBER = new Color(217, 119, 6);
    public static final Color DANGER_RED = new Color(220, 38, 38);
    public static final Color DANGER_RED_HOVER = new Color(185, 28, 28);

    private static volatile boolean darkMode = false;

    private ThemeManager() {
    }

    public static void applyTheme(String themeName) {
        darkMode = AppConfig.THEME_DARK.equalsIgnoreCase(themeName);
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {
            // Keep default look and feel if cross-platform fails.
        }
        Font base = fontRegular(13);
        UIManager.put("Label.font", base);
        UIManager.put("Button.font", fontSemiBold(13));
        UIManager.put("TextField.font", base);
        UIManager.put("ComboBox.font", base);
        UIManager.put("Table.font", base);
        UIManager.put("TableHeader.font", fontSemiBold(12));
        UIManager.put("CheckBox.font", base);
        UIManager.put("Spinner.font", base);
        UIManager.put("OptionPane.messageFont", base);
        UIManager.put("OptionPane.buttonFont", fontSemiBold(12));
    }

    public static boolean isDarkMode() {
        return darkMode;
    }

    public static Color contentBg() {
        return darkMode ? new Color(15, 23, 42) : new Color(248, 250, 252);
    }

    public static Color cardBg() {
        return darkMode ? new Color(30, 41, 59) : Color.WHITE;
    }

    public static Color subtleBg() {
        return darkMode ? new Color(51, 65, 85) : new Color(241, 245, 249);
    }

    public static Color borderColor() {
        return darkMode ? new Color(51, 65, 85) : new Color(226, 232, 240);
    }

    public static Color textPrimary() {
        return darkMode ? new Color(241, 245, 249) : new Color(15, 23, 42);
    }

    public static Color textSecondary() {
        return darkMode ? new Color(148, 163, 184) : new Color(100, 116, 139);
    }

    public static Color inputBg() {
        return darkMode ? new Color(15, 23, 42) : Color.WHITE;
    }

    public static Color noticeBg() {
        return darkMode ? new Color(30, 58, 138, 90) : new Color(239, 246, 255);
    }

    public static Color noticeBorder() {
        return darkMode ? new Color(59, 130, 246) : new Color(191, 219, 254);
    }

    public static Color statusColor(TransferStatus status) {
        if (status == null) {
            return textSecondary();
        }
        return switch (status) {
            case COMPLETED -> SUCCESS_GREEN;
            case TRANSFERRING, CONNECTING -> ACCENT_BLUE;
            case WAITING_FOR_APPROVAL, VERIFYING, PENDING -> WARNING_AMBER;
            case FAILED, REJECTED -> DANGER_RED;
            case CANCELLED -> new Color(100, 116, 139);
        };
    }

    public static Font fontRegular(int size) {
        return new Font("Segoe UI", Font.PLAIN, size);
    }

    public static Font fontSemiBold(int size) {
        return new Font("Segoe UI", Font.BOLD, size);
    }

    public static Font fontMono(int size) {
        return new Font("Consolas", Font.PLAIN, size);
    }
}

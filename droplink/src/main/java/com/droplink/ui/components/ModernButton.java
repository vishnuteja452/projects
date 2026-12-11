package com.droplink.ui.components;

import com.droplink.ui.ThemeManager;

import javax.swing.JButton;
import javax.swing.border.EmptyBorder;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

/**
 * Modern rounded button supporting primary, secondary, and danger visual styles.
 */
public class ModernButton extends JButton {

    public enum Style {
        PRIMARY, SECONDARY, DANGER
    }

    private Style style;
    private boolean hovered = false;

    public ModernButton(String text) {
        this(text, Style.PRIMARY);
    }

    public ModernButton(String text, Style style) {
        super(text);
        this.style = style;
        setFocusPainted(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setFont(ThemeManager.fontSemiBold(13));
        setBorder(new EmptyBorder(8, 16, 8, 16));

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hovered = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hovered = false;
                repaint();
            }
        });
    }

    public void setButtonStyle(Style style) {
        this.style = style;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        Color bg;
        Color fg;
        Color border = null;

        if (!isEnabled()) {
            bg = ThemeManager.subtleBg();
            fg = ThemeManager.textSecondary();
        } else {
            switch (style) {
                case PRIMARY -> {
                    bg = hovered ? ThemeManager.ACCENT_BLUE_HOVER : ThemeManager.ACCENT_BLUE;
                    fg = Color.WHITE;
                }
                case DANGER -> {
                    bg = hovered ? ThemeManager.DANGER_RED_HOVER : ThemeManager.DANGER_RED;
                    fg = Color.WHITE;
                }
                case SECONDARY -> {
                    bg = hovered ? ThemeManager.subtleBg() : ThemeManager.cardBg();
                    fg = ThemeManager.textPrimary();
                    border = ThemeManager.borderColor();
                }
                default -> {
                    bg = ThemeManager.ACCENT_BLUE;
                    fg = Color.WHITE;
                }
            }
        }

        setForeground(fg);
        RoundRectangle2D rect = new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1f, getHeight() - 1f, 10, 10);
        g2.setColor(bg);
        g2.fill(rect);
        if (border != null) {
            g2.setColor(border);
            g2.draw(rect);
        }

        g2.dispose();
        super.paintComponent(g);
    }
}

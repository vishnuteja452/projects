package com.droplink.ui.components;

import com.droplink.ui.ThemeManager;

import javax.swing.JComponent;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

/**
 * Smoothly painted rounded progress bar reflecting actual byte transfer progress.
 */
public class ProgressPanel extends JComponent {

    private int percent = 0;
    private Color fillColor = ThemeManager.ACCENT_BLUE;

    public ProgressPanel() {
        setPreferredSize(new Dimension(200, 10));
        setMinimumSize(new Dimension(80, 10));
    }

    public void setProgress(int percent, Color fillColor) {
        this.percent = Math.max(0, Math.min(100, percent));
        this.fillColor = fillColor != null ? fillColor : ThemeManager.ACCENT_BLUE;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        g2.setColor(ThemeManager.subtleBg());
        g2.fill(new RoundRectangle2D.Float(0, 0, w, h, h, h));

        if (percent > 0) {
            float fillW = Math.max(h, (w * percent) / 100f);
            g2.setColor(fillColor);
            g2.fill(new RoundRectangle2D.Float(0, 0, Math.min(w, fillW), h, h, h));
        }

        g2.dispose();
    }
}

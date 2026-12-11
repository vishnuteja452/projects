package com.droplink.ui.components;

import javax.swing.Icon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

/**
 * Generates crisp vector-style Java2D icons for sidebar navigation and UI actions.
 */
public final class IconFactory {

    public enum Kind {
        LOGO, DASHBOARD, SEND, RECEIVE, DEVICES, HISTORY, SETTINGS, SHIELD
    }

    private IconFactory() {
    }

    public static Icon create(Kind kind, int size, Color color) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
                g2.translate(x, y);
                g2.setColor(color);
                g2.setStroke(new BasicStroke(Math.max(1.5f, size / 10f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                draw(g2, kind, size);
                g2.dispose();
            }

            @Override
            public int getIconWidth() {
                return size;
            }

            @Override
            public int getIconHeight() {
                return size;
            }
        };
    }

    private static void draw(Graphics2D g2, Kind kind, int s) {
        int p = Math.max(2, s / 8);
        int w = s - 2 * p;
        switch (kind) {
            case LOGO -> {
                g2.fill(new RoundRectangle2D.Float(0, 0, s, s, s * 0.28f, s * 0.28f));
                g2.setColor(Color.WHITE);
                g2.setStroke(new BasicStroke(Math.max(2f, s / 11f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                int r = Math.max(3, s / 5);
                g2.drawOval(p + 1, p + 1, r, r);
                g2.drawOval(s - p - r - 1, s - p - r - 1, r, r);
                g2.drawLine(p + 1 + r, p + 1 + r / 2, s - p - r - 1, s - p - r / 2 - 1);
                g2.drawLine(p + 1 + r / 2, p + 1 + r, s - p - r / 2 - 1, s - p - r - 1);
            }
            case DASHBOARD -> {
                int half = (w - 3) / 2;
                g2.drawRoundRect(p, p, half, half, 3, 3);
                g2.drawRoundRect(p + half + 3, p, half, half, 3, 3);
                g2.drawRoundRect(p, p + half + 3, half, half, 3, 3);
                g2.drawRoundRect(p + half + 3, p + half + 3, half, half, 3, 3);
            }
            case SEND -> {
                int midX = s / 2;
                g2.drawLine(midX, s - p - 2, midX, p + 1);
                g2.drawLine(midX, p + 1, midX - w / 3, p + 1 + w / 3);
                g2.drawLine(midX, p + 1, midX + w / 3, p + 1 + w / 3);
                g2.drawLine(p, s - p, s - p, s - p);
            }
            case RECEIVE -> {
                int midX = s / 2;
                g2.drawLine(midX, p, midX, s - p - 3);
                g2.drawLine(midX, s - p - 3, midX - w / 3, s - p - 3 - w / 3);
                g2.drawLine(midX, s - p - 3, midX + w / 3, s - p - 3 - w / 3);
                g2.drawLine(p, s - p, s - p, s - p);
            }
            case DEVICES -> {
                g2.drawRoundRect(p, p + 1, w, (int) (w * 0.65), 3, 3);
                g2.drawLine(s / 2, p + 1 + (int) (w * 0.65), s / 2, s - p);
                g2.drawLine(p + w / 4, s - p, s - p - w / 4, s - p);
            }
            case HISTORY -> {
                g2.drawOval(p, p, w, w);
                g2.drawLine(s / 2, p + w / 4, s / 2, s / 2);
                g2.drawLine(s / 2, s / 2, s / 2 + w / 4, s / 2 + w / 6);
            }
            case SETTINGS -> {
                g2.drawOval(p + w / 4, p + w / 4, w / 2, w / 2);
                g2.drawOval(p, p, w, w);
            }
            case SHIELD -> {
                int[] xs = {s / 2, s - p, s - p, s / 2, p, p};
                int[] ys = {p, p + w / 4, p + (int) (w * 0.62), s - p, p + (int) (w * 0.62), p + w / 4};
                g2.drawPolygon(xs, ys, 6);
            }
        }
    }
}

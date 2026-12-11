package com.droplink.ui.components;

import com.droplink.ui.ThemeManager;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

/**
 * Rounded card container with anti-aliased background and 1px border.
 */
public class RoundedPanel extends JPanel {

    private int arc = 14;
    private Color customBackground;
    private Color customBorder;

    public RoundedPanel() {
        setOpaque(false);
    }

    public RoundedPanel(LayoutManager layout) {
        super(layout);
        setOpaque(false);
    }

    public RoundedPanel(LayoutManager layout, int arc) {
        super(layout);
        this.arc = arc;
        setOpaque(false);
    }

    public void setCardColors(Color background, Color border) {
        this.customBackground = background;
        this.customBorder = border;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        Color bg = customBackground != null ? customBackground : ThemeManager.cardBg();
        Color border = customBorder != null ? customBorder : ThemeManager.borderColor();

        RoundRectangle2D shape = new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1f, getHeight() - 1f, arc, arc);
        g2.setColor(bg);
        g2.fill(shape);

        g2.setColor(border);
        g2.setStroke(new BasicStroke(1f));
        g2.draw(shape);

        g2.dispose();
        super.paintComponent(g);
    }
}

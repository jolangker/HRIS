package hris.ui;

import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import javax.swing.*;

/**
 * Clean flat rounded surface with crisp 1px hairline border (Swiss Daylight card style).
 */
public class RoundedPanel extends JPanel {

    private int radius;
    private Color borderColor = AppTheme.BORDER;

    public RoundedPanel() {
        this(AppTheme.RADIUS_CARD, 0);
    }

    public RoundedPanel(int radius) {
        this(radius, 0);
    }

    public RoundedPanel(int radius, int ignoredShadowSize) {
        this.radius = radius;
        setOpaque(false);
        setBackground(AppTheme.SURFACE);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        double w = getWidth() - 1.0;
        double h = getHeight() - 1.0;
        Shape round = new RoundRectangle2D.Double(0.5, 0.5, Math.max(0, w - 0.5), Math.max(0, h - 0.5), radius, radius);

        g2.setColor(getBackground());
        g2.fill(round);
        g2.dispose();
        super.paintComponent(g);
    }

    @Override
    public void paint(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Shape clip = new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), radius, radius);
        g2.clip(clip);
        super.paint(g2);
        g2.dispose();

        if (borderColor != null) {
            Graphics2D gb = (Graphics2D) g.create();
            gb.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            double w = getWidth() - 1.0;
            double h = getHeight() - 1.0;
            Shape round = new RoundRectangle2D.Double(0.5, 0.5, Math.max(0, w - 0.5), Math.max(0, h - 0.5), radius, radius);
            gb.setColor(borderColor);
            gb.setStroke(new BasicStroke(1f));
            gb.draw(round);
            gb.dispose();
        }
    }

    public void setRadius(int radius) {
        this.radius = radius;
        repaint();
    }

    public void setBorderColor(Color borderColor) {
        this.borderColor = borderColor;
        repaint();
    }
}

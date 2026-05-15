package hris.ui;

import java.awt.*;
import javax.swing.*;

public class RoundedPanel extends JPanel {

    private int radius;
    private int shadowSize;
    private Color shadowColor = new Color(0, 0, 0, 30);

    public RoundedPanel() {
        this(20, 4);
    }

    public RoundedPanel(int radius) {
        this(radius, 4);
    }

    public RoundedPanel(int radius, int shadowSize) {
        this.radius = radius;
        this.shadowSize = shadowSize;
        setOpaque(false);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();

        if (shadowSize > 0) {
            g2.setColor(shadowColor);
            g2.fillRoundRect(shadowSize, shadowSize,
                    w - shadowSize - 1, h - shadowSize - 1,
                    radius, radius);
        }

        g2.setColor(getBackground());
        g2.fillRoundRect(0, 0, w - shadowSize - 1, h - 1,
                radius, radius);

        g2.dispose();
        super.paintComponent(g);
    }

    public void setRadius(int radius) {
        this.radius = radius;
        repaint();
    }

    public void setShadowSize(int shadowSize) {
        this.shadowSize = shadowSize;
        repaint();
    }

    public void setShadowColor(Color shadowColor) {
        this.shadowColor = shadowColor;
        repaint();
    }
}

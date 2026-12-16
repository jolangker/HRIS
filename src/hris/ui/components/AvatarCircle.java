package hris.ui.components;

import hris.ui.AppTheme;
import java.awt.*;
import javax.swing.*;

/**
 * Circular initials avatar (e.g. "RW") matching Swiss Daylight user card & profile header.
 */
public class AvatarCircle extends JComponent {

    private final String initials;
    private final int diameter;
    private final Color bg;
    private final Color fg;

    public AvatarCircle(String fullName, int diameter) {
        this(fullName, diameter, AppTheme.NEUTRAL_SOFT, AppTheme.TEXT_SECONDARY);
    }

    public AvatarCircle(String fullName, int diameter, Color bg, Color fg) {
        this.initials = extractInitials(fullName);
        this.diameter = diameter;
        this.bg = bg;
        this.fg = fg;
        Dimension dim = new Dimension(diameter, diameter);
        setPreferredSize(dim);
        setMinimumSize(dim);
        setMaximumSize(dim);
        setOpaque(false);
    }

    public static String extractInitials(String fullName) {
        if (fullName == null || fullName.trim().isEmpty()) return "?";
        String[] parts = fullName.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
        }
        return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1)).toUpperCase();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        g2.setColor(bg);
        g2.fillOval(0, 0, diameter - 1, diameter - 1);

        g2.setColor(AppTheme.BORDER);
        g2.drawOval(0, 0, diameter - 1, diameter - 1);

        g2.setColor(fg);
        int fontSize = Math.max(11, Math.round(diameter * 0.36f));
        g2.setFont(AppTheme.sansSemiBold(fontSize));
        FontMetrics fm = g2.getFontMetrics();
        int tx = (diameter - fm.stringWidth(initials)) / 2;
        int ty = (diameter - fm.getHeight()) / 2 + fm.getAscent();
        g2.drawString(initials, tx, ty);

        g2.dispose();
    }
}

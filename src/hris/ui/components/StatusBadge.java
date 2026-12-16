package hris.ui.components;

import hris.ui.AppTheme;
import java.awt.*;
import javax.swing.*;
import javax.swing.table.TableCellRenderer;

/**
 * Pill-shaped semantic status badge component & JTable cell renderer.
 */
public class StatusBadge extends JLabel {

    private Color pillBg;
    private Color pillFg;

    public StatusBadge(String text, Color bg, Color fg) {
        super(text);
        this.pillBg = bg;
        this.pillFg = fg;
        setOpaque(false);
        setFont(AppTheme.FONT_SMALL_BOLD);
        setForeground(fg);
        setHorizontalAlignment(SwingConstants.CENTER);
        setBorder(BorderFactory.createEmptyBorder(3, 10, 3, 10));
    }

    public static StatusBadge forStatus(String rawStatus) {
        String label = formatLabel(rawStatus);
        Color[] palette = paletteFor(rawStatus);
        return new StatusBadge(label, palette[0], palette[1]);
    }

    public static StatusBadge softInfo(String text) {
        return new StatusBadge(text, AppTheme.ACCENT_SOFT, AppTheme.ACCENT_SOFT_TXT);
    }

    public static StatusBadge softWarning(String text) {
        return new StatusBadge(text, AppTheme.WARNING_SOFT, AppTheme.WARNING_TEXT);
    }

    public static StatusBadge softDanger(String text) {
        return new StatusBadge(text, AppTheme.DANGER_SOFT, AppTheme.DANGER_TEXT);
    }

    public static StatusBadge softNeutral(String text) {
        return new StatusBadge(text, AppTheme.NEUTRAL_SOFT, AppTheme.NEUTRAL_TEXT);
    }

    public void updateStyle(String rawStatus) {
        setText(formatLabel(rawStatus));
        Color[] palette = paletteFor(rawStatus);
        this.pillBg = palette[0];
        this.pillFg = palette[1];
        setForeground(pillFg);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(pillBg);
        int h = getHeight();
        g2.fillRoundRect(0, 0, getWidth(), h, h, h);
        g2.dispose();
        super.paintComponent(g);
    }

    public static String formatLabel(String raw) {
        if (raw == null || raw.trim().isEmpty()) return "\u2014";
        String s = raw.trim();
        if ("Leave".equalsIgnoreCase(s)) return "On Leave";
        return s;
    }

    public static Color[] paletteFor(String raw) {
        if (raw == null) {
            return new Color[]{AppTheme.NEUTRAL_SOFT, AppTheme.NEUTRAL_TEXT};
        }
        String s = raw.trim().toLowerCase();
        switch (s) {
            case "present":
            case "approved":
            case "active":
                return new Color[]{AppTheme.SUCCESS_SOFT, AppTheme.SUCCESS_TEXT};
            case "late":
            case "pending":
                return new Color[]{AppTheme.WARNING_SOFT, AppTheme.WARNING_TEXT};
            case "leave":
            case "on leave":
            case "annual":
            case "sick":
            case "admin":
                return new Color[]{AppTheme.INFO_SOFT, AppTheme.INFO_TEXT};
            case "rejected":
            case "absent":
            case "inactive":
            case "cancelled":
            case "resigned":
            case "terminated":
                return new Color[]{AppTheme.DANGER_SOFT, AppTheme.DANGER_TEXT};
            default:
                return new Color[]{AppTheme.NEUTRAL_SOFT, AppTheme.NEUTRAL_TEXT};
        }
    }

    public static TableCellRenderer tableRenderer() {
        return new StatusCellRenderer();
    }

    private static final class StatusCellRenderer extends JPanel implements TableCellRenderer {
        private final StatusBadge badge = new StatusBadge("", AppTheme.NEUTRAL_SOFT, AppTheme.NEUTRAL_TEXT);

        StatusCellRenderer() {
            super(new FlowLayout(FlowLayout.LEFT, 12, 8));
            setOpaque(true);
            add(badge);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            String str = value != null ? value.toString() : "";
            if (str.trim().isEmpty() || "-".equals(str.trim()) || "\u2014".equals(str.trim())) {
                badge.setVisible(false);
            } else {
                badge.setVisible(true);
                badge.updateStyle(str);
            }
            setBackground(isSelected ? AppTheme.ACCENT_SOFT : AppTheme.SURFACE);
            setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, AppTheme.ROW_DIVIDER));
            return this;
        }
    }
}

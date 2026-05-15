package hris.ui;

import javax.swing.*;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.*;

public class AppStyles {

    public static final String FONT_FAMILY = "Segoe UI";

    public static final Color PRIMARY   = new Color(59, 130, 246);
    public static final Color SUCCESS   = new Color(34, 197, 94);
    public static final Color DANGER    = new Color(239, 68, 68);
    public static final Color WARNING   = new Color(245, 158, 11);
    public static final Color SECONDARY = new Color(107, 114, 128);
    public static final Color INFO      = new Color(99, 102, 241);

    public static final Color TEXT          = new Color(31, 41, 55);
    public static final Color MUTED_TEXT    = new Color(107, 114, 128);
    public static final Color BORDER        = new Color(209, 213, 219);
    public static final Color TABLE_HEADER_BG = new Color(243, 244, 246);

    private static final int CORNER_RADIUS = 10;

    public static void styleButton(JButton btn, Color bg) {
        btn.setBackground(bg);
        btn.setForeground(Color.WHITE);
        btn.setContentAreaFilled(false);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setOpaque(false);
        btn.setFont(new Font(FONT_FAMILY, Font.BOLD, 12));
        btn.setMinimumSize(new Dimension(0, 28));
        btn.setPreferredSize(new Dimension(Math.max(btn.getPreferredSize().width, 80), 28));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
            @Override
            public void paint(Graphics g, JComponent c) {
                JButton button = (JButton) c;
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                if (!button.isEnabled()) {
                    g2.setColor(new Color(bg.getRed(), bg.getGreen(), bg.getBlue(), 120));
                } else {
                    g2.setColor(bg);
                }
                g2.fillRoundRect(0, 0, c.getWidth() - 1, c.getHeight() - 1, CORNER_RADIUS, CORNER_RADIUS);
                g2.dispose();
                super.paint(g, c);
            }
        });
    }

    public static void stylePrimaryButton(JButton btn) {
        styleButton(btn, PRIMARY);
    }

    public static void styleSuccessButton(JButton btn) {
        styleButton(btn, SUCCESS);
    }

    public static void styleDangerButton(JButton btn) {
        styleButton(btn, DANGER);
    }

    public static void styleSecondaryButton(JButton btn) {
        styleButton(btn, SECONDARY);
    }

    public static void styleWarningButton(JButton btn) {
        styleButton(btn, WARNING);
    }

    public static void styleInfoButton(JButton btn) {
        styleButton(btn, INFO);
    }

    public static JButton makeRoundedButton(String text, Color bg) {
        JButton btn = new JButton(text);
        styleButton(btn, bg);
        return btn;
    }

    public static void styleTextField(JTextField field) {
        field.setFont(new Font(FONT_FAMILY, Font.PLAIN, 13));
        field.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(BORDER, 1),
                BorderFactory.createEmptyBorder(4, 6, 4, 6)));
        field.setBackground(Color.WHITE);
    }

    public static void stylePasswordField(JPasswordField field) {
        field.setFont(new Font(FONT_FAMILY, Font.PLAIN, 13));
        field.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(BORDER, 1),
                BorderFactory.createEmptyBorder(4, 6, 4, 6)));
        field.setBackground(Color.WHITE);
    }

    public static void styleTextArea(JTextArea area) {
        area.setFont(new Font(FONT_FAMILY, Font.PLAIN, 12));
        area.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(BORDER, 1),
                BorderFactory.createEmptyBorder(4, 6, 4, 6)));
        area.setBackground(Color.WHITE);
    }

    public static void styleComboBox(JComboBox<?> combo) {
        combo.setFont(new Font(FONT_FAMILY, Font.PLAIN, 13));
        combo.setPreferredSize(new Dimension(combo.getPreferredSize().width, 26));
    }

    public static void styleTable(JTable table) {
        table.setFont(new Font(FONT_FAMILY, Font.PLAIN, 12));
        table.setRowHeight(26);
        table.setGridColor(BORDER);
        table.setSelectionBackground(PRIMARY);
        table.setSelectionForeground(Color.WHITE);

        JTableHeader header = table.getTableHeader();
        header.setFont(new Font(FONT_FAMILY, Font.BOLD, 12));
        header.setBackground(TABLE_HEADER_BG);
        header.setForeground(TEXT);
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 28));

        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer();
        renderer.setFont(new Font(FONT_FAMILY, Font.PLAIN, 12));
        table.setDefaultRenderer(Object.class, renderer);
    }

    public static void styleScrollPane(JScrollPane scroll) {
        scroll.setBorder(new LineBorder(BORDER, 1));
    }

    public static void styleTabbedPane(JTabbedPane tabs) {
        tabs.setFont(new Font(FONT_FAMILY, Font.PLAIN, 13));
    }

    public static void styleTitleLabel(JLabel label) {
        label.setFont(new Font(FONT_FAMILY, Font.BOLD, 18));
        label.setForeground(TEXT);
    }

    public static void styleSectionHeader(JLabel label) {
        label.setFont(new Font(FONT_FAMILY, Font.BOLD, 14));
        label.setForeground(PRIMARY);
    }

    public static void styleSmallSecondaryButton(AbstractButton btn) {
        btn.setBackground(SECONDARY);
        btn.setForeground(Color.WHITE);
        btn.setContentAreaFilled(false);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setOpaque(false);
        btn.setFont(new Font(FONT_FAMILY, Font.PLAIN, 11));
        btn.setPreferredSize(new Dimension(60, 26));
        btn.setMinimumSize(new Dimension(60, 26));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }
}

package hris.ui.components;

import hris.ui.AppTheme;
import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;

/**
 * Swiss Daylight table styling: clean horizontal hairlines, spacious 42px rows,
 * crisp muted header, soft cobalt selection, optional monospace & status pill columns.
 */
public final class ModernTable {

    private ModernTable() {}

    public static void apply(JTable table) {
        table.setFont(AppTheme.FONT_BODY);
        table.setRowHeight(42);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setGridColor(AppTheme.ROW_DIVIDER);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setBackground(AppTheme.SURFACE);
        table.setForeground(AppTheme.TEXT_PRIMARY);
        table.setSelectionBackground(AppTheme.ACCENT_SOFT);
        table.setSelectionForeground(AppTheme.TEXT_PRIMARY);
        table.setFillsViewportHeight(true);
        table.setFocusable(true);

        JTableHeader header = table.getTableHeader();
        if (header != null) {
            header.setReorderingAllowed(false);
            header.setFont(AppTheme.FONT_SMALL_BOLD);
            header.setBackground(AppTheme.SURFACE_SUBTLE);
            header.setForeground(AppTheme.TEXT_SECONDARY);
            header.setPreferredSize(new Dimension(0, 38));
            header.setDefaultRenderer(new CleanHeaderRenderer());
        }

        table.setDefaultRenderer(Object.class, new CleanCellRenderer(false));
    }

    public static void setMonoColumn(JTable table, int viewColumnIndex) {
        if (viewColumnIndex >= 0 && viewColumnIndex < table.getColumnModel().getColumnCount()) {
            table.getColumnModel().getColumn(viewColumnIndex).setCellRenderer(new CleanCellRenderer(true));
        }
    }

    public static void setStatusColumn(JTable table, int viewColumnIndex) {
        if (viewColumnIndex >= 0 && viewColumnIndex < table.getColumnModel().getColumnCount()) {
            table.getColumnModel().getColumn(viewColumnIndex).setCellRenderer(StatusBadge.tableRenderer());
        }
    }

    public static JScrollPane wrapInScrollPane(JTable table) {
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(AppTheme.SURFACE);
        scroll.setBackground(AppTheme.SURFACE);
        return scroll;
    }

    public static JPanel createEmptyState(String iconName, String title, String subtitle) {
        JPanel empty = new JPanel();
        empty.setLayout(new BoxLayout(empty, BoxLayout.Y_AXIS));
        empty.setOpaque(false);
        empty.setBorder(new EmptyBorder(40, 24, 40, 24));

        JLabel iconLbl = new JLabel(Icons.get(iconName, 28, AppTheme.TEXT_MUTED));
        iconLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        empty.add(iconLbl);
        empty.add(Box.createVerticalStrut(10));

        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(AppTheme.FONT_SUBSECTION);
        titleLbl.setForeground(AppTheme.TEXT_PRIMARY);
        titleLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        empty.add(titleLbl);

        if (subtitle != null && !subtitle.isEmpty()) {
            empty.add(Box.createVerticalStrut(4));
            JLabel subLbl = new JLabel(subtitle);
            subLbl.setFont(AppTheme.FONT_SMALL);
            subLbl.setForeground(AppTheme.TEXT_SECONDARY);
            subLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
            empty.add(subLbl);
        }
        return empty;
    }

    private static final class CleanHeaderRenderer extends DefaultTableCellRenderer {
        CleanHeaderRenderer() {
            setOpaque(true);
            setHorizontalAlignment(SwingConstants.LEFT);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            setFont(AppTheme.FONT_SMALL_BOLD);
            setBackground(AppTheme.SURFACE_SUBTLE);
            setForeground(AppTheme.TEXT_SECONDARY);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, AppTheme.BORDER),
                    new EmptyBorder(0, 14, 0, 14)));
            return this;
        }
    }

    private static final class CleanCellRenderer extends DefaultTableCellRenderer {
        private final boolean mono;

        CleanCellRenderer(boolean mono) {
            this.mono = mono;
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            setFont(mono ? AppTheme.FONT_MONO_CELL : AppTheme.FONT_BODY);
            setForeground(isSelected ? AppTheme.TEXT_PRIMARY : (mono ? AppTheme.TEXT_SECONDARY : AppTheme.TEXT_PRIMARY));
            setBackground(isSelected ? AppTheme.ACCENT_SOFT : AppTheme.SURFACE);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, AppTheme.ROW_DIVIDER),
                    new EmptyBorder(0, 14, 0, 14)));
            return this;
        }
    }
}

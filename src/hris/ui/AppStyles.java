package hris.ui;

import com.formdev.flatlaf.FlatClientProperties;
import hris.ui.components.ModernTable;
import hris.ui.components.UiButtons;
import javax.swing.*;
import javax.swing.border.LineBorder;
import java.awt.*;

/**
 * Shared styling helpers backed by Swiss Daylight (AppTheme + FlatLaf).
 * Preserves existing public constants/methods for compatibility.
 */
public class AppStyles {

    public static final String FONT_FAMILY = AppTheme.FONT_SANS;

    public static final Color PRIMARY   = AppTheme.ACCENT;
    public static final Color SUCCESS   = AppTheme.SUCCESS;
    public static final Color DANGER    = AppTheme.DANGER;
    public static final Color WARNING   = AppTheme.WARNING;
    public static final Color SECONDARY = AppTheme.TEXT_SECONDARY;
    public static final Color INFO      = AppTheme.ACCENT;

    public static final Color TEXT            = AppTheme.TEXT_PRIMARY;
    public static final Color MUTED_TEXT      = AppTheme.TEXT_SECONDARY;
    public static final Color BORDER          = AppTheme.BORDER;
    public static final Color TABLE_HEADER_BG = AppTheme.SURFACE_SUBTLE;

    public static void styleButton(JButton btn, Color bg) {
        if (PRIMARY.equals(bg)) {
            UiButtons.applyPrimary(btn);
        } else if (DANGER.equals(bg)) {
            UiButtons.applyDanger(btn);
        } else if (SUCCESS.equals(bg)) {
            UiButtons.applySuccess(btn);
        } else if (SECONDARY.equals(bg)) {
            UiButtons.applySecondary(btn);
        } else {
            UiButtons.applyTinted(btn, bg);
        }
    }

    public static void stylePrimaryButton(JButton btn) {
        UiButtons.applyPrimary(btn);
    }

    public static void styleSuccessButton(JButton btn) {
        UiButtons.applySuccess(btn);
    }

    public static void styleDangerButton(JButton btn) {
        UiButtons.applyDanger(btn);
    }

    public static void styleSecondaryButton(JButton btn) {
        UiButtons.applySecondary(btn);
    }

    public static void styleWarningButton(JButton btn) {
        UiButtons.applySecondary(btn);
    }

    public static void styleInfoButton(JButton btn) {
        UiButtons.applySecondary(btn);
    }

    public static JButton makeRoundedButton(String text, Color bg) {
        JButton btn = new JButton(text);
        styleButton(btn, bg);
        return btn;
    }

    public static void styleTextField(JTextField field) {
        field.setFont(AppTheme.FONT_BODY);
        field.putClientProperty(FlatClientProperties.STYLE,
                "arc: 8; margin: 5,10,5,10; borderColor: #CBD5E1; focusedBorderColor: #2563EB; background: #FFFFFF;");
    }

    public static void stylePasswordField(JPasswordField field) {
        field.setFont(AppTheme.FONT_BODY);
        field.putClientProperty(FlatClientProperties.STYLE,
                "arc: 8; margin: 5,10,5,10; borderColor: #CBD5E1; focusedBorderColor: #2563EB; background: #FFFFFF; showRevealButton: true;");
    }

    public static void styleTextArea(JTextArea area) {
        area.setFont(AppTheme.FONT_BODY);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setBackground(AppTheme.SURFACE);
        area.setForeground(AppTheme.TEXT_PRIMARY);
        area.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
    }

    public static void styleComboBox(JComboBox<?> combo) {
        combo.setFont(AppTheme.FONT_BODY);
        combo.putClientProperty(FlatClientProperties.STYLE,
                "arc: 8; padding: 5,8,5,8; borderColor: #CBD5E1; background: #FFFFFF;");
    }

    public static void styleTable(JTable table) {
        ModernTable.apply(table);
    }

    public static void styleScrollPane(JScrollPane scroll) {
        scroll.setBorder(new LineBorder(AppTheme.BORDER, 1));
        scroll.getViewport().setBackground(AppTheme.SURFACE);
    }

    public static void styleTabbedPane(JTabbedPane tabs) {
        tabs.setFont(AppTheme.FONT_BODY_BOLD);
        tabs.putClientProperty(FlatClientProperties.TABBED_PANE_TAB_TYPE,
                FlatClientProperties.TABBED_PANE_TAB_TYPE_UNDERLINED);
    }

    public static void styleTitleLabel(JLabel label) {
        label.setFont(AppTheme.FONT_PAGE_TITLE);
        label.setForeground(AppTheme.TEXT_PRIMARY);
    }

    public static void styleSectionHeader(JLabel label) {
        label.setFont(AppTheme.FONT_SECTION);
        label.setForeground(AppTheme.TEXT_PRIMARY);
    }

    public static void styleSmallSecondaryButton(AbstractButton btn) {
        if (btn instanceof JButton) {
            UiButtons.applySecondary((JButton) btn);
        }
    }
}

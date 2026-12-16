package hris.ui.components;

import com.formdev.flatlaf.FlatClientProperties;
import hris.ui.AppTheme;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Insets;
import javax.swing.Icon;
import javax.swing.JButton;

/**
 * Factory and styling utilities for Swiss Daylight FlatLaf buttons.
 */
public final class UiButtons {

    private UiButtons() {}

    public static JButton primary(String text) {
        return primary(text, null);
    }

    public static JButton primary(String text, Icon icon) {
        JButton btn = new JButton(text, icon);
        applyPrimary(btn);
        return btn;
    }

    public static JButton secondary(String text) {
        return secondary(text, null);
    }

    public static JButton secondary(String text, Icon icon) {
        JButton btn = new JButton(text, icon);
        applySecondary(btn);
        return btn;
    }

    public static JButton success(String text) {
        return success(text, null);
    }

    public static JButton success(String text, Icon icon) {
        JButton btn = new JButton(text, icon);
        applySuccess(btn);
        return btn;
    }

    public static JButton danger(String text) {
        return danger(text, null);
    }

    public static JButton danger(String text, Icon icon) {
        JButton btn = new JButton(text, icon);
        applyDanger(btn);
        return btn;
    }

    public static JButton dangerOutline(String text, Icon icon) {
        JButton btn = new JButton(text, icon);
        applyDangerOutline(btn);
        return btn;
    }

    public static JButton link(String text, Icon icon) {
        JButton btn = new JButton(text, icon);
        btn.setFont(AppTheme.FONT_BODY_BOLD);
        btn.setForeground(AppTheme.ACCENT);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setIconTextGap(6);
        btn.setBorderPainted(false);
        btn.setContentAreaFilled(false);
        btn.setFocusPainted(true);
        btn.setMargin(new Insets(4, 6, 4, 6));
        btn.putClientProperty(FlatClientProperties.STYLE,
                "arc: 6; background: null; hoverBackground: #EFF6FF; pressedBackground: #DBEAFE; foreground: #2563EB;");
        return btn;
    }

    public static JButton iconButton(Icon icon, String tooltip) {
        JButton btn = new JButton(icon);
        btn.setToolTipText(tooltip);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.putClientProperty(FlatClientProperties.STYLE,
                "arc: 8; minimumHeight: 32; minimumWidth: 32; margin: 4,6,4,6; "
                + "background: #FFFFFF; hoverBackground: #F1F5F9; pressedBackground: #E2E8F0; "
                + "borderColor: #E2E8F0; borderWidth: 1;");
        return btn;
    }

    public static void applyPrimary(JButton btn) {
        btn.setFont(AppTheme.FONT_BODY_BOLD);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setIconTextGap(7);
        btn.putClientProperty(FlatClientProperties.STYLE,
                "arc: 8; minimumHeight: 34; margin: 6,14,6,14; "
                + "background: #2563EB; foreground: #FFFFFF; "
                + "hoverBackground: #1D4ED8; pressedBackground: #1E40AF; "
                + "disabledBackground: #93C5FD; disabledText: #FFFFFF; "
                + "borderWidth: 0; focusedBorderColor: #1D4ED8; focusColor: #BFDBFE;");
    }

    public static void applySecondary(JButton btn) {
        btn.setFont(AppTheme.FONT_BODY_BOLD);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setIconTextGap(7);
        btn.putClientProperty(FlatClientProperties.STYLE,
                "arc: 8; minimumHeight: 34; margin: 6,14,6,14; "
                + "background: #FFFFFF; foreground: #334155; "
                + "hoverBackground: #F8FAFC; pressedBackground: #F1F5F9; "
                + "disabledBackground: #F8FAFC; disabledText: #94A3B8; "
                + "borderColor: #CBD5E1; disabledBorderColor: #E2E8F0; borderWidth: 1;");
    }

    public static void applySuccess(JButton btn) {
        btn.setFont(AppTheme.FONT_BODY_BOLD);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setIconTextGap(7);
        btn.putClientProperty(FlatClientProperties.STYLE,
                "arc: 8; minimumHeight: 34; margin: 6,14,6,14; "
                + "background: #16A34A; foreground: #FFFFFF; "
                + "hoverBackground: #15803D; pressedBackground: #166534; "
                + "disabledBackground: #F1F5F9; disabledText: #94A3B8; "
                + "disabledBorderColor: #E2E8F0; borderWidth: 0;");
    }

    public static void applyDanger(JButton btn) {
        btn.setFont(AppTheme.FONT_BODY_BOLD);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setIconTextGap(7);
        btn.putClientProperty(FlatClientProperties.STYLE,
                "arc: 8; minimumHeight: 34; margin: 6,14,6,14; "
                + "background: #DC2626; foreground: #FFFFFF; "
                + "hoverBackground: #B91C1C; pressedBackground: #991B1B; "
                + "disabledBackground: #FECACA; disabledText: #FFFFFF; borderWidth: 0;");
    }

    public static void applyDangerOutline(JButton btn) {
        btn.setFont(AppTheme.FONT_BODY_BOLD);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setIconTextGap(7);
        btn.putClientProperty(FlatClientProperties.STYLE,
                "arc: 8; minimumHeight: 34; margin: 6,14,6,14; "
                + "background: #FFFFFF; foreground: #DC2626; "
                + "hoverBackground: #FEF2F2; pressedBackground: #FEE2E2; "
                + "disabledBackground: #F8FAFC; disabledText: #94A3B8; "
                + "borderColor: #FECACA; disabledBorderColor: #E2E8F0; borderWidth: 1;");
    }

    public static void applyTinted(JButton btn, Color bg) {
        String hex = AppTheme.toHex(bg);
        btn.setFont(AppTheme.FONT_BODY_BOLD);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setIconTextGap(7);
        btn.putClientProperty(FlatClientProperties.STYLE,
                "arc: 8; minimumHeight: 34; margin: 6,14,6,14; "
                + "background: " + hex + "; foreground: #FFFFFF; borderWidth: 0;");
    }
}

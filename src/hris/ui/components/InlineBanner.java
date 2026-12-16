package hris.ui.components;

import hris.ui.AppTheme;
import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/**
 * Inline validation / feedback banner for forms and dialogs (replaces blocking JOptionPane alerts).
 */
public class InlineBanner extends CardPanel {

    private final JLabel messageLabel;

    public InlineBanner() {
        super(new BorderLayout(8, 0));
        setRadius(AppTheme.RADIUS_CONTROL);
        setBorder(new EmptyBorder(8, 12, 8, 12));

        messageLabel = new JLabel();
        messageLabel.setFont(AppTheme.FONT_SMALL_BOLD);
        add(messageLabel, BorderLayout.CENTER);
        setVisible(false);
    }

    public void showError(String message) {
        setBackground(AppTheme.DANGER_SOFT);
        setBorderColor(new Color(0xFECACA));
        messageLabel.setForeground(AppTheme.DANGER_TEXT);
        messageLabel.setText(message);
        setVisible(true);
        revalidate();
        repaint();
    }

    public void showWarning(String message) {
        setBackground(AppTheme.WARNING_SOFT);
        setBorderColor(new Color(0xFDE68A));
        messageLabel.setForeground(AppTheme.WARNING_TEXT);
        messageLabel.setText(message);
        setVisible(true);
        revalidate();
        repaint();
    }

    public void showSuccess(String message) {
        setBackground(AppTheme.SUCCESS_SOFT);
        setBorderColor(new Color(0xBBF7D0));
        messageLabel.setForeground(AppTheme.SUCCESS_TEXT);
        messageLabel.setText(message);
        setVisible(true);
        revalidate();
        repaint();
    }

    public void clear() {
        messageLabel.setText("");
        setVisible(false);
        revalidate();
        repaint();
    }
}

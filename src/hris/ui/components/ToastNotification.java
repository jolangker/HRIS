package hris.ui.components;

import hris.ui.AppTheme;
import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/**
 * Non-blocking Swiss Daylight toast notification anchored at the bottom-right
 * of the active window's JLayeredPane.
 */
public final class ToastNotification {

    public enum Type { SUCCESS, INFO, WARNING, ERROR }

    private ToastNotification() {}

    public static void show(Component anchor, String message, Type type) {
        if (anchor == null) return;
        Window window = SwingUtilities.getWindowAncestor(anchor);
        if (!(window instanceof RootPaneContainer)) {
            return;
        }
        JLayeredPane layeredPane = ((RootPaneContainer) window).getLayeredPane();
        if (layeredPane == null) return;

        Color accent;
        Color bg;
        Color fg;
        String iconName;
        switch (type) {
            case SUCCESS:
                accent = AppTheme.SUCCESS;
                bg = AppTheme.SURFACE;
                fg = AppTheme.TEXT_PRIMARY;
                iconName = "check";
                break;
            case WARNING:
                accent = AppTheme.WARNING;
                bg = AppTheme.SURFACE;
                fg = AppTheme.TEXT_PRIMARY;
                iconName = "approvals";
                break;
            case ERROR:
                accent = AppTheme.DANGER;
                bg = AppTheme.SURFACE;
                fg = AppTheme.TEXT_PRIMARY;
                iconName = "x";
                break;
            default:
                accent = AppTheme.ACCENT;
                bg = AppTheme.SURFACE;
                fg = AppTheme.TEXT_PRIMARY;
                iconName = "approvals";
        }

        CardPanel toast = new CardPanel(new BorderLayout(10, 0));
        toast.setBackground(bg);
        toast.setBorderColor(AppTheme.BORDER_STRONG);
        toast.setBorder(new EmptyBorder(10, 14, 10, 16));

        JLabel iconLbl = new JLabel(Icons.get(iconName, 16, accent));
        JLabel msgLbl = new JLabel(message);
        msgLbl.setFont(AppTheme.FONT_BODY_BOLD);
        msgLbl.setForeground(fg);

        toast.add(iconLbl, BorderLayout.WEST);
        toast.add(msgLbl, BorderLayout.CENTER);

        Dimension pref = toast.getPreferredSize();
        int w = Math.min(Math.max(pref.width + 8, 220), 460);
        int h = pref.height + 2;
        int x = Math.max(16, layeredPane.getWidth() - w - 24);
        int y = Math.max(16, layeredPane.getHeight() - h - 24);
        toast.setBounds(x, y, w, h);

        layeredPane.add(toast, JLayeredPane.POPUP_LAYER);
        layeredPane.revalidate();
        layeredPane.repaint();

        Timer timer = new Timer(3200, e -> {
            layeredPane.remove(toast);
            layeredPane.revalidate();
            layeredPane.repaint();
        });
        timer.setRepeats(false);
        timer.start();
    }

    public static void success(Component anchor, String msg) { show(anchor, msg, Type.SUCCESS); }
    public static void info(Component anchor, String msg)    { show(anchor, msg, Type.INFO); }
    public static void warning(Component anchor, String msg) { show(anchor, msg, Type.WARNING); }
    public static void error(Component anchor, String msg)   { show(anchor, msg, Type.ERROR); }
}

package hris.ui;

import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/**
 * Swiss Daylight sub-navigation pill item for SettingsPanel.
 */
public class SettingsNavItem extends JPanel {

    private final String itemName;
    private final JLabel label;
    private boolean selected;
    private boolean hovered;
    private final List<ActionListener> actionListeners = new ArrayList<>();

    public SettingsNavItem(String text) {
        this.itemName = text;
        setLayout(new BorderLayout());
        setOpaque(false);
        setPreferredSize(new Dimension(0, 36));
        setMinimumSize(new Dimension(0, 36));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        label = new JLabel(text);
        label.setFont(AppTheme.FONT_BODY);
        label.setForeground(AppTheme.TEXT_SECONDARY);
        label.setBorder(new EmptyBorder(0, 12, 0, 10));
        add(label, BorderLayout.CENTER);

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                fireActionPerformed();
            }
            @Override
            public void mouseEntered(MouseEvent e) {
                hovered = true;
                repaint();
            }
            @Override
            public void mouseExited(MouseEvent e) {
                hovered = false;
                repaint();
            }
        });
    }

    public String getItemName() {
        return itemName;
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
        label.setFont(selected ? AppTheme.FONT_BODY_BOLD : AppTheme.FONT_BODY);
        label.setForeground(selected ? AppTheme.ACCENT : AppTheme.TEXT_SECONDARY);
        repaint();
    }

    public boolean isSelected() {
        return selected;
    }

    public void addActionListener(ActionListener listener) {
        actionListeners.add(listener);
    }

    public void removeActionListener(ActionListener listener) {
        actionListeners.remove(listener);
    }

    private void fireActionPerformed() {
        ActionEvent e = new ActionEvent(this, ActionEvent.ACTION_PERFORMED, itemName);
        for (ActionListener l : actionListeners) {
            l.actionPerformed(e);
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        if (selected) {
            g2.setColor(AppTheme.ACCENT_SOFT);
            g2.fillRoundRect(0, 1, getWidth(), getHeight() - 2, 8, 8);
        } else if (hovered) {
            g2.setColor(AppTheme.SURFACE_SUBTLE);
            g2.fillRoundRect(0, 1, getWidth(), getHeight() - 2, 8, 8);
        }
        g2.dispose();
        super.paintComponent(g);
    }
}

package hris.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.List;

public class SettingsNavItem extends JPanel {

    private static final Color SELECTED_BG = AppStyles.PRIMARY;
    private static final Color SELECTED_FG = Color.WHITE;
    private static final Color UNSELECTED_BG = Color.WHITE;
    private static final Color UNSELECTED_FG = AppStyles.TEXT;
    private static final Color HOVER_BG = new Color(243, 244, 246);

    private final JLabel label;
    private boolean selected;
    private final List<ActionListener> actionListeners = new ArrayList<>();

    public SettingsNavItem(String text) {
        setLayout(new BorderLayout());
        setPreferredSize(new Dimension(0, 32));
        setMinimumSize(new Dimension(0, 32));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        setBackground(UNSELECTED_BG);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        label = new JLabel(text);
        label.setFont(new Font(AppStyles.FONT_FAMILY, Font.PLAIN, 13));
        label.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 8));
        add(label, BorderLayout.CENTER);

        addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                fireActionPerformed();
            }

            @Override
            public void mouseEntered(java.awt.event.MouseEvent e) {
                if (!selected) {
                    setBackground(HOVER_BG);
                }
            }

            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                if (!selected) {
                    setBackground(UNSELECTED_BG);
                }
            }
        });
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
        if (selected) {
            setBackground(SELECTED_BG);
            label.setForeground(SELECTED_FG);
        } else {
            setBackground(UNSELECTED_BG);
            label.setForeground(UNSELECTED_FG);
        }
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
        ActionEvent e = new ActionEvent(this, ActionEvent.ACTION_PERFORMED, label.getText());
        for (ActionListener l : actionListeners) {
            l.actionPerformed(e);
        }
    }
}

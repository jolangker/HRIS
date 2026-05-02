package hris.ui;

import javax.swing.*;
import java.awt.*;

public class LeavePanel extends JPanel {
    public LeavePanel() {
        setLayout(new BorderLayout());
        JLabel label = new JLabel("Leave Module - Coming Soon", SwingConstants.CENTER);
        label.setFont(new Font("Segoe UI", Font.ITALIC, 18));
        label.setForeground(Color.GRAY);
        add(label, BorderLayout.CENTER);
    }
}
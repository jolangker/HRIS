package hris.ui;

import javax.swing.*;
import java.awt.*;

public class OvertimePanel extends JPanel {
    public OvertimePanel() {
        setLayout(new BorderLayout());
        JLabel label = new JLabel("Overtime Module - Coming Soon", SwingConstants.CENTER);
        label.setFont(new Font("Segoe UI", Font.ITALIC, 18));
        label.setForeground(Color.GRAY);
        add(label, BorderLayout.CENTER);
    }
}
package hris.ui;

import javax.swing.*;
import java.awt.*;

public class AttendancePanel extends JPanel {
    public AttendancePanel() {
        setLayout(new BorderLayout());
        JLabel label = new JLabel("Attendance Module - Coming Soon", SwingConstants.CENTER);
        label.setFont(new Font("Segoe UI", Font.ITALIC, 18));
        label.setForeground(Color.GRAY);
        add(label, BorderLayout.CENTER);
    }
}
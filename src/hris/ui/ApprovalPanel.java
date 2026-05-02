package hris.ui;

import javax.swing.*;
import java.awt.*;

public class ApprovalPanel extends JPanel {
    public ApprovalPanel() {
        setLayout(new BorderLayout());
        JLabel label = new JLabel("Approval Request Module - Coming Soon", SwingConstants.CENTER);
        label.setFont(new Font("Segoe UI", Font.ITALIC, 18));
        label.setForeground(Color.GRAY);
        add(label, BorderLayout.CENTER);
    }
}
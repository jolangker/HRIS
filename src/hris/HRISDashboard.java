package hris;

import hris.store.StaffStore;
import hris.ui.*;

import javax.swing.*;
import java.awt.*;

public class HRISDashboard extends JFrame {

    private final CardLayout cardLayout;
    private final JPanel contentPanel;
    private JButton activeSidebarBtn = null;

    private static final Color SIDEBAR_BG = new Color(30, 41, 59);
    private static final Color BTN_ACTIVE = new Color(59, 130, 246);
    private static final Color BTN_INACTIVE = new Color(51, 65, 85);
    private static final Color BTN_HOVER = new Color(71, 85, 105);

    public HRISDashboard() {
        setTitle("HRIS Dashboard");
        setSize(1100, 750);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        StaffStore staffStore = new StaffStore();

        // === Sidebar ===
        JPanel sidebarPanel = new JPanel();
        sidebarPanel.setPreferredSize(new Dimension(200, 0));
        sidebarPanel.setBackground(SIDEBAR_BG);
        sidebarPanel.setLayout(new BoxLayout(sidebarPanel, BoxLayout.Y_AXIS));
        sidebarPanel.setBorder(BorderFactory.createEmptyBorder(10, 0, 10, 0));

        JLabel logoLabel = new JLabel("HRIS");
        logoLabel.setFont(new Font("Segoe UI", Font.BOLD, 24));
        logoLabel.setForeground(Color.WHITE);
        logoLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        logoLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 20, 0));
        sidebarPanel.add(logoLabel);

        // === Content area ===
        cardLayout = new CardLayout();
        contentPanel = new JPanel(cardLayout);
        contentPanel.setBackground(Color.WHITE);

        addModule("Data Staff", new StaffPanel(staffStore), sidebarPanel);
        addModule("Attendance", new AttendancePanel(), sidebarPanel);
        addModule("Leave", new LeavePanel(), sidebarPanel);
        addModule("Overtime", new OvertimePanel(), sidebarPanel);
        addModule("Approval Request", new ApprovalPanel(), sidebarPanel);
        addModule("Settings", new SettingsPanel(), sidebarPanel);

        add(sidebarPanel, BorderLayout.WEST);
        add(contentPanel, BorderLayout.CENTER);

        // Show first module by default
        if (sidebarPanel.getComponentCount() > 1) {
            JButton firstBtn = (JButton) sidebarPanel.getComponent(1);
            firstBtn.doClick();
        }
    }

    private void addModule(String name, JPanel panel, JPanel sidebarPanel) {
        JButton btn = new JButton(name);
        btn.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        btn.setForeground(Color.WHITE);
        btn.setBackground(BTN_INACTIVE);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setMaximumSize(new Dimension(200, 45));
        btn.setAlignmentX(Component.CENTER_ALIGNMENT);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setBorder(BorderFactory.createEmptyBorder(0, 20, 0, 0));

        btn.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                if (btn != activeSidebarBtn) {
                    btn.setBackground(BTN_HOVER);
                }
            }
            @Override
            public void mouseExited(java.awt.event.MouseEvent evt) {
                if (btn != activeSidebarBtn) {
                    btn.setBackground(BTN_INACTIVE);
                }
            }
        });

        btn.addActionListener(e -> {
            if (activeSidebarBtn != null) {
                activeSidebarBtn.setBackground(BTN_INACTIVE);
            }
            btn.setBackground(BTN_ACTIVE);
            activeSidebarBtn = btn;
            cardLayout.show(contentPanel, name);
        });

        contentPanel.add(panel, name);
        sidebarPanel.add(btn);
    }
}
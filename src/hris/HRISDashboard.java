/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JFrame.java to edit this template
 */
package hris;

import hris.auth.AuthSession;
import hris.model.Staff;
import hris.store.ApprovalRequestStore;
import hris.store.AttendanceCorrectionStore;
import hris.store.AttendanceStore;
import hris.store.LeaveStore;
import hris.store.StaffStore;
import hris.ui.*;

/**
 *
 * @author User
 */
public class HRISDashboard extends javax.swing.JFrame {

    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(HRISDashboard.class.getName());

    private final java.awt.CardLayout cardLayout;
    private javax.swing.JButton activeSidebarBtn = null;
    private final StaffStore staffStore;
    private final AttendanceStore attendanceStore;
    private final AttendanceCorrectionStore correctionStore;
    private final ApprovalRequestStore approvalRequestStore;
    private final LeaveStore leaveStore;
    private final Staff currentUser;

    private javax.swing.JLabel clockLabel;
    private javax.swing.JLabel dateLabel;
    private javax.swing.JButton clockInBtn;
    private javax.swing.JButton clockOutBtn;

    private static final java.awt.Color SIDEBAR_BG = new java.awt.Color(30, 41, 59);
    private static final java.awt.Color BTN_ACTIVE = new java.awt.Color(59, 130, 246);
    private static final java.awt.Color BTN_INACTIVE = new java.awt.Color(51, 65, 85);
    private static final java.awt.Color BTN_HOVER = new java.awt.Color(71, 85, 105);

    /**
     * Creates new form HRISDashboard
     */
    public HRISDashboard(Staff currentUser) {
        this.currentUser = currentUser;
        this.staffStore = new StaffStore();
        this.attendanceStore = new AttendanceStore();
        this.correctionStore = new AttendanceCorrectionStore();
        this.leaveStore = new LeaveStore();
        this.approvalRequestStore = new ApprovalRequestStore(attendanceStore);
        initComponents();

        setTitle("DeskHR Dashboard");
        setSize(1100, 750);
        setLocationRelativeTo(null);

        sidebarPanel.setBackground(SIDEBAR_BG);
        sidebarPanel.setLayout(new javax.swing.BoxLayout(sidebarPanel, javax.swing.BoxLayout.Y_AXIS));
        sidebarPanel.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 0, 10, 0));

        javax.swing.JLabel logoLabel = new javax.swing.JLabel("DeskHR");
        logoLabel.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 24));
        logoLabel.setForeground(java.awt.Color.WHITE);
        logoLabel.setAlignmentX(java.awt.Component.CENTER_ALIGNMENT);
        logoLabel.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 0, 20, 0));
        sidebarPanel.add(logoLabel);

        cardLayout = new java.awt.CardLayout();
        contentPanel.setLayout(cardLayout);
        contentPanel.setBackground(java.awt.Color.WHITE);

        addUserInfo();
        addClockPanel();
        addAllModules();
    }

    private void addUserInfo() {
        String role = currentUser.getRole() != null ? currentUser.getRole() : "Staff";
        javax.swing.JLabel userLabel = new javax.swing.JLabel("Welcome, " + currentUser.getFullName() + " (" + role + ")");
        userLabel.setFont(new java.awt.Font("Segoe UI", java.awt.Font.PLAIN, 12));
        userLabel.setForeground(new java.awt.Color(148, 163, 184));
        userLabel.setAlignmentX(java.awt.Component.CENTER_ALIGNMENT);
        userLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        userLabel.setBorder(javax.swing.BorderFactory.createEmptyBorder(5, 5, 5, 5));
        sidebarPanel.add(userLabel);
        sidebarPanel.add(javax.swing.Box.createVerticalStrut(5));
    }

    private void addClockPanel() {
        javax.swing.JPanel clockPanel = new javax.swing.JPanel();
        clockPanel.setLayout(new javax.swing.BoxLayout(clockPanel, javax.swing.BoxLayout.Y_AXIS));
        clockPanel.setBackground(SIDEBAR_BG);
        clockPanel.setAlignmentX(java.awt.Component.CENTER_ALIGNMENT);
        clockPanel.setMaximumSize(new java.awt.Dimension(200, 130));
        clockPanel.setBorder(javax.swing.BorderFactory.createEmptyBorder(5, 10, 5, 10));

        dateLabel = new javax.swing.JLabel();
        dateLabel.setFont(new java.awt.Font("Segoe UI", java.awt.Font.PLAIN, 11));
        dateLabel.setForeground(new java.awt.Color(148, 163, 184));
        dateLabel.setAlignmentX(java.awt.Component.CENTER_ALIGNMENT);
        dateLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);

        clockLabel = new javax.swing.JLabel();
        clockLabel.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 22));
        clockLabel.setForeground(java.awt.Color.WHITE);
        clockLabel.setAlignmentX(java.awt.Component.CENTER_ALIGNMENT);
        clockLabel.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);

        javax.swing.JPanel buttonPanel = new javax.swing.JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.CENTER, 4, 0));
        buttonPanel.setBackground(SIDEBAR_BG);
        buttonPanel.setAlignmentX(java.awt.Component.CENTER_ALIGNMENT);

        clockInBtn = new javax.swing.JButton("Clock In");
        clockInBtn.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 11));
        clockInBtn.setBackground(new java.awt.Color(34, 197, 94));
        clockInBtn.setForeground(java.awt.Color.WHITE);
        clockInBtn.setFocusPainted(false);
        clockInBtn.setBorderPainted(false);
        clockInBtn.setContentAreaFilled(false);
        clockInBtn.setOpaque(true);
        clockInBtn.setPreferredSize(new java.awt.Dimension(85, 28));

        clockOutBtn = new javax.swing.JButton("Clock Out");
        clockOutBtn.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 11));
        clockOutBtn.setBackground(new java.awt.Color(239, 68, 68));
        clockOutBtn.setForeground(java.awt.Color.WHITE);
        clockOutBtn.setFocusPainted(false);
        clockOutBtn.setBorderPainted(false);
        clockOutBtn.setContentAreaFilled(false);
        clockOutBtn.setOpaque(true);
        clockOutBtn.setPreferredSize(new java.awt.Dimension(85, 28));

        clockInBtn.addActionListener(e -> {
            try {
                attendanceStore.clockIn(currentUser.getNip());
                refreshClockButtons();
                javax.swing.JOptionPane.showMessageDialog(HRISDashboard.this,
                        "Clocked in successfully!", "Clock In",
                        javax.swing.JOptionPane.INFORMATION_MESSAGE);
            } catch (IllegalStateException ex) {
                javax.swing.JOptionPane.showMessageDialog(HRISDashboard.this,
                        ex.getMessage(), "Clock In",
                        javax.swing.JOptionPane.WARNING_MESSAGE);
            } catch (Exception ex) {
                javax.swing.JOptionPane.showMessageDialog(HRISDashboard.this,
                        "Error: " + ex.getMessage(), "Clock In",
                        javax.swing.JOptionPane.ERROR_MESSAGE);
            }
        });

        clockOutBtn.addActionListener(e -> {
            try {
                attendanceStore.clockOut(currentUser.getNip());
                refreshClockButtons();
                javax.swing.JOptionPane.showMessageDialog(HRISDashboard.this,
                        "Clocked out successfully!", "Clock Out",
                        javax.swing.JOptionPane.INFORMATION_MESSAGE);
            } catch (IllegalStateException ex) {
                javax.swing.JOptionPane.showMessageDialog(HRISDashboard.this,
                        ex.getMessage(), "Clock Out",
                        javax.swing.JOptionPane.WARNING_MESSAGE);
            } catch (Exception ex) {
                javax.swing.JOptionPane.showMessageDialog(HRISDashboard.this,
                        "Error: " + ex.getMessage(), "Clock Out",
                        javax.swing.JOptionPane.ERROR_MESSAGE);
            }
        });

        buttonPanel.add(clockInBtn);
        buttonPanel.add(clockOutBtn);

        clockPanel.add(dateLabel);
        clockPanel.add(clockLabel);
        clockPanel.add(javax.swing.Box.createVerticalStrut(6));
        clockPanel.add(buttonPanel);

        sidebarPanel.add(clockPanel);
        sidebarPanel.add(javax.swing.Box.createVerticalStrut(5));

        updateDateTime();
        refreshClockButtons();

        javax.swing.Timer timer = new javax.swing.Timer(1000, e -> {
            updateDateTime();
        });
        timer.start();
    }

    private void updateDateTime() {
        java.time.LocalDateTime now = java.time.LocalDateTime.now();
        dateLabel.setText(now.format(java.time.format.DateTimeFormatter.ofPattern("EEE, dd MMM yyyy")));
        clockLabel.setText(now.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss")));
    }

    private void refreshClockButtons() {
        hris.model.Attendance today = attendanceStore.getTodayRecord(currentUser.getNip());
        if (today == null || today.getClockIn() == null || today.getClockIn().isEmpty()) {
            clockInBtn.setEnabled(true);
            clockInBtn.setBackground(new java.awt.Color(34, 197, 94));
            clockOutBtn.setEnabled(false);
            clockOutBtn.setBackground(new java.awt.Color(148, 163, 184));
        } else if (today.getClockOut() == null || today.getClockOut().isEmpty()) {
            clockInBtn.setEnabled(false);
            clockInBtn.setBackground(new java.awt.Color(148, 163, 184));
            clockOutBtn.setEnabled(true);
            clockOutBtn.setBackground(new java.awt.Color(239, 68, 68));
        } else {
            clockInBtn.setEnabled(false);
            clockInBtn.setBackground(new java.awt.Color(148, 163, 184));
            clockOutBtn.setEnabled(false);
            clockOutBtn.setBackground(new java.awt.Color(148, 163, 184));
        }
    }

    private void addAllModules() {
        boolean isAdmin = "Admin".equals(currentUser.getRole());

        if (isAdmin) {
            addModule("Data Staff", new StaffPanel(staffStore), sidebarPanel);
        }
        addModule("Profile", new ProfilePanel(staffStore), sidebarPanel);
        addModule("Attendance", new AttendancePanel(attendanceStore, correctionStore, currentUser), sidebarPanel);
        addModule("Leave", new LeavePanel(leaveStore, currentUser), sidebarPanel);
        addModule("Overtime", new OvertimePanel(), sidebarPanel);
        addModule("Approval Request", new ApprovalPanel(approvalRequestStore, attendanceStore, leaveStore, currentUser), sidebarPanel);
        if (isAdmin) {
            addModule("Settings", new SettingsPanel(), sidebarPanel);
        }

        sidebarPanel.add(javax.swing.Box.createVerticalStrut(10));

        javax.swing.JButton changePasswordBtn = createSidebarButton("Change Password");
        changePasswordBtn.addActionListener(e -> {
            ChangePasswordDialog dialog = new ChangePasswordDialog(this, staffStore);
            dialog.setLocationRelativeTo(this);
            dialog.setVisible(true);
        });
        sidebarPanel.add(changePasswordBtn);

        javax.swing.JButton logoutBtn = createSidebarButton("Logout");
        logoutBtn.setBackground(new java.awt.Color(239, 68, 68));
        logoutBtn.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                logoutBtn.setBackground(new java.awt.Color(248, 113, 113));
            }
            @Override
            public void mouseExited(java.awt.event.MouseEvent evt) {
                logoutBtn.setBackground(new java.awt.Color(239, 68, 68));
            }
        });
        logoutBtn.addActionListener(e -> {
            AuthSession.getInstance().logout();
            dispose();
            new LoginFrame().setVisible(true);
        });
        sidebarPanel.add(logoutBtn);

        if (sidebarPanel.getComponentCount() > 2) {
            javax.swing.JButton firstBtn = null;
            for (int i = 0; i < sidebarPanel.getComponentCount(); i++) {
                if (sidebarPanel.getComponent(i) instanceof javax.swing.JButton) {
                    firstBtn = (javax.swing.JButton) sidebarPanel.getComponent(i);
                    break;
                }
            }
            if (firstBtn != null) {
                firstBtn.doClick();
            }
        }
    }

    private javax.swing.JButton createSidebarButton(String text) {
        javax.swing.JButton btn = new javax.swing.JButton(text);
        btn.setFont(new java.awt.Font("Segoe UI", java.awt.Font.PLAIN, 14));
        btn.setForeground(java.awt.Color.WHITE);
        btn.setBackground(BTN_INACTIVE);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setMaximumSize(new java.awt.Dimension(200, 45));
        btn.setAlignmentX(java.awt.Component.CENTER_ALIGNMENT);
        btn.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btn.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 20, 0, 0));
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
        return btn;
    }

    private void addModule(String name, javax.swing.JPanel panel, javax.swing.JPanel sidebarPanel) {
        javax.swing.JButton btn = new javax.swing.JButton(name);
        btn.setFont(new java.awt.Font("Segoe UI", java.awt.Font.PLAIN, 14));
        btn.setForeground(java.awt.Color.WHITE);
        btn.setBackground(BTN_INACTIVE);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setMaximumSize(new java.awt.Dimension(200, 45));
        btn.setAlignmentX(java.awt.Component.CENTER_ALIGNMENT);
        btn.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btn.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 20, 0, 0));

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

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        sidebarPanel = new javax.swing.JPanel();
        contentPanel = new javax.swing.JPanel();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);

        javax.swing.GroupLayout sidebarPanelLayout = new javax.swing.GroupLayout(sidebarPanel);
        sidebarPanel.setLayout(sidebarPanelLayout);
        sidebarPanelLayout.setHorizontalGroup(
            sidebarPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 200, Short.MAX_VALUE)
        );
        sidebarPanelLayout.setVerticalGroup(
            sidebarPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 700, Short.MAX_VALUE)
        );

        javax.swing.GroupLayout contentPanelLayout = new javax.swing.GroupLayout(contentPanel);
        contentPanel.setLayout(contentPanelLayout);
        contentPanelLayout.setHorizontalGroup(
            contentPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 900, Short.MAX_VALUE)
        );
        contentPanelLayout.setVerticalGroup(
            contentPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 700, Short.MAX_VALUE)
        );

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(sidebarPanel, javax.swing.GroupLayout.PREFERRED_SIZE, 200, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(contentPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(sidebarPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addComponent(contentPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    /**
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        /* Set the Nimbus look and feel */
        //<editor-fold defaultstate="collapsed" desc=" Look and feel setting code (optional) ">
        /* If Nimbus (introduced in Java SE 6) is not available, stay with the default look and feel.
         * For details see http://download.oracle.com/javase/tutorial/uiswing/lookandfeel/plaf.html
         */
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException ex) {
            logger.log(java.util.logging.Level.SEVERE, null, ex);
        }
        //</editor-fold>

        /* Create and display the form */
        java.awt.EventQueue.invokeLater(() -> new LoginFrame().setVisible(true));
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JPanel contentPanel;
    private javax.swing.JPanel sidebarPanel;
    // End of variables declaration//GEN-END:variables
}

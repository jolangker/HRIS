/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JPanel.java to edit this template
 */
package hris.ui;

import hris.model.ApprovalRequest;
import hris.model.Attendance;
import hris.model.LeaveBalance;
import hris.model.LeaveRequest;
import hris.model.Staff;
import hris.store.ApprovalRequestStore;
import hris.store.AttendanceStore;
import hris.store.LeaveStore;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

/**
 *
 * @author User
 */
public class ApprovalPanel extends javax.swing.JPanel {

    private final ApprovalRequestStore approvalStore;
    private final AttendanceStore attendanceStore;
    private final LeaveStore leaveStore;
    private final Staff currentUser;
    private final boolean isAdmin;

    private JTabbedPane tabbedPane;
    private JTable requestTable;
    private DefaultTableModel tableModel;
    private JComboBox<String> filterCombo;
    private JButton approveBtn;
    private JButton rejectBtn;
    private JButton refreshBtn;
    private JTextArea detailsArea;

    private static final String[] FILTER_OPTIONS = {"All", "Pending", "Approved", "Rejected"};
    private static final String[] TABLE_COLUMNS = {
        "Approval ID", "Reference ID", "Type", "Requester NIP", "Requester Name",
        "Assigned Approver", "Requested At", "Summary", "Reason", "Status",
        "Reviewed By", "Reviewed At"
    };

    /**
     * Creates new form ApprovalPanel
     */
    public ApprovalPanel(ApprovalRequestStore approvalStore, AttendanceStore attendanceStore, LeaveStore leaveStore, Staff currentUser) {
        this.approvalStore = approvalStore;
        this.attendanceStore = attendanceStore;
        this.leaveStore = leaveStore;
        this.currentUser = currentUser;
        this.isAdmin = "Admin".equals(currentUser.getRole());
        initComponents();
        postInit();
    }

    private void postInit() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        tabbedPane = new JTabbedPane();
        tabbedPane.setFont(new Font("Segoe UI", Font.PLAIN, 13));

        if (isAdmin) {
            tabbedPane.addTab("Approval Inbox", createTabPanel(true));
        } else {
            tabbedPane.addTab("My Approvals", createTabPanel(true));
            tabbedPane.addTab("My Requests", createTabPanel(false));
        }

        tabbedPane.addChangeListener(e -> {
            loadTableData();
            updateButtonStates();
            detailsArea.setText("");
        });

        add(tabbedPane, BorderLayout.CENTER);

        JPanel detailsPanel = new JPanel(new BorderLayout(5, 5));
        detailsPanel.setBorder(BorderFactory.createTitledBorder("Request Details"));
        detailsArea = new JTextArea(6, 0);
        detailsArea.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        detailsArea.setEditable(false);
        detailsArea.setLineWrap(true);
        detailsArea.setWrapStyleWord(true);
        detailsPanel.add(new JScrollPane(detailsArea), BorderLayout.CENTER);
        add(detailsPanel, BorderLayout.SOUTH);

        loadTableData();
    }

    private JPanel createTabPanel(boolean actionable) {
        JPanel panel = new JPanel(new BorderLayout(10, 10));

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 5));
        toolbar.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));

        JLabel filterLabel = new JLabel("Filter:");
        filterLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        toolbar.add(filterLabel);

        filterCombo = new JComboBox<>(FILTER_OPTIONS);
        filterCombo.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        filterCombo.setPreferredSize(new Dimension(120, 26));
        filterCombo.addActionListener(e -> loadTableData());
        toolbar.add(filterCombo);

        refreshBtn = new JButton("Refresh");
        refreshBtn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        refreshBtn.setFocusPainted(false);
        refreshBtn.addActionListener(e -> loadTableData());
        toolbar.add(refreshBtn);

        if (actionable) {
            approveBtn = new JButton("Approve");
            approveBtn.setFont(new Font("Segoe UI", Font.BOLD, 12));
            approveBtn.setBackground(new Color(34, 197, 94));
            approveBtn.setForeground(Color.WHITE);
            approveBtn.setFocusPainted(false);
            approveBtn.setOpaque(true);
            approveBtn.setBorderPainted(false);
            approveBtn.setEnabled(false);
            approveBtn.addActionListener(e -> onApprove());
            toolbar.add(approveBtn);

            rejectBtn = new JButton("Reject");
            rejectBtn.setFont(new Font("Segoe UI", Font.BOLD, 12));
            rejectBtn.setBackground(new Color(239, 68, 68));
            rejectBtn.setForeground(Color.WHITE);
            rejectBtn.setFocusPainted(false);
            rejectBtn.setOpaque(true);
            rejectBtn.setBorderPainted(false);
            rejectBtn.setEnabled(false);
            rejectBtn.addActionListener(e -> onReject());
            toolbar.add(rejectBtn);
        }

        panel.add(toolbar, BorderLayout.NORTH);

        tableModel = new DefaultTableModel(TABLE_COLUMNS, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        requestTable = new JTable(tableModel);
        requestTable.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        requestTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        requestTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        requestTable.getColumnModel().getColumn(0).setMinWidth(0);
        requestTable.getColumnModel().getColumn(0).setMaxWidth(0);
        requestTable.getColumnModel().getColumn(0).setPreferredWidth(0);
        requestTable.getColumnModel().getColumn(1).setMinWidth(0);
        requestTable.getColumnModel().getColumn(1).setMaxWidth(0);
        requestTable.getColumnModel().getColumn(1).setPreferredWidth(0);
        requestTable.getColumnModel().getColumn(2).setPreferredWidth(140);
        requestTable.getColumnModel().getColumn(3).setPreferredWidth(100);
        requestTable.getColumnModel().getColumn(4).setPreferredWidth(140);
        requestTable.getColumnModel().getColumn(5).setPreferredWidth(140);
        requestTable.getColumnModel().getColumn(6).setPreferredWidth(130);
        requestTable.getColumnModel().getColumn(7).setPreferredWidth(250);
        requestTable.getColumnModel().getColumn(8).setPreferredWidth(150);
        requestTable.getColumnModel().getColumn(9).setPreferredWidth(90);
        requestTable.getColumnModel().getColumn(10).setPreferredWidth(120);
        requestTable.getColumnModel().getColumn(11).setPreferredWidth(130);

        requestTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateButtonStates();
                showDetails();
            }
        });

        JScrollPane scrollPane = new JScrollPane(requestTable);
        panel.add(scrollPane, BorderLayout.CENTER);

        return panel;
    }

    private void loadTableData() {
        tableModel.setRowCount(0);
        String statusFilter = (String) filterCombo.getSelectedItem();
        if ("All".equals(statusFilter)) {
            statusFilter = null;
        }

        List<ApprovalRequest> requests;
        int tabIndex = tabbedPane.getSelectedIndex();
        if (isAdmin) {
            requests = approvalStore.getAll(statusFilter);
        } else {
            if (tabIndex == 0) {
                requests = approvalStore.getAssignedTo(currentUser.getNip(), statusFilter);
            } else {
                requests = approvalStore.getSubmittedBy(currentUser.getNip(), statusFilter);
            }
        }

        for (ApprovalRequest req : requests) {
            tableModel.addRow(new Object[]{
                req.getId(),
                req.getReferenceId(),
                req.getRequestType(),
                req.getRequesterNip(),
                req.getRequesterName(),
                req.getAssignedApproverName() != null ? req.getAssignedApproverName() : req.getAssignedApproverNip(),
                req.getRequestedAt(),
                req.getSummary(),
                req.getReason(),
                req.getStatus(),
                req.getReviewedByName() != null ? req.getReviewedByName() : req.getReviewedBy(),
                req.getReviewedAt()
            });
        }
        updateButtonStates();
    }

    private void updateButtonStates() {
        if (approveBtn == null || rejectBtn == null) return;
        int row = requestTable.getSelectedRow();
        boolean canAct = row >= 0;
        if (canAct) {
            String status = (String) tableModel.getValueAt(row, 9);
            canAct = "Pending".equals(status);
        }
        boolean actionableTab = isAdmin || tabbedPane.getSelectedIndex() == 0;
        approveBtn.setEnabled(canAct && actionableTab);
        rejectBtn.setEnabled(canAct && actionableTab);
    }

    private void showDetails() {
        int row = requestTable.getSelectedRow();
        if (row < 0) {
            detailsArea.setText("");
            return;
        }
        long approvalId = (Long) tableModel.getValueAt(row, 0);
        long referenceId = (Long) tableModel.getValueAt(row, 1);
        String requestType = (String) tableModel.getValueAt(row, 2);

        if (ApprovalRequestStore.TYPE_ATTENDANCE_CORRECTION.equals(requestType)) {
            showAttendanceCorrectionDetails(referenceId);
        } else if (ApprovalRequestStore.TYPE_LEAVE_REQUEST.equals(requestType)) {
            showLeaveRequestDetails(referenceId);
        } else {
            detailsArea.setText("No additional details available for this request type.");
        }
    }

    private void showAttendanceCorrectionDetails(long correctionId) {
        hris.model.AttendanceCorrection c = findCorrectionById(correctionId);
        if (c == null) {
            detailsArea.setText("Correction details not found.");
            return;
        }
        StringBuilder sb = new StringBuilder();
        Attendance att = attendanceStore.findById(Integer.parseInt(c.getAttendanceId()));
        sb.append("Attendance Correction Details:\n");
        sb.append("Attendance Date: ").append(att != null ? att.getAttendanceDate() : "N/A").append("\n");
        sb.append("Current Clock In: ").append(c.getCurrentClockIn() != null ? c.getCurrentClockIn() : "-").append("\n");
        sb.append("Requested Clock In: ").append(c.getRequestedClockIn() != null ? c.getRequestedClockIn() : "-").append("\n");
        sb.append("Current Clock Out: ").append(c.getCurrentClockOut() != null ? c.getCurrentClockOut() : "-").append("\n");
        sb.append("Requested Clock Out: ").append(c.getRequestedClockOut() != null ? c.getRequestedClockOut() : "-").append("\n");
        sb.append("Current Status: ").append(c.getCurrentStatus() != null ? c.getCurrentStatus() : "-").append("\n");
        sb.append("Requested Status: ").append(c.getRequestedStatus() != null ? c.getRequestedStatus() : "-").append("\n");
        sb.append("Reason: ").append(c.getReason() != null ? c.getReason() : "-").append("\n");
        detailsArea.setText(sb.toString());
        detailsArea.setCaretPosition(0);
    }

    private void showLeaveRequestDetails(long leaveRequestId) {
        LeaveRequest leave = leaveStore.findById(leaveRequestId);
        if (leave == null) {
            detailsArea.setText("Leave request details not found.");
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Leave Request Details:\n");
        sb.append("Employee NIP: ").append(leave.getNip() != null ? leave.getNip() : "-").append("\n");
        sb.append("Employee Name: ").append(leave.getFullName() != null ? leave.getFullName() : "-").append("\n");
        sb.append("Leave Type: ").append(leave.getLeaveType() != null ? leave.getLeaveType() : "-").append("\n");
        sb.append("Start Date: ").append(leave.getStartDate() != null ? leave.getStartDate() : "-").append("\n");
        sb.append("End Date: ").append(leave.getEndDate() != null ? leave.getEndDate() : "-").append("\n");
        sb.append("Total Days: ").append((int) leave.getTotalDays()).append("\n");
        sb.append("Reason: ").append(leave.getReason() != null ? leave.getReason() : "-").append("\n");
        sb.append("Status: ").append(leave.getStatus() != null ? leave.getStatus() : "-").append("\n");
        sb.append("Reviewer Notes: ").append(leave.getReviewerNotes() != null ? leave.getReviewerNotes() : "-").append("\n");

        if ("Annual".equals(leave.getLeaveType())) {
            int year = java.time.LocalDate.parse(leave.getStartDate(), java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd")).getYear();
            List<LeaveBalance> balances = leaveStore.getBalancesForNip(leave.getNip(), year);
            for (LeaveBalance b : balances) {
                if ("Annual".equals(b.getLeaveType())) {
                    sb.append("\nAnnual Balance Snapshot (").append(year).append("):\n");
                    sb.append("  Entitlement: ").append(b.getEntitlementDays()).append("\n");
                    sb.append("  Used: ").append(b.getUsedDays()).append("\n");
                    sb.append("  Pending: ").append(b.getPendingDays()).append("\n");
                    sb.append("  Remaining: ").append(b.getRemainingDays()).append("\n");
                }
            }
        }
        detailsArea.setText(sb.toString());
        detailsArea.setCaretPosition(0);
    }

    private hris.model.AttendanceCorrection findCorrectionById(long id) {
        java.sql.Connection conn = hris.store.DBConnection.getConnection();
        String sql = "SELECT id, attendance_id, nip, current_clock_in, current_clock_out, current_status, requested_clock_in, requested_clock_out, requested_status, reason, status, requested_at, reviewed_at, reviewed_by FROM attendance_corrections WHERE id = ?";
        try (java.sql.PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    hris.model.AttendanceCorrection c = new hris.model.AttendanceCorrection();
                    c.setId(String.valueOf(rs.getLong("id")));
                    c.setAttendanceId(String.valueOf(rs.getLong("attendance_id")));
                    c.setNip(rs.getString("nip"));
                    c.setCurrentClockIn(rs.getString("current_clock_in"));
                    c.setCurrentClockOut(rs.getString("current_clock_out"));
                    c.setCurrentStatus(rs.getString("current_status"));
                    c.setRequestedClockIn(rs.getString("requested_clock_in"));
                    c.setRequestedClockOut(rs.getString("requested_clock_out"));
                    c.setRequestedStatus(rs.getString("requested_status"));
                    c.setReason(rs.getString("reason"));
                    c.setStatus(rs.getString("status"));
                    c.setRequestedAt(rs.getString("requested_at"));
                    c.setReviewedAt(rs.getString("reviewed_at"));
                    c.setReviewedBy(rs.getString("reviewed_by"));
                    return c;
                }
            }
        } catch (java.sql.SQLException e) {
            throw new RuntimeException("Failed to find correction", e);
        }
        return null;
    }

    private void onApprove() {
        int row = requestTable.getSelectedRow();
        if (row < 0) return;
        long approvalId = (Long) tableModel.getValueAt(row, 0);
        String requesterName = (String) tableModel.getValueAt(row, 4);

        String notes = JOptionPane.showInputDialog(this,
            "Enter approval notes (optional):",
            "Approve Request - " + requesterName,
            JOptionPane.PLAIN_MESSAGE);
        if (notes == null) return;

        try {
            approvalStore.approve(approvalId, currentUser.getNip(), notes.isEmpty() ? null : notes);
            JOptionPane.showMessageDialog(this, "Request approved successfully.", "Approved", JOptionPane.INFORMATION_MESSAGE);
            loadTableData();
            detailsArea.setText("");
        } catch (SecurityException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Not Authorized", JOptionPane.ERROR_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void onReject() {
        int row = requestTable.getSelectedRow();
        if (row < 0) return;
        long approvalId = (Long) tableModel.getValueAt(row, 0);
        String requesterName = (String) tableModel.getValueAt(row, 4);

        String notes = JOptionPane.showInputDialog(this,
            "Enter rejection reason (optional):",
            "Reject Request - " + requesterName,
            JOptionPane.PLAIN_MESSAGE);
        if (notes == null) return;

        try {
            approvalStore.reject(approvalId, currentUser.getNip(), notes.isEmpty() ? null : notes);
            JOptionPane.showMessageDialog(this, "Request rejected successfully.", "Rejected", JOptionPane.INFORMATION_MESSAGE);
            loadTableData();
            detailsArea.setText("");
        } catch (SecurityException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Not Authorized", JOptionPane.ERROR_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 900, Short.MAX_VALUE)
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 700, Short.MAX_VALUE)
        );
    }// </editor-fold>//GEN-END:initComponents

    // Variables declaration - do not modify//GEN-BEGIN:variables
    // End of variables declaration//GEN-END:variables
}

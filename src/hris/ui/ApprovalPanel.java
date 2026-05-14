/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JPanel.java to edit this template
 */
package hris.ui;

import hris.model.ApprovalRequest;
import hris.model.Attendance;
import hris.model.LeaveBalance;
import hris.model.LeaveRequest;
import hris.model.OvertimeRequest;
import hris.model.Staff;
import hris.store.ApprovalRequestStore;
import hris.store.AttendanceStore;
import hris.store.LeaveStore;
import hris.store.OvertimeStore;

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
    private final OvertimeStore overtimeStore;
    private final Staff currentUser;
    private final boolean isAdmin;

    private JTabbedPane tabbedPane;
    private JTextArea detailsArea;

    private final java.util.List<TabState> tabs = new java.util.ArrayList<>();

    private static final String[] FILTER_OPTIONS = {"All", "Pending", "Approved", "Rejected"};
    private static final String[] TABLE_COLUMNS = {
        "Approval ID", "Reference ID", "Type", "Requester NIP", "Requester Name",
        "Assigned Approver", "Requested At", "Summary", "Reason", "Status",
        "Reviewed By", "Reviewed At"
    };

    private static class TabState {
        JTable requestTable;
        DefaultTableModel tableModel;
        JComboBox<String> filterCombo;
        JButton approveBtn;
        JButton rejectBtn;
        JButton refreshBtn;
        boolean actionable;
    }

    /**
     * Creates new form ApprovalPanel
     */
    public ApprovalPanel(ApprovalRequestStore approvalStore, AttendanceStore attendanceStore, LeaveStore leaveStore, OvertimeStore overtimeStore, Staff currentUser) {
        this.approvalStore = approvalStore;
        this.attendanceStore = attendanceStore;
        this.leaveStore = leaveStore;
        this.overtimeStore = overtimeStore;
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
        AppStyles.styleTextArea(detailsArea);
        detailsArea.setEditable(false);
        detailsArea.setLineWrap(true);
        detailsArea.setWrapStyleWord(true);
        JScrollPane detailsScroll = new JScrollPane(detailsArea);
        AppStyles.styleScrollPane(detailsScroll);
        detailsPanel.add(detailsScroll, BorderLayout.CENTER);
        add(detailsPanel, BorderLayout.SOUTH);

        loadTableData();
    }

    private JPanel createTabPanel(boolean actionable) {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        TabState state = new TabState();
        state.actionable = actionable;

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 5));
        toolbar.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));

        JLabel filterLabel = new JLabel("Filter:");
        filterLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        toolbar.add(filterLabel);

        state.filterCombo = new JComboBox<>(FILTER_OPTIONS);
        AppStyles.styleComboBox(state.filterCombo);
        state.filterCombo.addActionListener(e -> loadTableData());
        toolbar.add(state.filterCombo);

        state.refreshBtn = AppStyles.makeRoundedButton("Refresh", AppStyles.SECONDARY);
        state.refreshBtn.addActionListener(e -> loadTableData());
        toolbar.add(state.refreshBtn);

        if (actionable) {
            state.approveBtn = AppStyles.makeRoundedButton("Approve", AppStyles.SUCCESS);
            state.approveBtn.setEnabled(false);
            state.approveBtn.addActionListener(e -> onApprove());
            toolbar.add(state.approveBtn);

            state.rejectBtn = AppStyles.makeRoundedButton("Reject", AppStyles.DANGER);
            state.rejectBtn.setEnabled(false);
            state.rejectBtn.addActionListener(e -> onReject());
            toolbar.add(state.rejectBtn);
        }

        panel.add(toolbar, BorderLayout.NORTH);

        state.tableModel = new DefaultTableModel(TABLE_COLUMNS, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        state.requestTable = new JTable(state.tableModel);
        AppStyles.styleTable(state.requestTable);
        state.requestTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        state.requestTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        state.requestTable.getColumnModel().getColumn(0).setMinWidth(0);
        state.requestTable.getColumnModel().getColumn(0).setMaxWidth(0);
        state.requestTable.getColumnModel().getColumn(0).setPreferredWidth(0);
        state.requestTable.getColumnModel().getColumn(1).setMinWidth(0);
        state.requestTable.getColumnModel().getColumn(1).setMaxWidth(0);
        state.requestTable.getColumnModel().getColumn(1).setPreferredWidth(0);
        state.requestTable.getColumnModel().getColumn(2).setPreferredWidth(140);
        state.requestTable.getColumnModel().getColumn(3).setPreferredWidth(100);
        state.requestTable.getColumnModel().getColumn(4).setPreferredWidth(140);
        state.requestTable.getColumnModel().getColumn(5).setPreferredWidth(140);
        state.requestTable.getColumnModel().getColumn(6).setPreferredWidth(130);
        state.requestTable.getColumnModel().getColumn(7).setPreferredWidth(250);
        state.requestTable.getColumnModel().getColumn(8).setPreferredWidth(150);
        state.requestTable.getColumnModel().getColumn(9).setPreferredWidth(90);
        state.requestTable.getColumnModel().getColumn(10).setPreferredWidth(120);
        state.requestTable.getColumnModel().getColumn(11).setPreferredWidth(130);

        state.requestTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateButtonStates();
                showDetails();
            }
        });

        JScrollPane scrollPane = new JScrollPane(state.requestTable);
        AppStyles.styleScrollPane(scrollPane);
        panel.add(scrollPane, BorderLayout.CENTER);

        tabs.add(state);
        return panel;
    }

    private TabState currentTab() {
        int idx = tabbedPane.getSelectedIndex();
        return idx >= 0 && idx < tabs.size() ? tabs.get(idx) : null;
    }

    private void loadTableData() {
        TabState state = currentTab();
        if (state == null) return;
        state.tableModel.setRowCount(0);
        String statusFilter = (String) state.filterCombo.getSelectedItem();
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
            state.tableModel.addRow(new Object[]{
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
        TabState state = currentTab();
        if (state == null || state.approveBtn == null || state.rejectBtn == null) return;
        int row = state.requestTable.getSelectedRow();
        boolean canAct = row >= 0;
        if (canAct) {
            String status = (String) state.tableModel.getValueAt(row, 9);
            canAct = "Pending".equals(status);
        }
        boolean actionableTab = isAdmin || tabbedPane.getSelectedIndex() == 0;
        state.approveBtn.setEnabled(canAct && actionableTab);
        state.rejectBtn.setEnabled(canAct && actionableTab);
    }

    private void showDetails() {
        TabState state = currentTab();
        if (state == null) return;
        int row = state.requestTable.getSelectedRow();
        if (row < 0) {
            detailsArea.setText("");
            return;
        }
        long approvalId = (Long) state.tableModel.getValueAt(row, 0);
        long referenceId = (Long) state.tableModel.getValueAt(row, 1);
        String requestType = (String) state.tableModel.getValueAt(row, 2);

        if (ApprovalRequestStore.TYPE_ATTENDANCE_CORRECTION.equals(requestType)) {
            showAttendanceCorrectionDetails(referenceId);
        } else if (ApprovalRequestStore.TYPE_LEAVE_REQUEST.equals(requestType)) {
            showLeaveRequestDetails(referenceId);
        } else if (ApprovalRequestStore.TYPE_OVERTIME_REQUEST.equals(requestType)) {
            showOvertimeRequestDetails(referenceId);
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

    private void showOvertimeRequestDetails(long overtimeRequestId) {
        OvertimeRequest overtime = overtimeStore.findById(overtimeRequestId);
        if (overtime == null) {
            detailsArea.setText("Overtime request details not found.");
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Overtime Request Details:\n");
        sb.append("Employee NIP: ").append(overtime.getNip() != null ? overtime.getNip() : "-").append("\n");
        sb.append("Employee Name: ").append(overtime.getFullName() != null ? overtime.getFullName() : "-").append("\n");
        sb.append("Date: ").append(overtime.getOvertimeDate() != null ? overtime.getOvertimeDate() : "-").append("\n");
        sb.append("Start Time: ").append(overtime.getStartTime() != null ? overtime.getStartTime() : "-").append("\n");
        sb.append("End Time: ").append(overtime.getEndTime() != null ? overtime.getEndTime() : "-").append("\n");
        sb.append("Duration Hours: ").append(String.format("%.2f", overtime.getDurationHours())).append("\n");
        sb.append("Reason: ").append(overtime.getReason() != null ? overtime.getReason() : "-").append("\n");
        sb.append("Status: ").append(overtime.getStatus() != null ? overtime.getStatus() : "-").append("\n");
        sb.append("Reviewer Notes: ").append(overtime.getReviewerNotes() != null ? overtime.getReviewerNotes() : "-").append("\n");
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
        TabState state = currentTab();
        if (state == null) return;
        int row = state.requestTable.getSelectedRow();
        if (row < 0) return;
        long approvalId = (Long) state.tableModel.getValueAt(row, 0);
        String requesterName = (String) state.tableModel.getValueAt(row, 4);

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
        TabState state = currentTab();
        if (state == null) return;
        int row = state.requestTable.getSelectedRow();
        if (row < 0) return;
        long approvalId = (Long) state.tableModel.getValueAt(row, 0);
        String requesterName = (String) state.tableModel.getValueAt(row, 4);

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

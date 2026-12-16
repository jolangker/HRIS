package hris.ui;

import hris.model.ApprovalRequest;
import hris.model.Attendance;
import hris.model.AttendanceCorrection;
import hris.model.LeaveBalance;
import hris.model.LeaveRequest;
import hris.model.OvertimeRequest;
import hris.model.Staff;
import hris.store.ApprovalRequestStore;
import hris.store.AttendanceStore;
import hris.store.DBConnection;
import hris.store.LeaveStore;
import hris.store.OvertimeStore;
import hris.ui.components.*;
import java.awt.*;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

/**
 * Swiss Daylight Approval Inbox with Master-Detail split layout.
 */
public class ApprovalPanel extends JPanel {

    private final ApprovalRequestStore approvalStore;
    private final AttendanceStore attendanceStore;
    private final LeaveStore leaveStore;
    private final OvertimeStore overtimeStore;
    private final Staff currentUser;
    private final boolean isAdmin;
    private final Runnable onBadgeChanged;

    private JTabbedPane tabbedPane;
    private JPanel detailBodyPanel;
    private final List<TabState> tabs = new ArrayList<>();

    private static final String[] FILTER_OPTIONS = {"All", "Pending", "Approved", "Rejected"};
    private static final String[] TABLE_COLUMNS = {
            "Approval ID", "Reference ID", "Type", "Requester", "Summary",
            "Status", "Requested At", "NIP", "Approver", "Reason",
            "Reviewed By", "Reviewed At"
    };

    private static class TabState {
        JTable requestTable;
        DefaultTableModel tableModel;
        JComboBox<String> filterCombo;
        JButton approveBtn;
        JButton rejectBtn;
        boolean actionable;
    }

    public ApprovalPanel(ApprovalRequestStore approvalStore, AttendanceStore attendanceStore,
                         LeaveStore leaveStore, OvertimeStore overtimeStore, Staff currentUser) {
        this(approvalStore, attendanceStore, leaveStore, overtimeStore, currentUser, null);
    }

    public ApprovalPanel(ApprovalRequestStore approvalStore, AttendanceStore attendanceStore,
                         LeaveStore leaveStore, OvertimeStore overtimeStore, Staff currentUser,
                         Runnable onBadgeChanged) {
        this.approvalStore = approvalStore;
        this.attendanceStore = attendanceStore;
        this.leaveStore = leaveStore;
        this.overtimeStore = overtimeStore;
        this.currentUser = currentUser;
        this.isAdmin = "Admin".equals(currentUser.getRole());
        this.onBadgeChanged = onBadgeChanged;

        buildUi();
        loadTableData();
    }

    private void buildUi() {
        setLayout(new BorderLayout(16, 0));
        setBackground(AppTheme.CANVAS);
        setBorder(new EmptyBorder(16, 24, 24, 24));

        // Left: Tabs & Queue Table
        tabbedPane = new JTabbedPane();
        AppStyles.styleTabbedPane(tabbedPane);
        tabbedPane.setBackground(AppTheme.CANVAS);

        if (isAdmin) {
            tabbedPane.addTab("Approval Inbox", createTabPanel(true));
        } else {
            tabbedPane.addTab("My Approvals", createTabPanel(true));
            tabbedPane.addTab("My Requests", createTabPanel(false));
        }

        tabbedPane.addChangeListener(e -> {
            loadTableData();
            updateButtonStates();
            showEmptyDetails();
        });

        // Right: Detail Inspector Card
        CardPanel detailCard = new CardPanel(new BorderLayout());
        detailCard.setPreferredSize(new Dimension(320, 0));

        JPanel detailHeader = new JPanel(new BorderLayout());
        detailHeader.setOpaque(false);
        detailHeader.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, AppTheme.BORDER),
                new EmptyBorder(14, 18, 12, 18)));
        JLabel dhTitle = new JLabel("Request Details");
        dhTitle.setFont(AppTheme.FONT_SECTION);
        dhTitle.setForeground(AppTheme.TEXT_PRIMARY);
        detailHeader.add(dhTitle, BorderLayout.WEST);
        detailCard.add(detailHeader, BorderLayout.NORTH);

        detailBodyPanel = new JPanel();
        detailBodyPanel.setLayout(new BoxLayout(detailBodyPanel, BoxLayout.Y_AXIS));
        detailBodyPanel.setBackground(AppTheme.SURFACE);
        detailBodyPanel.setBorder(new EmptyBorder(16, 18, 16, 18));

        JScrollPane detailScroll = new JScrollPane(detailBodyPanel);
        detailScroll.setBorder(BorderFactory.createEmptyBorder());
        detailScroll.getViewport().setBackground(AppTheme.SURFACE);
        detailScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        detailCard.add(detailScroll, BorderLayout.CENTER);

        showEmptyDetails();

        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, tabbedPane, detailCard);
        splitPane.setBorder(BorderFactory.createEmptyBorder());
        splitPane.setDividerSize(10);
        splitPane.setResizeWeight(0.72);
        splitPane.setBackground(AppTheme.CANVAS);
        splitPane.setOpaque(false);
        add(splitPane, BorderLayout.CENTER);
    }

    private JPanel createTabPanel(boolean actionable) {
        JPanel panel = new JPanel(new BorderLayout(0, 14));
        panel.setBackground(AppTheme.CANVAS);
        panel.setBorder(new EmptyBorder(16, 0, 0, 0));

        TabState state = new TabState();
        state.actionable = actionable;

        JPanel toolbar = new JPanel(new BorderLayout(12, 0));
        toolbar.setOpaque(false);

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);
        JLabel fl = new JLabel("Status:");
        fl.setFont(AppTheme.FONT_SMALL_BOLD);
        fl.setForeground(AppTheme.TEXT_SECONDARY);
        left.add(fl);

        state.filterCombo = new JComboBox<>(FILTER_OPTIONS);
        AppStyles.styleComboBox(state.filterCombo);
        state.filterCombo.setPreferredSize(new Dimension(130, 34));
        state.filterCombo.addActionListener(e -> loadTableData());
        left.add(state.filterCombo);

        JButton refreshBtn = UiButtons.iconButton(Icons.get("refresh", 14, AppTheme.TEXT_SECONDARY), "Refresh");
        refreshBtn.addActionListener(e -> loadTableData());
        left.add(refreshBtn);
        toolbar.add(left, BorderLayout.WEST);

        if (actionable) {
            JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            right.setOpaque(false);

            state.rejectBtn = UiButtons.dangerOutline("Reject", Icons.get("x", 14, AppTheme.DANGER));
            state.rejectBtn.setEnabled(false);
            state.rejectBtn.addActionListener(e -> onDecision(false));

            state.approveBtn = UiButtons.success("Approve", Icons.get("check", 14, Color.WHITE));
            state.approveBtn.setEnabled(false);
            state.approveBtn.addActionListener(e -> onDecision(true));

            right.add(state.rejectBtn);
            right.add(state.approveBtn);
            toolbar.add(right, BorderLayout.EAST);
        }

        panel.add(toolbar, BorderLayout.NORTH);

        state.tableModel = new DefaultTableModel(TABLE_COLUMNS, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        state.requestTable = new JTable(state.tableModel);
        ModernTable.apply(state.requestTable);
        state.requestTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        state.requestTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);

        // Hide Approval ID & Reference ID columns in view
        state.requestTable.removeColumn(state.requestTable.getColumn("Approval ID"));
        state.requestTable.removeColumn(state.requestTable.getColumn("Reference ID"));

        int[] widths = {145, 130, 235, 100, 140, 90, 130, 170, 120, 135};
        for (int i = 0; i < widths.length; i++) {
            state.requestTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        ModernTable.setStatusColumn(state.requestTable, 3); // Status
        ModernTable.setMonoColumn(state.requestTable, 4);   // Requested At
        ModernTable.setMonoColumn(state.requestTable, 5);   // NIP
        ModernTable.setMonoColumn(state.requestTable, 9);   // Reviewed At

        state.requestTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateButtonStates();
                showDetails();
            }
        });

        CardPanel card = new CardPanel(new BorderLayout());
        card.add(ModernTable.wrapInScrollPane(state.requestTable), BorderLayout.CENTER);
        panel.add(card, BorderLayout.CENTER);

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
        if ("All".equals(statusFilter)) statusFilter = null;

        try {
            List<ApprovalRequest> requests;
            int tabIndex = tabbedPane.getSelectedIndex();
            if (isAdmin) {
                requests = approvalStore.getAll(statusFilter);
            } else if (tabIndex == 0) {
                requests = approvalStore.getAssignedTo(currentUser.getNip(), statusFilter);
            } else {
                requests = approvalStore.getSubmittedBy(currentUser.getNip(), statusFilter);
            }

            for (ApprovalRequest req : requests) {
                state.tableModel.addRow(new Object[]{
                        req.getId(),
                        req.getReferenceId(),
                        formatRequestType(req.getRequestType()),
                        req.getRequesterName(),
                        nonEmpty(req.getSummary()),
                        req.getStatus(),
                        nonEmpty(req.getRequestedAt()),
                        req.getRequesterNip(),
                        req.getAssignedApproverName() != null ? req.getAssignedApproverName() : nonEmpty(req.getAssignedApproverNip()),
                        nonEmpty(req.getReason()),
                        req.getReviewedByName() != null ? req.getReviewedByName() : nonEmpty(req.getReviewedBy()),
                        nonEmpty(req.getReviewedAt())
                });
            }
        } catch (Exception ignored) {}
        updateButtonStates();
    }

    private void updateButtonStates() {
        TabState state = currentTab();
        if (state == null || state.approveBtn == null || state.rejectBtn == null) return;
        int row = state.requestTable.getSelectedRow();
        boolean canAct = false;
        if (row >= 0) {
            int mr = state.requestTable.convertRowIndexToModel(row);
            String status = (String) state.tableModel.getValueAt(mr, 5);
            canAct = "Pending".equals(status);
        }
        boolean actionableTab = isAdmin || tabbedPane.getSelectedIndex() == 0;
        state.approveBtn.setEnabled(canAct && actionableTab);
        state.rejectBtn.setEnabled(canAct && actionableTab);
    }

    private void showEmptyDetails() {
        detailBodyPanel.removeAll();
        detailBodyPanel.add(ModernTable.createEmptyState("approvals", "Select a request",
                "Click any row in the queue to inspect its full details."));
        detailBodyPanel.revalidate();
        detailBodyPanel.repaint();
    }

    private void showDetails() {
        TabState state = currentTab();
        if (state == null) return;
        int row = state.requestTable.getSelectedRow();
        if (row < 0) { showEmptyDetails(); return; }
        int mr = state.requestTable.convertRowIndexToModel(row);

        long referenceId = (Long) state.tableModel.getValueAt(mr, 1);
        String displayType = (String) state.tableModel.getValueAt(mr, 2);
        String status = (String) state.tableModel.getValueAt(mr, 5);

        detailBodyPanel.removeAll();

        JPanel badgeRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        badgeRow.setOpaque(false);
        badgeRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        badgeRow.add(StatusBadge.forStatus(status));
        badgeRow.add(StatusBadge.softNeutral(displayType));
        detailBodyPanel.add(badgeRow);
        detailBodyPanel.add(Box.createVerticalStrut(14));

        if (displayType.contains("Correction")) {
            renderCorrectionDetails(referenceId);
        } else if (displayType.contains("Leave")) {
            renderLeaveDetails(referenceId);
        } else if (displayType.contains("Overtime")) {
            renderOvertimeDetails(referenceId);
        } else {
            addDetailField("Summary", String.valueOf(state.tableModel.getValueAt(mr, 4)));
            addDetailField("Reason", String.valueOf(state.tableModel.getValueAt(mr, 9)));
        }

        detailBodyPanel.add(Box.createVerticalGlue());
        detailBodyPanel.revalidate();
        detailBodyPanel.repaint();
    }

    private void renderCorrectionDetails(long correctionId) {
        AttendanceCorrection c = findCorrectionById(correctionId);
        if (c == null) { addDetailField("Info", "Correction details not found."); return; }
        Attendance att = attendanceStore.findById(Integer.parseInt(c.getAttendanceId()));
        addDetailField("Attendance Date", att != null ? att.getAttendanceDate() : "\u2014");
        addDetailField("Clock In Change", nonEmpty(c.getCurrentClockIn()) + "  \u2192  " + nonEmpty(c.getRequestedClockIn()));
        addDetailField("Clock Out Change", nonEmpty(c.getCurrentClockOut()) + "  \u2192  " + nonEmpty(c.getRequestedClockOut()));
        addDetailField("Status Change", nonEmpty(c.getCurrentStatus()) + "  \u2192  " + nonEmpty(c.getRequestedStatus()));
        addDetailField("Reason", nonEmpty(c.getReason()));
    }

    private void renderLeaveDetails(long leaveId) {
        LeaveRequest leave = leaveStore.findById(leaveId);
        if (leave == null) { addDetailField("Info", "Leave request details not found."); return; }
        addDetailField("Employee", nonEmpty(leave.getFullName()) + " (" + nonEmpty(leave.getNip()) + ")");
        addDetailField("Leave Type", nonEmpty(leave.getLeaveType()));
        addDetailField("Date Range", nonEmpty(leave.getStartDate()) + " to " + nonEmpty(leave.getEndDate()));
        addDetailField("Total Days", (int) leave.getTotalDays() + " day(s)");
        addDetailField("Reason", nonEmpty(leave.getReason()));
        if (leave.getReviewerNotes() != null && !leave.getReviewerNotes().isEmpty()) {
            addDetailField("Reviewer Notes", leave.getReviewerNotes());
        }

        if ("Annual".equals(leave.getLeaveType())) {
            try {
                int year = LocalDate.parse(leave.getStartDate(), DateTimeFormatter.ofPattern("yyyy-MM-dd")).getYear();
                for (LeaveBalance b : leaveStore.getBalancesForNip(leave.getNip(), year)) {
                    if ("Annual".equals(b.getLeaveType())) {
                        detailBodyPanel.add(Box.createVerticalStrut(10));
                        JSeparator sep = new JSeparator();
                        sep.setForeground(AppTheme.BORDER);
                        sep.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
                        detailBodyPanel.add(sep);
                        detailBodyPanel.add(Box.createVerticalStrut(10));
                        JLabel snap = new JLabel("ANNUAL BALANCE (" + year + ")");
                        snap.setFont(AppTheme.FONT_CAPTION);
                        snap.setForeground(AppTheme.TEXT_MUTED);
                        snap.setAlignmentX(Component.LEFT_ALIGNMENT);
                        detailBodyPanel.add(snap);
                        detailBodyPanel.add(Box.createVerticalStrut(6));
                        addDetailField("Entitlement / Used", b.getEntitlementDays() + " / " + b.getUsedDays());
                        addDetailField("Pending / Remaining", b.getPendingDays() + " / " + b.getRemainingDays());
                    }
                }
            } catch (Exception ignored) {}
        }
    }

    private void renderOvertimeDetails(long overtimeId) {
        OvertimeRequest ot = overtimeStore.findById(overtimeId);
        if (ot == null) { addDetailField("Info", "Overtime details not found."); return; }
        addDetailField("Employee", nonEmpty(ot.getFullName()) + " (" + nonEmpty(ot.getNip()) + ")");
        addDetailField("Date", nonEmpty(ot.getOvertimeDate()));
        addDetailField("Time Window", nonEmpty(ot.getStartTime()) + " \u2013 " + nonEmpty(ot.getEndTime()));
        addDetailField("Duration", String.format("%.2f hours", ot.getDurationHours()));
        addDetailField("Reason", nonEmpty(ot.getReason()));
        if (ot.getReviewerNotes() != null && !ot.getReviewerNotes().isEmpty()) {
            addDetailField("Reviewer Notes", ot.getReviewerNotes());
        }
    }

    private void addDetailField(String key, String value) {
        JLabel k = new JLabel(key);
        k.setFont(AppTheme.FONT_CAPTION);
        k.setForeground(AppTheme.TEXT_MUTED);
        k.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel v = new JLabel("<html><body style='width:240px'>" + escapeHtml(value) + "</body></html>");
        v.setFont(AppTheme.FONT_BODY);
        v.setForeground(AppTheme.TEXT_PRIMARY);
        v.setAlignmentX(Component.LEFT_ALIGNMENT);

        detailBodyPanel.add(k);
        detailBodyPanel.add(Box.createVerticalStrut(2));
        detailBodyPanel.add(v);
        detailBodyPanel.add(Box.createVerticalStrut(10));
    }

    private void onDecision(boolean approve) {
        TabState state = currentTab();
        if (state == null) return;
        int row = state.requestTable.getSelectedRow();
        if (row < 0) return;
        int mr = state.requestTable.convertRowIndexToModel(row);
        long approvalId = (Long) state.tableModel.getValueAt(mr, 0);
        String requesterName = (String) state.tableModel.getValueAt(mr, 3);

        String notes = showNotesDialog(approve ? "Approve Request" : "Reject Request",
                (approve ? "Approval notes (optional) for " : "Rejection reason (optional) for ") + requesterName + ":",
                approve);
        if (notes == null) return;

        try {
            if (approve) {
                approvalStore.approve(approvalId, currentUser.getNip(), notes.isEmpty() ? null : notes);
                ToastNotification.success(this, "Request approved.");
            } else {
                approvalStore.reject(approvalId, currentUser.getNip(), notes.isEmpty() ? null : notes);
                ToastNotification.info(this, "Request rejected.");
            }
            loadTableData();
            showEmptyDetails();
            if (onBadgeChanged != null) onBadgeChanged.run();
        } catch (SecurityException ex) {
            ToastNotification.error(this, ex.getMessage());
        } catch (Exception ex) {
            ToastNotification.error(this, "Action failed: " + ex.getMessage());
        }
    }

    private String showNotesDialog(String title, String prompt, boolean approve) {
        final String[] result = {null};
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), title, true);
        dialog.setSize(420, 240);
        dialog.setLocationRelativeTo(this);

        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(AppTheme.SURFACE);
        root.setBorder(new EmptyBorder(20, 24, 20, 24));

        JLabel lbl = new JLabel(prompt);
        lbl.setFont(AppTheme.FONT_BODY);
        lbl.setForeground(AppTheme.TEXT_PRIMARY);
        root.add(lbl, BorderLayout.NORTH);

        JTextArea notesArea = new JTextArea(3, 25);
        AppStyles.styleTextArea(notesArea);
        JScrollPane sp = new JScrollPane(notesArea);
        AppStyles.styleScrollPane(sp);
        root.add(sp, BorderLayout.CENTER);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        JButton cancel = UiButtons.secondary("Cancel");
        cancel.addActionListener(e -> dialog.dispose());
        JButton confirm = approve ? UiButtons.success("Approve") : UiButtons.danger("Reject");
        confirm.addActionListener(e -> {
            result[0] = notesArea.getText().trim();
            dialog.dispose();
        });
        btns.add(cancel);
        btns.add(confirm);
        root.add(btns, BorderLayout.SOUTH);

        dialog.setContentPane(root);
        dialog.getRootPane().setDefaultButton(confirm);
        dialog.setVisible(true);
        return result[0];
    }

    private AttendanceCorrection findCorrectionById(long id) {
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT id, attendance_id, nip, current_clock_in, current_clock_out, current_status, "
                + "requested_clock_in, requested_clock_out, requested_status, reason, status, requested_at, "
                + "reviewed_at, reviewed_by FROM attendance_corrections WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    AttendanceCorrection c = new AttendanceCorrection();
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
        } catch (Exception ignored) {}
        return null;
    }

    private static String formatRequestType(String raw) {
        if (ApprovalRequestStore.TYPE_ATTENDANCE_CORRECTION.equals(raw)) return "Attendance Correction";
        if (ApprovalRequestStore.TYPE_LEAVE_REQUEST.equals(raw)) return "Leave Request";
        if (ApprovalRequestStore.TYPE_OVERTIME_REQUEST.equals(raw)) return "Overtime Request";
        return raw != null ? raw : "\u2014";
    }

    private static String nonEmpty(String s) {
        return (s == null || s.trim().isEmpty()) ? "\u2014" : s;
    }

    private static String escapeHtml(String s) {
        if (s == null) return "\u2014";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}

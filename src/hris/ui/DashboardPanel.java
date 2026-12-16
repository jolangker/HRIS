package hris.ui;

import hris.model.ApprovalRequest;
import hris.model.Attendance;
import hris.model.LeaveRequest;
import hris.model.Staff;
import hris.store.ApprovalRequestStore;
import hris.store.AttendanceStore;
import hris.store.LeaveStore;
import hris.store.OvertimeStore;
import hris.store.StaffStore;
import hris.ui.components.CardPanel;
import hris.ui.components.Icons;
import hris.ui.components.ModernTable;
import hris.ui.components.StatusBadge;
import hris.ui.components.UiButtons;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.time.LocalDate;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

/**
 * Swiss Daylight Dashboard for DeskHR (Admin & Staff views).
 * Matches the approved Swiss Daylight target: 4 flat KPI cards, inline Pending Approvals
 * summary strip with direct navigation, and full-width Today's Attendance Activity table.
 */
public class DashboardPanel extends JPanel {

    private final StaffStore staffStore;
    private final AttendanceStore attendanceStore;
    private final LeaveStore leaveStore;
    private final OvertimeStore overtimeStore;
    private final ApprovalRequestStore approvalRequestStore;
    private final Staff currentUser;
    private final boolean isAdmin;
    private final Runnable onOpenApprovals;

    private final JPanel scrollContent = new JPanel();

    public DashboardPanel(StaffStore staffStore, AttendanceStore attendanceStore,
                          LeaveStore leaveStore, OvertimeStore overtimeStore,
                          ApprovalRequestStore approvalRequestStore, Staff currentUser) {
        this(staffStore, attendanceStore, leaveStore, overtimeStore, approvalRequestStore, currentUser, null);
    }

    public DashboardPanel(StaffStore staffStore, AttendanceStore attendanceStore,
                          LeaveStore leaveStore, OvertimeStore overtimeStore,
                          ApprovalRequestStore approvalRequestStore, Staff currentUser,
                          Runnable onOpenApprovals) {
        this.staffStore = staffStore;
        this.attendanceStore = attendanceStore;
        this.leaveStore = leaveStore;
        this.overtimeStore = overtimeStore;
        this.approvalRequestStore = approvalRequestStore;
        this.currentUser = currentUser;
        this.isAdmin = "Admin".equals(currentUser.getRole());
        this.onOpenApprovals = onOpenApprovals;

        buildUi();
        refreshDashboard();
    }

    private void buildUi() {
        setLayout(new BorderLayout());
        setBackground(AppTheme.CANVAS);

        scrollContent.setLayout(new BoxLayout(scrollContent, BoxLayout.Y_AXIS));
        scrollContent.setBackground(AppTheme.CANVAS);
        scrollContent.setBorder(new EmptyBorder(20, 24, 24, 24));

        JScrollPane scrollPane = new JScrollPane(scrollContent);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getViewport().setBackground(AppTheme.CANVAS);
        scrollPane.setBackground(AppTheme.CANVAS);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        scrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        add(scrollPane, BorderLayout.CENTER);

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                refreshDashboard();
            }
        });
    }

    public void refreshDashboard() {
        scrollContent.removeAll();
        if (isAdmin) {
            buildAdminSection();
        } else {
            buildStaffSection();
        }
        scrollContent.revalidate();
        scrollContent.repaint();
    }

    private void buildAdminSection() {
        // Row 1: 4 Equal-Width Flat KPI Cards
        JPanel kpiRow = new JPanel(new GridLayout(1, 4, 16, 0));
        kpiRow.setOpaque(false);
        kpiRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        kpiRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 108));

        kpiRow.add(createKpiCard("Active Employees", String.valueOf(safeInt(staffStore::countActive)),
                Icons.get("staff", 15, AppTheme.TEXT_SECONDARY), null));
        kpiRow.add(createKpiCard("Present Today", String.valueOf(safeInt(() -> attendanceStore.countTodayByStatus("Present"))),
                null, AppTheme.SUCCESS));
        kpiRow.add(createKpiCard("Late Today", String.valueOf(safeInt(() -> attendanceStore.countTodayByStatus("Late"))),
                null, AppTheme.WARNING));
        kpiRow.add(createKpiCard("On Leave Today", String.valueOf(safeInt(() -> attendanceStore.countTodayByStatus("Leave"))),
                null, AppTheme.INFO_DOT));

        scrollContent.add(kpiRow);
        scrollContent.add(Box.createVerticalStrut(16));

        // Row 2: Pending Approvals Summary Strip
        int pendingTotal = safeInt(() -> approvalRequestStore.countPendingForUser(currentUser));
        int pendingLeave = safeInt(leaveStore::countPending);
        int pendingOvertime = safeInt(overtimeStore::countPending);

        CardPanel pendingStrip = new CardPanel(new BorderLayout(12, 0)).withPadding(12, 20, 12, 16);
        pendingStrip.setAlignmentX(Component.LEFT_ALIGNMENT);
        pendingStrip.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));

        JPanel stripLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        stripLeft.setOpaque(false);

        JLabel pendingLbl = new JLabel("Pending Approvals: " + pendingTotal);
        pendingLbl.setFont(AppTheme.FONT_SUBSECTION);
        pendingLbl.setForeground(AppTheme.TEXT_PRIMARY);
        pendingLbl.setBorder(new EmptyBorder(0, 0, 0, 6));
        stripLeft.add(pendingLbl);

        stripLeft.add(StatusBadge.softInfo(pendingLeave + " Leave"));
        stripLeft.add(StatusBadge.softWarning(pendingOvertime + " Overtime"));

        pendingStrip.add(stripLeft, BorderLayout.WEST);

        JButton reviewBtn = UiButtons.link("Review Approvals", Icons.get("arrow-right", 14, AppTheme.ACCENT));
        reviewBtn.setHorizontalTextPosition(SwingConstants.LEADING);
        reviewBtn.addActionListener(e -> {
            if (onOpenApprovals != null) {
                onOpenApprovals.run();
            }
        });
        pendingStrip.add(reviewBtn, BorderLayout.EAST);

        scrollContent.add(pendingStrip);
        scrollContent.add(Box.createVerticalStrut(16));

        // Row 3: Today's Attendance Activity Table Card
        List<Attendance> records;
        try {
            records = attendanceStore.getRecentToday(10);
        } catch (Exception e) {
            records = List.of();
        }

        CardPanel tableCard = new CardPanel(new BorderLayout());
        tableCard.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel cardHeader = new JPanel(new BorderLayout());
        cardHeader.setOpaque(false);
        cardHeader.setBorder(new EmptyBorder(16, 20, 14, 20));
        JLabel tableTitle = new JLabel("Today's Attendance Activity");
        tableTitle.setFont(AppTheme.FONT_SECTION);
        tableTitle.setForeground(AppTheme.TEXT_PRIMARY);
        cardHeader.add(tableTitle, BorderLayout.WEST);
        tableCard.add(cardHeader, BorderLayout.NORTH);

        if (records.isEmpty()) {
            tableCard.add(ModernTable.createEmptyState(
                    "attendance",
                    "No attendance records yet today",
                    "Employee check-ins will appear here automatically once staff clock in."), BorderLayout.CENTER);
        } else {
            String[] cols = {"NIP", "Name", "Clock In", "Clock Out", "Status"};
            Object[][] data = new Object[records.size()][5];
            for (int i = 0; i < records.size(); i++) {
                Attendance a = records.get(i);
                data[i][0] = a.getNip();
                data[i][1] = a.getStaffFullName() != null ? a.getStaffFullName() : "";
                data[i][2] = (a.getClockIn() != null && !a.getClockIn().isEmpty()) ? a.getClockIn() : "\u2014";
                data[i][3] = (a.getClockOut() != null && !a.getClockOut().isEmpty()) ? a.getClockOut() : "\u2014";
                data[i][4] = a.getStatus() != null ? a.getStatus() : "";
            }
            JTable table = buildActivityTable(cols, data, new int[]{0, 2, 3}, 4);
            JScrollPane sp = ModernTable.wrapInScrollPane(table);
            int prefH = Math.min(Math.max(records.size() * 42 + 42, 180), 340);
            sp.setPreferredSize(new Dimension(0, prefH));
            tableCard.add(sp, BorderLayout.CENTER);
        }

        scrollContent.add(tableCard);
    }

    private void buildStaffSection() {
        Attendance today = null;
        try {
            today = attendanceStore.getTodayRecord(currentUser.getNip());
        } catch (Exception ignored) {}

        String statusVal = (today != null && today.getStatus() != null && !today.getStatus().isEmpty())
                ? StatusBadge.formatLabel(today.getStatus()) : "Not Recorded";
        String clockInVal = (today != null && today.getClockIn() != null && !today.getClockIn().isEmpty())
                ? today.getClockIn() : "\u2014";
        String clockOutVal = (today != null && today.getClockOut() != null && !today.getClockOut().isEmpty())
                ? today.getClockOut() : "\u2014";

        String leaveBalance = safeString(() -> {
            int year = LocalDate.now().getYear();
            var balances = leaveStore.getBalancesForNip(currentUser.getNip(), year);
            for (var b : balances) {
                if ("Annual".equals(b.getLeaveType())) {
                    return (int) b.getRemainingDays() + " days";
                }
            }
            return "12 days";
        });

        // Row 1: 4 Equal KPI Cards
        JPanel kpiRow = new JPanel(new GridLayout(1, 4, 16, 0));
        kpiRow.setOpaque(false);
        kpiRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        kpiRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 108));

        kpiRow.add(createKpiCard("Today's Status", statusVal, null,
                "Present".equalsIgnoreCase(statusVal) ? AppTheme.SUCCESS : AppTheme.ACCENT));
        kpiRow.add(createKpiCard("Clock In", clockInVal, Icons.get("clock-in", 14, AppTheme.TEXT_SECONDARY), null));
        kpiRow.add(createKpiCard("Clock Out", clockOutVal, Icons.get("clock-out", 14, AppTheme.TEXT_SECONDARY), null));
        kpiRow.add(createKpiCard("Annual Leave Balance", leaveBalance, Icons.get("leave", 14, AppTheme.TEXT_SECONDARY), null));

        scrollContent.add(kpiRow);
        scrollContent.add(Box.createVerticalStrut(16));

        // Row 2: My Pending Requests Strip
        int myPending = safeInt(() -> approvalRequestStore.countPendingForUser(currentUser));
        CardPanel strip = new CardPanel(new BorderLayout(12, 0)).withPadding(12, 20, 12, 16);
        strip.setAlignmentX(Component.LEFT_ALIGNMENT);
        strip.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));

        JLabel pendingLbl = new JLabel("My Pending Requests: " + myPending);
        pendingLbl.setFont(AppTheme.FONT_SUBSECTION);
        pendingLbl.setForeground(AppTheme.TEXT_PRIMARY);
        strip.add(pendingLbl, BorderLayout.WEST);

        JButton viewBtn = UiButtons.link("Open Approvals", Icons.get("arrow-right", 14, AppTheme.ACCENT));
        viewBtn.setHorizontalTextPosition(SwingConstants.LEADING);
        viewBtn.addActionListener(e -> {
            if (onOpenApprovals != null) onOpenApprovals.run();
        });
        strip.add(viewBtn, BorderLayout.EAST);

        scrollContent.add(strip);
        scrollContent.add(Box.createVerticalStrut(16));

        // Row 3: My Latest Requests
        List<ApprovalRequest> myRequests;
        try {
            myRequests = approvalRequestStore.getSubmittedBy(currentUser.getNip(), null);
            if (myRequests.size() > 5) myRequests = myRequests.subList(0, 5);
        } catch (Exception e) {
            myRequests = List.of();
        }
        CardPanel reqCard = new CardPanel(new BorderLayout());
        reqCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel reqTitle = new JLabel("My Latest Requests");
        reqTitle.setFont(AppTheme.FONT_SECTION);
        reqTitle.setForeground(AppTheme.TEXT_PRIMARY);
        reqTitle.setBorder(new EmptyBorder(16, 20, 14, 20));
        reqCard.add(reqTitle, BorderLayout.NORTH);

        if (myRequests.isEmpty()) {
            reqCard.add(ModernTable.createEmptyState("approvals", "No requests submitted yet",
                    "Leave, overtime, and attendance correction requests will show up here."), BorderLayout.CENTER);
        } else {
            String[] cols = {"Request Type", "Status", "Requested At"};
            Object[][] data = new Object[myRequests.size()][3];
            for (int i = 0; i < myRequests.size(); i++) {
                ApprovalRequest r = myRequests.get(i);
                data[i][0] = r.getRequestType();
                data[i][1] = r.getStatus();
                data[i][2] = r.getRequestedAt();
            }
            JTable table = buildActivityTable(cols, data, new int[]{2}, 1);
            JScrollPane sp = ModernTable.wrapInScrollPane(table);
            sp.setPreferredSize(new Dimension(0, Math.min(myRequests.size() * 42 + 42, 240)));
            reqCard.add(sp, BorderLayout.CENTER);
        }
        scrollContent.add(reqCard);
        scrollContent.add(Box.createVerticalStrut(16));

        // Row 4: Upcoming Approved Leave
        List<LeaveRequest> upcomingLeave;
        try {
            upcomingLeave = leaveStore.getUpcomingApprovedForNip(currentUser.getNip(), 5);
        } catch (Exception e) {
            upcomingLeave = List.of();
        }
        CardPanel leaveCard = new CardPanel(new BorderLayout());
        leaveCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel leaveTitle = new JLabel("Upcoming Approved Leave");
        leaveTitle.setFont(AppTheme.FONT_SECTION);
        leaveTitle.setForeground(AppTheme.TEXT_PRIMARY);
        leaveTitle.setBorder(new EmptyBorder(16, 20, 14, 20));
        leaveCard.add(leaveTitle, BorderLayout.NORTH);

        if (upcomingLeave.isEmpty()) {
            leaveCard.add(ModernTable.createEmptyState("leave", "No upcoming approved leave",
                    "Approved time off scheduled in the future will appear here."), BorderLayout.CENTER);
        } else {
            String[] cols = {"Leave Type", "Start Date", "End Date", "Total Days"};
            Object[][] data = new Object[upcomingLeave.size()][4];
            for (int i = 0; i < upcomingLeave.size(); i++) {
                LeaveRequest l = upcomingLeave.get(i);
                data[i][0] = l.getLeaveType();
                data[i][1] = l.getStartDate();
                data[i][2] = l.getEndDate();
                data[i][3] = (int) l.getTotalDays() + " day(s)";
            }
            JTable table = buildActivityTable(cols, data, new int[]{1, 2}, -1);
            JScrollPane sp = ModernTable.wrapInScrollPane(table);
            sp.setPreferredSize(new Dimension(0, Math.min(upcomingLeave.size() * 42 + 42, 220)));
            leaveCard.add(sp, BorderLayout.CENTER);
        }
        scrollContent.add(leaveCard);
    }

    private CardPanel createKpiCard(String label, String value, Icon icon, Color dotColor) {
        CardPanel card = new CardPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.withPadding(18, 20, 18, 20);

        JPanel labelRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        labelRow.setOpaque(false);
        labelRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        labelRow.setBorder(new EmptyBorder(0, -6, 0, 0));

        if (icon != null) {
            labelRow.add(new JLabel(icon));
        } else if (dotColor != null) {
            labelRow.add(new ColorDot(dotColor, 8));
        }

        JLabel descLbl = new JLabel(label);
        descLbl.setFont(AppTheme.FONT_SMALL);
        descLbl.setForeground(AppTheme.TEXT_SECONDARY);
        labelRow.add(descLbl);
        card.add(labelRow);

        card.add(Box.createVerticalStrut(10));

        JLabel valLbl = new JLabel(value);
        valLbl.setFont(value.length() > 8 ? AppTheme.FONT_PAGE_TITLE : AppTheme.FONT_KPI_VALUE);
        valLbl.setForeground(AppTheme.TEXT_PRIMARY);
        valLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(valLbl);

        return card;
    }

    private JTable buildActivityTable(String[] cols, Object[][] data, int[] monoCols, int statusCol) {
        DefaultTableModel model = new DefaultTableModel(data, cols) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        JTable table = new JTable(model);
        ModernTable.apply(table);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        for (int col : monoCols) {
            ModernTable.setMonoColumn(table, col);
        }
        if (statusCol >= 0) {
            ModernTable.setStatusColumn(table, statusCol);
        }
        return table;
    }

    private int safeInt(java.util.function.Supplier<Integer> supplier) {
        try {
            return supplier.get();
        } catch (Exception e) {
            return 0;
        }
    }

    private String safeString(java.util.function.Supplier<String> supplier) {
        try {
            return supplier.get();
        } catch (Exception e) {
            return "\u2014";
        }
    }

    private static final class ColorDot extends JComponent {
        private final Color color;
        private final int size;

        ColorDot(Color color, int size) {
            this.color = color;
            this.size = size;
            Dimension d = new Dimension(size, size);
            setPreferredSize(d);
            setMinimumSize(d);
            setMaximumSize(d);
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.fillOval(0, 0, size, size);
            g2.dispose();
        }
    }
}

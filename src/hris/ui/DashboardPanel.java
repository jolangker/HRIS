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

import javax.swing.*;
import javax.swing.border.AbstractBorder;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.time.LocalDate;
import java.util.List;

public class DashboardPanel extends javax.swing.JPanel {

    private static final Color CARD_BORDER = new Color(229, 231, 235);
    private static final Color TABLE_ALT_ROW = new Color(249, 250, 251);
    private static final Color SECTION_LINE = new Color(229, 231, 235);

    private final StaffStore staffStore;
    private final AttendanceStore attendanceStore;
    private final LeaveStore leaveStore;
    private final OvertimeStore overtimeStore;
    private final ApprovalRequestStore approvalRequestStore;
    private final Staff currentUser;
    private final boolean isAdmin;

    private JPanel scrollContent;

    public DashboardPanel(StaffStore staffStore, AttendanceStore attendanceStore,
                          LeaveStore leaveStore, OvertimeStore overtimeStore,
                          ApprovalRequestStore approvalRequestStore, Staff currentUser) {
        this.staffStore = staffStore;
        this.attendanceStore = attendanceStore;
        this.leaveStore = leaveStore;
        this.overtimeStore = overtimeStore;
        this.approvalRequestStore = approvalRequestStore;
        this.currentUser = currentUser;
        this.isAdmin = "Admin".equals(currentUser.getRole());
        initComponents();
        postInit();
    }

    private void postInit() {
        AppStyles.styleTitleLabel(jLabelTitle);

        scrollContent = new JPanel();
        scrollContent.setLayout(new BoxLayout(scrollContent, BoxLayout.Y_AXIS));
        scrollContent.setBorder(new EmptyBorder(8, 16, 16, 16));

        jScrollPane1.setViewportView(scrollContent);
        jScrollPane1.setBorder(null);
        jScrollPane1.getVerticalScrollBar().setUnitIncrement(16);

        refreshDashboard();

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
        JPanel cardArea = new JPanel();
        cardArea.setLayout(new BoxLayout(cardArea, BoxLayout.Y_AXIS));
        cardArea.setOpaque(false);
        cardArea.setBorder(new EmptyBorder(8, 0, 16, 0));

        JPanel row1 = new JPanel(new GridLayout(1, 4, 12, 12));
        row1.setOpaque(false);
        addCard(row1, "Active Employees", safeInt(() -> staffStore.countActive()), AppStyles.PRIMARY);
        addCard(row1, "Present Today", safeInt(() -> attendanceStore.countTodayByStatus("Present")), AppStyles.SUCCESS);
        addCard(row1, "Late Today", safeInt(() -> attendanceStore.countTodayByStatus("Late")), AppStyles.WARNING);
        addCard(row1, "On Leave Today", safeInt(() -> attendanceStore.countTodayByStatus("Leave")), AppStyles.INFO);
        cardArea.add(row1);
        cardArea.add(Box.createVerticalStrut(12));

        JPanel row2 = new JPanel(new GridLayout(1, 3, 12, 12));
        row2.setOpaque(false);
        addCard(row2, "Pending Approvals", safeInt(() -> approvalRequestStore.countPendingForUser(currentUser)), AppStyles.DANGER);
        addCard(row2, "Pending Leave", safeInt(() -> leaveStore.countPending()), AppStyles.SECONDARY);
        addCard(row2, "Pending Overtime", safeInt(() -> overtimeStore.countPending()), AppStyles.SECONDARY);
        cardArea.add(row2);

        scrollContent.add(cardArea);

        addSection(scrollContent, "Today's Attendance Activity");

        List<Attendance> records;
        try {
            records = attendanceStore.getRecentToday(10);
        } catch (Exception e) {
            records = List.of();
            System.err.println("Error fetching today's attendance: " + e.getMessage());
        }

        if (records.isEmpty()) {
            addEmpty(scrollContent, "No attendance records for today.");
        } else {
            String[] cols = {"NIP", "Name", "Clock In", "Clock Out", "Status"};
            Object[][] data = new Object[records.size()][5];
            for (int i = 0; i < records.size(); i++) {
                Attendance a = records.get(i);
                data[i][0] = a.getNip();
                data[i][1] = a.getStaffFullName() != null ? a.getStaffFullName() : "";
                data[i][2] = a.getClockIn() != null ? a.getClockIn() : "\u2014";
                data[i][3] = a.getClockOut() != null ? a.getClockOut() : "\u2014";
                data[i][4] = a.getStatus() != null ? a.getStatus() : "";
            }
            addTable(scrollContent, cols, data);
        }
    }

    private void buildStaffSection() {
        JPanel cardArea = new JPanel();
        cardArea.setLayout(new BoxLayout(cardArea, BoxLayout.Y_AXIS));
        cardArea.setOpaque(false);
        cardArea.setBorder(new EmptyBorder(8, 0, 16, 0));

        Attendance today = null;
        try {
            today = attendanceStore.getTodayRecord(currentUser.getNip());
        } catch (Exception e) {
            System.err.println("Error fetching today attendance: " + e.getMessage());
        }

        String statusVal = (today != null && today.getStatus() != null && !today.getStatus().isEmpty()) ? today.getStatus() : "Not Recorded";
        String clockInVal = (today != null && today.getClockIn() != null && !today.getClockIn().isEmpty()) ? today.getClockIn() : "\u2014";
        String clockOutVal = (today != null && today.getClockOut() != null && !today.getClockOut().isEmpty()) ? today.getClockOut() : "\u2014";

        JPanel row1 = new JPanel(new GridLayout(1, 3, 12, 12));
        row1.setOpaque(false);
        addCard(row1, "Today's Status", statusVal, AppStyles.PRIMARY);
        addCard(row1, "Clock In", clockInVal, AppStyles.SUCCESS);
        addCard(row1, "Clock Out", clockOutVal, AppStyles.DANGER);
        cardArea.add(row1);
        cardArea.add(Box.createVerticalStrut(12));

        String leaveBalance = safeString(() -> {
            int year = LocalDate.now().getYear();
            var balances = leaveStore.getBalancesForNip(currentUser.getNip(), year);
            for (var b : balances) {
                if ("Annual".equals(b.getLeaveType())) {
                    return String.valueOf((int) b.getRemainingDays());
                }
            }
            return "12";
        });

        JPanel row2 = new JPanel(new GridLayout(1, 2, 12, 12));
        row2.setOpaque(false);
        addCard(row2, "Annual Leave Balance", leaveBalance, AppStyles.INFO);
        addCard(row2, "My Pending Requests", safeInt(() -> approvalRequestStore.countPendingForUser(currentUser)), AppStyles.WARNING);
        cardArea.add(row2);

        scrollContent.add(cardArea);

        addSection(scrollContent, "My Latest Requests");

        List<ApprovalRequest> myRequests;
        try {
            myRequests = approvalRequestStore.getSubmittedBy(currentUser.getNip(), null);
            if (myRequests.size() > 5) {
                myRequests = myRequests.subList(0, 5);
            }
        } catch (Exception e) {
            myRequests = List.of();
            System.err.println("Error fetching my requests: " + e.getMessage());
        }

        if (myRequests.isEmpty()) {
            addEmpty(scrollContent, "No requests submitted.");
        } else {
            String[] cols = {"Request Type", "Status", "Requested At"};
            Object[][] data = new Object[myRequests.size()][3];
            for (int i = 0; i < myRequests.size(); i++) {
                ApprovalRequest r = myRequests.get(i);
                data[i][0] = r.getRequestType();
                data[i][1] = r.getStatus();
                data[i][2] = r.getRequestedAt();
            }
            addTable(scrollContent, cols, data);
        }

        addSection(scrollContent, "Upcoming Approved Leave");

        List<LeaveRequest> upcomingLeave;
        try {
            upcomingLeave = leaveStore.getUpcomingApprovedForNip(currentUser.getNip(), 5);
        } catch (Exception e) {
            upcomingLeave = List.of();
            System.err.println("Error fetching upcoming leave: " + e.getMessage());
        }

        if (upcomingLeave.isEmpty()) {
            addEmpty(scrollContent, "No upcoming approved leave.");
        } else {
            String[] cols = {"Leave Type", "Start Date", "End Date", "Total Days"};
            Object[][] data = new Object[upcomingLeave.size()][4];
            for (int i = 0; i < upcomingLeave.size(); i++) {
                LeaveRequest l = upcomingLeave.get(i);
                data[i][0] = l.getLeaveType();
                data[i][1] = l.getStartDate();
                data[i][2] = l.getEndDate();
                data[i][3] = String.valueOf((int) l.getTotalDays());
            }
            addTable(scrollContent, cols, data);
        }
    }

    private void addCard(JPanel grid, String label, int value, Color color) {
        addCard(grid, label, String.valueOf(value), color);
    }

    private void addCard(JPanel grid, String label, String value, Color color) {
        JPanel card = new JPanel(new BorderLayout(0, 4));
        card.setBackground(Color.WHITE);
        card.setBorder(new CompoundBorder(
            new RoundedBorder(CARD_BORDER, 8),
            new EmptyBorder(0, 14, 14, 14)
        ));

        JPanel accent = new JPanel();
        accent.setPreferredSize(new Dimension(0, 3));
        accent.setBackground(color);
        card.add(accent, BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(0, 2));
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(10, 0, 0, 0));

        JLabel valLabel = new JLabel(value);
        valLabel.setFont(new Font(AppStyles.FONT_FAMILY, Font.BOLD, 20));
        valLabel.setForeground(color);
        body.add(valLabel, BorderLayout.NORTH);

        JLabel descLabel = new JLabel(label);
        descLabel.setFont(new Font(AppStyles.FONT_FAMILY, Font.PLAIN, 11));
        descLabel.setForeground(AppStyles.MUTED_TEXT);
        body.add(descLabel, BorderLayout.CENTER);

        card.add(body, BorderLayout.CENTER);
        grid.add(card);
    }

    private void addSection(JPanel parent, String title) {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(16, 0, 10, 0));
        header.setAlignmentX(LEFT_ALIGNMENT);

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font(AppStyles.FONT_FAMILY, Font.BOLD, 15));
        titleLabel.setForeground(AppStyles.TEXT);
        header.add(titleLabel, BorderLayout.WEST);

        JSeparator sep = new JSeparator();
        sep.setForeground(SECTION_LINE);
        header.add(sep, BorderLayout.SOUTH);

        parent.add(header);
    }

    private void addEmpty(JPanel parent, String message) {
        JLabel emptyLabel = new JLabel(message);
        emptyLabel.setFont(new Font(AppStyles.FONT_FAMILY, Font.ITALIC, 12));
        emptyLabel.setForeground(AppStyles.MUTED_TEXT);
        emptyLabel.setBorder(new EmptyBorder(14, 0, 14, 0));
        emptyLabel.setAlignmentX(LEFT_ALIGNMENT);
        parent.add(emptyLabel);
    }

    private void addTable(JPanel parent, String[] cols, Object[][] data) {
        DefaultTableModel model = new DefaultTableModel(data, cols) {
            public boolean isCellEditable(int row, int col) { return false; }
        };
        JTable table = new JTable(model);
        table.setFont(new Font(AppStyles.FONT_FAMILY, Font.PLAIN, 12));
        table.setRowHeight(30);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setSelectionBackground(new Color(59, 130, 246, 40));
        table.setSelectionForeground(AppStyles.TEXT);
        table.setBackground(Color.WHITE);

        JTableHeader header = table.getTableHeader();
        header.setFont(new Font(AppStyles.FONT_FAMILY, Font.BOLD, 11));
        header.setBackground(new Color(249, 250, 251));
        header.setForeground(AppStyles.MUTED_TEXT);
        header.setPreferredSize(new Dimension(0, 32));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, CARD_BORDER));

        DefaultTableCellRenderer altRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
                Component comp = super.getTableCellRendererComponent(t, v, s, f, r, c);
                if (!s) {
                    comp.setBackground(r % 2 == 0 ? Color.WHITE : TABLE_ALT_ROW);
                }
                return comp;
            }
        };
        altRenderer.setFont(new Font(AppStyles.FONT_FAMILY, Font.PLAIN, 12));
        altRenderer.setBorder(new EmptyBorder(0, 10, 0, 10));

        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(altRenderer);
        }

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(new LineBorder(CARD_BORDER, 1));
        scrollPane.setAlignmentX(LEFT_ALIGNMENT);

        parent.add(scrollPane);
    }

    private int safeInt(java.util.function.Supplier<Integer> supplier) {
        try {
            return supplier.get();
        } catch (Exception e) {
            System.err.println("Dashboard metric error: " + e.getMessage());
            return 0;
        }
    }

    private String safeString(java.util.function.Supplier<String> supplier) {
        try {
            return supplier.get();
        } catch (Exception e) {
            System.err.println("Dashboard metric error: " + e.getMessage());
            return "Error";
        }
    }

    private static class RoundedBorder extends AbstractBorder {
        private final Color color;
        private final int radius;

        RoundedBorder(Color color, int radius) {
            this.color = color;
            this.radius = radius;
        }

        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.drawRoundRect(x, y, w - 1, h - 1, radius, radius);
            g2.dispose();
        }

        @Override
        public Insets getBorderInsets(Component c) {
            return new Insets(1, 1, 1, 1);
        }

        @Override
        public Insets getBorderInsets(Component c, Insets insets) {
            insets.top = 1; insets.left = 1; insets.right = 1; insets.bottom = 1;
            return insets;
        }
    }

    @SuppressWarnings("unchecked")
    private void initComponents() {
        jLabelTitle = new javax.swing.JLabel();
        jScrollPane1 = new javax.swing.JScrollPane();

        jLabelTitle.setFont(new java.awt.Font("Segoe UI", 1, 18));
        jLabelTitle.setText("Dashboard");
        jLabelTitle.setBorder(new EmptyBorder(16, 16, 8, 16));

        setLayout(new java.awt.BorderLayout());
        add(jLabelTitle, java.awt.BorderLayout.NORTH);
        add(jScrollPane1, java.awt.BorderLayout.CENTER);
    }

    private javax.swing.JLabel jLabelTitle;
    private javax.swing.JScrollPane jScrollPane1;
}

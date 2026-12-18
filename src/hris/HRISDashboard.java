package hris;

import hris.auth.AuthSession;
import hris.model.Attendance;
import hris.model.Staff;
import hris.store.ApprovalRequestStore;
import hris.store.AttendanceCorrectionStore;
import hris.store.AttendanceStore;
import hris.store.DBConnection;
import hris.store.LeaveStore;
import hris.store.OvertimeStore;
import hris.store.ReportsStore;
import hris.store.StaffStore;
import hris.ui.*;
import hris.ui.components.AvatarCircle;
import hris.ui.components.Icons;
import hris.ui.components.ToastNotification;
import hris.ui.components.UiButtons;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/**
 * Main application shell for DeskHR (Swiss Daylight layout).
 * Features a grouped white sidebar with pending approval badge, a unified top
 * utility bar with live clock & Clock In/Out controls, and a CardLayout workspace.
 */
public class HRISDashboard extends JFrame {

    private static final DateTimeFormatter HEADER_DATE_FMT = DateTimeFormatter.ofPattern("EEEE, dd MMM yyyy");
    private static final DateTimeFormatter CLOCK_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final StaffStore staffStore;
    private final AttendanceStore attendanceStore;
    private final AttendanceCorrectionStore correctionStore;
    private final ApprovalRequestStore approvalRequestStore;
    private final LeaveStore leaveStore;
    private final OvertimeStore overtimeStore;
    private final ReportsStore reportsStore;
    private final Staff currentUser;

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentPanel = new JPanel(cardLayout);
    private final JPanel navListPanel = new JPanel();
    private final Map<String, SidebarNavItem> navItems = new LinkedHashMap<>();
    private final Map<String, String> moduleSubtitles = new LinkedHashMap<>();

    private SidebarNavItem activeNavItem;
    private SidebarNavItem approvalsNavItem;
    private DashboardPanel dashboardPanel;

    private JLabel headerTitleLabel;
    private JLabel headerSubtitleLabel;
    private JLabel clockLabel;
    private JButton clockInBtn;
    private JButton clockOutBtn;
    private Timer clockTimer;
    private String currentModule = "Dashboard";

    public HRISDashboard(Staff currentUser) {
        this(currentUser, createDefaultStores());
    }

    private static Object[] createDefaultStores() {
        StaffStore staffStore = new StaffStore();
        AttendanceStore attendanceStore = new AttendanceStore();
        AttendanceCorrectionStore correctionStore = new AttendanceCorrectionStore();
        LeaveStore leaveStore = new LeaveStore();
        OvertimeStore overtimeStore = new OvertimeStore();
        ApprovalRequestStore approvalRequestStore = new ApprovalRequestStore(attendanceStore, leaveStore, overtimeStore);
        ReportsStore reportsStore = new ReportsStore();
        return new Object[]{staffStore, attendanceStore, correctionStore, leaveStore, overtimeStore, approvalRequestStore, reportsStore};
    }

    private HRISDashboard(Staff currentUser, Object[] stores) {
        this(currentUser,
                (StaffStore) stores[0],
                (AttendanceStore) stores[1],
                (AttendanceCorrectionStore) stores[2],
                (LeaveStore) stores[3],
                (OvertimeStore) stores[4],
                (ApprovalRequestStore) stores[5],
                (ReportsStore) stores[6]);
    }

    public HRISDashboard(Staff currentUser,
                         StaffStore staffStore,
                         AttendanceStore attendanceStore,
                         AttendanceCorrectionStore correctionStore,
                         LeaveStore leaveStore,
                         OvertimeStore overtimeStore,
                         ApprovalRequestStore approvalRequestStore,
                         ReportsStore reportsStore) {
        AppTheme.install();
        this.currentUser = currentUser;
        this.staffStore = staffStore;
        this.attendanceStore = attendanceStore;
        this.correctionStore = correctionStore;
        this.leaveStore = leaveStore;
        this.overtimeStore = overtimeStore;
        this.approvalRequestStore = approvalRequestStore;
        this.reportsStore = reportsStore;

        buildShell();
        addAllModules();
        startClock();
        refreshClockButtons();
        refreshApprovalBadge();
        navigateTo("Dashboard");
    }

    private void buildShell() {
        String title = "DeskHR — PT. Trimitra Prawara Goldland, Tbk";
        if (!DBConnection.isProd()) {
            title += " [DEV]";
        }
        setTitle(title);
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setSize(1344, 756);
        setMinimumSize(new Dimension(1060, 680));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(AppTheme.CANVAS);

        root.add(buildSidebar(), BorderLayout.WEST);

        JPanel rightWorkspace = new JPanel(new BorderLayout());
        rightWorkspace.setBackground(AppTheme.CANVAS);
        rightWorkspace.add(buildTopHeader(), BorderLayout.NORTH);

        contentPanel.setBackground(AppTheme.CANVAS);
        rightWorkspace.add(contentPanel, BorderLayout.CENTER);

        root.add(rightWorkspace, BorderLayout.CENTER);
        setContentPane(root);
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setPreferredSize(new Dimension(236, 0));
        sidebar.setBackground(AppTheme.SURFACE);
        sidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, AppTheme.BORDER));

        // Brand Header (aligned with top bar height)
        JPanel brandPanel = new JPanel(new BorderLayout(10, 0));
        brandPanel.setBackground(AppTheme.SURFACE);
        brandPanel.setPreferredSize(new Dimension(236, 68));
        brandPanel.setBorder(new EmptyBorder(14, 16, 14, 14));

        JLabel brandIcon = new JLabel(Icons.brand(30));
        JPanel brandText = new JPanel();
        brandText.setLayout(new BoxLayout(brandText, BoxLayout.Y_AXIS));
        brandText.setOpaque(false);

        JLabel brandTitle = new JLabel("DeskHR");
        brandTitle.setFont(AppTheme.sansBold(17f));
        brandTitle.setForeground(AppTheme.TEXT_PRIMARY);
        JLabel brandCompany = new JLabel("Trimitra Prawara Goldland");
        brandCompany.setFont(AppTheme.sans(11f));
        brandCompany.setForeground(AppTheme.TEXT_MUTED);
        brandText.add(brandTitle);
        brandText.add(brandCompany);

        brandPanel.add(brandIcon, BorderLayout.WEST);
        brandPanel.add(brandText, BorderLayout.CENTER);
        sidebar.add(brandPanel, BorderLayout.NORTH);

        // Navigation List
        navListPanel.setLayout(new BoxLayout(navListPanel, BoxLayout.Y_AXIS));
        navListPanel.setBackground(AppTheme.SURFACE);
        navListPanel.setBorder(new EmptyBorder(6, 0, 12, 0));

        JScrollPane navScroll = new JScrollPane(navListPanel);
        navScroll.setBorder(BorderFactory.createEmptyBorder());
        navScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        navScroll.getViewport().setBackground(AppTheme.SURFACE);
        navScroll.getVerticalScrollBar().setUnitIncrement(12);
        sidebar.add(navScroll, BorderLayout.CENTER);

        // User Footer Card
        JPanel footer = new JPanel(new BorderLayout(10, 0));
        footer.setBackground(AppTheme.SURFACE);
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, AppTheme.BORDER),
                new EmptyBorder(14, 16, 14, 14)));

        String fullName = currentUser.getFullName() != null ? currentUser.getFullName() : "User";
        String role = "Admin".equals(currentUser.getRole()) ? "HR Admin" : (currentUser.getRole() != null ? currentUser.getRole() : "Staff");

        AvatarCircle avatar = new AvatarCircle(fullName, 36);
        footer.add(avatar, BorderLayout.WEST);

        JPanel userMeta = new JPanel();
        userMeta.setLayout(new BoxLayout(userMeta, BoxLayout.Y_AXIS));
        userMeta.setOpaque(false);

        JLabel nameLbl = new JLabel(fullName);
        nameLbl.setFont(AppTheme.FONT_BODY_BOLD);
        nameLbl.setForeground(AppTheme.TEXT_PRIMARY);
        JLabel roleLbl = new JLabel(role);
        roleLbl.setFont(AppTheme.FONT_SMALL);
        roleLbl.setForeground(AppTheme.TEXT_MUTED);
        userMeta.add(nameLbl);
        userMeta.add(roleLbl);
        footer.add(userMeta, BorderLayout.CENTER);

        JButton logoutBtn = UiButtons.iconButton(Icons.get("logout", 16, AppTheme.TEXT_SECONDARY), "Sign out");
        logoutBtn.setPreferredSize(new Dimension(34, 34));
        logoutBtn.addActionListener(e -> handleLogout());
        footer.add(logoutBtn, BorderLayout.EAST);

        sidebar.add(footer, BorderLayout.SOUTH);
        return sidebar;
    }

    private JPanel buildTopHeader() {
        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setBackground(AppTheme.SURFACE);
        header.setPreferredSize(new Dimension(0, 68));
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, AppTheme.BORDER),
                new EmptyBorder(12, 24, 12, 24)));

        // Left: Page title & subtitle
        JPanel titleStack = new JPanel();
        titleStack.setLayout(new BoxLayout(titleStack, BoxLayout.Y_AXIS));
        titleStack.setOpaque(false);

        headerTitleLabel = new JLabel("Dashboard");
        headerTitleLabel.setFont(AppTheme.FONT_PAGE_TITLE);
        headerTitleLabel.setForeground(AppTheme.TEXT_PRIMARY);
        headerTitleLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));

        headerSubtitleLabel = new JLabel(LocalDateTime.now().format(HEADER_DATE_FMT));
        headerSubtitleLabel.setFont(AppTheme.FONT_SMALL);
        headerSubtitleLabel.setForeground(AppTheme.TEXT_SECONDARY);
        headerSubtitleLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));

        titleStack.add(headerTitleLabel);
        titleStack.add(Box.createVerticalStrut(2));
        titleStack.add(headerSubtitleLabel);
        header.add(titleStack, BorderLayout.CENTER);

        // Right: Live monospace clock + Clock In / Clock Out buttons
        JPanel utilityCluster = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4));
        utilityCluster.setOpaque(false);

        clockLabel = new JLabel("00:00:00");
        clockLabel.setFont(AppTheme.FONT_MONO_CLOCK);
        clockLabel.setForeground(AppTheme.TEXT_PRIMARY);
        clockLabel.setBorder(new EmptyBorder(0, 0, 0, 6));
        utilityCluster.add(clockLabel);

        clockInBtn = UiButtons.primary("Clock In", Icons.get("clock-in", 15, Color.WHITE));
        clockInBtn.setPreferredSize(new Dimension(118, 36));
        clockInBtn.addActionListener(e -> handleClockIn());
        utilityCluster.add(clockInBtn);

        clockOutBtn = UiButtons.secondary("Clock Out", Icons.get("clock-out", 15, AppTheme.TEXT_SECONDARY));
        clockOutBtn.setPreferredSize(new Dimension(128, 36));
        clockOutBtn.addActionListener(e -> handleClockOut());
        utilityCluster.add(clockOutBtn);

        header.add(utilityCluster, BorderLayout.EAST);
        return header;
    }

    private void addAllModules() {
        boolean isAdmin = "Admin".equals(currentUser.getRole());

        // WORKSPACE
        addSectionLabel("WORKSPACE");
        dashboardPanel = new DashboardPanel(
                staffStore, attendanceStore, leaveStore, overtimeStore,
                approvalRequestStore, currentUser, () -> navigateTo("Approvals"));
        addModule("Dashboard", "dashboard", null, dashboardPanel);
        addModule("Profile", "profile", "Personal information and account security", new ProfilePanel(staffStore));

        // TIME & REQUESTS
        addSectionLabel("TIME & REQUESTS");
        addModule("Attendance", "attendance", "Daily attendance records and correction requests",
                new AttendancePanel(attendanceStore, correctionStore, currentUser));
        addModule("Leave", "leave", "Leave requests, balances, and annual entitlements",
                new LeavePanel(leaveStore, currentUser));
        addModule("Overtime", "overtime", "Submit and track overtime hours",
                new OvertimePanel(overtimeStore, currentUser));
        approvalsNavItem = addModule("Approvals", "approvals", "Review pending attendance, leave, and overtime requests",
                new ApprovalPanel(approvalRequestStore, attendanceStore, leaveStore, overtimeStore, currentUser, this::refreshApprovalBadge));

        // ADMINISTRATION (Admin only)
        if (isAdmin) {
            addSectionLabel("ADMINISTRATION");
            addModule("Staff Directory", "staff", "Manage employee records, roles, and access",
                    new StaffPanel(staffStore));
            addModule("Reports", "reports", "Generate operational reports and export to CSV or PDF",
                    new ReportsPanel(reportsStore, staffStore));
            addModule("Settings", "settings", "Configure master data categories and office hours",
                    new SettingsPanel());
        }
    }

    private void addSectionLabel(String title) {
        if (navListPanel.getComponentCount() > 0) {
            navListPanel.add(Box.createVerticalStrut(14));
        }
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));
        wrap.setBorder(new EmptyBorder(4, 20, 4, 16));
        JLabel lbl = new JLabel(title);
        lbl.setFont(AppTheme.FONT_CAPTION);
        lbl.setForeground(AppTheme.TEXT_MUTED);
        wrap.add(lbl, BorderLayout.WEST);
        navListPanel.add(wrap);
    }

    private SidebarNavItem addModule(String name, String iconName, String subtitle, JPanel panel) {
        SidebarNavItem item = new SidebarNavItem(name, iconName);
        item.addActionListener(() -> navigateTo(name));
        navItems.put(name, item);
        moduleSubtitles.put(name, subtitle);
        contentPanel.add(panel, name);
        navListPanel.add(item);
        navListPanel.add(Box.createVerticalStrut(2));
        return item;
    }

    public void navigateTo(String name) {
        SidebarNavItem target = navItems.get(name);
        if (target == null) return;
        currentModule = name;
        if (activeNavItem != null) {
            activeNavItem.setActive(false);
        }
        target.setActive(true);
        activeNavItem = target;

        headerTitleLabel.setText(name);
        String sub = moduleSubtitles.get(name);
        if (sub == null) {
            headerSubtitleLabel.setText(LocalDateTime.now().format(HEADER_DATE_FMT));
        } else {
            headerSubtitleLabel.setText(sub);
        }

        cardLayout.show(contentPanel, name);
        refreshApprovalBadge();
    }

    private void startClock() {
        updateDateTime();
        clockTimer = new Timer(1000, e -> updateDateTime());
        clockTimer.start();
    }

    private void updateDateTime() {
        LocalDateTime now = LocalDateTime.now();
        clockLabel.setText(now.format(CLOCK_FMT));
        if ("Dashboard".equals(currentModule)) {
            headerSubtitleLabel.setText(now.format(HEADER_DATE_FMT));
        }
    }

    private void refreshClockButtons() {
        try {
            Attendance today = attendanceStore.getTodayRecord(currentUser.getNip());
            if (today == null || today.getClockIn() == null || today.getClockIn().isEmpty()) {
                clockInBtn.setEnabled(true);
                clockOutBtn.setEnabled(false);
            } else if (today.getClockOut() == null || today.getClockOut().isEmpty()) {
                clockInBtn.setEnabled(false);
                clockOutBtn.setEnabled(true);
            } else {
                clockInBtn.setEnabled(false);
                clockOutBtn.setEnabled(false);
            }
        } catch (Exception ex) {
            clockInBtn.setEnabled(true);
            clockOutBtn.setEnabled(false);
        }
    }

    public void refreshApprovalBadge() {
        if (approvalsNavItem == null) return;
        try {
            int pending = approvalRequestStore.countPendingForUser(currentUser);
            approvalsNavItem.setBadgeCount(pending);
        } catch (Exception ignored) {
            approvalsNavItem.setBadgeCount(0);
        }
    }

    private void handleClockIn() {
        try {
            attendanceStore.clockIn(currentUser.getNip());
            refreshClockButtons();
            if (dashboardPanel != null) dashboardPanel.refreshDashboard();
            ToastNotification.success(this, "Clocked in successfully at " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm")));
        } catch (IllegalStateException ex) {
            ToastNotification.warning(this, ex.getMessage());
        } catch (Exception ex) {
            ToastNotification.error(this, "Clock in failed: " + ex.getMessage());
        }
    }

    private void handleClockOut() {
        try {
            attendanceStore.clockOut(currentUser.getNip());
            refreshClockButtons();
            if (dashboardPanel != null) dashboardPanel.refreshDashboard();
            ToastNotification.success(this, "Clocked out successfully at " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm")));
        } catch (IllegalStateException ex) {
            ToastNotification.warning(this, ex.getMessage());
        } catch (Exception ex) {
            ToastNotification.error(this, "Clock out failed: " + ex.getMessage());
        }
    }

    private void handleLogout() {
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Are you sure you want to sign out of DeskHR?",
                "Sign Out",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE);
        if (confirm == JOptionPane.YES_OPTION) {
            if (clockTimer != null) clockTimer.stop();
            AuthSession.getInstance().logout();
            dispose();
            new LoginFrame().setVisible(true);
        }
    }

    @Override
    public void dispose() {
        if (clockTimer != null) {
            clockTimer.stop();
        }
        super.dispose();
    }

    /**
     * Sidebar navigation row matching Swiss Daylight:
     * 3px left cobalt indicator bar, #EFF6FF active pill, crisp 16px SVG icon, optional count badge.
     */
    private static final class SidebarNavItem extends JPanel {
        private final String iconName;
        private final JLabel iconLabel;
        private final JLabel textLabel;
        private final JLabel badgeLabel;
        private boolean active = false;
        private boolean hovered = false;
        private Runnable action;

        SidebarNavItem(String title, String iconName) {
            this.iconName = iconName;
            setLayout(new BorderLayout(10, 0));
            setOpaque(false);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
            setPreferredSize(new Dimension(236, 38));
            setBorder(new EmptyBorder(0, 20, 0, 16));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            iconLabel = new JLabel(Icons.nav(iconName, false));
            textLabel = new JLabel(title);
            textLabel.setFont(AppTheme.FONT_BODY);
            textLabel.setForeground(AppTheme.TEXT_SECONDARY);

            badgeLabel = new JLabel();
            badgeLabel.setFont(AppTheme.FONT_CAPTION);
            badgeLabel.setForeground(AppTheme.DANGER_TEXT);
            badgeLabel.setHorizontalAlignment(SwingConstants.CENTER);
            badgeLabel.setBorder(new EmptyBorder(2, 7, 2, 7));
            badgeLabel.setVisible(false);

            JPanel left = new JPanel(new BorderLayout(10, 0));
            left.setOpaque(false);
            left.add(iconLabel, BorderLayout.WEST);
            left.add(textLabel, BorderLayout.CENTER);

            JPanel badgeWrap = new JPanel(new GridBagLayout());
            badgeWrap.setOpaque(false);
            badgeWrap.add(badgeLabel);

            add(left, BorderLayout.CENTER);
            add(badgeWrap, BorderLayout.EAST);

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (action != null) action.run();
                }
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }
                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    repaint();
                }
            });
        }

        void addActionListener(Runnable action) {
            this.action = action;
        }

        void setActive(boolean active) {
            this.active = active;
            iconLabel.setIcon(Icons.nav(iconName, active));
            textLabel.setFont(active ? AppTheme.FONT_BODY_BOLD : AppTheme.FONT_BODY);
            textLabel.setForeground(active ? AppTheme.ACCENT : AppTheme.TEXT_SECONDARY);
            repaint();
        }

        void setBadgeCount(int count) {
            if (count > 0) {
                badgeLabel.setText(String.valueOf(count));
                badgeLabel.setVisible(true);
            } else {
                badgeLabel.setVisible(false);
            }
            revalidate();
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            if (active) {
                g2.setColor(AppTheme.ACCENT_SOFT);
                g2.fillRoundRect(10, 1, getWidth() - 20, getHeight() - 2, 8, 8);
                g2.setColor(AppTheme.ACCENT);
                g2.fillRoundRect(0, 6, 3, getHeight() - 12, 3, 3);
            } else if (hovered) {
                g2.setColor(AppTheme.SURFACE_SUBTLE);
                g2.fillRoundRect(10, 1, getWidth() - 20, getHeight() - 2, 8, 8);
            }

            if (badgeLabel.isVisible()) {
                Rectangle b = SwingUtilities.convertRectangle(badgeLabel.getParent(), badgeLabel.getBounds(), this);
                g2.setColor(AppTheme.DANGER_SOFT);
                g2.fillRoundRect(b.x, b.y, b.width, b.height, b.height, b.height);
            }

            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static void main(String[] args) {
        AppTheme.install();
        EventQueue.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}

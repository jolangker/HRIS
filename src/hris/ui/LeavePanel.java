package hris.ui;

import hris.model.LeaveBalance;
import hris.model.LeaveRequest;
import hris.model.MasterData;
import hris.model.Staff;
import hris.store.LeaveStore;
import hris.store.StaffStore;
import hris.ui.components.*;
import java.awt.*;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

/**
 * Swiss Daylight Leave Management module.
 * Replaces legacy SwingX JXDatePicker with FlatLaf-native DatePickerField.
 */
public class LeavePanel extends JPanel {

    private final LeaveStore leaveStore;
    private final Staff currentUser;
    private final boolean isAdmin;

    private JTabbedPane tabbedPane;

    private JTable myRequestsTable;
    private DefaultTableModel myRequestsModel;
    private JComboBox<String> myStatusFilter;

    private JTable balanceTable;
    private DefaultTableModel balanceModel;
    private JComboBox<Integer> balanceYearCombo;

    private JTable allRequestsTable;
    private DefaultTableModel allRequestsModel;
    private JComboBox<String> allStatusFilter;

    private JComboBox<Integer> manageYearCombo;
    private JComboBox<String> manageEmployeeCombo;
    private JComboBox<String> manageLeaveTypeCombo;
    private JTextField manageEntitlementField;
    private InlineBanner manageBanner;

    private static final String[] STATUS_OPTIONS = {"All", "Pending", "Approved", "Rejected"};
    private static final String[] MY_REQUESTS_COLUMNS = {
            "Leave Type", "Start Date", "End Date", "Days", "Reason",
            "Status", "Requested At", "Reviewed By", "Reviewed At"
    };
    private static final String[] BALANCE_COLUMNS = {
            "Leave Type", "Entitlement", "Used", "Pending", "Remaining"
    };
    private static final String[] ALL_REQUESTS_COLUMNS = {
            "NIP", "Employee Name", "Leave Type", "Start Date", "End Date",
            "Days", "Reason", "Status", "Requested At", "Reviewed By", "Reviewed At"
    };

    public LeavePanel(LeaveStore leaveStore, Staff currentUser) {
        this.leaveStore = leaveStore;
        this.currentUser = currentUser;
        this.isAdmin = "Admin".equals(currentUser.getRole());
        buildUi();
        refreshCurrentTab();
    }

    private void buildUi() {
        setLayout(new BorderLayout());
        setBackground(AppTheme.CANVAS);
        setBorder(new EmptyBorder(16, 24, 24, 24));

        tabbedPane = new JTabbedPane();
        AppStyles.styleTabbedPane(tabbedPane);
        tabbedPane.setBackground(AppTheme.CANVAS);

        tabbedPane.addTab("My Requests", createMyRequestsPanel());
        tabbedPane.addTab("Balances", createBalancesPanel());
        if (isAdmin) {
            tabbedPane.addTab("All Requests", createAllRequestsPanel());
            tabbedPane.addTab("Manage Balances", createManageBalancesPanel());
        }

        tabbedPane.addChangeListener(e -> refreshCurrentTab());
        add(tabbedPane, BorderLayout.CENTER);
    }

    private void refreshCurrentTab() {
        int idx = tabbedPane.getSelectedIndex();
        if (idx < 0) return;
        String title = tabbedPane.getTitleAt(idx);
        try {
            if ("My Requests".equals(title)) {
                loadMyRequests();
            } else if ("Balances".equals(title)) {
                loadBalances();
            } else if ("All Requests".equals(title)) {
                loadAllRequests();
            } else if ("Manage Balances".equals(title)) {
                refreshEmployeeCombo();
            }
        } catch (Exception ignored) {}
    }

    private JPanel createMyRequestsPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 14));
        panel.setBackground(AppTheme.CANVAS);
        panel.setBorder(new EmptyBorder(16, 0, 0, 0));

        JPanel toolbar = new JPanel(new BorderLayout(12, 0));
        toolbar.setOpaque(false);

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);
        left.add(filterLabel("Status:"));
        myStatusFilter = new JComboBox<>(STATUS_OPTIONS);
        AppStyles.styleComboBox(myStatusFilter);
        myStatusFilter.setPreferredSize(new Dimension(130, 34));
        myStatusFilter.addActionListener(e -> loadMyRequests());
        left.add(myStatusFilter);

        JButton refreshBtn = UiButtons.iconButton(Icons.get("refresh", 14, AppTheme.TEXT_SECONDARY), "Refresh");
        refreshBtn.addActionListener(e -> loadMyRequests());
        left.add(refreshBtn);
        toolbar.add(left, BorderLayout.WEST);

        JButton newBtn = UiButtons.primary("New Leave Request", Icons.get("plus", 15, Color.WHITE));
        newBtn.addActionListener(e -> showNewLeaveDialog());
        toolbar.add(newBtn, BorderLayout.EAST);

        panel.add(toolbar, BorderLayout.NORTH);

        myRequestsModel = readOnlyModel(MY_REQUESTS_COLUMNS);
        myRequestsTable = new JTable(myRequestsModel);
        ModernTable.apply(myRequestsTable);
        myRequestsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        myRequestsTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);

        int[] widths = {120, 105, 105, 65, 220, 105, 145, 130, 145};
        for (int i = 0; i < widths.length; i++) {
            myRequestsTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        ModernTable.setMonoColumn(myRequestsTable, 1);
        ModernTable.setMonoColumn(myRequestsTable, 2);
        ModernTable.setMonoColumn(myRequestsTable, 3);
        ModernTable.setStatusColumn(myRequestsTable, 5);
        ModernTable.setMonoColumn(myRequestsTable, 6);
        ModernTable.setMonoColumn(myRequestsTable, 8);

        CardPanel card = new CardPanel(new BorderLayout());
        card.add(ModernTable.wrapInScrollPane(myRequestsTable), BorderLayout.CENTER);
        panel.add(card, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createBalancesPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 14));
        panel.setBackground(AppTheme.CANVAS);
        panel.setBorder(new EmptyBorder(16, 0, 0, 0));

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        toolbar.setOpaque(false);
        toolbar.add(filterLabel("Year:"));
        int currentYear = LocalDate.now().getYear();
        balanceYearCombo = new JComboBox<>(new Integer[]{currentYear - 1, currentYear, currentYear + 1});
        balanceYearCombo.setSelectedItem(currentYear);
        AppStyles.styleComboBox(balanceYearCombo);
        balanceYearCombo.setPreferredSize(new Dimension(110, 34));
        balanceYearCombo.addActionListener(e -> loadBalances());
        toolbar.add(balanceYearCombo);

        JButton refreshBtn = UiButtons.iconButton(Icons.get("refresh", 14, AppTheme.TEXT_SECONDARY), "Refresh");
        refreshBtn.addActionListener(e -> loadBalances());
        toolbar.add(refreshBtn);
        panel.add(toolbar, BorderLayout.NORTH);

        balanceModel = readOnlyModel(BALANCE_COLUMNS);
        balanceTable = new JTable(balanceModel);
        ModernTable.apply(balanceTable);
        balanceTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        ModernTable.setMonoColumn(balanceTable, 1);
        ModernTable.setMonoColumn(balanceTable, 2);
        ModernTable.setMonoColumn(balanceTable, 3);
        ModernTable.setMonoColumn(balanceTable, 4);

        CardPanel card = new CardPanel(new BorderLayout());
        card.add(ModernTable.wrapInScrollPane(balanceTable), BorderLayout.CENTER);
        panel.add(card, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createAllRequestsPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 14));
        panel.setBackground(AppTheme.CANVAS);
        panel.setBorder(new EmptyBorder(16, 0, 0, 0));

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        toolbar.setOpaque(false);
        toolbar.add(filterLabel("Status:"));
        allStatusFilter = new JComboBox<>(STATUS_OPTIONS);
        AppStyles.styleComboBox(allStatusFilter);
        allStatusFilter.setPreferredSize(new Dimension(130, 34));
        allStatusFilter.addActionListener(e -> loadAllRequests());
        toolbar.add(allStatusFilter);

        JButton refreshBtn = UiButtons.iconButton(Icons.get("refresh", 14, AppTheme.TEXT_SECONDARY), "Refresh");
        refreshBtn.addActionListener(e -> loadAllRequests());
        toolbar.add(refreshBtn);
        panel.add(toolbar, BorderLayout.NORTH);

        allRequestsModel = readOnlyModel(ALL_REQUESTS_COLUMNS);
        allRequestsTable = new JTable(allRequestsModel);
        ModernTable.apply(allRequestsTable);
        allRequestsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        allRequestsTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);

        int[] widths = {95, 150, 115, 105, 105, 65, 220, 105, 145, 130, 145};
        for (int i = 0; i < widths.length; i++) {
            allRequestsTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        ModernTable.setMonoColumn(allRequestsTable, 0);
        ModernTable.setMonoColumn(allRequestsTable, 3);
        ModernTable.setMonoColumn(allRequestsTable, 4);
        ModernTable.setMonoColumn(allRequestsTable, 5);
        ModernTable.setStatusColumn(allRequestsTable, 7);
        ModernTable.setMonoColumn(allRequestsTable, 8);
        ModernTable.setMonoColumn(allRequestsTable, 10);

        CardPanel card = new CardPanel(new BorderLayout());
        card.add(ModernTable.wrapInScrollPane(allRequestsTable), BorderLayout.CENTER);
        panel.add(card, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createManageBalancesPanel() {
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setBackground(AppTheme.CANVAS);
        wrap.setBorder(new EmptyBorder(16, 0, 0, 0));

        CardPanel card = new CardPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.withPadding(24, 24, 24, 24);
        card.setMaximumSize(new Dimension(540, 420));

        JLabel title = new JLabel("Update Annual Leave Entitlement");
        title.setFont(AppTheme.FONT_SECTION);
        title.setForeground(AppTheme.TEXT_PRIMARY);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(title);

        JLabel sub = new JLabel("Adjust leave allowance days for an employee in a selected calendar year.");
        sub.setFont(AppTheme.FONT_SMALL);
        sub.setForeground(AppTheme.TEXT_SECONDARY);
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(Box.createVerticalStrut(4));
        card.add(sub);

        manageBanner = new InlineBanner();
        manageBanner.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(Box.createVerticalStrut(12));
        card.add(manageBanner);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        form.setAlignmentX(Component.LEFT_ALIGNMENT);
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(6, 0, 6, 12);

        int currentYear = LocalDate.now().getYear();
        manageYearCombo = new JComboBox<>(new Integer[]{currentYear - 1, currentYear, currentYear + 1});
        manageYearCombo.setSelectedItem(currentYear);
        AppStyles.styleComboBox(manageYearCombo);

        manageEmployeeCombo = new JComboBox<>();
        AppStyles.styleComboBox(manageEmployeeCombo);

        manageLeaveTypeCombo = new JComboBox<>(new String[]{"Annual"});
        AppStyles.styleComboBox(manageLeaveTypeCombo);

        manageEntitlementField = new JTextField(10);
        AppStyles.styleTextField(manageEntitlementField);

        int r = 0;
        g.gridx = 0; g.gridy = r; g.weightx = 0.35; form.add(fieldLabel("Year"), g);
        g.gridx = 1; g.weightx = 0.65; form.add(manageYearCombo, g);
        r++;
        g.gridx = 0; g.gridy = r; g.weightx = 0.35; form.add(fieldLabel("Employee"), g);
        g.gridx = 1; g.weightx = 0.65; form.add(manageEmployeeCombo, g);
        r++;
        g.gridx = 0; g.gridy = r; g.weightx = 0.35; form.add(fieldLabel("Leave Type"), g);
        g.gridx = 1; g.weightx = 0.65; form.add(manageLeaveTypeCombo, g);
        r++;
        g.gridx = 0; g.gridy = r; g.weightx = 0.35; form.add(fieldLabel("Entitlement Days"), g);
        g.gridx = 1; g.weightx = 0.65; form.add(manageEntitlementField, g);

        card.add(Box.createVerticalStrut(8));
        card.add(form);
        card.add(Box.createVerticalStrut(16));

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btnRow.setOpaque(false);
        btnRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        JButton saveBtn = UiButtons.primary("Save Entitlement");
        saveBtn.addActionListener(e -> saveEntitlement());
        JButton refreshBtn = UiButtons.secondary("Refresh Employees", Icons.get("refresh", 14, AppTheme.TEXT_SECONDARY));
        refreshBtn.addActionListener(e -> refreshEmployeeCombo());
        btnRow.add(saveBtn);
        btnRow.add(refreshBtn);
        card.add(btnRow);

        JPanel topAlign = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        topAlign.setOpaque(false);
        topAlign.add(card);
        wrap.add(topAlign, BorderLayout.NORTH);
        return wrap;
    }

    private void showNewLeaveDialog() {
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "New Leave Request", true);
        dialog.setSize(480, 460);
        dialog.setLocationRelativeTo(this);

        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(AppTheme.SURFACE);
        root.setBorder(new EmptyBorder(20, 24, 20, 24));

        InlineBanner banner = new InlineBanner();
        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.setOpaque(false);
        JLabel hdr = new JLabel("Submit Leave Request");
        hdr.setFont(AppTheme.FONT_PAGE_TITLE);
        hdr.setForeground(AppTheme.TEXT_PRIMARY);
        hdr.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(hdr);
        top.add(Box.createVerticalStrut(8));
        banner.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(banner);
        root.add(top, BorderLayout.NORTH);

        JComboBox<String> leaveTypeCombo = new JComboBox<>(MasterData.getLeaveTypes().toArray(new String[0]));
        AppStyles.styleComboBox(leaveTypeCombo);

        DatePickerField startPicker = new DatePickerField();
        DatePickerField endPicker = new DatePickerField();
        JTextField daysField = new JTextField();
        daysField.setEditable(false);
        daysField.setBackground(AppTheme.SURFACE_SUBTLE);
        AppStyles.styleTextField(daysField);

        JTextArea reasonArea = new JTextArea(4, 25);
        AppStyles.styleTextArea(reasonArea);
        JScrollPane reasonScroll = new JScrollPane(reasonArea);
        AppStyles.styleScrollPane(reasonScroll);

        Runnable calcDays = () -> {
            LocalDate s = startPicker.getLocalDate();
            LocalDate en = endPicker.getLocalDate();
            if (s != null && en != null && !en.isBefore(s)) {
                long days = ChronoUnit.DAYS.between(s, en) + 1;
                daysField.setText(days + (days == 1 ? " day" : " days"));
            } else {
                daysField.setText("");
            }
        };
        startPicker.addActionListener(e -> calcDays.run());
        endPicker.addActionListener(e -> calcDays.run());

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(AppTheme.SURFACE);
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(4, 4, 4, 4);
        g.weightx = 0.5;
        int r = 0;

        g.gridx = 0; g.gridy = r; form.add(fieldLabel("Leave Type *"), g);
        g.gridx = 1; form.add(fieldLabel("Total Duration"), g);
        r++;
        g.gridx = 0; g.gridy = r; form.add(leaveTypeCombo, g);
        g.gridx = 1; form.add(daysField, g);
        r++;
        g.gridx = 0; g.gridy = r; form.add(fieldLabel("Start Date *"), g);
        g.gridx = 1; form.add(fieldLabel("End Date *"), g);
        r++;
        g.gridx = 0; g.gridy = r; form.add(startPicker, g);
        g.gridx = 1; form.add(endPicker, g);
        r++;
        g.gridx = 0; g.gridy = r++; g.gridwidth = 2; form.add(fieldLabel("Reason *"), g);
        g.gridy = r; g.fill = GridBagConstraints.BOTH; g.weighty = 1.0; form.add(reasonScroll, g);

        root.add(form, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        footer.setOpaque(false);
        JButton cancelBtn = UiButtons.secondary("Cancel");
        cancelBtn.addActionListener(e -> dialog.dispose());
        JButton submitBtn = UiButtons.primary("Submit Request");
        submitBtn.addActionListener(e -> {
            String leaveType = (String) leaveTypeCombo.getSelectedItem();
            LocalDate start = startPicker.getLocalDate();
            LocalDate end = endPicker.getLocalDate();
            String reason = reasonArea.getText().trim();

            if (leaveType == null || leaveType.trim().isEmpty()) { banner.showError("Leave type is required."); return; }
            if (start == null) { banner.showError("Valid start date (yyyy-MM-dd) is required."); return; }
            if (end == null) { banner.showError("Valid end date (yyyy-MM-dd) is required."); return; }
            if (end.isBefore(start)) { banner.showError("End date must be on or after start date."); return; }
            if (reason.isEmpty()) { banner.showError("Reason is required."); return; }

            LeaveRequest req = new LeaveRequest();
            req.setNip(currentUser.getNip());
            req.setLeaveType(leaveType);
            req.setStartDate(start.format(DatePickerField.FORMATTER));
            req.setEndDate(end.format(DatePickerField.FORMATTER));
            req.setReason(reason);

            try {
                leaveStore.submit(req);
                dialog.dispose();
                loadMyRequests();
                ToastNotification.success(this, "Leave request submitted.");
            } catch (IllegalArgumentException ex) {
                banner.showError(ex.getMessage());
            } catch (Exception ex) {
                banner.showError("Error: " + ex.getMessage());
            }
        });
        footer.add(cancelBtn);
        footer.add(submitBtn);
        root.add(footer, BorderLayout.SOUTH);

        dialog.setContentPane(root);
        dialog.getRootPane().setDefaultButton(submitBtn);
        dialog.setVisible(true);
    }

    private void refreshEmployeeCombo() {
        if (manageEmployeeCombo == null) return;
        manageEmployeeCombo.removeAllItems();
        try {
            for (Staff s : new StaffStore().getAll()) {
                manageEmployeeCombo.addItem(s.getNip() + " - " + s.getFullName());
            }
        } catch (Exception ignored) {}
    }

    private void loadMyRequests() {
        myRequestsModel.setRowCount(0);
        String status = (String) myStatusFilter.getSelectedItem();
        if ("All".equals(status)) status = null;
        for (LeaveRequest r : leaveStore.getByNip(currentUser.getNip(), status)) {
            myRequestsModel.addRow(new Object[]{
                    r.getLeaveType(), r.getStartDate(), r.getEndDate(), (int) r.getTotalDays(),
                    r.getReason(), r.getStatus(), r.getRequestedAt(),
                    r.getReviewedByName() != null ? r.getReviewedByName() : nonEmpty(r.getReviewedBy()),
                    nonEmpty(r.getReviewedAt())
            });
        }
    }

    private void loadBalances() {
        balanceModel.setRowCount(0);
        Integer year = (Integer) balanceYearCombo.getSelectedItem();
        if (year == null) return;
        for (LeaveBalance b : leaveStore.getBalancesForNip(currentUser.getNip(), year)) {
            balanceModel.addRow(new Object[]{
                    b.getLeaveType(), b.getEntitlementDays(), b.getUsedDays(),
                    b.getPendingDays(), b.getRemainingDays()
            });
        }
    }

    private void loadAllRequests() {
        allRequestsModel.setRowCount(0);
        String status = (String) allStatusFilter.getSelectedItem();
        if ("All".equals(status)) status = null;
        for (LeaveRequest r : leaveStore.getAll(status)) {
            allRequestsModel.addRow(new Object[]{
                    r.getNip(), r.getFullName(), r.getLeaveType(), r.getStartDate(), r.getEndDate(),
                    (int) r.getTotalDays(), r.getReason(), r.getStatus(), r.getRequestedAt(),
                    r.getReviewedByName() != null ? r.getReviewedByName() : nonEmpty(r.getReviewedBy()),
                    nonEmpty(r.getReviewedAt())
            });
        }
    }

    private void saveEntitlement() {
        manageBanner.clear();
        String selected = (String) manageEmployeeCombo.getSelectedItem();
        if (selected == null) { manageBanner.showError("Please select an employee."); return; }
        String nip = selected.split(" - ")[0];
        Integer year = (Integer) manageYearCombo.getSelectedItem();
        String leaveType = (String) manageLeaveTypeCombo.getSelectedItem();
        String entitlementStr = manageEntitlementField.getText().trim();
        if (entitlementStr.isEmpty()) { manageBanner.showError("Entitlement days is required."); return; }
        try {
            double entitlement = Double.parseDouble(entitlementStr);
            leaveStore.setEntitlement(nip, leaveType, year, entitlement);
            manageEntitlementField.setText("");
            ToastNotification.success(this, "Leave entitlement updated for " + nip + ".");
        } catch (NumberFormatException ex) {
            manageBanner.showError("Enter a valid numeric value for entitlement days.");
        } catch (Exception ex) {
            manageBanner.showError("Error: " + ex.getMessage());
        }
    }

    private static DefaultTableModel readOnlyModel(String[] cols) {
        return new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int row, int col) { return false; }
        };
    }

    private static JLabel filterLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(AppTheme.FONT_SMALL_BOLD);
        l.setForeground(AppTheme.TEXT_SECONDARY);
        return l;
    }

    private static JLabel fieldLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(AppTheme.FONT_SMALL_BOLD);
        l.setForeground(AppTheme.TEXT_PRIMARY);
        return l;
    }

    private static String nonEmpty(String s) {
        return (s == null || s.trim().isEmpty()) ? "\u2014" : s;
    }
}

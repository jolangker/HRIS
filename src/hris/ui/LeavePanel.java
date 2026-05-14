/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JPanel.java to edit this template
 */
package hris.ui;

import hris.model.LeaveBalance;
import hris.model.LeaveRequest;
import hris.model.MasterData;
import hris.model.Staff;
import hris.store.LeaveStore;

import org.jdesktop.swingx.JXDatePicker;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;

/**
 *
 * @author User
 */
public class LeavePanel extends javax.swing.JPanel {

    private final LeaveStore leaveStore;
    private final Staff currentUser;
    private final boolean isAdmin;

    private JTabbedPane tabbedPane;

    // My Requests tab
    private JTable myRequestsTable;
    private DefaultTableModel myRequestsModel;
    private JComboBox<String> myStatusFilter;

    // Balances tab
    private JTable balanceTable;
    private DefaultTableModel balanceModel;
    private JComboBox<Integer> balanceYearCombo;

    // All Requests tab (admin)
    private JTable allRequestsTable;
    private DefaultTableModel allRequestsModel;
    private JComboBox<String> allStatusFilter;

    // Manage Balances tab (admin)
    private JComboBox<Integer> manageYearCombo;
    private JComboBox<String> manageEmployeeCombo;
    private JComboBox<String> manageLeaveTypeCombo;
    private JTextField manageEntitlementField;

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

    /**
     * Creates new form LeavePanel
     */
    public LeavePanel(LeaveStore leaveStore, Staff currentUser) {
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

        tabbedPane.addTab("My Requests", createMyRequestsPanel());
        tabbedPane.addTab("Balances", createBalancesPanel());

        if (isAdmin) {
            tabbedPane.addTab("All Requests", createAllRequestsPanel());
            tabbedPane.addTab("Manage Balances", createManageBalancesPanel());
        }

        tabbedPane.addChangeListener(e -> refreshCurrentTab());
        add(tabbedPane, BorderLayout.CENTER);

        refreshCurrentTab();
    }

    private void refreshCurrentTab() {
        int idx = tabbedPane.getSelectedIndex();
        String title = tabbedPane.getTitleAt(idx);
        if ("My Requests".equals(title)) {
            loadMyRequests();
        } else if ("Balances".equals(title)) {
            loadBalances();
        } else if ("All Requests".equals(title)) {
            loadAllRequests();
        } else if ("Manage Balances".equals(title)) {
            refreshManageBalances();
        }
    }

    private JPanel createMyRequestsPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 5));
        toolbar.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));

        JButton newBtn = AppStyles.makeRoundedButton("New Leave Request", AppStyles.PRIMARY);
        newBtn.addActionListener(e -> showNewLeaveDialog());
        toolbar.add(newBtn);

        JLabel filterLabel = new JLabel("Filter:");
        filterLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        toolbar.add(filterLabel);

        myStatusFilter = new JComboBox<>(STATUS_OPTIONS);
        AppStyles.styleComboBox(myStatusFilter);
        myStatusFilter.addActionListener(e -> loadMyRequests());
        toolbar.add(myStatusFilter);

        JButton refreshBtn = AppStyles.makeRoundedButton("Refresh", AppStyles.SECONDARY);
        refreshBtn.addActionListener(e -> loadMyRequests());
        toolbar.add(refreshBtn);

        panel.add(toolbar, BorderLayout.NORTH);

        myRequestsModel = new DefaultTableModel(MY_REQUESTS_COLUMNS, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        myRequestsTable = new JTable(myRequestsModel);
        AppStyles.styleTable(myRequestsTable);
        myRequestsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        myRequestsTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        for (int i = 0; i < MY_REQUESTS_COLUMNS.length; i++) {
            myRequestsTable.getColumnModel().getColumn(i).setPreferredWidth(120);
        }
        myRequestsTable.getColumnModel().getColumn(4).setPreferredWidth(200);
        myRequestsTable.getColumnModel().getColumn(6).setPreferredWidth(130);
        myRequestsTable.getColumnModel().getColumn(8).setPreferredWidth(130);

        JScrollPane myRequestsScroll = new JScrollPane(myRequestsTable);
        AppStyles.styleScrollPane(myRequestsScroll);
        panel.add(myRequestsScroll, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createBalancesPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 5));
        toolbar.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));

        JLabel yearLabel = new JLabel("Year:");
        yearLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        toolbar.add(yearLabel);

        int currentYear = java.time.LocalDate.now().getYear();
        balanceYearCombo = new JComboBox<>(new Integer[]{currentYear - 1, currentYear, currentYear + 1});
        balanceYearCombo.setSelectedItem(currentYear);
        AppStyles.styleComboBox(balanceYearCombo);
        balanceYearCombo.addActionListener(e -> loadBalances());
        toolbar.add(balanceYearCombo);

        JButton refreshBtn = AppStyles.makeRoundedButton("Refresh", AppStyles.SECONDARY);
        refreshBtn.addActionListener(e -> loadBalances());
        toolbar.add(refreshBtn);

        panel.add(toolbar, BorderLayout.NORTH);

        balanceModel = new DefaultTableModel(BALANCE_COLUMNS, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        balanceTable = new JTable(balanceModel);
        AppStyles.styleTable(balanceTable);
        balanceTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        balanceTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        for (int i = 0; i < BALANCE_COLUMNS.length; i++) {
            balanceTable.getColumnModel().getColumn(i).setPreferredWidth(140);
        }

        JScrollPane balanceScroll = new JScrollPane(balanceTable);
        AppStyles.styleScrollPane(balanceScroll);
        panel.add(balanceScroll, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createAllRequestsPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 5));
        toolbar.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));

        JLabel filterLabel = new JLabel("Filter:");
        filterLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        toolbar.add(filterLabel);

        allStatusFilter = new JComboBox<>(STATUS_OPTIONS);
        AppStyles.styleComboBox(allStatusFilter);
        allStatusFilter.addActionListener(e -> loadAllRequests());
        toolbar.add(allStatusFilter);

        JButton refreshBtn = AppStyles.makeRoundedButton("Refresh", AppStyles.SECONDARY);
        refreshBtn.addActionListener(e -> loadAllRequests());
        toolbar.add(refreshBtn);

        panel.add(toolbar, BorderLayout.NORTH);

        allRequestsModel = new DefaultTableModel(ALL_REQUESTS_COLUMNS, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        allRequestsTable = new JTable(allRequestsModel);
        AppStyles.styleTable(allRequestsTable);
        allRequestsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        allRequestsTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        for (int i = 0; i < ALL_REQUESTS_COLUMNS.length; i++) {
            allRequestsTable.getColumnModel().getColumn(i).setPreferredWidth(120);
        }
        allRequestsTable.getColumnModel().getColumn(1).setPreferredWidth(140);
        allRequestsTable.getColumnModel().getColumn(6).setPreferredWidth(200);
        allRequestsTable.getColumnModel().getColumn(8).setPreferredWidth(130);
        allRequestsTable.getColumnModel().getColumn(10).setPreferredWidth(130);

        JScrollPane allRequestsScroll = new JScrollPane(allRequestsTable);
        AppStyles.styleScrollPane(allRequestsScroll);
        panel.add(allRequestsScroll, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createManageBalancesPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));

        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.anchor = GridBagConstraints.WEST;

        int currentYear = java.time.LocalDate.now().getYear();
        manageYearCombo = new JComboBox<>(new Integer[]{currentYear - 1, currentYear, currentYear + 1});
        manageYearCombo.setSelectedItem(currentYear);
        AppStyles.styleComboBox(manageYearCombo);

        manageEmployeeCombo = new JComboBox<>();
        refreshEmployeeCombo();
        AppStyles.styleComboBox(manageEmployeeCombo);

        manageLeaveTypeCombo = new JComboBox<>(new String[]{"Annual"});
        AppStyles.styleComboBox(manageLeaveTypeCombo);
        manageEntitlementField = new JTextField(10);
        AppStyles.styleTextField(manageEntitlementField);

        gbc.gridx = 0; gbc.gridy = 0;
        formPanel.add(new JLabel("Year:"), gbc);
        gbc.gridx = 1;
        formPanel.add(manageYearCombo, gbc);

        gbc.gridx = 0; gbc.gridy = 1;
        formPanel.add(new JLabel("Employee:"), gbc);
        gbc.gridx = 1;
        formPanel.add(manageEmployeeCombo, gbc);

        gbc.gridx = 0; gbc.gridy = 2;
        formPanel.add(new JLabel("Leave Type:"), gbc);
        gbc.gridx = 1;
        formPanel.add(manageLeaveTypeCombo, gbc);

        gbc.gridx = 0; gbc.gridy = 3;
        formPanel.add(new JLabel("Entitlement Days:"), gbc);
        gbc.gridx = 1;
        formPanel.add(manageEntitlementField, gbc);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton saveBtn = AppStyles.makeRoundedButton("Save", AppStyles.SUCCESS);
        saveBtn.addActionListener(e -> saveEntitlement());
        btnPanel.add(saveBtn);

        JButton refreshBtn = AppStyles.makeRoundedButton("Refresh", AppStyles.SECONDARY);
        refreshBtn.addActionListener(e -> refreshManageBalances());
        btnPanel.add(refreshBtn);

        gbc.gridx = 0; gbc.gridy = 4; gbc.gridwidth = 2;
        formPanel.add(btnPanel, gbc);

        panel.add(formPanel, BorderLayout.NORTH);
        return panel;
    }

    private void refreshEmployeeCombo() {
        manageEmployeeCombo.removeAllItems();
        List<Staff> staffList = new hris.store.StaffStore().getAll();
        for (Staff s : staffList) {
            manageEmployeeCombo.addItem(s.getNip() + " - " + s.getFullName());
        }
    }

    private void showNewLeaveDialog() {
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "New Leave Request", true);
        dialog.setSize(450, 450);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout(10, 10));

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JComboBox<String> leaveTypeCombo = new JComboBox<>();
        AppStyles.styleComboBox(leaveTypeCombo);
        List<String> leaveTypes = MasterData.getLeaveTypes();
        for (String t : leaveTypes) {
            leaveTypeCombo.addItem(t);
        }

        JXDatePicker startPicker = new JXDatePicker();
        startPicker.setFormats(new SimpleDateFormat("yyyy-MM-dd"));
        startPicker.setFont(new Font(AppStyles.FONT_FAMILY, Font.PLAIN, 13));
        JXDatePicker endPicker = new JXDatePicker();
        endPicker.setFormats(new SimpleDateFormat("yyyy-MM-dd"));
        endPicker.setFont(new Font(AppStyles.FONT_FAMILY, Font.PLAIN, 13));
        JTextField daysField = new JTextField(10);
        daysField.setEditable(false);
        AppStyles.styleTextField(daysField);
        JTextArea reasonArea = new JTextArea(4, 30);
        AppStyles.styleTextArea(reasonArea);
        reasonArea.setLineWrap(true);
        reasonArea.setWrapStyleWord(true);

        // Update days when dates change
        java.awt.event.ActionListener dateListener = e -> {
            if (startPicker.getDate() != null && endPicker.getDate() != null) {
                java.time.LocalDate start = startPicker.getDate().toInstant().atZone(java.time.ZoneId.systemDefault()).toLocalDate();
                java.time.LocalDate end = endPicker.getDate().toInstant().atZone(java.time.ZoneId.systemDefault()).toLocalDate();
                if (!end.isBefore(start)) {
                    long days = java.time.temporal.ChronoUnit.DAYS.between(start, end) + 1;
                    daysField.setText(String.valueOf(days));
                } else {
                    daysField.setText("");
                }
            }
        };
        startPicker.addActionListener(dateListener);
        endPicker.addActionListener(dateListener);

        gbc.gridx = 0; gbc.gridy = 0;
        form.add(new JLabel("Leave Type:*"), gbc);
        gbc.gridx = 1; gbc.weightx = 1.0;
        form.add(leaveTypeCombo, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0;
        form.add(new JLabel("Start Date:*"), gbc);
        gbc.gridx = 1; gbc.weightx = 1.0;
        form.add(startPicker, gbc);

        gbc.gridx = 0; gbc.gridy = 2; gbc.weightx = 0;
        form.add(new JLabel("End Date:*"), gbc);
        gbc.gridx = 1; gbc.weightx = 1.0;
        form.add(endPicker, gbc);

        gbc.gridx = 0; gbc.gridy = 3; gbc.weightx = 0;
        form.add(new JLabel("Total Days:"), gbc);
        gbc.gridx = 1; gbc.weightx = 1.0;
        form.add(daysField, gbc);

        gbc.gridx = 0; gbc.gridy = 4; gbc.weightx = 0;
        form.add(new JLabel("Reason:*"), gbc);
        gbc.gridx = 1; gbc.weightx = 1.0; gbc.fill = GridBagConstraints.BOTH;
        JScrollPane reasonScroll = new JScrollPane(reasonArea);
        AppStyles.styleScrollPane(reasonScroll);
        form.add(reasonScroll, gbc);

        dialog.add(form, BorderLayout.CENTER);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton submitBtn = AppStyles.makeRoundedButton("Submit", AppStyles.PRIMARY);
        submitBtn.addActionListener(e -> {
            String leaveType = (String) leaveTypeCombo.getSelectedItem();
            if (leaveType == null || leaveType.trim().isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "Leave type is required.", "Validation", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (startPicker.getDate() == null) {
                JOptionPane.showMessageDialog(dialog, "Start date is required.", "Validation", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (endPicker.getDate() == null) {
                JOptionPane.showMessageDialog(dialog, "End date is required.", "Validation", JOptionPane.WARNING_MESSAGE);
                return;
            }
            java.time.LocalDate start = startPicker.getDate().toInstant().atZone(java.time.ZoneId.systemDefault()).toLocalDate();
            java.time.LocalDate end = endPicker.getDate().toInstant().atZone(java.time.ZoneId.systemDefault()).toLocalDate();
            if (end.isBefore(start)) {
                JOptionPane.showMessageDialog(dialog, "End date must be same as or after start date.", "Validation", JOptionPane.WARNING_MESSAGE);
                return;
            }
            String reason = reasonArea.getText().trim();
            if (reason.isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "Reason is required.", "Validation", JOptionPane.WARNING_MESSAGE);
                return;
            }

            LeaveRequest req = new LeaveRequest();
            req.setNip(currentUser.getNip());
            req.setLeaveType(leaveType);
            req.setStartDate(start.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd")));
            req.setEndDate(end.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd")));
            req.setReason(reason);

            try {
                leaveStore.submit(req);
                JOptionPane.showMessageDialog(dialog, "Leave request submitted successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
                dialog.dispose();
                loadMyRequests();
            } catch (IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(dialog, ex.getMessage(), "Validation", JOptionPane.WARNING_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dialog, "Error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
        btnPanel.add(submitBtn);

        JButton cancelBtn = AppStyles.makeRoundedButton("Cancel", AppStyles.SECONDARY);
        cancelBtn.addActionListener(e -> dialog.dispose());
        btnPanel.add(cancelBtn);

        dialog.add(btnPanel, BorderLayout.SOUTH);
        dialog.setVisible(true);
    }

    private void loadMyRequests() {
        myRequestsModel.setRowCount(0);
        String statusFilter = (String) myStatusFilter.getSelectedItem();
        if ("All".equals(statusFilter)) {
            statusFilter = null;
        }
        List<LeaveRequest> list = leaveStore.getByNip(currentUser.getNip(), statusFilter);
        for (LeaveRequest r : list) {
            myRequestsModel.addRow(new Object[]{
                r.getLeaveType(),
                r.getStartDate(),
                r.getEndDate(),
                (int) r.getTotalDays(),
                r.getReason(),
                r.getStatus(),
                r.getRequestedAt(),
                r.getReviewedByName() != null ? r.getReviewedByName() : r.getReviewedBy(),
                r.getReviewedAt()
            });
        }
    }

    private void loadBalances() {
        balanceModel.setRowCount(0);
        Integer year = (Integer) balanceYearCombo.getSelectedItem();
        if (year == null) return;
        List<LeaveBalance> list = leaveStore.getBalancesForNip(currentUser.getNip(), year);
        for (LeaveBalance b : list) {
            balanceModel.addRow(new Object[]{
                b.getLeaveType(),
                b.getEntitlementDays(),
                b.getUsedDays(),
                b.getPendingDays(),
                b.getRemainingDays()
            });
        }
    }

    private void loadAllRequests() {
        allRequestsModel.setRowCount(0);
        String statusFilter = (String) allStatusFilter.getSelectedItem();
        if ("All".equals(statusFilter)) {
            statusFilter = null;
        }
        List<LeaveRequest> list = leaveStore.getAll(statusFilter);
        for (LeaveRequest r : list) {
            allRequestsModel.addRow(new Object[]{
                r.getNip(),
                r.getFullName(),
                r.getLeaveType(),
                r.getStartDate(),
                r.getEndDate(),
                (int) r.getTotalDays(),
                r.getReason(),
                r.getStatus(),
                r.getRequestedAt(),
                r.getReviewedByName() != null ? r.getReviewedByName() : r.getReviewedBy(),
                r.getReviewedAt()
            });
        }
    }

    private void refreshManageBalances() {
        refreshEmployeeCombo();
    }

    private void saveEntitlement() {
        String selected = (String) manageEmployeeCombo.getSelectedItem();
        if (selected == null) {
            JOptionPane.showMessageDialog(this, "Please select an employee.", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String nip = selected.split(" - ")[0];
        Integer year = (Integer) manageYearCombo.getSelectedItem();
        String leaveType = (String) manageLeaveTypeCombo.getSelectedItem();
        String entitlementStr = manageEntitlementField.getText().trim();
        if (entitlementStr.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Entitlement days is required.", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            double entitlement = Double.parseDouble(entitlementStr);
            leaveStore.setEntitlement(nip, leaveType, year, entitlement);
            JOptionPane.showMessageDialog(this, "Entitlement updated successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
            manageEntitlementField.setText("");
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Invalid number format.", "Validation", JOptionPane.WARNING_MESSAGE);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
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

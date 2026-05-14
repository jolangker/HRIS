package hris.ui;

import hris.model.Staff;
import hris.model.OvertimeRequest;
import hris.store.OvertimeStore;

import org.jdesktop.swingx.JXDatePicker;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

public class OvertimePanel extends javax.swing.JPanel {

    private final OvertimeStore overtimeStore;
    private final Staff currentUser;
    private final boolean isAdmin;

    private JTabbedPane tabbedPane;

    private JTable myRequestsTable;
    private DefaultTableModel myRequestsModel;
    private JComboBox<String> myStatusFilter;

    private JTable allRequestsTable;
    private DefaultTableModel allRequestsModel;
    private JComboBox<String> allStatusFilter;

    private static final String[] STATUS_OPTIONS = {"All", "Pending", "Approved", "Rejected", "Cancelled"};
    private static final String[] MY_COLUMNS = {
        "Date", "Start Time", "End Time", "Hours", "Reason",
        "Status", "Requested At", "Reviewed By", "Reviewed At"
    };
    private static final String[] ALL_COLUMNS = {
        "NIP", "Employee Name", "Date", "Start Time", "End Time",
        "Hours", "Reason", "Status", "Requested At", "Reviewed By", "Reviewed At"
    };

    public OvertimePanel(OvertimeStore overtimeStore, Staff currentUser) {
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

        tabbedPane.addTab("My Requests", createMyRequestsPanel());

        if (isAdmin) {
            tabbedPane.addTab("All Requests", createAllRequestsPanel());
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
        } else if ("All Requests".equals(title)) {
            loadAllRequests();
        }
    }

    private JPanel createMyRequestsPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 5));
        toolbar.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));

        JButton newBtn = AppStyles.makeRoundedButton("New Overtime Request", AppStyles.PRIMARY);
        newBtn.addActionListener(e -> showNewOvertimeDialog());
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

        myRequestsModel = new DefaultTableModel(MY_COLUMNS, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        myRequestsTable = new JTable(myRequestsModel);
        AppStyles.styleTable(myRequestsTable);
        myRequestsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        myRequestsTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        for (int i = 0; i < MY_COLUMNS.length; i++) {
            myRequestsTable.getColumnModel().getColumn(i).setPreferredWidth(120);
        }
        myRequestsTable.getColumnModel().getColumn(4).setPreferredWidth(200);
        myRequestsTable.getColumnModel().getColumn(6).setPreferredWidth(130);
        myRequestsTable.getColumnModel().getColumn(8).setPreferredWidth(130);

        JScrollPane scroll = new JScrollPane(myRequestsTable);
        AppStyles.styleScrollPane(scroll);
        panel.add(scroll, BorderLayout.CENTER);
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

        allRequestsModel = new DefaultTableModel(ALL_COLUMNS, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        allRequestsTable = new JTable(allRequestsModel);
        AppStyles.styleTable(allRequestsTable);
        allRequestsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        allRequestsTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        for (int i = 0; i < ALL_COLUMNS.length; i++) {
            allRequestsTable.getColumnModel().getColumn(i).setPreferredWidth(120);
        }
        allRequestsTable.getColumnModel().getColumn(1).setPreferredWidth(140);
        allRequestsTable.getColumnModel().getColumn(6).setPreferredWidth(200);
        allRequestsTable.getColumnModel().getColumn(8).setPreferredWidth(130);
        allRequestsTable.getColumnModel().getColumn(10).setPreferredWidth(130);

        JScrollPane scroll = new JScrollPane(allRequestsTable);
        AppStyles.styleScrollPane(scroll);
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    private void showNewOvertimeDialog() {
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "New Overtime Request", true);
        dialog.setSize(450, 400);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout(10, 10));

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JXDatePicker datePicker = new JXDatePicker();
        datePicker.setFormats(new SimpleDateFormat("yyyy-MM-dd"));
        datePicker.setFont(new Font(AppStyles.FONT_FAMILY, Font.PLAIN, 13));

        JTextField startField = new JTextField(10);
        AppStyles.styleTextField(startField);
        JTextField endField = new JTextField(10);
        AppStyles.styleTextField(endField);
        JTextField durationField = new JTextField(10);
        durationField.setEditable(false);
        AppStyles.styleTextField(durationField);

        JTextArea reasonArea = new JTextArea(4, 30);
        AppStyles.styleTextArea(reasonArea);
        reasonArea.setLineWrap(true);
        reasonArea.setWrapStyleWord(true);

        java.awt.event.KeyAdapter timeListener = new java.awt.event.KeyAdapter() {
            @Override
            public void keyReleased(java.awt.event.KeyEvent e) {
                recalculateDuration(startField.getText().trim(), endField.getText().trim(), durationField);
            }
        };
        startField.addKeyListener(timeListener);
        endField.addKeyListener(timeListener);

        gbc.gridx = 0; gbc.gridy = 0;
        form.add(new JLabel("Date:*"), gbc);
        gbc.gridx = 1; gbc.weightx = 1.0;
        form.add(datePicker, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0;
        form.add(new JLabel("Start Time:* (HH:mm)"), gbc);
        gbc.gridx = 1; gbc.weightx = 1.0;
        form.add(startField, gbc);

        gbc.gridx = 0; gbc.gridy = 2; gbc.weightx = 0;
        form.add(new JLabel("End Time:* (HH:mm)"), gbc);
        gbc.gridx = 1; gbc.weightx = 1.0;
        form.add(endField, gbc);

        gbc.gridx = 0; gbc.gridy = 3; gbc.weightx = 0;
        form.add(new JLabel("Duration Hours:"), gbc);
        gbc.gridx = 1; gbc.weightx = 1.0;
        form.add(durationField, gbc);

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
            if (datePicker.getDate() == null) {
                JOptionPane.showMessageDialog(dialog, "Date is required.", "Validation", JOptionPane.WARNING_MESSAGE);
                return;
            }
            String startTime = startField.getText().trim();
            if (startTime.isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "Start time is required.", "Validation", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (!startTime.matches("^\\d{2}:\\d{2}$")) {
                JOptionPane.showMessageDialog(dialog, "Start time must be in HH:mm format.", "Validation", JOptionPane.WARNING_MESSAGE);
                return;
            }
            String endTime = endField.getText().trim();
            if (endTime.isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "End time is required.", "Validation", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (!endTime.matches("^\\d{2}:\\d{2}$")) {
                JOptionPane.showMessageDialog(dialog, "End time must be in HH:mm format.", "Validation", JOptionPane.WARNING_MESSAGE);
                return;
            }
            String reason = reasonArea.getText().trim();
            if (reason.isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "Reason is required.", "Validation", JOptionPane.WARNING_MESSAGE);
                return;
            }

            LocalDate date = datePicker.getDate().toInstant().atZone(java.time.ZoneId.systemDefault()).toLocalDate();

            OvertimeRequest req = new OvertimeRequest();
            req.setNip(currentUser.getNip());
            req.setOvertimeDate(date.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")));
            req.setStartTime(startTime);
            req.setEndTime(endTime);
            req.setReason(reason);

            try {
                overtimeStore.submit(req);
                JOptionPane.showMessageDialog(dialog, "Overtime request submitted successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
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

    private void recalculateDuration(String startStr, String endStr, JTextField durationField) {
        if (startStr.isEmpty() || endStr.isEmpty()) {
            durationField.setText("");
            return;
        }
        try {
            LocalTime start = LocalTime.parse(startStr, DateTimeFormatter.ofPattern("HH:mm"));
            LocalTime end = LocalTime.parse(endStr, DateTimeFormatter.ofPattern("HH:mm"));
            if (end.isAfter(start)) {
                double hours = java.time.Duration.between(start, end).toMinutes() / 60.0;
                durationField.setText(String.format("%.2f", hours));
            } else {
                durationField.setText("");
            }
        } catch (DateTimeParseException e) {
            durationField.setText("");
        }
    }

    private void loadMyRequests() {
        myRequestsModel.setRowCount(0);
        String statusFilter = (String) myStatusFilter.getSelectedItem();
        if ("All".equals(statusFilter)) {
            statusFilter = null;
        }
        List<OvertimeRequest> list = overtimeStore.getByNip(currentUser.getNip(), statusFilter);
        for (OvertimeRequest r : list) {
            myRequestsModel.addRow(new Object[]{
                r.getOvertimeDate(),
                r.getStartTime(),
                r.getEndTime(),
                String.format("%.2f", r.getDurationHours()),
                r.getReason(),
                r.getStatus(),
                r.getRequestedAt(),
                r.getReviewedByName() != null ? r.getReviewedByName() : r.getReviewedBy(),
                r.getReviewedAt()
            });
        }
    }

    private void loadAllRequests() {
        allRequestsModel.setRowCount(0);
        String statusFilter = (String) allStatusFilter.getSelectedItem();
        if ("All".equals(statusFilter)) {
            statusFilter = null;
        }
        List<OvertimeRequest> list = overtimeStore.getAll(statusFilter);
        for (OvertimeRequest r : list) {
            allRequestsModel.addRow(new Object[]{
                r.getNip(),
                r.getFullName(),
                r.getOvertimeDate(),
                r.getStartTime(),
                r.getEndTime(),
                String.format("%.2f", r.getDurationHours()),
                r.getReason(),
                r.getStatus(),
                r.getRequestedAt(),
                r.getReviewedByName() != null ? r.getReviewedByName() : r.getReviewedBy(),
                r.getReviewedAt()
            });
        }
    }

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

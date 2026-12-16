package hris.ui;

import com.formdev.flatlaf.FlatClientProperties;
import hris.model.OvertimeRequest;
import hris.model.Staff;
import hris.store.OvertimeStore;
import hris.ui.components.*;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

/**
 * Swiss Daylight Overtime module with FlatLaf-native DatePickerField and live duration readout.
 */
public class OvertimePanel extends JPanel {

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
        if (isAdmin) {
            tabbedPane.addTab("All Requests", createAllRequestsPanel());
        }
        tabbedPane.addChangeListener(e -> refreshCurrentTab());
        add(tabbedPane, BorderLayout.CENTER);
    }

    private void refreshCurrentTab() {
        int idx = tabbedPane.getSelectedIndex();
        if (idx < 0) return;
        String title = tabbedPane.getTitleAt(idx);
        try {
            if ("My Requests".equals(title)) loadMyRequests();
            else if ("All Requests".equals(title)) loadAllRequests();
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
        JLabel fl = new JLabel("Status:");
        fl.setFont(AppTheme.FONT_SMALL_BOLD);
        fl.setForeground(AppTheme.TEXT_SECONDARY);
        left.add(fl);

        myStatusFilter = new JComboBox<>(STATUS_OPTIONS);
        AppStyles.styleComboBox(myStatusFilter);
        myStatusFilter.setPreferredSize(new Dimension(130, 34));
        myStatusFilter.addActionListener(e -> loadMyRequests());
        left.add(myStatusFilter);

        JButton refreshBtn = UiButtons.iconButton(Icons.get("refresh", 14, AppTheme.TEXT_SECONDARY), "Refresh");
        refreshBtn.addActionListener(e -> loadMyRequests());
        left.add(refreshBtn);
        toolbar.add(left, BorderLayout.WEST);

        JButton newBtn = UiButtons.primary("New Overtime Request", Icons.get("plus", 15, Color.WHITE));
        newBtn.addActionListener(e -> showNewOvertimeDialog());
        toolbar.add(newBtn, BorderLayout.EAST);

        panel.add(toolbar, BorderLayout.NORTH);

        myRequestsModel = readOnlyModel(MY_COLUMNS);
        myRequestsTable = new JTable(myRequestsModel);
        ModernTable.apply(myRequestsTable);
        myRequestsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        myRequestsTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);

        int[] widths = {105, 95, 95, 75, 230, 105, 145, 130, 145};
        for (int i = 0; i < widths.length; i++) {
            myRequestsTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        ModernTable.setMonoColumn(myRequestsTable, 0);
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

    private JPanel createAllRequestsPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 14));
        panel.setBackground(AppTheme.CANVAS);
        panel.setBorder(new EmptyBorder(16, 0, 0, 0));

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        toolbar.setOpaque(false);
        JLabel fl = new JLabel("Status:");
        fl.setFont(AppTheme.FONT_SMALL_BOLD);
        fl.setForeground(AppTheme.TEXT_SECONDARY);
        toolbar.add(fl);

        allStatusFilter = new JComboBox<>(STATUS_OPTIONS);
        AppStyles.styleComboBox(allStatusFilter);
        allStatusFilter.setPreferredSize(new Dimension(130, 34));
        allStatusFilter.addActionListener(e -> loadAllRequests());
        toolbar.add(allStatusFilter);

        JButton refreshBtn = UiButtons.iconButton(Icons.get("refresh", 14, AppTheme.TEXT_SECONDARY), "Refresh");
        refreshBtn.addActionListener(e -> loadAllRequests());
        toolbar.add(refreshBtn);
        panel.add(toolbar, BorderLayout.NORTH);

        allRequestsModel = readOnlyModel(ALL_COLUMNS);
        allRequestsTable = new JTable(allRequestsModel);
        ModernTable.apply(allRequestsTable);
        allRequestsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        allRequestsTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);

        int[] widths = {95, 150, 105, 95, 95, 75, 220, 105, 145, 130, 145};
        for (int i = 0; i < widths.length; i++) {
            allRequestsTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        ModernTable.setMonoColumn(allRequestsTable, 0);
        ModernTable.setMonoColumn(allRequestsTable, 2);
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

    private void showNewOvertimeDialog() {
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "New Overtime Request", true);
        dialog.setSize(480, 440);
        dialog.setLocationRelativeTo(this);

        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(AppTheme.SURFACE);
        root.setBorder(new EmptyBorder(20, 24, 20, 24));

        InlineBanner banner = new InlineBanner();
        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.setOpaque(false);
        JLabel hdr = new JLabel("Submit Overtime Request");
        hdr.setFont(AppTheme.FONT_PAGE_TITLE);
        hdr.setForeground(AppTheme.TEXT_PRIMARY);
        hdr.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(hdr);
        top.add(Box.createVerticalStrut(8));
        banner.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(banner);
        root.add(top, BorderLayout.NORTH);

        DatePickerField datePicker = new DatePickerField();
        datePicker.setLocalDate(LocalDate.now());

        JTextField startField = new JTextField();
        AppStyles.styleTextField(startField);
        startField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "17:00");

        JTextField endField = new JTextField();
        AppStyles.styleTextField(endField);
        endField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "19:30");

        JTextField durationField = new JTextField();
        durationField.setEditable(false);
        durationField.setBackground(AppTheme.SURFACE_SUBTLE);
        AppStyles.styleTextField(durationField);

        JTextArea reasonArea = new JTextArea(4, 25);
        AppStyles.styleTextArea(reasonArea);
        JScrollPane reasonScroll = new JScrollPane(reasonArea);
        AppStyles.styleScrollPane(reasonScroll);

        KeyAdapter timeListener = new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) {
                recalculateDuration(startField.getText().trim(), endField.getText().trim(), durationField);
            }
        };
        startField.addKeyListener(timeListener);
        endField.addKeyListener(timeListener);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(AppTheme.SURFACE);
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(4, 4, 4, 4);
        g.weightx = 0.5;
        int r = 0;

        g.gridx = 0; g.gridy = r; form.add(lbl("Date *"), g);
        g.gridx = 1; form.add(lbl("Duration (Hours)"), g);
        r++;
        g.gridx = 0; g.gridy = r; form.add(datePicker, g);
        g.gridx = 1; form.add(durationField, g);
        r++;
        g.gridx = 0; g.gridy = r; form.add(lbl("Start Time * (HH:mm)"), g);
        g.gridx = 1; form.add(lbl("End Time * (HH:mm)"), g);
        r++;
        g.gridx = 0; g.gridy = r; form.add(startField, g);
        g.gridx = 1; form.add(endField, g);
        r++;
        g.gridx = 0; g.gridy = r++; g.gridwidth = 2; form.add(lbl("Reason *"), g);
        g.gridy = r; g.fill = GridBagConstraints.BOTH; g.weighty = 1.0; form.add(reasonScroll, g);

        root.add(form, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        footer.setOpaque(false);
        JButton cancelBtn = UiButtons.secondary("Cancel");
        cancelBtn.addActionListener(e -> dialog.dispose());
        JButton submitBtn = UiButtons.primary("Submit Request");
        submitBtn.addActionListener(e -> {
            LocalDate date = datePicker.getLocalDate();
            if (date == null) { banner.showError("Valid date (yyyy-MM-dd) is required."); return; }
            String startTime = startField.getText().trim();
            if (!startTime.matches("^\\d{2}:\\d{2}$")) { banner.showError("Start time must be in HH:mm format."); return; }
            String endTime = endField.getText().trim();
            if (!endTime.matches("^\\d{2}:\\d{2}$")) { banner.showError("End time must be in HH:mm format."); return; }
            String reason = reasonArea.getText().trim();
            if (reason.isEmpty()) { banner.showError("Reason is required."); return; }

            OvertimeRequest req = new OvertimeRequest();
            req.setNip(currentUser.getNip());
            req.setOvertimeDate(date.format(DatePickerField.FORMATTER));
            req.setStartTime(startTime);
            req.setEndTime(endTime);
            req.setReason(reason);

            try {
                overtimeStore.submit(req);
                dialog.dispose();
                loadMyRequests();
                ToastNotification.success(this, "Overtime request submitted.");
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

    private void recalculateDuration(String startStr, String endStr, JTextField durationField) {
        if (startStr.isEmpty() || endStr.isEmpty()) { durationField.setText(""); return; }
        try {
            LocalTime start = LocalTime.parse(startStr, DateTimeFormatter.ofPattern("HH:mm"));
            LocalTime end = LocalTime.parse(endStr, DateTimeFormatter.ofPattern("HH:mm"));
            if (end.isAfter(start)) {
                double hours = Duration.between(start, end).toMinutes() / 60.0;
                durationField.setText(String.format("%.2f hrs", hours));
            } else {
                durationField.setText("");
            }
        } catch (DateTimeParseException e) {
            durationField.setText("");
        }
    }

    private void loadMyRequests() {
        myRequestsModel.setRowCount(0);
        String status = (String) myStatusFilter.getSelectedItem();
        if ("All".equals(status)) status = null;
        for (OvertimeRequest r : overtimeStore.getByNip(currentUser.getNip(), status)) {
            myRequestsModel.addRow(new Object[]{
                    r.getOvertimeDate(), r.getStartTime(), r.getEndTime(),
                    String.format("%.2f", r.getDurationHours()), r.getReason(), r.getStatus(),
                    r.getRequestedAt(),
                    r.getReviewedByName() != null ? r.getReviewedByName() : nonEmpty(r.getReviewedBy()),
                    nonEmpty(r.getReviewedAt())
            });
        }
    }

    private void loadAllRequests() {
        allRequestsModel.setRowCount(0);
        String status = (String) allStatusFilter.getSelectedItem();
        if ("All".equals(status)) status = null;
        for (OvertimeRequest r : overtimeStore.getAll(status)) {
            allRequestsModel.addRow(new Object[]{
                    r.getNip(), r.getFullName(), r.getOvertimeDate(), r.getStartTime(), r.getEndTime(),
                    String.format("%.2f", r.getDurationHours()), r.getReason(), r.getStatus(),
                    r.getRequestedAt(),
                    r.getReviewedByName() != null ? r.getReviewedByName() : nonEmpty(r.getReviewedBy()),
                    nonEmpty(r.getReviewedAt())
            });
        }
    }

    private static DefaultTableModel readOnlyModel(String[] cols) {
        return new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int row, int col) { return false; }
        };
    }

    private static JLabel lbl(String text) {
        JLabel l = new JLabel(text);
        l.setFont(AppTheme.FONT_SMALL_BOLD);
        l.setForeground(AppTheme.TEXT_PRIMARY);
        return l;
    }

    private static String nonEmpty(String s) {
        return (s == null || s.trim().isEmpty()) ? "\u2014" : s;
    }
}

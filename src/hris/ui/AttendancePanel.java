package hris.ui;

import com.formdev.flatlaf.FlatClientProperties;
import hris.model.Attendance;
import hris.model.AttendanceCorrection;
import hris.model.MasterData;
import hris.model.Staff;
import hris.store.AttendanceCorrectionStore;
import hris.store.AttendanceStore;
import hris.ui.components.*;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;

/**
 * Swiss Daylight Attendance module:
 * Tab 1: Attendance Records (debounced search, date-range picker, CSV export, Admin modal CRUD).
 * Tab 2: Correction Requests (status filter, Staff submission dialog, Admin approve/reject).
 */
public class AttendancePanel extends JPanel {

    private final AttendanceStore store;
    private final AttendanceCorrectionStore correctionStore;
    private final Staff currentUser;
    private final boolean isAdmin;

    private JTextField searchField;
    private DatePickerField startDatePicker;
    private DatePickerField endDatePicker;
    private JTable attendanceTable;
    private DefaultTableModel attendanceTableModel;
    private List<Attendance> attendanceData = new ArrayList<>();
    private JButton editAttBtn;
    private JButton deleteAttBtn;
    private Timer searchDebounce;

    private JTable correctionTable;
    private DefaultTableModel correctionTableModel;
    private JComboBox<String> correctionFilterCombo;
    private JButton approveBtn;
    private JButton rejectBtn;

    public AttendancePanel(AttendanceStore store, AttendanceCorrectionStore correctionStore, Staff currentUser) {
        this.store = store;
        this.correctionStore = correctionStore;
        this.currentUser = currentUser;
        this.isAdmin = "Admin".equals(currentUser.getRole());

        buildUi();
        loadInitialData();
    }

    private void buildUi() {
        setLayout(new BorderLayout());
        setBackground(AppTheme.CANVAS);
        setBorder(new EmptyBorder(16, 24, 24, 24));

        JTabbedPane tabs = new JTabbedPane();
        AppStyles.styleTabbedPane(tabs);
        tabs.setBackground(AppTheme.CANVAS);
        tabs.addTab("Attendance Records", createAttendanceTab());
        tabs.addTab("Correction Requests", createCorrectionTab());
        add(tabs, BorderLayout.CENTER);

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                refreshData();
            }
        });
    }

    private JPanel createAttendanceTab() {
        JPanel panel = new JPanel(new BorderLayout(0, 14));
        panel.setBackground(AppTheme.CANVAS);
        panel.setBorder(new EmptyBorder(16, 0, 0, 0));

        // Toolbar
        JPanel toolbar = new JPanel(new BorderLayout(12, 8));
        toolbar.setOpaque(false);

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filters.setOpaque(false);

        searchField = new JTextField(16);
        AppStyles.styleTextField(searchField);
        searchField.setPreferredSize(new Dimension(180, 34));
        searchField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Search employee or notes...");
        searchField.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON, Icons.get("search", 14, AppTheme.TEXT_MUTED));
        searchField.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);
        filters.add(searchField);

        startDatePicker = new DatePickerField("From");
        startDatePicker.setPreferredSize(new Dimension(130, 34));
        endDatePicker = new DatePickerField("To");
        endDatePicker.setPreferredSize(new Dimension(130, 34));
        filters.add(startDatePicker);
        filters.add(endDatePicker);

        JButton filterBtn = UiButtons.secondary("Apply", Icons.get("filter", 14, AppTheme.TEXT_SECONDARY));
        filterBtn.addActionListener(e -> filterAttendance());
        filters.add(filterBtn);

        toolbar.add(filters, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);

        JButton exportBtn = UiButtons.secondary("Export CSV", Icons.get("download", 14, AppTheme.TEXT_SECONDARY));
        exportBtn.addActionListener(e -> exportCsv());
        actions.add(exportBtn);

        if (isAdmin) {
            editAttBtn = UiButtons.secondary("Edit", Icons.get("edit", 14, AppTheme.TEXT_SECONDARY));
            editAttBtn.setEnabled(false);
            editAttBtn.addActionListener(e -> openEditAttendanceDialog());
            actions.add(editAttBtn);

            deleteAttBtn = UiButtons.dangerOutline("Delete", Icons.get("trash", 14, AppTheme.DANGER));
            deleteAttBtn.setEnabled(false);
            deleteAttBtn.addActionListener(e -> deleteSelectedAttendance());
            actions.add(deleteAttBtn);

            JButton addBtn = UiButtons.primary("Add Entry", Icons.get("plus", 15, Color.WHITE));
            addBtn.addActionListener(e -> openAttendanceDialog(null));
            actions.add(addBtn);
        }

        toolbar.add(actions, BorderLayout.EAST);
        panel.add(toolbar, BorderLayout.NORTH);

        // Table card
        CardPanel tableCard = new CardPanel(new BorderLayout());
        String[] columns = {"ID", "Date", "NIP", "Name", "Clock In", "Clock Out", "Status", "Work Hours", "Notes"};
        attendanceTableModel = new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int row, int col) { return false; }
        };

        attendanceTable = new JTable(attendanceTableModel);
        ModernTable.apply(attendanceTable);
        attendanceTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        attendanceTable.removeColumn(attendanceTable.getColumn("ID"));

        ModernTable.setMonoColumn(attendanceTable, 0); // Date
        ModernTable.setMonoColumn(attendanceTable, 1); // NIP
        ModernTable.setMonoColumn(attendanceTable, 3); // Clock In
        ModernTable.setMonoColumn(attendanceTable, 4); // Clock Out
        ModernTable.setStatusColumn(attendanceTable, 5); // Status
        ModernTable.setMonoColumn(attendanceTable, 6); // Work Hours

        if (isAdmin) {
            attendanceTable.getSelectionModel().addListSelectionListener(e -> {
                if (!e.getValueIsAdjusting()) {
                    boolean hasSel = attendanceTable.getSelectedRow() >= 0;
                    editAttBtn.setEnabled(hasSel);
                    deleteAttBtn.setEnabled(hasSel);
                }
            });
            attendanceTable.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (e.getClickCount() == 2 && attendanceTable.getSelectedRow() >= 0) {
                        openEditAttendanceDialog();
                    }
                }
            });
        }

        tableCard.add(ModernTable.wrapInScrollPane(attendanceTable), BorderLayout.CENTER);
        panel.add(tableCard, BorderLayout.CENTER);

        searchDebounce = new Timer(220, e -> searchAttendance());
        searchDebounce.setRepeats(false);
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { searchDebounce.restart(); }
            @Override public void removeUpdate(DocumentEvent e) { searchDebounce.restart(); }
            @Override public void changedUpdate(DocumentEvent e) { searchDebounce.restart(); }
        });

        return panel;
    }

    private JPanel createCorrectionTab() {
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

        correctionFilterCombo = new JComboBox<>(new String[]{"All", "Pending", "Approved", "Rejected"});
        AppStyles.styleComboBox(correctionFilterCombo);
        correctionFilterCombo.setPreferredSize(new Dimension(130, 34));
        correctionFilterCombo.addActionListener(e -> refreshCorrectionTableByFilter((String) correctionFilterCombo.getSelectedItem()));
        left.add(correctionFilterCombo);

        JButton refreshBtn = UiButtons.iconButton(Icons.get("refresh", 14, AppTheme.TEXT_SECONDARY), "Refresh");
        refreshBtn.addActionListener(e -> refreshCorrectionTableByFilter((String) correctionFilterCombo.getSelectedItem()));
        left.add(refreshBtn);
        toolbar.add(left, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);

        if (!isAdmin) {
            JButton newReqBtn = UiButtons.primary("Request Correction", Icons.get("plus", 15, Color.WHITE));
            newReqBtn.addActionListener(e -> openCorrectionRequestDialog());
            right.add(newReqBtn);
        } else {
            rejectBtn = UiButtons.dangerOutline("Reject", Icons.get("x", 14, AppTheme.DANGER));
            rejectBtn.setEnabled(false);
            rejectBtn.addActionListener(e -> handleCorrectionDecision(false));

            approveBtn = UiButtons.success("Approve", Icons.get("check", 14, Color.WHITE));
            approveBtn.setEnabled(false);
            approveBtn.addActionListener(e -> handleCorrectionDecision(true));

            right.add(rejectBtn);
            right.add(approveBtn);
        }
        toolbar.add(right, BorderLayout.EAST);
        panel.add(toolbar, BorderLayout.NORTH);

        CardPanel tableCard = new CardPanel(new BorderLayout());
        String[] columns = {"ID", "NIP", "Employee", "Date", "Current In", "Current Out",
                "Requested In", "Requested Out", "Requested Status", "Reason", "Status", "Requested At"};
        correctionTableModel = new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int row, int col) { return false; }
        };

        correctionTable = new JTable(correctionTableModel);
        ModernTable.apply(correctionTable);
        correctionTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        correctionTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        correctionTable.removeColumn(correctionTable.getColumn("ID"));
        correctionTable.removeColumn(correctionTable.getColumn("NIP"));

        int[] widths = {130, 100, 95, 95, 105, 105, 120, 200, 100, 145};
        for (int i = 0; i < widths.length; i++) {
            correctionTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        ModernTable.setMonoColumn(correctionTable, 1);
        ModernTable.setMonoColumn(correctionTable, 2);
        ModernTable.setMonoColumn(correctionTable, 3);
        ModernTable.setMonoColumn(correctionTable, 4);
        ModernTable.setMonoColumn(correctionTable, 5);
        ModernTable.setStatusColumn(correctionTable, 6);
        ModernTable.setStatusColumn(correctionTable, 8);
        ModernTable.setMonoColumn(correctionTable, 9);

        if (isAdmin) {
            correctionTable.getSelectionModel().addListSelectionListener(e -> {
                if (!e.getValueIsAdjusting()) {
                    int row = correctionTable.getSelectedRow();
                    boolean pending = false;
                    if (row >= 0) {
                        int mr = correctionTable.convertRowIndexToModel(row);
                        pending = "Pending".equals(correctionTableModel.getValueAt(mr, 10));
                    }
                    approveBtn.setEnabled(pending);
                    rejectBtn.setEnabled(pending);
                }
            });
        }

        tableCard.add(ModernTable.wrapInScrollPane(correctionTable), BorderLayout.CENTER);
        panel.add(tableCard, BorderLayout.CENTER);
        return panel;
    }

    private void openEditAttendanceDialog() {
        int row = attendanceTable.getSelectedRow();
        if (row < 0) return;
        int modelRow = attendanceTable.convertRowIndexToModel(row);
        String id = (String) attendanceTableModel.getValueAt(modelRow, 0);
        Attendance found = null;
        for (Attendance a : attendanceData) {
            if (id.equals(a.getId())) { found = a; break; }
        }
        if (found == null) found = store.findById(Integer.parseInt(id));
        if (found != null) openAttendanceDialog(found);
    }

    private void openAttendanceDialog(Attendance existing) {
        boolean isAdd = (existing == null);
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this),
                isAdd ? "Add Attendance Entry" : "Edit Attendance Entry", true);
        dialog.setSize(480, 480);
        dialog.setLocationRelativeTo(this);

        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(AppTheme.SURFACE);
        root.setBorder(new EmptyBorder(20, 24, 20, 24));

        InlineBanner banner = new InlineBanner();
        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.setOpaque(false);
        JLabel hdr = new JLabel(isAdd ? "New Attendance Entry" : "Update Attendance Entry");
        hdr.setFont(AppTheme.FONT_PAGE_TITLE);
        hdr.setForeground(AppTheme.TEXT_PRIMARY);
        hdr.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(hdr);
        top.add(Box.createVerticalStrut(8));
        banner.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(banner);
        root.add(top, BorderLayout.NORTH);

        JComboBox<String> nipCombo = new JComboBox<>();
        AppStyles.styleComboBox(nipCombo);
        for (String item : store.getAllNips()) nipCombo.addItem(item);

        DatePickerField datePicker = new DatePickerField();
        datePicker.setDateString(LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd")));

        JTextField clockInField = new JTextField();
        AppStyles.styleTextField(clockInField);
        clockInField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "08:30");

        JTextField clockOutField = new JTextField();
        AppStyles.styleTextField(clockOutField);
        clockOutField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "17:00");

        JComboBox<String> statusCombo = new JComboBox<>(MasterData.getAttendanceStatuses().toArray(new String[0]));
        AppStyles.styleComboBox(statusCombo);

        JTextField workHoursField = new JTextField();
        AppStyles.styleTextField(workHoursField);
        workHoursField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "8.0");

        JTextArea notesArea = new JTextArea(3, 20);
        AppStyles.styleTextArea(notesArea);
        JScrollPane notesScroll = new JScrollPane(notesArea);
        AppStyles.styleScrollPane(notesScroll);

        if (!isAdd) {
            for (int i = 0; i < nipCombo.getItemCount(); i++) {
                if (nipCombo.getItemAt(i).startsWith(existing.getNip() + " ")) {
                    nipCombo.setSelectedIndex(i);
                    break;
                }
            }
            datePicker.setDateString(existing.getAttendanceDate());
            clockInField.setText(existing.getClockIn() != null ? existing.getClockIn() : "");
            clockOutField.setText(existing.getClockOut() != null ? existing.getClockOut() : "");
            statusCombo.setSelectedItem(existing.getStatus());
            workHoursField.setText(existing.getWorkHours() != null ? existing.getWorkHours() : "");
            notesArea.setText(existing.getNotes() != null ? existing.getNotes() : "");
        }

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(AppTheme.SURFACE);
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(4, 4, 4, 4);
        g.weightx = 0.5;

        int r = 0;
        g.gridx = 0; g.gridy = r++; g.gridwidth = 2; form.add(lbl("Employee *"), g);
        g.gridy = r++; form.add(nipCombo, g);

        g.gridwidth = 1;
        g.gridx = 0; g.gridy = r; form.add(lbl("Date *"), g);
        g.gridx = 1; form.add(lbl("Status"), g);
        r++;
        g.gridx = 0; g.gridy = r; form.add(datePicker, g);
        g.gridx = 1; form.add(statusCombo, g);
        r++;

        g.gridx = 0; g.gridy = r; form.add(lbl("Clock In (HH:mm)"), g);
        g.gridx = 1; form.add(lbl("Clock Out (HH:mm)"), g);
        r++;
        g.gridx = 0; g.gridy = r; form.add(clockInField, g);
        g.gridx = 1; form.add(clockOutField, g);
        r++;

        g.gridx = 0; g.gridy = r++; g.gridwidth = 2; form.add(lbl("Work Hours"), g);
        g.gridy = r++; form.add(workHoursField, g);
        g.gridy = r++; form.add(lbl("Notes"), g);
        g.gridy = r; g.fill = GridBagConstraints.BOTH; g.weighty = 1.0; form.add(notesScroll, g);

        root.add(form, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        footer.setOpaque(false);
        JButton cancelBtn = UiButtons.secondary("Cancel");
        cancelBtn.addActionListener(e -> dialog.dispose());
        JButton saveBtn = UiButtons.primary(isAdd ? "Add Entry" : "Save Changes");
        saveBtn.addActionListener(e -> {
            String selected = (String) nipCombo.getSelectedItem();
            if (selected == null || selected.trim().isEmpty()) {
                banner.showError("Please select an employee.");
                return;
            }
            String dateStr = datePicker.getDateString();
            if (dateStr.isEmpty()) {
                banner.showError("Date is required (yyyy-MM-dd).");
                return;
            }
            String nip = selected.split(" - ")[0];
            Attendance a = isAdd ? new Attendance(nip, dateStr) : new Attendance();
            if (!isAdd) {
                a.setId(existing.getId());
                a.setNip(nip);
                a.setAttendanceDate(dateStr);
            }
            a.setClockIn(clockInField.getText().trim());
            a.setClockOut(clockOutField.getText().trim());
            a.setStatus((String) statusCombo.getSelectedItem());
            a.setWorkHours(workHoursField.getText().trim());
            a.setNotes(notesArea.getText().trim());

            try {
                if (isAdd) store.add(a); else store.update(a);
                dialog.dispose();
                refreshAttendanceTable(store.getAll());
                ToastNotification.success(this, isAdd ? "Attendance entry added." : "Attendance entry updated.");
            } catch (Exception ex) {
                banner.showError("Save failed: " + ex.getMessage());
            }
        });
        footer.add(cancelBtn);
        footer.add(saveBtn);
        root.add(footer, BorderLayout.SOUTH);

        dialog.setContentPane(root);
        dialog.getRootPane().setDefaultButton(saveBtn);
        dialog.setVisible(true);
    }

    private void deleteSelectedAttendance() {
        int row = attendanceTable.getSelectedRow();
        if (row < 0) return;
        int modelRow = attendanceTable.convertRowIndexToModel(row);
        String id = (String) attendanceTableModel.getValueAt(modelRow, 0);
        int confirm = JOptionPane.showConfirmDialog(this,
                "Delete this attendance record?", "Confirm Delete",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm == JOptionPane.YES_OPTION) {
            store.delete(Integer.parseInt(id));
            refreshAttendanceTable(store.getAll());
            ToastNotification.success(this, "Attendance record deleted.");
        }
    }

    private void handleCorrectionDecision(boolean approve) {
        int row = correctionTable.getSelectedRow();
        if (row < 0) return;
        int modelRow = correctionTable.convertRowIndexToModel(row);
        String idStr = (String) correctionTableModel.getValueAt(modelRow, 0);
        String status = (String) correctionTableModel.getValueAt(modelRow, 10);
        if (!"Pending".equals(status)) {
            ToastNotification.warning(this, "Only pending requests can be processed.");
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this,
                (approve ? "Approve" : "Reject") + " this attendance correction request?",
                approve ? "Approve Correction" : "Reject Correction",
                JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            if (approve) {
                correctionStore.approve(Integer.parseInt(idStr), currentUser.getNip());
                refreshAttendanceTable(store.getAll());
                ToastNotification.success(this, "Correction approved.");
            } else {
                correctionStore.reject(Integer.parseInt(idStr), currentUser.getNip());
                ToastNotification.info(this, "Correction rejected.");
            }
            refreshCorrectionTableByFilter((String) correctionFilterCombo.getSelectedItem());
        }
    }

    private void openCorrectionRequestDialog() {
        List<Attendance> myRecords = store.getByNip(currentUser.getNip());
        if (myRecords.isEmpty()) {
            ToastNotification.info(this, "You have no attendance records to correct.");
            return;
        }

        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Request Attendance Correction", true);
        dialog.setSize(480, 440);
        dialog.setLocationRelativeTo(this);

        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(AppTheme.SURFACE);
        root.setBorder(new EmptyBorder(20, 24, 20, 24));

        InlineBanner banner = new InlineBanner();
        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.setOpaque(false);
        JLabel hdr = new JLabel("Attendance Correction Request");
        hdr.setFont(AppTheme.FONT_PAGE_TITLE);
        hdr.setForeground(AppTheme.TEXT_PRIMARY);
        hdr.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(hdr);
        top.add(Box.createVerticalStrut(8));
        banner.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(banner);
        root.add(top, BorderLayout.NORTH);

        JComboBox<String> recordCombo = new JComboBox<>();
        AppStyles.styleComboBox(recordCombo);
        for (Attendance a : myRecords) {
            recordCombo.addItem(a.getAttendanceDate() + "  ·  " + (a.getClockIn() != null ? a.getClockIn() : "-") + "  ·  " + a.getStatus());
        }
        JTextField reqIn = new JTextField(); AppStyles.styleTextField(reqIn);
        JTextField reqOut = new JTextField(); AppStyles.styleTextField(reqOut);
        JComboBox<String> reqStatus = new JComboBox<>(MasterData.getAttendanceStatuses().toArray(new String[0]));
        AppStyles.styleComboBox(reqStatus);
        JTextArea reasonArea = new JTextArea(3, 20);
        AppStyles.styleTextArea(reasonArea);
        JScrollPane reasonScroll = new JScrollPane(reasonArea);
        AppStyles.styleScrollPane(reasonScroll);

        recordCombo.addActionListener(e -> {
            int idx = recordCombo.getSelectedIndex();
            if (idx >= 0 && idx < myRecords.size()) {
                Attendance a = myRecords.get(idx);
                reqIn.setText(a.getClockIn() != null ? a.getClockIn() : "");
                reqOut.setText(a.getClockOut() != null ? a.getClockOut() : "");
                reqStatus.setSelectedItem(a.getStatus());
            }
        });
        recordCombo.setSelectedIndex(0);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(AppTheme.SURFACE);
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(4, 4, 4, 4);
        g.weightx = 0.5;
        int r = 0;
        g.gridx = 0; g.gridy = r++; g.gridwidth = 2; form.add(lbl("Attendance Record *"), g);
        g.gridy = r++; form.add(recordCombo, g);
        g.gridwidth = 1;
        g.gridx = 0; g.gridy = r; form.add(lbl("Requested Clock In"), g);
        g.gridx = 1; form.add(lbl("Requested Clock Out"), g);
        r++;
        g.gridx = 0; g.gridy = r; form.add(reqIn, g);
        g.gridx = 1; form.add(reqOut, g);
        r++;
        g.gridx = 0; g.gridy = r++; g.gridwidth = 2; form.add(lbl("Requested Status"), g);
        g.gridy = r++; form.add(reqStatus, g);
        g.gridy = r++; form.add(lbl("Reason *"), g);
        g.gridy = r; g.fill = GridBagConstraints.BOTH; g.weighty = 1.0; form.add(reasonScroll, g);
        root.add(form, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        footer.setOpaque(false);
        JButton cancelBtn = UiButtons.secondary("Cancel");
        cancelBtn.addActionListener(e -> dialog.dispose());
        JButton submitBtn = UiButtons.primary("Submit Request");
        submitBtn.addActionListener(e -> {
            int idx = recordCombo.getSelectedIndex();
            if (idx < 0 || reasonArea.getText().trim().isEmpty()) {
                banner.showError("Please select a record and provide a reason.");
                return;
            }
            Attendance orig = myRecords.get(idx);
            AttendanceCorrection c = new AttendanceCorrection();
            c.setAttendanceId(orig.getId());
            c.setNip(currentUser.getNip());
            c.setCurrentClockIn(orig.getClockIn());
            c.setCurrentClockOut(orig.getClockOut());
            c.setCurrentStatus(orig.getStatus());
            c.setRequestedClockIn(reqIn.getText().trim());
            c.setRequestedClockOut(reqOut.getText().trim());
            c.setRequestedStatus((String) reqStatus.getSelectedItem());
            c.setReason(reasonArea.getText().trim());
            try {
                correctionStore.submit(c);
                dialog.dispose();
                refreshCorrectionTable(correctionStore.getByNip(currentUser.getNip()));
                ToastNotification.success(this, "Correction request submitted.");
            } catch (Exception ex) {
                banner.showError("Failed to submit: " + ex.getMessage());
            }
        });
        footer.add(cancelBtn);
        footer.add(submitBtn);
        root.add(footer, BorderLayout.SOUTH);

        dialog.setContentPane(root);
        dialog.getRootPane().setDefaultButton(submitBtn);
        dialog.setVisible(true);
    }

    private void loadInitialData() {
        refreshData();
    }

    private void refreshData() {
        try {
            refreshAttendanceTable(isAdmin ? store.getAll() : store.getByNip(currentUser.getNip()));
            String filter = correctionFilterCombo != null ? (String) correctionFilterCombo.getSelectedItem() : "All";
            refreshCorrectionTableByFilter(filter);
        } catch (Exception ignored) {}
    }

    private void filterAttendance() {
        String start = startDatePicker.getDateString();
        String end = endDatePicker.getDateString();
        if (!start.isEmpty() && !end.isEmpty()) {
            refreshAttendanceTable(isAdmin
                    ? store.getByDateRange(start, end)
                    : store.getByDateRangeForNip(start, end, currentUser.getNip()));
        } else {
            refreshAttendanceTable(isAdmin ? store.getAll() : store.getByNip(currentUser.getNip()));
        }
    }

    private void searchAttendance() {
        String kw = searchField.getText();
        AsyncRunner.run(
                () -> isAdmin ? store.search(kw) : store.searchByNip(kw, currentUser.getNip()),
                this::refreshAttendanceTable,
                err -> ToastNotification.error(this, "Search error: " + err.getMessage())
        );
    }

    private void refreshCorrectionTableByFilter(String filter) {
        if (filter == null) filter = "All";
        List<AttendanceCorrection> source;
        if (isAdmin) {
            source = "Pending".equals(filter) ? correctionStore.getPending() : correctionStore.getAll();
        } else {
            source = correctionStore.getByNip(currentUser.getNip());
        }
        if ("All".equals(filter) || (isAdmin && "Pending".equals(filter))) {
            refreshCorrectionTable(source);
        } else {
            List<AttendanceCorrection> filtered = new ArrayList<>();
            for (AttendanceCorrection c : source) {
                if (filter.equals(c.getStatus())) filtered.add(c);
            }
            refreshCorrectionTable(filtered);
        }
    }

    private void refreshAttendanceTable(List<Attendance> data) {
        attendanceData.clear();
        attendanceTableModel.setRowCount(0);
        for (Attendance a : data) {
            attendanceData.add(a);
            attendanceTableModel.addRow(new Object[]{
                    a.getId(),
                    a.getAttendanceDate(),
                    a.getNip(),
                    a.getStaffFullName() != null ? a.getStaffFullName() : a.getNip(),
                    nonEmpty(a.getClockIn()),
                    nonEmpty(a.getClockOut()),
                    nonEmpty(a.getStatus()),
                    nonEmpty(a.getWorkHours()),
                    a.getNotes() != null ? a.getNotes() : ""
            });
        }
        if (editAttBtn != null) editAttBtn.setEnabled(false);
        if (deleteAttBtn != null) deleteAttBtn.setEnabled(false);
    }

    private void refreshCorrectionTable(List<AttendanceCorrection> data) {
        correctionTableModel.setRowCount(0);
        for (AttendanceCorrection c : data) {
            String staffName = c.getReviewedBy() != null && c.getReviewedBy().length() > 10 ? c.getReviewedBy() : c.getNip();
            Attendance att = store.findById(Integer.parseInt(c.getAttendanceId()));
            String attDate = att != null ? att.getAttendanceDate() : "\u2014";
            correctionTableModel.addRow(new Object[]{
                    c.getId(),
                    c.getNip(),
                    staffName,
                    attDate,
                    nonEmpty(c.getCurrentClockIn()),
                    nonEmpty(c.getCurrentClockOut()),
                    nonEmpty(c.getRequestedClockIn()),
                    nonEmpty(c.getRequestedClockOut()),
                    nonEmpty(c.getRequestedStatus()),
                    c.getReason(),
                    c.getStatus() != null ? c.getStatus() : "Pending",
                    c.getRequestedAt() != null ? c.getRequestedAt().substring(0, Math.min(19, c.getRequestedAt().length())) : ""
            });
        }
        if (approveBtn != null) approveBtn.setEnabled(false);
        if (rejectBtn != null) rejectBtn.setEnabled(false);
    }

    private void exportCsv() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setSelectedFile(new File("attendance.csv"));
        if (fileChooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;

        File file = fileChooser.getSelectedFile();
        try (PrintWriter pw = new PrintWriter(file, StandardCharsets.UTF_8)) {
            pw.println("Date,NIP,Name,Clock In,Clock Out,Status,Work Hours,Notes");
            for (int i = 0; i < attendanceTableModel.getRowCount(); i++) {
                StringBuilder sb = new StringBuilder();
                for (int j = 1; j < attendanceTableModel.getColumnCount(); j++) {
                    if (sb.length() > 0) sb.append(",");
                    Object val = attendanceTableModel.getValueAt(i, j);
                    String value = val != null ? val.toString() : "";
                    if (value.contains(",") || value.contains("\"")) {
                        value = "\"" + value.replace("\"", "\"\"") + "\"";
                    }
                    sb.append(value);
                }
                pw.println(sb);
            }
            ToastNotification.success(this, "Attendance exported to " + file.getName());
        } catch (Exception ex) {
            ToastNotification.error(this, "Export failed: " + ex.getMessage());
        }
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

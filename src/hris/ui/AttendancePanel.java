package hris.ui;

import hris.model.Attendance;
import hris.model.AttendanceCorrection;
import hris.model.MasterData;
import hris.model.Staff;
import hris.store.AttendanceCorrectionStore;
import hris.store.AttendanceStore;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.io.File;
import java.io.PrintWriter;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class AttendancePanel extends javax.swing.JPanel {

    private final AttendanceStore store;
    private final AttendanceCorrectionStore correctionStore;
    private final Staff currentUser;
    private final boolean isAdmin;

    private JTabbedPane tabbedPane;

    private JTextField searchField;
    private JTable attendanceTable;
    private DefaultTableModel attendanceTableModel;
    private List<Attendance> attendanceData;
    private JTextField startDateField;
    private JTextField endDateField;

    private JComboBox<String> nipCombo;
    private JTextField clockInField;
    private JTextField clockOutField;
    private JComboBox<String> statusCombo;
    private JTextField workHoursField;
    private JTextField attDateField;
    private JTextArea notesArea;
    private JButton addBtn, saveBtn, deleteBtn, cancelBtn, exportCsvBtn;
    private JPanel formPanel;

    private JTable correctionTable;
    private DefaultTableModel correctionTableModel;
    private List<AttendanceCorrection> correctionData;
    private JComboBox<String> correctionFilterCombo;
    private JButton newRequestBtn, approveBtn, rejectBtn;

    public AttendancePanel(AttendanceStore store, AttendanceCorrectionStore correctionStore, Staff currentUser) {
        this.store = store;
        this.correctionStore = correctionStore;
        this.currentUser = currentUser;
        this.isAdmin = "Admin".equals(currentUser.getRole());
        initComponents();
        postInit();
    }

    private void postInit() {
        setLayout(new BorderLayout());

        JLabel titleLabel = new JLabel("Attendance Management");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
        titleLabel.setBorder(BorderFactory.createEmptyBorder(10, 15, 5, 15));

        tabbedPane = new JTabbedPane();
        tabbedPane.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        tabbedPane.addTab("Attendance Records", createAttendanceTab());
        tabbedPane.addTab("Correction Requests", createCorrectionTab());

        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.add(titleLabel, BorderLayout.WEST);

        add(topPanel, BorderLayout.NORTH);
        add(tabbedPane, BorderLayout.CENTER);

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                refreshData();
            }
        });

        loadInitialData();
    }

    private void loadInitialData() {
        if (isAdmin) {
            refreshAttendanceTable(store.getAll());
        } else {
            refreshAttendanceTable(store.getByNip(currentUser.getNip()));
        }
        if (isAdmin) {
            refreshCorrectionTable(correctionStore.getPending());
        } else {
            refreshCorrectionTable(correctionStore.getByNip(currentUser.getNip()));
        }
    }

    private void refreshData() {
        if (isAdmin) {
            refreshAttendanceTable(store.getAll());
        } else {
            refreshAttendanceTable(store.getByNip(currentUser.getNip()));
        }
        String filter = (String) correctionFilterCombo.getSelectedItem();
        if (filter != null) {
            refreshCorrectionTableByFilter(filter);
        } else if (isAdmin) {
            refreshCorrectionTable(correctionStore.getPending());
        } else {
            refreshCorrectionTable(correctionStore.getByNip(currentUser.getNip()));
        }
    }

    private JPanel createAttendanceTab() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(0, 15, 10, 15));

        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        topBar.add(new JLabel("Search:"));
        searchField = new JTextField(20);
        searchField.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        topBar.add(searchField);

        topBar.add(new JLabel("From:"));
        startDateField = new JTextField(10);
        startDateField.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        topBar.add(startDateField);

        topBar.add(new JLabel("To:"));
        endDateField = new JTextField(10);
        endDateField.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        topBar.add(endDateField);

        JButton filterBtn = new JButton("Filter");
        filterBtn.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        filterBtn.addActionListener(e -> filterAttendance());
        topBar.add(filterBtn);

        exportCsvBtn = new JButton("Export CSV");
        exportCsvBtn.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        exportCsvBtn.addActionListener(e -> exportCsv());
        topBar.add(exportCsvBtn);

        if (isAdmin) {
            JButton configBtn = new JButton("Office Hours");
            configBtn.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            configBtn.addActionListener(e -> openConfigDialog());
            topBar.add(configBtn);
        }

        panel.add(topBar, BorderLayout.NORTH);

        String[] columns = {"ID", "Date", "NIP", "Name", "Clock In", "Clock Out", "Status", "Work Hours", "Notes"};
        attendanceTableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        attendanceData = new ArrayList<>();

        attendanceTable = new JTable(attendanceTableModel);
        attendanceTable.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        attendanceTable.setRowHeight(24);
        attendanceTable.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        attendanceTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        attendanceTable.removeColumn(attendanceTable.getColumn("ID"));

        attendanceTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int row = attendanceTable.getSelectedRow();
                if (isAdmin) {
                    populateForm(row);
                }
            }
        });

        searchField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { searchAttendance(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { searchAttendance(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { searchAttendance(); }
        });

        JScrollPane scrollPane = new JScrollPane(attendanceTable);
        panel.add(scrollPane, BorderLayout.CENTER);

        if (isAdmin) {
            formPanel = createAttendanceForm();
            panel.add(formPanel, BorderLayout.SOUTH);
        }

        return panel;
    }

    private JPanel createAttendanceForm() {
        JPanel panel = new JPanel(new BorderLayout(5, 5));
        panel.setBorder(BorderFactory.createTitledBorder("Attendance Entry"));

        JPanel fieldsPanel = new JPanel(new java.awt.GridLayout(0, 2, 8, 4));

        JLabel empLabel = new JLabel("Employee:");
        fieldsPanel.add(empLabel);
        nipCombo = new JComboBox<>();
        nipCombo.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        for (String item : store.getAllNips()) {
            nipCombo.addItem(item);
        }
        fieldsPanel.add(nipCombo);

        JLabel dateLabel = new JLabel("Date (yyyy-MM-dd):");
        fieldsPanel.add(dateLabel);
        attDateField = new JTextField(LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd")));
        attDateField.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        fieldsPanel.add(attDateField);

        JLabel inLabel = new JLabel("Clock In (HH:mm):");
        fieldsPanel.add(inLabel);
        clockInField = new JTextField();
        clockInField.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        fieldsPanel.add(clockInField);

        JLabel outLabel = new JLabel("Clock Out (HH:mm):");
        fieldsPanel.add(outLabel);
        clockOutField = new JTextField();
        clockOutField.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        fieldsPanel.add(clockOutField);

        JLabel statusLabel = new JLabel("Status:");
        fieldsPanel.add(statusLabel);
        statusCombo = new JComboBox<>();
        statusCombo.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        for (String s : MasterData.getAttendanceStatuses()) {
            statusCombo.addItem(s);
        }
        fieldsPanel.add(statusCombo);

        JLabel hoursLabel = new JLabel("Work Hours:");
        fieldsPanel.add(hoursLabel);
        workHoursField = new JTextField();
        workHoursField.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        fieldsPanel.add(workHoursField);

        JLabel notesLabel = new JLabel("Notes:");
        notesLabel.setVerticalAlignment(JLabel.TOP);
        fieldsPanel.add(notesLabel);
        notesArea = new JTextArea(2, 20);
        notesArea.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        notesArea.setBorder(BorderFactory.createLineBorder(Color.LIGHT_GRAY));
        JScrollPane notesScroll = new JScrollPane(notesArea);
        fieldsPanel.add(notesScroll);

        panel.add(fieldsPanel, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));

        addBtn = makeRoundedButton("Add", new Color(59, 130, 246));
        saveBtn = makeRoundedButton("Save", new Color(34, 197, 94));
        deleteBtn = makeRoundedButton("Delete", new Color(239, 68, 68));
        cancelBtn = makeRoundedButton("Cancel", new Color(107, 114, 128));

        saveBtn.setEnabled(false);
        deleteBtn.setEnabled(false);

        addBtn.addActionListener(e -> {
            String selected = (String) nipCombo.getSelectedItem();
            if (selected == null || selected.trim().isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please select an employee.", "Validation", JOptionPane.WARNING_MESSAGE);
                return;
            }
            String nip = selected.split(" - ")[0];
            String dateStr = attDateField.getText().trim();
            if (dateStr.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Date is required.", "Validation", JOptionPane.WARNING_MESSAGE);
                return;
            }

            Attendance a = new Attendance(nip, dateStr);
            a.setClockIn(clockInField.getText().trim());
            a.setClockOut(clockOutField.getText().trim());
            a.setStatus((String) statusCombo.getSelectedItem());
            a.setWorkHours(workHoursField.getText().trim());
            a.setNotes(notesArea.getText().trim());
            store.add(a);
            refreshAttendanceTable(store.getAll());
            clearForm();
        });

        saveBtn.addActionListener(e -> {
            int row = attendanceTable.getSelectedRow();
            if (row < 0) return;
            int modelRow = attendanceTable.convertRowIndexToModel(row);
            String id = (String) attendanceTableModel.getValueAt(modelRow, 0);
            String selected = (String) nipCombo.getSelectedItem();
            String nip = selected != null ? selected.split(" - ")[0] : "";

            Attendance a = new Attendance();
            a.setId(id);
            a.setNip(nip);
            a.setAttendanceDate(attDateField.getText().trim());
            a.setClockIn(clockInField.getText().trim());
            a.setClockOut(clockOutField.getText().trim());
            a.setStatus((String) statusCombo.getSelectedItem());
            a.setWorkHours(workHoursField.getText().trim());
            a.setNotes(notesArea.getText().trim());
            store.update(a);
            refreshAttendanceTable(store.getAll());
            clearForm();
        });

        deleteBtn.addActionListener(e -> {
            int row = attendanceTable.getSelectedRow();
            if (row < 0) return;
            int modelRow = attendanceTable.convertRowIndexToModel(row);
            String id = (String) attendanceTableModel.getValueAt(modelRow, 0);
            int confirm = JOptionPane.showConfirmDialog(this,
                    "Delete this attendance record?", "Confirm Delete",
                    JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                store.delete(Integer.parseInt(id));
                refreshAttendanceTable(store.getAll());
                clearForm();
            }
        });

        cancelBtn.addActionListener(e -> {
            attendanceTable.clearSelection();
            clearForm();
        });

        buttonPanel.add(addBtn);
        buttonPanel.add(saveBtn);
        buttonPanel.add(deleteBtn);
        buttonPanel.add(cancelBtn);

        panel.add(buttonPanel, BorderLayout.SOUTH);

        return panel;
    }

    private JPanel createCorrectionTab() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(0, 15, 10, 15));

        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));

        topBar.add(new JLabel("Filter:"));
        correctionFilterCombo = new JComboBox<>(new String[]{"All", "Pending", "Approved", "Rejected"});
        correctionFilterCombo.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        correctionFilterCombo.addActionListener(e -> filterCorrections());
        topBar.add(correctionFilterCombo);

        if (!isAdmin) {
            newRequestBtn = makeRoundedButton("New Request", new Color(59, 130, 246));
            newRequestBtn.addActionListener(e -> openCorrectionRequestDialog());
            topBar.add(newRequestBtn);
        }

        if (isAdmin) {
            approveBtn = makeRoundedButton("Approve", new Color(34, 197, 94));
            rejectBtn = makeRoundedButton("Reject", new Color(239, 68, 68));
            approveBtn.setEnabled(false);
            rejectBtn.setEnabled(false);

            approveBtn.addActionListener(e -> {
                int row = correctionTable.getSelectedRow();
                if (row < 0) return;
                int modelRow = correctionTable.convertRowIndexToModel(row);
                String idStr = (String) correctionTableModel.getValueAt(modelRow, 0);
                String status = (String) correctionTableModel.getValueAt(modelRow, 10);
                if (!"Pending".equals(status)) {
                    JOptionPane.showMessageDialog(this, "Only pending requests can be approved.", "Info", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                int confirm = JOptionPane.showConfirmDialog(this,
                        "Approve this correction?", "Confirm Approve",
                        JOptionPane.YES_NO_OPTION);
                if (confirm == JOptionPane.YES_OPTION) {
                    correctionStore.approve(Integer.parseInt(idStr), currentUser.getNip());
                    String filter = (String) correctionFilterCombo.getSelectedItem();
                    refreshCorrectionTableByFilter(filter);
                    refreshAttendanceTable(store.getAll());
                }
            });

            rejectBtn.addActionListener(e -> {
                int row = correctionTable.getSelectedRow();
                if (row < 0) return;
                int modelRow = correctionTable.convertRowIndexToModel(row);
                String idStr = (String) correctionTableModel.getValueAt(modelRow, 0);
                String status = (String) correctionTableModel.getValueAt(modelRow, 10);
                if (!"Pending".equals(status)) {
                    JOptionPane.showMessageDialog(this, "Only pending requests can be rejected.", "Info", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                int confirm = JOptionPane.showConfirmDialog(this,
                        "Reject this correction?", "Confirm Reject",
                        JOptionPane.YES_NO_OPTION);
                if (confirm == JOptionPane.YES_OPTION) {
                    correctionStore.reject(Integer.parseInt(idStr), currentUser.getNip());
                    String filter = (String) correctionFilterCombo.getSelectedItem();
                    refreshCorrectionTableByFilter(filter);
                }
            });

            topBar.add(approveBtn);
            topBar.add(rejectBtn);
        }

        panel.add(topBar, BorderLayout.NORTH);

        String[] columns = {"ID", "NIP", "Name", "Date", "Current In", "Current Out", "Requested In", "Requested Out", "Requested Status", "Reason", "Status", "Requested At"};
        correctionTableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        correctionData = new ArrayList<>();

        correctionTable = new JTable(correctionTableModel);
        correctionTable.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        correctionTable.setRowHeight(24);
        correctionTable.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        correctionTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        correctionTable.removeColumn(correctionTable.getColumn("ID"));
        correctionTable.removeColumn(correctionTable.getColumn("NIP"));

        if (isAdmin) {
            correctionTable.getSelectionModel().addListSelectionListener(e -> {
                if (!e.getValueIsAdjusting()) {
                    int row = correctionTable.getSelectedRow();
                    if (row >= 0) {
                        int modelRow = correctionTable.convertRowIndexToModel(row);
                        String status = (String) correctionTableModel.getValueAt(modelRow, 10);
                        boolean isPending = "Pending".equals(status);
                        approveBtn.setEnabled(isPending);
                        rejectBtn.setEnabled(isPending);
                    } else {
                        approveBtn.setEnabled(false);
                        rejectBtn.setEnabled(false);
                    }
                }
            });
        }

        JScrollPane scrollPane = new JScrollPane(correctionTable);
        panel.add(scrollPane, BorderLayout.CENTER);

        return panel;
    }

    private void openCorrectionRequestDialog() {
        List<Attendance> myRecords = store.getByNip(currentUser.getNip());
        if (myRecords.isEmpty()) {
            JOptionPane.showMessageDialog(this, "You have no attendance records to correct.", "No Records", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        JPanel dialogPanel = new JPanel(new GridLayout(0, 2, 8, 6));
        dialogPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JComboBox<String> recordCombo = new JComboBox<>();
        for (Attendance a : myRecords) {
            recordCombo.addItem(a.getAttendanceDate() + " | " + (a.getClockIn() != null ? a.getClockIn() : "-") + " | " + a.getStatus());
        }

        JTextField reqClockInField = new JTextField();
        JTextField reqClockOutField = new JTextField();
        JComboBox<String> reqStatusCombo = new JComboBox<>();
        for (String s : MasterData.getAttendanceStatuses()) {
            reqStatusCombo.addItem(s);
        }
        JTextArea reasonArea = new JTextArea(3, 20);
        reasonArea.setBorder(BorderFactory.createLineBorder(Color.LIGHT_GRAY));
        JScrollPane reasonScroll = new JScrollPane(reasonArea);

        dialogPanel.add(new JLabel("Record:"));
        dialogPanel.add(recordCombo);
        dialogPanel.add(new JLabel("Requested Clock In:"));
        dialogPanel.add(reqClockInField);
        dialogPanel.add(new JLabel("Requested Clock Out:"));
        dialogPanel.add(reqClockOutField);
        dialogPanel.add(new JLabel("Requested Status:"));
        dialogPanel.add(reqStatusCombo);
        dialogPanel.add(new JLabel("Reason:"));
        dialogPanel.add(reasonScroll);

        recordCombo.addActionListener(e -> {
            int idx = recordCombo.getSelectedIndex();
            if (idx >= 0 && idx < myRecords.size()) {
                Attendance a = myRecords.get(idx);
                reqClockInField.setText(a.getClockIn() != null ? a.getClockIn() : "");
                reqClockOutField.setText(a.getClockOut() != null ? a.getClockOut() : "");
                reqStatusCombo.setSelectedItem(a.getStatus());
            }
        });
        if (recordCombo.getItemCount() > 0) {
            recordCombo.setSelectedIndex(0);
        }

        int result = JOptionPane.showConfirmDialog(this, dialogPanel, "New Correction Request",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result == JOptionPane.OK_OPTION) {
            int idx = recordCombo.getSelectedIndex();
            if (idx < 0 || reasonArea.getText().trim().isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please select a record and provide a reason.", "Validation", JOptionPane.WARNING_MESSAGE);
                return;
            }

            Attendance orig = myRecords.get(idx);
            AttendanceCorrection c = new AttendanceCorrection();
            c.setAttendanceId(orig.getId());
            c.setNip(currentUser.getNip());
            c.setCurrentClockIn(orig.getClockIn());
            c.setCurrentClockOut(orig.getClockOut());
            c.setCurrentStatus(orig.getStatus());
            c.setRequestedClockIn(reqClockInField.getText().trim());
            c.setRequestedClockOut(reqClockOutField.getText().trim());
            c.setRequestedStatus((String) reqStatusCombo.getSelectedItem());
            c.setReason(reasonArea.getText().trim());

            correctionStore.submit(c);
            refreshCorrectionTable(correctionStore.getByNip(currentUser.getNip()));
            JOptionPane.showMessageDialog(this, "Correction request submitted!", "Success", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void filterAttendance() {
        String start = startDateField.getText().trim();
        String end = endDateField.getText().trim();
        if (!start.isEmpty() && !end.isEmpty()) {
            if (isAdmin) {
                refreshAttendanceTable(store.getByDateRange(start, end));
            } else {
                refreshAttendanceTable(store.getByDateRangeForNip(start, end, currentUser.getNip()));
            }
        } else {
            if (isAdmin) {
                refreshAttendanceTable(store.getAll());
            } else {
                refreshAttendanceTable(store.getByNip(currentUser.getNip()));
            }
        }
    }

    private void searchAttendance() {
        String kw = searchField.getText();
        if (isAdmin) {
            refreshAttendanceTable(store.search(kw));
        } else {
            refreshAttendanceTable(store.searchByNip(kw, currentUser.getNip()));
        }
    }

    private void filterCorrections() {
        String filter = (String) correctionFilterCombo.getSelectedItem();
        refreshCorrectionTableByFilter(filter);
    }

    private void refreshCorrectionTableByFilter(String filter) {
        if (isAdmin) {
            if ("All".equals(filter)) {
                refreshCorrectionTable(correctionStore.getAll());
            } else if ("Pending".equals(filter)) {
                refreshCorrectionTable(correctionStore.getPending());
            } else {
                List<AttendanceCorrection> all = correctionStore.getAll();
                List<AttendanceCorrection> filtered = new ArrayList<>();
                for (AttendanceCorrection c : all) {
                    if (filter.equals(c.getStatus())) {
                        filtered.add(c);
                    }
                }
                refreshCorrectionTable(filtered);
            }
        } else {
            List<AttendanceCorrection> mine = correctionStore.getByNip(currentUser.getNip());
            if ("All".equals(filter)) {
                refreshCorrectionTable(mine);
            } else {
                List<AttendanceCorrection> filtered = new ArrayList<>();
                for (AttendanceCorrection c : mine) {
                    if (filter.equals(c.getStatus())) {
                        filtered.add(c);
                    }
                }
                refreshCorrectionTable(filtered);
            }
        }
    }

    private void refreshAttendanceTable(List<Attendance> data) {
        attendanceData.clear();
        attendanceTableModel.setRowCount(0);
        for (Attendance a : data) {
            attendanceData.add(a);
            Object[] row = new Object[]{
                a.getId(),
                a.getAttendanceDate(),
                a.getNip(),
                a.getStaffFullName() != null ? a.getStaffFullName() : a.getNip(),
                a.getClockIn() != null ? a.getClockIn() : "-",
                a.getClockOut() != null ? a.getClockOut() : "-",
                a.getStatus() != null ? a.getStatus() : "-",
                a.getWorkHours() != null ? a.getWorkHours() : "-",
                a.getNotes() != null ? a.getNotes() : ""
            };
            attendanceTableModel.addRow(row);
        }
    }

    private void refreshCorrectionTable(List<AttendanceCorrection> data) {
        correctionData.clear();
        correctionTableModel.setRowCount(0);
        for (AttendanceCorrection c : data) {
            correctionData.add(c);
            String staffName = c.getReviewedBy() != null && c.getReviewedBy().length() > 10
                    ? c.getReviewedBy() : c.getNip();
            Attendance att = store.findById(Integer.parseInt(c.getAttendanceId()));
            String attDate = att != null ? att.getAttendanceDate() : "";

            Object[] row = new Object[]{
                c.getId(),
                c.getNip(),
                staffName,
                attDate,
                c.getCurrentClockIn() != null ? c.getCurrentClockIn() : "-",
                c.getCurrentClockOut() != null ? c.getCurrentClockOut() : "-",
                c.getRequestedClockIn() != null ? c.getRequestedClockIn() : "-",
                c.getRequestedClockOut() != null ? c.getRequestedClockOut() : "-",
                c.getRequestedStatus() != null ? c.getRequestedStatus() : "-",
                c.getReason(),
                c.getStatus() != null ? c.getStatus() : "Pending",
                c.getRequestedAt() != null ? c.getRequestedAt().substring(0, Math.min(19, c.getRequestedAt().length())) : ""
            };
            correctionTableModel.addRow(row);
        }
    }

    private void populateForm(int row) {
        if (row < 0) {
            clearForm();
            return;
        }
        int modelRow = attendanceTable.convertRowIndexToModel(row);
        String id = (String) attendanceTableModel.getValueAt(modelRow, 0);

        Attendance a = null;
        for (Attendance att : attendanceData) {
            if (id.equals(att.getId())) {
                a = att;
                break;
            }
        }
        if (a == null) {
            a = store.findById(Integer.parseInt(id));
        }
        if (a == null) {
            clearForm();
            return;
        }

        for (int i = 0; i < nipCombo.getItemCount(); i++) {
            String item = nipCombo.getItemAt(i);
            if (item.startsWith(a.getNip() + " ")) {
                nipCombo.setSelectedIndex(i);
                break;
            }
        }
        attDateField.setText(a.getAttendanceDate() != null ? a.getAttendanceDate() : "");
        clockInField.setText(a.getClockIn() != null ? a.getClockIn() : "");
        clockOutField.setText(a.getClockOut() != null ? a.getClockOut() : "");
        statusCombo.setSelectedItem(a.getStatus());
        workHoursField.setText(a.getWorkHours() != null ? a.getWorkHours() : "");
        notesArea.setText(a.getNotes() != null ? a.getNotes() : "");

        saveBtn.setEnabled(true);
        deleteBtn.setEnabled(true);
    }

    private void clearForm() {
        if (nipCombo != null) nipCombo.setSelectedIndex(0);
        if (attDateField != null) attDateField.setText(LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd")));
        if (clockInField != null) clockInField.setText("");
        if (clockOutField != null) clockOutField.setText("");
        if (statusCombo != null) statusCombo.setSelectedIndex(0);
        if (workHoursField != null) workHoursField.setText("");
        if (notesArea != null) notesArea.setText("");
        if (saveBtn != null) saveBtn.setEnabled(false);
        if (deleteBtn != null) deleteBtn.setEnabled(false);
    }

    private void openConfigDialog() {
        String currentStart = store.getConfig("office_start_time");
        String currentTolerance = store.getConfig("late_tolerance_minutes");

        JPanel dialogPanel = new JPanel(new GridLayout(0, 2, 8, 6));
        dialogPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        dialogPanel.add(new JLabel("Office Start Time:"));
        JTextField startField = new JTextField(currentStart != null ? currentStart : "08:00");
        dialogPanel.add(startField);

        dialogPanel.add(new JLabel("Late Tolerance (minutes):"));
        JTextField toleranceField = new JTextField(currentTolerance != null ? currentTolerance : "15");
        dialogPanel.add(toleranceField);

        dialogPanel.add(new JLabel("(Format: HH:mm)"));
        dialogPanel.add(new JLabel(""));

        int result = JOptionPane.showConfirmDialog(this, dialogPanel,
                "Configure Office Hours", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result == JOptionPane.OK_OPTION) {
            String start = startField.getText().trim();
            String tolerance = toleranceField.getText().trim();
            if (start.isEmpty() || tolerance.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Both fields are required.", "Validation", JOptionPane.WARNING_MESSAGE);
                return;
            }
            try {
                java.time.LocalTime.parse(start);
                Integer.parseInt(tolerance);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Invalid format. Use HH:mm for time and a number for tolerance.", "Validation", JOptionPane.WARNING_MESSAGE);
                return;
            }
            store.setConfig("office_start_time", start);
            store.setConfig("late_tolerance_minutes", tolerance);
            JOptionPane.showMessageDialog(this, "Office hours updated.", "Success", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void exportCsv() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setSelectedFile(new File("attendance.csv"));
        int result = fileChooser.showSaveDialog(this);
        if (result != JFileChooser.APPROVE_OPTION) return;

        File file = fileChooser.getSelectedFile();
        try (PrintWriter pw = new PrintWriter(file, "UTF-8")) {
            pw.println("Date,NIP,Name,Clock In,Clock Out,Status,Work Hours,Notes");
            for (int i = 0; i < attendanceTableModel.getRowCount(); i++) {
                StringBuilder sb = new StringBuilder();
                for (int j = 1; j < attendanceTableModel.getColumnCount(); j++) {
                    if (sb.length() > 0) sb.append(",");
                    String value = (String) attendanceTableModel.getValueAt(i, j);
                    if (value.contains(",") || value.contains("\"")) {
                        value = "\"" + value.replace("\"", "\"\"") + "\"";
                    }
                    sb.append(value);
                }
                pw.println(sb.toString());
            }
            JOptionPane.showMessageDialog(this, "Exported to " + file.getAbsolutePath(), "Export CSV", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Export failed: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private JButton makeRoundedButton(String text, Color bgColor) {
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                g2.dispose();
                super.paintComponent(g);
            }

            @Override
            protected void paintBorder(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(bgColor.darker());
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                g2.dispose();
            }

            @Override
            public boolean isOpaque() {
                return false;
            }

            @Override
            public void updateUI() {
                super.updateUI();
                setContentAreaFilled(false);
                setFocusPainted(false);
            }
        };
        btn.setBackground(bgColor);
        btn.setForeground(Color.WHITE);
        btn.setContentAreaFilled(false);
        btn.setFocusPainted(false);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        return btn;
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

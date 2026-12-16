package hris.ui;

import com.formdev.flatlaf.FlatClientProperties;
import hris.auth.AuthService;
import hris.model.MasterData;
import hris.model.Staff;
import hris.store.StaffStore;
import hris.ui.components.*;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;

/**
 * Swiss Daylight Staff Directory: full-width table + action toolbar + dedicated Add/Edit modal dialog.
 */
public class StaffPanel extends JPanel {

    private final StaffStore store;
    private DefaultTableModel tableModel;
    private JTable staffTable;
    private JTextField searchField;
    private JLabel countLabel;
    private JButton editBtn;
    private JButton deleteBtn;
    private JButton resetPwBtn;
    private Timer searchDebounce;

    public StaffPanel() {
        this(new StaffStore());
    }

    public StaffPanel(StaffStore store) {
        this.store = store;
        buildUi();
        loadData();
    }

    private void buildUi() {
        setLayout(new BorderLayout(0, 16));
        setBackground(AppTheme.CANVAS);
        setBorder(new EmptyBorder(20, 24, 24, 24));

        // Top toolbar
        JPanel toolbar = new JPanel(new BorderLayout(12, 0));
        toolbar.setOpaque(false);

        JPanel leftTools = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        leftTools.setOpaque(false);

        searchField = new JTextField(22);
        AppStyles.styleTextField(searchField);
        searchField.setPreferredSize(new Dimension(260, 36));
        searchField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT,
                "Search name, NIP, department, email...");
        searchField.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON,
                Icons.get("search", 15, AppTheme.TEXT_MUTED));
        searchField.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);
        leftTools.add(searchField);

        countLabel = new JLabel("0 employees");
        countLabel.setFont(AppTheme.FONT_SMALL);
        countLabel.setForeground(AppTheme.TEXT_SECONDARY);
        leftTools.add(countLabel);

        toolbar.add(leftTools, BorderLayout.WEST);

        JPanel rightTools = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightTools.setOpaque(false);

        JButton exportBtn = UiButtons.secondary("Export CSV", Icons.get("download", 14, AppTheme.TEXT_SECONDARY));
        exportBtn.addActionListener(e -> exportToCsv());

        resetPwBtn = UiButtons.secondary("Reset Password", Icons.get("key", 14, AppTheme.TEXT_SECONDARY));
        resetPwBtn.setEnabled(false);
        resetPwBtn.addActionListener(e -> resetPassword());

        editBtn = UiButtons.secondary("Edit", Icons.get("edit", 14, AppTheme.TEXT_SECONDARY));
        editBtn.setEnabled(false);
        editBtn.addActionListener(e -> openEditSelected());

        deleteBtn = UiButtons.dangerOutline("Delete", Icons.get("trash", 14, AppTheme.DANGER));
        deleteBtn.setEnabled(false);
        deleteBtn.addActionListener(e -> deleteSelected());

        JButton addBtn = UiButtons.primary("Add Employee", Icons.get("plus", 15, Color.WHITE));
        addBtn.addActionListener(e -> openStaffDialog(null));

        rightTools.add(exportBtn);
        rightTools.add(resetPwBtn);
        rightTools.add(editBtn);
        rightTools.add(deleteBtn);
        rightTools.add(addBtn);

        toolbar.add(rightTools, BorderLayout.EAST);
        add(toolbar, BorderLayout.NORTH);

        // Table Card
        CardPanel tableCard = new CardPanel(new BorderLayout());
        String[] columns = {"NIP", "Name", "Position", "Department", "Status", "Gender", "Email", "Empl. Type", "Manager", "Role"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        staffTable = new JTable(tableModel);
        ModernTable.apply(staffTable);
        staffTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        staffTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);

        int[] widths = {95, 160, 140, 125, 100, 85, 200, 110, 135, 90};
        for (int i = 0; i < widths.length; i++) {
            staffTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        ModernTable.setMonoColumn(staffTable, 0);
        ModernTable.setStatusColumn(staffTable, 4);
        ModernTable.setStatusColumn(staffTable, 9);

        staffTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                boolean hasSel = staffTable.getSelectedRow() >= 0;
                editBtn.setEnabled(hasSel);
                deleteBtn.setEnabled(hasSel);
                resetPwBtn.setEnabled(hasSel);
            }
        });
        staffTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && staffTable.getSelectedRow() >= 0) {
                    openEditSelected();
                }
            }
        });

        tableCard.add(ModernTable.wrapInScrollPane(staffTable), BorderLayout.CENTER);
        add(tableCard, BorderLayout.CENTER);

        // Debounced live search
        searchDebounce = new Timer(220, e -> runSearch());
        searchDebounce.setRepeats(false);
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { searchDebounce.restart(); }
            @Override public void removeUpdate(DocumentEvent e) { searchDebounce.restart(); }
            @Override public void changedUpdate(DocumentEvent e) { searchDebounce.restart(); }
        });
    }

    private void loadData() {
        try {
            refreshTable(store.getAll());
        } catch (Exception ex) {
            countLabel.setText("Unable to load employees");
        }
    }

    private void runSearch() {
        String kw = searchField.getText();
        AsyncRunner.run(
                () -> (kw == null || kw.trim().isEmpty()) ? store.getAll() : store.search(kw),
                this::refreshTable,
                err -> ToastNotification.error(this, "Search failed: " + err.getMessage())
        );
    }

    private void refreshTable(List<Staff> staffList) {
        Map<String, String> nameByNip = new HashMap<>();
        try {
            for (Staff s : store.getAll()) {
                nameByNip.put(s.getNip().toUpperCase(), s.getFullName());
            }
        } catch (Exception ignored) {}

        tableModel.setRowCount(0);
        for (Staff s : staffList) {
            String mgrDisplay = "\u2014";
            if (s.getReportingManager() != null && !s.getReportingManager().isEmpty()) {
                mgrDisplay = nameByNip.getOrDefault(s.getReportingManager().toUpperCase(), s.getReportingManager());
            }
            tableModel.addRow(new Object[]{
                    s.getNip(),
                    s.getFullName(),
                    nvl(s.getPosition()),
                    nvl(s.getDepartment()),
                    nvl(s.getStatus()),
                    nvl(s.getGender()),
                    nvl(s.getEmail()),
                    nvl(s.getEmploymentType()),
                    mgrDisplay,
                    s.getRole() != null ? s.getRole() : "Staff"
            });
        }
        countLabel.setText(staffList.size() + (staffList.size() == 1 ? " employee" : " employees"));
        editBtn.setEnabled(false);
        deleteBtn.setEnabled(false);
        resetPwBtn.setEnabled(false);
    }

    private void openEditSelected() {
        int row = staffTable.getSelectedRow();
        if (row < 0) return;
        String nip = (String) tableModel.getValueAt(row, 0);
        Staff found = null;
        for (Staff s : store.getAll()) {
            if (s.getNip().equalsIgnoreCase(nip)) {
                found = s;
                break;
            }
        }
        if (found != null) {
            openStaffDialog(found);
        }
    }

    private void openStaffDialog(Staff existing) {
        boolean isAdd = (existing == null);
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this),
                isAdd ? "Add Employee" : "Edit Employee — " + existing.getNip(), true);
        dialog.setSize(680, 620);
        dialog.setLocationRelativeTo(this);

        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(AppTheme.SURFACE);
        root.setBorder(new EmptyBorder(20, 24, 20, 24));

        // Dialog header + banner
        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.setOpaque(false);

        JLabel titleLbl = new JLabel(isAdd ? "New Employee Record" : "Edit Employee Record");
        titleLbl.setFont(AppTheme.FONT_PAGE_TITLE);
        titleLbl.setForeground(AppTheme.TEXT_PRIMARY);
        titleLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(titleLbl);

        JLabel subLbl = new JLabel(isAdd
                ? "A temporary password will be generated automatically once created."
                : "Update employee profile, employment status, and reporting line.");
        subLbl.setFont(AppTheme.FONT_SMALL);
        subLbl.setForeground(AppTheme.TEXT_SECONDARY);
        subLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(Box.createVerticalStrut(2));
        top.add(subLbl);

        InlineBanner banner = new InlineBanner();
        banner.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(Box.createVerticalStrut(10));
        top.add(banner);
        root.add(top, BorderLayout.NORTH);

        // Form fields
        JTextField nipField = new JTextField();
        AppStyles.styleTextField(nipField);
        nipField.setEditable(isAdd);
        if (!isAdd) nipField.setBackground(AppTheme.SURFACE_SUBTLE);

        JTextField nameField = new JTextField();
        AppStyles.styleTextField(nameField);

        JTextField emailField = new JTextField();
        AppStyles.styleTextField(emailField);

        JTextField phoneField = new JTextField();
        AppStyles.styleTextField(phoneField);

        JTextField salaryField = new JTextField();
        AppStyles.styleTextField(salaryField);

        DatePickerField birthDatePicker = new DatePickerField();
        DatePickerField hireDatePicker = new DatePickerField();

        JComboBox<String> genderCombo = new JComboBox<>(MasterData.getGenders().toArray(new String[0]));
        JComboBox<String> positionCombo = new JComboBox<>(MasterData.getPositions().toArray(new String[0]));
        JComboBox<String> deptCombo = new JComboBox<>(MasterData.getDepartments().toArray(new String[0]));
        JComboBox<String> statusCombo = new JComboBox<>(MasterData.getStatuses().toArray(new String[0]));
        JComboBox<String> empTypeCombo = new JComboBox<>(MasterData.getEmploymentTypes().toArray(new String[0]));
        JComboBox<String> roleCombo = new JComboBox<>(MasterData.getRoles().toArray(new String[0]));

        JComboBox<String> managerCombo = new JComboBox<>();
        managerCombo.addItem("");
        for (Staff s : store.getStaffList()) {
            if (isAdd || !s.getNip().equalsIgnoreCase(existing.getNip())) {
                managerCombo.addItem(s.getNip() + " - " + s.getFullName());
            }
        }

        for (JComboBox<String> cb : new JComboBox[]{genderCombo, positionCombo, deptCombo, statusCombo, empTypeCombo, roleCombo, managerCombo}) {
            AppStyles.styleComboBox(cb);
        }

        JTextArea addressArea = new JTextArea(3, 20);
        AppStyles.styleTextArea(addressArea);
        JScrollPane addressScroll = new JScrollPane(addressArea);
        AppStyles.styleScrollPane(addressScroll);

        if (!isAdd) {
            nipField.setText(existing.getNip());
            nameField.setText(existing.getFullName());
            emailField.setText(nvlEmpty(existing.getEmail()));
            phoneField.setText(nvlEmpty(existing.getPhone()));
            salaryField.setText(nvlEmpty(existing.getSalary()));
            birthDatePicker.setDateString(existing.getBirthDate());
            hireDatePicker.setDateString(existing.getHireDate());
            addressArea.setText(nvlEmpty(existing.getAddress()));
            selectCombo(genderCombo, existing.getGender());
            selectCombo(positionCombo, existing.getPosition());
            selectCombo(deptCombo, existing.getDepartment());
            selectCombo(statusCombo, existing.getStatus());
            selectCombo(empTypeCombo, existing.getEmploymentType());
            selectCombo(roleCombo, existing.getRole());
            if (existing.getReportingManager() != null && !existing.getReportingManager().isEmpty()) {
                for (int i = 0; i < managerCombo.getItemCount(); i++) {
                    if (managerCombo.getItemAt(i).startsWith(existing.getReportingManager() + " - ")) {
                        managerCombo.setSelectedIndex(i);
                        break;
                    }
                }
            }
        }

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(AppTheme.SURFACE);
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(4, 6, 4, 6);
        g.weightx = 0.5;

        int r = 0;
        r = addSectionHeading(form, "PERSONAL INFORMATION", r);
        r = addPairRow(form, g, r, "NIP *", nipField, "Full Name *", nameField);
        r = addPairRow(form, g, r, "Gender", genderCombo, "Birth Date", birthDatePicker);

        r = addSectionHeading(form, "EMPLOYMENT DETAILS", r);
        r = addPairRow(form, g, r, "Department", deptCombo, "Position", positionCombo);
        r = addPairRow(form, g, r, "Employment Type", empTypeCombo, "Status", statusCombo);
        r = addPairRow(form, g, r, "Role", roleCombo, "Reporting Manager", managerCombo);
        r = addPairRow(form, g, r, "Hire Date", hireDatePicker, "Salary", salaryField);

        r = addSectionHeading(form, "CONTACT & ADDRESS", r);
        r = addPairRow(form, g, r, "Email *", emailField, "Phone", phoneField);

        g.gridx = 0; g.gridy = r++; g.gridwidth = 2; g.weightx = 1.0;
        form.add(fieldLabel("Address"), g);
        g.gridy = r; g.fill = GridBagConstraints.BOTH; g.weighty = 1.0;
        form.add(addressScroll, g);

        JScrollPane formScroll = new JScrollPane(form);
        formScroll.setBorder(BorderFactory.createEmptyBorder());
        formScroll.getViewport().setBackground(AppTheme.SURFACE);
        formScroll.getVerticalScrollBar().setUnitIncrement(12);
        root.add(formScroll, BorderLayout.CENTER);

        // Footer buttons
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, AppTheme.BORDER),
                new EmptyBorder(12, 0, 0, 0)));

        JButton cancelBtn = UiButtons.secondary("Cancel");
        cancelBtn.addActionListener(e -> dialog.dispose());

        JButton saveBtn = UiButtons.primary(isAdd ? "Create Employee" : "Save Changes");
        saveBtn.addActionListener(e -> {
            String nip = nipField.getText().trim();
            String name = nameField.getText().trim();
            String email = emailField.getText().trim();

            if (nip.isEmpty()) { banner.showError("NIP is required."); nipField.requestFocusInWindow(); return; }
            if (name.isEmpty()) { banner.showError("Full Name is required."); nameField.requestFocusInWindow(); return; }
            if (email.isEmpty()) { banner.showError("Email is required."); emailField.requestFocusInWindow(); return; }

            if (isAdd) {
                for (Staff s : store.getAll()) {
                    if (s.getNip().equalsIgnoreCase(nip)) {
                        banner.showError("NIP \"" + nip + "\" already exists.");
                        return;
                    }
                    if (email.equalsIgnoreCase(s.getEmail())) {
                        banner.showError("Email \"" + email + "\" is already registered.");
                        return;
                    }
                }
            }

            Staff staff = new Staff(nip, name);
            staff.setPosition((String) positionCombo.getSelectedItem());
            staff.setDepartment((String) deptCombo.getSelectedItem());
            staff.setEmail(email);
            staff.setPhone(phoneField.getText().trim());
            staff.setHireDate(hireDatePicker.getDateString());
            staff.setAddress(addressArea.getText().trim());
            staff.setStatus((String) statusCombo.getSelectedItem());
            staff.setGender((String) genderCombo.getSelectedItem());
            staff.setBirthDate(birthDatePicker.getDateString());
            staff.setSalary(salaryField.getText().trim());
            staff.setEmploymentType((String) empTypeCombo.getSelectedItem());
            staff.setRole((String) roleCombo.getSelectedItem());

            String manager = (String) managerCombo.getSelectedItem();
            if (manager != null && !manager.isEmpty()) {
                staff.setReportingManager(manager.split(" - ")[0]);
            }

            try {
                if (isAdd) {
                    store.add(staff);
                    String randomPassword = AuthService.generateRandomPassword();
                    store.updatePassword(nip, randomPassword);
                    dialog.dispose();
                    runSearch();
                    showPasswordDialog("Employee Created — Temporary Password", randomPassword);
                } else {
                    store.update(staff);
                    dialog.dispose();
                    runSearch();
                    ToastNotification.success(this, "Employee " + nip + " updated.");
                }
            } catch (Exception ex) {
                banner.showError("Failed to save: " + ex.getMessage());
            }
        });

        footer.add(cancelBtn);
        footer.add(saveBtn);
        root.add(footer, BorderLayout.SOUTH);

        dialog.setContentPane(root);
        dialog.getRootPane().setDefaultButton(saveBtn);
        dialog.setVisible(true);
    }

    private int addSectionHeading(JPanel form, String text, int row) {
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0; g.gridy = row; g.gridwidth = 2; g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(row == 0 ? 4 : 14, 6, 4, 6);
        JLabel lbl = new JLabel(text);
        lbl.setFont(AppTheme.FONT_CAPTION);
        lbl.setForeground(AppTheme.TEXT_MUTED);
        form.add(lbl, g);
        return row + 1;
    }

    private int addPairRow(JPanel form, GridBagConstraints g, int row,
                           String lbl1, JComponent c1, String lbl2, JComponent c2) {
        g.gridwidth = 1; g.weighty = 0; g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(4, 6, 2, 6);
        g.gridx = 0; g.gridy = row; form.add(fieldLabel(lbl1), g);
        g.gridx = 1; g.gridy = row; form.add(fieldLabel(lbl2), g);
        row++;
        g.insets = new Insets(0, 6, 6, 6);
        g.gridx = 0; g.gridy = row; form.add(c1, g);
        g.gridx = 1; g.gridy = row; form.add(c2, g);
        return row + 1;
    }

    private JLabel fieldLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(AppTheme.FONT_SMALL_BOLD);
        l.setForeground(AppTheme.TEXT_PRIMARY);
        return l;
    }

    private void deleteSelected() {
        int row = staffTable.getSelectedRow();
        if (row < 0) return;
        String nip = (String) tableModel.getValueAt(row, 0);
        String name = (String) tableModel.getValueAt(row, 1);
        int confirm = JOptionPane.showConfirmDialog(this,
                "Delete employee " + name + " (" + nip + ")? This action cannot be undone.",
                "Delete Employee", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm == JOptionPane.YES_OPTION) {
            store.delete(nip);
            runSearch();
            ToastNotification.success(this, "Employee " + nip + " removed.");
        }
    }

    private void resetPassword() {
        int row = staffTable.getSelectedRow();
        if (row < 0) return;
        String nip = (String) tableModel.getValueAt(row, 0);
        String name = (String) tableModel.getValueAt(row, 1);
        int confirm = JOptionPane.showConfirmDialog(this,
                "Generate a new temporary password for " + name + " (" + nip + ")?",
                "Reset Password", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            String newPassword = AuthService.generateRandomPassword();
            store.updatePassword(nip, newPassword);
            showPasswordDialog("Password Reset — " + nip, newPassword);
        }
    }

    private void showPasswordDialog(String title, String password) {
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), title, true);
        dialog.setSize(420, 220);
        dialog.setLocationRelativeTo(this);

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(AppTheme.SURFACE);
        root.setBorder(new EmptyBorder(20, 24, 20, 24));

        JLabel info = new JLabel("<html>Share this temporary password securely with the employee.</html>");
        info.setFont(AppTheme.FONT_BODY);
        info.setForeground(AppTheme.TEXT_SECONDARY);
        root.add(info, BorderLayout.NORTH);

        JTextField pwField = new JTextField(password);
        pwField.setEditable(false);
        pwField.setHorizontalAlignment(SwingConstants.CENTER);
        AppStyles.styleTextField(pwField);
        pwField.setFont(AppTheme.monoBold(18f));
        pwField.setBackground(AppTheme.SURFACE_SUBTLE);
        pwField.setForeground(AppTheme.TEXT_PRIMARY);
        root.add(pwField, BorderLayout.CENTER);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        JButton copyBtn = UiButtons.secondary("Copy to Clipboard");
        copyBtn.addActionListener(e -> {
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(password), null);
            copyBtn.setText("Copied");
        });
        JButton closeBtn = UiButtons.primary("Done");
        closeBtn.addActionListener(e -> dialog.dispose());
        btns.add(copyBtn);
        btns.add(closeBtn);
        root.add(btns, BorderLayout.SOUTH);

        dialog.setContentPane(root);
        dialog.setVisible(true);
    }

    private void exportToCsv() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Export Staff Directory to CSV");
        chooser.setSelectedFile(new File("staff_export.csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;

        File file = chooser.getSelectedFile();
        try (PrintWriter pw = new PrintWriter(new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8))) {
            pw.println("NIP,Full Name,Position,Department,Email,Phone,Hire Date,Address,Status,Gender,Birth Date,Salary,Employment Type,Reporting Manager,Role");
            for (Staff s : store.getAll()) {
                pw.println(escapeCsv(s.getNip()) + "," + escapeCsv(s.getFullName()) + ","
                        + escapeCsv(s.getPosition()) + "," + escapeCsv(s.getDepartment()) + ","
                        + escapeCsv(s.getEmail()) + "," + escapeCsv(s.getPhone()) + ","
                        + escapeCsv(s.getHireDate()) + "," + escapeCsv(s.getAddress()) + ","
                        + escapeCsv(s.getStatus()) + "," + escapeCsv(s.getGender()) + ","
                        + escapeCsv(s.getBirthDate()) + "," + escapeCsv(s.getSalary()) + ","
                        + escapeCsv(s.getEmploymentType()) + "," + escapeCsv(s.getReportingManager()) + ","
                        + escapeCsv(s.getRole()));
            }
            ToastNotification.success(this, "Exported staff directory to " + file.getName());
        } catch (Exception e) {
            ToastNotification.error(this, "Export failed: " + e.getMessage());
        }
    }

    private static void selectCombo(JComboBox<String> combo, String value) {
        if (value != null) combo.setSelectedItem(value);
    }

    private static String escapeCsv(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    private static String nvl(String s) {
        return (s == null || s.trim().isEmpty()) ? "\u2014" : s;
    }

    private static String nvlEmpty(String s) {
        return s == null ? "" : s;
    }
}

/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JPanel.java to edit this template
 */
package hris.ui;

import hris.auth.AuthService;
import hris.model.MasterData;
import hris.model.Staff;
import hris.store.StaffStore;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import org.jdesktop.swingx.JXDatePicker;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.Date;
import java.util.List;

public class StaffPanel extends javax.swing.JPanel {

    private StaffStore store;
    private DefaultTableModel tableModel;
    private boolean isAdding = false;

    public StaffPanel() {
        this(new StaffStore());
    }

    public StaffPanel(StaffStore store) {
        this.store = store;
        initComponents();
        postInit();
    }

    @SuppressWarnings("unchecked")
    private void postInit() {
        setupTableModel();
        setupSearch();
        setupDatePickers();
        populateDropdowns();
        styleComponents();
        setupListeners();
        refreshTable(store.getAll());
        refreshReportingManagerCombo();
    }

    private void setupTableModel() {
        String[] columns = {"NIP", "Name", "Position", "Department", "Status", "Gender", "Email", "Empl. Type", "Manager", "Role"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        jTableStaff.setModel(tableModel);
        jTableStaff.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        jTableStaff.getTableHeader().setReorderingAllowed(false);
        jTableStaff.setRowHeight(30);
        jTableStaff.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        jTableStaff.setGridColor(new Color(209, 213, 219));
        jTableStaff.setSelectionBackground(new Color(59, 130, 246));
        jTableStaff.setSelectionForeground(Color.WHITE);

        jTableStaff.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        jTableStaff.getTableHeader().setBackground(new Color(243, 244, 246));
        jTableStaff.getTableHeader().setForeground(new Color(31, 41, 55));
        jTableStaff.getTableHeader().setPreferredSize(new Dimension(jTableStaff.getTableHeader().getPreferredSize().width, 28));

        jTableStaff.getColumnModel().getColumn(0).setPreferredWidth(80);
        jTableStaff.getColumnModel().getColumn(1).setPreferredWidth(150);
        jTableStaff.getColumnModel().getColumn(2).setPreferredWidth(120);
        jTableStaff.getColumnModel().getColumn(3).setPreferredWidth(100);
        jTableStaff.getColumnModel().getColumn(4).setPreferredWidth(70);
        jTableStaff.getColumnModel().getColumn(5).setPreferredWidth(70);
        jTableStaff.getColumnModel().getColumn(6).setPreferredWidth(180);
        jTableStaff.getColumnModel().getColumn(7).setPreferredWidth(90);
        jTableStaff.getColumnModel().getColumn(8).setPreferredWidth(120);
        jTableStaff.getColumnModel().getColumn(9).setPreferredWidth(70);

        jTableStaff.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                if (!isSelected) {
                    c.setBackground(row % 2 == 0 ? Color.WHITE : new Color(249, 250, 251));
                }
                return c;
            }
        });
    }

    private void setupSearch() {
        jTextFieldSearch.putClientProperty("JTextField.placeholderText", "Search by name, NIP, department, position, email...");
    }

    private void setupDatePickers() {
        jXDatePickerHireDate.setFormats(new String[]{"yyyy-MM-dd"});
        jXDatePickerBirthDate.setFormats(new String[]{"yyyy-MM-dd"});
    }

    private void populateDropdowns() {
        jComboBoxPosition.setModel(new DefaultComboBoxModel<>(MasterData.getPositions().toArray(new String[0])));
        jComboBoxDepartment.setModel(new DefaultComboBoxModel<>(MasterData.getDepartments().toArray(new String[0])));
        jComboBoxStatus.setModel(new DefaultComboBoxModel<>(MasterData.getStatuses().toArray(new String[0])));
        jComboBoxGender.setModel(new DefaultComboBoxModel<>(MasterData.getGenders().toArray(new String[0])));
        jComboBoxEmploymentType.setModel(new DefaultComboBoxModel<>(MasterData.getEmploymentTypes().toArray(new String[0])));
        jComboBoxRole.setModel(new DefaultComboBoxModel<>(MasterData.getRoles().toArray(new String[0])));
    }

    private void styleComponents() {
        AppStyles.styleTitleLabel(jLabelTitle);
        AppStyles.styleSectionHeader(jLabelSectionPersonal);
        AppStyles.styleSectionHeader(jLabelSectionEmployment);
        AppStyles.styleSectionHeader(jLabelSectionContact);

        AppStyles.stylePrimaryButton(jButtonAdd);
        AppStyles.styleSuccessButton(jButtonSave);
        AppStyles.styleDangerButton(jButtonDelete);
        AppStyles.styleSecondaryButton(jButtonCancel);
        AppStyles.styleWarningButton(jButtonResetPassword);
        AppStyles.styleInfoButton(jButtonExport);

        AppStyles.styleTextField(jTextFieldSearch);
        AppStyles.styleTextField(jTextFieldNip);
        AppStyles.styleTextField(jTextFieldName);
        AppStyles.styleTextField(jTextFieldEmail);
        AppStyles.styleTextField(jTextFieldPhone);
        AppStyles.styleTextField(jTextFieldSalary);
        AppStyles.styleTextArea(jTextAreaAddress);
        AppStyles.styleComboBox(jComboBoxPosition);
        AppStyles.styleComboBox(jComboBoxDepartment);
        AppStyles.styleComboBox(jComboBoxStatus);
        AppStyles.styleComboBox(jComboBoxGender);
        AppStyles.styleComboBox(jComboBoxEmploymentType);
        AppStyles.styleComboBox(jComboBoxRole);
        AppStyles.styleComboBox(jComboBoxReportingManager);
        AppStyles.styleScrollPane(jScrollPaneTable);
    }

    private void setupListeners() {
        jTextFieldSearch.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) {
                refreshTable(store.search(jTextFieldSearch.getText()));
            }
        });

        jTableStaff.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && !isAdding) {
                int row = jTableStaff.getSelectedRow();
                if (row >= 0) {
                    populateFormFromRow(row);
                }
            }
        });

        jButtonAdd.addActionListener(e -> {
            clearForm();
            isAdding = true;
            jTableStaff.clearSelection();
            jTextFieldNip.setEditable(true);
        });

        jButtonSave.addActionListener(e -> saveStaff());

        jButtonDelete.addActionListener(e -> {
            int row = jTableStaff.getSelectedRow();
            if (row < 0) {
                JOptionPane.showMessageDialog(StaffPanel.this, "Please select a staff to delete.", "No Selection", JOptionPane.WARNING_MESSAGE);
                return;
            }
            String nip = (String) tableModel.getValueAt(row, 0);
            int confirm = JOptionPane.showConfirmDialog(StaffPanel.this,
                    "Are you sure you want to delete staff " + nip + "?",
                    "Confirm Delete", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                store.delete(nip);
                clearForm();
                refreshTable(store.search(jTextFieldSearch.getText()));
                refreshReportingManagerCombo();
            }
        });

        jButtonCancel.addActionListener(e -> {
            clearForm();
            isAdding = false;
            jTableStaff.clearSelection();
        });

        jButtonResetPassword.addActionListener(e -> resetPassword());
        jButtonExport.addActionListener(e -> exportToCsv());

        jTextFieldNip.setEditable(false);
    }

    private void saveStaff() {
        String nip = jTextFieldNip.getText().trim();
        String name = jTextFieldName.getText().trim();
        String email = jTextFieldEmail.getText().trim();

        if (nip.isEmpty()) {
            JOptionPane.showMessageDialog(this, "NIP is required.", "Validation Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (name.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Full Name is required.", "Validation Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (email.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Email is required.", "Validation Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (isAdding) {
            for (Staff s : store.getAll()) {
                if (s.getNip().equalsIgnoreCase(nip)) {
                    JOptionPane.showMessageDialog(this, "NIP already exists.", "Validation Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }
            }
            for (Staff s : store.getAll()) {
                if (email.equalsIgnoreCase(s.getEmail())) {
                    JOptionPane.showMessageDialog(this, "Email already exists.", "Validation Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }
            }
        }

        Staff staff = new Staff(nip, name);
        staff.setPosition((String) jComboBoxPosition.getSelectedItem());
        staff.setDepartment((String) jComboBoxDepartment.getSelectedItem());
        staff.setEmail(email);
        staff.setPhone(jTextFieldPhone.getText().trim());
        staff.setHireDate(jXDatePickerHireDate.getDate() != null ? new java.text.SimpleDateFormat("yyyy-MM-dd").format(jXDatePickerHireDate.getDate()) : "");
        staff.setAddress(jTextAreaAddress.getText().trim());
        staff.setStatus((String) jComboBoxStatus.getSelectedItem());
        staff.setGender((String) jComboBoxGender.getSelectedItem());
        staff.setBirthDate(jXDatePickerBirthDate.getDate() != null ? new java.text.SimpleDateFormat("yyyy-MM-dd").format(jXDatePickerBirthDate.getDate()) : "");
        staff.setSalary(jTextFieldSalary.getText().trim());
        staff.setEmploymentType((String) jComboBoxEmploymentType.getSelectedItem());
        staff.setRole((String) jComboBoxRole.getSelectedItem());

        String manager = (String) jComboBoxReportingManager.getSelectedItem();
        if (manager != null && !manager.isEmpty()) {
            staff.setReportingManager(manager.split(" - ")[0]);
        }

        if (isAdding) {
            store.add(staff);
            String randomPassword = AuthService.generateRandomPassword();
            store.updatePassword(nip, randomPassword);
            showPasswordDialog("User Created", randomPassword);
        } else {
            store.update(staff);
        }

        clearForm();
        isAdding = false;
        jTextFieldNip.setEditable(false);
        refreshTable(store.search(jTextFieldSearch.getText()));
        refreshReportingManagerCombo();
    }

    private void clearForm() {
        jTextFieldNip.setText("");
        jTextFieldName.setText("");
        jComboBoxPosition.setSelectedIndex(0);
        jComboBoxDepartment.setSelectedIndex(0);
        jTextFieldEmail.setText("");
        jTextFieldPhone.setText("");
        jXDatePickerHireDate.setDate(null);
        jTextAreaAddress.setText("");
        jComboBoxStatus.setSelectedIndex(0);
        jComboBoxGender.setSelectedIndex(0);
        jXDatePickerBirthDate.setDate(null);
        jTextFieldSalary.setText("");
        jComboBoxEmploymentType.setSelectedIndex(0);
        jComboBoxReportingManager.setSelectedIndex(0);
        jComboBoxRole.setSelectedIndex(0);
    }

    private void populateFormFromRow(int row) {
        String nip = (String) tableModel.getValueAt(row, 0);
        for (Staff s : store.getAll()) {
            if (s.getNip().equalsIgnoreCase(nip)) {
                jTextFieldNip.setText(s.getNip());
                jTextFieldName.setText(s.getFullName());
                setCombo(jComboBoxPosition, s.getPosition());
                setCombo(jComboBoxDepartment, s.getDepartment());
                jTextFieldEmail.setText(s.getEmail() != null ? s.getEmail() : "");
                jTextFieldPhone.setText(s.getPhone() != null ? s.getPhone() : "");
                jXDatePickerHireDate.setDate(parseDate(s.getHireDate()));
                jTextAreaAddress.setText(s.getAddress() != null ? s.getAddress() : "");
                setCombo(jComboBoxStatus, s.getStatus());
                setCombo(jComboBoxGender, s.getGender());
                jXDatePickerBirthDate.setDate(parseDate(s.getBirthDate()));
                jTextFieldSalary.setText(s.getSalary() != null ? s.getSalary() : "");
                setCombo(jComboBoxEmploymentType, s.getEmploymentType());
                setReportingManagerCombo(s.getReportingManager());
                setCombo(jComboBoxRole, s.getRole());
                break;
            }
        }
    }

    private void setCombo(JComboBox<String> combo, String value) {
        if (value != null) {
            combo.setSelectedItem(value);
        }
    }

    private void setReportingManagerCombo(String managerNip) {
        if (managerNip == null || managerNip.isEmpty()) {
            jComboBoxReportingManager.setSelectedIndex(0);
            return;
        }
        for (int i = 0; i < jComboBoxReportingManager.getItemCount(); i++) {
            String item = jComboBoxReportingManager.getItemAt(i);
            if (item.startsWith(managerNip + " - ")) {
                jComboBoxReportingManager.setSelectedIndex(i);
                return;
            }
        }
        jComboBoxReportingManager.setSelectedIndex(0);
    }

    private void refreshTable(List<Staff> staffList) {
        tableModel.setRowCount(0);
        for (Staff s : staffList) {
            String mgrDisplay = "";
            if (s.getReportingManager() != null && !s.getReportingManager().isEmpty()) {
                for (Staff m : store.getAll()) {
                    if (m.getNip().equalsIgnoreCase(s.getReportingManager())) {
                        mgrDisplay = m.getFullName();
                        break;
                    }
                }
            }
            tableModel.addRow(new Object[]{
                    s.getNip(), s.getFullName(), s.getPosition(), s.getDepartment(),
                    s.getStatus(), s.getGender(), s.getEmail(), s.getEmploymentType(), mgrDisplay,
                    s.getRole() != null ? s.getRole() : ""
            });
        }
    }

    private void refreshReportingManagerCombo() {
        String prevSelection = (String) jComboBoxReportingManager.getSelectedItem();
        jComboBoxReportingManager.removeAllItems();
        jComboBoxReportingManager.addItem("");
        for (Staff s : store.getStaffList()) {
            jComboBoxReportingManager.addItem(s.getNip() + " - " + s.getFullName());
        }
        if (prevSelection != null) {
            setReportingManagerCombo(prevSelection.startsWith("EMP") ? prevSelection.split(" - ")[0] : prevSelection);
        }
    }

    private void showPasswordDialog(String title, String password) {
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        JLabel label = new JLabel("Password generated successfully. Please share it with the user:");
        JTextField field = new JTextField(password, 20);
        field.setEditable(false);
        field.setHorizontalAlignment(JTextField.CENTER);
        field.setFont(field.getFont().deriveFont(Font.BOLD));
        JButton copyBtn = new JButton("Copy to Clipboard");
        copyBtn.addActionListener(e -> {
            java.awt.datatransfer.StringSelection ss = new java.awt.datatransfer.StringSelection(password);
            java.awt.Toolkit.getDefaultToolkit().getSystemClipboard().setContents(ss, null);
            copyBtn.setText("Copied!");
        });
        JPanel bottom = new JPanel();
        bottom.add(copyBtn);
        panel.add(label, BorderLayout.NORTH);
        panel.add(field, BorderLayout.CENTER);
        panel.add(bottom, BorderLayout.SOUTH);
        JOptionPane.showMessageDialog(this, panel, title, JOptionPane.INFORMATION_MESSAGE);
    }

    private void resetPassword() {
        int row = jTableStaff.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select a staff to reset password.", "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String nip = (String) tableModel.getValueAt(row, 0);
        String newPassword = AuthService.generateRandomPassword();
        store.updatePassword(nip, newPassword);
        showPasswordDialog("Reset Password", newPassword);
    }

    private void exportToCsv() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Export Staff to CSV");
        chooser.setSelectedFile(new java.io.File("staff_export.csv"));
        int result = chooser.showSaveDialog(this);
        if (result != JFileChooser.APPROVE_OPTION) {
            return;
        }
        java.io.File file = chooser.getSelectedFile();
        try (java.io.PrintWriter pw = new java.io.PrintWriter(new java.io.OutputStreamWriter(new java.io.FileOutputStream(file), java.nio.charset.StandardCharsets.UTF_8))) {
            pw.println("NIP,Full Name,Position,Department,Email,Phone,Hire Date,Address,Status,Gender,Birth Date,Salary,Employment Type,Reporting Manager,Role");
            for (Staff s : store.getAll()) {
                pw.println(escapeCsv(s.getNip()) + "," +
                        escapeCsv(s.getFullName()) + "," +
                        escapeCsv(s.getPosition()) + "," +
                        escapeCsv(s.getDepartment()) + "," +
                        escapeCsv(s.getEmail()) + "," +
                        escapeCsv(s.getPhone()) + "," +
                        escapeCsv(s.getHireDate()) + "," +
                        escapeCsv(s.getAddress()) + "," +
                        escapeCsv(s.getStatus()) + "," +
                        escapeCsv(s.getGender()) + "," +
                        escapeCsv(s.getBirthDate()) + "," +
                        escapeCsv(s.getSalary()) + "," +
                        escapeCsv(s.getEmploymentType()) + "," +
                        escapeCsv(s.getReportingManager()) + "," +
                        escapeCsv(s.getRole()));
            }
            JOptionPane.showMessageDialog(this, "Export completed: " + file.getAbsolutePath(), "Export Success", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Export failed: " + e.getMessage(), "Export Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private String escapeCsv(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    private Date parseDate(String dateStr) {
        if (dateStr == null || dateStr.isEmpty()) {
            return null;
        }
        try {
            return new java.text.SimpleDateFormat("yyyy-MM-dd").parse(dateStr);
        } catch (java.text.ParseException e) {
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jLabelSearch = new javax.swing.JLabel();
        jTextFieldSearch = new javax.swing.JTextField();
        jScrollPaneTable = new javax.swing.JScrollPane();
        jTableStaff = new javax.swing.JTable();
        jLabelNip = new javax.swing.JLabel();
        jTextFieldNip = new javax.swing.JTextField();
        jLabelName = new javax.swing.JLabel();
        jTextFieldName = new javax.swing.JTextField();
        jLabelPosition = new javax.swing.JLabel();
        jComboBoxPosition = new javax.swing.JComboBox<>();
        jLabelDepartment = new javax.swing.JLabel();
        jComboBoxDepartment = new javax.swing.JComboBox<>();
        jLabelEmail = new javax.swing.JLabel();
        jTextFieldEmail = new javax.swing.JTextField();
        jLabelPhone = new javax.swing.JLabel();
        jTextFieldPhone = new javax.swing.JTextField();
        jLabelHireDate = new javax.swing.JLabel();
        jXDatePickerHireDate = new org.jdesktop.swingx.JXDatePicker();
        jLabelAddress = new javax.swing.JLabel();
        jScrollPaneAddress = new javax.swing.JScrollPane();
        jTextAreaAddress = new javax.swing.JTextArea();
        jLabelStatus = new javax.swing.JLabel();
        jComboBoxStatus = new javax.swing.JComboBox<>();
        jLabelGender = new javax.swing.JLabel();
        jComboBoxGender = new javax.swing.JComboBox<>();
        jLabelBirthDate = new javax.swing.JLabel();
        jXDatePickerBirthDate = new org.jdesktop.swingx.JXDatePicker();
        jLabelSalary = new javax.swing.JLabel();
        jTextFieldSalary = new javax.swing.JTextField();
        jLabelEmploymentType = new javax.swing.JLabel();
        jComboBoxEmploymentType = new javax.swing.JComboBox<>();
        jLabelReportingManager = new javax.swing.JLabel();
        jComboBoxReportingManager = new javax.swing.JComboBox<>();
        jLabelRole = new javax.swing.JLabel();
        jComboBoxRole = new javax.swing.JComboBox<>();
        jLabelTitle = new javax.swing.JLabel();
        jLabelSectionPersonal = new javax.swing.JLabel();
        jLabelSectionEmployment = new javax.swing.JLabel();
        jLabelSectionContact = new javax.swing.JLabel();
        jButtonAdd = new javax.swing.JButton();
        jButtonSave = new javax.swing.JButton();
        jButtonDelete = new javax.swing.JButton();
        jButtonCancel = new javax.swing.JButton();
        jButtonResetPassword = new javax.swing.JButton();
        jButtonExport = new javax.swing.JButton();

        jLabelSearch.setText("Search:");

        jScrollPaneTable.setViewportView(jTableStaff);

        jLabelNip.setText("NIP *:");

        jLabelName.setText("Full Name *:");

        jLabelPosition.setText("Position:");

        jComboBoxPosition.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Item 1" }));

        jLabelDepartment.setText("Department:");

        jComboBoxDepartment.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Item 1" }));

        jLabelEmail.setText("Email *:");

        jLabelPhone.setText("Phone:");

        jLabelHireDate.setText("Hire Date:");

        jLabelAddress.setText("Address:");

        jTextAreaAddress.setColumns(20);
        jTextAreaAddress.setRows(2);
        jScrollPaneAddress.setViewportView(jTextAreaAddress);

        jLabelStatus.setText("Status:");

        jComboBoxStatus.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Item 1" }));

        jLabelGender.setText("Gender:");

        jComboBoxGender.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Item 1" }));

        jLabelBirthDate.setText("Birth Date:");

        jLabelSalary.setText("Salary:");

        jLabelEmploymentType.setText("Employment Type:");

        jComboBoxEmploymentType.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Item 1" }));

        jLabelReportingManager.setText("Reporting Manager:");

        jComboBoxReportingManager.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "" }));

        jLabelRole.setText("Role:");

        jComboBoxRole.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Item 1" }));

        jLabelTitle.setText("Staff Management");

        jLabelSectionPersonal.setText("Personal Information");

        jLabelSectionEmployment.setText("Employment Details");

        jLabelSectionContact.setText("Contact & Compensation");

        jButtonAdd.setText("Add");

        jButtonSave.setText("Save");

        jButtonDelete.setText("Delete");

        jButtonCancel.setText("Cancel");

        jButtonResetPassword.setText("Reset Pwd");

        jButtonExport.setText("Export CSV");

        // --- Inner panel for scrollable form fields ---
        jPanelFormContent = new javax.swing.JPanel();
        jScrollPaneForm = new javax.swing.JScrollPane();
        jScrollPaneForm.setViewportView(jPanelFormContent);

        javax.swing.GroupLayout formLayout = new javax.swing.GroupLayout(jPanelFormContent);
        jPanelFormContent.setLayout(formLayout);
        formLayout.setHorizontalGroup(
            formLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(formLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(formLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(jLabelSectionPersonal, javax.swing.GroupLayout.Alignment.LEADING,
                        javax.swing.GroupLayout.DEFAULT_SIZE,
                        javax.swing.GroupLayout.DEFAULT_SIZE,
                        javax.swing.GroupLayout.DEFAULT_SIZE)
                    .addGroup(formLayout.createSequentialGroup()
                        .addGroup(formLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jLabelNip)
                            .addComponent(jTextFieldNip, javax.swing.GroupLayout.DEFAULT_SIZE, 220, Short.MAX_VALUE))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(formLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jLabelGender)
                            .addComponent(jComboBoxGender, javax.swing.GroupLayout.DEFAULT_SIZE, 220, Short.MAX_VALUE)))
                    .addGroup(formLayout.createSequentialGroup()
                        .addGroup(formLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jLabelName)
                            .addComponent(jTextFieldName, javax.swing.GroupLayout.DEFAULT_SIZE, 220, Short.MAX_VALUE))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(formLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jLabelBirthDate)
                            .addComponent(jXDatePickerBirthDate, javax.swing.GroupLayout.DEFAULT_SIZE, 220, Short.MAX_VALUE)))
                    .addGroup(formLayout.createSequentialGroup()
                        .addGroup(formLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jLabelAddress)
                            .addComponent(jScrollPaneAddress, javax.swing.GroupLayout.DEFAULT_SIZE, 446, Short.MAX_VALUE)))
                    .addComponent(jLabelSectionEmployment, javax.swing.GroupLayout.Alignment.LEADING,
                        javax.swing.GroupLayout.DEFAULT_SIZE,
                        javax.swing.GroupLayout.DEFAULT_SIZE,
                        javax.swing.GroupLayout.DEFAULT_SIZE)
                    .addGroup(formLayout.createSequentialGroup()
                        .addGroup(formLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jLabelPosition)
                            .addComponent(jComboBoxPosition, javax.swing.GroupLayout.DEFAULT_SIZE, 220, Short.MAX_VALUE))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(formLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jLabelDepartment)
                            .addComponent(jComboBoxDepartment, javax.swing.GroupLayout.DEFAULT_SIZE, 220, Short.MAX_VALUE)))
                    .addGroup(formLayout.createSequentialGroup()
                        .addGroup(formLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jLabelEmploymentType)
                            .addComponent(jComboBoxEmploymentType, javax.swing.GroupLayout.DEFAULT_SIZE, 220, Short.MAX_VALUE))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(formLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jLabelRole)
                            .addComponent(jComboBoxRole, javax.swing.GroupLayout.DEFAULT_SIZE, 220, Short.MAX_VALUE)))
                    .addGroup(formLayout.createSequentialGroup()
                        .addGroup(formLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jLabelStatus)
                            .addComponent(jComboBoxStatus, javax.swing.GroupLayout.DEFAULT_SIZE, 220, Short.MAX_VALUE))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(formLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jLabelHireDate)
                            .addComponent(jXDatePickerHireDate, javax.swing.GroupLayout.DEFAULT_SIZE, 220, Short.MAX_VALUE)))
                    .addGroup(formLayout.createSequentialGroup()
                        .addGroup(formLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jLabelReportingManager)
                            .addComponent(jComboBoxReportingManager, javax.swing.GroupLayout.DEFAULT_SIZE, 446, Short.MAX_VALUE)))
                    .addComponent(jLabelSectionContact, javax.swing.GroupLayout.Alignment.LEADING,
                        javax.swing.GroupLayout.DEFAULT_SIZE,
                        javax.swing.GroupLayout.DEFAULT_SIZE,
                        javax.swing.GroupLayout.DEFAULT_SIZE)
                    .addGroup(formLayout.createSequentialGroup()
                        .addGroup(formLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jLabelEmail)
                            .addComponent(jTextFieldEmail, javax.swing.GroupLayout.DEFAULT_SIZE, 220, Short.MAX_VALUE))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(formLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jLabelPhone)
                            .addComponent(jTextFieldPhone, javax.swing.GroupLayout.DEFAULT_SIZE, 220, Short.MAX_VALUE)))
                    .addGroup(formLayout.createSequentialGroup()
                        .addGroup(formLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jLabelSalary)
                            .addComponent(jTextFieldSalary, javax.swing.GroupLayout.DEFAULT_SIZE, 220, Short.MAX_VALUE))))
                .addContainerGap())
        );
        formLayout.setVerticalGroup(
            formLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(formLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabelSectionPersonal)
                .addGap(4)
                .addGroup(formLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabelNip)
                    .addComponent(jLabelGender))
                .addGap(3)
                .addGroup(formLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jTextFieldNip, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jComboBoxGender, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(6)
                .addGroup(formLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabelName)
                    .addComponent(jLabelBirthDate))
                .addGap(3)
                .addGroup(formLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jTextFieldName, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jXDatePickerBirthDate, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(6)
                .addComponent(jLabelAddress)
                .addGap(3)
                .addComponent(jScrollPaneAddress, javax.swing.GroupLayout.PREFERRED_SIZE, 50, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(10)
                .addComponent(jLabelSectionEmployment)
                .addGap(4)
                .addGroup(formLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabelPosition)
                    .addComponent(jLabelDepartment))
                .addGap(3)
                .addGroup(formLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jComboBoxPosition, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jComboBoxDepartment, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(6)
                .addGroup(formLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabelEmploymentType)
                    .addComponent(jLabelRole))
                .addGap(3)
                .addGroup(formLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jComboBoxEmploymentType, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jComboBoxRole, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(6)
                .addGroup(formLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabelStatus)
                    .addComponent(jLabelHireDate))
                .addGap(3)
                .addGroup(formLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jComboBoxStatus, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jXDatePickerHireDate, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(6)
                .addComponent(jLabelReportingManager)
                .addGap(3)
                .addComponent(jComboBoxReportingManager, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(10)
                .addComponent(jLabelSectionContact)
                .addGap(4)
                .addGroup(formLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabelEmail)
                    .addComponent(jLabelPhone))
                .addGap(3)
                .addGroup(formLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jTextFieldEmail, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jTextFieldPhone, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(6)
                .addComponent(jLabelSalary)
                .addGap(3)
                .addComponent(jTextFieldSalary, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap())
        );

        // --- Main layout ---
        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabelTitle, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(jLabelSearch)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jTextFieldSearch))
                    .addComponent(jScrollPaneTable, javax.swing.GroupLayout.DEFAULT_SIZE, 200, Short.MAX_VALUE)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(jScrollPaneForm, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jButtonAdd, javax.swing.GroupLayout.PREFERRED_SIZE, 100, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jButtonSave, javax.swing.GroupLayout.PREFERRED_SIZE, 100, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jButtonDelete, javax.swing.GroupLayout.PREFERRED_SIZE, 100, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jButtonCancel, javax.swing.GroupLayout.PREFERRED_SIZE, 100, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jButtonResetPassword, javax.swing.GroupLayout.PREFERRED_SIZE, 100, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jButtonExport, javax.swing.GroupLayout.PREFERRED_SIZE, 100, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addGap(0, 0, Short.MAX_VALUE)))
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabelTitle)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabelSearch)
                    .addComponent(jTextFieldSearch, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPaneTable, javax.swing.GroupLayout.DEFAULT_SIZE, 300, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jScrollPaneForm, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(jButtonAdd)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jButtonSave)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jButtonDelete)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jButtonCancel)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jButtonResetPassword)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jButtonExport)))
                .addContainerGap())
        );
    }// </editor-fold>//GEN-END:initComponents

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton jButtonAdd;
    private javax.swing.JButton jButtonCancel;
    private javax.swing.JButton jButtonDelete;
    private javax.swing.JButton jButtonExport;
    private javax.swing.JButton jButtonResetPassword;
    private javax.swing.JButton jButtonSave;
    private javax.swing.JComboBox<String> jComboBoxDepartment;
    private javax.swing.JComboBox<String> jComboBoxEmploymentType;
    private javax.swing.JComboBox<String> jComboBoxGender;
    private javax.swing.JComboBox<String> jComboBoxPosition;
    private javax.swing.JComboBox<String> jComboBoxReportingManager;
    private javax.swing.JComboBox<String> jComboBoxRole;
    private javax.swing.JComboBox<String> jComboBoxStatus;
    private javax.swing.JLabel jLabelAddress;
    private javax.swing.JLabel jLabelBirthDate;
    private javax.swing.JLabel jLabelDepartment;
    private javax.swing.JLabel jLabelEmail;
    private javax.swing.JLabel jLabelEmploymentType;
    private javax.swing.JLabel jLabelGender;
    private javax.swing.JLabel jLabelHireDate;
    private javax.swing.JLabel jLabelName;
    private javax.swing.JLabel jLabelNip;
    private javax.swing.JLabel jLabelPhone;
    private javax.swing.JLabel jLabelPosition;
    private javax.swing.JLabel jLabelReportingManager;
    private javax.swing.JLabel jLabelRole;
    private javax.swing.JLabel jLabelSalary;
    private javax.swing.JLabel jLabelSearch;
    private javax.swing.JLabel jLabelSectionContact;
    private javax.swing.JLabel jLabelSectionEmployment;
    private javax.swing.JLabel jLabelSectionPersonal;
    private javax.swing.JLabel jLabelStatus;
    private javax.swing.JLabel jLabelTitle;
    private javax.swing.JPanel jPanelFormContent;
    private javax.swing.JScrollPane jScrollPaneAddress;
    private javax.swing.JScrollPane jScrollPaneForm;
    private javax.swing.JScrollPane jScrollPaneTable;
    private javax.swing.JTable jTableStaff;
    private javax.swing.JTextArea jTextAreaAddress;
    private javax.swing.JTextField jTextFieldEmail;
    private javax.swing.JTextField jTextFieldName;
    private javax.swing.JTextField jTextFieldNip;
    private javax.swing.JTextField jTextFieldPhone;
    private javax.swing.JTextField jTextFieldSalary;
    private javax.swing.JTextField jTextFieldSearch;
    private org.jdesktop.swingx.JXDatePicker jXDatePickerBirthDate;
    private org.jdesktop.swingx.JXDatePicker jXDatePickerHireDate;
    // End of variables declaration//GEN-END:variables
}

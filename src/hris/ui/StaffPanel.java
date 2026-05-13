/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JPanel.java to edit this template
 */
package hris.ui;

import hris.model.MasterData;
import hris.model.Staff;
import hris.store.StaffStore;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import org.jdesktop.swingx.JXDatePicker;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.Date;
import java.util.List;

/**
 *
 * @author User
 */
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
        jTableStaff.setRowHeight(22);

        jTextFieldSearch.putClientProperty("JTextField.placeholderText", "Search by name, NIP, department, position, username...");

        jXDatePickerHireDate.setFormats(new String[]{"yyyy-MM-dd"});
        jXDatePickerBirthDate.setFormats(new String[]{"yyyy-MM-dd"});

        jComboBoxPosition.setModel(new DefaultComboBoxModel<>(MasterData.getPositions().toArray(new String[0])));
        jComboBoxDepartment.setModel(new DefaultComboBoxModel<>(MasterData.getDepartments().toArray(new String[0])));
        jComboBoxStatus.setModel(new DefaultComboBoxModel<>(MasterData.getStatuses().toArray(new String[0])));
        jComboBoxGender.setModel(new DefaultComboBoxModel<>(MasterData.getGenders().toArray(new String[0])));
        jComboBoxEmploymentType.setModel(new DefaultComboBoxModel<>(MasterData.getEmploymentTypes().toArray(new String[0])));
        jComboBoxRole.setModel(new DefaultComboBoxModel<>(MasterData.getRoles().toArray(new String[0])));

        applyRoundedButtonStyle(jButtonAdd, new java.awt.Color(59, 130, 246));
        applyRoundedButtonStyle(jButtonSave, new java.awt.Color(34, 197, 94));
        applyRoundedButtonStyle(jButtonDelete, new java.awt.Color(239, 68, 68));
        applyRoundedButtonStyle(jButtonCancel, new java.awt.Color(107, 114, 128));
        applyRoundedButtonStyle(jButtonResetPassword, new java.awt.Color(245, 158, 11));
        applyRoundedButtonStyle(jButtonExport, new java.awt.Color(99, 102, 241));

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
        refreshTable(store.getAll());
    }

    private void applyRoundedButtonStyle(JButton btn, java.awt.Color bgColor) {
        btn.setBackground(bgColor);
        btn.setForeground(java.awt.Color.WHITE);
        btn.setContentAreaFilled(false);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setOpaque(false);
        btn.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 12));
        btn.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
            @Override
            public void paint(java.awt.Graphics g, javax.swing.JComponent c) {
                java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(bgColor);
                g2.fillRoundRect(0, 0, c.getWidth() - 1, c.getHeight() - 1, 10, 10);
                g2.setColor(bgColor.darker());
                g2.drawRoundRect(0, 0, c.getWidth() - 1, c.getHeight() - 1, 10, 10);
                g2.dispose();
                super.paint(g, c);
            }
        });
    }

    private void saveStaff() {
        String nip = jTextFieldNip.getText().trim();
        String name = jTextFieldName.getText().trim();

        if (nip.isEmpty()) {
            JOptionPane.showMessageDialog(this, "NIP is required.", "Validation Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (name.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Full Name is required.", "Validation Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (isAdding) {
            for (Staff s : store.getAll()) {
                if (s.getNip().equalsIgnoreCase(nip)) {
                    JOptionPane.showMessageDialog(this, "NIP already exists.", "Validation Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }
            }
        }

        Staff staff = new Staff(nip, name);
        staff.setPosition((String) jComboBoxPosition.getSelectedItem());
        staff.setDepartment((String) jComboBoxDepartment.getSelectedItem());
        staff.setEmail(jTextFieldEmail.getText().trim());
        staff.setPhone(jTextFieldPhone.getText().trim());
        staff.setHireDate(jXDatePickerHireDate.getDate() != null ? new java.text.SimpleDateFormat("yyyy-MM-dd").format(jXDatePickerHireDate.getDate()) : "");
        staff.setAddress(jTextAreaAddress.getText().trim());
        staff.setStatus((String) jComboBoxStatus.getSelectedItem());
        staff.setGender((String) jComboBoxGender.getSelectedItem());
        staff.setBirthDate(jXDatePickerBirthDate.getDate() != null ? new java.text.SimpleDateFormat("yyyy-MM-dd").format(jXDatePickerBirthDate.getDate()) : "");
        staff.setSalary(jTextFieldSalary.getText().trim());
        staff.setEmploymentType((String) jComboBoxEmploymentType.getSelectedItem());
        staff.setUsername(jTextFieldUsername.getText().trim());
        staff.setRole((String) jComboBoxRole.getSelectedItem());

        String manager = (String) jComboBoxReportingManager.getSelectedItem();
        if (manager != null && !manager.isEmpty()) {
            staff.setReportingManager(manager.split(" - ")[0]);
        }

        if (isAdding) {
            store.add(staff);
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
        jTextFieldUsername.setText("");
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
                jTextFieldUsername.setText(s.getUsername() != null ? s.getUsername() : "");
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

    private void resetPassword() {
        int row = jTableStaff.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select a staff to reset password.", "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String nip = (String) tableModel.getValueAt(row, 0);
        String newPassword = JOptionPane.showInputDialog(this, "Enter new password for " + nip + ":", "Reset Password", JOptionPane.PLAIN_MESSAGE);
        if (newPassword != null && !newPassword.trim().isEmpty()) {
            store.updatePassword(nip, newPassword.trim());
            JOptionPane.showMessageDialog(this, "Password updated successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
        }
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
            pw.println("NIP,Full Name,Position,Department,Email,Phone,Hire Date,Address,Status,Gender,Birth Date,Salary,Employment Type,Reporting Manager,Username,Role");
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
                        escapeCsv(s.getUsername()) + "," +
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

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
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
        jLabelUsername = new javax.swing.JLabel();
        jTextFieldUsername = new javax.swing.JTextField();
        jLabelRole = new javax.swing.JLabel();
        jComboBoxRole = new javax.swing.JComboBox<>();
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

        jLabelEmail.setText("Email:");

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

        jLabelUsername.setText("Username:");

        jLabelRole.setText("Role:");

        jComboBoxRole.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Item 1" }));

        jButtonAdd.setText("Add");

        jButtonSave.setText("Save");

        jButtonDelete.setText("Delete");

        jButtonCancel.setText("Cancel");

        jButtonResetPassword.setText("Reset Pwd");

        jButtonExport.setText("Export CSV");

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jScrollPaneTable)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(jLabelSearch)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(jTextFieldSearch))
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(layout.createSequentialGroup()
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(jLabelNip)
                                    .addComponent(jTextFieldNip, javax.swing.GroupLayout.PREFERRED_SIZE, 220, javax.swing.GroupLayout.PREFERRED_SIZE))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(jLabelAddress)
                                    .addComponent(jScrollPaneAddress, javax.swing.GroupLayout.PREFERRED_SIZE, 220, javax.swing.GroupLayout.PREFERRED_SIZE)))
                            .addGroup(layout.createSequentialGroup()
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(jLabelName)
                                    .addComponent(jTextFieldName, javax.swing.GroupLayout.PREFERRED_SIZE, 220, javax.swing.GroupLayout.PREFERRED_SIZE))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(jLabelStatus)
                                    .addComponent(jComboBoxStatus, javax.swing.GroupLayout.PREFERRED_SIZE, 220, javax.swing.GroupLayout.PREFERRED_SIZE)))
                            .addGroup(layout.createSequentialGroup()
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(jLabelPosition)
                                    .addComponent(jComboBoxPosition, javax.swing.GroupLayout.PREFERRED_SIZE, 220, javax.swing.GroupLayout.PREFERRED_SIZE))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(jLabelGender)
                                    .addComponent(jComboBoxGender, javax.swing.GroupLayout.PREFERRED_SIZE, 220, javax.swing.GroupLayout.PREFERRED_SIZE)))
                            .addGroup(layout.createSequentialGroup()
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(jLabelDepartment)
                                    .addComponent(jComboBoxDepartment, javax.swing.GroupLayout.PREFERRED_SIZE, 220, javax.swing.GroupLayout.PREFERRED_SIZE))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(jLabelBirthDate)
                                    .addComponent(jXDatePickerBirthDate, javax.swing.GroupLayout.PREFERRED_SIZE, 220, javax.swing.GroupLayout.PREFERRED_SIZE)))
                            .addGroup(layout.createSequentialGroup()
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(jLabelEmail)
                                    .addComponent(jTextFieldEmail, javax.swing.GroupLayout.PREFERRED_SIZE, 220, javax.swing.GroupLayout.PREFERRED_SIZE))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(jLabelSalary)
                                    .addComponent(jTextFieldSalary, javax.swing.GroupLayout.PREFERRED_SIZE, 220, javax.swing.GroupLayout.PREFERRED_SIZE)))
                            .addGroup(layout.createSequentialGroup()
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(jLabelPhone)
                                    .addComponent(jTextFieldPhone, javax.swing.GroupLayout.PREFERRED_SIZE, 220, javax.swing.GroupLayout.PREFERRED_SIZE))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(jLabelHireDate)
                                    .addComponent(jXDatePickerHireDate, javax.swing.GroupLayout.PREFERRED_SIZE, 220, javax.swing.GroupLayout.PREFERRED_SIZE)))
                            .addGroup(layout.createSequentialGroup()
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(jLabelEmploymentType)
                                    .addComponent(jComboBoxEmploymentType, javax.swing.GroupLayout.PREFERRED_SIZE, 220, javax.swing.GroupLayout.PREFERRED_SIZE))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(jLabelReportingManager)
                                    .addComponent(jComboBoxReportingManager, javax.swing.GroupLayout.PREFERRED_SIZE, 220, javax.swing.GroupLayout.PREFERRED_SIZE)))
                            .addGroup(layout.createSequentialGroup()
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(jLabelUsername)
                                    .addComponent(jTextFieldUsername, javax.swing.GroupLayout.PREFERRED_SIZE, 220, javax.swing.GroupLayout.PREFERRED_SIZE))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(jLabelRole)
                                    .addComponent(jComboBoxRole, javax.swing.GroupLayout.PREFERRED_SIZE, 220, javax.swing.GroupLayout.PREFERRED_SIZE))))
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
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabelSearch)
                    .addComponent(jTextFieldSearch, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPaneTable, javax.swing.GroupLayout.DEFAULT_SIZE, 200, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jLabelNip)
                            .addComponent(jLabelAddress))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jTextFieldNip, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jScrollPaneAddress, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jLabelName)
                            .addComponent(jLabelStatus))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jTextFieldName, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jComboBoxStatus, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jLabelPosition)
                            .addComponent(jLabelGender))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jComboBoxPosition, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jComboBoxGender, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jLabelDepartment)
                            .addComponent(jLabelBirthDate))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jComboBoxDepartment, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jXDatePickerBirthDate, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jLabelEmail)
                            .addComponent(jLabelSalary))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jTextFieldEmail, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jTextFieldSalary, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jLabelPhone)
                            .addComponent(jLabelHireDate))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jTextFieldPhone, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jXDatePickerHireDate, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jLabelEmploymentType)
                            .addComponent(jLabelReportingManager))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jComboBoxEmploymentType, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jComboBoxReportingManager, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jLabelUsername)
                            .addComponent(jLabelRole))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(jTextFieldUsername, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jComboBoxRole, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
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
    private javax.swing.JLabel jLabelStatus;
    private javax.swing.JLabel jLabelUsername;
    private javax.swing.JScrollPane jScrollPaneAddress;
    private javax.swing.JScrollPane jScrollPaneTable;
    private javax.swing.JTable jTableStaff;
    private javax.swing.JTextArea jTextAreaAddress;
    private javax.swing.JTextField jTextFieldEmail;
    private javax.swing.JTextField jTextFieldName;
    private javax.swing.JTextField jTextFieldNip;
    private javax.swing.JTextField jTextFieldPhone;
    private javax.swing.JTextField jTextFieldSalary;
    private javax.swing.JTextField jTextFieldSearch;
    private javax.swing.JTextField jTextFieldUsername;
    private org.jdesktop.swingx.JXDatePicker jXDatePickerBirthDate;
    private org.jdesktop.swingx.JXDatePicker jXDatePickerHireDate;
    // End of variables declaration//GEN-END:variables
}

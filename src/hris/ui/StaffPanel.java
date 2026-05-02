package hris.ui;

import hris.model.MasterData;
import hris.model.Staff;
import hris.store.StaffStore;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import org.jdesktop.swingx.JXDatePicker;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.Date;
import java.util.List;

public class StaffPanel extends JPanel {

    private final StaffStore store;
    private final DefaultTableModel tableModel;
    private final JTable table;
    private final JTextField searchField;
    private final JTextField nipField, nameField, emailField, phoneField;
    private final JTextField salaryField;
    private final JXDatePicker hireDatePicker, birthDatePicker;
    private final JTextArea addressArea;
    private final JComboBox<String> positionCombo, departmentCombo, statusCombo;
    private final JComboBox<String> genderCombo, employmentTypeCombo, reportingManagerCombo;
    private final JButton addBtn, saveBtn, deleteBtn, cancelBtn;

    private boolean isAdding = false;

    public StaffPanel(StaffStore store) {
        this.store = store;
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // === Top: Search bar ===
        JPanel topPanel = new JPanel(new BorderLayout());
        searchField = new JTextField();
        searchField.putClientProperty("JTextField.placeholderText", "Search by name, NIP, department, position...");
        topPanel.add(new JLabel("Search: "), BorderLayout.WEST);
        topPanel.add(searchField, BorderLayout.CENTER);
        add(topPanel, BorderLayout.NORTH);

        // === Center: Table ===
        String[] columns = {"NIP", "Name", "Position", "Department", "Status", "Gender", "Email", "Empl. Type", "Manager"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setReorderingAllowed(false);
        table.setRowHeight(22);
        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setPreferredSize(new Dimension(800, 250));
        add(tableScroll, BorderLayout.CENTER);

        // === Bottom: Form + Buttons ===
        JPanel bottomPanel = new JPanel(new BorderLayout(10, 0));

        // Form panel — two columns
        JPanel formPanel = new JPanel(new GridLayout(7, 2, 8, 4));
        formPanel.setBorder(BorderFactory.createTitledBorder("Staff Details"));

        nipField = createField(formPanel, "NIP *");
        addressArea = new JTextArea(2, 20);
        JScrollPane addrScroll = new JScrollPane(addressArea);
        formPanel.add(createLabeledPanel("Address", addrScroll));

        nameField = createField(formPanel, "Full Name *");
        statusCombo = createCombo(formPanel, "Status", MasterData.getStatuses());

        positionCombo = createCombo(formPanel, "Position", MasterData.getPositions());
        genderCombo = createCombo(formPanel, "Gender", MasterData.getGenders());

        departmentCombo = createCombo(formPanel, "Department", MasterData.getDepartments());
        birthDatePicker = createDatePicker(formPanel, "Birth Date");

        emailField = createField(formPanel, "Email");
        salaryField = createField(formPanel, "Salary");

        phoneField = createField(formPanel, "Phone");
        hireDatePicker = createDatePicker(formPanel, "Hire Date");

        employmentTypeCombo = createCombo(formPanel, "Employment Type", MasterData.getEmploymentTypes());
        reportingManagerCombo = createCombo(formPanel, "Reporting Manager", new String[]{});
        refreshReportingManagerCombo();

        bottomPanel.add(formPanel, BorderLayout.CENTER);

        // Button panel
        JPanel buttonPanel = new JPanel(new GridLayout(4, 1, 4, 4));
        buttonPanel.setPreferredSize(new Dimension(100, 0));

        addBtn = makeRoundedButton("Add", new Color(59, 130, 246));
        saveBtn = makeRoundedButton("Save", new Color(34, 197, 94));
        deleteBtn = makeRoundedButton("Delete", new Color(239, 68, 68));
        cancelBtn = makeRoundedButton("Cancel", new Color(107, 114, 128));

        buttonPanel.add(addBtn);
        buttonPanel.add(saveBtn);
        buttonPanel.add(deleteBtn);
        buttonPanel.add(cancelBtn);

        bottomPanel.add(buttonPanel, BorderLayout.EAST);
        add(bottomPanel, BorderLayout.SOUTH);

        // === Event handlers ===
        searchField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) {
                refreshTable(store.search(searchField.getText()));
            }
        });

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && !isAdding) {
                int row = table.getSelectedRow();
                if (row >= 0) {
                    populateFormFromRow(row);
                }
            }
        });

        addBtn.addActionListener(e -> {
            clearForm();
            isAdding = true;
            table.clearSelection();
            nipField.setEditable(true);
        });

        saveBtn.addActionListener(e -> saveStaff());

        deleteBtn.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row < 0) {
                JOptionPane.showMessageDialog(this, "Please select a staff to delete.", "No Selection", JOptionPane.WARNING_MESSAGE);
                return;
            }
            String nip = (String) tableModel.getValueAt(row, 0);
            int confirm = JOptionPane.showConfirmDialog(this,
                    "Are you sure you want to delete staff " + nip + "?",
                    "Confirm Delete", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                store.delete(nip);
                clearForm();
                refreshTable(store.search(searchField.getText()));
                refreshReportingManagerCombo();
            }
        });

        cancelBtn.addActionListener(e -> {
            clearForm();
            isAdding = false;
            table.clearSelection();
        });

        // Initial state
        nipField.setEditable(false);
        refreshTable(store.getAll());
    }

    private void saveStaff() {
        String nip = nipField.getText().trim();
        String name = nameField.getText().trim();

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
        staff.setPosition((String) positionCombo.getSelectedItem());
        staff.setDepartment((String) departmentCombo.getSelectedItem());
        staff.setEmail(emailField.getText().trim());
        staff.setPhone(phoneField.getText().trim());
        staff.setHireDate(hireDatePicker.getDate() != null ? new java.text.SimpleDateFormat("yyyy-MM-dd").format(hireDatePicker.getDate()) : "");
        staff.setAddress(addressArea.getText().trim());
        staff.setStatus((String) statusCombo.getSelectedItem());
        staff.setGender((String) genderCombo.getSelectedItem());
        staff.setBirthDate(birthDatePicker.getDate() != null ? new java.text.SimpleDateFormat("yyyy-MM-dd").format(birthDatePicker.getDate()) : "");
        staff.setSalary(salaryField.getText().trim());
        staff.setEmploymentType((String) employmentTypeCombo.getSelectedItem());

        String manager = (String) reportingManagerCombo.getSelectedItem();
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
        nipField.setEditable(false);
        refreshTable(store.search(searchField.getText()));
        refreshReportingManagerCombo();
    }

    private void clearForm() {
        nipField.setText("");
        nameField.setText("");
        positionCombo.setSelectedIndex(0);
        departmentCombo.setSelectedIndex(0);
        emailField.setText("");
        phoneField.setText("");
        hireDatePicker.setDate(null);
        addressArea.setText("");
        statusCombo.setSelectedIndex(0);
        genderCombo.setSelectedIndex(0);
        birthDatePicker.setDate(null);
        salaryField.setText("");
        employmentTypeCombo.setSelectedIndex(0);
        reportingManagerCombo.setSelectedIndex(0);
    }

    private void populateFormFromRow(int row) {
        String nip = (String) tableModel.getValueAt(row, 0);
        for (Staff s : store.getAll()) {
            if (s.getNip().equalsIgnoreCase(nip)) {
                nipField.setText(s.getNip());
                nameField.setText(s.getFullName());
                setCombo(positionCombo, s.getPosition());
                setCombo(departmentCombo, s.getDepartment());
                emailField.setText(s.getEmail() != null ? s.getEmail() : "");
                phoneField.setText(s.getPhone() != null ? s.getPhone() : "");
                hireDatePicker.setDate(parseDate(s.getHireDate()));
                addressArea.setText(s.getAddress() != null ? s.getAddress() : "");
                setCombo(statusCombo, s.getStatus());
                setCombo(genderCombo, s.getGender());
                birthDatePicker.setDate(parseDate(s.getBirthDate()));
                salaryField.setText(s.getSalary() != null ? s.getSalary() : "");
                setCombo(employmentTypeCombo, s.getEmploymentType());
                setReportingManagerCombo(s.getReportingManager());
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
            reportingManagerCombo.setSelectedIndex(0);
            return;
        }
        for (int i = 0; i < reportingManagerCombo.getItemCount(); i++) {
            String item = reportingManagerCombo.getItemAt(i);
            if (item.startsWith(managerNip + " - ")) {
                reportingManagerCombo.setSelectedIndex(i);
                return;
            }
        }
        reportingManagerCombo.setSelectedIndex(0);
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
                    s.getStatus(), s.getGender(), s.getEmail(), s.getEmploymentType(), mgrDisplay
            });
        }
    }

    private void refreshReportingManagerCombo() {
        String prevSelection = (String) reportingManagerCombo.getSelectedItem();
        reportingManagerCombo.removeAllItems();
        reportingManagerCombo.addItem("");
        for (Staff s : store.getStaffList()) {
            reportingManagerCombo.addItem(s.getNip() + " - " + s.getFullName());
        }
        if (prevSelection != null) {
            setReportingManagerCombo(prevSelection.startsWith("EMP") ? prevSelection.split(" - ")[0] : prevSelection);
        }
    }

    private JTextField createField(JPanel panel, String label) {
        JPanel p = new JPanel(new BorderLayout(4, 2));
        p.add(new JLabel(label + ":"), BorderLayout.NORTH);
        JTextField field = new JTextField();
        p.add(field, BorderLayout.CENTER);
        panel.add(p);
        return field;
    }

    private JComboBox<String> createCombo(JPanel panel, String label, String[] items) {
        JPanel p = new JPanel(new BorderLayout(4, 2));
        p.add(new JLabel(label + ":"), BorderLayout.NORTH);
        JComboBox<String> combo = new JComboBox<>(items);
        p.add(combo, BorderLayout.CENTER);
        panel.add(p);
        return combo;
    }

    private JComboBox<String> createCombo(JPanel panel, String label, List<String> items) {
        return createCombo(panel, label, items.toArray(new String[0]));
    }

    private JPanel createLabeledPanel(String label, JComponent comp) {
        JPanel p = new JPanel(new BorderLayout(4, 2));
        p.add(new JLabel(label + ":"), BorderLayout.NORTH);
        p.add(comp, BorderLayout.CENTER);
        return p;
    }

    private JXDatePicker createDatePicker(JPanel panel, String label) {
        JPanel p = new JPanel(new BorderLayout(4, 2));
        p.add(new JLabel(label + ":"), BorderLayout.NORTH);
        JXDatePicker picker = new JXDatePicker();
        picker.setFormats(new String[]{"yyyy-MM-dd"});
        p.add(picker, BorderLayout.CENTER);
        panel.add(p);
        return picker;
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

    private JButton makeRoundedButton(String text, Color bgColor) {
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(bgColor);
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
        btn.setHorizontalTextPosition(SwingConstants.CENTER);
        return btn;
    }
}
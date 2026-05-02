# HRIS Data Staff Module — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build the HRIS Swing dashboard with sidebar navigation, the Data Staff module (table + form with 14 fields, CRUD, search), and placeholder panels for remaining modules.

**Architecture:** Modular panels — each module is a `JPanel` subclass swapped via CardLayout. Sidebar navigation with JButton list. In-memory storage via `StaffStore` (ArrayList). Master data held in `MasterData` static lists.

**Tech Stack:** Java 23, Swing, Apache Ant, zero external dependencies (tests use plain `assert` in main method).

---

## File Structure

```
src/hris/
├── HRISDashboard.java          Main JFrame — sidebar + CardLayout
├── model/
│   ├── Staff.java              Staff POJO (14 fields)
│   └── MasterData.java         Static master data lists
├── store/
│   └── StaffStore.java         In-memory CRUD + search + seed data
└── ui/
    ├── StaffPanel.java         Data Staff module (table + form)
    ├── AttendancePanel.java    Placeholder
    ├── LeavePanel.java         Placeholder
    ├── OvertimePanel.java      Placeholder
    └── ApprovalPanel.java      Placeholder

test/hris/
└── StaffStoreTest.java         Unit tests for StaffStore
```

---

### Task 1: Staff Model

**Files:**
- Create: `src/hris/model/Staff.java`

- [ ] **Step 1: Write Staff POJO with all 14 fields**

```java
package hris.model;

public class Staff {
    private String nip;
    private String fullName;
    private String position;
    private String department;
    private String email;
    private String phone;
    private String hireDate;
    private String address;
    private String status;
    private String gender;
    private String birthDate;
    private String salary;
    private String employmentType;
    private String reportingManager; // stores NIP of manager, nullable

    public Staff() {}

    public Staff(String nip, String fullName) {
        this.nip = nip;
        this.fullName = fullName;
    }

    public String getNip() { return nip; }
    public void setNip(String nip) { this.nip = nip; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getPosition() { return position; }
    public void setPosition(String position) { this.position = position; }

    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getHireDate() { return hireDate; }
    public void setHireDate(String hireDate) { this.hireDate = hireDate; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }

    public String getBirthDate() { return birthDate; }
    public void setBirthDate(String birthDate) { this.birthDate = birthDate; }

    public String getSalary() { return salary; }
    public void setSalary(String salary) { this.salary = salary; }

    public String getEmploymentType() { return employmentType; }
    public void setEmploymentType(String employmentType) { this.employmentType = employmentType; }

    public String getReportingManager() { return reportingManager; }
    public void setReportingManager(String reportingManager) { this.reportingManager = reportingManager; }

    @Override
    public String toString() {
        return nip + " - " + fullName;
    }
}
```

- [ ] **Step 2: Compile to verify**

```
ant compile
```
Expected: BUILD SUCCESSFUL

---

### Task 2: Master Data

**Files:**
- Create: `src/hris/model/MasterData.java`

- [ ] **Step 1: Write MasterData with static lists**

```java
package hris.model;

import java.util.Arrays;
import java.util.List;

public class MasterData {
    public static List<String> getPositions() {
        return Arrays.asList("Manager", "HR Officer", "Developer", "Accountant",
                "Marketing Lead", "Staff", "Senior Developer", "Director");
    }

    public static List<String> getDepartments() {
        return Arrays.asList("IT", "HR", "Finance", "Marketing", "Operations", "Sales");
    }

    public static List<String> getStatuses() {
        return Arrays.asList("Active", "Inactive");
    }

    public static List<String> getGenders() {
        return Arrays.asList("Male", "Female");
    }

    public static List<String> getEmploymentTypes() {
        return Arrays.asList("Full-Time", "Part-Time", "Probation", "Contract", "Intern");
    }
}
```

- [ ] **Step 2: Compile to verify**

```
ant compile
```
Expected: BUILD SUCCESSFUL

---

### Task 3: StaffStore with TDD

**Files:**
- Create: `src/hris/store/StaffStore.java`
- Create: `test/hris/StaffStoreTest.java`

- [ ] **Step 1: Write failing test for seed data**

```java
package hris;

import hris.store.StaffStore;

public class StaffStoreTest {
    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        testSeedDataHasFiveStaff();
        testAddStaff();
        testAddDuplicateNip();
        testSearchByName();
        testSearchByNip();
        testSearchByDepartment();
        testUpdateStaff();
        testDeleteStaff();
        testGetStaffListForCombo();

        System.out.println("\n=== Results ===");
        System.out.println("Passed: " + passed);
        System.out.println("Failed: " + failed);

        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void check(String testName, boolean condition) {
        if (condition) {
            System.out.println("PASS: " + testName);
            passed++;
        } else {
            System.out.println("FAIL: " + testName);
            failed++;
        }
    }

    private static void testSeedDataHasFiveStaff() {
        StaffStore store = new StaffStore();
        check("seed data has 5 staff", store.getAll().size() == 5);
    }

    private static void testAddStaff() {
        StaffStore store = new StaffStore();
        int before = store.getAll().size();
        hris.model.Staff s = new hris.model.Staff("EMP006", "Test User");
        store.add(s);
        check("add staff increases size", store.getAll().size() == before + 1);
        check("added staff exists", store.search("EMP006").size() == 1);
    }

    private static void testAddDuplicateNip() {
        StaffStore store = new StaffStore();
        hris.model.Staff s = new hris.model.Staff("EMP001", "Duplicate");
        store.add(s);
        check("duplicate NIP not added", store.getAll().size() == 5);
    }

    private static void testSearchByName() {
        StaffStore store = new StaffStore();
        check("search by name finds John", store.search("John").size() == 1);
        check("search case insensitive", store.search("john").size() == 1);
    }

    private static void testSearchByNip() {
        StaffStore store = new StaffStore();
        check("search by NIP finds one", store.search("EMP001").size() == 1);
    }

    private static void testSearchByDepartment() {
        StaffStore store = new StaffStore();
        check("search by department finds IT staff", store.search("IT").size() == 2);
    }

    private static void testUpdateStaff() {
        StaffStore store = new StaffStore();
        hris.model.Staff s = store.getAll().get(0);
        s.setFullName("Updated Name");
        store.update(s);
        hris.model.Staff updated = store.getAll().get(0);
        check("update staff name", "Updated Name".equals(updated.getFullName()));
    }

    private static void testDeleteStaff() {
        StaffStore store = new StaffStore();
        int before = store.getAll().size();
        store.delete("EMP005");
        check("delete reduces size", store.getAll().size() == before - 1);
        check("deleted staff not found", store.search("EMP005").isEmpty());
    }

    private static void testGetStaffListForCombo() {
        StaffStore store = new StaffStore();
        check("getStaffList returns all staff", store.getStaffList().size() == 5);
    }
}
```

- [ ] **Step 2: Compile test to verify it fails**

```
ant compile-test
```
Expected: COMPILATION ERROR (StaffStore not found)

- [ ] **Step 3: Write StaffStore implementation**

```java
package hris.store;

import hris.model.Staff;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class StaffStore {
    private final List<Staff> staffList = new ArrayList<>();

    public StaffStore() {
        seedData();
    }

    public void add(Staff staff) {
        if (staff.getNip() == null || staff.getNip().trim().isEmpty()) {
            throw new IllegalArgumentException("NIP cannot be empty");
        }
        for (Staff s : staffList) {
            if (s.getNip().equalsIgnoreCase(staff.getNip())) {
                return; // duplicate NIP, silently skip
            }
        }
        staffList.add(staff);
    }

    public void update(Staff updated) {
        for (int i = 0; i < staffList.size(); i++) {
            if (staffList.get(i).getNip().equalsIgnoreCase(updated.getNip())) {
                staffList.set(i, updated);
                return;
            }
        }
    }

    public void delete(String nip) {
        staffList.removeIf(s -> s.getNip().equalsIgnoreCase(nip));
    }

    public List<Staff> getAll() {
        return new ArrayList<>(staffList);
    }

    public List<Staff> search(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return getAll();
        }
        String kw = keyword.toLowerCase().trim();
        return staffList.stream()
                .filter(s ->
                        (s.getNip() != null && s.getNip().toLowerCase().contains(kw)) ||
                        (s.getFullName() != null && s.getFullName().toLowerCase().contains(kw)) ||
                        (s.getDepartment() != null && s.getDepartment().toLowerCase().contains(kw)) ||
                        (s.getPosition() != null && s.getPosition().toLowerCase().contains(kw)))
                .collect(Collectors.toList());
    }

    public List<Staff> getStaffList() {
        return new ArrayList<>(staffList);
    }

    private void seedData() {
        Staff s1 = new Staff("EMP001", "John Doe");
        s1.setPosition("Manager");
        s1.setDepartment("IT");
        s1.setEmail("john.doe@company.com");
        s1.setPhone("+62811111111");
        s1.setHireDate("2020-01-15");
        s1.setAddress("Jl. Sudirman No. 1, Jakarta");
        s1.setStatus("Active");
        s1.setGender("Male");
        s1.setBirthDate("1985-06-20");
        s1.setSalary("15000000");
        s1.setEmploymentType("Full-Time");
        staffList.add(s1);

        Staff s2 = new Staff("EMP002", "Jane Smith");
        s2.setPosition("HR Officer");
        s2.setDepartment("HR");
        s2.setEmail("jane.smith@company.com");
        s2.setPhone("+62812222222");
        s2.setHireDate("2021-03-10");
        s2.setAddress("Jl. Thamrin No. 5, Jakarta");
        s2.setStatus("Active");
        s2.setGender("Female");
        s2.setBirthDate("1990-11-05");
        s2.setSalary("12000000");
        s2.setEmploymentType("Full-Time");
        s2.setReportingManager("EMP001");
        staffList.add(s2);

        Staff s3 = new Staff("EMP003", "Bob Johnson");
        s3.setPosition("Developer");
        s3.setDepartment("IT");
        s3.setEmail("bob.johnson@company.com");
        s3.setPhone("+62813333333");
        s3.setHireDate("2022-06-01");
        s3.setAddress("Jl. Kuningan No. 10, Jakarta");
        s3.setStatus("Active");
        s3.setGender("Male");
        s3.setBirthDate("1995-02-14");
        s3.setSalary("10000000");
        s3.setEmploymentType("Probation");
        s3.setReportingManager("EMP001");
        staffList.add(s3);

        Staff s4 = new Staff("EMP004", "Alice Brown");
        s4.setPosition("Accountant");
        s4.setDepartment("Finance");
        s4.setEmail("alice.brown@company.com");
        s4.setPhone("+62814444444");
        s4.setHireDate("2023-01-20");
        s4.setAddress("Jl. Gatot Subroto No. 8, Jakarta");
        s4.setStatus("Active");
        s4.setGender("Female");
        s4.setBirthDate("1992-08-30");
        s4.setSalary("11000000");
        s4.setEmploymentType("Contract");
        s4.setReportingManager("EMP001");
        staffList.add(s4);

        Staff s5 = new Staff("EMP005", "Charlie Lee");
        s5.setPosition("Marketing Lead");
        s5.setDepartment("Marketing");
        s5.setEmail("charlie.lee@company.com");
        s5.setPhone("+62815555555");
        s5.setHireDate("2021-09-12");
        s5.setAddress("Jl. Casablanca No. 3, Jakarta");
        s5.setStatus("Active");
        s5.setGender("Male");
        s5.setBirthDate("1988-04-18");
        s5.setSalary("13000000");
        s5.setEmploymentType("Full-Time");
        staffList.add(s5);
    }
}
```

- [ ] **Step 4: Compile and run tests**

```
ant compile-test
ant test
```
Expected: BUILD SUCCESSFUL, all tests pass (9/9 PASS)

---

### Task 4: Placeholder Panels

**Files:**
- Create: `src/hris/ui/AttendancePanel.java`
- Create: `src/hris/ui/LeavePanel.java`
- Create: `src/hris/ui/OvertimePanel.java`
- Create: `src/hris/ui/ApprovalPanel.java`

- [ ] **Step 1: Write all 4 placeholder panels**

```java
// src/hris/ui/AttendancePanel.java
package hris.ui;

import javax.swing.*;
import java.awt.*;

public class AttendancePanel extends JPanel {
    public AttendancePanel() {
        setLayout(new BorderLayout());
        JLabel label = new JLabel("Attendance Module - Coming Soon", SwingConstants.CENTER);
        label.setFont(new Font("Segoe UI", Font.ITALIC, 18));
        label.setForeground(Color.GRAY);
        add(label, BorderLayout.CENTER);
    }
}
```

```java
// src/hris/ui/LeavePanel.java
package hris.ui;

import javax.swing.*;
import java.awt.*;

public class LeavePanel extends JPanel {
    public LeavePanel() {
        setLayout(new BorderLayout());
        JLabel label = new JLabel("Leave Module - Coming Soon", SwingConstants.CENTER);
        label.setFont(new Font("Segoe UI", Font.ITALIC, 18));
        label.setForeground(Color.GRAY);
        add(label, BorderLayout.CENTER);
    }
}
```

```java
// src/hris/ui/OvertimePanel.java
package hris.ui;

import javax.swing.*;
import java.awt.*;

public class OvertimePanel extends JPanel {
    public OvertimePanel() {
        setLayout(new BorderLayout());
        JLabel label = new JLabel("Overtime Module - Coming Soon", SwingConstants.CENTER);
        label.setFont(new Font("Segoe UI", Font.ITALIC, 18));
        label.setForeground(Color.GRAY);
        add(label, BorderLayout.CENTER);
    }
}
```

```java
// src/hris/ui/ApprovalPanel.java
package hris.ui;

import javax.swing.*;
import java.awt.*;

public class ApprovalPanel extends JPanel {
    public ApprovalPanel() {
        setLayout(new BorderLayout());
        JLabel label = new JLabel("Approval Request Module - Coming Soon", SwingConstants.CENTER);
        label.setFont(new Font("Segoe UI", Font.ITALIC, 18));
        label.setForeground(Color.GRAY);
        add(label, BorderLayout.CENTER);
    }
}
```

- [ ] **Step 2: Compile**

```
ant compile
```
Expected: BUILD SUCCESSFUL

---

### Task 5: StaffPanel (Data Staff Module)

**Files:**
- Create: `src/hris/ui/StaffPanel.java`

- [ ] **Step 1: Write StaffPanel with table, form, search, and CRUD**

```java
package hris.ui;

import hris.model.MasterData;
import hris.model.Staff;
import hris.store.StaffStore;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.List;

public class StaffPanel extends JPanel {

    private final StaffStore store;
    private final DefaultTableModel tableModel;
    private final JTable table;
    private final JTextField searchField;
    private final JTextField nipField, nameField, emailField, phoneField;
    private final JTextField hireDateField, birthDateField, salaryField;
    private final JTextArea addressArea;
    private final JComboBox<String> positionCombo, departmentCombo, statusCombo;
    private final JComboBox<String> genderCombo, employmentTypeCombo, reportingManagerCombo;
    private final JButton addBtn, saveBtn, deleteBtn, cancelBtn;

    private boolean isAdding = false;
    private String editingNip = null;

    public StaffPanel(StaffStore store) {
        this.store = store;
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // === Top: Search bar ===
        JPanel topPanel = new JPanel(new BorderLayout());
        searchField = new JTextField();
        searchField.putClientProperty("JTextField.placeholderText", "Search by name, NIP, department, position...");
        topPanel.add(searchField, BorderLayout.CENTER);
        add(topPanel, BorderLayout.NORTH);

        // === Center: Table ===
        String[] columns = {"NIP", "Name", "Position", "Department", "Status", "Gender", "Email", "Employment Type", "Reporting Manager"};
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
        birthDateField = createField(formPanel, "Birth Date");

        emailField = createField(formPanel, "Email");
        salaryField = createField(formPanel, "Salary");

        phoneField = createField(formPanel, "Phone");
        hireDateField = createField(formPanel, "Hire Date");

        employmentTypeCombo = createCombo(formPanel, "Employment Type", MasterData.getEmploymentTypes());
        reportingManagerCombo = createCombo(formPanel, "Reporting Manager", new String[]{});
        refreshReportingManagerCombo();

        bottomPanel.add(formPanel, BorderLayout.CENTER);

        // Button panel
        JPanel buttonPanel = new JPanel(new GridLayout(4, 1, 4, 4));
        buttonPanel.setPreferredSize(new Dimension(100, 0));

        addBtn = new JButton("Add");
        saveBtn = new JButton("Save");
        saveBtn.setBackground(new Color(34, 197, 94));
        deleteBtn = new JButton("Delete");
        deleteBtn.setBackground(new Color(239, 68, 68));
        deleteBtn.setForeground(Color.WHITE);
        cancelBtn = new JButton("Cancel");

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
            editingNip = null;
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
            editingNip = null;
            table.clearSelection();
            nipField.setEditable(false);
        });

        // Load data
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
        staff.setHireDate(hireDateField.getText().trim());
        staff.setAddress(addressArea.getText().trim());
        staff.setStatus((String) statusCombo.getSelectedItem());
        staff.setGender((String) genderCombo.getSelectedItem());
        staff.setBirthDate(birthDateField.getText().trim());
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
        editingNip = null;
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
        hireDateField.setText("");
        addressArea.setText("");
        statusCombo.setSelectedIndex(0);
        genderCombo.setSelectedIndex(0);
        birthDateField.setText("");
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
                hireDateField.setText(s.getHireDate() != null ? s.getHireDate() : "");
                addressArea.setText(s.getAddress() != null ? s.getAddress() : "");
                setCombo(statusCombo, s.getStatus());
                setCombo(genderCombo, s.getGender());
                birthDateField.setText(s.getBirthDate() != null ? s.getBirthDate() : "");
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
            if (s.getReportingManager() != null) {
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
        reportingManagerCombo.removeAllItems();
        reportingManagerCombo.addItem("");
        for (Staff s : store.getStaffList()) {
            reportingManagerCombo.addItem(s.getNip() + " - " + s.getFullName());
        }
    }

    // === Helper methods to build form fields ===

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
        combo.setSelectedIndex(0);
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
}
```

- [ ] **Step 2: Compile**

```
ant compile
```
Expected: BUILD SUCCESSFUL

---

### Task 6: HRISDashboard (Main Frame)

**Files:**
- Create: `src/hris/HRISDashboard.java`

- [ ] **Step 1: Write main dashboard with sidebar and CardLayout**

```java
package hris;

import hris.store.StaffStore;
import hris.ui.*;

import javax.swing.*;
import java.awt.*;

public class HRISDashboard extends JFrame {

    private final CardLayout cardLayout;
    private final JPanel contentPanel;
    private final JPanel sidebarPanel;
    private JButton activeSidebarBtn = null;

    private static final Color SIDEBAR_BG = new Color(30, 41, 59);
    private static final Color BTN_ACTIVE = new Color(59, 130, 246);
    private static final Color BTN_INACTIVE = new Color(51, 65, 85);
    private static final Color BTN_HOVER = new Color(71, 85, 105);

    public HRISDashboard() {
        setTitle("HRIS Dashboard");
        setSize(1100, 750);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        StaffStore staffStore = new StaffStore();

        // === Sidebar ===
        sidebarPanel = new JPanel();
        sidebarPanel.setPreferredSize(new Dimension(200, 0));
        sidebarPanel.setBackground(SIDEBAR_BG);
        sidebarPanel.setLayout(new BoxLayout(sidebarPanel, BoxLayout.Y_AXIS));
        sidebarPanel.setBorder(BorderFactory.createEmptyBorder(10, 0, 10, 0));

        JLabel logoLabel = new JLabel("HRIS");
        logoLabel.setFont(new Font("Segoe UI", Font.BOLD, 24));
        logoLabel.setForeground(Color.WHITE);
        logoLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        logoLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 20, 0));
        sidebarPanel.add(logoLabel);

        // === Content area ===
        cardLayout = new CardLayout();
        contentPanel = new JPanel(cardLayout);
        contentPanel.setBackground(Color.WHITE);

        addModule("Data Staff", new StaffPanel(staffStore));
        addModule("Attendance", new AttendancePanel());
        addModule("Leave", new LeavePanel());
        addModule("Overtime", new OvertimePanel());
        addModule("Approval Request", new ApprovalPanel());

        add(sidebarPanel, BorderLayout.WEST);
        add(contentPanel, BorderLayout.CENTER);

        // Show first module by default
        if (sidebarPanel.getComponentCount() > 1) {
            JButton firstBtn = (JButton) sidebarPanel.getComponent(1);
            firstBtn.doClick();
        }
    }

    private void addModule(String name, JPanel panel) {
        JButton btn = new JButton(name);
        btn.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        btn.setForeground(Color.WHITE);
        btn.setBackground(BTN_INACTIVE);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setMaximumSize(new Dimension(200, 45));
        btn.setAlignmentX(Component.CENTER_ALIGNMENT);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setBorder(BorderFactory.createEmptyBorder(0, 20, 0, 0));

        btn.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                if (btn != activeSidebarBtn) {
                    btn.setBackground(BTN_HOVER);
                }
            }
            @Override
            public void mouseExited(java.awt.event.MouseEvent evt) {
                if (btn != activeSidebarBtn) {
                    btn.setBackground(BTN_INACTIVE);
                }
            }
        });

        btn.addActionListener(e -> {
            if (activeSidebarBtn != null) {
                activeSidebarBtn.setBackground(BTN_INACTIVE);
            }
            btn.setBackground(BTN_ACTIVE);
            activeSidebarBtn = btn;
            cardLayout.show(contentPanel, name);
        });

        contentPanel.add(panel, name);
        sidebarPanel.add(btn);
    }
}
```

- [ ] **Step 2: Compile**

```
ant compile
```
Expected: BUILD SUCCESSFUL

---

### Task 7: Update Main Class & Build

**Files:**
- Modify: `src/hris/HRIS.java`

- [ ] **Step 1: Update main entry point**

```java
package hris;

import javax.swing.*;

public class HRIS {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {}
            new HRISDashboard().setVisible(true);
        });
    }
}
```

- [ ] **Step 2: Full build and run**

```
ant compile
ant jar
```
Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Run tests to confirm everything works**

```
ant compile-test
ant test
```
Expected: 9/9 tests PASS, BUILD SUCCESSFUL

---

### Task 8: Verify & Document

- [ ] **Step 1: Run the application**

```
ant run
```

Expected: HRIS dashboard window opens with:
- Sidebar with 5 modules (Data Staff active by default)
- Staff table showing 5 seeded employees
- Search bar, form with combo boxes, action buttons
- Clicking sidebar modules switches panels

- [ ] **Step 2: Manual verification checklist**
  - [ ] 5 seed staff visible in table on launch
  - [ ] Search filters table as you type
  - [ ] Click Add → form clears → fill & Save → new row appears
  - [ ] Select row → form populates → edit → Save → row updates
  - [ ] Select row → Delete → confirm → row removed
  - [ ] Cancel clears form and deselects
  - [ ] Position, Department, Status, Gender, Employment Type are dropdowns
  - [ ] Reporting Manager lists all staff as "NIP - Name"
  - [ ] Sidebar navigation switches modules
  - [ ] Placeholder panels show "Coming Soon"
  - [ ] NIP duplicate rejected on add
  - [ ] NIP and Name required validation works

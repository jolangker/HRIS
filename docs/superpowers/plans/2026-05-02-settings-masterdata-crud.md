# Settings Module — Master Data CRUD Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add a Settings module with tabbed UI for CRUD management of master data (positions, departments, statuses, genders, employment types).

**Architecture:** Singleton `MasterDataStore` holds a `LinkedHashMap<String, List<String>>`. `MasterData` becomes a facade delegating to the store. `SettingsPanel` is a `JTabbedPane` with one tab per category. One line added to `HRISDashboard` to wire it in.

**Tech Stack:** Java 23, Swing, SwingX (for JXDatePicker only — not used here), Apache Ant

---

## File Map

| File | Action | Responsibility |
|------|--------|----------------|
| `src/hris/store/MasterDataStore.java` | Create | Singleton store, seed + CRUD |
| `test/hris/MasterDataStoreTest.java` | Create | Tests with main() following existing convention |
| `src/hris/model/MasterData.java` | Modify | Replace hardcoded arrays with store delegation |
| `src/hris/ui/SettingsPanel.java` | Create | Tabbed CRUD UI panel |
| `src/hris/HRISDashboard.java` | Modify | Add `addModule("Settings", ...)` line |

---

### Task 1: Create MasterDataStore with seed data and CRUD

**Files:**
- Create: `src/hris/store/MasterDataStore.java`
- Create: `test/hris/MasterDataStoreTest.java`

- [ ] **Step 1: Write the test file**

```java
package hris;

import hris.store.MasterDataStore;
import java.util.List;

public class MasterDataStoreTest {
    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        testSeedData();
        testGetCategoryNames();
        testGetItems();
        testAddItem();
        testAddDuplicate();
        testUpdateItem();
        testDeleteItem();
        testDeleteNonExistent();
        testIsolatedStores();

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

    private static void testSeedData() {
        MasterDataStore store = MasterDataStore.getInstance();
        check("positions seeded", store.getItems("Positions").size() == 8);
        check("departments seeded", store.getItems("Departments").size() == 6);
        check("statuses seeded", store.getItems("Statuses").size() == 2);
        check("genders seeded", store.getItems("Genders").size() == 2);
        check("employment types seeded", store.getItems("Employment Types").size() == 5);
    }

    private static void testGetCategoryNames() {
        List<String> names = MasterDataStore.getInstance().getCategoryNames();
        check("category names count", names.size() == 5);
        check("first category", "Positions".equals(names.get(0)));
        check("last category", "Employment Types".equals(names.get(4)));
    }

    private static void testGetItems() {
        List<String> items = MasterDataStore.getInstance().getItems("Positions");
        check("getItems returns copy", items != MasterDataStore.getInstance().getItems("Positions"));
        check("getItems has Manager", items.contains("Manager"));
    }

    private static void testAddItem() {
        MasterDataStore store = MasterDataStore.getInstance();
        int before = store.getItems("Positions").size();
        store.addItem("Positions", "Test Position");
        check("add increases size", store.getItems("Positions").size() == before + 1);
        check("added item exists", store.getItems("Positions").contains("Test Position"));
        store.deleteItem("Positions", "Test Position");
    }

    private static void testAddDuplicate() {
        MasterDataStore store = MasterDataStore.getInstance();
        int before = store.getItems("Positions").size();
        store.addItem("Positions", "Manager");
        check("duplicate not added", store.getItems("Positions").size() == before);
        store.addItem("Positions", "manager");
        check("duplicate case-insensitive not added", store.getItems("Positions").size() == before);
    }

    private static void testUpdateItem() {
        MasterDataStore store = MasterDataStore.getInstance();
        store.addItem("Positions", "Temp Pos");
        store.updateItem("Positions", "Temp Pos", "Renamed Pos");
        check("update renamed item", store.getItems("Positions").contains("Renamed Pos"));
        check("old name gone", !store.getItems("Positions").contains("Temp Pos"));
        store.deleteItem("Positions", "Renamed Pos");
    }

    private static void testDeleteItem() {
        MasterDataStore store = MasterDataStore.getInstance();
        store.addItem("Positions", "Temp Pos");
        int before = store.getItems("Positions").size();
        store.deleteItem("Positions", "Temp Pos");
        check("delete reduces size", store.getItems("Positions").size() == before - 1);
        check("deleted item gone", !store.getItems("Positions").contains("Temp Pos"));
    }

    private static void testDeleteNonExistent() {
        MasterDataStore store = MasterDataStore.getInstance();
        int before = store.getItems("Positions").size();
        store.deleteItem("Positions", "Nonexistent Item");
        check("delete non-existent does nothing", store.getItems("Positions").size() == before);
    }

    private static void testIsolatedStores() {
        MasterDataStore store1 = MasterDataStore.getInstance();
        MasterDataStore store2 = MasterDataStore.getInstance();
        check("singleton returns same instance", store1 == store2);
    }
}
```

- [ ] **Step 2: Run test to verify it fails (class not found)**

```
ant compile
java -cp "build/classes;build/test/classes;lib/swingx-all-1.6.5.jar" hris.MasterDataStoreTest
```
Expected: `java.lang.ClassNotFoundException: hris.store.MasterDataStore`

- [ ] **Step 3: Write MasterDataStore.java**

```java
package hris.store;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class MasterDataStore {
    private static MasterDataStore instance;
    private final Map<String, List<String>> data;

    private MasterDataStore() {
        data = new LinkedHashMap<>();
        seedData();
    }

    public static MasterDataStore getInstance() {
        if (instance == null) {
            instance = new MasterDataStore();
        }
        return instance;
    }

    public List<String> getCategoryNames() {
        return new ArrayList<>(data.keySet());
    }

    public List<String> getItems(String category) {
        List<String> items = data.get(category);
        return items != null ? new ArrayList<>(items) : new ArrayList<>();
    }

    public void addItem(String category, String value) {
        if (value == null || value.trim().isEmpty()) {
            return;
        }
        List<String> items = data.get(category);
        if (items == null) {
            return;
        }
        for (String existing : items) {
            if (existing.equalsIgnoreCase(value.trim())) {
                return;
            }
        }
        items.add(value.trim());
    }

    public void updateItem(String category, String oldValue, String newValue) {
        if (oldValue == null || newValue == null || newValue.trim().isEmpty()) {
            return;
        }
        List<String> items = data.get(category);
        if (items == null) {
            return;
        }
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).equalsIgnoreCase(oldValue.trim())) {
                items.set(i, newValue.trim());
                return;
            }
        }
    }

    public void deleteItem(String category, String value) {
        if (value == null) {
            return;
        }
        List<String> items = data.get(category);
        if (items == null) {
            return;
        }
        items.removeIf(item -> item.equalsIgnoreCase(value.trim()));
    }

    private void seedData() {
        List<String> positions = new ArrayList<>();
        positions.add("Manager");
        positions.add("HR Officer");
        positions.add("Developer");
        positions.add("Accountant");
        positions.add("Marketing Lead");
        positions.add("Staff");
        positions.add("Senior Developer");
        positions.add("Director");
        data.put("Positions", positions);

        List<String> departments = new ArrayList<>();
        departments.add("IT");
        departments.add("HR");
        departments.add("Finance");
        departments.add("Marketing");
        departments.add("Operations");
        departments.add("Sales");
        data.put("Departments", departments);

        List<String> statuses = new ArrayList<>();
        statuses.add("Active");
        statuses.add("Inactive");
        data.put("Statuses", statuses);

        List<String> genders = new ArrayList<>();
        genders.add("Male");
        genders.add("Female");
        data.put("Genders", genders);

        List<String> employmentTypes = new ArrayList<>();
        employmentTypes.add("Full-Time");
        employmentTypes.add("Part-Time");
        employmentTypes.add("Probation");
        employmentTypes.add("Contract");
        employmentTypes.add("Intern");
        data.put("Employment Types", employmentTypes);
    }
}
```

- [ ] **Step 4: Compile and run test to verify passes**

```
ant compile
javac -cp "build/classes;build/test/classes;lib/swingx-all-1.6.5.jar" -d build/test/classes test/hris/MasterDataStoreTest.java
java -cp "build/classes;build/test/classes;lib/swingx-all-1.6.5.jar" hris.MasterDataStoreTest
```
Expected: All PASS, exit code 0

- [ ] **Step 5: Commit**

```bash
git add src/hris/store/MasterDataStore.java test/hris/MasterDataStoreTest.java
git commit -m "feat: add MasterDataStore singleton with seed data and CRUD"
```

---

### Task 2: Modify MasterData.java to delegate to store

**Files:**
- Modify: `src/hris/model/MasterData.java`

- [ ] **Step 1: Replace hardcoded lists with store delegation**

Replace the import and all method bodies in `MasterData.java`:

```java
package hris.model;

import hris.store.MasterDataStore;
import java.util.List;

public class MasterData {
    public static List<String> getPositions() {
        return MasterDataStore.getInstance().getItems("Positions");
    }

    public static List<String> getDepartments() {
        return MasterDataStore.getInstance().getItems("Departments");
    }

    public static List<String> getStatuses() {
        return MasterDataStore.getInstance().getItems("Statuses");
    }

    public static List<String> getGenders() {
        return MasterDataStore.getInstance().getItems("Genders");
    }

    public static List<String> getEmploymentTypes() {
        return MasterDataStore.getInstance().getItems("Employment Types");
    }
}
```

- [ ] **Step 2: Compile and run existing tests to verify no regressions**

```bash
ant test
```
Expected: All StaffStoreTest PASS, exit code 0

- [ ] **Step 3: Commit**

```bash
git add src/hris/model/MasterData.java
git commit -m "refactor: delegate MasterData to MasterDataStore singleton"
```

---

### Task 3: Create SettingsPanel UI

**Files:**
- Create: `src/hris/ui/SettingsPanel.java`

- [ ] **Step 1: Write SettingsPanel.java**

```java
package hris.ui;

import hris.store.MasterDataStore;

import javax.swing.*;
import java.awt.*;

public class SettingsPanel extends JPanel {

    private final MasterDataStore store;
    private final JTabbedPane tabbedPane;

    public SettingsPanel() {
        this.store = MasterDataStore.getInstance();
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JLabel title = new JLabel("Master Data Settings");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        add(title, BorderLayout.NORTH);

        tabbedPane = new JTabbedPane();
        tabbedPane.setFont(new Font("Segoe UI", Font.PLAIN, 13));

        for (String category : store.getCategoryNames()) {
            tabbedPane.addTab(category, createCategoryPanel(category));
        }

        add(tabbedPane, BorderLayout.CENTER);
    }

    private JPanel createCategoryPanel(String category) {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        DefaultListModel<String> listModel = new DefaultListModel<>();
        refreshListModel(listModel, category);

        JList<String> list = new JList<>(listModel);
        list.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane scrollPane = new JScrollPane(list);
        panel.add(scrollPane, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 6));

        JButton addBtn = makeRoundedButton("Add", new Color(59, 130, 246));
        JButton editBtn = makeRoundedButton("Edit", new Color(34, 197, 94));
        JButton deleteBtn = makeRoundedButton("Delete", new Color(239, 68, 68));
        JButton cancelBtn = makeRoundedButton("Cancel", new Color(107, 114, 128));

        addBtn.addActionListener(e -> {
            String value = JOptionPane.showInputDialog(SettingsPanel.this,
                    "Enter new " + category + " name:", "Add " + category,
                    JOptionPane.PLAIN_MESSAGE);
            if (value == null || value.trim().isEmpty()) {
                return;
            }
            String trimmed = value.trim();
            for (int i = 0; i < listModel.size(); i++) {
                if (listModel.get(i).equalsIgnoreCase(trimmed)) {
                    JOptionPane.showMessageDialog(SettingsPanel.this,
                            "\"" + trimmed + "\" already exists.", "Duplicate",
                            JOptionPane.WARNING_MESSAGE);
                    return;
                }
            }
            store.addItem(category, trimmed);
            refreshListModel(listModel, category);
        });

        editBtn.addActionListener(e -> {
            int selectedIndex = list.getSelectedIndex();
            if (selectedIndex < 0) {
                JOptionPane.showMessageDialog(SettingsPanel.this,
                        "Please select an item to edit.", "No Selection",
                        JOptionPane.WARNING_MESSAGE);
                return;
            }
            String oldValue = listModel.get(selectedIndex);
            String newValue = JOptionPane.showInputDialog(SettingsPanel.this,
                    "Edit " + category + " name:", oldValue);
            if (newValue == null || newValue.trim().isEmpty() || newValue.trim().equalsIgnoreCase(oldValue)) {
                return;
            }
            String trimmed = newValue.trim();
            for (int i = 0; i < listModel.size(); i++) {
                if (i != selectedIndex && listModel.get(i).equalsIgnoreCase(trimmed)) {
                    JOptionPane.showMessageDialog(SettingsPanel.this,
                            "\"" + trimmed + "\" already exists.", "Duplicate",
                            JOptionPane.WARNING_MESSAGE);
                    return;
                }
            }
            store.updateItem(category, oldValue, trimmed);
            refreshListModel(listModel, category);
        });

        deleteBtn.addActionListener(e -> {
            int selectedIndex = list.getSelectedIndex();
            if (selectedIndex < 0) {
                JOptionPane.showMessageDialog(SettingsPanel.this,
                        "Please select an item to delete.", "No Selection",
                        JOptionPane.WARNING_MESSAGE);
                return;
            }
            String value = listModel.get(selectedIndex);
            int confirm = JOptionPane.showConfirmDialog(SettingsPanel.this,
                    "Are you sure you want to delete \"" + value + "\"?",
                    "Confirm Delete", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                store.deleteItem(category, value);
                refreshListModel(listModel, category);
            }
        });

        cancelBtn.addActionListener(e -> list.clearSelection());

        buttonPanel.add(addBtn);
        buttonPanel.add(editBtn);
        buttonPanel.add(deleteBtn);
        buttonPanel.add(cancelBtn);

        panel.add(buttonPanel, BorderLayout.SOUTH);
        return panel;
    }

    private void refreshListModel(DefaultListModel<String> model, String category) {
        model.clear();
        for (String item : store.getItems(category)) {
            model.addElement(item);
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
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        return btn;
    }
}
```

- [ ] **Step 2: Compile to verify no errors**

```bash
ant compile
```
Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```bash
git add src/hris/ui/SettingsPanel.java
git commit -m "feat: add SettingsPanel with tabbed master data CRUD UI"
```

---

### Task 4: Wire SettingsPanel into HRISDashboard

**Files:**
- Modify: `src/hris/HRISDashboard.java`

- [ ] **Step 1: Add the Settings module line**

In `src/hris/HRISDashboard.java`, after line 52 (`addModule("Approval Request", ...)`), add:

```java
        addModule("Settings", new SettingsPanel(), sidebarPanel);
```

- [ ] **Step 2: Compile to verify**

```bash
ant compile
```
Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Run all tests**

```bash
ant test
```
Expected: All tests PASS, exit code 0

- [ ] **Step 4: Commit**

```bash
git add src/hris/HRISDashboard.java
git commit -m "feat: wire SettingsPanel into dashboard sidebar"
```

---

### Task 5: Final verification — build and test

- [ ] **Step 1: Clean build from scratch**

```bash
ant clean compile
```
Expected: BUILD SUCCESSFUL

- [ ] **Step 2: Run all tests**

```bash
ant test
```
Expected: All MasterDataStoreTest and StaffStoreTest PASS, exit code 0

- [ ] **Step 3: Build JAR**

```bash
ant jar
```
Expected: BUILD SUCCESSFUL, `dist/HRIS.jar` created

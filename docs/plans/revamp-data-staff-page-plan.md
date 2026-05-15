# Revamp Data Staff Page

**Plan ID:** `revamp-data-staff-page-plan`  
**Status:** Approved  
**Author:** Planner Agent  
**Date:** 2026-05-15  

---

## 1. Goals & Non-Goals

### Goals
- Reorganize the 16 form fields into **3 logical sections** with section headers
- Add a **page title** ("Staff Management") at the top of the panel
- **Visually polish** the staff table (alternating row colors, improved column widths, better row height)
- **Refactor** `postInit()` into smaller, readable helper methods
- Maintain full **NetBeans Form Editor compatibility** — the `.form` file must stay in sync with `initComponents()`
- Preserve all existing functionality (Add, Save, Delete, Cancel, Reset Password, Export CSV, search)

### Non-Goals
- No new database fields, tables, columns, or queries
- No new features (bulk import, photo/avatar, activity log, etc.)
- No tabbed layout
- No extracting new classes or sub-panels
- No changes to `StaffStore`, `MasterData`, `MasterDataStore`, `HRISDashboard`, or any other file outside `StaffPanel.java` / `StaffPanel.form`

---

## 2. High-Level Architecture / Flow

The user flow remains identical to the current implementation:

1. Admin clicks "Data Staff" in the sidebar → `StaffPanel` is shown via `CardLayout`
2. Search field filters the table in real-time (key listener → `store.search()`)
3. Click a table row → populate the form fields for editing
4. Click **Add** → clear form, enable NIP field for new entry
5. Click **Save** → validate → add (with password generation) or update staff record → refresh table + manager combo
6. Click **Delete** → confirm dialog → delete → refresh
7. Click **Reset Pwd** → generate random password → update → show in dialog
8. Click **Export CSV** → file chooser → write CSV

All changes are purely visual / organizational within `StaffPanel.java` and `StaffPanel.form`.

---

## 3. New Field Organization

### Section 1 — Personal Information
| Left Column | Right Column |
|---|---|
| NIP * | Gender |
| Full Name * | Birth Date |
| Address | *(spans / empty space)* |

### Section 2 — Employment Details
| Left Column | Right Column |
|---|---|
| Position | Department |
| Employment Type | Role |
| Status | Hire Date |
| Reporting Manager | *(empty)* |

### Section 3 — Contact & Compensation
| Left Column | Right Column |
|---|---|
| Email * | Phone |
| Salary | *(empty)* |

### Action Buttons (unchanged, right-side vertical stack)
`Add | Save | Delete | Cancel | Reset Pwd | Export CSV`

---

## 4. Layout Structure (ASCII Mockup)

```
┌──────────────────────────────────────────────────────────────────┐
│  Staff Management                                   (title)     │
├──────────────────────────────────────────────────────────────────┤
│  Search: [________________________________________]             │
├──────────────────────────────────────────────────────────────────┤
│  ┌────────────────────────────────────────────────────┐         │
│  │  Staff Table (alternating row colors, 30px rows)   │         │
│  │  NIP │ Name │ Position │ Dept │ ...                │         │
│  └────────────────────────────────────────────────────┘         │
├──────────────────────────────────────────────────┬───────────────┤
│  ▼ Personal Information                          │               │
│  NIP *: [_________]  Gender: [_________]         │   [Add]       │
│  Full Name *: [_____]  Birth Date: [_________]   │   [Save]      │
│  Address: [_________________________]            │   [Delete]    │
│                                                  │   [Cancel]    │
│  ▼ Employment Details                            │   [Reset Pwd] │
│  Position: [_______]  Department: [________]     │   [Export]    │
│  Empl. Type: [______]  Role: [__________]        │               │
│  Status: [________]  Hire Date: [_________]      │               │
│  Reporting Mgr: [____]                           │               │
│                                                  │               │
│  ▼ Contact & Compensation                        │               │
│  Email *: [_______]  Phone: [___________]        │               │
│  Salary: [________]                              │               │
└──────────────────────────────────────────────────┴───────────────┘
```

---

## 5. Components to Add / Modify / Remove

### New Components (add to both `.form` and `.java`)

| Variable Name | Type | Text | Purpose |
|---|---|---|---|
| `jLabelTitle` | `JLabel` | "Staff Management" | Page title header |
| `jLabelSectionPersonal` | `JLabel` | "Personal Information" | Section 1 header |
| `jLabelSectionEmployment` | `JLabel` | "Employment Details" | Section 2 header |
| `jLabelSectionContact` | `JLabel` | "Contact & Compensation" | Section 3 header |

### Modified Components

All existing components (`jTextFieldNip`, `jTextFieldName`, `jComboBoxPosition`, etc.) remain. They are **re-paired** in the `GroupLayout` to match the new field grouping. Their variable names and types stay the same.

### Removed Components

None.

---

## 6. Styling

| Component | Style Method | Detail |
|---|---|---|
| `jLabelTitle` | `AppStyles.styleTitleLabel()` | Bold 18px Segoe UI, `#1F2937` |
| `jLabelSectionPersonal` | `AppStyles.styleSectionHeader()` | Bold 14px Segoe UI, `#3B82F6` (PRIMARY) |
| `jLabelSectionEmployment` | `AppStyles.styleSectionHeader()` | Same as above |
| `jLabelSectionContact` | `AppStyles.styleSectionHeader()` | Same as above |
| All text fields | `AppStyles.styleTextField()` | Unchanged |
| All combo boxes | `AppStyles.styleComboBox()` | Unchanged |
| Text area | `AppStyles.styleTextArea()` | Unchanged |
| Buttons | `AppStyles.style*Button()` | Unchanged color mapping |
| Table | Enhanced via custom renderer | See §7 |
| Scroll pane | `AppStyles.styleScrollPane()` | Unchanged |

---

## 7. Table Visual Enhancements

| Enhancement | Implementation |
|---|---|
| Alternating row colors | Custom `DefaultTableCellRenderer` — even rows: white, odd rows: `#F9FAFB` |
| Row height | Increase from 22px → **30px** |
| Column widths | Set preferred widths: NIP (80), Name (150), Position (120), Department (100), Status (70), Gender (70), Email (180), Empl. Type (90), Manager (120), Role (70) |
| Selection color | Keep PRIMARY (`#3B82F6`) with white text |
| Header style | Keep existing (bold 12px, `#F3F4F6` bg) |

---

## 8. Code Refactoring

Refactor `postInit()` into focused helper methods called from `postInit()`:

```java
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
```

Each helper extracts a logical block from the current monolithic `postInit()`:

| Method | Responsibility |
|---|---|
| `setupTableModel()` | Create `DefaultTableModel`, set on table, configure selection/reordering/row height |
| `setupSearch()` | Set placeholder text, add `KeyListener` |
| `setupDatePickers()` | Set date formats on both `JXDatePicker`s |
| `populateDropdowns()` | Load `MasterData.*()` into all 7 combos + load reporting manager combo |
| `styleComponents()` | All `AppStyles.*` calls for buttons, fields, combos, table, scroll pane — plus `styleTitleLabel` and `styleSectionHeader` for new labels |
| `setupListeners()` | Search key listener, table selection listener, all button action listeners |

---

## 9. Implementation Phases

### Phase 1 — Update `.form` File
- Add XML declarations for the 4 new components (`jLabelTitle`, `jLabelSection*`)
- Re-pair fields in the GroupLayout XML to match the new grouping
- Insert section header labels in the correct vertical positions between field groups
- Keep button layout unchanged

### Phase 2 — Update `initComponents()`
- Add `jLabelTitle` and `jLabelSection*` variable declarations
- Add variable declarations in the `//GEN-BEGIN:variables` block
- Rewrite the `GroupLayout` horizontal/vertical groups to match the new .form structure
- Ensure all component variable names match existing ones (no renames)

### Phase 3 — Add New Variable Declarations
In the `//GEN-BEGIN:variables` block:
```java
private javax.swing.JLabel jLabelTitle;
private javax.swing.JLabel jLabelSectionPersonal;
private javax.swing.JLabel jLabelSectionEmployment;
private javax.swing.JLabel jLabelSectionContact;
```

### Phase 4 — Refactor `postInit()` into Helper Methods
- Extract `setupTableModel()`, `setupSearch()`, `setupDatePickers()`, `populateDropdowns()`, `styleComponents()`, `setupListeners()`
- Add title and section header styling calls in `styleComponents()`
- Verify all existing listener logic is preserved

### Phase 5 — Table Visual Polish
- Add alternating row color renderer
- Set preferred column widths
- Update row height to 30px
- Apply in `setupTableModel()`

### Phase 6 — Compile & Test
- `ant compile` — must pass with zero errors
- Run `StaffStoreTest` — must pass
- Manual runtime verification via `ant run`

---

## 10. Risks & Mitigations

| Risk | Likelihood | Impact | Mitigation |
|---|---|---|---|
| .form / initComponents mismatch after edits | Medium | High (compile error) | Carefully mirror every change between files; verify with `ant compile` after each phase |
| GroupLayout constraint error causes display issues | Low | Medium | Test via `ant run` before finalizing |
| NetBeans GUI Builder fails to open edited .form | Low | Medium (loss of visual designer) | Keep XML structure clean; only reorder components, don't change XML schema |
| Regressed table selection or form population | Low | High | Manually test click-row → populate → save cycle |

---

## 11. Testing Strategy

### Automated
```bash
ant compile
```
Then:
```bash
java -cp "build/classes;build/test/classes;lib/swingx-all-1.6.5.jar;lib/mysql-connector-j-9.2.0.jar" hris.StaffStoreTest
```

### Manual (via `ant run`)
1. Login as admin (EMP001 / password123)
2. Click "Data Staff" in sidebar
3. Verify "Staff Management" title is displayed at top in bold 18px
4. Verify 3 section headers are visible and styled blue
5. Verify fields are grouped correctly per the new layout
6. Click a row → verify form populates correctly
7. Click Add → verify form clears and NIP becomes editable
8. Save a new staff → verify success + temp password dialog
9. Edit an existing staff → verify update works
10. Delete → verify confirmation + removal from table
11. Reset Password → verify new password dialog
12. Export CSV → verify file is saved with correct data
13. Search → verify real-time filtering works

---

## 12. Acceptance Criteria

- [ ] Page title "Staff Management" appears at top in bold 18px Segoe UI
- [ ] 3 section headers visible: "Personal Information", "Employment Details", "Contact & Compensation" (bold 14px, blue)
- [ ] Fields are paired as specified in the new field organization table (§3)
- [ ] Table has alternating row colors (white / `#F9FAFB`)
- [ ] Table row height is 30px with reasonable default column widths
- [ ] All CRUD operations (Add, Save, Delete) work without regression
- [ ] Reset Password and Export CSV work without regression
- [ ] Search filtering works in real-time
- [ ] Code compiles cleanly with `ant compile` (zero errors)
- [ ] `StaffStoreTest` passes
- [ ] `.form` file stays syntactically valid (NetBeans can open it)

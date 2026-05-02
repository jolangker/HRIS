# HRIS Dashboard — Data Staff Module Design

**Date:** 2026-05-02  
**Status:** Approved

---

## Overview

Desktop HRIS dashboard built with Java Swing. First phase implements the main layout and Data Staff module with in-memory storage.

## Technology Stack

- **Language:** Java 23
- **GUI:** Swing (built-in, zero dependencies)
- **Build:** Apache Ant (NetBeans project)
- **Storage:** In-memory (ArrayList-based `StaffStore`, master data stored in `MasterData`)

---

## Architecture: Modular Panels (Approach B)

```
src/hris/
├── HRISDashboard.java          Main JFrame — sidebar + CardLayout
├── model/
│   ├── Staff.java              Staff data model (POJO, 13 fields)
│   └── MasterData.java         Master data: position list, department list
├── store/
│   └── StaffStore.java         In-memory CRUD + search + seed data
└── ui/
    ├── StaffPanel.java         Data Staff module (table + form)
    ├── AttendancePanel.java    Placeholder
    ├── LeavePanel.java         Placeholder
    ├── OvertimePanel.java      Placeholder
    └── ApprovalPanel.java      Placeholder
```

### Class Responsibilities

| Class | Role |
|---|---|---|
| `Staff.java` | POJO with 14 fields (see below). Getters and setters. |
| `MasterData.java` | Static master data lists: `getPositions()`, `getDepartments()`, `getStatuses()`, `getGenders()`, `getEmploymentTypes()`. Provides predefined values for combo boxes. |
| `StaffStore.java` | In-memory store: `add()`, `update()`, `delete(String nip)`, `getAll()`, `search(String keyword)`. Also holds `getStaffList()` for Reporting Manager combo. Seeds 5-6 sample staff on construction. |
| `StaffPanel.java` | Top: search bar + JTable. Bottom: 2-column form (6 left, 6 right) + action buttons (Add, Save, Delete, Cancel). |
| `HRISDashboard.java` | JFrame (1000x700). Left sidebar (180px JList-style buttons). Right: CardLayout panel holding all module panels. |
| `AttendancePanel.java` | Placeholder with "Attendance Module — Coming Soon" label. |
| `LeavePanel.java` | Placeholder with "Leave Module — Coming Soon" label. |
| `OvertimePanel.java` | Placeholder with "Overtime Module — Coming Soon" label. |
| `ApprovalPanel.java` | Placeholder with "Approval Request Module — Coming Soon" label. |

---

## Data Staff Module — Fields

| # | Field | Type | Input | Required |
|---|---|---|---|---|
| 1 | NIP (Employee ID) | String | Text field | Yes |
| 2 | Full Name | String | Text field | Yes |
| 3 | Position | String | **JComboBox** (from MasterData) | No |
| 4 | Department | String | **JComboBox** (from MasterData) | No |
| 5 | Email | String | Text field | No |
| 6 | Phone | String | Text field | No |
| 7 | Hire Date | String (yyyy-MM-dd) | Text field | No |
| 8 | Address | String | Text area | No |
| 9 | Status | String (Active/Inactive) | **JComboBox** (from MasterData) | No |
| 10 | Gender | String (Male/Female) | **JComboBox** (from MasterData) | No |
| 11 | Birth Date | String (yyyy-MM-dd) | Text field | No |
| 12 | Salary | String | Text field | No |
| 13 | Employment Type | String | **JComboBox** (from MasterData) | No |
| 14 | Reporting Manager | String (NIP) | **JComboBox** (from StaffStore list) | No |

### Master Data (Hardcoded Lists)

**Positions:** Manager, HR Officer, Developer, Accountant, Marketing Lead, Staff, Senior Developer, Director

**Departments:** IT, HR, Finance, Marketing, Operations, Sales

**Statuses:** Active, Inactive

**Genders:** Male, Female

**Employment Types:** Full-Time, Part-Time, Probation, Contract, Intern

### Reporting Manager Behavior

- Combo box lists all staff as "NIP - Name" for selection.
- Stores the selected staff's NIP. Nullable (optional).
- When staff is deleted, Reporting Manager references to that NIP remain (no cascade).

---

## Data Staff Panel Layout (Option A: Top Table, Bottom Form)

```
┌──────────────────────────────────────────┐
│ [Search bar: by name, NIP, department...]│
├──────────────────────────────────────────┤
│  TABLE (JTable, ~60% height)             │
│  Columns: NIP | Name | Position | Dept | │
│           Status | Gender | Email        │
│  (select row to load into form below)    │
├─────────────┬────────────┬───────────────┤
│ FORM (2 col)│ FORM (2 col)│ BUTTONS      │
│  NIP        │  Address    │ [Add]        │
│  Full Name  │  Status ▾   │ [Save]       │
│  Position ▾ │  Gender ▾   │ [Delete]     │
│  Department▾│  Birth Date │ [Cancel]     │
│  Email      │  Salary     │              │
│  Phone      │  Hire Date  │              │
│  Empl Type ▾│  Rpt Mgr ▾  │              │
└─────────────┴────────────┴───────────────┘
▾ = JComboBox (dropdown)
```

## Sidebar Navigation

- 180px fixed left panel
- Items: Data Staff, Attendance, Leave, Overtime, Approval Request
- Active module highlighted blue
- Clicking switches the CardLayout panel on the right

## CRUD Behavior

- **View:** Table loads all staff on startup. Selecting a row populates the form.
- **Add:** Click Add → form clears → fill fields → click Save → appended to table.
- **Edit:** Select row → form populates → modify fields → click Save → row updates.
- **Delete:** Select row → click Delete → confirmation dialog → removes from store + table.
- **Search:** Type in search bar → filters table in real-time (matches NIP, name, department).
- **Cancel:** Clears form and deselects table row.
- **Validation:** NIP and Name required before save. Shows JOptionPane error if missing. NIP must be unique on add. Reporting Manager is optional (can be left blank).

## Error Handling

- NIP duplicate check on add
- Required field validation (NIP, Name)
- Delete confirmation dialog
- Search filters on key release
- Graceful empty-state when no staff exist

## Seed Data

`StaffStore` seeds 5 employees on construction:

1. EMP001 — John Doe — Manager — IT — Full-Time — Active — Male — no reporting manager
2. EMP002 — Jane Smith — HR Officer — HR — Full-Time — Active — Female — reports to EMP001
3. EMP003 — Bob Johnson — Developer — IT — Probation — Active — Male — reports to EMP001
4. EMP004 — Alice Brown — Accountant — Finance — Contract — Active — Female — reports to EMP001
5. EMP005 — Charlie Lee — Marketing Lead — Marketing — Full-Time — Active — Male — no reporting manager

## Testing

- `StaffStoreTest` — unit tests for add, search, update, delete, seed data
- Manual UI verification for layout, navigation, form behavior

## Future Modules (Out of Scope)

Attendance, Leave, Overtime, Approval Request — placeholder panels only. Each will follow the same modular panel pattern.

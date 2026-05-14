# Dashboard Module Implementation Plan

## 1. Goal
Build a role-based landing panel (`DashboardPanel`) that becomes the default module after login. It displays operational summary cards scoped by role:
- **Admin** sees organization-wide metrics.
- **Staff** sees self-scoped metrics.

---

## 2. Files to Create / Modify

| Action | File | Purpose |
|---|---|---|
| **Create** | `src/hris/ui/DashboardPanel.java` | Dashboard UI panel with summary cards and activity sections |
| **Create** | `src/hris/ui/DashboardPanel.form` | NetBeans GUI Builder descriptor (simple outer shell) |
| **Modify** | `src/hris/HRISDashboard.java` | Add Dashboard as first module in `addAllModules()` for default landing |
| **Modify** | `src/hris/store/StaffStore.java` | Add `countActive()` and `countAll()` |
| **Modify** | `src/hris/store/AttendanceStore.java` | Add `countTodayByStatus(String status)`, `getRecentToday(int limit)` |
| **Modify** | `src/hris/store/LeaveStore.java` | Add `countPending()`, `countPendingForNip(String nip)`, `getUpcomingApprovedForNip(String nip, int limit)` |
| **Modify** | `src/hris/store/OvertimeStore.java` | Add `countPending()`, `countPendingForNip(String nip)` |
| **Create** | `test/hris/DashboardPanelTest.java` | Plain `main()` test verifying metrics load for Admin and Staff roles |

---

## 3. Store Layer: New Aggregate Methods

Lightweight `COUNT(*)` SQL methods are preferred for performance over loading full rows into memory.

### `StaffStore.java`
- `public int countAll()`
- `public int countActive()` -- WHERE status = 'Active'

### `AttendanceStore.java`
- `public int countTodayByStatus(String status)` -- WHERE attendance_date = today AND status = ?
- `public List<Attendance> getRecentToday(int limit)` -- today's records ORDER BY clock_in DESC LIMIT ?

### `LeaveStore.java`
- `public int countPending()`
- `public int countPendingForNip(String nip)`
- `public List<LeaveRequest> getUpcomingApprovedForNip(String nip, int limit)`

### `OvertimeStore.java`
- `public int countPending()`
- `public int countPendingForNip(String nip)`

> `ApprovalRequestStore.countPendingForUser(Staff)` already exists and handles admin vs. manager scoping automatically.

---

## 4. UI Architecture: `DashboardPanel`

### Layout
- **Outer shell**: NetBeans `.form` with `BorderLayout`. Top: title label. Center: scrollable `JPanel`.
- **Card Grid**: A `JPanel` using `GridLayout(0, 2, 12, 12)` placed in the center. Cards are added dynamically in `postInit()` based on role.
- **Activity Section**: Below the cards, a `JPanel` containing titled `JScrollPane` tables for recent activity.

### Card Design (Simple Flat Colored Boxes)
Each card is a custom `JPanel` (`MetricCard`) with:
- **Background**: `Color.WHITE`
- **Border**: `CompoundBorder(LineBorder(AppStyles.BORDER, 1), EmptyBorder(12, 12, 12, 12))` plus a **4px colored left stripe** via `MatteBorder(0, 4, 0, 0, semanticColor)`.
- **Number**: `Font("Segoe UI", Font.BOLD, 28)`, color = semantic color.
- **Label**: `Font("Segoe UI", Font.PLAIN, 12)`, color = `AppStyles.MUTED_TEXT`.

---

## 5. Admin Dashboard Layout

### Row 1 -- People & Attendance (4 cards)
| Card | Color | Source |
|---|---|---|
| Total Active Employees | Primary `#3B82F6` | `staffStore.countActive()` |
| Present Today | Success `#22C55E` | `attendanceStore.countTodayByStatus("Present")` |
| Late Today | Warning `#F59E0B` | `attendanceStore.countTodayByStatus("Late")` |
| On Leave Today | Info `#6366F1` | `attendanceStore.countTodayByStatus("Leave")` |

### Row 2 -- Pending Requests (3 cards)
| Card | Color | Source |
|---|---|---|
| Pending Approvals | Danger `#EF4444` | `approvalRequestStore.countPendingForUser(currentUser)` |
| Pending Leave | Secondary `#6B7280` | `leaveStore.countPending()` |
| Pending Overtime | Secondary `#6B7280` | `overtimeStore.countPending()` |

> If a count is `0`, display `"0"` with the label unchanged.

### Section -- Today's Attendance Activity
- `JTable` with columns: **NIP, Name, Clock In, Clock Out, Status**
- Data: `attendanceStore.getRecentToday(10)` (max 10 rows)
- Uses `AppStyles.styleTable()` and `AppStyles.styleScrollPane()`
- **Empty state**: `"No attendance records for today."`

---

## 6. Staff Dashboard Layout

### Row 1 -- My Today (3 cards)
| Card | Color | Source |
|---|---|---|
| Today's Status | Primary `#3B82F6` | `attendanceStore.getTodayRecord(nip).getStatus()` or `"Not Recorded"` |
| Clock In | Success `#22C55E` | `attendanceStore.getTodayRecord(nip).getClockIn()` or `"-"` |
| Clock Out | Danger `#EF4444` | `attendanceStore.getTodayRecord(nip).getClockOut()` or `"-"` |

### Row 2 -- My Leave & Requests (2 cards)
| Card | Color | Source |
|---|---|---|
| Annual Leave Balance | Info `#6366F1` | `leaveStore.getBalancesForNip(nip, currentYear)` -> `remainingDays` |
| Pending My Requests | Warning `#F59E0B` | `approvalRequestStore.countPendingForUser(currentUser)` |

### Section -- My Latest Requests
- `JTable` with columns: **Request Type, Status, Requested At**
- Data: `approvalRequestStore.getSubmittedBy(nip, null)` limited to 5 most recent
- **Empty state**: `"No requests submitted."`

### Section -- Upcoming Approved Leave
- `JTable` with columns: **Leave Type, Start Date, End Date, Total Days**
- Data: `leaveStore.getUpcomingApprovedForNip(nip, 5)`
- **Empty state**: `"No upcoming approved leave."`

---

## 7. Refresh & Empty State Behavior

### Auto-Refresh
`DashboardPanel` adds a `ComponentListener` in `postInit()`:
```java
addComponentListener(new ComponentAdapter() {
    @Override
    public void componentShown(ComponentEvent e) { refreshDashboard(); }
});
```
`refreshDashboard()` re-runs all store queries and updates card values and tables.

### Empty States
- Cards show `"0"` or `"-"` with a subtle muted label when no data exists.
- Activity tables show a centered `"No records"` message instead of an empty table.

### Error Handling
Each metric query is wrapped in try/catch. On failure:
- The card displays `"Error"` in muted red.
- The exception is logged to stderr.
- The panel remains functional even if one query fails.

---

## 8. Data Scoping Rules

| Metric | Admin Query | Staff Query |
|---|---|---|
| Total Active | `countActive()` (all staff) | Hidden |
| Present/Late/Leave Today | `countTodayByStatus(...)` (all) | Hidden |
| Pending Approvals | `countPendingForUser(user)` (all pending) | `countPendingForUser(user)` (assigned to me as manager) |
| Pending Leave | `countPending()` (all) | `countPendingForNip(nip)` (my own) |
| Pending Overtime | `countPending()` (all) | `countPendingForNip(nip)` (my own) |
| My Leave Balance | Hidden | `getBalancesForNip(nip, year)` |
| Recent Activity | All staff today | My own records only |

---

## 9. HRISDashboard Wiring

In `src/hris/HRISDashboard.java`, modify `addAllModules()`:

```java
private void addAllModules() {
    boolean isAdmin = "Admin".equals(currentUser.getRole());

    // Dashboard FIRST so auto-click selects it as default landing
    addModule("Dashboard", new DashboardPanel(
        staffStore, attendanceStore, leaveStore, overtimeStore,
        approvalRequestStore, currentUser), sidebarPanel);

    if (isAdmin) {
        addModule("Data Staff", new StaffPanel(staffStore), sidebarPanel);
    }
    addModule("Profile", new ProfilePanel(staffStore), sidebarPanel);
    addModule("Attendance", new AttendancePanel(attendanceStore, correctionStore, currentUser), sidebarPanel);
    addModule("Leave", new LeavePanel(leaveStore, currentUser), sidebarPanel);
    addModule("Overtime", new OvertimePanel(overtimeStore, currentUser), sidebarPanel);
    addModule("Approval Request", new ApprovalPanel(approvalRequestStore, attendanceStore, leaveStore, overtimeStore, currentUser), sidebarPanel);
    if (isAdmin) {
        addModule("Settings", new SettingsPanel(), sidebarPanel);
    }
    // ... Change Password + Logout buttons (unchanged)
}
```

---

## 10. Testing Plan

### `test/hris/DashboardPanelTest.java` (plain `main()`)
1. **Setup**: Reset all stores. Seed 5 staff. Clock in 2 users. Submit 1 leave + 1 overtime.
2. **Admin View Test**: Instantiate `DashboardPanel` with EMP001 (Admin). Call `refreshDashboard()`. Verify no exceptions. Print PASS/FAIL for each metric.
3. **Staff View Test**: Instantiate with EMP003 (Staff, reports to EMP001). Verify self-scoped cards load. Verify Annual balance defaults to 12.
4. **Empty State Test**: Reset stores. Instantiate panel. Verify all cards show `"0"` or `"-"` without exceptions.

### Run after `ant test`:
```bash
java -cp "build/classes;build/test/classes;lib/swingx-all-1.6.5.jar;lib/mysql-connector-j-9.2.0.jar" hris.DashboardPanelTest
```

---

## 11. Implementation Order

1. Add aggregate `COUNT(*)` methods to `StaffStore`, `AttendanceStore`, `LeaveStore`, `OvertimeStore`.
2. Create `DashboardPanel.java` + `.form` with card grid and activity tables.
3. Wire `DashboardPanel` into `HRISDashboard.addAllModules()` as the first module.
4. Write `DashboardPanelTest.java`.
5. Run `ant compile` to verify no compile errors.
6. Run `DashboardPanelTest` to verify metrics load correctly.

---

## 12. References

- PRD: `docs/prd.md` (Sections 5.24 -- 5.28, Module 9: Dashboard)
- Architecture: `AGENTS.md` (Swing + CardLayout, NetBeans Forms, Store pattern)
- Styling: `src/hris/ui/AppStyles.java`
- Existing panel pattern: `src/hris/ui/ProfilePanel.java` / `ProfilePanel.form`

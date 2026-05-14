# Reports Module Implementation Plan

> **Project:** DeskHR  
> **Module:** Reports (Module 10 — PRD Section 5.29–5.34)  
> **Status:** Not implemented → Planned  
> **Date:** 2026-05-14  
> **Decisions made by:** Agent  

---

## 1. Executive Summary

This plan describes the complete build-out of the **Reports Module** for DeskHR. It is an **Admin-only** module that provides exportable operational reports for attendance, leave, overtime, and employee data. The implementation follows existing DeskHR architectural conventions (Swing + CardLayout, MySQL JDBC, plain `main()` tests, no external reporting libraries for Phase 1).

### Key Decisions

| Decision | Rationale |
|---|---|
| **CSV only for Phase 1** | Matches PRD "planned" status for PDF/Excel. No new JAR dependencies in this phase. |
| **Year + Month selector for Monthly Attendance** | Cleaner UX for a report explicitly named "Monthly". |
| **Gender breakdown in Department Distribution** | Data is free (existing `staff.gender` column) and valuable for HR. |
| **Dedicated `ReportsStore`** | Keeps reporting queries centralized and avoids bloating `AttendanceStore`, `LeaveStore`, etc. |
| **Generic `ReportResult` DTO** | One reusable structure for all 9 report types; simplifies `ReportsPanel` table model logic. |

---

## 2. Architecture

```
src/hris/
  model/
    report/
      ReportResult.java          → Generic DTO: headers[] + rows (List<Object[]>)
  store/
    ReportsStore.java            → 9 parameterized query methods + reset()
  ui/
    ReportsPanel.java            → NetBeans-compatible JPanel form
    ReportsPanel.form            → NetBeans GUI Builder descriptor
  HRISDashboard.java             → Wire module as admin-only
test/hris/
  ReportsStoreTest.java          → Plain main() tests (pattern-match existing tests)
docs/plans/
  reports-module-plan.md         → This document
```

---

## 3. Data Model

### 3.1 `ReportResult.java`

```java
package hris.model.report;

import java.util.List;

public class ReportResult {
    private final String[] headers;
    private final List<Object[]> rows;

    public ReportResult(String[] headers, List<Object[]> rows) {
        this.headers = headers;
        this.rows = rows;
    }

    public String[] getHeaders() { return headers; }
    public List<Object[]> getRows() { return rows; }
    public boolean isEmpty() { return rows == null || rows.isEmpty(); }
}
```

### 3.2 `ReportsStore.java` Public API

```java
public class ReportsStore {
    public ReportResult getDailyAttendanceReport(Date start, Date end,
                                                 String dept, String nip, String status);

    public ReportResult getMonthlyAttendanceReport(int year, int month,
                                                     String dept, String nip);

    public ReportResult getLateAttendanceReport(Date start, Date end,
                                                 String dept, String nip);

    public ReportResult getLeaveBalanceReport(int year,
                                               String dept, String nip, String leaveType);

    public ReportResult getLeaveUsageReport(Date start, Date end,
                                             String dept, String nip,
                                             String status, String leaveType);

    public ReportResult getOvertimeEmployeeReport(Date start, Date end,
                                                   String dept, String nip, String status);

    public ReportResult getOvertimeDepartmentReport(Date start, Date end,
                                                    String dept);

    public ReportResult getEmployeeListReport(String dept, String nip,
                                               String status, String role);

    public ReportResult getDepartmentDistributionReport(String dept, String status);

    public void reset();  // DELETE FROM attendance, leave_requests, etc. if needed for tests
}
```

---

## 4. SQL Query Designs

> All queries use `PreparedStatement`. `? IS NULL OR column = ?` pattern for optional filters.

### 4.1 Daily Attendance Report

```sql
SELECT a.attendance_date, a.nip, s.full_name, s.department,
       a.clock_in, a.clock_out, a.status, a.work_hours, a.notes
FROM attendance a
LEFT JOIN staff s ON a.nip = s.nip
WHERE a.attendance_date BETWEEN ? AND ?
  AND (? IS NULL OR s.department = ?)
  AND (? IS NULL OR a.nip = ?)
  AND (? IS NULL OR a.status = ?)
ORDER BY a.attendance_date DESC, s.full_name
```

**Columns:** Date, NIP, Name, Department, Clock In, Clock Out, Status, Work Hours, Notes

---

### 4.2 Monthly Attendance Report

```sql
SELECT a.nip, s.full_name, s.department,
       COUNT(*) AS total_days,
       SUM(CASE WHEN a.status = 'Present' THEN 1 ELSE 0 END) AS present_days,
       SUM(CASE WHEN a.status = 'Late'    THEN 1 ELSE 0 END) AS late_days,
       SUM(CASE WHEN a.status = 'Absent'  THEN 1 ELSE 0 END) AS absent_days,
       SUM(CASE WHEN a.status = 'Leave'   THEN 1 ELSE 0 END) AS leave_days,
       SUM(CAST(a.work_hours AS DECIMAL(5,2))) AS total_hours
FROM attendance a
LEFT JOIN staff s ON a.nip = s.nip
WHERE YEAR(a.attendance_date) = ? AND MONTH(a.attendance_date) = ?
  AND (? IS NULL OR s.department = ?)
  AND (? IS NULL OR a.nip = ?)
GROUP BY a.nip, s.full_name, s.department
ORDER BY s.full_name
```

**Columns:** NIP, Name, Department, Total Days, Present, Late, Absent, Leave, Total Hours

---

### 4.3 Late Attendance Report

Same as **Daily Attendance** with fixed filter `a.status = 'Late'`.

**Columns:** Date, NIP, Name, Department, Clock In, Clock Out, Work Hours, Notes

---

### 4.4 Leave Balance Report

```sql
SELECT s.nip, s.full_name, s.department, lb.leave_type, lb.year,
       lb.entitlement_days, lb.used_days, lb.pending_days,
       (lb.entitlement_days - lb.used_days - lb.pending_days) AS remaining_days
FROM leave_balances lb
LEFT JOIN staff s ON lb.nip = s.nip
WHERE lb.year = ?
  AND (? IS NULL OR s.department = ?)
  AND (? IS NULL OR lb.nip = ?)
  AND (? IS NULL OR lb.leave_type = ?)
ORDER BY s.full_name, lb.leave_type
```

**Columns:** NIP, Name, Department, Leave Type, Year, Entitlement, Used, Pending, Remaining

---

### 4.5 Leave Usage Report

```sql
SELECT lr.nip, s.full_name, s.department, lr.leave_type,
       lr.start_date, lr.end_date, lr.total_days, lr.reason,
       lr.status, lr.requested_at, lr.reviewed_at, lr.reviewer_notes
FROM leave_requests lr
LEFT JOIN staff s ON lr.nip = s.nip
WHERE lr.start_date BETWEEN ? AND ?
  AND (? IS NULL OR s.department = ?)
  AND (? IS NULL OR lr.nip = ?)
  AND (? IS NULL OR lr.status = ?)
  AND (? IS NULL OR lr.leave_type = ?)
ORDER BY lr.requested_at DESC
```

**Columns:** NIP, Name, Department, Leave Type, Start Date, End Date, Total Days, Reason, Status, Requested At, Reviewed At, Reviewer Notes

---

### 4.6 Overtime Employee Report

```sql
SELECT o.nip, s.full_name, s.department, o.overtime_date,
       o.start_time, o.end_time, o.duration_hours, o.reason,
       o.status, o.requested_at, o.reviewed_at
FROM overtime_requests o
LEFT JOIN staff s ON o.nip = s.nip
WHERE o.overtime_date BETWEEN ? AND ?
  AND (? IS NULL OR s.department = ?)
  AND (? IS NULL OR o.nip = ?)
  AND (? IS NULL OR o.status = ?)
ORDER BY o.overtime_date DESC
```

**Columns:** NIP, Name, Department, Overtime Date, Start Time, End Time, Duration (hrs), Reason, Status, Requested At, Reviewed At

---

### 4.7 Overtime Department Report

```sql
SELECT s.department,
       COUNT(*) AS total_requests,
       SUM(o.duration_hours) AS total_hours,
       SUM(CASE WHEN o.status = 'Approved'  THEN 1 ELSE 0 END) AS approved_count,
       SUM(CASE WHEN o.status = 'Rejected'  THEN 1 ELSE 0 END) AS rejected_count,
       SUM(CASE WHEN o.status = 'Pending'   THEN 1 ELSE 0 END) AS pending_count,
       SUM(CASE WHEN o.status = 'Cancelled' THEN 1 ELSE 0 END) AS cancelled_count
FROM overtime_requests o
LEFT JOIN staff s ON o.nip = s.nip
WHERE o.overtime_date BETWEEN ? AND ?
  AND (? IS NULL OR s.department = ?)
GROUP BY s.department
ORDER BY total_hours DESC
```

**Columns:** Department, Total Requests, Total Hours, Approved, Rejected, Pending, Cancelled

---

### 4.8 Employee List Report

```sql
SELECT nip, full_name, position, department, email, phone,
       hire_date, address, status, gender, birth_date,
       salary, employment_type, reporting_manager, role
FROM staff
WHERE (? IS NULL OR department = ?)
  AND (? IS NULL OR nip = ?)
  AND (? IS NULL OR status = ?)
  AND (? IS NULL OR role = ?)
ORDER BY full_name
```

**Security:** `password_hash` is **never** selected.

**Columns:** NIP, Full Name, Position, Department, Email, Phone, Hire Date, Address, Status, Gender, Birth Date, Salary, Employment Type, Reporting Manager, Role

---

### 4.9 Department Distribution Report

```sql
SELECT department,
       COUNT(*) AS total_employees,
       SUM(CASE WHEN status = 'Active'   THEN 1 ELSE 0 END) AS active_count,
       SUM(CASE WHEN status = 'Inactive' THEN 1 ELSE 0 END) AS inactive_count,
       SUM(CASE WHEN gender = 'Male'     THEN 1 ELSE 0 END) AS male_count,
       SUM(CASE WHEN gender = 'Female'   THEN 1 ELSE 0 END) AS female_count
FROM staff
WHERE (? IS NULL OR department = ?)
  AND (? IS NULL OR status = ?)
GROUP BY department
ORDER BY total_employees DESC
```

**Columns:** Department, Total Employees, Active, Inactive, Male, Female

---

## 5. UI Design: `ReportsPanel`

### 5.1 Layout Strategy (NetBeans Form Editor)

Use a **BorderLayout** on the root panel:

```
+----------------------------------------------------------+
|  NORTH: Filter Panel (GridBagLayout or FlowLayout wraps) |
|  - Report Type combo                                     |
|  - Date / Year / Month pickers                           |
|  - Department, Employee, Status, Leave Type combos       |
|  - [Generate] [Export CSV] [Export PDF▼] [Export Excel▼]|
+----------------------------------------------------------+
|  CENTER: JScrollPane → JTable (preview)                  |
+----------------------------------------------------------+
|  SOUTH: Status label ("Ready" / "X rows found")          |
+----------------------------------------------------------+
```

### 5.2 Filter Control Matrix

| Report Type | Date Range | Year/Month | Dept | Employee | Status | Leave Type |
|---|---|---|---|---|---|---|
| Daily Attendance | ✅ | ❌ | ✅ | ✅ | ✅ Present/Late/Absent/Leave | ❌ |
| Monthly Attendance | ❌ | ✅ | ✅ | ✅ | ❌ | ❌ |
| Late Attendance | ✅ | ❌ | ✅ | ✅ | ❌ (fixed Late) | ❌ |
| Leave Balance | ❌ | ✅ | ✅ | ✅ | ❌ | ✅ |
| Leave Usage | ✅ | ❌ | ✅ | ✅ | ✅ Pending/Approved/Rejected/Cancelled | ✅ |
| Overtime Employee | ✅ | ❌ | ✅ | ✅ | ✅ Pending/Approved/Rejected/Cancelled | ❌ |
| Overtime Department | ✅ | ❌ | ✅ | ❌ | ❌ | ❌ |
| Employee List | ❌ | ❌ | ✅ | ✅ | ✅ Active/Inactive | ❌ |
| Department Distribution | ❌ | ❌ | ✅ | ❌ | ✅ Active/Inactive | ❌ |

> When the user changes **Report Type**, `postInit()` logic hides/shows the relevant filter controls and repopulates `cmbStatus`.

### 5.3 Data Binding

| Combo | Data Source |
|---|---|
| `cmbReportType` | Hard-coded string array of 9 report names |
| `cmbDepartment` | `MasterData.getDepartments()` + `"All"` at index 0 |
| `cmbEmployee` | `staffStore.getAll()` → map to `"NIP - Full Name"` + `"All"` |
| `cmbStatus` | Dynamically populated per report type |
| `cmbLeaveType` | `MasterData.getLeaveTypes()` + `"All"` |
| `cmbYear` | Current year ± 5 |
| `cmbMonth` | `01 January` … `12 December` (store integer value) |

### 5.4 Preview Table

- `DefaultTableModel` with `isCellEditable() { return false; }`
- `AppStyles.styleTable(tblPreview)` + `styleScrollPane(scrollPreview)`
- Dynamic columns: set according to `ReportResult.getHeaders()`
- Row height 26, selection blue (`AppStyles.PRIMARY`)
- Horizontal scroll enabled for wide reports (Leave Usage, Employee List)

### 5.5 Generate Button Behavior

1. Validate that required filters are populated.
2. Call the appropriate `ReportsStore` method.
3. If `ReportResult.isEmpty()`:
   - Show `JOptionPane.INFORMATION_MESSAGE`: *"No records match the selected filters."*
   - Clear table model.
4. If rows exist:
   - Set column headers.
   - Populate rows.
   - Update `lblStatus`: `"X rows found"`.
5. On `RuntimeException` / `SQLException`:
   - Show `JOptionPane.ERROR_MESSAGE`: *"Failed to load report. Please check the database connection."*

### 5.6 Export CSV Behavior

1. `JFileChooser` with suggested filename: `{ReportType}_YYYY-MM-DD.csv`
2. If no preview data exists, prompt user: *"No data to export. Generate the report first."*
3. Write UTF-8 BOM + metadata header block:
   ```
   Report: Daily Attendance Report
   Filters: Date Range=2024-01-01 to 2024-01-31, Department=IT, Employee=All, Status=All
   Generated: 2024-06-15 10:30:00
   ```
4. Write header row + data rows using `escapeCsv()`.
5. Show success dialog with absolute path.

### 5.7 Export PDF / Excel Placeholders

- Buttons visible but **disabled** with tooltip: *"Planned for Phase 2 (JasperReports / Apache POI)."*
- Keeps UI layout stable for future upgrade.

---

## 6. Integration into `HRISDashboard`

### 6.1 Constructor Changes

```java
private final ReportsStore reportsStore;

public HRISDashboard(Staff currentUser) {
    // ... existing stores ...
    this.reportsStore = new ReportsStore();
    // ...
}
```

### 6.2 `addAllModules()` Changes

Inside `if (isAdmin)` block, add before Settings:

```java
addModule("Reports", new ReportsPanel(reportsStore, staffStore), sidebarPanel);
```

This makes **Reports** Admin-only, hidden from Staff, and wired into the existing CardLayout/sidebar pattern.

---

## 7. Testing Plan

Create `test/hris/ReportsStoreTest.java` following the existing plain-`main()` test convention.

### 7.1 Test Cases

| # | Test | Expected Result |
|---|---|---|
| 1 | `testDailyAttendanceReturnsRows` | At least 1 row for seeded clock-in data |
| 2 | `testDailyAttendanceFiltersByDepartment` | Rows only from selected department |
| 3 | `testMonthlyAttendanceAggregationMath` | Sum of present + late + absent + leave = total_days |
| 4 | `testLateAttendanceOnlyReturnsLate` | Every row status = "Late" |
| 5 | `testLeaveBalanceRemainingFormula` | `remaining = entitlement - used - pending` for all rows |
| 6 | `testLeaveUsageDateRangeFilter` | `start_date` within selected range |
| 7 | `testOvertimeEmployeeDurationPositive` | `duration_hours > 0` for all rows |
| 8 | `testOvertimeDepartmentGroupedByDept` | No duplicate department names in result |
| 9 | `testEmployeeListExcludesPasswordHash` | Headers do not contain "password" |
| 10 | `testDepartmentDistributionTotals` | `active + inactive = total_employees` per row |
| 11 | `testEmptyResultHasHeaders` | `getHeaders()` non-null, `getRows()` empty |
| 12 | `testNullFilterPassesAll` | Passing `"All"` (mapped to SQL NULL) returns broader set |

All tests call `check(name, condition)` → print PASS/FAIL and `System.exit(1)` on failure.

### 7.2 Manual UI Test Checklist

- [ ] Admin login → sidebar shows "Reports"
- [ ] Staff login → sidebar does **not** show "Reports"
- [ ] Switching report types dynamically shows/hides correct filters
- [ ] "Generate" with no matching data shows empty-state dialog
- [ ] CSV export produces readable file with metadata header
- [ ] CSV special characters (commas, quotes, newlines) are escaped correctly
- [ ] Table auto-sizes columns reasonably for each report type
- [ ] Error dialog appears if MySQL is offline

---

## 8. Security & Compliance

| Concern | Mitigation |
|---|---|
| **Admin-only access** | Wired inside `if (isAdmin)` in `HRISDashboard` |
| **No password exposure** | `Employee List Report` explicitly omits `password_hash` |
| **SQL injection** | Every filter uses `PreparedStatement` with parameter binding |
| **Sensitive auth data** | ReportResult never contains session tokens, credentials, or internal IDs |
| **Organization-wide aggregation** | Allowed only because module is gated to Admin role |

---

## 9. Database Schema Impact

**No schema changes required.** Existing indexes are sufficient for the target scale (~100 employees):

| Table | Existing Relevant Index |
|---|---|
| `attendance` | `uk_attendance (nip, attendance_date)` |
| `leave_requests` | `idx_leave_requests_dates (start_date, end_date)` |
| `overtime_requests` | `idx_overtime_requests_date (overtime_date)` |
| `leave_balances` | `idx_leave_balance_nip_year (nip, year)` |

If performance issues arise at scale, add composite indexes:
```sql
CREATE INDEX idx_attendance_date_status ON attendance(attendance_date, status);
CREATE INDEX idx_overtime_dept_date ON overtime_requests(overtime_date, nip); -- via staff join
```

---

## 10. Phase Breakdown

### Phase 1 — Backend Foundation
- Create `src/hris/model/report/ReportResult.java`
- Create `src/hris/store/ReportsStore.java` with all 9 query methods
- Add `reset()` for test isolation

### Phase 2 — UI Panel
- Create `src/hris/ui/ReportsPanel.java` + `.form` in NetBeans GUI Builder
- Implement dynamic filter visibility in `postInit()`
- Implement preview table with `DefaultTableModel`
- Style all components via `AppStyles`

### Phase 3 — Integration & Export
- Wire `ReportsPanel` into `HRISDashboard.addAllModules()` as admin-only
- Implement CSV export with metadata header and `escapeCsv()`
- Add disabled placeholder buttons for PDF/Excel

### Phase 4 — Testing
- Create `test/hris/ReportsStoreTest.java`
- Run `ant test` then execute `java -cp ... hris.ReportsStoreTest`
- Verify all PASS; fix SQL or mapping issues

### Phase 5 — Polish (Optional)
- Save last-used filters to `java.util.prefs.Preferences`
- Add quick-date presets (Today, This Week, This Month, Last Month)
- Column width auto-fit for wide reports

---

## 11. Future Enhancements (Post-Phase 1)

| Enhancement | Dependency |
|---|---|
| PDF export | Add `jasperreports-x.x.x.jar` to `lib/` and `javac.classpath` |
| Excel export | Add `poi-ooxml-x.x.x.jar` to `lib/` and `javac.classpath` |
| Chart visualizations | Use JFreeChart or JasperReports charts |
| Scheduled email reports | Out of scope (PRD excludes notifications) |
| Saved report templates | Extend UI with "Save Template" / "Load Template" buttons |

---

## 12. Risks & Mitigations

| Risk | Impact | Mitigation |
|---|---|---|
| Wide reports overflow table width | Medium | Enable horizontal scroll; use concise column headers |
| Date pickers (`JXDatePicker`) not available in form editor | Low | Instantiate programmatically in `postInit()` if needed |
| Employee combo slow with 100+ staff | Low | ~100 rows is trivial for Swing; no virtualization needed |
| MySQL `SUM(CAST(work_hours AS DECIMAL))` fails on non-numeric values | Low | `work_hours` is already controlled by `AttendanceStore` |
| JasperReports/POI not on classpath yet | Low | PDF/Excel are Phase 2; UI placeholders prevent user confusion |

---

## 13. Acceptance Criteria (from PRD Module 10)

- [ ] Admin can access the **Reports** module from the sidebar
- [ ] Staff **cannot** access the Reports module (menu hidden)
- [ ] Admin can generate **9 report types** using dynamic filters
- [ ] Report preview shows matching data before export
- [ ] CSV export works **without** external reporting libraries
- [ ] PDF and Excel exports are **planned** (placeholder buttons acceptable)
- [ ] Reports **exclude** password hashes and authentication-sensitive fields
- [ ] Empty states and database errors are handled with user-friendly messages

---

*End of Plan*

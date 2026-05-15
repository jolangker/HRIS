# Product Requirements Document (PRD)
## DeskHR

> **Status legend:** ✅ Implemented &nbsp; 🚧 Placeholder ("Coming Soon") &nbsp; ❌ Not implemented

---

# 1. Executive Summary

## Product Name
DeskHR

## Product Vision
Build an internal Human Resource Information System (HRIS) desktop application called DeskHR that centralizes employee management, attendance tracking, leave management, overtime requests, and approval workflows into a single secure operational platform.

The application aims to reduce manual HR administration, improve data accuracy, shorten approval cycles, and provide operational visibility for HR teams and management.

## Product Goals
- ✅ Centralize employee data
- ✅ Simplify attendance recording
- ✅ Digitize leave requests
- ✅ Digitize overtime requests
- ✅ Provide simple approval workflow
- ✅ Reduce manual HR administration

## Success Metrics
- ✅ Attendance can be recorded digitally
- ✅ Leave requests can be submitted and approved
- ✅ Overtime requests can be submitted and approved
- ✅ Employee data stored centrally
- ✅ Reports can be generated successfully

---

# 2. Product Scope

## Included Modules
1. ✅ **Authentication & Session Management** — Login/logout, password hashing, session singleton
2. ✅ **Data Staff** — Full CRUD, real-time search, CSV export, password reset
3. ✅ **Profile** — Read-only self-profile display for both Admin and Staff
4. ✅ **Settings (Master Data)** — Manage dropdown values (positions, departments, statuses, genders, employment types, roles, leave types, leave statuses)
5. ✅ **Attendance** — Clock in/out, auto-status, correction requests, CSV export
6. ✅ **Leave** — Leave request submission, balance tracking, approval workflow, attendance integration
7. ✅ **Overtime** — Submission, history, approval via centralized approval
8. ✅ **Approval Request** — Centralized approval inbox with admin and manager routing for attendance corrections and leave requests
9. ✅ **Dashboard** — Role-based landing page with operational summary cards and quick visibility into HR activity
10. ✅ **Reports** — Admin-only reporting module for attendance, leave, overtime, and employee data exports

## Out of Scope (Phase 1)
- Payroll processing
- Mobile application
- Biometric integration
- Face recognition
- Multi-company support
- Advanced analytics
- Staff import (CSV/Excel)
- Advanced reporting engine (JasperReports / Apache POI)
- Notifications (in-app, desktop, email)
- Audit logging

---

# 3. Target Users

## Admin
Responsibilities:
- ✅ Manage employee records (CRUD)
- ✅ Monitor attendance
- ✅ Approve attendance correction requests and leave requests
- ✅ Configure organizational data (Settings / Master Data)
- ✅ Manage Annual leave entitlements
- ✅ Generate reports
- ✅ Manage user accounts and permissions (reset password, assign roles)

## Staff
Responsibilities:
- ✅ View personal profile
- ✅ Change own password
- ✅ View personal attendance
- ✅ Submit leave requests (Annual, Sick, Unpaid)
- ✅ Submit overtime requests
- ✅ Track approval status
- ✅ Request attendance corrections

---

# 4. User Roles & Permissions

| Feature | Admin | Staff |
|---|---|---|
| View Data Staff (all employees) | ✅ Yes | ❌ No (menu hidden) |
| Create Staff | ✅ Yes | ❌ No |
| Edit Staff | ✅ Yes | ❌ No |
| Delete Staff | ✅ Yes | ❌ No |
| Reset Staff Password | ✅ Yes | ❌ No |
| View Profile (self) | ✅ Yes | ✅ Yes |
| Change Own Password | ✅ Yes | ✅ Yes |
| View Settings (Master Data) | ✅ Yes | ❌ No (menu hidden) |
| View Attendance | ✅ Yes | ✅ Self Only |
| Manage Attendance | ✅ Yes | ❌ No |
| Submit Leave | ✅ Yes (own only) | ✅ Yes (own only) |
| Approve Leave | ✅ Yes (all) | ✅ Yes (direct reports only) |
| View Leave Balances | ✅ Yes (own + all via admin) | ✅ Yes (own only) |
| Manage Leave Entitlements | ✅ Yes | ❌ No |
| Submit Overtime | ✅ Yes | ✅ Yes |
| Approve Overtime | ✅ Yes | ✅ No |
| View Approval Inbox | ✅ Yes | ✅ Assigned Only |
| Approve / Reject Requests | ✅ Yes | ✅ Assigned Only |
| View Own Request Status | ✅ Yes | ✅ Yes |
| View Dashboard | ✅ Yes | ✅ Yes |
| View Organization-wide Dashboard Metrics | ✅ Yes | ❌ No |
| View Reports | ✅ Yes | ❌ No |

---

# 5. Functional Requirements

# Module 1: Authentication & Session Management ✅

## Objective
Secure login with role-based menu access and session persistence.

## Features

### 5.1 Login ✅
- Email + password authentication
- SHA-256 password hashing (stored in `staff` table `password_hash` column)
- `LoginFrame` → validates against `StaffStore.findByEmail()`
- On success, opens `HRISDashboard` with the authenticated `Staff` object

### 5.2 Session Management ✅
- `AuthSession` singleton holds the currently logged-in user
- `isAdmin()` and `isStaff()` role checks
- `logout()` clears the session

### 5.3 Role-Based Menu ✅
- **Admin** sees: Data Staff, Profile, Attendance, Leave, Overtime, Approval Request, Reports, Settings, Change Password, Logout
- **Staff** sees: Profile, Attendance, Leave, Overtime, Approval Request, Change Password, Logout
- Data Staff and Settings are hidden from non-admin users

### 5.4 Password Management ✅
- **Admin reset:** Generates random 10-character password, displays it in a dialog, hashes with SHA-256 before storing
- **Self-service change:** `ChangePasswordDialog` — user enters old password (verified against stored hash), then new password, both confirmed

---

# Module 2: Data Staff ✅

## Objective
Provide centralized employee master data management.

## Features

### 5.5 Employee Table ✅
- 10-column JTable view: NIP, Name, Position, Department, Status, Gender, Email, Employment Type, Reporting Manager, Role
- Data loaded from MySQL `staff` table

### 5.6 Real-Time Search ✅
- Single text field with live keystroke filtering
- Searches across: NIP, full name, department, position, email, role
- Case-insensitive SQL `LIKE` queries
- Empty search returns all staff

### 5.7 Add Employee ✅
- All 14 fields editable: NIP, Full Name, Position, Department, Email, Phone, Hire Date (JXDatePicker), Address, Status (dropdown), Gender (dropdown), Birth Date (JXDatePicker), Salary, Employment Type (dropdown), Reporting Manager, Role (dropdown)
- Required fields: NIP, Full Name, Email
- Auto-generates random 10-character password on add
- Checks for duplicate NIP and duplicate email before insert
- Shows temporary password dialog after adding

### 5.8 Edit Employee ✅
- Select a row → fields populate → modify → Save
- Calls `StaffStore.update()` — updates all fields except NIP and password_hash

### 5.9 Delete Employee ✅
- Select a row → confirmation dialog → `StaffStore.delete(nip)`

### 5.10 Reset Password (Admin) ✅
- Admin selects a staff record → "Reset Password" button
- Generates new random 10-character password
- Hashes with SHA-256 and stores in database
- Shows the plain-text password in a dialog for the admin to share

### 5.11 Export CSV ✅
- "Export CSV" button on StaffPanel
- Save dialog to choose file location
- Writes all staff data from table using `PrintWriter` with proper CSV escaping
- No external library required

### 5.12 Import (CSV/Excel) ❌
- Not implemented

### 5.13 Dropdown Data Sources ✅
- Position, Department, Status, Gender, Employment Type, Role — all populated from `MasterData` facade → `MasterDataStore` singleton → MySQL `master_data` table

---

# Module 3: Profile ✅

## Objective
Provide read-only self-profile display for all logged-in users.

## Features

### 5.14 Self-Profile View ✅
- Displays all 14 fields as label-value pairs for the currently logged-in user
- Resolves reporting manager NIP to full name for display
- Available to both Admin and Staff roles
- Read-only — no edit capability (editing is done via Data Staff for admins)

---

# Module 4: Settings (Master Data) ✅

## Objective
Manage reference/dropdown data used across the application.

## Features

### 5.15 Master Data Management ✅
- Tabbed interface — one tab per category
- Default categories (auto-seeded on first run):
  - **Positions** — Manager, HR Officer, Developer, Accountant, Marketing Lead, Staff, Senior Developer, Director
  - **Departments** — IT, HR, Finance, Marketing, Operations, Sales
  - **Statuses** — Active, Inactive
  - **Genders** — Male, Female
  - **Employment Types** — Full-Time, Part-Time, Probation, Contract, Intern
  - **Roles** — Admin, Staff
- Per category: Add, Edit, Delete, Cancel buttons
- Only Admin role can access this panel

---

# Module 5: Attendance ✅

## Objective
Track employee attendance and working hours.

> **Status:** Fully implemented with MySQL-backed persistence, role-based views, and correction workflow.

### Implemented Features

### 5.16 Clock In / Clock Out ✅
- Real-time clock display in dashboard sidebar (updates every second)
- Self-service **Clock In** / **Clock Out** buttons in sidebar (available to both Admin and Staff)
- Creates today's attendance record with current time
- Prevents duplicate clock-in and double clock-out

### 5.17 Auto-Status Detection ✅
- Configurable office start time and late tolerance via **Office Hours** dialog (Admin only)
- Auto-calculates `Present` / `Late` status on clock in
- Config values stored in `config` table (`office_start_time`, `late_tolerance_minutes`)
- Auto-calculates work hours on clock out

### 5.18 Attendance Records Table ✅
- Tabbed interface: **Attendance Records** and **Correction Requests**
- Columns: Date, NIP, Name, Clock In, Clock Out, Status, Work Hours, Notes
- **Admin:** Full CRUD via "Attendance Entry" form panel (add, edit, delete)
- **Admin:** Live search, date range filter, CSV export
- **Staff:** View-only of own records (scoped to self)
- Panel auto-refreshes on tab switch (ComponentListener)

### 5.19 Correction Requests ✅
- **Staff:** "New Request" button opens dialog to select a past record and propose changes
- Correction stores: original values, requested values, reason
- **Admin:** "Correction Requests" tab shows pending requests with Approve/Reject buttons
- Approved corrections update the original attendance record via transaction
- Filter by status (All / Pending / Approved / Rejected)
- Separate `attendance_corrections` table for audit trail

### Data Model
- **`attendance`** — id, nip, attendance_date, clock_in, clock_out, status, work_hours, notes, timestamps
- **`attendance_corrections`** — id, attendance_id, nip, current_*, requested_*, reason, status, reviewed_by/at
- **`config`** — key-value store for system settings (office_start_time, late_tolerance_minutes)

### Master Data
- New category: **Attendance Statuses** — Present, Late, Absent, Leave
- New category: **Correction Statuses** — Pending, Approved, Rejected

---

# Module 6: Leave ✅

## Objective
Manage employee leave requests and balances with centralized approval workflow.

> **Status:** Fully implemented with MySQL-backed persistence, balance tracking, attendance integration, and approval workflow.

### Implemented Features

#### 5.20 Leave Request Submission ✅
- **My Requests** tab with status filter (All / Pending / Approved / Rejected)
- "New Leave Request" dialog with:
  - Leave type dropdown: Annual, Sick, Unpaid (from `MasterData`)
  - Start / End date pickers (`JXDatePicker`)
  - Auto-calculated total days (inclusive calendar days)
  - Reason text area
- Validation: required fields, end date >= start date, overlapping detection
- Annual leave requires sufficient balance; Sick and Unpaid bypass balance checks

#### 5.21 Leave Balance Tracking ✅
- **Balances** tab with year selector
- Displays: Entitlement, Used, Pending, Remaining per leave type
- Annual leave default entitlement: 12 days per employee per year
- Balance rows created lazily on first view or submission
- Pending requests increase `pending_days`; approved requests move to `used_days`; rejected requests release `pending_days`

#### 5.22 Admin Leave Management ✅
- **All Requests** tab (Admin only): view all leave requests with filters
- **Manage Balances** tab (Admin only): update entitlement days per employee per year per leave type

#### 5.23 Approval Workflow Integration ✅
- Submitted leave creates a row in `approval_requests` with type "Leave Request"
- Direct-manager routing using `staff.reporting_manager` (fallback to admin-only if null)
- Approval/rejection handled centrally via **Approval Request** panel
- Approved leave automatically creates `attendance` rows with status `Leave`
- Rejected leave updates status without creating attendance rows
- Approval blocked if attendance already has clock-in/out for the date

### Data Model
- **`leave_requests`** — id, nip, leave_type, start_date, end_date, total_days, reason, status, requested_at, reviewed_at, reviewed_by, reviewer_notes, timestamps
- **`leave_balances`** — id, nip, leave_type, year, entitlement_days, used_days, pending_days, timestamps

### Master Data
- New category: **Leave Types** — Annual, Sick, Unpaid
- New category: **Leave Statuses** — Pending, Approved, Rejected, Cancelled

---

# Module 7: Overtime ✅

Manage overtime submissions and approvals.

> **Status:** Implemented. OvertimePanel with My/All Requests tabs, duration auto-calculation, overlap validation, and centralized approval.

### Functional Requirements

- ✅ Overtime request submission (date, start/end time, reason)
- ✅ Overtime duration validation
- ✅ Overtime request approval
- ✅ Overtime history tracking
- Statuses: Pending, Approved, Rejected, Cancelled

---

# Module 8: Approval Request ✅

## Objective
Provide centralized workflow approval management.

> **Status:** Implemented for attendance correction requests and leave requests.
> Generic `approval_requests` table with request-type-specific side effects.

### Implemented Features
- Unified approval inbox for admins and reporting managers
- Approve / Reject actions with store-level authorization
- Automatic routing to reporting manager (fallback to admin)
- Approval history with timestamps and reviewer notes
- Synchronization between `approval_requests` and type-specific tables (`attendance_corrections`, `leave_requests`)
- Backfill for existing attendance corrections
- Leave request details rendered in panel: employee info, dates, reason, balance snapshot
- Attendance row creation on leave approval
- Block approval when attendance has clock-in/out

### Excluded from V1
- In-app notifications
- ✅ Overtime request approval (via centralized approval panel)
- Multi-level approval chains
- Leave cancellation workflow

---

# Module 9: Dashboard ✅

## Objective
Provide a role-based landing module that gives users a quick operational summary after login.

> **Status:** Implemented. `DashboardPanel` with metric cards and activity tables, auto-refresh on tab show, role-scoped data.
> Uses `StaffStore`, `AttendanceStore`, `LeaveStore`, `OvertimeStore`, `ApprovalRequestStore` for aggregate queries without loading full rows into memory.

### Functional Requirements

#### 5.24 Dashboard Navigation ✅
- **Dashboard** added as the first module in `HRISDashboard.addAllModules()` — sidebar button sits above all others
- Default auto-click lands on Dashboard after login (existing sidebar auto-click logic clicks the first button)
- Visible to both Admin and Staff (no role gate)
- Uses existing `HRISDashboard` CardLayout pattern; no special wiring needed

#### 5.25 Admin Dashboard Widgets ✅
- **Active Employees** — `staffStore.countActive()` (WHERE status = 'Active')
- **Present Today** — `attendanceStore.countTodayByStatus("Present")`
- **Late Today** — `attendanceStore.countTodayByStatus("Late")`
- **On Leave Today** — `attendanceStore.countTodayByStatus("Leave")`
- **Pending Approvals** — `approvalRequestStore.countPendingForUser(currentUser)` (all pending)
- **Pending Leave** — `leaveStore.countPending()` (all pending leave requests)
- **Pending Overtime** — `overtimeStore.countPending()` (all pending overtime requests)
- **Today's Attendance Activity** — JTable with NIP, Name, Clock In, Clock Out, Status columns (max 10 rows from `attendanceStore.getRecentToday(10)`)
- Cards arranged as a 4-column grid in row 1, 3-column grid in row 2

#### 5.26 Staff Dashboard Widgets ✅
- **Today's Status** — `attendanceStore.getTodayRecord(nip).getStatus()` or "Not Recorded"
- **Clock In** — today's clock-in time or "\u2014"
- **Clock Out** — today's clock-out time or "\u2014"
- **Annual Leave Balance** — remaining days from `leaveStore.getBalancesForNip(nip, year)` — defaults to 12
- **Pending My Requests** — `approvalRequestStore.countPendingForUser(currentUser)` (own submitted)
- **My Latest Requests** — JTable with Request Type, Status, Requested At (last 5 via `approvalRequestStore.getSubmittedBy(nip, null)`)
- **Upcoming Approved Leave** — JTable with Leave Type, Start Date, End Date, Total Days (next 5 via `leaveStore.getUpcomingApprovedForNip(nip, 5)`)
- Cards arranged as a 3-column grid in row 1, 2-column grid in row 2

#### 5.27 Dashboard Data Rules ✅
- Admin metrics use `countActive()`, `countTodayByStatus()`, `countPending()`, `countPendingForUser()` — all organization-wide
- Staff metrics scoped to self: `getTodayRecord(nip)`, `getBalancesForNip(nip)`, `getUpcomingApprovedForNip(nip)`, `getSubmittedBy(nip)`
- Pending approval count uses existing `ApprovalRequestStore.countPendingForUser()` which handles admin (all) vs. manager (assigned only) scoping
- Values refresh via `ComponentListener` on `componentShown` — no manual refresh needed

#### 5.28 Dashboard Empty States ✅
- Activity tables show italic muted message when no data exists (e.g. "No attendance records for today.", "No requests submitted.", "No upcoming approved leave.")
- Card values show `"0"` or `"\u2014"` (em dash) for empty/missing data
- Each metric query wrapped in try/catch — failed queries show `"0"` and log to stderr; panel remains functional

### Implementation Details
- **Card design:** Rounded white cards (8px radius) with 3px colored top accent bar, 20px bold value in semantic color, 11px muted label. Compound border with custom `RoundedBorder` class using antialiased `Graphics2D`.
- **Layout:** Cards split into separate `GridLayout(1, N)` rows with 12px vertical gap between rows — no empty cells. Admin: 4 + 3 columns. Staff: 3 + 2 columns.
- **Activity tables:** Alternating row colors, no grid lines, compact 30px row height, styled header with bottom border.
- **Typography:** Segoe UI throughout. Value labels at 20px Bold, section titles at 15px Bold, table headers at 11px Bold, table cells at 12px Plain, empty state at 12px Italic.
- **Form file:** `DashboardPanel.form` defines the outer shell (title label + JScrollPane). All dynamic content built programmatically in `postInit()`.
- **Files created:** `src/hris/ui/DashboardPanel.java`, `src/hris/ui/DashboardPanel.form`
- **Files modified:** `src/hris/HRISDashboard.java` (add Dashboard as first module)
- **Store methods added:**
  - `StaffStore.countAll()`, `StaffStore.countActive()`
  - `AttendanceStore.countTodayByStatus(String)`, `AttendanceStore.getRecentToday(int)`
  - `LeaveStore.countPending()`, `LeaveStore.countPendingForNip(String)`, `LeaveStore.getUpcomingApprovedForNip(String, int)`
  - `OvertimeStore.countPending()`, `OvertimeStore.countPendingForNip(String)`
- **Tests:** `test/hris/DashboardPanelTest.java` — 16 tests covering store metrics, admin panel, staff panel, leave balance creation, all PASS.

---

# Module 10: Reports ✅

## Objective
Provide an admin-only reporting module that consolidates HR operational data into exportable attendance, leave, overtime, and employee reports.

> **Status:** Implemented. Nine report types with dynamic filter visibility, CSV export with UTF-8 BOM metadata header, and placeholders for Phase 2 PDF/Excel. Uses dedicated `ReportsStore` with parameterized PreparedStatement queries and `? IS NULL OR column = ?` pattern for optional filters.

### Functional Requirements

#### 5.29 Reports Navigation ✅
- **Reports** is an Admin-only sidebar module in `HRISDashboard`
- Reports hidden from Staff users (inside `if (isAdmin)` block)
- Module follows existing `HRISDashboard` CardLayout pattern
- Filters and preview data are fresh each time the module is opened

#### 5.30 Report Types ✅
- Daily Attendance — per-date rows with status breakdown
- Monthly Attendance — per-employee aggregation (present, late, absent, leave, total hours)
- Late Attendance — filtered view with hard-coded `status = 'Late'`
- Leave Balance — entitlement, used, pending, remaining per employee
- Leave Usage — per-request detail with status tracking
- Overtime Employee — per-request detail per employee
- Overtime Department — per-department aggregation (count, hours, status breakdown)
- Employee List — all staff data excluding `password_hash`
- Department Distribution — headcount with active/inactive and gender breakdown

#### 5.31 Report Filters ✅
- Date range filter for attendance, leave, and overtime reports
- Year + Month selectors for Monthly Attendance and Leave Balance
- Department filter (All departments from `MasterData`)
- Employee filter (All staff, displayed as `NIP - Full Name`)
- Status filter (dynamically populated per report type: Attendance Statuses, Leave/Overtime Statuses, or employee Statuses)
- Leave type filter for leave reports
- Filter visibility toggles dynamically when report type changes

#### 5.32 Report Preview ✅
- Results displayed in a JTable with alternating row colors and auto-sized columns
- Clear dialog when no rows match selected filters: *"No records match the selected filters."*
- Error dialog on database failure: *"Failed to load report. Please check the database connection."*
- Empty exports are blocked unless admin explicitly generates report first

#### 5.33 Report Export ✅
- **CSV export** with UTF-8 BOM, metadata header (report name, filter description, timestamp), and proper field escaping
- **PDF placeholder** button disabled with tooltip: *"Planned for Phase 2 (JasperReports)."*
- **Excel placeholder** button disabled with tooltip: *"Planned for Phase 2 (Apache POI)."*
- Suggested filename format: `{ReportType}_YYYY-MM-DD.csv`

#### 5.34 Report Access Rules ✅
- Reports available to Admin users only
- Staff users cannot view reports (sidebar menu hidden)
- Report queries aggregate organization-wide data (all staff, attendance, leave, overtime)
- `password_hash` is never selected in any report query

### Implementation
- **`ReportsPanel.java`** + `.form` — NetBeans-compatible JPanel with BorderLayout, filter sections, preview table, and status bar
- **`ReportsStore.java`** — 9 query methods using `PreparedStatement` with the `? IS NULL OR column = ?` pattern for optional filters; `reset()` method for test isolation
- **`ReportResult.java`** — Generic DTO with `String[] headers` and `List<Object[]> rows`
- **`ReportsStoreTest.java`** — 12 test cases (36 assertions) covering data presence, aggregation math, filter correctness, excluded columns, empty states, and null filter passthrough

---

# 6. Non-Functional Requirements

## Performance
- System designed to support at least 100 employees
- Search is direct SQL `LIKE` query (may need indexing at scale)

## Security
- ✅ Role-based access control (Admin vs Staff menus)
- ✅ Password hashing using SHA-256 (one-way hash stored in `password_hash` column)
  - _Note: PRD originally specified BCrypt; SHA-256 is currently used_
- ❌ Session timeout (no automatic logout timer)
- ❌ Audit logging (no audit trail)
- ❌ Data encryption (no data-at-rest encryption)

## Reliability
- ✅ MySQL auto-creates tables and seeds data on first connect
- ✅ Backward-compatible database migrations in `DBConnection`
- ❌ Automatic backup (not implemented)
- ❌ Error logging (no log file; exceptions propagate as `RuntimeException`)

## Usability
- ✅ Responsive desktop layout (sidebar + CardLayout, 1100x750 default)
- ✅ Simple sidebar navigation with active state highlighting
- ✅ Consistent UI components (Segoe UI font, color scheme: sidebar #1E293B, active #3B82F6)
- ✅ Form validation (required fields, duplicate detection dialogs)

## Scalability
- ✅ Modular code structure in `hris.*` packages (model, store, ui, auth)
- ✅ Sidebar + CardLayout pattern supports adding new modules easily

---

# 7. Technical Requirements

## Architecture (Actual)
- Java SE 23 desktop application
- Monolithic desktop architecture
- Direct MySQL connection via JDBC
- Apache Ant build system (NetBeans project)

## Technology Stack (Actual)

### Application Framework
- Java SE 23
- Java Swing (`javax.swing.*`)
- Apache Ant (`nbproject/project.properties`, `build.xml`)
- NetBeans IDE (GUI Builder for `.form` files)

### Database
- MySQL 9.x (via `mysql-connector-j-9.2.0.jar`)
- Database: `hris_db`
- Connection URL: `jdbc:mysql://localhost:3306/hris_db`
- User: `root`, Password: _(empty)_

### External Dependencies (Actual)

| JAR | Purpose | Status |
|---|---|---|
| `swingx-all-1.6.5.jar` | `JXDatePicker` component | ✅ Present |
| `mysql-connector-j-9.2.0.jar` | MySQL JDBC driver | ✅ Present |
| JasperReports | PDF / report generation | ❌ Not present |
| Apache POI | Excel export | ❌ Not present |

### Authentication (Actual)
- ✅ Email + password login via `AuthService.login()`
- ✅ SHA-256 password hashing via `StaffStore.hashPassword()`
- ✅ Session-based: `AuthSession` singleton holds current user
- ❌ Session timeout (not implemented)
- ✅ Role-based authorization (Admin / Staff menu filtering in `HRISDashboard.addAllModules()`)

---

# 8. Data Model (Actual)

## Database Tables

### `staff` (Auto-created by DBConnection)

| Column | Type | Constraints |
|---|---|---|
| `id` | INT AUTO_INCREMENT | PRIMARY KEY |
| `nip` | VARCHAR | UNIQUE, NOT NULL |
| `full_name` | VARCHAR | |
| `position` | VARCHAR | |
| `department` | VARCHAR | |
| `email` | VARCHAR | UNIQUE |
| `phone` | VARCHAR | |
| `hire_date` | DATE | NULLABLE |
| `address` | TEXT | |
| `status` | VARCHAR | |
| `gender` | VARCHAR | |
| `birth_date` | DATE | NULLABLE |
| `salary` | VARCHAR | |
| `employment_type` | VARCHAR | |
| `reporting_manager` | VARCHAR | NULLABLE (stores NIP) |
| `password_hash` | VARCHAR | SHA-256 hash |
| `role` | VARCHAR | "Admin" or "Staff" |

### `master_data` (Auto-created by DBConnection)

| Column | Type | Constraints |
|---|---|---|
| `id` | INT AUTO_INCREMENT | PRIMARY KEY |
| `category` | VARCHAR | UNIQUE(category, value) |
| `value` | VARCHAR | UNIQUE(category, value) |
| `sort_order` | INT | |

### `leave_requests` (Auto-created by DBConnection)

| Column | Type | Constraints |
|---|---|---|
| `id` | BIGINT UNSIGNED AUTO_INCREMENT | PRIMARY KEY |
| `nip` | VARCHAR(50) | NOT NULL, INDEX |
| `leave_type` | VARCHAR(50) | NOT NULL |
| `start_date` | DATE | NOT NULL |
| `end_date` | DATE | NOT NULL |
| `total_days` | DECIMAL(5,2) | NOT NULL |
| `reason` | TEXT | NOT NULL |
| `status` | VARCHAR(50) | DEFAULT 'Pending', INDEX |
| `requested_at` | TIMESTAMP | DEFAULT CURRENT_TIMESTAMP |
| `reviewed_at` | TIMESTAMP | NULL |
| `reviewed_by` | VARCHAR(50) | NULL |
| `reviewer_notes` | TEXT | NULL |
| `created_at` | TIMESTAMP | DEFAULT CURRENT_TIMESTAMP |
| `updated_at` | TIMESTAMP | ON UPDATE CURRENT_TIMESTAMP |

### `leave_balances` (Auto-created by DBConnection)

| Column | Type | Constraints |
|---|---|---|
| `id` | BIGINT UNSIGNED AUTO_INCREMENT | PRIMARY KEY |
| `nip` | VARCHAR(50) | NOT NULL |
| `leave_type` | VARCHAR(50) | NOT NULL |
| `year` | INT | NOT NULL |
| `entitlement_days` | DECIMAL(5,2) | DEFAULT 0 |
| `used_days` | DECIMAL(5,2) | DEFAULT 0 |
| `pending_days` | DECIMAL(5,2) | DEFAULT 0 |
| `created_at` | TIMESTAMP | DEFAULT CURRENT_TIMESTAMP |
| `updated_at` | TIMESTAMP | ON UPDATE CURRENT_TIMESTAMP |
| | | UNIQUE(nip, leave_type, year), INDEX(nip, year) |

## Seed Data

### Staff (5 records)
- EMP001: John Doe (Admin, Manager, IT)
- EMP002: Jane Smith (Staff, HR Officer, HR, reports to EMP001)
- EMP003: Bob Johnson (Staff, Developer, IT, reports to EMP001)
- EMP004: Alice Brown (Staff, Accountant, Finance, reports to EMP001)
- EMP005: Charlie Lee (Staff, Marketing Lead, Marketing, no manager)
- All passwords: `password123` (SHA-256 hashed)

### Master Data (10 categories)
- Positions: Manager, HR Officer, Developer, Accountant, Marketing Lead, Staff, Senior Developer, Director
- Departments: IT, HR, Finance, Marketing, Operations, Sales
- Statuses: Active, Inactive
- Genders: Male, Female
- Employment Types: Full-Time, Part-Time, Probation, Contract, Intern
- Roles: Admin, Staff
- Attendance Statuses: Present, Late, Absent, Leave
- Correction Statuses: Pending, Approved, Rejected
- Leave Types: Annual, Sick, Unpaid
- Leave Statuses: Pending, Approved, Rejected, Cancelled

---

# 9. Project Structure

```
src/hris/
  HRIS.java                   → Entry point (opens LoginFrame)
  HRISDashboard.java          → Main frame (sidebar + CardLayout, role-based menu)
  auth/
    AuthService.java          → Login logic + password generation
    AuthSession.java          → Singleton session (current user, role checks)
  model/
    Staff.java                → POJO (staff fields)
    Attendance.java            → POJO (attendance fields)
    AttendanceCorrection.java  → POJO (correction request fields)
    ApprovalRequest.java       → POJO (approval request fields)
    LeaveRequest.java          → POJO (leave request fields)
    LeaveBalance.java          → POJO (leave balance fields)
    MasterData.java            → Static facade for master data queries
    OvertimeRequest.java       → POJO (overtime request fields)
    report/
      ReportResult.java        → Generic report DTO (headers + rows)
  store/
    DBConnection.java         → MySQL connection manager + table auto-creation
    StaffStore.java           → Staff CRUD + search + password mgmt
    MasterDataStore.java      → Reference data CRUD (singleton)
    AttendanceStore.java      → Attendance CRUD + clock in/out + auto-calc
    AttendanceCorrectionStore.java → Correction submit/approve/reject
    LeaveStore.java           → Leave submit/balance/approval/rejection + attendance integration
    OvertimeStore.java        → Overtime submit/approve + overlap detection
    ApprovalRequestStore.java → Centralized approval inbox + routing + side effects
    ReportsStore.java          → 9 report query methods + reset()
    ConfigStore.java          → Key-value config (office hours, late tolerance)
  ui/
    AppStyles.java            → Shared styling constants (colors, fonts, borders)
    LoginFrame.java           → Email/password login screen
    StaffPanel.java           → Staff CRUD, search, CSV export (Admin only)
    ProfilePanel.java         → Read-only self-profile (both roles)
    SettingsPanel.java        → Master data management (Admin only)
    SettingsNavItem.java      → Sidebar nav item renderer for Settings
    MasterDataDetailPanel.java→ Reusable detail panel for master data CRUD
    AttendancePanel.java      → Attendance records + correction requests + admin form
    LeavePanel.java           → Leave requests, balances, admin management
    OvertimePanel.java        → Tabbed request UI (My Requests / All Requests)
    ApprovalPanel.java        → Approval inbox with request-type detail rendering
    ChangePasswordDialog.java → Self-service password change
    DashboardPanel.java       → Role-based dashboard with metric cards and activity tables
    DashboardPanel.form       → NetBeans Form descriptor (outer shell: title + JScrollPane)
    ReportsPanel.java          → Admin-only reporting UI with preview table + CSV export
    ReportsPanel.form          → NetBeans GUI Builder descriptor
    OfficeHoursPanel.java     → Config dialog for office start / late tolerance
    RoundedPanel.java         → Custom rounded-card panel for dashboards

test/hris/
    StaffStoreTest.java            → Staff CRUD + search tests (plain main())
    MasterDataStoreTest.java       → MasterData CRUD tests (plain main())
    AttendanceStoreTest.java       → Attendance clock/CRUD/calc tests (26 tests)
    AttendanceCorrectionStoreTest.java → Correction submit/approve/reject tests (12 tests)
    LeaveStoreTest.java            → Leave CRUD + balance + approval/rejection tests (24 tests)
    OvertimeStoreTest.java         → Overtime submit/approve tests
    ApprovalRequestStoreTest.java  → Approval routing + side-effect tests
    DashboardPanelTest.java        → Dashboard metrics + admin/staff panel + empty state tests (16 tests)
    ReportsStoreTest.java          → 12 report query tests (36 assertions)
```

---

# 10. Testing

- No JUnit/TestNG framework
- Plain `main()` method tests in `test/hris/`
- Pattern: `check(String testName, boolean condition)` → prints PASS/FAIL
- Tests call `System.exit(1)` on any failure
- Tests require a running MySQL server (they call `store.reset()`)
- Run manually: `java -cp "build/classes;build/test/classes;lib/swingx-all-1.6.5.jar;lib/mysql-connector-j-9.2.0.jar" hris.StaffStoreTest`

---

# 11. Implementation Status Summary

| Module | UI Panel | Backend Store | Database Table | Status |
|---|---|---|---|---|
| Authentication | LoginFrame | AuthService, AuthSession | staff.password_hash | ✅ Done |
| Data Staff | StaffPanel | StaffStore | staff | ✅ Done |
| Profile | ProfilePanel | StaffStore | staff | ✅ Done |
| Settings | SettingsPanel | MasterDataStore | master_data | ✅ Done |
| Change Password | ChangePasswordDialog | StaffStore | staff.password_hash | ✅ Done |
| Attendance | AttendancePanel | AttendanceStore, AttendanceCorrectionStore | attendance, attendance_corrections, config | ✅ Done |
| Leave | LeavePanel | LeaveStore | leave_requests, leave_balances | ✅ Done |
| Overtime | OvertimePanel (tabbed UI) | OvertimeStore | overtime_requests | ✅ Done |
| Approval Request | ApprovalPanel | ApprovalRequestStore, AttendanceStore, LeaveStore | approval_requests, attendance_corrections | ✅ Done |
| Dashboard | DashboardPanel | StaffStore, AttendanceStore, LeaveStore, OvertimeStore, ApprovalRequestStore | staff, attendance, leave_requests, overtime_requests, approval_requests | ✅ Done |
| Reports | ReportsPanel | ReportsStore | staff, attendance, leave_requests, leave_balances, overtime_requests | ✅ Done |
| Notifications | — | — | — | ❌ Not built |
| Audit Logging | — | — | — | ❌ Not built |

---

# 12. Future Enhancements

Potential future modules:
- Enhanced attendance features (biometric integration, face recognition)
- ✅ Overtime management
- Staff import (CSV/Excel)
- PDF export via JasperReports (Phase 2)
- Excel export via Apache POI (Phase 2)
- Payroll integration
- Recruitment system
- Performance appraisal
- Training management
- Mobile application
- Biometric attendance integration
- Face recognition attendance
- Multi-company support
- AI attendance anomaly detection

---

# 13. Risks & Constraints

## Risks
- ✅ Inaccurate attendance data — mitigated by validation rules on clock in/out
- ✅ Approval bottlenecks — mitigated by direct-manager routing with admin fallback
- 🚧 User resistance to adoption — limited feature set
- ❌ Data migration issues — no import functionality
- ❌ Security vulnerabilities — SHA-256 (not BCrypt), no session timeout

## Mitigation
- Validation rules on forms
- Approval routing with direct-manager assignment and admin fallback
- User training
- Backup procedures
- Security hardening (BCrypt upgrade, session timeout)

---

# 14. Acceptance Criteria

## General Acceptance
- ✅ Users can authenticate successfully (email + password)
- ✅ Role permissions enforced correctly (Admin vs Staff menus)
- ✅ Data saved without corruption (MySQL-backed)
- ✅ Approval workflows function correctly (attendance corrections and leave requests)
- ✅ Reports generated accurately (9 report types with CSV export)

## Module Acceptance

### Authentication ✅
- Login with email/password works
- Role-based menus show correct modules
- Password change (self-service and admin reset) works

### Data Staff ✅
- CRUD operations work correctly (add, edit, delete)
- Real-time search/filter works properly
- CSV export produces valid file

### Profile ✅
- Self-profile displays all fields correctly
- Reporting manager NIP resolved to name

### Settings ✅
- Master data categories editable (add, edit, delete)
- Dropdown values propagate to StaffPanel form fields

### Attendance ✅
- Clock in/out records successfully
- Auto-status detection works (Present / Late)
- Correction requests can be submitted and approved/rejected
- Admin can manage all records; Staff see own records
- Date range search and CSV export work

### Leave ✅
- Users can submit Annual, Sick, and Unpaid leave requests for themselves
- Annual leave requires and consumes available balance (default 12 days/year)
- Sick and Unpaid leave bypass balance checks
- Submitted leave appears in requester’s history and Approval Request panel
- Direct manager can approve/reject assigned leave; admin can approve/reject all leave
- Requester cannot approve their own leave (unless they are admin)
- Approved leave creates attendance rows with status `Leave`
- Existing attendance with clock-in/out blocks leave approval
- Annual leave balances show entitlement, used, pending, and remaining correctly
- Admin can update Annual leave entitlement per employee

### Overtime ✅
- Requests can be submitted with date, start/end time, and reason
- Duration is auto-calculated and validated
- Overlapping overtime detection prevents duplicate submissions
- Requests appear in Approval Request panel for approval workflow
- Admin can view all requests; Staff see own requests
- Approved/rejected/cancelled statuses are tracked with timestamps

### Approval Request ✅
- Generic `approval_requests` table with direct-manager routing
- Admin can view and approve/reject all requests
- Staff managers can view and approve/reject only directly assigned requests
- Requesters can track their own submitted request statuses
- Attendance correction approvals update the original `attendance` row
- Rejections update both `approval_requests` and `attendance_corrections` without touching `attendance`
- Idempotent backfill for existing corrections

### Dashboard ✅
- Admin can view organization-wide summary cards (active employees, present/late/leave today, pending approvals/leave/overtime)
- Staff can view only self-scoped summary cards (today status, clock in/out, leave balance, pending requests)
- Dashboard is the default landing module after login (first module in `addAllModules()`)
- Dashboard metrics refresh via `ComponentListener.componentShown()` every time the panel is selected
- Empty states display italic messages ("No attendance records for today.", "No requests submitted.", "No upcoming approved leave.")
- Failed queries log to stderr and show `"0"` or `"\u2014"` without crashing the panel

### Reports ✅
- Admin can access the Reports module from the sidebar
- Staff cannot access the Reports module (menu hidden)
- Admin can generate 9 report types using dynamic filter controls
- Report preview shows matching data before export
- CSV export works without external reporting libraries
- PDF and Excel placeholder buttons visible but disabled (Phase 2)
- Reports exclude password hashes and authentication-sensitive fields
- Empty states and database errors handled with user-friendly dialogs

---

# 15. Conclusion

DeskHR is a simple HRIS desktop application designed for small-scale organizational employee management. The current implementation provides a solid foundation with:

- **Complete authentication** (login, logout, password management, role-based access)
- **Full staff data management** (CRUD, search, CSV export, password reset)
- **Attendance tracking** (clock in/out, auto-status detection, correction requests, CSV export)
- **Leave management** (request submission, balance tracking, approval workflow, attendance integration)
- **Self-service profile** viewing for all users
- **Master data configuration** for dropdown values
- **Approval workflow** (centralized inbox, manager routing, approve/reject with authorization for attendance corrections and leave requests)

The Dashboard and Reports modules are implemented. Notifications and audit logging are planned but not yet started.

The application follows a clean package structure (`auth`, `model`, `store`, `ui`) with MySQL-backed persistence and a Swing-based desktop UI using sidebar + CardLayout navigation. The codebase is well-positioned for incremental module development.

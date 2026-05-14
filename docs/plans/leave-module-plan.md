# Leave Module Implementation Plan

## Objective

Implement the Leave module as a MySQL-backed self-service leave request workflow with balance tracking, centralized approvals, and attendance integration.

The module should replace the current `LeavePanel` placeholder and reuse the existing generic `approval_requests` infrastructure instead of creating a separate approval inbox.

## Final Product Decisions

- Approved leave automatically creates attendance rows with status `Leave`.
- Leave days are counted as inclusive calendar days.
- Sick leave does not require or consume a leave balance.
- Unpaid leave does not require or consume a leave balance.
- Admin users do not submit leave on behalf of staff in V1.
- Staff and Admin users submit leave only for themselves.
- Approval remains centralized in the `Approval Request` module.

## Current State

- `src/hris/ui/LeavePanel.java` is a placeholder showing `Leave Module - Coming Soon`.
- There is no leave database table.
- There is no leave model or store class.
- `approval_requests` already exists and supports request routing, admin review, direct-manager review, and requester status tracking.
- `ApprovalRequestStore` currently supports only `Attendance Correction` request side effects.
- `attendance` already supports status `Leave` through the `Attendance Statuses` master data category.

## Scope For V1

Included:

- Leave request submission.
- Leave request history.
- Leave balance tracking for Annual leave.
- Sick and Unpaid leave requests without balance enforcement.
- Direct-manager approval routing with admin fallback.
- Admin overview of all leave requests.
- Admin management of Annual leave entitlement.
- Approval/rejection through `ApprovalPanel`.
- Synchronization between `approval_requests` and `leave_requests`.
- Attendance row creation when leave is approved.
- Plain `main()` tests for store and approval behavior.

Excluded from V1:

- Admin submitting leave on behalf of staff.
- Leave cancellation workflow.
- Holiday or working-day calendar.
- Half-day leave.
- Leave attachments or medical certificates.
- In-app notifications.
- Dashboard leave widgets.
- Reports.
- Multi-level approval chains.

## Authorization Matrix

| User Type | Can Submit | Can View | Can Approve / Reject | Can Manage Balances |
|---|---|---|---|---|
| Admin | Own leave only | All leave requests and own requests | All pending leave requests | Yes |
| Staff requester | Own leave only | Own leave requests | No |
| Staff direct manager | Own leave only | Own requests and assigned approvals | Pending leave requests assigned to own NIP |
| Staff indirect manager | Own leave only | Own requests only | No |
| Staff with no assigned requests | Own leave only | Own requests only | No |

Approval authorization must remain enforced in `ApprovalRequestStore`, not only in the UI.

## Routing Rule

When a leave request is submitted:

1. Load the requester from `staff` by requester NIP.
2. If `requester.reporting_manager` is present, store it in `approval_requests.assigned_approver_nip`.
3. If `requester.reporting_manager` is blank or null, store `NULL` in `approval_requests.assigned_approver_nip`.
4. Requests with `assigned_approver_nip IS NULL` are admin-fallback requests.

Manager visibility remains direct-only:

```sql
WHERE approval_requests.assigned_approver_nip = ?
```

No recursive or indirect-report lookup should be used in V1.

## Database Design

Add table creation to `DBConnection.initDatabase()`.

### `leave_requests`

```sql
CREATE TABLE IF NOT EXISTS leave_requests (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  nip VARCHAR(50) NOT NULL,
  leave_type VARCHAR(50) NOT NULL,
  start_date DATE NOT NULL,
  end_date DATE NOT NULL,
  total_days DECIMAL(5,2) NOT NULL,
  reason TEXT NOT NULL,
  status VARCHAR(50) NOT NULL DEFAULT 'Pending',
  requested_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  reviewed_at TIMESTAMP NULL,
  reviewed_by VARCHAR(50) NULL,
  reviewer_notes TEXT NULL,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_leave_requests_nip (nip),
  INDEX idx_leave_requests_status (status),
  INDEX idx_leave_requests_dates (start_date, end_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci
```

### `leave_balances`

```sql
CREATE TABLE IF NOT EXISTS leave_balances (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  nip VARCHAR(50) NOT NULL,
  leave_type VARCHAR(50) NOT NULL,
  year INT NOT NULL,
  entitlement_days DECIMAL(5,2) NOT NULL DEFAULT 0,
  used_days DECIMAL(5,2) NOT NULL DEFAULT 0,
  pending_days DECIMAL(5,2) NOT NULL DEFAULT 0,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uq_leave_balance (nip, leave_type, year),
  INDEX idx_leave_balance_nip_year (nip, year)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci
```

Do not add foreign keys in V1. The current schema mostly avoids explicit foreign keys, and this keeps migration behavior consistent with the rest of the application.

## Master Data

Add idempotent seeds for these categories:

- `Leave Types`: `Annual`, `Sick`, `Unpaid`
- `Leave Statuses`: `Pending`, `Approved`, `Rejected`, `Cancelled`

If `MasterDataStore.seedIfEmpty()` only seeds when the whole table is empty, update it so missing categories are added to existing databases without duplicating existing values.

Add facade methods to `src/hris/model/MasterData.java`:

```java
public static List<String> getLeaveTypes()
public static List<String> getLeaveStatuses()
```

## Request Type

Extend `ApprovalRequestStore` with a stable request type constant:

```java
public static final String TYPE_LEAVE_REQUEST = "Leave Request";
```

The `approval_requests.reference_id` value for this request type points to `leave_requests.id`.

## New Models

Add:

```text
src/hris/model/LeaveRequest.java
```

Fields:

- `id`
- `nip`
- `fullName`
- `leaveType`
- `startDate`
- `endDate`
- `totalDays`
- `reason`
- `status`
- `requestedAt`
- `reviewedAt`
- `reviewedBy`
- `reviewedByName`
- `reviewerNotes`

Add:

```text
src/hris/model/LeaveBalance.java
```

Fields:

- `id`
- `nip`
- `fullName`
- `leaveType`
- `year`
- `entitlementDays`
- `usedDays`
- `pendingDays`

Derived helper:

```java
public double getRemainingDays() {
    return entitlementDays - usedDays - pendingDays;
}
```

Use `String` for date values in models to stay consistent with existing project conventions.

## New Store

Add:

```text
src/hris/store/LeaveStore.java
```

Responsibilities:

- Validate leave requests.
- Calculate inclusive calendar days.
- Detect overlapping leave requests.
- Create leave request rows.
- Create corresponding approval request rows.
- Query own and all leave requests.
- Query and manage leave balances.
- Apply approval side effects transactionally.
- Apply rejection side effects transactionally.
- Create attendance rows for approved leave dates.

Recommended public methods:

```java
public void submit(LeaveRequest request)

public LeaveRequest findById(long id)
public List<LeaveRequest> getAll(String status)
public List<LeaveRequest> getByNip(String nip, String status)

public List<LeaveBalance> getBalancesForNip(String nip, int year)
public List<LeaveBalance> getAllBalances(int year)
public LeaveBalance getOrCreateBalance(String nip, String leaveType, int year)
public void setEntitlement(String nip, String leaveType, int year, double entitlementDays)

public void applyApproval(Connection conn, long leaveRequestId, String reviewedByNip, String now, String reviewerNotes) throws SQLException
public void applyRejection(Connection conn, long leaveRequestId, String reviewedByNip, String now, String reviewerNotes) throws SQLException

public void reset()
```

## Leave Balance Rules

Annual leave:

- Requires balance.
- Default entitlement is `12` days per employee per year.
- Pending requests increase `pending_days`.
- Approved requests move days from `pending_days` to `used_days`.
- Rejected requests subtract days from `pending_days`.

Sick leave:

- Does not require balance.
- Does not change `leave_balances`.

Unpaid leave:

- Does not require balance.
- Does not change `leave_balances`.

Balance rows should be created lazily when first viewed or when first needed by submission logic.

## Submit Transaction Flow

`LeaveStore.submit(...)` should:

1. Start a transaction.
2. Validate requester NIP exists.
3. Validate leave type, start date, end date, total days, and reason.
4. Calculate `total_days` as inclusive calendar days.
5. Reject date ranges where `end_date < start_date`.
6. Reject overlapping `Pending` or `Approved` leave for the same NIP.
7. For Annual leave, load or create the current-year balance.
8. For Annual leave, reject if `entitlement_days - used_days - pending_days < total_days`.
9. Insert into `leave_requests` with status `Pending`.
10. For Annual leave, increase `leave_balances.pending_days`.
11. Call `ApprovalRequestStore.createForLeaveRequest(conn, leaveRequestId, requesterNip)`.
12. Commit.
13. Roll back on failure.

## Approval Store Changes

Add method:

```java
public void createForLeaveRequest(Connection conn, long leaveRequestId, String requesterNip) throws SQLException
```

It should mirror `createForAttendanceCorrection(...)`:

1. Resolve direct approver from `staff.reporting_manager`.
2. Insert an `approval_requests` row with `request_type = TYPE_LEAVE_REQUEST`.
3. Store `leave_requests.id` in `reference_id`.

Update `ApprovalRequestStore.enrichSummary(...)`:

```java
if (TYPE_LEAVE_REQUEST.equals(req.getRequestType())) {
    LeaveRequest leave = leaveStore.findById(req.getReferenceId());
    if (leave != null) {
        req.setReason(leave.getReason());
        req.setSummary(buildLeaveRequestSummary(leave));
    }
}
```

Example summary:

```text
Annual leave: 2026-05-20 to 2026-05-22 (3 days)
```

Update approve/reject flows to delegate leave-specific side effects to `LeaveStore`:

```java
if (TYPE_LEAVE_REQUEST.equals(req.getRequestType())) {
    leaveStore.applyApproval(conn, req.getReferenceId(), reviewedByNip, now, reviewerNotes);
}
```

```java
if (TYPE_LEAVE_REQUEST.equals(req.getRequestType())) {
    leaveStore.applyRejection(conn, req.getReferenceId(), reviewedByNip, now, reviewerNotes);
}
```

## Approve Leave Flow

When a leave approval request is approved:

1. `ApprovalRequestStore.approve(...)` starts the transaction.
2. Load the approval request row `FOR UPDATE`.
3. Load reviewer staff row.
4. Validate authorization.
5. Validate approval request status is `Pending`.
6. Update `approval_requests` to `Approved` with reviewer, timestamp, and notes.
7. Call `LeaveStore.applyApproval(...)`.
8. Load `leave_requests` row `FOR UPDATE`.
9. Validate leave request status is `Pending`.
10. Update `leave_requests` to `Approved` with reviewer, timestamp, and notes.
11. For Annual leave, move days from `pending_days` to `used_days`.
12. For each date in the leave range, create an attendance row with status `Leave`.
13. Commit.

Attendance insertion rule:

- If no attendance row exists for the employee/date, insert one with `status = 'Leave'`.
- If an attendance row exists with no `clock_in` and no `clock_out`, update it to `status = 'Leave'`.
- If an attendance row exists with `clock_in` or `clock_out`, block approval to avoid overwriting real attendance.

## Reject Leave Flow

When a leave approval request is rejected:

1. `ApprovalRequestStore.reject(...)` starts the transaction.
2. Load the approval request row `FOR UPDATE`.
3. Load reviewer staff row.
4. Validate authorization.
5. Validate approval request status is `Pending`.
6. Update `approval_requests` to `Rejected` with reviewer, timestamp, and notes.
7. Call `LeaveStore.applyRejection(...)`.
8. Load `leave_requests` row `FOR UPDATE`.
9. Validate leave request status is `Pending`.
10. Update `leave_requests` to `Rejected` with reviewer, timestamp, and notes.
11. For Annual leave, subtract days from `pending_days`.
12. Do not modify attendance.
13. Commit.

## LeavePanel UI

Replace the placeholder UI while preserving NetBeans generated guard blocks. Follow the existing pattern used by `ApprovalPanel`: call `initComponents()` first, then build custom UI in a `postInit()` method outside guarded code.

Recommended constructor:

```java
public LeavePanel(LeaveStore leaveStore, Staff currentUser) {
    this.leaveStore = leaveStore;
    this.currentUser = currentUser;
    this.isAdmin = "Admin".equals(currentUser.getRole());
    initComponents();
    postInit();
}
```

Recommended tabs for all users:

- `My Requests`
- `Balances`

Additional Admin tabs:

- `All Requests`
- `Manage Balances`

### My Requests Tab

Controls:

- `New Leave Request` button.
- Status filter: `All`, `Pending`, `Approved`, `Rejected`.
- Refresh button.

Table columns:

- Leave Type
- Start Date
- End Date
- Days
- Reason
- Status
- Requested At
- Reviewed By
- Reviewed At

### New Leave Request Dialog

Fields:

- Leave Type dropdown from `MasterData.getLeaveTypes()`.
- Start Date `JXDatePicker`.
- End Date `JXDatePicker`.
- Total Days read-only field.
- Reason text area.

Validation:

- Leave type is required.
- Start date is required.
- End date is required.
- End date must be same as or after start date.
- Reason is required.
- Overlapping leave is rejected by store-level validation.
- Annual leave must have enough available balance.

### Balances Tab

Controls:

- Year selector.
- Refresh button.

Table columns:

- Leave Type
- Entitlement
- Used
- Pending
- Remaining

For Staff, show only the current user's balances.

For Admin, this tab can still show the current user's balances. Full admin balance editing belongs in `Manage Balances`.

### All Requests Tab

Admin only.

Controls:

- Status filter: `All`, `Pending`, `Approved`, `Rejected`.
- Refresh button.

Table columns:

- NIP
- Employee Name
- Leave Type
- Start Date
- End Date
- Days
- Reason
- Status
- Requested At
- Reviewed By
- Reviewed At

Do not duplicate approve/reject buttons here in V1. Use the centralized `Approval Request` panel.

### Manage Balances Tab

Admin only.

Controls:

- Year selector.
- Employee selector or editable NIP field.
- Leave Type selector.
- Entitlement Days field.
- Save button.
- Refresh button.

Only `entitlement_days` should be editable. Do not allow direct edits to `used_days` or `pending_days` in V1.

## ApprovalPanel UI Changes

Inject `LeaveStore` into `ApprovalPanel` so the panel can render leave details without direct SQL.

Recommended constructor:

```java
public ApprovalPanel(
    ApprovalRequestStore approvalStore,
    AttendanceStore attendanceStore,
    LeaveStore leaveStore,
    Staff currentUser
)
```

Update `showDetails()`:

```java
if (ApprovalRequestStore.TYPE_LEAVE_REQUEST.equals(requestType)) {
    showLeaveRequestDetails(referenceId);
}
```

Leave details should show:

- Employee NIP and name.
- Leave type.
- Start date.
- End date.
- Total days.
- Reason.
- Status.
- Reviewer notes.
- Annual balance snapshot when leave type is Annual.

## Dashboard Wiring

Update `HRISDashboard` fields:

```java
private final LeaveStore leaveStore;
```

Initialize in constructor:

```java
this.leaveStore = new LeaveStore();
```

Update module registration:

```java
addModule("Leave", new LeavePanel(leaveStore, currentUser), sidebarPanel);
```

Update approval module registration:

```java
addModule("Approval Request", new ApprovalPanel(approvalRequestStore, attendanceStore, leaveStore, currentUser), sidebarPanel);
```

## Testing Plan

Add:

```text
test/hris/LeaveStoreTest.java
```

Use the existing plain `main()` style with `check(String testName, boolean condition)`.

Test cases:

- Submit Annual leave creates a `leave_requests` row.
- Submit Annual leave creates an `approval_requests` row.
- Submit Annual leave routes to reporting manager when present.
- Submit Annual leave without reporting manager creates admin-fallback request.
- Submit Annual leave increases `pending_days`.
- Submit Annual leave with insufficient balance is rejected.
- Submit Sick leave bypasses balance checks.
- Submit Unpaid leave bypasses balance checks.
- Submit leave with end date before start date is rejected.
- Submit overlapping Pending leave is rejected.
- Submit overlapping Approved leave is rejected.
- Assigned manager can approve assigned leave.
- Requester cannot approve own leave.
- Non-assigned staff cannot approve leave.
- Admin can approve any leave request.
- Approval updates `leave_requests.status` to `Approved`.
- Approval creates `attendance` rows with status `Leave`.
- Approval blocks when an attendance row already has clock-in/out.
- Rejection updates `leave_requests.status` to `Rejected`.
- Rejection releases Annual pending balance.
- Rejection does not create attendance rows.

## Verification Commands

Compile source:

```powershell
ant compile
```

Compile tests:

```powershell
ant test
```

Run the new Leave tests:

```powershell
java -cp "build/classes;build/test/classes;lib/swingx-all-1.6.5.jar;lib/mysql-connector-j-9.2.0.jar" hris.LeaveStoreTest
```

Run existing approval tests after integration:

```powershell
java -cp "build/classes;build/test/classes;lib/swingx-all-1.6.5.jar;lib/mysql-connector-j-9.2.0.jar" hris.ApprovalRequestStoreTest
```

Tests require a running MySQL server and will reset relevant database tables.

## Implementation Order

1. Add `LeaveRequest` and `LeaveBalance` model classes.
2. Add `leave_requests` and `leave_balances` table creation to `DBConnection`.
3. Add idempotent master data seeds for leave types and leave statuses.
4. Add `MasterData.getLeaveTypes()` and `MasterData.getLeaveStatuses()`.
5. Implement `LeaveStore` request, balance, approval, rejection, and reset logic.
6. Extend `ApprovalRequestStore` with `TYPE_LEAVE_REQUEST`, `createForLeaveRequest(...)`, summary enrichment, and side-effect delegation.
7. Update `ApprovalPanel` to render leave request details.
8. Replace the `LeavePanel` placeholder with the tabbed leave UI.
9. Update `HRISDashboard` to instantiate and inject `LeaveStore`.
10. Add `LeaveStoreTest`.
11. Run compile and test commands.

## Acceptance Criteria

- Users can submit Annual, Sick, and Unpaid leave requests for themselves.
- Annual leave requires enough available balance.
- Sick leave does not require balance.
- Unpaid leave does not require balance.
- Submitted leave appears in the user's request history.
- Submitted leave appears in `Approval Request` for Admin or assigned manager.
- Assigned manager can approve/reject directly assigned leave.
- Admin can approve/reject all leave.
- Requester cannot approve/reject their own leave unless they are Admin.
- Approved leave updates both `approval_requests` and `leave_requests`.
- Rejected leave updates both `approval_requests` and `leave_requests`.
- Approved leave creates attendance rows with status `Leave`.
- Existing attendance with clock-in/out is not overwritten by leave approval.
- Annual leave balances show entitlement, used, pending, and remaining days correctly.
- Admin can update Annual leave entitlement.
- `ant compile` and `ant test` complete successfully.
- `LeaveStoreTest` passes when MySQL is running.

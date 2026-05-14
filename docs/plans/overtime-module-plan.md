# Overtime Module Implementation Plan

## Objective

Implement the Overtime module as a MySQL-backed self-service overtime request workflow with centralized approvals.

The module should replace the current `OvertimePanel` placeholder and reuse the existing generic `approval_requests` infrastructure instead of creating a separate approval inbox.

## Final Product Decisions

- Staff and Admin users submit overtime requests only for themselves.
- Approval remains centralized in the `Approval Request` module.
- Overtime requests route to the requester's direct reporting manager, with admin fallback when no manager is assigned.
- Approved overtime does not create or modify attendance rows in V1.
- Overtime is tracked as request history only; payroll/reporting calculations are excluded from V1.
- Overtime duration is calculated from start and end time and stored as decimal hours.
- `Cancelled` should exist as a supported status, but requester cancellation can be deferred if the first implementation needs to stay smaller.

## Current State

- `src/hris/ui/OvertimePanel.java` is a placeholder showing `Overtime Module - Coming Soon`.
- `src/hris/ui/OvertimePanel.form` exists, so UI edits must keep the NetBeans form descriptor in sync.
- There is no overtime database table.
- There is no overtime model or store class.
- `approval_requests` already exists and supports request routing, admin review, direct-manager review, and requester status tracking.
- `ApprovalRequestStore` currently supports `Attendance Correction` and `Leave Request` request side effects.
- `ApprovalPanel` currently renders details for attendance corrections and leave requests only.

## Scope For V1

Included:

- Overtime request submission.
- Overtime request history for the requester.
- Admin overview of all overtime requests.
- Direct-manager approval routing with admin fallback.
- Approval/rejection through `ApprovalPanel`.
- Synchronization between `approval_requests` and `overtime_requests`.
- Overtime detail rendering in `ApprovalPanel`.
- Plain `main()` tests for store and approval behavior.

Excluded from V1:

- Admin submitting overtime on behalf of staff.
- Payroll integration or overtime pay calculation.
- Reports.
- Dashboard overtime widgets.
- In-app notifications.
- Multi-level approval chains.
- Attachments.
- Attendance row creation or attendance mutation on approval.
- Overnight overtime shifts that pass midnight, unless explicitly added later.

## Authorization Matrix

| User Type | Can Submit | Can View | Can Approve / Reject |
|---|---|---|---|
| Admin | Own overtime only | All overtime requests and own requests | All pending overtime requests |
| Staff requester | Own overtime only | Own overtime requests | No |
| Staff direct manager | Own overtime only | Own requests and assigned approvals | Pending overtime requests assigned to own NIP |
| Staff indirect manager | Own overtime only | Own requests only | No |
| Staff with no assigned requests | Own overtime only | Own requests only | No |

Approval authorization must remain enforced in `ApprovalRequestStore`, not only in the UI.

## Routing Rule

When an overtime request is submitted:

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

### `overtime_requests`

```sql
CREATE TABLE IF NOT EXISTS overtime_requests (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  nip VARCHAR(50) NOT NULL,
  overtime_date DATE NOT NULL,
  start_time VARCHAR(10) NOT NULL,
  end_time VARCHAR(10) NOT NULL,
  duration_hours DECIMAL(5,2) NOT NULL,
  reason TEXT NOT NULL,
  status VARCHAR(50) NOT NULL DEFAULT 'Pending',
  requested_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  reviewed_at TIMESTAMP NULL,
  reviewed_by VARCHAR(50) NULL,
  reviewer_notes TEXT NULL,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_overtime_requests_nip (nip),
  INDEX idx_overtime_requests_status (status),
  INDEX idx_overtime_requests_date (overtime_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci
```

Add backward-compatible migrations after table creation for missing columns and indexes.

Do not add foreign keys in V1. The current schema mostly avoids explicit foreign keys, and this keeps migration behavior consistent with the rest of the application.

## Master Data

Add idempotent seeds for this category:

- `Overtime Statuses`: `Pending`, `Approved`, `Rejected`, `Cancelled`

If `MasterDataStore.seedIfEmpty()` only seeds when the whole table is empty, update it so missing categories are added to existing databases without duplicating existing values.

Add facade method to `src/hris/model/MasterData.java`:

```java
public static List<String> getOvertimeStatuses()
```

Using a local static status array in `OvertimePanel` is acceptable for V1 if that matches the current `LeavePanel` and `ApprovalPanel` filter pattern, but the master data seed should still exist for consistency.

## Request Type

Extend `ApprovalRequestStore` with a stable request type constant:

```java
public static final String TYPE_OVERTIME_REQUEST = "Overtime Request";
```

The `approval_requests.reference_id` value for this request type points to `overtime_requests.id`.

## New Model

Add:

```text
src/hris/model/OvertimeRequest.java
```

Fields:

- `id`
- `nip`
- `fullName`
- `overtimeDate`
- `startTime`
- `endTime`
- `durationHours`
- `reason`
- `status`
- `requestedAt`
- `reviewedAt`
- `reviewedBy`
- `reviewedByName`
- `reviewerNotes`

Use `String` for date and time values in models to stay consistent with existing project conventions.

## New Store

Add:

```text
src/hris/store/OvertimeStore.java
```

Responsibilities:

- Validate and submit overtime requests.
- Calculate decimal duration from `HH:mm` start and end time.
- Reject overlapping pending or approved overtime for the same staff member.
- Query own requests.
- Query all requests for admins.
- Apply approval and rejection side effects from `ApprovalRequestStore`.
- Optionally cancel pending requests.

Recommended public methods:

```java
public void submit(OvertimeRequest request)
public OvertimeRequest findById(long id)
public List<OvertimeRequest> getByNip(String nip, String status)
public List<OvertimeRequest> getAll(String status)
public void applyApproval(Connection conn, long overtimeRequestId, String reviewedByNip, String now, String reviewerNotes)
public void applyRejection(Connection conn, long overtimeRequestId, String reviewedByNip, String now, String reviewerNotes)
public void cancel(long overtimeRequestId, String requesterNip)
public void reset()
```

The `cancel(...)` method is optional for the first implementation if cancellation is deferred.

Submission should be transactional:

1. Validate requester NIP is present.
2. Validate requester exists in `staff`.
3. Validate overtime date is present and parseable.
4. Validate start and end time are present and parseable as `HH:mm`.
5. Validate end time is after start time.
6. Calculate `duration_hours`.
7. Validate duration is greater than `0`.
8. Validate reason is present.
9. Validate no overlapping `Pending` or `Approved` overtime exists for the same NIP and date.
10. Insert row into `overtime_requests` with status `Pending`.
11. Create matching row in `approval_requests` using `ApprovalRequestStore.createForOvertimeRequest(...)`.
12. Commit.

## Validation Rules

- Date is required.
- Start time is required.
- End time is required.
- Start and end time must use `HH:mm` format.
- End time must be after start time.
- Duration must be greater than `0`.
- Reason is required.
- Overlapping `Pending` or `Approved` overtime requests for the same NIP and date are rejected.
- Overnight shifts crossing midnight are rejected in V1.

Optional validation:

- Block overtime submission for dates where the requester already has approved leave or attendance status `Leave`.
- Block overtime submission for future dates if the product should only allow post-work claims.

Do not add optional validation unless the product decision is confirmed.

## Approval Store Changes

Update `src/hris/store/ApprovalRequestStore.java`.

Add an `OvertimeStore` dependency.

Add:

```java
public void createForOvertimeRequest(Connection conn, long overtimeRequestId, String requesterNip) throws SQLException
```

The implementation should mirror `createForLeaveRequest(...)` and use `resolveReportingManager(...)`.

Update `enrichSummary(...)`:

```java
} else if (TYPE_OVERTIME_REQUEST.equals(req.getRequestType())) {
    OvertimeRequest overtime = overtimeStore.findById(req.getReferenceId());
    if (overtime != null) {
        req.setReason(overtime.getReason());
        req.setSummary(buildOvertimeRequestSummary(overtime));
    }
}
```

Recommended summary format:

```text
Overtime: 2026-05-14 18:00-20:00 (2.00 hours)
```

Update approval and rejection methods:

- `approve(...)`
- `reject(...)`
- `approveByReference(...)`
- `rejectByReference(...)`

Add overtime branches that call:

```java
overtimeStore.applyApproval(conn, req.getReferenceId(), reviewedByNip, now, reviewerNotes);
overtimeStore.applyRejection(conn, req.getReferenceId(), reviewedByNip, now, reviewerNotes);
```

## Approval Panel Changes

Update `src/hris/ui/ApprovalPanel.java` so centralized approvals display overtime details.

Add overtime detail rendering in `showDetails()`:

```java
} else if (ApprovalRequestStore.TYPE_OVERTIME_REQUEST.equals(requestType)) {
    showOvertimeRequestDetails(referenceId);
}
```

Recommended detail text:

```text
Overtime Request Details:
Employee NIP: EMP003
Employee Name: Bob Johnson
Date: 2026-05-14
Start Time: 18:00
End Time: 20:00
Duration Hours: 2.00
Reason: Production deployment support
Status: Pending
Reviewer Notes: -
```

Prefer using `OvertimeStore.findById(...)` rather than querying the table directly from the UI.

## Overtime Panel UI

Replace the placeholder implementation in `src/hris/ui/OvertimePanel.java`.

Because the panel has a matching `.form` file and guarded generated code:

- Do not manually edit guarded `//GEN-BEGIN:initComponents` / `//GEN-END:initComponents` blocks unless also keeping the `.form` descriptor compatible.
- Put custom listeners, data loading, and dynamic UI setup after `initComponents()` in a non-guarded `postInit()` method.
- Keep `src/hris/ui/OvertimePanel.form` in sync so NetBeans GUI Builder can open the form.

Recommended constructor:

```java
public OvertimePanel(OvertimeStore overtimeStore, Staff currentUser) {
    this.overtimeStore = overtimeStore;
    this.currentUser = currentUser;
    this.isAdmin = "Admin".equals(currentUser.getRole());
    initComponents();
    postInit();
}
```

Tabs:

- `My Requests`: visible to Admin and Staff.
- `All Requests`: visible to Admin only.

`My Requests` toolbar:

- `New Overtime Request`
- `Cancel Request`, optional and enabled only for selected `Pending` rows.
- Status filter: `All`, `Pending`, `Approved`, `Rejected`, `Cancelled`.
- `Refresh`

`My Requests` columns:

- Date
- Start Time
- End Time
- Hours
- Reason
- Status
- Requested At
- Reviewed By
- Reviewed At

`All Requests` toolbar:

- Status filter: `All`, `Pending`, `Approved`, `Rejected`, `Cancelled`.
- `Refresh`

`All Requests` columns:

- NIP
- Employee Name
- Date
- Start Time
- End Time
- Hours
- Reason
- Status
- Requested At
- Reviewed By
- Reviewed At

Do not add direct approve/reject buttons to `OvertimePanel`; keep approval actions centralized in `ApprovalPanel`, consistent with Leave.

## New Overtime Request Dialog

Dialog fields:

- Date: `JXDatePicker`.
- Start Time: text field with `HH:mm` input.
- End Time: text field with `HH:mm` input.
- Duration Hours: read-only text field.
- Reason: text area.

Dialog behavior:

- Recalculate duration when start or end time changes.
- Validate all required fields before submit.
- On successful submit, close the dialog and refresh `My Requests`.
- Show validation errors through `JOptionPane` warning dialogs.
- Show unexpected errors through `JOptionPane` error dialogs.

## Dashboard Wiring

Current dashboard wiring uses the placeholder constructor:

```java
addModule("Overtime", new OvertimePanel(), sidebarPanel);
```

Change to dependency-aware wiring:

```java
OvertimeStore overtimeStore = new OvertimeStore();
addModule("Overtime", new OvertimePanel(overtimeStore, currentUser), sidebarPanel);
```

If `ApprovalPanel` is updated to receive `OvertimeStore`, pass the same instance there. Otherwise, instantiate `OvertimeStore` internally in `ApprovalPanel` as a minimal change.

Preferred clean wiring:

```java
OvertimeStore overtimeStore = new OvertimeStore();
addModule("Overtime", new OvertimePanel(overtimeStore, currentUser), sidebarPanel);
addModule("Approval Request", new ApprovalPanel(approvalStore, attendanceStore, leaveStore, overtimeStore, currentUser), sidebarPanel);
```

Use the minimal constructor change if it avoids unnecessary churn.

## Cancellation Option

The PRD lists `Cancelled` as an overtime status.

Recommended V1 cancellation behavior if included:

- Requester can cancel only their own `Pending` overtime request.
- Admin should not need a special cancel action in V1.
- Cancelling updates `overtime_requests.status` to `Cancelled`.
- Cancelling also updates the matching `approval_requests.status` to `Cancelled`.
- Cancelled requests cannot be approved or rejected.

If implementation time is limited, keep `Cancelled` in master data/status filters and defer the action.

## Tests

Add:

```text
test/hris/OvertimeStoreTest.java
```

Use the existing plain `main()` test pattern.

Recommended test cases:

- Submit valid overtime request.
- Submitted request has status `Pending`.
- Submit creates matching `approval_requests` row with type `Overtime Request`.
- Assigned approver is requester's reporting manager when present.
- Request with no reporting manager has null assigned approver, making it admin-routed.
- Reject missing NIP.
- Reject unknown requester.
- Reject missing date.
- Reject invalid start time.
- Reject invalid end time.
- Reject end time before start time.
- Reject end time equal to start time.
- Reject missing reason.
- Reject overlapping pending request.
- Reject overlapping approved request.
- Allow non-overlapping request on the same date.
- `getByNip(...)` returns only requester's rows.
- `getAll(...)` returns all rows.
- Approval through `ApprovalRequestStore.approve(...)` updates both tables.
- Rejection through `ApprovalRequestStore.reject(...)` updates both tables.
- Non-admin non-assigned reviewer cannot approve.
- Requester cannot approve own request unless admin.
- Optional: cancelling pending request updates both tables to `Cancelled`.

Run:

```powershell
ant test
```

Then focused tests:

```powershell
java -cp "build/classes;build/test/classes;lib/swingx-all-1.6.5.jar;lib/mysql-connector-j-9.2.0.jar" hris.OvertimeStoreTest
java -cp "build/classes;build/test/classes;lib/swingx-all-1.6.5.jar;lib/mysql-connector-j-9.2.0.jar" hris.LeaveStoreTest
java -cp "build/classes;build/test/classes;lib/swingx-all-1.6.5.jar;lib/mysql-connector-j-9.2.0.jar" hris.AttendanceCorrectionStoreTest
```

The leave and attendance correction focused tests are important because `ApprovalRequestStore` changes can regress existing approval behavior.

## Implementation Order

1. Add `overtime_requests` table and backward-compatible migrations in `DBConnection`.
2. Add `Overtime Statuses` master data seed and `MasterData.getOvertimeStatuses()`.
3. Add `OvertimeRequest` model.
4. Add `OvertimeStore` with submit, query, approval, rejection, and optional cancellation logic.
5. Extend `ApprovalRequestStore` for `Overtime Request`.
6. Extend `ApprovalPanel` detail rendering for overtime.
7. Replace `OvertimePanel` placeholder with tabbed request UI.
8. Update `HRISDashboard` wiring.
9. Add `OvertimeStoreTest`.
10. Run `ant test` and focused store tests.
11. Update `docs/prd.md` status after implementation is verified.

## Acceptance Criteria

- Users can submit overtime requests with date, start time, end time, and reason.
- Duration is calculated correctly.
- Invalid or overlapping overtime requests are rejected.
- Submitted overtime appears in the requester's history.
- Admin can view all overtime requests.
- Submitted overtime appears in `Approval Request` panel.
- Reporting manager can approve/reject assigned overtime.
- Admin can approve/reject all overtime.
- Requester cannot approve their own overtime unless Admin.
- Approval updates both `approval_requests` and `overtime_requests` to `Approved`.
- Rejection updates both `approval_requests` and `overtime_requests` to `Rejected`.
- Approval panel shows readable overtime details.
- Existing leave and attendance correction approvals still work.

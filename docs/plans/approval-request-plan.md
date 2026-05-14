# Approval Request Module Plan

## Objective

Implement the Approval Request module as a centralized workflow inbox backed by a generic `approval_requests` table.

The first supported request type will be attendance correction requests, because attendance correction is already implemented. Leave and overtime requests will use the same approval infrastructure when those modules are built.

## Final Product Decisions

- Use a generic `approval_requests` table instead of only reading module-specific request tables.
- Staff managers can approve only requests assigned directly to their own NIP.
- Direct assignment is based on `staff.reporting_manager` at request creation time.
- Admin users can view and approve all approval requests.
- Staff requesters can view their own submitted requests.
- Staff managers cannot approve indirect reports.
- Staff managers cannot approve unassigned admin-fallback requests.
- Staff managers cannot approve their own submitted request unless their role is `Admin`.

## Current State

- `src/hris/ui/ApprovalPanel.java` is a placeholder panel.
- `AttendancePanel` already supports attendance correction submission and admin approve/reject actions.
- `AttendanceCorrectionStore` already has submit, approve, reject, and query methods.
- `attendance_corrections` already stores correction request status, reviewer, and timestamps.
- Leave and overtime modules are still placeholders and have no request tables.

## Scope For V1

V1 will implement centralized approvals for attendance correction requests only.

Included:

- Generic approval request persistence.
- Approval request creation when an attendance correction is submitted.
- Direct-manager routing using `staff.reporting_manager`.
- Admin approval inbox.
- Staff-manager approval inbox for directly assigned requests.
- Staff submitted-request tracking.
- Approve and reject actions from `ApprovalPanel`.
- Synchronization between `approval_requests` and `attendance_corrections`.
- Existing attendance record update when an attendance correction is approved.

Excluded from V1:

- Leave request submission.
- Overtime request submission.
- In-app notifications.
- Dashboard pending approval widgets.
- Email or desktop notifications.
- Multi-level approval chains.
- Indirect-report approval.

## Authorization Matrix

| User Type | Can View | Can Approve / Reject |
|---|---|---|
| Admin | All approval requests | All pending requests |
| Staff requester | Own submitted requests | No |
| Staff direct manager | Requests assigned to own NIP | Pending requests assigned to own NIP |
| Staff indirect manager | Nothing unless also requester | No |
| Staff with no assigned requests | Own submitted requests only | No |

## Routing Rule

When a request is created:

1. Load the requester from `staff` by requester NIP.
2. If `requester.reporting_manager` is present, store it in `approval_requests.assigned_approver_nip`.
3. If `requester.reporting_manager` is blank or null, store `NULL` in `assigned_approver_nip`.
4. Requests with `assigned_approver_nip IS NULL` are admin-fallback requests.

Manager visibility is direct-only:

```sql
WHERE approval_requests.assigned_approver_nip = ?
```

No recursive or indirect-report lookup should be used in V1.

## Database Design

Add table creation to `DBConnection.initDatabase()`:

```sql
CREATE TABLE IF NOT EXISTS approval_requests (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  request_type VARCHAR(50) NOT NULL,
  reference_id BIGINT UNSIGNED NOT NULL,
  requester_nip VARCHAR(50) NOT NULL,
  assigned_approver_nip VARCHAR(50) NULL,
  status VARCHAR(50) NOT NULL DEFAULT 'Pending',
  requested_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  reviewed_at TIMESTAMP NULL,
  reviewed_by VARCHAR(50) NULL,
  reviewer_notes TEXT NULL,
  INDEX idx_approval_status (status),
  INDEX idx_approval_requester (requester_nip),
  INDEX idx_approval_assignee (assigned_approver_nip),
  UNIQUE KEY uq_approval_reference (request_type, reference_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci
```

Do not add foreign keys in V1. The current schema mostly avoids explicit foreign keys, and this keeps migration behavior consistent with the rest of the application.

## Request Types

Use stable string constants in code:

```java
public static final String TYPE_ATTENDANCE_CORRECTION = "Attendance Correction";
```

Future request types:

- `Leave`
- `Overtime`

## Approval Statuses

Use the existing status vocabulary:

- `Pending`
- `Approved`
- `Rejected`

## New Model

Add:

```text
src/hris/model/ApprovalRequest.java
```

Fields:

- `id`
- `requestType`
- `referenceId`
- `requesterNip`
- `requesterName`
- `assignedApproverNip`
- `assignedApproverName`
- `status`
- `requestedAt`
- `reviewedAt`
- `reviewedBy`
- `reviewedByName`
- `reviewerNotes`
- `summary`
- `reason`

`summary` and `reason` are display fields populated by joined approval queries.

## New Store

Add:

```text
src/hris/store/ApprovalRequestStore.java
```

Responsibilities:

- Create approval request rows.
- Resolve direct approver from `staff.reporting_manager`.
- Backfill approval requests for existing attendance corrections.
- Query all requests for admins.
- Query assigned requests for staff managers.
- Query submitted requests for staff users.
- Approve or reject requests transactionally.
- Apply request-type-specific side effects.

Recommended public methods:

```java
public ApprovalRequestStore()
public void backfillAttendanceCorrections()

public void createForAttendanceCorrection(Connection conn, long correctionId, String requesterNip)

public List<ApprovalRequest> getAll(String status)
public List<ApprovalRequest> getAssignedTo(String approverNip, String status)
public List<ApprovalRequest> getSubmittedBy(String requesterNip, String status)

public void approve(long approvalId, String reviewedByNip, String reviewerNotes)
public void reject(long approvalId, String reviewedByNip, String reviewerNotes)

public void approveByReference(String requestType, long referenceId, String reviewedByNip, String reviewerNotes)
public void rejectByReference(String requestType, long referenceId, String reviewedByNip, String reviewerNotes)

public int countPendingForUser(Staff user)
public void reset()
```

## Store-Level Authorization

Authorization must be enforced in `ApprovalRequestStore`, not only in the UI.

Approval/rejection validation:

```java
boolean isAdmin = "Admin".equals(reviewer.getRole());
boolean isAssignedManager = reviewer.getNip().equals(request.getAssignedApproverNip());
boolean isRequester = reviewer.getNip().equals(request.getRequesterNip());

if (!isAdmin && (!isAssignedManager || isRequester)) {
    throw new SecurityException("Not authorized to review this request");
}
```

Additional validation:

- Only `Pending` requests can be approved or rejected.
- Missing approval request should throw `IllegalArgumentException`.
- Missing reviewer should throw `SecurityException` or `IllegalArgumentException`.

## Transaction Flow

### Submit Attendance Correction

Update `AttendanceCorrectionStore.submit()`:

1. Start transaction.
2. Insert into `attendance_corrections` with status `Pending`.
3. Read generated correction id using `PreparedStatement.RETURN_GENERATED_KEYS`.
4. Call `ApprovalRequestStore.createForAttendanceCorrection(conn, correctionId, requesterNip)`.
5. Commit.
6. Roll back on failure.

This ensures module request and generic approval request are created together.

### Approve Request

`ApprovalRequestStore.approve(...)` should:

1. Start transaction.
2. Load the approval request row `FOR UPDATE`.
3. Load reviewer staff row.
4. Validate authorization.
5. Validate status is `Pending`.
6. Update `approval_requests` to `Approved` with reviewer and timestamp.
7. If request type is `Attendance Correction`, update `attendance_corrections` to `Approved`.
8. Apply requested attendance changes to the original `attendance` row.
9. Commit.
10. Roll back on failure.

### Reject Request

`ApprovalRequestStore.reject(...)` should:

1. Start transaction.
2. Load the approval request row `FOR UPDATE`.
3. Load reviewer staff row.
4. Validate authorization.
5. Validate status is `Pending`.
6. Update `approval_requests` to `Rejected` with reviewer, timestamp, and notes.
7. If request type is `Attendance Correction`, update `attendance_corrections` to `Rejected`.
8. Do not update the original `attendance` row.
9. Commit.
10. Roll back on failure.

## Synchronization With Attendance Corrections

Keep `attendance_corrections.status`, `reviewed_at`, and `reviewed_by` synchronized with `approval_requests`.

Reason:

- `AttendancePanel` already reads `attendance_corrections.status`.
- Removing duplicate status would require a larger refactor.
- Synchronized status keeps the current attendance UI working.

Refactor existing methods:

```java
public void approve(int correctionId, String reviewedByNip) {
    approvalRequestStore.approveByReference(TYPE_ATTENDANCE_CORRECTION, correctionId, reviewedByNip, null);
}

public void reject(int correctionId, String reviewedByNip) {
    approvalRequestStore.rejectByReference(TYPE_ATTENDANCE_CORRECTION, correctionId, reviewedByNip, null);
}
```

This prevents `AttendancePanel` and `ApprovalPanel` from using different approval logic.

## Backfill Existing Corrections

Add idempotent backfill for existing `attendance_corrections` rows.

For each correction without a matching approval row:

- `request_type = 'Attendance Correction'`
- `reference_id = attendance_corrections.id`
- `requester_nip = attendance_corrections.nip`
- `assigned_approver_nip = staff.reporting_manager` or `NULL`
- `status = attendance_corrections.status`
- `requested_at = attendance_corrections.requested_at`
- `reviewed_at = attendance_corrections.reviewed_at`
- `reviewed_by = attendance_corrections.reviewed_by`

Use `UNIQUE KEY uq_approval_reference (request_type, reference_id)` to keep backfill idempotent.

Recommended trigger point:

- Call `backfillAttendanceCorrections()` from `ApprovalRequestStore` constructor.

## ApprovalPanel UI

Replace the placeholder with a dynamic Swing UI built outside NetBeans guarded blocks.

Constructor:

```java
public ApprovalPanel(ApprovalRequestStore approvalStore, AttendanceStore attendanceStore, Staff currentUser)
```

Keep NetBeans generated sections untouched.

### Tabs

Admin:

- `Approval Inbox`

Staff with assigned requests:

- `My Approvals`
- `My Requests`

Staff without assigned requests:

- `My Requests`

It is acceptable to always show both staff tabs if simpler, but `My Approvals` should show an empty table when no requests are assigned.

### Toolbar

Per actionable tab:

- `Filter:` combo with `All`, `Pending`, `Approved`, `Rejected`
- `Refresh`
- `Approve` button
- `Reject` button

For submitted-request tracking tabs:

- `Filter:` combo
- `Refresh`
- No approve/reject buttons

### Table Columns

- hidden `Approval ID`
- hidden `Reference ID`
- `Type`
- `Requester NIP`
- `Requester Name`
- `Assigned Approver`
- `Requested At`
- `Summary`
- `Reason`
- `Status`
- `Reviewed By`
- `Reviewed At`

### Details Panel

Add a read-only bottom details area that shows request-specific information.

For attendance correction, show:

- Attendance date
- Current clock in
- Requested clock in
- Current clock out
- Requested clock out
- Current status
- Requested status
- Reason

## HRISDashboard Integration

Add a field:

```java
private final ApprovalRequestStore approvalRequestStore;
```

Initialize it in the constructor:

```java
this.approvalRequestStore = new ApprovalRequestStore();
```

Update module registration:

```java
addModule("Approval Request", new ApprovalPanel(approvalRequestStore, attendanceStore, currentUser), sidebarPanel);
```

## AttendancePanel Impact

Short-term:

- Keep existing correction approval buttons.
- Refactor store logic so those buttons use `ApprovalRequestStore` indirectly.

Long-term:

- Move all approve/reject actions to `ApprovalPanel`.
- Keep `AttendancePanel` correction tab as submission/history only.

Recommended V1 implementation:

- Keep the buttons to minimize UI disruption.
- Ensure both panels share the same approval transaction path.

## Query Design

Admin inbox:

```sql
SELECT ...
FROM approval_requests ar
LEFT JOIN staff requester ON ar.requester_nip = requester.nip
LEFT JOIN staff approver ON ar.assigned_approver_nip = approver.nip
LEFT JOIN staff reviewer ON ar.reviewed_by = reviewer.nip
WHERE (? IS NULL OR ar.status = ?)
ORDER BY ar.requested_at DESC
```

Staff manager inbox:

```sql
SELECT ...
FROM approval_requests ar
LEFT JOIN staff requester ON ar.requester_nip = requester.nip
LEFT JOIN staff approver ON ar.assigned_approver_nip = approver.nip
LEFT JOIN staff reviewer ON ar.reviewed_by = reviewer.nip
WHERE ar.assigned_approver_nip = ?
  AND (? IS NULL OR ar.status = ?)
ORDER BY ar.requested_at DESC
```

Submitted requests:

```sql
SELECT ...
FROM approval_requests ar
LEFT JOIN staff requester ON ar.requester_nip = requester.nip
LEFT JOIN staff approver ON ar.assigned_approver_nip = approver.nip
LEFT JOIN staff reviewer ON ar.reviewed_by = reviewer.nip
WHERE ar.requester_nip = ?
  AND (? IS NULL OR ar.status = ?)
ORDER BY ar.requested_at DESC
```

## Display Summary For Attendance Corrections

Generate a readable summary from the related `attendance_corrections` and `attendance` rows.

Example:

```text
Date 2026-05-14: Clock In 09:30 -> 08:30, Status Late -> Present
```

If an attendance row cannot be found, still show the request using available correction fields.

## Test Plan

Add:

```text
test/hris/ApprovalRequestStoreTest.java
```

Test cases:

- Submitting an attendance correction creates an approval request.
- Request with reporting manager assigns to manager NIP.
- Request without reporting manager has null assigned approver.
- Admin can view all pending requests.
- Assigned staff manager can view assigned pending requests.
- Requester can view own submitted request.
- Direct manager can approve assigned request.
- Direct manager approval updates `approval_requests`.
- Direct manager approval updates `attendance_corrections`.
- Direct manager approval updates original `attendance`.
- Indirect manager cannot approve.
- Non-assigned staff cannot approve.
- Requester cannot approve own request unless admin.
- Admin can approve all requests.
- Unassigned request is admin-only.
- Reject updates both `approval_requests` and `attendance_corrections`.
- Reject does not update original `attendance`.
- Backfill creates approval rows for old attendance corrections.
- Backfill is idempotent.

Update existing tests:

```text
test/hris/AttendanceCorrectionStoreTest.java
```

Ensure existing approve/reject tests still pass after refactoring through `ApprovalRequestStore`.

## Verification Commands

Compile:

```bash
ant compile
```

Compile tests:

```bash
ant test
```

Run relevant plain-main tests on Windows:

```bash
java -cp "build/classes;build/test/classes;lib/swingx-all-1.6.5.jar;lib/mysql-connector-j-9.2.0.jar" hris.ApprovalRequestStoreTest
java -cp "build/classes;build/test/classes;lib/swingx-all-1.6.5.jar;lib/mysql-connector-j-9.2.0.jar" hris.AttendanceCorrectionStoreTest
```

MySQL must be running for these tests.

## Implementation Order

1. Add `approval_requests` table creation to `DBConnection`.
2. Add `ApprovalRequest` model.
3. Add `ApprovalRequestStore` with create, query, backfill, approve, and reject methods.
4. Update `AttendanceCorrectionStore.submit()` to create approval requests in the same transaction.
5. Refactor `AttendanceCorrectionStore.approve()` and `reject()` through `ApprovalRequestStore`.
6. Implement store-level authorization for admin and direct-manager approvals.
7. Implement `ApprovalPanel` UI and actions.
8. Update `HRISDashboard` to inject `ApprovalRequestStore` into `ApprovalPanel`.
9. Add `ApprovalRequestStoreTest`.
10. Update `AttendanceCorrectionStoreTest` if needed.
11. Run compile and relevant tests.
12. Update `docs/prd.md` implementation status after the module is built.

## Risks And Mitigations

| Risk | Mitigation |
|---|---|
| Approval state diverges between `approval_requests` and `attendance_corrections` | Update both tables in one transaction |
| Staff manager approves a non-direct request | Enforce direct assignment in `ApprovalRequestStore` |
| Existing attendance correction approvals bypass generic approvals | Refactor `AttendanceCorrectionStore.approve/reject` through `ApprovalRequestStore` |
| Existing correction rows have no approval rows | Add idempotent backfill |
| UI exposes approve buttons incorrectly | Disable buttons by row status and tab type, but rely on store-level authorization as final guard |

## Acceptance Criteria

- `Approval Request` is no longer a placeholder.
- Attendance correction submission creates a matching generic approval request.
- Admin can approve or reject all pending requests.
- Staff managers can approve or reject only requests directly assigned to their NIP.
- Staff managers cannot approve indirect-report requests.
- Staff managers cannot approve unassigned admin-fallback requests.
- Staff requesters can track their own submitted request statuses.
- Approval updates `approval_requests`, `attendance_corrections`, and the original `attendance` row.
- Rejection updates `approval_requests` and `attendance_corrections` but not the original `attendance` row.
- Existing attendance correction tests continue to pass.
- New approval request tests pass with MySQL running.

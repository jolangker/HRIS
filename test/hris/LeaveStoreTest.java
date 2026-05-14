package hris;

import hris.model.LeaveBalance;
import hris.model.LeaveRequest;
import hris.model.Staff;
import hris.store.ApprovalRequestStore;
import hris.store.AttendanceStore;
import hris.store.LeaveStore;
import hris.store.StaffStore;

import java.util.List;

public class LeaveStoreTest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        System.out.println("=== LeaveStore Tests ===");

        StaffStore staffStore = new StaffStore();
        staffStore.reset();

        AttendanceStore attStore = new AttendanceStore();
        attStore.reset();

        LeaveStore leaveStore = new LeaveStore();
        leaveStore.reset();

        ApprovalRequestStore approvalStore = new ApprovalRequestStore(attStore);
        approvalStore.reset();

        testSubmitAnnualCreatesLeaveRequest(leaveStore, staffStore);
        testSubmitAnnualCreatesApprovalRequest(leaveStore, approvalStore, staffStore);
        testSubmitAnnualRoutesToReportingManager(leaveStore, approvalStore, staffStore);
        testSubmitAnnualWithoutManagerCreatesAdminFallback(leaveStore, approvalStore, staffStore);
        testSubmitAnnualIncreasesPendingDays(leaveStore, staffStore);
        testSubmitAnnualInsufficientBalanceRejected(leaveStore, staffStore);
        testSubmitSickBypassesBalance(leaveStore, staffStore);
        testSubmitUnpaidBypassesBalance(leaveStore, staffStore);
        testSubmitEndDateBeforeStartDateRejected(leaveStore);
        testSubmitOverlappingPendingRejected(leaveStore, staffStore);
        testSubmitOverlappingApprovedRejected(leaveStore, approvalStore, staffStore);
        testAssignedManagerCanApprove(leaveStore, approvalStore, staffStore);
        testRequesterCannotApproveOwnLeave(leaveStore, approvalStore, staffStore);
        testNonAssignedStaffCannotApprove(leaveStore, approvalStore, staffStore);
        testAdminCanApproveAnyLeave(leaveStore, approvalStore, staffStore);
        testApprovalUpdatesLeaveRequestStatus(leaveStore, approvalStore, staffStore);
        testApprovalCreatesAttendanceRows(leaveStore, approvalStore, attStore, staffStore);
        testApprovalBlocksWhenAttendanceHasClockInOut(leaveStore, approvalStore, attStore, staffStore);
        testRejectionUpdatesLeaveRequestStatus(leaveStore, approvalStore, staffStore);
        testRejectionReleasesAnnualPendingBalance(leaveStore, approvalStore, staffStore);
        testRejectionDoesNotCreateAttendanceRows(leaveStore, approvalStore, attStore, staffStore);

        System.out.println("\nResults: " + passed + " passed, " + failed + " failed");
        if (failed > 0) {
            System.exit(1);
        }
    }

    static void check(String testName, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("  PASS: " + testName);
        } else {
            failed++;
            System.out.println("  FAIL: " + testName);
        }
    }

    static LeaveRequest buildAnnualRequest(String nip, String startDate, String endDate) {
        LeaveRequest r = new LeaveRequest();
        r.setNip(nip);
        r.setLeaveType("Annual");
        r.setStartDate(startDate);
        r.setEndDate(endDate);
        r.setReason("Vacation");
        return r;
    }

    static LeaveRequest buildSickRequest(String nip, String startDate, String endDate) {
        LeaveRequest r = new LeaveRequest();
        r.setNip(nip);
        r.setLeaveType("Sick");
        r.setStartDate(startDate);
        r.setEndDate(endDate);
        r.setReason("Flu");
        return r;
    }

    static LeaveRequest buildUnpaidRequest(String nip, String startDate, String endDate) {
        LeaveRequest r = new LeaveRequest();
        r.setNip(nip);
        r.setLeaveType("Unpaid");
        r.setStartDate(startDate);
        r.setEndDate(endDate);
        r.setReason("Personal");
        return r;
    }

    static void testSubmitAnnualCreatesLeaveRequest(LeaveStore leaveStore, StaffStore staffStore) {
        System.out.println("\n-- Submit Annual Creates Leave Request --");
        leaveStore.reset();
        LeaveRequest r = buildAnnualRequest("EMP002", "2026-06-01", "2026-06-03");
        leaveStore.submit(r);
        List<LeaveRequest> list = leaveStore.getByNip("EMP002", null);
        check("leave request created", list.size() >= 1);
        check("leave request type is Annual", list.get(0).getLeaveType().equals("Annual"));
    }

    static void testSubmitAnnualCreatesApprovalRequest(LeaveStore leaveStore, ApprovalRequestStore approvalStore, StaffStore staffStore) {
        System.out.println("\n-- Submit Annual Creates Approval Request --");
        leaveStore.reset();
        approvalStore.reset();
        LeaveRequest r = buildAnnualRequest("EMP002", "2026-06-04", "2026-06-05");
        leaveStore.submit(r);
        List<hris.model.ApprovalRequest> all = approvalStore.getAll(null);
        check("approval request created", all.size() >= 1);
        check("approval request type is Leave Request", all.get(0).getRequestType().equals(ApprovalRequestStore.TYPE_LEAVE_REQUEST));
    }

    static void testSubmitAnnualRoutesToReportingManager(LeaveStore leaveStore, ApprovalRequestStore approvalStore, StaffStore staffStore) {
        System.out.println("\n-- Submit Annual Routes To Reporting Manager --");
        leaveStore.reset();
        approvalStore.reset();
        LeaveRequest r = buildAnnualRequest("EMP002", "2026-06-06", "2026-06-07");
        leaveStore.submit(r);
        List<hris.model.ApprovalRequest> all = approvalStore.getAll(null);
        check("assigned approver is EMP001", all.size() >= 1 && "EMP001".equals(all.get(0).getAssignedApproverNip()));
    }

    static void testSubmitAnnualWithoutManagerCreatesAdminFallback(LeaveStore leaveStore, ApprovalRequestStore approvalStore, StaffStore staffStore) {
        System.out.println("\n-- Submit Annual Without Manager Creates Admin Fallback --");
        leaveStore.reset();
        approvalStore.reset();
        LeaveRequest r = buildAnnualRequest("EMP005", "2026-06-08", "2026-06-09");
        leaveStore.submit(r);
        List<hris.model.ApprovalRequest> all = approvalStore.getAll(null);
        check("assigned approver is null", all.size() >= 1 && all.get(0).getAssignedApproverNip() == null);
    }

    static void testSubmitAnnualIncreasesPendingDays(LeaveStore leaveStore, StaffStore staffStore) {
        System.out.println("\n-- Submit Annual Increases Pending Days --");
        leaveStore.reset();
        LeaveRequest r = buildAnnualRequest("EMP002", "2026-06-10", "2026-06-12");
        leaveStore.submit(r);
        List<LeaveBalance> balances = leaveStore.getBalancesForNip("EMP002", 2026);
        check("pending days increased", balances.stream().anyMatch(b -> "Annual".equals(b.getLeaveType()) && b.getPendingDays() >= 3));
    }

    static void testSubmitAnnualInsufficientBalanceRejected(LeaveStore leaveStore, StaffStore staffStore) {
        System.out.println("\n-- Submit Annual Insufficient Balance Rejected --");
        leaveStore.reset();
        // Use up the balance first
        LeaveRequest r1 = buildAnnualRequest("EMP003", "2026-01-01", "2026-01-12");
        leaveStore.submit(r1);
        LeaveRequest r2 = buildAnnualRequest("EMP003", "2026-02-01", "2026-02-05");
        try {
            leaveStore.submit(r2);
            check("insufficient balance rejected", false);
        } catch (IllegalArgumentException e) {
            check("insufficient balance rejected", e.getMessage().contains("Insufficient"));
        }
    }

    static void testSubmitSickBypassesBalance(LeaveStore leaveStore, StaffStore staffStore) {
        System.out.println("\n-- Submit Sick Bypasses Balance --");
        leaveStore.reset();
        LeaveRequest r = buildSickRequest("EMP002", "2026-07-01", "2026-07-05");
        leaveStore.submit(r);
        List<LeaveRequest> list = leaveStore.getByNip("EMP002", null);
        check("sick request created", list.stream().anyMatch(req -> "Sick".equals(req.getLeaveType())));
    }

    static void testSubmitUnpaidBypassesBalance(LeaveStore leaveStore, StaffStore staffStore) {
        System.out.println("\n-- Submit Unpaid Bypasses Balance --");
        leaveStore.reset();
        LeaveRequest r = buildUnpaidRequest("EMP002", "2026-08-01", "2026-08-05");
        leaveStore.submit(r);
        List<LeaveRequest> list = leaveStore.getByNip("EMP002", null);
        check("unpaid request created", list.stream().anyMatch(req -> "Unpaid".equals(req.getLeaveType())));
    }

    static void testSubmitEndDateBeforeStartDateRejected(LeaveStore leaveStore) {
        System.out.println("\n-- Submit End Date Before Start Date Rejected --");
        leaveStore.reset();
        LeaveRequest r = buildAnnualRequest("EMP002", "2026-09-05", "2026-09-01");
        try {
            leaveStore.submit(r);
            check("end before start rejected", false);
        } catch (IllegalArgumentException e) {
            check("end before start rejected", e.getMessage().contains("End date"));
        }
    }

    static void testSubmitOverlappingPendingRejected(LeaveStore leaveStore, StaffStore staffStore) {
        System.out.println("\n-- Submit Overlapping Pending Rejected --");
        leaveStore.reset();
        LeaveRequest r1 = buildAnnualRequest("EMP002", "2026-10-01", "2026-10-05");
        leaveStore.submit(r1);
        LeaveRequest r2 = buildAnnualRequest("EMP002", "2026-10-03", "2026-10-07");
        try {
            leaveStore.submit(r2);
            check("overlapping pending rejected", false);
        } catch (IllegalArgumentException e) {
            check("overlapping pending rejected", e.getMessage().contains("Overlapping"));
        }
    }

    static void testSubmitOverlappingApprovedRejected(LeaveStore leaveStore, ApprovalRequestStore approvalStore, StaffStore staffStore) {
        System.out.println("\n-- Submit Overlapping Approved Rejected --");
        leaveStore.reset();
        approvalStore.reset();
        LeaveRequest r1 = buildAnnualRequest("EMP002", "2026-11-01", "2026-11-03");
        leaveStore.submit(r1);
        List<hris.model.ApprovalRequest> pending = approvalStore.getAssignedTo("EMP001", "Pending");
        if (!pending.isEmpty()) {
            approvalStore.approve(pending.get(0).getId(), "EMP001", null);
        }
        LeaveRequest r2 = buildAnnualRequest("EMP002", "2026-11-02", "2026-11-05");
        try {
            leaveStore.submit(r2);
            check("overlapping approved rejected", false);
        } catch (IllegalArgumentException e) {
            check("overlapping approved rejected", e.getMessage().contains("Overlapping"));
        }
    }

    static void testAssignedManagerCanApprove(LeaveStore leaveStore, ApprovalRequestStore approvalStore, StaffStore staffStore) {
        System.out.println("\n-- Assigned Manager Can Approve --");
        leaveStore.reset();
        approvalStore.reset();
        LeaveRequest r = buildAnnualRequest("EMP002", "2026-12-01", "2026-12-02");
        leaveStore.submit(r);
        List<hris.model.ApprovalRequest> pending = approvalStore.getAssignedTo("EMP001", "Pending");
        if (!pending.isEmpty()) {
            approvalStore.approve(pending.get(0).getId(), "EMP001", null);
            List<LeaveRequest> leaves = leaveStore.getByNip("EMP002", "Approved");
            check("assigned manager approved", leaves.stream().anyMatch(req -> "2026-12-01".equals(req.getStartDate())));
        } else {
            check("pending request exists", false);
        }
    }

    static void testRequesterCannotApproveOwnLeave(LeaveStore leaveStore, ApprovalRequestStore approvalStore, StaffStore staffStore) {
        System.out.println("\n-- Requester Cannot Approve Own Leave --");
        leaveStore.reset();
        approvalStore.reset();
        LeaveRequest r = buildAnnualRequest("EMP002", "2026-12-03", "2026-12-04");
        leaveStore.submit(r);
        List<hris.model.ApprovalRequest> pending = approvalStore.getAll("Pending");
        if (!pending.isEmpty()) {
            long id = pending.get(0).getId();
            try {
                approvalStore.approve(id, "EMP002", null);
                check("requester self-approval throws SecurityException", false);
            } catch (SecurityException e) {
                check("requester self-approval throws SecurityException", true);
            }
        } else {
            check("pending request exists", false);
        }
    }

    static void testNonAssignedStaffCannotApprove(LeaveStore leaveStore, ApprovalRequestStore approvalStore, StaffStore staffStore) {
        System.out.println("\n-- Non-Assigned Staff Cannot Approve --");
        leaveStore.reset();
        approvalStore.reset();
        LeaveRequest r = buildAnnualRequest("EMP002", "2026-12-05", "2026-12-06");
        leaveStore.submit(r);
        List<hris.model.ApprovalRequest> pending = approvalStore.getAll("Pending");
        if (!pending.isEmpty()) {
            long id = pending.get(0).getId();
            try {
                approvalStore.approve(id, "EMP003", null);
                check("non-assigned staff approval throws SecurityException", false);
            } catch (SecurityException e) {
                check("non-assigned staff approval throws SecurityException", true);
            }
        } else {
            check("pending request exists", false);
        }
    }

    static void testAdminCanApproveAnyLeave(LeaveStore leaveStore, ApprovalRequestStore approvalStore, StaffStore staffStore) {
        System.out.println("\n-- Admin Can Approve Any Leave --");
        leaveStore.reset();
        approvalStore.reset();
        LeaveRequest r = buildAnnualRequest("EMP002", "2026-12-07", "2026-12-08");
        leaveStore.submit(r);
        List<hris.model.ApprovalRequest> pending = approvalStore.getAll("Pending");
        if (!pending.isEmpty()) {
            long id = pending.get(0).getId();
            approvalStore.approve(id, "EMP001", null);
            List<LeaveRequest> leaves = leaveStore.getByNip("EMP002", "Approved");
            check("admin approved leave", leaves.stream().anyMatch(req -> "2026-12-07".equals(req.getStartDate())));
        } else {
            check("pending request exists", false);
        }
    }

    static void testApprovalUpdatesLeaveRequestStatus(LeaveStore leaveStore, ApprovalRequestStore approvalStore, StaffStore staffStore) {
        System.out.println("\n-- Approval Updates Leave Request Status --");
        leaveStore.reset();
        approvalStore.reset();
        LeaveRequest r = buildAnnualRequest("EMP002", "2026-12-09", "2026-12-10");
        leaveStore.submit(r);
        List<hris.model.ApprovalRequest> pending = approvalStore.getAll("Pending");
        if (!pending.isEmpty()) {
            long id = pending.get(0).getId();
            approvalStore.approve(id, "EMP001", null);
            List<LeaveRequest> leaves = leaveStore.getByNip("EMP002", "Approved");
            check("leave status is Approved", leaves.stream().anyMatch(req -> req.getReviewedBy() != null));
        } else {
            check("pending request exists", false);
        }
    }

    static void testApprovalCreatesAttendanceRows(LeaveStore leaveStore, ApprovalRequestStore approvalStore, AttendanceStore attStore, StaffStore staffStore) {
        System.out.println("\n-- Approval Creates Attendance Rows --");
        leaveStore.reset();
        approvalStore.reset();
        attStore.reset();
        LeaveRequest r = buildAnnualRequest("EMP002", "2026-05-20", "2026-05-22");
        leaveStore.submit(r);
        List<hris.model.ApprovalRequest> pending = approvalStore.getAll("Pending");
        if (!pending.isEmpty()) {
            approvalStore.approve(pending.get(0).getId(), "EMP001", null);
            List<hris.model.Attendance> records = attStore.getByNip("EMP002");
            check("attendance rows created", records.stream().anyMatch(a -> "2026-05-20".equals(a.getAttendanceDate()) && "Leave".equals(a.getStatus())));
            check("attendance rows created for end date", records.stream().anyMatch(a -> "2026-05-22".equals(a.getAttendanceDate()) && "Leave".equals(a.getStatus())));
        } else {
            check("pending request exists", false);
            check("pending request exists", false);
        }
    }

    static void testApprovalBlocksWhenAttendanceHasClockInOut(LeaveStore leaveStore, ApprovalRequestStore approvalStore, AttendanceStore attStore, StaffStore staffStore) {
        System.out.println("\n-- Approval Blocks When Attendance Has Clock In/Out --");
        leaveStore.reset();
        approvalStore.reset();
        attStore.reset();
        // Seed attendance with clock-in for EMP002 on 2026-06-15
        hris.model.Attendance att = new hris.model.Attendance();
        att.setNip("EMP002");
        att.setAttendanceDate("2026-06-15");
        att.setClockIn("08:30");
        att.setClockOut("17:00");
        att.setStatus("Present");
        attStore.add(att);

        LeaveRequest r = buildAnnualRequest("EMP002", "2026-06-15", "2026-06-16");
        leaveStore.submit(r);
        List<hris.model.ApprovalRequest> pending = approvalStore.getAll("Pending");
        if (!pending.isEmpty()) {
            long id = pending.get(0).getId();
            try {
                approvalStore.approve(id, "EMP001", null);
                check("approval blocked by existing clock-in", false);
            } catch (RuntimeException e) {
                check("approval blocked by existing clock-in", e.getMessage().contains("clock-in/out"));
            }
        } else {
            check("pending request exists", false);
        }
    }

    static void testRejectionUpdatesLeaveRequestStatus(LeaveStore leaveStore, ApprovalRequestStore approvalStore, StaffStore staffStore) {
        System.out.println("\n-- Rejection Updates Leave Request Status --");
        leaveStore.reset();
        approvalStore.reset();
        LeaveRequest r = buildAnnualRequest("EMP002", "2026-12-11", "2026-12-12");
        leaveStore.submit(r);
        List<hris.model.ApprovalRequest> pending = approvalStore.getAll("Pending");
        if (!pending.isEmpty()) {
            long id = pending.get(0).getId();
            approvalStore.reject(id, "EMP001", "Not approved");
            List<LeaveRequest> leaves = leaveStore.getByNip("EMP002", "Rejected");
            check("leave status is Rejected", leaves.stream().anyMatch(req -> "2026-12-11".equals(req.getStartDate())));
        } else {
            check("pending request exists", false);
        }
    }

    static void testRejectionReleasesAnnualPendingBalance(LeaveStore leaveStore, ApprovalRequestStore approvalStore, StaffStore staffStore) {
        System.out.println("\n-- Rejection Releases Annual Pending Balance --");
        leaveStore.reset();
        approvalStore.reset();
        LeaveRequest r = buildAnnualRequest("EMP002", "2026-12-13", "2026-12-14");
        leaveStore.submit(r);
        List<LeaveBalance> before = leaveStore.getBalancesForNip("EMP002", 2026);
        double pendingBefore = before.stream().filter(b -> "Annual".equals(b.getLeaveType())).findFirst().map(LeaveBalance::getPendingDays).orElse(0.0);

        List<hris.model.ApprovalRequest> pending = approvalStore.getAll("Pending");
        if (!pending.isEmpty()) {
            approvalStore.reject(pending.get(0).getId(), "EMP001", null);
            List<LeaveBalance> after = leaveStore.getBalancesForNip("EMP002", 2026);
            double pendingAfter = after.stream().filter(b -> "Annual".equals(b.getLeaveType())).findFirst().map(LeaveBalance::getPendingDays).orElse(0.0);
            check("pending balance decreased after rejection", pendingAfter < pendingBefore);
        } else {
            check("pending request exists", false);
        }
    }

    static void testRejectionDoesNotCreateAttendanceRows(LeaveStore leaveStore, ApprovalRequestStore approvalStore, AttendanceStore attStore, StaffStore staffStore) {
        System.out.println("\n-- Rejection Does Not Create Attendance Rows --");
        leaveStore.reset();
        approvalStore.reset();
        attStore.reset();
        LeaveRequest r = buildAnnualRequest("EMP002", "2026-12-15", "2026-12-16");
        leaveStore.submit(r);
        List<hris.model.ApprovalRequest> pending = approvalStore.getAll("Pending");
        if (!pending.isEmpty()) {
            approvalStore.reject(pending.get(0).getId(), "EMP001", null);
            List<hris.model.Attendance> records = attStore.getByNip("EMP002");
            check("no attendance rows created for rejected leave", records.isEmpty());
        } else {
            check("pending request exists", false);
        }
    }
}

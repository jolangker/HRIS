package hris;

import hris.model.ApprovalRequest;
import hris.model.OvertimeRequest;
import hris.store.ApprovalRequestStore;
import hris.store.AttendanceStore;
import hris.store.LeaveStore;
import hris.store.OvertimeStore;
import hris.store.StaffStore;

import java.util.List;

public class OvertimeStoreTest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        System.out.println("=== OvertimeStore Tests ===");

        StaffStore staffStore = new StaffStore();
        staffStore.reset();

        AttendanceStore attStore = new AttendanceStore();
        attStore.reset();

        LeaveStore leaveStore = new LeaveStore();
        leaveStore.reset();

        OvertimeStore overtimeStore = new OvertimeStore();
        overtimeStore.reset();

        ApprovalRequestStore approvalStore = new ApprovalRequestStore(attStore, leaveStore, overtimeStore);
        approvalStore.reset();

        testSubmitValidRequest(overtimeStore, staffStore);
        testSubmittedRequestHasPendingStatus(overtimeStore, staffStore);
        testSubmittedRequestCreatesApprovalRequest(overtimeStore, approvalStore, staffStore);
        testAssignedApproverIsReportingManager(overtimeStore, approvalStore, staffStore);
        testRequestWithoutManagerHasNullApprover(overtimeStore, approvalStore, staffStore);
        testRejectMissingNip(overtimeStore);
        testRejectUnknownRequester(overtimeStore);
        testRejectMissingDate(overtimeStore, staffStore);
        testRejectInvalidStartTime(overtimeStore, staffStore);
        testRejectInvalidEndTime(overtimeStore, staffStore);
        testRejectEndTimeBeforeStartTime(overtimeStore, staffStore);
        testRejectEndTimeEqualToStartTime(overtimeStore, staffStore);
        testRejectMissingReason(overtimeStore, staffStore);
        testRejectOverlappingPending(overtimeStore, staffStore);
        testRejectOverlappingApproved(overtimeStore, approvalStore, staffStore);
        testAllowNonOverlappingSameDate(overtimeStore, staffStore);
        testGetByNipReturnsOnlyRequesterRows(overtimeStore, staffStore);
        testGetAllReturnsAllRows(overtimeStore, staffStore);
        testApprovalUpdatesBothTables(overtimeStore, approvalStore, staffStore);
        testRejectionUpdatesBothTables(overtimeStore, approvalStore, staffStore);
        testNonAdminNonAssignedCannotApprove(overtimeStore, approvalStore, staffStore);
        testRequesterCannotApproveOwnRequest(overtimeStore, approvalStore, staffStore);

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

    static OvertimeRequest buildRequest(String nip, String date, String start, String end) {
        OvertimeRequest r = new OvertimeRequest();
        r.setNip(nip);
        r.setOvertimeDate(date);
        r.setStartTime(start);
        r.setEndTime(end);
        r.setReason("Production deployment support");
        return r;
    }

    static void testSubmitValidRequest(OvertimeStore overtimeStore, StaffStore staffStore) {
        System.out.println("\n-- Submit Valid Overtime Request --");
        overtimeStore.reset();
        OvertimeRequest r = buildRequest("EMP002", "2026-05-20", "18:00", "20:00");
        overtimeStore.submit(r);
        List<OvertimeRequest> list = overtimeStore.getByNip("EMP002", null);
        check("overtime request created", list.size() >= 1);
        check("duration is 2.00 hours", list.get(0).getDurationHours() == 2.0);
    }

    static void testSubmittedRequestHasPendingStatus(OvertimeStore overtimeStore, StaffStore staffStore) {
        System.out.println("\n-- Submitted Request Has Pending Status --");
        overtimeStore.reset();
        OvertimeRequest r = buildRequest("EMP002", "2026-05-21", "18:00", "20:00");
        overtimeStore.submit(r);
        List<OvertimeRequest> list = overtimeStore.getByNip("EMP002", null);
        check("status is Pending", list.size() >= 1 && "Pending".equals(list.get(0).getStatus()));
    }

    static void testSubmittedRequestCreatesApprovalRequest(OvertimeStore overtimeStore, ApprovalRequestStore approvalStore, StaffStore staffStore) {
        System.out.println("\n-- Submitted Request Creates Approval Request --");
        overtimeStore.reset();
        approvalStore.reset();
        OvertimeRequest r = buildRequest("EMP002", "2026-05-22", "18:00", "20:00");
        overtimeStore.submit(r);
        List<ApprovalRequest> all = approvalStore.getAll(null);
        check("approval request created", all.size() >= 1);
        check("approval request type is Overtime Request", all.get(0).getRequestType().equals(ApprovalRequestStore.TYPE_OVERTIME_REQUEST));
    }

    static void testAssignedApproverIsReportingManager(OvertimeStore overtimeStore, ApprovalRequestStore approvalStore, StaffStore staffStore) {
        System.out.println("\n-- Assigned Approver Is Reporting Manager --");
        overtimeStore.reset();
        approvalStore.reset();
        OvertimeRequest r = buildRequest("EMP002", "2026-05-23", "18:00", "20:00");
        overtimeStore.submit(r);
        List<ApprovalRequest> all = approvalStore.getAll(null);
        check("assigned approver is EMP001", all.size() >= 1 && "EMP001".equals(all.get(0).getAssignedApproverNip()));
    }

    static void testRequestWithoutManagerHasNullApprover(OvertimeStore overtimeStore, ApprovalRequestStore approvalStore, StaffStore staffStore) {
        System.out.println("\n-- Request Without Manager Has Null Approver --");
        overtimeStore.reset();
        approvalStore.reset();
        OvertimeRequest r = buildRequest("EMP005", "2026-05-24", "18:00", "20:00");
        overtimeStore.submit(r);
        List<ApprovalRequest> all = approvalStore.getAll(null);
        check("assigned approver is null", all.size() >= 1 && all.get(0).getAssignedApproverNip() == null);
    }

    static void testRejectMissingNip(OvertimeStore overtimeStore) {
        System.out.println("\n-- Reject Missing NIP --");
        overtimeStore.reset();
        OvertimeRequest r = buildRequest("", "2026-05-25", "18:00", "20:00");
        try {
            overtimeStore.submit(r);
            check("missing NIP rejected", false);
        } catch (IllegalArgumentException e) {
            check("missing NIP rejected", e.getMessage().contains("NIP"));
        }
    }

    static void testRejectUnknownRequester(OvertimeStore overtimeStore) {
        System.out.println("\n-- Reject Unknown Requester --");
        overtimeStore.reset();
        OvertimeRequest r = buildRequest("EMP999", "2026-05-26", "18:00", "20:00");
        try {
            overtimeStore.submit(r);
            check("unknown requester rejected", false);
        } catch (IllegalArgumentException e) {
            check("unknown requester rejected", e.getMessage().contains("Requester"));
        }
    }

    static void testRejectMissingDate(OvertimeStore overtimeStore, StaffStore staffStore) {
        System.out.println("\n-- Reject Missing Date --");
        overtimeStore.reset();
        OvertimeRequest r = buildRequest("EMP002", "", "18:00", "20:00");
        try {
            overtimeStore.submit(r);
            check("missing date rejected", false);
        } catch (IllegalArgumentException e) {
            check("missing date rejected", e.getMessage().contains("date"));
        }
    }

    static void testRejectInvalidStartTime(OvertimeStore overtimeStore, StaffStore staffStore) {
        System.out.println("\n-- Reject Invalid Start Time --");
        overtimeStore.reset();
        OvertimeRequest r = buildRequest("EMP002", "2026-05-27", "25:00", "20:00");
        try {
            overtimeStore.submit(r);
            check("invalid start time rejected", false);
        } catch (IllegalArgumentException e) {
            check("invalid start time rejected", e.getMessage().contains("HH:mm"));
        }
    }

    static void testRejectInvalidEndTime(OvertimeStore overtimeStore, StaffStore staffStore) {
        System.out.println("\n-- Reject Invalid End Time --");
        overtimeStore.reset();
        OvertimeRequest r = buildRequest("EMP002", "2026-05-28", "18:00", "25:00");
        try {
            overtimeStore.submit(r);
            check("invalid end time rejected", false);
        } catch (IllegalArgumentException e) {
            check("invalid end time rejected", e.getMessage().contains("HH:mm"));
        }
    }

    static void testRejectEndTimeBeforeStartTime(OvertimeStore overtimeStore, StaffStore staffStore) {
        System.out.println("\n-- Reject End Time Before Start Time --");
        overtimeStore.reset();
        OvertimeRequest r = buildRequest("EMP002", "2026-05-29", "20:00", "18:00");
        try {
            overtimeStore.submit(r);
            check("end before start rejected", false);
        } catch (IllegalArgumentException e) {
            check("end before start rejected", e.getMessage().contains("End time"));
        }
    }

    static void testRejectEndTimeEqualToStartTime(OvertimeStore overtimeStore, StaffStore staffStore) {
        System.out.println("\n-- Reject End Time Equal To Start Time --");
        overtimeStore.reset();
        OvertimeRequest r = buildRequest("EMP002", "2026-05-30", "18:00", "18:00");
        try {
            overtimeStore.submit(r);
            check("end equal to start rejected", false);
        } catch (IllegalArgumentException e) {
            check("end equal to start rejected", e.getMessage().contains("End time"));
        }
    }

    static void testRejectMissingReason(OvertimeStore overtimeStore, StaffStore staffStore) {
        System.out.println("\n-- Reject Missing Reason --");
        overtimeStore.reset();
        OvertimeRequest r = buildRequest("EMP002", "2026-05-31", "18:00", "20:00");
        r.setReason("");
        try {
            overtimeStore.submit(r);
            check("missing reason rejected", false);
        } catch (IllegalArgumentException e) {
            check("missing reason rejected", e.getMessage().contains("Reason"));
        }
    }

    static void testRejectOverlappingPending(OvertimeStore overtimeStore, StaffStore staffStore) {
        System.out.println("\n-- Reject Overlapping Pending --");
        overtimeStore.reset();
        OvertimeRequest r1 = buildRequest("EMP002", "2026-06-01", "18:00", "20:00");
        overtimeStore.submit(r1);
        OvertimeRequest r2 = buildRequest("EMP002", "2026-06-01", "19:00", "21:00");
        try {
            overtimeStore.submit(r2);
            check("overlapping pending rejected", false);
        } catch (IllegalArgumentException e) {
            check("overlapping pending rejected", e.getMessage().contains("Overlapping"));
        }
    }

    static void testRejectOverlappingApproved(OvertimeStore overtimeStore, ApprovalRequestStore approvalStore, StaffStore staffStore) {
        System.out.println("\n-- Reject Overlapping Approved --");
        overtimeStore.reset();
        approvalStore.reset();
        OvertimeRequest r1 = buildRequest("EMP002", "2026-06-02", "18:00", "20:00");
        overtimeStore.submit(r1);
        List<ApprovalRequest> pending = approvalStore.getAssignedTo("EMP001", "Pending");
        if (!pending.isEmpty()) {
            approvalStore.approve(pending.get(0).getId(), "EMP001", null);
        }
        OvertimeRequest r2 = buildRequest("EMP002", "2026-06-02", "19:00", "21:00");
        try {
            overtimeStore.submit(r2);
            check("overlapping approved rejected", false);
        } catch (IllegalArgumentException e) {
            check("overlapping approved rejected", e.getMessage().contains("Overlapping"));
        }
    }

    static void testAllowNonOverlappingSameDate(OvertimeStore overtimeStore, StaffStore staffStore) {
        System.out.println("\n-- Reject Same Date Even If Times Not Overlapping --");
        overtimeStore.reset();
        OvertimeRequest r1 = buildRequest("EMP002", "2026-06-03", "08:00", "10:00");
        overtimeStore.submit(r1);
        OvertimeRequest r2 = buildRequest("EMP002", "2026-06-03", "14:00", "16:00");
        try {
            overtimeStore.submit(r2);
            check("same date rejected", false);
        } catch (IllegalArgumentException e) {
            check("same date rejected", e.getMessage().contains("Overlapping"));
        }
    }

    static void testGetByNipReturnsOnlyRequesterRows(OvertimeStore overtimeStore, StaffStore staffStore) {
        System.out.println("\n-- GetByNip Returns Only Requester Rows --");
        overtimeStore.reset();
        OvertimeRequest r1 = buildRequest("EMP002", "2026-06-04", "18:00", "20:00");
        overtimeStore.submit(r1);
        OvertimeRequest r2 = buildRequest("EMP003", "2026-06-04", "19:00", "21:00");
        overtimeStore.submit(r2);
        List<OvertimeRequest> emp002 = overtimeStore.getByNip("EMP002", null);
        check("EMP002 sees only own requests", emp002.stream().allMatch(r -> "EMP002".equals(r.getNip())));
    }

    static void testGetAllReturnsAllRows(OvertimeStore overtimeStore, StaffStore staffStore) {
        System.out.println("\n-- GetAll Returns All Rows --");
        overtimeStore.reset();
        OvertimeRequest r1 = buildRequest("EMP002", "2026-06-05", "18:00", "20:00");
        overtimeStore.submit(r1);
        OvertimeRequest r2 = buildRequest("EMP003", "2026-06-05", "19:00", "21:00");
        overtimeStore.submit(r2);
        List<OvertimeRequest> all = overtimeStore.getAll(null);
        check("getAll returns both requests", all.size() >= 2);
    }

    static void testApprovalUpdatesBothTables(OvertimeStore overtimeStore, ApprovalRequestStore approvalStore, StaffStore staffStore) {
        System.out.println("\n-- Approval Updates Both Tables --");
        overtimeStore.reset();
        approvalStore.reset();
        OvertimeRequest r = buildRequest("EMP002", "2026-06-06", "18:00", "20:00");
        overtimeStore.submit(r);
        List<ApprovalRequest> pending = approvalStore.getAssignedTo("EMP001", "Pending");
        if (!pending.isEmpty()) {
            long aprId = pending.get(0).getId();
            long refId = pending.get(0).getReferenceId();
            approvalStore.approve(aprId, "EMP001", "Approved");
            OvertimeRequest updated = overtimeStore.findById(refId);
            check("overtime status is Approved", updated != null && "Approved".equals(updated.getStatus()));
            List<ApprovalRequest> approved = approvalStore.getAll("Approved");
            check("approval request status is Approved", approved.stream().anyMatch(a -> a.getId() == aprId));
        } else {
            check("pending request exists", false);
            check("pending request exists", false);
        }
    }

    static void testRejectionUpdatesBothTables(OvertimeStore overtimeStore, ApprovalRequestStore approvalStore, StaffStore staffStore) {
        System.out.println("\n-- Rejection Updates Both Tables --");
        overtimeStore.reset();
        approvalStore.reset();
        OvertimeRequest r = buildRequest("EMP002", "2026-06-07", "18:00", "20:00");
        overtimeStore.submit(r);
        List<ApprovalRequest> pending = approvalStore.getAssignedTo("EMP001", "Pending");
        if (!pending.isEmpty()) {
            long aprId = pending.get(0).getId();
            long refId = pending.get(0).getReferenceId();
            approvalStore.reject(aprId, "EMP001", "Not needed");
            OvertimeRequest updated = overtimeStore.findById(refId);
            check("overtime status is Rejected", updated != null && "Rejected".equals(updated.getStatus()));
            List<ApprovalRequest> rejected = approvalStore.getAll("Rejected");
            check("approval request status is Rejected", rejected.stream().anyMatch(a -> a.getId() == aprId));
        } else {
            check("pending request exists", false);
            check("pending request exists", false);
        }
    }

    static void testNonAdminNonAssignedCannotApprove(OvertimeStore overtimeStore, ApprovalRequestStore approvalStore, StaffStore staffStore) {
        System.out.println("\n-- Non-Admin Non-Assigned Cannot Approve --");
        overtimeStore.reset();
        approvalStore.reset();
        OvertimeRequest r = buildRequest("EMP002", "2026-06-08", "18:00", "20:00");
        overtimeStore.submit(r);
        List<ApprovalRequest> pending = approvalStore.getAll("Pending");
        if (!pending.isEmpty()) {
            long id = pending.get(0).getId();
            try {
                approvalStore.approve(id, "EMP003", null);
                check("non-assigned approval throws SecurityException", false);
            } catch (SecurityException e) {
                check("non-assigned approval throws SecurityException", true);
            }
        } else {
            check("pending request exists", false);
        }
    }

    static void testRequesterCannotApproveOwnRequest(OvertimeStore overtimeStore, ApprovalRequestStore approvalStore, StaffStore staffStore) {
        System.out.println("\n-- Requester Cannot Approve Own Request --");
        overtimeStore.reset();
        approvalStore.reset();
        OvertimeRequest r = buildRequest("EMP002", "2026-06-09", "18:00", "20:00");
        overtimeStore.submit(r);
        List<ApprovalRequest> pending = approvalStore.getAll("Pending");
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
}

package hris;

import hris.model.ApprovalRequest;
import hris.model.Attendance;
import hris.model.AttendanceCorrection;
import hris.model.Staff;
import hris.store.ApprovalRequestStore;
import hris.store.AttendanceCorrectionStore;
import hris.store.AttendanceStore;
import hris.store.StaffStore;

import java.util.List;

public class ApprovalRequestStoreTest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        System.out.println("=== ApprovalRequestStore Tests ===");

        StaffStore staffStore = new StaffStore();
        staffStore.reset();

        AttendanceStore attStore = new AttendanceStore();
        attStore.reset();

        AttendanceCorrectionStore corrStore = new AttendanceCorrectionStore();
        corrStore.reset();

        ApprovalRequestStore store = new ApprovalRequestStore(attStore);
        store.reset();

        testSubmitCreatesApprovalRequest(store, corrStore, attStore, staffStore);
        testRequestWithReportingManagerAssigned(store, corrStore, attStore, staffStore);
        testRequestWithoutReportingManagerNullApprover(store, corrStore, attStore, staffStore);
        testAdminCanViewAllPending(store, corrStore, attStore);
        testAssignedManagerCanViewAssignedPending(store, corrStore, attStore);
        testRequesterCanViewOwnSubmitted(store, corrStore, attStore);
        testDirectManagerCanApproveAssigned(store, corrStore, attStore);
        testDirectManagerApprovalUpdatesApprovalRequests(store, corrStore, attStore);
        testDirectManagerApprovalUpdatesAttendanceCorrections(store, corrStore, attStore);
        testDirectManagerApprovalUpdatesAttendance(store, corrStore, attStore);
        testIndirectManagerCannotApprove(store, corrStore, attStore, staffStore);
        testNonAssignedStaffCannotApprove(store, corrStore, attStore, staffStore);
        testRequesterCannotApproveOwnRequest(store, corrStore, attStore, staffStore);
        testAdminCanApproveAllRequests(store, corrStore, attStore);
        testUnassignedRequestIsAdminOnly(store, corrStore, attStore, staffStore);
        testRejectUpdatesBothTables(store, corrStore, attStore);
        testRejectDoesNotUpdateAttendance(store, corrStore, attStore);
        testBackfillCreatesApprovalRows(store, corrStore, attStore);
        testBackfillIsIdempotent(store, corrStore, attStore);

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

    static Attendance seedAttendance(AttendanceStore attStore, String nip) {
        Attendance a = new Attendance();
        a.setNip(nip);
        a.setAttendanceDate("2026-05-14");
        a.setClockIn("09:30");
        a.setClockOut("18:00");
        a.setStatus("Late");
        a.setWorkHours("8.5");
        attStore.add(a);
        List<Attendance> records = attStore.getByNip(nip);
        return records.get(0);
    }

    static AttendanceCorrection seedCorrection(AttendanceCorrectionStore corrStore, Attendance att) {
        AttendanceCorrection c = new AttendanceCorrection();
        c.setAttendanceId(att.getId());
        c.setNip(att.getNip());
        c.setCurrentClockIn(att.getClockIn());
        c.setCurrentClockOut(att.getClockOut());
        c.setCurrentStatus(att.getStatus());
        c.setRequestedClockIn("08:30");
        c.setRequestedStatus("Present");
        c.setReason("Traffic delay");
        corrStore.submit(c);
        return c;
    }

    static void testSubmitCreatesApprovalRequest(ApprovalRequestStore store, AttendanceCorrectionStore corrStore, AttendanceStore attStore, StaffStore staffStore) {
        System.out.println("\n-- Submit Creates Approval Request --");
        store.reset();
        corrStore.reset();
        attStore.reset();

        Attendance att = seedAttendance(attStore, "EMP001");
        seedCorrection(corrStore, att);

        List<ApprovalRequest> all = store.getAll(null);
        check("approval request created after submit", all.size() >= 1);
        check("approval request type is Attendance Correction", all.get(0).getRequestType().equals(ApprovalRequestStore.TYPE_ATTENDANCE_CORRECTION));
    }

    static void testRequestWithReportingManagerAssigned(ApprovalRequestStore store, AttendanceCorrectionStore corrStore, AttendanceStore attStore, StaffStore staffStore) {
        System.out.println("\n-- Request With Reporting Manager Assigned --");
        store.reset();
        corrStore.reset();
        attStore.reset();

        Attendance att = seedAttendance(attStore, "EMP002");
        seedCorrection(corrStore, att);

        List<ApprovalRequest> all = store.getAll(null);
        check("assigned approver is EMP001", all.size() >= 1 && "EMP001".equals(all.get(0).getAssignedApproverNip()));
    }

    static void testRequestWithoutReportingManagerNullApprover(ApprovalRequestStore store, AttendanceCorrectionStore corrStore, AttendanceStore attStore, StaffStore staffStore) {
        System.out.println("\n-- Request Without Reporting Manager Null Approver --");
        store.reset();
        corrStore.reset();
        attStore.reset();

        Attendance att = seedAttendance(attStore, "EMP005");
        seedCorrection(corrStore, att);

        List<ApprovalRequest> all = store.getAll(null);
        check("assigned approver is null", all.size() >= 1 && all.get(0).getAssignedApproverNip() == null);
    }

    static void testAdminCanViewAllPending(ApprovalRequestStore store, AttendanceCorrectionStore corrStore, AttendanceStore attStore) {
        System.out.println("\n-- Admin Can View All Pending --");
        store.reset();
        corrStore.reset();
        attStore.reset();

        Attendance att1 = seedAttendance(attStore, "EMP002");
        Attendance att2 = seedAttendance(attStore, "EMP003");
        seedCorrection(corrStore, att1);
        seedCorrection(corrStore, att2);

        List<ApprovalRequest> pending = store.getAll("Pending");
        check("admin sees all pending requests", pending.size() >= 2);
    }

    static void testAssignedManagerCanViewAssignedPending(ApprovalRequestStore store, AttendanceCorrectionStore corrStore, AttendanceStore attStore) {
        System.out.println("\n-- Assigned Manager Can View Assigned Pending --");
        store.reset();
        corrStore.reset();
        attStore.reset();

        Attendance att = seedAttendance(attStore, "EMP002");
        seedCorrection(corrStore, att);

        List<ApprovalRequest> assigned = store.getAssignedTo("EMP001", "Pending");
        check("manager sees assigned pending requests", assigned.size() >= 1);
    }

    static void testRequesterCanViewOwnSubmitted(ApprovalRequestStore store, AttendanceCorrectionStore corrStore, AttendanceStore attStore) {
        System.out.println("\n-- Requester Can View Own Submitted --");
        store.reset();
        corrStore.reset();
        attStore.reset();

        Attendance att = seedAttendance(attStore, "EMP002");
        seedCorrection(corrStore, att);

        List<ApprovalRequest> submitted = store.getSubmittedBy("EMP002", null);
        check("requester sees own submitted requests", submitted.size() >= 1);
    }

    static void testDirectManagerCanApproveAssigned(ApprovalRequestStore store, AttendanceCorrectionStore corrStore, AttendanceStore attStore) {
        System.out.println("\n-- Direct Manager Can Approve Assigned --");
        store.reset();
        corrStore.reset();
        attStore.reset();

        Attendance att = seedAttendance(attStore, "EMP002");
        seedCorrection(corrStore, att);

        List<ApprovalRequest> pending = store.getAssignedTo("EMP001", "Pending");
        check("pending request exists for manager", pending.size() >= 1);

        if (!pending.isEmpty()) {
            store.approve(pending.get(0).getId(), "EMP001", "Looks good");
            List<ApprovalRequest> after = store.getAssignedTo("EMP001", "Pending");
            check("approved request removed from pending", after.size() < pending.size());
        }
    }

    static void testDirectManagerApprovalUpdatesApprovalRequests(ApprovalRequestStore store, AttendanceCorrectionStore corrStore, AttendanceStore attStore) {
        System.out.println("\n-- Direct Manager Approval Updates ApprovalRequests --");
        store.reset();
        corrStore.reset();
        attStore.reset();

        Attendance att = seedAttendance(attStore, "EMP002");
        seedCorrection(corrStore, att);

        List<ApprovalRequest> pending = store.getAssignedTo("EMP001", "Pending");
        if (!pending.isEmpty()) {
            long id = pending.get(0).getId();
            store.approve(id, "EMP001", null);
            List<ApprovalRequest> approved = store.getAll("Approved");
            check("approval request status is Approved", approved.stream().anyMatch(r -> r.getId() == id && "EMP001".equals(r.getReviewedBy())));
        } else {
            check("pending request exists", false);
        }
    }

    static void testDirectManagerApprovalUpdatesAttendanceCorrections(ApprovalRequestStore store, AttendanceCorrectionStore corrStore, AttendanceStore attStore) {
        System.out.println("\n-- Direct Manager Approval Updates AttendanceCorrections --");
        store.reset();
        corrStore.reset();
        attStore.reset();

        Attendance att = seedAttendance(attStore, "EMP002");
        seedCorrection(corrStore, att);

        List<ApprovalRequest> pending = store.getAssignedTo("EMP001", "Pending");
        if (!pending.isEmpty()) {
            long refId = pending.get(0).getReferenceId();
            store.approve(pending.get(0).getId(), "EMP001", null);
            AttendanceCorrection c = corrStore.findById((int) refId);
            check("correction status is Approved", c != null && "Approved".equals(c.getStatus()));
        } else {
            check("pending request exists", false);
        }
    }

    static void testDirectManagerApprovalUpdatesAttendance(ApprovalRequestStore store, AttendanceCorrectionStore corrStore, AttendanceStore attStore) {
        System.out.println("\n-- Direct Manager Approval Updates Attendance --");
        store.reset();
        corrStore.reset();
        attStore.reset();

        Attendance att = seedAttendance(attStore, "EMP002");
        seedCorrection(corrStore, att);

        List<ApprovalRequest> pending = store.getAssignedTo("EMP001", "Pending");
        if (!pending.isEmpty()) {
            store.approve(pending.get(0).getId(), "EMP001", null);
            Attendance updated = attStore.findById(Integer.parseInt(att.getId()));
            check("attendance clock_in updated to 08:30", updated != null && "08:30".equals(updated.getClockIn()));
            check("attendance status updated to Present", updated != null && "Present".equals(updated.getStatus()));
        } else {
            check("pending request exists", false);
            check("pending request exists", false);
        }
    }

    static void testIndirectManagerCannotApprove(ApprovalRequestStore store, AttendanceCorrectionStore corrStore, AttendanceStore attStore, StaffStore staffStore) {
        System.out.println("\n-- Indirect Manager Cannot Approve --");
        store.reset();
        corrStore.reset();
        attStore.reset();

        Attendance att = seedAttendance(attStore, "EMP002");
        seedCorrection(corrStore, att);

        Staff indirect = new Staff("EMP099", "Indirect Manager");
        indirect.setRole("Staff");
        indirect.setReportingManager("EMP001");
        staffStore.add(indirect);

        List<ApprovalRequest> pending = store.getAssignedTo("EMP001", "Pending");
        if (!pending.isEmpty()) {
            long id = pending.get(0).getId();
            try {
                store.approve(id, "EMP099", null);
                check("indirect manager approval throws SecurityException", false);
            } catch (SecurityException e) {
                check("indirect manager approval throws SecurityException", true);
            }
        } else {
            check("pending request exists", false);
        }
    }

    static void testNonAssignedStaffCannotApprove(ApprovalRequestStore store, AttendanceCorrectionStore corrStore, AttendanceStore attStore, StaffStore staffStore) {
        System.out.println("\n-- Non-Assigned Staff Cannot Approve --");
        store.reset();
        corrStore.reset();
        attStore.reset();

        Attendance att = seedAttendance(attStore, "EMP002");
        seedCorrection(corrStore, att);

        Staff other = new Staff("EMP098", "Other Staff");
        other.setRole("Staff");
        other.setReportingManager(null);
        staffStore.add(other);

        List<ApprovalRequest> pending = store.getAssignedTo("EMP001", "Pending");
        if (!pending.isEmpty()) {
            long id = pending.get(0).getId();
            try {
                store.approve(id, "EMP098", null);
                check("non-assigned staff approval throws SecurityException", false);
            } catch (SecurityException e) {
                check("non-assigned staff approval throws SecurityException", true);
            }
        } else {
            check("pending request exists", false);
        }
    }

    static void testRequesterCannotApproveOwnRequest(ApprovalRequestStore store, AttendanceCorrectionStore corrStore, AttendanceStore attStore, StaffStore staffStore) {
        System.out.println("\n-- Requester Cannot Approve Own Request --");
        store.reset();
        corrStore.reset();
        attStore.reset();

        Attendance att = seedAttendance(attStore, "EMP002");
        seedCorrection(corrStore, att);

        List<ApprovalRequest> pending = store.getAll("Pending");
        if (!pending.isEmpty()) {
            long id = pending.get(0).getId();
            try {
                store.approve(id, "EMP002", null);
                check("requester self-approval throws SecurityException", false);
            } catch (SecurityException e) {
                check("requester self-approval throws SecurityException", true);
            }
        } else {
            check("pending request exists", false);
        }
    }

    static void testAdminCanApproveAllRequests(ApprovalRequestStore store, AttendanceCorrectionStore corrStore, AttendanceStore attStore) {
        System.out.println("\n-- Admin Can Approve All Requests --");
        store.reset();
        corrStore.reset();
        attStore.reset();

        Attendance att = seedAttendance(attStore, "EMP002");
        seedCorrection(corrStore, att);

        List<ApprovalRequest> pending = store.getAll("Pending");
        if (!pending.isEmpty()) {
            long id = pending.get(0).getId();
            store.approve(id, "EMP001", null);
            List<ApprovalRequest> approved = store.getAll("Approved");
            check("admin approved request", approved.stream().anyMatch(r -> r.getId() == id));
        } else {
            check("pending request exists", false);
        }
    }

    static void testUnassignedRequestIsAdminOnly(ApprovalRequestStore store, AttendanceCorrectionStore corrStore, AttendanceStore attStore, StaffStore staffStore) {
        System.out.println("\n-- Unassigned Request Is Admin-Only --");
        store.reset();
        corrStore.reset();
        attStore.reset();

        Attendance att = seedAttendance(attStore, "EMP005");
        seedCorrection(corrStore, att);

        List<ApprovalRequest> pending = store.getAll("Pending");
        if (!pending.isEmpty()) {
            long id = pending.get(0).getId();
            check("unassigned request has null approver", pending.get(0).getAssignedApproverNip() == null);

            Staff randomMgr = new Staff("EMP097", "Random Manager");
            randomMgr.setRole("Staff");
            randomMgr.setReportingManager(null);
            staffStore.add(randomMgr);

            try {
                store.approve(id, "EMP097", null);
                check("random manager cannot approve unassigned request", false);
            } catch (SecurityException e) {
                check("random manager cannot approve unassigned request", true);
            }

            store.approve(id, "EMP001", null);
            List<ApprovalRequest> approved = store.getAll("Approved");
            check("admin can approve unassigned request", approved.stream().anyMatch(r -> r.getId() == id));
        } else {
            check("pending request exists", false);
            check("pending request exists", false);
            check("pending request exists", false);
        }
    }

    static void testRejectUpdatesBothTables(ApprovalRequestStore store, AttendanceCorrectionStore corrStore, AttendanceStore attStore) {
        System.out.println("\n-- Reject Updates Both Tables --");
        store.reset();
        corrStore.reset();
        attStore.reset();

        Attendance att = seedAttendance(attStore, "EMP002");
        seedCorrection(corrStore, att);

        List<ApprovalRequest> pending = store.getAssignedTo("EMP001", "Pending");
        if (!pending.isEmpty()) {
            long id = pending.get(0).getId();
            long refId = pending.get(0).getReferenceId();
            store.reject(id, "EMP001", "Not valid");

            List<ApprovalRequest> rejected = store.getAll("Rejected");
            check("approval request status is Rejected", rejected.stream().anyMatch(r -> r.getId() == id));

            AttendanceCorrection c = corrStore.findById((int) refId);
            check("correction status is Rejected", c != null && "Rejected".equals(c.getStatus()));
        } else {
            check("pending request exists", false);
            check("pending request exists", false);
        }
    }

    static void testRejectDoesNotUpdateAttendance(ApprovalRequestStore store, AttendanceCorrectionStore corrStore, AttendanceStore attStore) {
        System.out.println("\n-- Reject Does Not Update Attendance --");
        store.reset();
        corrStore.reset();
        attStore.reset();

        Attendance att = seedAttendance(attStore, "EMP002");
        seedCorrection(corrStore, att);

        List<ApprovalRequest> pending = store.getAssignedTo("EMP001", "Pending");
        if (!pending.isEmpty()) {
            long id = pending.get(0).getId();
            store.reject(id, "EMP001", null);
            Attendance updated = attStore.findById(Integer.parseInt(att.getId()));
            check("attendance clock_in unchanged", updated != null && "09:30".equals(updated.getClockIn()));
        } else {
            check("pending request exists", false);
        }
    }

    static void testBackfillCreatesApprovalRows(ApprovalRequestStore store, AttendanceCorrectionStore corrStore, AttendanceStore attStore) {
        System.out.println("\n-- Backfill Creates Approval Rows --");
        store.reset();
        corrStore.reset();
        attStore.reset();

        Attendance att = seedAttendance(attStore, "EMP002");
        AttendanceCorrection c = new AttendanceCorrection();
        c.setAttendanceId(att.getId());
        c.setNip(att.getNip());
        c.setCurrentClockIn(att.getClockIn());
        c.setCurrentClockOut(att.getClockOut());
        c.setCurrentStatus(att.getStatus());
        c.setRequestedClockIn("08:30");
        c.setRequestedStatus("Present");
        c.setReason("Test backfill");

        java.sql.Connection conn = hris.store.DBConnection.getConnection();
        String sql = "INSERT INTO attendance_corrections (attendance_id, nip, current_clock_in, current_clock_out, current_status, requested_clock_in, requested_clock_out, requested_status, reason, status) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 'Pending')";
        try (java.sql.PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, Long.parseLong(c.getAttendanceId()));
            ps.setString(2, c.getNip());
            ps.setString(3, c.getCurrentClockIn());
            ps.setString(4, c.getCurrentClockOut());
            ps.setString(5, c.getCurrentStatus());
            ps.setString(6, c.getRequestedClockIn());
            ps.setString(7, c.getRequestedClockOut());
            ps.setString(8, c.getRequestedStatus());
            ps.setString(9, c.getReason());
            ps.executeUpdate();
        } catch (java.sql.SQLException e) {
            throw new RuntimeException("Failed to insert correction directly", e);
        }

        ApprovalRequestStore freshStore = new ApprovalRequestStore(attStore);
        List<ApprovalRequest> all = freshStore.getAll(null);
        check("backfill created approval row for direct insert", all.stream().anyMatch(r -> "Test backfill".equals(r.getReason())));
    }

    static void testBackfillIsIdempotent(ApprovalRequestStore store, AttendanceCorrectionStore corrStore, AttendanceStore attStore) {
        System.out.println("\n-- Backfill Is Idempotent --");
        store.reset();
        corrStore.reset();
        attStore.reset();

        Attendance att = seedAttendance(attStore, "EMP002");
        seedCorrection(corrStore, att);

        List<ApprovalRequest> before = store.getAll(null);
        int countBefore = before.size();

        ApprovalRequestStore freshStore = new ApprovalRequestStore(attStore);
        List<ApprovalRequest> after = freshStore.getAll(null);
        int countAfter = after.size();

        check("backfill did not duplicate rows", countAfter == countBefore);
    }
}

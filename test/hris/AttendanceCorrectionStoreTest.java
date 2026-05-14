package hris;

import hris.model.Attendance;
import hris.model.AttendanceCorrection;
import hris.store.AttendanceCorrectionStore;
import hris.store.AttendanceStore;

import java.util.List;

public class AttendanceCorrectionStoreTest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        System.out.println("=== AttendanceCorrectionStore Tests ===");
        AttendanceStore attStore = new AttendanceStore();
        attStore.reset();
        AttendanceCorrectionStore store = new AttendanceCorrectionStore();
        store.reset();

        testSubmit(store);
        testApprove(store);
        testReject(store);
        testGetByNip(store);
        testGetPending(store);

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

    static void testSubmit(AttendanceCorrectionStore store) {
        System.out.println("\n-- Submit Tests --");
        store.reset();

        AttendanceCorrection c = new AttendanceCorrection();
        c.setAttendanceId("1");
        c.setNip("EMP001");
        c.setCurrentClockIn("09:00");
        c.setCurrentClockOut("17:00");
        c.setCurrentStatus("Late");
        c.setRequestedClockIn("08:00");
        c.setRequestedStatus("Present");
        c.setReason("Forgot to clock in on time");

        store.submit(c);

        List<AttendanceCorrection> pending = store.getPending();
        check("submitted correction appears in pending", pending.size() >= 1);
    }

    static void testApprove(AttendanceCorrectionStore store) {
        System.out.println("\n-- Approve Tests --");
        store.reset();

        AttendanceStore attStore = new AttendanceStore();
        attStore.reset();

        Attendance a = new Attendance();
        a.setNip("EMP002");
        a.setAttendanceDate("2026-05-14");
        a.setClockIn("09:30");
        a.setClockOut("18:00");
        a.setStatus("Late");
        a.setWorkHours("8.5");
        attStore.add(a);

        List<Attendance> records = attStore.getByNip("EMP002");
        Attendance saved = records.get(0);
        String attId = saved.getId();

        AttendanceCorrection c = new AttendanceCorrection();
        c.setAttendanceId(attId);
        c.setNip("EMP002");
        c.setCurrentClockIn("09:30");
        c.setCurrentClockOut("18:00");
        c.setCurrentStatus("Late");
        c.setRequestedClockIn("08:30");
        c.setRequestedStatus("Present");
        c.setReason("Traffic delay");

        store.submit(c);

        List<AttendanceCorrection> pending = store.getPending();
        check("correction submitted for EMP002", pending.size() >= 1);

        if (!pending.isEmpty()) {
            int correctionId = Integer.parseInt(pending.get(0).getId());
            store.approve(correctionId, "EMP001");

            List<AttendanceCorrection> afterApprove = store.getPending();
            check("approved correction no longer in pending", afterApprove.size() < pending.size());

            Attendance updated = attStore.findById(Integer.parseInt(attId));
            check("attendance clock_in updated to 08:30", updated != null && "08:30".equals(updated.getClockIn()));
            check("attendance status updated to Present", updated != null && "Present".equals(updated.getStatus()));
        }
    }

    static void testReject(AttendanceCorrectionStore store) {
        System.out.println("\n-- Reject Tests --");
        store.reset();

        AttendanceCorrection c = new AttendanceCorrection();
        c.setAttendanceId("1");
        c.setNip("EMP003");
        c.setCurrentStatus("Absent");
        c.setRequestedStatus("Present");
        c.setReason("Was actually present");

        store.submit(c);

        List<AttendanceCorrection> pending = store.getPending();
        check("correction submitted for EMP003", pending.size() >= 1);

        if (!pending.isEmpty()) {
            int correctionId = Integer.parseInt(pending.get(0).getId());
            store.reject(correctionId, "EMP001");

            AttendanceCorrection rejected = store.findById(correctionId);
            check("rejected correction status is Rejected", rejected != null && "Rejected".equals(rejected.getStatus()));
            check("rejected correction has reviewed_by", rejected != null && "EMP001".equals(rejected.getReviewedBy()));
        }
    }

    static void testGetByNip(AttendanceCorrectionStore store) {
        System.out.println("\n-- GetByNip Tests --");
        store.reset();

        AttendanceCorrection c1 = new AttendanceCorrection();
        c1.setAttendanceId("1");
        c1.setNip("EMP004");
        c1.setCurrentStatus("Present");
        c1.setRequestedStatus("Present");
        c1.setReason("Test");
        store.submit(c1);

        AttendanceCorrection c2 = new AttendanceCorrection();
        c2.setAttendanceId("2");
        c2.setNip("EMP005");
        c2.setCurrentStatus("Present");
        c2.setRequestedStatus("Present");
        c2.setReason("Test");
        store.submit(c2);

        List<AttendanceCorrection> emp004Corrections = store.getByNip("EMP004");
        check("getByNip returns only EMP004 corrections", emp004Corrections.size() >= 1);
        check("EMP004 correction has correct NIP", "EMP004".equals(emp004Corrections.get(0).getNip()));
    }

    static void testGetPending(AttendanceCorrectionStore store) {
        System.out.println("\n-- GetPending Tests --");
        store.reset();

        AttendanceCorrection c = new AttendanceCorrection();
        c.setAttendanceId("1");
        c.setNip("EMP001");
        c.setCurrentStatus("Absent");
        c.setRequestedStatus("Present");
        c.setReason("Was present");
        store.submit(c);

        List<AttendanceCorrection> pending = store.getPending();
        check("pending list contains Pendings", pending.size() >= 1);

        int id = Integer.parseInt(pending.get(0).getId());
        store.approve(id, "EMP001");

        List<AttendanceCorrection> afterApprove = store.getPending();
        check("approved correction not in pending", afterApprove.size() < pending.size());
    }
}

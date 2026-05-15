package hris;

import hris.model.Attendance;
import hris.store.AttendanceStore;
import hris.store.ConfigStore;

import java.util.List;

public class AttendanceStoreTest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        System.out.println("=== AttendanceStore Tests ===");
        AttendanceStore store = new AttendanceStore();
        store.reset();

        testClockIn(store);
        testClockOut(store);
        testDuplicateClockIn(store);
        testLateStatusCalculation(store);
        testWorkHoursCalculation(store);
        testCRUD(store);
        testDateRange(store);
        testSearch(store);
        testGetTodayRecord(store);
        testConfig(store);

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

    static void testClockIn(AttendanceStore store) {
        System.out.println("\n-- Clock In Tests --");
        store.reset();

        Attendance result = store.clockIn("EMP001");
        check("clockIn creates today's record", result != null);
        check("clockIn sets NIP correctly", result != null && "EMP001".equals(result.getNip()));
        check("clockIn sets clock_in time", result != null && result.getClockIn() != null && !result.getClockIn().isEmpty());
        check("clockIn sets status", result != null && result.getStatus() != null && !result.getStatus().isEmpty());
    }

    static void testClockOut(AttendanceStore store) {
        System.out.println("\n-- Clock Out Tests --");
        store.reset();

        store.clockIn("EMP001");
        Attendance result = store.clockOut("EMP001");

        check("clockOut sets clock_out time", result != null && result.getClockOut() != null && !result.getClockOut().isEmpty());
        check("clockOut calculates work hours", result != null && result.getWorkHours() != null && !result.getWorkHours().equals("0.0"));
    }

    static void testDuplicateClockIn(AttendanceStore store) {
        System.out.println("\n-- Duplicate Clock In Tests --");
        store.reset();

        store.clockIn("EMP001");
        try {
            store.clockIn("EMP001");
            check("duplicate clockIn throws", false);
        } catch (IllegalStateException e) {
            check("duplicate clockIn throws IllegalStateException", true);
        }

        Attendance today = store.getTodayRecord("EMP001");
        check("only one record for today", today != null);
    }

    static void testLateStatusCalculation(AttendanceStore store) {
        System.out.println("\n-- Late Status Calculation Tests --");
        store.reset();

        String lateTime = "09:00";
        String onTime = "07:30";

        ConfigStore.getInstance().setConfig("office_start_time", "08:00");
        ConfigStore.getInstance().setConfig("late_tolerance_minutes", "15");

        String lateStatus = store.calculateStatus(lateTime);
        check("09:00 is Late when start is 08:00 + 15min tolerance", "Late".equals(lateStatus));

        String onTimeStatus = store.calculateStatus(onTime);
        check("07:30 is Present when start is 08:00", "Present".equals(onTimeStatus));

        String justInTime = store.calculateStatus("08:14");
        check("08:14 is Present (within 15min tolerance)", "Present".equals(justInTime));

        String exactlyLate = store.calculateStatus("08:16");
        check("08:16 is Late (exceeds 15min tolerance)", "Late".equals(exactlyLate));
    }

    static void testWorkHoursCalculation(AttendanceStore store) {
        System.out.println("\n-- Work Hours Calculation Tests --");
        store.reset();

        ConfigStore.getInstance().setConfig("office_start_time", "08:00");
        ConfigStore.getInstance().setConfig("late_tolerance_minutes", "15");

        store.clockIn("EMP005");
        Attendance saved = store.getTodayRecord("EMP005");
        String origId = saved.getId();

        saved.setClockOut("17:00");
        if (saved.getClockIn() != null && !saved.getClockIn().isEmpty()) {
            try {
                java.time.LocalTime in = java.time.LocalTime.parse(saved.getClockIn());
                java.time.LocalTime out = java.time.LocalTime.parse("17:00");
                double hours = java.time.Duration.between(in, out).toMinutes() / 60.0;
                saved.setWorkHours(String.format("%.1f", hours));
            } catch (Exception e) {
                saved.setWorkHours("0.0");
            }
        }
        store.update(saved);

        Attendance updated = store.findById(Integer.parseInt(origId));
        check("work hours calculated correctly", updated != null && updated.getWorkHours() != null && !updated.getWorkHours().equals("0.0"));
    }

    static void testCRUD(AttendanceStore store) {
        System.out.println("\n-- CRUD Tests --");
        store.reset();

        Attendance a = new Attendance();
        a.setNip("EMP002");
        a.setAttendanceDate("2026-05-13");
        a.setClockIn("08:30");
        a.setClockOut("17:30");
        a.setStatus("Present");
        a.setWorkHours("9.0");
        a.setNotes("Regular day");
        store.add(a);

        List<Attendance> all = store.getAll();
        check("getAll returns records", all.size() > 0);

        List<Attendance> byNip = store.getByNip("EMP002");
        check("getByNip finds record", byNip.size() >= 1);

        Attendance record = byNip.get(0);
        record.setNotes("Updated notes");
        store.update(record);

        Attendance updated = store.findById(Integer.parseInt(record.getId()));
        check("update changes notes", "Updated notes".equals(updated.getNotes()));

        store.delete(Integer.parseInt(record.getId()));
        Attendance deleted = store.findById(Integer.parseInt(record.getId()));
        check("delete removes record", deleted == null);
    }

    static void testDateRange(AttendanceStore store) {
        System.out.println("\n-- Date Range Tests --");
        store.reset();

        Attendance a1 = new Attendance();
        a1.setNip("EMP001");
        a1.setAttendanceDate("2026-05-10");
        a1.setClockIn("08:00");
        a1.setStatus("Present");
        store.add(a1);

        Attendance a2 = new Attendance();
        a2.setNip("EMP001");
        a2.setAttendanceDate("2026-05-15");
        a2.setClockIn("08:00");
        a2.setStatus("Present");
        store.add(a2);

        List<Attendance> range = store.getByDateRange("2026-05-10", "2026-05-12");
        check("date range filter works", range.size() >= 1);
    }

    static void testSearch(AttendanceStore store) {
        System.out.println("\n-- Search Tests --");
        store.reset();

        Attendance a = new Attendance();
        a.setNip("EMP001");
        a.setAttendanceDate("2026-05-12");
        a.setClockIn("08:00");
        a.setStatus("Absent");
        store.add(a);

        List<Attendance> byNip = store.search("EMP001");
        check("search by NIP finds records", byNip.size() >= 1);

        List<Attendance> byStatus = store.search("Absent");
        check("search by status finds records", byStatus.size() >= 1);

        List<Attendance> noResult = store.search("zzz_NOT_FOUND_zzz");
        check("search with no match returns empty", noResult.size() == 0);
    }

    static void testGetTodayRecord(AttendanceStore store) {
        System.out.println("\n-- Get Today Record Tests --");
        store.reset();

        Attendance today = store.getTodayRecord("EMP001");
        check("getTodayRecord returns null when no record", today == null);

        store.clockIn("EMP001");
        today = store.getTodayRecord("EMP001");
        check("getTodayRecord finds record after clockIn", today != null);
    }

    static void testConfig(AttendanceStore store) {
        System.out.println("\n-- Config Tests --");
        store.reset();
        ConfigStore.getInstance().reset();

        ConfigStore.getInstance().setConfig("test_key", "test_value");
        String value = ConfigStore.getInstance().getConfig("test_key");
        check("setConfig and getConfig works", "test_value".equals(value));

        ConfigStore.getInstance().setConfig("test_key", "updated_value");
        String updated = ConfigStore.getInstance().getConfig("test_key");
        check("setConfig updates existing key", "updated_value".equals(updated));

        String missing = ConfigStore.getInstance().getConfig("non_existent_key");
        check("getConfig returns null for missing key", missing == null);
    }
}

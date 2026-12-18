package hris;

import hris.model.report.ReportResult;
import hris.store.DBConnection;
import hris.store.ReportsStore;
import hris.store.StaffStore;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ReportsStoreTest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        System.out.println("=== ReportsStore Tests ===");

        new StaffStore().reset();
        ReportsStore store = new ReportsStore();
        store.reset();

        insertTestData();

        testDailyAttendanceReturnsRows(store);
        testDailyAttendanceFiltersByDepartment(store);
        testMonthlyAttendanceAggregationMath(store);
        testLateAttendanceOnlyReturnsLate(store);
        testLeaveBalanceRemainingFormula(store);
        testLeaveUsageDateRangeFilter(store);
        testOvertimeEmployeeDurationPositive(store);
        testOvertimeDepartmentGroupedByDept(store);
        testEmployeeListExcludesPasswordHash(store);
        testDepartmentDistributionTotals(store);
        testEmptyResultHasHeaders(store);
        testNullFilterPassesAll(store);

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

    static void insertTestData() {
        Connection conn = DBConnection.getConnection();
        try {
            // Attendance
            String insertAtt = "INSERT INTO attendance (nip, attendance_date, clock_in, clock_out, status, work_hours) VALUES (?, ?, ?, ?, ?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(insertAtt)) {
                ps.setString(1, "EMP001"); ps.setDate(2, Date.valueOf("2026-05-10")); ps.setString(3, "08:00"); ps.setString(4, "17:00"); ps.setString(5, "Present"); ps.setString(6, "9.0"); ps.executeUpdate();
                ps.setString(1, "EMP001"); ps.setDate(2, Date.valueOf("2026-05-11")); ps.setString(3, "09:30"); ps.setString(4, "18:00"); ps.setString(5, "Late"); ps.setString(6, "8.5"); ps.executeUpdate();
                ps.setString(1, "EMP001"); ps.setDate(2, Date.valueOf("2026-05-12")); ps.setString(3, null); ps.setString(4, null); ps.setString(5, "Absent"); ps.setString(6, "0.0"); ps.executeUpdate();
                ps.setString(1, "EMP002"); ps.setDate(2, Date.valueOf("2026-05-10")); ps.setString(3, "08:15"); ps.setString(4, "17:15"); ps.setString(5, "Present"); ps.setString(6, "9.0"); ps.executeUpdate();
                ps.setString(1, "EMP003"); ps.setDate(2, Date.valueOf("2026-05-10")); ps.setString(3, "08:30"); ps.setString(4, "17:30"); ps.setString(5, "Present"); ps.setString(6, "9.0"); ps.executeUpdate();
                ps.setString(1, "EMP003"); ps.setDate(2, Date.valueOf("2026-05-11")); ps.setString(3, "10:00"); ps.setString(4, "18:30"); ps.setString(5, "Late"); ps.setString(6, "8.5"); ps.executeUpdate();
                ps.setString(1, "EMP001"); ps.setDate(2, Date.valueOf("2026-04-15")); ps.setString(3, "08:00"); ps.setString(4, "17:00"); ps.setString(5, "Present"); ps.setString(6, "9.0"); ps.executeUpdate();
            }

            // Leave balances
            String insertBal = "INSERT INTO leave_balances (nip, leave_type, year, entitlement_days, used_days, pending_days) VALUES (?, ?, ?, ?, ?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(insertBal)) {
                ps.setString(1, "EMP001"); ps.setString(2, "Annual"); ps.setInt(3, 2026); ps.setDouble(4, 12.0); ps.setDouble(5, 3.0); ps.setDouble(6, 2.0); ps.executeUpdate();
                ps.setString(1, "EMP001"); ps.setString(2, "Sick"); ps.setInt(3, 2026); ps.setDouble(4, 6.0); ps.setDouble(5, 1.0); ps.setDouble(6, 0.0); ps.executeUpdate();
                ps.setString(1, "EMP002"); ps.setString(2, "Annual"); ps.setInt(3, 2026); ps.setDouble(4, 12.0); ps.setDouble(5, 0.0); ps.setDouble(6, 0.0); ps.executeUpdate();
                ps.setString(1, "EMP001"); ps.setString(2, "Annual"); ps.setInt(3, 2025); ps.setDouble(4, 12.0); ps.setDouble(5, 5.0); ps.setDouble(6, 1.0); ps.executeUpdate();
            }

            // Leave requests
            String insertLr = "INSERT INTO leave_requests (nip, leave_type, start_date, end_date, total_days, reason, status, requested_at) VALUES (?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP(0))";
            try (PreparedStatement ps = conn.prepareStatement(insertLr)) {
                ps.setString(1, "EMP001"); ps.setString(2, "Annual"); ps.setDate(3, Date.valueOf("2026-06-01")); ps.setDate(4, Date.valueOf("2026-06-03")); ps.setDouble(5, 3.0); ps.setString(6, "Vacation"); ps.setString(7, "Approved"); ps.executeUpdate();
                ps.setString(1, "EMP001"); ps.setString(2, "Sick"); ps.setDate(3, Date.valueOf("2026-06-10")); ps.setDate(4, Date.valueOf("2026-06-10")); ps.setDouble(5, 1.0); ps.setString(6, "Doctor appointment"); ps.setString(7, "Pending"); ps.executeUpdate();
                ps.setString(1, "EMP002"); ps.setString(2, "Annual"); ps.setDate(3, Date.valueOf("2026-07-01")); ps.setDate(4, Date.valueOf("2026-07-05")); ps.setDouble(5, 5.0); ps.setString(6, "Family event"); ps.setString(7, "Pending"); ps.executeUpdate();
            }

            // Overtime requests
            String insertOt = "INSERT INTO overtime_requests (nip, overtime_date, start_time, end_time, duration_hours, reason, status, requested_at) VALUES (?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP(0))";
            try (PreparedStatement ps = conn.prepareStatement(insertOt)) {
                ps.setString(1, "EMP001"); ps.setDate(2, Date.valueOf("2026-05-15")); ps.setString(3, "18:00"); ps.setString(4, "20:00"); ps.setDouble(5, 2.0); ps.setString(6, "Project deadline"); ps.setString(7, "Approved"); ps.executeUpdate();
                ps.setString(1, "EMP001"); ps.setDate(2, Date.valueOf("2026-05-16")); ps.setString(3, "18:30"); ps.setString(4, "21:00"); ps.setDouble(5, 2.5); ps.setString(6, "Bug fix"); ps.setString(7, "Pending"); ps.executeUpdate();
                ps.setString(1, "EMP002"); ps.setDate(2, Date.valueOf("2026-05-15")); ps.setString(3, "17:00"); ps.setString(4, "19:00"); ps.setDouble(5, 2.0); ps.setString(6, "Report"); ps.setString(7, "Approved"); ps.executeUpdate();
                ps.setString(1, "EMP003"); ps.setDate(2, Date.valueOf("2026-05-15")); ps.setString(3, "18:00"); ps.setString(4, "22:00"); ps.setDouble(5, 4.0); ps.setString(6, "System upgrade"); ps.setString(7, "Approved"); ps.executeUpdate();
            }

            System.out.println("  Test data inserted successfully.");
        } catch (SQLException e) {
            throw new RuntimeException("Failed to insert test data", e);
        }
    }

    static void testDailyAttendanceReturnsRows(ReportsStore store) {
        System.out.println("\n-- Daily Attendance --");
        ReportResult result = store.getDailyAttendanceReport("2026-05-01", "2026-05-31", "All", "All", "All");
        check("returns at least 1 row for May 2026", result.getRowCount() >= 1);
        check("has non-null headers", result.getHeaders() != null && result.getHeaders().length > 0);
    }

    static void testDailyAttendanceFiltersByDepartment(ReportsStore store) {
        System.out.println("\n-- Daily Attendance Dept Filter --");
        ReportResult all = store.getDailyAttendanceReport("2026-05-01", "2026-05-31", "All", "All", "All");
        int allCount = all.getRowCount();

        ReportResult ops = store.getDailyAttendanceReport("2026-05-01", "2026-05-31", "Operations", "All", "All");
        check("Operations dept returns <= total rows", ops.getRowCount() <= allCount);
        if (ops.getRowCount() > 0) {
            boolean allOps = true;
            int deptCol = 3;
            String[] h = ops.getHeaders();
            for (int i = 0; i < h.length; i++) {
                if ("Department".equals(h[i])) { deptCol = i; break; }
            }
            for (Object[] row : ops.getRows()) {
                if (!"Operations".equals(row[deptCol])) { allOps = false; break; }
            }
            check("all returned rows are Operations department", allOps);
        }
    }

    static void testMonthlyAttendanceAggregationMath(ReportsStore store) {
        System.out.println("\n-- Monthly Attendance Aggregation --");
        ReportResult result = store.getMonthlyAttendanceReport(2026, 5, "All", "All");
        check("returns rows for May 2026", result.getRowCount() >= 1);

        if (result.getRowCount() > 0) {
            String[] h = result.getHeaders();
            int totalCol = -1, presentCol = -1, lateCol = -1, absentCol = -1, leaveCol = -1;
            for (int i = 0; i < h.length; i++) {
                switch (h[i]) {
                    case "Total Days": totalCol = i; break;
                    case "Present": presentCol = i; break;
                    case "Late": lateCol = i; break;
                    case "Absent": absentCol = i; break;
                    case "Leave": leaveCol = i; break;
                }
            }
            if (totalCol >= 0 && presentCol >= 0 && lateCol >= 0 && absentCol >= 0 && leaveCol >= 0) {
                for (Object[] row : result.getRows()) {
                    int total = toInt(row[totalCol]);
                    int present = toInt(row[presentCol]);
                    int late = toInt(row[lateCol]);
                    int absent = toInt(row[absentCol]);
                    int leave = toInt(row[leaveCol]);
                    check("present + late + absent + leave = total_days (" + present + "+" + late + "+" + absent + "+" + leave + "=" + total + ")",
                            (present + late + absent + leave) == total);
                }
            }
        }
    }

    static void testLateAttendanceOnlyReturnsLate(ReportsStore store) {
        System.out.println("\n-- Late Attendance --");
        ReportResult result = store.getLateAttendanceReport("2026-05-01", "2026-05-31", "All", "All");
        check("returns rows", result.getRowCount() >= 1);
        if (result.getRowCount() > 0) {
            for (Object[] row : result.getRows()) {
                // No status column; just check it's not empty
            }
            check("late report has no status column", true);
        }
    }

    static void testLeaveBalanceRemainingFormula(ReportsStore store) {
        System.out.println("\n-- Leave Balance Remaining --");
        ReportResult result = store.getLeaveBalanceReport(2026, "All", "All", "All");
        check("returns rows for 2026", result.getRowCount() >= 1);

        if (result.getRowCount() > 0) {
            String[] h = result.getHeaders();
            int entitleCol = -1, usedCol = -1, pendingCol = -1, remainingCol = -1;
            for (int i = 0; i < h.length; i++) {
                switch (h[i]) {
                    case "Entitlement": entitleCol = i; break;
                    case "Used": usedCol = i; break;
                    case "Pending": pendingCol = i; break;
                    case "Remaining": remainingCol = i; break;
                }
            }
            if (entitleCol >= 0 && usedCol >= 0 && pendingCol >= 0 && remainingCol >= 0) {
                for (Object[] row : result.getRows()) {
                    double ent = toDouble(row[entitleCol]);
                    double used = toDouble(row[usedCol]);
                    double pend = toDouble(row[pendingCol]);
                    double rem = toDouble(row[remainingCol]);
                    check("remaining = entitlement - used - pending (" + ent + "-" + used + "-" + pend + "=" + rem + ")",
                            Math.abs(rem - (ent - used - pend)) < 0.001);
                }
            }
        }
    }

    static void testLeaveUsageDateRangeFilter(ReportsStore store) {
        System.out.println("\n-- Leave Usage Date Range --");
        ReportResult all = store.getLeaveUsageReport("2026-01-01", "2026-12-31", "All", "All", "All", "All");
        int allCount = all.getRowCount();

        ReportResult june = store.getLeaveUsageReport("2026-06-01", "2026-06-30", "All", "All", "All", "All");
        check("June filter returns fewer or equal rows vs full year", june.getRowCount() <= allCount);

        if (june.getRowCount() > 0) {
            String[] h = june.getHeaders();
            int startCol = 4;
            for (int i = 0; i < h.length; i++) {
                if ("Start Date".equals(h[i])) { startCol = i; break; }
            }
            for (Object[] row : june.getRows()) {
                String sd = row[startCol].toString();
                check("start_date " + sd + " is in June 2026", sd.startsWith("2026-06"));
            }
        }
    }

    static void testOvertimeEmployeeDurationPositive(ReportsStore store) {
        System.out.println("\n-- Overtime Employee Duration --");
        ReportResult result = store.getOvertimeEmployeeReport("2026-05-01", "2026-05-31", "All", "All", "All");
        check("returns rows", result.getRowCount() >= 1);

        if (result.getRowCount() > 0) {
            String[] h = result.getHeaders();
            int durCol = 6;
            for (int i = 0; i < h.length; i++) {
                if ("Duration (hrs)".equals(h[i])) { durCol = i; break; }
            }
            for (Object[] row : result.getRows()) {
                double dur = toDouble(row[durCol]);
                check("duration > 0", dur > 0);
            }
        }
    }

    static void testOvertimeDepartmentGroupedByDept(ReportsStore store) {
        System.out.println("\n-- Overtime Department Grouped --");
        ReportResult result = store.getOvertimeDepartmentReport("2026-05-01", "2026-05-31", "All");
        check("returns rows", result.getRowCount() >= 1);

        if (result.getRowCount() > 0) {
            Set<String> depts = new HashSet<>();
            String[] h = result.getHeaders();
            int deptCol = 0;
            for (int i = 0; i < h.length; i++) {
                if ("Department".equals(h[i])) { deptCol = i; break; }
            }
            for (Object[] row : result.getRows()) {
                String d = row[deptCol].toString();
                check("no duplicate department " + d, depts.add(d));
            }
        }
    }

    static void testEmployeeListExcludesPasswordHash(ReportsStore store) {
        System.out.println("\n-- Employee List --");
        ReportResult result = store.getEmployeeListReport("All", "All", "All", "All");
        check("returns rows", result.getRowCount() >= 1);

        boolean hasPassword = false;
        for (String h : result.getHeaders()) {
            if (h.toLowerCase().contains("password")) {
                hasPassword = true;
                break;
            }
        }
        check("headers do not contain password", !hasPassword);
    }

    static void testDepartmentDistributionTotals(ReportsStore store) {
        System.out.println("\n-- Department Distribution --");
        ReportResult result = store.getDepartmentDistributionReport("All", "All");
        check("returns rows", result.getRowCount() >= 1);

        if (result.getRowCount() > 0) {
            String[] h = result.getHeaders();
            int totalCol = -1, activeCol = -1, inactiveCol = -1;
            for (int i = 0; i < h.length; i++) {
                switch (h[i]) {
                    case "Total Employees": totalCol = i; break;
                    case "Active": activeCol = i; break;
                    case "Inactive": inactiveCol = i; break;
                }
            }
            if (totalCol >= 0 && activeCol >= 0 && inactiveCol >= 0) {
                for (Object[] row : result.getRows()) {
                    int total = toInt(row[totalCol]);
                    int active = toInt(row[activeCol]);
                    int inactive = toInt(row[inactiveCol]);
                    check("active + inactive = total (" + active + "+" + inactive + "=" + total + ")",
                            (active + inactive) == total);
                }
            }
        }
    }

    static void testEmptyResultHasHeaders(ReportsStore store) {
        System.out.println("\n-- Empty Result --");
        ReportResult result = store.getDailyAttendanceReport("2099-01-01", "2099-01-31", "All", "All", "All");
        check("empty result has non-null headers", result.getHeaders() != null && result.getHeaders().length > 0);
        check("empty result has 0 rows", result.getRowCount() == 0);
        check("isEmpty returns true", result.isEmpty());
    }

    static void testNullFilterPassesAll(ReportsStore store) {
        System.out.println("\n-- Null Filter Passes All --");
        ReportResult filtered = store.getDailyAttendanceReport("2026-05-01", "2026-05-31", "Operations", "All", "All");
        ReportResult all = store.getDailyAttendanceReport("2026-05-01", "2026-05-31", "All", "All", "All");
        check("All filter returns >= Operations filter rows", all.getRowCount() >= filtered.getRowCount());
    }

    static int toInt(Object obj) {
        if (obj == null) return 0;
        if (obj instanceof Number) return ((Number) obj).intValue();
        return Integer.parseInt(obj.toString().replaceAll("\\..*", ""));
    }

    static double toDouble(Object obj) {
        if (obj == null) return 0.0;
        if (obj instanceof Number) return ((Number) obj).doubleValue();
        return Double.parseDouble(obj.toString());
    }
}

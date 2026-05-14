package hris;

import hris.model.Attendance;
import hris.model.LeaveBalance;
import hris.model.LeaveRequest;
import hris.model.OvertimeRequest;
import hris.model.Staff;
import hris.store.ApprovalRequestStore;
import hris.store.AttendanceCorrectionStore;
import hris.store.AttendanceStore;
import hris.store.LeaveStore;
import hris.store.OvertimeStore;
import hris.store.StaffStore;
import hris.ui.DashboardPanel;

import javax.swing.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class DashboardPanelTest {
    private static int passed = 0;
    private static int failed = 0;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    public static void main(String[] args) {
        StaffStore staffStore = new StaffStore();
        staffStore.reset();

        AttendanceStore attendanceStore = new AttendanceStore();
        attendanceStore.reset();

        LeaveStore leaveStore = new LeaveStore();
        leaveStore.reset();

        OvertimeStore overtimeStore = new OvertimeStore();
        overtimeStore.reset();

        ApprovalRequestStore approvalRequestStore = new ApprovalRequestStore(attendanceStore, leaveStore, overtimeStore);
        approvalRequestStore.reset();

        testStoreMetrics(staffStore, attendanceStore, leaveStore, overtimeStore, approvalRequestStore);
        testAdminPanel(staffStore, attendanceStore, leaveStore, overtimeStore, approvalRequestStore);
        testStaffPanel(staffStore, attendanceStore, leaveStore, overtimeStore, approvalRequestStore);

        System.out.println("\n=== DashboardPanelTest Results ===");
        System.out.println("Passed: " + passed);
        System.out.println("Failed: " + failed);

        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void check(String testName, boolean condition) {
        if (condition) {
            System.out.println("PASS: " + testName);
            passed++;
        } else {
            System.out.println("FAIL: " + testName);
            failed++;
        }
    }

    private static void testStoreMetrics(
            StaffStore staffStore, AttendanceStore attendanceStore,
            LeaveStore leaveStore, OvertimeStore overtimeStore,
            ApprovalRequestStore approvalRequestStore) {

        // Setup: seed has 5 staff
        check("countAll returns 5", staffStore.countAll() == 5);
        check("countActive returns 5", staffStore.countActive() == 5);

        // Clock in 2 users
        Staff emp1 = staffStore.findByNip("EMP001");
        Staff emp3 = staffStore.findByNip("EMP003");
        check("EMP001 exists", emp1 != null);
        check("EMP003 exists", emp3 != null);

        attendanceStore.clockIn("EMP001");
        attendanceStore.clockIn("EMP003");

        int presentCount = attendanceStore.countTodayByStatus("Present");
        int lateCount = attendanceStore.countTodayByStatus("Late");
        check("2 users clocked in today (Present+Late)", presentCount + lateCount == 2);
        check("getRecentToday not empty", !attendanceStore.getRecentToday(10).isEmpty());

        // Submit 1 leave request from EMP002
        LocalDate today = LocalDate.now();
        LeaveRequest leave = new LeaveRequest();
        leave.setNip("EMP002");
        leave.setLeaveType("Annual");
        leave.setStartDate(today.format(DATE_FMT));
        leave.setEndDate(today.plusDays(2).format(DATE_FMT));
        leave.setReason("Test annual leave");
        leaveStore.submit(leave);

        check("leave countPending == 1", leaveStore.countPending() == 1);
        check("leave countPendingForNip('EMP002') == 1", leaveStore.countPendingForNip("EMP002") == 1);

        // Submit 1 overtime request from EMP004
        OvertimeRequest overtime = new OvertimeRequest();
        overtime.setNip("EMP004");
        overtime.setOvertimeDate(today.format(DATE_FMT));
        overtime.setStartTime("17:00");
        overtime.setEndTime("19:00");
        overtime.setReason("Test overtime");
        overtimeStore.submit(overtime);

        check("overtime countPending == 1", overtimeStore.countPending() == 1);
        check("overtime countPendingForNip('EMP004') == 1", overtimeStore.countPendingForNip("EMP004") == 1);

        // Admin sees all pending approvals
        Staff admin = staffStore.findByNip("EMP001");
        check("Admin view: countPendingForUser == 2", approvalRequestStore.countPendingForUser(admin) == 2);
    }

    private static void testAdminPanel(
            StaffStore staffStore, AttendanceStore attendanceStore,
            LeaveStore leaveStore, OvertimeStore overtimeStore,
            ApprovalRequestStore approvalRequestStore) {

        Staff admin = staffStore.findByNip("EMP001");

        // Must create UI on EDT
        SwingUtilities.invokeLater(() -> {
            try {
                DashboardPanel panel = new DashboardPanel(
                    staffStore, attendanceStore, leaveStore, overtimeStore,
                    approvalRequestStore, admin);
                panel.refreshDashboard();
                check("Admin panel no exception on refresh", true);
            } catch (Exception e) {
                check("Admin panel no exception on refresh: " + e.getMessage(), false);
                e.printStackTrace();
            }
        });

        // Wait for EDT
        try {
            Thread.sleep(500);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static void testStaffPanel(
            StaffStore staffStore, AttendanceStore attendanceStore,
            LeaveStore leaveStore, OvertimeStore overtimeStore,
            ApprovalRequestStore approvalRequestStore) {

        Staff emp3 = staffStore.findByNip("EMP003");
        check("EMP003 role is Staff", "Staff".equals(emp3.getRole()));

        SwingUtilities.invokeLater(() -> {
            try {
                DashboardPanel panel = new DashboardPanel(
                    staffStore, attendanceStore, leaveStore, overtimeStore,
                    approvalRequestStore, emp3);
                panel.refreshDashboard();
                check("Staff panel no exception on refresh", true);
            } catch (Exception e) {
                check("Staff panel no exception on refresh: " + e.getMessage(), false);
                e.printStackTrace();
            }
        });

        try {
            Thread.sleep(500);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        // Verify staff store methods
        int year = LocalDate.now().getYear();
        hris.model.LeaveBalance balance = leaveStore.getOrCreateBalance("EMP003", "Annual", year);
        check("EMP003 has Annual leave balance with entitlement 12", balance != null && balance.getEntitlementDays() == 12.0);
        check("EMP003 countPendingForNip == 0", leaveStore.countPendingForNip("EMP003") == 0);
    }
}

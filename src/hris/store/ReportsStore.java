package hris.store;

import hris.model.report.ReportResult;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ReportsStore {

    public ReportsStore() {
    }

    public ReportResult getDailyAttendanceReport(String start, String end,
                                                  String dept, String nip, String status) {
        String sql =
            "SELECT a.attendance_date, a.nip, s.full_name, s.department, " +
            "       a.clock_in, a.clock_out, a.status, a.work_hours, a.notes " +
            "FROM attendance a " +
            "LEFT JOIN staff s ON a.nip = s.nip " +
            "WHERE a.attendance_date BETWEEN ? AND ? " +
            "  AND (CAST(? AS VARCHAR) IS NULL OR s.department = ?) " +
            "  AND (CAST(? AS VARCHAR) IS NULL OR a.nip = ?) " +
            "  AND (CAST(? AS VARCHAR) IS NULL OR a.status = ?) " +
            "ORDER BY a.attendance_date DESC, s.full_name";
        String[] headers = {"Date", "NIP", "Name", "Department", "Clock In", "Clock Out", "Status", "Work Hours", "Notes"};
        return executeQuery(sql, headers, stmt -> {
            stmt.setDate(1, DBConnection.toSqlDate(start));
            stmt.setDate(2, DBConnection.toSqlDate(end));
            setFilterParam(stmt, 3, dept);
            setFilterParam(stmt, 5, nip);
            setFilterParam(stmt, 7, status);
        });
    }

    public ReportResult getMonthlyAttendanceReport(int year, int month,
                                                    String dept, String nip) {
        String sql =
            "SELECT a.nip, s.full_name, s.department, " +
            "       COUNT(*) AS total_days, " +
            "       SUM(CASE WHEN a.status = 'Present' THEN 1 ELSE 0 END) AS present_days, " +
            "       SUM(CASE WHEN a.status = 'Late'    THEN 1 ELSE 0 END) AS late_days, " +
            "       SUM(CASE WHEN a.status = 'Absent'  THEN 1 ELSE 0 END) AS absent_days, " +
            "       SUM(CASE WHEN a.status = 'Leave'   THEN 1 ELSE 0 END) AS leave_days, " +
            "       COALESCE(SUM(CASE WHEN a.work_hours ~ '^[0-9]+(\\.[0-9]+)?$' THEN CAST(a.work_hours AS DECIMAL(5,2)) ELSE 0 END), 0) AS total_hours " +
            "FROM attendance a " +
            "LEFT JOIN staff s ON a.nip = s.nip " +
            "WHERE EXTRACT(YEAR FROM a.attendance_date) = ? AND EXTRACT(MONTH FROM a.attendance_date) = ? " +
            "  AND (CAST(? AS VARCHAR) IS NULL OR s.department = ?) " +
            "  AND (CAST(? AS VARCHAR) IS NULL OR a.nip = ?) " +
            "GROUP BY a.nip, s.full_name, s.department " +
            "ORDER BY s.full_name";
        String[] headers = {"NIP", "Name", "Department", "Total Days", "Present", "Late", "Absent", "Leave", "Total Hours"};
        return executeQuery(sql, headers, stmt -> {
            stmt.setInt(1, year);
            stmt.setInt(2, month);
            setFilterParam(stmt, 3, dept);
            setFilterParam(stmt, 5, nip);
        });
    }

    public ReportResult getLateAttendanceReport(String start, String end,
                                                 String dept, String nip) {
        String sql =
            "SELECT a.attendance_date, a.nip, s.full_name, s.department, " +
            "       a.clock_in, a.clock_out, a.work_hours, a.notes " +
            "FROM attendance a " +
            "LEFT JOIN staff s ON a.nip = s.nip " +
            "WHERE a.attendance_date BETWEEN ? AND ? " +
            "  AND a.status = 'Late' " +
            "  AND (CAST(? AS VARCHAR) IS NULL OR s.department = ?) " +
            "  AND (CAST(? AS VARCHAR) IS NULL OR a.nip = ?) " +
            "ORDER BY a.attendance_date DESC, s.full_name";
        String[] headers = {"Date", "NIP", "Name", "Department", "Clock In", "Clock Out", "Work Hours", "Notes"};
        return executeQuery(sql, headers, stmt -> {
            stmt.setDate(1, DBConnection.toSqlDate(start));
            stmt.setDate(2, DBConnection.toSqlDate(end));
            setFilterParam(stmt, 3, dept);
            setFilterParam(stmt, 5, nip);
        });
    }

    public ReportResult getLeaveBalanceReport(int year,
                                               String dept, String nip, String leaveType) {
        String sql =
            "SELECT s.nip, s.full_name, s.department, lb.leave_type, lb.year, " +
            "       lb.entitlement_days, lb.used_days, lb.pending_days, " +
            "       (lb.entitlement_days - lb.used_days - lb.pending_days) AS remaining_days " +
            "FROM leave_balances lb " +
            "LEFT JOIN staff s ON lb.nip = s.nip " +
            "WHERE lb.year = ? " +
            "  AND (CAST(? AS VARCHAR) IS NULL OR s.department = ?) " +
            "  AND (CAST(? AS VARCHAR) IS NULL OR lb.nip = ?) " +
            "  AND (CAST(? AS VARCHAR) IS NULL OR lb.leave_type = ?) " +
            "ORDER BY s.full_name, lb.leave_type";
        String[] headers = {"NIP", "Name", "Department", "Leave Type", "Year", "Entitlement", "Used", "Pending", "Remaining"};
        return executeQuery(sql, headers, stmt -> {
            stmt.setInt(1, year);
            setFilterParam(stmt, 2, dept);
            setFilterParam(stmt, 4, nip);
            setFilterParam(stmt, 6, leaveType);
        });
    }

    public ReportResult getLeaveUsageReport(String start, String end,
                                             String dept, String nip,
                                             String status, String leaveType) {
        String sql =
            "SELECT lr.nip, s.full_name, s.department, lr.leave_type, " +
            "       lr.start_date, lr.end_date, lr.total_days, lr.reason, " +
            "       lr.status, lr.requested_at, lr.reviewed_at, lr.reviewer_notes " +
            "FROM leave_requests lr " +
            "LEFT JOIN staff s ON lr.nip = s.nip " +
            "WHERE lr.start_date BETWEEN ? AND ? " +
            "  AND (CAST(? AS VARCHAR) IS NULL OR s.department = ?) " +
            "  AND (CAST(? AS VARCHAR) IS NULL OR lr.nip = ?) " +
            "  AND (CAST(? AS VARCHAR) IS NULL OR lr.status = ?) " +
            "  AND (CAST(? AS VARCHAR) IS NULL OR lr.leave_type = ?) " +
            "ORDER BY lr.requested_at DESC";
        String[] headers = {"NIP", "Name", "Department", "Leave Type", "Start Date", "End Date", "Total Days", "Reason", "Status", "Requested At", "Reviewed At", "Reviewer Notes"};
        return executeQuery(sql, headers, stmt -> {
            stmt.setDate(1, DBConnection.toSqlDate(start));
            stmt.setDate(2, DBConnection.toSqlDate(end));
            setFilterParam(stmt, 3, dept);
            setFilterParam(stmt, 5, nip);
            setFilterParam(stmt, 7, status);
            setFilterParam(stmt, 9, leaveType);
        });
    }

    public ReportResult getOvertimeEmployeeReport(String start, String end,
                                                   String dept, String nip, String status) {
        String sql =
            "SELECT o.nip, s.full_name, s.department, o.overtime_date, " +
            "       o.start_time, o.end_time, o.duration_hours, o.reason, " +
            "       o.status, o.requested_at, o.reviewed_at " +
            "FROM overtime_requests o " +
            "LEFT JOIN staff s ON o.nip = s.nip " +
            "WHERE o.overtime_date BETWEEN ? AND ? " +
            "  AND (CAST(? AS VARCHAR) IS NULL OR s.department = ?) " +
            "  AND (CAST(? AS VARCHAR) IS NULL OR o.nip = ?) " +
            "  AND (CAST(? AS VARCHAR) IS NULL OR o.status = ?) " +
            "ORDER BY o.overtime_date DESC";
        String[] headers = {"NIP", "Name", "Department", "Overtime Date", "Start Time", "End Time", "Duration (hrs)", "Reason", "Status", "Requested At", "Reviewed At"};
        return executeQuery(sql, headers, stmt -> {
            stmt.setDate(1, DBConnection.toSqlDate(start));
            stmt.setDate(2, DBConnection.toSqlDate(end));
            setFilterParam(stmt, 3, dept);
            setFilterParam(stmt, 5, nip);
            setFilterParam(stmt, 7, status);
        });
    }

    public ReportResult getOvertimeDepartmentReport(String start, String end,
                                                     String dept) {
        String sql =
            "SELECT s.department, " +
            "       COUNT(*) AS total_requests, " +
            "       COALESCE(SUM(o.duration_hours), 0) AS total_hours, " +
            "       SUM(CASE WHEN o.status = 'Approved'  THEN 1 ELSE 0 END) AS approved_count, " +
            "       SUM(CASE WHEN o.status = 'Rejected'  THEN 1 ELSE 0 END) AS rejected_count, " +
            "       SUM(CASE WHEN o.status = 'Pending'   THEN 1 ELSE 0 END) AS pending_count, " +
            "       SUM(CASE WHEN o.status = 'Cancelled' THEN 1 ELSE 0 END) AS cancelled_count " +
            "FROM overtime_requests o " +
            "LEFT JOIN staff s ON o.nip = s.nip " +
            "WHERE o.overtime_date BETWEEN ? AND ? " +
            "  AND (CAST(? AS VARCHAR) IS NULL OR s.department = ?) " +
            "GROUP BY s.department " +
            "ORDER BY total_hours DESC";
        String[] headers = {"Department", "Total Requests", "Total Hours", "Approved", "Rejected", "Pending", "Cancelled"};
        return executeQuery(sql, headers, stmt -> {
            stmt.setDate(1, DBConnection.toSqlDate(start));
            stmt.setDate(2, DBConnection.toSqlDate(end));
            setFilterParam(stmt, 3, dept);
        });
    }

    public ReportResult getEmployeeListReport(String dept, String nip,
                                               String status, String role) {
        String sql =
            "SELECT nip, full_name, position, department, email, phone, " +
            "       hire_date, address, status, gender, birth_date, " +
            "       salary, employment_type, reporting_manager, role " +
            "FROM staff " +
            "WHERE (CAST(? AS VARCHAR) IS NULL OR department = ?) " +
            "  AND (CAST(? AS VARCHAR) IS NULL OR nip = ?) " +
            "  AND (CAST(? AS VARCHAR) IS NULL OR status = ?) " +
            "  AND (CAST(? AS VARCHAR) IS NULL OR role = ?) " +
            "ORDER BY full_name";
        String[] headers = {"NIP", "Full Name", "Position", "Department", "Email", "Phone", "Hire Date", "Address", "Status", "Gender", "Birth Date", "Salary", "Employment Type", "Reporting Manager", "Role"};
        return executeQuery(sql, headers, stmt -> {
            setFilterParam(stmt, 1, dept);
            setFilterParam(stmt, 3, nip);
            setFilterParam(stmt, 5, status);
            setFilterParam(stmt, 7, role);
        });
    }

    public ReportResult getDepartmentDistributionReport(String dept, String status) {
        String sql =
            "SELECT department, " +
            "       COUNT(*) AS total_employees, " +
            "       SUM(CASE WHEN status = 'Active'   THEN 1 ELSE 0 END) AS active_count, " +
            "       SUM(CASE WHEN status = 'Inactive' THEN 1 ELSE 0 END) AS inactive_count, " +
            "       SUM(CASE WHEN gender = 'Male'     THEN 1 ELSE 0 END) AS male_count, " +
            "       SUM(CASE WHEN gender = 'Female'   THEN 1 ELSE 0 END) AS female_count " +
            "FROM staff " +
            "WHERE (CAST(? AS VARCHAR) IS NULL OR department = ?) " +
            "  AND (CAST(? AS VARCHAR) IS NULL OR status = ?) " +
            "GROUP BY department " +
            "ORDER BY total_employees DESC";
        String[] headers = {"Department", "Total Employees", "Active", "Inactive", "Male", "Female"};
        return executeQuery(sql, headers, stmt -> {
            setFilterParam(stmt, 1, dept);
            setFilterParam(stmt, 3, status);
        });
    }

    public void reset() {
        DBConnection.assertSafeForReset();
        Connection conn = DBConnection.getConnection();
        String[] tables = {"approval_requests", "attendance_corrections", "leave_balances",
                           "leave_requests", "overtime_requests", "attendance"};
        for (String table : tables) {
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM " + table)) {
                ps.executeUpdate();
            } catch (SQLException e) {
                throw new RuntimeException("Failed to reset table: " + table, e);
            }
        }
    }

    private void setFilterParam(PreparedStatement stmt, int idx, String value) throws SQLException {
        if (value == null || "All".equals(value)) {
            stmt.setNull(idx, java.sql.Types.VARCHAR);
            stmt.setNull(idx + 1, java.sql.Types.VARCHAR);
        } else {
            stmt.setString(idx, value);
            stmt.setString(idx + 1, value);
        }
    }

    @FunctionalInterface
    private interface ParamBinder {
        void bind(PreparedStatement stmt) throws SQLException;
    }

    private ReportResult executeQuery(String sql, String[] headers, ParamBinder binder) {
        List<Object[]> rows = new ArrayList<>();
        Connection conn = DBConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            binder.bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                int colCount = rs.getMetaData().getColumnCount();
                while (rs.next()) {
                    Object[] row = new Object[colCount];
                    for (int i = 0; i < colCount; i++) {
                        row[i] = rs.getObject(i + 1);
                    }
                    rows.add(row);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to execute report query", e);
        }
        return new ReportResult(headers, rows);
    }
}

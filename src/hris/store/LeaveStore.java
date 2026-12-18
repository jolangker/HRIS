package hris.store;

import hris.model.LeaveBalance;
import hris.model.LeaveRequest;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

public class LeaveStore {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public LeaveStore() {
    }

    public void submit(LeaveRequest request) {
        Connection conn = DBConnection.getConnection();
        try {
            conn.setAutoCommit(false);

            // Validate requester NIP exists
            if (request.getNip() == null || request.getNip().trim().isEmpty()) {
                throw new IllegalArgumentException("NIP is required");
            }
            StaffStore staffStore = new StaffStore();
            if (staffStore.findByNip(request.getNip()) == null) {
                throw new IllegalArgumentException("Requester not found");
            }

            // Validate leave type
            if (request.getLeaveType() == null || request.getLeaveType().trim().isEmpty()) {
                throw new IllegalArgumentException("Leave type is required");
            }

            // Validate dates
            if (request.getStartDate() == null || request.getStartDate().trim().isEmpty()) {
                throw new IllegalArgumentException("Start date is required");
            }
            if (request.getEndDate() == null || request.getEndDate().trim().isEmpty()) {
                throw new IllegalArgumentException("End date is required");
            }

            LocalDate start = LocalDate.parse(request.getStartDate(), DATE_FMT);
            LocalDate end = LocalDate.parse(request.getEndDate(), DATE_FMT);

            if (end.isBefore(start)) {
                throw new IllegalArgumentException("End date must be same as or after start date");
            }

            double totalDays = ChronoUnit.DAYS.between(start, end) + 1;
            request.setTotalDays(totalDays);

            // Validate reason
            if (request.getReason() == null || request.getReason().trim().isEmpty()) {
                throw new IllegalArgumentException("Reason is required");
            }

            // Reject overlapping Pending or Approved leave
            if (hasOverlappingLeave(conn, request.getNip(), request.getStartDate(), request.getEndDate(), -1)) {
                throw new IllegalArgumentException("Overlapping leave request exists");
            }

            // For Annual leave, check balance
            if ("Annual".equals(request.getLeaveType())) {
                int year = start.getYear();
                LeaveBalance balance = getOrCreateBalance(conn, request.getNip(), "Annual", year);
                if (balance.getRemainingDays() < totalDays) {
                    throw new IllegalArgumentException("Insufficient Annual leave balance. Remaining: " + balance.getRemainingDays());
                }
            }

            // Insert leave request
            long leaveRequestId;
            String insertSql = "INSERT INTO leave_requests (nip, leave_type, start_date, end_date, total_days, reason, status) VALUES (?, ?, ?, ?, ?, ?, 'Pending')";
            try (PreparedStatement ps = conn.prepareStatement(insertSql, new String[]{"id"})) {
                ps.setString(1, request.getNip());
                ps.setString(2, request.getLeaveType());
                ps.setDate(3, DBConnection.toSqlDate(request.getStartDate()));
                ps.setDate(4, DBConnection.toSqlDate(request.getEndDate()));
                ps.setDouble(5, totalDays);
                ps.setString(6, request.getReason());
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        leaveRequestId = rs.getLong(1);
                    } else {
                        throw new SQLException("Failed to retrieve generated leave request id");
                    }
                }
            }

            // For Annual leave, increase pending_days
            if ("Annual".equals(request.getLeaveType())) {
                int year = start.getYear();
                String updateBalanceSql = "UPDATE leave_balances SET pending_days = pending_days + ? WHERE nip = ? AND leave_type = ? AND year = ?";
                try (PreparedStatement ps = conn.prepareStatement(updateBalanceSql)) {
                    ps.setDouble(1, totalDays);
                    ps.setString(2, request.getNip());
                    ps.setString(3, "Annual");
                    ps.setInt(4, year);
                    ps.executeUpdate();
                }
            }

            // Create approval request
            ApprovalRequestStore approvalStore = new ApprovalRequestStore(true);
            approvalStore.createForLeaveRequest(conn, leaveRequestId, request.getNip());

            conn.commit();
        } catch (SQLException e) {
            try { conn.rollback(); } catch (SQLException ignored) {}
            throw new RuntimeException("Failed to submit leave request", e);
        } catch (IllegalArgumentException e) {
            try { conn.rollback(); } catch (SQLException ignored) {}
            throw e;
        } finally {
            try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
        }
    }

    private boolean hasOverlappingLeave(Connection conn, String nip, String startDate, String endDate, long excludeId) throws SQLException {
        String sql = "SELECT 1 FROM leave_requests WHERE nip = ? AND status IN ('Pending', 'Approved') AND start_date <= ? AND end_date >= ?";
        if (excludeId >= 0) {
            sql += " AND id <> ?";
        }
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nip);
            ps.setDate(2, DBConnection.toSqlDate(endDate));
            ps.setDate(3, DBConnection.toSqlDate(startDate));
            if (excludeId >= 0) {
                ps.setLong(4, excludeId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public LeaveRequest findById(long id) {
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT l.*, s.full_name, reviewer.full_name AS reviewer_name FROM leave_requests l LEFT JOIN staff s ON l.nip = s.nip LEFT JOIN staff reviewer ON l.reviewed_by = reviewer.nip WHERE l.id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find leave request", e);
        }
        return null;
    }

    public List<LeaveRequest> getAll(String status) {
        String sql = "SELECT l.*, s.full_name, reviewer.full_name AS reviewer_name FROM leave_requests l LEFT JOIN staff s ON l.nip = s.nip LEFT JOIN staff reviewer ON l.reviewed_by = reviewer.nip";
        if (status != null && !status.isEmpty()) {
            sql += " WHERE l.status = ?";
        }
        sql += " ORDER BY l.requested_at DESC";
        List<LeaveRequest> list = new ArrayList<>();
        Connection conn = DBConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            if (status != null && !status.isEmpty()) {
                ps.setString(1, status);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to get all leave requests", e);
        }
        return list;
    }

    public List<LeaveRequest> getByNip(String nip, String status) {
        String sql = "SELECT l.*, s.full_name, reviewer.full_name AS reviewer_name FROM leave_requests l LEFT JOIN staff s ON l.nip = s.nip LEFT JOIN staff reviewer ON l.reviewed_by = reviewer.nip WHERE l.nip = ?";
        if (status != null && !status.isEmpty()) {
            sql += " AND l.status = ?";
        }
        sql += " ORDER BY l.requested_at DESC";
        List<LeaveRequest> list = new ArrayList<>();
        Connection conn = DBConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nip);
            if (status != null && !status.isEmpty()) {
                ps.setString(2, status);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to get leave requests by NIP", e);
        }
        return list;
    }

    public List<LeaveBalance> getBalancesForNip(String nip, int year) {
        List<LeaveBalance> list = new ArrayList<>();
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT b.*, s.full_name FROM leave_balances b LEFT JOIN staff s ON b.nip = s.nip WHERE b.nip = ? AND b.year = ? ORDER BY b.leave_type";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nip);
            ps.setInt(2, year);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapBalanceRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to get leave balances", e);
        }
        return list;
    }

    public List<LeaveBalance> getAllBalances(int year) {
        List<LeaveBalance> list = new ArrayList<>();
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT b.*, s.full_name FROM leave_balances b LEFT JOIN staff s ON b.nip = s.nip WHERE b.year = ? ORDER BY b.nip, b.leave_type";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, year);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapBalanceRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to get all leave balances", e);
        }
        return list;
    }

    public LeaveBalance getOrCreateBalance(String nip, String leaveType, int year) {
        Connection conn = DBConnection.getConnection();
        return getOrCreateBalance(conn, nip, leaveType, year);
    }

    private LeaveBalance getOrCreateBalance(Connection conn, String nip, String leaveType, int year) {
        String selectSql = "SELECT b.*, s.full_name FROM leave_balances b LEFT JOIN staff s ON b.nip = s.nip WHERE b.nip = ? AND b.leave_type = ? AND b.year = ?";
        try (PreparedStatement ps = conn.prepareStatement(selectSql)) {
            ps.setString(1, nip);
            ps.setString(2, leaveType);
            ps.setInt(3, year);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapBalanceRow(rs);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to get leave balance", e);
        }

        // Create default balance
        double defaultEntitlement = "Annual".equals(leaveType) ? 12.0 : 0.0;
        String insertSql = "INSERT INTO leave_balances (nip, leave_type, year, entitlement_days, used_days, pending_days) VALUES (?, ?, ?, ?, 0, 0)";
        try (PreparedStatement ps = conn.prepareStatement(insertSql, new String[]{"id"})) {
            ps.setString(1, nip);
            ps.setString(2, leaveType);
            ps.setInt(3, year);
            ps.setDouble(4, defaultEntitlement);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    long id = rs.getLong(1);
                    LeaveBalance b = new LeaveBalance();
                    b.setId(id);
                    b.setNip(nip);
                    b.setLeaveType(leaveType);
                    b.setYear(year);
                    b.setEntitlementDays(defaultEntitlement);
                    b.setUsedDays(0);
                    b.setPendingDays(0);
                    return b;
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to create leave balance", e);
        }
        return null;
    }

    public void setEntitlement(String nip, String leaveType, int year, double entitlementDays) {
        Connection conn = DBConnection.getConnection();
        // Ensure row exists first
        getOrCreateBalance(conn, nip, leaveType, year);
        String updateSql = "UPDATE leave_balances SET entitlement_days = ? WHERE nip = ? AND leave_type = ? AND year = ?";
        try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
            ps.setDouble(1, entitlementDays);
            ps.setString(2, nip);
            ps.setString(3, leaveType);
            ps.setInt(4, year);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to set entitlement", e);
        }
    }

    public void applyApproval(Connection conn, long leaveRequestId, String reviewedByNip, String now, String reviewerNotes) throws SQLException {
        // Load leave request FOR UPDATE
        String selectSql = "SELECT * FROM leave_requests WHERE id = ? FOR UPDATE";
        LeaveRequest request = null;
        try (PreparedStatement ps = conn.prepareStatement(selectSql)) {
            ps.setLong(1, leaveRequestId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    request = mapRowRaw(rs);
                }
            }
        }
        if (request == null) {
            throw new IllegalArgumentException("Leave request not found");
        }
        if (!"Pending".equals(request.getStatus())) {
            throw new IllegalStateException("Only Pending leave requests can be approved");
        }

        // Update leave request
        String updateSql = "UPDATE leave_requests SET status = 'Approved', reviewed_at = ?, reviewed_by = ?, reviewer_notes = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
            ps.setTimestamp(1, DBConnection.toSqlTimestamp(now));
            ps.setString(2, reviewedByNip);
            ps.setString(3, reviewerNotes);
            ps.setLong(4, leaveRequestId);
            ps.executeUpdate();
        }

        // For Annual leave, move days from pending to used
        if ("Annual".equals(request.getLeaveType())) {
            int year = LocalDate.parse(request.getStartDate(), DATE_FMT).getYear();
            String balanceSql = "UPDATE leave_balances SET pending_days = pending_days - ?, used_days = used_days + ? WHERE nip = ? AND leave_type = ? AND year = ?";
            try (PreparedStatement ps = conn.prepareStatement(balanceSql)) {
                ps.setDouble(1, request.getTotalDays());
                ps.setDouble(2, request.getTotalDays());
                ps.setString(3, request.getNip());
                ps.setString(4, "Annual");
                ps.setInt(5, year);
                ps.executeUpdate();
            }
        }

        // Create attendance rows for each date in range
        LocalDate start = LocalDate.parse(request.getStartDate(), DATE_FMT);
        LocalDate end = LocalDate.parse(request.getEndDate(), DATE_FMT);
        LocalDate current = start;
        while (!current.isAfter(end)) {
            String dateStr = current.format(DATE_FMT);

            // Check for existing attendance with clock_in or clock_out
            String checkSql = "SELECT id, clock_in, clock_out FROM attendance WHERE nip = ? AND attendance_date = ?";
            try (PreparedStatement ps = conn.prepareStatement(checkSql)) {
                ps.setString(1, request.getNip());
                ps.setDate(2, DBConnection.toSqlDate(dateStr));
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        String clockIn = rs.getString("clock_in");
                        String clockOut = rs.getString("clock_out");
                        if ((clockIn != null && !clockIn.isEmpty()) || (clockOut != null && !clockOut.isEmpty())) {
                            throw new IllegalStateException("Cannot approve leave: attendance already has clock-in/out for " + dateStr);
                        }
                        // Update existing empty attendance row
                        String updateAttSql = "UPDATE attendance SET status = 'Leave', updated_at = CURRENT_TIMESTAMP(0) WHERE id = ?";
                        try (PreparedStatement ups = conn.prepareStatement(updateAttSql)) {
                            ups.setLong(1, rs.getLong("id"));
                            ups.executeUpdate();
                        }
                    } else {
                        // Insert new attendance row without aborting PostgreSQL transaction on conflict
                        String insertAttSql = "INSERT INTO attendance (nip, attendance_date, status) VALUES (?, ?, 'Leave') ON CONFLICT (nip, attendance_date) DO NOTHING";
                        try (PreparedStatement ips = conn.prepareStatement(insertAttSql)) {
                            ips.setString(1, request.getNip());
                            ips.setDate(2, DBConnection.toSqlDate(dateStr));
                            ips.executeUpdate();
                        }
                    }
                }
            }
            current = current.plusDays(1);
        }
    }

    public void applyRejection(Connection conn, long leaveRequestId, String reviewedByNip, String now, String reviewerNotes) throws SQLException {
        // Load leave request FOR UPDATE
        String selectSql = "SELECT * FROM leave_requests WHERE id = ? FOR UPDATE";
        LeaveRequest request = null;
        try (PreparedStatement ps = conn.prepareStatement(selectSql)) {
            ps.setLong(1, leaveRequestId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    request = mapRowRaw(rs);
                }
            }
        }
        if (request == null) {
            throw new IllegalArgumentException("Leave request not found");
        }
        if (!"Pending".equals(request.getStatus())) {
            throw new IllegalStateException("Only Pending leave requests can be rejected");
        }

        // Update leave request
        String updateSql = "UPDATE leave_requests SET status = 'Rejected', reviewed_at = ?, reviewed_by = ?, reviewer_notes = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
            ps.setTimestamp(1, DBConnection.toSqlTimestamp(now));
            ps.setString(2, reviewedByNip);
            ps.setString(3, reviewerNotes);
            ps.setLong(4, leaveRequestId);
            ps.executeUpdate();
        }

        // For Annual leave, subtract days from pending
        if ("Annual".equals(request.getLeaveType())) {
            int year = LocalDate.parse(request.getStartDate(), DATE_FMT).getYear();
            String balanceSql = "UPDATE leave_balances SET pending_days = pending_days - ? WHERE nip = ? AND leave_type = ? AND year = ?";
            try (PreparedStatement ps = conn.prepareStatement(balanceSql)) {
                ps.setDouble(1, request.getTotalDays());
                ps.setString(2, request.getNip());
                ps.setString(3, "Annual");
                ps.setInt(4, year);
                ps.executeUpdate();
            }
        }
    }

    public int countPending() {
        Connection conn = DBConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM leave_requests WHERE status = 'Pending'");
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to count pending leave", e);
        }
        return 0;
    }

    public int countPendingForNip(String nip) {
        Connection conn = DBConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM leave_requests WHERE status = 'Pending' AND nip = ?")) {
            ps.setString(1, nip);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to count pending leave for NIP", e);
        }
        return 0;
    }

    public List<LeaveRequest> getUpcomingApprovedForNip(String nip, int limit) {
        List<LeaveRequest> list = new ArrayList<>();
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT l.*, s.full_name, reviewer.full_name AS reviewer_name FROM leave_requests l LEFT JOIN staff s ON l.nip = s.nip LEFT JOIN staff reviewer ON l.reviewed_by = reviewer.nip WHERE l.nip = ? AND l.status = 'Approved' AND l.start_date >= CURRENT_DATE ORDER BY l.start_date ASC LIMIT ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nip);
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to get upcoming approved leave", e);
        }
        return list;
    }

    public void reset() {
        DBConnection.assertSafeForReset();
        Connection conn = DBConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM leave_requests")) {
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to reset leave requests", e);
        }
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM leave_balances")) {
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to reset leave balances", e);
        }
    }

    private LeaveRequest mapRow(ResultSet rs) throws SQLException {
        LeaveRequest r = new LeaveRequest();
        r.setId(rs.getLong("id"));
        r.setNip(rs.getString("nip"));
        r.setFullName(rs.getString("full_name"));
        r.setLeaveType(rs.getString("leave_type"));
        r.setStartDate(rs.getString("start_date"));
        r.setEndDate(rs.getString("end_date"));
        r.setTotalDays(rs.getDouble("total_days"));
        r.setReason(rs.getString("reason"));
        r.setStatus(rs.getString("status"));
        r.setRequestedAt(rs.getString("requested_at"));
        r.setReviewedAt(rs.getString("reviewed_at"));
        r.setReviewedBy(rs.getString("reviewed_by"));
        r.setReviewedByName(rs.getString("reviewer_name"));
        r.setReviewerNotes(rs.getString("reviewer_notes"));
        return r;
    }

    private LeaveRequest mapRowRaw(ResultSet rs) throws SQLException {
        LeaveRequest r = new LeaveRequest();
        r.setId(rs.getLong("id"));
        r.setNip(rs.getString("nip"));
        r.setLeaveType(rs.getString("leave_type"));
        r.setStartDate(rs.getString("start_date"));
        r.setEndDate(rs.getString("end_date"));
        r.setTotalDays(rs.getDouble("total_days"));
        r.setReason(rs.getString("reason"));
        r.setStatus(rs.getString("status"));
        r.setRequestedAt(rs.getString("requested_at"));
        r.setReviewedAt(rs.getString("reviewed_at"));
        r.setReviewedBy(rs.getString("reviewed_by"));
        r.setReviewerNotes(rs.getString("reviewer_notes"));
        return r;
    }

    private LeaveBalance mapBalanceRow(ResultSet rs) throws SQLException {
        LeaveBalance b = new LeaveBalance();
        b.setId(rs.getLong("id"));
        b.setNip(rs.getString("nip"));
        b.setFullName(rs.getString("full_name"));
        b.setLeaveType(rs.getString("leave_type"));
        b.setYear(rs.getInt("year"));
        b.setEntitlementDays(rs.getDouble("entitlement_days"));
        b.setUsedDays(rs.getDouble("used_days"));
        b.setPendingDays(rs.getDouble("pending_days"));
        return b;
    }
}

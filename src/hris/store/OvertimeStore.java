package hris.store;

import hris.model.OvertimeRequest;
import hris.model.Staff;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public class OvertimeStore {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    public OvertimeStore() {
    }

    public void submit(OvertimeRequest request) {
        Connection conn = DBConnection.getConnection();
        try {
            conn.setAutoCommit(false);

            if (request.getNip() == null || request.getNip().trim().isEmpty()) {
                throw new IllegalArgumentException("NIP is required");
            }

            StaffStore staffStore = new StaffStore();
            Staff requester = staffStore.findByNip(request.getNip());
            if (requester == null) {
                throw new IllegalArgumentException("Requester not found");
            }

            if (request.getOvertimeDate() == null || request.getOvertimeDate().trim().isEmpty()) {
                throw new IllegalArgumentException("Overtime date is required");
            }

            LocalDate overtimeDate = LocalDate.parse(request.getOvertimeDate(), DATE_FMT);

            if (request.getStartTime() == null || request.getStartTime().trim().isEmpty()) {
                throw new IllegalArgumentException("Start time is required");
            }
            LocalTime startTime;
            try {
                startTime = LocalTime.parse(request.getStartTime(), TIME_FMT);
            } catch (DateTimeParseException e) {
                throw new IllegalArgumentException("Start time must be in HH:mm format");
            }

            if (request.getEndTime() == null || request.getEndTime().trim().isEmpty()) {
                throw new IllegalArgumentException("End time is required");
            }
            LocalTime endTime;
            try {
                endTime = LocalTime.parse(request.getEndTime(), TIME_FMT);
            } catch (DateTimeParseException e) {
                throw new IllegalArgumentException("End time must be in HH:mm format");
            }

            if (!endTime.isAfter(startTime)) {
                throw new IllegalArgumentException("End time must be after start time");
            }

            double durationHours = java.time.Duration.between(startTime, endTime).toMinutes() / 60.0;
            request.setDurationHours(durationHours);

            if (durationHours <= 0) {
                throw new IllegalArgumentException("Duration must be greater than 0");
            }

            if (request.getReason() == null || request.getReason().trim().isEmpty()) {
                throw new IllegalArgumentException("Reason is required");
            }

            if (hasOverlappingOvertime(conn, request.getNip(), request.getOvertimeDate(), -1)) {
                throw new IllegalArgumentException("Overlapping overtime request exists");
            }

            long overtimeRequestId;
            String insertSql = "INSERT INTO overtime_requests (nip, overtime_date, start_time, end_time, duration_hours, reason, status) VALUES (?, ?, ?, ?, ?, ?, 'Pending')";
            try (PreparedStatement ps = conn.prepareStatement(insertSql, new String[]{"id"})) {
                ps.setString(1, request.getNip());
                ps.setDate(2, DBConnection.toSqlDate(request.getOvertimeDate()));
                ps.setString(3, request.getStartTime());
                ps.setString(4, request.getEndTime());
                ps.setDouble(5, durationHours);
                ps.setString(6, request.getReason());
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        overtimeRequestId = rs.getLong(1);
                    } else {
                        throw new SQLException("Failed to retrieve generated overtime request id");
                    }
                }
            }

            ApprovalRequestStore approvalStore = new ApprovalRequestStore(true);
            approvalStore.createForOvertimeRequest(conn, overtimeRequestId, request.getNip());

            conn.commit();
        } catch (SQLException e) {
            try { conn.rollback(); } catch (SQLException ignored) {}
            throw new RuntimeException("Failed to submit overtime request", e);
        } catch (IllegalArgumentException e) {
            try { conn.rollback(); } catch (SQLException ignored) {}
            throw e;
        } finally {
            try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
        }
    }

    private boolean hasOverlappingOvertime(Connection conn, String nip, String overtimeDate, long excludeId) throws SQLException {
        String sql = "SELECT 1 FROM overtime_requests WHERE nip = ? AND overtime_date = ? AND status IN ('Pending', 'Approved')";
        if (excludeId >= 0) {
            sql += " AND id <> ?";
        }
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nip);
            ps.setDate(2, DBConnection.toSqlDate(overtimeDate));
            if (excludeId >= 0) {
                ps.setLong(3, excludeId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public OvertimeRequest findById(long id) {
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT o.*, s.full_name, reviewer.full_name AS reviewer_name FROM overtime_requests o LEFT JOIN staff s ON o.nip = s.nip LEFT JOIN staff reviewer ON o.reviewed_by = reviewer.nip WHERE o.id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find overtime request", e);
        }
        return null;
    }

    public List<OvertimeRequest> getByNip(String nip, String status) {
        List<OvertimeRequest> list = new ArrayList<>();
        String sql = "SELECT o.*, s.full_name, reviewer.full_name AS reviewer_name FROM overtime_requests o LEFT JOIN staff s ON o.nip = s.nip LEFT JOIN staff reviewer ON o.reviewed_by = reviewer.nip WHERE o.nip = ?";
        if (status != null && !status.isEmpty()) {
            sql += " AND o.status = ?";
        }
        sql += " ORDER BY o.requested_at DESC";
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
            throw new RuntimeException("Failed to get overtime requests by NIP", e);
        }
        return list;
    }

    public List<OvertimeRequest> getAll(String status) {
        List<OvertimeRequest> list = new ArrayList<>();
        String sql = "SELECT o.*, s.full_name, reviewer.full_name AS reviewer_name FROM overtime_requests o LEFT JOIN staff s ON o.nip = s.nip LEFT JOIN staff reviewer ON o.reviewed_by = reviewer.nip";
        if (status != null && !status.isEmpty()) {
            sql += " WHERE o.status = ?";
        }
        sql += " ORDER BY o.requested_at DESC";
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
            throw new RuntimeException("Failed to get all overtime requests", e);
        }
        return list;
    }

    public void applyApproval(Connection conn, long overtimeRequestId, String reviewedByNip, String now, String reviewerNotes) throws SQLException {
        String selectSql = "SELECT * FROM overtime_requests WHERE id = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(selectSql)) {
            ps.setLong(1, overtimeRequestId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalArgumentException("Overtime request not found");
                }
                String status = rs.getString("status");
                if (!"Pending".equals(status)) {
                    throw new IllegalStateException("Only Pending overtime requests can be approved");
                }
            }
        }

        String updateSql = "UPDATE overtime_requests SET status = 'Approved', reviewed_at = ?, reviewed_by = ?, reviewer_notes = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
            ps.setTimestamp(1, DBConnection.toSqlTimestamp(now));
            ps.setString(2, reviewedByNip);
            ps.setString(3, reviewerNotes);
            ps.setLong(4, overtimeRequestId);
            ps.executeUpdate();
        }
    }

    public void applyRejection(Connection conn, long overtimeRequestId, String reviewedByNip, String now, String reviewerNotes) throws SQLException {
        String selectSql = "SELECT * FROM overtime_requests WHERE id = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(selectSql)) {
            ps.setLong(1, overtimeRequestId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalArgumentException("Overtime request not found");
                }
                String status = rs.getString("status");
                if (!"Pending".equals(status)) {
                    throw new IllegalStateException("Only Pending overtime requests can be rejected");
                }
            }
        }

        String updateSql = "UPDATE overtime_requests SET status = 'Rejected', reviewed_at = ?, reviewed_by = ?, reviewer_notes = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
            ps.setTimestamp(1, DBConnection.toSqlTimestamp(now));
            ps.setString(2, reviewedByNip);
            ps.setString(3, reviewerNotes);
            ps.setLong(4, overtimeRequestId);
            ps.executeUpdate();
        }
    }

    public void cancel(long overtimeRequestId, String requesterNip) {
        Connection conn = DBConnection.getConnection();
        try {
            conn.setAutoCommit(false);

            String selectSql = "SELECT * FROM overtime_requests WHERE id = ? FOR UPDATE";
            try (PreparedStatement ps = conn.prepareStatement(selectSql)) {
                ps.setLong(1, overtimeRequestId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new IllegalArgumentException("Overtime request not found");
                    }
                    String nip = rs.getString("nip");
                    String status = rs.getString("status");
                    if (!nip.equals(requesterNip)) {
                        throw new SecurityException("Not authorized to cancel this request");
                    }
                    if (!"Pending".equals(status)) {
                        throw new IllegalStateException("Only Pending requests can be cancelled");
                    }
                }
            }

            String updateSql = "UPDATE overtime_requests SET status = 'Cancelled' WHERE id = ?";
            try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                ps.setLong(1, overtimeRequestId);
                ps.executeUpdate();
            }

            String updateApprovalSql = "UPDATE approval_requests SET status = 'Cancelled' WHERE request_type = ? AND reference_id = ? AND status = 'Pending'";
            try (PreparedStatement ps = conn.prepareStatement(updateApprovalSql)) {
                ps.setString(1, ApprovalRequestStore.TYPE_OVERTIME_REQUEST);
                ps.setLong(2, overtimeRequestId);
                ps.executeUpdate();
            }

            conn.commit();
        } catch (SQLException e) {
            try { conn.rollback(); } catch (SQLException ignored) {}
            throw new RuntimeException("Failed to cancel overtime request", e);
        } catch (IllegalArgumentException | SecurityException | IllegalStateException e) {
            try { conn.rollback(); } catch (SQLException ignored) {}
            throw e;
        } finally {
            try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
        }
    }

    public int countPending() {
        Connection conn = DBConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM overtime_requests WHERE status = 'Pending'");
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to count pending overtime", e);
        }
        return 0;
    }

    public int countPendingForNip(String nip) {
        Connection conn = DBConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM overtime_requests WHERE status = 'Pending' AND nip = ?")) {
            ps.setString(1, nip);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to count pending overtime for NIP", e);
        }
        return 0;
    }

    public void reset() {
        DBConnection.assertSafeForReset();
        Connection conn = DBConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM overtime_requests")) {
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to reset overtime requests", e);
        }
    }

    private OvertimeRequest mapRow(ResultSet rs) throws SQLException {
        OvertimeRequest r = new OvertimeRequest();
        r.setId(rs.getLong("id"));
        r.setNip(rs.getString("nip"));
        r.setFullName(rs.getString("full_name"));
        r.setOvertimeDate(rs.getString("overtime_date"));
        r.setStartTime(rs.getString("start_time"));
        r.setEndTime(rs.getString("end_time"));
        r.setDurationHours(rs.getDouble("duration_hours"));
        r.setReason(rs.getString("reason"));
        r.setStatus(rs.getString("status"));
        r.setRequestedAt(rs.getString("requested_at"));
        r.setReviewedAt(rs.getString("reviewed_at"));
        r.setReviewedBy(rs.getString("reviewed_by"));
        r.setReviewedByName(rs.getString("reviewer_name"));
        r.setReviewerNotes(rs.getString("reviewer_notes"));
        return r;
    }
}

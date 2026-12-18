package hris.store;

import hris.model.AttendanceCorrection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class AttendanceCorrectionStore {

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public AttendanceCorrectionStore() {
    }

    public void submit(AttendanceCorrection c) {
        Connection conn = DBConnection.getConnection();
        String sql = "INSERT INTO attendance_corrections (attendance_id, nip, current_clock_in, current_clock_out, current_status, requested_clock_in, requested_clock_out, requested_status, reason, status) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 'Pending')";
        try {
            conn.setAutoCommit(false);
            long correctionId;
            try (PreparedStatement ps = conn.prepareStatement(sql, new String[]{"id"})) {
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
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        correctionId = rs.getLong(1);
                    } else {
                        throw new SQLException("Failed to retrieve generated correction id");
                    }
                }
            }

            ApprovalRequestStore approvalStore = new ApprovalRequestStore(true);
            approvalStore.createForAttendanceCorrection(conn, correctionId, c.getNip());

            conn.commit();
        } catch (SQLException e) {
            try { conn.rollback(); } catch (SQLException ignored) {}
            throw new RuntimeException("Failed to submit correction", e);
        } finally {
            try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
        }
    }

    public void approve(int id, String reviewedByNip) {
        ApprovalRequestStore approvalRequestStore = new ApprovalRequestStore();
        approvalRequestStore.approveByReference(ApprovalRequestStore.TYPE_ATTENDANCE_CORRECTION, id, reviewedByNip, null);
    }

    public void reject(int id, String reviewedByNip) {
        ApprovalRequestStore approvalRequestStore = new ApprovalRequestStore();
        approvalRequestStore.rejectByReference(ApprovalRequestStore.TYPE_ATTENDANCE_CORRECTION, id, reviewedByNip, null);
    }

    public AttendanceCorrection findById(int id) {
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT id, attendance_id, nip, current_clock_in, current_clock_out, current_status, requested_clock_in, requested_clock_out, requested_status, reason, status, requested_at, reviewed_at, reviewed_by FROM attendance_corrections WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find correction", e);
        }
        return null;
    }

    public List<AttendanceCorrection> getPending() {
        List<AttendanceCorrection> list = new ArrayList<>();
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT c.id, c.attendance_id, c.nip, c.current_clock_in, c.current_clock_out, c.current_status, c.requested_clock_in, c.requested_clock_out, c.requested_status, c.reason, c.status, c.requested_at, c.reviewed_at, c.reviewed_by, s.full_name FROM attendance_corrections c LEFT JOIN staff s ON c.nip = s.nip WHERE c.status = 'Pending' ORDER BY c.requested_at ASC";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                AttendanceCorrection c = mapRowWithName(rs);
                list.add(c);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to get pending corrections", e);
        }
        return list;
    }

    public List<AttendanceCorrection> getAll() {
        List<AttendanceCorrection> list = new ArrayList<>();
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT c.id, c.attendance_id, c.nip, c.current_clock_in, c.current_clock_out, c.current_status, c.requested_clock_in, c.requested_clock_out, c.requested_status, c.reason, c.status, c.requested_at, c.reviewed_at, c.reviewed_by, s.full_name FROM attendance_corrections c LEFT JOIN staff s ON c.nip = s.nip ORDER BY c.requested_at DESC";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                AttendanceCorrection c = mapRowWithName(rs);
                list.add(c);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to get all corrections", e);
        }
        return list;
    }

    public List<AttendanceCorrection> getByNip(String nip) {
        List<AttendanceCorrection> list = new ArrayList<>();
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT c.id, c.attendance_id, c.nip, c.current_clock_in, c.current_clock_out, c.current_status, c.requested_clock_in, c.requested_clock_out, c.requested_status, c.reason, c.status, c.requested_at, c.reviewed_at, c.reviewed_by, s.full_name FROM attendance_corrections c LEFT JOIN staff s ON c.nip = s.nip WHERE c.nip = ? ORDER BY c.requested_at DESC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nip);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    AttendanceCorrection c = mapRowWithName(rs);
                    list.add(c);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to get corrections by NIP", e);
        }
        return list;
    }

    public void reset() {
        DBConnection.assertSafeForReset();
        Connection conn = DBConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM attendance_corrections")) {
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to reset corrections", e);
        }
    }

    private AttendanceCorrection mapRow(ResultSet rs) throws SQLException {
        AttendanceCorrection c = new AttendanceCorrection();
        c.setId(String.valueOf(rs.getLong("id")));
        c.setAttendanceId(String.valueOf(rs.getLong("attendance_id")));
        c.setNip(rs.getString("nip"));
        c.setCurrentClockIn(rs.getString("current_clock_in"));
        c.setCurrentClockOut(rs.getString("current_clock_out"));
        c.setCurrentStatus(rs.getString("current_status"));
        c.setRequestedClockIn(rs.getString("requested_clock_in"));
        c.setRequestedClockOut(rs.getString("requested_clock_out"));
        c.setRequestedStatus(rs.getString("requested_status"));
        c.setReason(rs.getString("reason"));
        c.setStatus(rs.getString("status"));
        c.setRequestedAt(rs.getString("requested_at"));
        c.setReviewedAt(rs.getString("reviewed_at"));
        c.setReviewedBy(rs.getString("reviewed_by"));
        return c;
    }

    private AttendanceCorrection mapRowWithName(ResultSet rs) throws SQLException {
        AttendanceCorrection c = mapRow(rs);
        String name = rs.getString("full_name");
        if (name != null) {
            c.setReviewedBy(name);
        }
        return c;
    }
}

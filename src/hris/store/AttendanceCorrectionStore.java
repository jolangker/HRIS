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
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, c.getAttendanceId());
            ps.setString(2, c.getNip());
            ps.setString(3, c.getCurrentClockIn());
            ps.setString(4, c.getCurrentClockOut());
            ps.setString(5, c.getCurrentStatus());
            ps.setString(6, c.getRequestedClockIn());
            ps.setString(7, c.getRequestedClockOut());
            ps.setString(8, c.getRequestedStatus());
            ps.setString(9, c.getReason());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to submit correction", e);
        }
    }

    public void approve(int id, String reviewedByNip) {
        Connection conn = DBConnection.getConnection();
        AttendanceCorrection c = findById(id);
        if (c == null) {
            throw new IllegalArgumentException("Correction not found");
        }

        try {
            conn.setAutoCommit(false);

            String now = LocalDateTime.now().format(DT_FMT);

            String updateCorrectionSql = "UPDATE attendance_corrections SET status = 'Approved', reviewed_at = ?, reviewed_by = ? WHERE id = ?";
            try (PreparedStatement ps = conn.prepareStatement(updateCorrectionSql)) {
                ps.setString(1, now);
                ps.setString(2, reviewedByNip);
                ps.setInt(3, id);
                ps.executeUpdate();
            }

            String updateAttendanceSql = "UPDATE attendance SET clock_in = ?, clock_out = ?, status = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?";
            try (PreparedStatement ps = conn.prepareStatement(updateAttendanceSql)) {
                ps.setString(1, c.getRequestedClockIn() != null && !c.getRequestedClockIn().isEmpty() ? c.getRequestedClockIn() : c.getCurrentClockIn());
                ps.setString(2, c.getRequestedClockOut() != null && !c.getRequestedClockOut().isEmpty() ? c.getRequestedClockOut() : c.getCurrentClockOut());
                ps.setString(3, c.getRequestedStatus() != null && !c.getRequestedStatus().isEmpty() ? c.getRequestedStatus() : c.getCurrentStatus());
                ps.setString(4, c.getAttendanceId());
                ps.executeUpdate();
            }

            conn.commit();
        } catch (SQLException e) {
            try { conn.rollback(); } catch (SQLException ignored) {}
            throw new RuntimeException("Failed to approve correction", e);
        } finally {
            try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
        }
    }

    public void reject(int id, String reviewedByNip) {
        Connection conn = DBConnection.getConnection();
        String now = LocalDateTime.now().format(DT_FMT);
        String sql = "UPDATE attendance_corrections SET status = 'Rejected', reviewed_at = ?, reviewed_by = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, now);
            ps.setString(2, reviewedByNip);
            ps.setInt(3, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to reject correction", e);
        }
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

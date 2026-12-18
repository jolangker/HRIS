package hris.store;

import hris.model.ApprovalRequest;
import hris.model.AttendanceCorrection;
import hris.model.LeaveRequest;
import hris.model.OvertimeRequest;
import hris.model.Staff;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class ApprovalRequestStore {

    public static final String TYPE_ATTENDANCE_CORRECTION = "Attendance Correction";
    public static final String TYPE_LEAVE_REQUEST = "Leave Request";
    public static final String TYPE_OVERTIME_REQUEST = "Overtime Request";
    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final AttendanceStore attendanceStore;
    private final LeaveStore leaveStore;
    private final OvertimeStore overtimeStore;

    public ApprovalRequestStore() {
        this.attendanceStore = new AttendanceStore();
        this.leaveStore = new LeaveStore();
        this.overtimeStore = new OvertimeStore();
        backfillAttendanceCorrections();
    }

    public ApprovalRequestStore(AttendanceStore attendanceStore) {
        this.attendanceStore = attendanceStore;
        this.leaveStore = new LeaveStore();
        this.overtimeStore = new OvertimeStore();
        backfillAttendanceCorrections();
    }

    public ApprovalRequestStore(AttendanceStore attendanceStore, LeaveStore leaveStore, OvertimeStore overtimeStore) {
        this(attendanceStore, leaveStore, overtimeStore, false);
    }

    protected ApprovalRequestStore(AttendanceStore attendanceStore, LeaveStore leaveStore, OvertimeStore overtimeStore, boolean skipBackfill) {
        this.attendanceStore = attendanceStore;
        this.leaveStore = leaveStore;
        this.overtimeStore = overtimeStore;
        if (!skipBackfill) {
            backfillAttendanceCorrections();
        }
    }

    ApprovalRequestStore(boolean skipBackfill) {
        this.attendanceStore = new AttendanceStore();
        this.leaveStore = new LeaveStore();
        this.overtimeStore = new OvertimeStore();
    }

    public void createForAttendanceCorrection(Connection conn, long correctionId, String requesterNip) throws SQLException {
        String requesterManager = resolveReportingManager(conn, requesterNip);

        String sql = "INSERT INTO approval_requests (request_type, reference_id, requester_nip, assigned_approver_nip, status) VALUES (?, ?, ?, ?, 'Pending')";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, TYPE_ATTENDANCE_CORRECTION);
            ps.setLong(2, correctionId);
            ps.setString(3, requesterNip);
            if (requesterManager != null && !requesterManager.isEmpty()) {
                ps.setString(4, requesterManager);
            } else {
                ps.setNull(4, java.sql.Types.VARCHAR);
            }
            ps.executeUpdate();
        }
    }

    public void createForLeaveRequest(Connection conn, long leaveRequestId, String requesterNip) throws SQLException {
        String requesterManager = resolveReportingManager(conn, requesterNip);

        String sql = "INSERT INTO approval_requests (request_type, reference_id, requester_nip, assigned_approver_nip, status) VALUES (?, ?, ?, ?, 'Pending')";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, TYPE_LEAVE_REQUEST);
            ps.setLong(2, leaveRequestId);
            ps.setString(3, requesterNip);
            if (requesterManager != null && !requesterManager.isEmpty()) {
                ps.setString(4, requesterManager);
            } else {
                ps.setNull(4, java.sql.Types.VARCHAR);
            }
            ps.executeUpdate();
        }
    }

    public void createForOvertimeRequest(Connection conn, long overtimeRequestId, String requesterNip) throws SQLException {
        String requesterManager = resolveReportingManager(conn, requesterNip);

        String sql = "INSERT INTO approval_requests (request_type, reference_id, requester_nip, assigned_approver_nip, status) VALUES (?, ?, ?, ?, 'Pending')";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, TYPE_OVERTIME_REQUEST);
            ps.setLong(2, overtimeRequestId);
            ps.setString(3, requesterNip);
            if (requesterManager != null && !requesterManager.isEmpty()) {
                ps.setString(4, requesterManager);
            } else {
                ps.setNull(4, java.sql.Types.VARCHAR);
            }
            ps.executeUpdate();
        }
    }

    private String resolveReportingManager(Connection conn, String nip) throws SQLException {
        String sql = "SELECT reporting_manager FROM staff WHERE nip = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nip);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String mgr = rs.getString("reporting_manager");
                    return mgr;
                }
            }
        }
        return null;
    }

    public void backfillAttendanceCorrections() {
        Connection conn = DBConnection.getConnection();
        String selectSql =
            "SELECT c.id, c.nip, c.status, c.requested_at, c.reviewed_at, c.reviewed_by, s.reporting_manager " +
            "FROM attendance_corrections c " +
            "LEFT JOIN staff s ON c.nip = s.nip " +
            "WHERE NOT EXISTS (" +
            "  SELECT 1 FROM approval_requests ar " +
            "  WHERE ar.request_type = ? AND ar.reference_id = c.id" +
            ")";

        String insertSql =
            "INSERT INTO approval_requests (request_type, reference_id, requester_nip, assigned_approver_nip, status, requested_at, reviewed_at, reviewed_by) " +
            "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement selectPs = conn.prepareStatement(selectSql);
             PreparedStatement insertPs = conn.prepareStatement(insertSql)) {
            selectPs.setString(1, TYPE_ATTENDANCE_CORRECTION);
            try (ResultSet rs = selectPs.executeQuery()) {
                while (rs.next()) {
                    insertPs.setString(1, TYPE_ATTENDANCE_CORRECTION);
                    insertPs.setLong(2, rs.getLong("id"));
                    insertPs.setString(3, rs.getString("nip"));
                    String mgr = rs.getString("reporting_manager");
                    if (mgr != null && !mgr.isEmpty()) {
                        insertPs.setString(4, mgr);
                    } else {
                        insertPs.setNull(4, java.sql.Types.VARCHAR);
                    }
                    insertPs.setString(5, rs.getString("status"));
                    insertPs.setTimestamp(6, rs.getTimestamp("requested_at"));
                    insertPs.setTimestamp(7, rs.getTimestamp("reviewed_at"));
                    insertPs.setString(8, rs.getString("reviewed_by"));
                    insertPs.executeUpdate();
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to backfill attendance corrections", e);
        }
    }

    public List<ApprovalRequest> getAll(String status) {
        String sql = buildQuery("WHERE (CAST(? AS VARCHAR) IS NULL OR ar.status = ?) ORDER BY ar.requested_at DESC");
        return queryList(sql, ps -> {
            ps.setString(1, status);
            ps.setString(2, status);
        });
    }

    public List<ApprovalRequest> getAssignedTo(String approverNip, String status) {
        String sql = buildQuery("WHERE ar.assigned_approver_nip = ? AND (CAST(? AS VARCHAR) IS NULL OR ar.status = ?) ORDER BY ar.requested_at DESC");
        return queryList(sql, ps -> {
            ps.setString(1, approverNip);
            ps.setString(2, status);
            ps.setString(3, status);
        });
    }

    public List<ApprovalRequest> getSubmittedBy(String requesterNip, String status) {
        String sql = buildQuery("WHERE ar.requester_nip = ? AND (CAST(? AS VARCHAR) IS NULL OR ar.status = ?) ORDER BY ar.requested_at DESC");
        return queryList(sql, ps -> {
            ps.setString(1, requesterNip);
            ps.setString(2, status);
            ps.setString(3, status);
        });
    }

    private String buildQuery(String whereClause) {
        return "SELECT ar.id, ar.request_type, ar.reference_id, ar.requester_nip, requester.full_name AS requester_name, " +
               "ar.assigned_approver_nip, approver.full_name AS approver_name, ar.status, ar.requested_at, " +
               "ar.reviewed_at, ar.reviewed_by, reviewer.full_name AS reviewer_name, ar.reviewer_notes " +
               "FROM approval_requests ar " +
               "LEFT JOIN staff requester ON ar.requester_nip = requester.nip " +
               "LEFT JOIN staff approver ON ar.assigned_approver_nip = approver.nip " +
               "LEFT JOIN staff reviewer ON ar.reviewed_by = reviewer.nip " +
               whereClause;
    }

    @FunctionalInterface
    private interface PreparedStatementSetter {
        void set(PreparedStatement ps) throws SQLException;
    }

    private List<ApprovalRequest> queryList(String sql, PreparedStatementSetter setter) {
        List<ApprovalRequest> list = new ArrayList<>();
        Connection conn = DBConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            setter.set(ps);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ApprovalRequest req = mapRow(rs);
                    enrichSummary(req);
                    list.add(req);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to query approval requests", e);
        }
        return list;
    }

    private ApprovalRequest mapRow(ResultSet rs) throws SQLException {
        ApprovalRequest r = new ApprovalRequest();
        r.setId(rs.getLong("id"));
        r.setRequestType(rs.getString("request_type"));
        r.setReferenceId(rs.getLong("reference_id"));
        r.setRequesterNip(rs.getString("requester_nip"));
        r.setRequesterName(rs.getString("requester_name"));
        r.setAssignedApproverNip(rs.getString("assigned_approver_nip"));
        r.setAssignedApproverName(rs.getString("approver_name"));
        r.setStatus(rs.getString("status"));
        r.setRequestedAt(rs.getString("requested_at"));
        r.setReviewedAt(rs.getString("reviewed_at"));
        r.setReviewedBy(rs.getString("reviewed_by"));
        r.setReviewedByName(rs.getString("reviewer_name"));
        r.setReviewerNotes(rs.getString("reviewer_notes"));
        return r;
    }

    private void enrichSummary(ApprovalRequest req) {
        if (TYPE_ATTENDANCE_CORRECTION.equals(req.getRequestType())) {
            AttendanceCorrection c = findCorrectionById(req.getReferenceId());
            if (c != null) {
                req.setReason(c.getReason());
                req.setSummary(buildAttendanceCorrectionSummary(c));
            }
        } else if (TYPE_LEAVE_REQUEST.equals(req.getRequestType())) {
            LeaveRequest leave = leaveStore.findById(req.getReferenceId());
            if (leave != null) {
                req.setReason(leave.getReason());
                req.setSummary(buildLeaveRequestSummary(leave));
            }
        } else if (TYPE_OVERTIME_REQUEST.equals(req.getRequestType())) {
            OvertimeRequest overtime = overtimeStore.findById(req.getReferenceId());
            if (overtime != null) {
                req.setReason(overtime.getReason());
                req.setSummary(buildOvertimeRequestSummary(overtime));
            }
        }
    }

    private String buildOvertimeRequestSummary(OvertimeRequest overtime) {
        if (overtime == null) return "";
        return "Overtime: " + overtime.getOvertimeDate() + " " + overtime.getStartTime()
                + "-" + overtime.getEndTime() + " (" + String.format("%.2f", overtime.getDurationHours()) + " hours)";
    }

    private AttendanceCorrection findCorrectionById(long id) {
        return findCorrectionById(DBConnection.getConnection(), id);
    }

    private AttendanceCorrection findCorrectionById(Connection conn, long id) {
        String sql = "SELECT id, attendance_id, nip, current_clock_in, current_clock_out, current_status, requested_clock_in, requested_clock_out, requested_status, reason, status, requested_at, reviewed_at, reviewed_by FROM attendance_corrections WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapCorrectionRow(rs);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find correction", e);
        }
        return null;
    }

    private AttendanceCorrection mapCorrectionRow(ResultSet rs) throws SQLException {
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

    private String buildAttendanceCorrectionSummary(AttendanceCorrection c) {
        if (c == null) return "";
        StringBuilder sb = new StringBuilder();
        hris.model.Attendance att = attendanceStore.findById(Integer.parseInt(c.getAttendanceId()));
        String date = att != null ? att.getAttendanceDate() : "N/A";
        sb.append("Date ").append(date).append(": ");
        if (c.getCurrentClockIn() != null || c.getRequestedClockIn() != null) {
            sb.append("Clock In ").append(c.getCurrentClockIn()).append(" -> ").append(c.getRequestedClockIn()).append(", ");
        }
        if (c.getCurrentClockOut() != null || c.getRequestedClockOut() != null) {
            sb.append("Clock Out ").append(c.getCurrentClockOut()).append(" -> ").append(c.getRequestedClockOut()).append(", ");
        }
        sb.append("Status ").append(c.getCurrentStatus()).append(" -> ").append(c.getRequestedStatus());
        return sb.toString();
    }

    private String buildLeaveRequestSummary(LeaveRequest leave) {
        if (leave == null) return "";
        return leave.getLeaveType() + " leave: " + leave.getStartDate() + " to " + leave.getEndDate()
                + " (" + (int) leave.getTotalDays() + " days)";
    }

    public void approve(long approvalId, String reviewedByNip, String reviewerNotes) {
        Connection conn = DBConnection.getConnection();
        try {
            conn.setAutoCommit(false);

            ApprovalRequest req = findByIdForUpdate(conn, approvalId);
            if (req == null) {
                throw new IllegalArgumentException("Approval request not found");
            }

            Staff reviewer = loadStaff(conn, reviewedByNip);
            if (reviewer == null) {
                throw new SecurityException("Reviewer not found");
            }

            validateAuthorization(req, reviewer);

            if (!"Pending".equals(req.getStatus())) {
                throw new IllegalStateException("Only Pending requests can be approved");
            }

            String now = LocalDateTime.now().format(DT_FMT);

            String updateSql = "UPDATE approval_requests SET status = 'Approved', reviewed_at = ?, reviewed_by = ?, reviewer_notes = ? WHERE id = ?";
            try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                ps.setTimestamp(1, DBConnection.toSqlTimestamp(now));
                ps.setString(2, reviewedByNip);
                ps.setString(3, reviewerNotes);
                ps.setLong(4, approvalId);
                ps.executeUpdate();
            }

            if (TYPE_ATTENDANCE_CORRECTION.equals(req.getRequestType())) {
                applyAttendanceCorrectionApproval(conn, req.getReferenceId(), reviewedByNip, now);
            } else if (TYPE_LEAVE_REQUEST.equals(req.getRequestType())) {
                leaveStore.applyApproval(conn, req.getReferenceId(), reviewedByNip, now, reviewerNotes);
            } else if (TYPE_OVERTIME_REQUEST.equals(req.getRequestType())) {
                overtimeStore.applyApproval(conn, req.getReferenceId(), reviewedByNip, now, reviewerNotes);
            }

            conn.commit();
        } catch (SQLException e) {
            try { conn.rollback(); } catch (SQLException ignored) {}
            throw new RuntimeException("Failed to approve request", e);
        } finally {
            try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
        }
    }

    public void reject(long approvalId, String reviewedByNip, String reviewerNotes) {
        Connection conn = DBConnection.getConnection();
        try {
            conn.setAutoCommit(false);

            ApprovalRequest req = findByIdForUpdate(conn, approvalId);
            if (req == null) {
                throw new IllegalArgumentException("Approval request not found");
            }

            Staff reviewer = loadStaff(conn, reviewedByNip);
            if (reviewer == null) {
                throw new SecurityException("Reviewer not found");
            }

            validateAuthorization(req, reviewer);

            if (!"Pending".equals(req.getStatus())) {
                throw new IllegalStateException("Only Pending requests can be rejected");
            }

            String now = LocalDateTime.now().format(DT_FMT);

            String updateSql = "UPDATE approval_requests SET status = 'Rejected', reviewed_at = ?, reviewed_by = ?, reviewer_notes = ? WHERE id = ?";
            try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                ps.setTimestamp(1, DBConnection.toSqlTimestamp(now));
                ps.setString(2, reviewedByNip);
                ps.setString(3, reviewerNotes);
                ps.setLong(4, approvalId);
                ps.executeUpdate();
            }

            if (TYPE_ATTENDANCE_CORRECTION.equals(req.getRequestType())) {
                applyAttendanceCorrectionRejection(conn, req.getReferenceId(), reviewedByNip, now);
            } else if (TYPE_LEAVE_REQUEST.equals(req.getRequestType())) {
                leaveStore.applyRejection(conn, req.getReferenceId(), reviewedByNip, now, reviewerNotes);
            } else if (TYPE_OVERTIME_REQUEST.equals(req.getRequestType())) {
                overtimeStore.applyRejection(conn, req.getReferenceId(), reviewedByNip, now, reviewerNotes);
            }

            conn.commit();
        } catch (SQLException e) {
            try { conn.rollback(); } catch (SQLException ignored) {}
            throw new RuntimeException("Failed to reject request", e);
        } finally {
            try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
        }
    }

    public void approveByReference(String requestType, long referenceId, String reviewedByNip, String reviewerNotes) {
        Connection conn = DBConnection.getConnection();
        try {
            conn.setAutoCommit(false);

            Long approvalId = findApprovalIdByReference(conn, requestType, referenceId);
            if (approvalId == null) {
                throw new IllegalArgumentException("Approval request not found for reference");
            }

            ApprovalRequest req = findByIdForUpdate(conn, approvalId);
            if (req == null) {
                throw new IllegalArgumentException("Approval request not found");
            }

            Staff reviewer = loadStaff(conn, reviewedByNip);
            if (reviewer == null) {
                throw new SecurityException("Reviewer not found");
            }

            validateAuthorization(req, reviewer);

            if (!"Pending".equals(req.getStatus())) {
                throw new IllegalStateException("Only Pending requests can be approved");
            }

            String now = LocalDateTime.now().format(DT_FMT);

            String updateSql = "UPDATE approval_requests SET status = 'Approved', reviewed_at = ?, reviewed_by = ?, reviewer_notes = ? WHERE id = ?";
            try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                ps.setTimestamp(1, DBConnection.toSqlTimestamp(now));
                ps.setString(2, reviewedByNip);
                ps.setString(3, reviewerNotes);
                ps.setLong(4, approvalId);
                ps.executeUpdate();
            }

            if (TYPE_ATTENDANCE_CORRECTION.equals(requestType)) {
                applyAttendanceCorrectionApproval(conn, referenceId, reviewedByNip, now);
            } else if (TYPE_LEAVE_REQUEST.equals(requestType)) {
                leaveStore.applyApproval(conn, referenceId, reviewedByNip, now, reviewerNotes);
            } else if (TYPE_OVERTIME_REQUEST.equals(requestType)) {
                overtimeStore.applyApproval(conn, referenceId, reviewedByNip, now, reviewerNotes);
            }

            conn.commit();
        } catch (SQLException e) {
            try { conn.rollback(); } catch (SQLException ignored) {}
            throw new RuntimeException("Failed to approve request by reference", e);
        } finally {
            try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
        }
    }

    public void rejectByReference(String requestType, long referenceId, String reviewedByNip, String reviewerNotes) {
        Connection conn = DBConnection.getConnection();
        try {
            conn.setAutoCommit(false);

            Long approvalId = findApprovalIdByReference(conn, requestType, referenceId);
            if (approvalId == null) {
                throw new IllegalArgumentException("Approval request not found for reference");
            }

            ApprovalRequest req = findByIdForUpdate(conn, approvalId);
            if (req == null) {
                throw new IllegalArgumentException("Approval request not found");
            }

            Staff reviewer = loadStaff(conn, reviewedByNip);
            if (reviewer == null) {
                throw new SecurityException("Reviewer not found");
            }

            validateAuthorization(req, reviewer);

            if (!"Pending".equals(req.getStatus())) {
                throw new IllegalStateException("Only Pending requests can be rejected");
            }

            String now = LocalDateTime.now().format(DT_FMT);

            String updateSql = "UPDATE approval_requests SET status = 'Rejected', reviewed_at = ?, reviewed_by = ?, reviewer_notes = ? WHERE id = ?";
            try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                ps.setTimestamp(1, DBConnection.toSqlTimestamp(now));
                ps.setString(2, reviewedByNip);
                ps.setString(3, reviewerNotes);
                ps.setLong(4, approvalId);
                ps.executeUpdate();
            }

            if (TYPE_ATTENDANCE_CORRECTION.equals(requestType)) {
                applyAttendanceCorrectionRejection(conn, referenceId, reviewedByNip, now);
            } else if (TYPE_LEAVE_REQUEST.equals(requestType)) {
                leaveStore.applyRejection(conn, referenceId, reviewedByNip, now, reviewerNotes);
            } else if (TYPE_OVERTIME_REQUEST.equals(requestType)) {
                overtimeStore.applyRejection(conn, referenceId, reviewedByNip, now, reviewerNotes);
            }

            conn.commit();
        } catch (SQLException e) {
            try { conn.rollback(); } catch (SQLException ignored) {}
            throw new RuntimeException("Failed to reject request by reference", e);
        } finally {
            try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
        }
    }

    private Long findApprovalIdByReference(Connection conn, String requestType, long referenceId) throws SQLException {
        String sql = "SELECT id FROM approval_requests WHERE request_type = ? AND reference_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, requestType);
            ps.setLong(2, referenceId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getLong("id");
                }
            }
        }
        return null;
    }

    private ApprovalRequest findByIdForUpdate(Connection conn, long id) throws SQLException {
        String sql = "SELECT ar.id, ar.request_type, ar.reference_id, ar.requester_nip, requester.full_name AS requester_name, " +
                     "ar.assigned_approver_nip, approver.full_name AS approver_name, ar.status, ar.requested_at, " +
                     "ar.reviewed_at, ar.reviewed_by, reviewer.full_name AS reviewer_name, ar.reviewer_notes " +
                     "FROM approval_requests ar " +
                     "LEFT JOIN staff requester ON ar.requester_nip = requester.nip " +
                     "LEFT JOIN staff approver ON ar.assigned_approver_nip = approver.nip " +
                     "LEFT JOIN staff reviewer ON ar.reviewed_by = reviewer.nip " +
                     "WHERE ar.id = ? FOR UPDATE OF ar";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    private Staff loadStaff(Connection conn, String nip) throws SQLException {
        String sql = "SELECT nip, full_name, position, department, email, phone, hire_date, address, status, gender, birth_date, salary, employment_type, reporting_manager, password_hash, role FROM staff WHERE nip = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nip);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapStaffRow(rs);
                }
            }
        }
        return null;
    }

    private Staff mapStaffRow(ResultSet rs) throws SQLException {
        Staff s = new Staff(rs.getString("nip"), rs.getString("full_name"));
        s.setPosition(rs.getString("position"));
        s.setDepartment(rs.getString("department"));
        s.setEmail(rs.getString("email"));
        s.setPhone(rs.getString("phone"));
        s.setHireDate(rs.getString("hire_date") != null ? rs.getString("hire_date") : "");
        s.setAddress(rs.getString("address"));
        s.setStatus(rs.getString("status"));
        s.setGender(rs.getString("gender"));
        s.setBirthDate(rs.getString("birth_date") != null ? rs.getString("birth_date") : "");
        s.setSalary(rs.getString("salary"));
        s.setEmploymentType(rs.getString("employment_type"));
        s.setReportingManager(rs.getString("reporting_manager"));
        s.setPasswordHash(rs.getString("password_hash"));
        s.setRole(rs.getString("role"));
        return s;
    }

    private void validateAuthorization(ApprovalRequest request, Staff reviewer) {
        boolean isAdmin = "Admin".equals(reviewer.getRole());
        boolean isAssignedManager = reviewer.getNip() != null && reviewer.getNip().equals(request.getAssignedApproverNip());
        boolean isRequester = reviewer.getNip() != null && reviewer.getNip().equals(request.getRequesterNip());

        if (!isAdmin && (!isAssignedManager || isRequester)) {
            throw new SecurityException("Not authorized to review this request");
        }
    }

    private void applyAttendanceCorrectionApproval(Connection conn, long correctionId, String reviewedByNip, String now) throws SQLException {
        String updateCorrectionSql = "UPDATE attendance_corrections SET status = 'Approved', reviewed_at = ?, reviewed_by = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(updateCorrectionSql)) {
            ps.setTimestamp(1, DBConnection.toSqlTimestamp(now));
            ps.setString(2, reviewedByNip);
            ps.setLong(3, correctionId);
            ps.executeUpdate();
        }

        AttendanceCorrection c = findCorrectionById(conn, correctionId);
        if (c != null) {
            String updateAttendanceSql = "UPDATE attendance SET clock_in = ?, clock_out = ?, status = ?, updated_at = CURRENT_TIMESTAMP(0) WHERE id = ?";
            try (PreparedStatement ps = conn.prepareStatement(updateAttendanceSql)) {
                ps.setString(1, c.getRequestedClockIn() != null && !c.getRequestedClockIn().isEmpty() ? c.getRequestedClockIn() : c.getCurrentClockIn());
                ps.setString(2, c.getRequestedClockOut() != null && !c.getRequestedClockOut().isEmpty() ? c.getRequestedClockOut() : c.getCurrentClockOut());
                ps.setString(3, c.getRequestedStatus() != null && !c.getRequestedStatus().isEmpty() ? c.getRequestedStatus() : c.getCurrentStatus());
                ps.setLong(4, Long.parseLong(c.getAttendanceId()));
                ps.executeUpdate();
            }
        }
    }

    private void applyAttendanceCorrectionRejection(Connection conn, long correctionId, String reviewedByNip, String now) throws SQLException {
        String updateCorrectionSql = "UPDATE attendance_corrections SET status = 'Rejected', reviewed_at = ?, reviewed_by = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(updateCorrectionSql)) {
            ps.setTimestamp(1, DBConnection.toSqlTimestamp(now));
            ps.setString(2, reviewedByNip);
            ps.setLong(3, correctionId);
            ps.executeUpdate();
        }
    }

    public int countPendingForUser(Staff user) {
        if (user == null) return 0;
        boolean isAdmin = "Admin".equals(user.getRole());
        Connection conn = DBConnection.getConnection();
        String sql;
        if (isAdmin) {
            sql = "SELECT COUNT(*) FROM approval_requests WHERE status = 'Pending'";
        } else {
            sql = "SELECT COUNT(*) FROM approval_requests WHERE status = 'Pending' AND assigned_approver_nip = ?";
        }
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            if (!isAdmin) {
                ps.setString(1, user.getNip());
            }
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to count pending approvals", e);
        }
        return 0;
    }

    public void reset() {
        DBConnection.assertSafeForReset();
        Connection conn = DBConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM approval_requests")) {
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to reset approval requests", e);
        }
    }
}

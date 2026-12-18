package hris.store;

import hris.model.Attendance;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class AttendanceStore {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public AttendanceStore() {
        this(false);
    }

    protected AttendanceStore(boolean skipSeed) {
        if (!skipSeed) {
            seedIfEmpty();
        }
    }

    private void seedIfEmpty() {
        Connection conn = DBConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM attendance");
             ResultSet rs = ps.executeQuery()) {
            if (rs.next() && rs.getInt(1) > 0) {
                return;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to check attendance table", e);
        }
    }

    public Attendance clockIn(String nip) {
        Attendance today = getTodayRecord(nip);
        if (today != null && today.getClockIn() != null && !today.getClockIn().isEmpty()) {
            throw new IllegalStateException("Already clocked in today");
        }

        String now = LocalTime.now().format(TIME_FMT);
        String status = calculateStatus(now);
        String todayStr = LocalDate.now().format(DATE_FMT);

        if (today == null) {
            Attendance a = new Attendance(nip, todayStr);
            a.setClockIn(now);
            a.setStatus(status);
            add(a);
            return getTodayRecord(nip);
        } else {
            today.setClockIn(now);
            today.setStatus(status);
            update(today);
            return today;
        }
    }

    public Attendance clockOut(String nip) {
        Attendance today = getTodayRecord(nip);
        if (today == null || today.getClockIn() == null || today.getClockIn().isEmpty()) {
            throw new IllegalStateException("Not clocked in today");
        }
        if (today.getClockOut() != null && !today.getClockOut().isEmpty()) {
            throw new IllegalStateException("Already clocked out today");
        }

        String now = LocalTime.now().format(TIME_FMT);
        today.setClockOut(now);

        if (today.getClockIn() != null && !today.getClockIn().isEmpty()) {
            try {
                LocalTime in = LocalTime.parse(today.getClockIn(), TIME_FMT);
                LocalTime out = LocalTime.parse(now, TIME_FMT);
                double hours = Duration.between(in, out).toMinutes() / 60.0;
                today.setWorkHours(String.format("%.1f", hours));
            } catch (Exception e) {
                today.setWorkHours("0.0");
            }
        }

        update(today);
        return today;
    }

    public Attendance getTodayRecord(String nip) {
        String todayStr = LocalDate.now().format(DATE_FMT);
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT id, nip, attendance_date, clock_in, clock_out, status, work_hours, notes FROM attendance WHERE nip = ? AND attendance_date = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nip);
            ps.setDate(2, DBConnection.toSqlDate(todayStr));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to get today's record", e);
        }
        return null;
    }

    public String calculateStatus(String clockInTime) {
        String officeStart = ConfigStore.getInstance().getConfig("office_start_time");
        String toleranceStr = ConfigStore.getInstance().getConfig("late_tolerance_minutes");

        if (officeStart == null || toleranceStr == null) {
            return "Present";
        }

        try {
            LocalTime start = LocalTime.parse(officeStart, TIME_FMT);
            LocalTime actual = LocalTime.parse(clockInTime, TIME_FMT);
            int tolerance = Integer.parseInt(toleranceStr);

            if (actual.isAfter(start.plusMinutes(tolerance))) {
                return "Late";
            }
            return "Present";
        } catch (Exception e) {
            return "Present";
        }
    }

    public void add(Attendance a) {
        Connection conn = DBConnection.getConnection();
        String sql = "INSERT INTO attendance (nip, attendance_date, clock_in, clock_out, status, work_hours, notes) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, a.getNip());
            ps.setDate(2, DBConnection.toSqlDate(a.getAttendanceDate()));
            ps.setString(3, a.getClockIn());
            ps.setString(4, a.getClockOut());
            ps.setString(5, a.getStatus());
            ps.setString(6, a.getWorkHours());
            ps.setString(7, a.getNotes());
            ps.executeUpdate();
        } catch (SQLException e) {
            if (DBConnection.isUniqueViolation(e)) {
                // duplicate NIP + date - silently ignore
                return;
            }
            throw new RuntimeException("Failed to add attendance", e);
        }
    }

    public void update(Attendance a) {
        Connection conn = DBConnection.getConnection();
        String sql = "UPDATE attendance SET nip=?, attendance_date=?, clock_in=?, clock_out=?, status=?, work_hours=?, notes=?, updated_at=CURRENT_TIMESTAMP(0) WHERE id=?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, a.getNip());
            ps.setDate(2, DBConnection.toSqlDate(a.getAttendanceDate()));
            ps.setString(3, a.getClockIn());
            ps.setString(4, a.getClockOut());
            ps.setString(5, a.getStatus());
            ps.setString(6, a.getWorkHours());
            ps.setString(7, a.getNotes());
            ps.setLong(8, Long.parseLong(a.getId()));
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to update attendance", e);
        }
    }

    public void updateById(String id, String clockIn, String clockOut, String status, String workHours, String notes) {
        Connection conn = DBConnection.getConnection();
        String sql = "UPDATE attendance SET clock_in=?, clock_out=?, status=?, work_hours=?, notes=?, updated_at=CURRENT_TIMESTAMP(0) WHERE id=?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, clockIn);
            ps.setString(2, clockOut);
            ps.setString(3, status);
            ps.setString(4, workHours);
            ps.setString(5, notes);
            ps.setLong(6, Long.parseLong(id));
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to update attendance", e);
        }
    }

    public void delete(int id) {
        Connection conn = DBConnection.getConnection();
        String sql = "DELETE FROM attendance WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to delete attendance", e);
        }
    }

    public List<Attendance> getAll() {
        List<Attendance> list = new ArrayList<>();
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT a.id, a.nip, a.attendance_date, a.clock_in, a.clock_out, a.status, a.work_hours, a.notes, s.full_name FROM attendance a LEFT JOIN staff s ON a.nip = s.nip ORDER BY a.attendance_date DESC, a.nip ASC";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Attendance att = mapRow(rs);
                att.setStaffFullName(rs.getString("full_name"));
                list.add(att);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to get all attendance", e);
        }
        return list;
    }

    public List<Attendance> getByNip(String nip) {
        List<Attendance> list = new ArrayList<>();
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT a.id, a.nip, a.attendance_date, a.clock_in, a.clock_out, a.status, a.work_hours, a.notes, s.full_name FROM attendance a LEFT JOIN staff s ON a.nip = s.nip WHERE a.nip = ? ORDER BY a.attendance_date DESC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nip);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Attendance att = mapRow(rs);
                    att.setStaffFullName(rs.getString("full_name"));
                    list.add(att);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to get attendance by NIP", e);
        }
        return list;
    }

    public List<Attendance> getByDateRange(String startDate, String endDate) {
        List<Attendance> list = new ArrayList<>();
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT a.id, a.nip, a.attendance_date, a.clock_in, a.clock_out, a.status, a.work_hours, a.notes, s.full_name FROM attendance a LEFT JOIN staff s ON a.nip = s.nip WHERE a.attendance_date >= ? AND a.attendance_date <= ? ORDER BY a.attendance_date DESC, a.nip ASC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, DBConnection.toSqlDate(startDate));
            ps.setDate(2, DBConnection.toSqlDate(endDate));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Attendance att = mapRow(rs);
                    att.setStaffFullName(rs.getString("full_name"));
                    list.add(att);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to get attendance by date range", e);
        }
        return list;
    }

    public List<Attendance> search(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return getAll();
        }
        String kw = "%" + keyword.trim() + "%";
        List<Attendance> list = new ArrayList<>();
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT a.id, a.nip, a.attendance_date, a.clock_in, a.clock_out, a.status, a.work_hours, a.notes, s.full_name FROM attendance a LEFT JOIN staff s ON a.nip = s.nip WHERE LOWER(a.nip) LIKE ? OR LOWER(COALESCE(s.full_name, '')) LIKE ? OR CAST(a.attendance_date AS TEXT) LIKE ? OR LOWER(COALESCE(a.status, '')) LIKE ? ORDER BY a.attendance_date DESC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, kw.toLowerCase());
            ps.setString(2, kw.toLowerCase());
            ps.setString(3, kw.toLowerCase());
            ps.setString(4, kw.toLowerCase());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Attendance att = mapRow(rs);
                    att.setStaffFullName(rs.getString("full_name"));
                    list.add(att);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to search attendance", e);
        }
        return list;
    }

    public Attendance findById(int id) {
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT a.id, a.nip, a.attendance_date, a.clock_in, a.clock_out, a.status, a.work_hours, a.notes, s.full_name FROM attendance a LEFT JOIN staff s ON a.nip = s.nip WHERE a.id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Attendance att = mapRow(rs);
                    att.setStaffFullName(rs.getString("full_name"));
                    return att;
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find attendance by id", e);
        }
        return null;
    }

    public List<Attendance> getByDateRangeForNip(String startDate, String endDate, String nip) {
        List<Attendance> list = new ArrayList<>();
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT a.id, a.nip, a.attendance_date, a.clock_in, a.clock_out, a.status, a.work_hours, a.notes, s.full_name FROM attendance a LEFT JOIN staff s ON a.nip = s.nip WHERE a.nip = ? AND a.attendance_date >= ? AND a.attendance_date <= ? ORDER BY a.attendance_date DESC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nip);
            ps.setDate(2, DBConnection.toSqlDate(startDate));
            ps.setDate(3, DBConnection.toSqlDate(endDate));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Attendance att = mapRow(rs);
                    att.setStaffFullName(rs.getString("full_name"));
                    list.add(att);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to get attendance by date range for NIP", e);
        }
        return list;
    }

    public List<Attendance> searchByNip(String keyword, String nip) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return getByNip(nip);
        }
        String kw = "%" + keyword.trim() + "%";
        List<Attendance> list = new ArrayList<>();
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT a.id, a.nip, a.attendance_date, a.clock_in, a.clock_out, a.status, a.work_hours, a.notes, s.full_name FROM attendance a LEFT JOIN staff s ON a.nip = s.nip WHERE a.nip = ? AND (CAST(a.attendance_date AS TEXT) LIKE ? OR LOWER(COALESCE(a.status, '')) LIKE ? OR LOWER(COALESCE(a.notes, '')) LIKE ?) ORDER BY a.attendance_date DESC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nip);
            ps.setString(2, kw.toLowerCase());
            ps.setString(3, kw.toLowerCase());
            ps.setString(4, kw.toLowerCase());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Attendance att = mapRow(rs);
                    att.setStaffFullName(rs.getString("full_name"));
                    list.add(att);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to search attendance by NIP", e);
        }
        return list;
    }

    public List<String> getAllNips() {
        List<String> list = new ArrayList<>();
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT nip, full_name FROM staff ORDER BY nip";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(rs.getString("nip") + " - " + rs.getString("full_name"));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to get staff NIPs", e);
        }
        return list;
    }

    public int countTodayByStatus(String status) {
        String todayStr = LocalDate.now().format(DATE_FMT);
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT COUNT(*) FROM attendance WHERE attendance_date = ? AND status = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, DBConnection.toSqlDate(todayStr));
            ps.setString(2, status);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to count today's attendance by status", e);
        }
        return 0;
    }

    public List<Attendance> getRecentToday(int limit) {
        String todayStr = LocalDate.now().format(DATE_FMT);
        List<Attendance> list = new ArrayList<>();
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT a.id, a.nip, a.attendance_date, a.clock_in, a.clock_out, a.status, a.work_hours, a.notes, s.full_name FROM attendance a LEFT JOIN staff s ON a.nip = s.nip WHERE a.attendance_date = ? ORDER BY a.clock_in DESC LIMIT ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, DBConnection.toSqlDate(todayStr));
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Attendance att = mapRow(rs);
                    att.setStaffFullName(rs.getString("full_name"));
                    list.add(att);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to get recent today attendance", e);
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
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM attendance")) {
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to reset attendance table", e);
        }
        seedIfEmpty();
    }

    private Attendance mapRow(ResultSet rs) throws SQLException {
        Attendance a = new Attendance();
        a.setId(String.valueOf(rs.getLong("id")));
        a.setNip(rs.getString("nip"));
        a.setAttendanceDate(rs.getString("attendance_date"));
        a.setClockIn(rs.getString("clock_in"));
        a.setClockOut(rs.getString("clock_out"));
        a.setStatus(rs.getString("status"));
        a.setWorkHours(rs.getString("work_hours"));
        a.setNotes(rs.getString("notes"));
        return a;
    }
}

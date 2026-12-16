package hris.store;

import hris.model.Staff;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.ArrayList;
import java.util.List;

public class StaffStore {

    public StaffStore() {
        this(false);
    }

    protected StaffStore(boolean skipSeed) {
        if (!skipSeed) {
            seedIfEmpty();
        }
    }

    private void seedIfEmpty() {
        Connection conn = DBConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM staff");
             ResultSet rs = ps.executeQuery()) {
            if (rs.next() && rs.getInt(1) > 0) {
                return;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to check staff table", e);
        }

        String sql = "INSERT INTO staff (nip, full_name, position, department, email, phone, hire_date, address, status, gender, birth_date, salary, employment_type, reporting_manager, password_hash, role) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            Object[][] seed = {
                {"EMP001", "John Doe", "Manager", "IT", "john.doe@company.com", "+62811111111", "2020-01-15", "Jl. Sudirman No. 1, Jakarta", "Active", "Male", "1985-06-20", "15000000", "Full-Time", null, hashPassword("password123"), "Admin"},
                {"EMP002", "Jane Smith", "HR Officer", "HR", "jane.smith@company.com", "+62812222222", "2021-03-10", "Jl. Thamrin No. 5, Jakarta", "Active", "Female", "1990-11-05", "12000000", "Full-Time", "EMP001", hashPassword("password123"), "Staff"},
                {"EMP003", "Bob Johnson", "Developer", "IT", "bob.johnson@company.com", "+62813333333", "2022-06-01", "Jl. Kuningan No. 10, Jakarta", "Active", "Male", "1995-02-14", "10000000", "Probation", "EMP001", hashPassword("password123"), "Staff"},
                {"EMP004", "Alice Brown", "Accountant", "Finance", "alice.brown@company.com", "+62814444444", "2023-01-20", "Jl. Gatot Subroto No. 8, Jakarta", "Active", "Female", "1992-08-30", "11000000", "Contract", "EMP001", hashPassword("password123"), "Staff"},
                {"EMP005", "Charlie Lee", "Marketing Lead", "Marketing", "charlie.lee@company.com", "+62815555555", "2021-09-12", "Jl. Casablanca No. 3, Jakarta", "Active", "Male", "1988-04-18", "13000000", "Full-Time", null, hashPassword("password123"), "Staff"}
            };
            for (Object[] row : seed) {
                for (int i = 0; i < row.length; i++) {
                    if (row[i] == null) {
                        ps.setNull(i + 1, java.sql.Types.VARCHAR);
                    } else {
                        ps.setString(i + 1, (String) row[i]);
                    }
                }
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to seed staff table", e);
        }
    }

    public void add(Staff staff) {
        if (staff.getNip() == null || staff.getNip().trim().isEmpty()) {
            throw new IllegalArgumentException("NIP cannot be empty");
        }
        Connection conn = DBConnection.getConnection();
        String sql = "INSERT INTO staff (nip, full_name, position, department, email, phone, hire_date, address, status, gender, birth_date, salary, employment_type, reporting_manager, password_hash, role) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, staff.getNip());
            ps.setString(2, staff.getFullName());
            ps.setString(3, staff.getPosition());
            ps.setString(4, staff.getDepartment());
            ps.setString(5, staff.getEmail());
            ps.setString(6, staff.getPhone());
            setNullableDate(ps, 7, staff.getHireDate());
            ps.setString(8, staff.getAddress());
            ps.setString(9, staff.getStatus());
            ps.setString(10, staff.getGender());
            setNullableDate(ps, 11, staff.getBirthDate());
            ps.setString(12, staff.getSalary());
            ps.setString(13, staff.getEmploymentType());
            ps.setString(14, staff.getReportingManager());
            ps.setString(15, staff.getPasswordHash());
            ps.setString(16, staff.getRole());
            ps.executeUpdate();
        } catch (SQLIntegrityConstraintViolationException e) {
            // duplicate NIP - silently ignore (same as current behavior)
        } catch (SQLException e) {
            throw new RuntimeException("Failed to add staff", e);
        }
    }

    public void update(Staff updated) {
        Connection conn = DBConnection.getConnection();
        String sql = "UPDATE staff SET full_name=?, position=?, department=?, email=?, phone=?, hire_date=?, address=?, status=?, gender=?, birth_date=?, salary=?, employment_type=?, reporting_manager=?, role=? WHERE nip=?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, updated.getFullName());
            ps.setString(2, updated.getPosition());
            ps.setString(3, updated.getDepartment());
            ps.setString(4, updated.getEmail());
            ps.setString(5, updated.getPhone());
            setNullableDate(ps, 6, updated.getHireDate());
            ps.setString(7, updated.getAddress());
            ps.setString(8, updated.getStatus());
            ps.setString(9, updated.getGender());
            setNullableDate(ps, 10, updated.getBirthDate());
            ps.setString(11, updated.getSalary());
            ps.setString(12, updated.getEmploymentType());
            ps.setString(13, updated.getReportingManager());
            ps.setString(14, updated.getRole());
            ps.setString(15, updated.getNip());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to update staff", e);
        }
    }

    public void updatePassword(String nip, String plainPassword) {
        Connection conn = DBConnection.getConnection();
        String sql = "UPDATE staff SET password_hash=? WHERE nip=?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, hashPassword(plainPassword));
            ps.setString(2, nip);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to update password", e);
        }
    }

    public Staff findByEmail(String email) {
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT nip, full_name, position, department, email, phone, hire_date, address, status, gender, birth_date, salary, employment_type, reporting_manager, password_hash, role FROM staff WHERE email=?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find staff by email", e);
        }
        return null;
    }

    public Staff findByNip(String nip) {
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT nip, full_name, position, department, email, phone, hire_date, address, status, gender, birth_date, salary, employment_type, reporting_manager, password_hash, role FROM staff WHERE nip=?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nip);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find staff by NIP", e);
        }
        return null;
    }

    public void delete(String nip) {
        Connection conn = DBConnection.getConnection();
        String sql = "DELETE FROM staff WHERE nip = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nip);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to delete staff", e);
        }
    }

    public List<Staff> getAll() {
        List<Staff> list = new ArrayList<>();
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT nip, full_name, position, department, email, phone, hire_date, address, status, gender, birth_date, salary, employment_type, reporting_manager, password_hash, role FROM staff";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to get all staff", e);
        }
        return list;
    }

    public List<Staff> search(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return getAll();
        }
        String kw = "%" + keyword.trim() + "%";
        List<Staff> list = new ArrayList<>();
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT nip, full_name, position, department, email, phone, hire_date, address, status, gender, birth_date, salary, employment_type, reporting_manager, password_hash, role FROM staff WHERE LOWER(nip) LIKE ? OR LOWER(full_name) LIKE ? OR LOWER(department) LIKE ? OR LOWER(position) LIKE ? OR LOWER(email) LIKE ? OR LOWER(role) LIKE ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, kw.toLowerCase());
            ps.setString(2, kw.toLowerCase());
            ps.setString(3, kw.toLowerCase());
            ps.setString(4, kw.toLowerCase());
            ps.setString(5, kw.toLowerCase());
            ps.setString(6, kw.toLowerCase());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to search staff", e);
        }
        return list;
    }

    public int countAll() {
        Connection conn = DBConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM staff");
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to count staff", e);
        }
        return 0;
    }

    public int countActive() {
        Connection conn = DBConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM staff WHERE status = 'Active'");
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to count active staff", e);
        }
        return 0;
    }

    public List<Staff> getStaffList() {
        return getAll();
    }

    public void reset() {
        Connection conn = DBConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM staff")) {
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to reset staff table", e);
        }
        seedIfEmpty();
    }

    private Staff mapRow(ResultSet rs) throws SQLException {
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

    private void setNullableDate(PreparedStatement ps, int index, String dateStr) throws SQLException {
        if (dateStr == null || dateStr.isEmpty()) {
            ps.setNull(index, java.sql.Types.DATE);
        } else {
            ps.setString(index, dateStr);
        }
    }

    public static String hashPassword(String plain) {
        if (plain == null) return null;
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(plain.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException("Failed to hash password", e);
        }
    }
}

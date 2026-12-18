package hris.store;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class MasterDataStore {

    private static final Set<String> SYSTEM_CATEGORIES = new HashSet<>(Arrays.asList(
        "Roles", "Attendance Statuses", "Correction Statuses", "Leave Statuses", "Overtime Statuses"
    ));

    private static MasterDataStore instance;

    private MasterDataStore() {
        seedIfEmpty();
    }

    public static MasterDataStore getInstance() {
        if (instance == null) {
            instance = new MasterDataStore();
        }
        return instance;
    }

    private void seedIfEmpty() {
        Connection conn = DBConnection.getConnection();
        boolean tableEmpty;
        try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM master_data");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            tableEmpty = rs.getInt(1) == 0;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to check master_data table", e);
        }

        if (tableEmpty) {
            seedCategory("Positions", "Manager", "Finance Officer", "Legal & Compliance Specialist", "Tax Specialist", "Operations Lead", "HR Officer", "Staff", "Director");
            seedCategory("Departments", "Operations", "Finance", "Legal", "Tax", "HR", "Marketing");
            seedCategory("Statuses", "Active", "Inactive");
            seedCategory("Genders", "Male", "Female");
            seedCategory("Employment Types", "Full-Time", "Part-Time", "Probation", "Contract", "Intern");
            seedCategory("Roles", "Admin", "Staff");
            seedCategory("Attendance Statuses", "Present", "Late", "Absent", "Leave");
            seedCategory("Correction Statuses", "Pending", "Approved", "Rejected");
        }

        seedCategoryIfMissing("Leave Types", "Annual", "Sick", "Unpaid");
        seedCategoryIfMissing("Leave Statuses", "Pending", "Approved", "Rejected", "Cancelled");
        seedCategoryIfMissing("Overtime Statuses", "Pending", "Approved", "Rejected", "Cancelled");
    }

    private void seedCategory(String category, String... values) {
        Connection conn = DBConnection.getConnection();
        String sql = "INSERT INTO master_data (category, value, sort_order) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) {
                ps.setString(1, category);
                ps.setString(2, values[i]);
                ps.setInt(3, i);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to seed master_data", e);
        }
    }

    private void seedCategoryIfMissing(String category, String... values) {
        Connection conn = DBConnection.getConnection();
        String checkSql = "SELECT COUNT(*) FROM master_data WHERE category = ? AND value = ?";
        String insertSql = "INSERT INTO master_data (category, value, sort_order) VALUES (?, ?, ?)";
        try (PreparedStatement checkPs = conn.prepareStatement(checkSql);
             PreparedStatement insertPs = conn.prepareStatement(insertSql)) {
            for (int i = 0; i < values.length; i++) {
                checkPs.setString(1, category);
                checkPs.setString(2, values[i]);
                try (ResultSet rs = checkPs.executeQuery()) {
                    rs.next();
                    if (rs.getInt(1) == 0) {
                        int maxSort = 0;
                        String maxSql = "SELECT COALESCE(MAX(sort_order), -1) + 1 FROM master_data WHERE category = ?";
                        try (PreparedStatement maxPs = conn.prepareStatement(maxSql)) {
                            maxPs.setString(1, category);
                            try (ResultSet maxRs = maxPs.executeQuery()) {
                                if (maxRs.next()) {
                                    maxSort = maxRs.getInt(1);
                                }
                            }
                        }
                        insertPs.setString(1, category);
                        insertPs.setString(2, values[i]);
                        insertPs.setInt(3, maxSort + i);
                        insertPs.executeUpdate();
                    }
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to seed missing master_data category", e);
        }
    }

    public List<String> getCategoryNames() {
        List<String> list = new ArrayList<>();
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT category FROM master_data GROUP BY category ORDER BY MIN(id)";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(rs.getString("category"));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to get category names", e);
        }
        return list;
    }

    public List<String> getEditableCategoryNames() {
        return getCategoryNames().stream()
            .filter(cat -> !SYSTEM_CATEGORIES.contains(cat))
            .collect(Collectors.toList());
    }

    public List<String> getItems(String category) {
        List<String> list = new ArrayList<>();
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT value FROM master_data WHERE category = ? ORDER BY sort_order";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, category);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(rs.getString("value"));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to get items", e);
        }
        return list;
    }

    public void addItem(String category, String value) {
        if (value == null || value.trim().isEmpty()) {
            return;
        }
        Connection conn = DBConnection.getConnection();
        String maxSortSql = "SELECT COALESCE(MAX(sort_order), -1) + 1 FROM master_data WHERE category = ?";
        String insertSql = "INSERT INTO master_data (category, value, sort_order) VALUES (?, ?, ?)";
        try {
            int nextOrder;
            try (PreparedStatement ps = conn.prepareStatement(maxSortSql)) {
                ps.setString(1, category);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    nextOrder = rs.getInt(1);
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
                ps.setString(1, category);
                ps.setString(2, value.trim());
                ps.setInt(3, nextOrder);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            if (DBConnection.isUniqueViolation(e)) {
                // duplicate - silently ignore
                return;
            }
            throw new RuntimeException("Failed to add master data item", e);
        }
    }

    public void updateItem(String category, String oldValue, String newValue) {
        if (oldValue == null || newValue == null || newValue.trim().isEmpty()) {
            return;
        }
        Connection conn = DBConnection.getConnection();
        String sql = "UPDATE master_data SET value = ? WHERE category = ? AND value = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newValue.trim());
            ps.setString(2, category);
            ps.setString(3, oldValue.trim());
            int affected = ps.executeUpdate();
            // If affected == 0, the oldValue didn't exist — same as original no-op behavior
        } catch (SQLException e) {
            if (DBConnection.isUniqueViolation(e)) {
                // duplicate - silently ignore (reject rename to existing value)
                return;
            }
            throw new RuntimeException("Failed to update master data item", e);
        }
    }

    public void deleteItem(String category, String value) {
        if (value == null) {
            return;
        }
        Connection conn = DBConnection.getConnection();
        String sql = "DELETE FROM master_data WHERE category = ? AND value = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, category);
            ps.setString(2, value.trim());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to delete master data item", e);
        }
    }

    public void reset() {
        DBConnection.assertSafeForReset();
        Connection conn = DBConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM master_data")) {
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to reset master_data", e);
        }
        seedIfEmpty();
    }
}
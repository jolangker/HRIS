package hris.store;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

public class ConfigStore {

    private static ConfigStore instance;

    private ConfigStore() {
        seedIfEmpty();
    }

    public static ConfigStore getInstance() {
        if (instance == null) {
            instance = new ConfigStore();
        }
        return instance;
    }

    public void seedIfEmpty() {
        Connection conn = DBConnection.getConnection();
        String sql = "INSERT INTO config (config_key, config_value) VALUES (?, ?) ON CONFLICT (config_key) DO NOTHING";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, "office_start_time");
            ps.setString(2, "08:00");
            ps.executeUpdate();
            ps.setString(1, "late_tolerance_minutes");
            ps.setString(2, "15");
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to seed config", e);
        }
    }

    public String getConfig(String key) {
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT config_value FROM config WHERE config_key = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, key);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("config_value");
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to read config", e);
        }
        return null;
    }

    public void setConfig(String key, String value) {
        Connection conn = DBConnection.getConnection();
        String sql = "INSERT INTO config (config_key, config_value) VALUES (?, ?) ON CONFLICT (config_key) DO UPDATE SET config_value = EXCLUDED.config_value";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, key);
            ps.setString(2, value);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to set config", e);
        }
    }

    public Map<String, String> getAllConfig() {
        Map<String, String> all = new HashMap<>();
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT config_key, config_value FROM config";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                all.put(rs.getString("config_key"), rs.getString("config_value"));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to get all config", e);
        }
        return all;
    }

    public void reset() {
        DBConnection.assertSafeForReset();
        Connection conn = DBConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM config")) {
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to reset config", e);
        }
        seedIfEmpty();
    }
}

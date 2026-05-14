package hris.store;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class DBConnection {

    private static Connection connection;
    private static final String HOST = "jdbc:mysql://localhost:3306/";
    private static final String DB_NAME = "hris_db";
    private static final String URL = HOST + DB_NAME;
    private static final String USER = "root";
    private static final String PASSWORD = "";

    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new RuntimeException("MySQL JDBC driver not found", e);
        }
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                if (connection != null && !connection.isClosed()) {
                    connection.close();
                }
            } catch (SQLException ignored) {
            }
        }));
    }

    public static Connection getConnection() {
        if (connection == null) {
            try {
                initDatabase();
                connection = DriverManager.getConnection(URL, USER, PASSWORD);
            } catch (SQLException e) {
                throw new RuntimeException("Failed to connect to MySQL", e);
            }
        }
        try {
            if (connection.isClosed()) {
                connection = DriverManager.getConnection(URL, USER, PASSWORD);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to reconnect to MySQL", e);
        }
        return connection;
    }

    private static void initDatabase() throws SQLException {
        try (Connection rootConn = DriverManager.getConnection(HOST, USER, PASSWORD);
             Statement stmt = rootConn.createStatement()) {
            stmt.executeUpdate("CREATE DATABASE IF NOT EXISTS " + DB_NAME
                    + " DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci");
        }

        try (Connection dbConn = DriverManager.getConnection(URL, USER, PASSWORD);
             Statement stmt = dbConn.createStatement()) {
            stmt.executeUpdate(
                "CREATE TABLE IF NOT EXISTS staff (" +
                "  id                BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY," +
                "  nip               VARCHAR(20)  NOT NULL UNIQUE," +
                "  full_name         VARCHAR(100) NOT NULL," +
                "  position          VARCHAR(50)," +
                "  department        VARCHAR(50)," +
                "  email             VARCHAR(100)," +
                "  phone             VARCHAR(30)," +
                "  hire_date         DATE," +
                "  address           TEXT," +
                "  status            VARCHAR(30)," +
                "  gender            VARCHAR(10)," +
                "  birth_date        DATE," +
                "  salary            VARCHAR(30)," +
                "  employment_type   VARCHAR(30)," +
                "  reporting_manager VARCHAR(20)," +
                "  password_hash     VARCHAR(255)," +
                "  role              VARCHAR(20)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci"
            );

            // Backward-compatible migration: remove username, add auth columns and email unique
            try {
                stmt.executeUpdate("ALTER TABLE staff DROP COLUMN username");
            } catch (SQLException ignored) { /* column may not exist */ }
            try {
                stmt.executeUpdate("ALTER TABLE staff ADD COLUMN password_hash VARCHAR(255) AFTER reporting_manager");
            } catch (SQLException ignored) { /* column likely exists */ }
            try {
                stmt.executeUpdate("ALTER TABLE staff ADD COLUMN role VARCHAR(20) AFTER password_hash");
            } catch (SQLException ignored) { /* column likely exists */ }
            try {
                stmt.executeUpdate("ALTER TABLE staff ADD UNIQUE KEY uq_staff_email (email)");
            } catch (SQLException ignored) { /* key likely exists */ }

            stmt.executeUpdate(
                "CREATE TABLE IF NOT EXISTS master_data (" +
                "  id         BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY," +
                "  category   VARCHAR(50)  NOT NULL," +
                "  value      VARCHAR(100) NOT NULL," +
                "  sort_order INT          NOT NULL DEFAULT 0," +
                "  UNIQUE KEY uq_category_value (category, value)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci"
            );

            stmt.executeUpdate(
                "CREATE TABLE IF NOT EXISTS config (" +
                "  config_key   VARCHAR(100) PRIMARY KEY," +
                "  config_value VARCHAR(255) NOT NULL" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci"
            );

            stmt.executeUpdate(
                "CREATE TABLE IF NOT EXISTS attendance (" +
                "  id               BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY," +
                "  nip              VARCHAR(50)    NOT NULL," +
                "  attendance_date  DATE           NOT NULL," +
                "  clock_in         VARCHAR(10)," +
                "  clock_out        VARCHAR(10)," +
                "  status           VARCHAR(50)," +
                "  work_hours       VARCHAR(10)," +
                "  notes            TEXT," +
                "  created_at       TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                "  updated_at       TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP," +
                "  UNIQUE KEY uk_attendance (nip, attendance_date)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci"
            );

            // Backward-compatible migration for attendance table
            try {
                stmt.executeUpdate("ALTER TABLE attendance ADD COLUMN attendance_date DATE AFTER nip");
            } catch (SQLException ignored) { }
            try {
                stmt.executeUpdate("ALTER TABLE attendance ADD COLUMN clock_in VARCHAR(10) AFTER attendance_date");
            } catch (SQLException ignored) { }
            try {
                stmt.executeUpdate("ALTER TABLE attendance ADD COLUMN clock_out VARCHAR(10) AFTER clock_in");
            } catch (SQLException ignored) { }
            try {
                stmt.executeUpdate("ALTER TABLE attendance ADD COLUMN status VARCHAR(50) AFTER clock_out");
            } catch (SQLException ignored) { }
            try {
                stmt.executeUpdate("ALTER TABLE attendance ADD COLUMN work_hours VARCHAR(10) AFTER status");
            } catch (SQLException ignored) { }
            try {
                stmt.executeUpdate("ALTER TABLE attendance ADD COLUMN notes TEXT AFTER work_hours");
            } catch (SQLException ignored) { }
            try {
                stmt.executeUpdate("ALTER TABLE attendance ADD COLUMN created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP AFTER notes");
            } catch (SQLException ignored) { }
            try {
                stmt.executeUpdate("ALTER TABLE attendance ADD COLUMN updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP AFTER created_at");
            } catch (SQLException ignored) { }
            try {
                stmt.executeUpdate("ALTER TABLE attendance ADD UNIQUE KEY uk_attendance (nip, attendance_date)");
            } catch (SQLException ignored) { }

            stmt.executeUpdate(
                "CREATE TABLE IF NOT EXISTS attendance_corrections (" +
                "  id                 BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY," +
                "  attendance_id      BIGINT UNSIGNED NOT NULL," +
                "  nip                VARCHAR(50)     NOT NULL," +
                "  current_clock_in   VARCHAR(10)," +
                "  current_clock_out  VARCHAR(10)," +
                "  current_status     VARCHAR(50)," +
                "  requested_clock_in VARCHAR(10)," +
                "  requested_clock_out VARCHAR(10)," +
                "  requested_status   VARCHAR(50)," +
                "  reason             TEXT            NOT NULL," +
                "  status             VARCHAR(50)     DEFAULT 'Pending'," +
                "  requested_at       TIMESTAMP       DEFAULT CURRENT_TIMESTAMP," +
                "  reviewed_at        TIMESTAMP       NULL," +
                "  reviewed_by        VARCHAR(50)     NULL" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci"
            );

            stmt.executeUpdate(
                "CREATE TABLE IF NOT EXISTS approval_requests (" +
                "  id                    BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY," +
                "  request_type          VARCHAR(50)  NOT NULL," +
                "  reference_id          BIGINT UNSIGNED NOT NULL," +
                "  requester_nip         VARCHAR(50)  NOT NULL," +
                "  assigned_approver_nip VARCHAR(50)  NULL," +
                "  status                VARCHAR(50)  NOT NULL DEFAULT 'Pending'," +
                "  requested_at          TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                "  reviewed_at           TIMESTAMP NULL," +
                "  reviewed_by           VARCHAR(50) NULL," +
                "  reviewer_notes        TEXT NULL," +
                "  INDEX idx_approval_status (status)," +
                "  INDEX idx_approval_requester (requester_nip)," +
                "  INDEX idx_approval_assignee (assigned_approver_nip)," +
                "  UNIQUE KEY uq_approval_reference (request_type, reference_id)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci"
            );

            stmt.executeUpdate(
                "CREATE TABLE IF NOT EXISTS leave_requests (" +
                "  id           BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY," +
                "  nip          VARCHAR(50)  NOT NULL," +
                "  leave_type   VARCHAR(50)  NOT NULL," +
                "  start_date   DATE         NOT NULL," +
                "  end_date     DATE         NOT NULL," +
                "  total_days   DECIMAL(5,2) NOT NULL," +
                "  reason       TEXT         NOT NULL," +
                "  status       VARCHAR(50)  NOT NULL DEFAULT 'Pending'," +
                "  requested_at TIMESTAMP    DEFAULT CURRENT_TIMESTAMP," +
                "  reviewed_at  TIMESTAMP    NULL," +
                "  reviewed_by  VARCHAR(50)  NULL," +
                "  reviewer_notes TEXT      NULL," +
                "  created_at   TIMESTAMP    DEFAULT CURRENT_TIMESTAMP," +
                "  updated_at   TIMESTAMP    DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP," +
                "  INDEX idx_leave_requests_nip (nip)," +
                "  INDEX idx_leave_requests_status (status)," +
                "  INDEX idx_leave_requests_dates (start_date, end_date)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci"
            );

            stmt.executeUpdate(
                "CREATE TABLE IF NOT EXISTS leave_balances (" +
                "  id                BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY," +
                "  nip               VARCHAR(50)  NOT NULL," +
                "  leave_type        VARCHAR(50)  NOT NULL," +
                "  year              INT          NOT NULL," +
                "  entitlement_days  DECIMAL(5,2) NOT NULL DEFAULT 0," +
                "  used_days         DECIMAL(5,2) NOT NULL DEFAULT 0," +
                "  pending_days      DECIMAL(5,2) NOT NULL DEFAULT 0," +
                "  created_at        TIMESTAMP    DEFAULT CURRENT_TIMESTAMP," +
                "  updated_at        TIMESTAMP    DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP," +
                "  UNIQUE KEY uq_leave_balance (nip, leave_type, year)," +
                "  INDEX idx_leave_balance_nip_year (nip, year)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci"
            );

            // Backward-compatible migration for leave_requests table
            try {
                stmt.executeUpdate("ALTER TABLE leave_requests ADD COLUMN total_days DECIMAL(5,2) NOT NULL DEFAULT 0 AFTER end_date");
            } catch (SQLException ignored) { }
            try {
                stmt.executeUpdate("ALTER TABLE leave_requests ADD COLUMN requested_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP AFTER status");
            } catch (SQLException ignored) { }
            try {
                stmt.executeUpdate("ALTER TABLE leave_requests ADD COLUMN reviewed_at TIMESTAMP NULL AFTER requested_at");
            } catch (SQLException ignored) { }
            try {
                stmt.executeUpdate("ALTER TABLE leave_requests ADD COLUMN reviewed_by VARCHAR(50) NULL AFTER reviewed_at");
            } catch (SQLException ignored) { }
            try {
                stmt.executeUpdate("ALTER TABLE leave_requests ADD COLUMN reviewer_notes TEXT NULL AFTER reviewed_by");
            } catch (SQLException ignored) { }
            try {
                stmt.executeUpdate("ALTER TABLE leave_requests ADD COLUMN created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP AFTER reviewer_notes");
            } catch (SQLException ignored) { }
            try {
                stmt.executeUpdate("ALTER TABLE leave_requests ADD COLUMN updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP AFTER created_at");
            } catch (SQLException ignored) { }
            try {
                stmt.executeUpdate("ALTER TABLE leave_requests ADD INDEX idx_leave_requests_nip (nip)");
            } catch (SQLException ignored) { }
            try {
                stmt.executeUpdate("ALTER TABLE leave_requests ADD INDEX idx_leave_requests_status (status)");
            } catch (SQLException ignored) { }
            try {
                stmt.executeUpdate("ALTER TABLE leave_requests ADD INDEX idx_leave_requests_dates (start_date, end_date)");
            } catch (SQLException ignored) { }

            // Backward-compatible migration for leave_balances table
            try {
                stmt.executeUpdate("ALTER TABLE leave_balances ADD UNIQUE KEY uq_leave_balance (nip, leave_type, year)");
            } catch (SQLException ignored) { }
            try {
                stmt.executeUpdate("ALTER TABLE leave_balances ADD INDEX idx_leave_balance_nip_year (nip, year)");
            } catch (SQLException ignored) { }

            stmt.executeUpdate(
                "CREATE TABLE IF NOT EXISTS overtime_requests (" +
                "  id                BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY," +
                "  nip               VARCHAR(50)     NOT NULL," +
                "  overtime_date     DATE            NOT NULL," +
                "  start_time        VARCHAR(10)     NOT NULL," +
                "  end_time          VARCHAR(10)     NOT NULL," +
                "  duration_hours    DECIMAL(5,2)    NOT NULL," +
                "  reason            TEXT            NOT NULL," +
                "  status            VARCHAR(50)     NOT NULL DEFAULT 'Pending'," +
                "  requested_at      TIMESTAMP       DEFAULT CURRENT_TIMESTAMP," +
                "  reviewed_at       TIMESTAMP       NULL," +
                "  reviewed_by       VARCHAR(50)     NULL," +
                "  reviewer_notes    TEXT            NULL," +
                "  created_at        TIMESTAMP       DEFAULT CURRENT_TIMESTAMP," +
                "  updated_at        TIMESTAMP       DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP," +
                "  INDEX idx_overtime_requests_nip (nip)," +
                "  INDEX idx_overtime_requests_status (status)," +
                "  INDEX idx_overtime_requests_date (overtime_date)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci"
            );

            // Backward-compatible migrations for overtime_requests table
            // Clean up pre-existing incompatible columns
            try {
                stmt.executeUpdate("ALTER TABLE overtime_requests DROP COLUMN ot_date");
            } catch (SQLException ignored) { }
            try {
                stmt.executeUpdate("ALTER TABLE overtime_requests DROP COLUMN approved_by");
            } catch (SQLException ignored) { }
            try {
                stmt.executeUpdate("ALTER TABLE overtime_requests MODIFY COLUMN start_time VARCHAR(10) NOT NULL");
            } catch (SQLException ignored) { }
            try {
                stmt.executeUpdate("ALTER TABLE overtime_requests MODIFY COLUMN end_time VARCHAR(10) NOT NULL");
            } catch (SQLException ignored) { }
            try {
                stmt.executeUpdate("ALTER TABLE overtime_requests MODIFY COLUMN status VARCHAR(50) NOT NULL DEFAULT 'Pending'");
            } catch (SQLException ignored) { }
            try {
                stmt.executeUpdate("ALTER TABLE overtime_requests MODIFY COLUMN nip VARCHAR(50) NOT NULL");
            } catch (SQLException ignored) { }
            try {
                stmt.executeUpdate("ALTER TABLE overtime_requests MODIFY COLUMN overtime_date DATE NOT NULL");
            } catch (SQLException ignored) { }
            try {
                stmt.executeUpdate("ALTER TABLE overtime_requests ADD COLUMN requested_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP AFTER status");
            } catch (SQLException ignored) { }
            try {
                stmt.executeUpdate("ALTER TABLE overtime_requests ADD COLUMN reviewed_at TIMESTAMP NULL AFTER requested_at");
            } catch (SQLException ignored) { }
            try {
                stmt.executeUpdate("ALTER TABLE overtime_requests ADD COLUMN reviewed_by VARCHAR(50) NULL AFTER reviewed_at");
            } catch (SQLException ignored) { }
            try {
                stmt.executeUpdate("ALTER TABLE overtime_requests ADD COLUMN reviewer_notes TEXT NULL AFTER reviewed_by");
            } catch (SQLException ignored) { }
            try {
                stmt.executeUpdate("ALTER TABLE overtime_requests ADD COLUMN created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP AFTER reviewer_notes");
            } catch (SQLException ignored) { }
            try {
                stmt.executeUpdate("ALTER TABLE overtime_requests ADD COLUMN updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP AFTER created_at");
            } catch (SQLException ignored) { }
            try {
                stmt.executeUpdate("ALTER TABLE overtime_requests ADD INDEX idx_overtime_requests_nip (nip)");
            } catch (SQLException ignored) { }
            try {
                stmt.executeUpdate("ALTER TABLE overtime_requests ADD INDEX idx_overtime_requests_status (status)");
            } catch (SQLException ignored) { }
            try {
                stmt.executeUpdate("ALTER TABLE overtime_requests ADD INDEX idx_overtime_requests_date (overtime_date)");
            } catch (SQLException ignored) { }
        }
    }
}
package hris.store;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.Date;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DBConnection {

    public static final String ENV_DEV = "dev";
    public static final String ENV_PROD = "prod";

    private static final long IDLE_VALIDATION_THRESHOLD_MS = 30_000L;

    private static Connection connection;
    private static boolean initialized = false;
    private static long lastActivityMs = 0L;
    private static String cachedEnv;
    private static ConnectionConfig cachedConfig;

    static {
        try {
            Class.forName("org.postgresql.Driver");
        } catch (ClassNotFoundException e) {
            throw new RuntimeException("PostgreSQL JDBC driver not found", e);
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

    public static synchronized Connection getConnection() {
        try {
            if (connection == null || connection.isClosed()) {
                connection = openConnection();
                if (!initialized) {
                    initDatabase(connection);
                    initialized = true;
                }
            } else if (shouldValidateConnection(connection)) {
                if (!isConnectionAlive(connection)) {
                    closeQuietly(connection);
                    connection = openConnection();
                }
            }
            lastActivityMs = System.currentTimeMillis();
            return connection;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to connect to Neon PostgreSQL database: " + e.getMessage(), e);
        }
    }

    private static boolean shouldValidateConnection(Connection conn) {
        try {
            if (!conn.getAutoCommit()) {
                return false;
            }
        } catch (SQLException e) {
            return true;
        }
        return (System.currentTimeMillis() - lastActivityMs) >= IDLE_VALIDATION_THRESHOLD_MS;
    }

    private static boolean isConnectionAlive(Connection conn) {
        try {
            return conn.isValid(3);
        } catch (SQLException e) {
            return false;
        }
    }

    private static void closeQuietly(Connection conn) {
        if (conn == null) return;
        try {
            conn.close();
        } catch (SQLException ignored) {
        }
    }

    private static Connection openConnection() throws SQLException {
        ConnectionConfig cfg = resolveConfig();
        if (cfg.user != null && !cfg.user.isEmpty()) {
            return DriverManager.getConnection(cfg.jdbcUrl, cfg.user, cfg.password != null ? cfg.password : "");
        }
        return DriverManager.getConnection(cfg.jdbcUrl);
    }

    public static synchronized String getActiveEnv() {
        if (cachedEnv != null) {
            return cachedEnv;
        }
        Map<String, String> baseEnv = readEnvFile(".env");
        String rawEnv = firstNonBlank(
                System.getProperty("app.env"),
                System.getenv("APP_ENV"),
                baseEnv.get("APP_ENV"),
                ENV_DEV
        );
        String normalized = rawEnv.toLowerCase();
        if (!ENV_DEV.equals(normalized) && !ENV_PROD.equals(normalized)) {
            throw new IllegalStateException(
                    "Invalid APP_ENV '" + rawEnv + "'. Expected '" + ENV_DEV + "' or '" + ENV_PROD + "'.");
        }
        cachedEnv = normalized;
        return cachedEnv;
    }

    public static boolean isProd() {
        return ENV_PROD.equals(getActiveEnv());
    }

    public static boolean isDev() {
        return ENV_DEV.equals(getActiveEnv());
    }

    public static void assertSafeForReset() {
        if (isProd() && !"true".equalsIgnoreCase(System.getProperty("allow.prod.reset"))) {
            throw new IllegalStateException(
                    "Refusing to run store.reset() while APP_ENV=prod to protect production data. "
                            + "Switch to APP_ENV=dev (-Dapp.env=dev) before running tests.");
        }
    }

    private static ConnectionConfig resolveConfig() {
        if (cachedConfig != null) {
            return cachedConfig;
        }

        String env = getActiveEnv();
        String envSuffix = env.toUpperCase();
        String envFileName = ".env." + env;

        Map<String, String> envSpecificFile = readEnvFile(envFileName);
        Map<String, String> baseFile = readEnvFile(".env");
        Map<String, String> propsFile = readEnvFile("db.properties");

        String rawUrl = firstNonBlank(
                System.getProperty("database.url"),
                System.getenv("DATABASE_URL"),
                System.getenv("DATABASE_URL_" + envSuffix),
                envSpecificFile.get("DATABASE_URL"),
                baseFile.get("DATABASE_URL_" + envSuffix),
                baseFile.get("DATABASE_URL"),
                envSpecificFile.get("DB_URL"),
                baseFile.get("DB_URL"),
                propsFile.get("DATABASE_URL"),
                propsFile.get("DB_URL")
        );

        if (rawUrl == null) {
            throw new IllegalStateException(
                    "DATABASE_URL is not configured for APP_ENV=" + env + ". "
                            + "Create " + envFileName + " in the project root (see " + envFileName + ".example) "
                            + "or set DATABASE_URL / DATABASE_URL_" + envSuffix + ".");
        }

        String fallbackUser = firstNonBlank(
                System.getProperty("db.user"),
                System.getenv("DB_USER"),
                envSpecificFile.get("DB_USER"),
                baseFile.get("DB_USER"),
                propsFile.get("DB_USER")
        );
        String fallbackPassword = firstNonBlank(
                System.getProperty("db.password"),
                System.getenv("DB_PASSWORD"),
                envSpecificFile.get("DB_PASSWORD"),
                baseFile.get("DB_PASSWORD"),
                propsFile.get("DB_PASSWORD")
        );

        cachedConfig = parseConnectionUrl(rawUrl.trim(), fallbackUser, fallbackPassword);
        return cachedConfig;
    }

    static ConnectionConfig parseConnectionUrl(String rawUrl, String fallbackUser, String fallbackPassword) {
        if (rawUrl.startsWith("jdbc:postgresql://")) {
            String normalized = normalizeJdbcUrl(rawUrl);
            return new ConnectionConfig(normalized, fallbackUser, fallbackPassword);
        }

        String uriString = rawUrl;
        if (uriString.startsWith("postgres://")) {
            uriString = "postgresql://" + uriString.substring("postgres://".length());
        }
        if (!uriString.startsWith("postgresql://")) {
            throw new IllegalArgumentException(
                    "Unsupported DATABASE_URL scheme. Expected postgresql:// or jdbc:postgresql://");
        }

        URI uri = URI.create(uriString);
        String user = fallbackUser;
        String password = fallbackPassword;
        String rawUserInfo = uri.getRawUserInfo();
        if (rawUserInfo != null && !rawUserInfo.isEmpty()) {
            String[] parts = rawUserInfo.split(":", 2);
            user = URLDecoder.decode(parts[0], StandardCharsets.UTF_8);
            if (parts.length > 1) {
                password = URLDecoder.decode(parts[1], StandardCharsets.UTF_8);
            }
        }

        String host = uri.getHost();
        if (host == null || host.isEmpty()) {
            throw new IllegalArgumentException("DATABASE_URL is missing a host name");
        }
        int port = uri.getPort();
        String path = uri.getRawPath();
        if (path == null || path.isEmpty() || "/".equals(path)) {
            throw new IllegalArgumentException("DATABASE_URL is missing a database name");
        }

        String normalizedQuery = normalizeQueryParams(uri.getRawQuery(), isLocalHost(host));
        StringBuilder jdbc = new StringBuilder("jdbc:postgresql://").append(host);
        if (port > 0) {
            jdbc.append(':').append(port);
        }
        jdbc.append(path);
        if (!normalizedQuery.isEmpty()) {
            jdbc.append('?').append(normalizedQuery);
        }
        return new ConnectionConfig(jdbc.toString(), user, password);
    }

    private static String normalizeJdbcUrl(String jdbcUrl) {
        int qIdx = jdbcUrl.indexOf('?');
        String base = qIdx >= 0 ? jdbcUrl.substring(0, qIdx) : jdbcUrl;
        String rawQuery = qIdx >= 0 ? jdbcUrl.substring(qIdx + 1) : null;
        boolean local = base.contains("://localhost") || base.contains("://127.0.0.1");
        String query = normalizeQueryParams(rawQuery, local);
        return query.isEmpty() ? base : base + "?" + query;
    }

    private static String normalizeQueryParams(String rawQuery, boolean isLocal) {
        List<String> params = new ArrayList<>();
        boolean hasSslMode = false;

        if (rawQuery != null && !rawQuery.isEmpty()) {
            for (String part : rawQuery.split("&")) {
                if (part.isEmpty()) continue;
                if (part.startsWith("channel_binding=")) {
                    // pgJDBC requires camelCase channelBinding
                    params.add("channelBinding=" + part.substring("channel_binding=".length()));
                } else {
                    if (part.startsWith("sslmode=")) {
                        hasSslMode = true;
                    }
                    params.add(part);
                }
            }
        }

        if (!isLocal && !hasSslMode) {
            params.add("sslmode=require");
        }
        return String.join("&", params);
    }

    private static boolean isLocalHost(String host) {
        return "localhost".equalsIgnoreCase(host) || "127.0.0.1".equals(host) || "::1".equals(host);
    }

    private static Map<String, String> readEnvFile(String fileName) {
        Map<String, String> values = new HashMap<>();
        Path path = resolveEnvFilePath(fileName);
        if (path == null) {
            return values;
        }
        try {
            for (String rawLine : Files.readAllLines(path, StandardCharsets.UTF_8)) {
                String line = rawLine.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                if (line.startsWith("export ")) {
                    line = line.substring("export ".length()).trim();
                }
                int eq = line.indexOf('=');
                if (eq <= 0) continue;
                String key = line.substring(0, eq).trim();
                String val = line.substring(eq + 1).trim();
                if ((val.startsWith("\"") && val.endsWith("\""))
                        || (val.startsWith("'") && val.endsWith("'"))) {
                    val = val.substring(1, val.length() - 1);
                }
                values.putIfAbsent(key, val);
            }
        } catch (IOException ignored) {
        }
        return values;
    }

    private static Path resolveEnvFilePath(String fileName) {
        List<Path> candidates = new ArrayList<>();
        candidates.add(Paths.get(fileName));
        try {
            URI codeLoc = DBConnection.class.getProtectionDomain().getCodeSource().getLocation().toURI();
            Path codePath = Paths.get(codeLoc);
            Path codeDir = Files.isDirectory(codePath) ? codePath : codePath.getParent();
            if (codeDir != null) {
                candidates.add(codeDir.resolve(fileName));
                if (codeDir.getParent() != null) {
                    candidates.add(codeDir.getParent().resolve(fileName));
                }
            }
        } catch (URISyntaxException | SecurityException | IllegalArgumentException ignored) {
        }
        for (Path candidate : candidates) {
            if (candidate != null && Files.isRegularFile(candidate)) {
                return candidate;
            }
        }
        return null;
    }

    private static String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.trim().isEmpty()) {
                return v.trim();
            }
        }
        return null;
    }

    public static boolean isUniqueViolation(SQLException e) {
        SQLException current = e;
        while (current != null) {
            if (current instanceof SQLIntegrityConstraintViolationException
                    || "23505".equals(current.getSQLState())) {
                return true;
            }
            current = current.getNextException();
        }
        return false;
    }

    public static Date toSqlDate(String dateStr) {
        if (dateStr == null || dateStr.trim().isEmpty()) {
            return null;
        }
        return Date.valueOf(dateStr.trim());
    }

    public static Timestamp toSqlTimestamp(String tsStr) {
        if (tsStr == null || tsStr.trim().isEmpty()) {
            return null;
        }
        return Timestamp.valueOf(tsStr.trim());
    }

    private static void initDatabase(Connection dbConn) throws SQLException {
        try (Statement stmt = dbConn.createStatement()) {
            // Trigger function to emulate MySQL ON UPDATE CURRENT_TIMESTAMP
            stmt.executeUpdate(
                "CREATE OR REPLACE FUNCTION set_updated_at() " +
                "RETURNS TRIGGER AS $$ " +
                "BEGIN " +
                "  NEW.updated_at = CURRENT_TIMESTAMP(0); " +
                "  RETURN NEW; " +
                "END; " +
                "$$ LANGUAGE plpgsql"
            );

            stmt.executeUpdate(
                "CREATE TABLE IF NOT EXISTS staff (" +
                "  id                BIGSERIAL PRIMARY KEY," +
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
                ")"
            );
            stmt.executeUpdate("CREATE UNIQUE INDEX IF NOT EXISTS uq_staff_email_ci ON staff (LOWER(email))");

            stmt.executeUpdate(
                "CREATE TABLE IF NOT EXISTS master_data (" +
                "  id         BIGSERIAL PRIMARY KEY," +
                "  category   VARCHAR(50)  NOT NULL," +
                "  value      VARCHAR(100) NOT NULL," +
                "  sort_order INT          NOT NULL DEFAULT 0," +
                "  CONSTRAINT uq_category_value UNIQUE (category, value)" +
                ")"
            );
            stmt.executeUpdate("CREATE UNIQUE INDEX IF NOT EXISTS uq_category_value_ci ON master_data (category, LOWER(value))");

            stmt.executeUpdate(
                "CREATE TABLE IF NOT EXISTS config (" +
                "  config_key   VARCHAR(100) PRIMARY KEY," +
                "  config_value VARCHAR(255) NOT NULL" +
                ")"
            );

            stmt.executeUpdate(
                "CREATE TABLE IF NOT EXISTS attendance (" +
                "  id               BIGSERIAL PRIMARY KEY," +
                "  nip              VARCHAR(50)    NOT NULL," +
                "  attendance_date  DATE           NOT NULL," +
                "  clock_in         VARCHAR(10)," +
                "  clock_out        VARCHAR(10)," +
                "  status           VARCHAR(50)," +
                "  work_hours       VARCHAR(10)," +
                "  notes            TEXT," +
                "  created_at       TIMESTAMP(0)   DEFAULT CURRENT_TIMESTAMP(0)," +
                "  updated_at       TIMESTAMP(0)   DEFAULT CURRENT_TIMESTAMP(0)," +
                "  CONSTRAINT uk_attendance UNIQUE (nip, attendance_date)" +
                ")"
            );
            ensureUpdatedAtTrigger(stmt, "attendance");

            stmt.executeUpdate(
                "CREATE TABLE IF NOT EXISTS attendance_corrections (" +
                "  id                  BIGSERIAL PRIMARY KEY," +
                "  attendance_id       BIGINT          NOT NULL," +
                "  nip                 VARCHAR(50)     NOT NULL," +
                "  current_clock_in    VARCHAR(10)," +
                "  current_clock_out   VARCHAR(10)," +
                "  current_status      VARCHAR(50)," +
                "  requested_clock_in  VARCHAR(10)," +
                "  requested_clock_out VARCHAR(10)," +
                "  requested_status    VARCHAR(50)," +
                "  reason              TEXT            NOT NULL," +
                "  status              VARCHAR(50)     DEFAULT 'Pending'," +
                "  requested_at        TIMESTAMP(0)    DEFAULT CURRENT_TIMESTAMP(0)," +
                "  reviewed_at         TIMESTAMP(0)    NULL," +
                "  reviewed_by         VARCHAR(50)     NULL" +
                ")"
            );

            stmt.executeUpdate(
                "CREATE TABLE IF NOT EXISTS approval_requests (" +
                "  id                    BIGSERIAL PRIMARY KEY," +
                "  request_type          VARCHAR(50)  NOT NULL," +
                "  reference_id          BIGINT       NOT NULL," +
                "  requester_nip         VARCHAR(50)  NOT NULL," +
                "  assigned_approver_nip VARCHAR(50)  NULL," +
                "  status                VARCHAR(50)  NOT NULL DEFAULT 'Pending'," +
                "  requested_at          TIMESTAMP(0) DEFAULT CURRENT_TIMESTAMP(0)," +
                "  reviewed_at           TIMESTAMP(0) NULL," +
                "  reviewed_by           VARCHAR(50)  NULL," +
                "  reviewer_notes        TEXT         NULL," +
                "  CONSTRAINT uq_approval_reference UNIQUE (request_type, reference_id)" +
                ")"
            );
            stmt.executeUpdate("CREATE INDEX IF NOT EXISTS idx_approval_status ON approval_requests (status)");
            stmt.executeUpdate("CREATE INDEX IF NOT EXISTS idx_approval_requester ON approval_requests (requester_nip)");
            stmt.executeUpdate("CREATE INDEX IF NOT EXISTS idx_approval_assignee ON approval_requests (assigned_approver_nip)");

            stmt.executeUpdate(
                "CREATE TABLE IF NOT EXISTS leave_requests (" +
                "  id             BIGSERIAL PRIMARY KEY," +
                "  nip            VARCHAR(50)  NOT NULL," +
                "  leave_type     VARCHAR(50)  NOT NULL," +
                "  start_date     DATE         NOT NULL," +
                "  end_date       DATE         NOT NULL," +
                "  total_days     DECIMAL(5,2) NOT NULL," +
                "  reason         TEXT         NOT NULL," +
                "  status         VARCHAR(50)  NOT NULL DEFAULT 'Pending'," +
                "  requested_at   TIMESTAMP(0) DEFAULT CURRENT_TIMESTAMP(0)," +
                "  reviewed_at    TIMESTAMP(0) NULL," +
                "  reviewed_by    VARCHAR(50)  NULL," +
                "  reviewer_notes TEXT         NULL," +
                "  created_at     TIMESTAMP(0) DEFAULT CURRENT_TIMESTAMP(0)," +
                "  updated_at     TIMESTAMP(0) DEFAULT CURRENT_TIMESTAMP(0)" +
                ")"
            );
            stmt.executeUpdate("CREATE INDEX IF NOT EXISTS idx_leave_requests_nip ON leave_requests (nip)");
            stmt.executeUpdate("CREATE INDEX IF NOT EXISTS idx_leave_requests_status ON leave_requests (status)");
            stmt.executeUpdate("CREATE INDEX IF NOT EXISTS idx_leave_requests_dates ON leave_requests (start_date, end_date)");
            ensureUpdatedAtTrigger(stmt, "leave_requests");

            stmt.executeUpdate(
                "CREATE TABLE IF NOT EXISTS leave_balances (" +
                "  id               BIGSERIAL PRIMARY KEY," +
                "  nip              VARCHAR(50)  NOT NULL," +
                "  leave_type       VARCHAR(50)  NOT NULL," +
                "  year             INT          NOT NULL," +
                "  entitlement_days DECIMAL(5,2) NOT NULL DEFAULT 0," +
                "  used_days        DECIMAL(5,2) NOT NULL DEFAULT 0," +
                "  pending_days     DECIMAL(5,2) NOT NULL DEFAULT 0," +
                "  created_at       TIMESTAMP(0) DEFAULT CURRENT_TIMESTAMP(0)," +
                "  updated_at       TIMESTAMP(0) DEFAULT CURRENT_TIMESTAMP(0)," +
                "  CONSTRAINT uq_leave_balance UNIQUE (nip, leave_type, year)" +
                ")"
            );
            stmt.executeUpdate("CREATE INDEX IF NOT EXISTS idx_leave_balance_nip_year ON leave_balances (nip, year)");
            ensureUpdatedAtTrigger(stmt, "leave_balances");

            stmt.executeUpdate(
                "CREATE TABLE IF NOT EXISTS overtime_requests (" +
                "  id             BIGSERIAL PRIMARY KEY," +
                "  nip            VARCHAR(50)  NOT NULL," +
                "  overtime_date  DATE         NOT NULL," +
                "  start_time     VARCHAR(10)  NOT NULL," +
                "  end_time       VARCHAR(10)  NOT NULL," +
                "  duration_hours DECIMAL(5,2) NOT NULL," +
                "  reason         TEXT         NOT NULL," +
                "  status         VARCHAR(50)  NOT NULL DEFAULT 'Pending'," +
                "  requested_at   TIMESTAMP(0) DEFAULT CURRENT_TIMESTAMP(0)," +
                "  reviewed_at    TIMESTAMP(0) NULL," +
                "  reviewed_by    VARCHAR(50)  NULL," +
                "  reviewer_notes TEXT         NULL," +
                "  created_at     TIMESTAMP(0) DEFAULT CURRENT_TIMESTAMP(0)," +
                "  updated_at     TIMESTAMP(0) DEFAULT CURRENT_TIMESTAMP(0)" +
                ")"
            );
            stmt.executeUpdate("CREATE INDEX IF NOT EXISTS idx_overtime_requests_nip ON overtime_requests (nip)");
            stmt.executeUpdate("CREATE INDEX IF NOT EXISTS idx_overtime_requests_status ON overtime_requests (status)");
            stmt.executeUpdate("CREATE INDEX IF NOT EXISTS idx_overtime_requests_date ON overtime_requests (overtime_date)");
            ensureUpdatedAtTrigger(stmt, "overtime_requests");
        }
    }

    private static void ensureUpdatedAtTrigger(Statement stmt, String tableName) throws SQLException {
        String triggerName = "trg_" + tableName + "_updated_at";
        stmt.executeUpdate("DROP TRIGGER IF EXISTS " + triggerName + " ON " + tableName);
        stmt.executeUpdate(
                "CREATE TRIGGER " + triggerName + " " +
                "BEFORE UPDATE ON " + tableName + " " +
                "FOR EACH ROW EXECUTE FUNCTION set_updated_at()"
        );
    }

    static final class ConnectionConfig {
        final String jdbcUrl;
        final String user;
        final String password;

        ConnectionConfig(String jdbcUrl, String user, String password) {
            this.jdbcUrl = jdbcUrl;
            this.user = user;
            this.password = password;
        }
    }
}

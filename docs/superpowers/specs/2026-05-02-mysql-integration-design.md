# MySQL Integration Design

**Date:** 2026-05-02
**Status:** Approved

## Overview

Replace the in-memory data stores (`StaffStore`, `MasterDataStore`) with MySQL-backed DAOs. Full replacement — no `ArrayList`/`LinkedHashMap` remain. Data persists across app restarts.

## Decisions

| Decision | Choice |
|---|---|
| Integration depth | Full replacement of in-memory stores |
| Connection strategy | Single shared `java.sql.Connection` |
| JDBC driver | `mysql-connector-j-9.2.0.jar` in `lib/` |
| Database name | `hris_db` |
| Config location | Hardcoded in `DBConnection.java` |
| Pattern | Direct JDBC in Store classes (no separate DAO) |

## Database Schema

### `staff`

```sql
CREATE TABLE IF NOT EXISTS staff (
    id                BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    nip               VARCHAR(20)  NOT NULL UNIQUE,
    full_name         VARCHAR(100) NOT NULL,
    position          VARCHAR(50),
    department        VARCHAR(50),
    email             VARCHAR(100),
    phone             VARCHAR(30),
    hire_date         DATE,
    address           TEXT,
    status            VARCHAR(30),
    gender            VARCHAR(10),
    birth_date        DATE,
    salary            VARCHAR(30),
    employment_type   VARCHAR(30),
    reporting_manager VARCHAR(20)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
```

- `id`: Surrogate PK (narrow, monotonic, best for InnoDB clustered index)
- `nip`: Business key, `UNIQUE NOT NULL`. Duplicate NIP insertion fails on constraint violation.
- `hire_date`, `birth_date`: `DATE` type. Java layer uses `yyyy-MM-dd` strings via `SimpleDateFormat`.
- `reporting_manager`: References another staff's NIP (no FK constraint — soft reference since staff can be deleted).
- No `NOT NULL` on optional fields (position, department, etc.) to match existing behavior where fields can be `null` or empty.

### `master_data`

```sql
CREATE TABLE IF NOT EXISTS master_data (
    id         BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    category   VARCHAR(50)  NOT NULL,
    value      VARCHAR(100) NOT NULL,
    sort_order INT          NOT NULL DEFAULT 0,
    UNIQUE KEY uq_category_value (category, value)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
```

- `sort_order` preserves insertion ordering (replaces `LinkedHashMap` behavior).
- `UNIQUE(category, value)` prevents duplicates within a category.

## Code Changes

### New: `src/hris/store/DBConnection.java`

Static utility. Responsibilities:
- Provide a single `java.sql.Connection` reused by all stores
- Create `hris_db` database if it does not exist
- Create `staff` and `master_data` tables if they do not exist
- Register a shutdown hook to close the connection on app exit

Connection parameters (hardcoded):
```
URL:      jdbc:mysql://localhost:3306/hris_db
User:     root
Password: (empty)
```

### Modified: `src/hris/store/StaffStore.java`

| Current | New |
|---|---|
| `private final List<Staff> staffList` | Removed |
| `seedData()` | Seeding now runs only if `SELECT COUNT(*) FROM staff = 0` |
| `add(Staff)` | `INSERT INTO staff (...) VALUES (...)` |
| `update(Staff)` | `UPDATE staff SET ... WHERE nip = ?` |
| `delete(String nip)` | `DELETE FROM staff WHERE nip = ?` |
| `getAll()` | `SELECT * FROM staff` |
| `search(String keyword)` | `SELECT * FROM staff WHERE nip LIKE ? OR full_name LIKE ? OR department LIKE ? OR position LIKE ?` |
| `getStaffList()` | Same as `getAll()` |

**Behavioral parity:**
- `add()` throws `IllegalArgumentException` for null/empty NIP (validated before SQL)
- Duplicate NIP: `SQLIntegrityConstraintViolationException` is caught, method returns silently (same as current behavior)
- `update()` is a no-op if NIP not found (same as current)
- `delete()` ignores missing NIP (same as current)
- Public method signatures unchanged

### Modified: `src/hris/store/MasterDataStore.java`

| Current | New |
|---|---|
| `LinkedHashMap<String, List<String>> data` | Removed |
| Singleton pattern (`getInstance()`) | Kept |
| `seedData()` | Seeding runs only if `SELECT COUNT(*) FROM master_data = 0` |
| `getCategoryNames()` | `SELECT category FROM master_data GROUP BY category ORDER BY MIN(sort_order)` |
| `getItems(String category)` | `SELECT value FROM master_data WHERE category = ? ORDER BY sort_order` |
| `addItem(String category, String value)` | `INSERT INTO master_data (category, value, sort_order) ...` |
| `updateItem(String category, String old, String new)` | `UPDATE master_data SET value = ? WHERE category = ? AND value = ?` |
| `deleteItem(String category, String value)` | `DELETE FROM master_data WHERE category = ? AND value = ?` |

**Behavioral parity:**
- Duplicate values silently ignored (caught by unique constraint exception)
- Case-insensitive duplicate check handled by DB collation (`utf8mb4_0900_ai_ci`)
- All public method signatures unchanged

### Modified: `nbproject/project.properties`

Two lines changed:
```properties
file.reference.mysql-connector-j-9.2.0.jar=lib/mysql-connector-j-9.2.0.jar
javac.classpath=\
    ${file.reference.swingx-all-1.6.5.jar}:\
    ${file.reference.mysql-connector-j-9.2.0.jar}
```

### New: `lib/mysql-connector-j-9.2.0.jar`

Downloaded from Maven Central (`com.mysql:mysql-connector-j:9.2.0`). No other new files.

### Unchanged Files

- `src/hris/model/Staff.java` — POJO stays exactly the same
- `src/hris/model/MasterData.java` — static convenience methods unchanged
- `src/hris/ui/StaffPanel.java` — interacts with store through same API
- `src/hris/HRISDashboard.java` — instantiates StaffStore same way
- `src/hris/HRIS.java` — entrypoint unchanged
- All placeholder UI panels (Attendance, Leave, Overtime, Approval, Settings)

## Seeding Strategy

On first run (empty tables):
- `staff`: 5 predefined staff records (same data as current `seedData()`)
- `master_data`: All 5 categories with their items

Subsequent runs: seeding is skipped (data persists from MySQL).

## Error Handling

- `SQLException` on connection failure: wrapped in `RuntimeException` — app fails fast at startup
- `SQLIntegrityConstraintViolationException` on duplicate NIP/category-value: caught and swallowed (silent reject, same as current behavior)
- All `Connection`, `PreparedStatement`, `ResultSet` use try-with-resources

## Limitations

- Single shared `Connection` means no concurrent DB access (acceptable for single-user desktop app)
- No connection pool: if connection drops mid-session, app must be restarted
- No migration system: schema changes require manual table drops
- Staff `reporting_manager` has no FK — deletion of a manager leaves dangling references (displayed as empty string in table, same as current behavior)

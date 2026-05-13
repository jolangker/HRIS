# AGENTS.md

## Build system

**Apache Ant** (NetBeans project), not Maven or Gradle. Build config lives in `nbproject/project.properties`, not `pom.xml` or `build.gradle`.

```
ant compile       # compile sources
ant jar           # build dist/HRIS.jar
ant run           # run the app
ant test          # compile test sources (does NOT execute plain main() tests)
ant clean         # clean build and dist
ant               # default: test + jar + javadoc
```

`build.sysclasspath=ignore` means only the explicitly listed classpath is used. Do not add other JARs to the compile classpath unless `javac.classpath` in `project.properties` is updated.

## Java version

Java 23 (`javac.source=23`, `javac.target=23`). Older JDKs will fail to compile.

## Dependencies

Two external JARs in `lib/`:

| JAR | Purpose |
|---|---|
| `swingx-all-1.6.5.jar` | `JXDatePicker` component (used in `StaffPanel`) |
| `mysql-connector-j-9.2.0.jar` | MySQL JDBC driver |

The project won't compile without both.

## MySQL (required at runtime)

The app connects to MySQL via `src/hris/store/DBConnection.java`:

- JDBC URL: `jdbc:mysql://localhost:3306/hris_db`
- User: `root`, Password: _(empty)_
- Database and tables are auto-created on first connect (no manual setup needed)
- If MySQL is not running, the app fails with `Failed to connect to MySQL`

The app auto-creates two tables:

| Table | Columns |
|---|---|
| `staff` | nip (UNIQUE), full_name, position, department, email, phone, hire_date, address, status, gender, birth_date, salary, employment_type, reporting_manager |
| `master_data` | category, value, sort_order, UNIQUE(category, value) |

Seed data (5 staff, 5 reference-data categories) is inserted automatically when tables are empty.

## Architecture

Single-module Swing desktop app with a sidebar + CardLayout pattern. `src/hris/` package structure:

| Package | Purpose |
|---|---|
| `hris` | Entrypoint (`HRIS.java`) and dashboard (`HRISDashboard.java`) |
| `hris.model` | POJO (`Staff.java`) and static facade (`MasterData.java` → delegates to `MasterDataStore`) |
| `hris.store` | MySQL-backed CRUD: `StaffStore.java`, `MasterDataStore.java` (singleton), `DBConnection.java` (connection manager) |
| `hris.ui` | UI panels (`StaffPanel`, `AttendancePanel`, `LeavePanel`, `OvertimePanel`, `ApprovalPanel`, `SettingsPanel`) |

Entrypoint: `src/hris/HRIS.java:6` — sets system Look & Feel, then opens `HRISDashboard`.

## Adding a new module

1. Create a `JPanel` subclass in `src/hris/ui/`
2. Add one line in `HRISDashboard.java` constructor: `addModule("ModuleName", new NewPanel(), sidebarPanel)`

The CardLayout and sidebar navigation are wired by `addModule()`.

## Data layer

**MySQL-backed.** `StaffStore`, `MasterDataStore`, and `DBConnection` all access the database directly. Data persists across app restarts.

- `StaffStore()` constructor calls `seedIfEmpty()` — seeds 5 staff if the table is empty
- `StaffStore.add()` throws `IllegalArgumentException` for null/empty NIP. Duplicate NIP is caught via `SQLIntegrityConstraintViolationException` and silently ignored (returns without adding). The UI layer (`StaffPanel`) shows a dialog for duplicates.
- `MasterDataStore` is a singleton (`getInstance()`). Seeds 5 categories on first access.
- Date format convention: `yyyy-MM-dd` (ISO-8601 date only).
- Both stores have a `reset()` method that clears and re-seeds (used by tests).

## Testing

**No test framework.** Tests are plain `main()` methods in `test/hris/`. The convention:

- `check(String testName, boolean condition)` — prints PASS/FAIL and tracks counts
- Tests call `System.exit(1)` on any failure (important for CI)
- To add a test, add a `static void testXxx()` method and call it from `main()`

Test files:

| File | Tests |
|---|---|
| `test/hris/StaffStoreTest.java` | Staff CRUD + search |
| `test/hris/MasterDataStoreTest.java` | Reference data CRUD (singleton, categories) |

**Tests require a running MySQL server.** Tests call `store.reset()` which deletes and re-seeds MySQL tables. Without MySQL, tests fail with `Failed to connect to MySQL`.

**`ant test` compiles test sources but does not execute them** because the project has no JUnit/TestNG on the classpath. Run plain main() tests manually:

```
java -cp "build/classes;build/test/classes;lib/swingx-all-1.6.5.jar;lib/mysql-connector-j-9.2.0.jar" hris.StaffStoreTest
```
The classpath separator is `;` on Windows, `:` on Unix.

## UI conventions

- Font: `"Segoe UI"` used throughout — Windows-native font, may need fallback on other platforms
- Colors: sidebar `#1E293B`, active button `#3B82F6`, inactive `#334155`
- Placeholder panels (Attendance, Leave, Overtime, Approval) show "Coming Soon"
- `StaffPanel` and `SettingsPanel` each have their own `makeRoundedButton()` helper (duplicated, not shared)

## NetBeans Form Editor

Several UI classes (`HRISDashboard`, `StaffPanel`, `SettingsPanel`, etc.) have companion `.form` files and `initComponents()` methods with `//GEN-BEGIN:initComponents` / `//GEN-END:initComponents` guards. **Do not edit generated code inside these guards manually.** Use the NetBeans GUI Builder or edit the `.form` XML directly.

### NetBeans GUI Builder compatibility rules

- **Two files per form**: a `.java` source file and a `.form` XML descriptor. They must stay in sync. Modifying only one will break the GUI Builder or cause it to overwrite your changes.
- **Generated guards**: The `.java` file has three guarded blocks:
  - `//GEN-BEGIN:initComponents` → `//GEN-END:initComponents` — layout and component instantiation
  - `//GEN-BEGIN:variables` → `//GEN-END:variables` — field declarations
  - Do not add, remove, or rename components inside these blocks by hand.
- **Where to put custom code**: After `initComponents()` in the constructor (outside all guards). Event listeners, data binding, and dynamic setup go there.
- **GroupLayout**: The XML descriptor uses NetBeans GroupLayout. If you edit `.form` directly, preserve the `Layout > DimensionLayout > Group` hierarchy or the GUI Builder will fail to parse the file.
- **Creating a new form**: If you scaffold a new panel/frame, extend `javax.swing.JPanel` or `javax.swing.JFrame`, call `initComponents()` in the constructor, and create a matching `.form` file with `type="org.netbeans.modules.form.forminfo.JPanelFormInfo"` (or `JFrameFormInfo`). Without the `.form` file, NetBeans will treat it as a plain class and won't open it in the GUI Builder.

## MasterData vs MasterDataStore

`MasterData` (`src/hris/model/MasterData.java`) is a **static convenience facade** with methods like `getPositions()`, `getDepartments()`, etc. It delegates to `MasterDataStore.getInstance()`. UI code injects dropdown data through this facade, not through the store directly.

## No CI/CD, linting, formatter, or typecheck

No static analysis tools, no code formatter, no CI workflows, no Docker config, no environment variables needed.

## Git

Ignored paths: `/dist/`, `/build/`, `/nbproject/private/`, `.superpowers/`

Agent skills are tracked in `skills-lock.json` (auto-generated, do not edit manually).

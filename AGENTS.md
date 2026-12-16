# AGENTS.md

DeskHR is a NetBeans Java Swing (FlatLaf) desktop HRIS backed by MySQL.

## Build and Tests

- Build with Apache Ant on JDK 23 (`ant compile`, `ant compile-test`, `ant jar`, `ant run`).
- Register every new JAR added to `lib/` in `nbproject/project.properties` (`file.reference.*` and `javac.classpath`); `build.sysclasspath=ignore` excludes unlisted JARs.
- Write and run tests as plain `main()` classes in `test/hris/` (no JUnit/TestNG on the classpath). `ant test` compiles tests without executing them; after `ant compile-test`, run a test directly:
  ```powershell
  java -cp "build/classes;build/test/classes;lib/*" hris.<TestClass>
  ```
  Use `:` instead of `;` on Unix shells. Tests print `PASS`/`FAIL` and exit non-zero on failure.

## Database and Stores

- Runtime and store tests connect to local MySQL (`hris_db`). `src/hris/store/DBConnection.java` owns connection settings, table DDL, and idempotent `ALTER TABLE` migrations on first connection; add schema changes there.
- Store `reset()` methods wipe and re-seed tables in that local database. Approval flows span domains via `(request_type, reference_id)` and leave approval inserts `attendance` rows, so reset all coupled stores together in cross-domain tests.
- Key staff records by `staff.nip` across stores (login authenticates on unique `email` with `StaffStore.hashPassword`). Store dates as `yyyy-MM-dd` and attendance/overtime times as `HH:mm`.
- Read master-data dropdown values through the static `hris.model.MasterData` facade, which delegates to singleton `MasterDataStore`.

## UI and Reports

- `src/hris/HRISDashboard.java` is the composition root: instantiate stores there, inject `AttendanceStore`, `LeaveStore`, and `OvertimeStore` into `ApprovalRequestStore`, and gate Admin-only modules in `addAllModules()`.
- Build Swing UI programmatically (code-first, no `.form` descriptors) and call `AppTheme.install()` before constructing top-level frames.
- Keep Swiss Daylight tokens, FlatLaf defaults, and bundled Inter / JetBrains Mono fonts in `src/hris/ui/AppTheme.java` (`AppStyles` delegates to it). Reuse primitives in `src/hris/ui/components/` (`CardPanel`, `ModernTable`, `UiButtons`, `StatusBadge`, `DatePickerField`, `ToastNotification`, `InlineBanner`, `AsyncRunner`, and `Icons` for SVGs in `src/hris/resources/icons/`).
- When changing PDF reports, check `src/hris/store/JasperExportService.java` and `src/hris/model/report/JasperReportDataConverter.java`: exports compile `/hris/resources/templates/generic_report.jrxml` from `build/classes` and cap dynamic tables at 12 columns.

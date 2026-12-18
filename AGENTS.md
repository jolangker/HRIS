# AGENTS.md

DeskHR is a NetBeans Java Swing (FlatLaf) desktop HRIS personalized for **PT. Trimitra Prawara Goldland, Tbk** and backed by **Neon Serverless PostgreSQL**.

## Build and Tests

- Build with Apache Ant on JDK 23 (`ant compile`, `ant compile-test`, `ant jar`, `ant run-dev`, `ant run-prod`).
- Register every new JAR added to `lib/` in `nbproject/project.properties` (`file.reference.*` and `javac.classpath`); `build.sysclasspath=ignore` excludes unlisted JARs.
- Write and run tests as plain `main()` classes in `test/hris/` (no JUnit/TestNG on the classpath). `ant test` compiles tests without executing them; after `ant compile-test`, run a test directly:
  ```powershell
  java -cp "build/classes;build/test/classes;lib/*" hris.<TestClass>
  ```
  Use `:` instead of `;` on Unix shells. Tests print `PASS`/`FAIL` and exit non-zero on failure.

## Database and Stores

- Runtime and store tests connect to **Neon PostgreSQL** with two environments (`dev` and `prod`, defaulting to `dev`). Select the active environment via `-Dapp.env=dev|prod`, env var `APP_ENV`, or `.env` (`APP_ENV=dev|prod`), and put Neon connection strings in gitignored `.env.dev` and `.env.prod` (see `.env.example`, `.env.dev.example`, `.env.prod.example`). `src/hris/store/DBConnection.java` parses Neon `postgresql://` URIs (translating `channel_binding=` to `channelBinding=` and enforcing `sslmode=require`), handles idle reconnects for scale-to-zero, and creates PostgreSQL tables, case-insensitive unique indexes, and `set_updated_at()` triggers on first connection.
- Store `reset()` methods wipe and re-seed tables (`DELETE FROM ...`) and call `DBConnection.assertSafeForReset()`, which blocks execution when `APP_ENV=prod` to protect production data. Always run store tests against `dev` (`.env.dev` pointing to a Neon dev/test branch). Approval flows span domains via `(request_type, reference_id)` and leave approval inserts `attendance` rows, so reset all coupled stores together in cross-domain tests.
- PostgreSQL JDBC (`pgjdbc`) enforces strict parameter typing: bind `DATE` columns via `DBConnection.toSqlDate(...)`, `TIMESTAMP` columns via `DBConnection.toSqlTimestamp(...)`, and `BIGINT` IDs via `setLong(...)`. Handle duplicate-key errors with `DBConnection.isUniqueViolation(SQLException)` (SQLState `23505`) or `ON CONFLICT DO NOTHING` inside transactions.
- Key staff records by `staff.nip` across stores (login authenticates case-insensitively on unique `email` with `@trimitraprawaraland.co.id` and `StaffStore.hashPassword`). Store dates as `yyyy-MM-dd` and attendance/overtime times as `HH:mm`.
- Read master-data dropdown values through the static `hris.model.MasterData` facade, which delegates to singleton `MasterDataStore`.

## UI and Reports

- `src/hris/HRISDashboard.java` is the composition root: instantiate stores there, inject `AttendanceStore`, `LeaveStore`, and `OvertimeStore` into `ApprovalRequestStore`, and gate Admin-only modules in `addAllModules()`.
- Build Swing UI programmatically (code-first, no `.form` descriptors) and call `AppTheme.install()` before constructing top-level frames.
- Keep Swiss Daylight tokens, FlatLaf defaults, and bundled Inter / JetBrains Mono fonts in `src/hris/ui/AppTheme.java` (`AppStyles` delegates to it). Reuse primitives in `src/hris/ui/components/` (`CardPanel`, `ModernTable`, `UiButtons`, `StatusBadge`, `DatePickerField`, `ToastNotification`, `InlineBanner`, `AsyncRunner`, and `Icons` for SVGs in `src/hris/resources/icons/`).
- When changing PDF reports, check `src/hris/store/JasperExportService.java`, `src/hris/model/report/JasperReportDataConverter.java`, and `src/hris/resources/templates/generic_report.jrxml` (letterhead for PT. Trimitra Prawara Goldland, Tbk): exports compile `/hris/resources/templates/generic_report.jrxml` from `build/classes` and cap dynamic tables at 12 columns.

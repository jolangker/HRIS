# AGENTS.md

## Build system

**Apache Ant** (NetBeans project), not Maven or Gradle. Build config lives in `nbproject/project.properties`, not `pom.xml` or `build.gradle`.

```
ant compile       # compile sources
ant jar           # build dist/HRIS.jar
ant run           # run the app
ant test          # compile + run tests
ant clean         # clean build and dist
ant               # default: test + jar + javadoc
```

`build.sysclasspath=ignore` means only the explicitly listed classpath (`lib/swingx-all-1.6.5.jar`) is used. Do not add other JARs to the compile classpath unless `javac.classpath` in `project.properties` is updated.

## Java version

Java 23 (`javac.source=23`, `javac.target=23`). Older JDKs will fail to compile.

## Dependencies

One external JAR: `lib/swingx-all-1.6.5.jar` — used only for `JXDatePicker`. The project won't compile without it.

## Testing

**No test framework.** Tests are plain `main()` methods in `test/hris/`. The convention:

- `check(String testName, boolean condition)` — prints PASS/FAIL and tracks counts
- Tests call `System.exit(1)` on any failure (important for CI)
- To add a test, add a `static void testXxx()` method and call it from `main()`.

Test files:

| File | Tests |
|---|---|
| `test/hris/StaffStoreTest.java` | Staff CRUD + search |
| `test/hris/MasterDataStoreTest.java` | Reference data CRUD (singleton, categories) |

To run a single test class manually:
```
java -cp build/classes;build/test/classes;lib/swingx-all-1.6.5.jar hris.StaffStoreTest
```
The classpath separator is `;` on Windows, `:` on Unix.

## Architecture

Single-module Swing desktop app with a sidebar + CardLayout pattern. `src/hris/` package structure:

| Package | Purpose |
|---|---|
| `hris` | Entrypoint (`HRIS.java`) and dashboard (`HRISDashboard.java`) |
| `hris.model` | POJOs (`Staff.java`) and reference data (`MasterData.java`) |
| `hris.store` | In-memory CRUD: `StaffStore.java` (`ArrayList`-backed, seeded with 5 staff on init), `MasterDataStore.java` (singleton, 5 reference data categories) |
| `hris.ui` | UI panels (`StaffPanel`, `AttendancePanel`, `LeavePanel`, `OvertimePanel`, `ApprovalPanel`, `SettingsPanel`) |

Entrypoint: `src/hris/HRIS.java:6` — sets system Look & Feel, then opens `HRISDashboard`.

## Adding a new module

1. Create a `JPanel` subclass in `src/hris/ui/`
2. Add one line in `HRISDashboard.java` constructor: `addModule("ModuleName", new NewPanel(), sidebarPanel)`

The CardLayout and sidebar navigation are wired by `addModule()`.

## Data layer

**In-memory only.** `StaffStore` holds data in an `ArrayList<Staff>`. All data is lost on app exit. No database, no persistence, no migrations.

Date format convention: `yyyy-MM-dd` (ISO-8601 date only).

`StaffStore.add()` throws `IllegalArgumentException` for null/empty NIP. Duplicate NIP (matching `.equalsIgnoreCase`) is silently rejected (returns without adding). The UI layer (`StaffPanel`) shows a dialog for duplicates.

## UI conventions

- Font: `"Segoe UI"` used throughout — Windows-native font, may need fallback on other platforms
- Colors: sidebar `#1E293B`, active button `#3B82F6`, inactive `#334155`
- Placeholder panels (Attendance, Leave, Overtime, Approval) show "Coming Soon"

## No CI/CD, linting, formatter, or typecheck

No static analysis tools, no code formatter, no CI workflows, no Docker config, no environment variables needed.

## Git

Ignored paths: `/dist/`, `/build/`, `/nbproject/private/`, `.superpowers/`

Agent skills are tracked in `skills-lock.json` (auto-generated, do not edit manually).

## Reference docs

Design documents and implementation plans are under `docs/superpowers/`.

# Settings Module Revamp Plan

## Goals & Non-goals

### Goals
1. **Consolidate system config into Settings** — Migrate `office_start_time` and `late_tolerance_minutes` management from `AttendancePanel`'s ad-hoc dialog into the Settings module as a dedicated "Office Hours" configuration section.
2. **Hide 5 system-managed master data categories** — Remove the following categories from the Settings UI (keep them seeded in the database for system use): `Roles`, `Attendance Statuses`, `Correction Statuses`, `Leave Statuses`, `Overtime Statuses`.
3. **Modern card-based UI for master data items** — Replace the plain `JList<String>` display with styled, card-like item components for a more professional look.
4. **Navigation list + detail panel layout** — Replace the `JTabbedPane` with a left sidebar navigation (settings sections) and a right detail content area, similar to modern settings UIs.
5. **Clean separation of concerns** — Extract config table CRUD into its own `ConfigStore` class rather than living inside `AttendanceStore`.

### Non-goals
- No changes to the `master_data` or `config` database table schemas.
- No changes to business logic in other modules (attendance calculation, leave status checks, etc.).
- No removal of the 5 hidden categories from the database — they remain seeded and functional.
- No changes to the `MasterData` static facade class — it continues to expose all categories including hidden ones.
- No internationalization/i18n changes.
- No import/export functionality for master data.

---

## High-Level Architecture / Flow

```
User clicks "Settings" in sidebar
         │
         v
  SettingsPanel (refactored)
  ┌─────────────────────────────────────────────┐
  │  [Title: "Settings"]                        │
  ├──────────────┬──────────────────────────────┤
  │              │                              │
  │  Left Nav    │  Right Detail Panel          │
  │  (JPanel)    │  (CardLayout)                │
  │              │                              │
  │  MASTER DATA │  ┌─ MasterDataDetailPanel ─┐ │
  │  > Positions │  │  [Category: Positions]   │ │
  │  > Departs   │  │  ┌─────┐ ┌─────┐       │ │
  │  > Statuses  │  │  │Card │ │Card │       │ │
  │  > Genders   │  │  └─────┘ └─────┘       │ │
  │  > Empl Types│  │  ┌─────┐               │ │
  │  > Leave Ty. │  │  │Card │               │ │
  │              │  │  └─────┘               │ │
  │  SYSTEM CONF │  │  [Add] [Edit] [Del]    │ │
  │  > Off. Hours│  └────────────────────────┘ │
  │              │                              │
  │              │  ┌── OfficeHoursPanel ──────┐│
  │              │  │  Start Time: [__:__]     ││
  │              │  │  Late Tol:  [____] min   ││
  │              │  │         [Save]           ││
  │              │  └──────────────────────────┘│
  └──────────────┴──────────────────────────────┘
```

### Navigation Flow
1. User selects a section from the left nav list.
2. `SettingsPanel` switches the `CardLayout` in the right panel to show the corresponding detail view.
3. For master data categories → `MasterDataDetailPanel` is shown (reused with different data).
4. For "Office Hours" → `OfficeHoursPanel` is shown.

---

## Key Components / Modules

### New Files

| File | Purpose |
|------|---------|
| `src/hris/store/ConfigStore.java` | Singleton data access for the `config` table. Extracted from `AttendanceStore`. |
| `src/hris/ui/SettingsNavItem.java` | A reusable JPanel component representing a single navigation item in the left sidebar (label + selection highlight). |
| `src/hris/ui/MasterDataDetailPanel.java` | The right-side detail panel for a master data category. Shows items as styled cards + CRUD buttons. |
| `src/hris/ui/OfficeHoursPanel.java` | The right-side detail panel for office hours configuration (start time + late tolerance form). |

### Modified Files

| File | Changes |
|------|---------|
| `src/hris/ui/SettingsPanel.java` + `.form` | Complete redesign: replace `JTabbedPane` with split layout (left nav + right `CardLayout`). |
| `src/hris/store/MasterDataStore.java` | Add `getEditableCategoryNames()` method that filters out the 5 hidden categories. |
| `src/hris/store/AttendanceStore.java` | Remove `seedConfig()`, `getConfig()`, `setConfig()`. Update `calculateStatus()` to use `ConfigStore`. |
| `src/hris/ui/AttendancePanel.java` | Remove `openConfigDialog()` method and "Office Hours" button from the admin toolbar. |
| `test/hris/AttendanceStoreTest.java` | Replace `store.getConfig()`/`store.setConfig()` calls with `ConfigStore.getInstance()` equivalents. |

### Deleted
- None. Methods are removed from existing files but no files are deleted.

---

## Data Models / Schemas

### No schema changes

Both tables remain unchanged:

**`master_data`** — unchanged
```sql
CREATE TABLE IF NOT EXISTS master_data (
  id         BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  category   VARCHAR(50)  NOT NULL,
  value      VARCHAR(100) NOT NULL,
  sort_order INT          NOT NULL DEFAULT 0,
  UNIQUE KEY uq_category_value (category, value)
);
```

**`config`** — unchanged
```sql
CREATE TABLE IF NOT EXISTS config (
  config_key   VARCHAR(100) PRIMARY KEY,
  config_value VARCHAR(255) NOT NULL
);
```

### Hidden Categories (constant in code)

The following categories are filtered out in the UI but remain in the database:

```
"Roles"
"Attendance Statuses"
"Correction Statuses"
"Leave Statuses"
"Overtime Statuses"
```

These are defined as a `private static final Set<String>` inside `MasterDataStore`.

---

## APIs / Interfaces

### `MasterDataStore` (modified)

```java
// New method:
public List<String> getEditableCategoryNames()
    // Returns category names EXCLUDING the 5 system-managed categories.
    // Internally calls getCategoryNames() then filters.
```

### `ConfigStore` (new)

```java
public class ConfigStore {
    // Singleton
    public static ConfigStore getInstance();

    // CRUD
    public String getConfig(String key);           // Read config value by key
    public void setConfig(String key, String value); // Insert or update config
    public Map<String, String> getAllConfig();     // Return all config entries

    // Lifecycle
    public void seedIfEmpty();  // Seed default config (office_start_time=08:00, late_tolerance_minutes=15)
    public void reset();        // Clear and re-seed (for tests)
}
```

### `AttendanceStore` (modified)

```java
// REMOVED:
// public String getConfig(String key);
// public void setConfig(String key, String value);
// private void seedConfig();

// CHANGED:
// calculateStatus() now uses ConfigStore.getInstance().getConfig() internally
// Constructor no longer calls seedConfig()
```

### UI Components

#### `SettingsPanel` (refactored)

- Constructor accepts no arguments (same as before).
- `postInit()` now builds nav list and wires selection to CardLayout switching.
- Layout: `BorderLayout` with left nav `JPanel` (west) and right detail `JPanel` with `CardLayout` (center).

#### `MasterDataDetailPanel`

- Constructor: `MasterDataDetailPanel(String category, MasterDataStore store)`
- Displays items in a `JList<String>` with a custom cell renderer styled as rounded cards.
- CRUD buttons: Add, Edit, Delete, Cancel (same actions as current implementation).
- `refresh()` method to reload items from store.

#### `OfficeHoursPanel`

- Constructor: `OfficeHoursPanel(ConfigStore store)`
- Form fields: `JFormattedTextField` (or two `JSpinner`s) for start time (HH:mm), `JSpinner` for late tolerance minutes.
- Save button with validation (time format, positive integer).
- Loads current values on construction.

---

## Step-by-Step Implementation Phases

### Phase 1: Create `ConfigStore` and Refactor Data Layer

**Steps:**
1. Create `src/hris/store/ConfigStore.java`:
   - Singleton pattern (private constructor, `getInstance()`).
   - `seedIfEmpty()` — inserts `office_start_time=08:00` and `late_tolerance_minutes=15` via `INSERT IGNORE`.
   - `getConfig(String key)` — SELECT from `config` table.
   - `setConfig(String key, String value)` — INSERT ... ON DUPLICATE KEY UPDATE.
   - `getAllConfig()` — SELECT all rows, return as `Map<String, String>`.
   - `reset()` — DELETE all rows, then re-seed.

2. Modify `AttendanceStore.java`:
   - Remove the `seedConfig()` method and its call from the constructor.
   - Remove `getConfig()` and `setConfig()` methods.
   - Update `calculateStatus()`: replace `getConfig("office_start_time")` with `ConfigStore.getInstance().getConfig("office_start_time")` (same for `late_tolerance_minutes`).
   - Keep all other attendance logic unchanged.

3. Update `AttendanceStoreTest.java`:
   - Replace `store.setConfig(...)` with `ConfigStore.getInstance().setConfig(...)`.
   - Replace `store.getConfig(...)` with `ConfigStore.getInstance().getConfig(...)`.
   - In `testConfig()`, use `ConfigStore` directly.

4. **Verify**: Run `ant compile` and `ant test` to ensure no compilation errors and all existing tests pass.

### Phase 2: Add Filtered Category Method

**Steps:**
1. In `MasterDataStore.java`:
   - Add a `private static final Set<String> SYSTEM_CATEGORIES` containing the 5 hidden category names.
   - Add `public List<String> getEditableCategoryNames()`:
     ```java
     public List<String> getEditableCategoryNames() {
         return getCategoryNames().stream()
             .filter(cat -> !SYSTEM_CATEGORIES.contains(cat))
             .collect(Collectors.toList());
     }
     ```
   - Keep `getCategoryNames()` unchanged (other modules may still need it).

2. **Verify**: Run `ant compile`.

### Phase 3: Build UI Components

#### 3a. Create `SettingsNavItem.java`

- A `JPanel` with `BorderLayout` containing a `JLabel` for the nav text.
- Styled with: Segoe UI font, padding, background color change on selection.
- Has `setSelected(boolean)` to toggle active state (background highlight using `AppStyles.PRIMARY`).
- Has an `ActionListener` for click events (reuses `AppStyles` patterns for button-like behavior).
- Add a `FlowLayout.LEFT` or `BorderLayout` so the label sits with padding.
- Width: fill parent width. Height: ~32px.

#### 3b. Create `MasterDataDetailPanel.java`

- Layout:
  - Top: Title `JLabel` showing the category name (styled via `AppStyles.styleSectionHeader`).
  - Center: `JScrollPane` containing a `JList<String>` with custom cell renderer.
    - Custom renderer renders each cell as a rounded-rectangle "card":
      - White background, rounded border (`LineBorder` with `AppStyles.BORDER`).
      - Padding: 8px horizontal, 4px vertical.
      - Selected state: background = `AppStyles.PRIMARY` with white text.
      - Font: Segoe UI, plain, 13.
    - Single selection mode.
  - Bottom: Button panel (`FlowLayout.LEFT`) with Add, Edit, Delete, Cancel buttons (same `AppStyles.makeRoundedButton` colors as current).
- The CRUD action logic is identical to the current `createCategoryPanel()` code — copy and adapt.

#### 3c. Create `OfficeHoursPanel.java`

- Layout:
  - Top: Title `JLabel` "Office Hours Configuration" (styled via `AppStyles.styleSectionHeader`).
  - Center: Form panel (`GridBagLayout` or `SpringLayout`, with label + field pairs):
    - "Office Start Time (HH:mm):" → `JFormattedTextField` with mask `##:##` or a pair of `JSpinner`s (hour 0-23, minute 0-59).
    - "Late Tolerance (minutes):" → `JSpinner` with range 0-120.
  - Bottom: Save button (`AppStyles.PRIMARY`).
- On construction: load current values from `ConfigStore.getInstance()`.
- Validation:
  - Start time must match `HH:mm` format.
  - Late tolerance must be a non-negative integer.
- Save action: calls `ConfigStore.getInstance().setConfig()` for both keys, shows success message.

#### 3d. Refactor `SettingsPanel.java` (and `.form`)

- Redesign the form layout in NetBeans:
  - Delete the `jTabbedPane` component.
  - Add a new `JSplitPane` or use nested `JPanel`s with `BorderLayout`:
    - **Left panel** (`JPanel`, min width 180px): Contains the nav list.
      - A `JPanel` with `BoxLayout(Y_AXIS)` containing:
        - `JLabel` "MASTER DATA" (styled via `AppStyles.styleSectionHeader` with top margin).
        - Separator line (optional `JSeparator`).
        - `SettingsNavItem` instances for each editable category.
        - Vertical strut (20px).
        - `JLabel` "SYSTEM CONFIG" (styled similarly).
        - `SettingsNavItem` for "Office Hours".
      - Wrapped in a `JScrollPane` (in case more sections are added later).
    - **Right panel** (`JPanel` with `CardLayout`): Contains the detail panels.
      - One `MasterDataDetailPanel` per editable category.
      - One `OfficeHoursPanel`.
- `postInit()`:
  - Dynamically build left nav items from `MasterDataStore.getInstance().getEditableCategoryNames()`.
  - Dynamically create `MasterDataDetailPanel` instances and add to `CardLayout`.
  - Add `OfficeHoursPanel` instance.
  - Select first nav item by default.
  - Wire nav item click → CardLayout switch.
- Title label changed from "Master Data Settings" to just "Settings".

### Phase 4: Clean Up AttendancePanel

**Steps:**
1. In `AttendancePanel.java`:
   - Remove the `openConfigDialog()` method (lines 699-739).
   - Remove the "Office Hours" button and its action listener (lines 148-152).
   - Keep the `isAdmin` variable — it may be used elsewhere in the panel.
2. Remove `store.setConfig()` and `store.getConfig()` references from `AttendancePanel` (they were only in `openConfigDialog()`).

### Phase 5: Compile, Test, and Integration Check

**Steps:**
1. Run `ant compile` — fix any compilation errors.
2. Run `ant test` — ensure all existing tests pass.
3. Update `AttendanceStoreTest.java` if needed (Phase 1 already covered this).
4. Run `ant jar` to confirm the build produces a valid JAR.

---

## Risks & Mitigations

| Risk | Likelihood | Impact | Mitigation |
|------|-----------|--------|------------|
| Broke `AttendanceStore.calculateStatus()` | Low | High | Verify attendance status logic after refactor. The method is small and well-understood. Run `AttendanceStoreTest` which tests late statuses. |
| Hidden categories accidentally deleted | Low | Medium | Filter is purely in the UI layer. The `getCategoryNames()` method is unchanged. Other modules access hidden categories via `MasterData` facade which uses `getItems()` directly. |
| `.form` file desync with `.java` | Medium | High | Use NetBeans GUI Builder to edit the form. Regenerate `initComponents()` by making changes via the form designer, not by hand. Keep generated blocks unchanged. |
| CardListCellRenderer performance with many items | Low | Low | JList with custom renderer recycles cells. Even with 50+ items, performance is fine. |
| `ConfigStore` calls `DBConnection.getConnection()` without try-with-resources pattern mismatch | Low | Medium | Follow the exact same JDBC pattern as `MasterDataStore` and `AttendanceStore` — the connection is not closed (managed by `DBConnection`). |

---

## Testing Strategy

### Existing Tests (must still pass)
- `AttendanceStoreTest` — all test methods, particularly:
  - `testLateStatusCalculation()` — depends on config values.
  - `testConfig()` — refactored to use `ConfigStore`.
  - `testClockIn()` — indirectly depends on `calculateStatus()`.
- `MasterDataStoreTest` — should verify `getEditableCategoryNames()` works correctly (if it exists, otherwise manual check).

### New / Updated Tests
- `hris.ConfigStoreTest` (new, optional but recommended):
  - `testGetSetConfig()` — set and retrieve a config value.
  - `testUpdateConfig()` — update existing key.
  - `testMissingKey()` — returns null.
  - `testSeedIfEmpty()` — defaults exist.
  - `testReset()` — clears and re-seeds.

### Manual QA Checks (after implementation)
1. Log in as Admin → navigate to Settings.
2. Verify left nav shows only: Positions, Departments, Statuses, Genders, Employment Types, Leave Types, Office Hours.
3. Click each nav item → correct panel loads in the right pane.
4. Add/Edit/Delete master data items → changes persist and show immediately.
5. Modify office hours → save → close and reopen Settings → values persisted.
6. Log in as non-Admin → Settings is not visible in sidebar.
7. Clock in at 08:00 → status should be "Present" (uses config from Settings).
8. Clock in at 09:00 → status should be "Late" (after Settings change).
9. Old Office Hours button no longer exists in Attendance panel.

---

## Acceptance Criteria

- [ ] Left navigation sidebar shows only the 6 master data categories (excluding Roles, Attendance Statuses, Correction Statuses, Leave Statuses, Overtime Statuses) plus "Office Hours".
- [ ] Selecting a nav item switches the right detail panel to the correct view.
- [ ] Master data items are displayed as styled cards (rounded rectangles) instead of a plain list.
- [ ] Adding, editing, and deleting master data items works correctly via the card-based UI.
- [ ] Office Hours section allows setting `office_start_time` and `late_tolerance_minutes`.
- [ ] Office Hours values are persisted to the `config` table and reflected immediately in attendance status calculations.
- [ ] The old "Office Hours" button is removed from `AttendancePanel`.
- [ ] `ConfigStore` is the single source of truth for config table access.
- [ ] `AttendanceStore.calculateStatus()` still works correctly using `ConfigStore`.
- [ ] All existing tests pass without modification (except the refactored `AttendanceStoreTest`).
- [ ] `ant compile` and `ant jar` succeed.
- [ ] Non-admin users cannot see the Settings module.

# Settings Module — Master Data CRUD

**Date:** 2026-05-02
**Approach:** A — Singleton MasterDataStore + Facade

## Summary

Add a Settings module to the HRIS app that allows CRUD management of master/reference data: positions, departments, statuses, genders, and employment types. Currently these are hardcoded in `MasterData.java`. After implementation, they become editable at runtime through a tabbed Settings panel.

## Architecture

```
MasterDataStore (singleton)
  └── LinkedHashMap<String, List<String>>  keyed by category name
        ├── "Positions"
        ├── "Departments"
        ├── "Statuses"
        ├── "Genders"
        └── "Employment Types"

MasterData (facade) ──delegates──► MasterDataStore.getInstance()

SettingsPanel ──reads/writes──► MasterDataStore
StaffPanel ────reads──► MasterData (unchanged)
```

## Files

| File | Action | Purpose |
|------|--------|---------|
| `src/hris/store/MasterDataStore.java` | **New** | Singleton in-memory store for master data lists |
| `src/hris/ui/SettingsPanel.java` | **New** | Tabbed UI panel for master data CRUD |
| `src/hris/model/MasterData.java` | **Modify** | Replace hardcoded lists with delegation to MasterDataStore |
| `src/hris/HRISDashboard.java` | **Modify** | Add `addModule("Settings", new SettingsPanel(), sidebarPanel)` |

## MasterDataStore spec

- **Pattern:** Singleton (`getInstance()`). Private constructor seeds data.
- **Storage:** `LinkedHashMap<String, List<String>>` with ordered keys.
- **Seed data:** Same values currently in `MasterData.java`:
  - Positions: Manager, HR Officer, Developer, Accountant, Marketing Lead, Staff, Senior Developer, Director
  - Departments: IT, HR, Finance, Marketing, Operations, Sales
  - Statuses: Active, Inactive
  - Genders: Male, Female
  - Employment Types: Full-Time, Part-Time, Probation, Contract, Intern
- **API:**
  - `getCategoryNames()` → ordered `List<String>` of category keys
  - `getItems(String category)` → defensive copy `List<String>`
  - `addItem(String category, String value)` → ignores case-insensitive duplicate
  - `updateItem(String category, String oldValue, String newValue)` → in-place replace
  - `deleteItem(String category, String value)` → removes matching item

## MasterData.java changes

Replace each `Arrays.asList(...)` with `MasterDataStore.getInstance().getItems("...")`. Method signatures unchanged. Zero changes to callers (StaffPanel, etc.).

## SettingsPanel UI

- **Layout:** `JTabbedPane` with 5 tabs, each tab has:
  - Center: `JList<String>` (backed by `DefaultListModel`) in a `JScrollPane`
  - Bottom: button bar with 4 styled buttons — Add, Edit, Delete, Cancel
- **Buttons:** Same rounded-button style as StaffPanel (`makeRoundedButton`), colors:
  - Add: `#3B82F6` (blue), Edit: `#22C55E` (green), Delete: `#EF4444` (red), Cancel: `#6B7280` (gray)
- **Behavior per tab:**
  - Tab selection → load items from store into list model
  - Add → `JOptionPane.showInputDialog` for new value; reject empty or duplicate (case-insensitive, dialog warning)
  - Edit → requires a list selection; prompt to edit; update on confirm
  - Delete → requires a selection; confirm dialog; remove on confirm
  - Cancel → clear list selection
  - Deleting the last item in a category is valid (empty list is allowed)
- **Font:** "Segoe UI" throughout

## Dashboard wiring

Add one line in `HRISDashboard` constructor after the existing `addModule` calls:

```java
addModule("Settings", new SettingsPanel(), sidebarPanel);
```

No changes to StaffPanel. No changes to sidebar or CardLayout logic.

## Edge cases

| Case | Behavior |
|------|----------|
| Add with empty string | Show error dialog, do nothing |
| Add duplicate (case-insensitive) | Show error dialog, do nothing |
| Edit/Delete with no selection | Show warning dialog |
| Delete last item | Allowed, list becomes empty |
| Multiple tabs open simultaneously | Each tab's list model is independent |

## Testing

No new test file required (no test framework). Manual verification:
1. Launch app, click "Settings" in sidebar
2. Verify 5 tabs show, each populated with expected items
3. Add a new position, verify it appears in list and in StaffPanel position combo
4. Edit an existing department, verify change propagates
5. Delete a status, verify it disappears
6. Restart app — data resets to seed (in-memory only, expected)

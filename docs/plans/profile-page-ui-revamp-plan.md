# Profile Page UI Revamp Plan

**Plan ID:** profile-page-ui-revamp  
**Date:** 2026-05-15  
**Status:** Approved  

---

## 1. Overview

Transform the current bare-bones `ProfilePanel` from a flat 26-label grid into a polished, compact professional form with logical section grouping, improved typography, and a functional **Change Password** button. The panel remains read-only and must stay fully editable in NetBeans GUI Builder (`.form` file in sync).

---

## 2. Goals

- Restructure the profile view into three clearly labeled sections: **Personal Information**, **Employment Details**, and **Contact Information**.
- Add the missing **`address`** field to the display (14 total fields).
- Add a **Change Password** button wired to the existing `ChangePasswordDialog`.
- **Remove the redundant Change Password button from the sidebar** (`HRISDashboard.java`) since the action now lives inside the Profile page.
- Improve visual hierarchy with section headers, better alignment, spacing, and `AppStyles`-consistent colors/fonts.
- Keep `ProfilePanel.form` and `ProfilePanel.java` in perfect sync so NetBeans GUI Builder can open, preview, and edit the layout.

## 3. Non-Goals

- No inline editing of profile fields (panel remains read-only).
- No profile photo / avatar upload.
- No new database tables or backend store changes (reuse existing `Staff` model and `AuthSession`).

---

## 4. High-Level Architecture

```
ProfilePanel (root JPanel)
├─ Header Row
│  ├─ jLabelTitle            "My Profile"
│  └─ jButtonChangePassword  "Change Password"
├─ jSeparator1
├─ Section: Personal Information
│  └─ 2-column grid
│     ├─ NIP              → value
│     ├─ Full Name        → value
│     ├─ Birth Date       → value
│     └─ Gender           → value
├─ Section: Employment Details
│  └─ 2-column grid
│     ├─ Position         → value
│     ├─ Department       → value
│     ├─ Employment Type  → value
│     ├─ Status           → value
│     ├─ Hire Date        → value
│     ├─ Reporting Manager→ value
│     └─ Salary           → value
├─ Section: Contact Information
│  └─ 2-column grid
│     ├─ Email            → value
│     ├─ Phone            → value
│     └─ Address          → value   (NEW)
```

---

## 5. Key Components

| Component | Type | Purpose |
|---|---|---|
| `jLabelTitle` | `JLabel` | Page title |
| `jButtonChangePassword` | `JButton` | Opens `ChangePasswordDialog` |
| `jSeparator1` | `JSeparator` | Divider below header |
| `jLabelSection1` | `JLabel` | "Personal Information" header |
| `jLabelSection2` | `JLabel` | "Employment Details" header |
| `jLabelSection3` | `JLabel` | "Contact Information" header |
| `jLabel*Nip*Title` → `jLabel*Role*Value` | 28 `JLabel`s | 14 field name/value pairs |
| `jLabelAddressTitle` / `jLabelAddressValue` | 2 `JLabel`s | New address row |

**Total UI components:** 30 labels + 1 button + 1 separator = 32 components.

---

## 6. Layout Spec (GroupLayout)

- **Outer margins:** 24 px left/right, 20 px top, 16 px bottom.
- **Vertical gap between sections:** 18 px.
- **Vertical gap between rows:** 8 px.
- **Horizontal gap (label column ↔ value column):** 16 px.
- **Field name labels:** `Segoe UI`, **Bold**, 12 px, `MUTED_TEXT` (`#6B7280`), right-aligned.
- **Value labels:** `Segoe UI`, **Plain**, 12 px, `TEXT` (`#1F2937`), left-aligned, preferred width ~280 px.
- **Section headers:** `Segoe UI`, **Bold**, 14 px, `PRIMARY` (`#3B82F6`), left-aligned.
- **Title:** Styled via `AppStyles.styleTitleLabel(jLabelTitle)`.
- **Button:** Styled via `AppStyles.makeRoundedButton("Change Password", AppStyles.PRIMARY)`.

---

## 7. Data Flow

1. Constructor calls `initComponents()` (NetBeans guarded block).
2. Constructor calls `applyStyles()`:
   - Styles title, button, section headers, field names, and values.
3. Constructor calls `loadProfileData()`:
   - Retrieves `Staff s = AuthSession.getInstance().getCurrentUser()`.
   - Populates all 14 value labels.
   - Resolves reporting manager via `StaffStore` lookup to show the manager's full name.
   - Displays `"-"` for any null/empty values.

---

## 8. Change Password Button

- **Text:** `"Change Password"`
- **Styling:** `AppStyles.makeRoundedButton(...)` (primary blue, 10 px corner radius).
- **Action:** `ActionListener` instantiates and shows `ChangePasswordDialog`:
  ```java
  new ChangePasswordDialog(
      (JFrame) SwingUtilities.getWindowAncestor(this), true
  ).setVisible(true);
  ```

---

## 9. Step-by-Step Implementation Phases

### Phase 1 — Update `ProfilePanel.java`
1. Add new component declarations:
   - `jButtonChangePassword`
   - `jLabelSection1`, `jLabelSection2`, `jLabelSection3`
   - `jLabelAddressTitle`, `jLabelAddressValue`
2. Rewrite the guarded `initComponents()` block to build the new sectioned `GroupLayout`.
3. Add `applyStyles()` method:
   - Call `AppStyles.styleTitleLabel(jLabelTitle)`.
   - Style button with `AppStyles.makeRoundedButton(...)`.
   - Set section header fonts/colors manually (or add a helper in `AppStyles` if missing).
   - Set field title labels to `MUTED_TEXT` and bold.
4. Add `loadProfileData()` method:
   - Populate all value labels from `AuthSession.getCurrentUser()`.
   - Include the new `address` field.
5. Add `jButtonChangePassword` `ActionListener` in the constructor.

### Phase 2 — Update `ProfilePanel.form`
1. Rewrite the NetBeans form XML to match the new `GroupLayout` structure:
   - Header row with title and button.
   - Separator.
   - Three sequential sections with their label pairs.
   - Correct gap and alignment attributes.
2. Ensure every component declared in `.java` exists in the `.form` component tree.

### Phase 3 — Update `AppStyles.java` (if needed)
1. If no section-header helper exists, add:
   ```java
   public static void styleSectionHeader(JLabel label) {
       label.setFont(new Font(FONT_FAMILY, Font.BOLD, 14));
       label.setForeground(PRIMARY);
   }
   ```
2. If helpers already suffice, skip this phase.

### Phase 4 — Remove Sidebar Change Password Button (`HRISDashboard.java`)
1. Locate the `changePasswordBtn` creation in `addAllModules()` (lines ~229-235).
2. Remove the button declaration, its `ActionListener`, and the `sidebarPanel.add(changePasswordBtn)` call.
3. Ensure the `Logout` button and remaining sidebar items are unaffected.

### Phase 5 — Compile & NetBeans Validation
1. Run `ant compile` to verify zero compilation errors across all modified files.
2. Open `ProfilePanel.form` in NetBeans GUI Builder:
   - Confirm all components appear in the Inspector.
   - Confirm the design preview renders the sections correctly.

### Phase 6 — Manual QA
1. Launch the application (`ant run`).
2. Log in with a seeded user.
3. Verify the sidebar no longer shows a **Change Password** button.
4. Navigate to **Profile**.
5. Verify:
   - All 14 fields display correctly.
   - The new **Address** field appears under *Contact Information*.
   - Section headers are styled (blue, bold, larger font).
   - **Change Password** button is visible and opens the dialog.
   - Null fields render as `"-"`.

---

## 10. Risks & Mitigations

| Risk | Mitigation |
|---|---|
| NetBeans `.form` XML becomes corrupted during manual editing | Edit XML carefully; validate by opening in NetBeans after structural changes; maintain a git backup. |
| `GroupLayout` code is unreadable after expansion | Keep group nesting explicit; use consistent gap constants; comment major groups in the Java source. |
| `AppStyles` lacks a section-header helper | Add `styleSectionHeader(JLabel)` in `AppStyles.java` (Phase 3). |
| Seeded user data has no address | QA should confirm `"-"` renders gracefully for null address. |

---

## 11. Testing Strategy

- **Visual / NetBeans:** Open `ProfilePanel.form` in NetBeans GUI Builder — all components must appear in the component tree and the preview must show the sectioned layout without overlaps.
- **Functional:** Run the app, log in, and confirm:
  - The sidebar does **not** contain a "Change Password" button.
  - 14 fields populate from `AuthSession.getCurrentUser()`.
  - `address` displays correctly (or `"-"`).
  - Change Password button in `ProfilePanel` opens `ChangePasswordDialog`.
- **Regression:** Ensure no compilation errors in other modules.

---

## 12. Acceptance Criteria

- [ ] `ProfilePanel` displays **14 fields** grouped into **3 labeled sections**.
- [ ] The missing **`address`** field is visible in the *Contact Information* section.
- [ ] A **Change Password** button is present in the `ProfilePanel` header and opens `ChangePasswordDialog`.
- [ ] The **Change Password** button is removed from the sidebar (`HRISDashboard.java`).
- [ ] Typography, colors, and spacing match the compact professional design spec and reuse `AppStyles` constants.
- [ ] `ProfilePanel.form` opens cleanly in NetBeans GUI Builder without parse errors.
- [ ] `ant compile` succeeds with no errors or warnings.

---

## 13. Files to Modify

| File | Change |
|---|---|
| `src/hris/ui/ProfilePanel.java` | Restructure `initComponents()`, add new components, add `applyStyles()` and `loadProfileData()`. |
| `src/hris/ui/ProfilePanel.form` | Sync XML layout to new sectioned design. |
| `src/hris/ui/AppStyles.java` | Optionally add `styleSectionHeader(JLabel)` helper. |
| `src/hris/HRISDashboard.java` | Remove the redundant `changePasswordBtn` from the sidebar. |

---

*End of plan.*

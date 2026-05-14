# UI Component Styles Consistency Implementation Plan

## Overview
Standardize button, input field, table, and other UI component styles across all panels in the HRIS application while maintaining full NetBeans GUI Builder compatibility.

## Goals
- Eliminate duplicated styling code (`makeRoundedButton`, `applyRoundedButtonStyle`)
- Ensure consistent fonts, colors, borders, and spacing across panels
- Preserve NetBeans `.form` / `.java` sync for all generated forms
- Apply styles at runtime via shared utility, not in guarded generated blocks

## Constraints
- **Do not edit code between `//GEN-BEGIN` and `//GEN-END` markers**
- Leave all `.form` XML files untouched
- Do not rename or remove components managed by NetBeans GUI Builder
- Keep existing layouts, component names, and hierarchy
- Style only from `postInit()` or hand-built component creation methods

## Architecture

### 1. Shared Utility Class
Create `src/hris/ui/AppStyles.java` containing:

#### Constants
```java
public static final String FONT_FAMILY = "Segoe UI";

// Color palette
public static final Color PRIMARY   = new Color(59, 130, 246);   // Blue
public static final Color SUCCESS   = new Color(34, 197, 94);    // Green
public static final Color DANGER    = new Color(239, 68, 68);    // Red
public static final Color WARNING   = new Color(245, 158, 11);   // Orange
public static final Color SECONDARY = new Color(107, 114, 128);  // Gray
public static final Color INFO      = new Color(99, 102, 241);   // Indigo

public static final Color TEXT       = new Color(31, 41, 55);
public static final Color MUTED_TEXT = new Color(107, 114, 128);
public static final Color BORDER     = new Color(209, 213, 219);
public static final Color TABLE_HEADER_BG = new Color(243, 244, 246);
```

#### Component Styling Methods
```java
public static void styleButton(JButton btn, Color bg)
public static void stylePrimaryButton(JButton btn)
public static void styleSuccessButton(JButton btn)
public static void styleDangerButton(JButton btn)
public static void styleSecondaryButton(JButton btn)
public static void styleWarningButton(JButton btn)
public static void styleInfoButton(JButton btn)

public static void styleTextField(JTextField field)
public static void stylePasswordField(JPasswordField field)
public static void styleTextArea(JTextArea area)
public static void styleComboBox(JComboBox<?> combo)
public static void styleTable(JTable table)
public static void styleScrollPane(JScrollPane scroll)
public static void styleTabbedPane(JTabbedPane tabs)
public static void styleTitleLabel(JLabel label)
```

## Files to Modify

### New File
- `src/hris/ui/AppStyles.java` — shared styling utility

### Modified Files (runtime styling only, no `.form` changes)
| File | Changes |
|------|---------|
| `src/hris/ui/StaffPanel.java` | Replace `applyRoundedButtonStyle()` calls with `AppStyles.style*Button()`. Style `jTableStaff`, `jTextFieldSearch` in `postInit()`. Remove private `applyRoundedButtonStyle()` method. |
| `src/hris/ui/SettingsPanel.java` | Replace `makeRoundedButton()` calls with `AppStyles.style*Button()`. Remove private `makeRoundedButton()` method. Style list/table if present. |
| `src/hris/ui/AttendancePanel.java` | Replace `makeRoundedButton()` calls with `AppStyles.style*Button()`. Style `attendanceTable`, `correctionTable`, input fields, combo boxes. Remove private `makeRoundedButton()` method. |
| `src/hris/ui/LeavePanel.java` | Style all `JButton`, `JTextField`, `JComboBox`, and `JTable` instances created in custom methods. Apply to dialog fields too. |
| `src/hris/ui/ApprovalPanel.java` | Style `requestTable`, `approveBtn`, `rejectBtn`, `refreshBtn`, `filterCombo`, `detailsArea`. |
| `src/hris/ui/LoginFrame.java` | Style `jButtonLogin`, `jTextFieldEmail`, `jPasswordField` in `postInit()`. |
| `src/hris/ui/ChangePasswordDialog.java` | Style `jButtonSave`, `jButtonCancel`, password fields in `postInit()`. |
| `src/hris/ui/ProfilePanel.java` | Style `jLabelTitle` and section headers in `postInit()` if needed. |
| `src/hris/HRISDashboard.java` | Optionally style `clockInBtn` / `clockOutBtn` via `AppStyles` for consistency, while preserving sidebar nav styling. |

## Implementation Steps

### Phase 1: Create Utility
1. Create `src/hris/ui/AppStyles.java` with constants and helper methods.
2. Implement rounded button renderer (anti-aliased, 10 px corner radius, white bold text).
3. Implement input/table/label helpers.

### Phase 2: Update Panels
4. Update `StaffPanel` — remove duplicated button helper, apply shared styles in `postInit()`.
5. Update `SettingsPanel` — remove duplicated button helper, apply shared styles.
6. Update `AttendancePanel` — remove duplicated button helper, apply shared styles to tables and inputs.
7. Update `LeavePanel` — apply shared styles to buttons, tables, combos, text fields.
8. Update `ApprovalPanel` — apply shared styles to buttons, table, combo, text area.
9. Update `LoginFrame` — apply shared styles to login button and inputs in `postInit()`.
10. Update `ChangePasswordDialog` — apply shared styles to save/cancel buttons and password fields.
11. Update `ProfilePanel` — apply shared styles to title and value labels if needed.

### Phase 3: Verify
12. Run `ant compile` to ensure no compilation errors.
13. Visually verify key panels: Staff, Settings, Attendance, Leave, Approval, Login.
14. Confirm NetBeans can still open `.form` files in Design view.

## NetBeans GUI Builder Compatibility Notes
- **All `.form` files remain unchanged.**
- **All `//GEN-BEGIN`/`//GEN-END` blocks remain untouched.**
- Runtime styles applied in `postInit()` or custom builder methods.
- NetBeans Design view continues to show components and layouts; custom runtime painting (rounded buttons, table headers) may only appear when running the app.

## Style Specification

### Buttons
- Font: Segoe UI, Bold, 12 pt
- Foreground: White
- Background: per semantic color
- Border: none
- Focus painted: false
- Content area filled: false (custom paint for rounded corners)
- Corner radius: 10 px
- Minimum height: 28 px

### Text Fields / Password Fields
- Font: Segoe UI, Plain, 13 pt
- Border: `LineBorder` with `BORDER` color (1 px)
- Background: White

### Text Areas
- Font: Segoe UI, Plain, 12 pt
- Border: `LineBorder` with `BORDER` color (1 px)
- Line wrap: preserve existing settings

### Combo Boxes
- Font: Segoe UI, Plain, 13 pt
- Preferred height: 26 px (where explicitly set)

### Tables
- Font: Segoe UI, Plain, 12 pt
- Row height: 26
- Selection mode: SINGLE_SELECTION (preserve existing)
- Header font: Segoe UI, Bold, 12 pt
- Header background: `TABLE_HEADER_BG`
- Grid color: `BORDER`
- Selection background: `PRIMARY` with selection foreground white

### Scroll Panes
- Border: `LineBorder` with `BORDER` color (1 px)

### Tabbed Panes
- Font: Segoe UI, Plain, 13 pt

### Title Labels
- Font: Segoe UI, Bold, 18 pt
- Foreground: `TEXT`

## Rollback Plan
- If any panel breaks in NetBeans Design view, revert changes to that panel's `.java` file only.
- Since `.form` files are untouched, reverting to previous `.java` state restores GUI Builder compatibility.

## Success Criteria
- [ ] `ant compile` passes with zero errors.
- [ ] All action buttons across panels share the same rounded style and font.
- [ ] All tables share the same row height, header style, and grid color.
- [ ] All input fields share the same border and font.
- [ ] NetBeans can open every modified `.form` file in Design view without errors.
- [ ] No duplicated `makeRoundedButton` / `applyRoundedButtonStyle` code remains.

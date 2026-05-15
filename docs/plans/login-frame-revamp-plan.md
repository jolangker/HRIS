# LoginFrame UI Revamp Plan

## Overview
Transform the existing `LoginFrame` from a bare, centered form into a modern, polished login screen featuring a **white rounded card on a soft background**, vertical label placement, a **show-password toggle**, a **remember-me checkbox**, and a **fixed-size, non-resizable** window.

---

## Goals
- Modernize the login screen to match the polished dashboard aesthetic.
- Present a white rounded card (`RoundedPanel`) on a soft background (`#F1F5F9`).
- Stack labels **above** input fields for a cleaner, modern vertical form layout.
- Add a **show password** toggle button next to the password field.
- Add a **remember me** checkbox below the password row.
- Keep branding text-only: "DeskHR" title + subtitle.
- Ensure the NetBeans `.form` descriptor remains editable.
- Introduce a reusable `RoundedPanel` component for future dialogs.

## Non-Goals
- No image assets or external icon libraries.
- No forgot-password logic (UI link only if requested later).
- No changes to authentication logic or database schema.
- No changes to `AuthService`, `StaffStore`, or `HRISDashboard` beyond normal login flow integration.

---

## High-Level Architecture

```
LoginFrame (JFrame)
│
├── Root ContentPane (JPanel, soft background #F1F5F9)
│   └── Center: RoundedPanel (white, ~20 px radius, soft shadow)
│       ├── Padding (40 px)
│       ├── jLabelTitle       "DeskHR"      (Segoe UI Bold 28, PRIMARY #3B82F6)
│       ├── jLabelSubtitle    "Human Resource Information System" (Segoe UI 13, MUTED_TEXT)
│       ├── Gap (25 px)
│       ├── jLabelEmail       "Email"       (Segoe UI 12, TEXT)
│       ├── jTextFieldEmail                 (styled, ~280 px wide)
│       ├── Gap (16 px)
│       ├── jLabelPassword    "Password"    (Segoe UI 12, TEXT)
│       ├── Password Row (JPanel, FlowLayout)
│       │   ├── jPasswordField              (styled, ~240 px)
│       │   └── jToggleButtonShow           ("Show" / "Hide", styled secondary, small)
│       ├── Gap (12 px)
│       ├── jCheckBoxRemember "Remember me" (Segoe UI 12)
│       ├── Gap (20 px)
│       ├── jButtonLogin      "Login"       (PRIMARY, full width of card)
│       └── Padding (40 px)
```

---

## Key Components

| Component | File | Purpose |
|---|---|---|
| `RoundedPanel` | `src/hris/ui/RoundedPanel.java` | New reusable panel that paints a rounded rectangle with an optional soft shadow. Extends `JPanel`, sets `opaque(false)`, and overrides `paintComponent(Graphics2D)`. |
| `LoginFrame` | `src/hris/ui/LoginFrame.java` | Updated `postInit()`: fixed size `400×520`, non-resizable, `setLocationRelativeTo(null)`, wire show-password toggle, style new components. |
| `LoginFrame.form` | `src/hris/ui/LoginFrame.form` | Updated NetBeans form descriptor: root background panel → `RoundedPanel` → vertical group of new/updated components. |
| `AppStyles` | `src/hris/ui/AppStyles.java` | Add `styleSmallSecondaryButton(JButton)` or equivalent helper for the show-password toggle. Existing `stylePrimaryButton`, `styleTextField`, `stylePasswordField` reused. |

---

## APIs / Interfaces

- `RoundedPanel(int radius)` — basic rounded panel with specified corner radius.
- `RoundedPanel(int radius, int shadowSize)` — rounded panel with soft shadow offset.
- `AppStyles.styleSmallSecondaryButton(JButton)` — small secondary-style toggle for show/hide password.

No external dependencies beyond existing Swing and project libraries.

---

## Step-by-Step Implementation Phases

### Phase 1 — Create `RoundedPanel`
1. Create `src/hris/ui/RoundedPanel.java`.
2. Extend `JPanel`, set `setOpaque(false)`.
3. Override `paintComponent(Graphics g)`:
   - Cast to `Graphics2D`.
   - Enable anti-aliasing.
   - Draw optional soft shadow offset below/right.
   - Fill a rounded rectangle with the panel's background color (default `Color.WHITE`).
4. Add `setRadius(int)` and `setShadowSize(int)` setters.
5. Ensure `getPreferredSize()` and `getMinimumSize()` return reasonable defaults.

### Phase 2 — Extend `AppStyles`
1. Add `styleSmallSecondaryButton(JButton btn)`:
   - Uses `SECONDARY` gray background.
   - Smaller font (Segoe UI 11).
   - Reduced padding.
   - Hand cursor.
2. Optionally add `styleFullWidthPrimaryButton(JButton btn, int width)` to ensure the login button spans the card width cleanly.

### Phase 3 — Update `LoginFrame.form`
1. Open/update the `.form` descriptor so the root layout is:
   - `JPanel` (background `#F1F5F9`) with `BorderLayout` or `GridBagLayout` to center the card.
   - Inside: `RoundedPanel` (radius 20, shadow 4) with `GroupLayout` vertical stacking.
2. Add/replace components inside the vertical group:
   - `jLabelTitle` — "DeskHR", Segoe UI Bold 28, `PRIMARY` color.
   - `jLabelSubtitle` — "Human Resource Information System", Segoe UI 13, `MUTED_TEXT`.
   - `jLabelEmail` — "Email", Segoe UI 12.
   - `jTextFieldEmail` — `columns=25`, preferred width ~280.
   - `jLabelPassword` — "Password", Segoe UI 12.
   - `jPanelPasswordRow` — `FlowLayout`, contains `jPasswordField` + `jToggleButtonShow`.
   - `jCheckBoxRemember` — "Remember me", Segoe UI 12.
   - `jButtonLogin` — "Login", Segoe UI Bold 14.
3. Ensure outer insets/padding inside the card are ~40 px on all sides.
4. Keep `generateCenter="true"` or explicitly center in `postInit()`.

### Phase 4 — Update `LoginFrame.java`
1. In `postInit()`:
   - `setResizable(false);`
   - `setSize(400, 520);` (or `setPreferredSize` + `pack()`)
   - `setLocationRelativeTo(null);`
   - `AppStyles.stylePrimaryButton(jButtonLogin);`
   - `AppStyles.styleTextField(jTextFieldEmail);`
   - `AppStyles.stylePasswordField(jPasswordField);`
   - `AppStyles.styleSmallSecondaryButton(jToggleButtonShow);`
   - Set card background: `jPanelCard.setBackground(Color.WHITE);`
   - Set root background: `jPanelRoot.setBackground(new Color(241, 245, 249));`
2. Wire show-password toggle:
   - `jToggleButtonShow.addActionListener(e -> { char echo = jToggleButtonShow.isSelected() ? (char) 0 : '●'; jPasswordField.setEchoChar(echo); jToggleButtonShow.setText(jToggleButtonShow.isSelected() ? "Hide" : "Show"); });`
3. Preserve existing `doLogin()` logic and error dialogs.
4. Wire Enter key focus chain: Email → Password, Password → Login.

### Phase 5 — Compile & Verify
1. Run `ant compile`.
2. Launch via `HRIS.java`.
3. Verify visual appearance: rounded card, shadow, centered, non-resizable.
4. Verify show-password toggle.
5. Verify remember-me checkbox visibility.
6. Verify successful login still opens `HRISDashboard`.
7. Verify invalid login still shows error dialog.

---

## Risks & Mitigations

| Risk | Mitigation |
|---|---|
| NetBeans GUI Builder preview won't render `RoundedPanel` shadow/corners. | Document in plan; runtime is the source of truth. Keep `.form` layout flat and editable. |
| `GroupLayout` nesting inside custom painted panel becomes complex. | Use a single vertical group inside the card; password row is a small nested `FlowLayout` panel. |
| Toggle button next to password field causes width/alignment issues. | Nest password field + toggle in a dedicated `JPanel` with `FlowLayout` aligned left. |
| Fixed size may look small on very high-DPI displays. | Use a reasonable default (400×520); rely on Java's default DPI scaling. |

---

## Testing Strategy

- `ant compile` must pass without errors.
- Launch from `HRIS.java`:
  - Frame appears centered on screen.
  - Frame is not resizable.
  - Card is visible with rounded corners and shadow.
- Interaction tests:
  - Enter email → Tab → enter password → press Enter → login triggers.
  - Click "Show" → password characters become visible; click "Hide" → they mask again.
  - Remember me checkbox is checkable and persists UI state during the session.
- Functional tests:
  - Invalid credentials → error dialog appears.
  - Valid credentials → `HRISDashboard` opens, login frame disposes.

---

## Acceptance Criteria

- [ ] Frame is fixed size (`400×520`), non-resizable, and centered on screen.
- [ ] White rounded card is visible on a soft `#F1F5F9` background.
- [ ] "DeskHR" title (blue, bold 28) and subtitle (muted gray, 13) are present.
- [ ] Email and password fields are stacked vertically with labels above.
- [ ] Show-password toggle button functions correctly (Show ↔ Hide).
- [ ] Remember-me checkbox is visible and checkable.
- [ ] Login button is full-width inside the card and styled with `PRIMARY` blue.
- [ ] Login/logout flow works end-to-end without regression.
- [ ] NetBeans GUI Builder can open `LoginFrame.form` without parse errors.
- [ ] `RoundedPanel` is reusable for future UI work.

# Plan: Login Page UI Revamp (Option A)

## Overview
Transform `LoginFrame` from a plain centered form into a modern, polished light-themed login screen using a custom `RoundedPanel` for the card, full-width inputs, a drawn logo icon, and a show-password toggle.

## Design Specification

| Element | Details |
|---------|---------|
| **Frame Background** | Soft light gray (`#F3F4F6` — `AppStyles.TABLE_HEADER_BG`) applied to the root content pane. |
| **Card** | Centered white `RoundedPanel` (custom inner class). Width ~400 px. Corner radius 16 px. Subtle drop shadow (translucent gray rectangle offset 2 px). 1 px border (`AppStyles.BORDER`) optional. Internal padding 32 px on all sides. |
| **Logo / Branding** | Java2D-drawn icon: 48 px circle filled with `AppStyles.PRIMARY`, white letter "D" centered inside. Below it: **"DeskHR"** in `AppStyles.FONT_FAMILY`, Bold, 24 px, `AppStyles.TEXT`. Below that: **"Sign in to your account"** in 13 px, `AppStyles.MUTED_TEXT`. |
| **Email Field** | Label "Email address" above field (12 px, `AppStyles.MUTED_TEXT`). Full-width `JTextField` with `AppStyles.styleLoginTextField` (increased vertical padding to 8 px). Height ~40 px. |
| **Password Field** | Label "Password" on the left, with a "Show password" `JCheckBox` aligned to the right of the same row. Full-width `JPasswordField` with `AppStyles.styleLoginPasswordField` (8 px padding). Height ~40 px. |
| **Sign In Button** | Full-width `JButton` styled with `AppStyles.stylePrimaryButton`, but forced taller (minimum 40 px height) and full width of the card. Text: **"Sign In"**. |
| **Forgot Password** | Non-interactive (for now) `JLabel` centered below the button: **"Forgot password?"** in 12 px, `AppStyles.MUTED_TEXT`. |

## Files to Modify

### 1. `src/hris/ui/AppStyles.java`
**Additions only. No changes to existing methods.**
- `styleLoginTextField(JTextField field)`: Same as `styleTextField` but with `BorderFactory.createEmptyBorder(8, 10, 8, 10)` for a taller, roomier input.
- `styleLoginPasswordField(JPasswordField field)`: Same logic for password fields.
- `styleMutedLabel(JLabel label)`: Set font to 12 px plain `FONT_FAMILY`, foreground `MUTED_TEXT`.
- `CARD_BG = Color.WHITE`
- `LOGIN_BG = TABLE_HEADER_BG` (or explicit `new Color(243,244,246)`)

### 2. `src/hris/ui/LoginFrame.form`
**Complete restructuring of the NetBeans form XML.**
- Replace the flat `GroupLayout` with nested panels.
- Add `backgroundPanel` (`JPanel`) as the sole direct child of the frame.
- Add `cardPanel` (`JPanel`) centered inside `backgroundPanel`.
- Inside `cardPanel`, arrange vertically:
  1. `logoLabel` (`JLabel`) — placeholder for the icon.
  2. `titleLabel` (`JLabel`) — "DeskHR".
  3. `subtitleLabel` (`JLabel`) — "Sign in to your account".
  4. `emailLabel` (`JLabel`) — "Email address".
  5. `jTextFieldEmail` (`JTextField`).
  6. `passwordRowPanel` (`JPanel`) containing `passwordLabel` (`JLabel`) and `showPasswordCheckBox` (`JCheckBox`) side by side.
  7. `jPasswordField` (`JPasswordField`).
  8. `jButtonLogin` (`JButton`) — "Sign In".
  9. `forgotLabel` (`JLabel`) — "Forgot password?".
- All layouts use `GroupLayout` so NetBeans GUI Builder can still preview and allow drag-and-drop edits.
- **Important:** `cardPanel` must remain a plain `JPanel` in the `.form` file (not `RoundedPanel`), because NetBeans GUI Builder cannot instantiate custom inner classes from the form XML without a custom bean descriptor. The `RoundedPanel` swap will happen at runtime in `postInit()`.

### 3. `src/hris/ui/LoginFrame.java`
**Two zones of change: inside and outside the guarded block.**

#### A. Inside `initComponents()` (guarded block)
Regenerate via NetBeans or manually sync to match the new `.form` XML. Declared fields expand to include:
- `backgroundPanel`, `cardPanel`
- `logoLabel`, `titleLabel`, `subtitleLabel`
- `emailLabel`, `passwordLabel`
- `showPasswordCheckBox`
- `forgotLabel`

#### B. Outside the guarded block (custom code)

**New Inner Class: `RoundedPanel`**
```java
private static class RoundedPanel extends javax.swing.JPanel {
    private final int radius;
    private final java.awt.Color shadowColor = new java.awt.Color(0, 0, 0, 40);

    RoundedPanel(int radius) {
        this.radius = radius;
        setOpaque(false);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        // Shadow
        g2.setColor(shadowColor);
        g2.fillRoundRect(2, 2, getWidth() - 4, getHeight() - 4, radius, radius);
        // Background
        g2.setColor(getBackground());
        g2.fillRoundRect(0, 0, getWidth() - 4, getHeight() - 4, radius, radius);
        g2.dispose();
        super.paintComponent(g);
    }
}
```

**Expanded `postInit()` logic:**
1. Set frame size to ~450 x 600 (or `pack()` with preferred size).
2. Set `backgroundPanel` background to `AppStyles.LOGIN_BG`.
3. Replace `cardPanel` instance with `new RoundedPanel(16)`:
   - Copy layout and children from the old `cardPanel` into the new `RoundedPanel`.
   - Set background to `Color.WHITE`.
   - Set `BorderFactory.createEmptyBorder(32, 32, 32, 32)`.
   - Insert into `backgroundPanel` in the same layout constraints.
4. Create and set the logo icon:
   - `logoLabel.setIcon(createLogoIcon(48, 48))`.
   - `createLogoIcon(int w, int h)` draws a filled primary circle + white "D" on a `BufferedImage`.
5. Style all labels and fields:
   - `AppStyles.styleMutedLabel(emailLabel, passwordLabel, subtitleLabel, forgotLabel)`.
   - `AppStyles.styleLoginTextField(jTextFieldEmail)`.
   - `AppStyles.styleLoginPasswordField(jPasswordField)`.
   - `AppStyles.stylePrimaryButton(jButtonLogin)`.
   - Force `jButtonLogin.setPreferredSize(new Dimension(0, 40))` for full-width tall button.
6. Wire the show-password toggle:
   - `showPasswordCheckBox.addActionListener(e -> { char echo = showPasswordCheckBox.isSelected() ? (char)0 : '•'; jPasswordField.setEchoChar(echo); })`.
7. Retain existing login action wiring (`doLogin()`, enter-key traversal, default button).

## NetBeans Compatibility
- The `.form` descriptor will use standard `JPanel` for `cardPanel`. NetBeans GUI Builder will open the form without errors.
- At runtime, `postInit()` swaps `cardPanel` for `RoundedPanel` and applies custom painting. This is a common, safe pattern in NetBeans projects.
- Custom listeners, icon painting, and dynamic styling remain outside the guarded `//GEN-BEGIN:initComponents` block.

## Testing Checklist (Post-Implementation)
- [ ] `ant compile` succeeds without errors.
- [ ] `java -cp "..." hris.ui.LoginFrame` opens and displays the card correctly.
- [ ] Email and password fields are tall, full-width, and visually centered.
- [ ] Show-password checkbox toggles echo character.
- [ ] Pressing Enter in email moves focus to password; pressing Enter in password triggers login.
- [ ] Successful login still opens `HRISDashboard`; failed login still shows error dialog.
- [ ] Frame opens centered on screen (`setLocationRelativeTo(null)`).

## Open Questions / Risks
- **Risk:** Replacing `cardPanel` at runtime may cause layout reflow flicker on very slow machines. Mitigation: do the swap before `setVisible(true)` (it already happens in the constructor before the frame is shown).
- **Risk:** NetBeans may overwrite `initComponents()` if opened in the GUI Builder later. Mitigation: always edit the form visually in NetBeans after the `.form` XML is updated, or avoid opening `LoginFrame` in the GUI Builder once the manual customizations are in place.

package hris.ui;

import hris.auth.AuthSession;
import hris.model.Staff;
import hris.store.StaffStore;
import hris.ui.components.InlineBanner;
import hris.ui.components.UiButtons;
import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/**
 * Swiss Daylight modal dialog for changing the logged-in user's password.
 */
public class ChangePasswordDialog extends JDialog {

    private final StaffStore store;
    private boolean passwordChanged = false;

    private JPasswordField oldField;
    private JPasswordField newField;
    private JPasswordField confirmField;
    private InlineBanner banner;

    public ChangePasswordDialog(Frame parent, StaffStore store) {
        super(parent, "Change Password", true);
        this.store = store;
        buildUi();
    }

    private void buildUi() {
        setSize(430, 380);
        setLocationRelativeTo(getOwner());

        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(AppTheme.SURFACE);
        root.setBorder(new EmptyBorder(20, 24, 20, 24));

        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.setOpaque(false);

        JLabel title = new JLabel("Change Password");
        title.setFont(AppTheme.FONT_PAGE_TITLE);
        title.setForeground(AppTheme.TEXT_PRIMARY);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(title);

        JLabel sub = new JLabel("Enter your current password and choose a new password.");
        sub.setFont(AppTheme.FONT_SMALL);
        sub.setForeground(AppTheme.TEXT_SECONDARY);
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(Box.createVerticalStrut(2));
        top.add(sub);

        banner = new InlineBanner();
        banner.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(Box.createVerticalStrut(10));
        top.add(banner);
        root.add(top, BorderLayout.NORTH);

        oldField = new JPasswordField();
        AppStyles.stylePasswordField(oldField);
        newField = new JPasswordField();
        AppStyles.stylePasswordField(newField);
        confirmField = new JPasswordField();
        AppStyles.stylePasswordField(confirmField);

        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setOpaque(false);

        addField(form, "Current Password", oldField);
        addField(form, "New Password", newField);
        addField(form, "Confirm New Password", confirmField);
        root.add(form, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        footer.setOpaque(false);
        JButton cancelBtn = UiButtons.secondary("Cancel");
        cancelBtn.addActionListener(e -> dispose());
        JButton saveBtn = UiButtons.primary("Update Password");
        saveBtn.addActionListener(e -> doSave());
        footer.add(cancelBtn);
        footer.add(saveBtn);
        root.add(footer, BorderLayout.SOUTH);

        DocumentListener clear = new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { banner.clear(); }
            @Override public void removeUpdate(DocumentEvent e) { banner.clear(); }
            @Override public void changedUpdate(DocumentEvent e) { banner.clear(); }
        };
        oldField.getDocument().addDocumentListener(clear);
        newField.getDocument().addDocumentListener(clear);
        confirmField.getDocument().addDocumentListener(clear);
        confirmField.addActionListener(e -> doSave());

        setContentPane(root);
        getRootPane().setDefaultButton(saveBtn);
    }

    private void addField(JPanel form, String label, JPasswordField field) {
        JLabel lbl = new JLabel(label);
        lbl.setFont(AppTheme.FONT_SMALL_BOLD);
        lbl.setForeground(AppTheme.TEXT_PRIMARY);
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        form.add(lbl);
        form.add(Box.createVerticalStrut(4));
        form.add(field);
        form.add(Box.createVerticalStrut(12));
    }

    private void doSave() {
        String oldPassword = new String(oldField.getPassword()).trim();
        String newPassword = new String(newField.getPassword()).trim();
        String confirmPassword = new String(confirmField.getPassword()).trim();

        if (oldPassword.isEmpty()) { banner.showError("Current password is required."); oldField.requestFocusInWindow(); return; }
        if (newPassword.isEmpty()) { banner.showError("New password is required."); newField.requestFocusInWindow(); return; }
        if (!newPassword.equals(confirmPassword)) { banner.showError("New password and confirmation do not match."); confirmField.requestFocusInWindow(); return; }

        Staff currentUser = AuthSession.getInstance().getCurrentUser();
        if (currentUser == null) return;

        String currentHash = StaffStore.hashPassword(oldPassword);
        if (currentUser.getPasswordHash() == null || !currentUser.getPasswordHash().equals(currentHash)) {
            banner.showError("Current password is incorrect.");
            oldField.setText("");
            oldField.requestFocusInWindow();
            return;
        }

        store.updatePassword(currentUser.getNip(), newPassword);
        currentUser.setPasswordHash(StaffStore.hashPassword(newPassword));
        passwordChanged = true;
        dispose();
    }

    public boolean isPasswordChanged() {
        return passwordChanged;
    }
}

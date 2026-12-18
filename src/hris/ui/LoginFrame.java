package hris.ui;

import com.formdev.flatlaf.FlatClientProperties;
import hris.HRISDashboard;
import hris.auth.AuthService;
import hris.model.Staff;
import hris.store.DBConnection;
import hris.store.StaffStore;
import hris.ui.components.AsyncRunner;
import hris.ui.components.CardPanel;
import hris.ui.components.Icons;
import hris.ui.components.InlineBanner;
import hris.ui.components.UiButtons;
import java.awt.*;
import java.util.prefs.Preferences;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/**
 * Swiss Daylight Login screen for DeskHR.
 */
public class LoginFrame extends JFrame {

    private static final String PREF_KEY_EMAIL = "remembered_email";

    private final Preferences prefs = Preferences.userNodeForPackage(LoginFrame.class);

    private JTextField emailField;
    private JPasswordField passwordField;
    private JCheckBox rememberCheckBox;
    private JButton loginButton;
    private InlineBanner errorBanner;

    public LoginFrame() {
        AppTheme.install();
        buildUi();
        loadRememberedEmail();
    }

    private void buildUi() {
        String title = "DeskHR — PT. Trimitra Prawara Goldland, Tbk";
        if (!DBConnection.isProd()) {
            title += " [DEV]";
        }
        setTitle(title);
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setSize(480, 560);
        setMinimumSize(new Dimension(440, 520));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new GridBagLayout());
        root.setBackground(AppTheme.CANVAS);
        root.setBorder(new EmptyBorder(24, 24, 24, 24));

        CardPanel card = new CardPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.withPadding(36, 36, 32, 36);
        card.setPreferredSize(new Dimension(388, 456));

        // Brand mark + Title (zero left indent so it aligns cleanly with fields)
        JPanel brandRow = new JPanel();
        brandRow.setLayout(new BoxLayout(brandRow, BoxLayout.X_AXIS));
        brandRow.setOpaque(false);
        brandRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        brandRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));

        JLabel logoIcon = new JLabel(Icons.brand(34));
        JLabel brandName = new JLabel("DeskHR");
        brandName.setFont(AppTheme.sansBold(23f));
        brandName.setForeground(AppTheme.TEXT_PRIMARY);
        brandRow.add(logoIcon);
        brandRow.add(Box.createHorizontalStrut(10));
        brandRow.add(brandName);
        card.add(brandRow);

        card.add(Box.createVerticalStrut(8));

        JLabel subtitle = new JLabel("PT. Trimitra Prawara Goldland, Tbk");
        subtitle.setFont(AppTheme.FONT_BODY);
        subtitle.setForeground(AppTheme.TEXT_SECONDARY);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        subtitle.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
        card.add(subtitle);

        card.add(Box.createVerticalStrut(20));

        // Inline error banner
        errorBanner = new InlineBanner();
        errorBanner.setAlignmentX(Component.LEFT_ALIGNMENT);
        errorBanner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        card.add(errorBanner);
        card.add(Box.createVerticalStrut(12));

        // Email field
        JLabel emailLabel = createFieldLabel("Work Email");
        card.add(emailLabel);
        card.add(Box.createVerticalStrut(6));

        emailField = new JTextField();
        AppStyles.styleTextField(emailField);
        emailField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "nama@trimitraprawaraland.co.id");
        emailField.setAlignmentX(Component.LEFT_ALIGNMENT);
        emailField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        emailField.setPreferredSize(new Dimension(316, 38));
        card.add(emailField);

        card.add(Box.createVerticalStrut(16));

        // Password field
        JLabel passwordLabel = createFieldLabel("Password");
        card.add(passwordLabel);
        card.add(Box.createVerticalStrut(6));

        passwordField = new JPasswordField();
        AppStyles.stylePasswordField(passwordField);
        passwordField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Enter your password");
        passwordField.setAlignmentX(Component.LEFT_ALIGNMENT);
        passwordField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        passwordField.setPreferredSize(new Dimension(316, 38));
        card.add(passwordField);

        card.add(Box.createVerticalStrut(12));

        // Remember email checkbox
        rememberCheckBox = new JCheckBox("Remember my email");
        rememberCheckBox.setFont(AppTheme.FONT_SMALL);
        rememberCheckBox.setForeground(AppTheme.TEXT_SECONDARY);
        rememberCheckBox.setOpaque(false);
        rememberCheckBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(rememberCheckBox);

        card.add(Box.createVerticalStrut(22));

        // Submit button
        loginButton = UiButtons.primary("Sign In");
        loginButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        loginButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        loginButton.setPreferredSize(new Dimension(316, 40));
        card.add(loginButton);

        card.add(Box.createVerticalGlue());
        card.add(Box.createVerticalStrut(16));

        JLabel footerHint = new JLabel("PT. Trimitra Prawara Goldland, Tbk · HRIS");
        footerHint.setFont(AppTheme.FONT_SMALL);
        footerHint.setForeground(AppTheme.TEXT_MUTED);
        footerHint.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(footerHint);

        root.add(card);
        setContentPane(root);
        getRootPane().setDefaultButton(loginButton);

        // Clear inline error when user edits input
        DocumentListener clearOnEdit = new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { errorBanner.clear(); }
            @Override public void removeUpdate(DocumentEvent e) { errorBanner.clear(); }
            @Override public void changedUpdate(DocumentEvent e) { errorBanner.clear(); }
        };
        emailField.getDocument().addDocumentListener(clearOnEdit);
        passwordField.getDocument().addDocumentListener(clearOnEdit);

        emailField.addActionListener(e -> passwordField.requestFocusInWindow());
        passwordField.addActionListener(e -> doLogin());
        loginButton.addActionListener(e -> doLogin());
    }

    private JLabel createFieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(AppTheme.FONT_SMALL_BOLD);
        label.setForeground(AppTheme.TEXT_PRIMARY);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private void loadRememberedEmail() {
        String saved = prefs.get(PREF_KEY_EMAIL, "");
        if (!saved.isEmpty()) {
            emailField.setText(saved);
            rememberCheckBox.setSelected(true);
            SwingUtilities.invokeLater(() -> passwordField.requestFocusInWindow());
        }
    }

    private void doLogin() {
        String email = emailField.getText().trim();
        String password = new String(passwordField.getPassword()).trim();

        if (email.isEmpty() || password.isEmpty()) {
            errorBanner.showError("Please enter both your email and password.");
            if (email.isEmpty()) {
                emailField.requestFocusInWindow();
            } else {
                passwordField.requestFocusInWindow();
            }
            return;
        }

        errorBanner.clear();
        setBusy(true);

        AsyncRunner.run(() -> {
            StaffStore store = new StaffStore();
            AuthService authService = new AuthService(store);
            return authService.login(email, password);
        }, staff -> {
            setBusy(false);
            if (staff == null) {
                errorBanner.showError("Invalid email or password. Please try again.");
                passwordField.setText("");
                passwordField.requestFocusInWindow();
                return;
            }
            if (rememberCheckBox.isSelected()) {
                prefs.put(PREF_KEY_EMAIL, email);
            } else {
                prefs.remove(PREF_KEY_EMAIL);
            }
            dispose();
            new HRISDashboard(staff).setVisible(true);
        }, err -> {
            setBusy(false);
            errorBanner.showError("Unable to connect to database: " + (err.getMessage() != null ? err.getMessage() : "Connection failed"));
        });
    }

    private void setBusy(boolean busy) {
        loginButton.setEnabled(!busy);
        loginButton.setText(busy ? "Signing in..." : "Sign In");
        emailField.setEnabled(!busy);
        passwordField.setEnabled(!busy);
    }

    public static void main(String[] args) {
        AppTheme.install();
        EventQueue.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}

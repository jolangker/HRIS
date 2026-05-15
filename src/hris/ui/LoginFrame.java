package hris.ui;

import hris.HRISDashboard;
import hris.auth.AuthService;
import hris.model.Staff;
import hris.store.StaffStore;
import java.awt.BorderLayout;
import java.awt.Color;
import javax.swing.GroupLayout;
import javax.swing.JPanel;

public class LoginFrame extends javax.swing.JFrame {

    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(LoginFrame.class.getName());

    public LoginFrame() {
        initComponents();
        postInit();
    }

    private void postInit() {
        setTitle("DeskHR - Login");
        setResizable(false);

        getContentPane().removeAll();

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(new Color(241, 245, 249));

        RoundedPanel card = new RoundedPanel(20, 4);
        card.setBackground(Color.WHITE);

        GroupLayout gl = new GroupLayout(card);
        card.setLayout(gl);

        gl.setHorizontalGroup(
            gl.createSequentialGroup()
                .addGap(40)
                .addGroup(gl.createParallelGroup(GroupLayout.Alignment.LEADING)
                    .addComponent(jLabelTitle)
                    .addComponent(jLabelSubtitle)
                    .addComponent(jLabelEmail)
                    .addComponent(jTextFieldEmail, GroupLayout.PREFERRED_SIZE, 280, GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabelPassword)
                    .addComponent(jPasswordField, GroupLayout.PREFERRED_SIZE, 280, GroupLayout.PREFERRED_SIZE)
                    .addComponent(jCheckBoxRemember)
                    .addComponent(jButtonLogin, GroupLayout.DEFAULT_SIZE, 280, Short.MAX_VALUE))
                .addGap(40)
        );

        gl.setVerticalGroup(
            gl.createSequentialGroup()
                .addGap(40)
                .addComponent(jLabelTitle)
                .addGap(4)
                .addComponent(jLabelSubtitle)
                .addGap(25)
                .addComponent(jLabelEmail)
                .addGap(4)
                .addComponent(jTextFieldEmail, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                .addGap(16)
                .addComponent(jLabelPassword)
                .addGap(4)
                .addComponent(jPasswordField, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE)
                .addGap(12)
                .addComponent(jCheckBoxRemember)
                .addGap(20)
                .addComponent(jButtonLogin, GroupLayout.PREFERRED_SIZE, 36, GroupLayout.PREFERRED_SIZE)
                .addGap(40)
        );

        root.add(card, BorderLayout.CENTER);
        setContentPane(root);

        setSize(400, 520);
        setLocationRelativeTo(null);

        getRootPane().setDefaultButton(jButtonLogin);

        AppStyles.stylePrimaryButton(jButtonLogin);
        AppStyles.styleTextField(jTextFieldEmail);
        AppStyles.stylePasswordField(jPasswordField);

        jButtonLogin.addActionListener(e -> doLogin());

        jPasswordField.addActionListener(e -> doLogin());
        jTextFieldEmail.addActionListener(e -> jPasswordField.requestFocus());
    }

    private void doLogin() {
        String email = jTextFieldEmail.getText().trim();
        String password = new String(jPasswordField.getPassword()).trim();

        if (email.isEmpty() || password.isEmpty()) {
            javax.swing.JOptionPane.showMessageDialog(this,
                    "Please enter both email and password.",
                    "Login Error", javax.swing.JOptionPane.ERROR_MESSAGE);
            return;
        }

        StaffStore store = new StaffStore();
        AuthService authService = new AuthService(store);
        Staff staff = authService.login(email, password);

        if (staff == null) {
            javax.swing.JOptionPane.showMessageDialog(this,
                    "Invalid email or password.",
                    "Login Error", javax.swing.JOptionPane.ERROR_MESSAGE);
            jPasswordField.setText("");
            return;
        }

        dispose();
        new HRISDashboard(staff).setVisible(true);
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jLabelTitle = new javax.swing.JLabel();
        jLabelSubtitle = new javax.swing.JLabel();
        jLabelEmail = new javax.swing.JLabel();
        jTextFieldEmail = new javax.swing.JTextField();
        jLabelPassword = new javax.swing.JLabel();
        jPasswordField = new javax.swing.JPasswordField();
        jCheckBoxRemember = new javax.swing.JCheckBox();
        jButtonLogin = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);

        jLabelTitle.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 28));
        jLabelTitle.setForeground(new java.awt.Color(59, 130, 246));
        jLabelTitle.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabelTitle.setText("DeskHR");

        jLabelSubtitle.setFont(new java.awt.Font("Segoe UI", java.awt.Font.PLAIN, 13));
        jLabelSubtitle.setForeground(new java.awt.Color(107, 114, 128));
        jLabelSubtitle.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabelSubtitle.setText("Human Resource Information System");

        jLabelEmail.setFont(new java.awt.Font("Segoe UI", java.awt.Font.PLAIN, 12));
        jLabelEmail.setForeground(new java.awt.Color(31, 41, 55));
        jLabelEmail.setText("Email");

        jTextFieldEmail.setFont(new java.awt.Font("Segoe UI", java.awt.Font.PLAIN, 13));
        jTextFieldEmail.setColumns(25);

        jLabelPassword.setFont(new java.awt.Font("Segoe UI", java.awt.Font.PLAIN, 12));
        jLabelPassword.setForeground(new java.awt.Color(31, 41, 55));
        jLabelPassword.setText("Password");

        jPasswordField.setFont(new java.awt.Font("Segoe UI", java.awt.Font.PLAIN, 13));
        jPasswordField.setColumns(25);

        jCheckBoxRemember.setFont(new java.awt.Font("Segoe UI", java.awt.Font.PLAIN, 12));
        jCheckBoxRemember.setText("Remember me");

        jButtonLogin.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 14));
        jButtonLogin.setText("Login");

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabelTitle)
                    .addComponent(jLabelSubtitle)
                    .addComponent(jLabelEmail)
                    .addComponent(jTextFieldEmail, javax.swing.GroupLayout.PREFERRED_SIZE, 280, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabelPassword)
                    .addComponent(jPasswordField, javax.swing.GroupLayout.PREFERRED_SIZE, 280, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jCheckBoxRemember)
                    .addComponent(jButtonLogin))
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(jLabelTitle)
                .addGap(4, 4, 4)
                .addComponent(jLabelSubtitle)
                .addGap(25, 25, 25)
                .addComponent(jLabelEmail)
                .addGap(4, 4, 4)
                .addComponent(jTextFieldEmail, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(16, 16, 16)
                .addComponent(jLabelPassword)
                .addGap(4, 4, 4)
                .addComponent(jPasswordField, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(12, 12, 12)
                .addComponent(jCheckBoxRemember)
                .addGap(20, 20, 20)
                .addComponent(jButtonLogin)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    public static void main(String args[]) {
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException ex) {
            logger.log(java.util.logging.Level.SEVERE, null, ex);
        }

        java.awt.EventQueue.invokeLater(() -> new LoginFrame().setVisible(true));
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton jButtonLogin;
    private javax.swing.JCheckBox jCheckBoxRemember;
    private javax.swing.JLabel jLabelEmail;
    private javax.swing.JLabel jLabelPassword;
    private javax.swing.JLabel jLabelSubtitle;
    private javax.swing.JLabel jLabelTitle;
    private javax.swing.JPasswordField jPasswordField;
    private javax.swing.JTextField jTextFieldEmail;
    // End of variables declaration//GEN-END:variables
}

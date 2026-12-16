package hris.ui;

import hris.auth.AuthSession;
import hris.model.Staff;
import hris.store.StaffStore;
import hris.ui.components.*;
import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/**
 * Swiss Daylight Employee Profile view: Hero identity card + 3 structured info cards.
 */
public class ProfilePanel extends JPanel {

    private final StaffStore store;

    public ProfilePanel() {
        this(new StaffStore());
    }

    public ProfilePanel(StaffStore store) {
        this.store = store;
        buildUi();
    }

    private void buildUi() {
        setLayout(new BorderLayout());
        setBackground(AppTheme.CANVAS);

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(AppTheme.CANVAS);
        content.setBorder(new EmptyBorder(20, 24, 24, 24));

        Staff user = AuthSession.getInstance().getCurrentUser();
        String fullName = user != null ? nonEmpty(user.getFullName()) : "Employee";
        String position = user != null ? nonEmpty(user.getPosition()) : "\u2014";
        String dept = user != null ? nonEmpty(user.getDepartment()) : "\u2014";
        String status = user != null && user.getStatus() != null ? user.getStatus() : "Active";
        String role = user != null && user.getRole() != null ? user.getRole() : "Staff";

        // Hero identity card
        CardPanel hero = new CardPanel(new BorderLayout(18, 0)).withPadding(20, 24, 20, 24);
        hero.setAlignmentX(Component.LEFT_ALIGNMENT);
        hero.setMaximumSize(new Dimension(Integer.MAX_VALUE, 108));

        hero.add(new AvatarCircle(fullName, 58, AppTheme.ACCENT_SOFT, AppTheme.ACCENT), BorderLayout.WEST);

        JPanel identity = new JPanel();
        identity.setLayout(new BoxLayout(identity, BoxLayout.Y_AXIS));
        identity.setOpaque(false);

        JPanel nameRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        nameRow.setOpaque(false);
        nameRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        nameRow.setBorder(new EmptyBorder(4, -8, 0, 0));

        JLabel nameLbl = new JLabel(fullName);
        nameLbl.setFont(AppTheme.FONT_PAGE_TITLE);
        nameLbl.setForeground(AppTheme.TEXT_PRIMARY);
        nameRow.add(nameLbl);
        nameRow.add(StatusBadge.forStatus(status));
        nameRow.add(StatusBadge.softNeutral(role));

        JLabel roleSub = new JLabel(position + "  \u00B7  " + dept);
        roleSub.setFont(AppTheme.FONT_BODY);
        roleSub.setForeground(AppTheme.TEXT_SECONDARY);
        roleSub.setAlignmentX(Component.LEFT_ALIGNMENT);
        roleSub.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));

        identity.add(nameRow);
        identity.add(Box.createVerticalStrut(4));
        identity.add(roleSub);
        hero.add(identity, BorderLayout.CENTER);

        JPanel rightHero = new JPanel(new GridBagLayout());
        rightHero.setOpaque(false);
        JButton changePwBtn = UiButtons.secondary("Change Password", Icons.get("lock", 14, AppTheme.TEXT_SECONDARY));
        changePwBtn.addActionListener(e -> {
            Frame parent = (Frame) SwingUtilities.getWindowAncestor(this);
            ChangePasswordDialog dlg = new ChangePasswordDialog(parent, store);
            dlg.setVisible(true);
            if (dlg.isPasswordChanged()) {
                ToastNotification.success(this, "Password updated successfully.");
            }
        });
        rightHero.add(changePwBtn);
        hero.add(rightHero, BorderLayout.EAST);

        content.add(hero);
        content.add(Box.createVerticalStrut(16));

        // 2-column grid for Personal + Employment
        JPanel topGrid = new JPanel(new GridLayout(1, 2, 16, 0));
        topGrid.setOpaque(false);
        topGrid.setAlignmentX(Component.LEFT_ALIGNMENT);
        topGrid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 260));

        topGrid.add(buildInfoCard("Personal Information", new String[][]{
                {"NIP", user != null ? nonEmpty(user.getNip()) : "\u2014"},
                {"Full Name", fullName},
                {"Birth Date", user != null ? nonEmpty(user.getBirthDate()) : "\u2014"},
                {"Gender", user != null ? nonEmpty(user.getGender()) : "\u2014"}
        }));

        String managerName = resolveManagerName(user != null ? user.getReportingManager() : null);
        topGrid.add(buildInfoCard("Employment Details", new String[][]{
                {"Position", position},
                {"Department", dept},
                {"Employment Type", user != null ? nonEmpty(user.getEmploymentType()) : "\u2014"},
                {"Hire Date", user != null ? nonEmpty(user.getHireDate()) : "\u2014"},
                {"Reporting Manager", managerName},
                {"Salary", user != null ? nonEmpty(user.getSalary()) : "\u2014"}
        }));

        content.add(topGrid);
        content.add(Box.createVerticalStrut(16));

        // Full-width Contact card
        CardPanel contactCard = buildInfoCard("Contact & Address", new String[][]{
                {"Work Email", user != null ? nonEmpty(user.getEmail()) : "\u2014"},
                {"Phone Number", user != null ? nonEmpty(user.getPhone()) : "\u2014"},
                {"Address", user != null ? nonEmpty(user.getAddress()) : "\u2014"}
        });
        contactCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        contactCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 200));
        content.add(contactCard);

        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(AppTheme.CANVAS);
        scroll.getVerticalScrollBar().setUnitIncrement(14);
        add(scroll, BorderLayout.CENTER);
    }

    private CardPanel buildInfoCard(String title, String[][] rows) {
        CardPanel card = new CardPanel(new BorderLayout()).withPadding(18, 22, 18, 22);

        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(AppTheme.FONT_SECTION);
        titleLbl.setForeground(AppTheme.TEXT_PRIMARY);
        titleLbl.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, AppTheme.ROW_DIVIDER),
                new EmptyBorder(0, 0, 10, 0)));
        card.add(titleLbl, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);
        grid.setBorder(new EmptyBorder(10, 0, 0, 0));
        GridBagConstraints g = new GridBagConstraints();
        g.anchor = GridBagConstraints.WEST;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(5, 0, 5, 16);

        for (int i = 0; i < rows.length; i++) {
            g.gridx = 0; g.gridy = i; g.weightx = 0.36;
            JLabel k = new JLabel(rows[i][0]);
            k.setFont(AppTheme.FONT_SMALL_BOLD);
            k.setForeground(AppTheme.TEXT_SECONDARY);
            grid.add(k, g);

            g.gridx = 1; g.weightx = 0.64;
            JLabel v = new JLabel(rows[i][1]);
            v.setFont(AppTheme.FONT_BODY);
            v.setForeground(AppTheme.TEXT_PRIMARY);
            grid.add(v, g);
        }

        card.add(grid, BorderLayout.CENTER);
        return card;
    }

    private String resolveManagerName(String managerNip) {
        if (managerNip == null || managerNip.trim().isEmpty()) return "\u2014";
        try {
            for (Staff mgr : store.getAll()) {
                if (mgr.getNip().equalsIgnoreCase(managerNip)) {
                    return mgr.getFullName();
                }
            }
        } catch (Exception ignored) {}
        return managerNip;
    }

    private static String nonEmpty(String s) {
        return (s == null || s.trim().isEmpty()) ? "\u2014" : s;
    }
}

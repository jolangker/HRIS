package hris.ui;

import hris.store.ConfigStore;
import hris.ui.components.InlineBanner;
import hris.ui.components.ToastNotification;
import hris.ui.components.UiButtons;
import java.awt.*;
import java.time.LocalTime;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/**
 * Swiss Daylight Office Hours configuration form inside SettingsPanel.
 */
public class OfficeHoursPanel extends JPanel {

    private final JTextField startTimeField;
    private final JSpinner toleranceSpinner;
    private final InlineBanner banner;

    public OfficeHoursPanel() {
        setLayout(new BorderLayout());
        setBackground(AppTheme.SURFACE);
        setBorder(new EmptyBorder(24, 28, 24, 28));

        JPanel stack = new JPanel();
        stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));
        stack.setOpaque(false);
        stack.setMaximumSize(new Dimension(460, 400));

        JLabel titleLbl = new JLabel("Office Hours Configuration");
        titleLbl.setFont(AppTheme.FONT_SECTION);
        titleLbl.setForeground(AppTheme.TEXT_PRIMARY);
        titleLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        stack.add(titleLbl);

        JLabel subLbl = new JLabel("Define standard work start time and grace period before attendance is marked Late.");
        subLbl.setFont(AppTheme.FONT_SMALL);
        subLbl.setForeground(AppTheme.TEXT_SECONDARY);
        subLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        stack.add(Box.createVerticalStrut(4));
        stack.add(subLbl);

        banner = new InlineBanner();
        banner.setAlignmentX(Component.LEFT_ALIGNMENT);
        stack.add(Box.createVerticalStrut(14));
        stack.add(banner);

        JLabel startLbl = new JLabel("Office Start Time (HH:mm)");
        startLbl.setFont(AppTheme.FONT_SMALL_BOLD);
        startLbl.setForeground(AppTheme.TEXT_PRIMARY);
        startLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        stack.add(Box.createVerticalStrut(10));
        stack.add(startLbl);
        stack.add(Box.createVerticalStrut(6));

        startTimeField = new JTextField(12);
        AppStyles.styleTextField(startTimeField);
        startTimeField.setFont(AppTheme.FONT_MONO_CELL);
        startTimeField.setAlignmentX(Component.LEFT_ALIGNMENT);
        startTimeField.setMaximumSize(new Dimension(220, 36));
        stack.add(startTimeField);

        JLabel tolLbl = new JLabel("Late Tolerance (minutes)");
        tolLbl.setFont(AppTheme.FONT_SMALL_BOLD);
        tolLbl.setForeground(AppTheme.TEXT_PRIMARY);
        tolLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        stack.add(Box.createVerticalStrut(16));
        stack.add(tolLbl);
        stack.add(Box.createVerticalStrut(6));

        toleranceSpinner = new JSpinner(new SpinnerNumberModel(15, 0, 120, 1));
        toleranceSpinner.setFont(AppTheme.FONT_BODY);
        toleranceSpinner.setAlignmentX(Component.LEFT_ALIGNMENT);
        toleranceSpinner.setMaximumSize(new Dimension(140, 36));
        toleranceSpinner.setPreferredSize(new Dimension(140, 36));
        stack.add(toleranceSpinner);

        stack.add(Box.createVerticalStrut(24));

        JButton saveBtn = UiButtons.primary("Save Configuration");
        saveBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        saveBtn.addActionListener(e -> saveConfig());
        stack.add(saveBtn);

        JPanel alignTop = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        alignTop.setOpaque(false);
        alignTop.add(stack);
        add(alignTop, BorderLayout.NORTH);

        loadCurrentValues();
    }

    private void loadCurrentValues() {
        try {
            ConfigStore config = ConfigStore.getInstance();
            String startTime = config.getConfig("office_start_time");
            String tolerance = config.getConfig("late_tolerance_minutes");
            startTimeField.setText(startTime != null ? startTime : "08:00");
            try {
                toleranceSpinner.setValue(Integer.parseInt(tolerance != null ? tolerance : "15"));
            } catch (NumberFormatException e) {
                toleranceSpinner.setValue(15);
            }
        } catch (Exception ex) {
            startTimeField.setText("08:00");
            toleranceSpinner.setValue(15);
        }
    }

    private void saveConfig() {
        banner.clear();
        String startTime = startTimeField.getText().trim();
        Object toleranceObj = toleranceSpinner.getValue();

        if (startTime.isEmpty()) {
            banner.showError("Office start time is required.");
            return;
        }
        try {
            LocalTime.parse(startTime);
        } catch (Exception e) {
            banner.showError("Invalid time format. Use HH:mm (e.g., 08:30).");
            return;
        }
        int tolerance = (toleranceObj instanceof Number) ? ((Number) toleranceObj).intValue() : -1;
        if (tolerance < 0) {
            banner.showError("Tolerance must be a non-negative number.");
            return;
        }

        try {
            ConfigStore config = ConfigStore.getInstance();
            config.setConfig("office_start_time", startTime);
            config.setConfig("late_tolerance_minutes", String.valueOf(tolerance));
            ToastNotification.success(this, "Office hours saved.");
        } catch (Exception ex) {
            banner.showError("Failed to save: " + ex.getMessage());
        }
    }
}

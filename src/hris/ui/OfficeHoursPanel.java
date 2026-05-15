package hris.ui;

import hris.store.ConfigStore;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class OfficeHoursPanel extends JPanel {

    private final JFormattedTextField startTimeField;
    private final JSpinner toleranceSpinner;

    public OfficeHoursPanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(10, 10, 10, 10));

        JLabel titleLabel = new JLabel("Office Hours Configuration");
        AppStyles.styleSectionHeader(titleLabel);
        add(titleLabel, BorderLayout.NORTH);

        JPanel formPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(4, 4, 4, 4);

        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 0;
        formPanel.add(new JLabel("Office Start Time (HH:mm):"), gbc);

        startTimeField = new JFormattedTextField();
        startTimeField.setColumns(10);
        AppStyles.styleTextField(startTimeField);
        gbc.gridx = 1;
        gbc.weightx = 1;
        formPanel.add(startTimeField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.weightx = 0;
        formPanel.add(new JLabel("Late Tolerance (minutes):"), gbc);

        toleranceSpinner = new JSpinner(new SpinnerNumberModel(15, 0, 120, 1));
        toleranceSpinner.setFont(new Font(AppStyles.FONT_FAMILY, Font.PLAIN, 13));
        Component editor = toleranceSpinner.getEditor();
        if (editor instanceof JSpinner.DefaultEditor) {
            ((JSpinner.DefaultEditor) editor).getTextField().setColumns(8);
        }
        toleranceSpinner.setPreferredSize(new Dimension(120, 26));
        gbc.gridx = 1;
        gbc.weightx = 1;
        formPanel.add(toleranceSpinner, gbc);

        add(formPanel, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 6));
        JButton saveBtn = AppStyles.makeRoundedButton("Save", AppStyles.PRIMARY);
        saveBtn.addActionListener(e -> saveConfig());
        buttonPanel.add(saveBtn);
        add(buttonPanel, BorderLayout.SOUTH);

        loadCurrentValues();
    }

    private void loadCurrentValues() {
        ConfigStore config = ConfigStore.getInstance();
        String startTime = config.getConfig("office_start_time");
        String tolerance = config.getConfig("late_tolerance_minutes");

        startTimeField.setText(startTime != null ? startTime : "08:00");
        try {
            toleranceSpinner.setValue(Integer.parseInt(tolerance != null ? tolerance : "15"));
        } catch (NumberFormatException e) {
            toleranceSpinner.setValue(15);
        }
    }

    private void saveConfig() {
        String startTime = startTimeField.getText().trim();
        Object toleranceObj = toleranceSpinner.getValue();

        if (startTime.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Office start time is required.", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            java.time.LocalTime.parse(startTime);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Invalid time format. Use HH:mm.", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (!(toleranceObj instanceof Integer) && !(toleranceObj instanceof Number)) {
            JOptionPane.showMessageDialog(this, "Invalid tolerance value.", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int tolerance = ((Number) toleranceObj).intValue();
        if (tolerance < 0) {
            JOptionPane.showMessageDialog(this, "Tolerance must be a non-negative number.", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }

        ConfigStore config = ConfigStore.getInstance();
        config.setConfig("office_start_time", startTime);
        config.setConfig("late_tolerance_minutes", String.valueOf(tolerance));
        JOptionPane.showMessageDialog(this, "Office hours saved.", "Success", JOptionPane.INFORMATION_MESSAGE);
    }
}

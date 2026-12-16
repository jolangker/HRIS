package hris.ui.components;

import com.formdev.flatlaf.FlatClientProperties;
import hris.ui.AppTheme;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/**
 * Modern FlatLaf-native date picker replacing legacy SwingX JXDatePicker.
 * Stores and formats dates strictly as yyyy-MM-dd.
 */
public class DatePickerField extends JPanel {

    public static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final JTextField textField;
    private final JButton triggerButton;
    private final List<ActionListener> listeners = new ArrayList<>();

    public DatePickerField() {
        this("yyyy-MM-dd");
    }

    public DatePickerField(String placeholder) {
        super(new BorderLayout(4, 0));
        setOpaque(false);

        textField = new JTextField(10);
        textField.setFont(AppTheme.FONT_MONO_CELL);
        textField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, placeholder);
        textField.putClientProperty(FlatClientProperties.STYLE,
                "arc: 8; margin: 5,10,5,10; borderColor: #CBD5E1; focusedBorderColor: #2563EB; background: #FFFFFF;");
        textField.addActionListener(e -> fireChanged());

        triggerButton = UiButtons.iconButton(Icons.get("calendar", 15, AppTheme.TEXT_SECONDARY), "Pick Date");
        triggerButton.setPreferredSize(new Dimension(34, 34));
        triggerButton.addActionListener(e -> showCalendarPopup());

        add(textField, BorderLayout.CENTER);
        add(triggerButton, BorderLayout.EAST);
    }

    public String getDateString() {
        return textField.getText().trim();
    }

    public LocalDate getLocalDate() {
        String txt = getDateString();
        if (txt.isEmpty()) return null;
        try {
            return LocalDate.parse(txt, FORMATTER);
        } catch (DateTimeParseException ex) {
            return null;
        }
    }

    public void setDateString(String yyyyMmDd) {
        textField.setText(yyyyMmDd != null ? yyyyMmDd.trim() : "");
    }

    public void setLocalDate(LocalDate date) {
        textField.setText(date != null ? date.format(FORMATTER) : "");
        fireChanged();
    }

    public void clear() {
        textField.setText("");
        fireChanged();
    }

    public JTextField getTextField() {
        return textField;
    }

    public void addActionListener(ActionListener listener) {
        listeners.add(listener);
    }

    private void fireChanged() {
        ActionEvent evt = new ActionEvent(this, ActionEvent.ACTION_PERFORMED, getDateString());
        for (ActionListener l : listeners) {
            l.actionPerformed(evt);
        }
    }

    private void showCalendarPopup() {
        LocalDate initial = getLocalDate();
        if (initial == null) {
            initial = LocalDate.now();
        }

        JPopupMenu popup = new JPopupMenu();
        popup.setBorder(BorderFactory.createLineBorder(AppTheme.BORDER, 1));
        popup.setBackground(AppTheme.SURFACE);

        CalendarPopupPanel calPanel = new CalendarPopupPanel(initial, selected -> {
            setLocalDate(selected);
            popup.setVisible(false);
        }, () -> {
            clear();
            popup.setVisible(false);
        });
        popup.add(calPanel);
        popup.show(this, 0, getHeight() + 4);
    }

    private static final class CalendarPopupPanel extends JPanel {
        private YearMonth currentMonth;
        private final LocalDate selectedDate;
        private final java.util.function.Consumer<LocalDate> onSelect;
        private final Runnable onClear;
        private final JLabel monthLabel = new JLabel("", SwingConstants.CENTER);
        private final JPanel daysGrid = new JPanel(new GridLayout(0, 7, 2, 2));

        CalendarPopupPanel(LocalDate initial, java.util.function.Consumer<LocalDate> onSelect, Runnable onClear) {
            super(new BorderLayout(0, 8));
            this.selectedDate = initial;
            this.currentMonth = YearMonth.from(initial);
            this.onSelect = onSelect;
            this.onClear = onClear;

            setBackground(AppTheme.SURFACE);
            setBorder(new EmptyBorder(10, 10, 10, 10));
            setPreferredSize(new Dimension(264, 280));

            JPanel header = new JPanel(new BorderLayout(4, 0));
            header.setOpaque(false);
            JButton prevBtn = UiButtons.iconButton(Icons.get("chevron-left", 14, AppTheme.TEXT_SECONDARY), "Previous month");
            prevBtn.setPreferredSize(new Dimension(28, 28));
            prevBtn.addActionListener(e -> { currentMonth = currentMonth.minusMonths(1); rebuildDays(); });

            JButton nextBtn = UiButtons.iconButton(Icons.get("chevron-right", 14, AppTheme.TEXT_SECONDARY), "Next month");
            nextBtn.setPreferredSize(new Dimension(28, 28));
            nextBtn.addActionListener(e -> { currentMonth = currentMonth.plusMonths(1); rebuildDays(); });

            monthLabel.setFont(AppTheme.FONT_BODY_BOLD);
            monthLabel.setForeground(AppTheme.TEXT_PRIMARY);

            header.add(prevBtn, BorderLayout.WEST);
            header.add(monthLabel, BorderLayout.CENTER);
            header.add(nextBtn, BorderLayout.EAST);
            add(header, BorderLayout.NORTH);

            daysGrid.setOpaque(false);
            add(daysGrid, BorderLayout.CENTER);

            JPanel footer = new JPanel(new BorderLayout());
            footer.setOpaque(false);
            JButton todayBtn = UiButtons.link("Today", null);
            todayBtn.addActionListener(e -> onSelect.accept(LocalDate.now()));
            JButton clearBtn = UiButtons.link("Clear", null);
            clearBtn.setForeground(AppTheme.TEXT_SECONDARY);
            clearBtn.addActionListener(e -> onClear.run());
            footer.add(todayBtn, BorderLayout.WEST);
            footer.add(clearBtn, BorderLayout.EAST);
            add(footer, BorderLayout.SOUTH);

            rebuildDays();
        }

        private void rebuildDays() {
            daysGrid.removeAll();
            monthLabel.setText(currentMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy")));

            String[] headers = {"Mo", "Tu", "We", "Th", "Fr", "Sa", "Su"};
            for (String h : headers) {
                JLabel lbl = new JLabel(h, SwingConstants.CENTER);
                lbl.setFont(AppTheme.FONT_CAPTION);
                lbl.setForeground(AppTheme.TEXT_MUTED);
                daysGrid.add(lbl);
            }

            LocalDate first = currentMonth.atDay(1);
            int pad = first.getDayOfWeek().getValue() - 1;
            for (int i = 0; i < pad; i++) {
                daysGrid.add(new JLabel(""));
            }

            LocalDate today = LocalDate.now();
            int len = currentMonth.lengthOfMonth();
            for (int day = 1; day <= len; day++) {
                LocalDate date = currentMonth.atDay(day);
                JButton btn = new JButton(String.valueOf(day));
                btn.setFont(AppTheme.FONT_SMALL);
                btn.setMargin(new Insets(2, 2, 2, 2));
                btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                boolean isSel = date.equals(selectedDate);
                boolean isToday = date.equals(today);
                if (isSel) {
                    btn.putClientProperty(FlatClientProperties.STYLE,
                            "arc: 6; background: #2563EB; foreground: #FFFFFF; borderWidth: 0; font: bold;");
                } else if (isToday) {
                    btn.putClientProperty(FlatClientProperties.STYLE,
                            "arc: 6; background: #EFF6FF; foreground: #2563EB; borderColor: #93C5FD; borderWidth: 1;");
                } else {
                    btn.putClientProperty(FlatClientProperties.STYLE,
                            "arc: 6; background: #FFFFFF; foreground: #0F172A; hoverBackground: #F1F5F9; borderWidth: 0;");
                }
                btn.addActionListener(e -> onSelect.accept(date));
                daysGrid.add(btn);
            }

            daysGrid.revalidate();
            daysGrid.repaint();
        }
    }
}

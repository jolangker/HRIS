package hris.ui;

import hris.store.MasterDataStore;
import hris.ui.components.Icons;
import hris.ui.components.InlineBanner;
import hris.ui.components.ToastNotification;
import hris.ui.components.UiButtons;
import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/**
 * Swiss Daylight Master Data category editor inside SettingsPanel.
 */
public class MasterDataDetailPanel extends JPanel {

    private final String category;
    private final MasterDataStore store;
    private final DefaultListModel<String> listModel = new DefaultListModel<>();
    private final JList<String> list;
    private final JLabel countLabel;
    private final JButton editBtn;
    private final JButton deleteBtn;

    public MasterDataDetailPanel(String category, MasterDataStore store) {
        this.category = category;
        this.store = store;

        setLayout(new BorderLayout(0, 14));
        setBackground(AppTheme.SURFACE);
        setBorder(new EmptyBorder(20, 24, 20, 24));

        // Header row
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);

        JPanel titleStack = new JPanel();
        titleStack.setLayout(new BoxLayout(titleStack, BoxLayout.Y_AXIS));
        titleStack.setOpaque(false);

        JLabel titleLbl = new JLabel(category);
        titleLbl.setFont(AppTheme.FONT_SECTION);
        titleLbl.setForeground(AppTheme.TEXT_PRIMARY);
        countLabel = new JLabel("0 items");
        countLabel.setFont(AppTheme.FONT_SMALL);
        countLabel.setForeground(AppTheme.TEXT_SECONDARY);
        titleStack.add(titleLbl);
        titleStack.add(Box.createVerticalStrut(2));
        titleStack.add(countLabel);
        header.add(titleStack, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);

        editBtn = UiButtons.secondary("Edit", Icons.get("edit", 14, AppTheme.TEXT_SECONDARY));
        editBtn.setEnabled(false);
        editBtn.addActionListener(e -> openEditDialog());

        deleteBtn = UiButtons.dangerOutline("Delete", Icons.get("trash", 14, AppTheme.DANGER));
        deleteBtn.setEnabled(false);
        deleteBtn.addActionListener(e -> deleteSelected());

        JButton addBtn = UiButtons.primary("Add Item", Icons.get("plus", 14, Color.WHITE));
        addBtn.addActionListener(e -> openAddDialog());

        actions.add(editBtn);
        actions.add(deleteBtn);
        actions.add(addBtn);
        header.add(actions, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        // Item list
        list = new JList<>(listModel);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setBackground(AppTheme.SURFACE);
        list.setCellRenderer(new CleanListRenderer());
        list.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                boolean hasSel = list.getSelectedIndex() >= 0;
                editBtn.setEnabled(hasSel);
                deleteBtn.setEnabled(hasSel);
            }
        });

        JScrollPane scroll = new JScrollPane(list);
        scroll.setBorder(BorderFactory.createLineBorder(AppTheme.BORDER, 1));
        scroll.getViewport().setBackground(AppTheme.SURFACE);
        add(scroll, BorderLayout.CENTER);

        refresh();
    }

    public void refresh() {
        listModel.clear();
        try {
            for (String item : store.getItems(category)) {
                listModel.addElement(item);
            }
        } catch (Exception ignored) {}
        countLabel.setText(listModel.size() + (listModel.size() == 1 ? " item" : " items"));
        editBtn.setEnabled(false);
        deleteBtn.setEnabled(false);
    }

    private void openAddDialog() {
        String val = promptItemValue("Add " + category, "Enter new " + category.toLowerCase() + " name:", "", -1);
        if (val != null) {
            store.addItem(category, val);
            refresh();
            ToastNotification.success(this, "Added \"" + val + "\".");
        }
    }

    private void openEditDialog() {
        int idx = list.getSelectedIndex();
        if (idx < 0) return;
        String oldVal = listModel.get(idx);
        String newVal = promptItemValue("Edit " + category, "Update " + category.toLowerCase() + " name:", oldVal, idx);
        if (newVal != null && !newVal.equalsIgnoreCase(oldVal)) {
            store.updateItem(category, oldVal, newVal);
            refresh();
            ToastNotification.success(this, "Updated to \"" + newVal + "\".");
        }
    }

    private void deleteSelected() {
        int idx = list.getSelectedIndex();
        if (idx < 0) return;
        String val = listModel.get(idx);
        int confirm = JOptionPane.showConfirmDialog(this,
                "Delete \"" + val + "\" from " + category + "?",
                "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm == JOptionPane.YES_OPTION) {
            store.deleteItem(category, val);
            refresh();
            ToastNotification.success(this, "Deleted \"" + val + "\".");
        }
    }

    private String promptItemValue(String title, String label, String initial, int excludeIdx) {
        final String[] result = {null};
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), title, true);
        dialog.setSize(400, 210);
        dialog.setLocationRelativeTo(this);

        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(AppTheme.SURFACE);
        root.setBorder(new EmptyBorder(20, 24, 20, 24));

        InlineBanner banner = new InlineBanner();
        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setOpaque(false);

        JLabel lbl = new JLabel(label);
        lbl.setFont(AppTheme.FONT_SMALL_BOLD);
        lbl.setForeground(AppTheme.TEXT_PRIMARY);
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextField input = new JTextField(initial);
        AppStyles.styleTextField(input);
        input.setAlignmentX(Component.LEFT_ALIGNMENT);
        input.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));

        banner.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(banner);
        body.add(Box.createVerticalStrut(6));
        body.add(lbl);
        body.add(Box.createVerticalStrut(6));
        body.add(input);
        root.add(body, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        footer.setOpaque(false);
        JButton cancel = UiButtons.secondary("Cancel");
        cancel.addActionListener(e -> dialog.dispose());
        JButton save = UiButtons.primary("Save");
        save.addActionListener(e -> {
            String trimmed = input.getText().trim();
            if (trimmed.isEmpty()) {
                banner.showError("Name cannot be empty.");
                return;
            }
            for (int i = 0; i < listModel.size(); i++) {
                if (i != excludeIdx && listModel.get(i).equalsIgnoreCase(trimmed)) {
                    banner.showError("\"" + trimmed + "\" already exists.");
                    return;
                }
            }
            result[0] = trimmed;
            dialog.dispose();
        });
        footer.add(cancel);
        footer.add(save);
        root.add(footer, BorderLayout.SOUTH);

        dialog.setContentPane(root);
        dialog.getRootPane().setDefaultButton(save);
        dialog.setVisible(true);
        return result[0];
    }

    private static final class CleanListRenderer extends JPanel implements ListCellRenderer<String> {
        private final JLabel label = new JLabel();

        CleanListRenderer() {
            setLayout(new BorderLayout());
            label.setFont(AppTheme.FONT_BODY);
            add(label, BorderLayout.CENTER);
            setOpaque(true);
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends String> list,
                String value, int index, boolean isSelected, boolean cellHasFocus) {
            label.setText(value);
            if (isSelected) {
                setBackground(AppTheme.ACCENT_SOFT);
                label.setForeground(AppTheme.ACCENT);
                label.setFont(AppTheme.FONT_BODY_BOLD);
            } else {
                setBackground(AppTheme.SURFACE);
                label.setForeground(AppTheme.TEXT_PRIMARY);
                label.setFont(AppTheme.FONT_BODY);
            }
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, AppTheme.ROW_DIVIDER),
                    new EmptyBorder(10, 14, 10, 14)));
            return this;
        }
    }
}

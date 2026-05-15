package hris.ui;

import hris.store.MasterDataStore;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;

public class MasterDataDetailPanel extends JPanel {

    private final String category;
    private final MasterDataStore store;
    private final DefaultListModel<String> listModel;
    private final JList<String> list;

    public MasterDataDetailPanel(String category, MasterDataStore store) {
        this.category = category;
        this.store = store;
        this.listModel = new DefaultListModel<>();
        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(10, 10, 10, 10));

        JLabel titleLabel = new JLabel(category);
        AppStyles.styleSectionHeader(titleLabel);
        add(titleLabel, BorderLayout.NORTH);

        list = new JList<>(listModel);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setCellRenderer(new CardListCellRenderer());
        JScrollPane scrollPane = new JScrollPane(list);
        AppStyles.styleScrollPane(scrollPane);
        add(scrollPane, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 6));

        JButton addBtn = AppStyles.makeRoundedButton("Add", AppStyles.PRIMARY);
        JButton editBtn = AppStyles.makeRoundedButton("Edit", AppStyles.SUCCESS);
        JButton deleteBtn = AppStyles.makeRoundedButton("Delete", AppStyles.DANGER);
        JButton cancelBtn = AppStyles.makeRoundedButton("Cancel", AppStyles.SECONDARY);

        addBtn.addActionListener(e -> {
            String value = JOptionPane.showInputDialog(MasterDataDetailPanel.this,
                    "Enter new " + category + " name:", "Add " + category,
                    JOptionPane.PLAIN_MESSAGE);
            if (value == null || value.trim().isEmpty()) {
                return;
            }
            String trimmed = value.trim();
            for (int i = 0; i < listModel.size(); i++) {
                if (listModel.get(i).equalsIgnoreCase(trimmed)) {
                    JOptionPane.showMessageDialog(MasterDataDetailPanel.this,
                            "\"" + trimmed + "\" already exists.", "Duplicate",
                            JOptionPane.WARNING_MESSAGE);
                    return;
                }
            }
            store.addItem(category, trimmed);
            refresh();
        });

        editBtn.addActionListener(e -> {
            int selectedIndex = list.getSelectedIndex();
            if (selectedIndex < 0) {
                JOptionPane.showMessageDialog(MasterDataDetailPanel.this,
                        "Please select an item to edit.", "No Selection",
                        JOptionPane.WARNING_MESSAGE);
                return;
            }
            String oldValue = listModel.get(selectedIndex);
            String newValue = JOptionPane.showInputDialog(MasterDataDetailPanel.this,
                    "Edit " + category + " name:", oldValue);
            if (newValue == null || newValue.trim().isEmpty() || newValue.trim().equalsIgnoreCase(oldValue)) {
                return;
            }
            String trimmed = newValue.trim();
            for (int i = 0; i < listModel.size(); i++) {
                if (i != selectedIndex && listModel.get(i).equalsIgnoreCase(trimmed)) {
                    JOptionPane.showMessageDialog(MasterDataDetailPanel.this,
                            "\"" + trimmed + "\" already exists.", "Duplicate",
                            JOptionPane.WARNING_MESSAGE);
                    return;
                }
            }
            store.updateItem(category, oldValue, trimmed);
            refresh();
        });

        deleteBtn.addActionListener(e -> {
            int selectedIndex = list.getSelectedIndex();
            if (selectedIndex < 0) {
                JOptionPane.showMessageDialog(MasterDataDetailPanel.this,
                        "Please select an item to delete.", "No Selection",
                        JOptionPane.WARNING_MESSAGE);
                return;
            }
            String value = listModel.get(selectedIndex);
            int confirm = JOptionPane.showConfirmDialog(MasterDataDetailPanel.this,
                    "Are you sure you want to delete \"" + value + "\"?",
                    "Confirm Delete", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                store.deleteItem(category, value);
                refresh();
            }
        });

        cancelBtn.addActionListener(e -> list.clearSelection());

        buttonPanel.add(addBtn);
        buttonPanel.add(editBtn);
        buttonPanel.add(deleteBtn);
        buttonPanel.add(cancelBtn);

        add(buttonPanel, BorderLayout.SOUTH);

        refresh();
    }

    public void refresh() {
        listModel.clear();
        for (String item : store.getItems(category)) {
            listModel.addElement(item);
        }
    }

    private static class CardListCellRenderer extends JPanel implements ListCellRenderer<String> {

        private final JLabel label;

        CardListCellRenderer() {
            setLayout(new BorderLayout());
            setBorder(new EmptyBorder(4, 8, 4, 8));
            label = new JLabel();
            label.setFont(new Font(AppStyles.FONT_FAMILY, Font.PLAIN, 13));
            add(label, BorderLayout.CENTER);
            setOpaque(true);
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends String> list,
                                                       String value, int index,
                                                       boolean isSelected, boolean cellHasFocus) {
            label.setText(value);
            if (isSelected) {
                setBackground(AppStyles.PRIMARY);
                label.setForeground(Color.WHITE);
                setBorder(BorderFactory.createCompoundBorder(
                    new LineBorder(AppStyles.PRIMARY, 1),
                    new EmptyBorder(4, 8, 4, 8)
                ));
            } else {
                setBackground(Color.WHITE);
                label.setForeground(AppStyles.TEXT);
                setBorder(BorderFactory.createCompoundBorder(
                    new LineBorder(AppStyles.BORDER, 1),
                    new EmptyBorder(4, 8, 4, 8)
                ));
            }
            return this;
        }
    }
}

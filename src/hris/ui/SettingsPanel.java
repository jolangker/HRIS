package hris.ui;

import hris.store.MasterDataStore;

import javax.swing.*;
import java.awt.*;

public class SettingsPanel extends JPanel {

    private final MasterDataStore store;
    private final JTabbedPane tabbedPane;

    public SettingsPanel() {
        this.store = MasterDataStore.getInstance();
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JLabel title = new JLabel("Master Data Settings");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        add(title, BorderLayout.NORTH);

        tabbedPane = new JTabbedPane();
        tabbedPane.setFont(new Font("Segoe UI", Font.PLAIN, 13));

        for (String category : store.getCategoryNames()) {
            tabbedPane.addTab(category, createCategoryPanel(category));
        }

        add(tabbedPane, BorderLayout.CENTER);
    }

    private JPanel createCategoryPanel(String category) {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        DefaultListModel<String> listModel = new DefaultListModel<>();
        refreshListModel(listModel, category);

        JList<String> list = new JList<>(listModel);
        list.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane scrollPane = new JScrollPane(list);
        panel.add(scrollPane, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 6));

        JButton addBtn = makeRoundedButton("Add", new Color(59, 130, 246));
        JButton editBtn = makeRoundedButton("Edit", new Color(34, 197, 94));
        JButton deleteBtn = makeRoundedButton("Delete", new Color(239, 68, 68));
        JButton cancelBtn = makeRoundedButton("Cancel", new Color(107, 114, 128));

        addBtn.addActionListener(e -> {
            String value = JOptionPane.showInputDialog(SettingsPanel.this,
                    "Enter new " + category + " name:", "Add " + category,
                    JOptionPane.PLAIN_MESSAGE);
            if (value == null || value.trim().isEmpty()) {
                return;
            }
            String trimmed = value.trim();
            for (int i = 0; i < listModel.size(); i++) {
                if (listModel.get(i).equalsIgnoreCase(trimmed)) {
                    JOptionPane.showMessageDialog(SettingsPanel.this,
                            "\"" + trimmed + "\" already exists.", "Duplicate",
                            JOptionPane.WARNING_MESSAGE);
                    return;
                }
            }
            store.addItem(category, trimmed);
            refreshListModel(listModel, category);
        });

        editBtn.addActionListener(e -> {
            int selectedIndex = list.getSelectedIndex();
            if (selectedIndex < 0) {
                JOptionPane.showMessageDialog(SettingsPanel.this,
                        "Please select an item to edit.", "No Selection",
                        JOptionPane.WARNING_MESSAGE);
                return;
            }
            String oldValue = listModel.get(selectedIndex);
            String newValue = JOptionPane.showInputDialog(SettingsPanel.this,
                    "Edit " + category + " name:", oldValue);
            if (newValue == null || newValue.trim().isEmpty() || newValue.trim().equalsIgnoreCase(oldValue)) {
                return;
            }
            String trimmed = newValue.trim();
            for (int i = 0; i < listModel.size(); i++) {
                if (i != selectedIndex && listModel.get(i).equalsIgnoreCase(trimmed)) {
                    JOptionPane.showMessageDialog(SettingsPanel.this,
                            "\"" + trimmed + "\" already exists.", "Duplicate",
                            JOptionPane.WARNING_MESSAGE);
                    return;
                }
            }
            store.updateItem(category, oldValue, trimmed);
            refreshListModel(listModel, category);
        });

        deleteBtn.addActionListener(e -> {
            int selectedIndex = list.getSelectedIndex();
            if (selectedIndex < 0) {
                JOptionPane.showMessageDialog(SettingsPanel.this,
                        "Please select an item to delete.", "No Selection",
                        JOptionPane.WARNING_MESSAGE);
                return;
            }
            String value = listModel.get(selectedIndex);
            int confirm = JOptionPane.showConfirmDialog(SettingsPanel.this,
                    "Are you sure you want to delete \"" + value + "\"?",
                    "Confirm Delete", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                store.deleteItem(category, value);
                refreshListModel(listModel, category);
            }
        });

        cancelBtn.addActionListener(e -> list.clearSelection());

        buttonPanel.add(addBtn);
        buttonPanel.add(editBtn);
        buttonPanel.add(deleteBtn);
        buttonPanel.add(cancelBtn);

        panel.add(buttonPanel, BorderLayout.SOUTH);
        return panel;
    }

    private void refreshListModel(DefaultListModel<String> model, String category) {
        model.clear();
        for (String item : store.getItems(category)) {
            model.addElement(item);
        }
    }

    private JButton makeRoundedButton(String text, Color bgColor) {
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(bgColor);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                g2.dispose();
                super.paintComponent(g);
            }

            @Override
            protected void paintBorder(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(bgColor.darker());
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                g2.dispose();
            }

            @Override
            public boolean isOpaque() {
                return false;
            }

            @Override
            public void updateUI() {
                super.updateUI();
                setContentAreaFilled(false);
                setFocusPainted(false);
            }
        };
        btn.setBackground(bgColor);
        btn.setForeground(Color.WHITE);
        btn.setContentAreaFilled(false);
        btn.setFocusPainted(false);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        return btn;
    }
}

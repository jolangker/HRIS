/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JPanel.java to edit this template
 */
package hris.ui;

import hris.store.MasterDataStore;

/**
 *
 * @author User
 */
public class SettingsPanel extends javax.swing.JPanel {

    private final MasterDataStore store;

    /**
     * Creates new form SettingsPanel
     */
    public SettingsPanel() {
        this.store = MasterDataStore.getInstance();
        initComponents();
        postInit();
    }

    private void postInit() {
        jLabelTitle.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 18));
        jTabbedPane.setFont(new java.awt.Font("Segoe UI", java.awt.Font.PLAIN, 13));

        for (String category : store.getCategoryNames()) {
            jTabbedPane.addTab(category, createCategoryPanel(category));
        }
    }

    private javax.swing.JPanel createCategoryPanel(String category) {
        javax.swing.JPanel panel = new javax.swing.JPanel(new java.awt.BorderLayout(10, 10));
        panel.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 10, 10, 10));

        javax.swing.DefaultListModel<String> listModel = new javax.swing.DefaultListModel<>();
        refreshListModel(listModel, category);

        javax.swing.JList<String> list = new javax.swing.JList<>(listModel);
        list.setFont(new java.awt.Font("Segoe UI", java.awt.Font.PLAIN, 13));
        list.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        javax.swing.JScrollPane scrollPane = new javax.swing.JScrollPane(list);
        panel.add(scrollPane, java.awt.BorderLayout.CENTER);

        javax.swing.JPanel buttonPanel = new javax.swing.JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 6, 6));

        javax.swing.JButton addBtn = makeRoundedButton("Add", new java.awt.Color(59, 130, 246));
        javax.swing.JButton editBtn = makeRoundedButton("Edit", new java.awt.Color(34, 197, 94));
        javax.swing.JButton deleteBtn = makeRoundedButton("Delete", new java.awt.Color(239, 68, 68));
        javax.swing.JButton cancelBtn = makeRoundedButton("Cancel", new java.awt.Color(107, 114, 128));

        addBtn.addActionListener(e -> {
            String value = javax.swing.JOptionPane.showInputDialog(SettingsPanel.this,
                    "Enter new " + category + " name:", "Add " + category,
                    javax.swing.JOptionPane.PLAIN_MESSAGE);
            if (value == null || value.trim().isEmpty()) {
                return;
            }
            String trimmed = value.trim();
            for (int i = 0; i < listModel.size(); i++) {
                if (listModel.get(i).equalsIgnoreCase(trimmed)) {
                    javax.swing.JOptionPane.showMessageDialog(SettingsPanel.this,
                            "\"" + trimmed + "\" already exists.", "Duplicate",
                            javax.swing.JOptionPane.WARNING_MESSAGE);
                    return;
                }
            }
            store.addItem(category, trimmed);
            refreshListModel(listModel, category);
        });

        editBtn.addActionListener(e -> {
            int selectedIndex = list.getSelectedIndex();
            if (selectedIndex < 0) {
                javax.swing.JOptionPane.showMessageDialog(SettingsPanel.this,
                        "Please select an item to edit.", "No Selection",
                        javax.swing.JOptionPane.WARNING_MESSAGE);
                return;
            }
            String oldValue = listModel.get(selectedIndex);
            String newValue = javax.swing.JOptionPane.showInputDialog(SettingsPanel.this,
                    "Edit " + category + " name:", oldValue);
            if (newValue == null || newValue.trim().isEmpty() || newValue.trim().equalsIgnoreCase(oldValue)) {
                return;
            }
            String trimmed = newValue.trim();
            for (int i = 0; i < listModel.size(); i++) {
                if (i != selectedIndex && listModel.get(i).equalsIgnoreCase(trimmed)) {
                    javax.swing.JOptionPane.showMessageDialog(SettingsPanel.this,
                            "\"" + trimmed + "\" already exists.", "Duplicate",
                            javax.swing.JOptionPane.WARNING_MESSAGE);
                    return;
                }
            }
            store.updateItem(category, oldValue, trimmed);
            refreshListModel(listModel, category);
        });

        deleteBtn.addActionListener(e -> {
            int selectedIndex = list.getSelectedIndex();
            if (selectedIndex < 0) {
                javax.swing.JOptionPane.showMessageDialog(SettingsPanel.this,
                        "Please select an item to delete.", "No Selection",
                        javax.swing.JOptionPane.WARNING_MESSAGE);
                return;
            }
            String value = listModel.get(selectedIndex);
            int confirm = javax.swing.JOptionPane.showConfirmDialog(SettingsPanel.this,
                    "Are you sure you want to delete \"" + value + "\"?",
                    "Confirm Delete", javax.swing.JOptionPane.YES_NO_OPTION);
            if (confirm == javax.swing.JOptionPane.YES_OPTION) {
                store.deleteItem(category, value);
                refreshListModel(listModel, category);
            }
        });

        cancelBtn.addActionListener(e -> list.clearSelection());

        buttonPanel.add(addBtn);
        buttonPanel.add(editBtn);
        buttonPanel.add(deleteBtn);
        buttonPanel.add(cancelBtn);

        panel.add(buttonPanel, java.awt.BorderLayout.SOUTH);
        return panel;
    }

    private void refreshListModel(javax.swing.DefaultListModel<String> model, String category) {
        model.clear();
        for (String item : store.getItems(category)) {
            model.addElement(item);
        }
    }

    private javax.swing.JButton makeRoundedButton(String text, java.awt.Color bgColor) {
        javax.swing.JButton btn = new javax.swing.JButton(text) {
            @Override
            protected void paintComponent(java.awt.Graphics g) {
                java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(bgColor);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                g2.dispose();
                super.paintComponent(g);
            }

            @Override
            protected void paintBorder(java.awt.Graphics g) {
                java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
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
        btn.setForeground(java.awt.Color.WHITE);
        btn.setContentAreaFilled(false);
        btn.setFocusPainted(false);
        btn.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 12));
        return btn;
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jLabelTitle = new javax.swing.JLabel();
        jTabbedPane = new javax.swing.JTabbedPane();

        jLabelTitle.setText("Master Data Settings");

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jTabbedPane)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(jLabelTitle)
                        .addGap(0, 0, Short.MAX_VALUE)))
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabelTitle)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jTabbedPane, javax.swing.GroupLayout.DEFAULT_SIZE, 400, Short.MAX_VALUE)
                .addContainerGap())
        );
    }// </editor-fold>//GEN-END:initComponents

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JLabel jLabelTitle;
    private javax.swing.JTabbedPane jTabbedPane;
    // End of variables declaration//GEN-END:variables
}

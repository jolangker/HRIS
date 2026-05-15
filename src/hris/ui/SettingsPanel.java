package hris.ui;

import hris.store.MasterDataStore;
import java.awt.CardLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.Box;
import javax.swing.JLabel;
import javax.swing.JPanel;

public class SettingsPanel extends javax.swing.JPanel {

    private final MasterDataStore store;
    private final List<SettingsNavItem> navItems;
    private final CardLayout cardLayout;

    public SettingsPanel() {
        this.store = MasterDataStore.getInstance();
        this.navItems = new ArrayList<>();
        initComponents();
        cardLayout = (CardLayout) rightPanel.getLayout();
        postInit();
    }

    private void postInit() {
        JLabel masterDataHeader = new JLabel("MASTER DATA");
        AppStyles.styleSectionHeader(masterDataHeader);
        masterDataHeader.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 12, 4, 8));
        navPanel.add(masterDataHeader);

        for (String category : store.getEditableCategoryNames()) {
            addNavItem(category, new MasterDataDetailPanel(category, store));
        }

        navPanel.add(Box.createVerticalStrut(20));

        JLabel systemHeader = new JLabel("SYSTEM CONFIG");
        AppStyles.styleSectionHeader(systemHeader);
        systemHeader.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 12, 4, 8));
        navPanel.add(systemHeader);

        addNavItem("Office Hours", new OfficeHoursPanel());

        if (!navItems.isEmpty()) {
            navItems.get(0).setSelected(true);
        }
    }

    private void addNavItem(String name, JPanel detailPanel) {
        SettingsNavItem navItem = new SettingsNavItem(name);
        navItems.add(navItem);
        navPanel.add(navItem);
        rightPanel.add(detailPanel, name);

        navItem.addActionListener(e -> {
            for (SettingsNavItem item : navItems) {
                item.setSelected(false);
            }
            navItem.setSelected(true);
            cardLayout.show(rightPanel, name);
        });
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jLabelTitle = new javax.swing.JLabel();
        javax.swing.JScrollPane navScrollPane = new javax.swing.JScrollPane();
        navPanel = new javax.swing.JPanel();
        rightPanel = new javax.swing.JPanel();

        jLabelTitle.setText("Settings");
        jLabelTitle.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 18));

        navPanel.setLayout(new javax.swing.BoxLayout(navPanel, javax.swing.BoxLayout.Y_AXIS));
        navScrollPane.setViewportView(navPanel);
        navScrollPane.setMinimumSize(new java.awt.Dimension(180, 0));
        navScrollPane.setPreferredSize(new java.awt.Dimension(200, 0));

        rightPanel.setLayout(new java.awt.CardLayout());

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabelTitle)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(navScrollPane, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(rightPanel, javax.swing.GroupLayout.DEFAULT_SIZE, 500, Short.MAX_VALUE)))
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabelTitle)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(navScrollPane, javax.swing.GroupLayout.DEFAULT_SIZE, 400, Short.MAX_VALUE)
                    .addComponent(rightPanel, javax.swing.GroupLayout.DEFAULT_SIZE, 400, Short.MAX_VALUE))
                .addContainerGap())
        );
    }// </editor-fold>//GEN-END:initComponents

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JLabel jLabelTitle;
    private javax.swing.JPanel navPanel;
    private javax.swing.JPanel rightPanel;
    // End of variables declaration//GEN-END:variables
}

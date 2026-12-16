package hris.ui;

import hris.store.MasterDataStore;
import hris.ui.components.CardPanel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/**
 * Swiss Daylight Settings workspace: left sub-navigation card + right detail card.
 */
public class SettingsPanel extends JPanel {

    private MasterDataStore store;
    private final List<SettingsNavItem> navItems = new ArrayList<>();
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel rightPanel = new JPanel(cardLayout);
    private final JPanel navList = new JPanel();

    public SettingsPanel() {
        try {
            this.store = MasterDataStore.getInstance();
        } catch (Exception ignored) {
            this.store = null;
        }
        buildUi();
    }

    private void buildUi() {
        setLayout(new BorderLayout(16, 0));
        setBackground(AppTheme.CANVAS);
        setBorder(new EmptyBorder(20, 24, 24, 24));

        // Left sub-nav card
        CardPanel navCard = new CardPanel(new BorderLayout());
        navCard.setPreferredSize(new Dimension(230, 0));

        navList.setLayout(new BoxLayout(navList, BoxLayout.Y_AXIS));
        navList.setBackground(AppTheme.SURFACE);
        navList.setBorder(new EmptyBorder(14, 10, 14, 10));

        addSectionHeader("MASTER DATA");
        if (store != null) {
            try {
                for (String category : store.getEditableCategoryNames()) {
                    addNavItem(category, new MasterDataDetailPanel(category, store));
                }
            } catch (Exception ignored) {}
        }

        navList.add(Box.createVerticalStrut(14));
        addSectionHeader("SYSTEM CONFIG");
        addNavItem("Office Hours", new OfficeHoursPanel());

        JScrollPane navScroll = new JScrollPane(navList);
        navScroll.setBorder(BorderFactory.createEmptyBorder());
        navScroll.getViewport().setBackground(AppTheme.SURFACE);
        navScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        navCard.add(navScroll, BorderLayout.CENTER);

        // Right detail card
        CardPanel rightCard = new CardPanel(new BorderLayout());
        rightPanel.setBackground(AppTheme.SURFACE);
        rightCard.add(rightPanel, BorderLayout.CENTER);

        add(navCard, BorderLayout.WEST);
        add(rightCard, BorderLayout.CENTER);

        if (!navItems.isEmpty()) {
            navItems.get(0).setSelected(true);
            cardLayout.show(rightPanel, navItems.get(0).getItemName());
        }
    }

    private void addSectionHeader(String text) {
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
        wrap.setBorder(new EmptyBorder(2, 10, 6, 8));
        JLabel lbl = new JLabel(text);
        lbl.setFont(AppTheme.FONT_CAPTION);
        lbl.setForeground(AppTheme.TEXT_MUTED);
        wrap.add(lbl, BorderLayout.WEST);
        navList.add(wrap);
    }

    private void addNavItem(String name, JPanel detailPanel) {
        SettingsNavItem item = new SettingsNavItem(name);
        navItems.add(item);
        navList.add(item);
        navList.add(Box.createVerticalStrut(2));
        rightPanel.add(detailPanel, name);

        item.addActionListener(e -> {
            for (SettingsNavItem n : navItems) n.setSelected(false);
            item.setSelected(true);
            cardLayout.show(rightPanel, name);
        });
    }
}

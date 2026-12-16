package hris.ui.components;

import hris.ui.AppTheme;
import hris.ui.RoundedPanel;
import java.awt.BorderLayout;
import java.awt.LayoutManager;
import javax.swing.BorderFactory;

/**
 * Standard Swiss Daylight card container (#FFFFFF, 12px radius, 1px #E2E8F0 border).
 */
public class CardPanel extends RoundedPanel {

    public CardPanel() {
        this(new BorderLayout());
    }

    public CardPanel(LayoutManager layout) {
        super(AppTheme.RADIUS_CARD);
        setLayout(layout);
        setBackground(AppTheme.SURFACE);
        setBorderColor(AppTheme.BORDER);
    }

    public CardPanel withPadding(int top, int left, int bottom, int right) {
        setBorder(BorderFactory.createEmptyBorder(top, left, bottom, right));
        return this;
    }

    public CardPanel withPadding(int all) {
        return withPadding(all, all, all, all);
    }
}

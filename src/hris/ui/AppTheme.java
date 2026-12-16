package hris.ui;

import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;
import com.formdev.flatlaf.fonts.inter.FlatInterFont;
import com.formdev.flatlaf.fonts.jetbrains_mono.FlatJetBrainsMonoFont;
import java.awt.Color;
import java.awt.Font;
import java.awt.Insets;
import java.awt.font.TextAttribute;
import java.util.HashMap;
import java.util.Map;
import javax.swing.UIManager;

/**
 * Swiss Daylight design tokens and FlatLaf initialization for DeskHR.
 * Cool-neutral palette with a single locked Cobalt Blue accent (#2563EB).
 */
public final class AppTheme {

    private static boolean installed = false;
    private static boolean fontsInstalled = false;

    // Typography (bundled Inter + JetBrains Mono via FlatLaf font packages)
    public static final String FONT_SANS          = FlatInterFont.FAMILY;
    public static final String FONT_SANS_SEMIBOLD = FlatInterFont.FAMILY_SEMIBOLD;
    public static final String FONT_MONO          = FlatJetBrainsMonoFont.FAMILY;

    static {
        installFonts();
    }

    // Surfaces & Neutrals (Cool Grey family only)
    public static final Color CANVAS          = new Color(0xF6F8FA);
    public static final Color SURFACE         = new Color(0xFFFFFF);
    public static final Color SURFACE_SUBTLE  = new Color(0xF8FAFC);
    public static final Color SURFACE_HOVER   = new Color(0xF1F5F9);
    public static final Color BORDER          = new Color(0xE2E8F0);
    public static final Color BORDER_STRONG   = new Color(0xCBD5E1);
    public static final Color ROW_DIVIDER     = new Color(0xF1F5F9);

    // Typography Colors
    public static final Color TEXT_PRIMARY    = new Color(0x0F172A);
    public static final Color TEXT_SECONDARY  = new Color(0x475569);
    public static final Color TEXT_MUTED      = new Color(0x94A3B8);

    // Locked Primary Accent (Cobalt Blue)
    public static final Color ACCENT          = new Color(0x2563EB);
    public static final Color ACCENT_HOVER    = new Color(0x1D4ED8);
    public static final Color ACCENT_PRESSED  = new Color(0x1E40AF);
    public static final Color ACCENT_SOFT     = new Color(0xEFF6FF);
    public static final Color ACCENT_SOFT_TXT = new Color(0x1D4ED8);

    // Semantic Status Colors (Reserved strictly for real states)
    public static final Color SUCCESS         = new Color(0x16A34A);
    public static final Color SUCCESS_SOFT    = new Color(0xDCFCE7);
    public static final Color SUCCESS_TEXT    = new Color(0x166534);

    public static final Color WARNING         = new Color(0xD97706);
    public static final Color WARNING_SOFT    = new Color(0xFEF3C7);
    public static final Color WARNING_TEXT    = new Color(0x92400E);

    public static final Color DANGER          = new Color(0xDC2626);
    public static final Color DANGER_HOVER    = new Color(0xB91C1C);
    public static final Color DANGER_SOFT     = new Color(0xFEE2E2);
    public static final Color DANGER_TEXT     = new Color(0x991B1B);

    public static final Color INFO_DOT        = new Color(0x64748B);
    public static final Color INFO_SOFT       = new Color(0xE0E7FF);
    public static final Color INFO_TEXT       = new Color(0x3730A3);

    public static final Color NEUTRAL_SOFT    = new Color(0xF1F5F9);
    public static final Color NEUTRAL_TEXT    = new Color(0x475569);

    // Shape Lock (stated radii)
    public static final int RADIUS_CARD       = 12;
    public static final int RADIUS_CONTROL    = 8;
    public static final int RADIUS_PILL       = 999;

    // Fonts (400 Regular -> 600 SemiBold -> 700 Bold hierarchy with AWT kerning enabled)
    public static final Font FONT_DISPLAY     = makeFont(FONT_SANS, Font.BOLD, 26f, -0.025f);
    public static final Font FONT_PAGE_TITLE  = makeFont(FONT_SANS_SEMIBOLD, Font.PLAIN, 19f, -0.02f);
    public static final Font FONT_SECTION     = makeFont(FONT_SANS_SEMIBOLD, Font.PLAIN, 15f, -0.01f);
    public static final Font FONT_SUBSECTION  = makeFont(FONT_SANS_SEMIBOLD, Font.PLAIN, 13.5f, -0.005f);
    public static final Font FONT_BODY        = makeFont(FONT_SANS, Font.PLAIN, 13f, 0f);
    public static final Font FONT_BODY_BOLD   = makeFont(FONT_SANS_SEMIBOLD, Font.PLAIN, 13f, 0f);
    public static final Font FONT_SMALL       = makeFont(FONT_SANS, Font.PLAIN, 12f, 0f);
    public static final Font FONT_SMALL_BOLD  = makeFont(FONT_SANS_SEMIBOLD, Font.PLAIN, 12f, 0f);
    public static final Font FONT_CAPTION     = makeFont(FONT_SANS_SEMIBOLD, Font.PLAIN, 11f, 0.02f);
    public static final Font FONT_MONO_CLOCK  = makeFont(FONT_MONO, Font.BOLD, 15f, -0.01f);
    public static final Font FONT_MONO_CELL   = makeFont(FONT_MONO, Font.PLAIN, 12f, 0f);
    public static final Font FONT_KPI_VALUE   = makeFont(FONT_SANS, Font.BOLD, 28f, -0.03f);

    private AppTheme() {}

    public static synchronized void installFonts() {
        if (fontsInstalled) {
            return;
        }
        try {
            FlatInterFont.install();
            FlatJetBrainsMonoFont.install();
            fontsInstalled = true;
        } catch (Exception ex) {
            System.err.println("Failed to install bundled fonts: " + ex.getMessage());
        }
    }

    private static Font makeFont(String family, int style, float size, float tracking) {
        Font base = new Font(family, style, Math.round(size));
        Map<TextAttribute, Object> attrs = new HashMap<>();
        attrs.put(TextAttribute.SIZE, size);
        attrs.put(TextAttribute.KERNING, TextAttribute.KERNING_ON);
        if (tracking != 0f) {
            attrs.put(TextAttribute.TRACKING, tracking);
        }
        return base.deriveFont(attrs);
    }

    public static Font sans(float size) {
        return makeFont(FONT_SANS, Font.PLAIN, size, 0f);
    }

    public static Font sansSemiBold(float size) {
        return makeFont(FONT_SANS_SEMIBOLD, Font.PLAIN, size, size >= 18f ? -0.02f : 0f);
    }

    public static Font sansBold(float size) {
        return makeFont(FONT_SANS, Font.BOLD, size, size >= 18f ? -0.025f : 0f);
    }

    public static Font mono(float size) {
        return makeFont(FONT_MONO, Font.PLAIN, size, 0f);
    }

    public static Font monoBold(float size) {
        return makeFont(FONT_MONO, Font.BOLD, size, -0.01f);
    }

    public static synchronized void install() {
        if (installed) {
            return;
        }
        try {
            installFonts();
            FlatLaf.setPreferredFontFamily(FlatInterFont.FAMILY);
            FlatLaf.setPreferredLightFontFamily(FlatInterFont.FAMILY_LIGHT);
            FlatLaf.setPreferredSemiboldFontFamily(FlatInterFont.FAMILY_SEMIBOLD);
            FlatLaf.setPreferredMonospacedFontFamily(FlatJetBrainsMonoFont.FAMILY);
            FlatLightLaf.setup();

            UIManager.put("defaultFont", FONT_BODY);

            // Geometry & focus ring
            UIManager.put("Component.arc", RADIUS_CONTROL);
            UIManager.put("Button.arc", RADIUS_CONTROL);
            UIManager.put("TextComponent.arc", RADIUS_CONTROL);
            UIManager.put("ComboBox.arc", RADIUS_CONTROL);
            UIManager.put("CheckBox.arc", 4);
            UIManager.put("ProgressBar.arc", RADIUS_PILL);
            UIManager.put("Component.focusWidth", 2);
            UIManager.put("Component.innerFocusWidth", 0);
            UIManager.put("Component.focusColor", new Color(0xBFDBFE));
            UIManager.put("Component.focusedBorderColor", ACCENT);
            UIManager.put("Component.borderColor", BORDER_STRONG);
            UIManager.put("Component.disabledBorderColor", BORDER);
            UIManager.put("Component.accentColor", ACCENT);

            // Surfaces
            UIManager.put("Panel.background", CANVAS);
            UIManager.put("OptionPane.background", SURFACE);
            UIManager.put("Dialog.background", SURFACE);
            UIManager.put("ScrollPane.background", SURFACE);
            UIManager.put("Viewport.background", SURFACE);
            UIManager.put("TextField.background", SURFACE);
            UIManager.put("PasswordField.background", SURFACE);
            UIManager.put("TextArea.background", SURFACE);
            UIManager.put("ComboBox.background", SURFACE);
            UIManager.put("ComboBox.selectionBackground", ACCENT_SOFT);
            UIManager.put("ComboBox.selectionForeground", TEXT_PRIMARY);

            // Padding & usability
            UIManager.put("TextComponent.padding", new Insets(6, 10, 6, 10));
            UIManager.put("ComboBox.padding", new Insets(5, 8, 5, 8));
            UIManager.put("Button.margin", new Insets(6, 14, 6, 14));
            UIManager.put("PasswordField.showRevealButton", true);

            // Tabs
            UIManager.put("TabbedPane.tabType", "underlined");
            UIManager.put("TabbedPane.selectedForeground", ACCENT);
            UIManager.put("TabbedPane.foreground", TEXT_SECONDARY);
            UIManager.put("TabbedPane.underlineColor", ACCENT);
            UIManager.put("TabbedPane.inactiveUnderlineColor", ACCENT);
            UIManager.put("TabbedPane.hoverColor", ACCENT_SOFT);
            UIManager.put("TabbedPane.tabHeight", 40);
            UIManager.put("TabbedPane.tabInsets", new Insets(0, 14, 0, 14));
            UIManager.put("TabbedPane.contentAreaColor", BORDER);
            UIManager.put("TabbedPane.showTabSeparators", false);
            UIManager.put("TabbedPane.background", SURFACE);

            // Scrollbars
            UIManager.put("ScrollBar.width", 8);
            UIManager.put("ScrollBar.thumbArc", RADIUS_PILL);
            UIManager.put("ScrollBar.thumbInsets", new Insets(2, 2, 2, 2));
            UIManager.put("ScrollBar.track", CANVAS);
            UIManager.put("ScrollBar.thumb", BORDER_STRONG);
            UIManager.put("ScrollBar.hoverThumbColor", TEXT_MUTED);
            UIManager.put("ScrollBar.pressedThumbColor", TEXT_SECONDARY);

            // Table defaults
            UIManager.put("Table.background", SURFACE);
            UIManager.put("Table.foreground", TEXT_PRIMARY);
            UIManager.put("Table.selectionBackground", ACCENT_SOFT);
            UIManager.put("Table.selectionForeground", TEXT_PRIMARY);
            UIManager.put("Table.selectionInactiveBackground", SURFACE_HOVER);
            UIManager.put("Table.selectionInactiveForeground", TEXT_PRIMARY);
            UIManager.put("Table.gridColor", ROW_DIVIDER);
            UIManager.put("Table.showHorizontalLines", true);
            UIManager.put("Table.showVerticalLines", false);
            UIManager.put("TableHeader.background", SURFACE_SUBTLE);
            UIManager.put("TableHeader.foreground", TEXT_SECONDARY);
            UIManager.put("TableHeader.separatorColor", SURFACE_SUBTLE);
            UIManager.put("TableHeader.bottomSeparatorColor", BORDER);
            UIManager.put("TableHeader.height", 38);

            // Window title bar
            UIManager.put("TitlePane.background", SURFACE);
            UIManager.put("TitlePane.foreground", TEXT_PRIMARY);
            UIManager.put("TitlePane.inactiveBackground", SURFACE_SUBTLE);
            UIManager.put("TitlePane.inactiveForeground", TEXT_SECONDARY);
            UIManager.put("TitlePane.borderColor", BORDER);

            installed = true;
        } catch (Exception ex) {
            System.err.println("Failed to install FlatLaf theme: " + ex.getMessage());
        }
    }

    public static String toHex(Color c) {
        return String.format("#%02x%02x%02x", c.getRed(), c.getGreen(), c.getBlue());
    }
}

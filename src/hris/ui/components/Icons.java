package hris.ui.components;

import com.formdev.flatlaf.extras.FlatSVGIcon;
import hris.ui.AppTheme;
import java.awt.Color;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.swing.Icon;

/**
 * Loads crisp vector SVG icons from /hris/resources/icons/ via FlatSVGIcon.
 */
public final class Icons {

    private static final String BASE_PATH = "hris/resources/icons/";
    private static final Map<String, Icon> CACHE = new ConcurrentHashMap<>();

    private Icons() {}

    public static Icon get(String name, int size) {
        return get(name, size, null);
    }

    public static Icon get(String name, int size, Color tint) {
        String key = name + ":" + size + ":" + (tint == null ? "orig" : Integer.toHexString(tint.getRGB()));
        return CACHE.computeIfAbsent(key, k -> {
            FlatSVGIcon icon = new FlatSVGIcon(BASE_PATH + name + ".svg", size, size);
            if (tint != null) {
                icon.setColorFilter(new FlatSVGIcon.ColorFilter(c -> tint));
            }
            return icon;
        });
    }

    public static Icon nav(String name, boolean active) {
        return get(name, 16, active ? AppTheme.ACCENT : AppTheme.TEXT_SECONDARY);
    }

    public static Icon brand(int size) {
        return get("brand-deskhr", size, null);
    }
}

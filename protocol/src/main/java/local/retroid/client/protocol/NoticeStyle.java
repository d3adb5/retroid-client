package local.retroid.client.protocol;

import java.util.Locale;

/**
 * One notice style for every app (docs/NOTICE_STYLE.md): Retroid Tools derives it from its look (the Quick Panel's
 * surface, text and accent) and publishes it as notice_style.cfg; apps that read it draw their own notices so (one-line
 * notices as pills). {@code enabled} false: every app draws as it always did. "key = value" lines; unknown keys are
 * ignored, missing ones keep their defaults, so readers of version 1 keep working with later additions.
 */
public final class NoticeStyle {
    public static final int VERSION = 1;
    public static final String FILE = "notice_style.cfg";
    /** For apps without shared-storage access (Athena): call(METHOD) on this authority, the SESSIONS permission. */
    public static final String AUTHORITY = "local.retroid.tools.notice";
    public static final String METHOD = "notice_style";
    /** The reply's keys: {@link #VERSION} and the file's text ({@link #format}). */
    public static final String KEY_VERSION = "version";
    public static final String KEY_STYLE = "style";
    /** The pills' opacity on the panel's background, at most (percent). */
    public static final int OPACITY = 92;

    public final boolean enabled;
    /** Opaque RGB colors (0xFFRRGGBB); the background's opacity apart. */
    public final int background;
    public final int backgroundOpacity;
    public final int text;
    public final int textSecondary;
    public final int accent;
    public final int cornerDp;
    /** One-line notices drawn as pills (fully rounded ends); longer ones use {@link #cornerDp}. */
    public final boolean pill;
    public final int textSp;
    public final int paddingHDp;
    public final int paddingVDp;
    public final int elevationDp;

    public NoticeStyle(boolean enabled, int background, int backgroundOpacity, int text, int textSecondary,
            int accent, int cornerDp, boolean pill, int textSp, int paddingHDp, int paddingVDp, int elevationDp) {
        this.enabled = enabled;
        this.background = opaque(background);
        this.backgroundOpacity = Math.max(0, Math.min(100, backgroundOpacity));
        this.text = opaque(text);
        this.textSecondary = opaque(textSecondary);
        this.accent = opaque(accent);
        this.cornerDp = cornerDp;
        this.pill = pill;
        this.textSp = textSp;
        this.paddingHDp = paddingHDp;
        this.paddingVDp = paddingVDp;
        this.elevationDp = elevationDp;
    }

    /** Defaults of a reader that finds no file or no key: the panel's dark theme. */
    public static NoticeStyle defaults() {
        return new NoticeStyle(false, 0xFF2B2930, OPACITY, 0xFFE6E1E5, 0xFFCAC4D0, 0xFFD0BCFF, 16, true, 15, 16, 8,
                6);
    }

    /**
     * Within what a reader should draw whatever the file says: opacity at most {@link #OPACITY}, text 14 to 15 sp,
     * corner 0 to 64, padding 0 to 48 and 0 to 32, elevation 0 to 24 dp.
     */
    public NoticeStyle bounded() {
        return new NoticeStyle(enabled, background, Math.min(OPACITY, backgroundOpacity), text, textSecondary, accent,
                within(cornerDp, 0, 64), pill, within(textSp, 14, 15), within(paddingHDp, 0, 48),
                within(paddingVDp, 0, 32), within(elevationDp, 0, 24));
    }

    /** The background with its opacity, as an ARGB color. */
    public int backgroundArgb() {
        return (Math.round(backgroundOpacity * 255 / 100f) << 24) | (background & 0xFFFFFF);
    }

    /** The file: a comment, then one key per line. */
    public String format() {
        return "# Retroid Tools notice style; format: NOTICE_STYLE.md in Retroid Tools' repository\n"
                + "version = " + VERSION + "\n"
                + "enabled = " + enabled + "\n"
                + "background = " + hex(background) + "\n"
                + "background_opacity = " + backgroundOpacity + "\n"
                + "text = " + hex(text) + "\n"
                + "text_secondary = " + hex(textSecondary) + "\n"
                + "accent = " + hex(accent) + "\n"
                + "corner_dp = " + cornerDp + "\n"
                + "pill = " + pill + "\n"
                + "text_sp = " + textSp + "\n"
                + "padding_h_dp = " + paddingHDp + "\n"
                + "padding_v_dp = " + paddingVDp + "\n"
                + "elevation_dp = " + elevationDp + "\n";
    }

    /**
     * Reads a file as a reader should: values may be quoted (RetroArch's config style); bad values keep the default;
     * a later major format (version above {@link #VERSION}) is still read for the keys it shares.
     */
    public static NoticeStyle parse(String text) {
        NoticeStyle d = defaults();
        boolean enabled = d.enabled;
        int background = d.background;
        int opacity = d.backgroundOpacity;
        int fg = d.text;
        int secondary = d.textSecondary;
        int accent = d.accent;
        int corner = d.cornerDp;
        boolean pill = d.pill;
        int size = d.textSp;
        int padH = d.paddingHDp;
        int padV = d.paddingVDp;
        int elevation = d.elevationDp;
        for (String raw : text.split("\n")) {
            String line = raw.trim();
            int eq = line.indexOf('=');
            if (line.isEmpty() || line.startsWith("#") || eq <= 0) {
                continue;
            }
            String key = line.substring(0, eq).trim().toLowerCase(Locale.ROOT);
            String value = line.substring(eq + 1).trim();
            if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
                value = value.substring(1, value.length() - 1).trim();
            }
            try {
                switch (key) {
                    case "enabled": enabled = bool(value, enabled); break;
                    case "background": background = parseColor(value); break;
                    case "background_opacity": opacity = Integer.parseInt(value); break;
                    case "text": fg = parseColor(value); break;
                    case "text_secondary": secondary = parseColor(value); break;
                    case "accent": accent = parseColor(value); break;
                    case "corner_dp": corner = Integer.parseInt(value); break;
                    case "pill": pill = bool(value, pill); break;
                    case "text_sp": size = Integer.parseInt(value); break;
                    case "padding_h_dp": padH = Integer.parseInt(value); break;
                    case "padding_v_dp": padV = Integer.parseInt(value); break;
                    case "elevation_dp": elevation = Integer.parseInt(value); break;
                    default: break; // version, and keys of later versions
                }
            } catch (NumberFormatException e) {
                // keeps the default
            }
        }
        return new NoticeStyle(enabled, background, opacity, fg, secondary, accent, corner, pill, size, padH, padV,
                elevation);
    }

    private static boolean bool(String value, boolean fallback) {
        String v = value.toLowerCase(Locale.ROOT);
        return v.equals("true") || v.equals("1") || v.equals("on") || !(v.equals("false") || v.equals("0")
                || v.equals("off")) && fallback;
    }

    static int parseColor(String value) {
        String v = value.startsWith("#") ? value.substring(1) : value;
        if (!v.matches("[0-9A-Fa-f]{6}")) { // parseInt would take a sign
            throw new NumberFormatException(value);
        }
        return 0xFF000000 | Integer.parseInt(v, 16);
    }

    private static int within(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    static String hex(int color) {
        return String.format(Locale.ROOT, "#%06X", color & 0xFFFFFF);
    }

    private static int opaque(int color) {
        return 0xFF000000 | color;
    }
}

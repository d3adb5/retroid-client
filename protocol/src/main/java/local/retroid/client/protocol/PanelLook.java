package local.retroid.client.protocol;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The Quick Panel's look for apps whose own menus follow it (docs/PANEL_LOOK.md): colors, corners, opacity and motion,
 * resolved by Retroid Tools (unset keys and the light or dark theme included). It travels as "key = value" lines.
 * Every value may be missing: the getters take the app's own as the fallback. What is read is always within the key's
 * range; unknown keys and bad values are skipped.
 */
public final class PanelLook {
    public static final int VERSION = 1;
    /** call(METHOD) on this authority (the notice style's provider), the SESSIONS permission. */
    public static final String AUTHORITY = NoticeStyle.AUTHORITY;
    public static final String METHOD = "look";
    /** The reply's keys: {@link #VERSION} and the lines ({@link #format}). */
    public static final String KEY_VERSION = "version";
    public static final String KEY_LOOK = "look";

    public static final String GENTLE = "gentle";
    public static final String SHARP = "sharp";
    public static final String EMPHASIZED = "emphasized";

    public enum Kind { COLOR, NUMBER, SWITCH, CHOICE }

    /** The values, in the order they are written. */
    public enum Key {
        BACKGROUND("background"),
        TEXT("text"),
        TEXT_SECONDARY("text_secondary"),
        ACCENT("accent"),
        DANGER("danger"),
        FOCUS_RING("focus_ring"),
        OPACITY("opacity", 0, 100),
        DIM("dim", 0, 100),
        MENU_CORNER("menu_corner_dp", 0, 64),
        CORNER("corner_dp", 0, 64),
        FIELD_CORNER("field_corner_dp", 0, 32),
        BUTTON_CORNER("button_corner_dp", 0, 64),
        FOCUS_OPACITY("focus_opacity", 0, 100),
        FOCUS_CORNER("focus_corner_dp", 0, 48),
        TITLE_SIZE("title_sp", 12, 22),
        ENTER_MS("enter_ms", 0, 2000),
        EXIT_MS("exit_ms", 0, 2000),
        EASING("easing", GENTLE, SHARP),
        MOTION("motion", Kind.SWITCH, 0, 1, Collections.<String>emptyList()),
        PAGE_ENTER_MS("page_enter_ms", 0, 2000),
        PAGE_EXIT_MS("page_exit_ms", 0, 2000),
        PAGE_SHIFT("page_shift_dp", 0, 400),
        PAGE_EASING("page_easing", EMPHASIZED, GENTLE, SHARP);

        public final String id;
        public final Kind kind;
        public final int min;
        public final int max;
        /** A CHOICE's values. */
        public final List<String> options;

        Key(String id) {
            this(id, Kind.COLOR, 0, 0, Collections.<String>emptyList());
        }

        Key(String id, int min, int max) {
            this(id, Kind.NUMBER, min, max, Collections.<String>emptyList());
        }

        Key(String id, String... options) {
            this(id, Kind.CHOICE, 0, options.length - 1, Collections.unmodifiableList(Arrays.asList(options)));
        }

        Key(String id, Kind kind, int min, int max, List<String> options) {
            this.id = id;
            this.kind = kind;
            this.min = min;
            this.max = max;
            this.options = options;
        }

        private static Key of(String id) {
            for (Key key : values()) {
                if (key.id.equals(id)) {
                    return key;
                }
            }
            return null;
        }
    }

    // Colors as 0xFFRRGGBB, a switch as 0 or 1, a choice as its option's index.
    private final Map<Key, Integer> values;

    private PanelLook(Map<Key, Integer> values) {
        this.values = values;
    }

    public boolean has(Key key) {
        return values.containsKey(key);
    }

    /** Nothing readable in it: as good as no answer. */
    public boolean isEmpty() {
        return values.isEmpty();
    }

    /** An opaque color (0xFFRRGGBB), or {@code own} if missing. */
    public int color(Key key, int own) {
        return value(key, Kind.COLOR, own);
    }

    /** A number in its key's unit, or {@code own} if missing. */
    public int number(Key key, int own) {
        return value(key, Kind.NUMBER, own);
    }

    public boolean on(Key key, boolean own) {
        return value(key, Kind.SWITCH, own ? 1 : 0) == 1;
    }

    /** One of the key's options, or {@code own} if missing. */
    public String choice(Key key, String own) {
        int index = value(key, Kind.CHOICE, -1);
        return index < 0 ? own : key.options.get(index);
    }

    private int value(Key key, Kind kind, int own) {
        check(key, kind);
        Integer value = values.get(key);
        return value == null ? own : value;
    }

    /** The reply's text: the version, then one line per value. */
    public String format() {
        StringBuilder out = new StringBuilder(KEY_VERSION).append(" = ").append(VERSION).append('\n');
        for (Map.Entry<Key, Integer> e : values.entrySet()) {
            out.append(e.getKey().id).append(" = ").append(written(e.getKey(), e.getValue())).append('\n');
        }
        return out.toString();
    }

    private static String written(Key key, int value) {
        switch (key.kind) {
            case COLOR: return NoticeStyle.hex(value);
            case SWITCH: return value == 1 ? "true" : "false";
            case CHOICE: return key.options.get(value);
            default: return String.valueOf(value);
        }
    }

    /** Reads a reply of any version for the keys this one knows; the last of a repeated key counts. */
    public static PanelLook parse(String text) {
        Builder look = new Builder();
        for (String line : text.split("\n")) {
            int eq = line.indexOf('=');
            Key key = eq < 0 ? null : Key.of(line.substring(0, eq).trim().toLowerCase(Locale.ROOT));
            if (key != null) {
                look.read(key, line.substring(eq + 1).trim());
            }
        }
        return look.build();
    }

    private static void check(Key key, Kind kind) {
        if (key.kind != kind) {
            throw new IllegalArgumentException(key.id + " is a " + key.kind);
        }
    }

    /** What the panel's app fills in. Numbers are brought within their range, a color's alpha is dropped. */
    public static final class Builder {
        private final Map<Key, Integer> values = new EnumMap<>(Key.class);

        public Builder color(Key key, int color) {
            check(key, Kind.COLOR);
            values.put(key, 0xFF000000 | color);
            return this;
        }

        public Builder number(Key key, int value) {
            check(key, Kind.NUMBER);
            values.put(key, Math.max(key.min, Math.min(key.max, value)));
            return this;
        }

        public Builder on(Key key, boolean on) {
            check(key, Kind.SWITCH);
            values.put(key, on ? 1 : 0);
            return this;
        }

        public Builder choice(Key key, String option) {
            check(key, Kind.CHOICE);
            int index = key.options.indexOf(option);
            if (index < 0) {
                throw new IllegalArgumentException(key.id + " = " + option);
            }
            values.put(key, index);
            return this;
        }

        public PanelLook build() {
            return new PanelLook(new EnumMap<>(values));
        }

        private void read(Key key, String value) {
            String word = value.toLowerCase(Locale.ROOT);
            switch (key.kind) {
                case COLOR:
                case NUMBER:
                    try {
                        if (key.kind == Kind.COLOR) {
                            color(key, NoticeStyle.parseColor(value));
                        } else {
                            number(key, Integer.parseInt(value));
                        }
                    } catch (NumberFormatException e) {
                        // skipped
                    }
                    break;
                case SWITCH:
                    if (word.equals("true") || word.equals("false")) {
                        on(key, word.equals("true"));
                    }
                    break;
                default:
                    if (key.options.contains(word)) {
                        choice(key, word);
                    }
            }
        }
    }
}

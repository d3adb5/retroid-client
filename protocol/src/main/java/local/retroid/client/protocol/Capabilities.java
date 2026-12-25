package local.retroid.client.protocol;

import java.util.Collections;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * What an app declares it speaks to its peers (docs/CAPABILITIES.md): application meta-data {@link #META_DATA} whose
 * value is "name:N name:N ...". A bare name is level 1, unknown or malformed tokens are ignored. Never treat a missing
 * declaration as "can't": peers without the meta-data keep each link's older detection.
 */
public final class Capabilities {
    public static final String META_DATA = "local.retroid.capabilities";

    // Tokens of the family (CAPABILITIES.md lists who declares each and what a level adds).
    /** The session record protocol (SESSIONS.md): the app announces; on Retroid Tools only, it hosts. */
    public static final String SESSIONS = "sessions";
    /**
     * RetroArch fork: NETPLAY_* launch extras (1), plus NETPLAY_MITM_SESSION (2), plus NETPLAY_OWN_PASSWORD (3), plus
     * NETPLAY_PASSWORD and NETPLAY_PASSWORD_ASK (4).
     */
    public static final String NETPLAY = "netplay";
    /** RetroArch fork: reports unlocks to Cocoon Imago; Cocoon Imago: takes them. */
    public static final String ACHIEVEMENTS = "achievements";
    /** Cocoon Imago sends RETROARCH_LAUNCH; Retroid Tools receives it. */
    public static final String RETROARCH_LAUNCH = "retroarch-launch";
    /** Cocoon Imago's LAUNCH_GAME activity. */
    public static final String LAUNCH_GAME = "launch-game";
    /** A player (Athena) ends its running game itself when another of its games is started. */
    public static final String SWITCH_GAME = "switch-game";
    /** Takes {@link SessionProtocol#ACTION_CHANGED}: which stream runs. */
    public static final String SESSION_LISTENER = "session-listener";
    /** Cocoon Imago tells Retroid Tools the name, platform and art of the game it started. */
    public static final String RUNNING_GAME = "running-game";
    /** Cocoon Imago's LIBRARY_CHANGED receiver. */
    public static final String LIBRARY_CHANGED = "library-changed";
    /** Retroid Tools publishes the notice style (NOTICE_STYLE.md). */
    public static final String NOTICE_STYLE = "notice-style";
    /** Retroid Tools answers the panel's look ({@link PanelLook}, PANEL_LOOK.md). */
    public static final String PANEL_LOOK = "panel-look";
    // The level of the five below is the protocol's VERSION.
    /** Shows other apps' Quick Panel tabs ({@link TabProtocol}). */
    public static final String PANEL_HOST = "panel-host";
    /** Offers a Quick Panel tab. */
    public static final String PANEL_TAB = "panel-tab";
    /** Lists and runs other apps' shortcut actions ({@link ActionProtocol}). */
    public static final String ACTIONS_HOST = "actions-host";
    /** Offers shortcut actions. */
    public static final String SHORTCUT_ACTIONS = "shortcut-actions";
    /** Draws its notices in the published style ({@link NoticeStyle}). */
    public static final String NOTICE_STYLE_READER = "notice-style-reader";

    private static final Capabilities NONE = new Capabilities(Collections.<String, Integer>emptyMap());

    private final Map<String, Integer> levels;

    private Capabilities(Map<String, Integer> levels) {
        this.levels = levels;
    }

    /** Nothing declared (no meta-data, or an app that isn't installed). */
    public static Capabilities none() {
        return NONE;
    }

    /** The meta-data's value; null or blank = {@link #none()}. A name given twice keeps its highest level. */
    public static Capabilities parse(String value) {
        if (value == null || value.trim().isEmpty()) {
            return NONE;
        }
        Map<String, Integer> levels = new TreeMap<>();
        for (String token : value.trim().split("\\s+")) {
            int colon = token.indexOf(':');
            String name = (colon < 0 ? token : token.substring(0, colon)).toLowerCase(Locale.ROOT);
            int level = colon < 0 ? 1 : number(token.substring(colon + 1));
            if (!name.matches("[a-z0-9-]+") || level < 1) {
                continue;
            }
            Integer old = levels.get(name);
            levels.put(name, old == null ? level : Math.max(old, level));
        }
        return levels.isEmpty() ? NONE : new Capabilities(Collections.unmodifiableMap(levels));
    }

    /** The declared level of {@code name}, 0 when not declared. */
    public int level(String name) {
        Integer level = levels.get(name);
        return level == null ? 0 : level;
    }

    /** Whether {@code name} is declared at {@code min} or higher. */
    public boolean has(String name, int min) {
        return level(name) >= min;
    }

    public boolean isEmpty() {
        return levels.isEmpty();
    }

    /** The normal form: tokens sorted, each "name:N". */
    @Override
    public String toString() {
        StringBuilder out = new StringBuilder();
        for (Map.Entry<String, Integer> e : levels.entrySet()) {
            out.append(out.length() == 0 ? "" : " ").append(e.getKey()).append(':').append(e.getValue());
        }
        return out.toString();
    }

    private static int number(String s) {
        if (s.isEmpty() || s.length() > 9) {
            return -1;
        }
        for (int i = 0; i < s.length(); i++) {
            if (s.charAt(i) < '0' || s.charAt(i) > '9') {
                return -1;
            }
        }
        return Integer.parseInt(s);
    }
}

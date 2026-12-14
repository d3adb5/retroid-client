package local.retroid.client.protocol.sessions;

import static local.retroid.client.protocol.SessionProtocol.*;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A session's whole state (docs/SESSIONS.md): kind, state and attributes, as the Map a SessionAnnouncer sends; and
 * the extras of the provider calls around it.
 */
public final class SessionState {
    private final Map<String, Object> map = new LinkedHashMap<>();

    public SessionState(String kind, String state) {
        map.put(KEY_KIND, kind);
        map.put(KEY_STATE, state);
    }

    /** At most {@link local.retroid.client.protocol.SessionProtocol#MAX_TITLE} characters (Retroid Tools cuts). */
    public SessionState title(String title) {
        return put(KEY_TITLE, title);
    }

    public SessionState background(boolean background) {
        return put(KEY_BACKGROUND, background);
    }

    public SessionState audio(boolean audio) {
        return put(KEY_AUDIO, audio);
    }

    /** "on", "muted" or "off". */
    public SessionState mic(String mic) {
        return put(KEY_MIC, mic);
    }

    public SessionState fps(float fps) {
        return put(KEY_FPS, fps);
    }

    /** A kind's own key: a String, Boolean, Integer, Long or Float; null removes it. */
    public SessionState put(String key, Object value) {
        if (value == null) {
            map.remove(key);
        } else if (value instanceof String || value instanceof Boolean || value instanceof Integer
                || value instanceof Long || value instanceof Float) {
            map.put(key, value);
        } else {
            throw new IllegalArgumentException(key + ": " + value.getClass().getName());
        }
        return this;
    }

    public Map<String, Object> toMap() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(map));
    }

    /** A {@code set} call's extras but its token: version, seq and the state. */
    public static Map<String, Object> setExtras(Map<String, ?> state, long seq) {
        Map<String, Object> extras = new LinkedHashMap<String, Object>(state);
        extras.put(KEY_VERSION, VERSION);
        extras.put(KEY_SEQ, seq);
        return extras;
    }

    /** A {@code close} call's extras but its token. */
    public static Map<String, Object> closeExtras(long seq) {
        return setExtras(Collections.<String, Object>emptyMap(), seq);
    }
}

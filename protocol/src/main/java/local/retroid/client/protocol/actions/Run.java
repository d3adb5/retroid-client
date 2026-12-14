package local.retroid.client.protocol.actions;

import static local.retroid.client.protocol.ActionProtocol.*;

import java.util.List;
import java.util.Map;

/** A RUN: a shortcut was pressed, or the panel set a value. */
public final class Run {
    /** Retroid Tools' protocol version (1 if it didn't say). */
    public final int version;
    public final String id;
    /** The package in front, or null if unknown. */
    public final String app;
    /** Whether a DONE message will show as a toast. */
    public final boolean toast;
    /** A toggle's wanted state; null: flip it. */
    public final Boolean on;
    /** A choice's (String) or a range's (Integer) wanted value; null if none was sent. */
    public final Object value;
    /** Whether RUN carried a value at all (a choice without one steps to the next option). */
    public final boolean hasValue;

    public Run(int version, String id, String app, boolean toast, Boolean on, Object value, boolean hasValue) {
        this.version = version;
        this.id = id;
        this.app = app;
        this.toast = toast;
        this.on = on;
        this.value = value;
        this.hasValue = hasValue;
    }

    /** From a RUN's data (a Bundle's keys and values). */
    public static Run from(Map<String, ?> data) {
        Object version = data.get(KEY_VERSION);
        Object id = data.get(KEY_ID);
        Object app = data.get(KEY_APP);
        Object on = data.get(KEY_ON);
        return new Run(version instanceof Integer ? (Integer) version : 1, id instanceof String ? (String) id : null,
                app instanceof String ? (String) app : null, Boolean.TRUE.equals(data.get(KEY_TOAST)),
                on instanceof Boolean ? (Boolean) on : null, data.get(KEY_VALUE), data.containsKey(KEY_VALUE));
    }

    /** A toggle's new state: the wanted one, else the other one than {@code now}. */
    public boolean toggled(boolean now) {
        return on != null ? on : !now;
    }

    /** A choice's new value: the wanted one if it is one of {@code values} (else null); none sent, the next. */
    public String pick(List<String> values, String now) {
        if (values.isEmpty()) {
            return null;
        }
        if (hasValue) {
            return value instanceof String && values.contains(value) ? (String) value : null;
        }
        return values.get((values.indexOf(now) + 1) % values.size());
    }

    /** A range's wanted value within {@code min}..{@code max}; null if none or not an int. */
    public Integer clamped(int min, int max) {
        return value instanceof Integer ? Math.max(min, Math.min(max, (Integer) value)) : null;
    }
}

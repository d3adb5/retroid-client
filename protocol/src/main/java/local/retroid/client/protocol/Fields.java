package local.retroid.client.protocol;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The builders' storage: keys in the order they were first set, each written exactly as given (a key never set is
 * not written). Values: String, Integer, Long, Boolean, String[], string lists, records and lists of records.
 */
public final class Fields implements Writable {
    private final Map<String, Object> values = new LinkedHashMap<>();

    // A string list, apart from a list of records (both may be empty).
    private static final class Strings {
        final List<String> list;

        Strings(List<String> list) {
            this.list = Collections.unmodifiableList(new ArrayList<>(list));
        }
    }

    private static final class Records {
        final List<Writable> list;

        Records(List<? extends Writable> list) {
            this.list = Collections.unmodifiableList(new ArrayList<Writable>(list));
        }
    }

    public Fields put(String key, String value) {
        return set(key, value);
    }

    public Fields put(String key, int value) {
        return set(key, value);
    }

    public Fields put(String key, long value) {
        return set(key, value);
    }

    public Fields put(String key, boolean value) {
        return set(key, value);
    }

    public Fields putArray(String key, String[] value) {
        return set(key, value == null ? null : value.clone());
    }

    public Fields putList(String key, List<String> value) {
        return set(key, value == null ? null : new Strings(value));
    }

    public Fields putChild(String key, Writable child) {
        return set(key, child);
    }

    public Fields putChildren(String key, List<? extends Writable> children) {
        return set(key, children == null ? null : new Records(children));
    }

    /** Removes the key; a null value does too. */
    public Fields remove(String key) {
        values.remove(key);
        return this;
    }

    public boolean has(String key) {
        return values.containsKey(key);
    }

    /** A String, Integer, Long or Boolean value; null for others and absent keys. */
    public Object get(String key) {
        Object value = values.get(key);
        return value instanceof String || value instanceof Number || value instanceof Boolean ? value : null;
    }

    private Fields set(String key, Object value) {
        if (value == null) {
            values.remove(key);
        } else {
            values.put(key, value);
        }
        return this;
    }

    @Override
    public void writeTo(Sink sink) {
        for (Map.Entry<String, Object> e : values.entrySet()) {
            String key = e.getKey();
            Object value = e.getValue();
            if (value instanceof String) {
                sink.putString(key, (String) value);
            } else if (value instanceof Integer) {
                sink.putInt(key, (Integer) value);
            } else if (value instanceof Long) {
                sink.putLong(key, (Long) value);
            } else if (value instanceof Boolean) {
                sink.putBoolean(key, (Boolean) value);
            } else if (value instanceof String[]) {
                sink.putStringArray(key, ((String[]) value).clone());
            } else if (value instanceof Strings) {
                sink.putStringList(key, new ArrayList<>(((Strings) value).list));
            } else if (value instanceof Records) {
                List<Sink> children = new ArrayList<>();
                for (Writable record : ((Records) value).list) {
                    Sink child = sink.newChild();
                    record.writeTo(child);
                    children.add(child);
                }
                sink.putChildren(key, children);
            } else {
                Sink child = sink.newChild();
                ((Writable) value).writeTo(child);
                sink.putChild(key, child);
            }
        }
    }
}

package local.retroid.client.protocol;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/**
 * A {@link Sink} into a Map, shaped as Retroid Tools sees a Bundle: a nested record as a Map, a list of records as a
 * List of Maps, string arrays as String[], string lists as Lists. For tests, and to compare two contents.
 */
public final class MapSink implements Sink {
    private final Map<String, Object> map = new LinkedHashMap<>();

    /** What {@code record} writes, as a Map. */
    public static Map<String, Object> of(Writable record) {
        MapSink sink = new MapSink();
        record.writeTo(sink);
        return sink.map();
    }

    /** The map written so far (live). */
    public Map<String, Object> map() {
        return map;
    }

    @Override
    public void putString(String key, String value) {
        map.put(key, value);
    }

    @Override
    public void putInt(String key, int value) {
        map.put(key, value);
    }

    @Override
    public void putLong(String key, long value) {
        map.put(key, value);
    }

    @Override
    public void putBoolean(String key, boolean value) {
        map.put(key, value);
    }

    @Override
    public void putStringArray(String key, String[] value) {
        map.put(key, value);
    }

    @Override
    public void putStringList(String key, List<String> value) {
        map.put(key, new ArrayList<>(value));
    }

    @Override
    public Sink newChild() {
        return new MapSink();
    }

    @Override
    public void putChild(String key, Sink child) {
        map.put(key, ((MapSink) child).map);
    }

    @Override
    public void putChildren(String key, List<Sink> children) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (Sink child : children) {
            list.add(((MapSink) child).map);
        }
        map.put(key, list);
    }

    /** Deep equality of written values, string arrays by content (Map.equals compares arrays by identity). */
    public static boolean same(Object a, Object b) {
        if (a instanceof Object[] && b instanceof Object[]) {
            return Arrays.equals((Object[]) a, (Object[]) b);
        }
        if (a instanceof Map && b instanceof Map) {
            Map<?, ?> x = (Map<?, ?>) a;
            Map<?, ?> y = (Map<?, ?>) b;
            if (!x.keySet().equals(y.keySet())) {
                return false;
            }
            for (Map.Entry<?, ?> e : x.entrySet()) {
                if (!same(e.getValue(), y.get(e.getKey()))) {
                    return false;
                }
            }
            return true;
        }
        if (a instanceof List && b instanceof List) {
            List<?> x = (List<?>) a;
            List<?> y = (List<?>) b;
            if (x.size() != y.size()) {
                return false;
            }
            for (int i = 0; i < x.size(); i++) {
                if (!same(x.get(i), y.get(i))) {
                    return false;
                }
            }
            return true;
        }
        return a == null ? b == null : a.equals(b);
    }

    /** One line, keys sorted, arrays marked {@code array[...]}: for golden tests and logs. */
    public static String render(Object value) {
        StringBuilder out = new StringBuilder();
        render(value, out);
        return out.toString();
    }

    private static void render(Object value, StringBuilder out) {
        if (value instanceof Map) {
            Map<?, ?> map = (Map<?, ?>) value;
            out.append('{');
            String sep = "";
            for (Object key : new TreeSet<Object>(map.keySet())) {
                out.append(sep).append(key).append(": ");
                render(map.get(key), out);
                sep = ", ";
            }
            out.append('}');
        } else if (value instanceof Object[]) {
            out.append("array");
            render(Arrays.asList((Object[]) value), out);
        } else if (value instanceof List) {
            out.append('[');
            String sep = "";
            for (Object element : (List<?>) value) {
                out.append(sep);
                render(element, out);
                sep = ", ";
            }
            out.append(']');
        } else if (value instanceof String) {
            out.append('"').append(((String) value).replace("\\", "\\\\").replace("\"", "\\\"")).append('"');
        } else if (value instanceof Long) {
            out.append(value).append('L');
        } else {
            out.append(value);
        }
    }
}

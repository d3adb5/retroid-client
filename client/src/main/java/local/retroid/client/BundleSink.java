package local.retroid.client;

import android.os.Bundle;
import android.os.Parcelable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import local.retroid.client.protocol.Sink;
import local.retroid.client.protocol.Writable;

/** A {@link Sink} into a Bundle: what goes over Binder. */
public final class BundleSink implements Sink {
    private final Bundle bundle;

    public BundleSink(Bundle bundle) {
        this.bundle = bundle;
    }

    /** What {@code record} writes, as a new Bundle. */
    public static Bundle bundle(Writable record) {
        BundleSink sink = new BundleSink(new Bundle());
        record.writeTo(sink);
        return sink.bundle;
    }

    /** A Bundle's top-level keys and values, as the protocol's parsers take them (get() is the generic read). */
    @SuppressWarnings("deprecation")
    public static Map<String, Object> map(Bundle bundle) {
        Map<String, Object> map = new HashMap<>();
        if (bundle != null) {
            for (String key : bundle.keySet()) {
                map.put(key, bundle.get(key));
            }
        }
        return map;
    }

    public Bundle bundle() {
        return bundle;
    }

    @Override
    public void putString(String key, String value) {
        bundle.putString(key, value);
    }

    @Override
    public void putInt(String key, int value) {
        bundle.putInt(key, value);
    }

    @Override
    public void putLong(String key, long value) {
        bundle.putLong(key, value);
    }

    @Override
    public void putBoolean(String key, boolean value) {
        bundle.putBoolean(key, value);
    }

    @Override
    public void putStringArray(String key, String[] value) {
        bundle.putStringArray(key, value);
    }

    @Override
    public void putStringList(String key, List<String> value) {
        bundle.putStringArrayList(key, new ArrayList<>(value));
    }

    @Override
    public Sink newChild() {
        return new BundleSink(new Bundle());
    }

    @Override
    public void putChild(String key, Sink child) {
        bundle.putBundle(key, ((BundleSink) child).bundle);
    }

    @Override
    public void putChildren(String key, List<Sink> children) {
        ArrayList<Parcelable> list = new ArrayList<>(children.size());
        for (Sink child : children) {
            list.add(((BundleSink) child).bundle);
        }
        bundle.putParcelableArrayList(key, list);
    }
}

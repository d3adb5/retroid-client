package local.retroid.client.protocol;

import java.util.List;

/**
 * Where the builders write a message's data: a Bundle on a device (the client's BundleSink), a Map in tests and in
 * Retroid Tools' own checks ({@link MapSink}). String arrays and string lists stay apart, as the panel tells them
 * apart.
 */
public interface Sink {
    void putString(String key, String value);

    void putInt(String key, int value);

    void putLong(String key, long value);

    void putBoolean(String key, boolean value);

    void putStringArray(String key, String[] value);

    /** An ArrayList of strings (Bundle.putStringArrayList). */
    void putStringList(String key, List<String> value);

    /** A new, empty record of this sink's kind, to fill and then put with {@link #putChild} or {@link #putChildren}. */
    Sink newChild();

    /** A nested record (a Bundle in the Bundle); {@code child} comes from {@link #newChild}. */
    void putChild(String key, Sink child);

    /** A list of nested records (an ArrayList of Bundles); each from {@link #newChild}. */
    void putChildren(String key, List<Sink> children);
}

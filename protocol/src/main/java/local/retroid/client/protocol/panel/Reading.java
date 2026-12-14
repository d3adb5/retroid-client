package local.retroid.client.protocol.panel;

import static local.retroid.client.protocol.TabProtocol.*;

import local.retroid.client.protocol.Sink;
import local.retroid.client.protocol.Writable;

/** A label and value pair of an {@link Item#readings} card (version 7). */
public final class Reading implements Writable {
    private final String label;
    private final String value;

    private Reading(String label, String value) {
        this.label = label;
        this.value = value;
    }

    public static Reading of(String label, String value) {
        return new Reading(label, value);
    }

    @Override
    public void writeTo(Sink sink) {
        sink.putString(KEY_LABEL, label);
        sink.putString(KEY_VALUE, value);
    }
}

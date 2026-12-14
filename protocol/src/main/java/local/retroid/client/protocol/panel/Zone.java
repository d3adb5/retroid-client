package local.retroid.client.protocol.panel;

import static local.retroid.client.protocol.TabProtocol.*;

import local.retroid.client.protocol.Sink;
import local.retroid.client.protocol.Writable;

/** A zone of the status line's center (version 5); at most one grows (takes the room left, scrolling). */
public final class Zone implements Writable {
    private final String id;
    private final String name;
    private final boolean grow;

    public Zone(String id, String name, boolean grow) {
        this.id = id;
        this.name = name;
        this.grow = grow;
    }

    @Override
    public void writeTo(Sink sink) {
        sink.putString(KEY_ID, id);
        sink.putString(KEY_NAME, name);
        sink.putBoolean(KEY_GROW, grow);
    }
}

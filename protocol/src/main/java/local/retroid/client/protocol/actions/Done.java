package local.retroid.client.protocol.actions;

import static local.retroid.client.protocol.ActionProtocol.*;

import local.retroid.client.protocol.Fields;
import local.retroid.client.protocol.Sink;
import local.retroid.client.protocol.Writable;

/** A RUN's answer: its id always, and what was set; {@code ok} only when said (absent = true). */
public final class Done implements Writable {
    private final Fields fields = new Fields();
    private final String id;

    private Done(String id) {
        this.id = id;
    }

    public static Done of(String id) {
        return new Done(id);
    }

    /** Failed: its message shows even when the shortcut's toasts are off. */
    public static Done failed(String id) {
        return new Done(id).ok(false);
    }

    public Done ok(boolean ok) {
        fields.put(KEY_OK, ok);
        return this;
    }

    /** What happened, for the toast ("Muted"). */
    public Done message(String message) {
        fields.put(KEY_MESSAGE, message);
        return this;
    }

    public Done on(boolean on) {
        fields.put(KEY_ON, on);
        return this;
    }

    public Done value(String value) {
        fields.put(KEY_VALUE, value);
        return this;
    }

    public Done value(int value) {
        fields.put(KEY_VALUE, value);
        return this;
    }

    @Override
    public void writeTo(Sink sink) {
        sink.putString(KEY_ID, id);
        fields.writeTo(sink);
    }
}

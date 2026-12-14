package local.retroid.client.protocol.panel;

import static local.retroid.client.protocol.TabProtocol.*;

import java.util.List;
import local.retroid.client.protocol.Fields;
import local.retroid.client.protocol.Sink;
import local.retroid.client.protocol.Writable;

/** An inner tab (L2/R2) or a submenu's tab (L1/R1), version 13: a name over its own items. */
public final class Page implements Writable {
    private final Fields fields = new Fields();

    public Page(String id, String name, List<Item> items) {
        fields.put(KEY_ID, id).put(KEY_NAME, name).putChildren(KEY_ITEMS, items);
    }

    /** The id to focus when this page's rows are rebuilt. */
    public Page focus(String id) {
        fields.put(KEY_FOCUS, id);
        return this;
    }

    @Override
    public void writeTo(Sink sink) {
        fields.writeTo(sink);
    }
}

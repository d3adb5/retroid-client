package local.retroid.client.protocol.panel;

import static local.retroid.client.protocol.TabProtocol.*;

import java.util.List;
import local.retroid.client.protocol.Fields;
import local.retroid.client.protocol.Sink;
import local.retroid.client.protocol.Writable;

/** Rows that take the panel over (version 12), opened by a button naming it; or 2 to 4 tabs of rows (version 13). */
public final class Submenu implements Writable {
    private final Fields fields = new Fields();

    private Submenu(String id, String name) {
        fields.put(KEY_ID, id).put(KEY_NAME, name);
    }

    public static Submenu of(String id, String name, List<Item> items) {
        Submenu menu = new Submenu(id, name);
        menu.fields.putChildren(KEY_ITEMS, items);
        return menu;
    }

    public static Submenu tabs(String id, String name, List<Page> tabs) {
        Submenu menu = new Submenu(id, name);
        menu.fields.putChildren(KEY_TABS, tabs);
        return menu;
    }

    public Submenu icon(String icon) {
        fields.put(KEY_ICON, icon);
        return this;
    }

    /** What to focus as it opens and on rebuilds. */
    public Submenu focus(String id) {
        fields.put(KEY_FOCUS, id);
        return this;
    }

    /** An id sent as EVENT when B would close it (one level up inside it). */
    public Submenu back(String id) {
        fields.put(KEY_BACK, id);
        return this;
    }

    @Override
    public void writeTo(Sink sink) {
        fields.writeTo(sink);
    }
}

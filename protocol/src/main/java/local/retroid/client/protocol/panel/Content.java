package local.retroid.client.protocol.panel;

import static local.retroid.client.protocol.TabProtocol.*;

import java.util.Collections;
import java.util.List;
import local.retroid.client.protocol.Fields;
import local.retroid.client.protocol.Sink;
import local.retroid.client.protocol.Writable;

/**
 * A whole CONTENT (version 13): items, or parts with a default layout, or inner tabs with the status line's parts;
 * submenus, focus and back alike. Icons are the service's (sent once per SHOW).
 */
public final class Content implements Writable {
    /** The panel version this library's contents need. */
    public static final int MIN_VERSION = 13;

    private final Fields fields = new Fields();

    public Content items(List<Item> items) {
        fields.putChildren(KEY_ITEMS, items);
        return this;
    }

    public Content parts(List<Part> parts) {
        fields.putChildren(KEY_PARTS, parts);
        return this;
    }

    /** Where parts go at first: the tab's rows ("a,b;c") and the status line ("a,b|c" by zone). */
    public Content layout(final String tab, final String status) {
        fields.putChild(KEY_LAYOUT, new Writable() {
            @Override
            public void writeTo(Sink sink) {
                sink.putString(KEY_LAYOUT_TAB, tab);
                sink.putString(KEY_LAYOUT_STATUS, status);
            }
        });
        return this;
    }

    public Content zones(List<Zone> zones) {
        fields.putChildren(KEY_ZONES, zones);
        return this;
    }

    /** 2 to 4 pages instead of items (L2/R2). */
    public Content innerTabs(List<Page> pages) {
        fields.putChildren(KEY_INNER_TABS, pages);
        return this;
    }

    /** The inner tab to show: the first opening's, or a switch when it changes. */
    public Content innerTab(String id) {
        fields.put(KEY_INNER_TAB, id);
        return this;
    }

    public Content submenus(List<Submenu> submenus) {
        fields.putChildren(KEY_SUBMENUS, submenus);
        return this;
    }

    /** The id to focus if this content rebuilds the rows. */
    public Content focus(String id) {
        fields.put(KEY_FOCUS, id);
        return this;
    }

    /** An id sent as EVENT when B would close the panel. */
    public Content back(String id) {
        fields.put(KEY_BACK, id);
        return this;
    }

    /** What a panel older than {@link #MIN_VERSION} gets: one text row any version shows. */
    public static Content outdated() {
        return new Content().items(Collections.singletonList(Item.text(null, "Update Retroid Tools")
                .summary("This tab needs Retroid Tools 1.25.0 or later (panel version " + MIN_VERSION + ")")));
    }

    @Override
    public void writeTo(Sink sink) {
        fields.writeTo(sink);
    }
}

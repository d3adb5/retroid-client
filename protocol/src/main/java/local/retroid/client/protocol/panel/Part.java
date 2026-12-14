package local.retroid.client.protocol.panel;

import static local.retroid.client.protocol.TabProtocol.*;

import java.util.List;
import local.retroid.client.protocol.Fields;
import local.retroid.client.protocol.Sink;
import local.retroid.client.protocol.Writable;

/**
 * A part of the tab (version 4): a button, a text or a block of items, which the panel arranges as the user chose.
 * {@code name} is what the layout editor calls it.
 */
public final class Part implements Writable {
    private final Fields fields = new Fields();
    private final String id;

    private Part(String type, String id, String name, String label) {
        this.id = id;
        fields.put(KEY_TYPE, type).put(KEY_ID, id).put(KEY_LABEL, label == null ? "" : label).put(KEY_NAME, name);
    }

    /** A button: A sends an EVENT with its id; {@code checked} written always (false unless set). */
    public static Part button(String id, String name, String label) {
        return new Part(PART_BUTTON, id, name, label).checked(false);
    }

    public static Part text(String id, String name, String label) {
        return new Part(PART_TEXT, id, name, label);
    }

    /** A block of ordinary items. */
    public static Part items(String id, String name, List<Item> items) {
        Part part = new Part(PART_ITEMS, id, name, "");
        part.fields.putChildren(KEY_ITEMS, items);
        return part;
    }

    public String id() {
        return id;
    }

    public Part summary(String summary) {
        fields.put(KEY_SUMMARY, summary);
        return this;
    }

    public Part icon(String icon) {
        fields.put(KEY_ICON, icon);
        return this;
    }

    /** STYLE_NORMAL, STYLE_DIM, STYLE_STRONG (texts), STYLE_DANGER (buttons). */
    public Part style(String style) {
        fields.put(KEY_STYLE, style);
        return this;
    }

    /** A button's STYLE_LARGE or STYLE_COMPACT. */
    public Part size(String size) {
        fields.put(KEY_SIZE, size);
        return this;
    }

    public Part checked(boolean checked) {
        fields.put(KEY_CHECKED, checked);
        return this;
    }

    public Part enabled(boolean enabled) {
        fields.put(KEY_ENABLED, enabled);
        return this;
    }

    /** A button's label shown by default (version 5); the user may choose otherwise. */
    public Part labelShown(boolean shown) {
        fields.put(KEY_LABEL_SHOWN, shown);
        return this;
    }

    /** The submenu a button opens instead of an EVENT (version 12). */
    public Part submenu(String submenu) {
        fields.put(KEY_SUBMENU, submenu);
        return this;
    }

    @Override
    public void writeTo(Sink sink) {
        fields.writeTo(sink);
    }
}

package local.retroid.client.protocol.panel;

import static local.retroid.client.protocol.TabProtocol.*;

import java.util.List;
import local.retroid.client.protocol.Fields;
import local.retroid.client.protocol.Sink;
import local.retroid.client.protocol.Writable;

/**
 * One row of a tab (docs/PANEL_TABS.md, "Items"). A key is written only when given: each factory writes {@code type}
 * and its own arguments (a null one is left out), each setter its key. The panel's defaults apply to the rest.
 */
public final class Item implements Writable {
    private final Fields fields = new Fields();
    private final String type;
    private final String id;

    private Item(String type, String id, String label) {
        this.type = type;
        this.id = id;
        fields.put(KEY_TYPE, type);
        fields.put(KEY_ID, id);
        fields.put(KEY_LABEL, label);
    }

    public static Item header(String label) {
        return new Item("header", null, label);
    }

    /** A line of text; {@code id} may be null (no events). */
    public static Item text(String id, String label) {
        return new Item("text", id, label);
    }

    /** A switch ({@code type} "switch"). */
    public static Item toggle(String id, String label, boolean checked) {
        return new Item("switch", id, label).checked(checked);
    }

    public static Item slider(String id, String label, int min, int max, int step, int value) {
        Item item = new Item("slider", id, label);
        item.fields.put(KEY_MIN, min).put(KEY_MAX, max).put(KEY_STEP, step).put(KEY_VALUE, value);
        return item;
    }

    /** At most {@link local.retroid.client.protocol.TabProtocol#MAX_OPTIONS} options; style list unless set. */
    public static Item choice(String id, String label, String[] options, int selected) {
        Item item = new Item("choice", id, label);
        item.fields.putArray(KEY_OPTIONS, options).put(KEY_SELECTED, selected);
        return item;
    }

    public static Item button(String id, String label) {
        return new Item("button", id, label);
    }

    /** A row of 1 to {@link local.retroid.client.protocol.TabProtocol#MAX_BUTTONS} buttons (version 3). */
    public static Item buttons(String id, List<Button> buttons) {
        Item item = new Item("buttons", id, null);
        item.fields.putChildren(KEY_BUTTONS, buttons);
        return item;
    }

    public static Item section(String id, String label) {
        return new Item("section", id, label);
    }

    public static Item progress(String id, String label, int value, int max) {
        Item item = new Item("progress", id, label);
        item.fields.put(KEY_VALUE, value).put(KEY_MAX, max);
        return item;
    }

    /** Figures as one card (version 7): 1 to {@link local.retroid.client.protocol.TabProtocol#MAX_READINGS}. */
    public static Item readings(String id, List<Reading> rows) {
        Item item = new Item("readings", id, null);
        item.fields.putChildren(KEY_ROWS, rows);
        return item;
    }

    /** A row with art behind its title and subtitle (version 8). */
    public static Item nameplate(String id, String label) {
        return new Item("nameplate", id, label);
    }

    /** A line the user types into (version 9). */
    public static Item input(String id, String label) {
        return new Item("input", id, label);
    }

    public String type() {
        return type;
    }

    /** Null for a row without one. */
    public String id() {
        return id;
    }

    /** The title; for the types whose factory takes none (a row of buttons, readings). */
    public Item label(String label) {
        fields.put(KEY_LABEL, label);
        return this;
    }

    public Item summary(String summary) {
        fields.put(KEY_SUMMARY, summary);
        return this;
    }

    public Item enabled(boolean enabled) {
        fields.put(KEY_ENABLED, enabled);
        return this;
    }

    public Item checked(boolean checked) {
        fields.put(KEY_CHECKED, checked);
        return this;
    }

    /** An icon's name (version 3). */
    public Item icon(String icon) {
        fields.put(KEY_ICON, icon);
        return this;
    }

    /** Icon names after the title (version 3), at most {@link local.retroid.client.protocol.TabProtocol#MAX_BADGES}. */
    public Item badges(String... badges) {
        fields.putArray(KEY_BADGES, badges);
        return this;
    }

    /** {@link #badges} sent as a string list instead of an array: the panel reads both alike. */
    public Item badgeList(List<String> badges) {
        fields.putList(KEY_BADGES, badges);
        return this;
    }

    /** A text at the row's end (version 3); a reading's value. */
    public Item value(String value) {
        fields.put(KEY_VALUE, value);
        return this;
    }

    /** A slider's or a progress bar's value. */
    public Item value(int value) {
        fields.put(KEY_VALUE, value);
        return this;
    }

    public Item dense(boolean dense) {
        fields.put(KEY_DENSE, dense);
        return this;
    }

    /** A STYLE_ constant of {@link local.retroid.client.protocol.TabProtocol} the type takes. */
    public Item style(String style) {
        fields.put(KEY_STYLE, style);
        return this;
    }

    public Item collapsed(boolean collapsed) {
        fields.put(KEY_COLLAPSED, collapsed);
        return this;
    }

    /** A section's fold kept across openings (version 5; default true). */
    public Item remember(boolean remember) {
        fields.put(KEY_REMEMBER, remember);
        return this;
    }

    /** A section's left and right go to the tab as EVENT actions (version 3). */
    public Item keys(boolean keys) {
        fields.put(KEY_KEYS, keys);
        return this;
    }

    public Item unit(String unit) {
        fields.put(KEY_UNIT, unit);
        return this;
    }

    /** Artwork (version 8): a content:// URI the panel may read, or an icon's name. */
    public Item art(String art) {
        fields.put(KEY_ART, art);
        return this;
    }

    /** The submenu a button opens (version 12). */
    public Item submenu(String submenu) {
        fields.put(KEY_SUBMENU, submenu);
        return this;
    }

    /** A choice's icon per option (version 11), "" for none. */
    public Item optionIcons(String[] icons) {
        fields.putArray(KEY_OPTION_ICONS, icons);
        return this;
    }

    /** Readings per line (version 7), 1 to 3. */
    public Item columns(int columns) {
        fields.put(KEY_COLUMNS, columns);
        return this;
    }

    /** An input's text (version 9). */
    public Item text(String text) {
        fields.put(KEY_TEXT, text);
        return this;
    }

    /** An input's dim text while empty (version 9). */
    public Item hint(String hint) {
        fields.put(KEY_HINT, hint);
        return this;
    }

    @Override
    public void writeTo(Sink sink) {
        fields.writeTo(sink);
    }
}

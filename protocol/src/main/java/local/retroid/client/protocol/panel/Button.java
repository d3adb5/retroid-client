package local.retroid.client.protocol.panel;

import static local.retroid.client.protocol.TabProtocol.*;

import local.retroid.client.protocol.Fields;
import local.retroid.client.protocol.Sink;
import local.retroid.client.protocol.Writable;

/** One button of a {@link Item#buttons} row (version 3): A sends an EVENT with its own id. */
public final class Button implements Writable {
    private final Fields fields = new Fields();

    private Button(String id, String label) {
        fields.put(KEY_ID, id).put(KEY_LABEL, label == null ? "" : label).put(KEY_CHECKED, false);
    }

    public static Button of(String id, String label) {
        return new Button(id, label);
    }

    public Button icon(String icon) {
        fields.put(KEY_ICON, icon);
        return this;
    }

    /** Lit: a toggle that is on. */
    public Button checked(boolean checked) {
        fields.put(KEY_CHECKED, checked);
        return this;
    }

    /** STYLE_NORMAL or STYLE_DANGER. */
    public Button style(String style) {
        fields.put(KEY_STYLE, style);
        return this;
    }

    public Button enabled(boolean enabled) {
        fields.put(KEY_ENABLED, enabled);
        return this;
    }

    /** The submenu it opens instead of an EVENT (version 12). */
    public Button submenu(String submenu) {
        fields.put(KEY_SUBMENU, submenu);
        return this;
    }

    @Override
    public void writeTo(Sink sink) {
        fields.writeTo(sink);
    }
}

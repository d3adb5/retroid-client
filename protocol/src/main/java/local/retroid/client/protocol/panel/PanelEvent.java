package local.retroid.client.protocol.panel;

import static local.retroid.client.protocol.TabProtocol.*;

import java.util.Map;

/** An EVENT from the panel: the control's id and, by type, what changed (absent values are null). */
public final class PanelEvent {
    public final String id;
    /** ACTION_LEFT/RIGHT, CHANGE/SUBMIT/DONE (inputs), OPEN/CLOSE (submenus), SELECT (pages); null for none. */
    public final String action;
    public final Boolean checked;
    /** A slider's value. */
    public final Integer value;
    /** A choice's option. */
    public final Integer selected;
    /** An input's text. */
    public final String text;

    public PanelEvent(String id, String action, Boolean checked, Integer value, Integer selected, String text) {
        this.id = id == null ? "" : id;
        this.action = action;
        this.checked = checked;
        this.value = value;
        this.selected = selected;
        this.text = text;
    }

    /** From an EVENT's data (a Bundle's keys and values). */
    public static PanelEvent from(Map<String, ?> data) {
        return new PanelEvent(string(data.get(KEY_ID)), string(data.get(KEY_ACTION)), flag(data.get(KEY_CHECKED)),
                number(data.get(KEY_VALUE)), number(data.get(KEY_SELECTED)), string(data.get(KEY_TEXT)));
    }

    /** Whether its action is {@code action}. */
    public boolean hasAction(String action) {
        return action.equals(this.action);
    }

    /** A button's press: no action and no value of any kind. */
    public boolean isPress() {
        return action == null && checked == null && value == null && selected == null && text == null;
    }

    private static String string(Object value) {
        return value instanceof String ? (String) value : null;
    }

    private static Boolean flag(Object value) {
        return value instanceof Boolean ? (Boolean) value : null;
    }

    private static Integer number(Object value) {
        return value instanceof Integer ? (Integer) value : null;
    }

    @Override
    public String toString() {
        return "PanelEvent{" + id + (action != null ? " " + action : "")
                + (checked != null ? " checked=" + checked : "") + (value != null ? " value=" + value : "")
                + (selected != null ? " selected=" + selected : "") + (text != null ? " text" : "") + "}";
    }
}

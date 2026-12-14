package local.retroid.client.protocol;

/**
 * The shortcut action API, version 3 (documented in docs/SHORTCUT_ACTIONS.md; 2 added toggle states, {@link #KEY_ON}; 3
 * added kinds, choices and ranges with {@link #KEY_VALUE}, {@link #KEY_ENABLED} and {@link #CHANGED}). Another app
 * offers actions for controller shortcuts through an exported service with the action {@link #ACTION} and the
 * permission {@link #PERMISSION}, which only Retroid Tools holds. Retroid Tools binds it and the two talk through
 * Messengers with plain Bundles: LIST (the settings, choosing an action) is answered with ACTIONS; RUN (a shortcut was
 * pressed) with DONE.
 */
public final class ActionProtocol {
    public static final String ACTION = "local.retroid.tools.action.SHORTCUT_ACTIONS";
    public static final String PERMISSION = "local.retroid.tools.permission.BIND_SHORTCUT_ACTIONS";
    public static final int VERSION = 3;

    // Retroid Tools to the app (Message.what).
    /** Reply ACTIONS to msg.replyTo. Data: {@link #KEY_VERSION}. */
    public static final int MSG_LIST = 1;
    /** Perform an action; reply DONE to msg.replyTo. Data: {@link #KEY_VERSION}, {@link #KEY_ID}, {@link #KEY_APP},
     * {@link #KEY_TOAST}, for a toggle optionally {@link #KEY_ON}, for a choice or range optionally {@link #KEY_VALUE}. */
    public static final int MSG_RUN = 2;
    // The app to Retroid Tools.
    /** Data: {@link #KEY_ACTIONS}. */
    public static final int MSG_ACTIONS = 100;
    /** Data: {@link #KEY_ID}, optionally {@link #KEY_OK}, {@link #KEY_MESSAGE}, {@link #KEY_ON} and {@link #KEY_VALUE}. */
    public static final int MSG_DONE = 101;

    public static final String KEY_VERSION = "version";
    /** ACTIONS: an ArrayList of at most {@link #MAX_ACTIONS} Bundles, each {@link #KEY_ID}, {@link #KEY_LABEL} and
     * optionally {@link #KEY_SUMMARY}, {@link #KEY_KIND}, {@link #KEY_ENABLED}, {@link #KEY_ON} and the kind's keys. */
    public static final String KEY_ACTIONS = "actions";
    /** An action's id: 1 to 64 letters, digits, '.', '_' or '-' (Retroid Tools checks it); saved with the
     * shortcut, so keep it stable. */
    public static final String KEY_ID = "id";
    /** At most {@link #MAX_LABEL} characters. */
    public static final String KEY_LABEL = "label";
    /** A line under the label in the settings. At most {@link #MAX_SUMMARY} characters. */
    public static final String KEY_SUMMARY = "summary";
    /** RUN: the package in front when the shortcut was pressed (absent if unknown). */
    public static final String KEY_APP = "app";
    /** RUN: whether a DONE message will show as a toast (the user's choice for the shortcut). */
    public static final String KEY_TOAST = "toast";
    /** DONE: false if it failed (default true); a failure's message shows even when toasts are off. */
    public static final String KEY_OK = "ok";
    /** DONE: what happened, for the toast ("Muted"); at most {@link #MAX_MESSAGE} characters. */
    public static final String KEY_MESSAGE = "message";
    /** A toggle action's state (boolean): ACTIONS and DONE, what it is now; RUN, what to set (absent: flip it). Only
     * actions that toggle something carry it. */
    public static final String KEY_ON = "on";

    /** ACTIONS (v3): {@link #KIND_ACTION}, {@link #KIND_TOGGLE}, {@link #KIND_CHOICE} or {@link #KIND_RANGE}; absent,
     * a toggle if it has {@link #KEY_ON}, else an action. Unknown kinds are left out. */
    public static final String KEY_KIND = "kind";
    public static final String KIND_ACTION = "action";
    public static final String KIND_TOGGLE = "toggle";
    public static final String KIND_CHOICE = "choice";
    public static final String KIND_RANGE = "range";
    /** ACTIONS (v3, boolean, default true): false while it can't run (a Disconnect with nothing connected). */
    public static final String KEY_ENABLED = "enabled";
    /** A choice's or range's value: ACTIONS and DONE, what it is now; RUN, what to set. A choice's is the option's
     * {@link #KEY_VALUE} (string; RUN without it picks the next option, wrapping); a range's an int. */
    public static final String KEY_VALUE = "value";
    /** ACTIONS, a choice: an ArrayList of 1 to {@link #MAX_OPTIONS} Bundles, each {@link #KEY_VALUE} (string) and
     * {@link #KEY_LABEL} (at most {@link #MAX_LABEL} characters). */
    public static final String KEY_OPTIONS = "options";
    /** ACTIONS, a range: ints {@link #KEY_MIN} < {@link #KEY_MAX}, {@link #KEY_STEP} (default 1) and optionally a
     * {@link #KEY_UNIT} ("dB", at most {@link #MAX_UNIT} characters). Sent only to a LIST of version 3 or more. */
    public static final String KEY_MIN = "min";
    public static final String KEY_MAX = "max";
    public static final String KEY_STEP = "step";
    public static final String KEY_UNIT = "unit";

    /** The app to Retroid Tools (v3): a listed state changed other than by RUN; re-LIST to show it. A broadcast sent
     * with setPackage("local.retroid.tools"), extra {@link #EXTRA_PACKAGE}; no data, so no permission. */
    public static final String CHANGED = "local.retroid.tools.action.SHORTCUT_ACTIONS_CHANGED";
    public static final String EXTRA_PACKAGE = "package";

    public static final int MAX_ACTIONS = 32;
    public static final int MAX_LABEL = 40;
    public static final int MAX_SUMMARY = 80;
    public static final int MAX_MESSAGE = 80;
    public static final int MAX_OPTIONS = 16;
    public static final int MAX_UNIT = 8;
    /** How long Retroid Tools waits for ACTIONS or DONE before unbinding. */
    public static final int TIMEOUT_MS = 5000;

    private ActionProtocol() {}

    /** {@code text} trimmed and cut to {@code max} characters (ending in "…"), or null if empty. */
    public static String clip(CharSequence text, int max) {
        if (text == null) {
            return null;
        }
        String s = text.toString().trim();
        if (s.isEmpty()) {
            return null;
        }
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }
}

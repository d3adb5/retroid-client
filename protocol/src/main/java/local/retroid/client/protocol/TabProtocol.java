package local.retroid.client.protocol;

/**
 * The Quick Panel tab API, version 13 (docs/PANEL_TABS.md). Another app's tab is an exported service with the
 * action {@link #ACTION} and the permission {@link #PERMISSION}, which only Retroid Tools holds. The panel binds it and
 * the two talk through Messengers with plain Bundles: the panel sends SHOW (with replyTo), EVENT and HIDE; the tab
 * answers with CONTENT, then again whenever its content changes while shown.
 */
public final class TabProtocol {
    public static final String ACTION = "local.retroid.tools.action.PANEL_TAB";
    public static final String PERMISSION = "local.retroid.tools.permission.BIND_PANEL_TAB";
    public static final int VERSION = 13;

    // Panel to tab (Message.what).
    /** The tab is in view: send CONTENT to msg.replyTo, and again on changes until HIDE. Data: {@link #KEY_VERSION},
     * {@link #KEY_STATUS_LINE} (version 4). Sent again if the status line is turned on or off meanwhile. */
    public static final int MSG_SHOW = 1;
    /** A control changed. Data: {@link #KEY_ID} and, by type, {@link #KEY_CHECKED}, {@link #KEY_VALUE}, {@link
     * #KEY_SELECTED} or {@link #KEY_ACTION} (none for a button; for a buttons row's button, its own id); an input
     * (version 9): {@link #KEY_TEXT} and {@link #KEY_ACTION} ({@link #ACTION_CHANGE}, SUBMIT or DONE). */
    public static final int MSG_EVENT = 2;
    /** Out of view (another tab, or the panel closed). */
    public static final int MSG_HIDE = 3;
    // Tab to panel.
    /** The whole content. Data: {@link #KEY_ITEMS}, an ArrayList of item Bundles, or (version 4) {@link #KEY_PARTS}
     * and {@link #KEY_LAYOUT}; optionally {@link #KEY_ICONS} and {@link #KEY_TINTED} (version 3), {@link #KEY_FOCUS}
     * and {@link #KEY_BACK} (version 8). */
    public static final int MSG_CONTENT = 100;
    /** (Version 10) Start one of the tab's activities, as the panel, then close: {@link #KEY_INTENT}, {@link
     * #KEY_CLOSE}. Only in answer to an EVENT (Retroid Tools takes it within 10 s of an EVENT, once). */
    public static final int MSG_LAUNCH = 101;

    public static final String KEY_VERSION = "version";
    /** LAUNCH (version 10): a PendingIntent for an activity, made by the tab's own app. */
    public static final String KEY_INTENT = "intent";
    /** LAUNCH (version 10): whether the panel closes once it is sent (boolean, default true). */
    public static final String KEY_CLOSE = "close";
    /** SHOW (version 4): whether the tab's status line shows (boolean); off, put its information in the rows. */
    public static final String KEY_STATUS_LINE = "status_line";
    /** CONTENT (version 4), instead of items: an ArrayList of at most {@link #MAX_PARTS} part Bundles, each a
     * {@link #PART_BUTTON}, {@link #PART_TEXT} or {@link #PART_ITEMS} (by {@link #KEY_TYPE}), which the panel
     * arranges as the user chose (by default as {@link #KEY_LAYOUT} says). */
    public static final String KEY_PARTS = "parts";
    /** A part's name in the layout editor ("Mute", "Roster"); at most {@link #MAX_PART_NAME} characters. */
    public static final String KEY_NAME = "name";
    /** A button part: {@link #STYLE_LARGE} (default) or {@link #STYLE_COMPACT}. */
    public static final String KEY_SIZE = "size";
    /** CONTENT (version 4): the default arrangement, a Bundle with {@link #KEY_LAYOUT_TAB} and {@link
     * #KEY_LAYOUT_STATUS}. Parts in neither are hidden until the user adds them. */
    public static final String KEY_LAYOUT = "layout";
    /** Layout: the tab's rows of part ids, rows split by ";", ids by "," ("mute,deafen;roster"). */
    public static final String KEY_LAYOUT_TAB = "tab";
    /** Layout: the part ids in the status line's center, split by ","; (version 5) zone by zone, split by "|". */
    public static final String KEY_LAYOUT_STATUS = "status";
    /** CONTENT (version 5): the status line's center divided into zones, an ArrayList of at most {@link #MAX_ZONES}
     * Bundles, left to right, each {@link #KEY_ID}, {@link #KEY_NAME} and {@link #KEY_GROW}. */
    public static final String KEY_ZONES = "zones";
    /** A zone (version 5): it takes the room the others leave, scrolling if its parts don't fit (at most one). */
    public static final String KEY_GROW = "grow";
    /** A button part (version 5): whether its label shows by default (the user may choose otherwise). */
    public static final String KEY_LABEL_SHOWN = "label_shown";
    /** Between zones in {@link #KEY_LAYOUT_STATUS}. */
    public static final String ZONE_SEPARATOR = "|";
    public static final String KEY_ITEMS = "items";
    public static final String KEY_TYPE = "type";
    public static final String KEY_ID = "id";
    public static final String KEY_LABEL = "label";
    public static final String KEY_SUMMARY = "summary";
    public static final String KEY_ENABLED = "enabled";
    public static final String KEY_CHECKED = "checked";
    public static final String KEY_MIN = "min";
    public static final String KEY_MAX = "max";
    public static final String KEY_STEP = "step";
    /** slider, progress: the value (int). Other settings rows (version 3): a text at the row's end (string), at most
     * {@link #MAX_VALUE_TEXT} characters (from version 7 cut with an ellipsis). A reading's value (string). */
    public static final String KEY_VALUE = "value";
    /** slider (version 2): shown after the value, separated by a space; at most {@link #MAX_UNIT} characters. */
    public static final String KEY_UNIT = "unit";
    public static final String KEY_OPTIONS = "options";
    public static final String KEY_SELECTED = "selected";
    /** choice: how it shows, {@link #STYLE_LIST} (default), {@link #STYLE_CYCLE} or (version 11) {@link
     * #STYLE_AUTO}. buttons:
     * {@link #STYLE_LARGE} (default) or {@link #STYLE_COMPACT}; a button: {@link #STYLE_NORMAL} or {@link
     * #STYLE_DANGER}; section and text (version 6): {@link #STYLE_NORMAL} or {@link #STYLE_STRONG} (bold title). */
    public static final String KEY_STYLE = "style";
    /** section: folded at first (later the user's choice is kept). */
    public static final String KEY_COLLAPSED = "collapsed";
    /** section (version 5): whether its fold is remembered across panel openings (default true); false: each
     * opening starts as {@link #KEY_COLLAPSED} says, the user's folding lasting while the panel is open. */
    public static final String KEY_REMEMBER = "remember";
    /** section (version 3): whether left and right go to the app (as EVENT action left/right) instead of moving
     * focus. */
    public static final String KEY_KEYS = "keys";
    /** readings (version 7): pairs per line, 1 to {@link #MAX_READING_COLUMNS} (default 2). */
    public static final String KEY_COLUMNS = "columns";
    /** readings (version 7): an ArrayList of 1 to {@link #MAX_READINGS} Bundles, each {@link #KEY_LABEL} and {@link
     * #KEY_VALUE} (strings of at most {@link #MAX_VALUE_TEXT} characters, cut with an ellipsis). */
    public static final String KEY_ROWS = "rows";
    /** EVENT from a section with keys: {@link #ACTION_LEFT} or {@link #ACTION_RIGHT}; others below. */
    public static final String KEY_ACTION = "action";
    /** CONTENT (version 3): a Bundle of icon name to image (a Bitmap or PNG/JPEG bytes), kept while bound. */
    public static final String KEY_ICONS = "icons";
    /** CONTENT (version 3): the names, among this content's icons, drawn in the text colour of their view. */
    public static final String KEY_TINTED = "tinted";
    /** Settings rows and buttons (version 3): an icon's name. */
    public static final String KEY_ICON = "icon";
    /** Settings rows (version 3): icon names shown after the title, at most {@link #MAX_BADGES}. */
    public static final String KEY_BADGES = "badges";
    /** Settings rows (version 3): a shorter row, for long lists. */
    public static final String KEY_DENSE = "dense";
    /** buttons (version 3): an ArrayList of 1 to {@link #MAX_BUTTONS} Bundles (id, label, icon, checked, style,
     * enabled). */
    public static final String KEY_BUTTONS = "buttons";

    /** Settings rows and nameplates (version 8): artwork, a content:// URI the panel can read (an exported provider's,
     * or granted with grantUriPermission) or the name of one of the tab's {@link #KEY_ICONS}. */
    public static final String KEY_ART = "art";
    /** CONTENT (version 8): the id to focus when this content rebuilds the rows (not when it updates them). */
    public static final String KEY_FOCUS = "focus";
    /** CONTENT (version 8): an id sent as EVENT when B would close the panel (going back up a browsed list). */
    public static final String KEY_BACK = "back";
    /** input (version 9): its text (CONTENT: the tab's, applied while the user isn't typing; EVENT: the user's). */
    public static final String KEY_TEXT = "text";
    /** input (version 9): a dim text shown while it is empty. */
    public static final String KEY_HINT = "hint";
    /** choice (version 11): an icon name per option (a string array as long as the options; "" for none). */
    public static final String KEY_OPTION_ICONS = "option_icons";
    /** CONTENT (version 12): an ArrayList of at most {@link #MAX_SUBMENUS} submenu Bundles. */
    public static final String KEY_SUBMENUS = "submenus";
    /** A button item, a buttons row's button or a button part (version 12): the submenu A opens (no EVENT then). */
    public static final String KEY_SUBMENU = "submenu";
    /** A submenu (version 13): 2 to {@link #MAX_PAGES} pages instead of items, switched with L1/R1. */
    public static final String KEY_TABS = "tabs";
    /** CONTENT (version 13): 2 to {@link #MAX_PAGES} pages instead of items, switched with L2/R2; parts may still go to
     * the status line. */
    public static final String KEY_INNER_TABS = "inner_tabs";
    /** CONTENT (version 13): the inner tab to show (its id): the first opening's, or a switch when it changes. */
    public static final String KEY_INNER_TAB = "inner_tab";

    public static final String STYLE_LIST = "list";
    public static final String STYLE_CYCLE = "cycle";
    /** A choice (version 11) by the panel's choice rule: segments if they fit beside the label, else "‹ value ›"
     * whose A opens a dropdown; left and right step either way. */
    public static final String STYLE_AUTO = "auto";
    /** buttons row styles (version 3): icon over label, or icon beside it on one short line. */
    public static final String STYLE_LARGE = "large";
    public static final String STYLE_COMPACT = "compact";
    /** A button's style (version 3). */
    public static final String STYLE_NORMAL = "normal";
    public static final String STYLE_DANGER = "danger";
    /** A text part's styles (version 4), besides {@link #STYLE_NORMAL}; strong also a section's and text's (6). */
    public static final String STYLE_DIM = "dim";
    public static final String STYLE_STRONG = "strong";
    /** Part types (version 4): a button (EVENT with its id), a text, a block of ordinary items. */
    public static final String PART_BUTTON = "button";
    public static final String PART_TEXT = "text";
    public static final String PART_ITEMS = "items";
    public static final String ACTION_LEFT = "left";
    public static final String ACTION_RIGHT = "right";
    /** EVENT from an input (version 9): typed (sent after a pause), the keyboard's Enter, or typing ended otherwise. */
    public static final String ACTION_CHANGE = "change";
    public static final String ACTION_SUBMIT = "submit";
    public static final String ACTION_DONE = "done";
    /** EVENT with a submenu's id (version 12): it opened, or closed (back to the tab, or the panel closing). */
    public static final String ACTION_OPEN = "open";
    public static final String ACTION_CLOSE = "close";
    /** EVENT with a page's id (version 13): the user switched to that inner tab or submenu tab. */
    public static final String ACTION_SELECT = "select";

    public static final int MAX_ITEMS = 100;
    public static final int MAX_TEXT = 500;
    public static final int MAX_OPTIONS = 20;
    public static final int MAX_SLIDER_STEPS = 1000;
    public static final int MAX_UNIT = 8;
    public static final int MAX_ICONS = 64;
    public static final int MAX_ICON_PX = 256;
    public static final int MAX_ICON_NAME = 40;
    public static final int MAX_BADGES = 6;
    public static final int MAX_VALUE_TEXT = 24;
    public static final int MAX_BUTTONS = 6;
    public static final int MAX_PARTS = 32;
    public static final int MAX_PART_NAME = 40;
    public static final int MAX_ZONES = 4;
    public static final int MAX_READINGS = 16;
    public static final int MAX_READING_COLUMNS = 3;
    public static final int MAX_ART_URI = 512;
    public static final int MAX_INPUT = 200;
    public static final int MAX_SUBMENUS = 8;
    public static final int MAX_SUBMENU_NAME = 24;
    public static final int MAX_PAGES = 4;
    public static final int MAX_PAGE_NAME = 24;

    private TabProtocol() {}
}

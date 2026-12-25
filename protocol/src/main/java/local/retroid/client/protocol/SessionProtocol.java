package local.retroid.client.protocol;

/** Names and limits of the session record protocol (docs/SESSIONS.md). */
public final class SessionProtocol {
    public static final int VERSION = 1;
    public static final String AUTHORITY = "local.retroid.tools.sessions";
    /** Apps need it to call the provider (signature|knownSigner). */
    public static final String PERMISSION = "local.retroid.tools.permission.SESSIONS";
    /** Only Retroid Tools holds it: apps register their RESYNC receivers with it. */
    public static final String PERMISSION_HOST = "local.retroid.tools.permission.SESSIONS_HOST";
    public static final String ACTION_RESYNC = "local.retroid.tools.action.SESSIONS_RESYNC";
    /** Sent to apps with an open session as sleep mode starts (guarded like RESYNC): end what shouldn't go on. */
    public static final String ACTION_SLEEP = "local.retroid.tools.action.SESSIONS_SLEEP";
    /** Sent to apps declaring {@link Capabilities#SESSION_LISTENER}: a stream session opened, changed or closed. */
    public static final String ACTION_CHANGED = "local.retroid.tools.action.SESSION_CHANGED";
    /** The state in {@link #ACTION_CHANGED} of a session that is over; never in a set. */
    public static final String RELAYED_CLOSED = "closed";
    /** Application meta-data: the kinds an app announces, comma-separated. */
    public static final String META_DATA = "local.retroid.tools.sessions";

    public static final String METHOD_SET = "set";
    public static final String METHOD_CLOSE = "close";
    public static final String METHOD_LAUNCH = "launch";

    // Call extras.
    public static final String KEY_VERSION = "version";
    public static final String KEY_SEQ = "seq";
    public static final String KEY_TOKEN = "token";
    public static final String KEY_REASON = "reason";
    // Reply extras (with version and token).
    public static final String KEY_OK = "ok";
    public static final String KEY_ERROR = "error";

    // Every session's keys.
    public static final String KEY_KIND = "kind";
    public static final String KEY_STATE = "state";
    public static final String KEY_TITLE = "title";
    public static final String KEY_BACKGROUND = "background";
    public static final String KEY_FPS = "fps";
    public static final String KEY_AUDIO = "audio";
    public static final String KEY_MIC = "mic";
    // Kinds' keys.
    public static final String KEY_CORE = "core";
    public static final String KEY_CORENAME = "corename";
    public static final String KEY_CONTENT = "content";
    public static final String KEY_HOTKEYS = "hotkeys";
    public static final String KEY_MENU = "menu";
    public static final String KEY_NETPLAY = "netplay";
    public static final String KEY_HOST = "host";
    public static final String KEY_APP = "app";
    public static final String KEY_PIP = "pip";
    public static final String KEY_SERVER = "server";
    public static final String KEY_CHANNEL = "channel";
    public static final String KEY_DEAFENED = "deafened";
    public static final String KEY_COMM_MODE = "comm_mode";
    public static final String KEY_CAMERA = "camera";
    public static final String KEY_FLOATING = "floating";
    public static final String KEY_TARGET = "target";
    // Launch hints.
    public static final String KEY_CONFIG = "config";
    public static final String KEY_PLATFORM = "platform";

    public static final String KIND_EMULATOR = "emulator";
    public static final String KIND_STREAM = "stream";
    public static final String KIND_VOICE = "voice";
    public static final String KIND_WATCH = "watch";
    public static final String KIND_SHARE = "share";

    public static final String STATE_STARTING = "starting";
    public static final String STATE_ACTIVE = "active";
    public static final String STATE_PAUSED = "paused";
    public static final String STATE_IDLE = "idle";
    /** Disconnected on purpose, resumed when the user comes back (Athena at screen off): holds nothing. */
    public static final String STATE_SUSPENDED = "suspended";

    public static final int MAX_ID = 32;
    public static final int MAX_STRING = 256;
    public static final int MAX_TITLE = 80;
    /** Paths and content:// URIs of ROMs run longer than other strings. */
    public static final int MAX_CONTENT = 1024;
    public static final int MAX_SESSIONS_PER_APP = 8;
    public static final int MAX_CALLS_PER_SECOND = 10;
    /** A launch hint's title goes to the target's session opened this soon after it. */
    public static final long LAUNCH_HINT_MS = 30_000;

    private SessionProtocol() {}
}

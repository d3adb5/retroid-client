package local.retroid.client;

import android.content.Context;
import local.retroid.client.protocol.NoticeStyle;

/** Reads Retroid Tools' notice style through its provider (docs/NOTICE_STYLE.md); needs the SESSIONS permission. */
public final class NoticeStyleClient {
    /** Longer replies are refused. */
    public static final int MAX_CHARS = ToolsText.MAX_CHARS;

    private NoticeStyleClient() {}

    /**
     * The style within a reader's bounds ({@link NoticeStyle#bounded}; check its {@code enabled}), or null: Retroid
     * Tools absent, no permission, a failure. Blocking: call off the main thread.
     */
    public static NoticeStyle read(Context context) {
        String text = readText(context);
        return text == null ? null : NoticeStyle.parse(text).bounded();
    }

    /** The style file's text, or null. */
    public static String readText(Context context) {
        return ToolsText.read(context, NoticeStyle.AUTHORITY, NoticeStyle.METHOD, NoticeStyle.KEY_STYLE);
    }
}

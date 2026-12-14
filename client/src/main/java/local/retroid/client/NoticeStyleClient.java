package local.retroid.client;

import android.content.ContentProviderClient;
import android.content.Context;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import local.retroid.client.protocol.NoticeStyle;

/** Reads Retroid Tools' notice style through its provider (docs/NOTICE_STYLE.md); needs the SESSIONS permission. */
public final class NoticeStyleClient {
    /** Longer replies are refused. */
    public static final int MAX_CHARS = 16 * 1024;
    private static final String TAG = "RetroidClient";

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
    @SuppressWarnings("deprecation")
    public static String readText(Context context) {
        ContentProviderClient client;
        try {
            client = context.getContentResolver().acquireUnstableContentProviderClient(NoticeStyle.AUTHORITY);
        } catch (SecurityException e) {
            return null;
        }
        if (client == null) {
            return null;
        }
        try {
            Bundle reply = client.call(NoticeStyle.METHOD, null, null);
            String style = reply == null ? null : reply.getString(NoticeStyle.KEY_STYLE);
            return style == null || style.length() > MAX_CHARS ? null : style;
        } catch (Exception e) {
            Log.w(TAG, "notice style: " + e);
            return null;
        } finally {
            if (Build.VERSION.SDK_INT >= 24) {
                client.close();
            } else {
                client.release();
            }
        }
    }
}

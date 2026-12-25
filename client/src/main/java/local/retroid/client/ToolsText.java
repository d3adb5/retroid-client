package local.retroid.client;

import android.content.ContentProviderClient;
import android.content.Context;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;

/** One text asked of a Retroid Tools provider. */
final class ToolsText {
    /** Longer replies are refused. */
    static final int MAX_CHARS = 16 * 1024;
    private static final String TAG = "RetroidClient";

    private ToolsText() {}

    /** The reply's {@code key}, or null: no such provider, no permission, a method it doesn't know, a failure. */
    @SuppressWarnings("deprecation")
    static String read(Context context, String authority, String method, String key) {
        ContentProviderClient client;
        try {
            client = context.getContentResolver().acquireUnstableContentProviderClient(authority);
        } catch (SecurityException e) {
            return null;
        }
        if (client == null) {
            return null;
        }
        try {
            Bundle reply = client.call(method, null, null);
            String text = reply == null ? null : reply.getString(key);
            return text == null || text.length() > MAX_CHARS ? null : text;
        } catch (Exception e) {
            Log.w(TAG, method + ": " + e);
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

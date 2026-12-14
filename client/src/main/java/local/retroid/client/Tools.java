package local.retroid.client;

import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Message;

/** Retroid Tools on this device: its package, and whether a message came from it. */
public final class Tools {
    public static final String PACKAGE = "local.retroid.tools";

    private Tools() {}

    /**
     * Whether {@code message} was sent by Retroid Tools. The binding permission already keeps other apps out; this
     * costs a lookup. Before Android 5.1 (no sending uid) the permission alone decides.
     */
    public static boolean sent(Context context, Message message) {
        if (Build.VERSION.SDK_INT < 22) {
            return true;
        }
        try {
            return message.sendingUid == context.getPackageManager().getApplicationInfo(PACKAGE, 0).uid;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }
}

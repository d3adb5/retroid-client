package local.retroid.client;

import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import local.retroid.client.protocol.Capabilities;

/** What another app declares (docs/CAPABILITIES.md); none when it isn't installed or visible. */
public final class PeerCapabilities {
    private PeerCapabilities() {}

    @SuppressWarnings("deprecation")
    public static Capabilities of(PackageManager pm, String pkg) {
        try {
            return of(pm.getApplicationInfo(pkg, PackageManager.GET_META_DATA));
        } catch (PackageManager.NameNotFoundException | RuntimeException e) {
            return Capabilities.none();
        }
    }

    public static Capabilities of(ApplicationInfo info) {
        // Every value has a letter, so Android keeps it a string.
        return Capabilities.parse(info == null || info.metaData == null ? null
                : info.metaData.getString(Capabilities.META_DATA));
    }
}

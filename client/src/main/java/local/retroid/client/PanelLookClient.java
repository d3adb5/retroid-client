package local.retroid.client;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import local.retroid.client.protocol.Capabilities;
import local.retroid.client.protocol.PanelLook;

/**
 * Reads the Quick Panel's look from Retroid Tools (docs/PANEL_LOOK.md); needs the SESSIONS permission and Retroid Tools
 * in the app's queries.
 */
public final class PanelLookClient {
    public enum Peer {
        /** Not installed (or not visible to the app). */
        ABSENT,
        /** Installed, without the capability panel-look: an older one. */
        OLDER,
        /** Answers {@link #read}. */
        READY
    }

    private PanelLookClient() {}

    /** Which Retroid Tools there is, to say why the look can't be followed. */
    @SuppressWarnings("deprecation")
    public static Peer peer(Context context) {
        ApplicationInfo tools;
        try {
            tools = context.getPackageManager().getApplicationInfo(Tools.PACKAGE, PackageManager.GET_META_DATA);
        } catch (PackageManager.NameNotFoundException | RuntimeException e) {
            return Peer.ABSENT;
        }
        return PeerCapabilities.of(tools).has(Capabilities.PANEL_LOOK, 1) ? Peer.READY : Peer.OLDER;
    }

    /**
     * The look as it is now, or null: no {@link Peer#READY} Retroid Tools (it isn't asked), no permission, a failure.
     * Blocking, and may start Retroid Tools' process: call off the main thread.
     */
    public static PanelLook read(Context context) {
        if (peer(context) != Peer.READY) {
            return null;
        }
        String text = ToolsText.read(context, PanelLook.AUTHORITY, PanelLook.METHOD, PanelLook.KEY_LOOK);
        PanelLook look = text == null ? null : PanelLook.parse(text);
        return look == null || look.isEmpty() ? null : look;
    }
}

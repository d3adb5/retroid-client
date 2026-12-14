package local.retroid.client;

import static local.retroid.client.protocol.TabProtocol.*;

import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Messenger;
import android.os.RemoteException;
import android.util.Log;
import java.util.HashMap;
import java.util.Map;
import local.retroid.client.protocol.MapSink;
import local.retroid.client.protocol.panel.Content;
import local.retroid.client.protocol.panel.PanelEvent;

/**
 * A Quick Panel tab (docs/PANEL_TABS.md): declare the subclass as an exported service with the action PANEL_TAB and
 * the permission BIND_PANEL_TAB. The panel binds it, SHOWs it, sends EVENTs and HIDEs it; this class answers SHOW
 * with {@link #build()} and sends it again on {@link #invalidate()} while shown, only when it changed or an EVENT
 * came since (the panel already shows the user's change: only a CONTENT can take it back). Every callback runs on
 * the main thread. A panel older than {@link Content#MIN_VERSION} gets {@link Content#outdated()}.
 */
public abstract class PanelTabService extends Service {
    private static final String TAG = "RetroidClient";
    private static final Map<Class<?>, Icons> ICONS = new HashMap<>();

    private final Handler handler = new Handler(Looper.getMainLooper(), new Handler.Callback() {
        @Override
        public boolean handleMessage(Message message) {
            handle(message);
            return true;
        }
    });
    private final Messenger messenger = new Messenger(handler);
    private final Runnable send = new Runnable() {
        @Override
        public void run() {
            sendNow();
        }
    };
    private Messenger panel;
    private int version;
    private boolean statusLine = true;
    private boolean iconsSent;
    private Map<String, Object> last;

    /** The whole content now (called on the main thread, while shown). */
    protected abstract Content build();

    /** The user acted on a control: call {@link #invalidate()}, also when nothing changed (the panel shows it did). */
    protected abstract void onEvent(PanelEvent event);

    /** The tab came into view (also when SHOW comes again for a status line turned on or off). */
    protected void onShown() {}

    /** Out of view: another tab, the panel closed, or Retroid Tools gone. */
    protected void onHidden() {}

    /** The tab's icons, made once per process; null for none. */
    protected Icons icons() {
        return null;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return messenger.getBinder();
    }

    @Override
    public boolean onUnbind(Intent intent) {
        hide();
        return false;
    }

    @Override
    public void onDestroy() {
        hide();
        super.onDestroy();
    }

    /** Sends the content soon if it changed, or once after an EVENT; from any thread, several calls make one send. */
    protected final void invalidate() {
        handler.removeCallbacks(send);
        handler.post(send);
    }

    /** The panel's protocol version, as SHOW said (0 before). */
    protected final int version() {
        return version;
    }

    /** Whether the tab's status line shows (else put its facts in the rows). */
    protected final boolean statusLine() {
        return statusLine;
    }

    protected final boolean isShown() {
        return panel != null;
    }

    /** The main thread's handler this service runs on. */
    protected final Handler handler() {
        return handler;
    }

    /**
     * Has the panel start {@code intent} (one of this app's activities) as itself and, if {@code close}, close.
     * Only in answer to an EVENT, within 10 s; false if not shown.
     */
    protected final boolean launch(PendingIntent intent, boolean close) {
        if (panel == null) {
            return false;
        }
        Bundle data = new Bundle();
        data.putParcelable(KEY_INTENT, intent);
        data.putBoolean(KEY_CLOSE, close);
        return deliver(MSG_LAUNCH, data);
    }

    private void handle(Message message) {
        if (!Tools.sent(this, message)) {
            return;
        }
        Bundle data = message.getData();
        switch (message.what) {
            case MSG_SHOW:
                panel = message.replyTo;
                version = data.getInt(KEY_VERSION, 1);
                statusLine = data.getBoolean(KEY_STATUS_LINE, true);
                iconsSent = false;
                last = null;
                handler.removeCallbacks(send);
                onShown();
                sendNow();
                break;
            case MSG_EVENT:
                if (version == 0 || version >= Content.MIN_VERSION) { // a panel too old gets no rows to act on
                    last = null; // the panel changed its own row: the next content goes out even if equal
                    onEvent(PanelEvent.from(BundleSink.map(data)));
                }
                break;
            case MSG_HIDE:
                hide();
                break;
            default:
                break;
        }
    }

    private void hide() {
        handler.removeCallbacks(send);
        if (panel != null) {
            panel = null;
            onHidden();
        }
    }

    private void sendNow() {
        if (panel == null) {
            return;
        }
        Content content = version >= Content.MIN_VERSION ? build() : Content.outdated();
        Map<String, Object> now = MapSink.of(content);
        if (iconsSent && MapSink.same(now, last)) {
            return;
        }
        Bundle data = BundleSink.bundle(content);
        if (!iconsSent) {
            Icons icons = version >= Content.MIN_VERSION ? icons(getClass()) : null;
            if (icons != null) {
                icons.writeTo(data);
            }
            iconsSent = true;
        }
        if (deliver(MSG_CONTENT, data)) {
            last = now;
        }
    }

    private Icons icons(Class<?> owner) {
        synchronized (ICONS) {
            if (!ICONS.containsKey(owner)) {
                ICONS.put(owner, icons());
            }
            return ICONS.get(owner);
        }
    }

    private boolean deliver(int what, Bundle data) {
        Message message = Message.obtain(null, what);
        message.setData(data);
        try {
            panel.send(message);
            return true;
        } catch (RemoteException e) {
            Log.i(TAG, "panel gone");
            hide();
            return false;
        }
    }
}

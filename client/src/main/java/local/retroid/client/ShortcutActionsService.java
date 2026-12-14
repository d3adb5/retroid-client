package local.retroid.client;

import static local.retroid.client.protocol.ActionProtocol.*;

import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Messenger;
import android.os.RemoteException;
import android.util.Log;
import java.util.List;
import local.retroid.client.protocol.Fields;
import local.retroid.client.protocol.actions.ActionSpec;
import local.retroid.client.protocol.actions.Done;
import local.retroid.client.protocol.actions.Run;

/**
 * Shortcut actions for Retroid Tools (docs/SHORTCUT_ACTIONS.md): declare the subclass as an exported service with the
 * action SHORTCUT_ACTIONS and the permission BIND_SHORTCUT_ACTIONS. LIST is answered with {@link #actions()} (no
 * ranges below version 3), RUN with {@link #run} (run even if no reply is wanted); both on the main thread.
 */
public abstract class ShortcutActionsService extends Service {
    private static final String TAG = "RetroidClient";

    private final Messenger messenger = new Messenger(new Handler(Looper.getMainLooper(), new Handler.Callback() {
        @Override
        public boolean handleMessage(Message message) {
            handle(message);
            return true;
        }
    }));

    /** Every action, in order, with its state now. */
    protected abstract List<ActionSpec> actions();

    /** Runs one; null answers it failed. */
    protected abstract Done run(Run run);

    /** Tells Retroid Tools a listed state changed other than by RUN (version 3): it lists again. */
    public static void notifyChanged(Context context) {
        context.sendBroadcast(new Intent(CHANGED).setPackage(Tools.PACKAGE)
                .putExtra(EXTRA_PACKAGE, context.getPackageName()));
    }

    @Override
    public IBinder onBind(Intent intent) {
        return messenger.getBinder();
    }

    private void handle(Message message) {
        if (!Tools.sent(this, message)) {
            return;
        }
        Bundle data = message.getData();
        int what;
        Bundle reply;
        if (message.what == MSG_LIST) {
            List<ActionSpec> specs = ActionSpec.forVersion(actions(), data.getInt(KEY_VERSION, 1));
            reply = BundleSink.bundle(new Fields().putChildren(KEY_ACTIONS, specs));
            what = MSG_ACTIONS;
        } else if (message.what == MSG_RUN) {
            Run run = Run.from(BundleSink.map(data));
            Done done = run(run);
            reply = BundleSink.bundle(done != null ? done : Done.failed(run.id));
            what = MSG_DONE;
        } else {
            return;
        }
        if (message.replyTo == null) {
            return;
        }
        Message answer = Message.obtain(null, what);
        answer.setData(reply);
        try {
            message.replyTo.send(answer);
        } catch (RemoteException e) {
            Log.w(TAG, "Retroid Tools went away", e);
        }
    }
}

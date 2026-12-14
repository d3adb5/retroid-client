package local.retroid.client;

import static local.retroid.client.protocol.SessionProtocol.*;

import android.content.BroadcastReceiver;
import android.content.ContentProviderClient;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Binder;
import android.os.Build;
import android.os.Bundle;
import android.os.IBinder;
import android.os.RemoteException;
import android.util.Log;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import local.retroid.client.protocol.sessions.SessionState;

/**
 * Tells Retroid Tools what is happening in this app (docs/SESSIONS.md). One sending thread keeps calls in order; open
 * sessions are sent again when Retroid Tools asks (RESYNC) or its process dies (its token). Nothing waits for it:
 * without Retroid Tools, or while it isn't listening, calls are dropped and the app works as alone.
 */
public final class SessionAnnouncer {
    private static final String TAG = "RetroidClient";

    /** Sleep mode starts (Wi-Fi may go next): end what shouldn't go on. Called on the sending thread. */
    public interface SleepListener {
        void onSleep(Map<String, Map<String, Object>> open);
    }

    private static SessionAnnouncer instance;

    private final Context app;
    private final ExecutorService sender = Executors.newSingleThreadExecutor();
    /** This process's token: Retroid Tools closes our sessions when it dies. */
    private final Binder token = new Binder();
    // Sending thread only.
    private final Map<String, Map<String, Object>> open = new LinkedHashMap<>();
    /** Sessions whose last set was refused or failed: the same state again is sent again. */
    private final Set<String> unsent = new HashSet<>();
    private long seq;
    private IBinder toolsToken;
    private boolean listening;
    private boolean listeningSleep;
    private volatile SleepListener sleepListener;

    private final IBinder.DeathRecipient toolsDied = new IBinder.DeathRecipient() {
        @Override
        public void binderDied() {
            sender.execute(new Runnable() {
                @Override
                public void run() {
                    toolsToken = null;
                    resendAll("Retroid Tools' process died");
                }
            });
        }
    };

    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, final Intent intent) {
            sender.execute(new Runnable() {
                @Override
                public void run() {
                    if (ACTION_SLEEP.equals(intent.getAction())) {
                        sleep();
                    } else {
                        resendAll("asked by Retroid Tools");
                    }
                }
            });
        }
    };

    private SessionAnnouncer(Context context) {
        app = context.getApplicationContext();
    }

    public static synchronized SessionAnnouncer get(Context context) {
        if (instance == null) {
            instance = new SessionAnnouncer(context);
        }
        return instance;
    }

    /** While set, SLEEP is received too (only while a session is open); null: not. */
    public void setSleepListener(final SleepListener listener) {
        sleepListener = listener;
        sender.execute(new Runnable() {
            @Override
            public void run() {
                listen();
            }
        });
    }

    public void set(String id, SessionState state) {
        set(id, state.toMap());
    }

    /** As {@link #set(String, Map)}, from a Bundle of Strings, Booleans, Integers, Longs and Floats. */
    public void set(String id, Bundle state) {
        set(id, BundleSink.map(state));
    }

    /**
     * Opens session {@code id} or replaces its whole state (Strings, Booleans, Integers, Longs, Floats, Doubles; other
     * values are left out). The same state again sends nothing, unless the last send was refused or failed.
     */
    public void set(final String id, Map<String, ?> state) {
        Map<String, Object> sendable = new LinkedHashMap<>();
        for (Map.Entry<String, ?> e : state.entrySet()) {
            Object value = e.getValue();
            if (value instanceof String || value instanceof Boolean || value instanceof Integer
                    || value instanceof Long || value instanceof Float || value instanceof Double) {
                sendable.put(e.getKey(), value);
            } else if (value != null) {
                Log.w(TAG, id + ": " + e.getKey() + " left out (" + value.getClass().getName() + ")");
            }
        }
        final Map<String, Object> copy = Collections.unmodifiableMap(sendable);
        sender.execute(new Runnable() {
            @Override
            public void run() {
                if (copy.equals(open.get(id)) && !unsent.contains(id)) {
                    return;
                }
                open.put(id, copy);
                listen();
                send(METHOD_SET, id, SessionState.setExtras(copy, ++seq));
            }
        });
    }

    public void close(final String id) {
        sender.execute(new Runnable() {
            @Override
            public void run() {
                if (open.remove(id) != null) {
                    send(METHOD_CLOSE, id, SessionState.closeExtras(++seq));
                }
                unsent.remove(id);
                listen();
            }
        });
    }

    private void sleep() {
        SleepListener listener = sleepListener;
        Log.i(TAG, "sleep mode starts");
        if (listener != null) {
            listener.onSleep(Collections.unmodifiableMap(new LinkedHashMap<>(open)));
        }
    }

    private void resendAll(String why) {
        if (!open.isEmpty()) {
            Log.i(TAG, why + ": sending " + open.size() + " sessions again");
        }
        List<Map.Entry<String, Map<String, Object>>> all = new ArrayList<>(open.entrySet());
        for (Map.Entry<String, Map<String, Object>> e : all) {
            send(METHOD_SET, e.getKey(), SessionState.setExtras(e.getValue(), ++seq));
        }
    }

    // RESYNC (and SLEEP with a listener) only while a session is open: registered in code, never in the manifest.
    private void listen() {
        boolean want = !open.isEmpty();
        boolean wantSleep = want && sleepListener != null;
        if (want == listening && wantSleep == listeningSleep) {
            return;
        }
        if (listening) {
            app.unregisterReceiver(receiver);
        }
        if (want) {
            IntentFilter filter = new IntentFilter(ACTION_RESYNC);
            if (wantSleep) {
                filter.addAction(ACTION_SLEEP);
            }
            if (Build.VERSION.SDK_INT >= 33) {
                app.registerReceiver(receiver, filter, PERMISSION_HOST, null, Context.RECEIVER_EXPORTED);
            } else {
                app.registerReceiver(receiver, filter, PERMISSION_HOST, null);
            }
        }
        listening = want;
        listeningSleep = wantSleep;
    }

    private void send(String method, String id, Map<String, Object> extras) {
        Bundle call = new Bundle();
        for (Map.Entry<String, Object> e : extras.entrySet()) {
            put(call, e.getKey(), e.getValue());
        }
        call.putBinder(KEY_TOKEN, token);
        unsent.remove(id);
        ContentProviderClient client;
        try {
            // Unstable: Retroid Tools dying mid-call must not take this process down. Null: absent or not listening.
            client = app.getContentResolver().acquireUnstableContentProviderClient(AUTHORITY);
        } catch (SecurityException e) {
            return; // no SESSIONS permission
        }
        if (client == null) {
            return;
        }
        try {
            Bundle reply = client.call(method, id, call);
            if (reply != null && !reply.getBoolean(KEY_OK)) {
                Log.w(TAG, method + " " + id + " refused: " + reply.getString(KEY_ERROR));
                unsent.add(id);
            }
            watch(reply == null ? null : reply.getBinder(KEY_TOKEN));
        } catch (RemoteException | RuntimeException e) {
            Log.w(TAG, method + " " + id + ": " + e);
            unsent.add(id);
        } finally {
            release(client);
        }
    }

    @SuppressWarnings("deprecation")
    private static void release(ContentProviderClient client) {
        if (Build.VERSION.SDK_INT >= 24) {
            client.close();
        } else {
            client.release();
        }
    }

    private static void put(Bundle bundle, String key, Object value) {
        if (value instanceof String) {
            bundle.putString(key, (String) value);
        } else if (value instanceof Boolean) {
            bundle.putBoolean(key, (Boolean) value);
        } else if (value instanceof Integer) {
            bundle.putInt(key, (Integer) value);
        } else if (value instanceof Long) {
            bundle.putLong(key, (Long) value);
        } else if (value instanceof Float) {
            bundle.putFloat(key, (Float) value);
        } else if (value instanceof Double) {
            bundle.putDouble(key, (Double) value);
        }
    }

    private void watch(IBinder tools) {
        if (tools == null || tools == toolsToken) {
            return;
        }
        if (toolsToken != null) {
            toolsToken.unlinkToDeath(toolsDied, 0);
        }
        try {
            tools.linkToDeath(toolsDied, 0);
            toolsToken = tools;
        } catch (RemoteException e) {
            toolsToken = null; // already gone: its restart asks for our sessions
        }
    }
}

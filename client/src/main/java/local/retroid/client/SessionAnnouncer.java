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
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.RemoteException;
import android.util.Log;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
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

    /** Past Retroid Tools' one-second rate window. */
    private static final long RETRY_MS = 1500;

    private static SessionAnnouncer instance;

    private final Context app;
    // A plain executor: a task that throws (a listener's bug) ends the app as before, where a scheduled one hides it.
    private final ExecutorService sender = Executors.newSingleThreadExecutor();
    private final Handler timer = new Handler(Looper.getMainLooper());
    /** This process's token: Retroid Tools closes our sessions when it dies. */
    private final Binder token = new Binder();
    // Sending thread only.
    private final SessionBook book = new SessionBook(new SessionBook.Transport() {
        @Override
        public SessionBook.Sent send(String method, String id, Map<String, Object> extras) {
            return call(method, id, extras);
        }

        @Override
        public void listen(boolean resync, boolean sleep) {
            receive(resync, sleep);
        }

        @Override
        public void later(final Runnable retry) {
            timer.postDelayed(new Runnable() {
                @Override
                public void run() {
                    sender.execute(retry);
                }
            }, RETRY_MS);
        }
    });
    private IBinder toolsToken;
    private boolean receiving;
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
                book.listen(sleepListener != null);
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
     * values are left out). The same state again sends nothing, unless the last send was refused or failed. A refused
     * state is also sent once more by itself after 1.5 s.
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
                book.set(id, copy, sleepListener != null);
            }
        });
    }

    public void close(final String id) {
        sender.execute(new Runnable() {
            @Override
            public void run() {
                book.close(id, sleepListener != null);
            }
        });
    }

    private void sleep() {
        SleepListener listener = sleepListener;
        Log.i(TAG, "sleep mode starts");
        if (listener != null) {
            listener.onSleep(book.open());
        }
    }

    private void resendAll(String why) {
        int count = book.open().size();
        if (count > 0) {
            Log.i(TAG, why + ": sending " + count + " sessions again");
        }
        book.resendAll();
    }

    // Registered in code, never in the manifest.
    private void receive(boolean resync, boolean sleep) {
        if (receiving) {
            app.unregisterReceiver(receiver);
        }
        if (resync) {
            IntentFilter filter = new IntentFilter(ACTION_RESYNC);
            if (sleep) {
                filter.addAction(ACTION_SLEEP);
            }
            if (Build.VERSION.SDK_INT >= 33) {
                app.registerReceiver(receiver, filter, PERMISSION_HOST, null, Context.RECEIVER_EXPORTED);
            } else {
                app.registerReceiver(receiver, filter, PERMISSION_HOST, null);
            }
        }
        receiving = resync;
    }

    private SessionBook.Sent call(String method, String id, Map<String, Object> extras) {
        Bundle call = new Bundle();
        for (Map.Entry<String, Object> e : extras.entrySet()) {
            put(call, e.getKey(), e.getValue());
        }
        call.putBinder(KEY_TOKEN, token);
        ContentProviderClient client;
        try {
            // Unstable: Retroid Tools dying mid-call must not take this process down. Null: absent or not listening.
            client = app.getContentResolver().acquireUnstableContentProviderClient(AUTHORITY);
        } catch (SecurityException e) {
            return SessionBook.Sent.ABSENT; // no SESSIONS permission
        }
        if (client == null) {
            return SessionBook.Sent.ABSENT;
        }
        SessionBook.Sent sent = SessionBook.Sent.TAKEN;
        try {
            Bundle reply = client.call(method, id, call);
            if (reply != null && !reply.getBoolean(KEY_OK)) {
                Log.w(TAG, method + " " + id + " refused: " + reply.getString(KEY_ERROR));
                sent = SessionBook.Sent.REFUSED;
            }
            watch(reply == null ? null : reply.getBinder(KEY_TOKEN));
        } catch (RemoteException | RuntimeException e) {
            Log.w(TAG, method + " " + id + ": " + e);
            sent = SessionBook.Sent.FAILED;
        } finally {
            release(client);
        }
        return sent;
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

package local.retroid.client;

import static local.retroid.client.protocol.SessionProtocol.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import local.retroid.client.protocol.sessions.SessionState;

/**
 * {@link SessionAnnouncer}'s decisions, without Android: what is open, what must be sent again, the sequence. One
 * thread. Nothing here tries again by itself: every send answers a call from the app or from Retroid Tools.
 */
final class SessionBook {
    /** ABSENT: Retroid Tools isn't there or isn't listening; it asks for the open sessions when it is. */
    enum Sent { TAKEN, ABSENT, FAILED }

    interface Transport {
        /** One provider call; FAILED: refused, or the call broke. */
        Sent send(String method, String id, Map<String, Object> extras);

        /** Whether RESYNC, and with it SLEEP, should be received from now on; called on a change only. */
        void listen(boolean resync, boolean sleep);
    }

    private final Transport transport;
    private final Map<String, Map<String, Object>> open = new LinkedHashMap<>();
    /** Sessions whose last set was refused or failed: the same state again is sent again. */
    private final Set<String> unsent = new HashSet<>();
    private long seq;
    private boolean listening;
    private boolean listeningSleep;

    SessionBook(Transport transport) {
        this.transport = transport;
    }

    /** The open sessions and their states, a copy. */
    Map<String, Map<String, Object>> open() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(open));
    }

    /** {@code state} isn't changed afterwards; {@code wantsSleep}: as in {@link #listen}. */
    void set(String id, Map<String, Object> state, boolean wantsSleep) {
        if (state.equals(open.get(id)) && !unsent.contains(id)) {
            return;
        }
        open.put(id, state);
        listen(wantsSleep);
        send(id, state);
    }

    void close(String id, boolean wantsSleep) {
        if (open.remove(id) != null) {
            transport.send(METHOD_CLOSE, id, SessionState.closeExtras(++seq));
        }
        unsent.remove(id);
        listen(wantsSleep);
    }

    /** Retroid Tools asked (RESYNC) or its process died: every open session once more. */
    void resendAll() {
        List<Map.Entry<String, Map<String, Object>>> all = new ArrayList<>(open.entrySet());
        for (Map.Entry<String, Map<String, Object>> e : all) {
            send(e.getKey(), e.getValue());
        }
    }

    /** Broadcasts are received only while a session is open; SLEEP only if the app wants it. */
    void listen(boolean wantsSleep) {
        boolean want = !open.isEmpty();
        boolean sleep = want && wantsSleep;
        if (want == listening && sleep == listeningSleep) {
            return;
        }
        listening = want;
        listeningSleep = sleep;
        transport.listen(want, sleep);
    }

    private void send(String id, Map<String, Object> state) {
        if (transport.send(METHOD_SET, id, SessionState.setExtras(state, ++seq)) == Sent.FAILED) {
            unsent.add(id);
        } else {
            unsent.remove(id);
        }
    }
}

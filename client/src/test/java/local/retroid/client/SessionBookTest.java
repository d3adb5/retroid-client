package local.retroid.client;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import local.retroid.client.SessionBook.Sent;
import local.retroid.client.protocol.SessionProtocol;
import local.retroid.client.protocol.sessions.SessionState;
import org.junit.Test;

public class SessionBookTest {
    private static final Map<String, Object> LIVE = new SessionState("stream", "active").toMap();
    private static final Map<String, Object> PAUSED = new SessionState("stream", "paused").toMap();

    private final List<String> calls = new ArrayList<>();
    private final List<String> listens = new ArrayList<>();
    private Sent answer = Sent.TAKEN;

    private final SessionBook book = new SessionBook(new SessionBook.Transport() {
        @Override
        public Sent send(String method, String id, Map<String, Object> extras) {
            Object state = extras.get(SessionProtocol.KEY_STATE);
            calls.add(method + " " + id + " " + state + " " + extras.get(SessionProtocol.KEY_SEQ));
            assertEquals(SessionProtocol.VERSION, extras.get(SessionProtocol.KEY_VERSION));
            return answer;
        }

        @Override
        public void listen(boolean resync, boolean sleep) {
            listens.add(resync + " " + sleep);
        }
    });

    private void assertCalls(String... expected) {
        assertEquals(Arrays.asList(expected), calls);
        calls.clear();
    }

    @Test
    public void anEqualStateIsNotSentAgain() {
        book.set("a", LIVE, false);
        book.set("a", new SessionState("stream", "active").toMap(), false);
        assertCalls("set a active 1");
        book.set("a", PAUSED, false);
        assertCalls("set a paused 2");
    }

    @Test
    public void anEqualStateIsSentAgainAfterAFailedSendUntilTaken() {
        answer = Sent.FAILED;
        book.set("a", LIVE, false);
        book.set("a", LIVE, false);
        answer = Sent.TAKEN;
        book.set("a", LIVE, false);
        book.set("a", LIVE, false);
        assertCalls("set a active 1", "set a active 2", "set a active 3");
    }

    @Test
    public void retroidToolsDyingOrAskingSendsEveryOpenSessionOnceInOrder() {
        book.set("a", LIVE, false);
        book.set("b", LIVE, false);
        book.set("a", PAUSED, false);
        book.close("b", false);
        book.set("c", LIVE, false);
        calls.clear();
        book.resendAll();
        assertCalls("set a paused 6", "set c active 7");
        book.set("c", LIVE, false);
        assertCalls();
    }

    @Test
    public void aFailedResendIsMadeUpByTheNextSet() {
        book.set("a", LIVE, false);
        answer = Sent.FAILED;
        book.resendAll();
        answer = Sent.TAKEN;
        book.set("a", LIVE, false);
        assertCalls("set a active 1", "set a active 2", "set a active 3");
    }

    @Test
    public void closeSendsOnceAndForgets() {
        book.close("a", false);
        assertCalls();
        answer = Sent.FAILED;
        book.set("a", LIVE, false);
        book.close("a", false);
        book.close("a", false);
        assertCalls("set a active 1", "close a null 2");
        book.resendAll();
        assertCalls();
        assertTrue(book.open().isEmpty());
        answer = Sent.TAKEN;
        book.set("a", LIVE, false);
        assertCalls("set a active 3");
    }

    @Test
    public void withoutRetroidToolsEachStateIsTriedOnceThenKeptForItsReturn() {
        answer = Sent.ABSENT;
        book.set("a", LIVE, false);
        book.set("a", LIVE, false);
        assertCalls("set a active 1");
        book.resendAll();
        assertCalls("set a active 2");
        answer = Sent.TAKEN;
        book.resendAll();
        assertCalls("set a active 3");
    }

    @Test
    public void broadcastsAreReceivedOnlyWhileASessionIsOpen() {
        book.listen(true);
        assertEquals(Arrays.asList(), listens);
        book.set("a", LIVE, true);
        book.set("b", LIVE, true);
        book.listen(false);
        book.close("a", false);
        book.close("b", false);
        assertEquals(Arrays.asList("true true", "true false", "false false"), listens);
    }
}

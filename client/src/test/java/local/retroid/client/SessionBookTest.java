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
    private final List<Runnable> delayed = new ArrayList<>();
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

        @Override
        public void later(Runnable retry) {
            delayed.add(retry);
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

    /** The delay is over for every resend scheduled so far. */
    private void elapse() {
        List<Runnable> due = new ArrayList<>(delayed);
        delayed.clear();
        for (Runnable r : due) {
            r.run();
        }
    }

    @Test
    public void aRefusedStateArrivesOnceAfterTheDelay() {
        answer = Sent.REFUSED;
        book.set("a", LIVE, false);
        assertCalls("set a active 1");
        answer = Sent.TAKEN;
        elapse();
        assertCalls("set a active 2");
        book.set("a", LIVE, false);
        elapse();
        assertCalls();
    }

    @Test
    public void aStateRefusedEveryTimeIsResentOncePerChange() {
        answer = Sent.REFUSED;
        book.set("a", LIVE, false);
        book.set("a", LIVE, false);
        assertEquals(1, delayed.size());
        elapse();
        elapse();
        book.set("a", LIVE, false);
        elapse();
        assertCalls("set a active 1", "set a active 2", "set a active 3", "set a active 4");
        book.set("a", PAUSED, false);
        elapse();
        elapse();
        assertCalls("set a paused 5", "set a paused 6");
    }

    @Test
    public void aChangeDuringTheWaitLeavesOnlyItsOwnResend() {
        answer = Sent.REFUSED;
        book.set("a", LIVE, false);
        Runnable stale = delayed.remove(0);
        book.set("a", PAUSED, false);
        stale.run();
        answer = Sent.TAKEN;
        elapse();
        assertCalls("set a active 1", "set a paused 2", "set a paused 3");
    }

    @Test
    public void aCloseDuringTheWaitCancelsTheResend() {
        answer = Sent.REFUSED;
        book.set("a", LIVE, false);
        answer = Sent.TAKEN;
        book.close("a", false);
        elapse();
        assertCalls("set a active 1", "close a null 2");
    }

    @Test
    public void aRefusedResendOfAllIsRetriedToo() {
        book.set("a", LIVE, false);
        answer = Sent.REFUSED;
        book.resendAll();
        answer = Sent.TAKEN;
        elapse();
        assertCalls("set a active 1", "set a active 2", "set a active 3");
    }

    @Test
    public void aBrokenCallOrAnAbsentRetroidToolsSchedulesNothing() {
        answer = Sent.FAILED;
        book.set("a", LIVE, false);
        answer = Sent.ABSENT;
        book.set("b", LIVE, false);
        assertTrue(delayed.isEmpty());
        answer = Sent.REFUSED;
        book.set("c", LIVE, false);
        answer = Sent.ABSENT;
        elapse();
        assertTrue(delayed.isEmpty());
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

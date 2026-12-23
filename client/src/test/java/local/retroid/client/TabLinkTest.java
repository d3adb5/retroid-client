package local.retroid.client;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import local.retroid.client.TabLink.Sent;
import local.retroid.client.protocol.MapSink;
import local.retroid.client.protocol.panel.Content;
import local.retroid.client.protocol.panel.Item;
import org.junit.Test;

public class TabLinkTest {
    private static final String ERROR = MapSink.render(MapSink.of(TabLink.tooLarge()));

    /** A tab with one text row; contents over {@code limit} characters are refused as Binder would. */
    private static final class Fake implements TabLink.Host<String> {
        final List<String> sent = new ArrayList<>();
        final TabLink<String> link = new TabLink<>(this);
        String row = "a";
        int limit = 200;
        boolean gone;
        int attempts;
        int hidden;

        @Override
        public Content build() {
            return content(row);
        }

        @Override
        public Sent send(String panel, Content content, boolean withIcons) {
            attempts++;
            String text = MapSink.render(MapSink.of(content));
            if (gone) {
                return Sent.GONE;
            }
            if (text.length() > limit) {
                return Sent.TOO_LARGE;
            }
            sent.add((withIcons ? "icons " : "") + text);
            return Sent.OK;
        }

        @Override
        public void hidden() {
            assertNull(link.panel());
            hidden++;
        }

        Fake show(int version) {
            link.show("panel", version);
            link.send();
            return this;
        }

        void send(String text) {
            row = text;
            link.send();
        }
    }

    private static Content content(String row) {
        return new Content().items(Collections.singletonList(Item.text("t", row)));
    }

    private static String text(String row) {
        return MapSink.render(MapSink.of(content(row)));
    }

    private static String large(char c) {
        char[] chars = new char[500];
        Arrays.fill(chars, c);
        return new String(chars);
    }

    @Test
    public void equalContentIsSkippedUntilAnEventOrAShow() {
        Fake tab = new Fake().show(13);
        tab.link.send();
        assertEquals(Arrays.asList("icons " + text("a")), tab.sent);
        assertTrue(tab.link.event());
        tab.link.send();
        tab.send("b");
        tab.show(13);
        assertEquals(Arrays.asList("icons " + text("a"), text("a"), text("b"), "icons " + text("b")), tab.sent);
    }

    @Test
    public void nothingIsSentWhileNotShown() {
        Fake tab = new Fake();
        tab.link.send();
        tab.link.hide();
        assertEquals(0, tab.hidden);
        tab.show(13);
        tab.link.hide();
        tab.link.hide();
        tab.send("b");
        assertEquals(1, tab.attempts);
        assertEquals(1, tab.hidden);
    }

    @Test
    public void anOldPanelGetsTheUpdateRowOnceAndItsEventsAreDropped() {
        Fake tab = new Fake().show(12);
        assertFalse(tab.link.event());
        tab.send("b");
        assertEquals(Arrays.asList(MapSink.render(MapSink.of(Content.outdated()))), tab.sent);
    }

    @Test
    public void aPanelGoneHidesOnceAndNothingFollows() {
        Fake tab = new Fake().show(13);
        tab.gone = true;
        tab.send("b");
        tab.send("c");
        assertEquals(2, tab.attempts);
        assertEquals(1, tab.hidden);
        assertNull(tab.link.panel());
    }

    @Test
    public void oversizedContentShowsTheErrorAndTheTabStaysAlive() {
        Fake tab = new Fake().show(13);
        tab.send(large('x'));
        assertEquals("panel", tab.link.panel());
        assertEquals(0, tab.hidden);
        tab.send("a"); // what the panel had before the error: goes out again
        assertEquals(Arrays.asList("icons " + text("a"), ERROR, text("a")), tab.sent);
    }

    @Test
    public void oversizedContentIsNotTriedAgainWhileEqual() {
        Fake tab = new Fake().show(13);
        tab.send(large('x'));
        assertEquals(3, tab.attempts); // "a", the large one, the error
        tab.link.send();
        assertEquals(3, tab.attempts);
        tab.send(large('y')); // another too large: tried, the error already shows
        assertEquals(4, tab.attempts);
        tab.link.event();
        tab.link.send(); // after an EVENT the panel gets its answer
        assertEquals(Arrays.asList("icons " + text("a"), ERROR, ERROR), tab.sent);
    }

    @Test
    public void iconsOfARefusedFirstContentGoWithTheNext() {
        Fake tab = new Fake();
        tab.row = large('x');
        tab.show(13);
        tab.send("a");
        tab.send("b");
        assertEquals(Arrays.asList(ERROR, "icons " + text("a"), text("b")), tab.sent);
    }

    @Test
    public void anErrorThatFailsTooEndsThere() {
        Fake tab = new Fake();
        tab.limit = 0;
        tab.show(13);
        assertEquals(2, tab.attempts);
        assertEquals("panel", tab.link.panel());
    }
}

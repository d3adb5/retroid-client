package local.retroid.client;

import java.util.Collections;
import java.util.Map;
import local.retroid.client.protocol.MapSink;
import local.retroid.client.protocol.panel.Content;
import local.retroid.client.protocol.panel.Item;

/**
 * What {@link PanelTabService} sends and when, without Android (one thread; P: how the panel is reached). Nothing here
 * tries again by itself: every send answers a SHOW or an invalidate().
 */
final class TabLink<P> {
    enum Sent { OK, TOO_LARGE, GONE }

    interface Host<P> {
        Content build();

        /** {@code withIcons}: the tab's icons go along. */
        Sent send(P panel, Content content, boolean withIcons);

        void hidden();
    }

    private final Host<P> host;
    private P panel;
    private int version;
    private boolean iconsSent;
    /** The last content sent or refused as too large; null: the next goes out whatever it is. */
    private Map<String, Object> last;
    /** The panel shows {@link #tooLarge()}. */
    private boolean errorShown;

    TabLink(Host<P> host) {
        this.host = host;
    }

    /** The panel while the tab is shown, else null. */
    P panel() {
        return panel;
    }

    int version() {
        return version;
    }

    /** SHOW, also again while shown: the next send is a whole one, icons too. */
    void show(P from, int panelVersion) {
        panel = from;
        version = panelVersion;
        iconsSent = false;
        forget();
    }

    /** An EVENT; false if it isn't for the tab (a panel too old got no rows to act on). */
    boolean event() {
        if (version != 0 && version < Content.MIN_VERSION) {
            return false;
        }
        forget(); // the panel changed its own row: the next content goes out even if equal
        return true;
    }

    void hide() {
        if (panel != null) {
            panel = null;
            host.hidden();
        }
    }

    void send() {
        if (panel == null) {
            return;
        }
        boolean current = version >= Content.MIN_VERSION;
        Content content = current ? host.build() : Content.outdated();
        Map<String, Object> now = MapSink.of(content);
        if (MapSink.same(now, last)) {
            return;
        }
        Sent sent = host.send(panel, content, current && !iconsSent);
        if (sent == Sent.OK) {
            iconsSent = true;
            errorShown = false;
        } else if (sent == Sent.TOO_LARGE && !errorShown) {
            sent = host.send(panel, tooLarge(), false);
            errorShown = sent == Sent.OK;
        }
        if (sent == Sent.GONE) {
            hide();
        } else {
            last = now; // a refused one too: the same again would be refused again
        }
    }

    /** What the panel gets for a content Binder refuses: one text row. */
    static Content tooLarge() {
        return new Content().items(Collections.singletonList(Item.text(null, "This tab has too much to show")));
    }

    private void forget() {
        last = null;
        errorShown = false;
    }
}

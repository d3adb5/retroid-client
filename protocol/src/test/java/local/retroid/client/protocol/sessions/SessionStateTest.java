package local.retroid.client.protocol.sessions;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import java.util.Map;
import local.retroid.client.protocol.MapSink;
import org.junit.Test;

public class SessionStateTest {
    @Test
    public void stateAndExtras() {
        SessionState state = new SessionState("watch", "active").title("Lobby").audio(true).background(false)
                .mic("off").fps(59.5f).put("channel", "c").put("floating", true).put("gone", "x").put("gone", null);
        assertEquals("{audio: true, background: false, channel: \"c\", floating: true, fps: 59.5, kind: \"watch\", "
                + "mic: \"off\", state: \"active\", title: \"Lobby\"}", MapSink.render(state.toMap()));
        Map<String, Object> set = SessionState.setExtras(state.toMap(), 7);
        assertEquals(Long.valueOf(7), set.get("seq"));
        assertEquals(Integer.valueOf(1), set.get("version"));
        assertEquals("{seq: 1L, version: 1}", MapSink.render(SessionState.closeExtras(1)));
        assertFalse(set.containsKey("token"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void refusesOtherTypes() {
        new SessionState("voice", "active").put("x", new Object());
    }
}

package local.retroid.client.protocol.panel;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.HashMap;
import java.util.Map;
import org.junit.Test;

public class PanelEventTest {
    private static Map<String, Object> data(Object... pairs) {
        Map<String, Object> map = new HashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            map.put((String) pairs[i], pairs[i + 1]);
        }
        return map;
    }

    @Test
    public void readsEachKind() {
        PanelEvent press = PanelEvent.from(data("id", "mute"));
        assertEquals("mute", press.id);
        assertTrue(press.isPress());
        PanelEvent sw = PanelEvent.from(data("id", "lights", "checked", false));
        assertEquals(Boolean.FALSE, sw.checked);
        assertFalse(sw.isPress());
        assertEquals(Integer.valueOf(30), PanelEvent.from(data("id", "l", "value", 30)).value);
        assertEquals(Integer.valueOf(2), PanelEvent.from(data("id", "c", "selected", 2)).selected);
        PanelEvent input = PanelEvent.from(data("id", "q", "text", "ab", "action", "change"));
        assertEquals("ab", input.text);
        assertTrue(input.hasAction("change"));
        assertFalse(input.hasAction("done"));
        assertTrue(PanelEvent.from(data("id", "m", "action", "open")).hasAction("open"));
    }

    @Test
    public void wrongTypesAreAbsent() {
        PanelEvent e = PanelEvent.from(data("checked", "yes", "value", "3", "selected", 2L, "action", 1));
        assertEquals("", e.id);
        assertNull(e.checked);
        assertNull(e.value);
        assertNull(e.selected);
        assertNull(e.action);
        assertTrue(e.isPress());
        assertEquals("PanelEvent{}", e.toString());
    }
}

package local.retroid.client.protocol.actions;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import local.retroid.client.protocol.ActionProtocol;
import local.retroid.client.protocol.MapSink;
import local.retroid.client.protocol.Writable;
import org.junit.Test;

public class ActionsTest {
    private static String map(Writable w) {
        return MapSink.render(MapSink.of(w));
    }

    private static Map<String, Object> data(Object... pairs) {
        Map<String, Object> map = new HashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            map.put((String) pairs[i], pairs[i + 1]);
        }
        return map;
    }

    @Test
    public void specs() {
        assertEquals("{id: \"count\", label: \"Count\", summary: \"Says how often\"}",
                map(ActionSpec.action("count", "Count").summary("Says how often")));
        assertEquals("{enabled: false, id: \"mic\", label: \"Mic\", on: true}",
                map(ActionSpec.toggle("mic", "Mic", true).enabled(false)));
        assertEquals("{id: \"echo\", kind: \"choice\", label: \"Echo\", options: [{label: \"Off\", value: \"off\"}, "
                + "{label: \"WebRTC\", value: \"webrtc\"}], value: \"off\"}", map(ActionSpec.choice("echo", "Echo",
                Arrays.asList(new ActionSpec.Option("off", "Off"), new ActionSpec.Option("webrtc", "WebRTC")),
                "off")));
        assertEquals("{id: \"boost\", kind: \"range\", label: \"Boost\", max: 36, min: 0, step: 1, unit: \"dB\", "
                + "value: 12}", map(ActionSpec.range("boost", "Boost", 0, 36, 1, 12).unit("dB")));
        assertEquals(ActionProtocol.KIND_TOGGLE, ActionSpec.toggle("t", "T", false).kind());
    }

    @Test
    public void rangesOnlyFromVersion3() {
        List<ActionSpec> all = Arrays.asList(ActionSpec.action("a", "A"), ActionSpec.range("r", "R", 0, 9, 1, 0),
                ActionSpec.toggle("t", "T", true));
        assertEquals(2, ActionSpec.forVersion(all, 1).size());
        assertEquals(2, ActionSpec.forVersion(all, 2).size());
        assertEquals(3, ActionSpec.forVersion(all, 3).size());
        assertEquals("t", MapSink.of(ActionSpec.forVersion(all, 2).get(1)).get("id"));
    }

    @Test
    public void runs() {
        Run run = Run.from(data("version", 3, "id", "mic", "app", "com.x", "toast", true, "on", false));
        assertEquals(3, run.version);
        assertEquals("mic", run.id);
        assertEquals("com.x", run.app);
        assertTrue(run.toast);
        assertFalse(run.toggled(false));
        Run bare = Run.from(data("id", "mic"));
        assertEquals(1, bare.version);
        assertNull(bare.app);
        assertFalse(bare.toast);
        assertTrue(bare.toggled(false));
        assertFalse(bare.hasValue);
        List<String> values = Arrays.asList("off", "a", "b");
        assertEquals("a", bare.pick(values, "off"));
        assertEquals("off", bare.pick(values, "b"));
        assertEquals("off", bare.pick(values, "gone"));
        assertNull(bare.pick(Arrays.<String>asList(), "x"));
        assertEquals("b", Run.from(data("value", "b")).pick(values, "off"));
        assertNull(Run.from(data("value", "z")).pick(values, "off"));
        assertNull(Run.from(data("value", 3)).pick(values, "off"));
        assertEquals(Integer.valueOf(36), Run.from(data("value", 40)).clamped(0, 36));
        assertEquals(Integer.valueOf(0), Run.from(data("value", -1)).clamped(0, 36));
        assertNull(Run.from(data("value", "4")).clamped(0, 36));
    }

    @Test
    public void dones() {
        assertEquals("{id: \"count\", message: \"Pressed 1 time\"}", map(Done.of("count").message("Pressed 1 time")));
        assertEquals("{id: \"x\", ok: false}", map(Done.failed("x")));
        assertEquals("{id: null, ok: false}", map(Done.failed(null)));
        assertEquals("{id: \"mic\", message: \"On\", ok: true, on: true}",
                map(Done.of("mic").ok(true).on(true).message("On")));
        assertEquals("{id: \"e\", value: \"off\"}", map(Done.of("e").value("off")));
        assertEquals("{id: \"b\", value: 12}", map(Done.of("b").value(12)));
    }
}

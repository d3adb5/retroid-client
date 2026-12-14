package local.retroid.client.protocol;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import org.junit.Test;

public class MapSinkTest {
    @Test
    public void writesEveryType() {
        Fields f = new Fields().put("s", "x").put("i", 1).put("l", 2L).put("b", true)
                .putArray("a", new String[] {"p"}).putList("list", Arrays.asList("q"))
                .putChild("c", new Fields().put("k", "v"))
                .putChildren("cs", Arrays.asList(new Fields().put("n", 1), new Fields()));
        assertEquals("{a: array[\"p\"], b: true, c: {k: \"v\"}, cs: [{n: 1}, {}], i: 1, l: 2L, list: [\"q\"], "
                + "s: \"x\"}", MapSink.render(MapSink.of(f)));
        assertTrue(MapSink.of(f).get("a") instanceof String[]);
        assertEquals(Arrays.asList("s", "i", "l", "b", "a", "list", "c", "cs"),
                Arrays.asList(MapSink.of(f).keySet().toArray()));
        assertTrue(f.has("s"));
        assertEquals("x", f.get("s"));
        assertEquals(null, f.get("a"));
        assertFalse(f.remove("s").has("s"));
        assertFalse(new Fields().put("s", (String) null).has("s"));
    }

    @Test
    public void sameComparesArraysByContent() {
        Fields a = new Fields().putArray("o", new String[] {"x"}).putChildren("c",
                Collections.singletonList(new Fields().putArray("o", new String[] {"y"})));
        Fields b = new Fields().putArray("o", new String[] {"x"}).putChildren("c",
                Collections.singletonList(new Fields().putArray("o", new String[] {"y"})));
        Fields c = new Fields().putArray("o", new String[] {"x"}).putChildren("c",
                Collections.singletonList(new Fields().putArray("o", new String[] {"z"})));
        assertTrue(MapSink.same(MapSink.of(a), MapSink.of(b)));
        assertFalse(MapSink.same(MapSink.of(a), MapSink.of(c)));
        assertFalse(MapSink.same(MapSink.of(a), MapSink.of(new Fields())));
        assertFalse(MapSink.same(MapSink.of(a), null));
        assertTrue(MapSink.same(null, null));
        assertFalse(MapSink.same(Arrays.asList(1), Arrays.asList(1, 2)));
        assertFalse(MapSink.same(new Fields().put("a", 1), new Fields().put("a", 1))); // not maps: identity
    }

    @Test
    public void rendersEscapes() {
        assertEquals("\"a\\\"b\\\\c\"", MapSink.render("a\"b\\c"));
    }
}

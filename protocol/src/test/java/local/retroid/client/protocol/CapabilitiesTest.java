package local.retroid.client.protocol;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class CapabilitiesTest {
    @Test
    public void readsLevelsAndBareNames() {
        Capabilities c = Capabilities.parse(" sessions:1  netplay:2\tachievements ");
        assertEquals(1, c.level(Capabilities.SESSIONS));
        assertEquals(2, c.level(Capabilities.NETPLAY));
        assertEquals(1, c.level(Capabilities.ACHIEVEMENTS));
        assertTrue(c.has(Capabilities.NETPLAY, 2));
        assertFalse(c.has(Capabilities.NETPLAY, 3));
        assertEquals(0, c.level(Capabilities.LAUNCH_GAME));
        assertEquals("achievements:1 netplay:2 sessions:1", c.toString());
    }

    @Test
    public void ignoresWhatItDoesNotUnderstand() {
        Capabilities c = Capabilities.parse("ok:3 bad_name:1 zero:0 neg:-1 word:x empty: :2 Up:2 huge:99999999999 a:1:2");
        assertEquals("ok:3 up:2", c.toString());
        assertSame(Capabilities.none(), Capabilities.parse(null));
        assertSame(Capabilities.none(), Capabilities.parse("   "));
        assertSame(Capabilities.none(), Capabilities.parse("!!"));
        assertTrue(Capabilities.none().isEmpty());
        assertFalse(Capabilities.none().has(Capabilities.SESSIONS, 1));
    }

    @Test
    public void aNameTwiceKeepsItsHighestLevel() {
        assertEquals(3, Capabilities.parse("netplay:3 netplay:1").level(Capabilities.NETPLAY));
    }
}

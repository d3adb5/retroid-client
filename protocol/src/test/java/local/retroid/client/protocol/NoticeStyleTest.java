package local.retroid.client.protocol;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class NoticeStyleTest {
    @Test
    public void formatRoundTrips() {
        NoticeStyle style = new NoticeStyle(true, 0xFF101010, 80, 0xFFEEEEEE, 0xFFAAAAAA, 0xFF00FF00, 12, true, 15,
                16, 8, 6);
        String file = style.format();
        assertTrue(file.startsWith("# Retroid Tools notice style"));
        assertTrue(file.contains("background = #101010\n"));
        assertEquals(file, NoticeStyle.parse(file).format());
    }

    @Test
    public void readsAsAReaderShould() {
        NoticeStyle style = NoticeStyle.parse("version = 2\nenabled = \"true\"\naccent = \"#00ff00\"\ntext_sp = big\n"
                + "future_key = 1\n# comment\nno equals\n=x\npill = off\n");
        assertTrue(style.enabled);
        assertEquals(0xFF00FF00, style.accent);
        assertEquals(NoticeStyle.defaults().textSp, style.textSp);
        assertEquals(NoticeStyle.defaults().background, style.background);
        assertFalse(style.pill);
        assertFalse(NoticeStyle.parse("").enabled);
        assertEquals(NoticeStyle.defaults().accent, NoticeStyle.parse("accent = #12345").accent);
        assertEquals(100, new NoticeStyle(false, 0, 140, 0, 0, 0, 0, false, 0, 0, 0, 0).backgroundOpacity);
        assertEquals("content://local.retroid.tools.notice", "content://" + NoticeStyle.AUTHORITY);
    }
}

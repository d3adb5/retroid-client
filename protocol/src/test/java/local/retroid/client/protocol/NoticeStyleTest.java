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

    @Test
    public void boundedIsSafeToDraw() {
        NoticeStyle wild = NoticeStyle.parse("enabled = true\nbackground_opacity = 100\ntext_sp = 30\ncorner_dp = -4\n"
                + "padding_h_dp = 500\npadding_v_dp = 33\nelevation_dp = 99\n");
        assertEquals(30, wild.textSp);
        NoticeStyle s = wild.bounded();
        assertTrue(s.enabled);
        assertEquals(92, s.backgroundOpacity);
        assertEquals(15, s.textSp);
        assertEquals(0, s.cornerDp);
        assertEquals(48, s.paddingHDp);
        assertEquals(32, s.paddingVDp);
        assertEquals(24, s.elevationDp);
        assertEquals(0xEB2B2930, NoticeStyle.defaults().backgroundArgb()); // 92 % of 255 = 235
        assertEquals(NoticeStyle.defaults().format(), NoticeStyle.defaults().bounded().format());
    }
}

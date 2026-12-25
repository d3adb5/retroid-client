package local.retroid.client.protocol;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import local.retroid.client.protocol.PanelLook.Key;
import local.retroid.client.protocol.PanelLook.Kind;
import org.junit.Test;

public class PanelLookTest {
    /** PANEL_LOOK.md's example. */
    private static final String GOLDEN = "version = 1\n"
            + "background = #10242B\n"
            + "text = #E3F1F2\n"
            + "text_secondary = #A9C4C8\n"
            + "accent = #F2B66D\n"
            + "danger = #E53935\n"
            + "focus_ring = #F2B66D\n"
            + "opacity = 84\n"
            + "dim = 25\n"
            + "menu_corner_dp = 24\n"
            + "corner_dp = 24\n"
            + "field_corner_dp = 18\n"
            + "button_corner_dp = 20\n"
            + "focus_opacity = 26\n"
            + "focus_corner_dp = 14\n"
            + "title_sp = 17\n"
            + "enter_ms = 320\n"
            + "exit_ms = 220\n"
            + "easing = gentle\n"
            + "motion = true\n"
            + "page_enter_ms = 300\n"
            + "page_exit_ms = 240\n"
            + "page_shift_dp = 32\n"
            + "page_easing = emphasized\n";

    @Test
    public void readsAndWritesEveryKey() {
        PanelLook look = PanelLook.parse(GOLDEN);
        for (Key key : Key.values()) {
            assertTrue(key.id, look.has(key));
        }
        assertEquals(0xFF10242B, look.color(Key.BACKGROUND, 0));
        assertEquals(0xFFF2B66D, look.color(Key.FOCUS_RING, 0));
        assertEquals(84, look.number(Key.OPACITY, 100));
        assertEquals(24, look.number(Key.MENU_CORNER, 0));
        assertEquals(PanelLook.GENTLE, look.choice(Key.EASING, PanelLook.SHARP));
        assertEquals(PanelLook.EMPHASIZED, look.choice(Key.PAGE_EASING, PanelLook.SHARP));
        assertTrue(look.on(Key.MOTION, false));
        assertEquals(GOLDEN, look.format());
    }

    @Test
    public void aMissingValueIsTheAppsOwn() {
        PanelLook look = PanelLook.parse("version = 1\naccent = #00FF00\n");
        assertEquals(0xFF00FF00, look.color(Key.ACCENT, 1));
        assertEquals(0xFF1C1B1F, look.color(Key.BACKGROUND, 0xFF1C1B1F));
        assertEquals(45, look.number(Key.DIM, 45));
        assertTrue(look.on(Key.MOTION, true));
        assertFalse(look.on(Key.MOTION, false));
        assertEquals(PanelLook.SHARP, look.choice(Key.EASING, PanelLook.SHARP));
        assertFalse(look.has(Key.TITLE_SIZE));
        assertTrue(PanelLook.parse("").isEmpty());
        assertTrue(PanelLook.parse("version = 1\n").isEmpty());
    }

    @Test
    public void skipsWhatItCantRead() {
        PanelLook look = PanelLook.parse("# comment\nno equals\n= x\nversion = 9\nblur_dp = 24\nfuture = a = b\n"
                + "accent = #12345\ntext = #-12345\nbackground = red\nopacity = half\ndim =\nmotion = maybe\n"
                + "easing = bouncy\nenter_ms = 99999999999\n");
        assertTrue(look.format(), look.isEmpty());
    }

    @Test
    public void readsLeniently() {
        PanelLook look = PanelLook.parse("  Accent=#00ff00 \r\nmotion = FALSE\npage_easing = Sharp\ndim = 10\n"
                + "dim = 20\n");
        assertEquals("version = 1\naccent = #00FF00\ndim = 20\nmotion = false\npage_easing = sharp\n", look.format());
    }

    @Test
    public void staysWithinWhatCanBeDrawn() {
        PanelLook look = PanelLook.parse("opacity = 140\ndim = -5\nmenu_corner_dp = 900\ntitle_sp = 64\nenter_ms = -1\n"
                + "page_shift_dp = 5000\n");
        assertEquals(100, look.number(Key.OPACITY, 0));
        assertEquals(0, look.number(Key.DIM, 45));
        assertEquals(64, look.number(Key.MENU_CORNER, 0));
        assertEquals(22, look.number(Key.TITLE_SIZE, 16));
        assertEquals(0, look.number(Key.ENTER_MS, 220));
        assertEquals(400, look.number(Key.PAGE_SHIFT, 32));
        assertEquals(12, new PanelLook.Builder().number(Key.TITLE_SIZE, 6).build().number(Key.TITLE_SIZE, 16));
        assertEquals(0xFF102030, new PanelLook.Builder().color(Key.TEXT, 0x80102030).build().color(Key.TEXT, 0));
    }

    @Test
    public void aKeyIsReadAsItsKind() {
        PanelLook look = PanelLook.parse(GOLDEN);
        assertThrows(IllegalArgumentException.class, () -> look.number(Key.ACCENT, 0));
        assertThrows(IllegalArgumentException.class, () -> new PanelLook.Builder().choice(Key.EASING, "emphasized"));
    }

    /** Each key's row in the spec, with its range or options; and its example. */
    @Test
    public void theSpecListsEveryKey() throws Exception {
        String spec = new String(Files.readAllBytes(Paths.get("docs/PANEL_LOOK.md")), StandardCharsets.UTF_8);
        for (Key key : Key.values()) {
            String values = key.kind == Kind.COLOR ? "color" : key.kind == Kind.SWITCH ? "`true`, `false`"
                    : key.kind == Kind.NUMBER ? key.min + " to " + key.max
                    : "`" + String.join("`, `", key.options) + "`";
            assertTrue(key.id, spec.contains("| `" + key.id + "` | 1 | " + values + " |"));
        }
        assertTrue(spec.contains("```\n" + GOLDEN + "```"));
    }
}

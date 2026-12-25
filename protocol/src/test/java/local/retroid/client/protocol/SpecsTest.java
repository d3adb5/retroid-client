package local.retroid.client.protocol;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.Test;

/** The specs keep up with the code: every wire string and message code is in its spec, and so is the version. */
public class SpecsTest {
    // A fenced block, else a code span (which may wrap over a line).
    private static final Pattern CODE = Pattern.compile("(?s)```[^\n]*\n(.*?)```|`([^`]+)`");

    @Test
    public void tabs() throws Exception {
        spec("PANEL_TABS.md", TabProtocol.class);
        versions("docs/PANEL_TABS.md", TabProtocol.VERSION, "(?m)^Protocol version (\\d+):",
                "\\| 1 \\| SHOW \\| `version` \\(int: (\\d+)", "side for version (\\d+)");
    }

    @Test
    public void actions() throws Exception {
        spec("SHORTCUT_ACTIONS.md", ActionProtocol.class);
        versions("docs/SHORTCUT_ACTIONS.md", ActionProtocol.VERSION, "Protocol version (\\d+)",
                "\\| 1 \\| LIST \\| `version` \\(int: (\\d+)");
    }

    @Test
    public void sessions() throws Exception {
        spec("SESSIONS.md", SessionProtocol.class);
        versions("docs/SESSIONS.md", SessionProtocol.VERSION, "Protocol version (\\d+)",
                "`version` \\(int\\): (\\d+)", "## Versions\\s+`version` (\\d+)");
    }

    @Test
    public void noticeStyle() throws Exception {
        spec("NOTICE_STYLE.md", NoticeStyle.class);
        versions("docs/NOTICE_STYLE.md", NoticeStyle.VERSION, "`version` \\(int, (\\d+)\\)",
                "format version, `(\\d+)`", "\nversion = (\\d+)");
    }

    @Test
    public void panelLook() throws Exception {
        spec("PANEL_LOOK.md", PanelLook.class);
        versions("docs/PANEL_LOOK.md", PanelLook.VERSION, "`version` \\(int, (\\d+)\\)", "\nversion = (\\d+)");
    }

    @Test
    public void capabilities() throws Exception {
        spec("CAPABILITIES.md", Capabilities.class);
        level(Capabilities.PANEL_HOST, TabProtocol.VERSION);
        level(Capabilities.PANEL_TAB, TabProtocol.VERSION);
        level(Capabilities.ACTIONS_HOST, ActionProtocol.VERSION);
        level(Capabilities.SHORTCUT_ACTIONS, ActionProtocol.VERSION);
        level(Capabilities.NOTICE_STYLE_READER, NoticeStyle.VERSION);
        level(Capabilities.PANEL_LOOK, PanelLook.VERSION);
    }

    @Test
    public void readmeTable() throws Exception {
        versions("README.md", TabProtocol.VERSION, "\\| Quick Panel tabs \\| (\\d+)");
        versions("README.md", ActionProtocol.VERSION, "\\| Shortcut actions \\| (\\d+)");
        versions("README.md", SessionProtocol.VERSION, "\\| Session records \\| (\\d+)");
        versions("README.md", NoticeStyle.VERSION, "\\| Notice style \\| (\\d+)");
        versions("README.md", PanelLook.VERSION, "\\| Panel look \\| (\\d+)");
    }

    private static void level(String token, int version) throws IOException {
        versions("docs/CAPABILITIES.md", version, "(?m)^\\| `" + token + "` \\| (\\d+) \\|");
    }

    /** Strings must be written as code; a MSG_x code needs its "| code | x" row. Limits are not checked. */
    private static void spec(String file, Class<?> constants) throws Exception {
        String text = read("docs/" + file);
        Set<String> code = new HashSet<>();
        Matcher m = CODE.matcher(text);
        while (m.find()) {
            String span = m.group(1) != null ? m.group(1) : m.group(2);
            code.add(span);
            for (String token : span.split("[^A-Za-z0-9_.|-]+")) {
                code.add(token.replaceAll("\\.+$", ""));
            }
        }
        List<String> missing = new ArrayList<>();
        for (Field field : constants.getDeclaredFields()) {
            int mods = field.getModifiers();
            if (!Modifier.isPublic(mods) || !Modifier.isStatic(mods)) {
                continue;
            }
            if (field.getType() == String.class) {
                String value = (String) field.get(null);
                if (!code.contains(value)) {
                    missing.add(field.getName() + " = " + value);
                }
            } else if (field.getName().startsWith("MSG_")) {
                // The row may add a version after the name: "| 101 | LAUNCH (version 10) |".
                String row = "\\| " + field.getInt(null) + " \\| " + field.getName().substring(4) + "\\b";
                if (!Pattern.compile(row).matcher(text).find()) {
                    missing.add(field.getName() + ": " + row);
                }
            }
        }
        assertEquals("not in " + file, "[]", missing.toString());
    }

    /** Each pattern matches at least once, and every match states {@code version}. */
    private static void versions(String file, int version, String... patterns) throws IOException {
        String text = read(file);
        for (String pattern : patterns) {
            Matcher m = Pattern.compile(pattern).matcher(text);
            int found = 0;
            while (m.find()) {
                assertEquals(file + ": " + pattern, String.valueOf(version), m.group(1));
                found++;
            }
            assertTrue(file + ": nothing matches " + pattern, found > 0);
        }
    }

    // Tests run in the repository's root.
    private static String read(String file) throws IOException {
        return new String(Files.readAllBytes(Paths.get(file)), StandardCharsets.UTF_8);
    }
}

package local.retroid.client.protocol.panel;

import static local.retroid.client.protocol.TabProtocol.*;
import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import java.util.Collections;
import local.retroid.client.protocol.MapSink;
import local.retroid.client.protocol.Writable;
import org.junit.Test;

/** Each builder's map, key by key: a key not given is not written, and lists keep their types. */
public class BuildersTest {
    private static String map(Writable w) {
        return MapSink.render(MapSink.of(w));
    }

    @Test
    public void items() {
        assertEquals("{label: \"Users\", type: \"header\"}", map(Item.header("Users")));
        assertEquals("{type: \"text\"}", map(Item.text(null, null)));
        assertEquals("{label: \"\", type: \"text\"}", map(Item.text(null, "")));
        assertEquals("{dense: true, icon: \"link\", id: \"t\", label: \"Server\", summary: \"s\", type: \"text\", "
                + "value: \"UDP 24 ms\"}", map(Item.text("t", "Server").icon("link").value("UDP 24 ms").dense(true)
                .summary("s")));
        assertEquals("{checked: true, enabled: false, id: \"sw\", label: \"Lights\", type: \"switch\"}",
                map(Item.toggle("sw", "Lights", true).enabled(false)));
        assertEquals("{id: \"l\", label: \"Level\", max: 100, min: 0, step: 10, type: \"slider\", unit: \"%\", "
                + "value: 50}", map(Item.slider("l", "Level", 0, 100, 10, 50).unit("%")));
        assertEquals("{id: \"c\", label: \"Speed\", option_icons: array[\"\", \"bulb\", \"\"], options: "
                + "array[\"Slow\", \"Normal\", \"Fast\"], selected: 1, style: \"auto\", type: \"choice\"}",
                map(Item.choice("c", "Speed", new String[] {"Slow", "Normal", "Fast"}, 1).style(STYLE_AUTO)
                        .optionIcons(new String[] {"", "bulb", ""})));
        assertEquals("{art: \"cover2\", icon: \"bulb\", id: \"b\", label: \"Open\", submenu: \"extras\", "
                + "type: \"button\"}", map(Item.button("b", "Open").submenu("extras").icon("bulb").art("cover2")));
        assertEquals("{badges: array[\"speaker-off\"], collapsed: true, dense: true, icon: \"talk\", id: \"u\", keys: true, "
                + "label: \"Alice\", remember: false, style: \"strong\", type: \"section\", value: \"100 %\"}",
                map(Item.section("u", "Alice").collapsed(true).keys(true).dense(true).remember(false)
                        .icon("talk").badges("speaker-off").value("100 %")
                        .style(STYLE_STRONG)));
        assertEquals("{badges: [], id: \"s\", label: \"Me\", type: \"section\"}",
                map(Item.section("s", "Me").badgeList(Collections.<String>emptyList())));
        assertEquals("{badges: [\"mic\"], id: \"s\", label: \"Me\", type: \"section\"}",
                map(Item.section("s", "Me").badgeList(Collections.singletonList("mic"))));
        assertEquals("{badges: array[], id: \"s\", label: \"Me\", type: \"section\"}",
                map(Item.section("s", "Me").badges()));
        assertEquals("{label: \"Charge\", max: 100, type: \"progress\", value: 40}",
                map(Item.progress(null, "Charge", 40, 100)));
        assertEquals("{columns: 3, id: \"r\", rows: [{label: \"Ping\", value: \"20 ms\"}], "
                + "type: \"readings\"}", map(Item.readings("r", Collections.singletonList(Reading.of("Ping",
                "20 ms"))).columns(3)));
        assertEquals("{art: \"content://a/1.png\", checked: true, id: \"n\", label: \"Track\", summary: \"Album\", "
                + "type: \"nameplate\", value: \"1:23\"}", map(Item.nameplate("n", "Track").summary("Album")
                .art("content://a/1.png").value("1:23").checked(true)));
        assertEquals("{hint: \"Search\", id: \"q\", label: \"Find\", text: \"abc\", type: \"input\"}",
                map(Item.input("q", "Find").hint("Search").text("abc")));
        assertEquals("{buttons: [{id: \"a\", label: \"A\"}, {checked: true, enabled: false, "
                + "icon: \"x\", id: \"b\", label: \"B\", style: \"danger\", submenu: \"m\"}], id: \"row\", "
                + "style: \"compact\", type: \"buttons\"}",
                map(Item.buttons("row", Arrays.asList(Button.of("a", "A"),
                Button.of("b", "B").icon("x").checked(true).style(STYLE_DANGER).enabled(false).submenu("m")))
                .style(STYLE_COMPACT)));
        // The types whose factory takes no label send one only when told to.
        assertEquals("{buttons: [{checked: false, id: \"a\"}], id: \"row\", label: \"\", type: \"buttons\"}",
                map(Item.buttons("row", Collections.singletonList(Button.of("a", null).checked(false))).label("")));
        // A later value replaces the earlier; a null one removes the key.
        assertEquals("{id: \"t\", label: \"T\", type: \"text\", value: \"2\"}",
                map(Item.text("t", "T").value("1").value("2").icon("i").icon(null)));
        assertEquals("section", Item.section("x", "X").type());
        assertEquals("x", Item.section("x", "X").id());
    }

    @Test
    public void parts() {
        assertEquals("{icon: \"refresh\", id: \"re\", label: \"Reconnect\", label_shown: false, "
                + "name: \"Reconnect\", size: \"compact\", style: \"danger\", submenu: \"m\", type: \"button\"}",
                map(Part.button("re", "Reconnect", "Reconnect").icon("refresh").labelShown(false).size(STYLE_COMPACT)
                        .style(STYLE_DANGER).submenu("m")));
        assertEquals("{enabled: false, id: \"p\", label: \"UDP\", name: \"Ping\", style: \"dim\", summary: \"s\", "
                + "type: \"text\"}", map(Part.text("p", "Ping", "UDP").style(STYLE_DIM).summary("s").enabled(false)));
        assertEquals("{id: \"b\", items: [{label: \"H\", type: \"header\"}], name: \"Block\", "
                + "type: \"items\"}", map(Part.items("b", "Block", Collections.singletonList(Item.header("H")))));
        assertEquals("b", Part.items("b", "Block", Collections.<Item>emptyList()).id());
    }

    @Test
    public void contents() {
        Content c = new Content()
                .innerTabs(Arrays.asList(new Page("p1", "One", Collections.singletonList(Item.header("A"))),
                        new Page("p2", "Two", Collections.singletonList(Item.header("B"))).focus("x")))
                .innerTab("p1")
                .parts(Collections.singletonList(Part.text("s", "Server", "srv")))
                .zones(Arrays.asList(new Zone("info", "Info", true), new Zone("act", "Actions", false)))
                .layout("", "s|")
                .submenus(Arrays.asList(Submenu.of("m", "Menu", Collections.singletonList(Item.button("x", "X")))
                        .icon("bulb").focus("x").back("up"), Submenu.tabs("t", "Tabs", Collections.singletonList(
                        new Page("tp", "Page", Collections.singletonList(Item.header("C")))))))
                .focus("f")
                .back("b");
        assertEquals("{back: \"b\", focus: \"f\", inner_tab: \"p1\", inner_tabs: [{id: \"p1\", items: [{label: \"A\", "
                + "type: \"header\"}], name: \"One\"}, {focus: \"x\", id: \"p2\", items: [{label: \"B\", type: "
                + "\"header\"}], name: \"Two\"}], layout: {status: \"s|\", tab: \"\"}, parts: [{id: \"s\", "
                + "label: \"srv\", name: \"Server\", type: \"text\"}], submenus: [{back: \"up\", focus: \"x\", "
                + "icon: \"bulb\", "
                + "id: \"m\", items: [{id: \"x\", label: \"X\", type: \"button\"}], name: \"Menu\"}, {id: \"t\", name: "
                + "\"Tabs\", tabs: [{id: \"tp\", items: [{label: \"C\", type: \"header\"}], name: \"Page\"}]}], zones: "
                + "[{grow: true, id: \"info\", name: \"Info\"}, {grow: false, id: \"act\", name: \"Actions\"}]}",
                map(c));
        assertEquals("{items: [{label: \"Update Retroid Tools\", summary: \"This tab needs Retroid Tools 1.25.0 or "
                + "later (panel version 13)\", type: \"text\"}]}", map(Content.outdated()));
        assertEquals(VERSION, Content.MIN_VERSION);
    }

    @Test
    public void builtListsAreCopies() {
        java.util.List<Item> rows = new java.util.ArrayList<>();
        rows.add(Item.header("A"));
        Content c = new Content().items(rows);
        rows.add(Item.header("B"));
        assertEquals("{items: [{label: \"A\", type: \"header\"}]}", map(c));
        String[] options = {"a", "b"};
        Item choice = Item.choice("c", "C", options, 0);
        options[0] = "z";
        assertEquals("{id: \"c\", label: \"C\", options: array[\"a\", \"b\"], selected: 0, type: \"choice\"}",
                map(choice));
    }
}

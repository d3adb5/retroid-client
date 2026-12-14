package local.retroid.client.protocol;

import static local.retroid.client.protocol.TabProtocol.*;
import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import java.util.Collections;
import local.retroid.client.protocol.actions.ActionSpec;
import local.retroid.client.protocol.actions.Done;
import local.retroid.client.protocol.panel.Button;
import local.retroid.client.protocol.panel.Item;
import local.retroid.client.protocol.panel.Part;
import local.retroid.client.protocol.panel.Reading;
import org.junit.Test;

/**
 * The forms the apps sent before this library, key for key: each can move onto the builders without changing a byte
 * of its messages (which keys are absent, arrays against lists, defaults written out or not).
 */
public class WireFormsTest {
    private static String map(Writable w) {
        return MapSink.render(MapSink.of(w));
    }

    // A tab whose writer always sends a label, a button's checked and a part's style (Mumla's).
    @Test
    public void everyDefaultWrittenOut() {
        assertEquals("{buttons: [{checked: false, icon: \"mic\", id: \"mute\", label: \"Mute\"}, {checked: true, "
                + "enabled: false, id: \"x\", label: \"\", style: \"danger\"}], id: \"actions\", label: \"\", "
                + "style: \"large\", type: \"buttons\"}",
                map(Item.buttons("actions", Arrays.asList(Button.of("mute", "Mute").icon("mic").checked(false),
                        Button.of("x", "").checked(true).style(STYLE_DANGER).enabled(false))).label("")
                        .style(STYLE_LARGE)));
        assertEquals("{badges: array[\"mic-off\", \"headset\"], collapsed: false, dense: true, icon: \"talk\", "
                + "id: \"user:1\", keys: true, label: \"Alice\", remember: false, type: \"section\", value: \"100 %\"}",
                map(Item.section("user:1", "Alice").icon("talk").badges("mic-off", "headset").value("100 %")
                        .dense(true).collapsed(false).keys(true).remember(false)));
        assertEquals("{checked: false, icon: \"power\", id: \"leave\", label: \"Leave\", label_shown: false, "
                + "name: \"Leave\", size: \"compact\", style: \"normal\", type: \"button\"}",
                map(Part.button("leave", "Leave", "Leave").icon("power").style(STYLE_NORMAL).checked(false)
                        .size(STYLE_COMPACT).labelShown(false)));
        assertEquals("{id: \"server\", label: \"Rig\", name: \"Server\", style: \"strong\", type: \"text\"}",
                map(Part.text("server", "Server", "Rig").style(STYLE_STRONG)));
    }

    // A tab whose writer sends only what a row needs (Teevee's): no label on readings or a block, no style on parts.
    @Test
    public void onlyWhatARowNeeds() {
        assertEquals("{columns: 2, id: \"stats\", rows: [{label: \"Ping\", value: \"20 ms\"}], type: \"readings\"}",
                map(Item.readings("stats", Collections.singletonList(Reading.of("Ping", "20 ms"))).columns(2)));
        assertEquals("{id: \"block\", items: [{dense: true, label: \"Codec\", type: \"text\", value: \"H264\"}], "
                + "name: \"Share\", type: \"items\"}",
                map(Part.items("block", "Share", Collections.singletonList(Item.text(null, "Codec").value("H264")
                        .dense(true)))));
        assertEquals("{checked: false, icon: \"watch\", id: \"watch\", label: \"Watch\", name: \"Watch\", "
                + "submenu: \"watch_menu\", type: \"button\"}",
                map(Part.button("watch", "Watch", "Watch").icon("watch").checked(false).submenu("watch_menu")));
        assertEquals("{id: \"state\", label: \"Live\", name: \"State\", type: \"text\"}",
                map(Part.text("state", "State", "Live")));
        assertEquals("{badges: array[\"audio\"], dense: true, id: \"fps\", label: \"Frame rate\", options: "
                + "array[\"30\", \"60\"], selected: 1, style: \"auto\", type: \"choice\"}",
                map(Item.choice("fps", "Frame rate", new String[] {"30", "60"}, 1).style(STYLE_AUTO).dense(true)
                        .badges("audio")));
        assertEquals("{collapsed: false, id: \"video\", label: \"Video\", summary: \"\", type: \"section\"}",
                map(Item.section("video", "Video").summary("").collapsed(false)));
    }

    // Actions as a service wrote them by hand (Athena's): a toggle is an action with `on`, `ok` only when said.
    @Test
    public void actionsAndAnswers() {
        assertEquals("{enabled: false, id: \"stream.suspend\", label: \"Suspend\", on: true}",
                map(ActionSpec.toggle("stream.suspend", "Suspend", true).enabled(false)));
        assertEquals("{id: \"mic.boost\", kind: \"range\", label: \"Boost\", max: 36, min: 0, step: 1, unit: \"dB\", "
                + "value: 6}", map(ActionSpec.range("mic.boost", "Boost", 0, 36, 1, 6).unit("dB")));
        assertEquals("{id: \"mic\", message: \"Microphone on\", ok: true, on: true}",
                map(Done.of("mic").ok(true).on(true).message("Microphone on")));
        assertEquals("{id: \"mic.echo\", message: \"Echo: Off\", value: \"off\"}",
                map(Done.of("mic.echo").value("off").message("Echo: Off")));
        assertEquals("{id: \"mic.boost\", ok: false}", map(Done.failed("mic.boost")));
    }
}

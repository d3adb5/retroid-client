package local.retroid.client.protocol;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** The protocol versions and the names other apps depend on: a change here is a change of the contract. */
public class ConstantsTest {
    @Test
    public void versionsAndNames() {
        assertEquals(13, TabProtocol.VERSION);
        assertEquals(3, ActionProtocol.VERSION);
        assertEquals(1, SessionProtocol.VERSION);
        assertEquals(1, NoticeStyle.VERSION);
        assertEquals("local.retroid.tools.action.PANEL_TAB", TabProtocol.ACTION);
        assertEquals("local.retroid.tools.permission.BIND_PANEL_TAB", TabProtocol.PERMISSION);
        assertEquals("local.retroid.tools.action.SHORTCUT_ACTIONS", ActionProtocol.ACTION);
        assertEquals("local.retroid.tools.permission.BIND_SHORTCUT_ACTIONS", ActionProtocol.PERMISSION);
        assertEquals("local.retroid.tools.action.SHORTCUT_ACTIONS_CHANGED", ActionProtocol.CHANGED);
        assertEquals("local.retroid.tools.sessions", SessionProtocol.AUTHORITY);
        assertEquals("local.retroid.tools.permission.SESSIONS", SessionProtocol.PERMISSION);
        assertEquals("local.retroid.tools.permission.SESSIONS_HOST", SessionProtocol.PERMISSION_HOST);
        assertEquals("local.retroid.tools.action.SESSIONS_RESYNC", SessionProtocol.ACTION_RESYNC);
        assertEquals("local.retroid.tools.action.SESSIONS_SLEEP", SessionProtocol.ACTION_SLEEP);
        assertEquals("local.retroid.tools.action.SESSION_CHANGED", SessionProtocol.ACTION_CHANGED);
        assertEquals("closed", SessionProtocol.RELAYED_CLOSED);
        assertEquals("switch-game", Capabilities.SWITCH_GAME);
        assertEquals("session-listener", Capabilities.SESSION_LISTENER);
        assertEquals("running-game", Capabilities.RUNNING_GAME);
        assertEquals("local.retroid.tools.sessions", SessionProtocol.META_DATA);
        assertEquals("notice_style.cfg", NoticeStyle.FILE);
        assertEquals("local.retroid.capabilities", Capabilities.META_DATA);
        assertEquals("notice_style", NoticeStyle.METHOD);
        assertEquals(1, PanelLook.VERSION);
        assertEquals("local.retroid.tools.notice", PanelLook.AUTHORITY);
        assertEquals("look", PanelLook.METHOD);
        assertEquals("panel-look", Capabilities.PANEL_LOOK);
        assertEquals("panel-host", Capabilities.PANEL_HOST);
        assertEquals("panel-tab", Capabilities.PANEL_TAB);
        assertEquals("actions-host", Capabilities.ACTIONS_HOST);
        assertEquals("shortcut-actions", Capabilities.SHORTCUT_ACTIONS);
        assertEquals("notice-style-reader", Capabilities.NOTICE_STYLE_READER);
    }

    @Test
    public void clip() {
        assertEquals(null, ActionProtocol.clip("  ", 5));
        assertEquals(null, ActionProtocol.clip(null, 5));
        assertEquals("abc", ActionProtocol.clip(" abc ", 5));
        assertEquals("abcd…", ActionProtocol.clip("abcdefgh", 5));
    }
}

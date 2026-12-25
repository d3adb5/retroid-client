# Changelog

## Unreleased

- Panel look, version 1 (PANEL_LOOK.md): the `look` call beside the notice style's, for apps whose own menus follow the
  Quick Panel's look. `PanelLook` parses it (a missing value is the app's own), `PanelLookClient` asks for it and tells
  an absent Retroid Tools from an older one; capability `panel-look`. Needs the first Retroid Tools that declares it.
- CONTRACTS.md: the stream protocol between Ares and its clients has a semantic version, 1.6.0: how each side announces
  it, what a difference means, when to bump it, and which addition came with which minor.
- NOTICE_STYLE.md, CONTRACTS.md, CAPABILITIES.md: the RetroArch fork reads `notice_style.cfg` again and declares
  `notice-style-reader`.
- CAPABILITIES.md, CONTRACTS.md: `netplay:4`, the launch extras `NETPLAY_PASSWORD` (a room's password for one join),
  `NETPLAY_PASSWORD_ROOM` (the one room it is for) and `NETPLAY_PASSWORD_ASK` (a `PendingIntent`: the launcher asks the
  user, in place of RetroArch's dialog). Its creator also proves who launches: from this level `NETPLAY_OWN_PASSWORD`
  counts only from an app signed with RetroArch's key. None of them counts in a launch Android redoes.
- CAPABILITIES.md: `netplay:3`, the launch extra `NETPLAY_OWN_PASSWORD`. CONTRACTS.md: `NETPLAY_NICK` has no sender.
- SESSIONS.md, "Relay": Retroid Tools tells apps that declare `session-listener:1` which stream runs
  (`SESSION_CHANGED`), for a launcher that tracks games; constants in `SessionProtocol` and `Capabilities`. Nobody else
  gets anything.
- CAPABILITIES.md, CONTRACTS.md: `switch-game:1`, a player that switches between its games itself, with the launch extra
  `net.d3adb5.cocoon.extra.KEPT` it sends back when the picked game didn't start.
- CAPABILITIES.md, CONTRACTS.md: `running-game:1`, a launcher tells Retroid Tools the name, platform and art of the game
  it started (`net.d3adb5.cocoon.running`); constant in `Capabilities`.
- Capability tokens `panel-host`, `panel-tab`, `actions-host`, `shortcut-actions` and `notice-style-reader`
  (constants in `Capabilities`, CAPABILITIES.md). Informational: a missing declaration changes nothing.
- `SessionAnnouncer`: a `set` Retroid Tools refuses (its rate limit) is sent once more 1.5 s later, so the last state
  of a burst no longer stays wrong until the next change.
- `PanelTabService`: a content too large for Binder no longer counts as the panel being gone (the tab stayed frozen
  until reopened): its size is logged and the panel shows one row saying so until a smaller content is sent.

## 0.2.0

Capability declarations are version 1; Retroid Tools declares them from 1.26.0.

- Capability declarations (CAPABILITIES.md): the meta-data `local.retroid.capabilities`, `Capabilities` parses it,
  `PeerCapabilities` reads another app's. A missing declaration never turns off an existing link.

## 0.1.0

The protocol classes moved out of Retroid Tools' core, with client classes for the apps.

| Protocol | Version | Minimum Retroid Tools |
|---|---|---|
| Quick Panel tabs | 13 | 1.25.0 |
| Shortcut actions | 3 | 1.19.0 |
| Session records | 1 | 1.19.0 |
| Notice style | 1 | 1.19.0 |

- Session records: `steam_app_id` is no key of a `stream` session any more (nothing read it).
- The builders write a key only when given (no `label` or `checked` by default); `Item.badges(String...)` sends the
  spec's string array, `badgeList` a list. An app's messages stay what they were when it moves onto the library.
- `PanelTabService` sends an equal content again after an EVENT; `SessionAnnouncer` an equal state again after a
  refused or failed send.

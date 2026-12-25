# Contracts between the apps

Every string that crosses an app boundary in the family, with both ends. The five protocols have their own specs
(keys, `what` codes, limits): [PANEL_TABS.md](PANEL_TABS.md), [SHORTCUT_ACTIONS.md](SHORTCUT_ACTIONS.md),
[SESSIONS.md](SESSIONS.md), [NOTICE_STYLE.md](NOTICE_STYLE.md), [PANEL_LOOK.md](PANEL_LOOK.md); their
constants are this library's `TabProtocol`, `ActionProtocol`, `SessionProtocol`, `NoticeStyle` and `PanelLook`.
Everything else is listed here; each app keeps its own copy of these strings in one constants class.

Apps: **RT** Retroid Tools (`local.retroid.tools`), **AT** Athena (`local.retroid.athena`; `.debug` builds add a
suffix), **MU** Mumla, **TV** Teevee, **CO** Cocoon Imago (`rip.moth.cocoonshell.imago`, patched by morphe-patches:
`ext/` is its extension `extensions/cocoon`, `pat/` its patches), **RA** the RetroArch fork (`com.retroarch.aarch64`),
**EX** Retroid Tools' `paneltab-example` (`local.retroid.tools.example`). File names are relative to each app's
source root.

## Intent actions

| String | Kind | Sent or declared by | Received or used by | Notes |
|---|---|---|---|---|
| `local.retroid.tools.action.PANEL_TAB` | bound service, RT → app | MU, TV, EX manifests (the tab service); RT's own SymfoniumTab | RT `PanelTabs.java` (query), `ExternalPage.java` (bind) | Protocol: PANEL_TABS.md. Tabs check the caller is `local.retroid.tools`. |
| `local.retroid.tools.action.SHORTCUT_ACTIONS` | bound service, RT → app | AT manifest (`mic.MicActionsService`), EX manifest | RT `AppActions.java` | Protocol: SHORTCUT_ACTIONS.md. |
| `local.retroid.tools.action.SHORTCUT_ACTIONS_CHANGED` | broadcast, app → RT | AT `mic/MicSetting.java` (`setPackage("local.retroid.tools")`, extra `package`) | RT `AppActions.java` (registered while a page shows the actions) | No permission: it carries no data. |
| `local.retroid.tools.action.SESSIONS_RESYNC` | broadcast, RT → apps | RT `Sessions.java`, to apps with the sessions meta-data, permission `SESSIONS` | AT, MU, TV, EX (all through this library's `SessionAnnouncer`), RA `RetroSessions.java` | Receivers registered in code with broadcast permission `SESSIONS_HOST`, only while a session is open. |
| `local.retroid.tools.action.SESSIONS_SLEEP` | broadcast, RT → apps with an open session | RT `Sessions.java` | TV `TeeveeSessions.kt`, EX (through `SessionAnnouncer`'s sleep listener) | AT, MU and RA don't listen for it (their sessions go on). |
| `local.retroid.tools.action.ATHENA_MIC` | broadcast, AT → RT | AT `mic/MicSetting.java` (`setPackage`, extra `on`) | RT manifest (`AthenaMicSwitch$Receiver`, permission `ATHENA_MIC`), `core/quick/AthenaMic.java` | The sender holds `ATHENA_MIC`. Lets RT draw the mic switch without starting Athena. |
| `local.retroid.tools.action.RETROARCH_LAUNCH` | broadcast, CO → RT | CO `ext/RetroArchLaunch.java` (`setPackage`), enabled by `pat/RetroArchLaunchPatch.kt` | RT `HotkeyService.java` (registered with broadcast permission `RETROARCH_LAUNCH`) | Sent before any RetroArch activity starts. Extras below. |
| `local.retroid.athena.action.MICROPHONE_SETTINGS` | activity, RT → AT | RT `AthenaPage.java` (`setPackage("local.retroid.athena")`) | AT manifest (alias `.MicrophoneSettings` of `preferences.StreamSettings`) | No extras; RT falls back to Athena's launcher. Only the release id is targeted. |
| `local.retroid.tools.action.SESSION_CHANGED` | broadcast, RT → CO | RT `core/sessions/SessionRelay.java`, `Sessions.java` (`setPackage`, to each app declaring `session-listener`; receivers need `SESSIONS`) | CO `ext/StreamFollow.java`, receiver added by `pat/StreamFollowPatch.kt` (permission `SESSIONS_HOST`) | The stream that runs. Spec: SESSIONS.md, "Relay". Extras below. |
| `net.d3adb5.cocoon.action.LIBRARY_CHANGED` | broadcast, AT → CO | AT `utils/SteamLibrarySync.java` (to each Cocoon package) | CO `ext/LibraryReceiver.java`, receiver added by `pat/LibrarySyncPatch.kt` (exported, no permission) | Only triggers a rescan. Extras below. |
| `net.d3adb5.cocoon.action.LAUNCH_GAME` | activity, AT → CO | AT `utils/CocoonLaunch.java` | CO `ext/LaunchGame.java`, activity added by `pat/LaunchGamePatch.kt` (permission `net.d3adb5.cocoon.permission.LAUNCH_GAME`) | Cocoon sends `fallback` back when it can't launch. |
| `net.d3adb5.cocoon.action.ACTIVITY_SYNC` | broadcast, → CO | (no sender in code) | CO `ext/ActivityReceiver.java`, added by `pat/ActivitySyncPatch.kt` | Extras `folder`, `device_name`. |
| `com.droiddeck.launcher.LAUNCH_GAME`, `app.gamenative.LAUNCH_GAME` | activity, AT → other apps | AT `fallback/LocalEmulator.java` | (external apps) | Athena's local fallback; packages in its `<queries>`. |

## Intent extras

| Extras | Of | Sent by | Read by | Notes |
|---|---|---|---|---|
| `package` | SHORTCUT_ACTIONS_CHANGED | AT `MicSetting.java`, `ShortcutActionsService.notifyChanged` | RT `AppActions.java` | The sender's package. |
| `on` (boolean) | ATHENA_MIC | AT `MicSetting.java` | RT `AthenaMicSwitch.java`, `core/quick/AthenaMic.java` | |
| `package`, `rom`, `core`, `config` | RETROARCH_LAUNCH | CO `ext/RetroArchLaunch.java` (copied from RetroArch's `ROM`, `LIBRETRO`, `CONFIGFILE`) | RT `HotkeyService.java` | |
| `ROM`, `LIBRETRO`, `CONFIGFILE` | RetroArch's launch intent (upstream) | Cocoon's launch | RA `platform_unix.c`, `RetroActivityCommon.java`; CO reads them to relay | Upstream RetroArch contract. |
| `NETPLAY_HOST`, `NETPLAY_CONNECT`, `NETPLAY_PORT`, `NETPLAY_MITM_SESSION`, `NETPLAY_OWN_PASSWORD` | RetroArch's launch intent (the fork only) | CO `ext/RetroArchNetplay.java` (the level from the `netplay` capability, else a versionName containing `-retroid`) | RA `platform_unix.c` (the first four as `-H`, `-C`, `--port`, `--mitm-session`) | With a `CONFIGFILE` that `#include`s RetroArch's own. `NETPLAY_OWN_PASSWORD` only at `netplay:3`; from `netplay:4` RetroArch takes it only beside a `NETPLAY_PASSWORD_ASK` whose creator is signed with its own key: CAPABILITIES.md. |
| `NETPLAY_PASSWORD`, `NETPLAY_PASSWORD_ROOM`, `NETPLAY_PASSWORD_ASK` (PendingIntent) | RetroArch's launch intent (the fork only) | CO `NetplayPassword.java` (names and rules), `ext/RetroArchNetplay.java`; the last leads to `ext/NetplayAsk.java` (not exported), or is cancelled where only the proof of who launches is wanted | RA `platform_unix.c`, `netplay_own_password.c`, `RetroNetplayPassword.java` | Read from `netplay:4` on: CAPABILITIES.md. The first holds a password: never logged, stored or relayed; it counts only with the second. |
| `NETPLAY_NICK` | RetroArch's launch intent (the fork only) | (no sender in code) | RA `platform_unix.c` (as `--nick`) | Replaces the nickname set in RetroArch; Cocoon Imago leaves the user's. |
| `package`, `kind`, `state`, `title`, `app` | SESSION_CHANGED | RT `core/sessions/SessionRelay.java` | CO `ext/StreamFollow.java` | Also `version` and `id`, which CO doesn't read. |
| `net.d3adb5.cocoon.extra.KEPT` (PendingIntent) | a game's start in a player that declares `switch-game` | CO `ext/GameSwitch.java` (its own receiver, added by `pat/GameSwitchPatch.kt`, not exported) | AT `utils/Cocoon.java` (checks the creator package), `ShortcutTrampoline.java` | Sent when the picked game doesn't start. Rules: CAPABILITIES.md. |
| `folder`, `source` | LIBRARY_CHANGED | AT `SteamLibrarySync.java` (`source` = Athena) | CO `ext/LibraryReceiver.java` | CO also takes `platform`, `platforms`. |
| `folder`, `path`, `fallback` (PendingIntent) | LAUNCH_GAME | AT `CocoonLaunch.java` | CO `ext/LaunchGame.java` (checks `fallback`'s creator package) | CO also takes `platform`. |

## Content providers

| Authority and calls | Declared by | Called by | Notes |
|---|---|---|---|
| `local.retroid.tools.sessions`: `set`, `close`, `launch` | RT manifest (`SessionProvider`, process `:hotkey`, disabled until shortcuts or sleep mode are on, permission `SESSIONS`) | AT, MU, TV, RA announcers; this library's `SessionAnnouncer` | Spec: SESSIONS.md. No app calls `launch` yet (the spec names Cocoon Imago). |
| `local.retroid.tools.notice`: `notice_style` → `version`, `style` | RT manifest (`NoticeStyleProvider`, permission `SESSIONS`, checked again in `call()`) | AT `ui/StreamNotice.java`, through this library's `NoticeStyleClient` | Spec: NOTICE_STYLE.md. |
| `local.retroid.tools.notice`: `look` → `version`, `look` | RT manifest (`NoticeStyleProvider`, permission `SESSIONS`, checked again in `call()`) | AT, through this library's `PanelLookClient` | Spec: PANEL_LOOK.md. Only when RT declares `panel-look`. |
| `net.d3adb5.cocoon.achievements`: `unlock` → `version`, `ok` | CO `ext/AchievementReports.java`, added by `pat/RaSessionsPatch.kt` (permission `net.d3adb5.cocoon.permission.ACHIEVEMENTS`) | RA `RetroAchievementReports.java`, only when CO declares `achievements:1` | Extras and rules: CAPABILITIES.md. |
| `net.d3adb5.cocoon.running`: `running_game` → `version`, `ok`, `name`, `platform`, `art` | CO `ext/RunningGame.java`, added by `pat/RunningGamePatch.kt` (permission `SESSIONS_HOST`, checked again in `call()`) | RT `core/sessions/LaunchedGame.java`, `CocoonGames.java`, only when CO declares `running-game:1` | Extras `content` or `title`; `art` is a URI of this authority. Rules: CAPABILITIES.md, "The running game". |
| `local.retroid.tools.example.art` | EX manifest (`ArtProvider`, not exported) | RT reads URIs EX grants it (panel `art`) | Sample only. |
| `com.aure.clustertune.api`: `tuning.get`, `profile.list`, `profile.apply` (`api_version`, `if_revision`; replies `ok`, `code`, `message`, `data`) | ClusterTune (external) | RT `core/quick/ClusterTune.java`, `ClusterTuneSwitch.java` | One end only. |

## Permissions

| Permission | Level | Declared by | Held or required by |
|---|---|---|---|
| `local.retroid.tools.permission.BIND_PANEL_TAB` | signature | RT | Required on MU, TV, EX tab services (only RT can bind them). |
| `local.retroid.tools.permission.BIND_SHORTCUT_ACTIONS` | signature | RT | Required on AT, EX action services. |
| `local.retroid.tools.permission.SESSIONS` | signature\|knownSigner (RT's key; Mumla's and Teevee's key listed in RT's manifest) | RT | Requested by AT, MU, TV, RA, EX, CO; required by both RT providers; receiver permission of RESYNC, SLEEP and SESSION_CHANGED. |
| `local.retroid.tools.permission.SESSIONS_HOST` | signature | RT (and held by it) | Broadcast permission of every RESYNC, SLEEP and SESSION_CHANGED receiver; required by CO's `ext/RunningGame.java`. |
| `local.retroid.tools.permission.ATHENA_MIC` | signature | RT | Requested by AT (not declared there); required on RT's receiver. |
| `local.retroid.tools.permission.RETROARCH_LAUNCH` | signature | RT and CO (`pat/RetroArchLaunchPatch.kt`), both signed with the same key | Required by RT's receiver. |
| `net.d3adb5.cocoon.permission.LAUNCH_GAME` | signature | CO (`pat/LaunchGamePatch.kt`) | Requested by AT; required on CO's activity. |
| `net.d3adb5.cocoon.permission.ACHIEVEMENTS` | signature | CO (`pat/RaSessionsPatch.kt`) and RA (same key) | Requested by RA; required on CO's unlock provider. |

## Meta-data and queries

| Name | Where | Read by | Values |
|---|---|---|---|
| `local.retroid.tools.sessions` (application) | AT `stream`, MU `voice`, TV `watch,share`, RA `emulator`, EX `watch` | RT `Sessions.java` (RESYNC targets), `HotkeyService.java` (a RetroArch that announces its hotkeys) | The kinds the app announces. |
| `local.retroid.capabilities` (application) | RT `sessions:1 retroarch-launch:1 notice-style:1 panel-look:1`; RA `sessions:1 netplay:4 achievements:1 notice-style-reader:1`; CO (one token per patch) `retroarch-launch:1 launch-game:1 library-changed:1 achievements:1` | RT `HotkeyService.java`, `Sessions.java`; CO `ext/RetroArchNetplay.java`, `ext/RetroArchLaunch.java`, the unlock attribution; RA (CO's `achievements`) | Spec, tokens and the compatibility rule: [CAPABILITIES.md](CAPABILITIES.md). |
| `local.retroid.tools.panel_tab.requires` (service) | RT's SymfoniumTab (`app.symfonik.music.player`) | RT `PanelTabs.java` | The tab is listed only while that app is installed. |
| `local.retroid.capabilities`, the tokens about streams | AT `switch-game:1`; CO `session-listener:1` | CO `ext/GameSwitch.java`; RT `Sessions.java` | Spec: CAPABILITIES.md. |
| `local.retroid.capabilities`, the token about the running game | CO `running-game:1` | RT `CocoonGames.java` | Spec: CAPABILITIES.md. |
| `<queries>` `local.retroid.tools` | AT, MU, TV, RA, EX, CO (RETROARCH_LAUNCH patch) | Android 11+ package visibility | Needed for the sender check and the providers. |
| `<queries>` `rip.moth.cocoonshell.imago`, `rip.moth.cocoonshell` | AT | | |

## Package ids hard-coded by another app

| Id | Owner | Hard-coded in |
|---|---|---|
| `local.retroid.tools` | RT | every client (sender checks, `setPackage`), CO's RETROARCH_LAUNCH; this library's `Tools.PACKAGE` |
| `local.retroid.athena` | AT | RT `core/quick/AthenaMic.java`, `AthenaPage.java` (release id only) |
| `rip.moth.cocoonshell.imago` (and `rip.moth.cocoonshell`) | CO | RT `ImeSwap.java` (with `rip.moth.cocoonshell.ui.keyboard.CocoonInputMethodService`), AT `SteamLibrarySync.java`, `CocoonLaunch.java` |
| `com.retroarch`, `com.retroarch.aarch64`, `com.retroarch.ra32` | RA | RT `core/retroarch/RetroArch.java`, CO `ext/RetroArchLaunch.java` (the first two only) |
| `app.symfonik.music.player` | Symfonium (external) | RT `SymfoniumTab.java` |
| `com.aure.clustertune`, `com.raofflineproxy`, `com.rp.fota`, Syncthing's | external | RT `core/quick/ClusterTune.java`, `core/sleep/RaProxy.java`, `core/tune/Tuning.java`, `SleepPrefs.java` |
| a panel tab id `ext:<package>/<service>` | RT's stored format | RT `PanelPrefs.java`, `core/panel/KnownTabs.java` (Mumla's tab preset) |

## Shared files

| Path | Written by | Read by |
|---|---|---|
| `/sdcard/Android/media/local.retroid.tools/notice_style.cfg` | RT `NoticeStyleFile.java` (atomically, through a `.tmp`) | RA `gfx/gfx_widgets_style.c` (setting `notification_style_path`, this file by default), up to `-retroid.8` and again since it declares `notice-style-reader`; format: NOTICE_STYLE.md |
| `/storage/emulated/0/Android/data/<RetroArch package>/files/retroarch.cfg` | RetroArch | RT `res/raw/retroarch_hotkeys.sh` (root), CO `ext/RetroArchHardcore.java`, `ext/RetroArchNetplay.java` |
| `<Steam shortcuts folder>/<game>.art` (a `[steamappid]` line first) | AT `utils/SteamLibrarySync.java`, one per Steam game of the host | CO (a game of its `athena` platform: art by the Steam id, launched as `ACTION_VIEW` on the file to AT `ShortcutTrampoline`) |
| `/data/boot_start.sh` | RT `res/raw/boot_hook.sh` (installed as root) | Retroid's `pservice` at boot |

## Loopback

| Port | Listener | Caller | Notes |
|---|---|---|---|
| UDP 127.0.0.1:55355 | stock RetroArch's command interface (`network_cmd_enable` in the session config) | CO `ext/RetroArchNetplay.java` (`GET_STATUS`, `NETPLAY_HOST_TOGGLE`, `LOAD_CONTENT`) | Only for a RetroArch without the NETPLAY extras; upstream's interface. |

## Athena and its host (Ares)

**AD** is Athena-DE, the desktop client. Ares lives in d3adb5/ares; the clients' protocol code is in d3adb5/athena-core
(a moonlight-common-c fork, `src/`).

- `server_name` in `api/hestia/v1/capabilities`: Athena accepts `Ares` or `Hermes` (`hestia/HestiaCapabilities.java`).
- Resume: HTTP 409 = the host is still releasing the old session, retried every 500 ms for 10 s; HTTP 503 = nothing
  to resume, Athena launches instead (`nvstream/NvConnection.java`). Athena-DE retries 409 for 10 s too.

### The stream protocol's version

Ares' additions to GameStream and the Hestia API, taken together, are one protocol between Ares and its clients with a
semantic version of its own, apart from the version of any app. **Current: 1.6.0.** Each side keeps it in one place:
Ares `src/ares_protocol.h`, Athena `hestia/StreamProtocol.java` (Athena-DE has none yet).

- **MAJOR**: a change an older peer cannot ignore (a message or parameter it already reads changes meaning or layout,
  or one it needs goes away).
- **MINOR**: an addition an older peer ignores (a new parameter, attribute, message type, JSON key or element, or a
  higher version of one of them that older readers still take).
- **PATCH**: nothing changes on the wire (this text made clearer, a fix towards what it says).

What a difference means:

- The same MAJOR always works, whatever the rest says. The version gates no addition: each keeps its own gate (the
  capability key, the attribute, the parameter's presence), and each side uses what both understand.
- Another MAJOR is incompatible. The client says which side to update (the one with the lower MAJOR) and starts no
  stream. Ares only logs it and serves every client as before: a stock Moonlight sends no version and is no error.
- A peer that announces no version, or not three decimal numbers joined by dots, counts as 1.0.0, the oldest
  compatible one. Releases from before 1.6.0 send none and don't look at the other side's.
- An Ares host here is one whose capabilities name it (`server_name`); no other host is judged.

Bumping it: a change on the wire raises the number in Ares and in the clients that implement it, and adds a line below,
together with the tables that follow. Prefer a MINOR: after a MAJOR, a client from 1.6.0 on starts no stream with a peer
of the other MAJOR, so both sides are released together, and older clients go on without noticing. A client announces
the version it was written against, even if it uses only some of the additions. The Hestia API's own range
(`hestia_protocol`, `min_client_protocol`, `max_client_protocol`) stays as it is: it tells whether the API's calls may be
used, not whether a stream works.

- 1.0.0 (before 2026-11-05): GameStream and the Hestia API v1 as inherited, with `virtualDisplay` and
  `clientHdrCapDisplayData`.
- 1.1.0 (2026-11-05): `vsyncDoubleBuffer`.
- 1.2.0 (2026-11-16): `SteamAppId` and `SteamShortcut` in the app list.
- 1.3.0 (2026-12-13): the stream pause, `x-ares-general.streamPause` and message `0x7A00`.
- 1.4.0 (2026-12-18): the curtain, message `0x7A01`.
- 1.5.0 (2026-12-23): the `ares` object in the capabilities (`version`, `stream_pause`, `stream_curtain`,
  `steam_library`).
- 1.6.0 (2026-12-24): the version itself, `protocol` in the `ares` object and `aresProtocol` at launch.

The minors before 1.6.0 were numbered afterwards, from the dates of Ares' commits; no release announced them.

### Stream extensions

Additions to the GameStream protocol. Integers in control messages are little-endian; both messages travel on the
ENet control stream like its other messages (same header and encryption), and the reader ignores bytes past those
listed. A side that doesn't know a parameter, element or message type ignores it.

| Addition | Layout | Version | Sent by | Read by | Fallback |
|---|---|---|---|---|---|
| SDP attribute `x-ares-general.streamPause` (Ares `stream_pause::sdp_attribute`) | `a=x-ares-general.streamPause:1` in the DESCRIBE reply | the value, `stream_pause::version` = 1 | Ares, always | AT and AD's athena-core `RtspConnection.c` (`LiGetHostStreamPauseVersion`) | Absent = 0: the client never sends the pause message (`LiSetStreamPaused` returns -2). A client that ignores it streams as usual. |
| Control message `0x7A00`, stream pause (`stream_pause::message_type`) | u8 version, u8 state (0 streaming, 1 paused), u16 keepalive in seconds, 4 reserved bytes (8 bytes; Ares needs the first 4) | 1 (Ares takes >= 1) | AT, after `backgroundPauseSec` behind another app, with keepalive 0 (AD never sends it) | Ares `stream.cpp`, `stream_pause.h` | While paused Ares sends no video, audio or controller feedback; on resume it sends an IDR frame. Keepalive 0: the client pings as usual and the host's timeout stays. Above 0: the client pings once per keepalive and the host allows the larger of its usual timeout and 3 keepalives, those capped at `stream_pause::longest_window` (120 s). Ares ignores (and logs) a short payload, version 0 or another state. |
| Control message `0x7A01`, curtain (`stream_curtain::message_type`) | u8 version, u8 state (`stream_curtain::held_back` = 1, `stream_curtain::shown` = 2), u16 seconds after which a held-back picture is shown anyway (0: no limit) (4 bytes) | `stream_curtain::version` = 1 (the client takes >= 1) | Ares, once as a stream starts and on each change; `shown` for any stream it doesn't hold back | athena-core `ControlStream.c` (`LiGetHostStreamCurtain`: state in bits 0-7, seconds in bits 8-23); AT `stream/LaunchCurtain.java` (AD doesn't use it) | AT lifts its launch screen on `shown`, or 3 s past the host's limit (45 s if the limit is 0). With no message (other hosts) it lifts on the first frame of 6000 bytes or more, or after 45 s. Other clients ignore the message. |
| Capabilities key `protocol`, in the `ares` object of `api/hestia/v1/capabilities` | a string, `MAJOR.MINOR.PATCH` | the stream protocol's | Ares, always | AT `hestia/HestiaCapabilities.java`, `hestia/StreamProtocol.java` (AD ignores it) | Absent or malformed: 1.0.0. Read before a launch, from a host of Ares' family only; without an answer within 1 s (an isolated session: the usual timeout) the launch goes on. |
| Launch parameter `aresProtocol` (`/launch`, `/resume`) | `MAJOR.MINOR.PATCH` | the stream protocol's | AT, always (AD never sends it) | Ares `ares_protocol.h`, `nvhttp.cpp` (logged only) | Absent: nothing is said. Other hosts ignore the parameter. Not in `session/prepare`: Ares refuses a request there with a key it doesn't know. |
| Launch parameter `virtualDisplay` (`/launch`, `/resume`) | `0` or `1` | none | AT (from the launch's `VirtualDisplay` choice); AD (`1` only if its setting is on and the host advertises a virtual display) | Ares `nvhttp.cpp` | Absent = 0. Ares also turns it on for a client set to always use one, and a Hestia session-prepare request replaces it. It asks for a virtual display; whether the session is isolated is the host app's configuration. |
| Launch parameter `vsyncDoubleBuffer` | `1`; left out when off | none | AT and AD (their own setting) | Ares `nvhttp.cpp`, `process.cpp` | Absent = the host's `vsync_double_buffer` setting decides (either one turns it on). Applies to the game of an isolated session as it launches (two swapchain images); an app's own environment wins. |
| Launch parameter `clientHdrCapDisplayData` | 11 unsigned 16-bit decimals joined by `x`: red, green, blue and white point x/y (sent as 0), then max luminance (cd/m2), min luminance (0.0001 cd/m2), max frame average luminance (cd/m2) | GameStream's (`clientHdrCapVersion=0`) | AT and AD with `hdrMode=1`; eleven zeros when unknown | Ares `client_hdr.h` (the three luminances, handed to an isolated session's Gamescope) | Absent, malformed or max luminance 0: unknown, the host keeps its own figures. |
| App list element `SteamAppId` | `<SteamAppId>` inside `<App>`: the Steam app id in decimal | none | Ares, on apps of its Steam library | AT `nvstream/http/NvHTTP.java` (AD ignores it) | Absent: an ordinary app. |
| App list element `SteamShortcut` | `<SteamShortcut>1</SteamShortcut>`, only beside `SteamAppId` | none | Ares, for a non-Steam game added to Steam | AT `nvstream/http/NvHTTP.java` | Absent: a Steam store game. With it AT treats the id as having no store page or artwork. |

The rest of `stream_curtain.h` decides on the host when to hold the picture back and never crosses the wire:
`steam_library::curtain_t` with `STEAM` (769, Steam's own app id), `REVEAL_AFTER` (7 s, the default limit),
`STEAM_ON_PURPOSE` (2 s of Steam in front before it counts) and `UNKNOWN_FOCUS_WAIT` (3 s of a running game counts as
in front when the focus can't be read).

## PServerBinder (root on Retroid's ROM)

Not shared code (three small copies: Retroid Tools' `RootShell`, Cocoon Imago's extension, the workspace's
`Root.java`); the wire format, for each of them:

- Retroid's `pservice` (uid 0) registers the binder service `PServerBinder` with an **empty interface descriptor**,
  so `service call` can't reach it; callers get it by reflection (`ServiceManager.getService("PServerBinder")`).
- Transaction code **0**, flags 0; the data parcel holds no interface token, only `writeStringArray({command, "1"})`;
  the command is one shell line.
- The reply is a byte array (`createByteArray()`) with the **first line** of the output only: longer output goes
  through a script that writes a file.
- Only the first **255 characters** of a command run, silently (measured: 250 run, 256 don't): longer work goes in a
  script file.
- Reachable while SELinux is permissive, the default on these ROMs.

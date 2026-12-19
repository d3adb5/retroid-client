# Contracts between the apps

Every string that crosses an app boundary in the family, with both ends. The four protocols have their own specs
(keys, `what` codes, limits): [PANEL_TABS.md](PANEL_TABS.md), [SHORTCUT_ACTIONS.md](SHORTCUT_ACTIONS.md),
[SESSIONS.md](SESSIONS.md), [NOTICE_STYLE.md](NOTICE_STYLE.md); their constants are this library's `TabProtocol`,
`ActionProtocol`, `SessionProtocol` and `NoticeStyle`. Everything else is listed here; each app keeps its own copy of
these strings in one constants class.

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
| `local.retroid.tools.action.SESSIONS_RESYNC` | broadcast, RT → apps | RT `Sessions.java`, to apps with the sessions meta-data, permission `SESSIONS` | AT `sessions/ToolsSessions.java`, MU `sessions/MumlaSessions.java`, TV `sessions/TeeveeSessions.kt`, RA `RetroSessions.java`, this library's `SessionAnnouncer` | Receivers registered in code with broadcast permission `SESSIONS_HOST`, only while a session is open. |
| `local.retroid.tools.action.SESSIONS_SLEEP` | broadcast, RT → apps with an open session | RT `Sessions.java` | TV `TeeveeSessions.kt`, EX (through `SessionAnnouncer`'s sleep listener) | AT, MU and RA don't listen for it (their sessions go on). |
| `local.retroid.tools.action.ATHENA_MIC` | broadcast, AT → RT | AT `mic/MicSetting.java` (`setPackage`, extra `on`) | RT manifest (`AthenaMicSwitch$Receiver`, permission `ATHENA_MIC`), `core/quick/AthenaMic.java` | The sender holds `ATHENA_MIC`. Lets RT draw the mic switch without starting Athena. |
| `local.retroid.tools.action.RETROARCH_LAUNCH` | broadcast, CO → RT | CO `ext/RetroArchLaunch.java` (`setPackage`), enabled by `pat/RetroArchLaunchPatch.kt` | RT `HotkeyService.java` (registered with broadcast permission `RETROARCH_LAUNCH`) | Sent before any RetroArch activity starts. Extras below. |
| `local.retroid.athena.action.MICROPHONE_SETTINGS` | activity, RT → AT | RT `AthenaPage.java` (`setPackage("local.retroid.athena")`) | AT manifest (alias `.MicrophoneSettings` of `preferences.StreamSettings`) | No extras; RT falls back to Athena's launcher. Only the release id is targeted. |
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
| `NETPLAY_HOST`, `NETPLAY_CONNECT`, `NETPLAY_PORT`, `NETPLAY_NICK`, `NETPLAY_MITM_SESSION` | RetroArch's launch intent (the fork only) | CO `ext/RetroArchNetplay.java` (the fork is known by a versionName containing `-retroid`) | RA `platform_unix.c` (as `-H`, `-C`, `--port`, `--nick`, `--mitm-session`) | With a `CONFIGFILE` that `#include`s RetroArch's own. |
| `folder`, `source` | LIBRARY_CHANGED | AT `SteamLibrarySync.java` (`source` = Athena) | CO `ext/LibraryReceiver.java` | CO also takes `platform`, `platforms`. |
| `folder`, `path`, `fallback` (PendingIntent) | LAUNCH_GAME | AT `CocoonLaunch.java` | CO `ext/LaunchGame.java` (checks `fallback`'s creator package) | CO also takes `platform`. |

## Content providers

| Authority and calls | Declared by | Called by | Notes |
|---|---|---|---|
| `local.retroid.tools.sessions`: `set`, `close`, `launch` | RT manifest (`SessionProvider`, process `:hotkey`, disabled until shortcuts or sleep mode are on, permission `SESSIONS`) | AT, MU, TV, RA announcers; this library's `SessionAnnouncer` | Spec: SESSIONS.md. No app calls `launch` yet (the spec names Cocoon Imago). |
| `local.retroid.tools.notice`: `notice_style` → `version`, `style` | RT manifest (`NoticeStyleProvider`, permission `SESSIONS`, checked again in `call()`) | AT `ui/NoticeStyle.java`; this library's `NoticeStyleClient` | Spec: NOTICE_STYLE.md. |
| `net.d3adb5.cocoon.achievements`: `unlock` → `version`, `ok` | CO `ext/AchievementReports.java`, added by `pat/RaSessionsPatch.kt` (permission `net.d3adb5.cocoon.permission.ACHIEVEMENTS`) | RA `RetroAchievementReports.java`, only when CO declares `achievements:1` | Extras and rules: CAPABILITIES.md. |
| `local.retroid.tools.example.art` | EX manifest (`ArtProvider`, not exported) | RT reads URIs EX grants it (panel `art`) | Sample only. |
| `com.aure.clustertune.api`: `tuning.get`, `profile.list`, `profile.apply` (`api_version`, `if_revision`; replies `ok`, `code`, `message`, `data`) | ClusterTune (external) | RT `core/quick/ClusterTune.java`, `ClusterTuneSwitch.java` | One end only. |

## Permissions

| Permission | Level | Declared by | Held or required by |
|---|---|---|---|
| `local.retroid.tools.permission.BIND_PANEL_TAB` | signature | RT | Required on MU, TV, EX tab services (only RT can bind them). |
| `local.retroid.tools.permission.BIND_SHORTCUT_ACTIONS` | signature | RT | Required on AT, EX action services. |
| `local.retroid.tools.permission.SESSIONS` | signature\|knownSigner (RT's key; Mumla's and Teevee's key listed in RT's manifest) | RT | Requested by AT, MU, TV, RA, EX; required by both RT providers; receiver permission of RESYNC and SLEEP. |
| `local.retroid.tools.permission.SESSIONS_HOST` | signature | RT (and held by it) | Broadcast permission of every RESYNC/SLEEP receiver. |
| `local.retroid.tools.permission.ATHENA_MIC` | signature | RT | Requested by AT (not declared there); required on RT's receiver. |
| `local.retroid.tools.permission.RETROARCH_LAUNCH` | signature | RT and CO (`pat/RetroArchLaunchPatch.kt`), both signed with the same key | Required by RT's receiver. |
| `net.d3adb5.cocoon.permission.LAUNCH_GAME` | signature | CO (`pat/LaunchGamePatch.kt`) | Requested by AT; required on CO's activity. |
| `net.d3adb5.cocoon.permission.ACHIEVEMENTS` | signature | CO (`pat/RaSessionsPatch.kt`) and RA (same key) | Requested by RA; required on CO's unlock provider. |

## Meta-data and queries

| Name | Where | Read by | Values |
|---|---|---|---|
| `local.retroid.tools.sessions` (application) | AT `stream`, MU `voice`, TV `watch,share`, RA `emulator`, EX `watch` | RT `Sessions.java` (RESYNC targets), `HotkeyService.java` (a RetroArch that announces its hotkeys) | The kinds the app announces. |
| `local.retroid.capabilities` (application) | RT `sessions:1 retroarch-launch:1 notice-style:1`; RA `sessions:1 netplay:2 achievements:1`; CO (one token per patch) `retroarch-launch:1 launch-game:1 library-changed:1 achievements:1` | RT `HotkeyService.java`, `Sessions.java`; CO `ext/RetroArchNetplay.java`, `ext/RetroArchLaunch.java`, the unlock attribution; RA (CO's `achievements`) | Spec, tokens and the compatibility rule: [CAPABILITIES.md](CAPABILITIES.md). |
| `local.retroid.tools.panel_tab.requires` (service) | RT's SymfoniumTab (`app.symfonik.music.player`) | RT `PanelTabs.java` | The tab is listed only while that app is installed. |
| `<queries>` `local.retroid.tools` | AT, MU, TV, RA, EX, CO (RETROARCH_LAUNCH patch) | Android 11+ package visibility | Needed for the sender check and the providers. |
| `<queries>` `rip.moth.cocoonshell.imago`, `rip.moth.cocoonshell` | AT | | |

## Package ids hard-coded by another app

| Id | Owner | Hard-coded in |
|---|---|---|
| `local.retroid.tools` | RT | every client (sender checks, `setPackage`), CO's RETROARCH_LAUNCH; this library's `Tools.PACKAGE` |
| `local.retroid.athena` | AT | RT `core/quick/AthenaMic.java`, `AthenaPage.java` (release id only) |
| `rip.moth.cocoonshell.imago` (and `rip.moth.cocoonshell`) | CO | RT `ImeSwap.java` (with `rip.moth.cocoonshell.ui.keyboard.CocoonInputMethodService`), AT `SteamLibrarySync.java`, `CocoonLaunch.java` |
| `com.retroarch`, `com.retroarch.aarch64`, `com.retroarch.ra32` | RA | RT `core/retroarch/RetroArch.java`, CO `ext/RetroArchLaunch.java` |
| `app.symfonik.music.player` | Symfonium (external) | RT `SymfoniumTab.java` |
| `com.aure.clustertune`, `com.raofflineproxy`, `com.rp.fota`, Syncthing's | external | RT `core/quick/ClusterTune.java`, `core/sleep/RaProxy.java`, `core/tune/Tuning.java`, `SleepPrefs.java` |
| a panel tab id `ext:<package>/<service>` | RT's stored format | RT `PanelPrefs.java`, `core/panel/KnownTabs.java` (Mumla's tab preset) |

## Shared files

| Path | Written by | Read by |
|---|---|---|
| `/sdcard/Android/media/local.retroid.tools/notice_style.cfg` | RT `NoticeStyleFile.java` (atomically, through a `.tmp`) | RA (`notification_style_path`, `gfx_widgets.c`); format: NOTICE_STYLE.md |
| `/storage/emulated/0/Android/data/<RetroArch package>/files/retroarch.cfg` | RetroArch | RT `res/raw/retroarch_hotkeys.sh` (root), CO `ext/RetroArchHardcore.java`, `ext/RetroArchNetplay.java` |
| `<Steam shortcuts folder>/<game>.art` (a `[steamappid]` line first) | AT `utils/SteamLibrarySync.java`, one per Steam game of the host | CO (a game of its `athena` platform: art by the Steam id, launched as `ACTION_VIEW` on the file to AT `ShortcutTrampoline`) |
| `/data/boot_start.sh` | RT `res/raw/boot_hook.sh` (installed as root) | Retroid's `pservice` at boot |

## Loopback

| Port | Listener | Caller | Notes |
|---|---|---|---|
| UDP 127.0.0.1:55355 | stock RetroArch's command interface (`network_cmd_enable` in the session config) | CO `ext/RetroArchNetplay.java` (`GET_STATUS`, `NETPLAY_HOST_TOGGLE`, `LOAD_CONTENT`) | Only for a RetroArch without the NETPLAY extras; upstream's interface. |

## Athena and its host (Ares)

- `server_name` in `api/hestia/v1/capabilities`: Athena accepts `Ares` or `Hermes` (`hestia/HestiaCapabilities.java`).
- Resume: HTTP 409 = the host is still releasing the old session, retried every 500 ms for 10 s; HTTP 503 = nothing
  to resume, Athena launches instead (`nvstream/NvConnection.java`). Athena-DE retries 409 for 10 s too.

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

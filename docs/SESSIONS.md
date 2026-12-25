# Session records

Protocol version 1, decisions of 2026-12-13. Retroid Tools hosts it: the provider and the session model (core
`sessions/`), on while the shortcuts or sleep mode are; what it does with each session, and what is only planned, is
under [What Retroid Tools does with them](#what-retroid-tools-does-with-them). The RetroArch fork (branch `retroid`)
announces `emulator` sessions. `dumpsys activity provider local.retroid.tools/.SessionProvider` lists the open sessions.

Apps tell Retroid Tools what the user is doing in them, as it starts, changes and ends: a RetroArch game and its
hotkeys, an Athena stream, a Mumla voice chat, a Teevee share or watch. Retroid Tools acts on that (its shortcuts give
way to RetroArch's hotkeys, sleep mode waits for a call) instead of only guessing it from `dumpsys`, root reads of other
apps' files and timers. A session record is live state only: no history is kept or
shared, and it has nothing to do with Cocoon's activity log (Cocoon Imago's "Sync the activity log"), which stays as
it is.

Every app works without Retroid Tools: an announcement that finds no Retroid Tools (or one that isn't listening) is
dropped, and nothing waits for it.

A content provider's `call()` carrying `Bundle`s, the way Retroid Tools already talks to ClusterTune; this
repository's `SessionAnnouncer` implements an app's side. A sample: `ExampleSessions` in Retroid Tools'
`paneltab-example`, driven from adb by
`ExampleSessionsDriver` (its javadoc has the commands). Sign the sample with a key the permission accepts (the
retroidtools key: `apksigner sign --ks retroidtools.keystore`), or its calls are refused.

## Declaring

```xml
<uses-permission android:name="local.retroid.tools.permission.SESSIONS" />

<queries>
    <package android:name="local.retroid.tools" />
</queries>

<application>
    <!-- The kinds this app announces: with none open, it has none. -->
    <meta-data android:name="local.retroid.tools.sessions" android:value="emulator" />
</application>
```

- The permission is Retroid Tools' (`signature|knownSigner`): apps signed with its key get it (Athena, the RetroArch
  fork, Cocoon Imago), and so do the signers listed in its `knownCerts`: Mumla's and Teevee's shared key (its SHA-256 is in
  Retroid Tools' manifest). The provider requires it, and `call()`
  checks it again (Android doesn't check `call()` itself).
- `knownCerts` lives in Retroid Tools' own manifest, so a new device needs **nothing**: no setting, no command, no
  grant. Installing the apps is all. Another signer is added there, in a Retroid Tools release.
- The meta-data value lists the kinds the app announces, comma-separated. It is the promise that makes guessing
  unnecessary: with `emulator`, Retroid Tools takes RetroArch's hotkeys from its session and no longer reads its files
  or processes. Sleep mode's own checks (audio, recordings, call services) still cover every app. Without the
  meta-data, Retroid Tools keeps guessing for that app as before.
- Installing the app before Retroid Tools is fine: Android grants the permission when Retroid Tools defines it.

## Calling

Authority `local.retroid.tools.sessions`, in Retroid Tools' `:hotkey` process (the accessibility service's, which
lives as long as the shortcuts are on).

```java
ContentProviderClient client = resolver.acquireUnstableContentProviderClient("local.retroid.tools.sessions");
if (client == null) return; // Retroid Tools isn't installed, or isn't listening
try {
    Bundle reply = client.call(method, sessionId, extras);
} finally {
    client.close();
}
```

- Always an **unstable** client: a stable one (`ContentResolver.call`) gets your process killed if Retroid Tools'
  dies during the call. Catch `RemoteException`/`DeadObjectException` and drop the call: what brings you back is
  under Lifetime.
- Never on your main thread (the call may start Retroid Tools' process). Use one sending thread per process, so calls
  arrive in order; a single-thread executor that sends the latest state is enough.
- Retroid Tools answers at once (it records the call and acts on it later) and never calls you back from inside.
- Retroid Tools turns the provider off while no feature of its own uses sessions, that is while both its controller
  shortcuts and its sleep mode are off (the provider component's enabled state): `acquire...` returns null then, and nothing of Retroid Tools starts. When it turns on again, it asks for
  your sessions (Lifetime).

| method | arg | extras | meaning |
|---|---|---|---|
| `set` | session id | `version`, `seq`, `token`, `kind`, `state`, attributes | opens the session, or replaces its whole state |
| `close` | session id | `version`, `seq`, `token`, optionally `reason` | the session is over |
| `launch` | target package | `version`, hint keys | a launcher starts something in another app (see Launch hints) |

Every reply: `version` (int, Retroid Tools' protocol version), `token` (IBinder, Retroid Tools'), `ok` (boolean;
false with `error`, a string for your log, if the call was refused: bad id, unknown method, missing permission).

- Session id: 1 to 32 letters, digits, `.`, `_` or `-`, chosen by your app and stable for what it names (`stream`,
  `voice`, `content`). A session is known by your package and its id: `set` with an open id replaces it.
- `set` always carries the complete state (all attributes), never a difference: a missing attribute is unknown or
  absent. Re-sending a `set` changes nothing, so re-announcing is always safe.
- `seq` (long): counts up across all your process's calls. A call whose `seq` isn't above the last one seen for that
  session is ignored (a re-send that crossed a newer state).
- `token` (IBinder): one `new Binder()` per process, the same object in every call.
- `version` (int): 1.

## Sessions

| key | type | |
|---|---|---|
| `kind` | string | `emulator`, `stream`, `voice`, `watch`, `share`; another value is kept as an unknown kind |
| `state` | string | `starting` (loading, connecting), `active`, `paused` (on hold: menu open, parked, playback paused), `idle` (open with nothing in it: RetroArch without content), `suspended` (disconnected on purpose, resumed when the user comes back: Athena at screen off; holds nothing) |
| `title` | string | what the user would call it: the game, the channel. At most 80 characters |
| `background` | boolean | it goes on while another app is in front (a backgrounded stream, a share) |
| `fps` | float | the frame rate its picture runs at (the content's, the stream's); absent if none or unknown |
| `audio` | boolean | it plays sound now (not muted) |
| `mic` | string | `on` (the microphone is in use or sent), `muted` (open but muted), `off` |

Apps state facts, never what Retroid Tools should do: whether a voice chat keeps the device awake is Retroid Tools'
decision, not Mumla's.

### Kinds and their keys

| kind | who | keys |
|---|---|---|
| `emulator` | RetroArch | `core` (library file, `mgba_libretro_android.so`), `corename` (`mGBA`), `content` (path or `content://` URI; absent without content), `hotkeys` (below), `menu` (boolean: its menu is open), `netplay` (`host` or `client`; absent when off) |
| `stream` | Athena | `host` (the host's name, as in Athena), `app` (the game's name), `pip` (boolean) |
| `voice` | Mumla | `server` (the label the user gave it, never an address), `channel`, `deafened` (boolean), `comm_mode` (boolean: it holds Android's communication mode; Mumla doesn't send it), `camera` (boolean: it sends a webcam) |
| `watch` | Teevee | `channel`, `floating` (boolean: Teevee's own window over another app) |
| `share` | Teevee | `channel`, `target` (`screen` or `app`; Teevee doesn't send it) |

`mic` for `voice`: `on` while transmitting is possible (continuous, voice activity or push-to-talk), `muted` when self
muted, `off` when deafened or not sending. For `stream`, Athena's microphone setting during the stream.

### RetroArch's hotkeys

`hotkeys` (string): the button sets that work a RetroArch hotkey, as RetroArch's own input check sees them now: after
retroarch.cfg, the core, content-folder and game overrides, the menu's changes, and the attached controllers'
autoconfig profiles for what the config leaves unset, on the port the hotkeys are read on (port 1, or player 1's
with "Hotkeys follow player 1"; other ports' controllers sharing it are left out). Space-separated groups
`name:key[+key...]`:

- `name`: the bind's name without `input_` and `_btn` (`menu_toggle`, `save_state`, `fast_forward`), or `menu_combo`
  and `quit_combo` for the gamepad combos. For information and logs only.
- keys: Android keycodes (RetroArch's Android joypad binds by keycode), the whole set to hold, with the hotkey enable
  button included when one is set (`enable_hotkey` alone is never a group). Hats, axes and keyboard binds are left out.
- `""` (empty): no hotkey is on a button. Key absent: RetroArch doesn't know yet.

```
hotkeys = "menu_toggle:109+102 save_state:109+103 load_state:109+104 fast_forward:109+105 menu_combo:96+97+102+103"
```

RetroArch sends a new `set` whenever the string changes: content loaded (overrides), a controller connected or gone,
the menu closed after its binds changed. It compares with the last string it sent, so nothing else costs anything.

## Lifetime

No heartbeats, no timeouts:

1. Close each session when it ends (`close`); also in `onDestroy` or a service's stop, wherever your app tears down
   what the session describes.
2. Your process dying closes your sessions: Retroid Tools links to your `token` (`linkToDeath`).
3. Retroid Tools' process dying: link to the `token` in its reply; when it dies, `set` all your open sessions again on
   your sending thread (this starts it again).
4. While you have a session open, register a receiver (in code, never in the manifest, so it can't start your
   process) for `local.retroid.tools.action.SESSIONS_RESYNC`, with the broadcast permission
   `local.retroid.tools.permission.SESSIONS_HOST` (only Retroid Tools holds it), `RECEIVER_EXPORTED`. On it, `set`
   all your open sessions again. Retroid Tools sends it to each package with the meta-data when its provider starts or
   turns on (after an update, a crash, a feature turned on).
5. The same receiver also takes `local.retroid.tools.action.SESSIONS_SLEEP` (same permission): Retroid Tools' sleep
   mode is starting (Wi-Fi, Bluetooth and apps may go off next). Sent to each package with an open session, before
   sleep mode changes anything. End what shouldn't go on while the device sleeps: Teevee ends a watch (the user,
   2026-12-13). Nothing to answer; a session that goes on stays as it is.

Retroid Tools stores no session: after its own restart it knows only what is re-announced, so nothing stale survives.

## Launch hints

A launcher (Cocoon Imago) says what it starts in another app, just before `startActivity`; a hint opens no session.

| key | |
|---|---|
| `content` | the ROM or file: path or URI, as passed to the player |
| `core`, `config` | RetroArch's `LIBRETRO` and `CONFIGFILE` extras, when set |
| `title`, `platform` | the game's and the platform's names, as the launcher shows them |

Retroid Tools gives `title` to the session the player opens within 30 seconds with the same `content`, if that session
has none. A player that announces no sessions gets none. Counting the target as a game for the refresh rate is planned:
today a hint changes nothing else. No app sends hints yet.

## Relay

Retroid Tools tells an app that asks for it which stream runs, so a launcher can track the game (Cocoon Imago). The
listener declares the capability `session-listener:1` (CAPABILITIES.md), holds `local.retroid.tools.permission.SESSIONS`
and has a manifest receiver for `local.retroid.tools.action.SESSION_CHANGED` that requires
`local.retroid.tools.permission.SESSIONS_HOST` of the sender; it acts on it only while a Retroid Tools signed with its
own key is installed, as without one any app could define that permission. Retroid Tools finds its listeners by that
receiver. Only sessions of kind `stream` are relayed.

| extra | |
|---|---|
| `version` | int, the protocol's |
| `package`, `id` | whose session it is |
| `kind` | `stream` |
| `state` | as in the session, or `closed`: it is over (closed, or its app's process died) |
| `title`, `app` | as in the session; when closed, as they last were. Never the host's name |

- Sent when the session opens or closes and when one of these values changes; not for other keys (`background`, `mic`).
  In order. After Retroid Tools restarts the apps announce again, so an open one is told again, unchanged.
- Nothing is sent when Retroid Tools stops hosting sessions: silence is no `closed`. A listener keeps working as if
  there were no relay, and doesn't wait for one.
- `suspended` is still open. A stream that is replaced closes first, then the next one starts.

## Limits

- Send on change only: never per frame, per statistics tick or per talk burst. A few calls per session per minute at
  most; Retroid Tools refuses `set` and `launch` calls beyond 10 per second per app (`close` always gets through).
  After a refused `set`, send the latest state once more 1 to 2 s later, at most once per change (the library does).
- At most 8 open sessions per app; strings at most 256 characters (`content`, `config` and `hotkeys` 1024; a longer
  `title` is cut to 80); `fps` 0 to 1000. An unknown key is ignored, so newer keys may be sent to any version; a known
  key of the wrong type or value, or past its length, refuses the whole call (`error` names it).
- Nothing a session carries is written to disk or logged above debug level by Retroid Tools. Send no addresses,
  credentials or tokens.

## Versions

`version` 1. Keys may be added without a new version (ignored where unknown). A change of meaning gets a new version:
send its keys only after a reply says that version or more.

## What each app announces

| app | session | `set` when | `close` when |
|---|---|---|---|
| RetroArch | `content`, kind `emulator` | the activity starts (`idle`, hotkeys of the base config); content loaded (`active`, core, content, `fps`, hotkeys after overrides); menu opened or closed (`paused`/`active`, `menu`); hotkeys changed; Netplay on/off | RetroArch exits |
| Athena | `stream`, kind `stream` | connecting (`starting`); connected (`active`, host, app, `fps`, `mic`); kept in the background or back in front (`background`); parked decoder (`paused`); microphone toggled; picture-in-picture | disconnected, whatever the cause |
| Mumla | `voice`, kind `voice` | connecting or reconnecting (`starting`); synchronized (`active`); channel, mute, deafen, webcam changes | disconnected for good (not while it reconnects) |
| Teevee | `watch`, kind `watch` | connecting, live, floating or not, muted or not | the watch ends or fails |
| Teevee | `share`, kind `share` | connecting, streaming, audio | the share stops |
| Cocoon Imago | (`launch`) | before starting a game in another app | |

## What Retroid Tools does with them

Code paths are Retroid Tools': `core/` = its plain Java, `app/` = the APK. "planned" rows are not built.

| session | Retroid Tools | status |
|---|---|---|
| `emulator` `hotkeys` | Shortcuts and modifiers in RetroArch use them the moment they arrive and on every change; no root read of RetroArch's config, `/proc` or history for a RetroArch with the meta-data | done: core `sessions/EmulatorHotkeys`, `hotkey/Shortcuts.activeIn`, `hotkey/Modifiers.activeIn`; app `HotkeyService.hotkeysOf` |
| `emulator` `fps` | "60 Hz outside games" takes its rate from it (today it goes by the app's category and the chosen apps, `RefreshPolicy`) | planned |
| `emulator` | Never holds sleep mode: a game left open at screen off sleeps like anything else | done: core `sessions/SleepHolds.holds` |
| `stream` `fps` | Full rate while in front at `fps` above 60 | planned |
| `stream` `mic` | The Settings tab's Athena microphone switch follows the session, without binding Athena (today: Athena's `ATHENA_MIC` broadcast and the shortcut actions' LIST) | planned |
| `stream` | Never holds sleep mode (Athena at screen off, below) | done: core `sessions/SleepHolds.holds` |
| `voice` | Sleep mode waits while `starting` or `active` | done: core `sessions/SleepHolds.holds` |
| `voice` `comm_mode` | CallMode lets go when the only other holder of the communication mode is a voice session that drops it or closes (today it reads `dumpsys audio` every 15 s) | planned |
| `watch` | Sleep mode waits while `starting` or `active` with `audio` true; a muted watch doesn't | done: core `sessions/SleepHolds.holds` |
| `share` | Sleep mode waits while `starting` or `active` | done: core `sessions/SleepHolds.holds` |
| any open session | `SESSIONS_SLEEP` tells its app that sleep mode starts (Teevee ends a watch) | done: app `Sessions.notifySleep` |
| any `suspended` session | Sleep mode's "Close apps" leaves its package's tasks, and its freezing skips the package | done: core `sessions/SleepHolds.spared`; app `SleepRun` |
| `stream` | Told to the apps that listen, on each change of its state or game (Relay, above) | done: core `sessions/SessionRelay`; app `Sessions.relay` |
| `launch` `title` | Goes to the matching session | done: core `sessions/SessionTable.titled` |
| `launch` | The target counts as a game for the refresh rate | planned |
| all | The battery log tags its samples with the open sessions' spans (a battery estimate per game or stream) | planned |

Only these hold sleep mode: Mumla's voice, Teevee's share, Teevee's watch with sound (core `SleepHolds`). Holds are
event-driven: while sleep mode waits on one, a change of the sessions (or of the call services, below) checks again at
once instead of at the next minute's poll. Apart from `suspended` sessions, sessions don't change what sleep mode
closes or freezes.

### Athena at screen off

At screen off Athena suspends the stream at once: it disconnects
without quitting the game on the host, keeps its task and service, and sets its `stream` session to `suspended`. The
device then reaches full sleep (Wi-Fi off as configured); the host game runs on. On wake Athena waits for Wi-Fi and
resumes by itself; Retroid Tools triggers nothing.

- A `stream` never holds sleep mode.
- Sleep mode must not end the suspension: its "Close apps" leaves the tasks of a package with a `suspended` session,
  and its freezing skips that package (`SleepHolds.spared`).
- A Retroid Tools that doesn't spare `suspended` packages closes Athena's task in sleep mode (no automatic resume).

### Until every app announces

- RetroArch: the root read of its config, overrides and autoconfig stays as the fallback for a RetroArch without the
  meta-data (the official app, an older fork build), until every device the user cares about runs the fork.
- Sleep mode's other checks stay, for every app (mode stack, recordings, players, foreground
  services of type microphone or phoneCall), but the daemon learns of foreground-service changes from an
  `IProcessObserver` (registered once sleep mode is on; core `FgsTracker`) instead of reading `dumpsys activity
  services` at each check. One `dumpsys` read at registration seeds it with what already runs; `dumpsys` stays the
  fallback when the observer can't be registered.

The daemon (sleep mode) can't call the provider: `:hotkey` sends it the open sessions over its socket on
each change (protocol `sessions`, core `SessionSnapshot`: package, id, kind, state and `audio`, nothing else), and
again when a daemon starts. As sleep mode starts, the daemon broadcasts `local.retroid.tools.action.SLEEP_STARTED` to
`:hotkey` (only senders holding `DUMP`, as shell does), which sends SESSIONS_SLEEP to the apps.

## Cost

Measured on the Nova 2026-12-13 (build 1.18.0-68-g03ed225: provider on, sleep mode on, process observer registered,
no session open), CPU time in 10 ms ticks:
- Screen on, 60 s idle (`:devicetest:powerCheck`): `:hotkey` 0, the daemon's binder threads (process observer) 0. No
  wake lock, alarm or job of ours beyond the battery log's two jobs. The daemon's main thread used 16-27 ticks a minute:
  fan control polling the temperature while the screen is on (it was on there), not sessions.
- Screen off, steady: 0 ticks in 30 s for the whole daemon; `:hotkey` 0 over 170 s. (The few seconds right after the
  screen goes off cost ~0.6 s of CPU: the fan stopping, the fan guard, sleep mode arming its alarm.)
- A provider call and a snapshot happen only when a session changes; the observer's calls are oneway and few (a
  foreground service starting or stopping). So the session record and the observer add well under 1 mA, far inside
  the 10 mA budget. The total draw with the screen off and adb sampling it (device kept awake) was ~258 mA: that is
  the device, not attributable here.

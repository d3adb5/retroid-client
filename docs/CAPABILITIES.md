# Capability declarations

**Version 1** (2026-12-19). How an app of the family tells its peers which links it speaks, so a peer uses a new
link only when the other end has it, and keeps working with an older or stock peer.

## Declaring

One application meta-data, on `<application>`:

```xml
<meta-data android:name="local.retroid.capabilities" android:value="sessions:1 netplay:4 achievements:1 notice-style-reader:1" />
```

- Tokens separated by white space, each `name:N` or a bare `name` (= `name:1`).
- `name` is `[a-z0-9-]+`; `N` an integer ≥ 1. A higher level includes everything below it.
- Readers ignore tokens they don't know and malformed ones; a name given twice counts at its highest level.
- A peer reads it with `PackageManager.getApplicationInfo(pkg, GET_META_DATA)` (the package must be visible:
  `<queries>`). Not installed, or no meta-data = nothing declared.

Parsers: this library's `protocol.Capabilities` (Retroid Tools), this library's `PeerCapabilities` reads a package's
(Android); copies in Cocoon Imago's `cocoon-core` (with tests) and in the RetroArch fork next to `RetroSessions.java`.

## The compatibility rule

**A missing declaration never turns off something that works today.** Every link that existed before this spec keeps
its old detection as the fallback for peers without the meta-data (a versionName check, the older meta-data, simply
sending); the token only decides new behaviour, or picks the better path when both ends have it. A new link (one
added together with its token) is used only when the peer declares the token at the needed level. Nothing waits for
a peer: an absent or refusing peer is a no-op.

The token says whether a link is worth trying; the version inside each message stays the authority on how to talk. A
reader that would drop a fallback because of a token also checks that the peer holds the link's permission.

## Tokens

| Token | Level | Declared by | Means | Used by | Fallback without it |
|---|---|---|---|---|---|
| `sessions` | 1 | RetroArch fork, Retroid Tools | Announces sessions (SESSIONS.md); on Retroid Tools only: hosts them | Retroid Tools (hotkeys from the session, RESYNC targets); Cocoon Imago (skips RETROARCH_LAUNCH for such a RetroArch) | The meta-data `local.retroid.tools.sessions` (kinds), as before |
| `netplay` | 1 | RetroArch fork ≥ `-retroid.1` | Launch extras `NETPLAY_HOST`, `NETPLAY_CONNECT`, `NETPLAY_PORT`, `NETPLAY_NICK` | Cocoon Imago | versionName contains `-retroid` (level from `-retroid.N`: 1 → 1, ≥ 2 → 2); else the command port |
| `netplay` | 2 | RetroArch fork ≥ `-retroid.2` | Adds `NETPLAY_MITM_SESSION` (relay joins) | Cocoon Imago | as above |
| `netplay` | 3 | RetroArch fork ≥ `-retroid.9` | Adds `NETPLAY_OWN_PASSWORD` (below) | Cocoon Imago | Not sent; the versionName never gives this level. A fork below 3 answers every room's password request with its own password |
| `netplay` | 4 | RetroArch fork (first release after `-retroid.9` that declares it) | Adds `NETPLAY_PASSWORD` with `NETPLAY_PASSWORD_ROOM`, and `NETPLAY_PASSWORD_ASK` (below); `NETPLAY_OWN_PASSWORD` counts only with the last as proof of the launcher | Cocoon Imago, for a RetroArch signed with its own key | Not sent; RetroArch asks in its own dialog |
| `achievements` | 1 | RetroArch fork; Cocoon Imago | RetroArch reports each unlock to Cocoon Imago; Cocoon Imago takes them (below) | each other | None: a new link. Cocoon matches unlocks by RetroAchievements' times |
| `retroarch-launch` | 1 | Cocoon Imago (sender), Retroid Tools (receiver) | The `RETROARCH_LAUNCH` broadcast | — (informational) | Sent as before |
| `launch-game` | 1 | Cocoon Imago | The `LAUNCH_GAME` activity | — (Athena resolves the activity) | As before |
| `switch-game` | 1 | Athena (a player) | Starting another of its games ends the running one itself, with at most one question; it takes the launch extra `KEPT` (below) | Cocoon Imago (launches without its own dialog and without closing the player) | Cocoon asks to close the player and force-stops it |
| `session-listener` | 1 | Cocoon Imago | Takes the relay of open stream sessions (SESSIONS.md, "Relay") | Retroid Tools (sends it to nobody else) | None: a new link. The launcher tracks only what it launched |
| `running-game` | 1 | Cocoon Imago (a launcher) | Tells the name, platform and art of the game it started in a player (below) | Retroid Tools (its "what is running" card and the grid's marks) | None: a new link. Retroid Tools shows what the session says (file, core, title) |
| `library-changed` | 1 | Cocoon Imago | The `LIBRARY_CHANGED` receiver | — (Athena sends it unconditionally) | As before |
| `notice-style` | 1 | Retroid Tools | `notice_style.cfg` and the `notice_style` call (NOTICE_STYLE.md) | — | As before |
| `panel-look` | 1 | Retroid Tools | Answers the `look` call: the Quick Panel's look (PANEL_LOOK.md) | Athena | None: a new link. The app keeps its own look |
| `panel-host` | 13 | Retroid Tools | Shows other apps' Quick Panel tabs (PANEL_TABS.md) | — (informational) | As before |
| `panel-tab` | 13 | Mumla, Teevee | Offers a Quick Panel tab (PANEL_TABS.md) | — (informational) | As before |
| `actions-host` | 3 | Retroid Tools | Lists and runs other apps' shortcut actions (SHORTCUT_ACTIONS.md) | — (informational) | As before |
| `shortcut-actions` | 3 | Athena, and any app that offers actions | Offers shortcut actions (SHORTCUT_ACTIONS.md) | — (informational) | As before |
| `notice-style-reader` | 1 | Athena, RetroArch fork | Draws its notices in the published style (NOTICE_STYLE.md) | — (informational) | As before |

Host and provider have separate tokens. The level of the last five is the protocol version of the spec named. Builds
made before a token existed don't declare it.

Tokens marked "informational" are declared so a future change can depend on them; nothing reads them today.

## Netplay with the user's own password (`netplay:3`)

- `NETPLAY_OWN_PASSWORD` (string, anything but `false`) beside `NETPLAY_CONNECT`: that one join answers the room's
  password request with the password set in RetroArch (`netplay_password`). Refused, RetroArch joins again and asks the
  user. Without the extra, or with no password set, it asks at once, as stock RetroArch does.
- From level 4 the extra counts only when the launch proves it comes from a known launcher (next section); otherwise the
  user is asked. Level 3 alone (`-retroid.9`) takes it from any app.
- The extra never carries a password. The answer gives the host a salted hash of the user's password, so a launcher
  sends the extra only for rooms it takes for the user's own. Cocoon Imago: only a passworded room on the local network.
  Lobby and relay rooms never get it, whatever their host is named: a name can be copied.
- `NETPLAY_NICK` (level 1) replaces the nickname set in RetroArch. Cocoon Imago doesn't send it: the
  user's nickname applies.

## A room's password asked by the launcher (`netplay:4`)

These extras go beside `NETPLAY_CONNECT` and count for that one join; with `NETPLAY_HOST` they are ignored. What a
launch says of passwords (`NETPLAY_OWN_PASSWORD` too) is for the room it joins, by address, port and relay session: when
its content never loads and another room is joined later, from RetroArch's menu, that one gets no answer and the dialog
asks.

- `NETPLAY_PASSWORD` (string, at most 127 bytes of UTF-8): the join answers the room's password request with it. It
  wins over `NETPLAY_OWN_PASSWORD`; empty = absent.
- `NETPLAY_PASSWORD_ROOM` (string): the room `NETPLAY_PASSWORD` is for, `<address>|<port>|<session>` with the launch's
  own `NETPLAY_CONNECT`, `NETPLAY_PORT` and `NETPLAY_MITM_SESSION` (nothing after the last bar without one). RetroArch
  ignores a password without it, or with another room's.
- `NETPLAY_PASSWORD_ASK` (`PendingIntent` of the launcher's): the launcher asks the user itself. Where RetroArch would
  open its password dialog for that join, it sends the `PendingIntent` instead and quits: the host refused the answer,
  or it asks and the launch gave none (also `NETPLAY_OWN_PASSWORD` with no password set). Nothing is added to it: the
  launcher knows what it sent. A launcher makes it immutable, one-shot and explicit (its own activity). If it can't be
  sent, RetroArch joins again and opens its dialog, as at level 3.
- `NETPLAY_PASSWORD_ASK` also proves who launches, which `NETPLAY_OWN_PASSWORD` needs from this level on: RetroArch's
  activity is exported, and any app could name a server of its own and be handed the hash of the user's password. The
  system records a `PendingIntent`'s creator; RetroArch takes it for a known launcher when that app is signed with
  RetroArch's own key (as for the signature permissions between the apps) and visible to it (`<queries>`: Cocoon
  Imago, Retroid Tools). Anything else, also a stock RetroArch or a launcher signed otherwise: the dialog, no error.
- A launch Android redoes (from the recent apps, `FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY`, or with a saved state after
  the process died) joins again without any of these extras, `NETPLAY_OWN_PASSWORD` included, and the dialog asks: the
  room at that address may be another by then.
- The proof says who made the `PendingIntent`, not who sent the launch: on Android 13 a `singleInstance` activity
  can't learn its sender, and nobody but the system can read what a `PendingIntent` targets.
- A launcher that sends `NETPLAY_OWN_PASSWORD` but leaves the question to RetroArch cancels its `PendingIntent` before
  the launch: the creator still shows, and the send that fails opens the dialog. It sends the pair at level 3 too,
  where the second extra is ignored. A launcher gives such a `PendingIntent` to RetroArch alone: whoever holds one of
  its, from a notification too, could pass it on as proof.
- Without either extra a join asks in the dialog, as at level 3 without `NETPLAY_OWN_PASSWORD`.
- The password travels only in the launch intent, which a launcher makes explicit (RetroArch's component): an implicit
  one could be resolved to another app. RetroArch keeps it in memory until the host accepts or refuses it, or the join
  ends without asking (a launch whose content never loads: until that process's next join, whatever the room, or
  launch); it takes it off its activity's intent once read and never writes it to its config, arguments or log. The
  system holds the launch intent while RetroArch's activity lives, and gives it again to an activity it restarts. A
  launcher never logs or stores it, and leaves these extras out of anything it relays about the launch
  (`RETROARCH_LAUNCH`).
- Any app can take RetroArch's package name where RetroArch isn't installed, and declare a level. So a launcher hands
  a password only to a RetroArch it knows: Cocoon Imago to one signed with its own key; it treats any other as level 3.
  The official RetroArch declares no level, so there is nothing to check it for.
- RetroArch's activity is exported, so any app can send these extras, and they need no proof. It gains nothing by
  it: `NETPLAY_PASSWORD` is the sender's own secret (its hash tells the room's host nothing of the user's), and the
  `PendingIntent` runs as its creator, gets nothing added and carries no answer back.
- The host gets a salted hash, as from the dialog.

## Another game of a running player (`switch-game:1`)

- A launcher that starts a game (`VIEW` of its file) in a player declaring the token leaves the running one to it: no
  dialog, no force-stop. The player ends its game or stream itself, and asks once if the start would lose something
  (Athena: the host would quit a running game).
- Such a start carries `net.d3adb5.cocoon.extra.KEPT`, a `PendingIntent` of the launcher's. The player sends it, once
  and with nothing added, when the picked game doesn't start after all: the user cancelled or went on with the running
  game, or the host can't be reached. It sends nothing when the game starts. The launcher then tracks the game from
  before again, if it still runs.
- The launcher makes it immutable, one-shot and explicit (its own unexported receiver) and cancels it with its next
  start of that player: a send that fails is no error. The player takes it only from a creator it knows (Cocoon's
  packages) and never needs it: another launcher's start has none.
- Opening the player itself (its icon, a shortcut) is no such start.

## The running game (`running-game:1`)

A session (SESSIONS.md) knows a RetroArch game by its file and core and a stream by its title. The launcher that started
it knows how it shows the game, and says so when asked.

- Retroid Tools calls method `running_game` on authority `net.d3adb5.cocoon.running`, argument = the player's package, on
  an unstable `ContentProviderClient`, off its main thread. It asks only a package that declares the token and is signed
  with its own key, as the authority alone proves nothing.
- Extras: `version` (int, 1) and one of `content` (an `emulator` session's `content`: path or URI) and `title` (a
  `stream` session's `app`, else its `title`).
- Reply: `version` (int, 1), `ok` (boolean); for a game the launcher started in that player, and still tracks there,
  `name`, and where it has them `platform` (as it shows it, "Game Boy Advance") and `art`. `ok` without `name`: no such
  game (started elsewhere, or another one opened in the player since). `ok` false: refused, or it failed.
- `art` is a `content://` URI of the same authority, read with `openInputStream`; another picture of the game has
  another URI. It is never sent as bytes, and art the launcher has only as a link is left out.
- Permission `local.retroid.tools.permission.SESSIONS_HOST` on the provider, checked again in `call()`: only Retroid
  Tools holds it. The launcher also answers only a caller signed with its own key: while Retroid Tools isn't installed
  nobody defines that permission, so any app could.
- Asked only while a card or mark of such a session shows. A known game isn't asked about again while its session runs;
  an unknown one is when the panel or grid opens again or the session's state changes, as the launcher may not track it
  yet. The launcher reads its own database at the call and keeps nothing for it.
- Asking starts the launcher's process if Android had closed it.

## Achievement unlocks: RetroArch → Cocoon Imago (`achievements:1` on both)

- RetroArch calls `ContentResolver.call` on authority `net.d3adb5.cocoon.achievements`, method `unlock`, only when
  the provider's package declares `achievements:1`. Permission `net.d3adb5.cocoon.permission.ACHIEVEMENTS`
  (signature, declared by Cocoon Imago, requested by RetroArch; both signed with the retroidtools key).
- Extras: `version` (int, 1), `game_id` (int, RetroAchievements' game id), `achievement_id` (int), `title`,
  `description`, `badge` (badge name), `points` (int), `hardcore` (boolean), `time` (long, ms since the epoch on the
  sending device's clock), `content` (the loaded content's path).
- Reply: `version` (int), `ok` (boolean). Off the emulation thread; one attempt, no retry; a failure is dropped.
- Cocoon Imago keeps the reports (its own small store) and lets them decide the session's unlock list when the
  session's emulator declares `achievements` (docs/cocoon-patch/achievements-plan.md in the workspace).

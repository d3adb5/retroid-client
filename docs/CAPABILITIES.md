# Capability declarations

**Version 1** (2026-12-19). How an app of the family tells its peers which links it speaks, so a peer uses a new
link only when the other end has it, and keeps working with an older or stock peer.

## Declaring

One application meta-data, on `<application>`:

```xml
<meta-data android:name="local.retroid.capabilities" android:value="sessions:1 netplay:3 achievements:1" />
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
| `achievements` | 1 | RetroArch fork; Cocoon Imago | RetroArch reports each unlock to Cocoon Imago; Cocoon Imago takes them (below) | each other | None: a new link. Cocoon matches unlocks by RetroAchievements' times |
| `retroarch-launch` | 1 | Cocoon Imago (sender), Retroid Tools (receiver) | The `RETROARCH_LAUNCH` broadcast | — (informational) | Sent as before |
| `launch-game` | 1 | Cocoon Imago | The `LAUNCH_GAME` activity | — (Athena resolves the activity) | As before |
| `library-changed` | 1 | Cocoon Imago | The `LIBRARY_CHANGED` receiver | — (Athena sends it unconditionally) | As before |
| `notice-style` | 1 | Retroid Tools | `notice_style.cfg` and the `notice_style` call (NOTICE_STYLE.md) | — | As before |
| `panel-host` | 13 | Retroid Tools | Shows other apps' Quick Panel tabs (PANEL_TABS.md) | — (informational) | As before |
| `panel-tab` | 13 | Mumla, Teevee | Offers a Quick Panel tab (PANEL_TABS.md) | — (informational) | As before |
| `actions-host` | 3 | Retroid Tools | Lists and runs other apps' shortcut actions (SHORTCUT_ACTIONS.md) | — (informational) | As before |
| `shortcut-actions` | 3 | Athena, and any app that offers actions | Offers shortcut actions (SHORTCUT_ACTIONS.md) | — (informational) | As before |
| `notice-style-reader` | 1 | Athena, RetroArch fork | Draws its notices in the published style (NOTICE_STYLE.md) | — (informational) | As before |

Host and provider have separate tokens. The level of these five is the protocol version of the spec named. Builds made
before a token existed don't declare it.

Tokens marked "informational" are declared so a future change can depend on them; nothing reads them today.

## Netplay with the user's own password (`netplay:3`)

- `NETPLAY_OWN_PASSWORD` (string, anything but `false`) beside `NETPLAY_CONNECT`: that one join answers the room's
  password request with the password set in RetroArch (`netplay_password`). Refused, RetroArch joins again and asks the
  user. Without the extra, or with no password set, it asks at once, as stock RetroArch does.
- The extra never carries a password. The answer gives the host a salted hash of the user's password, so a launcher
  sends the extra only for rooms it takes for the user's own. Cocoon Imago: a passworded room on the local network, or
  a passworded lobby room under the Netplay nickname set in RetroArch (not the default one).
- `NETPLAY_NICK` (level 1) replaces the nickname set in RetroArch. Cocoon Imago doesn't send it: the
  user's nickname applies.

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

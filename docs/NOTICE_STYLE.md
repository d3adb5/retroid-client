# Notice style

Retroid Tools publishes one style for on-screen notices ("Saved state", "Microphone on", a stream's warnings), so
that apps on the device draw theirs alike: pills on the Quick Panel's background, its text and accent. Each app draws
its own notices natively (no overlay from Retroid Tools over a game); this file only tells them how.

## Where

Two routes to the same text:

- **File**, for apps with all-files access (the RetroArch fork: up to `-retroid.8`, and again since it
  declares `notice-style-reader`, CAPABILITIES.md):
  `/sdcard/Android/media/local.retroid.tools/notice_style.cfg` (shared storage;
  `Context.getExternalMediaDirs()[0]` of Retroid Tools). Nothing to set up on a device. Android 11+ closes another
  app's non-media files there to apps without all-files access.
- **Provider**, for every other app (Athena): `ContentResolver.call(Uri.parse("content://local.retroid.tools.notice"),
  "notice_style", null, null)` returns a Bundle with `version` (int, 1) and `style` (String: the file's exact text,
  `enabled = false` while the switch is off). The caller needs `local.retroid.tools.permission.SESSIONS`
  (signature|knownSigner: apps signed with Retroid Tools' key or the known Mumla/Teevee key; declare it with
  `<uses-permission>`). No query, insert or change notifications: call it when your notices are first needed and on
  each start of what shows them (a stream); Retroid Tools missing or the call failing = your own style.

Retroid Tools rewrites the file when its look changes (Settings > Panel and grid look, a look.conf pushed with adb once
the settings open) and when the switch below changes; only when the content would differ. File readers: read it when
your notices are first needed and again after it changes (its modification time), not on every notice.

## Off switch

Settings > Panel and grid look > **Retroid Tools style notifications**, off by default. Off writes `enabled = false`:
every app then draws its notices as it always did. No file, an unreadable file or `enabled = false` all mean the same.

## Format

UTF-8 text, one `key = value` per line; `#` starts a comment line. Values may be quoted (`key = "value"`, RetroArch's
config style). Unknown keys are ignored, a missing or bad value keeps your default, so a reader of version 1 keeps
working with later versions. Colors are `#RRGGBB` (opacity is a key of its own).

| key | version | meaning |
|---|---|---|
| `version` | 1 | format version, `1` |
| `enabled` | 1 | `true`: draw notices in this style; `false`: as you always did |
| `background` | 1 | the pill's color (the panel's background) |
| `background_opacity` | 1 | its opacity in percent, at most 92 (lower when the panel is see-through) |
| `text` | 1 | the notice's text |
| `text_secondary` | 1 | a second, dimmer line (a detail, a count) |
| `accent` | 1 | an icon, a progress bar or a highlighted word |
| `corner_dp` | 1 | corner radius of notices taller than one line |
| `pill` | 1 | `true`: one-line notices have fully rounded ends |
| `text_sp` | 1 | text size, 14 or 15 |
| `padding_h_dp` | 1 | space between the text and the pill's sides |
| `padding_v_dp` | 1 | space above and below the text |
| `elevation_dp` | 1 | shadow, as the panel's (0: none) |

Example:

```
# Retroid Tools notice style; format: NOTICE_STYLE.md in Retroid Tools' repository
version = 1
enabled = true
background = #2B2930
background_opacity = 92
text = #E6E1E5
text_secondary = #CAC4D0
accent = #D0BCFF
corner_dp = 16
pill = true
text_sp = 15
padding_h_dp = 16
padding_v_dp = 8
elevation_dp = 6
```

Keep what must stay out of a game's way (a frame counter, a transparent overlay) as it is: the style is for notices,
not for every element on screen. Reference reader: this library's `NoticeStyle.parse`
(`NoticeStyle.bounded()` keeps the numbers within what is safe to draw).

# Panel look

The look of Retroid Tools' Quick Panel, for apps on the device that offer to draw their own menus, settings and dialogs
alike (Athena). The app keeps a look of its own and a switch to follow the panel's; Retroid Tools only answers what the
panel looks like now. Apart from [NOTICE_STYLE.md](NOTICE_STYLE.md): that one styles messages and has an off switch in
Retroid Tools, which doesn't touch this one.

## Where

`ContentResolver.call(Uri.parse("content://local.retroid.tools.notice"), "look", null, null)`, the notice style's
provider, returns a Bundle with `version` (int, 1) and `look` (String: the lines below). The caller needs
`local.retroid.tools.permission.SESSIONS` (signature|knownSigner; declare it with `<uses-permission>`) and
`local.retroid.tools` in its `<queries>`.

Ask only a Retroid Tools that declares the capability `panel-look:1` ([CAPABILITIES.md](CAPABILITIES.md)); an older one
answers null. Reference reader: this library's `PanelLookClient` (`peer` says whether Retroid Tools is absent, older or
ready; `read` returns a `PanelLook` or null).

There is no change signal, and nothing should poll. Read off the main thread when the app starts, when a stream (or
whatever shows the menu) starts and when a screen that follows the look comes to the front; keep the last answer and
open with it at once.

## The values

`key = value`, one per line, in any order. Colors are `#RRGGBB`, opaque. Numbers are whole; the suffix says the unit
(`_dp`, `_sp`, `_ms`), opacities and the dim are percent.

Retroid Tools sends resolved values: a color never set is the one the panel's theme gives it, in the light or dark mode
Android is in at that moment; a default is sent as its number. Only a key marked "if set" may be left out.

| key | version | values | the panel's | for |
|---|---|---|---|---|
| `background` | 1 | color | `panel.background` | behind menus, settings, lists and dialogs |
| `text` | 1 | color | `panel.text` | titles and values |
| `text_secondary` | 1 | color | `panel.text_secondary` | explanations, icons, hints |
| `accent` | 1 | color | `panel.accent` | switches, the selected category, the focus frame |
| `danger` | 1 | color | `controls.danger_color` | a destructive button |
| `focus_ring` | 1 | color | `volume.focus_color` | the ring around a focused round switch |
| `opacity` | 1 | 0 to 100 | `panel.opacity` | the background of a menu over other content |
| `dim` | 1 | 0 to 100 | `panel.dim` | the black behind such a menu |
| `menu_corner_dp` | 1 | 0 to 64 | `panel.side_corner`; 0 while the panel floats | the inner corners of a menu at the screen's edge |
| `corner_dp` | 1 | 0 to 64 | `panel.corner` | dialogs |
| `field_corner_dp` | 1 | 0 to 32 | `controls.corner` | choice fields |
| `button_corner_dp` | 1 | 0 to 64 | `list.button_corner` | buttons |
| `focus_opacity` | 1 | 0 to 100 | `list.focus_opacity` | the accent's tint on a focused row |
| `focus_corner_dp` | 1 | 0 to 48 | `list.focus_corner` | a focused row |
| `title_sp` | 1 | 12 to 22 | `list.title_size`, if set | row titles |
| `enter_ms` | 1 | 0 to 2000 | `panel.side_enter_ms` | a menu sliding in from its edge |
| `exit_ms` | 1 | 0 to 2000 | `panel.side_exit_ms` | the same, going |
| `easing` | 1 | `gentle`, `sharp` | `panel.side_easing` | both |
| `motion` | 1 | `true`, `false` | `motion.enabled` | off: pages, categories and lists change at once |
| `page_enter_ms` | 1 | 0 to 2000 | `motion.submenu_enter_ms` | a page coming in |
| `page_exit_ms` | 1 | 0 to 2000 | `motion.submenu_exit_ms` | a page going |
| `page_shift_dp` | 1 | 0 to 400 | `motion.submenu_shift` | how far pages slide |
| `page_easing` | 1 | `emphasized`, `gentle`, `sharp` | `motion.easing` | pages |

The easings as cubic Béziers (the panel's own curves, or very near), coming in and going out:

| easing | in | out |
|---|---|---|
| `emphasized` | .05, .7, .1, 1 | .3, 0, .8, .15 |
| `gentle` | 0, 0, .58, 1 | .42, 0, 1, 1 |
| `sharp` | .22, 1, .36, 1 | .4, 0, 1, 1 |

Example (an invented look):

```
version = 1
background = #10242B
text = #E3F1F2
text_secondary = #A9C4C8
accent = #F2B66D
danger = #E53935
focus_ring = #F2B66D
opacity = 84
dim = 25
menu_corner_dp = 24
corner_dp = 24
field_corner_dp = 18
button_corner_dp = 20
focus_opacity = 26
focus_corner_dp = 14
title_sp = 17
enter_ms = 320
exit_ms = 220
easing = gentle
motion = true
page_enter_ms = 300
page_exit_ms = 240
page_shift_dp = 32
page_easing = emphasized
```

## Reading

- A missing key, or a value that isn't of its kind: the app's own value for that one.
- A number outside its range: the nearest end of it.
- An unknown key: ignored. Later keys are added without a new `version`, so a reader takes what it knows from any version.
- No answer (a failure, no permission): the last answer, or the app's own look if there never was one. Retroid Tools
  absent or older: the app's own look.

Work out the rest from these: text on the accent dark or light, whichever reads better; tints of switches, fields and
lines from the text; a darker red text on a light background. Keep opaque what has nothing behind it.

Not sent, and the app's own: a menu's side, width and paddings, row heights, blur behind, and whatever is set for a
single panel tab. A screen that must not flash (a black launch screen) stays as it is.

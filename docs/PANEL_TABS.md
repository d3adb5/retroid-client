# Quick Panel tabs from other apps

Retroid Tools' Quick Panel (a controller menu opened by a shortcut) can show tabs from other apps. A tab is a list of
items your app describes: settings rows (as in Android's or Artemis' settings: a title over a summary, one focus stop
each), rows of buttons, cards of figures. The panel draws them itself, so they look like the
built-in tabs and work with the controller: the D-pad moves row by row, A acts, L1 and R1 switch
tabs. Your app gets an event whenever the user acts on an item and can send new content at any time while the tab is
shown, for live state.

Protocol version 13: a bound service and `Messenger` messages carrying `Bundle`s. This repository's client
(`PanelTabService`, the `panel/` builders, `TabProtocol`) implements a tab's side for version 13; apps may also speak
the protocol by hand. Version 2 only adds
keys, marked "(version 2)" below: a section's summary, a slider's `unit`, a slider's summary from the first content. A
version 1 panel ignores keys it does not know, so a tab may send them to any panel and lose nothing but that text.
Version 3, marked "(version 3)", adds named icons, row decorations (an icon, badges, a value, dense rows), sections
that take left and right, and one item type, `buttons` (a row of buttons). Its keys are ignored by older panels too,
but an older panel refuses a `buttons` item (an unknown type): send it only when SHOW says `version` 3 or more.
Version 4, marked "(version 4)", lets a tab send **parts** instead of items: buttons, texts and blocks of items that
the panel arranges as the user likes (Settings > Quick Panel > Tabs > Layout and look), in the tab's rows or in the
**status line** along the panel. An older panel knows nothing of parts: send them only when SHOW says 4 or more, and
items otherwise (the sample does both). Version 5, marked "(version 5)", divides the status line's center into
**zones** (some always whole, one that may scroll) and lets a button part show its icon alone (`label_shown`); send
`zones`, a `|` in `layout.status` and `label_shown` only when SHOW says 5 or more (a version 4 panel would read
`link|reconnect` as one unknown part). Version 6, marked "(version 6)", adds `style` `strong` on a `section` or `text`
(a bold title) and draws a section with nothing folded into it bare (no chevron, not a focus stop unless it takes
`keys`); an older panel ignores `style` there and draws such a section with a chevron that folds nothing.
Version 7, marked "(version 7)", adds one item type, `readings` (figures as one compact card, not rows): an older panel
refuses it (an unknown type), so send it only when SHOW says 7 or more. For every tab, a version 7 panel also keeps
focus near the focused control when a rebuild drops it (see Focus after a rebuild), and marks a `value` it cuts with
"…". Version 8, marked "(version 8)", adds **artwork** (`art` on settings rows, a content:// URI or an icon's name),
one item type, `nameplate` (a row with its art filling the background behind the title and subtitle), and two CONTENT
keys for browsing: `focus` (what to focus after a rebuild) and `back` (B goes back in the tab instead of closing the
panel). An older panel refuses a `nameplate` (an unknown type) and ignores the keys: send them only when SHOW says 8 or
more. Version 9, marked "(version 9)", adds one item type, `input` (a line of text the user types with the on-screen
keyboard, as a search line): an older panel refuses it, so send it only when SHOW says 9 or more.
Version 10, marked "(version 10)", adds one message from the tab, LAUNCH: the panel starts one of your activities
for you and closes (see Launching an activity). An older panel ignores it: send it only when SHOW says 10 or more.
Version 11, marked "(version 11)", adds one `choice` style, `auto` (the panel's own choice rule: segments when they
fit, else a dropdown field), and icons for a choice's options (`option_icons`). An older panel refuses an
unknown style: send `auto` only when SHOW says 11 or more, and `cycle` (or `list`) otherwise.
Version 12, marked "(version 12)", adds **submenus**: rows that take the panel over when A is pressed on a button that
names one (see Submenus). An older panel ignores the keys (the button sends its EVENT and opens nothing): send them
only when SHOW says 12 or more, and keep your rows otherwise.
Version 13, marked "(version 13)", adds **tabs**: a submenu may hold 2 to 4 tabs (L1/R1), and a tab's content may hold
2 to 4 **inner tabs** (L2/R2, in a bar above the status line); see Tabs in a tab. An older panel refuses a submenu with
tabs and draws nothing of inner tabs: send them only when SHOW says 13 or more, and your version 12 content otherwise.
**Removed in Retroid Tools 1.25.1** (still protocol version 13): the item types `canvas` and `grid` and the `choice`
style `inline` (only the sample used them). The panel refuses them as an unknown type or style, which refuses the
content (see below); older panels still take them.
A complete sample on this library is `paneltab-example` in Retroid Tools' repository (`./gradlew
:paneltab-example:assembleDebug`): point anyone writing a tab there.

## Declaring a tab

```xml
<service
    android:name=".MyPanelTab"
    android:exported="true"
    android:label="Mumla"
    android:permission="local.retroid.tools.permission.BIND_PANEL_TAB">
    <intent-filter>
        <action android:name="local.retroid.tools.action.PANEL_TAB" />
    </intent-filter>
</service>
```

- The label is the tab's default name; the user can rename it.
- The permission is a signature permission of Retroid Tools: only it can bind your service. Services without it are
  ignored, since any app could bind them.
- One app may declare several tabs (several services).
- New tabs start on (since protocol version 4's panel; before, off): the user can turn any tab off, and its status
  line, in Retroid Tools > Settings > Quick Panel > Tabs. A tab turned off stays off. Your tabs come after the
  built-in ones, by name.

## Lifecycle

The panel binds your service (with `BIND_AUTO_CREATE`) when your tab, if it is on, is first shown, not when the panel
opens; it keeps the binding while you are out of view and unbinds when the panel closes.
Return a `Messenger`'s binder from `onBind`. Messages from the panel (`Message.what`):

| what | name | data | meaning |
|---|---|---|---|
| 1 | SHOW | `version` (int: 13; 12 to 1 from an older panel), `status_line` (boolean, version 4: whether this tab's status line shows) | Your tab is in view. Reply to `msg.replyTo` with CONTENT now, and again whenever it changes, until HIDE. |
| 2 | EVENT | `id` (string) and, by item: `checked` (boolean, switch), `value` (int, slider), `selected` (int, choice), `action` (string, section with `keys`: `left` or `right`); nothing more for a button, or for a `buttons` row's button, whose own `id` it is (version 3), or a button part, whose part `id` it is (version 4); `text` and `action` (`change`, `submit` or `done`) from an input (version 9); a submenu's `id` and `action` `open` or `close` (version 12); an inner tab's or a submenu tab's `id` and `action` `select` (version 13) | The user acted on an item. Update your state and send CONTENT again. |
| 3 | HIDE | | Out of view (another tab, or the panel closed). Stop sending. |

Your answer:

| what | name | data |
|---|---|---|
| 100 | CONTENT | `items`: an `ArrayList<Bundle>` (`putParcelableArrayList`), one Bundle per row, in order; or (version 4) `parts` and `layout` instead (see Parts); optionally `icons` and `tinted` (version 3, see Icons), `focus` and `back` (version 8, see Browsing), `submenus` (version 12, see Submenus); `inner_tabs` instead of `items` and `inner_tab` (version 13, see Tabs in a tab) |
| 101 | LAUNCH (version 10) | `intent`: a `PendingIntent` for one of your activities; `close` (boolean, default true). See Launching an activity. |

Always send the whole content. When the controls (types, ids, ranges, units, options) are the same as before, the
panel updates values in place and focus stays where it is; otherwise it rebuilds the rows and keeps focus on the control
with the same id.

### Focus after a rebuild (version 7)

If the focused control's id is gone after a rebuild (a part or button sent only while it applies, pressed and no longer
sent; a roster entry who left), focus goes to the control that took its place, rather than to the tab's first control
(often the most consequential one: Stop, Disconnect):

1. in the same row of buttons or line of parts (found by the controls it still has): the one now at the vanished
   one's index, else the row's last;
2. else the nearest control still there after it, in the order the controls were drawn, else the nearest before it;
3. only if there is none, the first control.

The status line's buttons are one line in the same way (across zones). A rebuild that keeps the focused id is
unchanged: focus stays on it. Older panels go to the first control: a tab meant for them should keep a control the
user may be on (Teevee kept its Restart while a share runs).

### Browsing (version 8)

A tab that shows a list one level at a time (albums, then an album's tracks) rebuilds its rows on each step. Two
CONTENT keys make that work with a controller:

- **`focus`** (string, an id): when this content **rebuilds** the rows, focus goes to that control instead of the
  usual one (the same id, else its neighbour). Opening an album: the first track; going back: the album you came
  from. Ignored when the content updates the rows in place (the same shape), and when the id is not there or can't
  take focus. Send it with the content that makes the step, not with every content.
- **`back`** (string, an id): while the content says it, B (and Back) with focus in the tab sends EVENT with this id
  (and nothing else) instead of closing the panel; an unfolded section around focus still folds first. Held, B sends
  it once. Leave it out at the top level, so that B closes the panel there as on every tab.

### Launching an activity (version 10)

A tab whose button opens something of its own (a stream to watch in picture-in-picture over the game below the
panel) can't simply start an activity: its service is in the background, and Android may block that. Instead, answer
the EVENT with **LAUNCH** (`what` 101): `intent`, a `PendingIntent` from `PendingIntent.getActivity` made by your own
app (`FLAG_IMMUTABLE`), and optionally `close` false. The panel sends it with its own standing as the app in front,
then closes as on B (animated out, the app below back in front), unless `close` is false.

- Only in answer to the user: while your tab is shown, within 10 s of an EVENT the panel sent you, once per EVENT.
- Only your own activity: a PendingIntent made by another package, or one that isn't an activity's, is refused.
- A refused or cancelled one shows "<your tab> couldn't open that." and the panel stays open; nothing is sent back.
- Picture-in-picture over the app below: give the activity a task of its own (`taskAffinity`, `FLAG_ACTIVITY_NEW_TASK`,
  so your app's other task doesn't come along) and enter picture-in-picture as it resumes. A translucent activity
  (no starting window) never covers the app below: that app is only paused, never stopped, so a game stream keeps
  running. Teevee's "Watch a stream" does this; so does the sample's "Open a picture-in-picture window".
- An older panel ignores LAUNCH. There, start the activity yourself (while the panel shows, a service it binds may
  usually do so on Android 13), and the panel stays open under it.

```java
// EVENT "watch": answer with LAUNCH (only when SHOW said version 10 or more)
Intent watch = new Intent(this, PipActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
Bundle data = new Bundle();
data.putParcelable("intent", PendingIntent.getActivity(this, 0, watch,
        PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
Message launch = Message.obtain(null, 101);  // LAUNCH
launch.setData(data);
panel.send(launch);
```

### Submenus (version 12)

A button with more behind it (Teevee's **Watch**: the channels, mute, the stream's volume, stop) opens a **submenu**
that takes the panel's surface over: the tab's rows slide away, the submenu's slide in, and a chip at the start of the
tab row names it, the button's icon flying into it. B returns to the tab with focus on the button. The panel draws
it as it draws Retroid Tools' own submenus (Athena's, ClusterTune's).

- **Declare** them in CONTENT: `submenus`, an `ArrayList<Bundle>` of at most 8, each `id` (unique among every id of
  the content, the submenus' items included), `name` (the chip's text, "Watch"; at most 24 characters, the id
  without one), `icon` (an icon's name for the chip; none: a picture of the button), `items` (1 to 100 ordinary
  items: every type, sections, `auto` choices...), and optionally `focus` and `back`, as CONTENT's version 8 keys
  inside it: `focus` is where focus goes when it opens (else its first control) and when a content rebuilds it (send
  it with the content that makes a step), `back` what B sends there before returning to the tab (a list browsed in
  levels).
- **Open** one with `submenu` (its id) on a `button` item, a `buttons` row's button or a `button` part. A (or a tap)
  then opens it at once in the panel and sends **no EVENT** for the press. A disabled button opens nothing; one
  naming a submenu the content lacks does nothing (not an error). One level only: a button inside a submenu with
  `submenu` refuses the content.
- **Events:** the submenu's rows send ordinary EVENTs with their own ids. The panel also sends EVENT with the
  submenu's `id` and `action` `open` when it opens and `close` when it goes (B, its button or the submenu gone from a
  content, the panel closing); you may ignore them.
- **Send it with every CONTENT**, open or not, like the rest (measured: about 1.6 KB and 50 µs a content for a short
  list; keep it small). Each content updates the open submenu as a tab is updated: the same shape in place (focus
  stays), else rebuilt with focus on its `focus`, else the same id, else its neighbour (version 7's rule). A content
  without the open submenu, or without its button, closes it, focus on the button's neighbour in the tab.
- **B** in a submenu: folds an unfolded section around focus; else sends its `back` if it has one; else returns to
  the tab. L1 and R1 do nothing while it is open (their hints dim; version 13: they switch its tabs, if it has them).
  The panel never reopens into a submenu: each opening starts on the tab. Nothing outside the panel opens one.
- **LAUNCH** (version 10) answering a submenu row's EVENT works as from the tab; with `close` (the default) the whole
  panel closes at once.

```java
// Only when SHOW's version is 12 or more; else keep the rows the button stands for.
Bundle watch = new Bundle();
watch.putString("type", "button");
watch.putString("id", "watch_open");
watch.putString("name", "Watch");
watch.putString("label", "Watch");
watch.putString("icon", "watch");
watch.putString("submenu", "watch");               // A opens it; no EVENT
parts.add(watch);
Bundle menu = new Bundle();
menu.putString("id", "watch");
menu.putString("name", "Watch");
menu.putString("icon", "watch");
menu.putParcelableArrayList("items", watchItems);  // channels, mute, volume, stop...
ArrayList<Bundle> submenus = new ArrayList<>();
submenus.add(menu);
data.putParcelableArrayList("submenus", submenus);
```

### Tabs in a tab (version 13)

Two levels of pages, as the panel's own tabs have them:

- **A submenu's tabs.** Instead of `items`, a submenu may carry `tabs`: an `ArrayList<Bundle>` of 2 to 4 pages. Its tabs
  follow the chip in the tab row and **L1/R1** switch them (they never switch the panel's tabs while it is open).
  Teevee's Watch: Channels and Player.
- **Inner tabs.** Instead of `items`, a CONTENT may carry `inner_tabs`: 2 to 4 pages. Their bar sits at the bottom of
  the panel, right above the status line (as tall as the status line), and **L2/R2** switch them. Mumla: Channel and
  Audio. Inside a submenu L2/R2 do nothing. `parts` may come with `inner_tabs`, for the **status line only**: the inner
  tabs are the tab's rows, so parts the layout puts in the rows aren't drawn (the layout editor shows the status line).
- **A page** (both kinds): `id` (unique among every id of the content, its items' included; no `,` `;` `|` `=`), `name`
  (in the bar, at most 24 characters; the id without one), `items` (1 to 100 ordinary items: sections, buttons rows,
  buttons opening submenus...), and optionally `focus`: the id focused when the page is first shown and when a content
  rebuilds it (as version 8's `focus`: send it with the content that makes a step).
- **Which inner tab shows:** CONTENT's `inner_tab` (an inner tab's id) is the one the first opening shows; after that
  the panel keeps the user's choice (per tab, across openings) and switches only when `inner_tab` changes from the last
  content's (a tab moving the user on itself). A submenu opens on its first tab.
- **Events:** switching sends EVENT with the page's `id` and `action` `select` (inner tabs and submenu tabs alike); you
  may ignore it. The pages' rows send ordinary EVENTs. Nothing takes focus in the bars; each page keeps its focused row
  and gets it back when shown again.
- **Updates:** each content updates every page in place when it has the same shape (focus stays), else rebuilds the
  pages that changed (focus by `focus`, the same id, else its neighbour, as version 7). A different set of pages (ids,
  order, count) rebuilds a tab's inner tabs; an open submenu whose set of tabs changes closes. CONTENT's `focus` and
  `back` (version 8) apply to the inner tab shown.
- **Older panels:** a version 12 panel refuses a submenu with `tabs` (it has no `items`) and doesn't know `inner_tabs`
  (with no `items` either, it shows "no items"). Send them only when SHOW says 13 or more. Below that, send your version
  12 content; for a submenu with tabs the natural fallback is one `items` list: each tab's items under a `header` with
  its name.

```java
// Only when SHOW's version is 13 or more.
ArrayList<Bundle> inner = new ArrayList<>();
inner.add(page("channel", "Channel", channelItems));
inner.add(page("audio", "Audio", audioItems));
data.putParcelableArrayList("inner_tabs", inner);   // instead of "items"
data.putString("inner_tab", "channel");             // the first opening's
// EVENT {id: "audio", action: "select"}: the user switched (nothing to answer)

static Bundle page(String id, String name, ArrayList<Bundle> items) {
    Bundle page = new Bundle();
    page.putString("id", id);
    page.putString("name", name);
    page.putParcelableArrayList("items", items);
    return page;
}
```

Messages from the panel carry its UID in `msg.sendingUid` (the permission already keeps other apps out; checking it is
cheap, see the sample).

## Items

Every item has a `type`. Controls and sections also need an `id`, unique in the tab. Focus shows as a tint of the
focused row's background.

Settings rows (one focus stop each; any may have a `summary` line under its `label`):

In a `summary`, Ⓐ Ⓑ Ⓧ Ⓨ Ⓛ Ⓡ show as controller buttons (L and R as shoulders), the panel's own hint style: write
`Ⓑ Clear search`, and separate hints with an em space (U+2003).


| type | keys | on the controller |
|---|---|---|
| `header` | `label` | a category heading over the rows below it (ends a section) |
| `section` | `id`, `label`, `collapsed`, `summary` (version 2), `keys` (version 3), `remember` (version 5), `style` (version 6) | a heading that folds the items after it, see below |
| `text` | `label`, `summary`, `style` (version 6) | information, not focusable |
| `progress` | `label`, `value`, `max` (ints) | a bar with the percentage, not focusable |
| `switch` | `id`, `label`, `checked` (boolean) | A flips it |
| `slider` | `id`, `label`, `min`, `max`, `value`, `step` (ints; step 1 by default; at most 1000 steps), `unit` (version 2) | left and right change it |
| `choice` | `id`, `label`, `options` (string array, 1 to 20), `selected` (int, -1 for none), `style`, `option_icons` (version 11) | see below |
| `button` | `id`, `label`, `submenu` (version 12) | A presses it (or opens its submenu) |

`choice` styles: `list` (the default: a dropdown, one row showing the chosen option; A unfolds the options as rows
under it with focus on the chosen one, A on an option picks it and folds them, B folds them unchanged) or `cycle` (one
row, left and right step through the options in place, A steps forward), or (version 11) `auto`, below. Nothing in a
tab opens a dialog.

(Version 11) A `choice` with `style` `auto` follows the panel's choice rule, the one Retroid Tools' own settings use:
one row with the label at its start and the options at its end, as **segments** (all of them side by side, the chosen
one filled) when they fit beside the label, else as a **dropdown field** (the chosen one in a rounded box with a
chevron). Width decides, so the same content shows segments on a wide screen or panel and the field on a narrow one;
write short options (a word or two) if you want segments. On the controller, in segments **left and right** step to
the previous or next option and stop at the ends, and **A** steps to the next one (wrapping). A field changes only
through its dropdown: **A** opens it over the rows below, focus on the chosen option: up and down move, A picks it and
closes, B closes unchanged; left and right move focus as on any row. A tap on a segment picks it; a tap on the field
opens the dropdown. Each
pick sends EVENT with the `id` and `selected`, as the other styles do, and shows at once; send the content back with
it (or with another `selected` to refuse it). An `auto` choice is a settings row: its `summary` shows under the label,
and it takes `icon`, `badges`, `art` and `dense` (see Row decorations) but not `value`, whose place its options take.
`selected` -1 shows "–" in the field and no filled segment.

(Version 11) `option_icons`, on a `choice` of any style: a string array as long as `options`, each an icon's name
(see Icons) or `""` for none. The `auto` style draws them before the option's text in its dropdown (segments show
the text alone; the other styles ignore them for now). They are values: a new content changes them in place. Another
length, or a name over 40 characters, refuses the content.

```java
Bundle fps = new Bundle();
fps.putString("type", "choice");
fps.putString("id", "fps");
fps.putString("label", "Frame rate");
fps.putStringArray("options", new String[] {"30 fps", "60 fps", "Adaptive"});
fps.putInt("selected", frameRate);
fps.putString("style", version >= 11 ? "auto" : "cycle");  // an older panel refuses "auto"
items.add(fps);
// EVENT "fps": frameRate = data.getInt("selected"); send the content again
```

A `section` item (`id`, `label`, `collapsed` boolean for its first state) starts a group the user can fold: its row
shows a chevron, A folds or unfolds the items after it, up to the next `section` or `header` (unfolding scrolls so
that as many of them show as fit, the heading still in view and focused). The panel remembers each
section's state by its id (version 5: unless it says `remember` false, see below). On the controller, B with
focus on an unfolded section's heading or on anything folded under it folds that section and puts focus on its
heading; anywhere else B closes the panel (the built-in tabs' sections behave the same). (Version 2) Its `summary` shows under its label, folded or not, and a new content updates
it in place: a folded section can say what is inside ("Talking · 120 % · muted"), even several times a second.

(Version 5) A `section` with `remember` false is not remembered across panel openings: each opening starts as
`collapsed` says, and the user's folding lasts while the panel is open (updates and rebuilds keep it). Default true,
as before. For things like a roster, where a user left unfolded would look, next time, as if A had been pressed on
its own.

(Version 3) A `section` with `keys` true sends left and right to the tab: on its heading, the D-pad's left and right
send EVENT with `action` `left` or `right` (repeated while held), and do not move focus; A
still folds and unfolds it. While its heading is focused, its `value` (see Row decorations) shows between `‹` `›`, so
a person can see the row takes left and right; unfocused, the bare value. `keys` is part of the shape: changing it
rebuilds the rows. Mumla's roster: one section per person, left and right change their volume, the value says "120 %".

(Version 6) A `section` or `text` with `style` `strong` has a bold title; nothing else changes (size, colour, icon,
badges, value, `dense`). Any other `style` there draws the plain title. It is a value: changing it updates the row in
place.

(Version 6) A `section` with **nothing folded into it** (the next item is a `section` or a `header`, or its block or
the items end) is bare: no chevron, A does nothing, and it is not a focus stop, so the D-pad skips it, unless it has
`keys` (then it is one, for left and right, still without a chevron; B there closes the panel). It keeps a section's look (height, title size
and colour, icon, badges, value, summary), so it lines up with the sections around it. This is decided when the rows
are built; an update in place never adds or removes items, so it does not change. Mumla's use: its own user, a
`strong`, `dense` section with its state icon and nothing in it, above the other users' sections, in a block part of
its own (`self`) that the user may hide in the layout editor. An older panel draws it as an ordinary section, with a
chevron that folds nothing.

(Version 2) A `slider`'s `unit` (a string of at most 8 characters, cut if longer) follows its value, after a space:
`unit` "%" shows "120 %". Without one the value shows bare. A changed unit rebuilds the rows, like a changed range. A
slider's `summary` shows from the first content (a version 1 panel showed it only from the second).

Other items:

| type | keys | on the controller |
|---|---|---|
| `buttons` (version 3) | `id`, `buttons` (an `ArrayList<Bundle>` of 1 to 6: `id`, `label`, `icon`, `checked`, `style`, `enabled`, `submenu` (version 12)), `style` (`large` or `compact`) | a row of buttons, see below |
| `readings` (version 7) | `id`, `rows` (an `ArrayList<Bundle>` of 1 to 16, each `label` and `value`, strings), `columns` (1 to 3, 2 by default) | Not focusable: the D-pad passes over it. See below. |
| `nameplate` (version 8) | `id`, `label` (the title), `summary` (the subtitle), `art`, `value` (at the end, as a row's), `checked` (outlined: the current one), `dense`, `enabled` | A focus stop; A sends EVENT with its id. See below. |
| `input` (version 9) | `id`, `text` (string, at most 200 characters), `hint`, `label`, `summary`, `enabled`, and a settings row's `icon`, `badges`, `value`, `dense` | A focus stop; A starts typing with the keyboard. See below. |

(Version 9) An `input` is a settings row holding one line of text in a rounded field (`hint` shows dim while it is
empty; `label`, if any, above it, `summary` under it). On the controller:

- **A** on the row starts typing: the field takes focus and the on-screen keyboard opens. A again (in the field)
  reopens a keyboard closed meanwhile.
- While typing, the panel sends EVENT with the `id`, the whole `text` and `action` `change` after each pause of
  300 ms (not per letter), so a tab can filter or search as the user types.
- Typing ends with the keyboard's Enter (`action` `submit`; focus then moves to the control below, as down would),
  with **B**, **up** or **down** (`done`; up and down then move on from the row), when the keyboard is closed some
  other way, or when focus or the tab changes (`done` as well). Every end sends the final `text`. Left and right
  move the cursor while typing (a keyboard that uses the D-pad itself keeps those keys, and B or Enter still end).
- The tab's `text` is applied whenever the user is not typing (send back the text you got, or clear it with `""`);
  while they type, their text wins. `text`, `hint`, `label`, `summary` and the decorations are values: they update
  in place. A rebuild while the user types (results under a search line changing shape) keeps the field, its focus
  and the keyboard, as long as the new content still has an `input` with that id; `focus` is then ignored.

A search line: an `input` on top, the results under it, rebuilt on each `change`; `back` set while there are results
so that B (out of the field) clears the search. Retroid Tools' Symfonium tab does exactly this.

```java
Bundle search = new Bundle();
search.putString("type", "input");
search.putString("id", "search");
search.putString("text", query);                  // what the user typed, sent back
search.putString("hint", "Search albums, artists, tracks");
items.add(search);                                  // only when SHOW's version is 9 or more
// EVENT: query = data.getString("text"); then send the results ("action": change, submit or done)
```

(Version 8) A `nameplate` is a card the width of the list (as Discord's nameplates): its `art` fills the background,
cropped to the card, and shows again sharp as a square thumbnail at its start, before the title over the subtitle; a
`value` (a length, a year; 24 characters at most) sits at the end. A shade in the panel's background colour lies over
the art, strong under the texts and fading toward the end, so the texts read in either theme. Without art it is a
plain, faintly tinted card. `checked` outlines it in the accent colour (what plays now); `dense` makes it shorter (a
track list); focus tints it and rings it. Everything but its id is a value: a new content changes texts, art,
`checked` and `dense` in place. Title and subtitle are one line each, cut with "…". Its look is the panel's
(`list.nameplate_*`, `list.art_*` in Retroid Tools' LOOK.md, per tab).

(Version 8) **Artwork**, `art`, on a `nameplate` or a settings row (`header`, `text`, `switch`, `slider`, `choice` in
its `list`, `cycle` and (version 11) `auto` styles, `button`, `section`; on a row it takes the icon's place, larger, rounded, and an `icon`
is then ignored) is a string:

- a **`content://` URI** (at most 512 characters): the panel loads it off the main thread, scaled to about 320 px,
  and keeps a few dozen in a cache shared by all tabs, so a cover in several rows is loaded once. The panel must be
  able to read it: from your provider, either exported, or not exported with `android:grantUriPermissions="true"` and
  `grantUriPermission("local.retroid.tools", uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)` before you send it (the
  sample does this). Until it is loaded, its place stays empty; if it can't be read, the card stays plain. Never one
  of Retroid Tools' own providers.
- else the **name of one of your icons** (see Icons; at most 256 px a side), drawn as sent, never tinted: for art you
  draw, or a cover you already hold as a Bitmap.

Any other value (another scheme, not a string) refuses the content. URIs keep a content small however many covers it
shows, which is what makes a list of 30 albums possible: 30 covers as icons would be over a megabyte.

(Version 7) A `readings` item shows figures (a stream's bitrates, a connection's ping) as **one compact card**, set
apart from the rows so that it reads as information and not as controls: a rounded, faintly tinted and outlined card,
inset from the list's sides, in small text, labels dim and values in the text colour with tabular figures. The pairs
flow left to right, then down, `columns` to a line, in columns of equal width: each label at the start of its cell,
its value at the end. A label or value longer than 24 characters is cut with "…"; a value too wide for its cell is
cut at its end with "…" too, never wrapped. The `id` is required (unique in the tab, as any id) though nothing is
sent back: with the same id, number of rows and `columns`, a new content updates the labels and values in place, with
no rebuild, no flicker and no cell changing width; another number of rows or `columns` rebuilds. A `readings` item
folds into a section like any other item, and may make up a block part on its own. Its look is the panel's
(`list.readings_*` keys in Retroid Tools' LOOK.md, per tab like the others). Teevee's use: the stream's six figures
("Video 1 840 of 12 000 kb/s", "Audio 128 kb/s", ...), which were six `text` rows.

```java
ArrayList<Bundle> rows = new ArrayList<>();
Bundle video = new Bundle();
video.putString("label", "Video");
video.putString("value", "1 840 of 12 000 kb/s");
rows.add(video);
// ... one Bundle per pair
Bundle stats = new Bundle();
stats.putString("type", "readings");
stats.putString("id", "stats");
stats.putInt("columns", 2);
stats.putParcelableArrayList("rows", rows);
items.add(stats);  // only when SHOW's version is 7 or more
```

(Version 3) A `buttons` item is a row of 1 to 6 buttons sharing its width. Each button has an `id` (required, unique
in the tab together with every item id), a `label`, an `icon` (a name, see Icons), `checked` (boolean, default false:
lit in the accent colour, for toggles), `style` (`normal`, the default, or `danger`: tinted red, for Disconnect) and
`enabled` (default true). The row's `style` is `large` (the default: icon over label, about 56 dp tall) or `compact`
(icon left of label on one line, about 36 dp tall, like a chip); its `enabled` applies to every button. Left and right
move between the buttons and stop at the row's ends; up and down leave the row; coming back into it from above or below,
focus goes to the button focused last there, else the first enabled one. A (or a tap) sends EVENT with the button's
`id` and nothing else: a toggle is the tab's business (flip your state, send the content again with `checked`
changed). Disabled buttons are skipped. Labels, icons, `checked`, `style` and `enabled` update in place; the number of
buttons, their ids and the row's `style` are its shape. A `buttons` row folds into a section like any other item.

Controls may have `enabled` (boolean, default true); disabled ones are skipped by the D-pad. Text is plain
and cut at 500 characters; a tab has at most 100 items. Content that breaks these rules (unknown type or style, missing
id, a duplicate id, a bad range, too many buttons, badges or readings, bad `columns`, a bad
icon, too many parts or a bad one) is refused as a whole, and the tab shows why.

## Icons and row decorations (version 3)

CONTENT may carry `icons`: a `Bundle` mapping a name (at most 40 characters) to an image (a `Bitmap`, or the bytes of a
PNG or JPEG), at most 256 px a side. Items then name them. The panel keeps a tab's icons while it is
bound to it, and a name sent again replaces its image: send them in the first CONTENT after each SHOW (the panel may
have been recreated) and again only when one changes, not in every update. At most 64 per tab. `tinted` (a string
array, alongside `icons`) lists which of the icons sent with it are drawn in the text colour of their view (the row's
title colour, a button's label colour), for monochrome glyphs: send them white. The others are drawn as sent (a red
dot for "talking"). An item naming an icon the panel does not have draws an empty space of the icon's size in its
place; that is not an error. A bad icon (too large, not an image, a bad name, too many) refuses the content.

The settings rows (`header`, `text`, `switch`, `slider`, `choice` in its `list`, `cycle` and (version 11) `auto`
styles, `button`, `section`, and from version 9 `input`) may carry:

| key | type | shows |
|---|---|---|
| `icon` | string, an icon name | before the label, centred on the row, as large as the Settings tab's app icons |
| `badges` | string array of icon names, at most 6 | after the label on the title's line, each the title's text height |
| `value` | string, at most 24 characters (a longer one is cut to 23 and "…"; version 7, before: cut with no mark) | at the row's end in the panel's value style, before a chevron or switch; a slider ignores it (its `value` is its number), and so does an `auto` choice (version 11: its options are there) |
| `dense` | boolean | a shorter row (less padding, about 44 dp at least instead of the settings height), for long lists |

They update in place: a content changing only them never rebuilds the rows, so focus stays put while, say, a roster's
state icons change every time someone starts or stops talking.

## Parts and the layout (version 4)

Instead of `items`, CONTENT may carry **`parts`**, an `ArrayList<Bundle>` of at most 32, and **`layout`**, the
default arrangement. The panel draws the parts where the user's arrangement puts them (the tab's default until they
change it), so every tab is laid out the same way, by one editor in Retroid Tools. A tab sends either `items` or
`parts`.

| part `type` | keys | where it can go |
|---|---|---|
| `button` | `id`, `name`, `label` (may be empty: icon only), `icon`, `checked`, `style` (`normal`, `danger`), `enabled`, `size` (`large`, the default, or `compact`), `label_shown` (version 5, boolean, default true), `submenu` (version 12) | a row of the tab, or the status line |
| `text` | `id`, `name`, `label`, `icon`, `style` (`normal`, `dim`, `strong`), `summary` (under it, in the tab only) | a row of the tab, or the status line |
| `items` | `id`, `name`, `items` (an `ArrayList<Bundle>` of ordinary items, as above) | rows of the tab only: a block (a roster, a server list) |

- Every part has an `id`: unique among the parts and every item and button id in their blocks, without `,`, `;`,
  `|` or `=`.
  Its `name` is what the layout editor shows ("Mute", "Roster"; at most 40 characters; the label, or the id, without
  one). Icons are named as in version 3.
- A button part sends EVENT with `id` = the part's id and nothing else, as a version 3 button. A toggle is the tab's
  business (`checked`).
- **`layout`** is a Bundle: **`tab`**, the tab's rows split by `;`, each row's part ids split by `,`
  (`"mute,deafen,noise,echo;roster"`), and **`status`**, the part ids for the status line's center, split by `,`
  (`"connection,link,reconnect,disconnect"`); (version 5) zone by zone, zones split by `|`
  (`"server,channel,link|reconnect,disconnect"`, a zone may be empty). Parts in neither start hidden, for the user to
  add.
- (Version 5) **`zones`**, in CONTENT: an `ArrayList<Bundle>` of at most 4, left to right, each `id` (as a part's),
  `name` (what the editor calls it: "Status line · Connection") and `grow` (boolean). The zone that grows (at most
  one) takes the room the others leave and scrolls sideways when its parts don't fit; the others are as wide as their
  parts and never scroll or get cut. None growing: the zones sit together in the middle. Without `zones`: one zone
  that grows, as in version 4. If the zones that don't grow are wider than the center, the growing one gets nothing.
  Mumla's use: `[{id: info, grow: true}, {id: actions}]`, `status = "server,link|reconnect,disconnect"`: the
  connection text scrolls if it must, Reconnect and Disconnect always show.
- (Version 5) **`label_shown`** false on a button part: by default it shows its icon alone (square at its row's or the
  status line's button size). The user may choose otherwise per part in the editor (X); a part without an icon always
  shows its label.
- How the panel draws it: a row of buttons as one line sharing the width (large if any button in it is large, else
  compact); a row with texts as one line, texts at their width and buttons sharing the rest, scrolling sideways when
  it does not fit; a block on rows of its own (a section in it ends where the block ends). Blocks next to each other
  draw as one list, with nothing between them that a single block would not have (Mumla's `self` above its
  `roster`). The status line's parts sit
  in its center between the clock and the battery (texts in the line's style, buttons small, never taller than the
  line: it has the same height and place on every tab); the center (version 5: the growing zone) scrolls sideways
  when they do not fit. With the status line **off for the tab**, its parts lead the tab as its first row, zone after
  zone.
- A part **missing from a CONTENT** is not drawn this time (Mumla's buttons while it is disconnected) but keeps its
  place for when it comes back. A part the panel has never seen goes where the tab's default puts it.
- Live updates: when the same parts are drawn the same way (the same rows, and per part the same type, button size,
  summary or not, and block items of the same shape), labels, icons, `checked`, `style`, `enabled` and the blocks'
  values update in place and focus stays put. Otherwise the rows are rebuilt and focus stays on the same id (version
  7: if it is gone, on its neighbour, see Focus after a rebuild).
- Focus: the D-pad moves through the tab's rows as for items. Down from the tab's last control (up from its first when
  the status line is at the top) reaches the status line's buttons: to the one focused there last, else the first;
  left and right move along them (across zones as if they were one line), up goes back to the control focused
  before.

The user's side: Settings > Quick Panel > Tabs > **Layout and look** shows the tab's parts by name (the ones it sent
last, so it works while the tab is closed) as the status line, the tab's rows and the hidden ones (the status line one
line per zone, "Status line · Info"). A picks a part up, the D-pad moves it (left and right along its line; up and
down through the status line's zones, the rows, new rows between them and the hidden ones; a block never goes to the
status line or shares a row), A drops it, B puts it back; X shows or hides a button's label ("(icon only)" on its
chip). "Reset the layout" (it asks first) puts back the tab's own arrangement and labels. Only an arrangement the user
changes is kept (a drop that moves something, a label toggled): until then the tab's current default applies, so a
tab that changes its default is followed. A part kept in the user's arrangement that the tab neither sent last nor
puts in its default shows dimmed, "(not sent now)", until Reset drops it; parts in the default that are absent for a
while (buttons while disconnected) keep their place quietly. A `buttons` row's own buttons can be put in another
order or hidden there too, and their names turned off for the whole tab; the tab still sends the row as before. Under it,
the tab's own sizes (its per-tab look: `tab.<package>.list.button_height` and the rest, see Retroid Tools' LOOK.md).
The same screen turns the tab's status line on or off (Settings > Quick Panel > Tabs: Status line), which SHOW's
`status_line` reports; a parts tab needs nothing from it, an items tab may move that information into its rows.

```java
ArrayList<Bundle> parts = new ArrayList<>();
Bundle mute = new Bundle();
mute.putString("type", "button");
mute.putString("id", "mute");
mute.putString("name", "Mute");
mute.putString("label", muted ? "Muted" : "Mute");
mute.putString("icon", muted ? "mic-off" : "mic");
mute.putBoolean("checked", muted);
parts.add(mute);
Bundle server = new Bundle();
server.putString("type", "text");
server.putString("id", "server");
server.putString("name", "Server");
server.putString("label", "Root in Rig");
parts.add(server);
Bundle roster = new Bundle();
roster.putString("type", "items");
roster.putString("id", "roster");
roster.putString("name", "Roster");
roster.putParcelableArrayList("items", rosterItems); // headers, sections, buttons rows...
parts.add(roster);
Bundle layout = new Bundle();
layout.putString("tab", "mute;roster");
layout.putString("status", "server");
data.putParcelableArrayList("parts", parts);  // instead of "items"
data.putBundle("layout", layout);
```

Images travel in the message itself: keep them small (a few hundred KB in all), as a binder transaction is limited to
about 1 MB. A larger CONTENT never reaches the panel: `Messenger.send` throws a `TransactionTooLargeException`, which
does not mean the panel is gone (retroid-client's `PanelTabService` logs the size and sends one text row instead).

## Example

```java
public final class MyPanelTab extends Service {
    private final Handler handler = new Handler(Looper.getMainLooper(), this::handle);
    private Messenger panel;
    private boolean muted;

    @Override
    public IBinder onBind(Intent intent) {
        return new Messenger(handler).getBinder();
    }

    private boolean handle(Message msg) {
        if (msg.what == 1) {          // SHOW
            panel = msg.replyTo;
            send();
        } else if (msg.what == 2) {   // EVENT
            if ("mute".equals(msg.getData().getString("id"))) {
                muted = msg.getData().getBoolean("checked");
            }
            send();
        } else if (msg.what == 3) {   // HIDE
            panel = null;
        }
        return true;
    }

    private void send() {
        if (panel == null) return;
        Bundle mute = new Bundle();
        mute.putString("type", "switch");
        mute.putString("id", "mute");
        mute.putString("label", "Mute myself");
        mute.putBoolean("checked", muted);
        ArrayList<Bundle> items = new ArrayList<>();
        items.add(mute);
        Bundle data = new Bundle();
        data.putParcelableArrayList("items", items);
        Message content = Message.obtain(null, 100);  // CONTENT
        content.setData(data);
        try {
            panel.send(content);
        } catch (RemoteException e) {
            panel = null;
        }
    }
}
```

The constants are this library's `TabProtocol.java`; the checks the panel applies are in Retroid Tools'
`core/.../panel/TabItem.java`,
`TabPart.java`, `TabZone.java`, `TabLayout.java` (how an arrangement is completed, drawn and edited), `TabArt.java`
(version 8's artwork), `TabLaunch.java` (when version 10's LAUNCH is taken), `TabSubmenu.java` (version 12's
submenus) and `TabPage.java` (version 13's tabs and inner tabs). Retroid Tools' own Symfonium tab (`app/.../SymfoniumTab.java`) is a version 9 tab built on this
protocol: a real use of nameplates, `focus`, `back` and a search `input`.

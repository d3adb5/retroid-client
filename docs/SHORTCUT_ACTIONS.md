# Shortcut actions from other apps

A Retroid Tools controller shortcut (a button or combination, such as M1 + A) can run an action your app provides:
mute a call, start a recording, switch a profile. The user picks it in Retroid Tools > Settings > Controller shortcuts
> a shortcut > Action, where your app has its own group ("Mumla…") listing your actions. When the shortcut is pressed,
Retroid Tools asks your app to run the action and can show your answer as a toast ("Muted"). The user decides, per
shortcut, whether that toast shows.

Protocol version 3 (2 added toggle states, `on`; 3 added choices, ranges, `enabled` and the change broadcast; apps
and Retroid Tools of any version work together, see [Versions](#versions)). A bound service and `Messenger` messages carrying `Bundle`s, as for
[Quick Panel tabs](PANEL_TABS.md); this repository's `ShortcutActionsService` and `actions/` builders implement an
app's side. A complete sample is `ExampleActions` in Retroid Tools' `paneltab-example`.

## Declaring the service

```xml
<service
    android:name=".MyShortcutActions"
    android:exported="true"
    android:label="Mumla"
    android:permission="local.retroid.tools.permission.BIND_SHORTCUT_ACTIONS">
    <intent-filter>
        <action android:name="local.retroid.tools.action.SHORTCUT_ACTIONS" />
    </intent-filter>
</service>
```

- The label names your group in the action list.
- The permission is a signature permission of Retroid Tools: only it can bind your service. Services without it are
  ignored.
- One app may declare several such services (several groups).

## Messages

Retroid Tools binds your service (`BIND_AUTO_CREATE`), sends one message, waits up to 5 seconds for your answer, then
unbinds. Your app may not be running: keep state you need across shortcuts somewhere that outlives the binding. Return
a `Messenger`'s binder from `onBind`; answer to `msg.replyTo`.

| what | name | data | your answer |
|---|---|---|---|
| 1 | LIST | `version` (int: 3; 2 or 1 from an older Retroid Tools) | ACTIONS |
| 2 | RUN | `version`, `id` (string: the action), `app` (string: the package in front when the shortcut was pressed; absent if unknown), `toast` (boolean: whether your message will show as a toast), for a toggle optionally `on`, for a choice or range optionally `value` | DONE |

| what | name | data |
|---|---|---|
| 100 | ACTIONS | `actions`: an `ArrayList<Bundle>` (`putParcelableArrayList`), at most 32, in the order to list them; each `id`, `label` and optionally `summary`, `kind`, `enabled`, `on` and the kind's keys (below) |
| 101 | DONE | `id`, optionally `ok` (boolean, default true), `message` (string), `on` and `value` |

- `id`: 1 to 64 letters, digits, `.`, `_` or `-`. It is saved with the shortcut, so keep it stable across versions.
  A RUN with an id you no longer have should answer `ok` false.
- `label`: at most 40 characters; `summary`: a line under it, at most 80. Longer ones are cut with "…". Retroid Tools
  saves the label when the user picks the action (the shortcut list shows "Mumla: Mute" without binding you).
- `message`: what happened, for the toast ("Muted", "Recording"); at most 80 characters. None: no toast. With `ok`
  false the message shows even when the user turned the shortcut's toast off; without a message Retroid Tools says
  that your app couldn't do it.
- `on` (boolean) marks an action that toggles something (a microphone, a mode): in ACTIONS and DONE it is the state
  now; in RUN, the state to set (absent: flip it). Leave it out for other actions. Retroid Tools uses it to show a
  switch for the action (Athena's microphone, in the Quick Panel's Settings tab).
- `enabled` (boolean, default true): false while the action can't run (Disconnect with no stream). Retroid Tools still
  lists it for shortcuts and dims it in the Quick Panel; a RUN meanwhile should answer `ok` false with a message.
- LIST is sent while the user chooses an action, RUN on every press: answer RUN fast, since a slow answer delays the
  toast, not the shortcut.
- Messages carry Retroid Tools' UID in `msg.sendingUid` (the permission already keeps other apps out; checking it is
  cheap, see the sample).

## Kinds (version 3)

`kind` (string) says what an action is; absent, it is `toggle` if it has `on`, else `action` (version 2's rule).

| kind | ACTIONS keys | RUN `value` | DONE `value` |
|---|---|---|---|
| `action` | none | none | none |
| `toggle` | `on` | (`on`, as above) | (`on`) |
| `choice` | `options`: an `ArrayList<Bundle>` of 1 to 16, each `value` (string, saved by your app) and `label` (at most 40); `value`: the option now | the option to pick; absent: the next one after the current, wrapping | the option now |
| `range` | `min`, `max` (ints, min < max), optionally `step` (int > 0, default 1), `unit` (at most 8: "dB", "%"), `value` (int): now | the int to set | the int now |

- Retroid Tools draws a choice as segments, `‹ value ›` or a dropdown and a range as a slider (Quick Panel). It sends
  range values on a step from `min`; clamp anything else into `min`..`max` anyway.
- A shortcut binds actions, toggles and choices (a press picks the next option: say which in `message`), never ranges.
- Items Retroid Tools can't read (an unknown `kind`, a choice without options, a range without a valid `min`/`max`)
  are left out.
- Something changed a listed state other than a RUN (your own settings, a stream that ended): send the broadcast
  `local.retroid.tools.action.SHORTCUT_ACTIONS_CHANGED` with `setPackage("local.retroid.tools")` and the extra
  `package` (your package). It carries no state: a page showing your actions asks again with LIST. Nothing listens
  while nothing shows them, so it costs nothing; skip it for changes made by a RUN (DONE already says the state).

## Versions

- LIST and RUN carry `version`. Answer a LIST of version 2 or less (an older Retroid Tools) without your `range`
  actions: it would list them as plain actions that only fail. Choices may stay: an older Retroid Tools runs them
  without a `value`, which picks the next option.
- Retroid Tools reads a version 1 or 2 app's answers as before (`kind` from `on`, every action enabled).

## Behaviour around it

- The shortcut's buttons never reach the app in front when they make the shortcut; Retroid Tools' own rules decide
  that (modifiers, spans, apps the shortcut is off in), not your app.
- An uninstalled app's actions stay in the user's shortcuts; pressing one toasts that the app isn't installed.

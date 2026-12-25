# retroid-client

The client side of [Retroid Tools](docs/CONTRACTS.md)' protocols, for apps that add a Quick Panel tab, offer shortcut
actions, announce sessions, read the notice style or follow the panel's look: plain Java (the Java 8 language, Android
API 21 unless gated by `SDK_INT`), no Kotlin, no AndroidX, no resources. Retroid Tools compiles the same protocol
classes and its tests read what these builders write, so host and clients can't drift.

| Protocol | Version | Spec | Client side |
|---|---|---|---|
| Quick Panel tabs | 13 | [PANEL_TABS.md](docs/PANEL_TABS.md) | `PanelTabService`, `protocol.panel.*` |
| Shortcut actions | 3 | [SHORTCUT_ACTIONS.md](docs/SHORTCUT_ACTIONS.md) | `ShortcutActionsService`, `protocol.actions.*` |
| Session records | 1 | [SESSIONS.md](docs/SESSIONS.md) | `SessionAnnouncer`, `protocol.sessions.SessionState` |
| Notice style | 1 | [NOTICE_STYLE.md](docs/NOTICE_STYLE.md) | `NoticeStyleClient`, `protocol.NoticeStyle` |
| Panel look | 1 | [PANEL_LOOK.md](docs/PANEL_LOOK.md) | `PanelLookClient`, `protocol.PanelLook` |
| Capability declarations | 1 | [CAPABILITIES.md](docs/CAPABILITIES.md) | `PeerCapabilities`, `protocol.Capabilities` |

Every other string between the apps: [CONTRACTS.md](docs/CONTRACTS.md).

## Layout

```
protocol/src/main/java/local/retroid/client/protocol/   no Android imports (Retroid Tools' core compiles it)
  TabProtocol, ActionProtocol, SessionProtocol, NoticeStyle   the constants, limits, NoticeStyle's parser
  PanelLook                                                 the panel look's keys, parser and builder
  Capabilities                                              the capability meta-data's parser
  Sink, MapSink, Fields, Writable                            builders write to a Sink: a Map in tests, a Bundle on device
  panel/     Content, Item, Button, Reading, Part, Zone, Page, Submenu, PanelEvent
  actions/   ActionSpec, Run, Done
  sessions/  SessionState
protocol/src/test/java/                                 JUnit: builders -> MapSink golden maps
client/src/main/java/local/retroid/client/              compiled against android.jar by each app
  BundleSink, PanelTabService, ShortcutActionsService, SessionAnnouncer, NoticeStyleClient, PanelLookClient,
  PeerCapabilities, Icons, Tools
  TabLink, SessionBook                                  what the two services send and when: no Android, not public
client/src/test/java/                                   JUnit: those two against a fake panel and a fake Retroid Tools
docs/                                                   the specs and CONTRACTS.md
ci/next-version.sh                                      the release version from Conventional Commits
```

## Using it

No artifact, no registry: add this repository as a git submodule at `libs/retroid-client`, pin a tag, and compile
its two source roots as your app's own code (the Gradle property `retroidClientDir` points at another checkout):

```kotlin
val rc = providers.gradleProperty("retroidClientDir").orElse("$rootDir/libs/retroid-client").get()
android.sourceSets["main"].java.srcDirs("$rc/protocol/src/main/java", "$rc/client/src/main/java")
```

A tab:

```java
public final class MyTab extends PanelTabService {
    @Override protected Content build() {
        return new Content().items(Arrays.asList(Item.header("Voice"),
                Item.toggle("mute", "Mute", muted).icon("mic")));
    }

    @Override protected void onEvent(PanelEvent event) {
        if (event.id.equals("mute")) { muted = Boolean.TRUE.equals(event.checked); invalidate(); }
    }
}
```

The service is declared as each spec says (action, permission, label). `invalidate()` sends the content again only if
it changed, or once after an EVENT (the panel already shows the user's change, so call it after every event). The
builders write a key only when you give it: what a message carries is what the code says, nothing by default. A
panel older than version 13 gets one "Update Retroid Tools" row; a content too large for Binder is logged with its
size and shows as one row saying so. Shortcut actions subclass
`ShortcutActionsService` (`actions()`, `run(Run)`); sessions go through `SessionAnnouncer.get(context).set(id, state)`
(a `SessionState`, a Map or a Bundle), a no-op without Retroid Tools and for a state equal to the last;
`NoticeStyleClient.read(context)` (off the main thread) returns the style or null, and
`PanelLookClient.read(context)` the panel's look. For tests, `MapSink.of(content)`
is the message as a Map (`MapSink.render` as one line, `MapSink.same` compares two).
Retroid Tools' `paneltab-example` uses every part of it.

## Building and testing

`./gradlew check` (no wrapper jar in the repository: `gradle wrapper --gradle-version 8.14.2` once, or run Gradle
8.14) runs the tests, compiles the client against `android.jar` (`ANDROID_HOME` or `sdk.dir` in `local.properties`)
and compiles every source again as Java 8, all with `-Xlint:all -Werror`. The API level is kept by review: a call
above 21 sits behind an `SDK_INT` check (today `ContentProviderClient.close`, `RECEIVER_EXPORTED`, `sendingUid`).

## Versions

Tags `vMAJOR.MINOR.PATCH` from Conventional Commits (`ci/next-version.sh`); MAJOR is a Java API break. The protocol
versions are constants inside (`TabProtocol.VERSION` and the others). A protocol change goes: a library tag, then
Retroid Tools (host and its round-trip test), then the apps. [CHANGELOG.md](CHANGELOG.md) names the minimum Retroid
Tools for each protocol version.

## License

Apache License 2.0 ([LICENSE](LICENSE)).

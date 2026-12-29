# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project

**dumb-menu** — a small, framework-agnostic menu engine for Java. A menu is described declaratively in a YAML file; the library parses it into a tree of levels/items, tracks navigation and selection state, persists chosen options via the Java `Preferences` API, and emits events. It does **no** rendering or input handling itself — the consuming application owns both, wiring its keys to `performAction(MenuAction)` and its draw loop to `drawMenu(Consumer<MenuLevel>)`. This decoupling is the central design point: the same menu definition runs under Swing/AWT, Lanterna (terminal), or any other UI.

Published to Maven Central (`link.sigma5:dumb-menu`) and consumed by other projects (e.g. Wordris).

## Build, test, run

Gradle project (the Wordris-level `CLAUDE.md` mentions Maven — that does **not** apply here; use Gradle).

```bash
./gradlew build              # compile, test, assemble jars (incl. sources + javadoc jars)
./gradlew test               # run tests (JUnit 5 / useJUnitPlatform)
./gradlew test --tests '*ClassName*'   # run a single test class
./gradlew publishToMavenLocal          # install to local ~/.m2 for downstream projects
```

Java 25 (pinned via a Gradle Java toolchain in `build.gradle`; CI builds on JDK 25; code uses records, switch expressions, and pattern matching). Tests live in `src/test/java/link/sigma5/menu/` (JUnit 5); `MenuNavigationTest` covers `DumbMenu` navigation by loading an inline YAML menu via the `Reader` constructor, driving it with `performAction(...)`, and asserting on `getCurrentLevel()`/`getActiveItem()` plus a recording `MenuListener`. Each test uses an isolated scratch `Preferences` node so it never touches real user settings.

Run the example app (Swing/AWT) to see the library in use — `examples/src/link/sigma5/menu/SimpleMenu.java` with `examples/resource/SimpleMenu.yaml`. It is not part of the Gradle source set; compile/run it manually against the built jar + snakeyaml.

## Architecture

All source is in `link.sigma5.menu`. Flow: **YAML → `MenuLevel` tree → `DumbMenu` (state + events) → consumer renders/drives**.

- **`DumbMenu`** — entry point and the only mutable controller the consumer touches. Loads YAML (snakeyaml), holds a `Deque<MenuLevel>` navigation stack (top = current screen). `performAction(MenuAction)` is the single input funnel; `drawMenu(...)` hands the consumer the level(s) to render (`LastLevel` by default, `AllLevels` optional). `init()` walks the tree once at startup, restoring persisted option/value selections and firing an `onEvent` for each so the app can sync its initial state.
- **`MenuLevel`** — one menu screen *and* one item (a level's `items` are themselves `MenuLevel`s — recursive). Owns `activeItemIndex` and `next()`/`previous()` cycling. `MenuLevel.create(...)` is the factory that picks the subclass by `type`.
- **`MenuLevelValue`** — subclass for `type: value`; replaces option-cycling with a clamped integer range (`from`/`to`/`default`).
- **`MenuType`** (enum) — `action` (fires an event), `submenu` (pushes a level), `option` (cycle string choices), `value` (numeric range), `custom`. `option` and `value` are the "selectable" types that get persisted.
- **`MenuListener`** — the interface the app implements. `onEvent(MenuEvent)` receives all selections/activations. The two `default` callbacks `onTextEvent`/`onValueEvent` let the app override an item's displayed text/value at draw time (driven by `textEvent`/`valueEvent` keys in YAML, delivered as a `CustomEvent`).
- **Records** — `MenuEvent` (event name + param + originating level), `CustomEvent` (event + the item's text and value + the item), `MenuItemView` (the render-ready `{active, text, value}` plus the item), `MenuAction` / `MenuType` enums. All three have `data(name)`, a null-safe shortcut to the item's `data` block; `CustomEvent` and `MenuItemView` keep their three-argument constructors (item `null`) for callers written before 1.5.0.
- **Item data** — an item's `data` block holds the application's own fields. `MenuLevel` keeps it as written (`getData()`, unmodifiable; `data(name)` gives a scalar field as text) and never reads it. `DumbMenu.getRoot()` with `MenuLevel.getItems()` / `getEvent()` lets the application walk the tree.

### How a consumer integrates
1. Implement `MenuListener`.
2. `new DumbMenu("Menu.yaml", listener, Preferences.userNodeForPackage(...))` then `menu.init()`.
3. Map input keys to `menu.performAction(MenuAction.Enter|Back|Next|Previous|ScrollNext|ScrollPrevious)`.
4. In the render loop call `menu.drawMenu(level -> ...)`, iterating `level.getItemsText()` → `MenuItemView`s.
5. Handle business logic in `onEvent`; optionally override `onTextEvent`/`onValueEvent` for dynamic labels.

## YAML menu format

Top-level keys: `text`, `value` (shown after text), `leave` (event fired on `Back`), `type`, `items`. Per-item keys: `text`, `event` (defaults to `text` if omitted), `type`, `value`, `textEvent`, `valueEvent`, `persistence: Yes`, `data` (a block of the application's own fields; a `data` that is not a block is refused with an `IllegalArgumentException` naming the item). Other unknown keys are ignored. `value` types add `from`/`to`/`default`. Set `persistence: Yes` to save an option/value selection across runs via `Preferences` (keyed by the item's `event`). See `examples/resource/SimpleMenu.yaml` and `README.md` for a worked example.

## Persistence

Selections for `option`/`value` items marked `persistence: Yes` are written to the `Preferences` node passed into the `DumbMenu` constructor — on every change (`Enter`/scroll) under the item's `event` key — and restored during `init()`. The caller chooses the `Preferences` node, so persistence scope is the caller's concern.

## Publishing

Maven Central publishing goes through the Sonatype Central Portal (central.sonatype.com) via the `com.vanniktech.maven.publish` plugin, configured in the `mavenPublishing` block of `build.gradle` (OSSRH / `s01.oss.sonatype.org` no longer exists). `./gradlew publishToMavenCentral` uploads a deployment to be released manually in the Portal UI; `./gradlew publishAndReleaseToMavenCentral` uploads and releases. Credentials are Gradle properties (in `~/.gradle/gradle.properties` or as `ORG_GRADLE_PROJECT_<name>` env vars): `mavenCentralUsername`/`mavenCentralPassword` (a Portal user token) and `signingInMemoryKey`/`signingInMemoryKeyPassword` (ASCII-armored GPG private key). Publications are signed only when `signingInMemoryKey` is set. On GitHub release, `.github/workflows/gradle-publish.yml` builds, then runs `publishAndReleaseToMavenCentral` (signed; needs the repository secrets `MAVEN_CENTRAL_USERNAME`, `MAVEN_CENTRAL_PASSWORD`, `SIGNING_KEY`, `SIGNING_KEY_PASSWORD`) and publishes to GitHub Packages (unsigned). Central rejects a version that already exists, so the version must be bumped before each release. Bump `version` in `build.gradle` for a release.

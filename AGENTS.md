# AGENTS.md — flick

Read this before touching anything in this repo. Rules here are not preferences.

## 1. Build rules (hard)

- **NEVER build locally.** This project is developed on a Lenovo Tab M9, 4 GB RAM, inside a
  PRoot sandbox. Spawning the Gradle daemon drops free RAM below 500 MB and Android's LMK
  kills the session mid-conversation. If it ever happens by accident:
  `killall -9 java 2>/dev/null`
- **All builds go to GitHub Actions.** A full build is 13-16 minutes. Poll with
  `timeout: 180` and an internal loop, never with 20-30s tool loops.
- **arm64-v8a only.** One APK, never all 8 ABI/flavour combinations:
  `./gradlew :app:assembleDevDebug -Plastchat.abi.splits=true --no-parallel --stacktrace`
  Upload path: `app/build/outputs/apk/dev/debug/*arm64-v8a*.apk`
- Keep `kotlin.daemon.jvmargs=-Xmx4096m -XX:+UseParallelGC` in `gradle.properties`.
- CI needs JDK 21 (`temurin`). Add `oven-sh/setup-bun@v2` only if the module graph grows a
  web-ui Bun task; this project does not have one.

## 2. Architecture rules

- **The host is not the features.** Anything that can be a plugin must be a plugin. If a
  feature can only be done by editing the host, that is a signal the host is missing a
  bridge call, not a signal to hardcode the feature.
- **Plugins are text.** JavaScript + a metadata header, one file per feature. Never compiled
  Kotlin/DEX. A DEX plugin would mean a 13-16 minute CI cycle per feature, which defeats the
  entire point of the project.
- **The bridge is the API surface.** Adding a bridge call is a breaking-change-grade decision:
  bump `@api`, document it in `docs/SPEC.md`, keep old calls working.
- **Trigger config is data.** Gesture zones live in `triggers.json`, not in code.

## 3. Security rules

- Extensions run inside the host process, and the host is an accessibility service. That means
  an extension inherits the ability to read every screen on the device.
- Therefore: **only extensions authored in this repo are loaded.** No third-party repos, no
  community extensions, no hand-me-down plugins. If a third-party source ever needs supporting,
  it needs signing and a sandbox first.
- Never load a plugin from an app-writable path without verifying its hash against `repo.json`.

## 4. House style

- Zero emojis anywhere: code, UI labels, toasts, dialogs, commit messages.
- Kotlin, Compose, Material 3. Icons from the project's own icon set, not emoji.
- Lowercase paths, short names, no spaces.

## 5. Failure log

Append every gotcha here as it happens, with the date. This file is the project's immune system.

- 2026-10-13 — android-actions/setup-android@v3 fails on ubuntu-latest because it invokes deprecated sdkmanager tools package. GitHub runners already have Android SDK preinstalled at $ANDROID_HOME; setup-android step must be omitted.
- 2026-10-13 — Shizuku 13.1.5 drops isPre_V11(). Check pingBinder() followed directly by Shizuku.checkSelfPermission() == PERMISSION_GRANTED.
- 2026-10-13 — Kotlin Coroutines combine() only has typed overloads up to 5 flows. Combining more than 5 flows invokes the untyped Array<T> overload; group sub-states into smaller combines instead.
- 2026-11-15 — Floating toolbox flashed for one frame then vanished. Not a windowing problem: FloatingOnScreenOverlayManager.show() posted to the main thread and called the public dismiss(service) inside that same runnable. dismiss() *also* posts, so the dismiss runnable queued up behind show(), ran after addView(), and removed the brand-new view. Fix: detach synchronously with a private detachActive(), never bounce dismiss through the handler while adding. Also gate the scrim click for 400 ms, because the finger that fired the gesture is still down and lifts straight onto the fresh window.
- 2026-11-15 — Extension payload: dispatchDirectAction() took no arguments, so share-sheet text could never reach a script. It now accepts a JsonObject passed straight to QuickJsRunner, and the share activity sends `{ text, url }`.
- 2026-12-06 — Screenshot shortcut fired too early and baked the toolbox into the capture. Two causes, both fixed: (1) the overlay's own click handler called `dismiss()`, which only *posts* the removal, so the action could reach `takeScreenshot()` while the card was still attached; the handler now calls `detachActive()` synchronously. (2) `ScreenshotManager` fired the shutter immediately; it now detaches any Flick overlay, then waits out a 260 ms settle window *measured from the last detach* (`millisSinceLastDetach()`), so gesture captures with no overlay still fire at zero delay. A `lastOwnOverlayHideAt` timestamp covers the snip bar/crop overlay for the same reason.
- 2026-12-06 — Launcher shortcuts are published **dynamically only** (`ShortcutPublisher`, `ShortcutActionActivity`), never via `res/xml/shortcuts.xml`. Reason: static shortcut intents need a literal `targetPackage`, and the dev flavour ships as `me.ammar.flick.dev`; a hardcoded package would produce dead shortcuts. Dynamic intents resolve against the running package. Publish points: `FlickApp.onCreate`, `MainActivity.onResume`, after a repo sync, plus a manual "System Shortcuts" row on the dashboard. Never save the published signature when `setDynamicShortcuts` returns false - that is the background rate-limit path and would leave the list permanently empty. Shortcut icons are plain vector drawables (coloured circle + white Material glyph) so launchers can rasterise them without adaptive-icon tricks.
- 2026-12-06 — Shortcut trampoline needs its own theme (`Theme.Flick.Invisible`): no dim (`backgroundDimEnabled=false`), no starting-window preview (`windowDisablePreview=true`), no animation. The normal translucent theme dims the app underneath, which a screenshot shortcut would then capture.
- 2026-12-06 — Sensu (com.piyush.pie) ignores dynamic shortcuts completely. Its dex only knows `android.app.shortcuts`, `shortcutShortLabel`/`shortcutLongLabel` and manifest parsing (it holds Shizuku, so it can read other packages). Cross-check on-device: every app it lists (DeepSeek 3, Docs, Calendar 1, Bmax 3) has only MANIFEST shortcuts, and Docs' dynamic one is missing from its count. Fix: static `res/xml/shortcuts.xml` + `<meta-data android:name="android.app.shortcuts">` on MainActivity. Static `android:targetPackage` must be a literal (AOSP parses it with `getNonResourceString`, so a `@string/...` ref reads as null), therefore the dev flavour overrides it from `app/src/dev/res/xml/shortcuts.xml` with `me.ammar.flick.dev`. IDs match the dynamic ones so launchers still show one entry per action.
- 2026-12-06 — Snip shutter delay is user-tuned (`flick_capture_delay_ms`, 0-1500 ms, default 260) via the "SNIP TIMING" slider on the dashboard. It is a floor applied on top of the overlay-settle maths: panels owned by other apps (Sensu's sidebar) cannot be detected from here, so time is the only lever. Stored in ServicePreferences and folded into the existing 3-way physics `combine` - do NOT add a sixth top-level flow, `combine` only has typed overloads up to 5.
- 2026-12-06 — Snip bar is now a mode-aware action bar (`SnipBarMode.CAPTURED` / `CROPPED`). CAPTURED: Crop / Lens / Copy (5 s auto-copy). CROPPED: Save / Lens / Cancel (6 s auto-save) - cropping no longer silently copies, it re-opens the bar with the cropped bitmap. Lens bypasses the clipboard entirely: temp PNG in `cacheDir/snip/lens_*.png` -> FileProvider URI -> `com.google.android.googlequicksearchbox/com.google.android.apps.search.lens.LensShareEntryPointActivity` (ACTION_SEND, image/png), fallback `com.google.android.apps.lens.SearchImageActivity` with action `com.google.android.apps.photos.SEARCH_IMAGE`, final fallback share chooser. Component names verified against `pm dump` on the Tab M9; ClipData is set on the intent so the read grant survives to the Google app.
- 2026-12-06 — REGRESSION FIX: the 260 ms default panel delay broke notification-shade snips. Any delay > 0 gives the shade time to finish collapsing after our trampoline activity launches, so the capture lands on the app underneath. Default is now 0 (instant, shade included) and the old value is force-migrated once via `flick_capture_delay_default_v2`; the slider becomes opt-in for launcher panel apps like Sensu. Rule: never pick a non-zero default for a timing knob that changes what the user is capturing - expose it instead.
- 2026-12-14 — Material 3 Expressive pass: compose-bom 2026.12.00 pins material3 1.5.0 / ui 1.13.1 and requires Kotlin 2.2.x (ui 1.13.1 is built against kotlin-stdlib 2.2.20) plus AGP 8.13.x and Gradle 8.14.x. Two API traps: (1) `Shapes(...)` slots are `CornerBasedShape`, NOT `Shape`, so `MaterialExpressiveTheme(shapes = ...)` cannot take the custom `SmoothRoundedShape` squircles — theme-level shapes stay `RoundedCornerShape`, components opt into `FlickShapes` directly; (2) `ButtonDefaults.shapes(...)` returns `ButtonShapes` and only matches the `Button(onClick, shapes = ...)` overload, never the `shape = ...` one.
- 2026-12-14 — Material Icons Extended is frozen at 1.7.8 and the BOM still pins it there. Keeping `androidx.compose.material:material-icons-extended` without a version is correct; forcing 1.13.1 would fail resolution because that artifact does not exist past 1.7.8.
- 2026-12-14 — AGP 9 refuses the JetBrains `org.jetbrains.kotlin.android` plugin on its new DSL: "The 'org.jetbrains.kotlin.android' plugin is not compatible with AGP's 9.0 new DSL". Two flags in `gradle.properties` make AGP 9 usable with KGP: `android.newDsl=false` (legacy DSL) and `android.builtInKotlin=false` (do not fight over Kotlin compilation). With those, AGP 9.1.0 + Gradle 9.9.4 + Kotlin 2.4.21 builds the project.
- 2026-12-14 — Overlay windows are hosted by the accessibility service, so they cannot read MaterialTheme. They use `OverlayPalette` + `PolygonDrawable` in `service/overlay/OverlayUi.kt`: Ember tokens, squircle `GradientDrawable`s and MaterialShapes polygons fitted to bounds. Keep those tokens in sync with `ui/theme/Color.kt`.
- 2026-12-14 — R8 merges single-implementation interfaces into their class. `QuickJsRunner` passes `HostBridgeInterface::class.java` to `quickJs.set(...)`, and the cashapp QuickJS binding requires a real `interface`, so the minified release build died with "Script error: Only interfaces can be bound. Received: class j81" on every extension. Fix: `-keep interface me.ammar.flick.engine.HostBridgeInterface` plus `-keep class * implements ...`. Symptom to remember: obfuscated names in error toasts mean it is an R8 problem, not a logic bug.

# AGENTS.md

OpenBard is a single-module Android music player (`:app`, package `ch.openbard.app`) built with Jetpack Compose, Media3, Navigation 3, and the Redux-style store `ch.smoca.lib:lightweight-kotlin-redux` (Maven Central).

## Commands

There are no tests (`src/test`, `src/androidTest` are empty and no test dependencies exist). Verify changes with:

- `./gradlew :app:assembleDebug` — compile
- `./gradlew :app:ktlintCheck` — style
- `./gradlew :app:detekt` — static analysis
- `./gradlew :app:ktlintFormat` — auto-fix style
- `./gradlew :app:installDebug` — install on a device/emulator (minSdk 35, so API 35+)

## Build quirks

- AGP 9.5.3 runs with `android.builtInKotlin=true` and `android.newDsl=true`: do not apply `org.jetbrains.kotlin.android`; use the module's `kotlin {}` block.
- `compileSdk` is `release(37) { minorApiLevel = 1 }`. Compose 1.13.0 AAR metadata requires at least 37.1, so dropping the `minorApiLevel` breaks `:app:checkDebugAarMetadata`.
- All versions live in `gradle/libs.versions.toml`; add dependencies there.
- `app/detekt.yml` uses `allRules = true` with `build.maxIssues: 0`, so any new violation fails the build. `TODO:`, `FIXME:` and `STOPSHIP:` comments are forbidden; magic numbers outside -1/0/1/2 need `@Suppress("MagicNumber")` except in `ui/theme`; max line length is 100.
- Composables are exempt from ktlint naming and detekt `LongMethod`/`LongParameterList` rules, so capitalized composable names and long parameter lists are fine.

## Architecture

- The Redux store is assembled in `MainApplication` from reducers, sagas and middlewares. Every reducer/saga receives every action and filters by type before handling.
- Actions are sealed classes nested inside their reducer/saga (e.g. `PlayerSaga.PlayerAction`, `NavigationReducer.NavigationAction`); add new `data class`/`data object` cases there rather than as top-level types.
- **Redux owns durable app state only**: `songs`, `favourites`, `lastScannedAt`, `navigation`, `permissions`. Never mirror playback state into `AppState`. A previous design kept `currentlyPlayingSongId`, `isPlaying`, the shuffle/repeat flags and a polled position in the store; it produced two answers to one question plus a 200 ms dispatch loop. All of it was deleted on purpose - do not reintroduce it.
- State observers: extend `StateObserver<AppState>`, override `selectSubState` to scope which state change triggers work, and react in `onStateChanged` (runs serially, can `dispatch`). Register them in `MainApplication` as `StateObserverMiddleware(listOf(...))` inside `middlewares`.
- `AppState` persists to `filesDir/state.json` via kotlinx.serialization. Only `songs`, `favourites` and `lastScannedAt` persist; `navigation` and `permissions` are `@Transient`. Give new persisted fields defaults because decode failures delete the state file.
- **Song identity is `Song.sourceUrl`** (the MediaStore content URI). MediaStore `_ID` values are renumbered by rescans (remounts, index rebuilds, SAF moves) and recycled across volumes, so they must never be persisted or used as a map/set/action key outside a live playback round-trip. Key `AppState` (`favourites`, `stats.listens`), actions (`PlaySongs`/`PlayAllSongs` queue ids), queue entries, `Songs`/`Artists` click ids and cache keys (`ArtworkLoader`, `ArtworkTheme` seeds) on `sourceUrl`; resolve the current `Song` and URI through the library map at use time. `MediaItem.mediaId` may carry the MediaStore id only inside a MediaController session, and any id coming back from the controller must be resolved back to a `sourceUrl` before it reaches Redux. A song that is deleted and re-added gets a new `sourceUrl` and is treated as a new song.
- Navigation is Navigation 3 with the back stack stored in Redux (`AppNavigation.backStack`). Adding a screen means extending `BackStackEntry`, adding an `entry<...>` in `ui/navigation/Navigation.kt`, optionally adding a `NavigationSuiteItems` entry, and navigating through `NavigationReducer` actions.
- Playback: `player/PlaybackService.kt` is a Media3 `MediaSessionService`. `redux/sagas/PlayerSaga.kt` owns the `MediaController`, handles the transport commands (`PlaySong`, `TogglePlayPause`, `SeekTo`, `SeekToNext/Previous`, `SetShuffleMode`, `CycleRepeatMode`, `Stop`, `Release`) and publishes the controller as `StateFlow<Player?>`.
  - The UI reads playback state from that controller, not from Redux (`state.player` does not exist). `MainActivity` provides it as `LocalMediaPlayer` (`ui/LocalMediaPlayer.kt`); it is `null` outside the activity, which is what keeps previews renderable. Use media3's compose state holders instead of writing your own observer: `rememberPlayPauseButtonState` (`showPlay`, `isEnabled`), `rememberShuffleButtonState` (`shuffleOn`), `rememberRepeatButtonState` (`repeatModeState`), the `rememberProgressStateWith…` family, plus `rememberCurrentMediaItemState` wrapped by `rememberCurrentMediaItemId()` (`ui/PlaybackState.kt`) for the current song.
  - Leaf composables derive playback state themselves rather than receiving it: `PlaybackControls`, `MediaProgressBar`, `MiniPlayer` and `QueueControls` take no playback arguments. Keep it that way.
  - `PlaySong(songId)` carries the queue intent and the saga reads `newState.songs` to build the `MediaItem`s, so there is no "currently playing" pointer kept around for the saga's benefit.
  - `player/MediaStoreQuery.kt` scans songs incrementally from `lastScannedAt` and skips tracks shorter than 30s.
  - `player/PlaybackPreferences.kt` is the only SharedPreferences store. It is a deliberate exception for Media3-owned playback settings that must survive process death (currently shuffle and repeat). Media3 is the runtime source of truth and can change these values outside Redux actions (notifications, external controllers, service restoration), so mirroring them in `AppState` would create two sources of truth. Restore them when `PlayerSaga` connects to the controller and persist changes through player callbacks. Do not use it for library data, navigation, permissions or general app settings; extend `PlaybackPreferences` only for another Media3-only setting that cannot live in Redux.
- Screens/leaf composables end with `@Preview` (often `@PreviewLightDark`/`@PreviewDynamicColors`); update them when changing composable signatures. Previews have no `MediaController`, so anything player-driven renders its empty state there — preview the pure layout composable directly instead (see `MusicPlayer.kt`'s `WidePreview`/`StackedPreview`). Detekt's `UnusedPrivateMember` only recognises a literal `@Preview`, so a preview carrying just `@PreviewScreenSizes`/`@PreviewLightDark` needs a plain `@Preview` too.

## Conventions

- **Adaptive layout is a hard requirement**: the app must run on phones, tablets, foldables and desktop windows. It does not target watches or TVs. Never assume phone-only dimensions or orientation; branch on window size class instead.
- **Use bleeding-edge Compose adaptive APIs** for adaptation: `currentWindowAdaptiveInfoV2()` / window size classes, `NavigationSuiteScaffold`, `ListDetailSceneStrategy` and other `material3-adaptive` scene strategies. Add new adaptivity through the adaptive/material3 artifacts in `gradle/libs.versions.toml`, not `LocalConfiguration` or ad-hoc width checks. The shared helpers live in `ui/adaptive/`: `currentWindowSizeClass()` and `currentPosture()` for the window, and `DpSize.toWindowSizeClass()` for a *pane*, which is what you want inside a list-detail scaffold because a pane is not the window.
- **No `@OptIn` needed for Material3 expressive APIs**: in material3 1.5.0 they are stable (`ButtonGroup`, `IconButtonShapes`, `ToggleButtonShapes`, `WavyProgressIndicator`, `MotionScheme`, `MaterialExpressiveTheme`), so adding `@OptIn(ExperimentalMaterial3ExpressiveApi::class)` is a mistake. APIs such as `MaterialShapes` and `ContainedLoadingIndicator` are still experimental and need `@OptIn(ExperimentalMaterial3ExpressiveApi::class)`. The only expected opt-ins are `@UnstableApi` (media3), `@ExperimentalMaterial3AdaptiveApi` (`ListDetailSceneStrategy`), `@ExperimentalMaterial3ExpressiveApi` (still-experimental expressive APIs) and `ExperimentalGlideComposeApi`.
- **Use Material3 Expressive whenever possible** for a modern UI: `MaterialExpressiveTheme`, `MotionScheme.expressive()`, and expressive components/motion. The theme already opts in (`ui/theme/Theme.kt`); keep new screens inside it.
- **Prefer `StateObserver` over `Saga`** to react to state changes. `PlayerSaga` and `SongsFinderSaga` are existing; new reactive/side-effect work should use observers (see Architecture), and only fall back to a saga when an observer cannot express it.
- **No explanatory comments**: keep code self-documenting; comments are only allowed for genuinely non-obvious invariants.
- **Never key persistent or shared state on MediaStore IDs**: key on `Song.sourceUrl` (see Architecture); `mediaId` is acceptable only in a live MediaItem/MediaController round-trip.
- **No manual press animations**: use Material3 Expressive component shapes and interaction states instead of custom press animation code.
- Commit messages use the prefixes from existing history: `Feature:`, `Fix:`, `Change:`, `Refactor:`, `Setup:`, `Update:`.

# OpenBard

> This is a personal project, updates not guaranteed!

A local, offline music player for Android, built with Jetpack Compose and Material 3 Expressive. OpenBard plays the audio already on your device and does not need an account, a network connection or a cloud service.

<p align="center">
  <img src="docs/assets/Screenshot_20261228_164537.png" width="260" alt="Now playing screen">
  <img src="docs/assets/Screenshot_20261228_164810.png" width="260" alt="Songs with search">
  <img src="docs/assets/Screenshot_20261228_164649.png" width="260" alt="Artists grid">
</p>
<p align="center">
  <img src="docs/assets/Screenshot_20261228_164828.png" width="260" alt="Artist detail">
  <img src="docs/assets/Screenshot_20261228_164850.png" width="260" alt="Listening statistics">
</p>

## Features

- **Library from MediaStore**: songs are read straight from the audio library on the device, and tracks shorter than 30 seconds are skipped.
- **Songs with search**: search across songs, artists and albums, plus a draggable fast-scroll indicator for large libraries.
- **Artists**: an artist grid with artwork, and an artist page that groups the artist's songs by album.
- **Player**: shuffle, loop (off / all / one), favourite toggle, a wavy progress bar and expressive transport controls. Playback keeps running in the background through a Media3 `MediaSessionService`.
- **Queue**: view the current queue and reorder it by drag.
- **Mini player**: stays docked above the navigation bar on every top-level screen.
- **Home widget**: shows the current track with previous, play/pause and next controls.
- **Listening stats**: total listening time, top artists and top songs for the current year or all time. You can also back up the stats and delete a year's data.
- **Dynamic artwork theming**: the colour scheme adapts to the artwork of the song that is playing.
- **Adaptive layout**: designed for phones, foldables, tablets and desktop-size windows, with navigation that adapts to the window size.

## Requirements

- An Android device or emulator running **Android 15 (API 35) or newer**
- Permission to read audio from the device (`READ_MEDIA_AUDIO`), which the app asks for the first time it starts

## Building

The project uses Gradle with the Android Gradle Plugin's built-in Kotlin support. You need JDK 17 and an Android SDK that includes API 37.1.

```sh
# Compile a debug build
./gradlew :app:assembleDebug

# Run unit tests
./gradlew :app:testDebugUnitTest

# Style and static analysis
./gradlew :app:ktlintCheck
./gradlew :app:detekt

# Format code automatically
./gradlew :app:ktlintFormat

# Install on a connected device or emulator
./gradlew :app:installDebug
```

## Tech stack

| Area            | Choice                                                        |
|-----------------|---------------------------------------------------------------|
| UI              | Jetpack Compose, Material 3 Expressive, Material 3 Adaptive   |
| Navigation      | Navigation 3 with an adaptive navigation suite                |
| Playback        | Media3 (`MediaSessionService`, ExoPlayer)                     |
| State           | Redux-style store via `ch.smoca.lib:lightweight-kotlin-redux` |
| Persistence     | `kotlinx.serialization` JSON for app state and stats backups  |
| Reordering      | `sh.calvin.reorderable`                                       |
| Tooling         | ktlint, detekt, JUnit                                         |


## Project structure

```
app/src/main/java/ch/openbard/app/
├── MainActivity.kt, MainApplication.kt   Entry points and store setup
├── model/          Song, ListenStats, ListenRecord
├── player/         PlaybackService, MediaStore scanning, playback preferences
├── redux/          AppState, reducers, sagas, middleware, persisted state
├── persistence/    StateStore and PersistenceMiddleware
├── stats/          StatsRepository and calculations
├── widget/         Home screen widget
├── library/        Search index
├── extensions/     Shared helpers
├── time/           Clock abstraction
└── ui/             Screens, composables, navigation, theme, adaptive helpers
```

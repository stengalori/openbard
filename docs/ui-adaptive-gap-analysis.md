# UI Adaptive Gap Analysis — OpenBard

OpenBard targets phones, tablets, foldables and desktop windows. Watches and TVs are explicitly out of scope.

**Current state:** `NavigationSuiteScaffold` with Redux-owned back stack, `MaterialExpressiveTheme` + `MotionScheme.expressive()`, `Material3` expressive controls, `ListDetailSceneStrategy`, tabletop posture handling, edge-to-edge at root, `rememberCurrentMediaItemState`-based playback state, and a sealed `LibraryUiState` covering loading, permission, empty and ready states.

## Remaining gaps

- [ ] Restore pane scroll positions and player state across process death (`rememberSaveable` for layout state; navigation is intentionally transient in Redux).
- [ ] Move repeated adaptive sizing tokens (paddings, card sizes) into theme-provided values.
- [ ] Keyboard shortcuts for playback (desktop focus) and OS shortcut registration.
- [ ] Accessibility pass on all interactive surfaces, including focus order and labels.

## Out of scope

- TV/D-pad leanback support
- Watch-sized layouts

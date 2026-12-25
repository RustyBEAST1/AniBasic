# AniBasic Gilded Night — Phase 2 Validation

> Validation of Phase 2 (app shell & floating navigation) on branch `anibasic-gilded-night-ui` (from `main` @ `4093e01`).
> No commit or push was made, and no version bump. Screen content redesigns were not part of this pass.
> Date: 2026-12-25 · Validated scope: `ui/theme/GildedNightTokens.kt`, `ui/theme/Theme.kt`, `ui/components/AniScreenScaffold.kt` (new), `ui/components/AniFloatingDock.kt` (new), `ui/navigation/AniBasicNav.kt`, `MainActivity.kt`, all 17 screens under `ui/screens/` (root scaffold and dock clearance only), `ui/theme/GildedNightTokensTest.kt`, `docs/GILDED_NIGHT_DESIGN_SYSTEM.md`.

---

## 1. Scope delivered

- Shared app shell (`AniBasicAppShell`) with one `AniAppScaffold` around the unchanged `NavHost`; the floating dock is passed in the scaffold's dock slot, so the launch overlay still covers the dock.
- Centred floating dock built only from Phase 1 `AniGlassSurface` (`DOCK` bar on `AniShapes.nav` + always-composed gold-tinted `INDICATOR` tile); five evenly weighted destinations, 52dp minimum tile height (>= 48dp touch target), gold `#F2CE7A` underline, semibold label and icon scale for the selected item (selection not colour-only), no live blur, no excessive glow.
- One inset system: `AniInsets` extended with `dockVisible`, `dockHeight` and `navigationBarBottom`; `AniAppScaffold` measures the navigation-bar inset and the real dock height and publishes a per-route `LocalAniInsets` whose `contentBottom = AniLayout.bottomClearance(...)`.
- All 17 screens root with `AniScreenScaffold` (delegates to `AniBackground`, so worlds/artwork/glow/AMOLED/Minimal are unchanged); Calendar passes `applyStatusBarInset = true` to fix its missing status-bar inset.
- The 12 manual `126dp` dock-clearance call sites now read `LocalAniInsets.current.contentBottom` (verified by search: 12 call sites, 17 screens on `AniScreenScaffold`, no `bottomBarClearance` / `dockClearance` reads in screens or navigation; the two remaining `126.dp` literals in screens are unrelated sizes in AnimeDetails and Discover).
- Navigation style mapping preserved: `FLOATING_PILL` 16dp/12dp, `DOCKED_BAR` 8dp/8dp, `COMPACT_ICONS` icon-only compact tiles; labels follow `appearance.showNavLabels`; re-tapping the current route is a no-op.
- `MainActivity`: API 28–34 sets `layoutInDisplayCutoutMode = SHORT_EDGES` after `enableEdgeToEdge()`; status/nav icon-contrast handling untouched.
- Removed the old `AniBottomBar` from the shell; legacy `GlassNavigationBar`/`GlassNavDestination` in `MidnightGlass.kt` left untouched and unused.

---

## 2. Commands executed

Toolchain (approved temp directory; host default Java 27 was not used):

- `JAVA_HOME=C:\Users\SONU\AppData\Local\Temp\opencode\jdk17\jdk-17.0.21.1+2`
- `ANDROID_HOME=C:\Users\SONU\AppData\Local\Temp\opencode\android-sdk` (`ANDROID_SDK_ROOT` set to the same path; app uses `compileSdk = 36`)

| # | Command (Gradle tasks) | Result |
| --- | --- | --- |
| 1 | `:app:testDebugUnitTest` (first run) | **Compile failed** in `AniFloatingDock.kt` — `animateFloatAsState` animation-spec type inference failed, and `AniGlassSurface` requires an explicit `content` argument. Both fixed (typed `FiniteAnimationSpec<Float>`, `content = {}`). |
| 2 | `:app:testDebugUnitTest` (after fixes) | **BUILD SUCCESSFUL** in 1m 2s, exit 0 — 35 suites, 261 tests, 0 failures, 0 errors, 0 skipped. |
| 3 | `:app:lintDebug :app:assembleDebug -x exportVersionedDebugApk` | **BUILD SUCCESSFUL** in 1m 30s, exit 0 — lint 39 issues (38 warnings + 1 hint + 0 errors); APK rebuilt. |

APK produced: `app/build/outputs/apk/debug/app-debug.apk` (24,237,479 bytes, 2026-12-25 17:22:52). `releases/v2.7.5/` was not modified and no version bump was made; `-x exportVersionedDebugApk` was used only to bypass the export guard for validation, exactly as in Phase 1 (`releases/v2.7.5/AniBasic-2.7.5-debug.apk` exists, and AGENTS.md forbids overwriting it).

---

## 3. Test results

Final run — **35 suites, 261 tests, 0 failures, 0 errors, 0 skipped** (Phase 1 baseline: 259 tests; +2 new tests in `GildedNightTokensTest`, now 21 tests).

Phase 2 test changes in `ui/theme/GildedNightTokensTest.kt`:

- `palette matches the Gilded Night reference values` — also asserts `DockInactive = #E6E9EC`.
- `insets derive from density spacing and the live dock reservation` (rewritten from the old `AniInsets.from(spacing, dimensions)` test) — checks `AniInsets.from(spacing)`, `contentBottom == AniLayout.bottomClearance(dockVisible = true)`, the new `dockVisible` / `dockHeight` / `navigationBarBottom` defaults, and that legacy `AppDimensions.bottomBarClearance` still equals `AniLayout.dockClearance`.
- `layout tokens cover the dock separation and touch target` (extended) — pins `dockHeight` 68dp, `dockSideMargin` 16dp, `dockBottomMargin` 12dp, `dockInnerPadding` 8dp, `dockTileMinHeight` 52dp (>= touch target), `dockContentGap` 16dp, docked margins smaller than floating margins, `dockMaxWidth` >= 480dp.
- `dock clearance always covers the dock, its margin, the navigation inset and the content gap` (new) — dock visible with a 24dp navigation inset gives `dockHeight + dockBottomMargin + nav + dockContentGap`; the clearance is strictly greater than the dock's top edge; a 48dp three-button nav inset and an 80dp measured dock both increase clearance; the docked-style bottom margin reduces it; dock hidden gives `nav + scrollEndGap`; hidden clearance is less than visible clearance.
- `dock inactive and selected foregrounds keep AA on the rendered dock glass` (new) — for canvas, `#404040`, `#808080` and white backdrops at canvas fractions 0, 0.25, 0.5, 0.75 and 1, composites `AniGlass.renderedFill` for the `DOCK` bar and then the `INDICATOR` tile on top of it; asserts `DockInactive` on the dock and `TextPrimary` on the tile are >= 4.5:1 (`DockInactive` 4.66 worst, selected `TextPrimary` 5.87 worst), plus the reduced-effects fallback over white (11.20 / 13.63).

All 34 other suites (240 tests, including `AppShapesTest`'s 9) pass unchanged.

---

## 4. Lint results

`:app:lintDebug` — exit 0, **0 errors**, 38 warnings, 1 hint (39 issues total, identical to the Phase 1 baseline). The only non-dependency findings are the same four pre-existing ones at unchanged code:

| Issue id | Count | Location | Relation to Phase 2 |
| --- | --- | --- | --- |
| Dependency / Gradle version notices (`GradleDependency`, `NewerVersionAvailable`, `AndroidGradlePluginVersion`) | 35 | `gradle/libs.versions.toml` | Pre-existing |
| `ModifierParameter` | 1 | `AnimeDetailsScreen.kt:1191` | Pre-existing (parameter order unchanged; only the screen's root scaffold call changed at the top of the file) |
| `SetJavaScriptEnabled` | 1 | `SettingsScreen.kt:605` | Pre-existing (WebView settings, untouched) |
| `UseKtx` | 1 | `TrailerPlayerScreen.kt:101` | Pre-existing (untouched) |
| `AutoboxingStateCreation` | 1 (hint) | `TrailerPlayerScreen.kt:95` | Pre-existing (untouched) |

No lint issue points at any new or Phase 2-changed line (`GildedNightTokens.kt`, `Theme.kt`, `AniScreenScaffold.kt`, `AniFloatingDock.kt`, `AniBasicNav.kt`, `MainActivity.kt`, `GildedNightTokensTest.kt`, or the scaffold/clearance lines in the 17 screens).

---

## 5. Build result

- `:app:compileDebugKotlin`, `:app:compileDebugUnitTestKotlin`, `:app:lintDebug` and `:app:assembleDebug -x exportVersionedDebugApk` all succeed on the final code.
- No compiler warning was emitted for any new Phase 2 file.
- No new dependencies, Gradle files, manifest, version or resource changes; `releases/` untouched.
- `:app:assembleDebug` without `-x exportVersionedDebugApk` still fails by design in `exportVersionedDebugApk` while version `2.7.5` already has an exported APK (AGENTS.md release rule). The version bump is an owner decision and was not done here.

---

## 6. Shell, dock and inset verification (static + unit tests)

| Check | Result | Evidence |
| --- | --- | --- |
| Dock never overlaps content | Pass (by construction + unit tests) | `contentBottom` is computed as `dockHeight + dockBottomMargin + navigationBarBottom + dockContentGap` when the dock is visible, and all 12 scroll/padding call sites read `LocalAniInsets.current.contentBottom`; the clearance test asserts it is strictly greater than the dock's top edge (`nav + dockBottomMargin + dockHeight`) and grows with the measured dock height and navigation inset. |
| Same shell on every screen | Pass | 17/17 screens root with `AniScreenScaffold`; `AniAppScaffold` is the only `LocalAniInsets` override; `AniBasicNav.kt` wraps the whole `NavHost` in one `AniAppScaffold`. |
| Secondary routes hide the dock without losing navigation | Pass (static) | `showDock` logic unchanged (five destinations + Activity); on hidden routes `LocalAniInsets.contentBottom` becomes `navigationBarBottom + scrollEndGap`; `NavHost` routes/arguments/transitions and `navigateTab` are untouched in the diff. |
| Dock height adapts to large font scale | Pass (by construction, untested on device) | `AniAppScaffold` measures the dock with `onSizeChanged` (0.5dp threshold, minimum `AniLayout.dockHeight`) and republishes `LocalAniInsets`; not verified at runtime font scales. |
| Single inset system | Pass | `AppDimensions.bottomBarClearance` is no longer read by screens or navigation; base insets come from `AniInsets.from(spacing)` in `Theme.kt`; per-route overrides only in `AniAppScaffold`. |
| Calendar status-bar inset | Pass (by construction, untested on device) | `CalendarScreen` is the only screen passing `AniScreenScaffold(applyStatusBarInset = true)`; content starts below the status bar while the background still fills behind it. |
| Edge-to-edge / cutout | Pass (static) | `MainActivity` sets `SHORT_EDGES` on API 28–34 after `enableEdgeToEdge()`; the scaffold applies the horizontal `safeDrawing` inset to content and dock so nothing sits under side cutouts or side system bars; vertical placement of the dock adds the measured `navigationBars` bottom padding. Landscape and cutout devices not tested. |
| Navigation styles | Pass (static) | `FLOATING_PILL` 16dp/12dp; `DOCKED_BAR` 8dp/8dp; `COMPACT_ICONS` compact icon-only tiles; same shape (`AniShapes.nav`), height and selected treatment; `showNavLabels` respected. None of the three styles was visually compared on device. |
| Repeated tap does not duplicate navigation | Pass (static) | `onNavigate` calls `navController.navigateTab(path)` only when `path != currentRoute`. |
| Dock is Phase 1 glass only | Pass | `AniFloatingDock` uses `AniGlassSurface(DOCK)` + `AniGlassSurface(INDICATOR)`; no new glass material, no blur, no full-screen effect; Simplified and disabled-glass fallbacks come from the existing `AniGlass.useReducedEffects` path. |
| Reduced motion | Pass (static) | Selection spring is replaced by `tween(0)` when `rememberReducedMotion()` is true; tint colour animation passes through `AppMotion.duration(220, appearance)`. |
| Recomposition cost | Pass (static, not profiled) | Dock items read selection only for their own animations; dock height state changes only when the measured height shifts by more than 0.5dp; no per-frame work outside the selection animations. Frame times not measured. |
| No duplicate navigation bar | Pass | Old `AniBottomBar` removed from the shell; `GlassNavigationBar` only remains as unused legacy code. |

---

## 7. Accessibility findings

### 7.1 Dock contrast (computed from `AniGlass.renderedFill`)

Dark Gilded Night glass, normal effects, worst fraction over each backdrop (tabulated for the tests):

| Backdrop | `DockInactive` on `DOCK` (min) | Selected `TextPrimary` on `INDICATOR` (min) |
| --- | --- | --- |
| Canvas `#0B0E12` | 6.10 | 6.03 |
| Dark artwork `#404040` | 5.76 | 6.00 |
| Mid artwork `#808080` | 5.36 | 5.96 |
| White artwork `#FFFFFF` | 4.66 | 5.87 |
| Flat fallback (over white) | 11.20 | 13.63 |

All pass AA (4.5:1) at every tested fraction; the unit test asserts this. Caveat: ratios come from the pure layer model in sRGB, not pixel samples from a rendered screen; light-world dock colours (`onBackground` / `muted`) are the existing world tokens and were not re-measured as a new pair here.

### 7.2 Semantics and touch targets (by inspection, no TalkBack run)

- Dock row is `selectableGroup()`; each destination is `selectable(selected = ..., onClick = ..., role = Role.Tab)`, so TalkBack announces the tab role and selected state; the selected state is also conveyed visually by the indicator tile, gold underline, semibold label and icon scale, not colour alone.
- Visible label is the item's text; when labels are hidden (`showLabels = false` or compact mode) the icon gets `contentDescription = destination.label`.
- Tile minimum height is 52dp (`AniLayout.dockTileMinHeight`) and each item takes one fifth of the dock width (>= 48dp on phones >= 360dp wide); `pressScale` 0.96 gives press feedback without shrinking the hit area.
- Custom accessibility actions, dialog focus order and TalkBack swipe order were not exercised on a device.

### 7.3 Remaining accessibility checks not run

TalkBack traversal, 200% font scale (dock growth is handled in code but not observed), landscape with cutout, three-button navigation bar inset height, reduced-motion toggle on device, Simplified/disabled glass visual comparison, and contrast sampling of actual rendered pixels.

---

## 8. Compatibility findings

| Check | Result | Evidence |
| --- | --- | --- |
| Routes, arguments, deep links, `navigateTab` unchanged | Pass | `NavHost` block and `navigateTab` are unchanged in `git diff`; only the surrounding shell, `TopDestinations` item type and dock slot changed. |
| No business logic or data changes | Pass | Diff limited to theme files, new shell/dock/scaffold components, `AniBasicNav.kt`, `MainActivity.kt`, 17 screen root/clearance lines, the theme unit test, `PROGRESS.md` and docs. No ViewModel, repository, Room, DAO, provider, worker, manifest or Gradle file modified. |
| No new dependencies | Pass | `gradle/libs.versions.toml` and `*.gradle.kts` unchanged. |
| Legacy components preserved | Pass | `GlassNavigationBar` / `GlassNavDestination` in `MidnightGlass.kt` untouched; legacy `AniBackground` and `AppBackground` still exist and are used by `AniScreenScaffold`. |
| Colour-world / AMOLED / Minimal behaviour unchanged | Pass (static) | `AniScreenScaffold` delegates to `AniBackground`; only the root scaffold call changed on each screen; world/glow/artwork arguments are passed through. |
| API compatibility | Pass (static) | Cutout mode set only on API 28–34 (`SDK_INT >= P && < VANILLA_ICE_CREAM`); API 35+ uses the platform default; `enableEdgeToEdge()` and the existing icon-contrast `SideEffect` remain. Not runtime-tested on those API levels. |
| Phase 1 deliverables intact | Pass | `AniGlassSurface`, `AniComponentShowcase`, Phase 1 token values unchanged; `GildedNightTokensTest` Phase 1 tests still pass alongside the Phase 2 additions. |
| Existing pre-existing lint baseline | Pass | Same 39 issues as Phase 1; no new finding. |

---

## 9. Remaining limitations

- No device, emulator or Android Studio preview was available: dock appearance, the three nav-style variants, gesture vs. three-button insets, landscape/cutout layout, large font scale, TalkBack, reduced-motion switching, Simplified/disabled glass look and frame-time performance were **not** verified visually or at runtime. `@Preview`s were not rendered.
- Dock contrast ratios are computed by the unit-test layer model (`AniGlass.renderedFill`), not sampled from rendered pixels; light-world dock foregrounds were not re-measured.
- The `exportVersionedDebugApk` finalizer still blocks a plain `:app:assembleDebug` while `releases/v2.7.5/AniBasic-2.7.5-debug.apk` exists; validation used `-x exportVersionedDebugApk`. No version bump was made (owner decision).
- Screen content was intentionally not redesigned in this pass; only root scaffolds and dock clearance changed. Screen-level redesigns and any content-surface migration remain for the next phase.
- Everything (Phase 0 + Phase 1 + Phase 2) is uncommitted on `anibasic-gilded-night-ui`; no commit, no push, old branch `anibasic-2.0-overhaul` @ `953cc94` untouched.

---

## 10. Status

- Phase 2 (app shell & floating navigation): **implemented and validated** by unit tests (35 suites, 261 tests), lint (0 errors, no new issues) and a successful debug build.
- Recommended before the next phase: owner review of this report, an on-device visual/TalkBack/font-scale pass (especially dock contrast over bright artwork, Calendar status-bar spacing and the three nav styles), then commit approval and a `versionName`/`versionCode` bump before any new APK export.
- Git: **no commit, no push**; `releases/v2.7.5/` untouched.
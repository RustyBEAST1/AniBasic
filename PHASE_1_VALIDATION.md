# AniBasic Gilded Night — Phase 1 Validation

> Validation of the completed Phase 1 (design-system foundation) on branch `anibasic-gilded-night-ui` (from `main` @ `4093e01`).
> No commit or push was made. Phase 2 has not been started.
> Date: 2026-12-25 · Validated scope: `ui/theme/*`, `ui/components/AniGlassSurface.kt`, `ui/components/AniComponentShowcase.kt`, theme unit tests, `docs/GILDED_NIGHT_DESIGN_SYSTEM.md`.

---

## 1. Commands executed

Toolchain (found in the approved temp directory; the host default Java 27 was not used):

- `JAVA_HOME=C:\Users\SONU\AppData\Local\Temp\opencode\jdk17\jdk-17.0.21.1+2`
- `ANDROID_HOME=C:\Users\SONU\AppData\Local\Temp\opencode\android-sdk` (platforms `android-35/36/37`, build-tools `34/35/36/37`; app uses `compileSdk = 36`)

Commands (PowerShell equivalents of the requested Gradle tasks):

| # | Command | Result |
| --- | --- | --- |
| 1 | `./gradlew :app:testDebugUnitTest` (first run) | **Failed**: 254 tests, 1 failure (test bug, see §2). |
| 2 | `./gradlew :app:testDebugUnitTest` (after fixes) | **BUILD SUCCESSFUL**, exit 0 — 258 tests, 0 failures. |
| 3 | `./gradlew :app:lintDebug` | **BUILD SUCCESSFUL**, exit 0 — 38 warnings, 1 hint, 0 errors. |
| 4 | `./gradlew :app:assembleDebug` | **APK built** (`app-debug.apk`, 23,711,684 bytes) but build **FAILED** in the project's custom `exportVersionedDebugApk` finalizer because `releases/v2.7.5/AniBasic-2.7.5-debug.apk` already exists (AGENTS.md release rule). Not caused by Phase 1. |
| 5 | `./gradlew :app:assembleDebug -x exportVersionedDebugApk` | **BUILD SUCCESSFUL**, exit 0. |
| 6 | Final chained run after the last code change: `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug -x exportVersionedDebugApk` | **BUILD SUCCESSFUL** in 1m 43s, exit 0 — 62 tasks (19 executed, 43 up-to-date). |

APK produced: `app/build/outputs/apk/debug/app-debug.apk` (24,321,920 bytes, timestamp 2026-12-25 16:51). The existing `releases/v2.7.5/` folder was not modified.

---

## 2. Test results

Final run — **35 suites, 259 tests, 0 failures, 0 errors, 0 skipped** (final chained run, exit 0).

| Suite | Tests | Failures |
| --- | --- | --- |
| `ui.theme.GildedNightTokensTest` | 19 | 0 |
| `ui.theme.AppShapesTest` | 9 | 0 |
| `ui.theme.AniGradientTokensTest` | 17 | 0 |
| `ui.theme.AppearanceSettingsTest` | 3 | 0 |
| `ui.theme.StatusPaletteTest` | 7 | 0 |
| `ui.theme.AtmosphereExtractorTest` | 2 | 0 |
| Remaining 29 suites (core/data/domain/notifications/screens/components) | 202 | 0 |

**Failure found and fixed on the first run:** `GildedNightTokensTest > palette matches the Gilded Night reference values` failed with `expected:<181> but was:<0>`. The test read the glass tint alpha byte with `Color.value shr 24`, but Compose packs ARGB into the high 32 bits of `Color.value` (the `Color(Long)` constructor shifts left by 32), so the correct extraction is `(value shr 56) and 0xFF`. The test was fixed; the palette value itself (`0xB5`) was correct.

New tests added during validation (all passing):

- `porcelain text on dark glass keeps AA contrast over canvas, mid-tone and white backdrops` (all 5 variants × 4 backdrops × 4 vertical fractions).
- `primary text on light glass keeps AA contrast over ivory, white and mid-tone backdrops`.
- `fallback glass ignores tint and sheen and keeps high contrast for porcelain text` (top equals bottom, equals `lerp(backdrop, baseFill, 0.96)`, >= 7:1 over white).
- `bright caller ambient tint is attenuated so porcelain text stays AA`.
- `simplified glass and disabled glass trigger the fallback independently`.

---

## 3. Lint results

`:app:lintDebug` — exit 0, **0 errors**, 38 warnings, 1 hint (39 issues total).

| Issue id | Count | Location | Relation to Phase 1 |
| --- | --- | --- | --- |
| `GradleDependency` | 18 | `gradle/libs.versions.toml` | Pre-existing dependency-update notices |
| `NewerVersionAvailable` | 16 | `gradle/libs.versions.toml` | Pre-existing Kotlin/plugin update notices |
| `AndroidGradlePluginVersion` | 1 | `gradle/libs.versions.toml` | Pre-existing |
| `ModifierParameter` | 1 | `AnimeDetailsScreen.kt:1191` | Pre-existing (untouched screen) |
| `SetJavaScriptEnabled` | 1 | `SettingsScreen.kt:605` | Pre-existing (untouched screen) |
| `UseKtx` | 1 | `TrailerPlayerScreen.kt:101` | Pre-existing (untouched screen) |
| `AutoboxingStateCreation` | 1 (hint) | `TrailerPlayerScreen.kt:95` | Pre-existing (untouched screen) |

No lint issue, warning or hint points at any Phase 1 file (`GildedNightTokens.kt`, `AniGlassSurface.kt`, `AniComponentShowcase.kt`, `Shape.kt`, `DesignSystem.kt`, `Surfaces.kt`, `Theme.kt`, `Color.kt`, `ColorWorlds.kt`). The 4 non-dependency issues predate Phase 1 (introduced by earlier Details/Settings work, not by this pass).

---

## 4. Build result

- `:app:compileDebugKotlin`, `:app:compileDebugUnitTestKotlin`, `:app:lintDebug` and `:app:assembleDebug` all succeed on the final code.
- No compiler warning was emitted for any Phase 1 file.
- `:app:assembleDebug` produces `app/build/outputs/apk/debug/app-debug.apk`. Its automatic finalizer `exportVersionedDebugApk` fails by design because version `2.7.5` already has an exported APK; per AGENTS.md the APK folder must not be overwritten and `versionName`/`versionCode` must be bumped (or the owner asked) before exporting. No version bump was made in this validation pass (unrelated to Phase 1). Excluding the export task (`-x exportVersionedDebugApk`) gives a clean `BUILD SUCCESSFUL`.
- No new dependencies, Gradle files, manifest or version changes.

---

## 5. Design-system verification

Files inspected: `GildedNightTokens.kt`, `AniGlassSurface.kt`, `AniComponentShowcase.kt`, `Theme.kt` (AniBasicTheme), `GildedNightTokensTest.kt`, `AppShapesTest.kt`, `AppShapesTest.kt`, `docs/GILDED_NIGHT_DESIGN_SYSTEM.md`.

### Glass variants (static + unit-test verification)

All five variants are exercised by `AniGlassVariant.entries` in both `AniComponentShowcase` (preview) and the token tests. They are not visually rendered here (no device/emulator/Android Studio preview) — rendering is verified by compile, code inspection and the pure rendered-colour model.

| Variant | Default shape | Dark base fill | Dark fill / tint / sheen α | Shadow / rim | Fallback (dark) |
| --- | --- | --- | --- | --- | --- |
| `DOCK` | `AniShapes.nav` (28dp) | `SurfaceRaised` #1B2632 | 0.90 / 0.22 / 0.50 | level4 / 0.42 | 0.96 flat, no sheen/rim/shadow |
| `FLOATING_CONTROL` | `AniShapes.featured` (20dp) | `BackgroundElevated` #111720 | 0.88 / 0.20 / 0.42 | level3 / 0.38 | 0.96 flat, no sheen/rim/shadow |
| `SHEET` | `AniShapes.sheet` (24dp top) | `SurfaceRaised` | 0.92 / 0.16 / 0.32 | level4 / 0.32 | 0.96 flat, no sheen/rim/shadow |
| `POPOVER` | `AniShapes.card` (16dp) | `SurfaceRaised` | 0.90 / 0.14 / 0.28 | level3 / 0.30 | 0.96 flat, no sheen/rim/shadow |
| `INDICATOR` | `AniShapes.control` (12dp) | `SurfaceRaised` | 0.86 / 0.26 / 0.22 | level0 / 0.30 | 0.96 flat, no sheen/rim/shadow |

Fallback behaviour is consistent: every variant with `usesLayeredEffects = false` renders exactly one flat fill (`lerp(backdrop, baseFill, fillAlpha)` — 0.96 dark / 0.98 light), ignores tint and sheen at top and bottom, draws no shadow and uses a 1dp hairline `AniBorders.subtle` border. Light mode uses white base fills (0.86–0.94) with dark-world-accent-independent text. The reduced-effects fallback comes from one pure function (`AniGlass.specFor`) and one pure trigger (`AniGlass.useReducedEffects`), so every variant falls back identically.

### Fixes made during validation (Phase 1 scope only)

1. **Reduced motion no longer strips static glass treatments** (was a Phase 1 defect). `AniGlassSurface` previously computed `reducedEffects = reducedMotion || !useGlass || SIMPLIFIED`, so reduced motion — including the `REDUCED` animation-intensity preset through `rememberReducedMotion()` — flattened the glass and removed its static sheen, rim and shadow. Now:
   - `AniGlass.useReducedEffects(useGlass, glassIntensity)` = `!useGlass || glassIntensity == GlassIntensity.SIMPLIFIED` — two independent material triggers.
   - Reduced motion only zeroes the tint colour animation through `AppMotion.duration` (instant tint switch); the static layered material stays intact.
2. **Dark glass contrast retuned** (see §6). Original alphas (e.g. `FLOATING_CONTROL` fill 0.74, `DOCK` 0.80, `INDICATOR` 0.62 with tint 0.30/0.26/0.40) rendered `TextPrimary` at only 3.40–3.72:1 over mid-tone artwork, 2.38–3.72:1 over white, and `TextSecondary` at 2.57–3.76:1 even over the dark canvas. Fill alphas were raised and top tint/sheen lowered (table above); the flat fallback alphas (0.96/0.98) are unchanged.
3. **Ambient tint capped.** `AniGlass.tintAlphaScale(tint, worldAccent)` attenuates a caller-supplied `ambientTint` brighter than the active world accent (proportional to luminance), so a white/bright artwork tint cannot push the glass top below AA. Tints at or below the accent (and all darkening tints) are unchanged.
4. **Test alpha-byte fix** (§2).

`AniGlass.renderedFill(...)` was added as a pure model of the component's layer order (fill → vertical tint gradient → top sheen) so tests measure what the component actually draws; the component and the model share the sheen-factor constants.

---

## 6. Accessibility findings

### 6.1 Text contrast on solid (opaque) surfaces

Computed in `GildedNightTokensTest` (WCAG 2.x relative-luminance formula); all pass:

| Pair | Ratio | AA (4.5) |
| --- | --- | --- |
| `TextPrimary` on `Background` / `Surface` / `SurfaceRaised` | 17.28 / 15.03 / 13.69 | pass (>= 7) |
| `TextSecondary` on `Background` / `Surface` / `SurfaceRaised` | 9.12 / 7.93 / 7.23 | pass |
| `TextMuted` on `Background` / `Surface` / `SurfaceRaised` | 5.01 / 4.97 / 4.53 | pass (nudged `#778391` → `#808D9B` for the raised case) |
| `Gold` on `Background` / `Surface` | 12.79 / 11.12 | pass |
| `OnGold` on `Gold` | 12.84 | pass |
| `Success` / `Warning` / `Error` on `Surface` | 8.26 / 9.01 / 6.28 | pass |

### 6.2 Text contrast on translucent glass (rendered stack, worst case)

Measured at the brightest point (top edge, tint + sheen active) across the canvas `#0B0E12`, dark artwork `#404040`, mid artwork `#808080` and white backdrops, at vertical fractions 0, 0.25, 0.5 and 1. **`TextPrimary` minimum ratios after the retune:**

| Variant | Dark glass min ratio | Light glass min ratio (primary text) | Fallback over white |
| --- | --- | --- | --- |
| `DOCK` | 5.08 | 13.17 | 12.19 |
| `FLOATING_CONTROL` | 5.97 | 13.07 | 12.19 |
| `SHEET` | 6.51 | 14.15 | 12.19 |
| `POPOVER` | 6.54 | 14.16 | 12.19 |
| `INDICATOR` | 4.66 | 11.62 | 12.19 |

With the brightest possible caller `ambientTint` (white, attenuated by `tintAlphaScale`): DOCK 5.43, FLOATING_CONTROL 6.43, SHEET 6.88, POPOVER 6.84, INDICATOR 5.01. All pass AA.

**Rule (now documented in `GILDED_NIGHT_DESIGN_SYSTEM.md` and the component KDoc):** only `TextPrimary` text/icons go on glass; `TextSecondary` / `TextMuted` copy must stay on solid content surfaces (`Modifier.aniContentSurface`). No Phase 1 screen places secondary text on `AniGlassSurface` yet (the component is not used by any screen in Phase 1).

Caveat: ratios are computed in sRGB from the layer math (`AniGlass.renderedFill`), not sampled from rendered pixels; they do not cover an unknown future tint colour supplied by callers beyond the luminance cap, nor alpha-blended child content inside a glass surface.

### 6.3 Reduced motion

- `AppMotion.duration(base, settings)` returns 0 when system animators are off (`ValueAnimator.areAnimatorsEnabled() == false`) or `reducedMotionOverride` is set; the glass tint `animateColorAsState` uses that duration, so it switches instantly.
- `AniGlassSurface` no longer inspects reduced motion for its material: sheen, rim highlight, shadow and tint wash remain as static visuals. Verified by code inspection, the `useReducedEffects` test (motion never triggers the flat fallback) and the existing `AppMotion.duration` zero-duration assertion.
- `rememberReducedMotion()` / `pressScale` behaviour is unchanged (press scale animation disabled under reduced motion; static button visuals kept).

### 6.4 Simplified glass vs. disabled glass (independent modes)

- **Disabled glass**: `surfaces.useGlass == false` (Minimal style, Cinematic style — `rememberAniSurfaces` sets `useGlass = style == LIQUID_GLASS && intensity != SIMPLIFIED`).
- **Simplified glass**: `appearance.glassIntensity == GlassIntensity.SIMPLIFIED` (available on any style via Appearance).
- Unit test `simplified glass and disabled glass trigger the fallback independently` covers: disabled + BALANCED/RICH → fallback; enabled + SIMPLIFIED → fallback; enabled + SUBTLE/BALANCED/RICH → normal layered glass. Both feed the same deterministic flat spec, so fallback appearance is identical.

---

## 7. Compatibility findings

| Check | Result | Evidence |
| --- | --- | --- |
| Existing themes still work | Pass | Light `midnight` world (warm ivory) unchanged and asserted; AMOLED branch of `Theme.kt`/`Surfaces.kt` untouched except new `contentSurface` values; theme unit tests pass. |
| Existing accent worlds unchanged | Pass | `git diff ColorWorlds.kt` only edits the `midnightDark` block (lines ~296–347); every other dark/light world untouched. |
| Existing screens compile without modifications | Pass | `:app:compileDebugKotlin` succeeded; no file under `ui/screens`, `ui/navigation` or `MainActivity` was modified. `AniShapes.nav` is now 28dp and `AppDimensions.cardCornerRadius` defaults to 16dp — visual token changes only, no signature breaks. |
| Existing navigation works | Pass (static) | No navigation/graph/route file changed; full app compiles and APK assembles. Runtime navigation not device-tested. |
| No business logic or database code changed | Pass | `git status`:`git diff` limited to `ui/theme/{Color,ColorWorlds,DesignSystem,Shape,Surfaces,Theme}.kt`, `ui/theme/AppShapesTest.kt`, `PROGRESS.md`, plus new `ui/theme/GildedNightTokens.kt`, `ui/components/AniGlassSurface.kt`, `ui/components/AniComponentShowcase.kt`, `GildedNightTokensTest.kt`, `docs/GILDED_NIGHT_DESIGN_SYSTEM.md`, `PHASE_1_VALIDATION.md`. No ViewModel, repository, Room, DAO, provider, worker or manifest changes. |
| No unnecessary dependencies introduced | Pass | `gradle/libs.versions.toml` and all `*.gradle.kts` files are unmodified; `@Preview` uses the already-present `ui-tooling-preview`. |
| Existing shared behaviour | Pass | `AniGradientTokensTest` 17/17, `StatusPaletteTest` 7/7, `AppearanceSettingsTest` 3/3 pass; legacy `aniSurface`/`GlassSurface` untouched. |

---

## 8. Remaining limitations

- No emulator/device run: glass variants, blur-free layered rendering, dock/sheet appearance, light/dark/AMOLED looks, TalkBack, font-scale and frame-time performance were **not** visually or manually verified. The three `@Preview`s in `AniComponentShowcase.kt` compile but were not rendered in Android Studio.
- Contrast figures are computed from the pure layer model in unit tests (sRGB compositing), not pixel-sampled from a rendered screen.
- `AniGlassSurface` is not yet used by any production screen (Phase 2 work); its visual integration with the existing dock/sheets is unverified.
- Advanced live blur/backdrop sampling is intentionally absent (layered material only).
- `:app:assembleDebug` without arguments fails at the project's `exportVersionedDebugApk` guard while version `2.7.5` already has an exported APK in `releases/v2.7.5/`; exporting a new APK needs a version bump (owner decision, not done here).
- 4 pre-existing lint warnings and 1 hint remain in untouched screens (Details, TrailerPlayer, Settings); left alone as unrelated.

---

## 9. Recommended fixes (not blocking Phase 1)

1. **Device/visual pass in Phase 2**: open the three previews in Android Studio and inspect the dock, sheet, popover, floating control and indicator on a real device in dark, light and AMOLED; run TalkBack and a 200% font-scale pass.
2. **Before the next APK export**: bump `versionName`/`versionCode` (owner decision) so `exportVersionedDebugApk` can write `releases/v<version>/`.
3. **Keep the text-on-glass rule** in Phase 2 migrations: porcelain `TextPrimary` only on `AniGlassSurface`; secondary/muted copy on `Modifier.aniContentSurface`; if the Phase 2 dock will overlay busy poster artwork, keep the 0.90 fill (or add a local scrim) rather than lowering it.
4. **Optionally** add a Compose UI/screenshot test dependency in a later phase (not Phase 1) to sample real rendered pixels and catch draw-pipeline drift between `AniGlass.renderedFill` and `AniGlassSurface`.
5. **Optionally** address the 4 pre-existing non-dependency lint items in Details/TrailerPlayer/Settings as a separate cleanup.

---

## 10. Status

- Phase 1: **validated** — tests, lint and debug build pass on the final code; no Phase 1 files have lint or compiler warnings.
- Phase 2: **not started**.
- Git: **no commit, no push**; all Phase 0 + Phase 1 + validation changes remain uncommitted in the working tree on branch `anibasic-gilded-night-ui`. `releases/v2.7.5/` untouched.

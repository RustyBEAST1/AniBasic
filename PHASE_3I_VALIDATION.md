# Phase 3I — Shared Settings & Content Primitives Validation

- **Branch:** `anibasic-gilded-night-ui`
- **HEAD:** `92ded24c1793014e2f8bdd0f1f0475d3e5e39670` (Phase 3G checkpoint)
- **Version:** `2.7.5` / versionCode `24` (unchanged)
- **Date:** 2026-12-26
- **Scope status:** implementation complete; no commit, push, version bump or release export

## 1. Objective and scope

Phase 3I extracts the reusable Gilded Night settings/content presentation primitives that the remaining screen migrations (3J–3O) depend on, splits action-pill semantics from selection-pill semantics, unifies accent swatches, restyles the shared notice card on a solid surface, and adds pure-helper tests, previews and documentation.

**In scope**

- New shared composables in `ui/components/SettingsComponents.kt` and `ui/components/ContentComponents.kt`.
- `AniActionPill` added to `ui/components/AniComponents.kt`.
- `Phase3NoticeCard` and `AccentColorPicker` in `ui/components/Phase3Common.kt` rewired onto the new primitives.
- `SettingsScreen.kt` settings helpers converted to thin aliases over `AniSettings*`; settings accent swatch delegates to `AniAccentSwatch`; imperative action pills in Settings, Browse and Recommendations migrated to `AniActionPill`.
- Preview-only showcase, pure-helper tests, design-system documentation, `PROGRESS.md`.

**Out of scope (preserved)**

- No screen redesigns. No ViewModel, repository, use-case, domain, provider, Room, DataStore, navigation, Gradle, dependency, theme-palette or typography changes.
- No destructive-action confirmations, dialog error-placement fixes, appearance-editor ownership changes or `ChoiceRow` semantics changes (deferred to 3J–3O).
- No legacy `AniCard`, `EmptyStateView`, `ErrorStateView` or `AniPill` default changes.

## 2. Phase 3H recommendations addressed

| Phase 3H recommendation | Phase 3I result |
| --- | --- |
| Extract settings primitives to `ui/components/SettingsComponents.kt` using `aniContentSurface`, `AniType`, spacing tokens; keep old names as thin aliases | Done — `AniSettingsSectionLabel`, `AniSettingsCard`, `AniSettingsToggleRow`, `AniSettingsLinkRow`; `SectionLabel`, `SettingsCard`, `ToggleRow`, `SettingLinkRow` in `SettingsScreen.kt` are thin aliases. No import churn in Appearance, NotificationSettings, ProfileCustomize or Collections. |
| Add a solid `AniContentCard` using `aniContentSurface`; keep legacy `AniCard` | Done — `AniContentCard` added; legacy `AniCard` left unchanged. |
| Build compact solid empty/error states | Done — `AniEmptyState` and `AniErrorState` added; legacy `EmptyStateView`/`ErrorStateView` left unchanged. |
| Split pill semantics (action vs selection) without breaking migrated screens | Done — new `AniActionPill` (`Role.Button`, no selected state); `AniPill` unchanged (`Role.Tab` + selected). Only imperative action call sites migrated; selection/filter pills stay `AniPill`. |
| Unify accent swatch/picker | Done — `AniAccentSwatch` (38dp circle in 48dp target, `Role.RadioButton` + selected, ring + inner ink dot); `AccentColorPicker` and Settings `AccentSwatch` use it. Appearance `AccentDot` remains untouched pending its screen phase. |
| Restyle `Phase3NoticeCard` on a solid surface; verify existing callers | Done — `Phase3NoticeCard` now renders on `AniContentCard`. Existing callers in ProfileCustomize, Collections and CollectionDetail keep the same parameters and behaviour. |
| Pure helper tests if helpers are added | Done — `SharedComponentsTest` (5 tests) covers accent row chunking and description helpers. |

Not addressed in 3I (deferred as planned): `Skeletons.kt` updates, collection/account dialog extraction, screen-specific redesigns, legacy component call-site removal.

## 3. Reused and extended components

- **`AniPill`** (`AniComponents.kt`): unchanged implementation and semantics (`Role.Tab` + selected); remains the selection/filter control.
- **`AniComponents.kt`**: extended with `AniActionPill` using existing tokens (`AniType`, `AniSpacingScale`, `AniShapes.pill`, `aniContentSurface`, `pressScale`). Existing button, card, state and pill components are untouched.
- **`Phase3Common.kt`**: `Phase3NoticeCard` and `AccentColorPicker` signatures unchanged; internals rewired to `AniContentCard`, `AniAccentSwatch` and the pure accent helpers. `phase3FieldColors()` unchanged.
- **`SettingsScreen.kt`**: existing internal names preserved as thin aliases over the shared primitives so Appearance, NotificationSettings, ProfileCustomize and Collections continue compiling without import changes.
- **Legacy surfaces preserved:** `AniCard`, `EmptyStateView`, `ErrorStateView`, `AccentDot` and all theme tokens are unchanged.

## 4. New components and responsibilities

| Component | File | Responsibility |
| --- | --- | --- |
| `AniSettingsSectionLabel` | `ui/components/SettingsComponents.kt` | Grouped settings heading with `AniType.sectionTitle`, heading semantics and spacing-token padding. |
| `AniSettingsCard` | `ui/components/SettingsComponents.kt` | Solid grouped settings container on `aniContentSurface` (no glass), default large shape and token padding. |
| `AniSettingsToggleRow` | `ui/components/SettingsComponents.kt` | Title + description + trailing switch; switch is the only toggle target; row minimum height `AniLayout.touchTargetMin`. |
| `AniSettingsLinkRow` | `ui/components/SettingsComponents.kt` | Icon tile + title + subtitle + trailing chevron; `Role.Button`, press-scale, token spacing, touch-target minimum height. |
| `AniContentCard` | `ui/components/ContentComponents.kt` | Solid content container on `aniContentSurface` with configurable `shape`, `raised` and `contentPadding`. |
| `AniEmptyState` | `ui/components/ContentComponents.kt` | Compact solid empty state: tinted medallion icon, heading, message, optional single primary action. |
| `AniErrorState` | `ui/components/ContentComponents.kt` | Compact solid error state: error medallion, heading, message, single retry button (default "Try again"). |
| `AniAccentSwatch` | `ui/components/ContentComponents.kt` | Shared single-select accent swatch: 38dp circle inside a 48dp target, optional caption, `Role.RadioButton` + selected semantics, 2dp selected ring and 10dp ink dot (selection not colour-only). |
| `AniActionPill` | `ui/components/AniComponents.kt` | Imperative action pill with `Role.Button`, no selected state; `primary` gold fill or tonal solid surface, optional leading icon and `enabled` state. |
| `AccentSwatchColumns` / `accentSwatchRows` / `accentSwatchContentDescription` / `accentColorContentDescription` | `ui/components/ContentComponents.kt` | Compose-free helpers for 5-column accent grid chunking and accessible swatch descriptions. |

## 5. Files changed

**New files**

- `app/src/main/java/app/anibasic/android/ui/components/SettingsComponents.kt`
- `app/src/main/java/app/anibasic/android/ui/components/ContentComponents.kt`
- `app/src/main/java/app/anibasic/android/ui/components/SharedComponentsShowcase.kt` (preview-only, not in navigation)
- `app/src/test/java/app/anibasic/android/ui/components/SharedComponentsTest.kt`
- `PHASE_3I_VALIDATION.md` (this file)

**Modified files**

- `app/src/main/java/app/anibasic/android/ui/components/AniComponents.kt` — added `AniActionPill` and its imports.
- `app/src/main/java/app/anibasic/android/ui/components/Phase3Common.kt` — `Phase3NoticeCard` on `AniContentCard`; `AccentColorPicker` on `AniAccentSwatch` + helpers.
- `app/src/main/java/app/anibasic/android/ui/screens/settings/SettingsScreen.kt` — settings helpers became aliases; private `AccentSwatch` delegates to `AniAccentSwatch`; Connect/Disconnect/Clear/Try again use `AniActionPill`; removed now-unused imports.
- `app/src/main/java/app/anibasic/android/ui/screens/browse/BrowseScreen.kt` — Load more / Retry use `AniActionPill`.
- `app/src/main/java/app/anibasic/android/ui/screens/recommendations/RecommendationsScreen.kt` — Add to Planned / Add to collection use `AniActionPill`.
- `docs/GILDED_NIGHT_DESIGN_SYSTEM.md` — appended §20 "Shared settings & content primitives (Phase 3I)".
- `PROGRESS.md` — Phase 3I entry added after Phase 3H.

Pre-existing Phase 3H deliverable `PHASE_3H_REMAINING_SCREENS_AUDIT.md` and all other pre-existing untracked files/directories remain untouched.

## 6. Public APIs and usage

```kotlin
// Settings family
AniSettingsSectionLabel(text = "Playback")
AniSettingsCard {
    AniSettingsLinkRow(icon = Icons.Rounded.Palette, title = "Appearance", subtitle = "...", onClick = {})
    AniDivider()
    AniSettingsToggleRow(title = "Notifications", description = "...", checked = true, onCheckedChange = {})
}

// Solid content / states
AniContentCard(raised = false) { /* content */ }
AniEmptyState(icon = Icons.Rounded.Bookmarks, title = "...", message = "...", actionLabel = "Action", onAction = {})
AniErrorState(title = "...", message = "...", onRetry = {}, retryLabel = "Try again")

// Accent swatch + picker
AniAccentSwatch(color = preset.primaryDark, selected = selected, onClick = {}, contentDescription = accentSwatchContentDescription(preset.label), label = preset.label)
AccentColorPicker(selected = accent, onSelect = { accent = it })

// Action vs selection pills
AniActionPill(label = "Disconnect", onClick = {})
AniActionPill(label = "Connect", primary = true, onClick = {})
AniPill(label = "All", selected = true, onClick = {}) // selection/filter only
```

Usage rules (also documented in `docs/GILDED_NIGHT_DESIGN_SYSTEM.md` §20):

- Use `AniActionPill` for imperative actions; keep `AniPill` for single-choice/filter controls.
- Prefer `AniSettingsCard` + rows and `AniContentCard` / `AniEmptyState` / `AniErrorState` for new or redesigned screens. Legacy component names stay until their screen phase migrates call sites.
- `AniAccentSwatch` is the single accent-swatch implementation for new work.

## 7. Tests and previews

- **Unit tests:** `app/src/test/java/app/anibasic/android/ui/components/SharedComponentsTest.kt` — 5 tests: default 5-column chunking and order, explicit column count with remainder, empty input and non-positive column clamping, named accent description suffix, unlabelled position/total description. All pass.
- **Preview showcase:** `ui/components/SharedComponentsShowcase.kt` contains 3 preview-only composables (settings primitives with normal/long text, content states, actions/accent swatches including selected/unselected/disabled/long label). It is not wired into navigation and uses no app data or fake app content.
- **Gap:** Compose interaction/semantics tests are not configured in this project (no Compose UI test rule dependency added, per no-dependency constraint); rendering, semantics and interaction remain runtime-unverified.

## 8. Behaviours left unchanged

- All routes, navigation callbacks, ViewModels, repositories, providers, Room/DataStore schemas and preference keys.
- Settings/Appearance/NotificationSettings/ProfileCustomize/Collections existing flows and imports (aliases preserve their call sites).
- `ChoiceRow` semantics, destructive-action behaviour (no new confirmations), appearance-editor duplication, dialog error placement.
- `AniPill` selection semantics for existing selection/filter call sites in Settings, Browse and Recommendations.
- `AniCard`, `EmptyStateView`, `ErrorStateView`, `AccentDot`, theme palette, typography, shapes, motion and glass tokens.
- Gradle files, dependencies, version name/code and release artifacts.

## 9. Limitations and deferred work

- Visual and interaction verification on a device/emulator was not possible (`adb-unavailable`); previews are compile-checked only, not rendered here.
- Compose UI/semantics tests are not available without adding test dependencies; only pure helpers have automated coverage.
- `Phase3NoticeCard` and `AccentColorPicker` now render with the new solid/shared primitives, so existing callers (ProfileCustomize, Collections, CollectionDetail) inherit the intended Phase 3I visual change; behaviour is unchanged and compile/tests pass, but visual appearance is unverified at runtime.
- Settings still contains `ChoiceRow` semantics issues and appearance-editor overlap; deferred to the Settings/Appearance phase.
- Legacy surfaces still used by non-migrated screens and `Skeletons.kt` updates are deferred to later phases (3J–3P).
- `AppearanceScreen`'s `AccentDot` was not migrated in 3I to avoid touching an out-of-scope screen; it can adopt `AniAccentSwatch` during its phase.

## 10. Validation commands and results

Environment: `JAVA_HOME` = approved JDK 17 temp path, `ANDROID_HOME`/`ANDROID_SDK_ROOT` = approved Android SDK temp path.

| Check | Command | Result |
| --- | --- | --- |
| Unit tests (fresh) | `./gradlew :app:testDebugUnitTest --rerun-tasks --console=plain` | **BUILD SUCCESSFUL in 1m 23s**; **43 suites / 385 tests / 0 failures / 0 errors / 0 skipped**; `SharedComponentsTest` 5/5 pass |
| Lint (fresh) | `./gradlew :app:lintDebug --rerun-tasks --console=plain` | **BUILD SUCCESSFUL in 2m 20s**; **0 errors, 37 warnings, 1 hint** (unchanged baseline); only touched-file finding is pre-existing `SetJavaScriptEnabled` in `SettingsScreen.kt` (WebView security config untouched) |
| Debug build (fresh) | `./gradlew :app:assembleDebug -x exportVersionedDebugApk --rerun-tasks --console=plain` | **BUILD SUCCESSFUL in 1m 30s**; debug APK `app/build/outputs/apk/debug/app-debug.apk` **23,875,524 bytes**, SHA-256 `E0B5D5F68C6A00A6C033B5E04323059D26BEF17C61933067668EEF536031C40D` |
| Whitespace check | `git diff --check` | exit 0 (benign LF→CRLF warnings from working-copy line endings only) |

Compile warnings observed are pre-existing (annotation-target, named-parameter, deprecated-icons warnings in files not changed by Phase 3I); no new warnings from Phase 3I files.

## 11. Runtime QA limits

- No emulator or device available (`adb-unavailable`): no visual screenshots, TalkBack/semantics walkthrough, font-scale/large-text check, touch-target verification, landscape/cutout check or frame-time check.
- Android Studio previews were not rendered in this environment; the showcase compiles only.
- All accessibility/semantics claims (roles, selected state, descriptions, heading semantics) are code-derived and await runtime verification.

## 12. Git and release integrity

- **Working tree:** Phase 3H and Phase 3I changes remain uncommitted on `anibasic-gilded-night-ui` at HEAD `92ded24c1793014e2f8bdd0f1f0475d3e5e39670`. No commit, push, reset, clean, stash or force operation performed.
- **Tracked changes:** the 7 modified files listed in §5 plus Phase 3H's `PROGRESS.md` entry (same file).
- **Untracked:** the 4 new Phase 3I source/test files, this validation file, `PHASE_3H_REMAINING_SCREENS_AUDIT.md`, and all pre-existing untracked docs/dirs/releases listed in Phase 3H.
- **Release artifact:** `releases/v2.7.5/AniBasic-2.7.5-debug.apk` (23,662,532 bytes) SHA-256 `1E4A82725C64E16C508962DAD5A6C97C3BCF4BC680F392EB49FC6D5B7795CEFA`, unchanged; no APK exported; `exportVersionedDebugApk` excluded; version `2.7.5` / versionCode `24` unchanged.
- **Next step:** stop after Phase 3I and await owner approval before Phase 3J.

# Phase 3K — Settings & Appearance Gilded Night Redesign Validation

**Date:** 2026-12-26
**Branch:** `anibasic-gilded-night-ui`
**Baseline HEAD:** `f82a45ede83a564540f38f214f16ca94c4b71134` (Phase 3J checkpoint)
**Scope:** Settings (`settings`) and Appearance (`appearance`) only — Gilded Night redesign, extracted `SettingsDialogs.kt`, M-04 ownership assessment, M-05 destructive-action confirmations, M-08 first Discover section Move-up no-op, L-04 ChoiceRow semantics. No commit, no push, no version bump, no APK export. Stopped before Phase 3L.

---

## 1. Initial baseline

- Branch `anibasic-gilded-night-ui` at `f82a45ede83a564540f38f214f16ca94c4b71134`; earlier checkpoints `92ded24` (3G), `81df6e8` (3H), `326e4ab` (3I) and `f82a45e` (3J) preserved.
- Version `2.7.5` / `versionCode 24` in `app/build.gradle.kts`; unchanged.
- Tracked working tree clean; only pre-existing untracked files/directories remained (plan docs, `.impeccable/`, `.opencode/`, `artifacts/`, `uploads/`, `releases/v2.1.0`–`v2.7.5`).
- `git diff --check` exit 0.
- Test baseline: 46 suites / 415 tests / 0 failures / 0 errors / 0 skipped. Lint baseline: 0 errors / 37 warnings / 1 hint.
- Release artifact `releases/v2.7.5/AniBasic-2.7.5-debug.apk` SHA-256 `1E4A82725C64E16C508962DAD5A6C97C3BCF4BC680F392EB49FC6D5B7795CEFA`.
- Validation toolchain: JDK 17 and Android SDK at the approved temporary paths; Gradle wrapper invoked with `--console=plain`.

## 2. Files and routes inspected

- Requirements/planning: `AGENTS.md`, `PHASE_3H_REMAINING_SCREENS_AUDIT.md` (§§5.8, 5.9, 7, 8, 9; rows M-04, M-05, M-08, L-04), `PHASE_3J_VALIDATION.md`, `AniBasic_UI_Overhaul_Roadmap.md`, `docs/GILDED_NIGHT_DESIGN_SYSTEM.md` (§§1–21), `PROGRESS.md`.
- Routes and entry points: `AniBasicNav.kt` (`Route.Settings = "settings"`, `Route.Appearance = "appearance"`, `ProfileScreen(onOpenSettings, onOpenAppearance)`), `ProfileScreen.kt` (Settings and Appearance shortcut rows + header Settings icon), `SettingsScreen` link row → Appearance.
- Screens/ViewModels: `SettingsScreen.kt`, `SettingsViewModel.kt`, `AppearanceScreen.kt`, `AppearanceViewModel.kt`.
- Domain/data: `AppearanceSettings.kt` (`ExtendedThemeMode`, `AccentPalette`, `AppearanceStyle`, all appearance enums, `withStylePreset`, `DEFAULT_HOME_SECTIONS`), `Preferences.kt` (`ConflictPolicy`, `ThemeMode`, `UserPreferences`), `Provider.kt`, `Anime.kt` (`PreferredTitleLanguage`, `TitlePreference`), `PreferencesRepositoryImpl.kt`, `AuthRepository`/`AuthRepositoryImpl.kt` (`disconnect`), `UseCases.kt` (`SyncProviderUseCase`), `core/AppResult.kt` (`runSuspendCatching`).
- Shared UI: `SettingsComponents.kt`, `ContentComponents.kt` (`AniAccentSwatch`, `accentSwatchContentDescription`), `AniComponents.kt` (`AniPill`, `AniActionPill`, `AniIconButton`, `pressScale`, `AniDivider`), `Phase3Common.kt` (`Phase3NoticeCard`), `EditorialComponents.kt` (`AniScreenHeader`), `AniScreenScaffold.kt`, `GildedNightTokens.kt` (`AniType`, `AniSpacingScale`, `AniLayout`, `AniRadius`, `AniShapes`, `LocalAniInsets`), `Surfaces.kt` (`aniContentSurface`, `LocalAniSurfaces`).
- Reference/tests: `PreferencesRepositoryTest.kt`, `AppearanceSettingsTest.kt`, `AnimeDetailsViewModelTest.kt`, `CollectionsViewModelTest.kt`, `app/build.gradle.kts` test dependencies.

## 3. Existing Settings and Appearance functionality (preserved)

- **Settings** (`SettingsViewModel`): observes `UserPreferences`, `observeAppearance()`, `observeAccounts()`, preferred title language and transient auth/dialog/message state. Existing controls preserved: theme (`ExtendedThemeMode`), accent (`AccentPreset` subset of `AccentPalette`), preferred anime title (`PreferredTitleLanguage`), provider accounts Connect / Kitsu sign-in dialog / AniList in-app browser + manual redirect fallback, Disconnect, default catalog provider, auto-sync on connect, high-quality artwork only, Show Anime Trailers, conflict policy, search history Clear, version footer.
- **Appearance** (`AppearanceViewModel`): observes `observeAppearance()` and `observePreviousAppearance()`. Existing controls preserved: theme mode, every `AccentPalette` plus `CUSTOM` with the 8 custom shades, style presets with mapped tokens (`withStylePreset`), background style, detail atmosphere toggle, ambient tint strength, glass intensity, floating chrome opacity, edge highlight, depth shadow, corner radius, animation intensity, reduce-motion override, layout density, poster size, poster shape, poster display, grid columns, font weight, text size, nav bar style, tab labels, Discover section visibility and order (Move up), Reset theme & colours / Reset surface style / Reset layout & type / Reset everything, Restore previous look.
- Both screens retained their existing ViewModel setters, mappings, persistence keys and reset transformations. Main screen callbacks were only rewired through the confirmation flow (or disabled boundary for Move-up).

## 4. Appearance editor ownership assessment (M-04)

- **Finding:** appearance editing is duplicated across two screens with different breadth. Settings edits `ExtendedThemeMode`, a subset of `AccentPalette` through `AccentPreset` (MIDNIGHT, SILVER, RED, YELLOW, BROWN, GOLD, VERDANT), and preferred title language. Appearance edits the full `AppearanceSettings` (all palettes including `CUSTOM` + 8 shades, style, background, chrome, motion, layout/typography, navigation, Discover sections, resets and restore). Both write to the same repository (`PreferencesRepositoryImpl` keys `ui.appearance_settings_v1`, `ui.previous_appearance_v1`, `ui.search_history`, `ui.preferred_title_language`), and both routes/entry points (Profile → Settings, Profile → Appearance, Settings link row → Appearance) are live.
- **Decision this phase:** no destructive consolidation and no ownership change. Both routes, both Profile entry points, the Settings link row and the inline Settings appearance controls are preserved; both ViewModels continue sharing the same repository keys; Settings edits remain visible in Appearance and vice versa (covered by tests).
- **Recommendation (future owner decision):** choose a single canonical owner for appearance editing — likely Appearance for the full appearance model while Settings keeps the link row and non-appearance settings (or a read-only summary). Until the owner decides, duplication is intentional and documented; do not silently remove either screen's controls.

## 5. Destructive actions inventory (M-05)

| Screen | Action | Row/control | Underlying operation (unchanged) |
| --- | --- | --- | --- |
| Settings | Disconnect provider | Accounts section "Disconnect" `AniActionPill` | `AuthRepository.disconnect(provider)` |
| Settings | Clear search history | Data on this device "Clear" `AniActionPill` | `PreferencesRepositoryImpl.clearSearchHistory()` |
| Appearance | Reset theme & colours | Theme & colour section action | `updateAppearance(::resetThemeAndColorsSettings)` |
| Appearance | Reset surface style | Surface style section action | `updateAppearance(::resetSurfaceStyleSettings)` |
| Appearance | Reset layout & type | Layout & typography section action | `updateAppearance(::resetLayoutAndTypeSettings)` |
| Appearance | Reset everything | Reset & restore section action | `resetAppearanceToDefaults()` |

Harmless settings changes (theme, accent, toggles, sliders, selection pills) and **Restore previous look** do **not** ask for confirmation; Restore previous runs directly and reports a notice. It is reversible and not treated as destructive.

## 6. Confirmation behavior and failure handling

- **Never on open:** opening a dialog only sets pending state (`SettingsViewModel.pendingDestructive` / `AppearanceViewModel.pendingReset`). No repository/auth call happens until confirm. Cancel, Back and outside dismissal call `dismissDestructiveAction()` / `dismissReset()`, which clear pending/error and never execute the operation.
- **Dialog identity and copy:** every action has a distinct title, consequence message, confirm label and success/failure message from pure helpers in `SettingsPresentation.kt` and `AppearancePresentation.kt`. Titles ask a question ("Disconnect Kitsu?", "Clear search history?", "Reset theme & colours?", "Reset surface style?", "Reset layout & type?", "Reset everything?"); messages name what is removed/reset.
- **Safe default and styling:** shared `DestructiveConfirmDialog` in `SettingsDialogs.kt` renders on `LocalAniSurfaces.current.contentSurfaceRaised`, heading-semantics title, plain message, inline `SettingsDialogError` error panel (polite live region), Cancel `TextButton` as the safe default and an error-coloured confirm button; both buttons enforce 48dp minimum height.
- **Busy / repeated taps:** ViewModel state adds `destructiveInProgress` / `resetInProgress`; confirm shows a spinner, both buttons are disabled, `onDismissRequest` is ignored while busy, and ViewModel guards (`inProgress` check) ignore repeat confirm, new request and dismiss calls. A gated-fake test asserts the operation runs exactly once.
- **Close only on success:** success clears pending, clears error and sets the success notice (Settings `statusMessage`; Appearance `message`). Failure keeps the dialog open, stops busy, sets the error message inside the dialog and does not set a success notice. Settings/Appearance failure paths are wrapped in `runSuspendCatching`.
- **Compatibility:** old direct APIs (`disconnectProvider`, `clearSearchHistory`, `resetThemeAndColors`, `resetGlass`, `resetLayoutAndTypography`, `resetAll`) remain on the ViewModels for existing callers/tests, but the screens now route every destructive action through request → confirm.

## 7. Move-up no-op root cause and fix (M-08)

- **Root cause:** the first Discover section row rendered an `AniIconButton` with `onClick = onMoveUp`; the ViewModel's move-up on index 0 was a no-op, but the button remained focusable/clickable (announced as an actionable button that did nothing). A manual dim tint made it look disabled while still accepting taps.
- **Fix:** `HomeSectionRow` now uses `AniIconButton(icon = ArrowUpward, contentDescription = "Move <section> up", onClick = onMoveUp, enabled = !isFirst, tint = onSurface, size = 34.dp)`. `AniIconButton(enabled = false)` already removes the click action, exposes `disabled()` semantics, applies 0.38 alpha and skips press-scale; no manual dim tint remains.
- **Pure rules:** `canMoveHomeSectionUp(index) = index > 0` and `moveHomeSectionUp(sections, type)` return the same list for a missing/first section (so no repository write occurs in that case) and swap only with the predecessor otherwise. ViewModel delegates to the helper.
- **Tests:** boundary/missing/order preservation in `AppearancePresentationTest`; first item no-op with no store write and later-section reorder/toggle persistence in `AppearanceViewModelTest`.

## 8. ChoiceRow semantic corrections (L-04)

- Added `ChoiceRowKind { Radio, Checkbox, Switch, Action, Info }`, `ChoiceRowSemantics`, pure `choiceRowSemantics(kind, enabled, hasOnClick)` and `choiceRowOnClick(kind, enabled, onClick)`, and `AniChoiceRow` in `ui/components/SettingsComponents.kt`. Existing components and callers are untouched; no broad semantic migration was performed.
- **Radio rows** (used by Settings conflict policy): `Modifier.selectable(selected, role = Role.RadioButton)` + `selected` semantics, single click target for the whole row, `RadioButton(selected, onClick = null)`, minimum height `AniLayout.touchTargetMin` (48dp).
- **Checkbox/Switch rows:** `toggleable` with `Role.Checkbox`/`Role.Switch`, non-clickable indicator, no misleading `selected`.
- **Action rows:** `clickable(role = Role.Button)` without `selected`, trailing chevron.
- **Info rows:** no role, no click handler, never interactive.
- **Disabled rows:** keep their role/state semantics but expose `disabled()`, drop the click handler and drop `choiceRowOnClick`; no `Role.Tab` is used for ordinary settings actions.
- Pure semantics/mapping tests live in `SettingsComponentsTest`.

## 9. Visual changes — Settings

- `AniScreenScaffold` + one `LazyColumn` using `PaddingValues(top = 4.dp, bottom = LocalAniInsets.current.contentBottom)` (no extra `navigationBarsPadding()` on the list).
- Compact `AniScreenHeader` ("Settings", subtitle "Accounts, appearance, catalog sync and on-device data.", back).
- `Phase3NoticeCard` for status/failure results that belong to the screen (not hidden behind open dialogs).
- Grouped solid `AniSettingsCard` sections with `AniSettingsSectionLabel`:
  - **Appearance:** `AniSettingsLinkRow` to Appearance (real current theme + accent summary), theme `AniPill` selection, accent `AniAccentSwatch` (shared, replaces old swatch), preferred title language selection.
  - **Accounts:** explanatory copy + provider rows with real connected status and Connect/Disconnect `AniActionPill`.
  - **Catalog & sync:** default provider `AniPill`, auto-sync, high-quality artwork, Show Anime Trailers `AniSettingsToggleRow`.
  - **When devices disagree:** conflict policy radios rendered with `AniChoiceRow(kind = Radio)`.
  - **Data on this device:** search history row + Clear action.
  - Footer: real version name/code and no-bundled-secrets line.
- No decorative controls; no glass `AniCard`; surfaces are solid `aniContentSurface` with `AniType` and spacing tokens.
- Compatibility aliases (`SectionLabel`, `SettingsCard`, `SettingLinkRow`, `ToggleRow`) remain internal in `SettingsScreen.kt` because `NotificationSettingsScreen.kt` and `ProfileCustomizeScreen.kt` import them; those screens were not modified.

## 10. Visual changes — Appearance

- Compact `AniScreenHeader` ("Look & feel", subtitle "Theme, surfaces, motion, layout and Discover sections. Changes stay on this device.") and `Phase3NoticeCard` for result messages.
- Grouped solid `AniSettingsCard` sections with `AniSettingsSectionLabel`: **Theme & colour** (Mode pills, accent `AniAccentSwatch` for every supported palette, custom shade `AniAccentSwatch` row shown only for `CUSTOM`, explanatory reset copy + Reset theme & colours action); **Surface style** (three `StyleCard` rows with compact real previews drawn from app preview/surface/accent tokens and radio semantics, background pills, detail atmosphere toggle, ambient tint slider, chrome pills, floating opacity slider, edge highlight/depth shadow toggles, corner radius slider, reset action); **Motion** (animation intensity pills + reduce-motion toggle); **Layout & typography** (density, poster size/shape/display, grid columns, font weight pills, text size slider, reset action); **Navigation bar** (style pills + tab labels toggle); **Discover sections** (explanation, section rows with boundary-disabled Move-up `AniIconButton`, visibility switches, first-row "Always shown", featured/For You note); **Reset & restore** (Restore previous look as normal action, Reset everything destructive action, explanatory copy).
- Private `AccentDot` removed; all swatches use `AniAccentSwatch`. No `AniGlassSurface`/legacy `AniCard`; sliders/switches use theme colours and tokens.
- All destructive reset actions open the shared `DestructiveConfirmDialog`; Restore previous look continues to run without confirmation.

## 11. Shared components used and added

- **Reused:** `AniScreenScaffold`, `AniScreenHeader`, `AniSettingsSectionLabel`, `AniSettingsCard`, `AniSettingsLinkRow`, `AniSettingsToggleRow`, `AniActionPill` (imperative actions only), `AniPill` (selection/filter only), `AniAccentSwatch` + `accentSwatchContentDescription`, `Phase3NoticeCard` (solid `AniContentCard`), `AniIconButton`, `AniDivider`, `AniType`, `AniSpacingScale`, `AniLayout`, `AniRadius`, `AniShapes`, `LocalAniInsets`, `pressScale`, preview canvas/ink tokens.
- **Added in `SettingsComponents.kt`:** `AniChoiceRow` + pure `ChoiceRowKind`/`ChoiceRowSemantics`/`choiceRowSemantics`/`choiceRowOnClick`.
- **Extracted to `SettingsDialogs.kt`:** `DestructiveConfirmDialog`, `SettingsDialogError`, `KitsuSignInDialog`, `AniListCallbackDialog`, `AniListSignInDialog` (auth dialog fields clear before submit/dismiss; AniList WebView config unchanged, including JavaScript enabled).
- **Pure helpers:** `SettingsPresentation.kt` (destructive action model + copy, account/summary/version helpers), `AppearancePresentation.kt` (reset targets + copy, accent/custom options, move-up rules, slider/radius labels, pure reset transforms).

## 12. Files changed and added

Modified (tracked):
- `app/src/main/java/app/anibasic/android/ui/components/SettingsComponents.kt`
- `app/src/main/java/app/anibasic/android/ui/screens/settings/SettingsScreen.kt`
- `app/src/main/java/app/anibasic/android/ui/screens/settings/SettingsViewModel.kt`
- `app/src/main/java/app/anibasic/android/ui/screens/settings/AppearanceScreen.kt`
- `app/src/main/java/app/anibasic/android/ui/screens/settings/AppearanceViewModel.kt`

Added (main):
- `app/src/main/java/app/anibasic/android/ui/screens/settings/SettingsPresentation.kt`
- `app/src/main/java/app/anibasic/android/ui/screens/settings/AppearancePresentation.kt`
- `app/src/main/java/app/anibasic/android/ui/screens/settings/SettingsDialogs.kt`

Added (tests):
- `app/src/test/java/app/anibasic/android/ui/components/SettingsComponentsTest.kt`
- `app/src/test/java/app/anibasic/android/ui/screens/settings/SettingsTestFakes.kt`
- `app/src/test/java/app/anibasic/android/ui/screens/settings/SettingsPresentationTest.kt`
- `app/src/test/java/app/anibasic/android/ui/screens/settings/AppearancePresentationTest.kt`
- `app/src/test/java/app/anibasic/android/ui/screens/settings/SettingsViewModelTest.kt`
- `app/src/test/java/app/anibasic/android/ui/screens/settings/AppearanceViewModelTest.kt`

Added/updated docs:
- `PHASE_3K_VALIDATION.md` (new)
- `PROGRESS.md`
- `docs/GILDED_NIGHT_DESIGN_SYSTEM.md`

No other screen, navigation, repository, domain, Room, DataStore, DI, Gradle/dependency, theme palette or version file was modified.

## 13. Persistence and behavior preserved

- DataStore keys unchanged: `ui.appearance_settings_v1`, `ui.previous_appearance_v1`, `ui.search_history`, `ui.preferred_title_language`; legacy `UserPreferences.themeMode` sync via `syncLegacyThemeMode` unchanged.
- All Appearance setters call the same `PreferencesRepositoryImpl.updateAppearance` transforms; `setStylePreset` still uses `withStylePreset`; `setCustomAccentArgb` still selects `CUSTOM` and stores the ARGB; resets use the same per-group transforms; Reset everything still calls `resetAppearanceToDefaults()`; restore still calls `restorePreviousAppearance()`.
- Settings appearance setters still write the same shared keys and mappings (`setExtendedThemeMode`, `setAccentPreset`, `setPreferredTitleLanguage`, legacy `setThemeMode`/`setAccentPalette`); non-appearance preference setters unchanged.
- Existing operations preserved: provider connect/auth/dialogs, disconnect, search history clear, conflict policy, trailers toggle, etc. No repository or DataStore format changes.

## 14. Tests added

46 new JVM tests across 5 suites (prefer pure JVM; Compose interaction tests remain unconfigured):
- `SettingsPresentationTest` (6): account status, appearance summary, version footer, disconnect/clear-history copy distinctness and provider naming.
- `AppearancePresentationTest` (11): accent/custom option mapping (8 distinct custom shades), Move-up boundaries/missing/order, hidden-section state preservation, slider/corner labels, each reset transform scope isolation, reset-everything, reset/restore copy for every target.
- `SettingsComponentsTest` (7): ChoiceRow role mapping, selected/toggle flags, action-row semantics, info-row non-interactivity, disabled-row callback/role behavior, single callback passthrough.
- `SettingsViewModelTest` (8): opening confirmation no-op; cancel no-op; confirm executes once and closes; failure keeps dialog + honest error + retry; busy blocks repeat confirm/request/cancel; Clear history requires confirm, cancel keeps key, confirm clears key; clear failure keeps dialog + error; shared appearance keys/legacy theme/title language persistence; non-appearance preferences persistence.
- `AppearanceViewModelTest` (14): theme/accent persistence + reload; custom accent CUSTOM + ARGB persistence; style preset mapping persistence; first Move-up no-op with no store write; later reorder/toggle persistence; reset request/cancel no change; confirm for theme/surface/layout/everything with scope isolation and previous-look snapshot; busy repeat guard; failure keeps dialog + error; restore previous without confirmation; shared repository state with SettingsViewModel (ownership preservation).
- Test-only fakes in `SettingsTestFakes.kt` (in-memory DAO, key-value store with failure/gate hooks, fake AuthRepository, fake SyncRepository); no new dependencies.

## 15. Validation results

Fresh runs after the final functional edit (JDK 17 + Android SDK at approved temp paths):
- `:app:testDebugUnitTest --rerun-tasks` **BUILD SUCCESSFUL** — **51 suites / 461 tests / 0 failures / 0 errors / 0 skipped** (baseline 46/415; +5 suites, +46 tests).
- `:app:lintDebug --rerun-tasks` **BUILD SUCCESSFUL** — **0 errors, 37 warnings, 1 hint** (baseline unchanged). Only finding in Phase 3K files is the pre-existing `SetJavaScriptEnabled` warning in `SettingsDialogs.kt:407` (moved with the AniList WebView dialog from `SettingsScreen.kt`; retained, not a new finding). No new lint findings in the new or rewritten files.
- `:app:assembleDebug -x exportVersionedDebugApk --rerun-tasks` **BUILD SUCCESSFUL** — debug APK `app/build/outputs/apk/debug/app-debug.apk` 23,908,292 bytes, SHA-256 `3DFB9085F6142E456491A4CFFE751DD9157615BF427B51E814A700088DA8798A`. Plain `assembleDebug` without the exclusion and `exportVersionedDebugApk` were never run.
- `git diff --check` exit 0 (one trailing blank line at EOF in `SettingsComponents.kt` was removed and rechecked; whitespace-only cleanup after the build).

## 16. Runtime QA limits

- Device/emulator, Adb, TalkBack, large-font, landscape, touch-target and screenshot/preview rendering checks were not performed (`adb-unavailable`).
- Compose UI interaction tests remain unavailable (no Compose test rule/dependency configured); feature behavior is covered by pure JVM presentation/component/ViewModel tests with fakes.

## 17. Remaining issues / follow-ups

- **M-04 ownership decision:** duplication between Settings inline appearance controls and the Appearance screen remains; a canonical future owner should be decided by the owner before changing routes or removing controls.
- **Loading/skeleton states:** no `isLoading` state was invented. `PreferencesRepositoryImpl.observeAppearance()`/`preferences` are StateFlows that emit defaults immediately; screens render the real current state and show busy/error only for destructive operations. Skeletons were therefore not added to Settings/Appearance.
- **Pre-existing repository ordering on write failure:** `PreferencesRepositoryImpl.updateAppearance` updates its in-memory StateFlow before `keyValueStore.put`; if DataStore write throws, the ViewModel shows the failure error and keeps the dialog open, but the in-memory look may already reflect the attempted change. Repository behavior was out of scope and not modified.
- **AniList WebView:** `SetJavaScriptEnabled` lint warning retained with the moved dialog.
- **Legacy aliases:** `SectionLabel`/`SettingsCard`/`ToggleRow` remain for NotificationSettings/ProfileCustomize; those screens were not redesigned.
- Other screens (Notifications, NotificationSettings, ProfileCustomize, Recommendations, Activity, Browse, TrailerPlayer, CreditInfoSheet) were intentionally untouched; Recommendations picker H-01 remains for a later phase.

## 18. Git and release integrity

- Branch `anibasic-gilded-night-ui`, HEAD `f82a45ede83a564540f38f214f16ca94c4b71134`; previous commits untouched.
- Version remains `2.7.5` / `versionCode 24`.
- Release artifact `releases/v2.7.5/AniBasic-2.7.5-debug.apk` SHA-256 remains `1E4A82725C64E16C508962DAD5A6C97C3BCF4BC680F392EB49FC6D5B7795CEFA`; no release APK was overwritten or exported.
- Debug build output only at `app/build/outputs/apk/debug/app-debug.apk`.
- Pre-existing untracked plan docs and release directories left untouched; all Phase 3K changes remain uncommitted. No commit, no push, no version bump.

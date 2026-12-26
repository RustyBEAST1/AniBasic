# Phase 3L - Notification Settings & Profile Customize Gilded Night Redesign Validation

**Date:** 2026-12-26
**Branch:** `anibasic-gilded-night-ui`
**Baseline HEAD:** `05908671fe1681934e464cd2511f7254ce521cbf` (Phase 3K checkpoint)
**Scope:** NotificationSettings (`notifications`) and ProfileCustomize (`profile/edit`) only - Gilded Night redesign, H-03 raw `dedupeKey` fix, lazy title filter / candidate lists (M-06 scoped), ProfileCustomize save protection and draft safety. No commit, no push, no version bump, no APK export. Stopped before Phase 3M.

---

## 1. Verified baseline and branch

- Branch `anibasic-gilded-night-ui` at `05908671fe1681934e464cd2511f7254ce521cbf` (Phase 3K checkpoint); earlier checkpoints `92ded24` (3G), `81df6e8` (3H), `326e4ab` (3I), `f82a45e` (3J) and `0590867` (3K) preserved.
- Version `2.7.5` / `versionCode 24` in `app/build.gradle.kts`; unchanged.
- Tracked working tree clean at start; only pre-existing untracked files/directories remained (plan docs, `.impeccable/`, `.opencode/`, `artifacts/`, `uploads/`, `releases/v2.1.0`-`v2.7.5`).
- `git diff --check` exit 0.
- Test baseline: 51 suites / 461 tests / 0 failures / 0 errors / 0 skipped. Lint baseline: 0 errors / 37 warnings / 1 hint (pre-existing `SetJavaScriptEnabled` at `SettingsDialogs.kt:407`).
- Release artifact `releases/v2.7.5/AniBasic-2.7.5-debug.apk` SHA-256 `1E4A82725C64E16C508962DAD5A6C97C3BCF4BC680F392EB49FC6D5B7795CEFA`.
- Validation toolchain: JDK 17 and Android SDK at the approved temporary paths; Gradle wrapper invoked with `--console=plain`.

## 2. Phase 3H audit findings addressed

- **H-03 (raw `dedupeKey` in Recent alerts) - fixed.** Recent alerts now render a humanized type label (`notificationTypeLabel`) and a pure subtitle (`notificationAlertSubtitle`) derived from the stored type, timestamps and optional Watching-title lookup by `animeId`; unknown types fall back to "Notification" / "Delivered on this device". The raw dedupe key and raw stored type are never shown. Covered by `NotificationPresentationTest` (subtitle, airing-soon, non-episode, unknown-type cases).
- **M-06 (non-lazy watching-title list, scoped) - fixed.** The NotificationSettings title-filter list is no longer a non-lazy column of pills: watching titles are top-level `LazyColumn` `items` keyed `notif_title_<animeId>`, each a solid `AniContentCard` row with a checkbox `AniChoiceRow`. ProfileCustomize anime candidates are likewise top-level lazy `items` keyed `pc_anime_<animeId>` instead of an eagerly composed candidate block.
- **L-03 (no NotificationSettings error surface) - documented, not invented.** `NotificationSettingsViewModel` was intentionally left unchanged: its state still has no error field, load failure falls back to defaults, and a failed save does not block later queued updates. No fake error, retry action or success claim was added to the UI. This remains a known limitation (see section 14).
- **M-03 / Role.Tab misuse - fixed for these screens.** `AniPill` was removed from both screens. Multi-choice selections use `AniChoiceRow(ChoiceRowKind.Checkbox)`, single-choice theme uses `AniChoiceRow(ChoiceRowKind.Radio)`, and the permission action uses `AniActionPill` (`Role.Button`). No `Role.Tab` remains in either screen.
- **L-02 / legacy surfaces - fixed for these screens.** Both screens now use `AniSettingsSectionLabel`, `AniSettingsCard`, `AniSettingsToggleRow`, `AniContentCard`, `AniActionPill` and `AniDivider`; the local `ThinDivider` and legacy glass `AniCard`/`SettingsCard` usages are gone. Profile accent selection uses the shared `AccentColorPicker`/`AniAccentSwatch` instead of a duplicated swatch. The compatibility aliases in `SettingsScreen.kt` were left untouched for other callers.
- **Audit item: ProfileCustomize unsaved-draft / save behavior - verified and hardened.** The draft stays in the ViewModel `StateFlow` across recomposition and unrelated library updates; edits truncate at the existing limits; Cancel/Back does not save; `save()` now sets `isSaving` and ignores repeat calls while saving or before the draft loads.
- **Audit item: no screen tests - fixed.** 34 new JVM tests across 4 suites cover the presentation helpers and ViewModel behavior of both screens.

## 3. Routes, files and architecture inspected

- **Routes and entry points:** `AniBasicNav.kt` - `Route.Notifications = "notifications"` and `Route.ProfileEdit = "profile/edit"`; `NotificationSettingsScreen(onBack = { navController.popBackStack() })` and `ProfileCustomizeScreen(onBack = { navController.popBackStack() })`; Profile -> customizer entry (`ProfileScreen` uses `onOpenProfileCustomizer` in two places, wired in `AniBasicNav.kt`), Calendar -> Notifications and Profile -> Notifications entries. Navigation files were not modified.
- **Screens/ViewModels:** `NotificationSettingsScreen.kt`, `NotificationSettingsViewModel.kt`, `ProfileCustomizeScreen.kt`, `ProfileCustomizeViewModel.kt`.
- **New screen presentation helpers:** `NotificationPresentation.kt`, `ProfileCustomizePresentation.kt`.
- **Domain/data inspected:** `NotificationSettings`, `NotificationType`, `NotificationLog`, `ProfileCustomization`, `ProfileStats`, `ThemeMode`, `Phase3Repository`/`Phase3RepositoryImpl` (`getNotificationSettings`, `saveNotificationSettings`, `observeNotificationLog`, `getProfile`, `saveProfile`), `NotificationScheduler`/`AniBasicNotificationWorker` (unique periodic WorkManager job `anibasic_notification_check`, `ExistingPeriodicWorkPolicy.UPDATE`, network-connected constraint, cancel when master is off), `NotificationEngine`/`Phase3Logic` quiet-hours and reminder planning (not modified), `ProfileStatsCalculator`, `LibraryRepository` queries.
- **Shared UI inspected:** `AniComponents.kt` (`AniActionPill`, `AniIconButton` - `size(maxOf(size, 48.dp))` clickable target, `AniPrimaryButton`, `AniDivider`), `SettingsComponents.kt` (`AniSettingsSectionLabel`, `AniSettingsCard`, `AniSettingsToggleRow`, `AniChoiceRow`/`ChoiceRowKind`), `ContentComponents.kt` (`AniContentCard`, `AniAccentSwatch`, `AccentColorPicker`), `Phase3Common.kt` (`Phase3NoticeCard`), `AniScreenScaffold.kt`, `AniScreenHeader`, `RemoteArtwork`, `AniBasicEmblem`, `ListRowsSkeleton`, `ProfileSkeleton`, `ProfileIdentity` (`profileIdentity`), `GildedNightTokens.kt`, `Surfaces.kt`.
- **Reference/tests:** existing Phase 3I/3J/3K test patterns and fakes, `app/build.gradle.kts` test dependencies, `PHASE_3H_REMAINING_SCREENS_AUDIT.md` sections 5.6 and 5.7 and findings H-03/M-06/L-03/M-03/L-02, `PROGRESS.md`, `docs/GILDED_NIGHT_DESIGN_SYSTEM.md` through section 22.

## 4. Existing NotificationSettings behavior and preferences (preserved)

- **State:** `NotificationSettingsUiState(isLoading, settings, watchingTitles, recentLog)`. Initial load calls `phase3Repository.getNotificationSettings()` (failure falls back to defaults) and clears `isLoading`; watching titles come from `observeLibrary(LibraryQuery(status = WATCHING, sort = TITLE_ASC))`; the recent log is `observeNotificationLog()` sorted newest-first, limited to 8 entries.
- **Preferences:** `masterEnabled=true`, category flags for all six `NotificationType` entries (`NEW_EPISODE`, `UPCOMING_EPISODE`, `AIRING_SOON`, `NEW_SEASON`, `WATCHLIST_REMINDER`, `RECOMMENDATION`), `reminderMinutes=30` (clamped 5..120, stepped by 5), `frequencyHours=6` (clamped 1..24), `quietHoursEnabled=true`, `quietStartHour=22`, `quietEndHour=7` (clamped 0..23), `selectedOnly=false`, `selectedAnimeIds`.
- **Operations:** all setters go through `NotificationSettingsViewModel.update`, which ignores edits while `isLoading`, stamps `updatedAt`, updates state optimistically and sends the new `NotificationSettings` to an ordered unlimited `Channel`; the queue calls `phase3Repository.saveNotificationSettings(next)` and then `NotificationScheduler.sync(context, next)` in order. No ViewModel API, preference field, repository call or scheduler call changed.
- **Category copy:** category descriptions remain honest about which types are wired (for example NEW_SEASON and RECOMMENDATION are stored preferences that the engine does not generate yet); no new category, test-notification action or reset action was added.
- **Permission flow (preserved):** `notificationsAllowed(context)` reads `NotificationManagerCompat.areNotificationsEnabled()`; `needsRuntimePermission(context)` requires API 33+ and an ungranted `POST_NOTIFICATIONS`; permission is never requested on screen open. Denied access shows an `AniActionPill` "Allow notifications" on API 33+ (runtime permission launcher) or "Open system settings" otherwise (`ACTION_APP_NOTIFICATION_SETTINGS` with `EXTRA_APP_PACKAGE` and `FLAG_ACTIVITY_NEW_TASK`); the launcher result sets granted to `granted || notificationsAllowed(context)`; `LifecycleResumeEffect` re-checks access when returning to the screen. Allowed access shows status only, with no action button.
- **Lint-related guard:** the permission button now nests `permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)` inside an explicit `Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU` check. `needsRuntimePermission` already implied API 33+, so runtime behavior is unchanged; this removes the new `InlinedApi` lint warning.

## 5. Existing ProfileCustomize fields and behavior (preserved)

- **Fields and limits:** `displayName` (max 40), `bio` (max 200), optional `avatarUrl` / `bannerUrl` (https-only when non-blank), `favouriteCharacter` and `favouriteStudio` (max 60), `favouriteAnimeIds` (max 6 chosen from up to 24 candidates: favourites first, non-dropped others, distinct, library ordered by update), `favouriteGenres` (max 5 chosen from up to 12 genre options counted from non-dropped library items, sorted by count then name), `accentColor`, `themeMode` (all `ThemeMode` entries), `isPublic` (local-only), `showStats`, `showCollections`.
- **Load and live data:** `getProfile()` with fallback to `ProfileCustomization()`; library and recent activity flows feed real stored stats through `ProfileStatsCalculator`; the preview uses the draft profile and the shared `profileIdentity` helper with https-only avatar/banner URLs.
- **Draft and save:** edits stay in memory in the ViewModel `StateFlow` (not persisted per keystroke, not lost on recomposition or library updates); `onBack` only pops the back stack and does not save or clear the stored profile; `save()` runs only when Save is pressed. `save()` now: ignores calls while loading or `isSaving`; validates via `validateProfileDraft` (avatar error before banner error); cleans via `cleanProfileForSave` (trim, limits, blank URLs to null, `updatedAt`); clears any stale message and sets `isSaving = true` synchronously before launching; calls `runSuspendCatching { phase3Repository.saveProfile(clean) }`; clears `isSaving` and sets the success message ("Profile saved. It stays on this device - nothing is uploaded.") or honest failure message ("Couldn't save the profile. Try again.").
- **Stale messages:** any successful edit or limit-blocked toggle clears the previous notices/errors; `dismissMessage()` is wired to `Phase3NoticeCard.onDismiss`; `toggleFavouriteAnime` / `toggleFavouriteGenre` still block additions at the limit and show the shared limit copy.
- **Avatar/image selection:** the existing screen has no image picker (avatar and banner are https URL text fields). No picker, dependency or fake avatar generation was added.

## 6. Navigation and compatibility preserved

- Routes `notifications` and `profile/edit`, their no-argument signatures and `onBack` callbacks are unchanged; `AniBasicNav.kt` was not edited.
- All entry points (Profile -> customizer, Profile/Calendar -> notifications) are unchanged.
- Compatibility aliases `SectionLabel`, `SettingsCard`, `ToggleRow` remain in `SettingsScreen.kt`; `SettingsScreen.kt` and all shared component sources were not modified.
- `NotificationSettingsScreen(onBack, viewModel = hiltViewModel())` and `ProfileCustomizeScreen(onBack, viewModel = hiltViewModel())` signatures are unchanged.

## 7. Visual changes per screen

### NotificationSettings

- `AniScreenScaffold` + one `LazyColumn` with `contentPadding = PaddingValues(top = 4.dp, bottom = LocalAniInsets.current.contentBottom)`.
- Compact `AniScreenHeader` ("Smart alerts", concise subtitle) with back.
- Real loading state preserved: `ListRowsSkeleton(rows = 5, rowHeight = 62.dp)` while `state.isLoading`; no fake state added.
- **System access card** (`NotificationAccessCard`): solid `AniContentCard` with status dot + "System access"/status label (gold when allowed, error colour when blocked), title, detail, and a single primary `AniActionPill` only when an action exists.
- **Master switch** section: `AniSettingsSectionLabel` + `AniSettingsCard` + `AniSettingsToggleRow`.
- **Categories** section: every `NotificationType` entry as an `AniSettingsToggleRow` with honest copy and `AniDivider` between rows.
- **Timing** section: two `StepperRow` controls (reminder lead time in 5-minute steps, check frequency in 1-hour steps) showing the real value in primary colour, supporting copy, and `AniIconButton` decrement/increment controls disabled at bounds (`enabled = canDecrease/canIncrease`; 38dp painted circles with the shared 48dp clickable target) and descriptive labels "Decrease/Increase <title>".
- **Quiet hours** section: toggle with real quiet-hours description; when enabled, start/end hour steppers with `AniDivider`, wrapping hours with existing modulo logic.
- **Title filter** section: "Only selected anime" toggle in a solid card; when enabled, real selected/total summary text, then either a solid hint card for an empty watching list or lazy `items(state.watchingTitles, key = "notif_title_<animeId>")` rows (solid `AniContentCard` + checkbox `AniChoiceRow`, title + episode progress description). Selected state is conveyed by the checkbox indicator, not colour alone.
- **Recent alerts** section: solid `AniSettingsCard` with empty copy or up to 8 rows separated by `AniDivider`: humanized type label, humanized subtitle (max 2 lines, ellipsis), local-time stamp formatted with the device time zone (max 1 line). No raw `dedupeKey`.
- Footnote text at the bottom. Stable lazy keys for every item (`notif_*`, `notif_title_<id>`); no `AniCard`, `AniPill`, `ThinDivider` or nested scroll.

### ProfileCustomize

- `AniScreenScaffold` + one `LazyColumn` with `contentPadding = PaddingValues(top = 4.dp, bottom = LocalAniInsets.current.contentBottom)`.
- Compact `AniScreenHeader` ("Edit profile", concise subtitle) with back.
- Real loading state preserved: `ProfileSkeleton` while `state.isLoading`; `Phase3NoticeCard` (label "Profile", dismissible) for `state.message`.
- **Live preview** (`ProfilePreviewCard`): solid raised `AniContentCard` (no glass) with a 120dp banner area (accent gradient, plus real https banner artwork when valid), a 64dp solid avatar frame (https avatar artwork or `AniBasicEmblem`), display name / character-studio line / favourite genres line from the shared `profileIdentity`, and trimmed preview bio - all live from the draft.
- **Identity** card: `OutlinedTextField` for display name; multiline bio (2-4 lines) with `profileBioCountLabel` counter; optional avatar and banner URL fields with inline `profileAvatarValidationError` / `profileBannerValidationError` messages (error colour + `isError`) and https help copy.
- **Favourite anime**: section card with real selected summary and empty hint; candidates rendered as top-level lazy `AniContentCard` rows keyed `pc_anime_<animeId>` with a 36x50 real poster and a checkbox `AniChoiceRow`.
- **Favourite genres** card: real summary and a checkbox `AniChoiceRow` per genre option with real library counts, `AniDivider` between rows.
- **Favourite character and studio** card: two single-line text fields.
- **Accent and theme preference** card: shared `AccentColorPicker` (via `AniAccentSwatch`, radio semantics), theme preference as radio `AniChoiceRow` rows for every `ThemeMode`, and honest copy that the preference is stored on the local profile and is not applied app-wide yet.
- **Stats** card: real stored stats (`ProfileStatsPreview`: completed, watching, planned, episodes logged, estimated watch time, favourite genres, busiest year + the 24-minute-per-episode note) and toggles for show-stats/show-collections.
- **Visibility** card: public-profile toggle with local-only copy (nothing is uploaded).
- **Save** block: full-width `AniPrimaryButton` with label from `profileSaveButtonLabel(isSaving)` and `enabled = !state.isSaving`, plus the save footnote.
- No `AniPill`/`Role.Tab`, no legacy `AniCard` and no avatar picker; stable keys for all lazy items (`pc_*`, `pc_anime_<id>`).

## 8. Permission, scheduling, validation and save behavior preserved

- **Permission:** no request on open; launcher only from the explicit user action on API 33+ when denied; system-settings intent on lower API levels or when runtime permission is already granted but notifications are disabled; resume re-check preserved; the added SDK guard does not change reachable behavior.
- **Scheduling/WorkManager:** every persisted settings update is still handed to `NotificationScheduler.sync` after `saveNotificationSettings` in the same ordered queue: master off cancels unique work `anibasic_notification_check`; master on enqueues/updates the unique periodic work with the stored frequency and connected-network constraint. `NotificationEngine`/`Phase3Logic` quiet-hours and reminder logic, exact/inexact timing and cancellation behavior were not modified. The UI never claims a reminder is scheduled or delivered.
- **Validation:** limits `MAX_FAVOURITE_ANIME=6`, `MAX_FAVOURITE_GENRES=5`, `MAX_NAME=40`, `MAX_BIO=200`, `MAX_SHORT=60` and https-only avatar/banner checks are unchanged; validation now lives in `ProfileCustomizePresentation.kt` with the same messages and error order.
- **Save/repeated saves/failure:** `isSaving` prevents repeated submissions and disables the Save button; failure keeps the edited draft in memory and shows the honest failure notice; success message and cleaning (trim, limits, blank URLs to null) are unchanged. Cancel/Back never calls `saveProfile` and never clears stored data.

## 9. Shared components reused

- **Reused:** `AniScreenScaffold`, `AniScreenHeader`, `AniSettingsSectionLabel`, `AniSettingsCard`, `AniSettingsToggleRow`, `AniChoiceRow` + `ChoiceRowKind` (Checkbox / Radio), `AniActionPill`, `AniContentCard`, `AniDivider`, `AniIconButton`, `AniPrimaryButton`, `AccentColorPicker` (and therefore `AniAccentSwatch`), `Phase3NoticeCard`, `ListRowsSkeleton`, `ProfileSkeleton`, `RemoteArtwork`, `AniBasicEmblem`, `OutlinedTextField` with `phase3FieldColors()`, `profileIdentity`, `ProfileStatsCalculator`, and tokens `AniType`, `AniSpacingScale`, `AniRadius`, `LocalAniInsets`.
- **Changed:** none. No shared component source file was modified in Phase 3L. Compatibility aliases in `SettingsScreen.kt` were left untouched.
- **Added (screen-specific):** `NotificationPresentation.kt`, `ProfileCustomizePresentation.kt`.

## 10. Files modified and added

Modified (tracked):
- `app/src/main/java/app/anibasic/android/ui/screens/notifications/NotificationSettingsScreen.kt`
- `app/src/main/java/app/anibasic/android/ui/screens/profile/ProfileCustomizeScreen.kt`
- `app/src/main/java/app/anibasic/android/ui/screens/profile/ProfileCustomizeViewModel.kt`

Added (main):
- `app/src/main/java/app/anibasic/android/ui/screens/notifications/NotificationPresentation.kt`
- `app/src/main/java/app/anibasic/android/ui/screens/profile/ProfileCustomizePresentation.kt`

Added (tests):
- `app/src/test/java/app/anibasic/android/ui/screens/phase3/Phase3ScreenTestFakes.kt`
- `app/src/test/java/app/anibasic/android/ui/screens/notifications/NotificationPresentationTest.kt`
- `app/src/test/java/app/anibasic/android/ui/screens/notifications/NotificationSettingsViewModelTest.kt`
- `app/src/test/java/app/anibasic/android/ui/screens/profile/ProfileCustomizePresentationTest.kt`
- `app/src/test/java/app/anibasic/android/ui/screens/profile/ProfileCustomizeViewModelTest.kt`

Added/updated docs:
- `PHASE_3L_VALIDATION.md` (new)
- `PROGRESS.md`
- `docs/GILDED_NIGHT_DESIGN_SYSTEM.md`

No other screen, navigation, repository, domain, Room, DataStore, DI, Gradle/dependency, theme or version file was modified.

## 11. Tests added and actual results

34 new JVM tests across 4 suites (no new test dependencies; Compose interaction tests remain unconfigured):
- `NotificationPresentationTest` (13): default settings match documented defaults; category flag mapping is independent of the master switch; allowed access has no action while blocked access requests runtime permission on API 33+ or opens system settings otherwise; stepper bounds disable each end; timing labels and hour formatting; watching selection counts only present ids and describes episode progress; distinct honest category copy; known type labels humanized while raw keys are hidden; stamp formats in the supplied zone (device time zone by default; tests pass UTC) and hides missing timestamps; episode subtitles use the watching title and scheduled stamp when available; airing-soon/non-episode subtitles never leak the dedupe key; unknown stored types fall back safely.
- `NotificationSettingsViewModelTest` (5): loads persisted settings, watching titles and the 8 newest alerts; load failure falls back to defaults and stops loading without inventing an error state; updates before initial load completes are ignored; rapid updates persist and clamp in the order they were made; a failed save does not block later queued updates from persisting.
- `ProfileCustomizePresentationTest` (9): optional image URLs accept blank/https and reject other schemes; draft validation reports the avatar error before the banner error; cleaning trims, enforces limits, turns blank URLs into null and stamps `updatedAt`; character counters and limit summaries use shared limits; candidate/genre/theme copy; preview helpers trim bio and only pass https banner URLs; preview identity uses https-only avatar and the shared display-name fallback; multi-select rows are checkboxes and theme rows are radios; row click handling is single-target and disabled/info rows ignore taps.
- `ProfileCustomizeViewModelTest` (7): loads the persisted draft, favourites, candidates, genre counts and real stats; load failure falls back to an editable empty draft; field edits truncate and stay an unsaved draft across stream updates; favourite limits block additions but allow removal and clear the stale limit message; save rejects invalid image URLs without calling the repository; saving cleans the draft, blocks repeat saves and preserves edits made while in flight; save failure reports an honest message and a later retry can clear it.
- Shared test fakes in `Phase3ScreenTestFakes.kt`: `FakePhase3ScreenRepository` (profile/settings/log, load and save gates, failure flags, recorded saved values) and `FakeLibraryScreenRepository` (library and activity flows).

Fresh full-suite result after the final code edit:
- `:app:testDebugUnitTest --rerun-tasks` **BUILD SUCCESSFUL in 1m 29s** - **55 suites / 495 tests / 0 failures / 0 errors / 0 skipped** (baseline 51/461; +4 suites, +34 tests). JVM tests verify presentation/ViewModel behavior with fakes; they do not prove runtime TalkBack or touch behavior.

## 12. Lint and debug build results

Fresh runs after the final code edit (JDK 17 + Android SDK at approved temp paths):
- `:app:lintDebug --rerun-tasks` **BUILD SUCCESSFUL in 2m 18s** - **0 errors, 37 warnings, 1 hint** (39 issues; baseline unchanged). Breakdown: `AutoboxingStateCreation` 1 hint, `AndroidGradlePluginVersion` 1, `GradleDependency` 18, `NewerVersionAvailable` 16, `SetJavaScriptEnabled` 1, `UseKtx` 1. The only source warning outside dependency/tooling notices is the pre-existing `SetJavaScriptEnabled` at `SettingsDialogs.kt:407`; **no lint findings in any Phase 3L file**. An earlier pre-final lint run reported one new `InlinedApi` warning on the `POST_NOTIFICATIONS` reference in `NotificationSettingsScreen.kt`; the explicit API-33 guard fixed it and the lint run was repeated fresh to confirm the baseline.
- `:app:assembleDebug -x exportVersionedDebugApk --rerun-tasks` **BUILD SUCCESSFUL in 1m 24s** - 41 tasks executed; debug APK `app/build/outputs/apk/debug/app-debug.apk` **23,924,676 bytes**, SHA-256 `FEB7E3AAB85BE6B4585CF02955EACE2CBD97BBCD8D7B72D5F9AD0E6C3E062D23`. No versioned APK was exported.
- `git diff --check` **exit 0** (only Git LF/CRLF notices for the two rewritten Kotlin screens).

## 13. Runtime QA limitations

- No device/emulator/Adb was available (`adb-unavailable`): runtime permission prompt and system-settings intent, resume re-check, WorkManager scheduling/cancellation and notification delivery, TalkBack labels/focus order, large-font scaling, landscape, IME overlap and screenshot/preview rendering were not exercised.
- Compose UI interaction tests are still not configured (no test rule/dependency added); the JVM tests do not establish runtime accessibility or touch behavior. Visual layout claims are code-derived.

## 14. Remaining known issues

- **L-03 NotificationSettings error feedback:** the ViewModel exposes no load/save error state and failures are swallowed to defaults/queued continuation; the screen intentionally shows no invented error or retry. Changing this requires a future ViewModel/repository contract decision.
- **Delivery honesty:** the screen reflects stored preferences and access state only; it does not confirm that a reminder was scheduled or delivered. WorkManager periodic checks remain subject to OS scheduling and the network constraint; engine behavior was not modified.
- **Category coverage:** NEW_SEASON and RECOMMENDATION remain stored preferences that the notification engine does not yet generate (honest copy retained).
- **Profile accent/theme and public flag:** the accent/theme preference is saved on the local profile only and is explicitly labelled as not applied app-wide yet; the public flag remains local-only with unchanged copy.
- **No image picker:** avatar/banner remain optional https URL fields; no picker was added.
- **Stepper sizing:** stepper circles remain 38dp painted controls; the shared `AniIconButton` provides a 48dp clickable target and disabled semantics at bounds.
- **Out of scope:** other screens (Recommendations picker H-01, Activity, Browse, TrailerPlayer, CreditInfoSheet, legacy cleanup) were not touched; pre-existing lint warnings (`SetJavaScriptEnabled`, dependency version notices, TrailerPlayer `UseKtx`/`AutoboxingStateCreation`) remain.

## 15. Git/version/release integrity

- Branch `anibasic-gilded-night-ui`, HEAD `05908671fe1681934e464cd2511f7254ce521cbf`; previous commits untouched; all Phase 3L changes remain uncommitted for review.
- Version remains `2.7.5` / `versionCode 24`.
- Release artifact `releases/v2.7.5/AniBasic-2.7.5-debug.apk` SHA-256 remains `1E4A82725C64E16C508962DAD5A6C97C3BCF4BC680F392EB49FC6D5B7795CEFA`; no release APK was overwritten or exported.
- Debug build output exists only at `app/build/outputs/apk/debug/app-debug.apk`.
- Pre-existing untracked plan docs, `.impeccable/`, `.opencode/`, `artifacts/`, `uploads/` and `releases/v2.1.0`-`v2.7.5/` were left untouched.
- No commit, no push, no version bump, no Phase 3M work.

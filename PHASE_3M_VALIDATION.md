# Phase 3M - Recommendations Gilded Night Redesign Validation

**Date:** 2026-12-26
**Branch:** `anibasic-gilded-night-ui`
**Baseline HEAD:** `a8e1e4a7b3d21541ab30e47b2b6f201a59221ae7` (Phase 3L checkpoint)
**Scope:** Recommendations (`recommendations`) only - Gilded Night redesign, truthful refresh busy state (M-01), wrapping action rows (M-02), imperative action semantics (M-03 remaining), rating de-duplication (L-01), lazy picker rows (M-06 scoped) and inline picker errors (H-01 remaining). No commit, no push, no version bump, no APK export. Stopped before Phase 3N.

---

## 1. Verified baseline and branch

- Branch `anibasic-gilded-night-ui`, HEAD `a8e1e4a7b3d21541ab30e47b2b6f201a59221ae7` (Phase 3L checkpoint); earlier checkpoints preserved: Phase 3G `92ded24`, Phase 3H `81df6e8`, Phase 3I `326e4ab`, Phase 3J `f82a45e`, Phase 3K `0590867`, Phase 3L `a8e1e4a`.
- Version `2.7.5` / `versionCode 24` in `app/build.gradle.kts`; unchanged.
- Tracked working tree clean at the start of Phase 3M; only pre-existing untracked files/directories remained (plan documents, `.impeccable/`, `.opencode/`, `artifacts/`, `uploads/`, `releases/v2.1.0`-`v2.7.5/`).
- `git diff --check` clean at baseline and after Phase 3M (only Git LF/CRLF notices for the two rewritten tracked Kotlin files).
- Test baseline after Phase 3L: 55 suites / 495 tests / 0 failures / 0 errors / 0 skipped. Lint baseline: 0 errors / 37 warnings / 1 hint. Phase 3M adds 2 suites and 24 tests; it does not change the lint baseline.
- Release artifact `releases/v2.7.5/AniBasic-2.7.5-debug.apk` SHA-256 `1E4A82725C64E16C508962DAD5A6C97C3BCF4BC680F392EB49FC6D5B7795CEFA` (23,662,532 bytes), verified unchanged.
- Validation toolchain: JDK 17 and Android SDK at the approved temporary paths; Gradle wrapper run with `--console=plain`.

## 2. Phase 3H audit findings reviewed

Source: `PHASE_3H_REMAINING_SCREENS_AUDIT.md` section 5.5 and findings register; cross-checked against the actual Phase 3L source before editing.

- **H-01 (remaining Recommendations picker instance) - fixed for Recommendations.** Failed collection adds wrote the error to screen-level `state.message`, which rendered in the notice card behind the still-open `AlertDialog`, and the picker had no error slot or retry action. The picker now owns `pickerError`, shows it above the bounded collection list inside the dialog, keeps the candidate and chosen collection for `Try again`, and never duplicates the failure behind the dialog.
- **M-01 (refresh has no visible busy state) - fixed.** The header refresh control stayed an enabled icon while refreshing, and `isLoading` drove a full-screen skeleton replacement. The control now shows a real disabled spinner while `isRefreshing` is true, duplicate refresh calls are ignored while the job is active, manual refresh keeps existing sections visible, and flags reset on success, handled failure and cancellation.
- **M-02 (pill/action rows do not wrap) - fixed.** Both card action groups used fixed `Row` layouts. Both now use `FlowRow` with horizontal and vertical spacing; the skeleton mirrors the wrapping layout.
- **M-03 (remaining `AniPill` action misuse) - fixed.** After Phase 3I, Add to Planned and Add to collection already used `AniActionPill`; the remaining misuse was Like/Dislike/Hide rendered as `AniPill` with `Role.Tab` and a selected state. All three are now `AniActionPill` buttons with imperative labels that reflect the active reaction. No `AniPill`, `Role.Tab` or `selectable` call remains in any Recommendations source file.
- **L-01 (rating repeated in the metadata line) - fixed for Recommendations.** The rating is rendered once by `RatingBadge`; `recommendationMetaLine` returns only the existing `Anime.metaLine()` (format, year, episodes) and is tested not to repeat the score.
- **M-06 (non-lazy Recommendations picker collections) - fixed for Recommendations.** The picker's eager `forEach` collection column is now a bounded `LazyColumn` with stable `rec_picker_collection_<id>` keys and a 42%-of-window maximum height (coerced at least 160dp).
- **Legacy surface/accessibility cleanup (scoped) - done.** Legacy glass `AniCard` messages/hint, `EmptyStateView`, `ListRowsSkeleton`, nested `aniSurface` reason box and `surfaceContainerHigh` picker dialog were replaced with solid Gilded Night surfaces and screen-specific presentation. The old picker rows lacked explicit button role/click labels and minimum row height.
- **Not changed:** recommendation engine, ranking/scoring, cache key/schema, provider integrations, repository contracts and navigation. These remain the source of truth.

## 3. Recommendations source files and data flow inspected

- **Route and entry:** `AniBasicNav.kt` - `Route.Recommendations = "recommendations"`; entered from Discover via `onOpenRecommendations`; `RecommendationsScreen(onBack = { navController.popBackStack() }, onOpenAnime = { navController.navigate(...) })`; dock hidden. Navigation was not modified.
- **Screen and state:** `RecommendationsScreen.kt`, `RecommendationsViewModel.kt`, `RecommendationsUiState`, `RecommendationCard`, `RecommendationSectionUi`. No other Recommendations UI files or tests existed before Phase 3M.
- **Dependencies and data flow:**
  - `Phase3Repository`: `observeFeedback()`, `observeCollections()`, `getRecommendationCache(cacheKey)`, `saveRecommendationCache(...)`, `setFeedback(...)`, `addAnimeToCollection(...)`.
  - `AnimeRepository`: parallel `trending(provider, 1, 20)`, `popular(provider, 1, 20)`, `seasonal(provider, year, season, 1, 20)` and `getAnimeByIds(...)` to hydrate cached picks.
  - `LibraryRepository` via `observeLibrary(LibraryQuery())` and `AddToLibraryUseCase(anime, TrackingStatus.PLANNING)`.
  - `PreferencesRepository.get().defaultCatalogProvider` (fallback `Provider.ANILIST`).
  - `RecommendationEngine.build(library, candidates, trending, feedback, now)` computes picks on device; cached picks are re-filtered against current tracked titles and feedback. Cache key remains `recs_v1_<PROVIDER>`.
- **Existing states and controls:** initial load, manual refresh, provider error/partial-source notice, cache fallback notice, empty-library hint, empty recommendations, section headers/cards, feedback, add to Planned, add to collection/picker. There are no filter, category or sort controls in Recommendations; none were removed or invented.
- **Shared UI inspected:** `AniScreenScaffold`, `AniScreenHeader`, `SectionHeading`, `AniContentCard`, `AniEmptyState`, `Phase3NoticeCard`, `AniActionPill`, `AniIconButton`, `RatingBadge`, `RemoteArtwork`, `SkeletonShimmer`/`SkeletonBone`, `GildedNightTokens.kt`, `LocalAniSurfaces`. No shared component source was modified.
- **Reference/docs:** `PHASE_3H_REMAINING_SCREENS_AUDIT.md`, `PHASE_3L_VALIDATION.md`, `PROGRESS.md`, `docs/GILDED_NIGHT_DESIGN_SYSTEM.md`, `AniBasic_UI_Overhaul_Roadmap.md`, and existing JVM test/fake patterns.

## 4. Refresh state root cause and correction

**Root cause (Phase 3L source):**

- `refresh()` assigned `isLoading = true, isRefreshing = true` only inside the launched coroutine, so the state change was not synchronous with the tap.
- `recompute()` unconditionally wrote `isLoading = false, isRefreshing = false` on every library/feedback update, so an in-flight refresh lost its busy state as soon as any observed library/collection/feedback emission recomputed the list.
- The screen treated `isLoading` as both initial load and refresh, replacing all useful content with `ListRowsSkeleton`; the header refresh icon had no busy mapping and stayed clickable.
- There was no `try/catch/finally`: an unexpected throwable could skip `recompute()` and leave the busy flags stuck, and cancellation/no-completion had no explicit reset path. `loadJob?.isActive == true` prevented duplicate jobs in the ViewModel, but the UI did not communicate that state.

**Correction (screen-scoped ViewModel + local control):**

- `isLoading` is now initial-load only (`!hasLoadedOnce`); `isRefreshing` is the single in-flight refresh state.
- `refresh()` synchronously clears `message`, sets `isLoading = !hasLoadedOnce`, sets `isRefreshing = true` and clears the state message before launching; `loadJob?.isActive == true` still rejects duplicate submissions.
- The fetch keeps the existing data/ranking behavior in `try/catch/finally`:
  - `CancellationException` is rethrown, not converted into a user error; `finally` restores `isLoading = false, isRefreshing = false` without setting `hasLoadedOnce`.
  - Any other `Throwable` becomes `"Couldn't load picks: <message>"` (fallback copy when blank), recomputes with the existing data contract and marks the load completed.
  - Only a non-cancelled completed fetch sets `hasLoadedOnce = true`; `finally` always clears both busy flags.
- `recompute()` copies `pickerError` and `pendingCollectionAnime` and never touches loading/refresh flags; only `refresh()` owns them.
- Provider `AppResult.Failure` / partial-source / cache-fallback semantics, cache save, provider selection and section computation are unchanged. On failure the existing contract is preserved: cached fallback when available, otherwise empty sections plus the real provider error message.
- **Screen:** while `isRefreshing`, the header shows a non-clickable 48dp control with disabled `Role.Button` semantics and content description "Refreshing recommendations", containing a 44dp solid raised circular surface with a 20dp `CircularProgressIndicator`. When idle it is the normal enabled `AniIconButton` ("Refresh recommendations"). During manual refresh, populated sections stay visible, the empty-state Refresh action is hidden (copy switches to the refreshing message), and the busy state ends on success, failure or cancellation.
- **Tests:** initial busy state only while in flight; manual refresh keeps sections, ignores a duplicate tap, resets on success; provider failure resets busy and shows the real message; unexpected throwable resets busy and reports the error; cancellation resets busy with no user-visible error; presentation mapping distinguishes idle/busy and hides the empty action while refreshing.

## 5. Pill wrapping decisions and rationale

- Recommendations has action rows inside each recommendation card, not filter rails: (1) Like / Dislike / Hide feedback actions, and (2) Add to Planned / Add to collection. Both were converted from fixed `Row` to `FlowRow` with `Modifier.fillMaxWidth()` and `Arrangement.spacedBy(8.dp)` both horizontally and vertically. The card's bottom content padding supplies the final row spacing.
- Rationale: fixed rows clip or squeeze long labels and large-font scaling at narrow widths; `FlowRow` lets each action wrap to the next line while keeping consistent horizontal/vertical gaps. No horizontal scroll rail exists in this screen, so no rail was preserved or added.
- The initial-load `RecommendationsSkeleton` mirrors the same wrapping groups using `FlowRow` and pill-shaped bones, without invented titles, artwork or counts.
- Compose's own `FlowRow` measurement is not unit-tested (as required); runtime narrow-width/large-font layout remains unverified because no device/emulator or Compose UI test rule is available.

## 6. Remaining AniPill / AniActionPill and disabled-control corrections

- **No `AniPill` remains** in `ui/screens/recommendations`; there are no genuine selectable/filter controls in Recommendations to keep as `AniPill`.
- **Feedback actions:** Like / Dislike / Hide are imperative `AniActionPill` buttons (`Role.Button`, no selected state, no `Role.Tab`). Their labels reflect the active reaction so state is not communicated by colour alone: `Like` / `Remove like`, `Dislike` / `Remove dislike`, `Hide` / `Unhide`. Tapping the active reaction still clears it through the unchanged `setFeedback` path.
- **Library/collection actions:** Add to Planned and Add to collection remain `AniActionPill` (Phase 3I migration preserved, not reverted or duplicated).
- **Refresh control disabled state:** the busy control has no click handler at all, uses `clearAndSetSemantics` with `role = Role.Button`, `contentDescription = "Refreshing recommendations"` and `disabled()`, and maintains the 48dp target. The ViewModel also ignores duplicates while in flight.
- **Empty-state action:** Refresh is offered only when `isRefreshing` is false; when a refresh is already running the action label/callback is `null` and the empty copy explains that the catalog is being refreshed. `AniEmptyState` receives no action in that state.
- **Picker:** collection rows are real button targets (`Role.Button`, click label "Add <anime> to <collection>", minimum 56dp height); Cancel and Try again are `AniActionPill` buttons.

## 7. Recommendations picker error root cause and correction

**Root cause (Phase 3L source):**

- `addToCollection()` wrote success, already-added and failure text to the ViewModel's screen-level `message`; `pendingCollectionAnime` was kept on failure, so the dialog stayed open while the error rendered in the screen's notice card behind it.
- The picker had no error slot, no retry, no in-flight duplicate guard, no cancellation handling and a non-lazy `forEach` collection list on `surfaceContainerHigh`.
- `requestAddToCollection` did not clear stale picker state/errors, and `dismissCollectionPicker` had no operation to cancel.

**Correction (screen-scoped ViewModel state + dedicated dialog):**

- `RecommendationsUiState` adds `pickerError: String? = null`. Private ViewModel state adds `pickerError`, `pendingCollectionId`, `collectionAddJob`.
- `requestAddToCollection(anime)`: with no collections, clears any picker candidate/id/error and sets the existing screen-level "No collections yet. Create one in Library > Collections first." message; otherwise selects the candidate, clears any pending id/error and clears the stale screen message.
- `addToCollection(collectionId)`: ignores calls while a collection-add job is active; synchronously records `pendingCollectionId` and clears `pickerError`/`message`; calls `phase3Repository.addAnimeToCollection(...)` inside `runSuspendCatching` then `currentCoroutineContext().ensureActive()`, so cancellation propagates and is not reported as error or success.
  - Failure (when not cancelled): keeps `pendingCollectionAnime` and `pendingCollectionId`, sets `pickerError = "Couldn't add <title> to <collection>. Try again."`, and keeps `message = null` so the failure never also appears behind the dialog.
  - `true`: clears candidate/id/error and sets "Added <title> to <collection>." as the post-close notice.
  - `false` (already present): clears candidate/id/error and sets "<title> is already in <collection>." as the post-close notice.
- `retryAddToCollection()`: repeats the exact stored `pendingCollectionId` with the preserved candidate; no retry is invented when no failure/pending id exists.
- `dismissCollectionPicker()`: cancels `collectionAddJob`, clears the job reference, candidate, pending id and error, then recomputes. Reopening cannot resurrect the old error.
- **Screen layer:** the screen-level `Phase3NoticeCard` is suppressed while the picker is open (`pendingCollectionAnime != null`); success/already notices are only set after the dialog closes.
- **Dialog:** `RecommendationCollectionPickerDialog` uses `LocalAniSurfaces.current.contentSurfaceRaised`, heading semantics, "Choose a collection for <title>." description, and renders `RecommendationDialogError` **above** the minimally bounded `LazyColumn` (max 42% of window height, coerced at least 160dp). The error panel is error-tinted with `ErrorOutline`, `LiveRegionMode.Polite` and an optional "Try again" `AniActionPill`. Collection rows use stable `rec_picker_collection_<id>` keys, minimum 56dp height, real collection name and real title count. Cancel is an `AniActionPill`.
- **Tests:** picker opens clean; failed add keeps dialog state/candidate and puts the error in `pickerError` with no screen message; retry repeats the same collection and candidate then closes on success; success and already-added close with truthful notices; dismiss clears and reopen does not restore stale errors; choosing another collection after a failure clears the previous error via the synchronous reset in `addToCollection` (source-reviewed, no dedicated test); dismiss mid-flight cancels without success/error; a thrown `CancellationException` is not misreported; duplicate in-flight collection add is ignored; no-collections path does not open the picker.

## 8. UI and component changes

- `AniScreenScaffold` + one `LazyColumn` with `top = 4.dp` and `bottom = LocalAniInsets.current.contentBottom`.
- Compact `AniScreenHeader` "Recommended for you." with the existing accurate device-computation subtitle using the real selected provider, and the local `RecommendationsRefreshControl` as trailing content.
- Initial loading: local `RecommendationsSkeleton` (two section sketches x two solid card sketches with poster/title/meta/reason and wrapping action bones) inside the shared shimmer; no fabricated data and no empty-state flash before the first result.
- Notices: `Phase3NoticeCard` for real provider/cache/partial/result messages (label switches between "Cached picks" and "Recommendation notes") and the empty-library hint; suppressed while the picker is open.
- Empty state: solid `AniEmptyState` with `Lightbulb`, real provider-aware copy, and Refresh only when not already refreshing.
- Sections: existing `SectionHeading` with existing engine title/subtitle and stable `rec_head_<SECTION>` keys; item keys remain `rec_<SECTION>_<animeId>`.
- Recommendation cards: solid `AniContentCard` (large shape, 12dp padding) containing:
  - 76x108dp real poster/cover via `RemoteArtwork` with existing Coil sizing (228x324), clickable card header opening the anime ("Open <title>") with press-scale; no generated artwork.
  - Single `RatingBadge` only when the model has a rating.
  - Truthful metadata from `recommendationMetaLine` (format/year/episodes; no repeated rating), 2-line title.
  - Reason callout with `Lightbulb` icon directly on the card (no nested glass surface).
  - Wrapping feedback and library/collection action groups as described in sections 5-6.
- Picker dialog as described in section 7.
- No mock recommendations, ratings, counts, genres, images or fabricated error/success states were added.

## 9. Functionality preserved

- **Data/engine:** on-device `RecommendationEngine` computation, provider calls, partial-source/cache fallback handling, cache key `recs_v1_<PROVIDER>`, cache save and re-filtering against current library/feedback are unchanged.
- **State streams:** library, feedback and collections observation are unchanged (collections still only update picker data, not picks).
- **Feedback:** `setFeedback` still toggles the active reaction off using `anime_<id>`.
- **Add to Planned:** still calls `AddToLibraryUseCase(anime, TrackingStatus.PLANNING)` and reports the real result ("<title> is now in Planned." or `userMessage()`).
- **Add to collection:** still calls `phase3Repository.addAnimeToCollection(collectionId, CollectionAnime.from(anime))`, preserves success/already/failure copy and the no-collections message, and now keeps the picker open on recoverable failure.
- **Navigation/callbacks:** `onBack` and `onOpenAnime` signatures and route wiring are unchanged; card opens the anime; picker dismiss returns without modifying pick state.
- **No filters existed:** there were no recommendation filters/categories/sorts to preserve or change.
- **Architecture:** no changes to repository, domain, navigation, Room, DataStore, DI, Gradle/dependencies, theme tokens or shared components. Only the Recommendations ViewModel and screen-specific files were changed/added.

## 10. Files modified and added

Modified (tracked):
- `app/src/main/java/app/anibasic/android/ui/screens/recommendations/RecommendationsScreen.kt`
- `app/src/main/java/app/anibasic/android/ui/screens/recommendations/RecommendationsViewModel.kt`

Added (main):
- `app/src/main/java/app/anibasic/android/ui/screens/recommendations/RecommendationsPresentation.kt`
- `app/src/main/java/app/anibasic/android/ui/screens/recommendations/RecommendationsCollectionPickerDialog.kt`
- `app/src/main/java/app/anibasic/android/ui/screens/recommendations/RecommendationsSkeleton.kt`

Added (tests):
- `app/src/test/java/app/anibasic/android/ui/screens/recommendations/RecommendationsTestFakes.kt`
- `app/src/test/java/app/anibasic/android/ui/screens/recommendations/RecommendationsViewModelTest.kt`
- `app/src/test/java/app/anibasic/android/ui/screens/recommendations/RecommendationsPresentationTest.kt`

Added/updated docs:
- `PHASE_3M_VALIDATION.md` (new)
- `PROGRESS.md`
- `docs/GILDED_NIGHT_DESIGN_SYSTEM.md` (section 24 Recommendations pattern/status)

No shared component, other screen, navigation, repository, domain, Room, DataStore, DI, Gradle/dependency, theme or version file was modified.

## 11. Tests added and actual coverage

24 new JVM tests across 2 suites; no new test dependency and no shared test fake modified. The test fakes implement `Phase3Repository`, `AnimeRepository`, `LibraryRepository` and `PreferencesRepository` directly (the shared Collections fake's `error("unused")` overrides infer `Nothing` and cannot be subclassed), with gates/failure flags for in-flight and cancellation cases.

- **`RecommendationsViewModelTest` (17 tests):**
  - Initial load busy state only while the fetch gate is held, then resets and loads real sections.
  - Manual refresh sets `isRefreshing`, keeps `isLoading = false` and existing sections, ignores a duplicate call while gated, then resets on completion with only the expected provider calls.
  - Provider failure resets both flags and reports "Couldn't load picks: offline"; unexpected throwable resets flags and reports "Couldn't load picks: boom"; `CancellationException` resets flags without a user-visible error.
  - Picker: opens with candidate and no error; failed add keeps candidate and puts "Couldn't add <title> to <collection>. Try again." in `pickerError` with `message == null`; retry repeats the same collection/candidate and closes on success; success and already-added close with truthful notices; dismiss clears the error and reopen does not resurrect it; dismiss mid-flight cancels without success/error; thrown cancellation during add leaves candidate with no error/success; duplicate in-flight add is ignored; no collections sets the screen message without opening the picker.
  - Preserved behavior: feedback toggles an active Like off with `anime_<id>` -> null; add to Planned adds a `PLANNING` entry and sets its notice.
- **`RecommendationsPresentationTest` (7 tests):**
  - Idle/busy refresh control mapping (enabled/disabled, labels, content descriptions).
  - Empty-state action exists only when idle; idle/busy provider-aware empty copy differs.
  - Provider-aware header copy, cached vs normal notice label, empty-library hint copy.
  - Metadata line includes format/year/episode data and never repeats the poster rating.
  - Stable existing section/item keys plus unique section keys and the new picker collection key format.
  - Feedback action order and dynamic imperative labels for no reaction, Like, Dislike and Hide.
  - Picker title/cancel/retry, singular/plural counts, destination and success/already/failure copies, and no-collections copy.
- **Focused run:** `:app:testDebugUnitTest --tests "app.anibasic.android.ui.screens.recommendations.*"` passed (24 tests, 0 failures).
- **Fresh full-suite result after the final edit:** `:app:testDebugUnitTest --rerun-tasks --console=plain` **BUILD SUCCESSFUL in 1m 11s** - **57 suites / 519 tests / 0 failures / 0 errors / 0 skipped** (baseline 55/495; +2 suites, +24 tests; Recommendations XML files report 17 and 7 tests, all passing).
- JVM tests prove state transitions and pure presentation mapping with fakes; they do not prove Compose runtime wrapping, semantics, dialog placement or TalkBack behavior.

## 12. Actual test, lint and build results

Fresh runs after the final code edit, each invoked independently (JDK 17 + Android SDK at approved temp paths):

- `:app:testDebugUnitTest --rerun-tasks --console=plain` - **BUILD SUCCESSFUL in 1m 11s**; **57 suites / 519 tests / 0 failures / 0 errors / 0 skipped**.
- `:app:lintDebug --rerun-tasks --console=plain` - **BUILD SUCCESSFUL in 1m 41s**; **0 errors / 37 warnings / 1 hint** (38 issues, baseline unchanged). Breakdown: `GradleDependency` 18, `NewerVersionAvailable` 16, `AndroidGradlePluginVersion` 1, `SetJavaScriptEnabled` 1, `UseKtx` 1, `AutoboxingStateCreation` 1. No lint finding is located in any Recommendations file; the only non-dependency/tooling source warning is the pre-existing `SetJavaScriptEnabled` in `SettingsDialogs.kt`.
- `:app:assembleDebug -x exportVersionedDebugApk --rerun-tasks --console=plain` - **BUILD SUCCESSFUL in 1m 7s**; debug APK `app/build/outputs/apk/debug/app-debug.apk` **23,941,060 bytes**, SHA-256 `0963D4649DB917EBB2AB384C0C505F5E838BBA500235744BADE9EB778D33362E`. No versioned APK export was run.
- `git diff --check` - **exit 0** (only Git LF/CRLF advisory notices for the two rewritten tracked Kotlin files).
- Compile output showed only pre-existing warnings (SessionStore/NotificationEngine/ViewModel annotations, repository parameter names, deprecated icons in other screens); no new Phase 3M compile warning was observed. `FlowRow` compiled with `@OptIn(ExperimentalLayoutApi::class)` and no dependency was added.

## 13. Runtime QA limitations

- No device, emulator or `adb` was available in this environment: screen rendering, narrow-width/large-font `FlowRow` wrapping, landscape, touch targets, poster loading/failure, dark/AMOLED/colour-world themes, reduced motion, dialog sizing with many collections, IME/back dismissal and frame-time/memory behavior were not exercised.
- Compose UI/interaction tests remain unconfigured (no Compose test rule dependency added): dialog error placement above the list, live-region announcement, focus traversal, disabled-control semantics and busy spinner are verified by source inspection, pure mapping tests and ViewModel state tests, not runtime instrumentation.
- Contrast/readability was not pixel-sampled; no performance improvement is claimed beyond preserving lazy lists, stable keys, Coil caching and avoiding duplicate collectors/jobs.

## 14. Remaining technical/product issues

- **Runtime QA gap:** device/emulator visual, TalkBack, font-scale, landscape and Compose interaction tests remain for the owner/device pass (applies to the whole Gilded Night overhaul, not a Phase 3M regression).
- **Obviously unverified in this environment:** the refresh spinner appearance and picker dialog layout are code-derived; no screenshot/preview rendering was performed.
- **Existing collection-add behavior:** duplicate in-flight collection adds are ignored in the ViewModel, but picker rows have no per-row busy indicator/disabled state while an add is in flight; a failed attempt keeps the dialog open and relies on the inline error + Try again. Adding a busy state would be a future UX enhancement, not a correctness gap for H-01.
- **Existing per-card operation behavior:** `setFeedback` and `addToPlanned` retain their prior launch-without-local-busy-state behavior; no new busy state was invented for them in this phase.
- **Refresh failure contract:** on a failed manual refresh without cache, the screen shows the real provider error and the existing empty result; it does not preserve pre-refresh sections after failure because that matches the existing data contract. During the refresh itself, existing sections are preserved.
- **Other screens untouched:** Activity, Browse, TrailerPlayer, CreditInfoSheet, legacy cleanup and other planned screens remain out of scope; pre-existing lint warnings/dependency version notices remain.
- **No new dependency or shared component change was needed or made.**

## 15. Git and release integrity

- Branch `anibasic-gilded-night-ui`, HEAD `a8e1e4a7b3d21541ab30e47b2b6f201a59221ae7` (Phase 3L checkpoint); all prior commits remain untouched. All Phase 3M changes remain uncommitted for review; nothing was staged.
- Tracked modifications are limited to Recommendations screen/ViewModel plus Phase 3M docs; new untracked files are limited to the permitted Recommendations presentation/dialog/skeleton/tests and `PHASE_3M_VALIDATION.md`. Pre-existing untracked plan docs, `.impeccable/`, `.opencode/`, `artifacts/`, `uploads/` and `releases/v2.1.0`-`v2.7.5/` remain untouched.
- Version remains `2.7.5` / `versionCode 24`. No APK was exported; debug output exists only under `app/build/outputs/apk/debug/app-debug.apk`.
- Release artifact `releases/v2.7.5/AniBasic-2.7.5-debug.apk` SHA-256 remains `1E4A82725C64E16C508962DAD5A6C97C3BCF4BC680F392EB49FC6D5B7795CEFA` (23,662,532 bytes).
- No commit, no push, no version bump, no stash/reset/clean, no Phase 3N work. Stopped after Phase 3M awaiting owner review/approval.

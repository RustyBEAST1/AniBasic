# Phase 3J — Collections & CollectionDetail Redesign Validation

**Date:** 2026-12-26
**Branch:** `anibasic-gilded-night-ui`
**Baseline HEAD:** `326e4ab989c4d21ab3ea27cf623c912e1a67f32a` (Phase 3I checkpoint)
**Scope:** Collections (`collections`) and CollectionDetail (`collection/{collectionId}`) only — Gilded Night redesign, extracted collection dialogs, H-01 hidden dialog errors, H-02 misleading reorder copy. No commit, no push, no version bump, no APK export. Stopped before Phase 3K.

---

## 1. Initial baseline

- Branch `anibasic-gilded-night-ui` at `326e4ab989c4d21ab3ea27cf623c912e1a67f32a`; earlier checkpoints `92ded24` (3G), `81df6e8` (3H) and `326e4ab` (3I) preserved.
- Version `2.7.5` / `versionCode 24` in `app/build.gradle.kts`; unchanged.
- Tracked working tree clean; only the pre-existing untracked files/directories remained (plan docs, `.impeccable/`, `.opencode/`, `artifacts/`, `uploads/`, `releases/v2.1.0`–`v2.7.5`).
- `git diff --check` exit 0.
- Test baseline: 43 suites / 385 tests / 0 failures / 0 errors / 0 skipped. Lint baseline: 0 errors / 37 warnings / 1 hint.
- Release artifact `releases/v2.7.5/AniBasic-2.7.5-debug.apk` SHA-256 `1E4A82725C64E16C508962DAD5A6C97C3BCF4BC680F392EB49FC6D5B7795CEFA`.
- Validation toolchain: JDK 17 and Android SDK at the approved temporary paths; Gradle wrapper invoked with `--console=plain`.

## 2. Files inspected

- Requirements/planning: `AGENTS.md`, `PHASE_3H_REMAINING_SCREENS_AUDIT.md` (§§5.3, 5.4, 7, 8, 9), `AniBasic_UI_Overhaul_Roadmap.md`, `docs/GILDED_NIGHT_DESIGN_SYSTEM.md` (§§1–20), `PROGRESS.md`.
- Screens/ViewModels: `CollectionsScreen.kt`, `CollectionsViewModel.kt`, `CollectionDetailScreen.kt`, `CollectionDetailViewModel.kt`.
- Data layer: `Phase3.kt`, `Phase3Repository.kt`, `Phase3RepositoryImpl.kt` (collection methods), `Library.kt`, `LibraryRepository.kt`.
- Shared UI: `AniComponents.kt` (`AniActionPill`, `AniPill`, `AniPrimaryButton`, `AniIconButton`, `RatingBadge`, `SectionHeading`, `RemoteArtwork`, `pressScale`), `ContentComponents.kt` (`AniContentCard`, `AniEmptyState`, `AniErrorState`), `Phase3Common.kt` (`Phase3NoticeCard`, `AccentColorPicker`, `phase3FieldColors`), `SettingsComponents.kt` (`AniSettingsToggleRow`), `EditorialComponents.kt` (`AniScreenHeader`), `Skeletons.kt` (`SkeletonShimmer`, `SkeletonBone`), `AniScreenScaffold.kt`, `Surfaces.kt` (`aniContentSurface`, `LocalAniSurfaces`), `GildedNightTokens.kt` (`AniType`, `AniSpacingScale`, `AniLayout`, `AniRadius`).
- Reference patterns/tests: `CreditsScreen.kt`, `CreditsPresentation.kt`, `CreditsPresentationTest.kt`, `AnimeDetailsScreen.kt` (remove dialog), `AnimeDetailsViewModelTest.kt`, `LibraryPresentationTest.kt`, `app/build.gradle.kts` test dependencies.

## 3. Existing behavior and data flow (preserved)

- `CollectionsViewModel` observes `phase3Repository.observeCollections()` into `CollectionsUiState`; create/edit/delete go through `Phase3Repository` (Room) and never touch library entries, tracking state or provider accounts.
- `CollectionDetailViewModel` observes `observeCollection(collectionId)` and `LibraryRepository.observeLibrary(TITLE_ASC)`; `libraryCandidates` filters out titles already in the collection. Item add/remove/reorder and collection update/delete go through `Phase3Repository` inside `runSuspendCatching`. `CollectionAnime.from(anime)` still writes the display snapshot.
- Collections list: header + Add action, loading, empty, populated cards, create/edit dialog (name ≤ 80, description ≤ 400, optional https-only cover URL, accent colour, public flag), delete confirmation, notice card for results.
- CollectionDetail: header, loading, not-found, overview with Add anime/Edit/Delete, empty state, ordered poster list with position, poster + rating badge, title/meta, move up/down/remove, open anime, picker from library, shared editor, delete confirmation, `deleted → onBack()`.
- Collection ordering semantics unchanged: `moveCollectionItem(collectionId, animeId, direction)` with `-1` up / `+1` down; ordering comes from persisted repository state, not local Composables.
- Public flag remains honest: it is stored locally and nothing is uploaded (copy retained in the dialog toggle description and the public note on the detail screen).
- Navigation, route arguments, `AniBasicNav.kt`, DI, Room schema, DataStore, dependencies, theme palette and typography were not modified.

## 4. Phase 3H issues addressed

| Issue | Status in Phase 3J |
| --- | --- |
| **H-01 (Collections)** — save/create/edit/validation errors written to `state.message` while the editor dialog stayed open, hiding the reason behind the dialog | Fixed: validation and create/update failures now set `editorError` rendered inside the open editor; `message` stays null while the dialog is open |
| **H-01 (CollectionDetail picker)** — add failure written to `state.message` behind the open picker | Fixed: failure sets `pickerError` rendered at the top of the open picker with a `Try again` action that resends the failed title (`pendingAddAnime` / `retryPendingAdd()`); `message` stays null |
| **H-01 (CollectionDetail editor)** — edit validation/save errors written to `state.message` behind the editor | Fixed with the same `editorError` pattern as Collections |
| **H-02** — empty-state copy said "drag them into the order you want" while only Move up/down arrows existed | Fixed: copy is `Use the arrows to change the order.` in the empty state and section subtitle; no "drag" wording remains in the collections package (verified by grep and tests) |
| Legacy glass surfaces / `AniCard` / `EmptyStateView` / `AniMetaChip` / `GridSkeleton` / `ListRowsSkeleton` | Replaced with solid `AniContentCard`, `AniEmptyState`, custom layout-matching skeletons |
| Non-lazy picker (`Column` + `verticalScroll` + `forEach`) | Replaced with a bounded `LazyColumn` with stable `picker_<animeId>` keys |
| Redundant rating (badge + meta line) | Rating now appears once, on the poster `RatingBadge`; `collectionItemMeta` excludes the rating |
| Duplicated inline dialogs / editor living in `CollectionsScreen.kt` | Extracted to `CollectionDialogs.kt` (editor, delete confirmation, picker, inline error panel) and shared by both screens |
| Compact delete-dialog `TextButton` targets | Delete/Keep buttons now enforce `heightIn(min = AniLayout.touchTargetMin)` (48dp) |
| Move arrows hidden at boundaries (no disabled state) | Arrows are always rendered; first row disables Move up, last row disables Move down |
| No collections tests | Added presentation + both ViewModel suites (30 tests) |

**Not in 3J scope (left untouched, reported as remaining):** the Recommendations picker still routes its error to `state.message` behind its dialog (3H H-01, scheduled for the Recommendations phase). `RecommendationsViewModel`/`RecommendationsScreen` were not modified.

## 5. Dialog error root cause and fix

- **Root cause:** `CollectionsViewModel.saveCollection` and `CollectionDetailViewModel.addAnime/saveCollection` wrote failure/validation text to `state.message`. The screens render the `Phase3NoticeCard` in the LazyColumn *before* the overlays, and the `AlertDialog` scrim covers it. Validation also returned while the editor stayed open, so the user saw nothing change. Additionally, the Collections` save` path had no failure guards around repository calls (exceptions were uncaught), and successes never cleared stale messages.
- **Fix (small, dialog-scoped state — no global framework, no snackbar migration):**
  - `CollectionsUiState.editorError`; `CollectionDetailUiState.editorError` and `pickerError`.
  - Validation (`collectionValidationError`) is shared by both ViewModels and returns the exact message shown inside the dialog. Validation failures keep the dialog open and set `editorError` with `message = null`; no repository call is made.
  - Repository create/update calls are wrapped in `runSuspendCatching`; failures (including `createCollection` returning `-1`) keep the editor open with `editorError = collectionCreateFailedMessage()/collectionSaveFailedMessage()` and `message = null`.
  - Add failures keep the picker open with `pickerError = collectionAddFailedMessage(title)`, `message = null`, and store the failed title for `retryPendingAdd()`. Dismissing the picker clears `pickerError` and the retry candidate; reopening starts clean.
  - Success closes the dialog, clears its error field, and only then sets the success message. `openCreate/openEdit/openEditor/openPicker` clear the relevant error and stale message; `dismissEditor/dismissPicker` clear errors. `removeAnime/move` success clears stale messages.
  - Delete confirmation failures still surface in the screen notice after the dialog closes (the dialog is no longer open, so nothing is hidden).
  - Rendering: `CollectionDialogError` is an error-tinted panel with an `ErrorOutline` icon, polite live region and an optional `Try again` `AniActionPill`. It renders at the top of the editor form and at the top of the picker list. No error is rendered both behind and inside a dialog because `message` and dialog errors are mutually exclusive.
  - Messages identify the failed operation ("Couldn't create/save/delete the collection…", "Couldn't add <title>. Try again.", "Couldn't remove/reorder that title. Try again.").

## 6. Reordering correction (H-02)

- Kept the arrow controls and the existing `moveUp/moveDown` ViewModel/repository operations; no drag-and-drop was implemented.
- Replaced the misleading empty-state copy with: "Add titles from your library, then use the arrows to change the order. Titles keep their own tracking status - being in a collection doesn't change it."
- Section subtitle is `<n> title(s) · Use the arrows to change the order.` via `collectionOrderSubtitle`.
- Both arrow buttons are always visible in each row. `canMoveCollectionItemUp(index, count)` disables Move up on the first row; `canMoveCollectionItemDown(index, count)` disables Move down on the last row (and both stay disabled for a single-item collection).
- Meaningful TalkBack labels: "Move <title> up", "Move <title> down", "Remove <title> from collection", "Open <title>"; row poster/title expose `Role.Button` with an open click label.
- Disabled arrows use the new backward-compatible `AniIconButton(enabled: Boolean = true)` parameter: `clickable(enabled = false)`, `disabled()` semantics, 0.38 alpha, and no press-scale animation. Existing callers keep their previous behavior.
- Order survives recomposition because rendering is driven by persisted repository order and stable lazy keys `cd_item_<animeId>`; no local ordering state was introduced.

## 7. Screen redesign details

### Collections (`CollectionsScreen.kt`)
- `AniScreenScaffold` + one `LazyColumn` with `LocalAniInsets.current.contentBottom` bottom padding; compact `AniScreenHeader` with real count subtitle (`collectionsSubtitle`) and Add `AniIconButton(filled = true)`.
- `Phase3NoticeCard` only for non-dialog results (created/saved/deleted/delete failure) with dismiss.
- Loading: `CollectionsSkeleton` — three solid `AniContentCard`s mirroring the real cover card (152dp cover bone, title/description bones, two action bones) inside one `SkeletonShimmer`; no glass, no empty flash, no fake data.
- Empty: solid `AniEmptyState` (`Icons.Rounded.Bookmarks`, "No collections yet", real guidance copy, "New collection" action).
- Populated cards (`AniContentCard`, `MaterialTheme.shapes.large`): real cover via `collectionCoverUrl` (explicit cover URL → first item poster URL → accent gradient with initial; no invented art), ink scrim, display title, optional description, real count + visibility + accent dot; solid 3dp accent strip; action row with `AniActionPill` Open (primary), Edit and Delete. The cover is clickable with `Role.Button`, open click label and press-scale feedback. Stable keys `col_<id>`.
- Overlays: extracted `CollectionEditorDialog(error = state.editorError)` (keyed by editing id) and `CollectionDeleteDialog`.

### CollectionDetail (`CollectionDetailScreen.kt`)
- `AniScreenScaffold` + one `LazyColumn` with `contentBottom`; compact `AniScreenHeader` with collection name (or "Collection" while loading).
- Loading: `CollectionDetailSkeleton` mirroring the overview card (156dp cover + description lines + action bones) and three 60×84 poster rows with position, two text lines and three control bones.
- Not found: solid `AniEmptyState` ("Collection not found", honest `COLLECTION_NOT_FOUND_MESSAGE`, "Back"). Empty: solid `AniEmptyState` ("Nothing here yet", `COLLECTION_EMPTY_MESSAGE` with arrow instruction, "Add anime").
- Overview (`AniContentCard`): real cover/initial over accent fallback, 4dp solid accent strip, description, metadata row (real count, accent dot, `collectionVisibilityLabel`), honest public-flag note when public, and wrapped `FlowRow` actions using `AniActionPill`: Add anime (primary, Add icon), Edit, Delete.
- Ordered list: `itemsIndexed` with key `collectionItemKey(animeId)`; `SectionHeading("In this order", collectionOrderSubtitle(count))`; solid `AniContentCard` rows with zero-padded position label, 60×84 real poster (opens the anime, `sizePx` 180×252 for Coil sizing; rating badge once), 2-line title that also opens the anime, `collectionItemMeta` (release year + up to two genres, no rating duplication), and the three 48dp-target `AniIconButton` controls (up, down, remove) with boundary disabled state.
- Overlays: `CollectionPickerDialog(candidates, error = state.pickerError, onRetry = retryPendingAdd)`, `CollectionEditorDialog(error = state.editorError)`, `CollectionDeleteDialog`. All dialogs use `LocalAniSurfaces.current.contentSurfaceRaised`.

### Extracted dialogs (`CollectionDialogs.kt`)
- `CollectionDialogError`: error-tinted panel, `ErrorOutline`, `LiveRegionMode.Polite`, optional `Try again` `AniActionPill`.
- `CollectionEditorDialog`: `AlertDialog` on the raised solid surface; heading; inline error at the top; name (max 80, IME Next), description (max 400, 2–4 lines), cover URL (`KeyboardType.Uri`, IME Done) with help text; `AccentColorPicker`; `AniSettingsToggleRow` for the public flag with honest description; `AniActionPill` Create/Save (primary, disabled until named) and Cancel. Draft fields use `rememberSaveable(editing?.id)`.
- `CollectionDeleteDialog`: `deleteCollectionTitle` / `deleteCollectionMessage` (real count; explicitly states library/tracking/provider data is untouched); Delete (error colour) and Keep `TextButton`s with `heightIn(min = 48.dp)`.
- `CollectionPickerDialog`: heading "Add from library"; bounded `LazyColumn` (height `window container height × 0.42`, coerced ≥ 160dp) with stable keys; inline error + retry first, then empty copy or hint + candidate rows. Rows are min 64dp, use real 38×54 poster or initial fallback, title + real tracking status label, `Role.Button`, "Add <title>" click label, press-scale feedback. Close `AniActionPill`.

## 8. Shared components reused

- `AniScreenScaffold`, `AniScreenHeader`, `RemoteArtwork`, `RatingBadge`, `SectionHeading`.
- `AniContentCard`, `AniEmptyState`, `Phase3NoticeCard`, `AccentColorPicker`, `phase3FieldColors`.
- `AniActionPill` for every imperative action (Open/Edit/Delete/Add anime/Create/Save/Cancel/Close/Try again); `AniPill` used only for selection/filter and therefore not needed on these screens (static counts/visibility are text metadata, not fake filter chips).
- `AniSettingsToggleRow` for the public toggle; `AniIconButton` for header/list controls with a minimal backward-compatible `enabled` addition; `SkeletonShimmer` + `SkeletonBone` for the two screen-local skeletons.
- No shared component was duplicated; no existing call site of `AniIconButton` was changed (the new parameter defaults to `true`).

## 9. Files changed and added

**Added**
- `app/src/main/java/app/anibasic/android/ui/screens/collections/CollectionPresentation.kt` — Compose-free copy, validation, message helpers, labels, meta line, boundary guards, stable keys.
- `app/src/main/java/app/anibasic/android/ui/screens/collections/CollectionDialogs.kt` — shared error panel, editor, delete confirmation, lazy picker.
- `app/src/test/java/app/anibasic/android/ui/screens/collections/CollectionsPresentationTest.kt` — 14 tests.
- `app/src/test/java/app/anibasic/android/ui/screens/collections/CollectionsViewModelTest.kt` — 6 tests.
- `app/src/test/java/app/anibasic/android/ui/screens/collections/CollectionDetailViewModelTest.kt` — 10 tests.
- `app/src/test/java/app/anibasic/android/ui/screens/collections/CollectionTestFakes.kt` — test-only repository fakes.
- `PHASE_3J_VALIDATION.md` — this document.

**Changed**
- `app/src/main/java/app/anibasic/android/ui/screens/collections/CollectionsScreen.kt` — full Gilded Night redesign, inline dialogs removed.
- `app/src/main/java/app/anibasic/android/ui/screens/collections/CollectionDetailScreen.kt` — full Gilded Night redesign, lazy picker wired, drag copy removed, inline dialogs removed.
- `app/src/main/java/app/anibasic/android/ui/screens/collections/CollectionsViewModel.kt` — `editorError`, validation/failure routing, `runSuspendCatching`, stale-message clearing.
- `app/src/main/java/app/anibasic/android/ui/screens/collections/CollectionDetailViewModel.kt` — `editorError`/`pickerError`, retry candidate, validation/failure routing, stale-message clearing.
- `app/src/main/java/app/anibasic/android/ui/components/AniComponents.kt` — `AniIconButton` gains optional `enabled: Boolean = true` (no other change).
- `PROGRESS.md` — Phase 3J entry.
- `docs/GILDED_NIGHT_DESIGN_SYSTEM.md` — §21 Collections pattern and status.

**Not changed:** repositories, domain models, ViewModels outside collections, navigation, Room, DataStore, Gradle/dependencies, theme tokens/typography, version fields, any other screen, release APKs.

## 10. Functionality preserved

- Create/edit/delete collections with the same fields and limits (80/400/https cover, accent colour, public flag); delete confirmation copy still promises library/tracking/provider safety.
- Collection list observation, selection/opening, empty/loading states.
- Detail: collection observation, library candidates filtered by existing items, add from library, duplicate ("already in this collection") handling, remove, move up/down order, open anime, edit, delete then navigate back (`deleted → onBack()`), not-found state.
- All original success messages retained (created/saved/deleted/added/already added); all failure paths now report specifically and visibly. The extra "Couldn't delete/add/remove/reorder" wording is clearer, not new behavior beyond error surfacing.
- Add-failure retry re-sends the same anime snapshot; dismiss/reopen starts clean.
- No change to ordering persistence or candidate sorting.

## 11. Tests added

- `CollectionsPresentationTest` (14): arrow instruction/no "drag" wording, move boundary guards (incl. single item/empty), arrow/remove/open labels, blank name and https-only cover validation, operation-specific error messages, success messages, delete copy singular/plural and library safety, count/subtitle/visibility/initial/cover fallback/editor labels, meta excluding rating and limiting genres, zero-padded positions, id-based lazy keys, honest public-flag copy.
- `CollectionsViewModelTest` (6): blank-name and non-https errors stay in the open editor with null message and no repo call; create exception and `-1` keep the editor open with inline error, then success closes/clears/sets message; edit failure stays inline then success clears stale error; dismiss/reopen clears stale error; delete failure vs success messaging.
- `CollectionDetailViewModelTest` (10): add failure keeps picker open with inline error and null message; retry resends title and clears error; dismiss clears error/retry candidate; reopen starts clean; already-added path; editor validation and save failure stay inline, success closes/clears/persists public+cover; editor dismiss/reopen clears; remove/move failure messages and success stale-clear plus direction arguments; delete failure/success; candidates still exclude saved items.
- Total new tests: **30**. Existing tests unchanged and green.
- Compose UI interaction tests were not added (no Compose test rule/dependency configured, and no Gradle/dependency change was in scope); ViewModel tests cover the H-01 state machines directly and presentation tests cover H-02 copy and boundary logic.

## 12. Validation results

All commands run fresh after the last source edit, with JDK 17 + Android SDK at the approved temp paths:

| Command | Result |
| --- | --- |
| `:app:testDebugUnitTest --rerun-tasks` | **BUILD SUCCESSFUL in 1m 25s** — **46 suites / 415 tests / 0 failures / 0 errors / 0 skipped** (baseline 43/385; +3 suites, +30 tests: CollectionsPresentationTest 14, CollectionsViewModelTest 6, CollectionDetailViewModelTest 10) |
| `:app:lintDebug --rerun-tasks` | **BUILD SUCCESSFUL in 2m 22s** — **0 errors, 37 warnings, 1 hint** (baseline unchanged; no lint findings in any Phase 3J file). One transient new warning (`ConfigurationScreenWidthHeight` from `LocalConfiguration.current.screenHeightDp` in the picker) was found and fixed by using `LocalWindowInfo.current.containerSize` before the final lint run. |
| `:app:assembleDebug -x exportVersionedDebugApk --rerun-tasks` | **BUILD SUCCESSFUL in 1m 27s** — debug APK `app/build/outputs/apk/debug/app-debug.apk`, 23,891,908 bytes, SHA-256 `04928D9BAAC1462E1AAA09B0549D05F1DA8225FD59B5B7EE9A282502B61B83AA` |
| `git diff --check` | exit 0 (no whitespace errors) |

- Existing 37 lint warnings and 1 hint are pre-existing (Details/CreditInfoSheet/TrailerPlayer/Settings/NotificationSettings/Search etc.); no warning was introduced by Phase 3J.
- Compiler notes about `@Inject` annotation targets and deprecated `Icons.Rounded.OpenInNew`/`ArrowBack` are pre-existing outside Phase 3J files.

## 13. Runtime QA limits

- Device/emulator QA was **not performed** — `adb-unavailable` in this environment; no Android Studio preview rendering.
- Not observed at runtime: actual dialog/screen rendering, large-font wrapping (editor fields, overview FlowRow actions, row titles/meta), landscape/cutout/IME behavior, TalkBack announcement order/live region, disabled-arrow visual and semantics, image loading/failure fallbacks, reduced-motion shimmer, and frame-time performance.
- These were verified by code review and unit tests only. They are listed as follow-ups for device QA when available.

## 14. Remaining issues / follow-ups

- **Recommendations picker (H-01)** still writes add-failure messages to its screen `message` behind the open picker; belongs to the Recommendations phase (3M) and was intentionally not touched here.
- **No undo for removing a title from a collection** — preserved from the previous behavior (removal is immediate, repository delete); a future phase could add an undo/snackbar if the owner wants it.
- **Compose UI/interaction tests** remain unconfigured; only pure helpers and ViewModel state are tested.
- **Device QA** items from §13 remain open.
- The legacy `AniCard`/`EmptyStateView`/`ErrorStateView` components are still used by other screens and were deliberately left untouched.
- Phase 3K has not been started.

## 15. Git and release integrity

- HEAD remains `326e4ab989c4d21ab3ea27cf623c912e1a67f32a` on `anibasic-gilded-night-ui`; no commits, no pushes, no branch changes.
- Version remains `2.7.5` / `versionCode 24`; `app/build.gradle.kts` was not edited.
- `releases/v2.7.5/AniBasic-2.7.5-debug.apk` SHA-256 re-checked after validation: `1E4A82725C64E16C508962DAD5A6C97C3BCF4BC680F392EB49FC6D5B7795CEFA` (unchanged). No APK was exported into `releases/`.
- Only the files listed in §9 are modified/added in the working tree, alongside the pre-existing untracked files/directories. Phase 3J changes remain **uncommitted** for owner review.
- **Stopped after Phase 3J; Phase 3K awaits explicit owner approval.**

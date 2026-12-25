# AniBasic Gilded Night — Phase 3C Validation

> Validation of Phase 3C (Library screen redesign) on branch `anibasic-gilded-night-ui`, base checkpoint `1b81324be9e8a2d5aa25d8df99f3622d595084f6` (Phase 3B).
> Date: 2026-12-25. Validated scope: `ui/screens/library/LibraryScreen.kt` (rewritten), `ui/screens/library/LibraryPresentation.kt` (new), `ui/components/Skeletons.kt` (`LibrarySkeleton` only), `ui/screens/library/LibraryPresentationTest.kt` (new), documentation. No commit or push was made; version and `releases/` are untouched.

---

## 1. Audit findings (before redesign)

Static audit of the previous `LibraryScreen.kt` (876 lines), `LibraryViewModel.kt`, `LibrarySort`/`TrackingStatus`/`LibraryItem`, `LibraryRepository` counts/query application, navigation wiring, shared components, skeletons and Gilded Night tokens confirmed:

- **Real behavior owned by `LibraryViewModel` / repository** (left untouched): `uiState` combines the library flow, search query, sort, status, favourites-only flag, view mode, collection list, episode-history total (`episodesWatched`) and `counts` from `LibraryRepository`; `counts == null` is the only initial-loading signal. Search matches all titles, studios and genres. `clearFilters()` clears status, search and favourites-only but keeps sort. `toggleViewMode()` toggles an in-memory grid flag (not persisted). `incrementEpisode(animeId)` logs +1.
- **Supported statuses** (the only real values in `TrackingStatus`): Watching, Planning, Completed, On hold, Dropped. There is no Paused status and none was invented.
- **Previous screen structure**: `AppBackground` + one `LazyVerticalGrid`; editorial header with view toggle, three summary stat tiles, search/sort tools, status/favourites filter pills, a list-mode-only in-progress feature card for the first Watching title, then either grid cells or a single full-span list item.
- **Legacy Library issues corrected in Library only:**
  - **UI-04 - List mode was not lazy.** The list branch was a single full-span `item(key = "lib_list_card")` wrapping one `GlassSurface` + `Column { listItems.forEachIndexed { ... } }`, composing every row at once. Rows also used initials tiles with a gradient brush instead of real poster artwork.
  - **Glass in content.** The list rows were wrapped in `GlassSurface`, filter/tool pills used legacy glass/tonal surfaces, and the Collections entry reused the shared glass `AniActionRow`. Library content is supposed to be solid under the Gilded Night rule.
  - **UI-13 - Oversized glass empty state.** The empty library/filter state used the shared `EmptyStateView` (large glass card, 64dp emblem, 30dp vertical padding) placed as a full-span grid item with extra top padding.
  - **Status navigation had no real counts.** Filters were pills without per-status counts; the only real numbers were the three summary tiles.
  - **Accessibility gaps.** Several decorative/toggle icons had unclear or repeated accessible labels, the view toggle was an unlabelled icon button, and the old list rows were not individually keyed lazy items.
  - **Redundant/decorative summary tiles** consumed vertical space above the artwork; the redesign keeps only a compact subtitle line with the same real totals.

---

## 2. Existing functionality and data flow (preserved)

`LibraryScreen(onOpenAnime, onOpenDiscover, onOpenCollections, viewModel = hiltViewModel())` keeps its exact signature and route call site. No ViewModel, repository, Room, domain model, navigation, Gradle or dependency file was changed.

- **State in**: `state.counts` (`total`, `watching`, `completed`, `planning`, `onHold`, `dropped`, `favourites`), `state.episodesWatched`, `state.query` (`status`, `search`, `favouritesOnly`, `sort`), `state.items`, `state.isGridView`, `state.collections`.
- **Actions out**: `updateSearch`, `selectSort` (all `LibrarySort.entries`), `selectStatus`, `toggleFavouritesOnly`, `clearFilters`, `toggleViewMode`, `incrementEpisode`, plus `onOpenAnime(id)`, `onOpenDiscover()`, `onOpenCollections()`.
- **Loading semantics**: `counts == null` means the first repository emission has not arrived yet; the screen shows the header and a matching skeleton instead of flashing an empty state. There is no invented error UI because the ViewModel exposes no error state for the library flow.
- **Feature card behavior**: in list mode only, the first Watching item is shown in the in-progress feature card and excluded from the list rows below it. Grid mode shows all items exactly once. The Collections entry is always last and opens the existing Collections destination.
- **Empty states**: an empty library offers `Discover anime` -> `onOpenDiscover()`; filtered empty states (search, favourites, each status) offer `Clear filters` -> `viewModel.clearFilters()`. Unfiltered non-zero fallback uses neutral copy with Clear filters.
- **Episode logging**: every row, grid cell and the feature card calls the same `viewModel.incrementEpisode(anime.id)`; no local progress math or optimistic mutation was added.

---

## 3. Design and layout decisions

- **Root**: `AniScreenScaffold(artworkUrl = first library poster)` + one root `LazyVerticalGrid`. Grid mode uses `gridCellsFor(appearance, dims)` (column count and poster aspect from user prefs); list mode uses `GridCells.Fixed(1)` so header, controls, feature card, rows and collections share one lazy scroll container. `statusBarsPadding()` + `imePadding()` on the grid; content padding `start/end = spacing.screenHorizontal`, `top = 4.dp`, `bottom = LocalAniInsets.current.contentBottom` (no duplicate navigation-bar padding).
- **Header**: compact `AniScreenHeader("My Library", subtitle = librarySubtitle(counts, episodesWatched), statusBarsPadding = false, applyHorizontalPadding = false)` with a 48dp solid raised circular view-mode toggle as the trailing control (`LibraryViewModeButton`, `Icons.AutoMirrored.Rounded.ViewList` / `Icons.Rounded.GridView`, content description "Switch to list view"/"Switch to grid view", Role.Button, press scale). Subtitle is `N titles · M episodes watched` (singular/plural, negative clamp) or an empty-library line; hidden while `counts == null`.
- **Search and sort**: solid raised pill field (`LibrarySearchField`) with search icon, placeholder `Filter by title, studio or genre…`, 48dp clear button, gold border when focused or non-empty, IME Search action hiding the keyboard, and an embedded 48dp sort button (`LibrarySortButton`, Tune icon, content description "Sort, <label>") opening a `DropdownMenu` on `contentSurfaceRaised` listing all `LibrarySort.entries` with a gold check on the active sort.
- **Status navigation**: horizontally scrollable solid pill track (`LibraryStatusSelector`) with All + Watching + Planning + Completed + On hold + Dropped, labels and real counts from `libraryStatusTabs(counts)` (null counts while loading). Selected tab is solid gold with `onPrimary` text, `Role.Tab` + selected semantics, 48dp minimum height. All is selected when `status == null && !favouritesOnly`; tapping All while favourites-only clears favourites via `toggleFavouritesOnly()` and selects no status, matching the old All chip behavior. Status taps call `selectStatus(status)`.
- **Second control row**: Favourites chip with real `counts.favourites` and a selected-state heart; a Clear filters chip appears only when `isLibraryFiltered(query)` (search, status or favourites; sort alone does not count) and calls `clearFilters()`. Both 48dp with press scale.
- **Results header**: shown only when items are non-empty; heading from `libraryCollectionHeading(query)` ("All titles", status label, "Favourites", "Status favourites", "Search results") with heading semantics, plus a solid count pill from `libraryCollectionCount(visible, total, filtered)` ("N titles" or "N of M").
- **Feature card (list mode only)**: solid raised card with gold IN PROGRESS label, optional rating pill (personal rating first, then anime average), `LogEpisodeButton` (1 Ep) when a next episode exists, real 88x132dp `AniListPosterImage`, title, uppercase season/year/genre meta, studio + "Next Ep NN" or "Final episode logged" line, `SegmentProgressBar` and `current / total` label. Whole card opens details; the +1 button logs an episode.
- **Grid cells**: solid `aniContentSurface` cards with real `AniListPosterImage` at the user's poster aspect ratio, favourite heart (top-start), average-rating `RatingBadge` (top-end), `StatusBadge` (bottom-start), 2-line title, status-tinted `AniProgressBar`, status dot + `EP n / total` or `EP n` / status label, and a 48dp gradient `+1` button with per-title content description. Status colour uses `adaptiveStatusColor`.
- **List rows**: now separate keyed full-span lazy items instead of one non-lazy column. Each row is a solid surface with a real poster thumbnail (56dp wide at the user's aspect ratio), `StatusBadge`/favourite/rating cues, 2-line title, studio · first genre meta, episode/status line, progress bar and 48dp `+1` button. Every item uses the stable key `libraryItemKey(anime) = "lib_<animeId>"`; the feature card uses `"lib_feature"`, header/controls/empty/collections have fixed keys.
- **Loading**: while `counts == null`, the real header renders with no subtitle/toggle, followed by `LibrarySkeleton` (mirrors search field, status track, chips, heading, list-or-grid placeholders and collections row using the shared shimmer and tonal bones, no nested lazy grid, no glass; respects current view mode, column prefs and aspect ratio).
- **Empty states**: compact solid raised card with gold icon medallion (Bookmarks for Discover, Tune for Clear filters), centered title (heading semantics), message and `AniPrimaryButton`; status-aware copy from pure helpers; returns null while loading.
- **Collections**: local solid `LibraryCollectionsRow` (gold Bookmarks medallion, real title/subtitle from `collectionsSummary(state.collections)`, chevron, 64dp minimum, press scale) replacing the shared glass `AniActionRow`.
- **Glass restraint**: no `AniGlassSurface`, `AniPoster`, `EmptyState`, `AniActionRow` or gradient initials tile remains in `LibraryScreen.kt`. Only palette, shape, typography, spacing tokens, `aniContentSurface` and existing shared badges/buttons/progress components are used.

---

## 4. Files modified / added

| File | Change |
| --- | --- |
| `app/src/main/java/app/anibasic/android/ui/screens/library/LibraryScreen.kt` | Rewritten Library composables (solid Gilded Night layout, lazy list rows, status counts, empty states, feature card, grid/list cells, collections row, skeleton hookup). Same public signature. |
| `app/src/main/java/app/anibasic/android/ui/screens/library/LibraryPresentation.kt` | **New.** Compose-free copy and formatting helpers/constants (title, search hint, empty-state copy, status order/tabs, subtitle, filter flag, empty state, collection heading/count, item key, progress/episode labels, metadata, feature-card helpers, collections summary). |
| `app/src/main/java/app/anibasic/android/ui/components/Skeletons.kt` | `LibrarySkeleton` only rewritten to mirror the new layout with a new signature `(modifier, isGridView = false, gridColumns = 2, aspectRatio = 0.67f)`; all other skeletons (including `SearchSkeleton`) untouched. |
| `app/src/test/java/app/anibasic/android/ui/screens/library/LibraryPresentationTest.kt` | **New.** 17 JVM unit tests for the pure Library presentation rules. |
| `PHASE_3C_VALIDATION.md` | **New.** This validation record. |
| `PROGRESS.md` | Phase 3C entry added. |
| `docs/GILDED_NIGHT_DESIGN_SYSTEM.md` | §15 Library pattern added; §14 status/limitations updated. |

No other tracked file was changed. Pre-existing untracked files/folders (`.impeccable/`, `.opencode/`, root prompt/roadmap/product/audit docs, `artifacts/`, `uploads/`, `releases/v2.1.0`…`v2.7.5`) were left untouched.

---

## 5. Functionality preserved

- Search query typing/clear and IME Search keyboard dismissal -> `viewModel.updateSearch`.
- Sort menu with every `LibrarySort.entries` option -> `viewModel.selectSort`.
- Status filtering for all five real `TrackingStatus` values plus All -> `viewModel.selectStatus`.
- Favourites-only toggle with real count -> `viewModel.toggleFavouritesOnly`.
- Clear filters chip/empty-state action -> `viewModel.clearFilters` (sort retained by ViewModel).
- Grid/list toggle -> `viewModel.toggleViewMode`; grid column count and poster aspect follow `LocalAppearanceSettings` / `LocalAppDimensions`.
- Opening a title -> `onOpenAnime(anime.id)` from cards and rows; +1 logging -> `viewModel.incrementEpisode(anime.id)`.
- Feature card remains list-mode-only for the first Watching title and excluded from list rows; grid shows every item.
- Collections row at the end with the same saved-collection title/subtitle summary; opens `onOpenCollections()`.
- Empty library -> `onOpenDiscover()`; filtered empty -> Clear filters.
- Backdrop still uses the first library title's poster via `rememberAniListPosterUrl`; loading still keyed off `counts == null`.
- No tracking, data, sync, Room, route, dependency or version behavior touched.

---

## 6. Tests added / coverage

Final run: **38 suites, 299 tests, 0 failures, 0 errors, 0 skipped** (Phase 3B baseline: 37 suites, 282 tests; +1 suite, +17 tests). All pre-existing tests, including Library ViewModel/UseCase tests and `SearchPresentationTest`, pass unchanged.

New `LibraryPresentationTest` (17 tests):

1. status tabs include every supported status in order with real counts (All, Watching, Planning, Completed, On hold, Dropped; no Paused; count of statuses equals `TrackingStatus.entries.size`)
2. status tabs keep null counts while loading
3. subtitle hidden while loading; real totals, singular/plural and negative clamp
4. empty-library state offers the real Discover action; loading returns null
5. search empty state quotes trimmed query and maps to Clear filters
6. favourites empty states distinguish status vs favourites-only
7. each empty status has unique title/message and Clear filters action
8. unfiltered non-zero empty state falls back to neutral copy
9. collection heading reflects status/favourites/search priority
10. collection count is real, singular/plural, clamps negatives, and uses "N of M" when filtered
11. filters flag ignores sort and blank search; reacts to search/status/favourites
12. lazy keys derive from persisted anime id (`lib_<id>`)
13. progress and episode labels use tracked totals with anime episode fallback, unknown totals, and untouched/planning titles
14. row meta joins first non-blank studio and genre with a clean middot; feature meta formats season/year/genre uppercased
15. feature card helpers follow real progress (next episode vs final episode, rating fallback, segment clamp 6..24, "4 / ?")
16. collections summary uses real saved names: empty copy, 1 shelf, 2 shelves, "A, B, C +2 more"
17. copy hygiene: generated copy contains no mojibake sequences (`U+00C2`, `U+00E2 U+20AC`, `U+FFFD`)

Not covered by JVM tests (needs Compose UI/instrumentation or device): actual lazy composition counts, Compose semantics tree output, visual hierarchy, color contrast on rendered pixels, gestures/press feedback, keyboard/IME overlap, and runtime image loading.

---

## 7. Test / lint / build results

Toolchain (approved temp paths; host default Java not used):

- `JAVA_HOME=C:\Users\SONU\AppData\Local\Temp\opencode\jdk17\jdk-17.0.21.1+2`
- `ANDROID_HOME=C:\Users\SONU\AppData\Local\Temp\opencode\android-sdk` (`ANDROID_SDK_ROOT` set to the same path)

| # | Command | Result |
| --- | --- | --- |
| 1 | `:app:compileDebugKotlin` (first compile) | Failed with 1 error: `@Composable invocations can only happen from the context of a @Composable function` at `LibraryScreen.kt:236` (`remember` inside the `LazyVerticalGrid` DSL). Fixed by hoisting `emptyState` into the screen composable body. Recompiled clean; also fixed the only new warning (deprecated `Icons.Rounded.ViewList` -> `Icons.AutoMirrored.Rounded.ViewList`) and removed unused imports. |
| 2 | `:app:testDebugUnitTest` (first run) | 299 tests, 1 failed: `row meta joins studio and genre with a clean middot` (helper skipped the first blank studio instead of finding the first non-blank one; helper made blank-tolerant and trims values). Test expectation for `libraryFeatureMeta` uppercasing also corrected. |
| 3 | `:app:testDebugUnitTest` (final code) | **BUILD SUCCESSFUL** in 20s, exit 0; 38 suites, 299 tests, 0 failures, 0 errors, 0 skipped. |
| 4 | `:app:lintDebug :app:assembleDebug -x exportVersionedDebugApk` | **BUILD SUCCESSFUL** in 1m 01s, exit 0. Lint report: 39 issues - 38 warnings + 1 hint + 0 errors (identical to baseline; all dependency/version notices; zero issues in `screens/library/` or `Skeletons.kt`). Debug APK rebuilt. |
| 5 | `git diff --check` | exit 0; only Git's informational LF -> CRLF notice for `LibraryScreen.kt`. |

Debug APK: `app/build/outputs/apk/debug/app-debug.apk` (24,868,870 bytes, 2026-12-25 20:56:48). `releases/v2.7.5/AniBasic-2.7.5-debug.apk` remains the existing 23,662,532-byte file dated 2026-12-24 21:16:56 and was not modified. `-x exportVersionedDebugApk` only bypasses the release export guard while that versioned APK exists (AGENTS.md rule). No version bump.

---

## 8. Performance and accessibility considerations

Performance (static reasoning, not runtime-measured):

- **One lazy container for all modes**: list mode no longer composes every row up front (fixes UI-04); rows and grid cells are keyed lazy items so scrolling only composes visible content and updates reuse stable keys (`lib_<animeId>`).
- **Stable item content types/keys**: fixed keys for header, search, statuses, results header, feature, empty, collections; per-anime keys derived from the persisted local `anime.id`. `itemsIndexed`/`items` use key lambdas, so filtering/sorting reuses compositions.
- **Reduced eager work**: helper results for progress/labels/meta are `remember`-ed per item; the header subtitle/tabs are computed from `counts`; image requests stay inside existing `AniListPosterImage` with explicit size hints (300x440 feature, 320x480 grid cells) and no new image library.
- **No nested lazy containers** (skeleton uses plain rows for placeholders), no blur/glass added, no per-frame custom drawing beyond existing progress bars/badges.
- **Backdrop** still loads only the first library title's poster and reuses the remembered URL.

Accessibility (static review, not TalkBack-tested):

- View-mode toggle, sort button, clear-search button, +1 buttons, tabs, chips, feature card, rows, grid cells, empty action and collections row are at least 48dp touch targets with `Role.Button`/`Role.Tab`, merged or explicit `contentDescription`s and `onClickLabel`s where the visible content is ambiguous.
- Status tabs expose `Role.Tab` and `selected`; Favourites chip exposes `selected`; collection and empty-state titles use heading semantics.
- Favourite heart icon on grid posters has content description "Favourite"; poster images use the preferred title; decorative icons are `contentDescription = null`.
- Text uses theme typography with explicit `maxLines` and ellipsis so large font scale truncates gracefully rather than overlapping; colors come from theme roles (`onSurface`, `onSurfaceVariant`, `onPrimary`, primary gold) rather than hardcoded values.
- Remaining limitation: no merged semantic label for the whole grid cell/row (TalkBack reads child nodes in order); not verified on device.

---

## 9. Git diff summary

Base: branch `anibasic-gilded-night-ui` at HEAD `1b81324be9e8a2d5aa25d8df99f3622d595084f6` (`feat(ui): redesign Search screen with Gilded Night`).

Tracked diff at validation close (`git diff --stat`): **4 files changed, 1097 insertions(+), 581 deletions(-)**:

- `app/src/main/java/app/anibasic/android/ui/components/Skeletons.kt`: +104 / -37; only `LibrarySkeleton` changed. No other skeleton touched.
- `app/src/main/java/app/anibasic/android/ui/screens/library/LibraryScreen.kt`: +947 / -541 against the original 876-line file (new file 1303 lines); public signature unchanged.
- `PROGRESS.md`: +23 (Phase 3C entry).
- `docs/GILDED_NIGHT_DESIGN_SYSTEM.md`: +23 / -3 (§15 Library pattern, §14 status/limitations updates).

New untracked files added by Phase 3C (not counted in the tracked diff stat):

- `app/src/main/java/app/anibasic/android/ui/screens/library/LibraryPresentation.kt` (272 lines)
- `app/src/test/java/app/anibasic/android/ui/screens/library/LibraryPresentationTest.kt` (354 lines, 17 tests)
- `PHASE_3C_VALIDATION.md` (this file)

Pre-existing untracked files/folders remain as they were. No staging, commit, push, reset, clean, stash, version bump or release APK export was performed.

---

## 10. Runtime / device checks not performed

No emulator, physical device or Android Studio preview is available in this environment. The following were **not** observed at runtime and remain for owner/device review:

- Visual rendering of the Library in dark, AMOLED, light and custom-accent themes; light-mode contrast of gold/selected tabs and chips.
- Large font scale (e.g. 200%), display size changes, landscape, foldables and cutout/gesture-nav insets.
- Actual TalkBack traversal order/labels for tabs, cards, rows, feature card and empty state; keyboard/IME overlap with the search field.
- Real artwork loading, caching, failure/placeholder states and tabular poster aspect ratios across column prefs.
- Scroll position preservation when toggling grid/list, filtering, sorting, rotating, or returning from details; large-library scroll performance/memory.
- Press-scale motion and reduced-motion setting behavior.
- Fresh-install loading skeleton timing and the transition from skeleton to populated library.

---

## 11. Known limitations and follow-ups

- **Phase 3C is uncommitted** in the working tree on `anibasic-gilded-night-ui` at HEAD `1b81324be9e8a2d5aa25d8df99f3622d595084f6` awaiting owner review; no push.
- **Device QA pending** for all items in §10; an instrumented/Compose UI test for lazy list composition and semantics would be the next test addition.
- **Shared components** (`AniActionRow`, `AniPoster`, `EmptyStateView`, `GlassSurface`) still exist and are used by other screens; only Library stopped using them. Global cleanup is out of scope.
- **Skeleton accuracy** for list mode uses three fixed row placeholders and a feature-card block; it does not vary with item count (deliberate, no fake data).
- **In-memory view mode**: grid/list choice is still not persisted across process death (pre-existing ViewModel behavior, unchanged).
- **Error state**: `LibraryUiState` exposes no error channel, so no retry UI exists (pre-existing behavior, not invented).
- `libraries`/release guard: a plain `:app:assembleDebug` is blocked by the existing `releases/v2.7.5/AniBasic-2.7.5-debug.apk` until the version is bumped; validation used `-x exportVersionedDebugApk`.
- **Next phase** (not started): remaining screen redesigns (Calendar, Profile, etc.) and shared-component migration per the roadmap; no Phase 3D work was done here.

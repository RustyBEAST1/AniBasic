# AniBasic Gilded Night — Phase 3B Validation

> Validation of Phase 3B (Search screen redesign) on branch `anibasic-gilded-night-ui`, base checkpoint `a443d23775f1acfee2a43385b502be44b21669ce` (Phase 3A).
> Date: 2026-12-25. Validated scope: `ui/screens/search/SearchScreen.kt` (rewritten), `ui/screens/search/SearchPresentation.kt` (new), `ui/components/Skeletons.kt` (`SearchSkeleton` only), `ui/screens/search/SearchPresentationTest.kt` (new), documentation. No commit or push was made; version and `releases/` are untouched.

---

## 1. Audit findings (before redesign)

Static audit of `SearchScreen.kt`, `SearchViewModel.kt`, `SearchFilters.kt`, `SearchViewModelTest.kt`, `SearchFiltersTest.kt`, navigation route wiring, shared components, skeletons and Gilded Night tokens confirmed:

- **Real behavior owned by `SearchViewModel`** (left untouched): 2-character minimum text search, 350 ms debounce, request cancellation and stale-response guards, provider selection (AniList, MyAnimeList, Kitsu), all filters, pagination (`loadNextPage` + guards), history add/remove/clear, type-ahead suggestions (history + curated genre fallback), provider genre lists, tracked-status lookup, and error mapping.
- **Real filters and sort** (unchanged, all exposed in the sheet): `genres` multi-select, `year` (Any + newest 40 of `SearchFilters.selectableYears`), `season` (Any + non-UNKNOWN seasons), `format` (Any + non-UNKNOWN formats), `airingStatus` (Any + non-UNKNOWN statuses), `minRating` (Any + 9.0/8.0/7.0/6.0/5.0), and `sort` (Best match, Most popular, Highest rated, Newest, Title A-Z). Providers other than AniList apply text search only; this was already true and is now stated in the UI.
- **Real browse categories** (previously private in the old screen): Top rated, Seasonal airing (current device season + AIRING + popularity), Popular movies, Upcoming. Rebuilt as real `SearchFilters` presets.
- **Legacy Search issues corrected in Search only:**
  - `SyncStatusChip` showed "Synced"/"Searching"/"Offline" derived only from loading/error state, not real connectivity — removed.
  - Placeholder mentioned genres and seasons for a title-only text field — corrected to `Search anime titles…`.
  - Old result rows used legacy glass surfaces and a list layout — replaced with solid artwork-first poster grid cards.
  - Category shortcuts used private hardcoded multi-colour tints and single-line truncated labels — replaced with two-column solid cards, Gilded Night gold icon medallions and 2-line label/subtitle.
  - Legacy `AniPill`/`Glass*`/`EmptyState`/`ErrorState` wrappers are no longer referenced by Search; no shared component outside Search/Skeletons was edited.

---

## 2. What changed

- **Layout**: root `AniScreenScaffold` + one `LazyVerticalGrid` using `gridCellsFor(appearance, dims)` (so the poster grid follows the user's existing grid/column and poster-aspect settings), `statusBarsPadding()`, `imePadding()`, and bottom content padding `LocalAniInsets.current.contentBottom` (no duplicate navigation-bar padding; the dock never covers the final result). Header, messages, results header and footer span all columns via `GridItemSpan(maxLineSpan)`.
- **Compact field-first header**: `AniScreenHeader` with title "Search" and an accurate subtitle; prominent solid raised `SearchField` with search icon, corrected placeholder, 48dp clear button, 48dp filter button with active-count badge, gold focus/active border, IME Search action and accessible labels. `ProviderSegmentedControl` preserves provider selection with `Role.Tab`/selected semantics.
- **Quick and active filters**: horizontal quick chips (All, curated genre chips, Movies) while a query or filters are active; every active `SearchFilters` field renders as an individually removable solid gold chip (genres one per chip, year, season, format, airing status, min rating, non-default sort) plus `Clear all`. Removal calls `viewModel.applyFilters(filters.withoutActiveFilter(id))`; toggle taps call the existing ViewModel `toggleGenre`/`clearGenreFilters`/`applyFilters` methods.
- **Idle start (real data only)**: compact guidance hint; real search history (up to 8, tap to search, per-item remove, clear all, all 48dp targets) only when history exists; four real browse category presets for AniList; provider/curated genre chips. No fabricated trending or history.
- **Results**: artwork-first cards with real `AniListPosterImage`, top-start `StatusBadge` when tracked, bottom-end `RatingBadge` when rated, 2-line title, real `metaLine()`, and up to two real genres in gold; stable lazy-grid keys from `Anime.searchResultKey()` (provider remote id → local id → trimmed title + year), matching the ViewModel's dedupe identity. Results header shows real count/next-page/provider summary, sort summary and provider filter caveat for non-AniList catalogs.
- **States**: searching heading + real loading message + updated `SearchSkeleton` (full-span heading/count/sort placeholders and 2-column tonal poster cards, shared shimmer clock, no glass); single-character notice; solid state card for error (Try again → `submitSearch()`) and empty results (title/message/action from pure helpers; Clear filters when filters are active). Error with existing results keeps the pagination footer retry.
- **Pagination preserved**: footer keeps `LaunchedEffect(hasNextPage, page, errorMessage)` auto-load, loading-more skeleton pill, "Retry loading more" on error, manual "Load more results" and "That's everything we found" end state. ViewModel paging, dedupe and scroll-state behavior untouched.
- **Filter sheet**: solid raised sheet (`LocalAniSurfaces.current.contentSurfaceRaised`, `AniShapes.sheet`) with all existing sections and options, draft state applied only on Apply, Reset calling `clearFilters()`, sheet dismissal without side effects, provider note for non-AniList, active-count chip and `Show results (n)` label.
- **Keyboard**: keyboard hides on IME Search submit, suggestion/history selection, opening the filter sheet, Apply and Reset; clearing text leaves focus. `imePadding()` applied to the grid without changing global navigation/inset behavior.
- **Pure presentation helpers** (`SearchPresentation.kt`): `activeSearchFilters`, `SearchFilters.withoutActiveFilter`, `Anime.searchResultKey`, `searchBrowseCategories`, `searchResultSummary`, `searchSortSummary`, `searchLoadingMessage`, `searchEmptyTitle`, `searchEmptyMessage`, `searchEmptyActionLabel`, `searchProviderFilterNote`, `searchFilterSheetNote`, `searchFilterApplyLabel`, `searchActiveCountLabel`, plus copy constants and `QUICK_FILTER_GENRES`. Unicode escapes are used for curly quotes, ellipsis and separators.

---

## 3. Commands executed

Toolchain (approved temp paths; host default Java not used):

- `JAVA_HOME=C:\Users\SONU\AppData\Local\Temp\opencode\jdk17\jdk-17.0.21.1+2`
- `ANDROID_HOME=C:\Users\SONU\AppData\Local\Temp\opencode\android-sdk` (`ANDROID_SDK_ROOT` set to the same path; `compileSdk = 36`)

| # | Command (Gradle tasks) | Result |
| --- | --- | --- |
| 1 | `:app:compileDebugKotlin` (first compile of rewritten Search) | Failed with 4 unresolved references (`role`/`selected` semantics extensions) in `SearchScreen.kt`. Fixed by importing `androidx.compose.ui.semantics.role` and `selected`. |
| 2 | `:app:testDebugUnitTest` (after skeleton + tests) | **BUILD SUCCESSFUL** compile/test tasks, 1 failing assertion in the new test (`activeCount` counts the genre group as one field while chips list each genre). Test expectation corrected. |
| 3 | `:app:testDebugUnitTest` (final code) | **BUILD SUCCESSFUL** in 31s, exit 0; 37 suites, 282 tests. |
| 4 | `:app:lintDebug :app:assembleDebug -x exportVersionedDebugApk` | **BUILD SUCCESSFUL** in 1m 31s, exit 0; lint 39 issues (identical to baseline, none in changed files); debug APK rebuilt. |

APK produced: `app/build/outputs/apk/debug/app-debug.apk` (24,236,640 bytes, 2026-12-25 19:43:56). `releases/v2.7.5/AniBasic-2.7.5-debug.apk` remains the existing 23,662,532-byte file dated 2026-12-24 21:16:56 and was not modified. `-x exportVersionedDebugApk` only bypasses the release export guard while that versioned APK exists (AGENTS.md rule). No version bump.

---

## 4. Test results

Final run — **37 suites, 282 tests, 0 failures, 0 errors, 0 skipped** (Phase 3A baseline: 36 suites, 267 tests; +1 suite / +15 tests). All existing `SearchViewModelTest` (13 behavior tests) and `SearchFiltersTest` pass unchanged.

New `SearchPresentationTest` (15 tests):

- active filter chips cover every supported field with stable removable ids (and default/UNKNOWN produce none)
- `withoutActiveFilter` removes only the chosen field, preserves the rest; genre ids are case-insensitive; unknown ids are a no-op
- stable result keys use provider remote id per catalog, then local id, then trimmed title + year
- browse categories are the four real presets tied to the supplied season; every preset yields active removable chips
- result summary reflects count, next-page flag and provider; sort summary covers all five sorts
- loading message names provider and trimmed query or filters truthfully; empty copy adapts to query/filters and only offers Clear filters when filters are active
- provider filter sheet/results notes appear only for non-AniList catalogs; apply/count labels reflect draft count
- mojibake guard over all generated copy and chips

---

## 5. Lint results

`:app:lintDebug` — exit 0, **0 errors**, 38 warnings, 1 hint (39 issues total, identical to Phase 1/2/3A baseline). Parsed lint XML contains **no finding** in `SearchScreen.kt`, `SearchPresentation.kt`, `SearchPresentationTest.kt` or `Skeletons.kt`. The pre-existing findings remain the dependency/Gradle version notices in `gradle/libs.versions.toml` and the four untouched-screen findings in `AnimeDetailsScreen.kt`, `SettingsScreen.kt` and `TrailerPlayerScreen.kt`.

---

## 6. Build and repository result

- Final `:app:testDebugUnitTest`, `:app:lintDebug` and `:app:assembleDebug -x exportVersionedDebugApk` all succeed. Compile emits no new warning from `SearchScreen.kt`, `SearchPresentation.kt`, `SearchPresentationTest.kt` or `SearchSkeleton`.
- No changes to `SearchViewModel`, repositories, Room entities/DAOs, domain models, navigation routes/arguments, manifest, Gradle, resources or version. No new dependencies. `releases/` untouched.
- `git diff --check` is clean; mojibake scan over the four code/test files returned no matches.
- Working tree: modified `SearchScreen.kt` and `Skeletons.kt`; untracked new `SearchPresentation.kt`, `SearchPresentationTest.kt`, `PHASE_3B_VALIDATION.md` and documentation edits. All pre-existing untracked files/folders remain untouched. Branch `anibasic-gilded-night-ui`, HEAD `a443d23775f1acfee2a43385b502be44b21669ce`, no commit or push.

---

## 7. Requirements verification (static + unit tests)

| Check | Result | Evidence |
| --- | --- | --- |
| Search behavior preserved | Pass (static + existing tests) | `SearchViewModel` untouched; screen only calls existing methods `onQueryChange`, `submitSearch`, `loadNextPage`, `selectSuggestion`, `selectHistory`, `removeHistory`, `clearHistory`, `selectGenreSuggestion`, `toggleGenre`, `clearGenreFilters`, `applyFilters`, `clearFilters`, `selectProvider`. Existing 13 ViewModel tests pass. |
| Debounce, cancellation, stale guards | Pass (static) | No ViewModel/request code changed; UI never launches searches directly. |
| All real filters and sort available | Pass (static + unit tests) | Sheet exposes genres multi-select, year (40 newest + Any), season, format, airing status, min rating and all five sorts; active-chip helpers are unit-tested for every field. |
| Provider differences preserved | Pass (static + unit tests) | Provider selector maps `Provider.entries`; non-AniList filter caveats shown via tested copy; browse categories hidden for non-AniList (categories are AniList filter presets). |
| No invented data | Pass (static) | Idle state shows only `state.history`, `state.genreSuggestions`, `state.genres` and the four existing category presets; loading/empty/error copy is derived from real state. |
| Stable keys / lazy grid | Pass (static + unit tests) | `gridItems(key = { it.searchResultKey() })`; key precedence tested; pagination footer `LaunchedEffect` preserved. |
| Keyboard and insets | Pass (static, not device-verified) | `imePadding()` on root grid; `statusBarsPadding()`; bottom padding is `LocalAniInsets.current.contentBottom`; header passes `statusBarsPadding = false, applyHorizontalPadding = false` because the root grid applies them; keyboard hides on submit/selection/sheet actions. |
| Glass restraint | Pass (static) | Zero `AniGlassSurface` calls in `SearchScreen.kt`; content, chips, cards, state cards and sheet use solid `aniContentSurface`/`contentSurfaceRaised`; Phase 2 dock unchanged. |
| Empty/loading/error/retry | Pass (static + unit tests) | See §2; empty/error retry calls existing ViewModel methods; error-with-existing-results keeps footer retry (logic unchanged from prior screen). |
| Accessibility semantics (static) | Pass (static, no TalkBack) | Button roles on clear/filter/history/category/cards/footer actions; Tab roles + selected state on provider, toggle and filter chips; headings on section/state titles; 48dp minimum touch targets; text labels accompany colour. |
| Mojibake | Pass | Escapes used for non-ASCII copy; unit test guards `Â`, â and replacement chars. |
| Device visual / runtime | **Not verified** | No device, emulator or Android Studio preview in this environment. |

---

## 8. Remaining limitations and unverified items

- **No device, emulator or Android Studio preview** was available: runtime visuals, narrow-phone and landscape layout, large-font wrapping, keyboard/IME overlap behavior, TalkBack traversal, image loading/failure, reduced-motion shimmer behavior and frame-time performance were **not** observed. All checks are static, compile-level or unit-level only.
- The `SearchSkeleton` now expects the caller's horizontal padding (Search renders it inside its 20dp padded grid); any other future caller must account for that. Only `SearchScreen` calls it today.
- Error-with-existing-results retry remains in the pagination footer exactly as before (`hasNextPage && errorMessage != null`); an error on a later page with no next page has no dedicated retry control (pre-existing ViewModel/footer behavior, preserved rather than changed).
- `SyncStatusChip` was removed only from Search; the shared component (if used elsewhere) was not edited.
- Other Gilded Night screen redesigns (Phase 3C+) are not started. The release export guard remains in place; version bump is an owner decision.
- **Uncommitted:** Phase 3B changes remain in the working tree on `anibasic-gilded-night-ui` at HEAD `a443d23775f1acfee2a43385b502be44b21669ce`; no commit, push, version bump or release change was made.

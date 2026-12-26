# Phase 3N - Activity & Browse Gilded Night Redesign Validation

**Date:** 2026-12-26
**Branch:** `anibasic-gilded-night-ui`
**Baseline HEAD:** `a80feed4e1545470e0db6fc5b03b7e9d0ecba996` (Phase 3M checkpoint)
**Scope:** Activity (`activity`) and Browse (`browse?category={category}`) only - Gilded Night redesign, lazy flattened Activity timeline (M-06 scoped), stable Browse grid keys (M-07), `contentBottom` insets and spacing tokens (M-09 scoped), solid surfaces replacing legacy glass/`AniPoster`/`AniMetaChip`/`EmptyStateView`/`ErrorStateView` (M-10 scoped), single rating presentation, pure presentation helpers + focused tests. No commit, no push, no version bump, no APK export. Stopped before Phase 3O.

---

## 1. Initial branch, HEAD and working-tree state

- Branch `anibasic-gilded-night-ui`, HEAD `a80feed4e1545470e0db6fc5b03b7e9d0ecba996` (Phase 3M checkpoint); previous checkpoints intact: Phase 3G `92ded24`, Phase 3H `81df6e8`, Phase 3I `326e4ab`, Phase 3J `f82a45e`, Phase 3K `0590867`, Phase 3L `a8e1e4a`, Phase 3M `a80feed`.
- `git log -8 --oneline` at verification: `a80feed`, `a8e1e4a`, `0590867`, `f82a45e`, `326e4ab`, `81df6e8`, `92ded24`, `d75a829` - untouched.
- Version `2.7.5` / `versionCode 24` in `app/build.gradle.kts`; unchanged.
- Initial working tree (before Phase 3N edits): tracked tree clean; only pre-existing untracked files/directories (plan documents, `.impeccable/`, `.opencode/`, `artifacts/`, `uploads/`, `releases/v2.1.0`-`v2.7.5/`). Pre-existing untracked paths were not assumed to be Phase 3N work and were left untouched.
- Test baseline after Phase 3M: 57 suites / 519 tests / 0 failures / 0 errors / 0 skipped. Lint baseline: 0 errors / 37 warnings / 1 hint. Phase 3N adds 2 suites and 25 tests; lint totals are unchanged.
- Release artifact `releases/v2.7.5/AniBasic-2.7.5-debug.apk` SHA-256 `1E4A82725C64E16C508962DAD5A6C97C3BCF4BC680F392EB49FC6D5B7795CEFA` (23,662,532 bytes), verified unchanged after validation.
- Validation toolchain: JDK 17 and Android SDK at the approved temporary paths; Gradle wrapper run with `--console=plain`.

## 2. Exact Phase 3H Activity and Browse audit findings reviewed

Source: `PHASE_3H_REMAINING_SCREENS_AUDIT.md` sections 5.1 (Activity) and 5.2 (Browse), findings register, recommended phase table row 3N, data-flow table, shared-component table and test-status notes; read completely together with `PHASE_3M_VALIDATION.md`, `PROGRESS.md`, `docs/GILDED_NIGHT_DESIGN_SYSTEM.md`, `AniBasic_UI_Overhaul_Roadmap.md` and cross-checked against the actual Phase 3M source before editing.

Verified audit findings:

- **M-06 (Activity non-lazy day episodes) - fixed for Activity.** Audit: "episodes inside each Activity day card" are built with a non-lazy loop, so long histories create a very tall single day item. Evidence: old `TimelineDay` rendered `day.episodes.forEach { TimelineRow(...) }` inside one `item(key = "day_${day.date}")`.
- **M-07 (Browse grid keys include index) - fixed for Browse.** Audit §5.2 row 10 / register M-07: old `key = { index, anime -> "browse_${anime.id}_${anime.title}_$index" }` (`BrowseScreen.kt:257`) changes keys when sort/filter moves the same item.
- **M-09 (Browse hard-coded bottom clearance) - fixed for Browse.** Audit: Browse's grid used `start/end 20dp`, `bottom 44dp` with no `LocalAniInsets.current.contentBottom`; the header was fixed above the grid. Horizontal padding was also hard-coded rather than using the spacing token.
- **M-10 (legacy glass/floating surfaces) - fixed for Activity and Browse.** Audit §5.1 row 4 lists Activity's glass `AniCard`, `AniStatTile`, `AniMetaChip`, `EmptyStateView`, `ActivitySkeleton`; §5.2 row 4 lists Browse's `AniPill`, `AniPoster`, `AniMetaChip`, `ErrorStateView`, `EmptyStateView`, `GridSkeleton` and the glass floating sort trigger + `surfaceContainerHigh` dropdown.
- **M-03 (AniPill semantics) - checked for Browse.** Audit lists Browse among screens using `AniPill`; every `AniPill` in Browse is a genuine selectable filter (category, provider, genre, "All genres") with a real `selected` state, so `AniPill` (`Role.Tab` + selected) remains correct there. Every imperative action in Browse (Load more, Retry, empty/no-genre actions) uses `AniActionPill`. Activity has no `AniPill`.
- **L-01 / L-02 cross-cutting register - reviewed and found not to apply to Browse (discrepancy with the implementation prompt's Browse summary).**
  - The prompt's Browse list item "duplicated rating" does not match the audit: L-01 names only CollectionDetail and Recommendations. Source inspection confirmed old Browse's `AniPoster` rendered one `RatingBadge` plus `Anime.metaLine()` (`AniComponents.kt` format/year/episodes, never the score), so Browse never showed the rating twice. The redesigned card keeps one `RatingBadge` and a rating-free `browseMetaLine`, guarded by a test. No duplicate existed to remove and the actual rating is preserved.
  - The prompt's Browse list item "multiple accent-swatch implementations" matches audit L-02, whose affected screens are Settings (`AccentSwatch`, `SettingsScreen.kt:823`), Appearance (`AccentDot`, `AppearanceScreen.kt:558`) and NotificationSettings/Phase3Common (`AccentColorPicker`, `Phase3Common.kt:99`) - not Browse. Those were already consolidated onto shared `AniAccentSwatch`/`AccentColorPicker` in Phases 3K/3L, and Browse has no accent picker, swatch or accent-selection state in its screen or ViewModel. `AniAccentSwatch` reuse is therefore not applicable to Browse; no swatch was added or refactored.
  - The prompt's Browse list item "non-lazy lists" does not match the audit either: M-06 names Activity, NotificationSettings, CollectionDetail and Recommendations. Browse's categories/providers/genres were already `LazyRow`s and its results were already a `LazyVerticalGrid`; no potentially unbounded non-lazy collection was found in Browse. No new non-lazy list was introduced; nested rails and grid items now carry stable keys.
- **Activity event model:** the product's Activity is an episode-history/stats screen, not a generic multi-event feed. `ActivityItem` exposes only `animeId`, `animeTitle`, `episodeNumber`, `totalEpisodes`, `watchedAt` and `artworkUrl`, mapped in `LibraryRepositoryImpl.observeRecentActivity(limit = 400)` from the `episode_progress` join. There are no status-change, rating, collection or other event types, and Activity has no filters, refresh, pagination or clear-history actions in its ViewModel/screen; nothing was invented.
- **Not changed:** Activity/Browse ViewModels, repository contracts, domain models, provider integrations, navigation, Room, DataStore, DI, Gradle/dependencies, theme tokens and shared component sources.

## 3. Actual routes, source files, ViewModels and data flow inspected

- **Routes and navigation entry points (`AniBasicNav.kt`, unchanged):**
  - `activity` reached from Profile via `navigateTab`; dock remains visible because Activity has no own back affordance; `ActivityScreen(onOpenAnime, onOpenLibrary)`.
  - `browse?category={category}` (nullable String arg) reached from Discover category shortcuts with `BrowseCategory.name`; `BrowseScreen(initialCategory, onBack = { popBackStack() }, onOpenAnime = { navigate(...) })`; dock hidden.
- **Source files and composables inspected:**
  - Activity: `ui/screens/activity/ActivityScreen.kt` (old: `StatsOverviewCard`, `OverviewMetric`, `StatusMixCard`, `GenreCard`, `MonthlyCard`, `TimelineDay`, `TimelineRow`; status-mix colours from `StatusWatching`/`StatusCompleted`/`StatusPlanning`/`StatusOnHold`/`StatusDropped`), `ActivityViewModel.kt`, `AniScreenScaffold`, `AniScreenHeader`, `SectionHeading`, `AniProgressBar`, `RemoteArtwork`.
  - Browse: `ui/screens/browse/BrowseScreen.kt` (old: `BrowseFilterLabel`, `SortMenu`, `AniPill`, `AniPoster`, `GridSkeleton`, `AniMetaChip`, `EmptyStateView`, `ErrorStateView`, `AniActionPill`), `BrowseViewModel.kt`, `BrowseCategory`, `BrowseSort`, `BrowseUiState.visibleItems`.
- **ViewModels and UI-state ownership:**
  - `ActivityViewModel` (Hilt, unchanged): combines `LibraryRepository.observeRecentActivity(limit = 400)` and `observeLibrary(LibraryQuery())` into `ActivityUiState` (`isLoading`, `days`, `stats`, `hasTimeline`). Groups activity by local date into at most 16 days (newest first, episodes newest first per day), computes library counts, average rating, consecutive-day streak (starting today or yesterday), six calendar-month buckets, top 5 genres, and watch-time using the explicit 24-minute heuristic (`estimatedMinutesPerEpisode = 24`, `estimatedWatchHours = (episodesWatched * 24) / 60`). Empty condition used by the screen: `!isLoading && stats.librarySize == 0 && !hasTimeline`; no error state exists because the source is local Room flows only.
  - `BrowseViewModel` (Hilt, unchanged): reads `preferencesRepository.get().defaultCatalogProvider`, loads `animeRepository.genres(provider)`, and pages `trending`/`popular`/`seasonal` (current year/season). State: `provider`, `category`, `selectedGenre`, `sort`, `genres`, `items`, `page`, `hasNextPage`, `isLoading`, `isLoadingMore`, `errorMessage`; `visibleItems` filters case-insensitively by genre then sorts (feed order / rating desc / title A-Z / year desc). `loadNextPage()` guards loading/no-next-page/duplicate `activeRequestKey`; reset loads keep existing items until the first page resolves.
- **Repositories, use cases and data models:**
  - `LibraryRepository.observeRecentActivity(limit)` / `observeLibrary(query)`; `LibraryRepositoryImpl.observeRecentActivity` maps `episode_progress` join rows to `ActivityItem(Library.kt)`.
  - `AnimeRepository.genres(provider)`, `trending(provider, page)`, `popular(provider, page)`, `seasonal(provider, year, season, page)`; `Anime` model (`anilistId`, `malId`, `kitsuId`, `id`, `title`, `preferredTitle`, `sourceProvider`, `genres`, `averageRating`, `releaseYear`, `episodeCount`, `format`, `remoteId(provider)`); `Provider`; `AnimeFormat`; `AnimeSeason`; `PreferencesRepository`.
- **Filtering, sorting and user actions:** Activity - none beyond row tap -> `onOpenAnime(item.animeId)` and empty action -> `onOpenLibrary`. Browse - categories `TRENDING`/`POPULAR`/`SEASONAL`, all `Provider` entries, provider genre list, genre toggle/clear, four `BrowseSort` options, previous/load-more pagination, retry, row tap -> `onOpenAnime(anime.id)`, `onBack`.
- **Existing shared components inspected:** `AniScreenScaffold`, `AniScreenHeader`, `SectionHeading` (heading semantics + horizontal token padding), `AniContentCard`, `AniEmptyState`, `AniErrorState`, `AniActionPill`, `AniPill` (min height 48dp, `Role.Tab` + selected), `AniProgressBar`, `RemoteArtwork`, `AniListPosterImage`, `RatingBadge`, `PosterCardSkeleton`, `SkeletonShimmer`, `SkeletonBone`, `SkeletonTile`, `gridCellsFor`, `formatRating`, `aniContentSurface`, `LocalAniInsets`, `LocalAniSurfaces`, `LocalAniWorld`, `LocalAppSpacing`, `LocalAppDimensions`, `AniSpacingScale`, `AniRadius`, `AniShapes`, `pressScale`.
- **Loading, empty, error and partial-data states:** Activity - initial loading (`ActivityViewModel` starts `isLoading = true`), empty history with "Open library", populated timeline, no-timeline hint when the library has titles but no recorded episodes, no error/partial state (local source). Browse - initial loading (`isLoading && items.isEmpty()`), initial error (`errorMessage != null && items.isEmpty()`) with retry, empty list with Refresh, "no genre on this page" with Clear genre, load-more `isLoadingMore` footer skeleton, footer error text + Retry, end-of-list copy; partial data = previous items retained while reset loading/error.
- **Tests and test infrastructure:** JUnit4 JVM unit tests under `app/src/test`; no Activity or Browse tests existed before Phase 3N; no Compose instrumented test sources/dependencies configured. Two new pure-helper suites were added (section 14).
- **Audit finding -> source location map:**

| Finding | Old source | New source |
|---|---|---|
| M-06 Activity eager day episodes | `ActivityScreen.kt` `TimelineDay` (`day.episodes.forEach`) | `ActivityPresentation.kt` `buildActivityTimelineEntries` + flat lazy `items` in `ActivityScreen.kt` |
| M-07 Browse index grid keys | `BrowseScreen.kt:257` `itemsIndexed` key | `BrowsePresentation.kt` `Anime.browseGridKey()` / `browseGridItems()` + `gridItems(key = { it.key })` |
| M-09 Browse 44dp/20dp padding, fixed header | `BrowseScreen.kt` grid `contentPadding` + header `Column` | `BrowseScreen.kt` single root grid with `statusBarsPadding()` + `contentBottom` + `screenHorizontal` |
| M-10 Activity legacy glass | `ActivityScreen.kt` `AniCard`/`AniStatTile`/`AniMetaChip`/`EmptyStateView`/`ActivitySkeleton` | solid `AniContentCard`/`ActivityMetricTile`/`AniEmptyState`/`ActivityLoadingSkeleton.kt` |
| M-10 Browse legacy glass/poster | `BrowseScreen.kt` `AniPoster`/`AniMetaChip`/`ErrorStateView`/`EmptyStateView`/`GridSkeleton`/floating sort | solid `BrowseResultCard`/`BrowseCountChip`/`AniErrorState`/`AniEmptyState`/`BrowseSkeleton.kt`/solid sort trigger |
| L-01 rating repeat | n/a in Browse (CollectionDetail/Recommendations only) | single `RatingBadge` + rating-free `browseMetaLine`, test-guarded |
| L-02 accent swatch consolidation | n/a in Browse (Settings/Appearance/NotificationSettings, done 3K/3L) | no Browse accent control exists; documented, none added |

## 4. Activity redesign details

- `AniScreenScaffold` + one `LazyColumn` with `top = 4.dp` and `bottom = LocalAniInsets.current.contentBottom`; unchanged header title/subtitle ("Your episode history" / "Every number here is derived from episode progress stored on this device.") via `AniScreenHeader`.
- **Overview:** raised solid `AniContentCard` with the 116dp Canvas completion ring (track `onSurface 10%`, sweep gradient from primary through `LocalAniWorld.current.accentSecondary`; keeps `"Overall completion N percent"` semantics), three real metrics (Episodes, Hours, Completed), the `≈ <watch time> tracked · <streak> streak` summary and the explicit "Watch time estimated at 24 min per episode" note; below it three solid `ActivityMetricTile`s for Watching, Avg rating (`formatRating` or `—`) and Day streak.
- **Status mix ("Where your titles sit"):** shown only when `librarySize > 0`; solid card with a proportional segmented bar and a wrapping `FlowRow` legend (status colour dot + label + real count); zero segments omitted in canonical Watching/Completed/Planning/On hold/Dropped order; existing `Status*` colours preserved and counts are visible text (not colour alone).
- **Genres ("Genres you gravitate to"):** shown only when `topGenres` is non-empty; solid card using shared `AniProgressBar` normalised against the leading genre, leading bar in primary, others at 55% alpha, real right-aligned counts.
- **Monthly ("Last six months"):** shown only when `episodesWatched > 0`; solid card with six real month buckets, bars scaled to the busiest month (zero months at the `0.04f` stub, non-zero minimum `0.12f`, latest month in primary), real counts/labels and the timestamp footnote.
- **Timeline ("Recently logged"):** existing `SectionHeading` copy and the "Episodes you log from now on will appear here, newest first." hint when `!hasTimeline`; flat lazy day headers (label with `heading()` semantics + hairline + "N ep") and solid clickable `AniContentCard` rows with 58x82 real `RemoteArtwork`, gold episode label ("Episode N / total" or "Episode N"), 2-line title, and `<day label> · HH:mm` computed from the real `watchedAt`. Rows expose `Role.Button`, press-scale and click label `"Open <title>"` -> `onOpenAnime(animeId)`.
- **Loading:** screen-local `ActivityLoadingSkeleton` using shared `SkeletonShimmer`/`SkeletonBone`/`SkeletonTile`, sketching the overview card, three metric tiles, section card and timeline rows with real spacing tokens; no fabricated data.
- **Empty:** solid `AniEmptyState` with `Icons.Rounded.History`, existing title/message and the single "Open library" action wired to `onOpenLibrary`.
- No legacy `AniCard`, `AniStatTile`, `AniMetaChip`, `EmptyStateView` or shared `ActivitySkeleton` remains in Activity. No mock counts, streaks, genres, months, artwork or error states were added.

## 5. Browse redesign details

- **Layout/header:** `AniScreenScaffold` + a single scrolling `LazyVerticalGrid` (`gridCellsFor(appearance, dims)`, `dims.posterAspectRatio`). `AniScreenHeader(title = state.category.label, onBack, statusBarsPadding = false, applyHorizontalPadding = false, trailing = BrowseCountChip)` scrolls as a full-span item; `BrowseCountChip` is a solid `aniContentSurface(shape = AniShapes.pill, raised = false)` showing the existing `"<count>[+] titles"` text via `browseResultCountLabel`.
- **Filter rails:** nested `LazyRow`s for categories (`browse_category_<name>`), providers (`browse_provider_<name>`) and genres (`browse_genre_all`, `browse_genre_<lowercase>`, only when `state.genres` is non-empty) use `AniPill` for selection (`Role.Tab`, 48dp min height). "Catalog" and "Genre" labels use `BrowseFilterLabel` (titleMedium bold + `heading()`, unchanged). Genre selection uses case-insensitive `browseGenreMatches`; "All genres" is selected when `selectedGenre == null` and calls `viewModel.selectGenre(state.selectedGenre)` (clears the active filter); tapping a genre keeps the existing ViewModel toggle behavior.
- **Sort row:** context label uses `browseResultsContextLabel(selectedGenre)` ("Showing <genre>" / "Sorted by"); `SortMenu` trigger is now a solid pill via `aniContentSurface(shape = AniShapes.pill, raised = false)` keeping the 48dp min height, press-scale, `Role.Button`, primary current-sort label and "Change sort order" chevron description. Its `DropdownMenu` uses `LocalAniSurfaces.current.contentSurfaceRaised` instead of `surfaceContainerHigh`, with the same four real `BrowseSort` options, check mark on the current sort and `viewModel.selectSort` callback.
- **Result cards:** `BrowseResultCard` is a solid `AniContentCard` (`raised = false`, `AniSpacingScale.space2` padding) with press-scale and one click target (`Role.Button`, click label `"Open <title>"` -> `onOpenAnime(anime.id)`). Inside: an aspect-ratio rounded artwork box (`surfaceVariant` placeholder) with `AniListPosterImage(320x480, contentDescription = null)` (decorative, card title labels the item) and one `RatingBadge` at bottom-end only when `averageRating != null`; 2-line title; `browseMetaLine(anime)` (format/year/episodes via `Anime.metaLine()`, rating excluded); `browseGenreLine(anime)` (first two genres joined with `·`, primary colour). No `AniPoster`, glass rim, scrim gradients, rank, favourite or status badges were carried over.
- **States:** `browseInitialLoading`/`browseInitialError` apply only while `items` is empty, matching the old rules (loading a new category/provider keeps current items visible; errors with items go to the footer).
  - Initial loading: screen-local `BrowseGridSkeleton` (shared `SkeletonShimmer` + two-column `PosterCardSkeleton` rows at `dims.posterAspectRatio`; no fake titles/counts).
  - Initial error: solid `AniErrorState(title = "Couldn't load this catalog", message = state.errorMessage.orEmpty(), onRetry = retry)` with the real mapped provider message.
  - Empty: `AniEmptyState(Icons.Rounded.Movie, "Nothing here yet", "This catalog returned no titles for <category>. Try another category or provider.", "Refresh" -> retry)`.
  - No genre: `AniEmptyState(Icons.Rounded.FilterList, "No <genre> titles on this page", "Clear the genre filter or load more results.", "Clear genre" -> selectGenre(selectedGenre))`.
  - Footer (same priority as before): 120x34 pill `SkeletonBone` while `isLoadingMore` -> solid `AniActionPill("Load more")` when `hasNextPage` -> real error text + `AniActionPill("Retry")` -> `browseFooterEndMessage` ("You've reached the end" / "End of loaded results").
- **Pagination:** the `snapshotFlow` effect keeps `gridState`, `visibleItems.size`, `hasNextPage` keys, `distinctUntilChanged`, `filter { it }` and `loadNextPage()`, using the tested predicate `browseShouldLoadNextPage(lastVisibleIndex, totalItems, threshold = 5)` = `totalItems > 0 && lastVisibleIndex >= 0 && lastVisibleIndex >= totalItems - max(threshold, 1)` (equivalent to the previous `total > 0 && lastVisible >= total - 5`).
- **Copy helpers:** visible copy lives in `BrowsePresentation.kt` constants/helpers and is pinned by tests; the empty message lowercases the category with `Locale.US` for deterministic tests ("This Season" -> "this season"), matching the previous wording.
- No legacy `AniPoster`, `AniMetaChip`, `ErrorStateView`, `EmptyStateView`, `GridSkeleton` or glass sort trigger remains in Browse. No mock titles, ratings, genres, counts, artwork or states were added.

## 6. Stable-key strategy and identity fallbacks

- **Activity keys (`ActivityPresentation.kt`):**
  - Day header: `activity_day_<LocalDate>` (e.g. `activity_day_2025-01-15`).
  - Episode row: `activity_ep_<animeId>_<episodeNumber>_<watchedAt>` derived from the real logged episode identity, independent of list position.
  - Duplicate exact identities: `buildActivityTimelineEntries` counts occurrences per base key and appends `_2`, `_3`, ... so the lazy list always has unique keys; deterministic for the same input. No new model ID or persistence field was created.
- **Browse keys (`BrowsePresentation.kt`):**
  - `Anime.browseGridKey()`: `browse_<sourceProvider lowercase>_<remoteId>` when `remoteId(sourceProvider)` is non-blank (AniList/MAL/Kitsu ids via `Anime.remoteId`), else `browse_local_<id>` when `id != 0`, else `browse_title_<trimmed lowercase title>_<releaseYear or 0>`. Mirrors Search's key rule and never includes index, title-with-id or sort position.
  - `browseGridItems(visibleItems)`: pairs each anime with a `BrowseGridItem(key, anime)`; identical fallback identities (rows with no ids, same title/year) receive deterministic `_2`, `_3`, ... suffixes via an occurrence map, so filter/sort reorder keeps each item's identity and the grid never receives duplicate keys.
  - The grid uses `remember(state.visibleItems) { browseGridItems(state.visibleItems) }` and `gridItems(items = gridEntries, key = { entry -> entry.key })`; nested rails use stable `browse_category_*` / `browse_provider_*` / `browse_genre_*` keys.
  - Tests: provider remote id per catalog, local-id/title-year fallbacks, key stability when sorting reorders the same items, and unique deterministic suffixes for identical fallback identities.

## 7. Bottom-inset correction

- **Before:** Browse wrapped a fixed `AniScreenHeader` `Column` above the grid; the grid used hard-coded `contentPadding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 44.dp)` and `AniScreenScaffold`, with no `LocalAniInsets.current.contentBottom`.
- **After:** the single root `LazyVerticalGrid` is the only scrolling container and owns all insets once: `Modifier.fillMaxSize().statusBarsPadding()`, `PaddingValues(start = spacing.screenHorizontal, end = spacing.screenHorizontal, top = 4.dp, bottom = LocalAniInsets.current.contentBottom)`, `horizontalArrangement = spacedBy(spacing.cardGap)`, `verticalArrangement = spacedBy(spacing.lg)`. `AniScreenHeader` is called with `statusBarsPadding = false` and `applyHorizontalPadding = false` so status-bar and horizontal insets are not applied twice. The final row/footer is padded by `contentBottom`, so the dock/navigation inset never covers the last result, and no extra `navigationBarsPadding()` was added.
- **Activity:** already used `LocalAniInsets.current.contentBottom`; kept, and manual 20dp/26dp horizontal/section paddings now use `LocalAppSpacing.current.screenHorizontal`/`sectionGap` (item-level `padding(horizontal = horizontal)` where the root list has no horizontal content padding).

## 8. Lazy rendering changes

- **Activity (M-06):** old `TimelineDay` composed every episode of a day eagerly inside one lazy item. Now `buildActivityTimelineEntries` flattens day groups into `DayHeader` and `Episode` entries emitted as top-level lazy `items`, so only visible headers/rows compose and the list recycles rows; the flattened list and its date/time labels are built once per `state.days` change via `remember(state.days)`, not per frame. The 400-item/16-day grouping stays in the ViewModel.
- **Browse:** category/provider/genre rails remain intentional nested horizontal `LazyRow`s; the result collection is the single `LazyVerticalGrid` and is the only vertical scroller. No potentially unbounded non-lazy collection exists in Browse source; no small bounded metadata group was converted unnecessarily.
- **Skeletons:** `ActivityLoadingSkeleton` and `BrowseGridSkeleton` are screen-local, reuse shared `SkeletonShimmer`/`SkeletonBone`/`SkeletonTile`/`PosterCardSkeleton`, and fabricate no data.
- No performance improvement is claimed beyond lazy composition, stable keys and avoiding per-frame grouping/formatting.

## 9. Duplicate rating correction

- The redesigned Browse card shows the rating exactly once via `RatingBadge` (only when `averageRating != null`); `browseMetaLine(anime)` returns only `Anime.metaLine()` (format, year, episodes), so the score cannot repeat in the metadata line.
- `BrowsePresentationTest.card metadata excludes the rating and the genre line keeps two genres` builds an anime with `averageRating = 9.1` and asserts the meta line contains TV/2023/28 eps and does not contain "9.1".
- As recorded in section 2, source inspection shows old Browse (`AniPoster`) rendered one badge plus a rating-free `Anime.metaLine()`, so Browse had no actual double-rating defect before Phase 3N (audit L-01 lists only CollectionDetail and Recommendations). The real rating source/value is preserved and the single-rating behavior is now pinned by a test.

## 10. Accent-swatch consolidation/reuse decisions

- Audit L-02 identified three accent-swatch implementations in Settings (`AccentSwatch`), Appearance (`AccentDot`) and shared `AccentColorPicker` (NotificationSettings/ProfileCustomize); Phases 3K/3L already moved those screens onto the shared `AniAccentSwatch`/`AccentColorPicker`.
- Browse never had an accent picker, accent swatch, custom accent option or accent-selection state in its screen or `BrowseViewModel`; nor did Activity. There was nothing to reuse `AniAccentSwatch` for, and adding an accent control would invent UI and state outside the audit, so none was added or refactored.
- Shared brand accents that Browse/Activity do use (theme primary, `LocalAniWorld.current.accentSecondary` for the Activity ring) were kept. No shared component source was modified.

## 11. Legacy glass-to-solid migration decisions

- **Activity:** glass `AniCard` -> solid `AniContentCard` (overview raised, section cards flat); `AniStatTile` -> local solid `ActivityMetricTile`; `AniMetaChip` -> plain `Text` labels ("N ep", gold episode label); `EmptyStateView` -> `AniEmptyState`; shared glass `ActivitySkeleton` -> local `ActivityLoadingSkeleton` with shared shimmer bones; the timeline row's ad-hoc padding/rounded click area -> solid `AniContentCard` with `pressScale` + `Role.Button` + click label.
- **Browse:** `AniPoster` -> solid `AniContentCard` card with `AniListPosterImage` + single `RatingBadge` + title/meta/genre line; `AniMetaChip` count -> solid `BrowseCountChip`; `ErrorStateView` -> `AniErrorState`; `EmptyStateView` -> `AniEmptyState` (Movie / FilterList); `GridSkeleton` -> local `BrowseGridSkeleton`; glass floating sort trigger -> solid `aniContentSurface` pill; `surfaceContainerHigh` dropdown -> `LocalAniSurfaces.current.contentSurfaceRaised`.
- **Selective glass retained:** no ordinary content row/card in Activity or Browse uses glass; the only Liquid Glass-related shared styles used are whatever `AniPill` unselected state itself uses (shared component, unchanged) and the intentional floating `DropdownMenu` surface. No shared component was changed and no other screen was migrated.

## 12. Functionality and navigation preserved

- **Activity:** `ActivityViewModel` untouched - 400-item activity limit, 16-day grouping, 24-minute-per-episode heuristic (explicitly labelled as an estimate), library counters, average rating, streak, six-month buckets and top-5 genres all come from the same state flow. Empty condition, section visibility rules, header copy, ring content description/status text labels and `onOpenAnime` (row tap) / `onOpenLibrary` (empty action) callbacks are unchanged; no error state or destructive/clear action was invented.
- **Browse:** `BrowseViewModel` untouched - `initialCategory` still applied via `LaunchedEffect(initialCategory)` -> `applyInitialCategory`, category/provider/genre/sort selection still delegated to `selectCategory`/`selectProvider`/`selectGenre`/`selectSort` (provider switch clears genre; genre re-tap toggles off), pagination still calls `loadNextPage()` with the same threshold trigger, retry still calls `retry()`, results still come from the real provider calls with de-duplicated page appends. `onBack`, `onOpenAnime(anime.id)`, category title, count chip text, filter labels, empty/no-genre/error/end copy and sort option labels/check-mark state are preserved.
- **Layout/interaction:** adaptive column count comes from `gridCellsFor(appearance, dims)` and `dims.posterAspectRatio`; rails remain horizontally scrollable; bottom clearance respects the shared content inset instead of 44dp.
- **Architecture:** no changes to repository, domain, navigation, Room, DataStore, DI, Gradle/dependencies, theme tokens/typography or shared components. Only Activity/Browse screen-specific files, tests and docs changed.

## 13. Shared components reused or changed

- **Reused unchanged:** `AniScreenScaffold`, `AniScreenHeader`, `SectionHeading`, `AniContentCard`, `AniEmptyState`, `AniErrorState`, `AniActionPill`, `AniPill`, `AniProgressBar`, `RemoteArtwork`, `AniListPosterImage`, `RatingBadge`, `PosterCardSkeleton`, `SkeletonShimmer`, `SkeletonBone`, `SkeletonTile`, `gridCellsFor`, `formatRating`, `aniContentSurface`, `Anime.metaLine()`, `pressScale`, and the theme/inset/surface/spacing/radius/shape/world tokens listed in section 3.
- **Changed:** none. No shared component source file was modified, so no shared-API compatibility tests were required. Screen-local additions are `ActivityPresentation.kt`, `ActivityLoadingSkeleton.kt`, `BrowsePresentation.kt` and `BrowseSkeleton.kt`.
- **New dependencies:** none.

## 14. Tests added and actual coverage

25 new JVM tests across 2 suites (JUnit4, no new test dependency, no shared fake/dependency changed). All helpers accept explicit `LocalDate`, `ZoneId` and `Locale` so results are deterministic regardless of machine clock/zone.

- **`ActivityPresentationTest` (14 tests):**
  - Day labels use Today, Yesterday and locale weekday-month-day; time label formats in the requested zone and locale (UTC vs Asia/Kolkata).
  - Episode label includes total only when known; day count uses "ep" and clamps negatives; episode key derives from identity, not position.
  - Timeline flattens day headers and episode rows in order with stable day/episode keys and time/day text; duplicate exact episodes receive unique deterministic occurrence suffixes; empty days produce no entries.
  - Watch time uses minutes under an hour, floored hours and zero; streak and overview summary keep the 24-minute estimate explicit; completion fraction/percent are clamped and handle an empty library; overview metrics expose real episode/hour/completed values.
  - Status mix drops zero segments and keeps canonical order; genre bars normalise against the leading count; month bars mark the latest month and keep zero months at zero.
- **`BrowsePresentationTest` (11 tests):**
  - Grid key prefers the provider remote id per catalog (AniList/MAL/Kitsu); falls back to local id then trimmed title + year; keys stay attached when filtering/sorting reorders items; identical fallback identities receive unique deterministic occurrence suffixes.
  - Result count label reflects count and whether more pages exist; results context label switches between genre and sort; genre selection matches case-insensitively and never when unselected.
  - Card metadata excludes the rating and the genre line keeps two genres; initial loading/error predicates only apply while the list is empty; empty/no-genre/footer copy preserves existing wording; pagination triggers near the end and stays idle for empty/short lists.
- **Focused run before full validation:** `.gradlew.bat :app:compileDebugKotlin :app:testDebugUnitTest --tests "app.anibasic.android.ui.screens.activity.*" --tests "app.anibasic.android.ui.screens.browse.*" --console=plain` passed (BUILD SUCCESSFUL in 20s).
- **Fresh full-suite result after the final edit:** `:app:testDebugUnitTest --rerun-tasks --console=plain` **BUILD SUCCESSFUL in 1m 16s** - **59 suites / 544 tests / 0 failures / 0 errors / 0 skipped** (baseline 57/519; +2 suites, +25 tests; XML reports `ActivityPresentationTest` 14 tests and `BrowsePresentationTest` 11 tests, all passing).
- JVM tests prove pure formatting/identity/state predicates with real models; they do not prove Compose runtime layout, lazy recycling, semantics or TalkBack behavior.

## 15. Actual test, lint and build results

Fresh runs after the final code edit (heading semantics on Activity day headers), each invoked independently (JDK 17 + Android SDK at approved temp paths, `--console=plain`):

- `:app:testDebugUnitTest --rerun-tasks --console=plain` - **BUILD SUCCESSFUL in 1m 16s**; **59 suites / 544 tests / 0 failures / 0 errors / 0 skipped** (baseline 57/519).
- `:app:lintDebug --rerun-tasks --console=plain` - **BUILD SUCCESSFUL in 1m 44s**; **0 errors / 37 warnings / 1 hint** (38 issues, baseline unchanged). Breakdown: `GradleDependency` 18, `NewerVersionAvailable` 16, `AndroidGradlePluginVersion` 1, `SetJavaScriptEnabled` 1, `UseKtx` 1, `AutoboxingStateCreation` 1. **Zero lint findings are located in any Activity or Browse file**, and no new finding was introduced; the remaining warnings are pre-existing dependency/tooling notices plus the pre-existing `SettingsDialogs.kt` `SetJavaScriptEnabled` warning.
- `:app:assembleDebug -x exportVersionedDebugApk --rerun-tasks --console=plain` - **BUILD SUCCESSFUL in 1m 07s**; debug APK `app/build/outputs/apk/debug/app-debug.apk` **23,973,828 bytes**, SHA-256 `5E3C384BD3D47E426048433B380F50FCB7C0191FAA841E403DC478E64DA0C611`. No versioned APK export was run.
- `git diff --check` - **exit 0** (only Git LF/CRLF advisory notices for the two rewritten tracked Kotlin files and the design-system doc).
- Build logs showed zero compile warnings referencing Activity or Browse files; no new dependency was added (`FlowRow` relies only on the existing `ExperimentalLayoutApi` opt-in).

## 16. Runtime QA limitations

- No device, emulator or `adb` was available in this environment: screen rendering, narrow-width/large-font layout, landscape/tablet/foldable layouts, cutout/status-bar insets combined with `contentBottom`, poster loading/failure, dark/AMOLED/colour-world themes, reduced motion, scroll/recycling behavior of the rebuilt lazy lists, dropdown placement and frame-time/memory behavior were not exercised.
- Compose UI/interaction tests remain unconfigured (no Compose test rule dependency added): lazy item recycling of the flattened Activity timeline, Browse grid key stability at runtime, nested rail scrolling, sort menu placement, click labels, heading/TalkBack announcements, touch target sizes and skeleton rendering are verified by source inspection and pure helper tests, not runtime instrumentation.
- Contrast/readability was not pixel-sampled; no performance measurement is claimed beyond flat lazy items with stable keys, stable grid identity and existing Coil sizing/caching.

## 17. Remaining issues

- **Runtime QA gap:** device/emulator visual, TalkBack, font-scale, landscape and Compose interaction tests remain for the owner/device pass (applies to the whole Gilded Night overhaul).
- **Activity label rule duplication:** `ActivityPresentation` recomputes Today/Yesterday/`EEE, MMM d` and `HH:mm` labels from real dates/timestamps to keep `ActivityViewModel` untouched; if the ViewModel's label rules/locale ever change, the presentation helper and its tests must follow. Defaults (`LocalDate.now()`, system zone/locale) match the ViewModel at composition time; a live time-zone change with no new state emission is not observed.
- **Activity timeline cap upstream:** the 400-item limit and 16-day grouping in `ActivityViewModel` are intentionally unchanged; flattening reduces composition cost, not the upstream data cap.
- **Browse header scrolls with content:** moving the header into the single lazy grid fixes the non-scrolling header/inset inconsistency (M-09) but the back control and category title scroll away with content, matching the Gilded Night single-grid catalog pattern; system/gesture back and `onBack` remain available.
- **Browse paging behavior inherited from the ViewModel:** category/provider resets do not clear existing items until the first page resolves (same as before; the screen shows existing items while loading), and a failed load-more while `hasNextPage` stays true shows "Load more" rather than the error row because the footer's existing priority order was preserved. No ViewModel contract was changed in Phase 3N.
- **Browse accent picker:** none exists in Browse and none was added (audit L-02 swatches were Settings/Appearance/NotificationSettings, already consolidated); a future catalog accent control would need its own design/state decision.
- **Other screens untouched:** TrailerPlayer, CreditInfoSheet polish, remaining legacy cleanup and other planned screens remain out of scope; pre-existing lint warnings/dependency notices remain.

## 18. Git and release integrity

- Branch `anibasic-gilded-night-ui`, HEAD `a80feed4e1545470e0db6fc5b03b7e9d0ecba996` (Phase 3M checkpoint); all previous commits untouched.
- All Phase 3N changes remain uncommitted for review; nothing was staged. Committed files were never modified outside Phase 3N scope.
- Tracked modifications are limited to `ActivityScreen.kt`, `BrowseScreen.kt`, `PROGRESS.md` and `docs/GILDED_NIGHT_DESIGN_SYSTEM.md`; new untracked files are limited to `ActivityPresentation.kt`, `ActivityLoadingSkeleton.kt`, `BrowsePresentation.kt`, `BrowseSkeleton.kt`, `ActivityPresentationTest.kt`, `BrowsePresentationTest.kt` and `PHASE_3N_VALIDATION.md`. Pre-existing untracked plan docs, `.impeccable/`, `.opencode/`, `artifacts/`, `uploads/` and `releases/v2.1.0`-`v2.7.5/` remain untouched.
- Version remains `2.7.5` / `versionCode 24`. No APK was exported; debug output exists only under `app/build/outputs/apk/debug/app-debug.apk`.
- Release artifact `releases/v2.7.5/AniBasic-2.7.5-debug.apk` SHA-256 remains `1E4A82725C64E16C508962DAD5A6C97C3BCF4BC680F392EB49FC6D5B7795CEFA` (23,662,532 bytes).
- No commit, no push, no version bump, no stash/reset/clean, no Phase 3O work. Stopped after Phase 3N awaiting owner review/approval.

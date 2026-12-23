# Loading, Skeletons & Image Caching

## Cinematic launch (`ui/components/CinematicLaunch.kt`, 1.3.0)
- `CinematicLaunchOverlay` plays once per cold start behind `LaunchGate`: deep charcoal -> warm ember light -> thin streak -> emblem and wordmark -> dissolve into Discover. It is an overlay above the already-composing `NavHost`, so data loading starts immediately and the overlay never blocks navigation.
- Duration is 1.65 s plus a 140 ms hold. With reduced motion enabled no animation clock starts: the overlay is a 320 ms still title card and finishes.
- There is no cat splash, cat loader or cat placeholder in the app; `AniCat.kt` and its splash gate were deleted in 1.3.0.

## Skeleton Loading System (`ui/components/Skeletons.kt`)
All major screens render layout-matched skeletons during initial/pagination loading; no screen shows a full-screen spinner and the 1.3.0 `InlineLoader` spinner was removed in 1.4.0 (it has no remaining call sites or definition):
- `SkeletonShimmer` + `LocalSkeletonSweep` - one shared shimmer clock per skeleton screen (see `PERFORMANCE.md`).
- `SkeletonBone`, `PosterCardSkeleton`, `PosterRailSkeleton`, `SectionHeadingSkeleton`
- `DiscoverSkeleton`, `SearchSkeleton`, `LibrarySkeleton`, `GridSkeleton`, `ListRowsSkeleton`, `DetailsSkeleton`, `CalendarSkeleton`, `ActivitySkeleton`, `ProfileSkeleton`

Bones use a neutral `surfaceVariant` base with a faint `onSurface` highlight (7.5% dark / 5% light) and switch to flat tonal blocks (starting no clock) when reduced motion is active. `SkeletonShimmer`, `SkeletonBone`, `SkeletonTile`, `PosterCardSkeleton`, `PosterRailSkeleton`, `SectionHeadingSkeleton`, `DiscoverSkeleton`, `DetailsSkeleton`, `GridSkeleton`, `ListRowsSkeleton`, `ProfileSkeleton`, `ActivitySkeleton` keep their roles. New in 1.4.0, every screen that previously used an inline spinner now shows bones shaped like the content that is about to arrive:

| Screen / block | Loading state (1.4.0) |
|---|---|
| Discover | `DiscoverSkeleton` - hero artwork block with title/meta/button bones, chip rail, Continue Watching card, poster rails (no spinner overlays). |
| Search | `SearchingBlock` = a quiet caption plus `SearchSkeleton` (floating result-row bones, 72x102 poster tile); pagination footer = a pill-shaped `SkeletonBone` inside the shared `SkeletonShimmer`; filter sheet has no loader. |
| Library | `LibrarySkeleton(columns)` - floating header panel, stat chips, search/sort row and a poster grid matching the chosen columns. |
| Details | `DetailsSkeleton` - hero and floating control/facts panels, chip bones; the related-anime rail shows three poster-shaped `SkeletonBone` cards (128dp wide, 0.70 aspect, title/meta bones) instead of a spinner row. |
| Calendar | `CalendarSkeleton` - header panel, view switcher, countdown panel and day/event rows; refresh indicator = a small pill bone. |
| Profile / Profile edit | `ProfileSkeleton` - identity card, stats panel and list rows; the sync status uses a small pill bone. |
| Collections / Collection detail / Recommendations / Notifications | `ListRowsSkeleton` (4-5 rows) for the list screens; `GridSkeleton` for collection detail. |
| Credit info sheet | `CreditProfileSkeleton` - heading bone, three text bones and poster bones in the profile block. |

Sizes and shapes of the bones follow the final layout (posters keep their 2:3 / configured aspect, rows keep their height), so lists do not jump or pop in when data arrives; real artwork then cross-fades in through Coil's crossfade and the existing `SkeletonTile` overlay.

## Blurred backdrop loading (`ui/components/CinematicBackdrop.kt`, 1.4.0)
- `loadBlurredBackdrop(context, url)` first checks `BackdropCache` (10-entry `LruCache<String, ImageBitmap>`); on a miss it runs on `Dispatchers.IO`: one Coil request sized `64x96` with `allowHardware(false)` (so a poster is never decoded at full resolution for the backdrop), then `blurBitmapForBackdrop` -> `BackdropMath.targetSize` -> `BackdropMath.blurArgb` (separable box blur, radius 7, 2 passes, alpha included) -> cache.
- `BackdropMemory` holds the most recent focused artwork URL and is updated by `LaunchedEffect`s on Discover (hero page focus), Details (poster), Library (first item) and Profile (banner/avatar). Screens that do not pass `artworkUrl` to `AniBackground` inherit that URL, so the blurred field carries over while navigating instead of flashing to a flat canvas.
- `CinematicBackdrop` reads the cached bitmap from state and cross-fades it in (520 ms, `0 ms` under reduced motion). If loading fails or no art is known yet, only the ambient glow / ink wash is drawn - there is no spinner, retry loop or repeated request; each URL is requested at most once per cache residency (failures are not cached, so a later navigation may retry once).
- When `LocalAniSurfaces.backdropAlpha <= 0` (Minimal style or the Solid background), `CinematicBackdrop` never issues a backdrop image request and draws nothing unless a glow is enabled, so those modes pay no backdrop cost.
- `RemoteArtwork`, `BetterPosterImage`, `SkeletonTile` and Coil's memory/disk caches are unchanged from 1.3.0; posters in the foreground are never blurred.

## Coil Image Caching (`AniBasicApplication.kt`)
- Configured `ImageLoaderFactory` with:
  - Memory cache: `20%` of available app memory.
  - Disk cache: `150 MB` at `cacheDir/coil_artwork_cache`.
  - Crossfade transitions and bounded request sizing (`480x720` for poster cards) to prevent memory bloat.
- `RemoteArtwork(url, modifier, contentDescription, contentScale, sizePx, markSize)` - remembered `ImageRequest` sized via `sizePx`, `artwork_fallback` as error/fallback painter and a `SkeletonTile` overlay while the first load is in flight.
- `BetterPosterImage` resolves a poster URL first; while resolving or loading it draws `SkeletonTile`, then applies the text/artwork fallback preference if no artwork is available.

## Lazy Loading & Pagination
- `DiscoverScreen` uses `rememberLazyGridState()` with `derivedStateOf` prefetching (`lastVisible >= total - 4`) to incrementally load the next page.
- `DiscoverViewModel` and `SearchViewModel` cancel in-flight jobs on rapid filter/query changes and deduplicate active page requests.
- `LazyColumn`, `LazyRow`, and `LazyVerticalGrid` items declare stable `key` values for data-bearing lists to minimize recomposition and keep scroll position.
- Search pagination requests the next page when its footer becomes visible, shows a pill-shaped skeleton bone in the footer while the page loads, stops at the last page, ignores duplicate requests while a page is loading, and offers retry on failure without discarding already-loaded results.

## Offline caches and background work (1.3.0)
- **Airing schedule (`schedule_cache`)** - the Calendar reads cached schedules from Room immediately, then refreshes only titles in **Watching** that have an AniList id (1 day back to 14 days ahead for the Calendar screen; 2 days back to 3 days ahead for the notification pass). Each row is stored as `OK`, `EMPTY` or `UNAVAILABLE`; a failed refresh keeps an earlier row, and `UNAVAILABLE` is written only when nothing was cached. There is no per-title polling loop.
- **Recommendations (`recommendation_cache`, `recommendation_feedback`)** - one refresh requests trending, popular and current-season seasonal pages (first page of 20 each) in parallel for the default catalog provider. If all three fail, cached picks are loaded from Room and re-filtered against the current library and feedback. Like/Dislike/Hide feedback is stored locally and applied on every recompute.
- **Collections** - collection rows and their ordered item snapshots live in Room (`collections`, `collection_items`); the Collections and Collection detail screens observe Room flows, so edits appear without a network call.
- **Profile and notification settings** - `profile_customization` and `notification_preferences` are single-row Room tables observed as flows; nothing is uploaded.
- **Notification de-duplication (`notification_log`)** - each delivered or double-checked alert key is recorded so repeated WorkManager runs skip it; entries older than 21 days are pruned at the start of a pass.
- **WorkManager** - `NotificationScheduler.sync` keeps one unique periodic job (`anibasic_notification_check`) with a network-connected constraint, 15 min exponential backoff and `ExistingPeriodicWorkPolicy.UPDATE`; the interval is the saved `frequencyHours` (1-24 h) and the job is cancelled when the master switch is off. Android may delay periodic work, so alerts are planned around a bounded window rather than exact timing.
- **Existing caches kept** - search history and preferences in DataStore, credit profiles in a session-only in-memory map (max 24), poster failure negative caching in `BetterPosterProvider`, and Room-first artwork selections.

## Other loading behaviours
- **Poster fallback** - when `posterDisplay == PosterDisplay.TEXT` (default) and artwork is missing or failed, `BetterPosterImage` draws a local typographic placeholder with no network request. `ARTWORK` restores the emblem artwork fallback.
- **Trailer opt-out** - with `Show Anime Trailers` off, the details query omits the trailer field, so no trailer thumbnail is requested or cached; turning it back on fetches the field on the next details load/refresh.
- **Block-level waits (1.4.0)** - the `InlineLoader` spinner and its labels were removed; every block-level wait is now a layout-matched skeleton (see the table above). Status and error messages still use `EmptyStateView` / `ErrorStateView` / `Phase3NoticeCard` inside the floating panel style, and retry actions remain where a load can fail.

# Performance

- **Off-Main-Thread Processing**: Dominant color extraction (`AtmosphereExtractor`) runs on `Dispatchers.Default` with `48x48` downsampling and `LruCache`. Artwork resolution and Room queries run off the main thread.
- **Compose Recomposition**: Stable `@Immutable` state models (`AppearanceSettings`, `AppSpacing`, `AppDimensions`), `key` on lazy lists/grids, `collectAsStateWithLifecycle` everywhere (no bare `collectAsState`), and `derivedStateOf` for scroll prefetching.
- **Low-End Device Support**: `GlassIntensity.SIMPLIFIED` disables extra gradient/shadow passes, and motion durations and shimmer collapse when reduced motion is on.
- **Memory & Network Efficiency**: Bounded Coil memory/disk caches, Room-first artwork caching (`CachedArtworkDao`), and negative caching in `BetterPosterProvider`.

> No device or emulator was available at any point, so **no FPS, frame-time, startup or memory numbers were measured or are claimed**. Everything below is either a structural change or a static count taken from the source.

> **History note:** the 1.2.0 and 1.2.1 notes below describe those releases. The cat splash, `AniCatLoader` and `CatSkeletonPlaceholder` mentioned there were removed in 1.3.0 and replaced by `CinematicLaunchOverlay`, `InlineLoader` and `SkeletonTile` in `CinematicLaunch.kt`. `InlineLoader` itself was removed in 1.4.0 (every wait is now a layout-matched skeleton); see the 1.4.0 and 1.3.0 sections.

## 1.4.0 — Floating Cinematic Interface (structural; no runtime figures measured)

No device or emulator was available for 1.4.0 either, so there are still no FPS, frame-time, cold-start, memory or GPU measurements. What follows is a description of the work the redesign actually changed in the code, with static numbers counted from the source; it is not a claim of measured smoothness.

- **Blurred backdrop is pre-computed, tiny and cached, never live.** The earlier "no backdrop blur" rule was replaced by a deliberate cost-bounded design: one Coil decode at `64x96` (`allowHardware(false)`, `Dispatchers.IO`) per artwork URL, one separable box blur (radius 7, 2 passes, clamped edges) over at most `64x96 = 6,144` pixels, and a 10-entry `LruCache` (`BackdropCache`, ~24 KB per entry, <= ~240 KB total). There is no `RenderEffect`, no `Modifier.blur` and no blur per list item; the softened look on screen comes from stretching the already-blurred 64x96 bitmap, which is cheap to draw as a single scaled image. The blur runs once per URL on an IO thread rather than per frame, and blurred results are reused across screens and navigations.
- **Backdrop state is isolated.** `BackdropMemory` is a single `mutableStateOf<String?>` URL; only screens that read it are invalidated when the focus artwork changes. `CinematicBackdrop` draws its glow, bitmap, scrim and wash inside one `drawBehind` lambda, and the cross-fade value (`animateFloatAsState`, `0 ms` under reduced motion) is read only inside that draw lambda, so fade frames invalidate drawing rather than recomposing. Its `LaunchedEffect` returns before calling `loadBlurredBackdrop` when `backdropAlpha <= 0` or no artwork URL is known, and when the theme is Minimal/Solid (`backdropAlpha <= 0`, no glow) the backdrop's draw lambda returns immediately and draws nothing.
- **Backdrop failure is cheap.** A failed load returns null and draws the glow/ink wash only; there is no retry loop. The cache only stores successes.
- **Skeleton coverage without extra clocks.** `SearchSkeleton`, `LibrarySkeleton`, `CalendarSkeleton` and `CreditProfileSkeleton` follow the existing one-clock-per-screen rule (`SkeletonShimmer` + `LocalSkeletonSweep`, draw-phase sweep reads, zero clocks under reduced motion). The related-anime loading row in Details and the Credit info sheet profile block now use bones inside `SkeletonShimmer` instead of a spinner. `InlineLoader` (a `CircularProgressIndicator` or reduced-motion dot) was deleted, so no indeterminate progress animation runs on any screen.
- **Skeleton bones are theme-coloured, not accent-tinted**, using `surfaceVariant` + a small `onSurface` highlight; this keeps skeletons in the same neutral tonal family as the floating surfaces in both themes.
- **Bottom navigation animates only on change.** The selected pill uses `animateFloatAsState` (alpha) and `animateColorAsState` (content tint) at 220 ms scaled by `AppMotion.duration`; there is no continuously running indicator. Under reduced motion the duration becomes `0 ms`.
- **Floating surfaces cost one shadow draw.** `Modifier.aniSurface` applies a single `shadow()` (18dp floating, 8dp elevated, 4dp card, 0 in Minimal for non-floating surfaces), one clip, one translucent fill, one remembered vertical sheen brush and one hairline border. Sheen is disabled in Minimal (`sheenAlpha = 0`); the backdrop and glow are disabled for Minimal/Solid, so the cheapest style really does less per-frame work.
- **Library and list performance keep the existing structure.** Lazy grids/columns still use stable `key`s, `collectAsStateWithLifecycle`, `remember`ed Coil requests and the existing 20% memory / 150 MB disk caches; list rows in Library and Search are floating `aniSurface` rows with the same lazy layout (no nested scroll containers, no per-row animations running continuously). Headers are single lazy items, not sticky overlays layered above content.
- **Not done / not measured.** No macrobenchmark, profiler trace, frame timing, APK startup or memory measurement was run; no before/after performance numbers exist. On-device checks still required: first-frame time with the backdrop request in flight, scroll smoothness of a large Library grid and list, font-scale layout at 125% + system large, reduced-motion behaviour, and memory of `BackdropCache` across many artworks. The blur's integer box-blur math is unit-tested for correctness (`BackdropMathTest`, 20 tests) but its visual strength on real artwork was not inspected on a screen.
- **APK size.** The debug APK grew from 22,251,990 bytes (1.3.0) to 23,105,476 bytes (1.4.0), which includes the Poppins/Roboto TTFs (replacing Barlow/Instrument Serif) and the new code; this is a debug build size, not an optimized release size.

## 1.2.1 — audit of existing code and fixes

**What the audit checked (existing screens).**
- State collection: 11 `collectAsStateWithLifecycle` call sites, 0 bare `collectAsState`.
- Main-thread blocking: no `runBlocking`, no `Thread.sleep`, no `SimpleDateFormat`/`DateFormat.get*` inside composables or view-models; the only explicit `Dispatchers.*` uses are the application sync scope (`Dispatchers.IO`) and `AtmosphereExtractor` (`Dispatchers.Default`).
- Image requests: every `ImageRequest.Builder` sits in a `remember` block or a ViewModel method (4 sites before this patch; `RemoteArtwork` added one more, also remembered), never in a recomposing composable body.
- Lazy layouts: all data-bearing lists/grids (`Discover`, `Search`, `Browse`, `Library`, `Details` relations, credit top works, voiced characters, `RemoteArtwork` rails) declare `key`; the few keyless `items(count)` loops are the non-scrollable (`userScrollEnabled = false`) skeleton placeholders, where position is the identity.
- Loading-state animation (the one real finding): see below.

**Fix 1 — one shimmer clock per skeleton screen (was one per bone).**
`SkeletonBone` previously called `rememberInfiniteTransition` itself, and `CatSkeletonPlaceholder` delegated to `SkeletonBone`. Counting the transitions a default skeleton composed:
| Skeleton (default args) | Clocks before | Clocks after |
|---|---|---|
| `DiscoverSkeleton` | 26 | 1 |
| `GridSkeleton` (9 cards) | 27 | 1 |
| `ListRowsSkeleton` (5 rows) | 25 | 1 |
| `ActivitySkeleton` | 21 | 1 |
| `PosterRailSkeleton` (4 cards) | 12 | 1 |
| `DetailsSkeleton` | 12 | 1 |
| `ProfileSkeleton` | 6 | 1 |
| any of the above, reduced motion on | same (clock still ran) | 0 |

`SkeletonShimmer` (a container in `Skeletons.kt`) now starts a single `rememberInfiniteTransition` and publishes its float through `LocalSkeletonSweep`. `SkeletonBone` reads `sweepState.value` **inside `Modifier.drawBehind`**, which Compose tracks as a draw-phase read: a tick invalidates drawing of that bone only and never triggers recomposition or relayout. Nested containers (e.g. the rails inside `DiscoverSkeleton`) see the ancestor's sweep and start nothing; a bone used outside any container keeps a private clock; under reduced motion no clock is created and the sweep read is skipped. The look of the shimmer is unchanged.

**Fix 2 (1.2.1) — `CatSkeletonPlaceholder` was genuinely static (superseded in 1.3.0 by `SkeletonTile`).**
In 1.2.1 it drew `background(bone, shape)` plus the `AniCatMark` vector with no transition of its own, removing one clock per tile from the poster/list/activity skeletons and `RemoteArtwork`. In 1.3.0 it was replaced by `SkeletonTile`, which is shimmer-backed through the nearest `SkeletonShimmer` (or a fallback bone clock outside a container) and stops under reduced motion; see the 1.3.0 section.

**Fix 3 — request sizing for remote artwork.**
`RemoteArtwork` (Coil `AsyncImage` used for trailer previews, related-anime cards and credit avatars/portraits) remembers an `ImageRequest` sized with `sizePx` (240–340 px) so an avatar or rail card is decoded near its display size instead of at full source resolution; the request is remembered per URL/size, not rebuilt on recomposition.

**Not changed (intentionally).** Dependency versions (the remaining lint notices), gradient brushes in static background `drawBehind` blocks, and the opening animation at the time (already one-shot; replaced by the cinematic launch in 1.3.0). No benchmarks were run, so no before/after frame-rate claim is made.

## 1.3.0 - Phase 3 (structural; no runtime figures measured)
- **Launch reveal** - one `Animatable` progress drives the whole overlay (1.65 s animation plus a 140 ms hold) over the already-composing `NavHost`; `LaunchGate` keeps it one-shot per process. Under reduced motion no animation clock is started: a 320 ms still title card is shown.
- **Loaders and placeholders** - `InlineLoader` is a single bounded spinner (or a still dot under reduced motion) with no changing footprint. `SkeletonTile` reads the nearest `SkeletonShimmer` sweep inside skeleton containers, so it adds no clock per tile there and stops under reduced motion; outside a `SkeletonShimmer` it falls back to one bone clock per tile.
- **Calendar and notifications network use** - schedule refreshes run only for Watching titles that have an AniList id, in bounded windows (1 day back to 14 days ahead on a Calendar refresh; 2 days back to 3 days ahead in the notification pass) and cache `OK` / `EMPTY` / `UNAVAILABLE`. There is no polling loop or per-title background scheduler. Notification checks are one unique periodic WorkManager job (`anibasic_notification_check`, 1-24 h interval, network-connected constraint, 15 min exponential backoff, `UPDATE`), cancelled when the master switch is off. `notification_log` de-duplication avoids reposting the same alert and is pruned after 21 days; late alerts outside a frequency-based grace window are dropped.
- **Recommendations** - one refresh issues three catalog calls in parallel (`async`: trending, popular and current-season seasonal, first page of 20 each) for the default catalog provider, guarded against concurrent refreshes. Recomputing sections after library, feedback or collection changes is local pure-Kotlin work; cached picks are read only when all three calls fail.
- **Database** - Room v5 adds eight tables (`MIGRATION_4_5`, create-only). Collections keep item order in a `position` column and resequence only the affected collection after a move; there are no per-scroll writes.
- **UI lists** - the new screens use lazy containers with stable keys for data-bearing rows and collect state with `collectAsStateWithLifecycle`.
- **Not measured** - no benchmark, profiler trace, frame timing, cold-start or memory measurement was taken on a device or emulator for 1.3.0. No runtime performance figures are claimed.


## 1.2.0 — Phase 2 (structural work; no runtime figures measured)
- **Splash (1.2.0; replaced in 1.3.0 by `LaunchGate` + `CinematicLaunchOverlay`)** — vector Compose Canvas cat animation drawn over an already-composing `NavHost` (data loading starts underneath), gated by `SplashGate` so it ran once per cold start and never on rotation/back-navigation.
- **Trailer bypass** — when `Show Anime Trailers` is off, the GraphQL details document excludes the `trailer` field (`DETAILS_DOCUMENT_NO_TRAILER`), avoiding metadata and thumbnail fetches; the section is not composed.
- **Search** — 350 ms debounce, request-sequence cancellation of stale responses, blank/single-character queries never reach a provider, lazy pagination stops at `hasNextPage == false`, duplicate page requests are ignored while loading, pages are deduplicated before reaching the list.
- **Loaders (1.2.0; replaced by `InlineLoader` in 1.3.0)** — `AniCatLoader` kept a fixed layout footprint; static under reduced motion. `AniPoster` badges are simple text/dot/scrim layers with no blur or extra draw passes.

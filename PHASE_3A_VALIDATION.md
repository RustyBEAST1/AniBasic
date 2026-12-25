# AniBasic Gilded Night — Phase 3A Validation

> Validation of Phase 3A (Discover screen redesign) on branch `anibasic-gilded-night-ui`, base checkpoint `fbf5de0c2ae289a7c5211e97b6c524eb82805cfc` (Phase 2).
> Validation ran before checkpointing; Phase 3A is then preserved as review checkpoint `feat(ui): redesign Discover screen with Gilded Night` (not pushed). No version bump was made, and no APK in `releases/` was touched.
> Date: 2026-12-25. Validated scope: `ui/screens/discover/DiscoverScreen.kt` (rewritten), `ui/screens/discover/DiscoverPresentation.kt` (new), `ui/components/Skeletons.kt` (`DiscoverSkeleton` only), `ui/screens/discover/DiscoverPresentationTest.kt` (new), documentation.

---

## 1. Scope delivered

- `DiscoverScreen.kt` rebuilt as one `LazyColumn` feed in the approved order: compact header → featured spotlight (only when real featured data exists) → weekly pulse → airing strip → Up next (only when Continue Watching has an item) → recommendations entry → visible `appearance.homeSections` in their configured order (Continue Watching retains its established For You placement, including when the Continue rail itself is empty) → For You fallback → personal summary (only when tracked titles or logged episodes exist) → footer.
- Header: `AniBasicWordmark`, content-surface provider chip, 48dp refresh control using the only floating glass on the screen (`AniGlassSurface(AniGlassVariant.FLOATING_CONTROL)`, swaps to a quiet spinner while loading), `Discover` heading and an honest subtitle derived from real airing/weekly-pulse data.
- Featured spotlight: wide card showing the title's real `bannerImage` through `RemoteArtwork` when `ArtworkPolicy.isValidImageUrl` accepts it, otherwise its real AniList poster through `AniListPosterImage`; gradient scrim sits only under the overlay text; format/year/rating meta, tracked status/progress when an entry exists, and a whole-card `View details` action.
- Weekly pulse: real week counts, seven-day bar chart, streak chip, best day and Log +1 when Continue Watching has an item. Airing strip: vertical rows with real initial, title, episode label and day label; no schedule wording when data is seasonal only.
- Home sections preserved: Continue Watching rail (`ContinueCard` with whole-card open and nested +1), Trending rail with ranks, Popular rail, Recently updated rail, Seasonal rows capped at four, For You rail. `PosterRail` now serves Trending, Popular, Recently updated and For You.
- Removed Discover-only duplicates: `TrendingShelf`, `CoverCard`, `ForYouRail`, `RecentLibraryCard`, `TrendingPoster`, `CoverArtSlot` and `DashedDivider`; no duplicate shared component was introduced. Existing shared components reused: `AniPoster`, `SectionHeading`, `AniPrimaryButton`, `StatusPill`, `StatusBadge`, `RatingBadge`, `AniProgressBar`, `LogEpisodeButton`, `AniIconButton`, `AniBasicWordmark`, `AniBasicEmblem`, `AniListPosterImage`, `RemoteArtwork`, `EmptyState`, `ErrorState`.
- Surfaces: every content card uses solid `Modifier.aniContentSurface`; no glass card, nested glass, blur or glowing border. The Phase 2 scaffold, `contentBottom` dock clearance and floating dock are unchanged. `DiscoverSkeleton` no longer mirrors the old bento and now follows the header → spotlight → pulse → airing → Up next → recommendation → rail hierarchy on tonal surfaces with the shared shimmer clock.
- Pure copy helpers in `DiscoverPresentation.kt`: `buildDiscoverSubtitle`, `buildAiringSummary`, `buildForYouSubtitle`. They use Unicode escapes for separators/dashes; the old mojibake strings (`Â·`, `â€”`, `â†’`) are gone from Discover.
- Error/empty states reuse the compact header and stay centred above the dock clearance inside a scrollable container, so they remain usable at large font scales.

---

## 2. Commands executed

Toolchain (approved temp directory; host default Java 27 was not used):

- `JAVA_HOME=C:\Users\SONU\AppData\Local\Temp\opencode\jdk17\jdk-17.0.21.1+2`
- `ANDROID_HOME=C:\Users\SONU\AppData\Local\Temp\opencode\android-sdk` (`ANDROID_SDK_ROOT` set to the same path; app uses `compileSdk = 36`)

| # | Command (Gradle tasks) | Result |
| --- | --- | --- |
| 1 | `:app:compileDebugKotlin` (early check of rewritten Discover) | **BUILD SUCCESSFUL** (exit 0). |
| 2 | `:app:testDebugUnitTest` (after skeleton + new tests) | **BUILD SUCCESSFUL** in 45s, exit 0; one compiler warning: deprecated `Icons.Rounded.TrendingUp` in `DiscoverScreen.kt` → switched to `Icons.AutoMirrored.Rounded.TrendingUp`. |
| 3 | `:app:lintDebug :app:assembleDebug -x exportVersionedDebugApk` | **BUILD SUCCESSFUL** in 1m 58s, exit 0; no compiler warnings; lint 39 issues (see §4); APK rebuilt. |
| 4 | `:app:testDebugUnitTest` (final code) | **BUILD SUCCESSFUL** in 22s, exit 0; 36 suites, 267 tests. |

APK produced: `app/build/outputs/apk/debug/app-debug.apk` (24,237,479 bytes, 2026-12-25 17:58:29). `releases/v2.7.5/AniBasic-2.7.5-debug.apk` remains the existing 23,662,532-byte file dated 2026-12-24 21:16:56 and was not modified. `-x exportVersionedDebugApk` only bypasses the export guard for validation, because AGENTS.md forbids overwriting an existing versioned APK. No version bump was made.

---

## 3. Test results

Final run — **36 suites, 267 tests, 0 failures, 0 errors, 0 skipped** (Phase 2 baseline: 35 suites, 261 tests; +1 suite / +6 tests).

New `DiscoverPresentationTest` (6 tests):

- **Discover subtitle prefers a real airing schedule and pluralizes counts** — schedule with 1 and 6 gives `airing this week`, ignoring weekly episode counts.
- **Discover subtitle names seasonal titles only when there is no schedule** — 1 title / 3 titles `this season`.
- **Discover subtitle falls back to weekly episodes then the neutral tagline** — `1 ep` / `5 eps logged this week`, then the no-data tagline.
- **Airing summary never claims a schedule without one and handles empty counts** — zero/negative counts return `No scheduled episodes yet`; schedule uses show/shows, seasonal uses title/titles.
- **For You subtitle is omitted without genres and joins real genres with separators** — `null` for no genres; en dash/middle-dot wording for one and three genres.
- **Presentation copy contains no mojibake sequences** — guards against `Â` and `â` in generated copy.

All 35 other suites (261 tests) pass unchanged.

---

## 4. Lint results

`:app:lintDebug` — exit 0, **0 errors**, 38 warnings, 1 hint (39 issues total, identical to the Phase 1/2 baseline). The only non-dependency findings are the same four pre-existing ones in untouched code:

| Issue id | Count | Location | Relation to Phase 3A |
| --- | --- | --- | --- |
| Dependency / Gradle version notices (`GradleDependency` 18, `NewerVersionAvailable` 16, `AndroidGradlePluginVersion` 1) | 35 | `gradle/libs.versions.toml` | Pre-existing; no dependency changes |
| `ModifierParameter` | 1 | `AnimeDetailsScreen.kt:1191` | Pre-existing; untouched |
| `SetJavaScriptEnabled` | 1 | `SettingsScreen.kt:605` | Pre-existing; untouched |
| `UseKtx` | 1 | `TrailerPlayerScreen.kt:101` | Pre-existing; untouched |
| `AutoboxingStateCreation` | 1 (hint) | `TrailerPlayerScreen.kt:95` | Pre-existing; untouched |

Parsed lint XML contains **no finding** in `DiscoverScreen.kt`, `DiscoverPresentation.kt`, `DiscoverPresentationTest.kt` or `Skeletons.kt`.

---

## 5. Build and repository result

- `:app:compileDebugKotlin`, `:app:compileDebugUnitTestKotlin`, `:app:lintDebug` and `:app:assembleDebug -x exportVersionedDebugApk` all succeed on the final code; the final compile emits no new warning from Discover or the skeleton.
- No ViewModel, repository, Room, DAO, provider, API, navigation, manifest, Gradle, resource or version changes. No new dependencies. `releases/` untouched.
- `rg` for mojibake patterns across Discover, `Skeletons.kt` and the new test returned no matches; `git diff --check` is clean.
- Validation working tree: `DiscoverScreen.kt` and `Skeletons.kt` modified; `DiscoverPresentation.kt`, `DiscoverPresentationTest.kt`, this report and the documentation updates added. All pre-existing untracked files and release folders remain untouched. At validation time HEAD was `fbf5de0c2ae289a7c5211e97b6c524eb82805cfc` on `anibasic-gilded-night-ui`; the Phase 3A review checkpoint follows on the same branch (not pushed).
- `:app:assembleDebug` without `-x exportVersionedDebugApk` still fails by design in `exportVersionedDebugApk` while version 2.7.5 already has an exported APK (AGENTS.md release rule).

---

## 6. Requirements verification (static + unit tests)

| Check | Result | Evidence |
| --- | --- | --- |
| Existing Discover data and actions preserved | Pass (static) | `DiscoverViewModel` untouched; callbacks `onOpenAnime`, `onOpenBrowse`, `onOpenRecommendations`, `refresh()` and `incrementEpisode()` wired for hero, airing rows, Up next, pulse Log +1, Continue rail/Card +1 and all browse shortcuts. |
| Section/data sources preserved | Pass (static) | Weekly pulse, airing strip, Continue Watching, For You, Trending, Seasonal, Popular, Recently updated, personal summary and footer all read the existing `DiscoverUiState` fields; `homeSections` visibility/order loop retained, including the For You placement after Continue Watching and the fallback. |
| No fake artwork or hardcoded anime | Pass (static) | Hero uses `anime.bannerImage` only after `ArtworkPolicy.isValidImageUrl`, otherwise `AniListPosterImage`; all posters/Continue/Up next/Seasonal artwork come from the real model data via existing Coil-backed components. No mock lists or placeholder titles. |
| Duplicate/empty sections handled | Pass (static) | Featured omitted when no featured item; Up next omitted when `continueWatching` empty; personal summary omitted when both tracked titles and logged episodes are zero; rails omitted when their lists are empty; airing strip has an honest empty message. |
| Glass usage restrained | Pass (static) | One `AniGlassSurface` call in `DiscoverScreen.kt` (refresh control, `FLOATING_CONTROL`); every new content card uses `aniContentSurface`; no blur/backdrop sampling added. Phase 2 dock untouched. |
| Artwork primary, scrim only behind text | Pass (static, not visually verified) | Hero and ContinueCard scrims are vertical gradients confined to the card image bottom; hero gradient is transparent over the top 28%. Contrast of actual rendered overlay text over arbitrary artwork was not pixel-sampled. |
| Loading/error/empty/retry states | Pass (static + build) | `DiscoverSkeleton` mirrors the new hierarchy using `SkeletonShimmer`/`SkeletonBone`; `ErrorState` retry and `EmptyState` refresh remain wired to `viewModel.refresh()`; both shells keep `contentBottom` clearance and scroll for large fonts. |
| Lazy layouts / no nested vertical scroll | Pass (static) | One root `LazyColumn`; horizontal rails are `LazyRow`; the only `verticalScroll` is inside the non-lazy error/empty box, not nested in a lazy list. Airing rows and Seasonal rows are plain columns inside lazy items (bounded counts). |
| Stable keys / recomposition | Pass (static, not profiled) | Root items use fixed string keys; rails key by anime id (`"prefix_id"`) after validation fix; Continue Watching keys `cw_<id>`; no per-frame state work beyond existing skeleton shimmer; no runtime frame measurements. |
| Dock never covers last item | Pass (by construction) | Root `LazyColumn` bottom content padding is `LocalAniInsets.current.contentBottom`; error/empty box pads by the same; footer adds no independent navigation-bar padding. |
| Navigation/routes/args | Pass (static) | `DiscoverScreen` signature unchanged; navigation files untouched; detail opens pass `anime.id`, browse shortcuts pass existing `BrowseCategory` values. |
| Responsive/large font/landscape | Partially verified by inspection only | Layout uses weights, `heightIn`/`minLines`, max-line ellipsis and scrollable shell; fixed decode sizes are bounded; no runtime font-scale, narrow-phone, landscape or cutout check was possible. |
| Accessibility semantics | Pass (static, no TalkBack) | Hero, Airing rows, Up next, Continue cards, Seasonal rows and recommendation entry use button roles; heading semantics on page/section headings; decorative icons/emblems have `contentDescription = null`; refresh/Log +1/provider chip/weekly bars have spoken labels; selection/progress is not conveyed by colour alone (labels, percentages, status text). |
| Mojibake removed | Pass | Source/string search clean; pure copy tests guard separators and dashes. |

---

## 7. Remaining limitations and unverified items

- **No device, emulator or Android Studio preview** was available: visual hierarchy, spacing, artwork cropping, hero banner vs. poster fallback, loading skeleton, error/empty shells, large-font wrapping, narrow-phone and landscape layout, cutout/gesture navigation, TalkBack traversal, image loading/failure, reduced-motion switching and frame-time performance were **not** observed at runtime. All such checks above are static or unit-level only.
- Contrast of overlay text on the featured hero and ContinueCard is controlled by a `OverlayScrim` gradient plus the existing warm overlay tokens, but was not measured against real artwork pixels; the Gilded Night solid-surface and glass contrast tests from earlier phases remain the only computed figures.
- Shared components still carry legacy behaviour outside this pass: `AniPoster` keeps its optional rim/legacy implementation, and `EmptyState`/`ErrorState` are reused as-is inside the new message shell. No shared component was rewritten in Phase 3A.
- The remaining Gilded Night phases (other screens, shared component migration, cleanup) are not started. The existing release export guard remains in place; version bump is an owner decision.
- **Checkpoint:** validation ran with Phase 3A changes uncommitted on `anibasic-gilded-night-ui` at base commit `fbf5de0c2ae289a7c5211e97b6c524eb82805cfc`; Phase 3A is then preserved in review checkpoint `feat(ui): redesign Discover screen with Gilded Night` (not pushed). This documentation update is Markdown-only; no source changes occurred after validation.

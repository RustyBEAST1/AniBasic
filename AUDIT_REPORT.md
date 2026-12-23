# AniBasic 2.0 Codebase Audit

> Audit date: 2026-12-24  
> Repository: `C:\Anibasic 2.0\AniBasic-2.0`  
> Branch: `anibasic-2.0-overhaul`  
> Audited commit: `0822ada` (`AniBasic 2.0.0 reliability and design-system pass`)  
> Scope: static code and configuration review of the current checkout, plus reuse of the verified build/test results recorded for commit `0822ada`. No runtime profiling, device test, TalkBack test or migration test was performed in this audit.

## 0. Executive summary

The current app is a single-module Kotlin/Compose Android client with a clean offline-first split: Compose screens and Hilt ViewModels sit over domain use cases and repositories, a Room v5 database holds all local data, and AniList/MAL/Kitsu are accessed through provider-specific remote data sources.

The audit found:

- **1 High-severity data-integrity risk:** library mutations and sync/conflict resolution do not share a mutation critical section, and several multi-step sync writes are not atomic. A concurrent edit can be overwritten, lose its dirty marker, or keep a stale sync baseline (`A-01`).
- **1 Medium-severity identity risk:** caching/deduplication and sync matching use different title rules. A cross-provider entry whose title matches only an existing alternative title can create a duplicate local anime row (`A-03`).
- **1 Low-severity user-visible copy defect:** two notification strings and one calendar fallback contain literal `${...}` placeholders because the interpolation is escaped (`A-02`).
- **5 performance/reliability opportunities** supported by code complexity or schema evidence (`P-01` to `P-05`), but not yet backed by runtime measurements.
- **Migration/data-history gaps:** the generated Room schema history exists only as an ignored local file, migration tests are absent, library removal deletes episode progress, and app backup is disabled.
- **Test coverage gaps:** 22 unit-test files / 178 tests exist, all JVM-only; there is no `androidTest` source set, repository-concurrency test, notification-engine test, migration test, UI journey test or benchmark suite.

No source code was changed during this audit. The only files added/updated by this session are this report and `PROGRESS.md`.

---

## 1. Repository safety and baseline

### 1.1 Git and workspace state

| Item | Verified state |
|---|---|
| Current branch | `anibasic-2.0-overhaul` |
| Current commit | `0822ada` |
| Baseline before the 2.0 pass | `main` at `b0fc86c` |
| Remotes | `origin` = `https://github.com/kusokohei/AniBasic-2.0.git`; `upstream` = `https://github.com/RustyBEAST1/AniBasic.git` |
| Pre-existing untracked plan files | `00_MASTER_PLAN.md` through `07_RELEASE.md`, `PROGRESS.md` — preserved, not modified except the tracker update described below |
| Other untracked/generated files | `app/schemas/.../5.json` is generated locally and ignored by `.gitignore`; `AUDIT_REPORT.md` is new and untracked |
| Tracked source changes during audit | None |

No force-push, reset, dependency upgrade or broad rewrite was performed. Plan documents were not staged, overwritten or deleted.

### 1.2 App and toolchain baseline

| Item | Value |
|---|---|
| Application ID | `app.anibasic.android` |
| Debug application ID | `app.anibasic.android.debug` (debug suffix) |
| Version | `2.0.0` / versionCode `7` (previous release `1.4.0` / versionCode `6`) |
| SDK levels | `compileSdk`/`targetSdk` 36, `minSdk` 26 |
| Languages/JVM | Kotlin + Java 17 |
| Build system | Gradle `8.14.3`, Android Gradle Plugin `8.11.1`, Kotlin `2.2.0`, KSP `2.2.0-2.0.2` |
| Key libraries | Hilt `2.56.2`, Compose BOM `2025.06.01`, Room `2.7.2`, Retrofit `2.11.0`, OkHttp `4.12.0`, Coroutines `1.10.2`, Coil `2.7.0`, WorkManager `2.10.2` |
| Database | `anibasic.db`, Room version `5`, `exportSchema = true` |
| Build environment used previously | JDK 17 supplied via environment; Android SDK supplied via environment. The host default Java 27 is incompatible with the bundled Kotlin tooling. |

Credential inputs are read from gitignored `local.properties` / `secrets.properties` or environment variables. No credential values were read or included in this report.

### 1.3 Release/APK state

- `releases/v2.0.0/AniBasic-2.0.0-debug.apk` exists from the prior verified build: 23,138,244 bytes, SHA-256 `AA8643602F08DB1869B18A924117A1FE3FF01E1127EF8981494F7F74309E6A12`.
- `aapt` metadata reported package `app.anibasic.android.debug`, versionCode `7`, versionName `2.0.0-debug`, minSdk 26, targetSdk 36.
- The release build was not produced or verified in this audit. `app/build.gradle.kts` enables minification/resource shrinking for release and has no custom release signing config; only the debug APK is currently verified.
- The AGENTS.md rule is respected: the existing `releases/v1.4.0/` and `releases/v2.0.0/` APKs are not overwritten, and future builds must use `releases/v<versionName>/AniBasic-<versionName>-<buildType>.apk` with a version bump if the target already exists.

### 1.4 Verification previously run on this commit

These are the recorded results from commit `0822ada`; this audit was documentation-only and did not rerun Gradle.

| Check | Result |
|---|---|
| `:app:testDebugUnitTest` | Passed: 22 suites, 178 tests, 0 failures, 0 errors, 0 skipped |
| `:app:lintDebug` | Exit 0; 35 warnings, all dependency/plugin version notices (`GradleDependency`, `NewerVersionAvailable`, `AndroidGradlePluginVersion`), no code errors reported |
| `:app:assembleDebug` | Exit 0; exported and verified `releases/v2.0.0/AniBasic-2.0.0-debug.apk` |

**Not run / unavailable:** device or emulator install/launch, UI interaction tests, TalkBack/accessibility checks, Room migration/instrumented tests, frame/memory/battery profiling, real provider network tests.

---

## 2. Architecture overview and dependency/data-flow map

### 2.1 Layered structure

```text
Compose UI (ui/screens, ui/components, ui/theme, ui/navigation)
        │  StateFlow<UiState> + user events
        ▼
Hilt ViewModels (one per screen; viewModelScope; stale-result/cancellation guards)
        │
        ▼
Domain layer (domain/model, domain/usecase, domain/sync, domain/phase3, domain/artwork)
        │
        ├──► PreferencesRepository / SessionStore (DataStore)
        ├──► AuthRepository (OAuth/PKCE, TokenVault)
        ▼
Repository implementations (data/repository)
        │
        ├──► Room v5 (data/local: 19 entities, DAOs, migrations)
        │        └── offline cache + local library + sync state + phase-3 data
        ├──► Remote data sources (data/remote/{anilist,mal,kitsu})
        │        └── Retrofit/OkHttp + provider mappers
        ├──► Artwork pipeline (data/artwork: BetterPoster, PosterResolver, cache)
        └──► Notifications / WorkManager (notifications)
```

Key architectural characteristics:

- **Offline-first:** feeds, search results, details, library rows and artwork metadata are cached in Room; remote failures are mapped through `AppResult`/`appCall` and screens fall back to cached or empty state where available.
- **Single source of truth for library state:** `LibraryRepository.observeLibrary` reads Room; mutations write local state first and mark provider rows dirty for later sync.
- **Provider abstraction:** `AniListRemoteDataSource`, `MalRemoteDataSource` and `KitsuRemoteDataSource` implement provider-specific list/details/push logic behind mappers. `TrackSnapshots` normalizes provider scores/statuses for conflict comparison.
- **Provider capabilities differ:** AniList supports OAuth implicit flow and favourites (`favouriteSync = true`, 0.1 rating granularity); MAL uses PKCE (`favourites = false`, integer score); Kitsu uses password login (`favourites = false`, 0.5 rating granularity). Sync planning must therefore not assume identical remote fields.
- **DI and lifecycle:** Hilt modules in `di/AppModules.kt` provide Room, network clients, repositories, DataStore and workers. `AniBasicApplication` owns the Coil image loader and app-level scope for notification/scheduler bootstrapping.
- **Concurrency:** `LibraryRepositoryImpl` uses `mutationMutex`; `SyncRepositoryImpl` uses a separate sync mutex; `AnimeRepositoryImpl` uses `cacheMutex`; bounded parallelism uses `Semaphore(4)` for poster enrichment and schedule prefetch. The separation between the library and sync locks is the root of `A-01`.
- **Error/cancellation policy:** `appCall` maps failures to `AppResult.Failure`; `runSuspendCatching` rethrows `CancellationException`. This policy is already applied across artwork, sync, notifications, calendar, recommendations, profile and backdrop code touched by the prior pass.

### 2.2 Persistence model (Room v5)

`AniBasicDatabase` declares 19 entities and version 5. The local store covers:

- catalog and library state (`anime`, `library_entries`, episode progress, favourites);
- sync bookkeeping (`connected_accounts`, `sync_history`, `sync_conflicts` / sync state);
- preferences, artwork cache, notification preferences/log;
- phase-3 features (`collections`, `collection_items`, `recommendation_cache`, `recommendation_feedback`, `schedule_cache`, etc.).

Explicit migrations exist for `1→2`, `2→3`, `3→4` and `4→5`, registered through `DatabaseMigrations.ALL` in `AppModules.kt`. No destructive fallback migration is configured in the database builder. Schema JSON export is enabled, but the generated schema file is not committed (see §6).

### 2.3 Navigation shell

`AniBasicNav.kt` defines 15 destinations in a single `NavHost` starting at `discover`:

- 5 bottom-bar top-level destinations: Discover, Search, Library, Calendar, Profile;
- Activity keeps the bottom bar visible because it has no back affordance of its own;
- Browse, Anime Details, Settings, Appearance, Recommendations, Collections, Collection Detail, Notifications and Profile Edit are pushed routes with back navigation.

Animations use shared `AppMotion.duration` and respect appearance settings. Insets and edge-to-edge handling are applied at the shell level.

---

## 3. Screen and UI inventory

The app has 15 `*Screen.kt` files and 15 destinations. All screens use Material 3 with the existing "Floating Cinematic / Ink & Ember" visual language. Skeletons, empty/error states, snackbars/dialogs/bottom sheets and dropdown menus are already shared or consistently patterned. No screen-level visual redesign was part of this audit.

| # | Route | Screen / ViewModel | Primary content and actions | Loading / empty / error handling | Secondary surfaces and notes |
|---|---|---|---|---|---|
| 1 | `discover` | `DiscoverScreen` / `DiscoverViewModel` | Featured hero carousel, trending/popular/seasonal rails, continue watching, recently updated, personalised "For You" shelf, browse category entry, recommendations entry | Skeleton hero/rails; cached/empty feed fallback; error message in state; bounded poster enrichment | Hero backdrop/atmosphere; horizontal rails keyed by anime id; source of `GetHomeFeedUseCase` parallel feed |
| 2 | `search` | `SearchScreen` / `SearchViewModel` | Query field, debounced search, history suggestions, curated genre suggestions, filter sheet, paged results, infinite-scroll load-more | Debounce + stale-request guard; loading/empty/error states; cached history suggestions | `FilterSheet`; search history persisted in preferences; cancellation-safe job replacement |
| 3 | `library` | `LibraryScreen` / `LibraryViewModel` | Status tabs/filters, sort menu, counts, library grid/list, episode increment/progress controls, bulk/refresh affordances, collections entry, empty-state CTA to Discover | Single library observer; loading/empty/error states; grouped/filtered state derived in ViewModel | `DropdownMenu` sort; remove/update actions; routes to Details and Collections |
| 4 | `calendar` | `CalendarScreen` / `CalendarViewModel` | Weekly airing schedule, day sections, filter chips for watched/notifications, upcoming episode list | Schedule cache/loading, empty/error state; prefetch with `Semaphore(4)` | Day/filter chips; literal title fallback defect `A-02` at `CalendarViewModel.kt:276` |
| 5 | `activity` | `ActivityScreen` / `ActivityViewModel` | Watch timeline grouped by day, stats overview (counts/status mix/genres/monthly), timeline rows | `ActivitySkeleton`; empty state with library CTA; combines recent activity + library flows | Reached from Profile; bottom bar retained on this route; watch-time heuristic documented in ViewModel (24 min/episode) |
| 6 | `profile` | `ProfileScreen` / `ProfileViewModel` | Profile header/avatar, library statistics, account/sync entry points, shortcuts to Activity, Settings, Appearance, Notifications, Profile Edit | Library/account-derived state; empty/loading fallback | Entry hub to Settings and customization surfaces |
| 7 | `browse?category={category}` | `BrowseScreen` / `BrowseViewModel` | Category tabs/menu, sort dropdown, genre/format/year filters, paged grid, search-like remote fetch | Stale-result guard; loading/empty/error; skeleton cards | `DropdownMenu` category/sort; optional category nav argument |
| 8 | `details/{animeId}` | `AnimeDetailsScreen` / `AnimeDetailsViewModel` | Hero artwork/backdrop, title/metadata, synopsis, genres, episodes progress, add/edit library status, favourite/remove actions, related/recommendation sections, credits | Backdrop/artwork placeholders; cached details fallback; snackbar feedback; job dedup/cancel | Status `ModalBottomSheet`; remove `AlertDialog`; `SnackbarHost`; `CreditInfoSheet`; nested navigation to other details |
| 9 | `settings` | `SettingsScreen` / `SettingsViewModel` | Connected-account cards, provider connect/disconnect, sync all/per-provider, sync history/conflict resolution, search history clearing, appearance entry, diagnostics-free build | Account/sync loading; error/snackbar feedback; empty sync history | Kitsu login dialog; AniList callback `AlertDialog`; conflict-resolution dialogs/actions |
| 10 | `appearance` | `AppearanceScreen` / `AppearanceViewModel` | Theme mode, dynamic/system colors, accent presets, custom accent picker, contrast/motion/nav-bar style, reset defaults | Immediate preference updates; reset confirmation | Reset `AlertDialog`; color swatches/preview tokens |
| 11 | `recommendations` | `RecommendationsScreen` / `RecommendationsViewModel` | Personalised recommendation shelves, reason/affinity display, picker for seed/favourites, feedback controls, cache hydration | Loading/cached/empty/error; batched hydration; cancellation safety | Editor/picker/delete `AlertDialog`s; cached recommendation entities |
| 12 | `collections` | `CollectionsScreen` / `CollectionsViewModel` | Collection list/grid with cover/accent, create/edit/delete, entry into detail | Loading/empty/error; cancellation-safe mutations | Create/edit and delete `AlertDialog`s |
| 13 | `collection/{collectionId}` | `CollectionDetailScreen` / `CollectionDetailViewModel` | Collection header, ordered anime list, add/remove/reorder items, open anime details | Loading/empty/error; cancellation safety | Picker/delete dialogs; tiny-radius token cleanup in prior pass |
| 14 | `notifications` | `NotificationSettingsScreen` / `NotificationSettingsViewModel` | Android 13+ permission request, master switch, per-category toggles, watchlist reminder settings, recent notification log | Permission-denied/not-allowed state; scheduler sync effects; recent-log list | Note in screen: NEW_SEASON/RECOMMENDATION categories have no background feed yet; unique periodic WorkManager job is updated/cancelled when settings change |
| 15 | `profile/edit` | `ProfileCustomizeScreen` / `ProfileCustomizeViewModel` | Profile display customization (name/avatar-preset/accent style and preview) | Preference-driven state; reset/save feedback | Preview surface; tiny-radius token cleanup in prior pass |

### 3.1 Shared components, dialogs and transient surfaces

- **Shared UI/state components:** `AniComponents` family, `Skeletons.kt` (`SkeletonShimmer`, `SkeletonBone`, `PosterCardSkeleton`, `PosterRailSkeleton`, section heading and list skeletons, `ActivitySkeleton`), `EmptyStateView`, `ErrorStateView`, `NoticeCard`/phase-3 notice cards, `CinematicBackdrop`, `SynopsisParser`, `BackdropMath` (unit-tested), `CreditInfoSheet`.
- **Secondary surfaces:** Details status `ModalBottomSheet`, remove `AlertDialog`, `SnackbarHost`; Search `FilterSheet`; Settings Kitsu login and AniList callback dialogs; Appearance reset confirmation; Recommendations editor/picker/delete and Collections create/edit/delete dialogs; Browse/Library/Search `DropdownMenu`s and filter chips.
- **Keys and lists:** user-content lists are generally keyed by stable IDs or composite keys (e.g. anime id, schedule day+episode, collection item). Static selector rows and some simple settings/action rows are not keyed; this is low-risk unless rows become reorderable or stateful.
- **Accessibility code review:** 21 `contentDescription = null` occurrences exist across `ui/`; many are decorative images paired with adjacent text, but the count is not itself a defect list. No TalkBack traversal, font-scale, contrast or touch-target test was run. This remains a device QA item.
- **Reduced motion:** existing appearance/motion settings are retained; no device animation test was run.

---

## 4. Backend data-flow map

The table maps each major flow from UI entry to local/remote persistence. It is based on static tracing; no runtime call graph or network capture was produced.

| # | Flow | UI entry | ViewModel / use case | Repository and remote/local path | Persistence and notes |
|---|---|---|---|---|---|
| 1 | Home/Discover feed | Discover | `DiscoverViewModel` → `GetHomeFeedUseCase` | `AnimeRepositoryImpl.trending/popular/seasonal` → selected provider remote source; library shelf via `ObserveLibraryUseCase`; poster enrichment via artwork pipeline | Remote results cached in Room `anime` via `cacheAll`; feed requests run in parallel; recent library/continue-watching read from Room |
| 2 | Search and Browse | Search filters/results; Browse category grid | `SearchViewModel`/`BrowseViewModel` → `SearchAnimeUseCase` | `AnimeRepositoryImpl.search/filter` → provider remote; local library status lookup; preferences search history | Results cached via `cacheAll`; query/request-key guards discard stale pages; history in DataStore preferences |
| 3 | Library observe and mutate | Library, Details add/status/progress/remove | `LibraryViewModel`, `AnimeDetailsViewModel` → library use cases / `LibraryRepository` | `LibraryRepositoryImpl` under `mutationMutex`: Room reads/writes, update episode progress, mark sync state dirty, record deletes/tombstones where supported | Local Room library + episode progress are source of truth; mutation is later pushed by sync; removal deletes local episode history (see §6) |
| 4 | Anime details and artwork | Details route from any poster/title | `AnimeDetailsViewModel` → `AnimeRepository` + `ArtworkRepository` | Cached details by id; remote details when stale/missing; `ArtworkResolver` → BetterPoster/IMDb id resolution and fallback provider URLs | Room cache + artwork cache entities; Coil network/disk/memory caches; job dedup/cancellation; credits sheet data |
| 5 | Calendar and schedule | Calendar tab | `CalendarViewModel` → `Phase3Repository` schedule APIs | `Phase3RepositoryImpl` prefetches airing schedule for watching entries with `Semaphore(4)` via provider remote, caches schedule rows, joins local library/anime | `schedule_cache` entities; filters/events derived in ViewModel; cancellation-safe suspend calls |
| 6 | Activity and statistics | Profile → Activity | `ActivityViewModel` combines `observeRecentActivity` + `observeLibrary` | `LibraryRepositoryImpl` joins recent `episode_progress` rows with `anime`; library counters from live library table | No remote calls; watch time uses explicit 24-minutes-per-episode heuristic; timeline limit 400 |
| 7 | Authentication / provider connect | Settings connect buttons; Kitsu login dialog; AniList/MAL browser redirect | `SettingsViewModel` → `AuthRepository`; `MainActivity.handleOAuthIntent` for callback | `AuthRepositoryImpl`: AniList implicit token exchange, MAL PKCE verifier/state, Kitsu password login; `OAuthFlowStore` for pending state; `TokenVault` for tokens | `connected_accounts` Room rows + encrypted token vault; refresh serialized with `refreshMutex`; successful callback can trigger auto-sync of the provider |
| 8 | Manual sync and conflict resolution | Settings sync buttons / conflict actions | `SettingsViewModel` → `SyncProviderUseCase` / `SyncRepository` | `SyncRepositoryImpl.syncSingleProvider` (sync mutex) fetches remote library, applies `SyncPlanner.plan`, executes `PushLocal`/`PullRemote`/conflict actions against provider remote and local repositories | Writes `sync_history`, updates sync state baselines/dirty markers, resolves `sync_conflicts`; **does not share `LibraryRepositoryImpl.mutationMutex`** → `A-01`. No periodic library sync worker was found; triggers are manual, conflict resolution, and auto-sync on connect |
| 9 | Artwork resolution and poster caching | Posters/backdrops across Discover, Library, Details, collections, recommendations | ViewModels/Coil request → `ArtworkRepository` / `BetterPosterRepository` | `ArtworkResolver` picks provider/fallback; `BetterPosterRepository`/`ImdbIdResolver` resolve BetterPoster metadata with in-memory poster caches; `PosterCache` bounds entries; Coil fetches images | `cached_artwork` Room rows written transactionally; Coil memory cache ~20% and disk cache 150 MB configured in `AniBasicApplication`; failure paths fall back to provider artwork |
| 10 | Collections | Library → Collections; collection detail | `CollectionsViewModel` / `CollectionDetailViewModel` → `Phase3Repository` | `Phase3RepositoryImpl` → `CollectionDao` / `CollectionItemDao`; item snapshots store anime data | Room `collections` + `collection_items`; mutations cancellation-safe; no remote service |
| 11 | Recommendations | Discover → Recommendations | `RecommendationsViewModel` → `Phase3Repository` + recommendation logic | `RecommendationEngine` ranks local/remote candidates using library/feedback/affinity; batches anime hydration via `AnimeRepository`; feedback and cache writes through DAO | Room `recommendation_cache` / `recommendation_feedback`; picker state observes flows; cancellation-safe cache hydration |
| 12 | Notification settings and delivery | Notifications screen; app startup scheduling | `NotificationSettingsViewModel` → `Phase3Repository` + `NotificationScheduler`; `AniBasicNotificationWorker` → `NotificationEngine` | Settings persisted in `notification_preferences`; scheduler registers/cancels unique periodic WorkManager work with network constraint; worker loads library/schedule/notification state and posts notifications | `notification_log` + notification prefs in Room; Android 13+ permission gate; NEW_SEASON/RECOMMENDATION toggles exist but have no background feed yet (stated in UI); `A-02` affects watchlist reminder copy |
| 13 | Preferences, appearance and profile customization | Appearance, Profile Edit, Settings toggles | `AppearanceViewModel`, `ProfileCustomizeViewModel`, `SettingsViewModel` → `PreferencesRepository` | `PreferencesRepositoryImpl` → DataStore `SessionStore`; theme mode/accent/nav-bar/motion/profile fields flow into `AniBasicTheme` and shell | DataStore preferences (offline, local-only); schema/migration not involved; reset actions update preferences |

### 4.1 Cross-cutting backend observations

- **Error mapping:** repository/suspend failures consistently flow through `appCall` / `runSuspendCatching`; `CancellationException` is rethrown. Worker retries are limited to non-cancellation failures.
- **Sync trigger model:** no periodic library sync worker was found. Library sync happens on manual request, on conflict resolution, and automatically after a provider OAuth connect. This is a product behavior worth confirming, not necessarily a defect.
- **Provider capability matrix:** favourites sync is enabled only for AniList; MAL and Kitsu normalize scores differently. Any sync fix must preserve these mappings and provider-specific request shapes.
- **Offline behavior:** feed, search and details rely on cached Room rows when remote calls fail; calendar uses cached schedule rows; notifications are generated from local data.

---

## 5. Performance investigation and confirmed findings

**Method and limitation:** findings below are from static code and schema inspection. Complexity/query-count statements are code-derived, not measured runtime timings. No frame trace, CPU profile, memory profile, Room query timing or network capture was available. Each performance item states the measurement needed before and after a fix.

### 5.1 Finding index

| ID | Severity | Type | Short title | Primary evidence |
|---|---|---|---|---|
| A-01 | High | Confirmed correctness/data loss | Sync/conflict writes race with local library mutations | `SyncRepositoryImpl.kt:101-185,187-436`; `LibraryRepositoryImpl.kt:50,87-337` |
| A-02 | Low | Confirmed UI copy defect | Escaped `$` leaves literal placeholders in notification and calendar strings | `NotificationEngine.kt:170,172`; `CalendarViewModel.kt:276` |
| A-03 | Medium | Confirmed identity/data integrity | Alternative-title-only matches create duplicate anime rows | `AnimeDao.findByTitle` (`Daos.kt:54-59`); `AnimeRepositoryImpl.findExisting` (`177-186`); `AnimeMatcher.kt:24-35` |
| P-01 | Medium | Performance opportunity | Per-anime cache lookup is up to 5 sequential DAO queries inside a transaction | `AnimeRepositoryImpl.kt:152-186`; `cacheAnimeLocked` |
| P-02 | Medium | Performance opportunity | Sync planning is O(R×L) with linear scans and per-comparison regex normalization | `SyncPlanner.kt:36-45,64,187`; `AnimeMatcher.kt:37-43` |
| P-03 | Medium | Performance/network opportunity | Provider push/fetch write amplification and sequential action execution | AniList `fetchUserLibrary`/`pushEntry` (`161-197,217-229`); MAL `pushEntry` (`111`); Kitsu `pushEntry`/`fetchCurrentAccount` (`129,160`); `SyncRepositoryImpl.kt:237` |
| P-04 | Low–Medium | Performance opportunity | Recent-episode query orders by columns not covered by an index | `EpisodeProgressDao.observeRecent` (`Daos.kt:99-106`); `Entities.kt:106` |
| P-05 | Low–Medium | Performance opportunity | Discover observes library twice and recomputes affinity/ranking in `combine` | `DiscoverViewModel.kt:89-127,144-148` |

### 5.2 Confirmed findings

#### A-01 — High — Sync and conflict resolution can lose concurrent local edits

- **Location:** `data/repository/SyncRepositoryImpl.kt` (`syncSingleProvider` lines ~187–436; `resolveConflictLocked` lines ~101–185) and `data/repository/LibraryRepositoryImpl.kt` (`mutationMutex` line ~50; mutations lines ~87–337).
- **Evidence:**
  - `syncSingleProvider` serializes sync work with `syncMutex` but does not coordinate with `LibraryRepositoryImpl.mutationMutex`.
  - `PushLocal` clears `dirtyProviders` on the latest row (lines ~309–311) and writes the sync baseline from the planned `action.targetState` (lines ~312–318), rather than from what was actually persisted after remote success.
  - `PullRemote` overwrites local fields and clears dirty flags without a timestamp/change-version guard (lines ~266–289).
  - `resolveConflictLocked` performs a remote push before the local write, with no shared transaction or mutation lock.
  - Per-action remote calls and local writes are not enclosed in one atomic transaction.
- **Impact:** a user edit (status, progress, score, favourite, removal) made while sync or conflict resolution is in flight can be overwritten by a stale pull, or can have its dirty flag cleared/stale baseline written so the edit is never pushed and future divergence is not flagged. This is silent loss of user tracking data.
- **Root cause:** two independent mutual-exclusion domains (`syncMutex` vs `mutationMutex`) and non-atomic remote-then-local state transitions; dirty clearing uses planned state rather than a compare-and-set against the current row.
- **Suggested fix direction:** serialize sync application and local mutations through one shared coordinator/mutex, or run the local apply step inside a Room transaction that re-reads the current row; only clear dirty/set baseline when the row still matches the synced snapshot (or retain/requeue a newer local edit). Keep remote I/O outside long DB transactions; apply remote success with a compare-and-set local update.
- **Risk/regression tests:** add deterministic fake-remote tests with suspend gates that pause push/pull/conflict resolution and perform a local edit in between. Assert: edit survives, dirty/outbox remains or is re-pushed, baseline matches latest synced state, no lost update for push, pull and conflict paths. Add pull-vs-edit and conflict-vs-edit cases, plus existing `SyncPlannerTest` regressions.
- **Measurement/verification:** deterministic concurrency tests (lost-update count must be 0) and fault-injection for remote success followed by local failure; later verify manual sync on device/emulator with slow network.

#### A-02 — Low — Literal `${...}` placeholders in user-visible copy

- **Location and evidence:**
  - `notifications/NotificationEngine.kt:170`: `"You're on episode ${'$'}{only.entry.currentEpisode} of ${'$'}{only.anime.preferredTitle}."`
  - `notifications/NotificationEngine.kt:172`: `"${'$'}{only.anime.preferredTitle} is waiting for you in Watching."`
  - `ui/screens/calendar/CalendarViewModel.kt:276`: `"Anime #${'$'}it"`
  - The `${'$'}` pattern emits a literal dollar sign, so the notification/fallback displays `${only.entry.currentEpisode}` / `${only.anime.preferredTitle}` / `#${it}` instead of values.
- **Impact:** watchlist reminders and hidden-title fallback show raw template text; low severity, no data loss.
- **Root cause:** incorrect escaped interpolation in Kotlin string templates.
- **Suggested fix:** use normal interpolation, e.g. `"You're on episode ${only.entry.currentEpisode} of ${only.anime.preferredTitle}."`, `"${only.anime.preferredTitle} is waiting for you in Watching."`, and `"Anime #$it"` (or `"Anime #${it}"`).
- **Risk/regression tests:** assert exact rendered text in `NotificationEngine` tests for numbered-episode and unknown-title cases, and Calendar fallback tests; verify no remaining `${'$'}` occurrences in UI copy.
- **Measurement/verification:** focused unit tests plus grep for the escaped sequence; no performance measurement required.

#### A-03 — Medium — Alternative-title-only matches can create duplicate anime rows

- **Location and evidence:**
  - `AnimeDao.findByTitle` (`data/local/dao/Daos.kt:54-59`) matches only `LOWER(title)`, `LOWER(english_title)` and `LOWER(japanese_title)`; it does not inspect `alternative_titles`, and wrapping columns in `LOWER()` prevents normal use of the `title` index.
  - `AnimeRepositoryImpl.findExisting` (`data/repository/AnimeRepositoryImpl.kt:177-186`) falls back to this query when external-id lookups fail.
  - `AnimeMatcher.titlesMatch` (`domain/sync/AnimeMatcher.kt:24-35`) matches all titles including alternative titles.
- **Impact:** the same anime arriving from another provider with only an alternative-title overlap can be inserted as a second `anime` row. Library entries, progress, artwork and sync identities can then split between duplicates; sync matching may also attach remotely to a different duplicate than the cache created.
- **Root cause:** cache deduplication rules and sync matching rules are inconsistent; alternative titles are stored as a list column with no normalized lookup representation.
- **Suggested fix direction:** make cache identity matching use the same title set as `AnimeMatcher`, either via a normalized title/alias table populated on cache writes, a Room migration, or a candidate query that fetches plausible rows and compares all title fields in code. Avoid `LOWER(column)` predicates on indexed lookups if the table grows. Do not change provider mappings or external-id fields.
- **Risk/regression tests:** unit tests for case/punctuation/alternative-title matching; Room instrumented or repository tests that cache the same title via primary, English, Japanese and alternative titles and assert one row; cross-provider external-ID-overlap and title-only cases.
- **Measurement/verification:** count duplicate `anime` rows after scripted cross-provider cache sequences; verify `EXPLAIN QUERY PLAN` / DAO query count stays bounded.

### 5.3 Performance opportunities (code-derived, not runtime-measured)

#### P-01 — Medium — Cache hydration performs up to 5 sequential DAO lookups per anime

- **Evidence:** `AnimeRepositoryImpl.cacheAll` calls `cacheAnimeLocked` for each item; `findExisting` performs up to five sequential DAO queries (AniList id, MAL id, Kitsu id, IMDb id, title variants) inside the transaction. This is O(5N) query count per feed/search page.
- **Impact:** latency and CPU overhead on large search pages/import batches; holds the cache mutex and DB transaction longer than necessary.
- **Root cause:** per-row point lookups instead of set-based preload/batching.
- **Fix direction:** preload existing rows for all incoming provider IDs/titles in batched queries, build in-memory lookup maps, then upsert in one transaction; preserve merge precedence and `getByIds`/batched DAO pattern already introduced in the prior pass.
- **Risk/regression tests:** existing mapper/cache tests plus tests for duplicate inputs within one batch, external-ID merge, alternative-title merge after `A-03`; ensure provider IDs remain unique.
- **Measurement method:** DAO query-count instrumentation/fake counters and Room timing on a synthetic large batch before/after; then device trace for search page load.

#### P-02 — Medium — `SyncPlanner.plan` matching is O(R×L) and allocates per comparison

- **Evidence:** for each remote track, `available.indexOfFirst { AnimeMatcher.matches(...) }` scans/removes from a mutable list (`SyncPlanner.kt:36-45`); `baselines.firstOrNull` scans per target (`64`, `187`); `AnimeMatcher.normalizeTitle` compiles regexes on each comparison (`AnimeMatcher.kt:37-43`).
- **Impact:** CPU/allocation cost grows quadratically with library size and remote page size; sync planning is on the critical path before network pushes.
- **Root cause:** list linear searches and repeated regex compilation instead of keyed maps/precompiled normalization.
- **Fix direction:** index local targets by provider ID and normalized title keys; precompile normalization regexes or use a small normalization helper cache; consume matched targets in O(1)/amortized O(1); keep deterministic dedup semantics (external IDs first, then titles). Preserve tombstones and existing planner behavior.
- **Risk/regression tests:** extend `SyncPlannerTest` with large synthetic libraries and duplicate/alternative titles, external-ID wins over title, tombstone matching, ordering stability.
- **Measurement method:** unit microbenchmark or timed synthetic test at 100/1,000/5,000 rows, plus allocation/CPU trace; do not optimize away correctness cases.

#### P-03 — Medium — Provider sync write/read amplification and sequential actions

- **Evidence:**
  - AniList `pushEntry` does `SAVE` plus a `FAVOURITE_STATE` query and optional favourite toggle (`AniListRemoteDataSource.kt:217-229`); `fetchUserLibrary` separately paginates favourites (`161-197`).
  - MAL `pushEntry` calls `details(remoteAnimeId)` after the write (`MalRemoteDataSource.kt:111`).
  - Kitsu `pushEntry` calls `details` after the write (`KitsuRemoteDataSource.kt:160`) and `fetchCurrentAccount` when creating (`129`).
  - Sync actions execute sequentially (`SyncRepositoryImpl.kt:237`).
- **Impact:** extra HTTP requests per entry, longer sync time and more rate-limit exposure; on large libraries this dominates sync duration.
- **Root cause:** post-write detail refetches to build return state, favourite checks done eagerly, sequential action loop.
- **Fix direction:** avoid redundant detail/favourite calls when the write response/known state is sufficient; cache favourite state during library fetch; execute independent read-only fetches concurrently with a bounded semaphore if provider rate limits permit. Any concurrency change must preserve rate-limit/backoff handling and ordering guarantees for conflicting writes. Treat as an optimization to validate against provider API behavior, not a blind rewrite.
- **Risk/regression tests:** record HTTP requests with an OkHttp interceptor/fake client and assert minimum required call count; test partial failure/retry and rate-limit responses; preserve provider mapper tests.
- **Measurement method:** count requests and measure end-to-end sync time on a fixed fake remote library (e.g. 50/200 entries), then on device with a test account; confirm no extra 429s or lost updates.

#### P-04 — Low–Medium — Recent-episode ordering lacks a matching index

- **Evidence:** `EpisodeProgressDao.observeRecent` orders by `watched_at DESC, episode_number DESC` (`Daos.kt:99-106`), while the entity's index is `(anime_id, episode_number)` (`Entities.kt:106`).
- **Impact:** SQLite must scan and sort episode progress rows for Activity/statistics as history grows; likely low at current data sizes but scales with watch history.
- **Root cause:** query ordering does not match an index.
- **Fix direction:** add an index such as `(watched_at DESC, episode_number DESC)` (or `(watched_at, episode_number)` depending on query plan) in a future Room migration, export and commit schema history, and add a migration test. Do not alter the current v5 database without a version bump.
- **Risk/regression tests:** migration test `5→6` preserving rows; DAO ordering test for equal timestamps; `EXPLAIN QUERY PLAN` assertion if practical.
- **Measurement method:** compare `EXPLAIN QUERY PLAN` before/after and query timing on a synthetic large `episode_progress` table.

#### P-05 — Low–Medium — Discover observes library twice and recomputes ranking on every emission

- **Evidence:** `DiscoverViewModel` combines two separate `observeLibrary` flows (`DiscoverViewModel.kt:89-94`) and recomputes genre affinity plus candidate ranking/sorting inside `combine` (`99-127`); collection runs in `viewModelScope` (`144-148`).
- **Impact:** duplicate Room observers/subscriptions and repeated ranking work when library changes; could cause extra recomposition/data work on Discover. Existing poster enrichment is already bounded with `Semaphore(4)` (`188-203`), so this is not the only concurrency control in the screen.
- **Root cause:** derived library projections are collected separately and heavy ranking is performed synchronously in the default ViewModel dispatcher on each combination.
- **Fix direction:** derive continue-watching/recently-updated/tracked-status from one library flow using `map`/`combine` once; move pure ranking to a testable function and optionally compute on `Dispatchers.Default` with conflation/cancellation. Keep existing UI semantics.
- **Risk/regression tests:** existing `Discover`/use-case tests plus a new ViewModel test asserting no duplicate library collection and correct ranking/affinity results; stale result guard tests.
- **Measurement method:** count library flow subscriptions in a fake repository, measure recomputation count on library emissions, then use a device macrobenchmark/frame trace for Discover scrolling.

### 5.4 Existing mitigations that reduce risk

- Home feed requests are parallel (`UseCases.kt:49-56`).
- Discover poster enrichment and schedule prefetch are bounded with `Semaphore(4)`.
- Library uses a single library observer and filtered/counted derivation in the ViewModel.
- Cache writes and artwork writes are batched/transactional; sync performs a single anime lookup per remote item in the prior pass.
- Search/Browse have stale-request guards; Discover/Details cancel or deduplicate jobs; ViewModel work uses `viewModelScope`.
- Coil memory/disk caches are configured; `PosterCache` has bounded LRU-style maps.

### 5.5 Speculative ideas — not confirmed defects

These were noted during review but have no confirmed impact or measurement; do not prioritize without data:

- **S-01:** Coil's static memory/disk cache percentages may not be ideal for low-RAM devices; needs memory profiling on target devices before changing.
- **S-02:** In-memory poster/IMDb caches are bounded, but hit/miss ratios and eviction behavior under rapid rail scrolling are unmeasured; needs a device trace.
- **S-03:** Notification worker scheduling/battery behavior is constrained by WorkManager and user settings, but no battery/Doze measurement exists; only investigate if device QA shows delayed/missed notifications.
- **S-04:** Compose recomposition hotspots across Discover/Details hero and poster grids were not traced; do not refactor based on reading alone.

### 5.6 Other verified observations (not performance findings)

- Notification settings UI explicitly notes that `NEW_SEASON` and `RECOMMENDATION` categories have no background feed yet (`NotificationSettingsScreen.kt:427-429`).
- README hero alt text still says `1.4.0` while the release text/version/APK path are updated to `2.0.0`; minor documentation inconsistency.
- Release build has `isMinifyEnabled = true` and `isShrinkResources = true` with no custom release signing config; release APK/R8 verification is still outstanding.

---

## 6. Data-loss and migration risks

| Risk | Severity | Evidence / current state | Impact | Mitigation / next step |
|---|---|---|---|---|
| Concurrent sync vs local edit loses data | High | `A-01`: separate sync/mutation locks; dirty flag cleared from planned state; non-atomic remote-then-local writes | Silent loss of progress/status/score edits or future push suppression | Fix `A-01` first; add deterministic concurrency tests before broader sync changes |
| Duplicate anime rows from alternative-title matches | Medium | `A-03`: cache lookup ignores alternative titles while sync matcher uses them | Split library/progress/artwork identity across duplicate rows | Align title identity; add migration-safe dedup/repair strategy if duplicates already exist (do not delete user rows blindly) |
| Library removal deletes episode history | Medium (product/data retention) | `LibraryRepositoryImpl` removal path deletes local episode progress related to the removed entry (verified in code review) | Re-adding an anime loses watch history/timeline stats; no undo/export was found | Confirm intended UX; if not intended, retain progress or add undo/confirmation; regression test remove→re-add |
| Room schema history is not version-controlled | Medium process risk | `AniBasicDatabase` has `exportSchema = true`; `app/schemas/app.anibasic.android.data.local.AniBasicDatabase/5.json` exists locally (45,050 bytes) but `.gitignore:12` ignores `/app/schemas/` and `git ls-files app/schemas` is empty | Future migrations can be written without a committed baseline to test against; schema drift may go unnoticed | Decide whether to commit exported schema history (requires changing ignore policy) or generate/compare in CI; before any DB version bump, capture schema 5 and add migration tests |
| No migration tests / no `androidTest` source set | Medium | `app/src/androidTest` does not exist; only JVM unit tests are present | Migration SQL (1→2, 2→3, 3→4, 4→5) and future 5→6 changes are unverified against real SQLite/Room | Add Room migration tests and instrumented tests when an emulator/device is available; at minimum add schema validation and migration SQL review |
| App backup disabled; no local export/import found | Medium (data portability) | Manifest `android:allowBackup="false"` and `fullBackupContent="false"`; no user-facing backup/export feature was found in code review | Uninstall, clear-data or lost device permanently removes local-only library/history/collections unless provider sync can rebuild it; local-only collections/activity/notification logs are not synced | Confirm product requirement; if portability is expected, add explicit export/import or backup design separately; document current behavior |
| Token vault key loss / account cleanup | Medium (needs device test) | `TokenVault` uses Android Keystore-backed encryption for provider tokens; token/account rows persist separately from token material. Code review did not include key-invalidation or multi-account cleanup device tests | Keystore key invalidation/device credential changes can make stored tokens unreadable; stale account rows could remain until reconnect/disconnect handling runs | Add fault/device tests for decrypt failure and reconnect/cleanup; ensure failures map to unauthorized/reconnect rather than crashing; never log tokens |
| Provider sync partial failure | Medium | `A-01` non-transactional per-action writes; remote calls can fail mid-sync with local state changed/queued | Partial sync state can show a row as clean or baseline-stale; retry semantics need verification | Apply compare-and-set/atomic action completion in `A-01`; test mid-sync failure, retry and cancellation preserving dirty state |
| Database downgrade / corruption handling | Low–Medium | No destructive fallback migration configured; only explicit migrations are registered | Unexpected schema mismatch fails rather than silently wiping data (safer for data loss), but users may be stuck if a migration is missing | Keep explicit migrations, verify every version path in tests, and avoid `fallbackToDestructiveMigration` unless explicitly approved |

> Note: the local schema file exists; the risk is that it is not tracked/committed, not that it is absent. No schema or stored data was changed in commit `0822ada` (DB remains v5).

---

## 7. Test coverage gaps

### 7.1 Current coverage summary

- **Unit tests:** 22 files under `app/src/test`, 178 tests, all passing on commit `0822ada`.
- **Covered areas include:** `AppResult` cancellation/error mapping, AniList credit/details/filter parsing, mappers, remote data-source behavior, preferences, artwork resolver/BetterPoster provider, domain models and search filters, phase-3 logic, `SyncPlanner`, home-feed use case, backdrop math, synopsis parser, and several ViewModels (including Details, Search, etc. as listed by the test tree).
- **Not covered / missing:**
  - No `app/src/androidTest` directory and no Room/DAO/migration instrumentation tests.
  - No repository-concurrency tests for `A-01` race or sync/pull/conflict ordering.
  - No `NotificationEngine` copy/formatting tests or WorkManager scheduler tests; `A-02` escaped placeholders were not caught.
  - No calendar placeholder fallback test.
  - No UI journey/Compose interaction tests; no device/emulator smoke test.
  - No TalkBack/accessibility or large-font/contrast checks.
  - No baseline profile/macrobenchmark/frame or memory measurement tests.
  - No explicit cross-provider identity/alternative-title regression test (`A-03`).
  - No provider request-count/write-amplification tests (`P-03`).
  - No release build/R8/minified smoke verification; only debug APK verified.

### 7.2 High-value tests to add with the fixes

| Fix | Minimum test to add |
|---|---|
| `A-01` sync race | Fake remote with gates; concurrent local mutation during push/pull/conflict; assert no lost update/dirty flag and correct baseline. Also mid-sync failure/retry. |
| `A-02` copy | Exact notification watchlist strings and calendar hidden-title fallback string. |
| `A-03` identity | Cross-provider alternative-title-only cache test asserting a single `anime` row; case/punctuation variants. |
| `P-01` cache batching | DAO query count or fake-count assertion for a multi-item batch; duplicate merge cases. |
| `P-02` planner scaling | `SyncPlannerTest` correctness with large/duplicate libraries; timed synthetic benchmark optional. |
| `P-03` network | Interceptor request-count tests for provider push/fetch; retry/rate-limit behavior. |
| `P-04` index | Room migration test and query-plan/ordering test. |
| `P-05` Discover | Fake library flow subscription count and ranking recomputation test. |
| Schema/migration | Exported schema baseline + `MigrationTestHelper` tests for all existing paths; future 5→6. |

---

## 8. Prioritized implementation plan

The plan preserves the existing design system, Room v5 data/schema, provider mappings, offline-first behavior and APK/version rules. Do not combine broad refactors with fixes.

### P0 — Data safety and migration baseline

1. **Fix `A-01` sync/local mutation race (first code change).**
   - Introduce a shared coordination point or compare-and-set apply step so sync, conflict resolution and library mutations cannot interleave to lose edits.
   - Apply remote results atomically with the local row update; clear dirty/set baseline only if the row still matches the synced snapshot; retain/requeue newer local edits.
   - Add deterministic fake-remote concurrency tests for push, pull, conflict and mid-sync failure.
   - Acceptance: concurrency tests pass; existing 178 tests pass; manual sync behavior unchanged for single-threaded flows.

2. **Protect Room schema history and migration tests.**
   - Decide whether to track exported schema 5 or generate/verify it in CI; do not silently alter `.gitignore` without owner approval.
   - Add a migration-test harness once the test environment/emulator is available; verify `1→5` paths and row preservation.
   - Acceptance: future schema changes cannot land without a committed/generated baseline and migration test.

3. **Document/confirm data-retention behavior.**
   - Confirm whether removal should delete episode history and whether local-only data requires export/backup. Do not change product behavior without owner confirmation.
   - Acceptance: decision recorded in `PROGRESS.md`; if changed, regression test remove→re-add.

### P1 — Correctness and high-value performance fixes

4. **Fix `A-03` cross-provider identity alignment.**
   - Make cache lookup and sync matcher share title-set semantics; plan normalized alias lookup or candidate matching without breaking external-ID precedence.
   - Add alternative-title, case/punctuation, and cross-provider tests; if a migration is required, export schema and add migration test.
   - Acceptance: no duplicate row for tested cross-provider sequences; sync planning attaches to the same row.

5. **Fix `A-02` literal placeholders.**
   - Replace escaped interpolation in `NotificationEngine` and `CalendarViewModel`; add exact-string tests.
   - Acceptance: notification/calendar tests pass; grep shows no unintended `${'$'}` copy templates.

6. **Implement `P-01` batched cache hydration.**
   - Preload existing rows and upsert in one transaction while preserving merge precedence.
   - Acceptance: batch tests pass and DAO query count drops from O(5N) to O(1) batches.

7. **Implement `P-02` keyed `SyncPlanner` matching.**
   - Build ID/title indexes and precompiled normalization; preserve planner semantics.
   - Acceptance: existing `SyncPlannerTest` plus large/duplicate cases pass; synthetic timing shows improvement (record before/after only when measured).

8. **Investigate and trim `P-03` provider requests.**
   - Start with request-count tests and only remove redundant calls where provider response semantics allow it; respect rate limits before adding bounded concurrency.
   - Acceptance: request-count tests document minimal calls; no new rate-limit/lost-update failures.

### P2 — Measured polish and QA

9. **Optimize `P-04`/`P-05` after measurement.**
   - Add index via a deliberate future migration with schema history/migration tests; reduce duplicate Discover observers and move pure ranking to a testable function.
   - Acceptance: query-plan/subscription/recompute tests pass; device frame trace shows no regression/improvement.

10. **Device QA pass (blocked in current environment).**
    - Install/launch debug APK, exercise all 15 routes and secondary dialogs/sheets/menus, offline/partial-failure behavior, OAuth redirects, Kitsu/MAL login, manual sync/conflicts, notification permission and delivery, TalkBack/font-scale/reduced motion.
    - Acceptance: signed-off checklist with device/Android version and any defects filed.

11. **Release verification.**
    - Verify release signing configuration decision, R8/minified build behavior, and produce release artifact under `releases/v<versionName>/` with a version bump if target exists, per AGENTS.md.
    - Acceptance: release build tested on device; metadata and SHA recorded.

### Verification commands (when build environment is available)

Use JDK 17 and the configured Android SDK; do not upgrade dependencies as part of these fixes.

```powershell
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:lintDebug
.\gradlew.bat :app:assembleDebug
```

For future instrumentation/migration tests (requires emulator/device):

```powershell
.\gradlew.bat :app:connectedDebugAndroidTest
```

---

## 9. Limitations and evidence boundaries

- This audit is static plus prior-build evidence; **no runtime measurement** was taken for `P-01`–`P-05`, so their severity reflects code complexity/risk, not measured latency or jank.
- **No device/emulator** was available for install/launch, UI interaction, network/offline, notification delivery, OAuth redirect or TalkBack checks.
- **No instrumentation/migration tests** exist or were run; Room migration SQL was reviewed but not executed against test databases.
- **No profiler trace**, frame timing, memory graph or network capture was produced.
- Provider behavior (rate limits, post-write response contents, OAuth flows) was reviewed from client code, not verified against live provider APIs.
- The report intentionally distinguishes confirmed defects (`A-01`–`A-03`), code-derived performance opportunities (`P-01`–`P-05`), and speculative ideas (`S-01`–`S-04`). Speculative items should not be treated as confirmed problems.

---

## 10. Phase 2 remediation status

This section records work completed after the audit above on branch `anibasic-2.0-overhaul`; `0822ada` remains untouched.

### Completed fixes and commits

- **`3e443b8` — Fix A-01 sync and local edit race with CAS transactions.** Added shared `LibraryMutationCoordinator` used by both `LibraryRepositoryImpl` and `SyncRepositoryImpl`; sync actions carry expected local state/updatedAt, push snapshots are taken before the network call, and acknowledgements/baselines apply only if the row still matches the pushed snapshot. Deletions/tombstones and conflict resolution are guarded transactionally; failed requests/retries preserve dirty state and newer local edits. Regression coverage: 8 deterministic gated-remote tests in `SyncRepositoryConcurrencyTest`.
- **`469d2b0` — Fix A-03 cross-provider identity matching and cache deduplication.** Shared `AnimeMatcher` now applies provider-ID conflict veto, external-ID priority, exact normalized primary-title matching with compatible year/format, and alias-only matching only with a known equal year plus corroborating format/episode/studio metadata; unsafe fuzzy containment was removed and title normalization is Unicode-aware with deterministic ranking. `AnimeDao.findByTitleNeedle` checks all title columns including JSON alternative titles; `AnimeRepositoryImpl` uses deterministic candidate ranking and sanitizes conflicting provider IDs so a merge never steals another row's provider ID and preserves the previous canonical title in alternative titles. No destructive duplicate merge was added. Regression coverage: `AnimeMatcherTest` and Robolectric `AnimeIdentityCacheTest`.
- **`50c9cb1` — Fix A-02 notification and calendar copy interpolation.** Replaced escaped interpolation in `NotificationEngine`/`CalendarViewModel`; extracted pure copy helpers `watchlistReminderBody` and `calendarHiddenTitleLabel`; exact-string tests in `WatchlistReminderCopyTest` and `CalendarHiddenTitleTest`; grep confirms no escaped interpolation patterns remain in app sources.
- **`17e13bc` — Track Room v5 schema and add 1-to-5 migration test.** Removed `/app/schemas/` from `.gitignore` and committed `app/schemas/app.anibasic.android.data.local.AniBasicDatabase/5.json`. Room remains at v5 with existing explicit `DatabaseMigrations.ALL` unchanged and no destructive fallback. Robolectric `DatabaseMigrationTest` creates a legacy v1 SQLite database, runs 1→2→3→4→5, validates the Room v5 schema, and checks preserved anime/library/episode/user_preferences data, new column defaults and Phase 3 tables.
- **2.0.1 build/version commit.** Bumped `versionName` to `2.0.1` and `versionCode` to `8` per `AGENTS.md` because `releases/v2.0.0/AniBasic-2.0.0-debug.apk` already exists; the prior APK was left untouched and the new export is `releases/v2.0.1/AniBasic-2.0.1-debug.apk`.

### Data-retention and backup behavior (documented, not changed)

- `LibraryRepositoryImpl.removeAnime` deletes local `episode_progress` rows for the removed anime. This is existing product behavior and was intentionally not changed without owner confirmation; re-adding an anime can lose local watch history.
- `AndroidManifest.xml` sets `allowBackup="false"` and `fullBackupContent="false"`, and `res/xml/data_extraction_rules.xml` excludes `root`, `file`, `database` and `sharedpref` from both cloud backup and device transfer. No local export/import feature exists. These behaviors were left unchanged and need an explicit product decision if portability is required.

### Verification results (actual, on 2.0.1)

- `.\gradlew.bat :app:testDebugUnitTest` — exit 0; **28 suites, 213 tests, 0 failures, 0 errors, 0 skipped**.
- `.\gradlew.bat :app:lintDebug` — exit 0; **35 warnings**: 18 `GradleDependency`, 16 `NewerVersionAvailable`, 1 `AndroidGradlePluginVersion`; no code errors. Version notices intentionally left.
- `.\gradlew.bat :app:assembleDebug` — exit 0; exported `releases/v2.0.1/AniBasic-2.0.1-debug.apk` (23,138,244 bytes, SHA-256 `818B4181BFC4AE8C45C78C362D9ABCD95BF372E2C50F2324D6B4C0E2B02C2BFA`). The prior `2.0.0` APK remains at SHA-256 `AA8643602F08DB1869B18A924117A1FE3FF01E1127EF8981494F7F74309E6A12`.
- **Not executed:** device/emulator install/launch, UI/TalkBack/offline QA, instrumented `connectedDebugAndroidTest` migration/UI tests, runtime performance profiling, and live provider API checks. These remain open risks; the migration test is Robolectric/JVM only, not an on-device Room migration test.

---

## 11. Phase 3 screen-by-screen UI overhaul status (release 2.0.2)

This section records the UI overhaul completed on branch `anibasic-2.0-overhaul` after Phase 2 (`f7c7cdc`); all Phase 2 commits and `0822ada` remain intact and nothing was pushed. The overhaul stays inside the existing Floating Cinematic / Ink & Ember identity and changes only UI-layer Kotlin sources (no ViewModel, domain, repository, Room schema, provider, dependency or stored-data changes).

### Reusable components and shared surfaces

- **`ui/components/EditorialComponents.kt` (new):** `AniScreenHeader` (eyebrow, title, optional subtitle, optional back button, optional trailing slot, status-bar and horizontal-padding escape hatches), `AniMetaChip`, `AniStatTile`, `AniActionRow` (64dp minimum action row with leading icon medallion, supporting text and optional trailing text).
- **`ui/components/AniComponents.kt`:** refined shared `SectionHeading` (accent bar, editorial eyebrow/title/subtitle, optional action, own horizontal padding), `AniPoster`, `EmptyStateView` and `ErrorStateView`.
- **`ui/components/Skeletons.kt`:** `DiscoverSkeleton` and `DetailsSkeleton` hero heights now follow the new responsive hero formulas (`LocalAppDimensions`); `LibrarySkeleton`, `ActivitySkeleton` and `ProfileSkeleton` mirror the editorial headers, stat tiles/cards and rows; `SectionHeadingSkeleton` includes the accent bar. Shared shimmer clock and reduced-motion fallback unchanged.
- **`ui/navigation/AniBasicNav.kt`:** floating bottom bar keeps style/label/compact variants, transitions and tab semantics; tab items gained `pressScale` feedback that respects reduced motion.
- **`ui/screens/settings/SettingsScreen.kt` shared pieces:** `SectionLabel` gained an accent bar; `SettingLinkRow` gained press feedback, button role and arrow medallion.
- **`ui/screens/details/CreditInfoSheet.kt`:** accent-bar section labels, `AniMetaChip` occupations, `RatingBadge` on work posters, press feedback on credit work cards and character chips.
- Motion/interaction helpers reused across screens: `Modifier.pressScale` with remembered `MutableInteractionSource`, `clickable(interactionSource, indication = null, role = Role.Button)`, `rememberReducedMotion`, `AppMotion`, stable Lazy keys, existing `AniPill`/`AniCard`/`AniIconButton`/`RatingBadge` primitives.
- Dialogs/sheets/menus reviewed: alert dialogs across Collections, Collection Detail, Recommendations, Settings, Appearance and Anime Details left consistent; Search filter sheet and Anime Details add sheet retained; Browse and Library sort dropdowns retained; Credit Info sheet refined as above.

### Screen coverage (all 15 routes)

1. **Discover** — rebuilt hero with metadata chips and provider/refresh chrome, recommendation spotlight, continue-watching surface cards, unified poster rails, ranked seasonal cards, recent-library cards, consistent loading/empty/error states; feed order, enrichment, quick-add and episode increment unchanged.
2. **Search** — editorial header, catalog selector label, refined filter summary, accent section labels, result cards with poster rating badge and press feedback, restyled filter sheet; debounce, provider choice, filters, suggestions, history and pagination unchanged.
3. **Library** — editorial header with view toggle, `AniStatTile` summary row, filter pills/tools, `AniActionRow` Collections shortcut, refined list rows and grid cells; single-observer filtered/counts flow, filters, sorting and +1 logging unchanged.
4. **Anime Details** — responsive capped hero with accented rating chip, inset episode/progress console, restyled trailer/story/related/credits/facts/notes sections; cancellation, job dedup, backdrop/overlay tokens and all library actions unchanged.
5. **Calendar** — editorial header with refresh action, poster-led next-episode countdown card, `SectionHeading` sections, meta-chip day counts and countdowns, press-scale navigation; month/week/upcoming modes, filters, hide/unhide, local timezone, cache and cancellation safety unchanged.
6. **Profile** — editorial header, 2x2 `AniStatTile` summary and watch-stats grids, `AniActionRow` preference links, refined connected-account, sync, conflict, history and identity surfaces; sync/conflict resolution, visibility flags and navigation unchanged.
7. **Profile Customize** — shared editorial header with back affordance, refined preview and stats/visibility sections; profile fields, favourite anime/genre pickers, accent/theme selection, visibility toggles, preview and save unchanged.
8. **Collections** — editorial header with create action, press-scale cover cards with meta chips, refined footer actions and editor/delete dialogs; collection CRUD, cancellation safety and tiny-radius cleanup preserved.
9. **Collection Detail** — editorial back header, `SectionHeading` for manual order, meta-chip hero facts, `RatingBadge` and press feedback on item posters; cached hydration batching, picker/editor/delete flows and manual ordering unchanged.
10. **Recommendations** — editorial back header with refresh action, rating-badged poster cards with inset reason callouts and press feedback, feedback pills, library/collection actions and collection picker; cache notes and picker collector fix preserved.
11. **Notifications** — editorial header with explanatory subtitle, refined permission card with system-access status, accent-bar section labels for master/category/timing/quiet-hours/title-filter/recent-alert cards; permission launcher, resume refresh, toggles, steppers, title pills and alert log unchanged.
12. **Settings** — editorial header, accent-bar `SectionLabel`, refined `SettingLinkRow`, all appearance shortcut/inline theme+accent, account connect/disconnect, catalog/sync, conflict policy, data actions and Kitsu/AniList dialogs preserved.
13. **Appearance** — editorial header with subtitle, accent-bar section labels, press feedback on style cards; theme/accent/custom shades, style presets, background/chrome/motion/layout/nav/discover sections, reset/restore dialog unchanged.
14. **Activity** — editorial header, hero episodes-logged/watch-time card with a 2x3 `AniStatTile` grid, `SectionHeading` sections for mix/genres/months/timeline, meta-chip day counts and episode labels, press-scale timeline rows; stats, streak, mix, genre, monthly chart, timeline and empty states preserved.
15. **Browse** — editorial header with title-count chip, accent-bar catalog/genre filter labels, press-scale sort pill with role semantics; categories, providers, genres, sort, infinite pagination, load-more, retry and footer states unchanged.

### Files changed in Phase 3 (commits `5b8f1a4` .. `4fcf1a6`)

- Added: `app/src/main/java/app/anibasic/android/ui/components/EditorialComponents.kt`.
- Modified: `AniComponents.kt`, `Skeletons.kt`, `AniBasicNav.kt`, `CreditInfoSheet.kt`, and the 15 screen files `DiscoverScreen.kt`, `SearchScreen.kt`, `LibraryScreen.kt`, `AnimeDetailsScreen.kt`, `CalendarScreen.kt`, `ProfileScreen.kt`, `ProfileCustomizeScreen.kt`, `CollectionsScreen.kt`, `CollectionDetailScreen.kt`, `RecommendationsScreen.kt`, `NotificationSettingsScreen.kt`, `SettingsScreen.kt`, `AppearanceScreen.kt`, `ActivityScreen.kt`, `BrowseScreen.kt`; `app/build.gradle.kts` (version), `README.md` (release summary/test count/current APK). Working docs `PROGRESS.md` and `AUDIT_REPORT.md` remain untracked; pre-existing plan docs were left untouched.
- Commit series: `5b8f1a4` (foundation + Discover), `1b7ec12` (Details/Library/Search), `7a2a70f` (Calendar/Profile/Profile Customize), `8dabc23` (Collections/Collection Detail/Recommendations), `4644b2d` (Notifications/Settings/Appearance/Activity/Browse), `018d48d` (skeletons/navigation/credit sheet), `4fcf1a6` (version 2.0.2).

### Preserved behavior and constraints

- All Phase 2 reliability work remains: A-01 mutation coordinator + CAS sync transactions, A-03 deterministic `AnimeMatcher` policy, A-02 notification/calendar interpolation, Room v5 with tracked `5.json` and Robolectric 1→5 migration test; provider integrations, offline-first cache fallbacks, OAuth flows, notification scheduling, sync/conflict handling, collection CRUD and manual ordering, recommendation feedback/picker, calendar hiding/timezone logic, search debounce/pagination and library filters/+1 are unchanged.
- No screens, features, dependencies, permissions, schema versions or stored data were removed or altered destructively; no destructive automatic duplicate merge was introduced.
- Reduced motion is respected by all new press-scale feedback; selected pills/tabs keep semantics; font scaling uses existing Material typography/sp values; artwork continues through Coil via `RemoteArtwork`.

### Verification results (actual, on 2.0.2)

- `.\gradlew.bat :app:testDebugUnitTest` — exit 0; **28 suites, 213 tests, 0 failures, 0 errors, 0 skipped**.
- `.\gradlew.bat :app:lintDebug` — exit 0; **35 warnings**: 18 `GradleDependency`, 16 `NewerVersionAvailable`, 1 `AndroidGradlePluginVersion`; 0 code errors. Version notices intentionally left.
- `.\gradlew.bat :app:assembleDebug` — exit 0; exported `releases/v2.0.2/AniBasic-2.0.2-debug.apk` (23,154,628 bytes, SHA-256 `A2DF8736CE1E70EDDDBC6742E6AF9CDA2115EC8DB99EC7C77E144A5814EC9BFF`). Prior `releases/v2.0.1/AniBasic-2.0.1-debug.apk` (`818B4181BFC4AE8C45C78C362D9ABCD95BF372E2C50F2324D6B4C0E2B02C2BFA`), `v2.0.0` (`AA8643602F08DB1869B18A924117A1FE3FF01E1127EF8981494F7F74309E6A12`) and all older APKs verified unchanged; no APK was overwritten.
- **Remaining gaps:** no device/emulator was available, so visible UI interaction, visual layout on real densities, font-scale/TalkBack accessibility, reduced-motion runtime behavior, notification permission/delivery, OAuth redirects, offline/slow-network behavior, instrumented `connectedDebugAndroidTest` tests and runtime performance measurements were not executed. These need a device QA pass before treating the visual overhaul as device-verified.

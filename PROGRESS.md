# AniBasic 2.0 — Progress Tracker

> Update this file after every meaningful work session. Keep it factual. Do not mark a task complete until its implementation and verification are finished.

## Current baseline

- Repository: https://github.com/kusokohei/AniBasic-2.0.git (origin; plan text mentions RustyBEAST1/AniBasic)
- Baseline branch: `main`
- Baseline commit: `b0fc86c`
- App version: `1.4.0` (versionCode 6) before this pass; `2.0.0` (versionCode 7) on `0822ada`; `2.0.1` (versionCode 8) after Phase 2 fixes; `2.0.2` (versionCode 9) after Phase 3; `2.2.0` (versionCode 11) on `e7cfd3b`; `2.3.0` (versionCode 12) on `2a80a86`; `2.3.1` (versionCode 13) on `8e1af48`; `2.3.2` (versionCode 14) with a bundled AniList API client ID for one-tap sign-in; `2.4.0` (versionCode 15) with the Midnight Glass UI overhaul; `2.4.1` (versionCode 16) with the reference-driven Profile, Calendar and Anime Details restyle; now `2.7.5` (versionCode 24) with Details/Staff & Credits redesign, in-app official YouTube trailer playback and an English/Japanese Preferred anime title setting; `2.7.4` (versionCode 23) with romaji title preference (Kitsu `en_jp` display title, no native Japanese title in Details alternate-title line); `2.7.3` (versionCode 22) with bug fixes (reopened completed titles on progress drop, cleared orphaned favourites/episode history on sync deletions, ordered notification-settings persistence, honest collection add errors, 64-bit airing timestamps, unique notification PendingIntent request codes); `2.7.2` (versionCode 21) with the full-app mockup audit pass; `2.7.1` (versionCode 20) with the gold mockup polish pass (monogram initials, dynamic synopsis overflow toggle, calendar timeline line endpoints, real collection shelf names, sliders filter icons, nav capsule rim highlight); `2.7.0` (versionCode 19) with the five-screen gold mockup clone (Anime Detail, Staff & Credits, Search, My Library, Airing Calendar) and stronger glass translucency; `2.6.0` (versionCode 18) with the Smoked Gold follow-up polish (launcher/fallback artwork, defaults, warm overlays); earlier `2.5.0` (versionCode 17) with the Smoked Liquid Glass × Material 3 Expressive · Warm Gold Edition UI overhaul
- Working tree before changes: clean except pre-existing untracked plan documents (`00_MASTER_PLAN.md` … `07_RELEASE.md`, `PROGRESS.md`)
- Development branch: `anibasic-2.0-overhaul`
- Build environment note: host default Java 27 crashes bundled Kotlin tooling; verified builds used JDK 17 and an Android SDK supplied via environment variables.

## Status legend

- [ ] Not started
- [~] In progress
- [x] Completed and verified
- [!] Blocked or needs owner decision

## Phase 0 — Audit

- [x] Git and baseline inspection
- [x] Read project instructions and documentation
- [x] Architecture inventory
- [x] Full screen/navigation inventory
- [x] UI component inventory
- [x] Backend data-flow map
- [x] Confirmed defect/performance findings
- [x] Baseline test results (`:app:testDebugUnitTest` exited 0 before the final clean rerun; initial run overlapped edits)
- [~] Audit report produced (`AUDIT_REPORT.md`); owner review pending

## Phase 1 — Design system

- [x] Existing visual language documented
- [~] Design tokens centralized: added semantic artwork-overlay, preview-swatch, neutral-status and `AniRadius.tiny` tokens and replaced flagged raw values and tiny radii; broader per-screen token sweep not exhaustive
- [x] Shared component inventory completed
- [~] Shared components standardized: existing `AniComponents`/skeletons reused; skeleton line radii routed through `AniRadius.tiny`; no broad component rewrite
- [~] Loading/empty/error/offline states standardized: existing states preserved; Phase 3 skeletons aligned to the redesigned hero/editorial layouts; code-reviewed per screen, not device-verified
- [~] Accessibility and reduced motion reviewed: reduced motion respected by new `pressScale` feedback, button/link roles and selected-tab semantics added, labels/font scaling preserved; no TalkBack/device verification performed

## Phase 2 — UI overhaul

- [x] Discover: complete Phase 3 redesign — tighter immersive hero with metadata chips and provider/refresh chrome, editorial recommendation spotlight, redesigned continue-watching surface cards, unified poster rails, ranked seasonal cards, recent library cards, consistent section/empty/error states; existing feed order, enrichment, quick-add and episode increment preserved
- [x] Search: complete Phase 3 redesign — editorial screen header, catalog selector label, refined filter summary, editorial section labels, redesigned result cards with poster rating badge and press feedback, restyled filter sheet; all query/provider/filter/suggestion/history/pagination behavior preserved
- [x] Library: complete Phase 3 redesign — editorial header with view toggle, `AniStatTile` summary row, consistent filter pills/tools, `AniActionRow` Collections shortcut, refined list rows and grid cells; single-observer filtered/counts flow, filters, sorting and +1 logging preserved
- [x] Anime details: complete Phase 3 redesign — tighter responsive hero with accent rating chip, inset episode/progress console inside the control deck, restyled trailer/story/related/credits/facts/notes sections; overlay/scrim tokens, job dedup/cancellation and all actions preserved
- [x] Calendar: complete Phase 3 redesign — editorial screen header with refresh action, poster-led next-episode card with countdown pill, section headings for unscheduled/hidden titles, meta-chip day counts, press-scale calendar navigation and refined event rows; suspend cancellation safety, month/week/upcoming modes, filters, hide/unhide and local-zone timing preserved
- [x] Profile/statistics: complete Phase 3 redesign — editorial screen header, `AniStatTile` summary and stats grids, shared `AniActionRow` preference links, refined connected-account/sync/conflict/history/identity surfaces; neutral cancelled-status token, sync/conflict resolution and visibility flags preserved
- [x] Profile customize: complete Phase 3 redesign — shared editorial header with back affordance, refined preview and stats/visibility sections; all profile fields, picks, accent/theme choices and save/dismiss behavior preserved
- [x] Collections: complete Phase 3 redesign — editorial header with create action, press-scale collection cards with accent covers and meta chips, refined footer actions and editor/delete dialogs; tiny-radius token cleanup, cancellation safety and all collection CRUD preserved
- [x] Collection detail: complete Phase 3 redesign — editorial back header, section heading for manual order, meta-chip hero facts, poster rating badges and press feedback on collection item rows; cached hydration batching/cancellation, picker/editor/delete flows and manual ordering preserved
- [x] Recommendations: complete Phase 3 redesign — editorial back header with refresh, rating-badged poster cards with inset reason callouts and press feedback, preserved section headings, feedback pills, library/collection actions and collection picker; picker collector fix preserved
- [x] Notifications: complete Phase 3 redesign — editorial header with explanatory subtitle, refined system-permission card with status label, accent-bar section labels across master/category/timing/quiet-hours/title-filter/recent-alert cards; permission launcher, resume refresh, toggles, steppers, title pills and alert log preserved
- [x] Settings: complete Phase 3 redesign — editorial header, accent-bar shared `SectionLabel`, refined `SettingLinkRow` with press feedback/medallion/arrow, all appearance shortcut/inline theme+accent, accounts, catalog/sync, conflict policy, data and Kitsu/AniList dialogs preserved
- [x] Appearance: complete Phase 3 redesign — editorial header with subtitle, accent-bar section labels, press feedback on style cards, all appearance configs/pill groups/accent dots/sliders/home-section rows/reset dialog preserved
- [x] Activity: complete Phase 3 redesign — editorial header, hero episodes/watch-time card plus `AniStatTile` 2x3 grid, `SectionHeading` sections for mix/genres/months/timeline, meta-chip day counts and episode labels, press-scale timeline rows; stats/streak/mix/genre/monthly/timeline/empty states preserved
- [x] Browse: complete Phase 3 redesign — editorial header with title count chip, accent-bar filter labels, press-scale sort pill with role semantics; categories/providers/genres/sort/pagination/load-more/retry/footer states preserved
- [x] Navigation and global surfaces: floating bottom bar keeps style/label/compact variants and route behavior; tab items gained reduced-motion-aware press feedback while retaining tab semantics and animated selection pill
- [x] Dialogs, sheets, menus and transient feedback: consistent alert-dialog styling preserved across all screens; search filter sheet, details add sheet and credit info sheet refined (accent-bar section labels, meta chips, work rating badges and press feedback); browse/library sort menus and all dialogs preserved
- [x] Shared skeletons: Discover/Details hero heights mirror the redesigned hero formulas; Library, Activity and Profile skeletons mirror their editorial headers/stat tiles/rows; section heading skeleton includes the accent bar; shared shimmer clock and reduced-motion fallback unchanged
- [!] Every visible control interaction-tested: requires device/emulator; not performed

## Phase 3 — Backend

- [x] Repository/data-flow improvements: parallel home feed, bounded poster enrichment, batched cached-anime hydration, single library observer, schedule prefetch with `Semaphore(4)`, sync N+1 removal
- [x] Room query and write improvements: `AnimeDao.getByIds`, `EpisodeProgressDao.insertAll`; transactional batched cache/artwork writes and mutex-guarded library mutations; mutex around sync/conflict resolution
- [x] Migration safety tests: Room stays v5 with existing 1→2→3→4→5 migrations untouched; `app/schemas/app.anibasic.android.data.local.AniBasicDatabase/5.json` is now tracked (`.gitignore` no longer ignores `/app/schemas/`); Robolectric `DatabaseMigrationTest` builds a legacy v1 SQLite database and verifies 1→5 migration, Room v5 schema validation and row preservation. Data-retention/backup behavior documented, not changed.
- [~] API/network improvements: suspend calls now use `runSuspendCatching` across artwork, sync, notifications, calendar, recommendations, profile and backdrop code; no broad network rewrite
- [x] Provider identity regression tests: `AnimeMatcherTest` and Robolectric `AnimeIdentityCacheTest` cover external-ID priority/conflict veto, exact normalized title matching, alias-only corroboration, cross-provider duplicate prevention and no destructive merge of conflicting rows
- [x] Synchronization reliability: `A-01` fixed via shared `LibraryMutationCoordinator` lock plus Room CAS transactions, ack baselines applied only if the row still matches the pushed snapshot, pending edits/tombstones preserved across failed requests and retries; deterministic fake-remote tests in `SyncRepositoryConcurrencyTest`
- [x] Offline-first behavior: preserved; fail paths still fall back to cache/empty results
- [x] Coroutine/Flow correctness: `runSuspendCatching` rethrows `CancellationException`; stale guard checks in Search/Browse; job cancel/restart in Discover/Details
- [x] Consistent error handling: preserved `AppResult`/`appCall` mapping; worker retries only non-cancellation failures

## Phase 4 — Performance

- [~] Baseline measurements: no device/emulator frame or memory profiling performed
- [!] Compose profiling: requires a running device/emulator; not performed
- [~] Artwork/image pipeline: bounded parallel poster resolution, duplicate atmosphere-URL suppression, no real-time blur changes
- [x] Feed and request concurrency: home feed parallel; Discover enrichment `Semaphore(4)`; schedule prefetch `Semaphore(4)`; stale results discarded
- [x] Database performance: N+1 removed in sync and recommendation hydration; batched episode inserts and single-transaction cache writes
- [~] Memory/battery review: code-level review only; no measurements
- [!] Before/after measurements recorded: not available without device benchmarking
- [~] Rendering profiles tested, if implemented: existing profiles retained; not device-tested

## Phase 5 — QA

- [x] Unit tests: `:app:testDebugUnitTest` — 28 suites, 213 tests, 0 failures, 0 errors, 0 skipped (re-run on 2.0.2 after all Phase 3 UI commits); includes Phase 2 `A-01`/`A-02`/`A-03` and migration regressions
- [x] Database/migration tests: Robolectric `DatabaseMigrationTest` verifies full 1→5 migration, schema validation and preserved legacy rows; no instrumented migration test (no device/emulator)
- [!] UI journey tests: not performed (no device/emulator run)
- [x] Provider integration regressions: existing tests execute; `BetterPosterProviderTest` fake updated for `getByIds`/`findByTitleNeedle`; Phase 2 matcher/cache tests added
- [!] Accessibility checks: code review only; not device/TalkBack tested
- [!] Offline/slow-network checks: stale/partial-failure covered in unit tests; no device network testing
- [x] Lint: `:app:lintDebug` exited 0 (re-run on 2.0.2 after Phase 3) — 35 warnings, all dependency/plugin version notices (18 `GradleDependency`, 16 `NewerVersionAvailable`, 1 `AndroidGradlePluginVersion`), 0 code errors
- [x] Debug build: `:app:assembleDebug` exited 0 (re-run on 2.0.2 after Phase 3); exported `releases/v2.0.2/AniBasic-2.0.2-debug.apk`
- [x] Known failures documented: no known test/build failures; device QA, instrumented tests and performance measurements remain open

## Phase 6 — Release

- [x] Final code review: Phase 3 diff reviewed across all 15 screens + shared components; changes limited to Kotlin UI sources/version + docs; no ViewModel, domain, data, schema, dependency or stored-data changes in Phase 3
- [x] Version updated: versionName `2.0.2`, versionCode `9` (Phase 3 release; `2.0.0` and `2.0.1` artifacts preserved)
- [x] Changelog and README updated: README version summary and release/build section now cover 2.0.2, Phase 3 UI overhaul, Phase 2 reliability fixes, 213 tests and current APK
- [x] Final build completed: `:app:assembleDebug` succeeded on 2.0.2
- [x] APK existence and metadata verified: `releases/v2.0.2/AniBasic-2.0.2-debug.apk`, 23,154,628 bytes, SHA-256 `A2DF8736CE1E70EDDDBC6742E6AF9CDA2115EC8DB99EC7C77E144A5814EC9BFF`; all prior APKs unchanged (v2.0.1 still `818B4181BFC4AE8C45C78C362D9ABCD95BF372E2C50F2324D6B4C0E2B02C2BFA`, v2.0.0 still `AA8643602F08DB1869B18A924117A1FE3FF01E1127EF8981494F7F74309E6A12`)
- [!] Install/launch smoke test, if available: not performed (no device/emulator attached)
- [x] Final report prepared

## Decisions

- Kept the existing "Floating Cinematic / Ink & Ember" system and brand palette; only centralized semantic tokens (`OverlayOnArt*`, `OverlayScrim`, `StatusNeutral`, preview swatches, `AniRadius.tiny`) instead of redesigning.
- Did not change Room schema, DB version, provider mappings or stored data; new DAO queries were added without schema changes. Phase 2 also keeps Room at v5 and adds no destructive automatic DB merge.
- Chose targeted ViewModel/repository fixes and concurrency bounds over broad rewrites or dependency upgrades (lint version warnings intentionally left).
- Phase 2 `A-01` decision: serialize library mutations and sync actions with a shared coordinator and apply sync acks/deletions as Room compare-and-set transactions; a newer local edit or tombstone is never silently replaced and keeps its dirty state for a later push.
- Phase 2 `A-03` decision: one shared deterministic identity policy (provider IDs first, exact normalized primary title, alias-only only with equal known year plus corroborating metadata) for both cache lookup and sync matching; conflicting provider IDs veto a merge.
- Phase 2 data-retention/backup documentation decision: `LibraryRepositoryImpl.removeAnime` intentionally (current behavior, unchanged) deletes local `episode_progress` for the removed anime; `AndroidManifest.xml` sets `allowBackup="false"` and `fullBackupContent="false"`, and `res/xml/data_extraction_rules.xml` excludes all domains from cloud backup/device transfer. No export/import feature exists; these behaviors need owner product confirmation before any change.
- Version bumped to `2.0.0` / versionCode `7` for the first pass, then to `2.0.1` / versionCode `8` for Phase 2 because `releases/v2.0.0/AniBasic-2.0.0-debug.apk` already exists and AGENTS.md forbids overwriting APKs. Phase 3 UI overhaul bumps to `2.0.2` / versionCode `9` because `releases/v2.0.1/AniBasic-2.0.1-debug.apk` already exists; earlier versioned APKs remain untouched.
- Phase 3 UI decision: intentionally preserved the Floating Cinematic / Ink & Ember palette, Poppins/Roboto typography, semantic surface/gradient/radius tokens and existing motion helpers; added only shared editorial building blocks (`EditorialComponents.kt`) and applied them screen-by-screen without touching ViewModels, repositories, Room or provider code. Commit messages use "Phase 3 UI overhaul" while `PROGRESS.md` tracks the work under "Phase 2 — UI overhaul" per the plan documents.
- Midnight Glass UI decision: `AccentPalette.MIDNIGHT` (`#45C5E3` dark / `#127C96` light) is the new first-boot default with authored `midnightDark`/`midnightLight` worlds; the six V8 color worlds and custom accent stay selectable and stored preferences are untouched. Roboto/platform-native sans is used (no SF Pro bundle, Inter not shipped). Shared Midnight Glass vocabulary lives in `ui/components/MidnightGlass.kt` delegating to existing `AniComponents`/`EditorialComponents` primitives; glass readability raised (fill alpha 0.46..0.96, 1dp rim, lower shadows), no blur on ordinary cards, reduced-effects fallback preserved. `Gradients.kt` token structure unchanged. Only additive ViewModel/repository changes were made: Calendar season filter and default week mode, Search quick filters/browse categories and per-entry history removal (`PreferencesRepositoryImpl.removeSearchQuery`), Discover/Profile real statistics (from stored library/activity data). No Room schema, dependency, provider-mapping or streaming changes. Version bumped to `2.4.0` / versionCode `15` because `releases/v2.3.2/AniBasic-2.3.2-debug.apk` already exists and AGENTS.md forbids overwriting APKs.

## Blockers / owner decisions

- No device/emulator smoke test, UI interaction test, TalkBack audit, instrumented migration test or frame/memory benchmarking was available in this environment; these remain unchecked. Phase 3 visuals, motion, font scaling, reduced-motion behavior and press feedback are code-reviewed only and need a device pass.
- Plan documents are pre-existing untracked files and were preserved untouched; `AUDIT_REPORT.md` and `PROGRESS.md` remain untracked working docs.
- Lint dependency/plugin version notices (35) were intentionally left; no dependency upgrades were made during Phase 3.

## Session log

### 2026-12-25 - Details, Staff & Credits, trailer player and title preference (release 2.7.5)

- Task: redesign Details and Staff & Credits, add compliant in-app YouTube trailer playback and an English/Japanese Preferred Anime Title setting applied app-wide (from `AniBasic_Staff_Credits_Redesign_Prompt.md`).
- Preferred title: added `PreferredTitleLanguage` (`en`/`ja`), reactive `TitlePreference` snapshot state and pure `resolvePreferredTitle` in `Anime.kt`; `Anime.preferredTitle` follows it. `PreferencesRepositoryImpl` persists the choice in DataStore (`ui.preferred_title_language`, no Room schema change), restores it in `loadExtras()` with an English fallback for missing/corrupt values, and `MainActivity` keeps the global state in sync with the DataStore flow. Settings shows English / Japanese pills under "Preferred anime title". Existing romaji-first English behavior is preserved.
- Details: compact hero (capped height) with provider-labelled score spectrum (`<PROVIDER> SCORE`, score-proportional bars) and real all-time rank when AniList supplies it; ranking/favourite chips derived only from real AniList `rankings`/`favourites` (`#N of Season Year`, `#N Globally`, `#N Most Popular`, `N Favourites`, mismatched seasonal entries omitted) placed above the library actions; synopsis glass panel with Read more; tags in one rectangular container, deduped in provider order, collapsed to 5 with working Show more / Show less and no arbitrary colour semantics; alternate-title line respects the preferred title.
- Staff & Credits: compact top bar (title, subtitle, search), always-present Main Staff / Cast / Production segments with per-tab empty states and no invented credits; two compact featured staff cards preferring an original creator/story credit then catalog order; structured remaining staff list with real provider portraits or initials; cast cards with character rows and "Voiced by" language-labelled VA rows; Production groups real studios in one glass card plus real source material; loading skeleton and error empty state.
- Trailer: new `TrailerPlayerScreen` and `trailer/{videoId}` route load the provider's official `https://www.youtube.com/embed/<id>?autoplay=0&playsinline=1&rel=0` page in a WebView with JavaScript enabled, `mediaPlaybackRequiresUserGesture = true`, single window, loading/error/HTTP-error/retry states, clear "Open on YouTube" external fallback, validated video ids and WebView cleanup on dispose. Non-YouTube or unsafe links still open externally; nothing is scraped and no direct stream endpoints are used.
- Tests: added `TitlePreferenceTest`, `PreferredTitlePersistenceTest`, `TagVisibilityTest`, `TrailerUrlTest`, `CreditsGroupingTest`; extended `DetailsTest` and `AniListDetailsAndFiltersTest` for ranking/favourite mapping and chip derivation.
- Version bumped to `2.7.5` / versionCode `24` because `releases/v2.7.4/AniBasic-2.7.4-debug.apk` exists (AGENTS.md APK rule).
- Verification: local Android SDK/emulator/gradle unavailable; static `kt-balance-am.js` flagged=0, `git diff --check` clean. First CI run `51667760514` on `d96f622` failed: one new test expectation (initials) was wrong and 20 Robolectric tests failed because CI could not download their Android runtime jar from Maven (network, unrelated). After fixing the test, GitHub Actions run `51668323951` on `a733084` - success (`:app:testDebugUnitTest` 240 tests + `:app:assembleDebug`).
- Artifact: `releases/v2.7.5/AniBasic-2.7.5-debug.apk` (23,662,532 bytes, SHA-256 `1e4a82725c64e16c508962dad5a6c97c3bcf4bc680f392eb49fc6d5b7795cefa`) plus `SHA256SUMS.txt`; earlier APKs untouched.
- Known gaps unchanged: no on-device/emulator visual, TalkBack, font-scale, orientation or trailer playback QA; `:app:lintDebug` not run by CI.

### 2026-12-25 - Romaji title preference (release 2.7.4)

- Task: stop displaying native Japanese anime titles and prefer romaji.
- Kitsu: `KitsuMapper` now uses romaji (`titles.en_jp`) as the display title, skipping `canonicalTitle` when it equals the native `ja_jp` title so English/romaji wins; `alternativeTitles` order is `[en, romaji, canonicalTitle, ja]`. Existing test payload (canonical English, no `en_jp`) still maps to the English title.
- Details: the alternate-title line now scans `englishTitle + alternativeTitles`, skips duplicates of the main title and any candidate containing kana/kanji, and no longer falls back to `japaneseTitle` (added `containsJapaneseScript()` helper).
- Tests: three Kitsu mapper cases in `MappersTest` (romaji preferred with native `ja_jp`; native canonical avoided when English exists; native fallback when nothing else exists).
- Version bumped to `2.7.4` / versionCode `23` because `releases/v2.7.3/AniBasic-2.7.3-debug.apk` exists (AGENTS.md APK rule).
- Verification: local Android SDK/emulator/gradle unavailable; static `kt-balance-am.js` flagged=0, `git diff --check` clean. GitHub Actions run `51661511672` on `dc393ca` - success (`:app:testDebugUnitTest` + `:app:assembleDebug`).
- Artifact: `releases/v2.7.4/AniBasic-2.7.4-debug.apk` (23,613,380 bytes, SHA-256 `db661244dc64199887e778947c45c9c9b1d59549489889ecdcf0f7bafa51b71d`) plus `SHA256SUMS.txt`; earlier APKs untouched.
- Known gaps unchanged: no on-device running-app screenshots/mockup visual QA, TalkBack/font-scale/AMOLED visual QA, performance trace or `:app:lintDebug` run. Already-cached Room rows keep their old titles until refreshed from details/sync.

### 2026-12-25 - Bug-fix pass (release 2.7.3)

- Task: sweep repositories, sync, notifications and ViewModels for real defects, fix them with minimal changes, add regression tests and release.
- Library progress: `LibraryRepositoryImpl.applyProgressLocked` now reopens a completed title to Watching and clears `finishDate` when progress drops below a known `totalEpisodes`; `updateStatus` clears `finishDate` when moving away from Completed (manual dates on other statuses are preserved).
- Sync cleanup: `SyncRepositoryImpl` now injects `EpisodeProgressDao`; `DeleteLocal` removes the library entry, favourite row, episode progress rows and provider baseline; the remote-deletion branch of `resolveWithRemote` also removes episode progress; `NoOp` baseline upserts run under the library coordinator and a transaction; sync history message includes the deleted count.
- UI state honesty: `CollectionDetailViewModel.addAnime` and `RecommendationsViewModel.addToCollection` no longer report a failed DB write as "already in collection"; `saveCollection`, `confirmDelete`, `removeAnime` and reorder in `CollectionDetailViewModel` now catch failures instead of crashing the coroutine and surface a retry message.
- Notifications and parsing: `NotificationSettingsViewModel` persists and reschedules through an ordered unlimited channel so rapid toggles cannot land out of order; `NotificationEngine` uses `alert.dedupeKey.hashCode()` for the PendingIntent request code; `AniListRemoteDataSource.airingSchedule` parses `airingAt` with the 64-bit `long` helper.
- Tests: added `LibraryRepositoryProgressTest` (completed reopen on decrement/setProgress, finish-date clear on status change) and two `SyncRepositoryConcurrencyTest` cases (favourite/progress cleanup on `DeleteLocal` and remote-deleted conflict resolution).
- Version bumped to `2.7.3` / versionCode `22` because `releases/v2.7.2/AniBasic-2.7.2-debug.apk` exists (AGENTS.md APK rule).
- Verification: local Android SDK/emulator/gradle unavailable; static `kt-balance-am.js` flagged=0, `git diff --check` clean. GitHub Actions run `51659622789` on `e3ff082` - success (`:app:testDebugUnitTest` + `:app:assembleDebug`).
- Artifact: `releases/v2.7.3/AniBasic-2.7.3-debug.apk` (23,613,380 bytes, SHA-256 `e4ece990923b7faf6a8dbf243b9c670ef8e7a2b3a74f208dd247f15099a63950`) plus `SHA256SUMS.txt`; earlier APKs untouched.
- Known gaps unchanged: no on-device running-app screenshots/mockup visual QA, TalkBack/font-scale/AMOLED visual QA, performance trace or `:app:lintDebug` run.

### 2026-12-25 - Full-app gold mockup audit pass (release 2.7.2)

- Task: audit every UI file against the gold mockup (`artifacts/showcase-gold.png` and crops) and remake anything that did not follow the mockup's visual language, preserving functionality, architecture, Room v5, palette colours and dependencies.
- Core screens: `CreditsScreen` now shares the common `AniInitialsTile` monogram helper (removed duplicated local implementation) and renders a separate gold `✦` before the grey additional-crew footer label. `LibraryScreen` header right icon is the mockup's sliders (`Tune`) opening a List view / Grid view menu, status segments show `· N` badges, and the non-mockup footer line is removed. `CalendarScreen` non-mockup long footnote removed.
- Shared components: `AniScreenHeader` titles are bold white; `SectionHeading` titles are bold and actions are plain gold text with `ChevronRight` (matching the mockup's "View Staff & Cast >"); `SettingsScreen` `SectionLabel` is bold 18sp and settings link arrow is gold.
- Other screens: `DiscoverScreen` provider chip, Spotlight/rating chips, Up next status and Top 3 badges, rank and EP badges are translucent pill glass; "View all trending" uses a chevron; card titles are bold. `BrowseScreen` filter labels are bold and the sort control is a glass pill with gold text. `ProfileScreen` progress ring and genre bars are gold, subheadings are bold, copy loses stray periods. `ActivityScreen` title loses its period, long footnote replaced by a brief in-card caption ("Watch time estimated at 24 min per episode") to keep the disclosure. `SearchScreen` recent-search chips use glass pills. `RecommendationsScreen` reason strip uses a glass surface. `ProfileCustomizeScreen`, `CreditInfoSheet` avatars/character chips and `AppearanceScreen` style cards use `aniSurface` glass; credit section labels are bold. `NotificationSettingsScreen` subtitle trimmed. Collections hero titles are bold.
- Version bumped to `2.7.2` / versionCode `21` because `releases/v2.7.1/AniBasic-2.7.1-debug.apk` exists (AGENTS.md APK rule).
- Verification: local Android SDK/emulator/gradle unavailable; static `kt-balance-am.js` flagged=0, `git diff --check` clean. GitHub Actions run `51657032955` on `83ed8c3` - success (`:app:testDebugUnitTest` + `:app:assembleDebug`).
- Artifact: `releases/v2.7.2/AniBasic-2.7.2-debug.apk` (23,613,380 bytes, SHA-256 `1abdb725e644b09b60aaf711561016b2b7f2b55e95c7a3853b35c8c6d68564a8`) plus `SHA256SUMS.txt`; earlier APKs untouched.
- Known gaps unchanged: no on-device running-app screenshots/mockup visual QA, TalkBack/font-scale/AMOLED visual QA, performance trace or `:app:lintDebug` run.

### 2026-12-25 - Gold mockup polish pass (release 2.7.1)

- Task: polish the 2.7.0 gold mockup clone without changing palette colours, features, architecture, Room v5 or dependencies.
- Changes: `initialsFor` is `internal`, strips `·`, `•`, `/`, `\`, quotes and edge punctuation so titles like "Dandadan · Season 2" render letters; unit test `InitialsForTest` added (4 cases). `SynopsisPanel` measures real `onTextLayout` overflow in addition to the length fallback so the Read more toggle appears whenever lines actually clip at large font scales. `GlassTagGroup` on Details highlights the first real tag in gold/ink. Calendar `TimelineEventRow` takes `isFirst`/`isLast` and draws the timeline with a `Canvas` line only between dots (dot with surface ring); top-bar season filter uses `Icons.Rounded.Tune`. `LibraryViewModel` injects `Phase3Repository.observeCollections()` and exposes `collectionNames`; the Collections row shows the real shelf count (`Collections · N shelves`) and up to 3 shelf names; the Library sort circle uses `Tune`. Search filter circle uses `Tune`. Floating nav selected capsule adds a hairline white rim highlight (`Stroke` inset in `MidnightGlass.kt`).
- Version bumped to `2.7.1` / versionCode `20` because `releases/v2.7.0/AniBasic-2.7.0-debug.apk` exists (AGENTS.md APK rule).
- Verification: local Android SDK/emulator/gradle unavailable; static `kt-balance-am.js` flagged=0, `git diff --check` clean. GitHub Actions run `51654502424` on `65444ed` - success (`:app:testDebugUnitTest` including `InitialsForTest` + `:app:assembleDebug`).
- Artifact: `releases/v2.7.1/AniBasic-2.7.1-debug.apk` (23,613,380 bytes, SHA-256 `43a3255a959bbec3b3c02d712402e98eba498bbb68fe419490c446daf0cc008f`) plus `SHA256SUMS.txt`; earlier APKs untouched.
- Known gaps unchanged: no on-device running-app screenshots/mockup visual QA, TalkBack/font-scale/AMOLED visual QA, performance trace or `:app:lintDebug` run.

### 2026-12-24 - Gold mockup clone follow-up (release 2.7.0)

- Task: clone the five gold mockup screens 1:1 (Anime Detail, Staff & Credits, Search, My Library, Airing Calendar) from `artifacts/showcase-gold.png` while keeping palette colours, features, Room v5, providers and existing architecture. No new dependencies or schema changes.
- Theme/tokens: white on-background and deep ink on gold pinned at token level (`ColorWorlds.midnightDark.onBackground = #FFFFFFFF`, `ctaInk = #0D0D0F`); glass translucency lowered in `Surfaces.kt` (BALANCED ~0.51 card / ~0.55 elevated / ~0.63 floating, opaque fallback under reduced effects) without changing palette colours.
- Shared components: pill segmented controls, pill tag chips with colour dots, darker tag panel + chevron + `metaLabel` action, gradient episode log button, pill `AniPill`/`StatusPill`, `AniActionRow` trailing `ChevronRight`; added `AniInitialsTile` (4 gradient palettes), `SegmentProgressBar`, `GoldLogButton`, `initialsPaletteIndex` to `MidnightGlass.kt`.
- Screens: `AnimeDetailsScreen` full-bleed hero with gold dot meta line, white bold title, subtitle and glass score card (real rating only; no invented rank), 3 dark meta chips, gold `Add to Library` pill with black `+` badge + `Planning` status dropdown + bell snackbar (points to Calendar notification settings; no per-title reminder exists), synopsis card with gold icon tile + header-right Read more, tags card with `View Staff & Cast`, top gold bookmark + `…` menu (favourite/staff/remove); `CreditsScreen` redesign with search/filter/expandable groups; `SearchScreen` header/Sync chip/pill search/provider segments/idle categories with genre action labels; `LibraryViewModel` default list view + real `episodesWatched` sum, `LibraryScreen` rewritten (real-count header, pill search, gold sort button, Watching/Completed/Planning segments + secondary chips, In Progress feature card with segmented progress, grouped timeline episode rows with initials tiles and gold `+1`, Collections row); `CalendarScreen` top bar with filter + Schedule + options dropdown (mode/week-month/Today/Refresh/notifications), `Airing Calendar` heading + real season/title subtitle, weekday pill strip with dots, day heading + `All Airing`/`My Library` segments (`My Library` opens title filter menu), `NextAiringCard` with countdown pill, gold bell, real local time, segmented progress, grouped timeline rows with gold time + `Tracked` pill dropdown (`Hide from calendar`, truthful because calendar events are Watching titles only) and week-remaining footer. Real local-zone times kept; no fabricated statistics, rank, trending or JST labels.
- Version bumped to `2.7.0` / versionCode `19` because `releases/v2.6.0/AniBasic-2.6.0-debug.apk` exists (AGENTS.md APK rule).
- Verification: local Android SDK/emulator/gradle unavailable; static `kt-balance-am.js` flagged=0, `git diff --check` clean. CI run `51651922463` on `849c64a` failed at `:app:compileDebugKotlin` due to a stray duplicate `/**` left by a splice (unclosed comment) in `AnimeDetailsScreen.kt`; fixed in `06a37ed`. GitHub Actions run `51652325755` on `06a37ed` (`Build debug APK`) - success: `:app:testDebugUnitTest` and `:app:assembleDebug` passed.
- Artifact: `releases/v2.7.0/AniBasic-2.7.0-debug.apk` (23,595,996 bytes, SHA-256 `ea4cac58cf86b4731226feab37a591d3ea4ba6ae7e4fc6ec9b3c8480355fe44a`) plus `SHA256SUMS.txt`, downloaded from the CI artifact; earlier APKs untouched.
- Known gaps unchanged: no on-device running-app screenshots/mockup visual QA, TalkBack/font-scale/AMOLED visual QA, performance trace or `:app:lintDebug` run.

### 2026-12-24 - Smoked Gold follow-up polish (release 2.6.0)

- Scope: residual pre-gold surfaces outside the main screens. Re-authored `artwork_fallback.xml` to navy/gold (`#080D14`/`#101925`/`#F2CE7A`/`#F3F5F7`), `ic_launcher_background.xml`/`ic_launcher_foreground.xml` to navy + gold glow/ivory mark, and window status/navigation bar colours in `values/themes.xml`/`values-night/themes.xml` to the current light/dark backgrounds.
- Defaults/tokens: new collection/profile defaults and `Phase3Repository.createCollection`/entity defaults now `0xFFF2CE7A` (existing stored values unchanged), first `Phase3AccentPalette` entry gold; poster/badge scrims in `AniComponents.kt`/`MidnightGlass.kt` and backdrop ink wash in `CinematicBackdrop.kt` now use `OverlayScrim`/`OverlayOnArtStrong`; logo glints/borders use `OverlayOnArtStrong`. Stale silver/cyan/ember comments in `CinematicLaunch.kt`, `CinematicBackdrop.kt`, `MidnightGlass.kt`, `Surfaces.kt`, `Gradients.kt` and `Theme.kt` updated; no behavior or dependency changes.
- Version bumped to `2.6.0` / versionCode `18` because `releases/v2.5.0/AniBasic-2.5.0-debug.apk` exists (AGENTS.md APK rule).
- Verification: local Android SDK/emulator/gradle unavailable; static `kt-balance-am.js` flagged=0, `git diff --check` clean. GitHub Actions run `51645615511` on `e28badc` (`Build debug APK`) - success on attempt 1: `:app:testDebugUnitTest` and `:app:assembleDebug` passed, `BUILD SUCCESSFUL in 2m 18s`.
- Artifact: `releases/v2.6.0/AniBasic-2.6.0-debug.apk` (23,465,924 bytes, SHA-256 `3057826dc47b247c1e80724036fa5759c4c83c1ce936ec8bbe9a63261a6f2080`) plus `SHA256SUMS.txt`, downloaded from the CI artifact; earlier APKs untouched.
- Known gaps unchanged: no on-device running-app screenshots, TalkBack/font-scale/AMOLED visual QA, performance trace or `:app:lintDebug` run.

### 2026-12-24 - Smoked Liquid Glass × Material 3 Expressive · Warm Gold Edition UI overhaul (release 2.5.0)

- Task: full-app gold overhaul per `AniBasic_2.0_Gold_Liquid_Glass_UI_Overhaul.md` (reference `uploads/showcase-gold.webp`) preserving Kotlin/Compose/M3/MVVM/repositories/Room v5/Retrofit/Flow/Hilt/Navigation/DataStore and all existing behavior; no new heavy dependencies.
- Theme: re-authored default `midnightDark`/`midnightLight` worlds + `AccentPalette.MIDNIGHT` label as "Smoked Gold" (`#F2CE7A` / `#8E6B2D`) so existing default users get gold with no preference migration; other worlds unchanged. Updated `Color.kt`, `Surfaces.kt`, `Gradients.kt` warm fallbacks, `Theme.kt` onPrimary deep ink `#1A1408`, `Atmosphere.kt` untouched, warm `OverlayOnArt*`/`OverlayScrim` tokens (`#FFF9EC`/`#F7F1E3`/`#E9E0CC`/`#080D14`), Appearance custom preset "Gold".
- Shared components: `MidnightGlass.kt` rectangular `GlassChip`, new `GlassSegmentedControl`/`GlassSegment` (selected gold fill, badges, scrollable, `selected` semantics, 44–48dp), `GlassTagChip`/`GlassTagGroup` nested rectangular tag panel, `GlassNavigationBar` spring gold capsule with ink content, `ScoreBlock` value+label only; `AniComponents.kt` rectangular `AniPill` (gold fill + ink), rectangular `StatusPill`, rating badge tokens; `EditorialComponents.kt` rectangular `AniMetaChip`.
- Screens: `AnimeDetailsScreen` hero `ScoreBlock`, rectangular facts/status choices, `SynopsisPanel` smooth reduced-motion-aware Read more, `GlassTagGroup` tags below synopsis (no hero tags) with "Staff & cast" action, Credits "View all"; new `CreditsScreen`/`CreditsViewModel` (route `credits/{animeId}`, real-data-only Main Staff / Cast / Production, language badges, initials, CreditInfoSheet); `SearchScreen` provider segments, 2×2 category grid, tag-group suggestions/genres, rectangular recent chip; `LibraryScreen` status segments with counts, feature card, rectangular sort/+1; `CalendarScreen` mode segments, `NextAiringCard` from real `nextEvent`, solid-gold selected day, local `zone.id` footnote; Discover/Browse/Collections/Details/Profile/MidnightGlass hardcoded black/white art overlays replaced with warm overlay tokens; Browse sort rectangular; pill badges made rectangular.
- A11y/regression: 48dp targets on new controls, content descriptions, selected/heading semantics, reduced-motion aware spring/tween/press scale, gold never sole status signal (StatusPill label + colour). No ViewModel/data behavior changed except new read-only CreditsViewModel wrapping existing credit/artwork repositories.
- Docs: `DESIGN.md` rewritten for Smoked Gold; README version/design notes updated. Version bumped to `2.5.0` / versionCode `17` because `releases/v2.4.1` exists (AGENTS.md APK rule).
- Verification: local Android SDK/emulator/gradle unavailable; static `kt-balance-am.js` flagged=0 on all modified/new Kotlin files, `git diff --check` clean. CI: first run `51643762005` on `32a6d12` failed at `:app:compileDebugKotlin` with one nullable `anime.synopsis` argument in `SynopsisPanel` call; fixed in `f3783b8`. GitHub Actions run `51644147390` on `f3783b8` (`Build debug APK`) - success on attempt 1: `:app:testDebugUnitTest` (210 tests) passed, `:app:assembleDebug` succeeded, `BUILD SUCCESSFUL in 2m 37s`.
- Artifact: `releases/v2.5.0/AniBasic-2.5.0-debug.apk` (23,465,924 bytes, SHA-256 `3651047b649171c565f701ce122b3cdbdb858e2eaf6122b3e382133b292381d2`) plus `SHA256SUMS.txt`, downloaded from the CI artifact; earlier APKs untouched.
- Known gaps: no on-device running-app screenshots, TalkBack/font-scale/AMOLED visual QA or performance trace possible in this environment; no new unit/UI tests added; `:app:lintDebug` not run by CI.

### 2026-12-24 - Reference-driven Profile, Calendar and Anime Details restyle (release 2.4.1)

- Task: restyle Profile, Calendar and Anime Details (hero/story/trailer/related/credits) against four owner-supplied reference screenshots while keeping real stored data, existing actions/links, Midnight Glass tokens and the shared primitives.
- Profile: `ProfileScreen` header now has pencil (profile customizer) and gear (Settings) actions; new compact horizontal `ProfileIdentityCard` (avatar, name, `${provider} Connected` green pill, "Joined <Mon yyyy>", bio/tags) shown whenever loaded; `ProfileViewModel` additively computes `joinedAt` (earliest `LibraryEntry.createdAt`) and `currentStreakDays` (zone-aware consecutive activity days ending today/yesterday). New ELEVATED summary card with animated circular `ProgressRing` + Overall percent, three ring metrics (Episodes/Hours/Completed), tracked/streak line and Activity button; 2×2 Titles/Episodes/Completed/Watching tiles; 3-across Avg rating/Watch time/Day streak; "Where your titles sit" weighted status bar with legend and "Genres you gravitate to" top-5 bars; favourites rail uses `AniPoster(118dp)`; lower account/sync/history sections untouched.
- Calendar: `CalendarScreen` header is "Calendar" with `Release schedule · N titles airing this season` subtitle, trailing season dropdown chip (`state.seasons`, `selectSeason`) and notifications bell; controls row with mode pills, title filter dropdown (`state.filters`, `selectAnime`) and refresh. `WeekStrip` rebuilt as a glass 7-day panel with cyan selected cell and "TODAY" label; `DayHeading` renders "Airing Today (EEEE, MMM d)" / "Airing Tomorrow" with plain title counts; per-event `EventTimeLabel` ("hh:mm a · In N mins/Airing today/Scheduled/Aired") above glass `CalendarEventRow` cards (poster, title, `Episode N · ★ rating` with `RatingGold`, format/time meta, `StatusPill(WATCHING)`, hide action); collapsed `TomorrowPreviewCard` with up to three posters opens tomorrow. Removed `NextEpisodeCard`; month/upcoming modes, hidden/unavailable/empty states kept.
- Details: `AnimeDetailsScreen` hero kicker is neutral `Anime · AniList`, `FactChip` is a frosted dark neutral pill with white star (`accent` removed), "Read more" is a neutral semibold text action; Trailer preview is rounded-large with 22% dark overlay, hairline border and 64dp play circle; Related ratings are muted `onSurfaceVariant` star + value; Credits use 15sp group labels, large glass capsule rows with 42dp avatars and open-in-new icon, and 116dp character cards (72dp avatar, inset VA row with 24dp avatar) with 10dp rail spacing. Existing Add to Library/Planning buttons, credit sheet and all interactions preserved.
- Docs: `DESIGN.md` screens section updated for Calendar, Profile and Details; version bumped to `2.4.1` / versionCode `16` because `releases/v2.4.0/AniBasic-2.4.0-debug.apk` already exists (AGENTS.md APK rule).
- Verification: local compile/device unavailable (no Android SDK/JDK 17/device). Static checks: brace/paren balance clean on all four edited Kotlin files, imports scanned, `git diff --check` clean. CI: GitHub Actions run `51610134862` on commit `d019c43` (`Build debug APK`) - success on attempt 1: `:app:testDebugUnitTest` 210 tests / 0 failures / 0 ignored, `:app:assembleDebug` succeeded, `BUILD SUCCESSFUL`.
- Artifact: `releases/v2.4.1/AniBasic-2.4.1-debug.apk` (23,367,620 bytes, SHA-256 `ab8147ef18da6284c10f566bc24b289faa0330472c904d7e661d2c59341370a0`) plus `SHA256SUMS.txt`, downloaded from the CI artifact; earlier APKs untouched.
- Known gaps: no on-device visual verification against the reference screenshots (no emulator/device), no new UI tests added, `:app:lintDebug` not run by CI.
- Next concrete action: install `releases/v2.4.1/AniBasic-2.4.1-debug.apk` on a device and compare Profile, Calendar and Anime Details against the reference screenshots in dark/AMOLED/light modes and with font scaling.

### 2026-12-24 - Midnight Glass UI overhaul (release 2.4.0)

- Task: full-app Midnight Glass overhaul per `AniBasic_2.0_Midnight_Glass_UI_Overhaul_Prompt.md` — deep navy canvas (`#101722`), frosted blue-grey glass, restrained cyan accent (`#45C5E3`), redesigned Discover/Library/Calendar/Search/Profile and floating 5-tab glass navigation. Reference screenshots were not present in the workspace; prompt text treated as authoritative.
- Theme layer: `AccentPalette.MIDNIGHT` first and fresh-install default (`#45C5E3`); `midnightDark`/`midnightLight` worlds in `ColorWorlds.kt`; `AccentPreset.MIDNIGHT`; `Theme.kt` `onPrimary` threshold `luminance() > 0.32f` -> `#08161D`; `Surfaces.kt` raised glass alpha (0.94/0.86/0.80/0.72, clamp 0.46..0.96), reduced sheen (0.14/0.07/0.075), 1dp rim, lower shadows (12/6/4/2dp); `Type.kt` Roboto family with retuned scale (titles 29sp, headings 18sp, nav labels 11sp); `Atmosphere.kt`/`SettingsViewModel.kt` default to Midnight.
- Shared components: new `ui/components/MidnightGlass.kt` with `AppBackground`, `GlassSurface` (`GlassVariant` standard/elevated/navigation/interactive), `GlassButton`, `GlassIconButton`, `GlassChip`, `GlassNavigationBar`, `ScreenHeader`, `SectionHeader`, `AnimePoster`, `AnimeListItem`, `RatingBadge`, `EpisodeProgressBar`, `StatCard`, `EmptyState`, `LoadingState`, `ErrorState`, `LogEpisodeButton`; all delegate to existing `Ani*` primitives. `AniComponents.kt` restyled `RatingBadge` (dark frosted pill), `SectionHeading` (18sp semibold) and `AniPill` (cyan-tinted selected glass).
- Navigation: `TopDestinations` now `GlassNavDestination` with `Icons.Outlined.*`; `AniBottomBar` wraps `GlassNavigationBar` keeping `NavBarStyle` variants, safe-area padding and 48dp targets; Calendar header notifications action wired to `Route.Notifications`.
- Screens: Library rebuilt on `ScreenHeader`/`StatCard`/`EmptyState`/`AnimeListItem` (removed bespoke `LibraryListRow`); Calendar defaults to week mode, gained season filter (`CalendarUiState.seasons`/`selectSeason`), 7-day strip as cyan-selected glass cells, `RatingBadge`/`StatusPill(WATCHING)` in event rows; Search gained always-visible quick genre/format filters, AniList browse categories and per-history remove (`SearchViewModel.removeHistory`, `PreferencesRepositoryImpl.removeSearchQuery`); Profile gained real overall progress, avg rating, status/genre distribution bars computed from stored library/activity, header icon actions and ELEVATED summary card; Discover gained `ScreenHeader`, weekly pulse quick "Log +1", personal summary from real stats, enriched Spotlight card and trending `RatingBadge`.
- Docs: `DESIGN.md` rewritten for Midnight Glass (tokens frontmatter, colors, typography, layout, glass material system, shared components, screens, artwork, do's/don'ts). Version bumped to `2.4.0` / versionCode `15` (AGENTS.md APK rule).
- Verification: local build impossible (no Android SDK/JDK 17/device). Static checks: brace/paren/quote balance on all 21 changed/new Kotlin files clean; exhaustive `when` over accent enums checked; helper signature/import sweep; `git diff --check` clean. CI: GitHub Actions run `51599282802` on commit `4b1bb3c` (`Build debug APK`) - attempt 1 failed only because 15 Robolectric tests hit a transient `MavenArtifactFetcher` network `IOException`; re-run attempt 2 succeeded: `:app:testDebugUnitTest` 210 tests / 0 failures / 0 ignored, `:app:assembleDebug` succeeded, `BUILD SUCCESSFUL`.
- Artifact: `releases/v2.4.0/AniBasic-2.4.0-debug.apk` (23,334,852 bytes, SHA-256 `083cef5a9dc99521f0400a7a8884aec315edc7ff305b2e839ea0d2b0f1744a95`) plus `SHA256SUMS.txt`, downloaded from the CI artifact; earlier APKs untouched.
- Known gaps: no reference screenshots supplied; no device/emulator QA (visuals, font scaling, TalkBack, reduced motion); `:app:lintDebug` not run by CI and no local SDK; no new UI tests added; real AniList artwork rendering not visually verified.
- Next concrete action: install `releases/v2.4.0/AniBasic-2.4.0-debug.apk` on a device and check all five tabs, dark/AMOLED/light modes, font scale and glass readability.

### 2026-12-24 - Release 2.3.2: bundled AniList client ID for one-tap AniList sign-in

- Task: make AniList login as simple as AniHyou - tap Connect, type AniList username/password on AniList's page inside the app, redirect back automatically, with no client ID setup.
- Changes: embedded AniBasic's registered AniList API client ID (`61341`, implicit grant, redirect `anibasic://anilist-callback`) as `ApiConfig.BUNDLED_ANILIST_CLIENT_ID`, used when no build-time `ANIBASIC_ANILIST_CLIENT_ID` is present; an injected client secret only applies alongside a build-provided client ID; removed the 2.3.1 in-app AniList API client setup dialog/row and `AniListOAuthConfigStore`, restoring the one-tap Accounts flow; version bumped to `2.3.2` / versionCode `14` because `releases/v2.3.1` exists.
- Verification: static balance scan flagged=0, `git diff --check` clean; GitHub Actions run `51487005113` on `60f106e` - success, `:app:testDebugUnitTest` 210 tests / 0 failures, `:app:assembleDebug` succeeded.
- Artifact: `releases/v2.3.2/AniBasic-2.3.2-debug.apk` (23,269,316 bytes, SHA-256 `78368daa962bbde219959c789a7768d50ab5a0cabb8dd0a61b472a0ce9811601`) plus `SHA256SUMS.txt`; earlier APKs untouched.
- Not verified: no device/emulator available, so the live AniList login redirect and poster rendering still need a device pass. The bundled client ID assumes the AniList API client's redirect URL is `anibasic://anilist-callback`.

### 2026-12-24 - Release 2.3.1: on-device AniList client ID setup for sign-in

- Problem: on a build without `ANIBASIC_ANILIST_CLIENT_ID`, AniList sign-in stopped with "AniList sign-in requires a local Client ID configuration."
- Changes: new `AniListOAuthConfigStore` (`KeyValueStore`-backed, build-time client ID wins, otherwise the on-device saved ID is used with AniList's implicit grant and no client secret); `AuthRepositoryImpl.beginAuth`/`handleRedirect` use the effective config; `SettingsViewModel` and `SettingsScreen` add an "AniList API client" row under Accounts and an `AniListConfigDialog` (numeric client ID + redirect URI, Save and sign in, Remove), with Connect on AniList opening the dialog when no client ID is configured; WebView redirect interception and paste fallback use the effective redirect URI; README credentials section updated; version bumped to `2.3.1` / versionCode `13` because `releases/v2.3.0` exists.
- Verification: static balance scan flagged=0, `git diff --check` clean; GitHub Actions run `51484447489` on `8e1af48` - success, `:app:testDebugUnitTest` 210 tests / 0 failures / 0 ignored, `:app:assembleDebug` succeeded.
- Artifact: `releases/v2.3.1/AniBasic-2.3.1-debug.apk` (23,302,084 bytes, SHA-256 `093f4a31c23b8313d432b6a796d842e5a2d0e7132969f7c3e133571b5533b3a1`) plus `SHA256SUMS.txt`; v2.3.0 APK untouched.
- Not verified: no device/emulator available, so the new dialog, on-device client ID sign-in and WebView redirect capture still need a device pass.

### 2026-12-24 - Release 2.3.0: AniList-only posters and in-app AniList sign-in

- Task: remove BetterPoster completely, resolve every poster from AniList only (including MAL and Kitsu catalog titles, matched to their AniList cover), and replace browser-only AniList OAuth with sign-in inside the app.
- Changes: deleted the BetterPoster stack (`BetterPosterRepository`, `BetterPosterProvider`, `ImdbIdResolver`, `PosterResolver`, `PosterCache`, `PosterModels`, `BetterPosterProviderTest`); added `AniListPosterRepository` (in-memory positive cache, in-flight dedupe, existing AniList URL reuse, lookup by AniList ID then MAL ID then title, persistent via `AnimeDao.updatePosterArtwork`); `ArtworkPolicy` now trusts only `anilist.co`; `AniListMapper`/`AnimeRepositoryImpl` prefer AniList artwork; `AniListRemoteDataSource.coverImageUrl` with `gql()`-wrapped cover queries; UI helpers renamed to `AniListPosterState`/`rememberAniListPoster`/`rememberAniListPosterUrl`/`AniListPosterImage` across Discover, Details, Library, Search; `SettingsViewModel`/`SettingsScreen` open an in-app WebView `AniListSignInDialog` that intercepts the callback URL and calls `completeAniListRedirect`, with loading/error/retry and a "Paste link instead" fallback; version bumped to `2.3.0` / versionCode `12` because `releases/v2.2.0` exists and AGENTS.md forbids overwriting APKs.
- Verification: GitHub Actions run `51482464623` on `kusokohei/AniBasic-2.0` commit `2a80a86` - success; `:app:testDebugUnitTest` 210 tests, 0 failures, 0 ignored; `:app:assembleDebug` succeeded. Local static checks: Kotlin balance scan on 25 modified files flagged=0, `git diff --check` clean, no BetterPoster/Cinemeta/PosterResolver/ImdbIdResolver references left in app code (only the intentional rejection fixture in `ArtworkResolverTest`).
- Artifact: `releases/v2.3.0/AniBasic-2.3.0-debug.apk` (23,269,316 bytes, SHA-256 `422de62a2aebab0b5b3779286ed57c493cc36e6495c2a344722b49715cf11310`) plus `SHA256SUMS.txt`, downloaded from the CI artifact; earlier APKs untouched.
- Not verified: no local Android SDK/emulator, so device install, poster rendering, WebView AniList sign-in and TalkBack were not visually tested.
- Next concrete action: install `releases/v2.3.0/AniBasic-2.3.0-debug.apk` on a device, check AniList posters for MAL/Kitsu titles and complete an AniList sign-in inside the WebView sheet.

### 2026-12-24 - Liquid Glass UI overhaul (uncommitted)

- Scope: full-app visual overhaul toward **Liquid Glass over Ink & Ember**, pinned direction requested by the owner. `AppearanceStyle.LIQUID_GLASS` is now the default and first-listed preset; `Cinematic` and `Minimal` remain opt-in. Existing installs keep their stored style because the enum is persisted by name.
- Material system: `AniGradients` gained `glassFill` (diagonal light wash) and `glassRim` (specular border: bright top-left to faint accent bottom-right) for dark and light. `Modifier.aniSurface` now draws the glass fill wash, a `glassRim` brush border when `useGlass && glassBorderHighlight`, and accepts `shadow = false`; glass opacity derives from `GlassIntensity`, `AniSurfaces` exposes `glassBorderHighlight`.
- Consistency: chips, pills, icon buttons, tonal/primary buttons, search fields, notes fields, the details episode console, the Discover hero pill and the floating nav capsule all use the shared glass material; `Theme.kt` pins the full `surfaceContainer*`/`surfaceDim`/`surfaceBright`/`inverse*`/`scrim` roles so sheets, dialogs and menus no longer fall back to baseline purple-greys; `MainActivity` sets status/navigation bar icon appearance from the app theme mode.
- Craft-floor cleanup: removed the eyebrow/kicker rendering from `SectionHeading` and `AniScreenHeader` and all call sites; replaced the `"!"` error glyph with `Icons.Rounded.ErrorOutline`; replaced the Recommendations reason accent bar with a `Lightbulb` icon; removed profile banner accent strips; corner-radius slider now matches the 16..24dp app clamp; compact nav tab target and search clear button meet 48dp.
- Polish carried over: `AniIconButton` 48dp target, `DiscoverSkeleton`/`RecommendationSpotlightSkeleton`, Discover light-hero scrim, auto-advance timer restart, refresh spinner, empty/error message shell, hero meta chips, continue/recent card fixes.
- Docs: added root `DESIGN.md` (canonical DESIGN.md format: token frontmatter + Overview through Do's and Don'ts) describing the Liquid Glass world.
- Verification: NOT compiled or run - no Android SDK/adb/emulator available in this environment (`ANDROID_HOME` unset). Static checks only: brace/paren balance on all modified Kotlin files, icon/symbol import scan, review of diffs. No APK exported, version unchanged (`2.0.2` / `9`).
- Next concrete action: with JDK 17 + Android SDK run `./gradlew :app:compileDebugKotlin :app:testDebugUnitTest`, then `:app:assembleDebug` (export to `releases/v2.0.2/` only if absent, otherwise bump version) and eyeball Liquid Glass/Cinematic/Minimal in dark, AMOLED and light modes.

### 2026-12-24 - Phase 3 UI overhaul: release 2.0.2, verification and docs

- Scope: bumped `versionName` to `2.0.2` / `versionCode` to `9` (`4fcf1a6`); README version summary, test count and current-release line updated; final verification run on 2.0.2; Phase 3 addendum added to `AUDIT_REPORT.md`.
- Tests executed and actual results: `:app:testDebugUnitTest` — exit 0, 28 suites, 213 tests, 0 failures, 0 errors, 0 skipped; `:app:lintDebug` — exit 0, 35 warnings (18 `GradleDependency`, 16 `NewerVersionAvailable`, 1 `AndroidGradlePluginVersion`), 0 code errors; `:app:assembleDebug` — exit 0, exported `releases/v2.0.2/AniBasic-2.0.2-debug.apk` (23,154,628 bytes, SHA-256 `A2DF8736CE1E70EDDDBC6742E6AF9CDA2115EC8DB99EC7C77E144A5814EC9BFF`). Prior `v2.0.1` and older APKs verified unchanged by SHA-256.
- Phase 3 commits: `5b8f1a4`, `1b7ec12`, `7a2a70f`, `8dabc23`, `4644b2d`, `018d48d`, `4fcf1a6` (version bump), `59ad945` (README), `4e74845` (2.0.2 APK export); all 15 screens plus navigation, skeletons, sheets/dialogs and credit sheet covered; Phase 2 commits (`3e443b8`, `469d2b0`, `50c9cb1`, `17e13bc`, `f7c7cdc`) and `0822ada` preserved; branch never pushed.
- Remaining work / blockers: device/emulator visual, interaction, offline, notification, OAuth and TalkBack/font-scale QA; instrumented `connectedDebugAndroidTest`; runtime performance measurements; owner review of data-retention and backup behavior (unchanged from Phase 2).


### 2026-12-24 — Phase 3 UI overhaul: shared skeletons, navigation, sheet/dialog pass

- Scope: `Skeletons.kt` — `DiscoverSkeleton`/`DetailsSkeleton` use the new hero height formulas via `LocalAppDimensions`; `LibrarySkeleton`, `ActivitySkeleton`, `ProfileSkeleton` mirror the redesigned layouts; `SectionHeadingSkeleton` includes the accent bar. `AniBasicNav.kt` — floating bar tabs gained `pressScale` (respects reduced motion). `CreditInfoSheet.kt` — accent-bar section labels, `AniMetaChip` occupations, `RatingBadge` on work posters and press feedback on work cards/character chips.
- Preserved: reduced-motion behavior, shared shimmer clock, nav style/label/compact options and navigation transitions, credit profile loading/retry/open-work/open-character/public-link actions, all alert dialogs and browse/library sort menus.
- Verification: `:app:compileDebugKotlin` passed; `:app:testDebugUnitTest` passed (exit 0). Full lint/assemble/release verification pending.
- Remaining: update `AUDIT_REPORT.md`/`PROGRESS.md` final results, version bump (v2.0.1 APK exists), full test/lint/assemble, export Phase 3 debug APK.

### 2026-12-24 — Phase 3 UI overhaul: Notifications, Settings, Appearance, Activity, Browse

- Scope: `NotificationSettingsScreen` and `SettingsScreen`/`AppearanceScreen` moved to `AniScreenHeader` (no status-bar padding inside LazyColumn); `SectionLabel` gained an accent bar and `SettingLinkRow` press feedback/arrow; `ActivityScreen` moved to `AniScreenHeader` with hero card + `AniStatTile` grid and `SectionHeading` sections; `BrowseScreen` uses `AniScreenHeader` with count chip, accent-bar filter labels and press-scale sort control.
- Preserved: notification permission flow, toggles, steppers, title filter, alert log; settings appearance shortcut, inline theme/accent, account connect/disconnect, Kitsu and AniList dialogs, catalog/sync/conflict/data actions; appearance theme/accent/custom shades, style presets, background/chrome/motion/layout/nav/discover sections, reset/restore; activity stats, mix, genres, monthly chart, timeline, empty state; browse categories/providers/genres/sort/infinite pagination/retry.
- States reviewed in code: loading skeletons, empty/error states, dialogs; no device/emulator visual or TalkBack run available.
- Verification: `:app:compileDebugKotlin` passed; `:app:testDebugUnitTest` passed (exit 0). Full lint/assemble deferred.
- Remaining: shared skeletons, navigation/floating bar, dialogs/sheets/menus review; final docs/tests/APK.

### 2026-12-24 — Phase 3 UI overhaul: Collections, Collection Detail, Recommendations

- Scope: `CollectionsScreen` moved to `AniScreenHeader` (create trailing action) with press-scale cover cards and `AniMetaChip` facts; `CollectionDetailScreen` moved to `AniScreenHeader`, uses `SectionHeading` for manual order, meta chips in the hero card and `RatingBadge`/press feedback on item posters; `RecommendationsScreen` moved to `AniScreenHeader` (refresh trailing action) with rating-badged poster cards and inset reason callouts.
- Preserved: collection create/edit/delete, add/remove/reorder collection items, collection picker, recommendation sections/feedback/add-to-Planned/add-to-collection/refresh and cache notes.
- States reviewed in code: loading skeletons, empty/missing collection, empty recommendations, dialogs; no device/emulator visual or TalkBack run available.
- Verification: `:app:compileDebugKotlin` passed; `:app:testDebugUnitTest` passed (exit 0). Full lint/assemble deferred.
- Remaining: Notifications, Settings, Appearance, Activity, Browse; shared skeletons/navigation/dialogs review.

### 2026-12-24 — Phase 3 UI overhaul: Calendar, Profile, Profile Customize

- Scope: `CalendarScreen` rebuilt on `AniScreenHeader`/`SectionHeading`/`AniMetaChip` with a poster-led next-episode countdown card, press-scale nav buttons and meta-chip event countdowns; `ProfileScreen` rebuilt with editorial header, 2x2 `AniStatTile` summary and watch-stats grids, and `AniActionRow` preference links; `ProfileCustomizeScreen` moved to the shared editorial header (removing its bespoke top card and separate intro block).
- Preserved: Calendar modes/filters/hide-unhide/local timezone/refresh; Profile stats/favourites/account sync/sync-all/conflict resolution/history/navigation links; Profile Customize fields, favourite anime/genre pickers, accent/theme selection, visibility toggles, stats preview and save.
- States reviewed in code: loading skeletons, empty states, populated lists/cards, sync report/conflict/history; no device/emulator visual or TalkBack run available.
- Verification: `:app:compileDebugKotlin` passed; `:app:testDebugUnitTest` passed (exit 0). Full lint/assemble deferred.
- Remaining: Collections, Collection Detail, Recommendations, Notifications, Settings, Appearance, Activity, Browse; shared skeletons/navigation.

### 2026-12-24 — Phase 3 UI overhaul: Details, Library, Search

- Scope: `LibraryScreen` rebuilt on `AniScreenHeader`/`AniStatTile`/`AniActionRow` (editorial header, summary tiles, filter row, refined list rows/grid cells); `SearchScreen` rebuilt with editorial header, section labels, result cards with poster rating badges, refined filter sheet; `AnimeDetailsScreen` hero shortened to a responsive cap, rating chip accented, episode/progress console inset, header padding escape hatch added to `AniScreenHeader`.
- Preserved: Library filters/sort/view-mode/collections/+1; Search debounce/provider/filters/suggestions/history/lazy pagination; Details library actions/status/notes/favourite/trailer/related/credits/credit sheet; no ViewModel or data behavior changed.
- States reviewed in code: loading skeletons, error, empty, populated, filter sheet/dialog/sheet; no device/emulator visual or TalkBack run available.
- Verification: `:app:compileDebugKotlin` passed; `:app:testDebugUnitTest` passed (exit 0). Full lint/assemble deferred.
- Remaining: Calendar, Profile, Profile Customize, Collections, Collection Detail, Recommendations, Notifications, Settings, Appearance, Activity, Browse; shared skeletons/navigation.

### 2026-12-24 — Phase 3 UI overhaul: shared editorial components + Discover

- Scope: added `EditorialComponents.kt` (`AniScreenHeader`, `AniMetaChip`, `AniStatTile`, `AniActionRow`); refined shared `SectionHeading`, `AniPoster`, `EmptyStateView` and `ErrorStateView`; rebuilt `DiscoverScreen` while preserving its ViewModel, feed ordering, quick-add and episode-progress behavior.
- Discover states reviewed in code: loading skeleton, error with retry, empty with refresh, populated hero/rails/footer; no device/emulator visual or TalkBack run was available.
- Verification: `:app:compileDebugKotlin` passed; `:app:testDebugUnitTest` passed (exit 0). Full lint/assemble deferred until all screens are addressed.
- Remaining: redesign Details, Library, Search, Calendar, Profile, Profile Customize, Collections, Collection Detail, Recommendations, Notifications, Settings, Appearance, Activity and Browse; update shared skeletons/navigation as needed.

### 2026-12-24 — Phase 2 data-integrity fixes, migration tests and 2.0.1 build

- Phase/tasks addressed: audit P0/P1 items `A-01`, `A-03`, `A-02` and Room schema/migration integrity; no UI layout, schema version, provider-mapping, dependency or data-product behavior changes.
- Commits: `3e443b8` (`A-01` shared lock + CAS sync transactions and 8 race tests); `469d2b0` (`A-03` shared `AnimeMatcher` policy, `findByTitleNeedle`, safe cache dedupe and tests); `50c9cb1` (`A-02` notification/calendar interpolation and exact-copy tests); `17e13bc` (tracked Room v5 schema `5.json` + Robolectric 1→5 migration test).
- Files changed: `.gitignore`; `app/schemas/.../5.json`; `Daos.kt`; `AnimeRepositoryImpl.kt`; `LibraryRepositoryImpl.kt`; new `LibraryMutationCoordinator.kt`; `SyncRepositoryImpl.kt`; `AnimeMatcher.kt`; `SyncModels.kt`; `NotificationEngine.kt`; `CalendarViewModel.kt`; tests `SyncRepositoryConcurrencyTest.kt`, `AnimeMatcherTest.kt`, `AnimeIdentityCacheTest.kt`, `WatchlistReminderCopyTest.kt`, `CalendarHiddenTitleTest.kt`, `DatabaseMigrationTest.kt`, `BetterPosterProviderTest.kt`; version in `app/build.gradle.kts`; new `releases/v2.0.1/AniBasic-2.0.1-debug.apk`; docs `AUDIT_REPORT.md`, `PROGRESS.md`.
- Tests executed and actual results: `:app:testDebugUnitTest` — 28 suites, 213 tests, 0 failures, 0 errors, 0 skipped; `:app:lintDebug` — exit 0, 35 warnings (18 `GradleDependency`, 16 `NewerVersionAvailable`, 1 `AndroidGradlePluginVersion`), no code errors; `:app:assembleDebug` — exit 0 and exported `releases/v2.0.1/AniBasic-2.0.1-debug.apk` (23,138,244 bytes, SHA-256 `818B4181BFC4AE8C45C78C362D9ABCD95BF372E2C50F2324D6B4C0E2B02C2BFA`).
- Remaining work: device/emulator install/UI/TalkBack/offline QA, instrumented migration/UI tests via `:app:connectedDebugAndroidTest`, performance measurements, and owner confirmation of episode-history deletion and disabled backup/export behavior. Lint version notices intentionally left.
- Next concrete action: run the device QA checklist when a device/emulator is available; review data-retention and backup/export product decisions separately.

### 2026-12-24 — Audit, reliability/design-system pass, QA and release build

- Phase/tasks addressed: Phases 0–6 (backend/reliability, design tokens, focused tests, lint, release build); full device QA and per-screen visual overhaul remain partial.
- Files changed: core (`AppResult`, `AniBasicApplication`); data (`Daos`, repositories, artwork `BetterPosterRepository`/`ImdbIdResolver`/`PosterResolver`); domain (`AnimeRepository`, `UseCases`); notifications (`NotificationEngine`, `AniBasicNotificationWorker`); ViewModels (`Discover`, `Library`, `AnimeDetails`, `Recommendations`, `Search`, `Browse`, `Calendar`, `CollectionDetail`, `ProfileCustomize`, `NotificationSettings`); UI/theme (`Color`, `Shape`, `Skeletons`, `CinematicBackdrop`, Discover/Details/Profile/Settings/Appearance/Collections/CollectionDetail/ProfileCustomize/Activity screens); `app/build.gradle.kts`; README; tests (`AppResultTest`, `GetHomeFeedUseCaseTest`, `SearchViewModelTest`, `BetterPosterProviderTest`).
- Tests executed and actual results: `:app:testDebugUnitTest` — 178 passed / 0 failed; `:app:lintDebug` — passed with 35 dependency-version warnings; `:app:assembleDebug` — passed and exported verified APK.
- Remaining work: device/emulator smoke and interaction pass, migration tests, TalkBack/accessibility audit, performance measurements, optional exhaustive screen-by-screen visual polish.
- Next concrete action: run on a device/emulator when available; verify install/launch, key journeys and offline behavior, then continue the remaining visual checklist.

### 2026-12-24 — Full codebase audit report

- Phase/tasks addressed: completed the Phase 0 audit deliverables in `AUDIT_REPORT.md` (repository/baseline safety, architecture and dependency/data-flow map, 15-route screen/component inventory, 13 backend flow maps, confirmed findings and performance opportunities, data-loss/migration risks, test coverage gaps, prioritized P0/P1/P2 implementation plan).
- Files changed: added `AUDIT_REPORT.md`; updated `PROGRESS.md`. No app source, tests, schema, dependencies, version or APK were changed.
- Confirmed findings: `A-01` High (sync/conflict writes can race with local library mutations and lose edits/dirty flags); `A-03` Medium (alternative-title-only matching can create duplicate anime rows); `A-02` Low (literal `${...}` placeholders in notification/calendar copy).
- Performance opportunities (code-derived, not runtime-measured): `P-01` per-anime cache lookup is up to 5 sequential DAO queries; `P-02` `SyncPlanner` O(R x L) matching with per-comparison regex normalization; `P-03` provider push/fetch request amplification and sequential sync actions; `P-04` recent-episode ordering lacks a matching index; `P-05` Discover double library observation and ranking recompute.
- Data/migration notes: Room remains v5; generated schema `5.json` is local-only and ignored by `.gitignore`; no `androidTest`/migration tests; library removal deletes episode history; `allowBackup=false` and no local export/import was found; token-vault key-loss cleanup needs device testing.
- Tests executed this session: none — documentation-only audit; prior verified results on commit `0822ada` remain 178 unit tests passed, lint exit 0 with 35 dependency-version warnings, debug APK verified at `releases/v2.0.0/AniBasic-2.0.0-debug.apk`.
- Remaining work / blockers: device/emulator smoke and all-route interaction pass, TalkBack/accessibility check, real Room migration/instrumented tests, runtime frame/memory/network measurements, and owner review of the audit report before starting P0 `A-01` fix.
- Next concrete action: review `AUDIT_REPORT.md`, then implement P0 `A-01` with deterministic fake-remote concurrency tests before broader sync/performance changes.

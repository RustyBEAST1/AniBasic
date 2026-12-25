# Phase 3H — Remaining Screens Audit & Migration Plan

> Status: **audit and planning only**. No application source, ViewModel, repository, provider, navigation, database, Gradle/dependency, theme or release change was made for this phase. No screen redesign was started; no commit, push or release export was performed. Implementation awaits owner approval.

- **Repository:** C:\Anibasic 2.0\AniBasic-2.0
- **Branch:** `anibasic-gilded-night-ui`
- **HEAD:** `92ded24c1793014e2f8bdd0f1f0475d3e5e39670` — `feat(ui): redesign Staff & Credits with Gilded Night`
- **Parent of HEAD:** `d75a8294677fa8b556635309ad090bc13e408b5b` — `feat(ui): redesign Anime Details with Gilded Night`
- **App version:** `2.7.5` / `versionCode 24` (unchanged)
- **Reference:** `docs/GILDED_NIGHT_DESIGN_SYSTEM.md` §§1–19 and `AniBasic_UI_Overhaul_Roadmap.md`

---

## 1. Executive summary

Phase 3G committed the Staff & Credits redesign at `92ded24` and left a clean tracked working tree. Phase 3H audited every remaining non-Gilded-Night screen, the shared modal sheet, the settings primitives they share, the route graph, their ViewModels/repositories and the existing tests, without modifying application code.

**Coverage result**

- The app has **17 routes** in `AniBasicNav.kt` (confirmed by enumerating the `Route` sealed class and all `composable(...)` blocks).
- **7 routes are already migrated** to the Gilded Night pattern: Discover, Search, Library, Calendar, Profile, Anime Details, Staff & Credits.
- **10 routes remain**: Activity, Browse, TrailerPlayer, Settings, Appearance, Recommendations, Collections, CollectionDetail, NotificationSettings, ProfileCustomize (`profile/edit`).
- **1 shared modal sheet remains** outside the route graph: `CreditInfoSheet` (used by Anime Details and Staff & Credits and untouched in Phase 3G; last modified in `83ed8c3`).
- `AniComponentShowcase` is preview-only and not a route. `CinematicLaunchOverlay` is already part of the Phase 2 shell.

**Overall assessment**

- All remaining screens use real repositories/providers and real state; no mock data or invented metrics were found. Functionality and data dependencies can be preserved while the UI is rebuilt.
- The largest visual gap is **legacy glass used as content**: `AniCard` (and `SettingsCard`, which wraps it), `AniPill`, `AniPoster`, `EmptyStateView`, `ErrorStateView` and several raw `aniSurface(floating = true)` panels still draw the old floating-glass styling inside content lists and settings cards.
- Settings UI primitives (`SectionLabel`, `SettingsCard`, `ToggleRow`, `SettingLinkRow`) are declared `internal` inside `SettingsScreen.kt` and imported by Appearance (same package), NotificationSettings, ProfileCustomize and Collections (`ToggleRow`). Search and Credits use their own private section labels, so they are not import-coupled to these primitives. This is the biggest reuse/extraction opportunity.
- **Confirmed UX/behaviour-visible problems to fix during redesign (not pre-existing data bugs):**
  1. Validation and picker error messages are written to `state.message` but rendered behind the still-open dialog in Collections, CollectionDetail and Recommendations, so users do not see why saving/adding failed.
  2. CollectionDetail empty copy says "drag them into the order you want" while the only reorder control is up/down arrows.
  3. Notification recent alerts render the raw `dedupeKey` string as the secondary line (technical/opaque to users).
  4. Recommendations refresh button has no visible loading state while refresh runs; its two rows of pills do not wrap (no `FlowRow`) so large-font/narrow widths can clip.
  5. Settings "Disconnect", "Clear" search history and Appearance "Reset theme & colours" / "Reset surface style" / "Reset layout & type" run immediately with no confirmation (unlike collection delete or Appearance "Reset everything").
  6. Appearance "Move up" on the first Discover section is a focusable/clickable no-op with a "Move ... up" description; a disabled visual tint is not disabled semantics.
  7. Browse grid keys include the list index (`browse_<id>_<title>_<index>`), so keys churn when sort/filter changes results.
  8. `AniPill` hard-codes `Role.Tab` for every pill, yet it is used as action buttons ("Connect", "Disconnect", "Clear", "Like", "Dislike", "Hide", "Add to Planned", "Add to collection", "Try again"). That produces wrong accessibility roles for actions. (Its wrapped progress/hit target is fine: `AniIconButton` exposes a 48dp clickable box even when the painted circle is 34–38dp.)
  9. `Settings` and `Appearance` both offer theme/accent controls with different models (Settings uses `AccentPreset` mapped onto `AccentPalette`; Appearance exposes all `AccentPalette` entries plus custom shades). Two editors for the same preference is a hierarchy/confusion issue that should be resolved without changing preference storage.
  10. Inset/padding handling is mixed: Activity/Collections/CollectionDetail/Recommendations/NotificationSettings/ProfileCustomize use `LocalAniInsets.current.contentBottom`, but Browse uses hard-coded 44dp bottom on its grid, and Settings/Appearance use `navigationBarsPadding()` plus hard-coded 44dp.

**Recommended order (details in §10–11):** extract shared settings/notice/dialog primitives and fix `AniPill` role handling → Collections/CollectionDetail → NotificationSettings/ProfileCustomize → Settings/Appearance → Recommendations → Activity/Browse → Trailer/CreditInfoSheet polish → final legacy cleanup and QA.

---

## 2. Verified Git baseline and working tree

Commands run from the workspace root before any documentation edit:

| Check | Result |
|---|---|
| `git branch --show-current` | `anibasic-gilded-night-ui` |
| `git rev-parse HEAD` | `92ded24c1793014e2f8bdd0f1f0475d3e5e39670` |
| `git rev-parse HEAD^` | `d75a8294677fa8b556635309ad090bc13e408b5b` |
| `git show --stat --oneline HEAD` | `feat(ui): redesign Staff & Credits with Gilded Night`; 7 files (PHASE_3G_VALIDATION.md, PROGRESS.md, Skeletons.kt, CreditsPresentation.kt, CreditsScreen.kt, CreditsPresentationTest.kt, docs/GILDED_NIGHT_DESIGN_SYSTEM.md) |
| Recent log | `92ded24` → `d75a829` → `a8e21e0` → `8a00ac5` → `d9b4117` (expected Phase 3G→3F→3E→3D→3C chain) |
| `versionName` / `versionCode` | `2.7.5` / `24` |
| `git diff --stat` | empty (no tracked changes at baseline) |
| `git diff --check` | exit 0, no output |
| `git status --short` | only pre-existing untracked files/directories, unchanged: `.impeccable/`, `.opencode/`, `AniBasic_2.0_Midnight_Glass_UI_Overhaul_Prompt.md`, `AniBasic_UI_Overhaul_Roadmap.md`, `PRODUCT.md`, `UI_AUDIT_REPORT.md`, `artifacts/`, `releases/v2.1.0` … `releases/v2.7.5`, `uploads/` |
| Release artifact | `releases/v2.7.5/AniBasic-2.7.5-debug.apk` — 23,662,532 bytes; SHA-256 `1E4A82725C64E16C508962DAD5A6C97C3BCF4BC680F392EB49FC6D5B7795CEFA`; unchanged |
| Docs drift noted (not edited) | `docs/GILDED_NIGHT_DESIGN_SYSTEM.md` still says Phase 3G is uncommitted in its status section; left untouched because Phase 3H is audit-only and the doc is not a Phase 3H deliverable beyond the required report/progress update |
| Runtime tooling | `adb-unavailable` (not on PATH); no device/emulator QA possible |

No Commit was created, no branch changed, nothing staged, nothing pushed, no reset/clean/stash/force used and no release artifact was touched. Only `PHASE_3H_REMAINING_SCREENS_AUDIT.md` (new) and the Phase 3H entry in `PROGRESS.md` are added by this phase.

---

## 3. Complete remaining-screen inventory

### 3.1 Routes (10)

| # | Screen | Route | Source files (lines) | ViewModel (lines) | Entry points |
|---|---|---|---|---|---|
| 1 | Activity | `activity` | `ui/screens/activity/ActivityScreen.kt` (639) | `ActivityViewModel.kt` (156) | Profile → Activity via `navigateTab`; dock remains visible because Activity has no own back affordance |
| 2 | Browse | `browse?category={category}` (nullable String arg) | `ui/screens/browse/BrowseScreen.kt` (396) | `BrowseViewModel.kt` (194) | Discover category shortcuts → `Browse.create(category)` |
| 3 | Trailer player | `trailer/{videoId}` (String arg) | `ui/screens/details/TrailerPlayerScreen.kt` (357) | none (WebView screen; pure URL helpers) | Anime Details trailer card |
| 4 | Settings | `settings` | `ui/screens/settings/SettingsScreen.kt` (1040; also owns shared settings primitives) | `SettingsViewModel.kt` (318) | Profile → Settings |
| 5 | Appearance | `appearance` | `ui/screens/settings/AppearanceScreen.kt` (855) | `AppearanceViewModel.kt` (148) | Profile → Appearance; Settings "Look, layout & typography" row |
| 6 | Recommendations | `recommendations` | `ui/screens/recommendations/RecommendationsScreen.kt` (385) | `RecommendationsViewModel.kt` (274) | Discover recommendations entry |
| 7 | Collections | `collections` | `ui/screens/collections/CollectionsScreen.kt` (457; also owns shared `CollectionEditorDialog`) | `CollectionsViewModel.kt` (115) | Library → Collections |
| 8 | Collection detail | `collection/{collectionId}` (Long arg) | `ui/screens/collections/CollectionDetailScreen.kt` (542) | `CollectionDetailViewModel.kt` (185) | Collections list → row |
| 9 | Notification settings | `notifications` | `ui/screens/notifications/NotificationSettingsScreen.kt` (490) | `NotificationSettingsViewModel.kt` (136) | Calendar → Notifications; Profile → Notifications |
| 10 | Profile customize | `profile/edit` | `ui/screens/profile/ProfileCustomizeScreen.kt` (550) | `ProfileCustomizeViewModel.kt` (178) | Profile → edit/customize |

### 3.2 Non-route UI still in scope

| Item | Location | Used by | Notes |
|---|---|---|---|
| `CreditInfoSheet` (ModalBottomSheet) | `ui/screens/details/CreditInfoSheet.kt` (473) | `CreditsScreen.kt:171`, `AnimeDetailsScreen.kt:642` | Untouched by Phase 3G (last commit `83ed8c3`); partially Gilded-Night-aligned but still uses legacy floating `aniSurface` for avatar/character chips |
| `AniListSignInDialog` (full-screen WebView Dialog) | `SettingsScreen.kt:568–812` | Settings | In-app OAuth; lint warning `SetJavaScriptEnabled` at `SettingsScreen.kt:605` (pre-existing) |
| Kitsu sign-in `AlertDialog` and AniList manual-callback `AlertDialog` | `SettingsScreen.kt:413–560` | Settings | `surfaceContainerHigh`; credential fields cleared after use |
| `CollectionEditorDialog` (`internal`) | `CollectionsScreen.kt:350–445` | Collections, CollectionDetail | Cross-file coupling; delete-confirm dialog lives in `CollectionsScreen.kt` and `CollectionDetailScreen.kt` separately |
| Settings primitives (`internal`): `SectionLabel`, `SettingsCard`, `ToggleRow`, `SettingLinkRow` | `SettingsScreen.kt:823–1040` | Appearance (same package), NotificationSettings, ProfileCustomize, Collections (`ToggleRow`), Settings | See §8 for exact coupling; they are not in `ui/components`. Search and Credits use their own private section labels and are not import-coupled |
| `AniComponentShowcase` | `ui/components/AniComponentShowcase.kt` | Preview only | Not a route; not user-visible |

### 3.3 Already migrated (not redesigned in Phase 3H)

Discover, Search, Library, Calendar, Profile, Anime Details, Staff & Credits (`CreditsScreen`). Their presentation helpers/tests and shared skeletons are the reference patterns.

---

## 4. Navigation & route inventory

- **Graph:** one flat `NavHost` in `ui/navigation/AniBasicNav.kt`; no nested graphs. `startDestination = discover`, `AniAppScaffold` wraps the host with `AniFloatingDock`.
- **Top destinations (5, dock shown):** `discover`, `search`, `library`, `calendar`, `profile`.
- **Dock exception:** `activity` also shows the dock (`AniBasicNav.kt:106–110`) because Activity has no in-screen back button; it is entered with `navigateTab` from Profile.
- **Secondary routes (all use `popBackStack()` for back, dock hidden):** `browse`, `details/{animeId}`, `credits/{animeId}`, `trailer/{videoId}`, `settings`, `appearance`, `recommendations`, `collections`, `collection/{collectionId}`, `notifications`, `profile/edit`.
- **Route arguments:** `browse?category={category}` (String, nullable, default null; unknown values fall back to null category), `trailer/{videoId}` (String, missing/unsafe handled by `isSafeYoutubeVideoId`), `collection/{collectionId}`, `details/{animeId}`, `credits/{animeId}` (Long).
- **Tab navigation:** `navigateTab` uses `popUpTo(graph.findStartDestination().id) { saveState = true }`, `launchSingleTop = true`, `restoreState = true`. Repeated taps on the active destination are no-ops in the shell.
- **Callbacks that must not change during migration:** Activity `onOpenAnime`/`onOpenLibrary`; Browse `initialCategory`/`onBack`/`onOpenAnime`; Trailer `videoId`/`onBack`; Settings `onBack`/`onOpenAppearance`; Appearance `onBack`; Recommendations `onBack`/`onOpenAnime`; Collections `onBack`/`onOpenCollection`; CollectionDetail `onBack`/`onOpenAnime`; Notifications `onBack`; ProfileCustomize `onBack`.
- **Transitions:** global fade + horizontal slide driven by `AppMotion.duration(280, appearance)`; unchanged by Phase 3H.
- **Overlays not routed:** `CreditInfoSheet` modal sheet; Settings auth dialogs; collection editor/delete-confirm/picker dialogs; Recommendations collection picker; Appearance reset dialog.
- **Inconsistency noted:** there is no `BackHandler` on Activity (intentional per shell comment) and no route-level deep links configured in this file.

---

## 5. Screen-by-screen audit

Each screen uses the same 11 audit dimensions:

1. Route & entry points
2. Files & ViewModel
3. Layout, shell & insets
4. Gilded Night alignment / legacy components
5. Content & hierarchy
6. States (loading/empty/error)
7. Overlays (dialogs/sheets/menus)
8. Interaction & accessibility
9. Functionality & data dependencies
10. Confirmed problems / risks
11. Classification & test gap

### 5.1 Activity (`activity`)

| # | Dimension | Findings |
|---|---|---|
| 1 | Route & entry points | `activity`; reached from Profile via `navigateTab`; shows dock; `onOpenAnime`, `onOpenLibrary` callbacks |
| 2 | Files & ViewModel | `ActivityScreen.kt` (639), `ActivityViewModel.kt` (156) |
| 3 | Layout, shell & insets | `AniScreenScaffold` + root `LazyColumn` with top 4dp and `LocalAniInsets.current.contentBottom`; `AniScreenHeader` (title "Your episode history" + fixed explanatory subtitle); manual 20dp horizontal paddings inside items |
| 4 | Gilded Night alignment / legacy components | Still legacy: `AniCard` (glass), `AniStatTile`, `AniMetaChip`, `EmptyStateView`, `SectionHeading`, `ActivitySkeleton`; no `aniContentSurface` |
| 5 | Content & hierarchy | Real summary stats from `LibraryRepository.observeRecentActivity(limit = 400)` + `observeLibrary`; completion ring, 24-minute-per-episode heuristic labelled as estimate; status mix; genre breakdown; monthly chart; day-grouped timeline (16 days) |
| 6 | States | Loading: `ActivitySkeleton`; empty: `librarySize == 0 && !hasTimeline` → `EmptyStateView` with library action; populated timeline; no error state (local flows only, which is honest) |
| 7 | Overlays | None |
| 8 | Interaction & accessibility | Day headers + episode rows; episode rows open anime details; completion ring has Canvas semantics; status mix uses text labels (not colour alone); day episodes are rendered with a non-lazy loop inside each day item; 20dp padding is hard-coded |
| 9 | Functionality & data dependencies | Read-only observation of `LibraryRepository`; stats/timeline computed in ViewModel; must preserve 24-min heuristic, limit 400, day grouping and callbacks |
| 10 | Confirmed problems / risks | Long histories can create a very tall single day item because day episodes are not lazy rows; legacy glass/empty-state components; manual padding; no presentation helpers/tests |
| 11 | Classification & test gap | **Full Gilded Night redesign** (moderate). No Activity screen tests; `ActivityViewModel` grouping/stat logic should gain pure presentation helpers + tests |

### 5.2 Browse (`browse?category={category}`)

| # | Dimension | Findings |
|---|---|---|
| 1 | Route & entry points | `browse?category={category}` (nullable String); entered from Discover category shortcuts with `BrowseCategory.name`; `onBack` popBackStack; `onOpenAnime`; dock hidden |
| 2 | Files & ViewModel | `BrowseScreen.kt` (396), `BrowseViewModel.kt` (194) |
| 3 | Layout, shell & insets | `AniScreenScaffold` + fixed `AniScreenHeader(onBack)` above a `LazyVerticalGrid` (header does not scroll with content); grid content padding hard-coded `start/end 20dp`, `bottom 44dp` with **no** `LocalAniInsets.current.contentBottom`; nested `LazyRow`s for categories/providers/genres |
| 4 | Gilded Night alignment / legacy components | Legacy `AniPill`, `AniPoster`, `AniMetaChip`, `ErrorStateView`, `EmptyStateView`, `GridSkeleton`; sort popover uses `aniSurface(floating = true)` and `DropdownMenu` on `surfaceContainerHigh` |
| 5 | Content & hierarchy | Category chips, provider pills, genre chips, count meta chip, sort control, adaptive poster grid, load-more footer, end text |
| 6 | States | `GridSkeleton` loading; initial error `ErrorStateView` with retry; page error footer; empty and "no genre" `EmptyStateView`; has-next-page load-more; end-of-list text |
| 7 | Overlays | Sort `DropdownMenu` (legacy floating glass trigger) |
| 8 | Interaction & accessibility | Pagination via `snapshotFlow` + `loadNextPage`; poster tap opens details; category/provider/genre/sort selection; `AniPill` gives `Role.Tab` semantics; no stable key requirement on nested rows beyond animation |
| 9 | Functionality & data dependencies | `BrowseViewModel` calls real AniList/other providers; category arg, provider, genre, sort and pagination state; error mapping; must preserve paging/retry and provider switching |
| 10 | Confirmed problems / risks | Grid key includes index: `key = { index, anime -> "browse_${anime.id}_${anime.title}_$index" }` (`BrowseScreen.kt:257`), so keys change under sort/filter; hard-coded bottom padding and non-scrolling header; legacy glass/pills; no Browse tests or presentation helpers |
| 11 | Classification & test gap | **Full Gilded Night redesign** (moderate-high). New `BrowsePresentation` helpers (grid key, labels, banners, empty/error copy) + unit tests recommended |

### 5.3 Collections (`collections`)

| # | Dimension | Findings |
|---|---|---|
| 1 | Route & entry points | `collections`; entered from Library; `onBack`, `onOpenCollection`; dock hidden |
| 2 | Files & ViewModel | `CollectionsScreen.kt` (457, includes `internal CollectionEditorDialog`), `CollectionsViewModel.kt` (115) |
| 3 | Layout, shell & insets | `AniScreenScaffold` + `LazyColumn` top 4dp / bottom `LocalAniInsets.current.contentBottom`; `AniScreenHeader` with Add trailing action; list keys `col_${id}` |
| 4 | Gilded Night alignment / legacy components | Legacy `AniCard` cover cards with accent gradient/scrim, `Phase3NoticeCard`, `ListRowsSkeleton`, `EmptyStateView`; `CollectionEditorDialog` uses `AlertDialog` on `surfaceContainerHigh` and `OutlinedTextField` with `phase3FieldColors` |
| 5 | Content & hierarchy | Collection cards (cover, name, metadata, Open/Edit/Delete), create/edit dialog (name, description, cover URL, accent colour picker, public toggle), delete confirmation dialog |
| 6 | States | Loading `ListRowsSkeleton`; empty `EmptyStateView` + create; populated list; `state.message` notice card for validation/success; no separate load error (local repository) |
| 7 | Overlays | `CollectionEditorDialog` (shared with CollectionDetail) and delete confirmation `AlertDialog` |
| 8 | Interaction & accessibility | Cover and "Open collection" text both open; Edit/Delete `TextButton`s; `AniCard` has no press-scale feedback; accent picker; public flag explained honestly as local-only/not uploaded; cover URL restricted to https |
| 9 | Functionality & data dependencies | `CollectionsViewModel` + `Phase3Repository`; create/update/delete collections, collection list observation; dialog state; error/success messages |
| 10 | Confirmed problems / risks | **Validation errors from `saveCollection` are written to `state.message` while the editor dialog stays open, so the error card is hidden behind the dialog.** Legacy content surfaces; internal editor dialog lives in this file; compact `TextButton`s (visual density below 48dp guidance, though Material provides its own minimum); no collection screen tests |
| 11 | Classification & test gap | **Full Gilded Night redesign** + extract editor/fields; fix inline dialog error display; pure validation/format helpers + tests |

### 5.4 CollectionDetail (`collection/{collectionId}`)

| # | Dimension | Findings |
|---|---|---|
| 1 | Route & entry points | `collection/{collectionId}` (Long arg); entered from Collections; `onBack`, `onOpenAnime`; dock hidden |
| 2 | Files & ViewModel | `CollectionDetailScreen.kt` (542), `CollectionDetailViewModel.kt` (185) |
| 3 | Layout, shell & insets | `AniScreenScaffold` + `LazyColumn` top 4dp / bottom `contentBottom`; `AniScreenHeader`; adaptive `GridSkeleton` (104dp / 430dp height) for loading; list keys `cd_item_${animeId}` |
| 4 | Gilded Night alignment / legacy components | Legacy `AniCard` hero and item rows with accent gradient/scrim, `AniMetaChip`, `AniIconButton` at 36dp painted size (48dp clickable wrapper), picker dialog on `surfaceContainerHigh`; `Phase3NoticeCard` used for messages |
| 5 | Content & hierarchy | Hero card (name, cover, description, rating, item count, edit/delete/add), ordered item rows (position number, poster + rating badge, title/meta, up/down/remove), manual order heading, collection editor dialog, add-anime picker dialog |
| 6 | States | `GridSkeleton` loading; `EmptyStateView` for not-found and empty collection; populated list; notice messages for added/removed/deleted/errors; deleted → `onBack()` |
| 7 | Overlays | Shared `CollectionEditorDialog` and delete confirmation; picker `AlertDialog` with non-lazy `Column`/`verticalScroll` `forEach` over candidates |
| 8 | Interaction & accessibility | Poster and title open details; up/down move with proper content descriptions (down is a rotated `ArrowUpward`); remove has no undo or confirmation; rating appears twice (badge + meta) for each item; 36dp visuals use `AniIconButton`'s 48dp hit box |
| 9 | Functionality & data dependencies | `CollectionDetailViewModel` + `Phase3Repository` + library candidates; add/remove/reorder items, edit/delete collection, reorder persistence; must keep ordering semantics and candidate loading |
| 10 | Confirmed problems / risks | **Empty copy says "drag them into the order you want" while only up/down arrows exist** (section subtitle correctly says arrows); **picker failure and edit-validation messages are hidden behind the open dialog**; redundant rating display; non-lazy picker list and non-lazy candidate `forEach`; no undo on remove; internal dialog coupling from CollectionsScreen; no screen tests |
| 11 | Classification & test gap | **Full Gilded Night redesign** + extract shared collection dialogs/picker/row; fix hidden errors and misleading copy; add presentation tests (ordering, rating/meta, labels) |

### 5.5 Recommendations (`recommendations`)

| # | Dimension | Findings |
|---|---|---|
| 1 | Route & entry points | `recommendations`; entered from Discover; `onBack`, `onOpenAnime`; dock hidden |
| 2 | Files & ViewModel | `RecommendationsScreen.kt` (385), `RecommendationsViewModel.kt` (274) |
| 3 | Layout, shell & insets | `AniScreenScaffold` + `LazyColumn` top 4dp / bottom `contentBottom`; `AniScreenHeader` ("Recommended for you." + provider subtitle) with refresh `AniIconButton` trailing |
| 4 | Gilded Night alignment / legacy components | Legacy `AniCard` message cards, hint card and recommendation rows; `EmptyStateView`, `SectionHeading`, `AniPill`, nested `aniSurface` reason callout, `ListRowsSkeleton`; picker `AlertDialog` on `surfaceContainerHigh` |
| 5 | Content & hierarchy | Provider subtitle, refresh action, notice/message, empty-library hint, provider empty state, sections (each with `SectionHeading`), recommendation cards (poster, title/meta, rating badge, reason, Like/Dislike/Hide, Add to Planned / Add to collection), picker dialog |
| 6 | States | `ListRowsSkeleton` on first load; message card for provider/cache/partial-source notes; empty-library hint; empty recommendations `EmptyStateView`; populated sections; refresh has no visible loading affordance (ViewModel guards concurrent jobs) |
| 7 | Overlays | Collection picker `AlertDialog` with a plain non-lazy `Column` (many collections can overflow) |
| 8 | Interaction & accessibility | Feedback toggles (Like/Dislike/Hide), add to Planned, add to collection via picker, open anime, refresh; keys stable by section + anime id (`rec_${section.name}_${anime.id}`); two Rows of pills do not wrap (`FlowRow` absent) and can clip at large font/narrow widths; `AniPill` gives Tab role for actions; rating shown twice (badge + meta) |
| 9 | Functionality & data dependencies | `RecommendationsViewModel` + `RecommendationEngine` + `Phase3Repository` + `AnimeRepository` + `LibraryRepository` + `PreferencesRepository` + `AddToLibraryUseCase`; on-device computation from library statuses/ratings/favourites/genres/studios/formats/eras, like/dislike/hide feedback, and provider trending/popular/seasonal; cached result fallback re-filtered against current library/feedback; real device computation, no remote recommendation service |
| 10 | Confirmed problems / risks | Refresh has no progress state; **picker failure message is hidden behind the open dialog** (same `state.message` pattern); non-wrapping pill rows; non-lazy collection picker; redundant rating; legacy glass cards/pills; no UI tests for this screen (only `Phase3LogicTest` engine coverage) |
| 11 | Classification & test gap | **Full Gilded Night redesign**. New `RecommendationsPresentation` helpers (labels, keys, empty/notice copy, section titles) + unit tests; engine tests stay untouched |

### 5.6 NotificationSettings (`notifications`)

| # | Dimension | Findings |
|---|---|---|
| 1 | Route & entry points | `notifications`; entries from Calendar and Profile; `onBack` popBackStack; dock hidden |
| 2 | Files & ViewModel | `NotificationSettingsScreen.kt` (490), `NotificationSettingsViewModel.kt` (136) |
| 3 | Layout, shell & insets | `AniScreenScaffold` + `LazyColumn` top 4dp / bottom `contentBottom`; `AniScreenHeader`; `ThinDivider` local helper; settings primitives from `SettingsScreen.kt` |
| 4 | Gilded Night alignment / legacy components | Legacy `AniCard` system-access card, `ListRowsSkeleton`, `AniTonalButton`; `SectionLabel`/`SettingsCard`/`ToggleRow` still go through legacy `AniCard`; `AniPill` title-filter list; `AniIconButton` 38dp painted size with 48dp clickable wrapper; `Phase3NoticeCard` not used |
| 5 | Content & hierarchy | System notification access card + permission CTA, master switch, categories, timing steppers, quiet hours, title filter (watching-titles pill list), recent alerts log, footnote |
| 6 | States | Loading `ListRowsSkeleton`; permission allowed/denied states; empty watching list copy; empty vs populated recent alerts; **no error feedback if settings load/save fails** (repository failures not surfaced) |
| 7 | Overlays | Android permission launcher and system settings intent; lifecycle resume re-check; no dialogs |
| 8 | Interaction & accessibility | Permission request flow on Android 13+ and fallback to system settings; master/category/timing/quiet/title-filter toggles; steppers with content descriptions "Decrease/Increase ..."; full-width pill list for many watching titles is non-lazy; log row shows type label + raw key + timestamp |
| 9 | Functionality & data dependencies | `NotificationSettingsViewModel` + `Phase3Repository` + `NotificationScheduler`; real persisted settings; category copy honestly states NEW_SEASON and RECOMMENDATION are not wired yet; quiet hours and reminder planning in domain/notification code |
| 10 | Confirmed problems / risks | **Recent alerts show raw `dedupeKey` as subtitle** (`NotificationSettingsScreen.kt:362`), which is opaque technical text; non-lazy watching-title pill list; no save/load error feedback; 38dp painted controls (hit target 48dp via `AniIconButton`); legacy glass/settings cards; mixed use of `ThinDivider` instead of shared `AniDivider`; no screen tests |
| 11 | Classification & test gap | **Full Gilded Night redesign** (shares Settings extraction). Domain tests exist (`Phase3LogicTest`, `WatchlistReminderCopyTest`) but no UI/presentation tests for log formatting, selected-title counts or permission copy |

### 5.7 ProfileCustomize (`profile/edit`)

| # | Dimension | Findings |
|---|---|---|
| 1 | Route & entry points | `profile/edit`; entered from Profile; `onBack` popBackStack; dock hidden |
| 2 | Files & ViewModel | `ProfileCustomizeScreen.kt` (550), `ProfileCustomizeViewModel.kt` (178) |
| 3 | Layout, shell & insets | `AniScreenScaffold` + `LazyColumn` top 4dp / bottom `contentBottom`; `AniScreenHeader`; local preview `AniCard`; settings primitives from `SettingsScreen.kt` |
| 4 | Gilded Night alignment / legacy components | Legacy `SectionLabel`, `SettingsCard` (`AniCard` glass), `ToggleRow`, `AniPill` pickers, preview `AniCard`, `AccentColorPicker`, `ProfileSkeleton`, `Phase3NoticeCard` |
| 5 | Content & hierarchy | Live preview + real stats; identity fields (name/username/bio/avatar/banner/short fields), favourite anime (max 24 candidates / max 6 chosen), favourite genres (max 12 / max 5 chosen), favourite character and studio, accent/theme preference, stats visibility and display toggles, public/visibility toggles, save action |
| 6 | States | `ProfileSkeleton` loading; populated editor; validation/limit messages via `Phase3NoticeCard`; save result messages; no separate load error surface |
| 7 | Overlays | None; accent/theme pickers inline |
| 8 | Interaction & accessibility | Local draft saved through `Phase3Repository.getProfile`/`saveProfile`; validation for https URLs and limits (6 anime, 5 genres, 40 name, 200 bio, 60 short); theme/accent preference honestly labelled as not applied app-wide yet; public flag local-only; `AniPill` for selections (Tab role) |
| 9 | Functionality & data dependencies | `ProfileCustomizeViewModel` + `Phase3Repository` + `ProfileStatsCalculator`; live preview and stats derive from stored data; must preserve every field, limit and validation message |
| 10 | Confirmed problems / risks | Legacy glass/surfaces and pills; duplicated accent dot/swatch logic vs Settings and Appearance; settings primitives coupled to `SettingsScreen.kt`; no unsaved-change handling verified; no UI tests for this screen (`ProfilePresentationTest` covers the Phase 3E Profile screen, not customize) |
| 11 | Classification & test gap | **Full Gilded Night redesign** (moderate) after settings primitives are extracted; add presentation/validation helper tests |

### 5.8 Settings (`settings`)

| # | Dimension | Findings |
|---|---|---|
| 1 | Route & entry points | `settings`; entered from Profile; `onBack`, `onOpenAppearance`; dock hidden |
| 2 | Files & ViewModel | `SettingsScreen.kt` (1040; includes shared primitives + auth dialogs), `SettingsViewModel.kt` (318) |
| 3 | Layout, shell & insets | `AniScreenScaffold` + `LazyColumn` with `navigationBarsPadding()` and hard-coded `contentPadding(top = 4dp, bottom = 44dp)` (not `LocalAniInsets.current.contentBottom`); `AniScreenHeader`; custom `SectionLabel`/`SettingsCard`/`SettingLinkRow`/`ToggleRow` |
| 4 | Gilded Night alignment / legacy components | Legacy `AniCard` notice card; `SettingsCard` wraps `AniCard` (glass); `AniPill` for theme/accent/title/account/catalog/conflict/data actions; custom `AccentSwatch` (38dp circles); custom `SectionLabel` (18sp bold); dialogs on `surfaceContainerHigh`; alert dialogs, WebView dialog and full-screen `Surface(background)` |
| 5 | Content & hierarchy | Status message card; Appearance shortcut + inline Theme/Accent/Preferred title; Accounts (AniList/MyAnimeList/Kitsu connect/disconnect); Catalog & sync (default catalog, auto-sync, high-quality artwork, trailers); conflict policy radio rows; clear search history; version footer; Kitsu/AniList sign-in dialogs |
| 6 | States | Initial/default state; accounts connected/not connected; status message card for auth/connection/clear feedback; no loading skeleton; dialog error/loading panels in `AniListSignInDialog`; no inline loading indicator on Connect/Disconnect actions |
| 7 | Overlays | Kitsu credential `AlertDialog`; AniList manual callback `AlertDialog`; `AniListSignInDialog` full-screen `Dialog` with WebView (JS/DOM storage enabled, callback interception, loading overlay, error panel with Try again, Paste link instead), `DisposableEffect` cleanup |
| 8 | Interaction & accessibility | `AccentSwatch` has RadioButton role/selected + content description; `SettingLinkRow` has Button role + press-scale; `ChoiceRow` combines RadioButton + clickable row (possible double semantics/click targets), `ToggleRow` uses Material `Switch`; **`AniPill` actions (Connect/Disconnect/Clear/Try again) expose Role.Tab** instead of Button; destructive "Clear" search history and "Disconnect" run immediately with no confirmation |
| 9 | Functionality & data dependencies | `SettingsViewModel` + `PreferencesRepositoryImpl` + `AuthRepository` + `SyncProviderUseCase`; real account observation/auth flows (AniList in-app WebView/OAuth redirect + manual paste; MyAnimeList Custom Tabs; Kitsu credential exchange); appearance/title/catalog/sync/conflict/history persistence; auto-sync on connect; version footer from BuildConfig |
| 10 | Confirmed problems / risks | **Two appearance editors with different models**: Settings edits `ExtendedThemeMode` + `AccentPreset` (mapped to `AccentPalette`; e.g. RED/CRIMSON/ROSE all display as RED), while Appearance edits full `AccentPalette` + custom shades; "Disconnect"/"Clear" lack confirmation; `AniPill` action role mismatch; hard-coded insets; legacy glass; 1040-line file mixes screen, shared primitives and dialogs; credential dialog reads/stores password only for the request and clears fields (verified) but no password-manager integration; pre-existing lint warning `SetJavaScriptEnabled` at `SettingsScreen.kt:605`; no Settings/ViewModel tests |
| 11 | Classification & test gap | **Full Gilded Night redesign + extraction** of `SettingsComponents.kt` and auth dialogs; keep ViewModel API and preference keys unchanged. Recommend pure helper tests for display labels/account copy and (if feasible without changing behavior) dialog validation/format logic |

### 5.9 Appearance (`appearance`)

| # | Dimension | Findings |
|---|---|---|
| 1 | Route & entry points | `appearance`; entered from Profile and Settings ("Look, layout & typography"); `onBack` popBackStack; dock hidden |
| 2 | Files & ViewModel | `AppearanceScreen.kt` (855), `AppearanceViewModel.kt` (148) |
| 3 | Layout, shell & insets | `AniScreenScaffold` + `LazyColumn` with `navigationBarsPadding()` and hard-coded `contentPadding(top = 4dp, bottom = 44dp)` (not `contentBottom`); `AniScreenHeader` with a long explanatory subtitle; one long scroll with no section jump controller |
| 4 | Gilded Night alignment / legacy components | Legacy `SectionLabel`, `SettingsCard` (`AniCard` glass), `ToggleRow`, `AniPill` (`PillGroup`), `AniTonalButton`, `AniIconButton` 34dp painted size (48dp clickable wrapper), `AlertDialog` on `surfaceContainerHigh`; `StyleCard` applies `aniSurface(floating = selected, elevated = selected)` to a content card; `StylePreview` is a hand-drawn miniature using `Brush.linearGradient` |
| 5 | Content & hierarchy | Theme & colour (mode, all `AccentPalette` entries incl. CUSTOM + 8 custom shades, reset theme & colours); Surface style (3 `AppearanceStyle` style cards, background, detail atmosphere toggle, tint strength slider, glass intensity/opacity/edge/depth, corner radius, reset surface style); Motion; Layout & typography (density, poster size/shape/display, grid columns, font weight, text size, reset); Navigation bar; Discover sections reorder/toggle; Reset & restore (restore previous, reset everything dialog) |
| 6 | States | No loading skeleton (initial `AppearanceUiState()` defaults from `stateIn`; brief default-value flash possible before DataStore emits, not runtime-verified); `canRestorePrevious` gates Restore previous; reset dialog; live updates on every change |
| 7 | Overlays | "Reset appearance?" `AlertDialog` on `surfaceContainerHigh` |
| 8 | Interaction & accessibility | `PillGroup` uses `AniPill` (Role.Tab) for radio-like single choice; `AccentDot` has RadioButton role/selected; `StyleCard` has RadioButton role/selected + press-scale; sliders show label + current value; **first Discover section's Move up control is still clickable/focusable and announced as "Move ... up", only its tint is dimmed; `HomeSectionRow` ignores the click in the lambda** (`AppearanceScreen.kt:786–799` region); switches are enabled/disabled correctly for first item |
| 9 | Functionality & data dependencies | `AppearanceViewModel` + `PreferencesRepositoryImpl.observeAppearance()`/`observePreviousAppearance()`/`updateAppearance()`/`restorePreviousAppearance()`/`resetAppearanceToDefaults()`; every control writes real persisted `AppearanceSettings`; reset scopes must be preserved exactly |
| 10 | Confirmed problems / risks | Selected `StyleCard` is a legacy glass content card; duplicated accent swatch implementation vs Settings; duplicate theme/accent editors (see Settings); three per-section reset buttons have no confirmation while "Reset everything" does; first section Move-up no-op semantics; hard-coded insets; `AppearanceScreen.kt` is 855 lines with no presentation helpers; no UI/ViewModel tests |
| 11 | Classification & test gap | **Full Gilded Night redesign** + extract shared controls; rationalize reset confirmations and disabled semantics; keep all setters/persistence untouched. `AppearanceSettingsTest` (3 tests) covers serialization, spacing/typography scale and style presets — not screen behavior |

### 5.10 TrailerPlayer (`trailer/{videoId}`)

| # | Dimension | Findings |
|---|---|---|
| 1 | Route & entry points | `trailer/{videoId}` (String); entered from Anime Details trailer card; `onBack` popBackStack; dock hidden |
| 2 | Files & ViewModel | `TrailerPlayerScreen.kt` (357); no ViewModel. Pure URL helpers `isSafeYoutubeVideoId`, `youtubeEmbedUrl`, `youtubeExternalWatchUrl` |
| 3 | Layout, shell & insets | `AniScreenScaffold` + column applying manual `statusBarsPadding()` and `navigationBarsPadding()`; full-size AndroidView WebView between top bar and footer |
| 4 | Gilded Night alignment / legacy components | Uses legacy `GlassIconButton` for back and close (`TrailerPlayerScreen.kt:200,224`), `AniTonalButton`, `AniPrimaryButton` Retry, circular loading indicator, error panel on `surfaceContainerHigh`; deprecated `Icons.Rounded.ArrowBack`/`OpenInNew` compile warnings at lines 201 and 297 |
| 5 | Content & hierarchy | Top chrome (title/back/close), embedded YouTube player, loading overlay, error panel with Retry, external-watch fallback action |
| 6 | States | Valid id → WebView embed; loading indicator; main-frame error → error panel with retry; unsafe/missing id → invalid handling and external fallback via pure allow-list helpers; no autoplay; runtime playback/embed behavior not verified |
| 7 | Overlays | None |
| 8 | Interaction & accessibility | Back and close `GlassIconButton`s; retry; external watch button opens browser via intent; strict YouTube host allow-list; WebView cleanup in `DisposableEffect`; existing lint: `UseKtx` warning at `:101`, `AutoboxingStateCreation` hint at `:95` |
| 9 | Functionality & data dependencies | No ViewModel; WebView loads embed URL built from video id; security validation helpers and URL construction must stay unchanged; `TrailerUrlTest` covers URL building/unsafe ids |
| 10 | Confirmed problems / risks | Legacy `GlassIconButton` and `surfaceContainerHigh` error panel; manual/duplicated insets vs shared header pattern; deprecated icon compile warnings; existing lint warnings; no runtime verification of YouTube embed or back behavior inside WebView |
| 11 | Classification & test gap | **Selective refinement** (not a full redesign): align top chrome/back+close controls, loading/error states and insets with Gilded Night, fix deprecated icons/state field and the two lint findings; keep URL/allow-list logic and existing `TrailerUrlTest` (2 tests) untouched |

### 5.11 CreditInfoSheet (shared modal; not a route)

| # | Dimension | Findings |
|---|---|---|
| 1 | Route & entry points | No route; `ModalBottomSheet` opened from Anime Details (`AnimeDetailsScreen.kt:642`) and Staff & Credits (`CreditsScreen.kt:171`) |
| 2 | Files & ViewModel | `CreditInfoSheet.kt` (473); driven by `CreditInfo`/`CreditProfileUiState` from existing details/credits ViewModels; last changed in `83ed8c3` (not part of Phase 3G) |
| 3 | Layout, shell & insets | `ModalBottomSheet` with `AniShapes.sheet`, solid `surfaceContainerHigh`, drag handle, vertical scroll column (horizontal 22dp / bottom 30dp), nested `LazyRow`s for top works and voiced characters |
| 4 | Gilded Night alignment / legacy components | Partially aligned: solid sheet, `AniMetaChip`, `AniTonalButton`, `RemoteArtwork`, `RatingBadge`, `SkeletonShimmer`/`SkeletonBone`; still legacy `aniSurface(floating = true)` on avatar circle and character chips; local `CreditSectionLabel`; deprecated `Icons.Rounded.OpenInNew` compile warning at line 283 |
| 5 | Content & hierarchy | Identity (avatar/emblem, name, role); occupation chips; provider description or local summary; provider profile loading/error block with Retry; "Top works · Most popular on AniList" `LazyRow`; "Characters voiced · AniList favourites order" `LazyRow`; "Also credited on this title"; public provider link + honest caption |
| 6 | States | Loading → layout-matching `CreditProfileSkeleton`; error → message + Retry; profile absent → local summary stays; empty sections hidden; no error when local summary exists |
| 7 | Overlays | The sheet itself (dismiss via drag/back/outside per Material default) |
| 8 | Interaction & accessibility | Work cards and character chips are Role.Button with press-scale, enabled only when openable and callback present; keys use `remoteId` (works) and `remoteId ?: name` (characters); heading semantics on section labels; artwork has content descriptions (character avatars `contentDescription = null`, decorative because name follows); 104dp work cards |
| 9 | Functionality & data dependencies | Real provider data only: name/role, local other credits, provider profile (description, occupations, top works in provider popularity order, voiced characters in AniList favourites order); callbacks `onDismiss`, `onOpenUrl`, `onRetryProfile`, `onOpenWork`, `onOpenCharacter`; no data invention |
| 10 | Confirmed problems / risks | Legacy floating-glass avatar/chip surfaces; duplicated local section label (CreditsScreen also defines a private `SectionLabel`); deprecated OpenInNew icon; no direct sheet UI test (credits presentation tests cover target models) |
| 11 | Classification & test gap | **Selective refinement** as part of the Credits/Details follow-through: swap floating chips/avatar to Gilded content/indicator surfaces, reuse shared section label/tokens, fix deprecated icon; keep every state and callback identical |

---

## 6. Functionality and state dependencies (must be preserved)

| Screen | State source / ViewModel | Key state and actions | Critical invariants |
|---|---|---|---|
| Activity | `ActivityViewModel` → `LibraryRepository.observeRecentActivity(limit = 400)`, `observeLibrary` | Stats, status mix, genres, monthly chart, day-grouped timeline, empty state | 24-min episode heuristic, 400-item limit, 16-day grouping, `onOpenAnime`/`onOpenLibrary` |
| Browse | `BrowseViewModel` → catalog providers | Category/provider/genre/sort, pages, loading/error/empty, load-more/end | `initialCategory` arg, provider switching, pagination triggers, error mapping, retry |
| Collections | `CollectionsViewModel` → `Phase3Repository` | Collections list, create/edit/delete, accent, cover URL, public flag, messages | https-only cover validation, local-only public flag copy, delete confirmation, dialog lifecycle |
| CollectionDetail | `CollectionDetailViewModel` → `Phase3Repository`, library candidates | Collection hero, ordered items, add/remove/move, edit/delete, picker | Ordering persistence, delete → `onBack()`, add/remove semantics, validation copy |
| Recommendations | `RecommendationsViewModel` → `RecommendationEngine`, `Phase3Repository`, repositories + `AddToLibraryUseCase` | Sections, feedback like/dislike/hide, add to Planned, add to collection, refresh, cached/partial notes | On-device recommendation computation, cache re-filtering against current library/feedback, feedback persistence, dedupe keys |
| NotificationSettings | `NotificationSettingsViewModel` → `Phase3Repository`, `NotificationScheduler` | Permission flow, master/category/timing/quiet hours/title filter, recent log | Runtime permission + system-settings resume flow, persisted settings, honest "not wired yet" copy, quiet-hours logic |
| ProfileCustomize | `ProfileCustomizeViewModel` → `Phase3Repository`, `ProfileStatsCalculator` | Draft profile fields, favourite anime/genres/character/studio, accent/theme preference, visibility/stats, save | Validation and limits (6 anime, 5 genres, 40/200/60 chars, https URLs), live preview, local-only public flag |
| Settings | `SettingsViewModel` → `PreferencesRepositoryImpl`, `AuthRepository`, `SyncProviderUseCase` | Theme/accent/title, accounts connect/disconnect, catalog/sync toggles, conflict policy, clear history, auth dialogs | Auth flows (AniList WebView + manual paste, MyAnimeList Custom Tab, Kitsu credential exchange), auto-sync on connect, success/error messages, clearing credentials from fields |
| Appearance | `AppearanceViewModel` → `PreferencesRepositoryImpl` | All appearance settings, style presets, Discover sections, reset scopes, restore previous | Each setter writes the exact same `AppearanceSettings` fields; reset scopes unchanged; `canRestorePrevious` gating |
| TrailerPlayer | none (Compose state + WebView) | Video id validation, embed/external URLs, loading/error/retry | Strict YouTube host allow-list, no autoplay, WebView disposal, external fallback |
| CreditInfoSheet | `CreditInfo`/`CreditProfileUiState` from Details/Credits ViewModels | Identity, provider profile, top works, characters, local other credits, provider link | Real-data-only copy, enabled-state gating on callbacks, retry, open-work/open-character/open-url targets |

Cross-cutting dependencies:

- **Navigation:** route names, optional/default arguments and callbacks in §4 must stay identical. No new destinations are proposed for Phase 3H/3I–3O.
- **Persistence:** preference keys/models (`AppearanceSettings`, `UserPreferences`, notification settings, profile/collection records) are unchanged; only composables/presentation helpers change.
- **Local-only data:** collection/profile "public" flags, local watch stats, local-first activity and cache fallback must keep their honest copy; no cloud/upload behavior exists.
- **Shared extraction risk:** `SectionLabel`, `SettingsCard`, `ToggleRow` are imported from the settings package by ProfileCustomize and NotificationSettings; `ToggleRow` also by Collections; Appearance uses them in-package. `CollectionEditorDialog` is shared across two screens. `Phase3NoticeCard` wraps legacy `AniCard`, so changing it affects all its callers.

---

## 7. Design inconsistencies and confirmed problems

### 7.1 Confirmed, user-visible problems (code-verified; not runtime-verified)

| ID | Severity | Screen(s) | Finding | Evidence |
|---|---|---|---|---|
| H-01 | High | Collections, CollectionDetail, Recommendations | Errors from save/create/edit/add/picker go to `state.message`, but the notice card renders behind the still-open dialog, so the user cannot see the failure reason | CollectionsScreen save/editor flow, CollectionDetail picker/editor flow, Recommendations picker flow; notice cards render before dialogs in the screen column |
| H-02 | High | CollectionDetail | Empty-state copy tells the user to "drag them into the order you want" while only Move up/down arrows exist | CollectionDetailScreen.kt empty copy vs `CollectionItemRow` |
| H-03 | High | NotificationSettings | Recent alerts display the raw `dedupeKey` as the secondary line | `NotificationSettingsScreen.kt:362` |
| M-01 | Medium | Recommendations | Refresh has no visible busy/progress state while running; button stays interactive | `RecommendationsScreen.kt:81–92`, ViewModel guards active job |
| M-02 | Medium | Recommendations | Two `Row`s of pills do not wrap; large font/narrow width can clip actions | `RecommendationsScreen.kt:353–384` |
| M-03 | Medium | Cross-cutting (Settings, Browse, NotificationSettings, ProfileCustomize, Recommendations, Credits/Details) | `AniPill` always exposes `Role.Tab`, even when used as an action button (Connect, Disconnect, Clear, Try again, Like/Dislike/Hide, Add to Planned, Add to collection, rating filter chips) | `AniComponents.kt:605–643`; call sites listed in §5 |
| M-04 | Medium | Settings, Appearance | Two different appearance editors for the same preference: Settings edits `ExtendedThemeMode` + `AccentPreset` (mapped to `AccentPalette`; several palettes collapse to RED/SILVER), Appearance edits all `AccentPalette` values + custom colours | `SettingsScreen.kt:157–230`, `SettingsViewModel.kt:97–110`, `AppearanceScreen.kt:124–197` |
| M-05 | Medium | Settings, Appearance | Destructive actions run immediately without confirmation: Disconnect provider, Clear search history, Reset theme & colours, Reset surface style, Reset layout & type | `SettingsScreen.kt:269–277, 390–394`; `AppearanceScreen.kt:182–191, 276–281, 388–393` |
| M-06 | Medium | Activity, NotificationSettings, CollectionDetail, Recommendations | Large lists are built non-lazily: episodes inside each Activity day card; watching-title pill list; picker candidates; collection picker collections | `ActivityScreen.kt` day item; `NotificationSettingsScreen.kt:313–325`; `CollectionDetailScreen.kt:205–243`; `RecommendationsScreen.kt:191–225` |
| M-07 | Medium | Browse | Grid item keys include the index, so keys change when sort/filter changes the same item's position | `BrowseScreen.kt:257` |
| M-08 | Medium | Appearance | First Discover section's Move up control is a focusable, clickable no-op announced as "Move ... up"; disabled state is visual only | `AppearanceScreen.kt:780–799` (`HomeSectionRow`), `onClick = { if (!isFirst) onMoveUp() }` not `enabled = false` |
| M-09 | Medium | Cross-cutting | Inconsistent bottom insets/spacing: several screens use `LocalAniInsets.current.contentBottom`, Browse uses hard-coded 44dp bottom, Settings/Appearance use `navigationBarsPadding()` + 44dp, and horizontal padding is frequently hard-coded 20dp instead of the spacing token | §5 rows 3; grep results |
| M-10 | Medium | Cross-cutting | Legacy glass/floating surfaces remain on content and settings cards (`AniCard`, `SettingsCard`, `EmptyStateView`, `ErrorStateView`, selected `StyleCard`, Browse sort trigger, `AniPoster`, avatar/chips in `CreditInfoSheet`) | §5 rows 4; `AniComponents.kt:1066`, `SettingsScreen.kt:838` |
| L-01 | Low | CollectionDetail, Recommendations | Rating is shown twice for an item (badge and metadata text) | `CollectionDetailScreen.kt` meta list; `RecommendationsScreen.kt` meta line |
| L-02 | Low | Settings, NotificationSettings, ProfileCustomize, Appearance | `SectionLabel` hard-codes 18sp bold rather than an `AniType` role; `ThinDivider` duplicates `AniDivider`; accent swatches are implemented three ways (`AccentSwatch`, `AccentDot`, shared `AccentColorPicker`) | `SettingsScreen.kt:823`, `AppearanceScreen.kt:558`, `NotificationSettingsScreen.kt:453`, `Phase3Common.kt:99` |
| L-03 | Low | NotificationSettings | No error feedback if loading or saving notification settings fails; `Phase3NoticeCard` is not used here | `NotificationSettingsViewModel.kt` state has no error surface; screen has no notice card |
| L-04 | Low | Settings | `ChoiceRow` makes the whole row clickable and also gives the `RadioButton` its own `onClick`, creating overlapping click semantics | `SettingsScreen.kt:1006–1030` |
| L-05 | Low | TrailerPlayer, CreditInfoSheet | Deprecated icons (`Icons.Rounded.ArrowBack`/`OpenInNew`) generate compile warnings; TrailerPlayer also has pre-existing lint findings `UseKtx` (`:101`) and `AutoboxingStateCreation` (`:95`); Settings has pre-existing `SetJavaScriptEnabled` (`:605`) | Fresh compile/lint output §16 |

### 7.2 Design-system inconsistencies across remaining screens

1. **Content vs glass:** Gilded Night reserves glass for floating chrome/sheets; remaining content still uses `aniSurface` via legacy components and direct modifiers. Every content card should use `aniContentSurface`/solid raised surface; keep glass only for dock (already), floating controls, sort/popover, sheets.
2. **Pills do too much:** `AniPill` is used simultaneously as selected filter tab, single-choice radio, and imperative action button; its API has no role variant. Split into selection chip vs action button usage (without breaking migrated screens that depend on Tab semantics for actual tabs/filters).
3. **Two appearance entry points:** Settings embeds inline theme/accent controls and also links to Appearance. Decide one owner for theme/accent editing (recommended: Settings keeps the shortcut row + single preview summary; Appearance owns all pickers), or make Settings and Appearance use the same palette/custom model. This is a product/UX decision to confirm with the owner; storage keys stay untouched either way.
4. **Dialog surfaces and error placement:** Alert dialogs consistently use `surfaceContainerHigh` and place validation errors outside the dialog. Move error/notice content inside dialogs (or dismiss on failure with visible screen-level error) and align dialog container/typography with the Gilded sheet/dialog style.
5. **Header/inset pattern:** Reference screens (Calendar/Profile) apply `statusBarsPadding()` once at the root list and set the header's `statusBarsPadding = false`, while remaining screens rely on the header default inside a lazy item; pick one documented pattern for consistency and pair it with `contentBottom` everywhere.
6. **Empty/error states:** Legacy `EmptyStateView`/`ErrorStateView` use glass and large emblems; Gilded screens use compact solid cards with a single primary action.
7. **Skeleton fidelity:** Existing skeletons (`ActivitySkeleton`, `GridSkeleton`, `ListRowsSkeleton`) are reused by remaining screens; each must be checked against the rebuilt hierarchy/surfaces (as done for Discover/Library/Credits in earlier phases).
8. **Raw technical copy:** `dedupeKey` in Notification recent alerts (H-03) and provider/internal error strings should be humanized at presentation layer, not by changing stored data.

---

## 8. Shared-component reuse opportunities

| Opportunity | Current state | Proposed reuse / action | Screens affected |
|---|---|---|---|
| Extract settings primitives | `internal` `SectionLabel`, `SettingsCard`, `ToggleRow`, `SettingLinkRow` in `SettingsScreen.kt:823–1040` | Move to `ui/components/SettingsComponents.kt` (e.g. `AniSettingsSectionLabel`, `AniSettingsCard`, `AniSettingsToggleRow`, `AniSettingsLinkRow`) using `aniContentSurface`, `AniType`, spacing tokens; keep old names as thin aliases temporarily to limit churn | Settings, Appearance, NotificationSettings, ProfileCustomize, Collections (`ToggleRow`) |
| Solid content card | `AniCard` = legacy glass; `SettingsCard` and `Phase3NoticeCard` wrap it | Add/standardise a solid `AniContentCard` using `aniContentSurface`; migrate remaining cards/notices/rows; keep legacy `AniCard` until no callers | Activity, Browse, Collections, CollectionDetail, Recommendations, ProfileCustomize, Settings, Appearance, NotificationSettings, `CreditInfoSheet` |
| Empty/error states | `EmptyStateView`/`ErrorStateView` are floating glass | Build compact solid states (gold icon medallion + title/message + single action), following Discover/Library patterns; migrate legacy callers | Activity, Browse, Collections, CollectionDetail, Recommendations |
| Pill semantics split | `AniPill` hard-codes `Role.Tab` | Add explicit action/filter variants or change `AniPill` to accept semantics role/use `Role.Button` for actions; migrate action uses; audit migrated screens that rely on Tab role (Search/Credits/Library/Calendar/Profile/Discover) before changing default | Browse, Settings, Appearance, NotificationSettings, ProfileCustomize, Recommendations; plus migrated screens audit |
| Shared accent swatch/picker | `AccentSwatch` (Settings, 38dp), `AccentDot` (Appearance, 38dp), `AccentColorPicker` (Phase3Common, 34dp) | One reusable accent swatch component parameterised by colour list/labels; Settings/Appearance consume their own option models; `AccentColorPicker` updated to match tokens | Settings, Appearance, Collections, ProfileCustomize |
| Collection dialogs | `CollectionEditorDialog` internal in `CollectionsScreen.kt`; delete dialogs duplicated | Extract to `ui/screens/collections/CollectionDialogs.kt`: editor (with inline error slot), delete confirm, lazy anime picker (error inside dialog) | Collections, CollectionDetail |
| Notice/error card | `Phase3NoticeCard` exists but wraps `AniCard`; Settings and NotificationSettings do not use it | Restyle `Phase3NoticeCard` on solid surface and reuse in Settings/NotificationSettings so all result/error messages share one pattern; verify all existing callers after restyle | Collections, CollectionDetail, Recommendations, ProfileCustomize, Settings, NotificationSettings (and other existing callers) |
| Poster component | Browse uses `AniPoster`; Search/Library use `AniListPosterImage`/`RemoteArtwork`-based solid cards | Replace `AniPoster` usage in Browse with the Search/Library poster card pattern | Browse |
| Section labels | `SectionLabel` (settings), private `SectionLabel` in `CreditsScreen`, private `FilterSectionLabel` in Search, `CreditSectionLabel` in `CreditInfoSheet` | Use the extracted shared section label (or `AniType` role) in remaining screens; optionally align Credits/CreditInfoSheet later | Settings family, `CreditInfoSheet`, optionally Credits/Search |
| Dialog/WebView chrome | Auth dialogs in SettingsScreen; `AniListSignInDialog` reuses `AniDivider`, `AniPill` (as Try again) | Extract `SettingsDialogs.kt` / `AniListSignInDialog.kt`; keep WebView security config unchanged; replace action `AniPill` with button components | Settings |
| Skeletons | `ActivitySkeleton`, `GridSkeleton`, `ListRowsSkeleton` | Update sketches to mirror new solid layouts (no glass) after each screen redesign; keep shared shimmer | Activity, Browse, Collections, CollectionDetail, Recommendations, NotificationSettings, ProfileCustomize |
| Divider/typography | `ThinDivider` local, custom 18sp label, hard-coded paddings | Use `AniDivider`/`AniType`/spacing tokens/insets consistently | All remaining screens |

---

## 9. File-level implementation plan (proposed; not started)

No ViewModel, repository, navigation, database, provider, grading/dependency or release changes are planned. If a specific screen needs a ViewModel tweak (e.g. notification save-error surface), it will be raised separately for approval before editing.

| Phase | Scope | Files (new in **bold**) | Key changes | Tests |
|---|---|---|---|---|
| **3I** | Shared settings/content primitives + a11y role split | `ui/components/AniComponents.kt`; **`ui/components/SettingsComponents.kt`** (or `ui/screens/settings/SettingsComponents.kt`); `ui/components/Phase3Common.kt`; `ui/components/Skeletons.kt`; imports in `SettingsScreen.kt`, `AppearanceScreen.kt`, `NotificationSettingsScreen.kt`, `ProfileCustomizeScreen.kt`, `CollectionsScreen.kt`; **`ui/components/SettingsComponentsTest.kt`** if pure helpers added | Extract settings primitives onto `aniContentSurface` + `AniType`; add action-button vs selection-chip semantics without breaking migrated screens; unify accent swatch/notice card; keep legacy components compiling | New pure helper tests if any; existing suite green; audit migrated screens via grep for changed component defaults |
| **3J** | Collections + CollectionDetail | `ui/screens/collections/CollectionsScreen.kt`; `CollectionDetailScreen.kt`; **`ui/screens/collections/CollectionDialogs.kt`**; **`CollectionPresentation.kt`**; **`CollectionsPresentationTest.kt`** | Gilded solid list/hero/item rows; extract editor/delete/picker; lazy picker; show errors inside open dialogs; fix "drag" copy; remove redundant rating; 48dp action targets; preserve all actions/messages | `CollectionsPresentationTest` (copy, limits/validation labels, ordering help, keys, error placement rules); existing `Phase3LogicTest` unaffected |
| **3K** | NotificationSettings + ProfileCustomize | `NotificationSettingsScreen.kt`; `ProfileCustomizeScreen.kt`; **`NotificationPresentation.kt`**; **`ProfileCustomizePresentation.kt`**; **`NotificationPresentationTest.kt`**; **`ProfileCustomizePresentationTest.kt`** | Gilded settings sections using extracted primitives; humanize recent-alert subtitle (derive friendly title/type/time, never raw dedupeKey); lazy/sectioned title filter; ProfileCustomize solid preview/pickers/fields with shared validation display; preserve permission/persistence/save limits | Presentation tests for recent-alert formatting, selected-title count, category/labels, profile limits/validation messages |
| **3L** | Settings + Appearance | `SettingsScreen.kt`; **`SettingsDialogs.kt`** (or split `AniListSignInDialog.kt`); `AppearanceScreen.kt`; **`SettingsPresentation.kt`**; **`AppearancePresentation.kt`**; **`SettingsPresentationTest.kt`**; **`AppearancePresentationTest.kt`** | Split 1040-line Settings; Gilded settings cards/rows; confirm before Disconnect/Clear/per-section resets (or align with owner decision); resolve duplicate appearance editor (owner confirmation); fix Appearance first-row disabled semantics; use `contentBottom`; fix `ChoiceRow` semantics; keep all auth flows and preference setters unchanged; fix `SetJavaScriptEnabled` lint only if safe (security‑relevant; decide separately) | Presentation tests for account status lines, title labels, appearance summary/reset copy; preserve `AppearanceSettingsTest` |
| **3M** | Recommendations | `RecommendationsScreen.kt`; **`RecommendationsPresentation.kt`**; **`RecommendationsPresentationTest.kt`** | Solid Gilded section cards; wrapped action layouts (`FlowRow`); refresh busy/disabled state derived from existing UI state; lazy picker with inline error; remove duplicated rating; keep keys/sections/engine untouched | Presentation tests for sections/copy/keys/feedback labels; existing recommendation engine tests stay green |
| **3N** | Activity + Browse | `ActivityScreen.kt`; `BrowseScreen.kt`; **`ActivityPresentation.kt`**; **`BrowsePresentation.kt`**; **`ActivityPresentationTest.kt`**; **`BrowsePresentationTest.kt`** | Activity solid cards/stat tiles/timeline with lazy-friendly flattened items (or bounded day chunks); Browse solid filter rows, stable grid keys, `contentBottom`, scrolling/compact header, solid sort menu, poster cards; keep pagination/stats/grouping unchanged | Presentation tests for stable browse keys, labels/empty copy, activity status mix/month/day formatting |
| **3O** | TrailerPlayer + CreditInfoSheet + final legacy cleanup | `TrailerPlayerScreen.kt`; `CreditInfoSheet.kt`; `Skeletons.kt` as needed; legacy component callers | Replace `GlassIconButton` top chrome with Gilded controls, solid error/loading panels, fix deprecated icons and `AutoboxingStateCreation`/`UseKtx` lint; CreditInfoSheet solid avatar/chips/section label; update skeletons; remove legacy call sites only after grep shows no callers | Existing `TrailerUrlTest` stays; no behavior change |
| **3P** | QA, docs, release decision | `PHASE_3*_VALIDATION.md`, `PROGRESS.md`, `docs/GILDED_NIGHT_DESIGN_SYSTEM.md`; release/version only if owner approves | Run unit tests, lint, `assembleDebug -x exportVersionedDebugApk`; update docs; device QA checklist when available; no release overwrite/version bump without owner approval | Fresh test/lint/build evidence |

---

## 10. Priority and dependency matrix

| Work item | Priority | Depends on | Effort | User impact | Risk if skipped |
|---|---|---|---|---|---|
| 3I shared primitives (settings/content/notice/pill semantics) | **P0** | — | Medium | Consistent Gilded surfaces + correct action semantics | Every later phase re-implements or breaks consistency; a11y roles stay wrong |
| Hidden error messages in dialogs (H-01) | **P1** | 3I dialog primitives | Low–Medium | Users can see why save/add failed | Silent failures continue in Collections/CollectionDetail/Recommendations |
| Collections + CollectionDetail redesign (includes H-01, H-02) | **P1** | 3I | Medium–High | Most affected content-management flow; fixes misleading copy and dialog errors | Legacy glass covers/rows, hidden errors, non-lazy picker |
| Settings + Appearance redesign (includes M-04, M-05, M-08) | **P1** | 3I | High | Largest remaining screens; resolves dual appearance editors/reset semantics | 1850+ lines of legacy settings UI; duplicated controls persist |
| NotificationSettings redesign (includes H-03, M-06, L-03) | **P1** | 3I | Medium | Removes raw technical keys; Gilded settings consistency | Opaque alert log and non-lazy lists remain |
| Recommendations redesign (includes M-01, M-02, H-01 picker) | **P1** | 3I + shared dialog patterns | Medium | High-visibility Discover entry; fixes clipped actions/error visibility | Legacy rows and clipped controls remain |
| ProfileCustomize redesign | **P2** | 3I | Medium | Consistent profile editing; shared accent picker | Legacy surfaces remain in profile flow |
| Activity redesign | **P2** | 3I + 3J/3M patterns | Medium | Solid stats/timeline; lazy-friendly history | Legacy glass stats and long day lists remain |
| Browse redesign (includes M-07) | **P2** | 3I | Medium–High | Main catalog flow; stable keys/insets | Unstable keys, hard-coded padding, legacy pills/posters remain |
| TrailerPlayer polish + lint cleanup | **P3** | 3I (controls) | Low | Cleaner player chrome; zero app-code lint warnings | Deprecated icons/lint warnings remain |
| CreditInfoSheet polish | **P3** | 3I | Low | Consistent sheet with Credits/Details | Floating chips and deprecated icon remain |
| Final skeleton/legacy cleanup + docs/QA | **P3** | All above | Medium | Cohesive system; accurate docs | Dead legacy paths/visual drift |

---

## 11. Recommended next phases

1. **Phase 3I — Shared settings/content primitives and semantics (recommended first).** Extract `SettingsComponents`, add solid content/notice/empty-state primitives, split action vs selection pill semantics (auditing migrated callers first), unify accent swatches. Small, testable, unblocks everything else; no screen redesign yet.
2. **Phase 3J — Collections + CollectionDetail.** Extract collection dialogs, fix hidden errors and "drag" copy, lazy picker, solid cards/rows.
3. **Phase 3K — Settings + Appearance.** Split Settings dialogs, resolve dual appearance editor with owner, confirm destructive resets, fix disabled semantics, align settings surfaces.
4. **Phase 3L — NotificationSettings + ProfileCustomize.** Humanize recent-alert rows, lazy title filter, consistent profile editor with shared validation.
5. **Phase 3M — Recommendations.** Solid sections, wrapped actions, refresh loading state, lazy picker with inline error.
6. **Phase 3N — Activity + Browse.** Finalize content-heavy screens, stable keys, contentBottom, lazy-friendly timeline.
7. **Phase 3O — TrailerPlayer + CreditInfoSheet + final legacy/skeleton cleanup.** Low-risk polish and lint cleanup.
8. **Phase 3P — QA/documentation/release decision.** Full fresh validation, device QA when available, docs, optional version/release only on explicit owner instruction (AGENTS.md release rules).

Each phase should end with a checkpoint on `anibasic-gilded-night-ui` only after owner review; no push, no release export, no version bump unless approved.

---

## 12. Risks and guardrails

- **Do not touch behavior:** ViewModels, repositories, navigation, argument parsing, auth flows, persistence keys, validation limits, notification scheduling and recommendation engine stay unchanged. UI-only error visibility fixes should reuse existing state fields; any needed ViewModel change must be called out and approved.
- **Shared component blast radius:** `AniPill`, `AniCard`, `AniIconButton`, `EmptyStateView`, `ErrorStateView`, `Phase3NoticeCard` and `Skeletons` are used by migrated screens too. Changing their defaults without auditing all callers can regress completed phases. Prefer new named components or opt-in parameters, and grep every call site before changing legacy visuals.
- **Settings primitive extraction:** internal visibility currently makes them importable across packages; moving them changes imports in 4+ files. Keep temporary aliases if helpful and compile incrementally.
- **Settings/Appearance duplication decision (M-04):** removing inline Settings theme/accent controls changes UX; needs owner/product confirmation before implementation. Keep preference storage/back-compat intact either way.
- **WebView security:** `AniListSignInDialog` enables JavaScript and intercepts redirects; `TrailerPlayerScreen` enforces a YouTube host allow-list. Do not alter these semantics for styling; the `SetJavaScriptEnabled` lint warning should only be addressed with a security-reviewed approach.
- **Offline/local flows:** do not introduce network calls, mock data, or remote recommendation/login behavior; preserve cache fallback and honest "not wired yet" / local-only copy.
- **Insets/edge-to-edge:** changing status/navigation padding can cause double padding or content under the dock/system bars. Follow Phase 2/3 reference pattern (`AniAppScaffold`, `LocalAniInsets.contentBottom`, status padding once) and retest on device when possible.
- **Release/version integrity:** never overwrite `releases/v2.7.5/`; always exclude `exportVersionedDebugApk` until an approved version bump; no commit/push without owner instruction; preserve all pre-existing untracked files/artifacts.
- **Runtime QA gap:** no device/emulator available; all visual/a11y/performance conclusions are code-derived and need device verification before claiming UI completion.

---

## 13. Existing tests and coverage

**Baseline verified fresh:** 42 test suites, 380 tests, 0 failures, 0 errors, 0 skipped (unchanged from Phase 3G). Relevant existing suites:

| Suite | Coverage relevant to remaining screens | Gap |
|---|---|---|
| `domain/phase3/Phase3LogicTest.kt` (~24 tests) | Recommendation engine (exclusions/feedback/hidden gems/trending/empty), calendar events/filters/month/week/countdown, quiet hours/canDeliver/planForEpisode/watchlist reminder, profile stats/watch time, calendar hidden ids, notification category helper | Domain only — no screen presentation/layout/error-dialog behavior |
| `ui/screens/details/TrailerUrlTest.kt` (2 tests) | Official embed URL no-autoplay + unsafe/missing id handling | No player UI/WebView/error-state tests |
| `notifications/WatchlistReminderCopyTest.kt` | Reminder copy interpolation | No NotificationSettings screen tests |
| `ui/theme/AppearanceSettingsTest.kt` (3 tests) | `AppearanceSettings` JSON round-trip, spacing/typography scale, style presets | No Appearance screen/presentation tests |
| `ui/theme/GildedNightTokensTest.kt`, `AppShapesTest.kt` | Design tokens, insets, dock clearance/contrast, shapes | Not screen-specific |
| `ui/screens/profile/ProfilePresentationTest.kt` (26 tests) | Phase 3E Profile screen presentation | Not ProfileCustomize (`profile/edit`) |
| `DiscoverPresentationTest`, `SearchPresentationTest`, `SearchViewModelTest`, `LibraryPresentationTest`, `CalendarPresentationTest`, `CalendarHiddenTitleTest`, `DetailsPresentationTest`, `CreditsPresentationTest`, `CreditsGroupingTest` | Already-migrated screens (regression guard) | — |
| Repository/data tests (`LibraryRepositoryProgressTest`, `PreferencesRepositoryTest`, `PreferredTitlePersistenceTest`, `SyncRepositoryConcurrencyTest`, etc.) | Data/persistence behavior indirectly used by remaining screens | No UI tests |

**Screen-specific test status:** no Activity, Browse, Collections, CollectionDetail, Recommendations screen, NotificationSettings screen, ProfileCustomize screen, Settings screen, Appearance screen, TrailerPlayer UI or CreditInfoSheet tests exist. `app/src/androidTest` has no sources (no instrumented/UI tests). New pure presentation helpers + unit tests are recommended per redesign phase, following the Phase 3A–3G pattern.

---

## 14. Runtime QA limitations

- **`adb-unavailable`** — `adb` is not installed/on PATH; no device or emulator was available. No runtime, visual, interaction or performance verification was performed.
- Therefore none of the following were observed at runtime: screen rendering, dark/light/AMOLED/colour-world themes, glass fallback without effects, dynamic posters/artwork loading/failure, large-font wrapping (notably Recommendations pill rows, Browse chips, Settings/Appearance rows), landscape/tablet/foldable layouts, cutout/edge-to-edge insets, TalkBack/semantics announcements (especially `AniPill` roles and first-item Move up), keyboard/IME behavior, dialog overflow with many collections, Android 13 notification permission flow, notification delivery/quiet hours, auth flows (Kitsu/AniList WebView/OAuth redirect/Custom Tabs), trailer WebView playback/error/external fallback, reduced-motion behavior, frame times/jank or memory.
- All findings in §7 are derived from code inspection and fresh compile/lint/unit-test output; they are not claims about observed device behavior.
- No previews were rendered; `AniComponentShowcase` and Compose previews were only compiled as part of the build.

---

## 15. Explicit not-inspected / not-verified list

- **Not inspected in depth:** full contents of unrelated data/domain/remote files, Room schema/DAOs, provider API clients, sync engine internals, notification worker internals, test helper fixtures, and non-UI resource files (only referenced where needed to establish state dependencies).
- **Not modified/verified beyond hash:** release APKs under `releases/` (only `v2.7.5` hashes/size checked), `artifacts/`, `uploads/`, `.impeccable/`, `.opencode/`, and root prompt/audit documents.
- **Not verified:** live AniList/MyAnimeList/Kitsu API behavior, OAuth callback handling on device, Kitsu credential exchange, YouTube embed playback/availability, WorkManager/notification scheduling/delivery, actual DataStore persistence flows, cache fallback behavior under network failure.
- **Not run:** `:app:connectedDebugAndroidTest` (no device and no `androidTest` sources), release build/export/signing, version bump, formatting tools (none configured), performance profiling.
- **Not verified visually/accessibility:** screenshots, previews, TalkBack, accessibility scanner, contrast measurement on rendered pixels, large font/display size, RTL/localization, landscape/foldable.
- **Docs:** `docs/GILDED_NIGHT_DESIGN_SYSTEM.md` was read for reference only; its stale Phase 3G status line was not edited. `PROGRESS.md` receives only a new Phase 3H audit entry; prior history is untouched.

---

## 16. Validation results (this audit)

All commands were non-destructive and excluded versioned release export.

| Command | Result |
|---|---|
| `git status --short` / `git diff --stat` / `git diff --check` (baseline) | Only pre-existing untracked files; no tracked diff; `diff --check` exit 0 |
| `.gradlew.bat :app:testDebugUnitTest :app:lintDebug --rerun-tasks --console=plain` (JDK 17 + SDK temp paths, fresh execution) | **BUILD SUCCESSFUL in 2m 26s** (45 tasks executed); tests **42 suites / 380 tests / 0 failures / 0 errors / 0 skipped**; lint **38 issues = 37 warnings + 1 hint + 0 errors** |
| Lint non-dependency findings | `SetJavaScriptEnabled` warning — `SettingsScreen.kt:605`; `UseKtx` warning — `TrailerPlayerScreen.kt:101`; `AutoboxingStateCreation` hint — `TrailerPlayerScreen.kt:95` (all pre-existing; remaining warnings are dependency-version notices) |
| `.gradlew.bat :app:assembleDebug -x exportVersionedDebugApk --console=plain` | **BUILD SUCCESSFUL in 4s**; assemble tasks up-to-date from Phase 3G checkpoint; debug APK `app/build/outputs/apk/debug/app-debug.apk` 23,842,756 bytes, SHA-256 `49F188D32E3DC22E1B51992EC4F42C5D4F9B321B12AB4153E00DD552BCA951CE` (matches Phase 3G validation; no new APK exported) |
| Compile warnings (fresh compile) | Pre-existing Kotlin annotation-target warnings; deprecated icons: `CreditInfoSheet.kt:283` (`Icons.Rounded.OpenInNew`), `TrailerPlayerScreen.kt:201` (`Icons.Rounded.ArrowBack`), `TrailerPlayerScreen.kt:297` (`Icons.Rounded.OpenInNew`) |
| Release artifact integrity | `releases/v2.7.5/AniBasic-2.7.5-debug.apk` — 23,662,532 bytes, SHA-256 `1E4A82725C64E16C508962DAD5A6C97C3BCF4BC680F392EB49FC6D5B7795CEFA`, unchanged before/after |
| Device/emulator QA | Not run — `adb-unavailable` |
| Tracked source changes | None. Only `PHASE_3H_REMAINING_SCREENS_AUDIT.md` (new) and `PROGRESS.md` (Phase 3H audit entry) were changed by this phase; no commit/push |

*Prepared 2026-12-26 as the Phase 3H audit deliverable. Implementation awaits explicit owner approval.*



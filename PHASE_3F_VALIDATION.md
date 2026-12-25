# AniBasic Gilded Night — Phase 3F Validation

> Validation of Phase 3F (Anime Details screen redesign) on branch `anibasic-gilded-night-ui`, starting HEAD `a8e21e0477d7d5c7ac0ff83a3c5a68948784d242` (Phase 3E Profile checkpoint `feat(ui): redesign Profile screen with Gilded Night`), whose history includes Phase 3D Calendar `8a00ac523f033f852cb6a6ece7f3dae7c0e28bb2`, Phase 3C Library `d9b4117d66133be974767337e6d979d320638bfb`, Phase 3B Search `1b81324be9e8a2d5aa25d8df99f3622d595084f6` and Phase 3A Discover `a443d23775f1acfee2a43385b502be44b21669ce`.
> Date: 2026-12-25. Validated scope: `ui/screens/details/AnimeDetailsScreen.kt` (rewritten), `ui/screens/details/DetailsPresentation.kt` (new), `ui/components/Skeletons.kt` (`DetailsSkeleton` only), `ui/screens/details/DetailsPresentationTest.kt` (new), and documentation (`PHASE_3F_VALIDATION.md`, `PROGRESS.md`, `docs/GILDED_NIGHT_DESIGN_SYSTEM.md`). No commit, push, staging, reset, clean, stash, version bump or release APK export was performed. Version remains `2.7.5` (versionCode `24`); `releases/v2.7.5/AniBasic-2.7.5-debug.apk` is unchanged.

---

## 1. Baseline (branch, commit, protected state)

- **Branch:** `anibasic-gilded-night-ui`.
- **Starting HEAD:** `a8e21e0477d7d5c7ac0ff83a3c5a68948784d242` — `feat(ui): redesign Profile screen with Gilded Night`.
- **History included:** Phase 3D `8a00ac5`, Phase 3C `d9b4117`, Phase 3B `1b81324` and Phase 3A `a443d23` as ancestors; no branch switch, reset, rebase or remote change was performed.
- **Pre-existing untracked state preserved:** `.impeccable/`, `.opencode/`, root prompt/roadmap/PRODUCT/UI_AUDIT docs, `artifacts/`, `uploads/`, and `releases/v2.1.0` through `releases/v2.7.5`. None were edited, deleted or staged.
- **Protected artifacts:** `releases/v2.7.5/AniBasic-2.7.5-debug.apk` remained 23,662,532 bytes, SHA-256 `1E4A82725C64E16C508962DAD5A6C97C3BCF4BC680F392EB49FC6D5B7795CEFA`. `app/build.gradle.kts` remained `versionName "2.7.5"` / `versionCode = 24`.
- **Release-export guard:** the existing versioned APK blocks the plain `assembleDebug` finalizer under AGENTS.md, so debug build validation used `-x exportVersionedDebugApk`. No release APK was overwritten or exported.
- **Scope baseline:** only the Anime Details screen, Details presentation helpers/tests, `DetailsSkeleton`, and Phase 3F documentation were changed. No ViewModel, repository, domain, Room, API, navigation, theme token, Gradle/dependency, MainActivity, Staff & Credits screen or release file was edited.

---

## 2. Behavior audited before editing

Static audit before changes covered the previous `AnimeDetailsScreen.kt`, `AnimeDetailsViewModel.kt` and its `AnimeDetailsUiState`/`CreditProfileUiState`, `Anime`/`AnimeDetailsExtras`/`AnimeRanking`/`RelatedAnime`/`CharacterCredit`/`TrailerInfo`/`LibraryEntry`/`TrackingStatus`, navigation wiring, shared components/skeletons/tokens, the UI audit report, the roadmap §5 Anime Details acceptance criteria, Gilded Night design system and Phase 3A–3E presentation and validation patterns.

Audited behavior that had to be preserved:

- **State in:** `AnimeDetailsUiState` — `anime`, `libraryEntry`, `resolvedArtwork`, `atmosphere`, `isLoading`, `errorMessage`, `statusMessage`, `showTrailers`, `relatedLoading`, `relatedTargetId`; `CreditProfileUiState` — `targetId`, `loading`, `kind`, `remoteId`, `isLoading`, `profile`, `errorMessage`; local Compose state — status sheet, remove dialog, synopsis expansion, notes draft/dirty, credit sheet and overflow menu.
- **Actions out:** `retry()`, `addOrUpdateStatus(status)`, `removeFromLibrary()`, `incrementEpisode()`, `decrementEpisode()`, `setEpisode(n)`, `updateRating(rating)`, `toggleFavourite()`, `updateNotes(notes)`, `openRelated(related)`, `consumeRelatedTarget()`, `openCreditProfile(info)`, `closeCreditProfile()`, `retryCreditProfile()`.
- **Route callbacks:** `onBack`, `onOpenAnime(id)`, `onOpenCredits(id)`, `onOpenTrailer(youtubeId)` unchanged.
- **Title and gating:** `anime.preferredTitle` respects the user's title-display setting; the alternate title line skips duplicates, blanks and native Japanese script; score and global rank appear only from real provider fields (`averageRating`, all-time `RATED` rankings); ranking chips appear only when provider data exists; related rail shows only with real relations; credits appear only with real staff, characters or studios; trailer appears only when `showTrailers` and the real trailer is playable; notes appear only with a library entry.
- **Tracking semantics:** add-to-library opens the status sheet; preset Planning adds directly; status pills call `addOrUpdateStatus`; episode +/- and direct edit clamp/persist through the ViewModel; rating nudges use the preserved `nudgeRating` (±0.5, 0-10); favourite toggle, overflow favourite action, remove confirmation with dirty-provider queue note, and reminder snackbar keep their existing behavior.
- **Synopsis, trailer, related and credits:** `SynopsisParser` bold/italic annotations, visual-overflow expansion and saved-state behavior; safe YouTube id → `onOpenTrailer` else external URL; `openRelated` and `relatedTargetId` → `onOpenAnime` + `consumeRelatedTarget`; credit sheet only displays profile state matching the open credit's kind and remote id, with retry, external URL, work and character navigation.
- **Notes:** draft syncs from saved notes via `LaunchedEffect(entry?.animeId, entry?.notes)` only while clean; Save trims and calls `updateNotes`; unsaved edits are never overwritten by sync.

---

## 3. Original structure and UI problems

- **Hero cap (UI-05).** The previous hero used a fixed short height dimension, squeezing title/metadata and artwork instead of a responsive artwork-led hero.
- **Legacy glass and capsule-heavy metadata.** Content cards, controls and credits groups used legacy glass surfaces and pill styling (including shared `AniPill` for studio chips), and metadata could appear as large capsules rather than compact chips.
- **Unclear score/rank presentation.** The score card needed an explicit provider label and ranking chips had to be strictly gated to provider-supplied values without implying a universal score.
- **Structural gaps versus roadmap §5.** The screen lacked a clear Gilded Night hierarchy for compact metadata chips, limited tags with "Show more", a consistent solid surface system, and a loading skeleton that mirrored the loaded screen (the old `DetailsSkeleton` used its own generic layout and legacy hero height cap).
- **Related loading overlap.** While `relatedLoading` was true, the previous screen rendered the loading rail alongside/instead of the real rail without a single clean placeholder state.
- **Presentation rules untested.** Eyebrow, alternate-title/Japanese-script guard, score/rank projection, tag list/collapse, facts, credits gating and stable relation/character keys were embedded in the composable with no pure JVM test coverage.

---

## 4. New visual hierarchy and Gilded Night design

- **Root and insets.** `AniScreenScaffold` hosts one root `LazyColumn` with content padding `bottom = LocalAniInsets.current.contentBottom`; artwork runs full-bleed behind the status bar. The hero's content column and floating top-control row each apply `statusBarsPadding()`, so neither overlaps system bars. Section items use fixed keys (`hero`, `hero_meta`, `ranking_chips`, `add_actions`/`control_deck`, `synopsis`, `trailer`, `related`, `credits`, `facts`, `notes`).
- **Artwork-led hero.** `heightIn(min = 320.dp)` full-width hero with real `AniListPosterImage` (1080×1620 size hint) and vertical + horizontal `OverlayScrim` gradients ending in the background colour. Bottom content: uppercase season/year · episode-count eyebrow (or format fallback) with a gold dot; `anime.preferredTitle`; muted non-Japanese alternate title; optional solid raised score card from `detailsScore` with `formatRating` value, `{PROVIDER} SCORE` label, five real score bars and optional `GLOBAL #n` rank.
- **Floating top controls (only glass).** Back, bookmark/add-to-library (`BookmarkAdd` when untracked, gold `Bookmark` when tracked; opens status sheet) and overflow (`MoreHoriz`, shown only when tracked or credits exist) are 48dp `AniGlassSurface(AniGlassVariant.FLOATING_CONTROL, shape = CircleShape)` buttons with press scale and `Role.Button`. Overflow `DropdownMenu` uses `contentSurfaceRaised` and keeps toggle favourite, `View Staff & Cast` and `Remove from library`.
- **Compact metadata chips.** `detailsMetaChips` produces solid `aniContentSurface` chips for airing status, first real studio and first genre; provider ranking chips from `extras.rankingChips(releaseYear, season)` are solid pills shown only when supplied. No large capsule for every metadata item.
- **Add to Library / control deck.** Untracked: solid raised panel with `AniPrimaryButton` "Add to Library", solid "Planning" dropdown (all `TrackingStatus.entries`) and 44dp (48dp touch box) solid reminder button. Tracked: one solid raised "In your library" deck with remove icon, wrapped `StatusChoicePill` tabs (`Role.Tab` + `selected` semantics, 48dp min height), episode control row (minus, editable `EpisodeNumberField`, `/ total` or `?`, filled +1) inside a tonal control surface with `AniProgressBar` and honest unknown-total note, rating row with 0.5 nudges, and a Favourite `Role.Switch` row with On/Off pill.
- **Synopsis and tags.** Solid `SynopsisPanel` with `SynopsisParser` annotations, measured visual overflow "Read more"/"Show less", reduced-motion-aware `animateContentSize` and empty-synopsis copy constant. Solid `DetailsTagSection` with trimmed, case-insensitively de-duplicated genres+tags, first five visible, "Show more"/"Show less" toggle and preserved "View Staff & Cast" text action when credits exist.
- **Trailer.** Solid 16:9 frame shown only when `state.showTrailers` and a playable trailer exists; real preview artwork when present with mild scrim, 64dp play circle, preserved safe-YouTube-id in-app launch / external fallback.
- **Related anime.** Heading + subtitle only when real relations exist; 128dp real-poster cards with format/episode metadata and `viewModel.openRelated`. While `state.relatedLoading`, the real rail is replaced by `RelatedSkeletonRail` (three tonal poster placeholders with shared shimmer), then the real list returns.
- **Credits preview (content/callbacks untouched).** `CreditsSection` remains gated by `detailsHasCredits`; authors/creators, studios, staff rows, character cards with voice actors, sheet callbacks, "View all" and external/work/character navigation are unchanged. Only surfaces migrated: `CreditRow`/`CharacterCreditCard` → `aniContentSurface`, VA inner rows → `contentSurfaceRaised`, studio chips → local 48dp press-scale solid `CreditStudioChip`.
- **Facts and notes.** Solid divided `FactsCard` from `detailsFacts` (only real populated fields; unknown episode count stated as "Unknown / ongoing"; themes capped at six; catalog provider always shown). Solid `NotesCard` with 4–10-line draft field on `contentSurfaceRaised`, "Unsaved changes"/"Notes are saved" status, and Save enabled only for real dirty changes.
- **Error, loading and sheets.** Missing title shows `DetailsErrorPanel` — solid raised card with real message, Try again and floating-glass back control. `DetailsSkeleton` mirrors hero (min 320dp with eyebrow/title/score), meta and ranking chips, action card, synopsis/tags cards, trailer section heading + 16:9 frame, related rail, credits heading + two rows and facts card using only the shared shimmer and tonal bones (no glass, no nested lazy layout). Status sheet and remove dialog use `contentSurfaceRaised` with preserved copy and queue note; credit sheet logic unchanged.
- **Glass restraint.** Only the hero floating controls and the error panel's floating back control use `AniGlassSurface`; all content, chips, control deck, rows, sections and sheets use `aniContentSurface`/`contentSurfaceRaised`. No legacy `GlassSurface`, `AniCard`, `AniPoster`, `EmptyState` or `AniActionRow` remains in `AnimeDetailsScreen.kt`.

---

## 5. Exact files changed

| File | Change |
| --- | --- |
| `app/src/main/java/app/anibasic/android/ui/screens/details/AnimeDetailsScreen.kt` | Rewritten (2,738 lines) as the Gilded Night Anime Details screen. Public signature and route callbacks unchanged. |
| `app/src/main/java/app/anibasic/android/ui/screens/details/DetailsPresentation.kt` | **New** (207 lines). Compose-free Details score/meta/tag/fact/status/key helpers and copy constants. |
| `app/src/main/java/app/anibasic/android/ui/components/Skeletons.kt` | Only `DetailsSkeleton` rewritten; removed the now-unused `LocalAppDimensions` import. All other skeletons untouched. |
| `app/src/test/java/app/anibasic/android/ui/screens/details/DetailsPresentationTest.kt` | **New** (344 lines, 21 tests) pure JVM tests for Details presentation rules. |
| `PHASE_3F_VALIDATION.md` | **New.** This validation record (17 sections). |
| `PROGRESS.md` | Phase 3F entry added after Phase 3E. |
| `docs/GILDED_NIGHT_DESIGN_SYSTEM.md` | §18 Anime Details pattern added; §10 test coverage, §11 migration note and §14 status/limitations updated. |

No other tracked file was changed. New untracked files created by Phase 3F are only `DetailsPresentation.kt`, `DetailsPresentationTest.kt` and this validation report. All pre-existing untracked files/folders were left untouched.

---

## 6. Behavior preserved

- **Loading and error:** when `isLoading` is true and `anime == null`, the body shows `DetailsSkeleton` only (matching prior behavior; no hero control is rendered while `anime == null`); once an anime is present, content and hero controls remain visible. A missing anime shows `DetailsErrorPanel` with the ViewModel message and existing fallback copy, Try again calling `retry()` and Back calling `onBack`.
- **Library lifecycle:** bookmark/add-to-library opens the status sheet; untracked panel Add to Library and Planning preset call the same ViewModel actions; status sheet lists all `TrackingStatus.entries` and calls `addOrUpdateStatus`; tracked deck status pills call `addOrUpdateStatus`; remove icon/overflow open the remove dialog; confirm calls `removeFromLibrary()`; queue note reads `entry.dirtyProviders`; overflow favourite toggle calls `toggleFavourite()` and the deck Favourite switch calls the same callback.
- **Episode and rating:** increment/decrement/direct `EpisodeNumberField` commits call `incrementEpisode`/`decrementEpisode`/`setEpisode`; minus is disabled at 0; `progressFraction == null` shows the unknown-total note; rating minus/plus use `nudgeRating` and clear to `null` at 0, matching prior behavior.
- **Title, score and chips:** `preferredTitle` drives the title and screen-reader heading; alternate title excludes native Japanese script; score is labelled by `sourceProvider.displayName`; rank requires all-time `RATED` ranking with rank > 0; meta and ranking chips are omitted when their real data is absent.
- **Synopsis/tags:** empty synopsis shows `DETAILS_SYNOPSIS_EMPTY` without a dead toggle; short synopses never show the toggle; long ones expand/collapse with reduced-motion handling; tags are trimmed/de-duplicated and collapse to five with a toggle only above five.
- **Trailer/related/credits:** trailer is gated by `state.showTrailers` and `trailer.isPlayable`; safe YouTube ids still route to `onOpenTrailer` and other URLs to the external opener; `relatedTargetId` still routes through `consumeRelatedTarget()` to `onOpenAnime`; related items call `openRelated` and are disabled while loading; credits gating and the credit sheet's matching guard, retry, URL and work/character navigation are unchanged.
- **Notes:** draft/dirty state and `LaunchedEffect` sync are preserved; Save trims and calls `updateNotes(notesDraft.trim())` and resets dirty; Save stays disabled unless the trimmed draft differs from saved notes.
- **Compatibility:** `AnimeDetailsScreen` signature and route wiring are unchanged; `AnimeDetailsViewModel` and all data/domain/repository code are untouched.

---

## 7. Presentation helpers added

`DetailsPresentation.kt` is Compose-free and unit-testable. It contains:

- **Types/constants:** `DetailsScore`, `DetailsMetaKind` (`STATUS`, `STUDIO`, `GENRE`), `DetailsMetaChip`, `DetailsFact`; `DETAILS_SYNOPSIS_EMPTY`, `DETAILS_ERROR_FALLBACK`, `DETAILS_TRAILER_SUBTITLE`, `DETAILS_SYNOPSIS_HEADING`, `DETAILS_TAGS_HEADING`.
- **Title/hero:** `String.containsJapaneseScript()` (kana/kanji/CJK blocks), `detailsAlternateTitle(anime)`, `detailsHeroEyebrow(anime)` (season/year · plural/singular episodes, format fallback, null when nothing real exists).
- **Score/rank:** `detailsGlobalRank(rankings)` (smallest positive all-time `RATED` rank only), `detailsScore(anime)` (provider-labelled value, rank label, spoken description; null without a real rating).
- **Meta/tags:** `detailsMetaChips(anime)` (status, first non-blank studio, first non-blank genre), `detailsTagList(genres, tags)` (trim, drop blanks, case-insensitive distinct), `detailsVisibleTags(tags, expanded, collapsedCount = 5)`, `detailsTagToggleLabel(totalTags, expanded, collapsedCount = 5)`.
- **Sections/facts/keys:** `detailsHasCredits(anime)`, `detailsStatusHint(status)` (existing copy for every tracking status), `detailsFacts(anime)` (stable order, optional fields omitted, honest unknown episode count, themes capped at six, catalog provider always present), `detailsRelatedKey(index, related)`, `detailsCharacterKey(index, character)`.
- Punctuation uses Unicode escapes and the test suite includes a mojibake guard.

---

## 8. Tests added

New `DetailsPresentationTest` has **21 tests**:

1. Hero eyebrow uses season, year and plural episode count.
2. Hero eyebrow handles singular episode and missing season.
3. Hero eyebrow falls back to format and omits unknown values.
4. Alternate title prefers a different non-Japanese title.
5. Alternate title skips duplicates, blanks and native Japanese script.
6. Japanese script guard recognises kana and kanji but not Latin text.
7. Score is absent without a real provider rating.
8. Score is labelled with the provider and keeps all-time RATED rank only.
9. Score omits global rank when the provider supplied none.
10. Meta chips use real status, first studio and first genre only.
11. Meta chips omit unknown status and blank studio or genre.
12. Tag list trims, removes blanks and de-duplicates genres before tags (case-insensitively).
13. Visible tags collapse to five and expand to the full real list.
14. Tag toggle appears only when tags exceed the collapsed count.
15. Credits gate follows real staff, characters and studios.
16. Status hints keep the existing copy for every tracking status.
17. Facts include every real populated field in stable order.
18. Facts omit absent optional fields and keep catalog plus ongoing episodes.
19. Related keys prefer the provider id and fall back to the title hash.
20. Character keys include the position and name.
21. User-facing constants carry no mojibake or replacement glyphs.

Existing suites remain untouched and green.

---

## 9. Test results and counts

**Verified final run:** `:app:testDebugUnitTest` — **BUILD SUCCESSFUL** in 33s, exit 0.

- **41 suites, 368 tests, 0 failures, 0 errors, 0 skipped** (Phase 3E baseline: 40 suites, 347 tests; +1 suite, +21 tests).
- `DetailsPresentationTest`: 21 tests, 0 failures.
- First run compiled with one Kotlin deprecation warning (`Icons.Rounded.OpenInNew` at `AnimeDetailsScreen.kt:2314`, replaced with `Icons.AutoMirrored.Rounded.OpenInNew`) and had 1 assertion failure at `DetailsPresentationTest.kt:209` because the tag-list helper used case-sensitive `distinct()` while the expected behavior is case-insensitive de-duplication; `detailsTagList` was changed to `distinctBy { it.lowercase() }`. The final run passed all 368 tests.

---

## 10. Lint

`:app:lintDebug` ran as part of the chained validation command and **BUILD SUCCESSFUL**.

- Report: **38 issues = 37 warnings + 1 hint + 0 errors** (Phase 3E baseline: 39 issues = 38 warnings + 1 hint + 0 errors).
- Distribution of remaining findings: 35 dependency/plugin version warnings in `gradle/libs.versions.toml` (1 `AndroidGradlePluginVersion`, 18 `GradleDependency`, 16 `NewerVersionAvailable`), `SetJavaScriptEnabled` at `SettingsScreen.kt:605`, `UseKtx` at `TrailerPlayerScreen.kt:101`, and the `AutoboxingStateCreation` hint at `TrailerPlayerScreen.kt:95`.
- **Zero lint issues** located in `AnimeDetailsScreen.kt`, `DetailsPresentation.kt`, `DetailsPresentationTest.kt` or `Skeletons.kt`; the prior Details-screen finding is gone because the screen was rewritten.
- No lint findings were suppressed or hidden.

---

## 11. Build

- Command: `:app:lintDebug :app:assembleDebug -x exportVersionedDebugApk` — **BUILD SUCCESSFUL** in 1m 29s, exit 0 (52 actionable tasks, 12 executed).
- Debug APK: `app/build/outputs/apk/debug/app-debug.apk`, **24,943,911 bytes**, timestamp **2026-12-25 23:12:21**, SHA-256 `3BAFF59A33C1A3779337D47FA5F2D4C8D2884846C9E828D314D2F53788913A04`.
- `-x exportVersionedDebugApk` was required only because `releases/v2.7.5/AniBasic-2.7.5-debug.apk` already exists; that release file is untouched (23,662,532 bytes, SHA-256 `1E4A82725C64E16C508962DAD5A6C97C3BCF4BC680F392EB49FC6D5B7795CEFA`). No version bump was made.

---

## 12. Diff check

`git diff --check` — **exit 0** (no whitespace errors). Git emitted only its informational LF → CRLF working-copy notices for `AnimeDetailsScreen.kt` and `docs/GILDED_NIGHT_DESIGN_SYSTEM.md`. The tracked diff was inspected; only the allowed files are modified, and no pre-existing untracked artifact was changed. After the test/lint/build validation, only documentation files (`PROGRESS.md`, `docs/GILDED_NIGHT_DESIGN_SYSTEM.md`, this report) were written; no code or resource changed.

---

## 13. Accessibility and performance considerations

**Performance (static reasoning; not runtime-measured):**

- One root `LazyColumn` with keyed section items and keyed related rail items (`detailsRelatedKey`); no nested vertical lazy container.
- Derived values (score, eyebrow, alternate title, meta chips, ranking chips, tag list, facts) are computed in `remember` blocks keyed on their inputs; `SynopsisParser` output and annotated text are remembered.
- Hero artwork uses `AniListPosterImage` with a 1080×1620 hint; related cards are 128dp wide with real posters at a 0.70 aspect ratio; credit avatars use `RemoteArtwork` at 160×160 or a 1-character initials fallback.
- `RelatedSkeletonRail` only renders while `state.relatedLoading` is true and replaces the real rail; `DetailsSkeleton` is a plain column/row tree using tonal bones with the shared shimmer (no nested clock, no glass, no blur). No new dependency or image library was added.
- Synopsis expansion uses `animateContentSize` only when `rememberReducedMotion()` is false.

**Accessibility (static review; not TalkBack-tested):**

- Floating glass controls and solid icon buttons use 48dp minimum touch boxes (`DetailsSolidIconButton` enforces `maxOf(size, 48.dp)`), text actions have 48dp min height, status pills have 48dp min height, studio chips 48dp, status sheet rows 56dp and the favourite row is a full-width clickable with `Role.Switch`.
- The hero score card merges semantics with a full spoken description (`score.description`, e.g. "Rated 8.4 out of 10 by AniList, global rank 4"); status pills expose `Role.Tab` + `selected`; section headings, "In your library", synopsis and tags headings use heading semantics; icon-only controls have content descriptions ("Back", "Add to library"/"Change library status", "More options", episode/rating/remove actions); decorative icons use `contentDescription = null`.
- Selected favourite/status state is not colour-only (fill/border/bold weight, On/Off label, status hint in the sheet). Status hints keep the existing text for every status.
- Text uses `maxLines`/`TextOverflow.Ellipsis` on constrained title, meta, tags, credit names/roles and related labels; flexible weights are used in rows. The synopsis/tag "Read more"/"Show less" toggles use a 40dp minimum height, below the 48dp target guideline, and the overflow/back controls rely on the glass icon's circular 48dp target (no extra visible label).
- Actual large-font rendering, landscape, TalkBack order and contrast over real artwork were not observed on a device.

---

## 14. Device QA availability

No Android emulator, physical device, Android Studio preview panel or screenshot facility was available in this environment. Therefore no claim is made about runtime rendering, touch behavior, TalkBack output, image loading, trailer playback launch, sheet/dialog interactions, sustained animation or frame performance. All validation above is from JVM unit tests, lint, debug assembly, static code review and diff checks. A device/emulator QA pass remains required before release.

---

## 15. Unverified behavior and limitations

- Runtime visuals across dark, AMOLED, light and custom-accent themes: hero artwork crop and scrim legibility, floating glass control contrast over varied posters, score bars, chips and option pills.
- Large font scale (e.g. 200%), display-size changes, landscape, foldables, cutouts and gesture/three-button navigation insets, especially inside the hero title/score row, control deck, chips FlowRow and related cards.
- Actual TalkBack traversal/order/descriptions, heading navigation, tab/selected announcement for status pills and accessibility of the floating glass controls.
- Real poster/preview/credit image loading, caching and failure fallbacks; trailer preview artwork; external URL opening.
- Live ViewModel interactions while the screen stays open: status/planning adds, episode/rating updates, favourite/remove, notes save, related loading → loaded transition, related navigation and the reminder snackbar.
- Credit sheet matching against late profile responses, credit-profile retry and work/character navigation.
- Skeleton-to-loaded transition timing and whether `isLoading` ever overlaps real data in practice.
- Scroll position restoration and performance with long synopses, many tags, long related rails or long credit groups.
- Press-scale and reduced-motion behavior on the new controls (static review only).
- No Compose UI/instrumentation tests were added; JVM tests cover pure helpers only. Staff & Credits keeps its existing content/callbacks inside the Details preview but its full redesign is deferred.

---

## 16. Deferred work

- **Device/emulator QA** for Anime Details (visuals, fonts, landscape, TalkBack, image loading, sheets/dialogs, trailer launch, related/credits interactions, skeleton timing, scroll restoration and performance).
- **Instrumented/Compose UI tests** for Details layout, lazy item keys/composition and semantics if/when a device/emulator test environment is available.
- **Staff & Credits redesign** and remaining Gilded Night screens/shared-component migration were not started; only the Details screen's embedded credits preview surfaces were migrated.
- **Commit/push, version bump and release APK export** were not performed and remain owner decisions. Phase 3E stays preserved at HEAD `a8e21e0477d7d5c7ac0ff83a3c5a68948784d242`; Phase 3F stays uncommitted on `anibasic-gilded-night-ui`.

---

## 17. Final diff summary

At validation close, tracked changes are **4 files changed, 1446 insertions(+), 948 deletions(-)** before the new untracked report is counted:

| Tracked file | Insertions | Deletions |
| --- | ---: | ---: |
| `app/src/main/java/app/anibasic/android/ui/screens/details/AnimeDetailsScreen.kt` | 1191 | 917 |
| `app/src/main/java/app/anibasic/android/ui/components/Skeletons.kt` | 208 | 27 |
| `PROGRESS.md` | 23 | 1 |
| `docs/GILDED_NIGHT_DESIGN_SYSTEM.md` | 24 | 3 |

New untracked Phase 3F files (not counted in the tracked stat):

- `app/src/main/java/app/anibasic/android/ui/screens/details/DetailsPresentation.kt` (207 lines)
- `app/src/test/java/app/anibasic/android/ui/screens/details/DetailsPresentationTest.kt` (344 lines, 21 tests)
- `PHASE_3F_VALIDATION.md` (this file)

Pre-existing untracked files/folders (including `.impeccable/`, `.opencode/`, root docs, `artifacts/`, `uploads/` and all `releases/v2.*`) remain untouched. No staging, commit, push, reset, clean, stash, version bump or release export was performed.

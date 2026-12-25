# AniBasic Gilded Night — Phase 3G Validation

> Validation of Phase 3G (Staff & Credits screen redesign) on branch `anibasic-gilded-night-ui`, starting HEAD `d75a8294677fa8b556635309ad090bc13e408b5b` (Phase 3F Anime Details checkpoint `feat(ui): redesign Anime Details with Gilded Night`), whose history includes Phase 3E Profile `a8e21e0477d7d5c7ac0ff83a3c5a68948784d242`, Phase 3D Calendar `8a00ac523f033f852cb6a6ece7f3dae7c0e28bb2`, Phase 3C Library `d9b4117d66133be974767337e6d979d320638bfb`, Phase 3B Search `1b81324be9e8a2d5aa25d8df99f3622d595084f6` and Phase 3A Discover `a443d23775f1acfee2a43385b502be44b21669ce`.
> Date: 2026-12-25 (implementation validation); review/commit checkpoint revalidation 2026-12-26. Validated scope: `ui/screens/details/CreditsScreen.kt` (rewritten), `ui/screens/details/CreditsPresentation.kt` (new), `ui/components/Skeletons.kt` (`CreditsSkeleton` only), `ui/screens/details/CreditsPresentationTest.kt` (new), and documentation (`PHASE_3G_VALIDATION.md`, `PROGRESS.md`, `docs/GILDED_NIGHT_DESIGN_SYSTEM.md`). The review/commit checkpoint stage only the verified Phase 3G files and commit them on `anibasic-gilded-night-ui`; no push, amend, reset, clean, stash, version bump or release APK export was performed. Version remains `2.7.5` (versionCode `24`); `releases/v2.7.5/AniBasic-2.7.5-debug.apk` is unchanged.

---

## 1. Baseline (branch, commit, protected state)

- **Branch:** `anibasic-gilded-night-ui`.
- **Starting HEAD:** `d75a8294677fa8b556635309ad090bc13e408b5b` — `feat(ui): redesign Anime Details with Gilded Night`.
- **History:** Phase 3F `d75a829`, Phase 3E `a8e21e0`, Phase 3D `8a00ac5`, Phase 3C `d9b4117`, Phase 3B `1b81324` and Phase 3A `a443d23` as ancestors; no branch switch, reset, rebase or remote change was performed.
- **Pre-existing working tree:** clean apart from known untracked items (plan/roadmap docs, `.impeccable/`, `.opencode/`, `artifacts/`, `uploads/` and `releases/v2.1.0`–`v2.7.5`), all left untouched. No unexpected modifications were present.
- **Protected artifacts:** `releases/v2.7.5/AniBasic-2.7.5-debug.apk` remains 23,662,532 bytes, SHA-256 `1E4A82725C64E16C508962DAD5A6C97C3BCF4BC680F392EB49FC6D5B7795CEFA`. `app/build.gradle.kts` remains `versionName "2.7.5"` / `versionCode = 24`.
- **Release-export guard:** the existing versioned APK blocks the plain `assembleDebug` finalizer under AGENTS.md, so debug build validation used `-x exportVersionedDebugApk`. No release APK was overwritten or exported.
- **Scope baseline:** only Staff & Credits, its presentation helpers/tests, `CreditsSkeleton` and Phase 3G documentation were changed. No ViewModel, `CreditInfoSheet`, repository, domain, Room, API, navigation, theme token, Gradle/dependency, MainActivity, Anime Details or release file was edited.

---

## 2. Provider data and behavior audited before editing

Static audit before changes covered the previous `CreditsScreen.kt`, `CreditsViewModel.kt` and its `CreditsUiState`/`CreditProfileUiState`, `CreditInfoSheet.kt` and `CreditInfo`/`CreditKind`, `domain/model/Details.kt` (`StaffCredit`, `CharacterCredit`, `VoiceActorCredit`, `AnimeDetailsExtras`, `studioIds`, `sourceMaterial`), the AniList GraphQL query/mapper, navigation wiring, `CreditsGroupingTest`, shared components/skeletons/tokens, the Gilded Night design system and Phase 3A–3F presentation/validation patterns.

**Provider data reality (AniList only):**

- **Staff:** up to 12 staff credits per title with `name`, `role` (exact provider wording) and optional `imageUrl`/`remoteId`. Multiple entries can share one person name with different roles; some roles/ids are blank or absent.
- **Cast:** up to 12 characters with `name`, `role` (`MAIN`/`SUPPORTING`/`BACKGROUND` or provider text), optional `imageUrl`, and nested voice actors with `name`, optional `imageUrl`/`remoteId` and explicit `language` mapped from AniList `languageV2` with mapper default `"Japanese"`. The UI never infers a language: blank stored language becomes `Language not listed`.
- **Production:** only main `studios` (names), optional `studioIds` map, and a single `sourceMaterial` string mapped through `mediaSourceLabel`. **No producer, licensor, publisher, broadcaster or distributor fields exist in the domain, database or AniList query/mapping.** Production therefore shows studios and source material only; no relationships are invented. No provider company logos are mapped, so studio rows use initials.
- **Destinations:** there are no separate person/character/studio routes in navigation. Every roster card/row opens the existing `CreditInfoSheet` via `CreditInfoSheet`'s own external URL handler: the sheet profile request goes through `CreditsViewModel.openCreditProfile(info)` (cached by kind + remote id, retry/close), and links are the real AniList staff/character/studio search URLs plus the provider profile, and `onOpenWork` opens the work's `siteUrl` externally. Character sheets can open nested character targets via `onOpenCharacter` only for a positive real character id.
- **State and actions:** `CreditsUiState` — `anime`, `isLoading`, `errorMessage`; `CreditProfileUiState` — `targetId`, `loading`, `kind`, `remoteId`, `isLoading`, `profile`, `errorMessage`; ViewModel actions — `openCreditProfile(info)`, `closeCreditProfile()`, `retryCreditProfile()`. `CreditsViewModel` exposes **no root credits-load error/retry**; the screen's previous error handling was limited to the missing-anime state, so none was invented. Cancellation is not swallowed.
- **Screen callbacks:** `CreditsScreen(onBack, viewModel)` — only `onBack` out, unchanged.

---

## 3. Original structure and UI problems

- **Oversized/legacy header and glass-heavy surfaces.** The previous screen used a legacy back header and glass/capsule surfaces for staff, cast and studio groups, inconsistent with Gilded Night's solids-for-content rule.
- **No real category separation.** Staff, cast and production were rendered as one flat stacked page rather than always-offered `Main Staff` / `Cast` / `Production` segments with accurate per-category empty states.
- **Featured staff were not chosen by role semantics.** The screen had no concept of priority for original creator/story, director, series composition, character design or production credit.
- **Cast relationship presentation was weak.** Character and voice-actor actions were not clearly separated/differentiated for TalkBack, multiple VAs per character were cramped, and language was not surfaced as an explicit badge.
- **Production mixed organisations with other content** and did not clearly present studios as companies with a fallback when no logo exists.
- **Search and states.** Local search needed to be explicit and per-category, with a no-match state distinct from genuine empty categories. Loading used a generic skeleton that did not mirror the credits geometry.
- **Presentation rules were untested.** Role priority, featured selection, grouping, cast/VA labels, language fallback, search filters, production helpers and sheet-target construction were embedded in the composable with no pure JVM coverage beyond the 5 existing grouping tests.

---

## 4. New visual hierarchy and Gilded Night design

- **Root and insets.** `AniScreenScaffold(artworkUrl = rememberAniListPosterUrl(anime))` hosts one root `LazyColumn` with content padding `bottom = LocalAniInsets.current.contentBottom`. `statusBarsPadding()` is applied exactly once on the header item (and on the loading/empty column states). Header/tab items use fixed keys `header` and `tabs`; roster rows are keyed lazy items (see §7). No nested vertical lazy container.
- **Compact header.** Solid raised circular 48dp Back and Search/Close buttons (`CreditsIconButton`, press scale, `Role.Button` + content description), `Staff & Credits` heading (20sp bold, `heading()` semantics) and the anime title subtitle from `creditsSubtitle` (`anime.preferredTitle`). No oversized hero.
- **Local search.** Search opens `CreditsSearchField` — solid raised pill with search icon, `Search credits…` placeholder, gold focus border, IME Search action clearing focus, 48dp clear button and `Search credits`/`Clear credits search` semantics. Closing search clears the query. Query filtering is synchronous in-memory; the selected tab is preserved while typing and across tabs.
- **Segments.** `CreditsSegmentedTabs`: solid pill track (`heightIn(min = 48.dp)`, `selectableGroup()`) with `Main Staff`, `Cast` and `Production` always offered. Each segment is `selectable` with `Role.Tab` and selected semantics, a 44dp+ inner target, and a non-colour-only selected state (gold tint, 1dp gold border, leading 6dp gold dot, bold gold label). Selected tab, query and search-open state use `rememberSaveable`.
- **Main Staff.** `groupStaffCredits` groups one person's credits by trimmed case-insensitive name in catalog order. `splitFeaturedStaff(filteredGroups, 2)` picks up to two featured people by `staffRolePriority` (see §7) and renders 132dp raised featured cards with a 56dp provider portrait or initials and exact joined roles (`staffRoleSummary`, ` · `). Remaining people are 68dp structured rows (44dp portrait/initials, exact roles, chevron). The first four remaining people show, followed by a 48dp `AdditionalCrewFooter` (`N more crew members` / `Show fewer crew`). `showAllStaff` resets on tab/query change. Blank names are skipped; blank roles hide the role line.
- **Cast.** Each character is one solid card: a separately clickable character row (52dp portrait/initials, gold `Character` label, name, human role from `characterRoleLabel`, chevron, `onClickLabel = "Open character profile for <name>"`) and a `Voiced by` column with a separately clickable `CreditsVoiceActorRow` for every real VA (32dp portrait/initials, name, `Voice of <character>`, explicit language badge, chevron, `onClickLabel = "Open voice actor profile for <name>"`). All VAs are shown; no primary actor is selected; blank language displays `Language not listed`. Character and VA rows call `characterCreditInfo` (`CreditKind.CHARACTER`) and `voiceActorCreditInfo` (`CreditKind.STAFF`) respectively.
- **Production.** `productionStudios` trims, drops blanks and de-duplicates studios case-insensitively; `productionSource` reads real `sourceMaterial` via `mediaSourceLabel`. `Animation studios` section renders 68dp organisation rows (`CreditsOrganisationRow`: 44dp initials fallback, role `Animation studio`, chevron, `onClickLabel = "Open studio profile for <name>"`), opening `studioCreditInfo` (`CreditKind.STUDIO`, positive `studioIds[studio]` id or null, other main studios as `Co-credited on "<title>" with <studio>`, AniList studio search URL). `Source` section renders a non-clickable `Source material` card. Nothing else is fabricated.
- **Empty, no-match and missing-title states.** Every tab has its own genuine empty copy from `emptyCopyFor` (`No staff listed`, `No cast listed`, `No production details listed`); a filtered-empty tab shows `No credits match "<query>".` via `NoCreditsMatch` with a 48dp clear-search action. `anime == null` after loading shows `Credits unavailable` / `This title isn't available right now.` with a `Go back` action. No retry is invented for credits root loading because the ViewModel exposes none; the sheet keeps its cached profile loading, error and retry.
- **Loading skeleton.** `CreditsSkeleton` added to `Skeletons.kt`: shared `SkeletonShimmer` with a 48dp pill tab track, two 132dp featured bones, a section label bone and four 68dp crew-row bones (44dp avatar bone + two text bones each) inside solid `contentSurface` containers. Loading renders the real top bar with subtitle `Loading credits…` and the skeleton; no fake names or roles, no glass.
- **Credit sheet and links.** `CreditInfoSheet` is unchanged. The sheet only receives profile state whose `kind` and `remoteId` match the open `CreditInfo`; closing clears the sheet and calls `viewModel.closeCreditProfile()`. URL actions open externally via `openCreditUrl` (`runCatching` + `ACTION_VIEW` + `FLAG_ACTIVITY_NEW_TASK`); `onOpenWork` opens `work.siteUrl` when non-blank; `onOpenCharacter` opens a nested character sheet only for a positive real character id.
- **Glass restraint.** No `AniGlassSurface`, legacy `AniPill`, blur or glow exists in `CreditsScreen.kt`; all surfaces use `aniContentSurface` and tonal `surfaceVariant` avatars.
- **Motion and images.** Press feedback uses the shared `pressScale` (reduced-motion aware); avatars use shared `RemoteArtwork` (160×160 size hint) only when the URL is non-blank, and a `clearAndSetSemantics {}` initials fallback otherwise. No new image library or dependency.

---

## 5. Exact files changed

| File | Change |
| --- | --- |
| `app/src/main/java/app/anibasic/android/ui/screens/details/CreditsScreen.kt` | Rewritten (1,359 lines) as the Gilded Night Staff & Credits screen. `CreditsScreen(onBack, viewModel)` signature unchanged. |
| `app/src/main/java/app/anibasic/android/ui/screens/details/CreditsPresentation.kt` | **New** (338 lines). Compose-free tabs, role priority/grouping/featured split, labels, filters, production helpers, stable keys, URL encoding, `CreditInfo` builders and subtitle. |
| `app/src/main/java/app/anibasic/android/ui/components/Skeletons.kt` | Appended `CreditsSkeleton` only (+79 lines); all other skeletons untouched. |
| `app/src/test/java/app/anibasic/android/ui/screens/details/CreditsPresentationTest.kt` | **New** (314 lines, 12 tests) pure JVM tests for Staff & Credits presentation rules. |
| `PHASE_3G_VALIDATION.md` | **New.** This validation record (17 sections). |
| `PROGRESS.md` | Phase 3G entry added after Phase 3F. |
| `docs/GILDED_NIGHT_DESIGN_SYSTEM.md` | §19 Staff & Credits pattern added; §10 test coverage, §11 migration item, §14 status/limitations, §18 cross-reference updated. |

No other tracked file was changed. New untracked files created by Phase 3G are only `CreditsPresentation.kt`, `CreditsPresentationTest.kt` and this validation report. All pre-existing untracked files/folders were left untouched.

---

## 6. Behavior preserved

- **Navigation:** route `CreditsScreen(onBack, viewModel)` and `onBack` unchanged; no navigation graph, route or destination added or edited.
- **ViewModel:** `CreditsViewModel.kt` untouched — `observeAnime`-driven UI state, cached credit-profile fetch keyed by `CreditKind` + `remoteId`, retry and close behavior all unchanged. No duplicate network requests on tab switches or search typing (search is local only).
- **Credit sheet:** `CreditInfoSheet.kt` untouched — same sheet layout, profile loading/error/retry, external URL opening, work opening and nested character navigation; `kind` + `remoteId` guard against late responses preserved.
- **Data fidelity:** staff roles are the exact provider strings joined with ` · `; no synthetic people, roles, language or studio relationships; multi-role people keep every role in catalog order; grouped staff keep catalog order for non-featured people. Character roles are only prettified labels of the provider value. Voice language comes only from the stored provider value. Studios are only real main studios; source is only real `sourceMaterial`.
- **External links:** staff/character/VA/studio AniList search URLs use `URLEncoder` with `+` replaced by `%20`; work URLs come only from `work.siteUrl`.
- **Existing grouping tests:** `CreditsGroupingTest.kt` unchanged; all 5 tests pass against the shared `groupStaffCredits` helper now living in `CreditsPresentation.kt` (moved from the old screen file).

---

## 7. Presentation helpers added

`CreditsPresentation.kt` (Compose-free, internal/public as needed):

- `enum class CreditsTab(val label: String)` — `STAFF("Main Staff")`, `CAST("Cast")`, `PRODUCTION("Production")`.
- `data class CreditsEmptyCopy(title, message)` and `data class ProductionSearchResult(studios, source)`.
- `isOriginalOrCreatorRole(role)` — word-boundary case-insensitive regex for original creator/story/author/manga/novel or creator/story/author/manga/novel; avoids `Storyboard` and `Original Character Design`.
- `staffRolePriority(role)` — 0 original/creator, 1 primary director only (`Director`, `Chief Director`, `Series Director`, `General Director`, `Supervising Director`, `Overall Director`, `Co-Director`; department roles such as animation/episode/assistant/sound/art/department director and `Director of Photography` are excluded), 2 series composition/composition/screenplay/script, 3 character design/designer, 4 production/producer, 5 other/blank.
- `groupStaffCredits(staff)` — groups by trimmed lowercase name in catalog order, skipping blank names (previously in `CreditsScreen.kt`; `CreditsGroupingTest` still resolves it in the same package).
- `FeaturedStaffSplit(featured, remaining)` and `splitFeaturedStaff(groups, count = 2)` — stable priority-then-catalog-order pick; remaining preserves catalog order, nobody duplicated/dropped.
- `staffRoleSummary(credits)` — trimmed non-blank exact roles joined with ` · ` (blank roles produce `""`).
- `creditsInitials(name)` — one/two letters or `?` for blank.
- `characterRoleLabel(raw)` — `MAIN` → `Main character`, `SUPPORTING` → `Supporting character`, `BACKGROUND` → `Background character`, else capitalized provider text; null for blank.
- `voiceActorLanguage(va)` — trimmed real language, else `Language not listed`.
- `emptyCopyFor(tab)`, `creditsSearchEmptyMessage(query)` — per-category empty copy and `No credits match "<trimmed query>".`
- `filterStaffGroups(groups, query)`, `filterCastCredits(cast, query)`, `filterProduction(studios, source, query)` — local case-insensitive search; cast keeps all VAs of a matching character; production matches studio names or `animation studio`, and source or `source material`/`production`.
- `productionStudios(studios)`, `productionSource(extras)` — trimmed/deduped studio names; real source label or null.
- Stable lazy keys: `staffGroupKey`, `castCharacterKey`, `voiceActorKey`, `productionStudioKey`.
- URL helpers: `staffSearchUrl`, `characterSearchUrl`, `studioSearchUrl` (UTF-8 `URLEncoder`, `+` → `%20`).
- `CreditInfo` builders: `staffCreditInfo` (grouped roles, real positive id from any credit, same-title additional roles as `Also credited as …`, AniList search URL), `characterCreditInfo` (`CreditKind.CHARACTER`, every VA + language in description/otherWorks, no primary), `voiceActorCreditInfo` (`CreditKind.STAFF`, role `"<language> voice of <character>"`, real id), `studioCreditInfo` (`CreditKind.STUDIO`, role `Animation studio`, positive id only, co-credited studios listed honestly, AniList search URL).
- `creditsSubtitle(anime)` — `anime.preferredTitle`.

---

## 8. Tests added

New `CreditsPresentationTest` has **12 tests**:

1. Featured staff follows real role semantics (creator, director, composition, design, production) before catalog order and keeps remaining in catalog order.
2. Role priority keeps only primary director roles at priority 1 (`Director`, `Chief`/`Series`/`General`/`Supervising`/`Overall`/`Co-Director`); animation/episode/assistant/sound/art/`Director of Photography` directing, storyboard and original-character-design are non-primary; original story/creator/manga are primary. A featured-split check confirms `Sound Director` does not beat `Character Design`.
- **Review finding fixed (2026-12-26):** the initial `DirectorRegex` matched any role containing the word "director" (except animation/episode/assistant), so department roles such as `Sound Director`, `Art Director` or `Director of Photography` could outrank series composition/character design in featured picks. The regex was tightened to match only primary director roles and `staffRolePriority` uses `DirectorRegex.matches(lower)`; the existing role-priority test was extended with the assertions above (test count unchanged at 12). `PROGRESS.md` and `docs/GILDED_NIGHT_DESIGN_SYSTEM.md` role-priority wording was updated to match.
3. Multi-role staff stays grouped preserving exact role order and summary; single-featured split keeps remaining order.
4. Character role labels and voice languages never invent missing values (explicit language, blank → `Language not listed`).
5. Cast search matches character, role, voice actor name and language; empty query returns everything; no-match returns empty.
6. Character and voice-actor targets remain distinct with distinct kinds/ids/URLs; character description lists every VA + language and no primary; every VA target is produced; blank language never says `Japanese`.
7. Staff target keeps exact joined roles, positive real id, URL-encoded search URL, same-title additional roles and sentence description; null when no roles and id null when none positive.
8. Production helpers trim/de-dupe studios and resolve real source only; search matches studio name/role wording/source and produces empty no-match.
9. Studio target uses exact `Animation studio` role, positive real id only, co-credited studio note and encoded URL.
10. Staff search filters by name or exact role and preserves group membership/order.
11. Category empty copy, search message, tab labels, stable/distinct lazy keys.
12. Header subtitle is the anime's preferred title.

Existing suites remain untouched and green, including `CreditsGroupingTest` (5 tests).

---

## 9. Test results and counts

**Verified final run (review/commit checkpoint, 2026-12-26):** `:app:testDebugUnitTest --rerun-tasks` — **BUILD SUCCESSFUL**, exit 0 (1m 27s, 35 tasks executed).

- **42 suites, 380 tests, 0 failures, 0 errors, 0 skipped** (Phase 3F baseline: 41 suites, 368 tests; +1 suite, +12 tests).
- `CreditsPresentationTest`: 12 tests, 0 failures.
- `CreditsGroupingTest`: 5 tests, 0 failures.
- First compile failed before any test ran because of a Kotlin syntax error in `CreditsPresentation.kt` (an explicit nested-generic `compareBy<Triple<…>>` call → replaced with `compareBy({ it.second }, { it.first })`) and missing `androidx.compose.ui.semantics.contentDescription` import in `CreditsScreen.kt`; both were fixed, after which the full suite passed. No test was weakened, skipped or deleted.
- After the whitespace-only cleanup of trailing blank lines at EOF in `Skeletons.kt` and `docs/GILDED_NIGHT_DESIGN_SYSTEM.md` (see §12), a final incremental `:app:testDebugUnitTest` — **BUILD SUCCESSFUL** in 28s, exit 0 (8 executed, 27 up-to-date) — reconfirmed **42 suites, 380 tests, 0 failures, 0 errors, 0 skipped** on the final working tree.

---

## 10. Lint

**Verified final run (review/commit checkpoint, 2026-12-26):** `:app:lintDebug --rerun-tasks` — **BUILD SUCCESSFUL**, exit 0 (2m 19s, 31 tasks executed).

- Report: **38 issues = 37 warnings + 1 hint + 0 errors** (identical to the Phase 3F baseline).
- Distribution of remaining findings: 35 dependency/plugin version warnings in `gradle/libs.versions.toml` (1 `AndroidGradlePluginVersion`, 18 `GradleDependency`, 16 `NewerVersionAvailable`), `SetJavaScriptEnabled` at `SettingsScreen.kt:605`, `UseKtx` at `TrailerPlayerScreen.kt:101`, and the `AutoboxingStateCreation` hint at `TrailerPlayerScreen.kt:95`.
- **Zero lint issues** located in `CreditsScreen.kt`, `CreditsPresentation.kt`, `CreditsPresentationTest.kt` or `Skeletons.kt`.
- No lint findings were suppressed or hidden.

---

## 11. Build

- Command (review/commit checkpoint, 2026-12-26): `:app:assembleDebug -x exportVersionedDebugApk --rerun-tasks` — **BUILD SUCCESSFUL** in 1m 28s, exit 0 (41 actionable tasks, 41 executed).
- Debug APK: `app/build/outputs/apk/debug/app-debug.apk`, **23,842,756 bytes**, timestamp **2026-12-26 00:07:38**, SHA-256 `49F188D32E3DC22E1B51992EC4F42C5D4F9B321B12AB4153E00DD552BCA951CE`.
- `-x exportVersionedDebugApk` was required only because `releases/v2.7.5/AniBasic-2.7.5-debug.apk` already exists; that release file is untouched (23,662,532 bytes, SHA-256 `1E4A82725C64E16C508962DAD5A6C97C3BCF4BC680F392EB49FC6D5B7795CEFA`). No version bump was made.

---

## 12. Diff check

`git diff --check` initially reported whitespace issues: `Skeletons.kt:1304: new blank line at EOF` and, after the docs edit, `docs/GILDED_NIGHT_DESIGN_SYSTEM.md:437: new blank line at EOF`. Both trailing blank lines were removed (whitespace only; no code or content change), after which `git diff --check` exited **0**. Git emitted only its informational LF → CRLF working-copy notices for `CreditsScreen.kt` and `docs/GILDED_NIGHT_DESIGN_SYSTEM.md`. The tracked diff was inspected; only the allowed files are modified, and no pre-existing untracked artifact was changed. During the review/commit checkpoint, the primary-director role-priority fix was made in `CreditsPresentation.kt` and its test assertion extended; all three Gradle checks plus `git diff --check` were then re-run from scratch and are recorded in §9–§11, followed by documentation-only updates to `PROGRESS.md` and this report. `git diff --check` exits **0** on the final working tree.

---

## 13. Accessibility and performance considerations

**Performance (static reasoning; not runtime-measured):**

- One root `LazyColumn` with keyed header/tabs items and keyed lazy rows/cards (`itemsIndexed` for crew, cast and studios); no nested vertical lazy container and no `LazyRow`.
- Derived lists (`staffGroups`, `cast`, `studios`, `source`, filtered staff/cast/production) are computed in `remember` blocks keyed on their inputs; grouping runs once per staff list rather than on every recomposition. `showAllStaff` resets on tab/query change.
- Roster avatars use shared `RemoteArtwork` with a 160×160 size hint; Studio rows pass `imageUrl = null` and use initials without any image request. Blank avatar URLs show initials directly; the AniList mapper filters invalid image URLs, and any invalid non-blank URL reaches `RemoteArtwork`'s Coil fallback placeholder. No new image loader or policy was added.
- Search is purely local and synchronous over already-loaded in-memory lists; no network request, debounce or ViewModel call is triggered by query changes or tab switches. `CreditsViewModel` profile caching is untouched.
- `CreditsSkeleton` uses the shared shimmer once with a small fixed tree of tonal bones (no nested lazy layout, no glass, no per-row image request).
- Press animations use `pressScale` (reduced-motion aware via shared motion tokens); no continuous animation exists on the screen besides the shared skeleton shimmer, which is the existing shared skeleton behaviour.
- Scroll position in the root `LazyColumn` is retained across recompositions while switching tabs; tab content below the fixed `tabs` item is replaced by keyed lazy items for the active category.

**Accessibility (static review; not TalkBack-tested):**

- Icon controls are 48dp with `Role.Button` and descriptions (`Back`, `Search credits`, `Close credits search`); the clear-search control is 48dp with `Clear credits search`.
- Segments are `selectableGroup` + `Role.Tab` with `selected` semantics, 48dp track height and 44dp+ segment height; selected state is conveyed by the leading gold dot, border, weight and colour (not colour alone).
- Section headings (`Staff & Credits` title, section labels, tab-empty titles) use `heading()`. Cards/rows are full-target `Role.Button`s with descriptive `onClickLabel`s (character vs. voice actor are explicitly distinct: `Open character profile for …` / `Open voice actor profile for …`). Names and roles are in the same clickable row/card; character and VA rows are separate clickable targets inside a cast card.
- Avatar images use meaningful descriptions (`Portrait of …`, `Character portrait of …`, `Voice actor portrait of …`, `Studio logo for …`); initials placeholders use `clearAndSetSemantics {}` so they are not announced as meaningless images; decorative chevrons/dots use `contentDescription = null` or empty semantics.
- Touch targets: icon buttons 48dp, tabs 44dp inner/48dp track, VA rows 52dp, person/organisation rows 68dp, featured cards 132dp min, footer/no-match actions 48dp. Text uses `maxLines`/`TextOverflow.Ellipsis` with flexible weights so long names/roles/languages wrap or truncate rather than overflow. Search field is 52dp min height and 48dp clear target.

---

## 14. Device QA availability

No Android emulator, physical device, Android Studio preview panel or screenshot facility was available in this environment (`adb` not found: `adb-unavailable`). Therefore no claim is made about runtime rendering, touch behavior, TalkBack output, image loading/failure, search input/IME, sheet interactions, sustained animation or frame performance. All validation above is from JVM unit tests, lint, debug assembly, static code review and diff checks. A device/emulator QA pass remains required before release.

---

## 15. Unverified behavior and limitations

- Runtime visuals across dark/AMOLED, light and custom-accent themes: header/tab/segment contrast, gold selection, featured card layout, cast card with several VAs and long names, language badge fitting, studio/source rows and empty/no-match cards.
- Large font scale (e.g. 200%), display-size changes, landscape, compact/foldable widths and cutouts: segmented tab labels may ellipsize on narrow widths; long role summaries on featured cards and long VA names/language badges in VA rows need device inspection.
- Actual TalkBack traversal/order/descriptions, heading navigation, tab selected announcements, and whether the separate character and voice-actor rows are announced clearly in context.
- Real portrait/logo image loading, caching and failure fallbacks; since the AniList mapping supplies no studio logos, studio initials are always the intended provider-honest fallback.
- Live ViewModel interactions while open: profile loading/error/retry inside the sheet, late profile responses after switching credits, nested character sheet navigation, work link opening and external URL launches.
- Skeleton-to-loaded transition timing and whether loading/empty states overlap real data in practice.
- Scroll position retention when switching tabs/large crew lists with “Show more”, and press-scale/reduced-motion behavior on the new controls (static review only).
- No Compose UI/instrumentation tests were added; JVM tests cover pure helpers only.
- Error/retry for a credits root load failure cannot be verified because `CreditsViewModel` exposes no such error state; only the missing-anime fallback is shown.
- Search accent/case behavior relies on `lowercase()` matching in pure helpers; locale-specific edge cases were not device-tested.

---

## 16. Deferred work

- **Device/emulator QA** for Staff & Credits (visuals, fonts, landscape/compact, TalkBack, image loading/failure, search/IME, tab switches, sheet profile retry/navigation, skeleton timing, scroll retention and performance).
- **Instrumented/Compose UI tests** for Credits layout, lazy item keys/composition and semantics if/when a device/emulator test environment is available.
- **Push, version bump and release APK export** were not performed and remain owner decisions. Phase 3G was committed at the review/commit checkpoint on `anibasic-gilded-night-ui` with parent `d75a8294677fa8b556635309ad090bc13e408b5b` (Phase 3F).
- Remaining Gilded Night screen redesigns/shared-component migration beyond Staff & Credits were not started (out of Phase 3G scope).

---

## 17. Final diff summary

At validation close, modified tracked files cover only `CreditsScreen.kt`, `Skeletons.kt`, `PROGRESS.md` and `docs/GILDED_NIGHT_DESIGN_SYSTEM.md`, with the new Phase 3G files staged in the same commit:

| Tracked file | Insertions | Deletions |
| --- | ---: | ---: |
| `app/src/main/java/app/anibasic/android/ui/screens/details/CreditsScreen.kt` | 724 | 634 |
| `app/src/main/java/app/anibasic/android/ui/components/Skeletons.kt` | 79 | 0 |
| `PROGRESS.md` | 24 | 1 |
| `docs/GILDED_NIGHT_DESIGN_SYSTEM.md` | 25 | 5 |

New untracked Phase 3G files (not counted in the tracked stat):

- `app/src/main/java/app/anibasic/android/ui/screens/details/CreditsPresentation.kt` (339 lines)
- `app/src/test/java/app/anibasic/android/ui/screens/details/CreditsPresentationTest.kt` (330 lines, 12 tests)
- `PHASE_3G_VALIDATION.md` (this file)

Exact staged Phase 3G files for the checkpoint commit: the four modified files above plus `CreditsPresentation.kt`, `CreditsPresentationTest.kt` and `PHASE_3G_VALIDATION.md`.

Pre-existing untracked files/folders (including `.impeccable/`, `.opencode/`, root docs, `artifacts/`, `uploads/` and all `releases/v2.*`) remain untouched. Only the verified Phase 3G files were staged (never `git add -A`); no push, amend, reset, clean, stash, version bump or release export was performed.

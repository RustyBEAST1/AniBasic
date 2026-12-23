# UI Components

Reusable components in `ui/components/`, `ui/theme/` and `ui/navigation/`:

**`AniComponents.kt`**
- `AniBackground(modifier, glowColor, artworkUrl, content)` - full-screen ink canvas that hosts the shared blurred `CinematicBackdrop` (explicit artwork or the URL inherited from `BackdropMemory`), an optional ambient glow (disabled in Minimal style, off in Solid/backdropAlpha 0 modes) and the foreground `content` drawn sharp above it.
- `AniDivider` - hairline divider using `outlineVariant`.
- `BetterPosterImage` / `RemoteArtwork(url, modifier, contentDescription, contentScale, sizePx, markSize)` - artwork loaders with invisible fallbacks (`artwork_fallback`). When the appearance preference `posterDisplay == PosterDisplay.TEXT` (the default) and artwork is missing or has failed to load, `BetterPosterImage` draws a quiet typographic tile (initial + title) instead of a broken frame; `ARTWORK` switches the fallback back to the emblem artwork. Loaded posters resolve through BetterPoster first. While a poster is resolving or loading, and while `RemoteArtwork` loads non-poster art (trailer preview, related-anime cards, credit avatars/portraits, banners), a shimmer-backed `SkeletonTile` is drawn over the area. `RemoteArtwork` uses a remembered `ImageRequest` with `sizePx` downsampling and falls back to `artwork_fallback` on error.
- `AniPoster(anime, onClick, modifier, width, aspectRatio, badge, isFavourite, showTitle, rank, trackingStatus)` - centralized poster card (`MaterialTheme.shapes.medium` card shape, hairline border overlay, rating badge, favourite marker, progress overlay, press-scale interaction). Aspect ratio and width respect appearance settings. `trackingStatus`, when non-null from a real library entry, draws a compact `StatusBadge`; callers pass `null` for untracked recommendations.
- `RatingBadge`, `StatusPill`, `AniProgressBar` - semantic rating, tracking status and progress indicators. `StatusPill` is the adaptive theme-aware inline status label; `StatusBadge` is the compact on-artwork badge.
- `SectionHeading(title, eyebrow, subtitle, actionLabel, onAction)` - Poppins display heading with a short primary-to-transparent gradient underline, optional eyebrow, subtitle and a trailing gradient pill action with `pressScale`.
- `AniPill(label, selected, onClick)` - selectable filter/category chip with role `Tab` and selected semantics; selected chips fill with `LocalAniGradients.selectedNav`, unselected chips use a floating `surfaces.card` surface with hairline border.
- `AniPrimaryButton`, `AniTonalButton`, `AniIconButton` - `AniPrimaryButton` has a 50dp minimum height, `gradients.primary` fill, 16% white border and `pressScale(0.97)`; `AniTonalButton` is a floating translucent surface with border; `AniIconButton` is filled with `gradients.selectedNav` when `filled = true` and a floating `surfaces.floatingBar` surface with border otherwise. Pill and icon buttons round with `AniShapes.pill`.
- `EmptyStateView`, `ErrorStateView` - friendly empty and retryable error states using the emblem, wrapped in their own floating panel (`aniSurface(shape = MaterialTheme.shapes.large, elevated = true)`). Callers pass horizontal 20dp padding so the panel sits on the same screen margins as other floating panels (Search, Calendar, Activity and the others were updated).
- `AniCard` - floating translucent surface container (`aniSurface(shape, elevated, contentPadding)`).
- Screen header panels - top-level screens (Library, Calendar, Activity, Profile) and full-screen top bars (Collections, Collection detail, Recommendations, Browse, Notifications, Profile edit, Settings, Appearance) are floating `aniSurface(shape = MaterialTheme.shapes.large, elevated = true)` panels with letter-spaced eyebrow labels and Poppins `displayMedium` titles; the Library header additionally carries stat chips and the gradient collections shortcut.
- Helpers: `gridCellsFor(appearance, dims)`, `Anime.metaLine()`, `formatRating(rating)`, `String?.asSynopsis()` (delegates to `SynopsisParser.plainText`).
- `statusColor(status, isDark = true)` / `adaptiveStatusColor(status)` - status palette selection (see `DESIGN_SYSTEM.md`).

**`BackdropMath.kt` + `CinematicBackdrop.kt`** (added in 1.4.0)
- `BackdropMath` - pure-Kotlin backdrop math: `targetSize(srcWidth, srcHeight, maxWidth = 64, maxHeight = 96)` preserves aspect, never upscales and clamps extreme ratios to 1px (null for invalid input); `blurArgb(pixels, width, height, radius = 7, passes = 2)` is a separable box blur with clamped edges that also blurs alpha.
- `BackdropMemory` - holds the most recent focused artwork URL (`remember(url)`, `url`), updated by Discover (hero page focus), Details (poster), Library (first item) and Profile (banner/avatar).
- `BackdropCache` (internal) - 10-entry `LruCache<String, ImageBitmap>` of finished blurred backdrops.
- `loadBlurredBackdrop(context, url)` / `blurBitmapForBackdrop(source)` (internal) - Coil request at 64x96 with `allowHardware(false)` on `Dispatchers.IO`, downsample, blur and cache.
- `CinematicBackdrop(modifier, artworkUrl, glowColor)` - draws radial ambient glow, the cross-faded blurred artwork stretched full screen, the `backdropScrim` gradient and a bottom-right accent wash (or a quiet ink wash before artwork is ready). It draws nothing beyond the glow when `backdropAlpha <= 0` (Minimal/Solid).

**`AniBasicLogo.kt`**
- `AniBasicEmblem` - porcelain "A" with ember sun, drawn in Compose Canvas.
- `AniBasicWordmark` - emblem + "AniBasic" in the display face.

**`CinematicLaunch.kt`** (added in 1.3.0; replaced the deleted `AniCat.kt`; no mascots or bitmaps; the `InlineLoader` spinner was removed in 1.4.0)
- `LaunchGate.consume()` / `LaunchGate.resetForTests()` - process-wide one-shot gate used by `AniBasicNav.kt`, so the launch reveal plays once per cold start and never on rotation, back navigation or tab changes.
- `CinematicLaunchOverlay(onFinished, modifier)` - the opening reveal: deep charcoal, a warm ember radial light, a thin streak across the frame, the emblem and wordmark rising into view, then a dissolve into Discover. One `Animatable` progress drives it (1.65 s plus a 140 ms hold). Reduced motion shows a 320 ms still title card with no streak or movement. It is drawn over the already-composing `NavHost`, so data loading and navigation start underneath.
- `SkeletonTile(modifier, shape, markSize = 24.dp)` - shimmer-backed artwork/skeleton placeholder used by `BetterPosterImage`, `RemoteArtwork` and `Skeletons.kt`. It reads the nearest `SkeletonShimmer` sweep (or one fallback bone clock when used outside a `SkeletonShimmer`) and stops under reduced motion. `markSize` is kept for call-site compatibility.

**`Phase3Common.kt`** (shared by the Phase 3 screens)
- `phase3FieldColors()` (`@Composable`, internal) - Ink & Ember `OutlinedTextFieldDefaults.colors()` shared by the collection, profile and other editor forms.
- `Phase3NoticeCard(label, text, modifier, onDismiss)` - small labelled status/message card with an optional Dismiss action, used for result messages on Calendar, Recommendations, Collections, Notification settings and Profile edit.
- `AccentColorPicker(selected, onSelect, modifier)` - two rows of circular accent swatches drawn from `Phase3AccentPalette`, with selection border and button semantics; used by collection editors and the profile editor.

**`Phase3Accents.kt`** (`ui/theme/`)
- `Phase3AccentPalette` - nine opaque ARGB accent colours (ember, gold, stone, clay, sage, teal, blue, violet, rose) offered for custom collections and the profile header. These are content accents; the app-wide theme accent still comes from Appearance.

**`SynopsisParser.kt`**
- `SynopsisParser.parse(raw)` -> `List<SynopsisBlock>`, each a list of `SynopsisSegment(text, bold, italic)`. Recognises `<br>`, `<p>`, block boundaries as paragraphs, `<b>/<strong>/<i>/<em>` as styled runs, strips other tags and resolves named/decimal/hex entities; author-written "BR" text is untouched.
- `SynopsisParser.plainText(raw)` / `String?.asSynopsis()` - single plain-text version for meta lines and previews.

**`CreditInfoSheet.kt`** (details package, reusable sheet)
- `CreditInfo(name, role, imageUrl, description, otherWorks, sourceUrl, sourceLabel, kind, remoteId)` + `CreditInfoSheet(info, profileState = CreditProfileUiState(), onDismiss, onOpenUrl, onRetryProfile = {}, onOpenWork = null, onOpenCharacter = null)` - bottom sheet with portrait (`RemoteArtwork` 160x160), name, role/kind label, occupation chips from the profile, the local summary until the provider description arrives, then **ABOUT - PROVIDER PROFILE** (cleaned description); while loading a `CreditProfileSkeleton` (heading bone, three text bones and poster bones shaped like the profile block), on failure "Couldn't load the provider profile: <message>" with a **Try again** button; **TOP WORKS - MOST POPULAR ON ANILIST** horizontal rail of `CreditWorkCard`s (104 dp wide, 0.70 ratio, `RemoteArtwork` 240x340, score badge only when the provider supplies one, tap opens the title in-app); **CHARACTERS VOICED - ANILIST FAVOURITES ORDER** row of `CreditCharacterChip`s (30 dp avatar) for staff; **ALSO CREDITED ON THIS TITLE** from the local extras; and an optional button to the provider's public profile search. Credits without `kind`/`remoteId` (older cached extras) show only the local summary. `CreditProfileUiState(kind, remoteId, isLoading, profile, errorMessage)` lives in `AnimeDetailsViewModel`; profiles are cached per session only (max 24).

**`Skeletons.kt`** (all respect reduced motion)
- `SkeletonShimmer(content)` + `LocalSkeletonSweep` - one shared `rememberInfiniteTransition` per skeleton screen; nested skeletons reuse it and reduced motion starts no clock.
- `SkeletonBone(modifier, shape)` - draws a `surfaceVariant` base with a faint `onSurface` sweep and reads the sweep inside `drawBehind` (draw-phase read only, no recomposition); falls back to a private clock when used outside a `SkeletonShimmer`; renders as a flat tonal block under reduced motion.
- `PosterCardSkeleton`, `PosterRailSkeleton`, `SectionHeadingSkeleton`, `DiscoverSkeleton`, `SearchSkeleton`, `LibrarySkeleton`, `GridSkeleton`, `ListRowsSkeleton`, `DetailsSkeleton`, `CalendarSkeleton`, `ActivitySkeleton`, `ProfileSkeleton` - each container wraps its bones in `SkeletonShimmer`; image tiles use `SkeletonTile`. `SearchSkeleton`, `LibrarySkeleton` and `CalendarSkeleton` were added in 1.4.0, and `InlineLoader` was removed.

**Details building blocks** (`private` in `AnimeDetailsScreen.kt`)
- `TrailerSection(trailer, onPlay)`, `RelatedCard(related, enabled, onClick)`, `CreditsSection`, `CreditRow`, `CreditAvatar`, `CharacterCreditCard`, `EpisodeNumberField(current, total, onCommit)`, `StatusChoicePill`, `FactsCard`, `ControlDeck`, `DetailsHero`. In 1.4.0 the status sheet rows, credit rows, related cards, character cards and VA rows became floating `aniSurface` items with `Role.Button`; the trailer card uses `MaterialTheme.shapes.medium`; the status sheet uses `AniShapes.sheet`; dialogs use `MaterialTheme.shapes.extraLarge`; the related-anime loading row is a three-card rail of poster-shaped `SkeletonBone`s inside one `SkeletonShimmer`.

**Search building blocks** (`private` in `SearchScreen.kt`)
- `SearchField` (54dp, `AniRadius.control`, focus-tracked 1.5dp primary border), `ActiveFilterSummary(filters, onClearAll)`, `ChipSection`, `FilterSheet(initial, genres, provider, onApply, onReset, onDismiss)` (bottom sheet with `AniShapes.sheet` and `surfaceContainerHigh`), `SearchResultRow` (floating translucent row with a 72x102 poster), `ResultsFooter(page, hasNextPage, isLoading, errorMessage, onLoadMore)` (a pill-shaped `SkeletonBone` in the footer while loading), `SearchingBlock(provider, query, hasFilters)` (caption + `SearchSkeleton`; no spinner).

**Phase 3 screen building blocks** (package-private in the new screen files)
- Calendar: Month / Week / Upcoming views, day cells, event rows, countdown block, title filter pills, schedule-status and hidden-title sections (`CalendarScreen.kt`).
- Recommendations: section headings with subtitle, horizontal pick cards with an explanation line, reaction controls (`Like`, `Dislike`, `Hide`), `Add to Planned`, `Add to collection`, and a collection picker sheet (`RecommendationsScreen.kt`).
- Collections: collection poster cards with cover/first poster and accent stripe, create/edit dialog (`name`, `description`, cover URL, `AccentColorPicker`, public flag), delete confirmation, detail list with reorder/remove and an add-from-library sheet (`CollectionsScreen.kt`, `CollectionDetailScreen.kt`).
- Notifications: permission card, master and category switches, steppers/selectors for lead time and frequency, quiet-hours hours, selected-titles picker, channel list and recent delivery log (`NotificationSettingsScreen.kt`).
- Profile edit: header preview, avatar/banner URL fields, name and bio, favourite anime picker, genre pills, favourite character/studio fields, accent picker, theme/public/visibility switches, stats preview (`ProfileCustomizeScreen.kt`); `ProfileScreen.kt` adds `ProfileIdentityCard` and `ProfileStatsCard`.

**`ui/navigation/AniBasicNav.kt`**
- `Route` sealed definitions: bottom tabs `Discover`, `Search`, `Library`, `Calendar`, `Profile`; full-screen `Activity` (from Profile, keeps the bottom bar), `Recommendations`, `Collections`, `CollectionDetail/{collectionId}`, `Notifications`, `ProfileEdit`, `Details/{animeId}`, `Browse?category={category}`, `Settings`, `Appearance`.
- `AniBottomBar` - floating translucent bar (`aniSurface(shape, floating = true)`) whose selected tab gets an animated gradient pill (`gradients.selectedNav` via `animateFloatAsState` alpha + `animateColorAsState` content tint, 220 ms scaled by `AppMotion.duration`, 0 ms under reduced motion) with a soft inner highlight stroke; rounds with `AniShapes.nav` (Floating Pill / Compact Icons) or 24dp (Docked Bar); tab min height 50dp (46dp compact), Poppins SemiBold label for the selected tab, onPrimary content when selected and onSurfaceVariant otherwise; honours `NavBarStyle` and `showNavLabels`; outer padding keeps clear of screen edges and the system navigation bar, and `AppDimensions.bottomBarClearance` is 126dp so content scrolls clear of the bar. `AniBasicAppShell` (hosts the one-shot `CinematicLaunchOverlay` gated by `LaunchGate`; `Activity` keeps the bottom bar because it has no back affordance of its own, and no tab is highlighted while it is open since Activity is no longer a tab).

**Settings building blocks** (`internal` in `SettingsScreen.kt`, reused by `AppearanceScreen.kt`)
- `SectionLabel`, `SettingsCard`, `SettingLinkRow`, `ToggleRow`.

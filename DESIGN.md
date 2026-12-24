---
name: AniBasic 2.0
description: Anime tracker with a Midnight Glass interface — deep navy canvas, frosted blue-grey glass and restrained cyan accents.
colors:
  background: "#101722"
  background-secondary: "#172332"
  elevated: "#1C2B3B"
  elevated-high: "#203246"
  primary-cyan: "#45C5E3"
  secondary-cyan: "#66D7EB"
  cyan-deep: "#127C96"
  text-primary: "#F3F6FA"
  text-secondary: "#AAB7C7"
  text-muted: "#78899B"
  border: "rgba(155,181,204,0.30)"
  success: "#42C99A"
  warning: "#E9B45F"
  error: "#F07178"
  cta-ink: "#08161D"
  glass-card-dark: "rgba(23,35,50,0.80)"
  glass-elevated-dark: "rgba(28,43,59,0.85)"
  glass-bar-dark: "rgba(16,23,34,0.86)"
  overlay-on-art: "#F3F6FA"
  overlay-scrim: "#080B12"
typography:
  screen-title:
    fontFamily: "Roboto"
    fontSize: "29sp"
    fontWeight: 600
    lineHeight: "35sp"
  section-heading:
    fontFamily: "Roboto"
    fontSize: "18sp"
    fontWeight: 600
    lineHeight: "24sp"
  card-title:
    fontFamily: "Roboto"
    fontSize: "15sp"
    fontWeight: 600
    lineHeight: "21sp"
  body:
    fontFamily: "Roboto"
    fontSize: "14sp"
    fontWeight: 400
    lineHeight: "20sp"
  supporting:
    fontFamily: "Roboto"
    fontSize: "12sp"
    fontWeight: 400
    lineHeight: "17sp"
  statistic:
    fontFamily: "Roboto"
    fontSize: "24sp"
    fontWeight: 600
    lineHeight: "30sp"
  nav-label:
    fontFamily: "Roboto"
    fontSize: "11sp"
    fontWeight: 500
    lineHeight: "13sp"
rounded:
  tiny: "6dp"
  compact: "12dp"
  control: "16dp"
  card: "20dp"
  panel: "24dp"
  sheet: "28dp"
  pill: "50%"
spacing:
  xs: "4dp"
  sm: "8dp"
  md: "14dp"
  lg: "20dp"
  xl: "28dp"
  screen: "20dp"
  section: "20dp"
components:
  glass-surface:
    backgroundColor: "{colors.elevated}"
    textColor: "{colors.text-primary}"
    rounded: "{rounded.card}"
    padding: "16dp"
  glass-navigation:
    backgroundColor: "{colors.background}"
    textColor: "{colors.text-primary}"
    rounded: "{rounded.panel}"
    padding: "7dp"
  button-primary:
    backgroundColor: "{colors.primary-cyan}"
    textColor: "{colors.cta-ink}"
    rounded: "{rounded.pill}"
    height: "50dp"
  filter-chip-selected:
    backgroundColor: "rgba(69,197,227,0.16)"
    textColor: "{colors.primary-cyan}"
    rounded: "{rounded.pill}"
    height: "48dp"
  field:
    backgroundColor: "{colors.background-secondary}"
    textColor: "{colors.text-primary}"
    rounded: "{rounded.card}"
    height: "56dp"
---

# AniBasic Design System — Midnight Glass

## Overview

AniBasic's visual world is **Midnight Glass**: a deep navy canvas (`#101722`) with a soft ambient
blue-grey field, frosted blue-grey glass surfaces, fine silver-blue borders and restrained cyan
accents. It replaces the earlier Silver Chrome / Liquid Glass direction with a calmer, more
information-dense language modelled on premium mobile trackers: compact cards, clear hierarchy,
structured statistics and minimal glow. Every surface — cards, chips, buttons, inputs, the floating
bottom navigation and sheet chrome — belongs to one glass family. Cyan is reserved for active
navigation, selected filters, progress, key actions and selected dates.

Colour is organised into **color worlds** (`anibasic.android.ui.theme.ColorWorlds`). **Midnight**
(`#45C5E3` dark / `#127C96` light) is the first-boot default and maps to the authored
`midnightDark` / `midnightLight` worlds. The six V8 worlds — Silver, Red, Yellow, Brown, Gold and
Emerald — remain selectable for existing preferences, along with legacy palettes (Crimson, Violet,
Azure, Amber, Rose, Monochrome) and a custom accent, which receive a generated world around their
accent. Status colours carry tracking state only. A fresh install or reset defaults to Midnight;
saved user choices are never overwritten.

## Colors

- **Canvas:** `#101722` background; secondary background `#172332`; elevated surfaces `#1C2B3B`
  and `#203246` (Midnight dark world). Light mode uses cool porcelain tones with a deep cyan
  accent (`#127C96`). **AMOLED** pins the canvas to true black `#000000` with neutral near-black
  surfaces and skips the colour field, glows, pools and artwork backdrop; the active world still
  drives accents and chrome. The full Material `surfaceContainer*` family is pinned to these tones
  so sheets, dialogs and menus never fall back to baseline greys.
- **Text:** primary `#F3F6FA`, secondary `#AAB7C7`, muted `#78899B`. Secondary text is always the
  palette's muted tone, never pure grey.
- **Accents:** primary cyan `#45C5E3`, secondary cyan `#66D7EB`, deep cyan `#127C96`. CTA ink on
  bright accents is deep navy `#08161D` (chosen when the resolved primary's luminance exceeds
  `0.32f`). Accent gradients come only from `LocalAniGradients` (`AniGradientTokens.from(...,
  world)`); `LocalAniWorld` exposes `accent`, `accentSecondary`, `accentDeep`, `ctaInk`, etc.
- **Border:** `#9BB5CC` at low opacity (`0x4D9BB5CC` strong / `0x339BB5CC` subtle dark; glass rim
  fades from a light `#DCE9F5` catch-light to `#9BB5CC` edges with a faint cyan glint).
- **Semantic:** success `#42C99A`, warning `#E9B45F`, error `#F07178`; status tokens Watching,
  Planned, Completed, On Hold and Dropped keep their own hues with adaptive light-theme variants
  via `adaptiveStatusColor`.
- **Over artwork:** fixed tokens `OverlayOnArt` (`#F3F6FA`), `OverlayOnArtStrong` (`#EEF3FA`),
  `OverlayOnArtMuted` (`#DCE5F2`), `OverlayScrim` (`#080B12`) keep hero text legible on posters.

## Typography

One neutral grotesque family across every role: **Roboto** (regular/medium/bold), with the platform
sans as fallback. No proprietary SF Pro font is bundled and Inter is not shipped; the reference's
San Francisco feel is reproduced by tuning weight, size, line height and tight negative tracking on
titles. Scale: screen titles 28–30sp semibold (`headlineLarge` 29sp), section headings 16–18sp
semibold (shared `SectionHeading`/`SectionHeader` 18sp), card titles 15–17sp semibold
(`titleLarge` 17sp, `titleMedium` 15sp), body 14–15sp regular, supporting text 12–13sp,
statistics 22–28sp semibold and navigation labels 11–12sp medium. `AppTypography.from(settings)`
scales every role by the user's font scale and line-height density while Android's system font
scale applies on top. Section headings and screen titles carry `semantics { heading() }`. Do not
put kicker/eyebrow labels above headings — the heading names the section.

## Layout

Spacing comes from `LocalAppSpacing` (`xs` 4, `sm` 8, `md` 14, `lg` 20, `xl` 28;
`screenHorizontal` 20, `sectionGap` 20, `cardGap` 14), with Compact/Comfortable/Spacious presets;
Midnight screens compose on a 4dp/8dp rhythm. Screen content is edge-to-edge: screens handle
`statusBarsPadding()` at the top and leave `LocalAppDimensions.current.bottomBarClearance` at the
bottom for the floating bar. Touch targets are at least 48dp even when the painted control is
smaller. Posters use the user's aspect ratio and width (default 140dp) through `AniPoster`.

## Frosted glass material system

- **Backdrop:** `AppBackground` (delegating to `AniBackground` + `CinematicBackdrop`) draws the
  navy canvas, a soft blue-grey ambient field and a pre-blurred, downsampled artwork bitmap with a
  tonal scrim. Ordinary cards never call `Modifier.blur()`; depth comes from the shared backdrop
  and translucent fills.
- **Glass surfaces (`GlassSurface` / `Modifier.aniSurface`):** translucent blue-grey tonal fill
  (raised readability: glass fill alpha clamps to 0.46..0.96, balanced `0.80f` base, floating bar
  `+0.14f` capped at `0.97f`), a restrained top-left light wash (dark sheen strengths 0.14 / 0.07 /
  0.075), a 1dp silver-blue rim and low ambient shadows (floating 12dp, elevated 6dp, standard
  4dp, flat 2dp; dark ambient 0.34, spot 0.38).
- **Four variants (`GlassVariant`):** `STANDARD` for normal cards and grouped information,
  `ELEVATED` for important cards and floating controls, `NAVIGATION` for the translucent bottom
  bar, and `INTERACTIVE` for buttons, selected filters and active controls (adds a restrained cyan
  edge). Buttons, chips and pill actions use `aniSurface(shadow = false)` so they carry the same
  rim without a shadow per element.
- **Reduced-effects fallback:** `GlassIntensity.SIMPLIFIED`, `AppearanceStyle.MINIMAL` and
  inaccessible/disabled glass preferences automatically fall back to opaque tonal fills with no
  glass wash, sheen or rim lighting; animations respect reduced-motion settings via `AppMotion`
  and `pressScale`.

## Shared components

`ui/components/MidnightGlass.kt` is the shared vocabulary; screens compose these instead of styling
cards, chips, rows and navigation locally:

- `AppBackground` — full-screen canvas + backdrop for every screen.
- `GlassSurface` (with `GlassVariant`) — frosted pane for cards, grouped information and active
  controls.
- `GlassButton` — primary/tonal pill action, 48dp+ target (delegates to `AniPrimaryButton` /
  `AniTonalButton`).
- `GlassIconButton` — circular glass icon action with a 48dp click target (delegates to
  `AniIconButton`).
- `GlassChip` — filter chip; selected = cyan-tinted glass fill (`alpha 0.16`), cyan rim (`0.42`)
  and cyan semibold label; unselected = quiet glass pill; `Role.Tab` + selected semantics.
- `GlassNavigationBar` (with `GlassNavDestination`) — floating translucent bar: outline icons,
  cyan selected icon and label, subtle cyan-tinted active capsule, smooth selection animation,
  48dp targets, caller-supplied safe-area padding.
- `ScreenHeader` — shared title/subtitle/back/trailing header (`AniScreenHeader`); screen titles
  use the 28–30sp semibold role.
- `SectionHeader` — 18sp semibold section title with optional subtitle and see-all action.
- `AnimePoster` — genuine catalogue poster tile with rating, favourite, rank and status badges
  (delegates to `AniPoster`, Coil/AniList artwork only).
- `AnimeListItem` — dense library/search row: 74×108dp poster, title, rating, status pill, meta
  line, progress bar and 48dp log action.
- `RatingBadge` — dark frosted rating pill (`#0B111A` @0.72) with a silver-blue rim and 10-scale
  rating text.
- `EpisodeProgressBar` — cyan progress bar for episode/completion progress (delegates to
  `AniProgressBar`).
- `StatCard` — compact statistic tile: value, label and optional accent icon (delegates to
  `AniStatTile`).
- `EmptyState`, `LoadingState`, `ErrorState` — shared empty, shimmer-loading and retry states
  (delegating to `EmptyStateView`, the skeleton shimmer and `ErrorStateView`).
- `LogEpisodeButton` — 48dp cyan-tinted pill that logs the next episode (`+1`).

Existing `AniComponents` / `EditorialComponents` primitives are restyled in place: `RatingBadge`,
`SectionHeading` (18sp semibold), `AniPill` (selected filters as cyan-tinted glass, not a solid CTA
gradient), `AniStatTile`, `AniScreenHeader`, `AniCard`, `AniPrimaryButton`, `AniTonalButton`,
`AniIconButton`, `AniPoster`, `StatusPill`, `adaptiveStatusColor`, `AniBasicEmblem` and
`AniBasicWordmark`.

## Screens & navigation

- **Navigation:** `AniBasicAppShell` renders a shared floating glass bar with five destinations —
  Discover, Search, Library, Calendar, Profile — using `Icons.Outlined.*`, cyan selected state,
  labels, safe-area handling and the existing `NavHost` architecture. `AniBottomBar` is a thin
  wrapper around `GlassNavigationBar` that keeps the `NavBarStyle` pill/docked/compact variants.
- **Discover:** `ScreenHeader` ("Discover", subtitle, provider chip, refresh action), weekly pulse
  card with 7-day activity chart, streak and quick "Log +1" action, Spotlight hero (artwork, title,
  rating, format/year, genres line, 2-line synopsis, tracking progress), Up Next cards, seasonal
  strip, trending shelf with `RatingBadge`, personal summary (titles tracked, episodes logged,
  watch time, watching — computed from real library/activity data) and shared loading/empty/error
  states. No streaming or watch-now entry points.
- **Library:** `ScreenHeader` with tracked/watching/completed counts and grid/list toggle, 3-up
  `StatCard` summary, status filter pills, search field, favourites + sort controls, Collections
  shortcut, and `AnimeListItem` rows with poster, title, progress, rating and 48dp +1 action; grid
  mode keeps `AniPoster` cells.
- **Calendar:** "Calendar" header with a `Release schedule · N titles airing this season` subtitle,
  trailing season dropdown chip (`Season: <label>`) and notifications action; controls row with
  mode pills, title filter dropdown and refresh; week mode with a glass 7-day strip (selected day
  solid cyan, today labelled "TODAY"), "Airing Today (EEEE, MMM d)" / "Airing Tomorrow" day
  headings with plain title counts, per-event time labels ("09:30 AM · In 30 mins", "Airing
  today", "Scheduled", "Aired"), glass event cards (poster, title, `Episode N · ★ rating` line,
  format/time meta, `StatusPill(WATCHING)`, hide action at 48dp), and a collapsed "Airing
  Tomorrow" preview card with up to three posters that opens that day; month and upcoming modes,
  filters and the unavailable/hidden/empty states preserved.
- **Search:** "Search" header, 56dp frosted search field with search/filter actions, always-visible
  genre/format quick filters (All, Action, Romance, Drama, Sci-Fi, Comedy, Fantasy, Movies), catalog
  selector, AniList browse categories (Top rated, Seasonal airing, Popular movies, Upcoming
  titles), recent searches with per-entry remove and clear, suggestions, and real catalogue results
  with `RatingBadge`/`StatusPill`. No fake trending searches.
- **Profile:** `ScreenHeader` ("Profile", subtitle, pencil/Appearance and gear/Settings icon
  actions), compact horizontal identity card (avatar, name, provider-connected pill, Joined month,
  bio/tags), "Your episode history." heading with ELEVATED summary card (circular `ProgressRing`
  "Overall", Episodes/Hours/Completed metrics, tracked/streak line computed from real activity),
  2×2 stat tiles (Titles, Episodes, Completed, Watching), 3-across Avg rating / Watch time / Day
  streak row, busiest year / collections row, "Where your titles sit" status segmented bar with
  `adaptiveStatusColor` legend, "Genres you gravitate to" top-5 bars, favourites poster rail,
  connected accounts, sync/conflict/history actions and footer.
- **Details:** full-bleed hero artwork with scrim, circular back button, neutral `Anime · AniList`
  kicker, title/alt title, frosted dark neutral fact chips (star rating neutral), brand CTA with
  tonal dark glass Planning button; "The story" with Read more; Trailer 16:9 rounded preview with
  dark overlay and play circle; Related cards with relation pill, title, meta and muted star
  rating; Credits as "Authors & original creators" glass capsule rows (avatar, name, role,
  open-in-new), studio pills, and "Characters & voice actors" cards with inset VA rows.
- **Other routes** (Collections, Recommendations, Settings, Appearance, Activity, Browse,
  Notifications, Profile customize) inherit the Midnight Glass theme tokens and shared primitives;
  alert dialogs, sheets and menus use the pinned surface roles, `AniShapes.sheet` and
  `phase3FieldColors()` / `settingsFieldColors()`.

## Artwork

All production posters, banners and backdrops use genuine catalogue artwork from the supported
providers (AniList and Kitsu where integrated), loaded through Coil with cached AniList poster
resolution and error fallbacks. No generated or AI substitute posters, placeholder art, fake demo
data or example statistics are used.

## Do's and Don'ts

- Do compose new surfaces from `GlassSurface` and the shared Midnight Glass components; do not
  hand-roll `.background(surfaces.card).border(...)` panes or separate per-screen chip/button
  styles.
- Do keep glass as the app's material language over the blurred backdrop; don't stack glass on
  glass as decoration, apply `Modifier.blur()` to ordinary cards, or put glass over poster artwork
  itself.
- Do use cyan only for active navigation, selected filters, progress, key actions and selected
  dates; keep everything else blue-grey and neutral.
- Do use 48dp minimum touch targets, content descriptions, heading semantics, reduced-motion-aware
  animation and readable text contrast over translucent backgrounds.
- Do use a 4dp/8dp spacing rhythm, consistent corner radii and 1dp low-opacity silver-blue borders.
- Don't add excessive glow, purple/pink gradients, thick white borders, heavy shadows on every
  card, low-contrast text, kicker/eyebrow labels above headings, gradient text, unicode-glyph
  icons, one-sided accent bars on cards, hard offset shadows or nested cards.
- Don't add streaming, video playback or watch-now functionality; AniBasic is strictly an anime
  tracker.
- Don't use fabricated demo values, fake "trending" lists or example statistics; derive every
  number from stored library, activity and schedule data.
- Don't introduce raw hex colours in screens; extend the tokens in `theme/Color.kt`,
  `theme/ColorWorlds.kt`, `theme/Gradients.kt` and `theme/Surfaces.kt` instead.
- Don't show factual copy changes, remove actions/information, change database schemas or add
  dependencies without owner approval.

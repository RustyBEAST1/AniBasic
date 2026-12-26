---
name: AniBasic 2.0
description: Anime tracker with a Smoked Liquid Glass × Material 3 Expressive interface — deep navy canvas, smoked adaptive glass and restrained warm gold accents.
colors:
  background: "#080D14"
  background-secondary: "#101925"
  elevated: "#172433"
  primary-gold: "#F2CE7A"
  secondary-gold: "#E8C77E"
  gold-deep: "#8E6B2D"
  text-primary: "#F3F5F7"
  text-secondary: "#AAB5C2"
  border: "rgba(82,97,113,0.30)"
  success: "#42C99A"
  warning: "#E9B45F"
  error: "#F07178"
  cta-ink: "#1A1408"
  glass-card-dark: "rgba(23,36,51,0.80)"
  glass-elevated-dark: "rgba(27,42,59,0.85)"
  glass-bar-dark: "rgba(12,20,30,0.86)"
  overlay-on-art: "#F7F1E3"
  overlay-scrim: "#080D14"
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
    backgroundColor: "{colors.primary-gold}"
    textColor: "{colors.cta-ink}"
    rounded: "{rounded.pill}"
    height: "50dp"
  filter-chip-selected:
    backgroundColor: "{colors.primary-gold}"
    textColor: "{colors.cta-ink}"
    rounded: "{rounded.compact}"
    height: "48dp"
  field:
    backgroundColor: "{colors.background-secondary}"
    textColor: "{colors.text-primary}"
    rounded: "{rounded.card}"
    height: "56dp"
---

# AniBasic Design System — Smoked Gold

## Overview

AniBasic's visual world is **Smoked Gold** (Smoked Liquid Glass × Material 3 Expressive · Warm
Gold Edition): a deep navy canvas (`#080D14`) with an adaptive smoked-glass surface (`#172433`),
fine slate borders and restrained warm-gold accents (`#F2CE7A`). Liquid Glass is a layered
material built from a translucent fill, tonal gradient, rim highlight, top sheen, soft shadow and
selective glazing — it appears only on floating chrome (bottom nav, toolbars, search/filter
controls, selected controls, sheets and feature cards), never on every list row. Gold is a
restrained accent for active navigation, selected controls, progress and key actions; it is never
the only signal of a state.

Colour is organised into **color worlds** (`anibasic.android.ui.theme.ColorWorlds`). The
first-boot default world safely reuses the authored `midnightDark` / `midnightLight` slots now
re-authored as Smoked Gold, and `AccentPalette.MIDNIGHT` is labelled "Smoked Gold", so existing
default users automatically receive the gold theme with no preference migration. Other legacy
worlds and the custom accent remain selectable and stored choices are never overwritten.

## Colors

- **Canvas:** `#080D14` background; secondary `#101925`; glass surface `#172433` (adaptive dark
  world) and `#1B2A3B` elevated. Light mode uses warm ivory/porcelain tones with a deep gold
  (`#8E6B2D`) accent. **AMOLED** pins the canvas to true black with neutral near-black surfaces.
- **Text:** primary `#F3F5F7`, secondary `#AAB5C2`; secondary text is always the muted palette
  tone, never pure grey.
- **Accents:** primary gold `#F2CE7A`, soft gold `#E8C77E`, deep gold `#8E6B2D`. CTA ink on bright
  accents is deep ink `#1A1408` (chosen when primary luminance exceeds `0.32f`). Gradients come
  only from `LocalAniGradients` (`AniGradientTokens.from(..., world)`); `LocalAniWorld` exposes
  `accent`, `accentSecondary`, `accentDeep`, `ctaInk`.
- **Border/divider:** slate `#526171` at low opacity (`0x40526171` card, `0x66526171` floating);
  glass rims use warm champagne highlights with a soft gold catch-light.
- **Semantic:** success, warning and error tokens keep their own hues with adaptive light-theme
  variants via `adaptiveStatusColor`; status tokens Watching, Planned, Completed, On Hold and
  Dropped stay colour + label/texture, so gold is never the sole status signal.
- **Over artwork:** warm fixed tokens `OverlayOnArtStrong` (`#FFF9EC`), `OverlayOnArt`
  (`#F7F1E3`), `OverlayOnArtMuted` (`#E9E0CC`) and `OverlayScrim` (`#080D14`).

## Typography

Roboto (regular/medium/bold) with platform sans fallback. Screen titles 28–30sp semibold
(`headlineLarge` 29sp), section headings 16–18sp semibold, card titles 15–17sp semibold, body
14–15sp regular, supporting 12–13sp, statistics 22–28sp semibold, nav labels 11–12sp medium.
`AppTypography.from(settings)` applies user font scale and line-height density on top of system
font scaling. Section headings and screen titles carry `semantics { heading() }`.

## Layout

Spacing from `LocalAppSpacing` (4/8/14/20/28dp; screen 20dp) with Compact/Comfortable/Spacious
presets on a 4dp/8dp rhythm. Screens are edge-to-edge with `statusBarsPadding()` and
`LocalAppDimensions.current.bottomBarClearance` for the floating bar. Touch targets are at least
48dp. Chips, segments, tags and status choices use rectangular `AniRadius.compact` (12dp); cards
20dp, panels 24dp, sheets 28dp, CTAs and icon buttons pill/circular. Selected chips/segments use a
solid gold fill with `onPrimary` ink.

## Liquid Glass material system

- **Backdrop:** `AppBackground` (`AniBackground` + `CinematicBackdrop`) draws the navy canvas, a
  soft ambient field and a pre-blurred downsampled artwork bitmap under a tonal scrim. No
  `Modifier.blur()` on ordinary cards.
- **Glass surfaces (`GlassSurface` / `Modifier.aniSurface`):** translucent smoked fill, top-left
  light wash, 1dp warm rim and low ambient shadows. Variants: `STANDARD`, `ELEVATED`,
  `NAVIGATION`, `INTERACTIVE`.
- **Reduced-effects fallback:** `GlassIntensity.SIMPLIFIED`, `AppearanceStyle.MINIMAL` and
  disabled glass preferences fall back to opaque tonal fills with no wash/sheen/rim; motion
  collapses via `AppMotion`, `rememberReducedMotion()` and `pressScale` (nav selection uses a
  gentle spring, snapping under reduced motion).
- **Motion:** short consistent transitions (synopsis expand 240ms tween, skipped under reduced
  motion), gentle spring nav capsule, press scale feedback; no constant pulsing, bouncing or
  heavy animated blur.

## Shared components

`ui/components/MidnightGlass.kt` is the shared vocabulary (name retained for compatibility):

- `AppBackground`, `GlassSurface`/`GlassVariant`, `GlassButton`, `GlassIconButton`.
- `GlassChip` — compact rectangular chip; selected = solid gold fill + ink.
- `GlassSegmentedControl` / `GlassSegment` — rectangular segmented control (weighted or
  horizontally scrollable) with selected gold fill, optional count badge, 48dp targets and
  `selected` semantics.
- `GlassTagChip` / `GlassTagGroup` — nested rectangular tag panel (title/subtitle/action) used
  for Details tags and Search suggestions/genres; hidden when empty.
- `GlassNavigationBar` — floating smoked-glass bar with outline icons, gold selected capsule
  (spring fill, ink content), safe-area padding and preserved routes/back stack.
- `ScoreBlock` — compact numeric score + label (no invented stats).
- `ScreenHeader` (`AniScreenHeader`), `SectionHeader`, `AnimePoster` (`AniPoster`),
  `AnimeListItem`, `RatingBadge`, `EpisodeProgressBar`, `StatCard` (`AniStatTile`), `EmptyState`,
  `LoadingState`, `ErrorState`, `LogEpisodeButton`.

`AniComponents` / `EditorialComponents` primitives restyled in place: `AniPill` (rectangular,
selected gold fill + ink, `Role.Tab` + selected semantics), `StatusPill` (rectangular,
colour + label), `AniMetaChip` (rectangular), `RatingBadge`, `SectionHeading`, `AniStatTile`,
`AniActionRow`, `AniCard`, `AniPrimaryButton`, `AniTonalButton`, `AniIconButton`, `AniPoster`,
`adaptiveStatusColor`, `AniBasicEmblem`, `AniBasicWordmark`.

## Screens & navigation

- **Navigation:** `AniBasicAppShell` floating glass bar with Discover, Search, Library, Calendar
  and Profile using outline/rounded icons, gold selected capsule, labels, safe-area handling and
  the existing `NavHost`; `AniBottomBar` keeps `NavBarStyle` variants.
- **Discover:** header with provider chip/refresh, weekly pulse + streak, Spotlight hero with
  warm scrim overlays, Up Next, seasonal strip, trending shelf with `RatingBadge`, real personal
  summary and loading/empty/error states.
- **Search:** prominent search field, provider `GlassSegmentedControl`, compact 2×2 browse
  category grid, recent searches, suggestions and nested rectangular genre groups via
  `GlassTagGroup`, filter sheet, lazy paginated results; no fake trending.
- **Library:** header + stats, status `GlassSegmentedControl` with counts, favourites `GlassChip`,
  sort menu, in-progress feature card (poster, title, status, progress, next episode, +1) in list
  view, `AnimeListItem` rows/grid cells and distinct Collections shortcut; sorts/filters/delete/
  progress preserved.
- **Calendar:** title + season chip + notifications, mode `GlassSegmentedControl` + refresh,
  restrained "Up next" card (`NextAiringCard`, poster/title/episode/time/countdown from real
  `nextEvent`), week/day selector with solid gold selected state, month/week/upcoming modes,
  real local-zone times (`zone.id` footnote), hide/unhide and offline cache.
- **Profile / Profile customize / Activity / Collections / Collection detail / Recommendations /
  Notifications / Settings / Appearance / Browse:** inherit Smoked Gold tokens and shared
  primitives; AniPill/meta-chip/segmented controls restyled centrally, artwork overlays use warm
  tokens, no dead controls.
- **Details:** full-bleed hero with compact `ScoreBlock` (no invented stats), status choices,
  rectangular synopsis with smooth reduced-motion-aware Read more, **tags below synopsis in a
  nested rectangular `GlassTagGroup`** (no tags in hero), Add to Library primary + Planning
  secondary, trailer/relations/credits/facts/notes preserved with "View all" opening Staff & Credits.
- **Staff & Credits (`credits/{animeId}`):** real-data-only Main Staff / Cast / Production
  segmented categories, role-aware grouped staff, cast cards with language badges for voice
  actors and initials fallback, accurate studio/source labels, `CreditInfoSheet` loading/retry.
- **Other routes** inherit the same tokens; dialogs, sheets and menus use pinned surface roles
  and `AniShapes.sheet`.

## Artwork

All production posters, banners and backdrops use genuine catalogue artwork from supported
providers through Coil with cached AniList poster resolution and error fallbacks. No generated
substitute posters, placeholder art, fake demo data or fabricated statistics.

## Do's and Don'ts

- Do compose new surfaces from `GlassSurface` and shared components; don't hand-roll per-screen
  chip/button styles.
- Do keep glass selective (floating nav, toolbars, search/filter, selected controls, sheets,
  feature cards); don't stack glass decoratively or over poster artwork itself.
- Do use gold only for active navigation, selected controls, progress, key actions and selected
  dates; avoid using gold as the only state signal.
- Do use 48dp targets, content descriptions, heading semantics, reduced-motion-aware motion and
  readable contrast over translucent surfaces.
- Do keep rectangular 12dp chips/segments/tags and low-opacity slate borders.
- Don't add excessive glow, purple/pink gradients, thick borders or heavy shadows.

---
name: AniBasic 2.0
description: Anime tracker with a Liquid Glass interface layered over a Silver Chrome canvas.
colors:
  ink: "#0E1118"
  ink-raised: "#121723"
  ink-panel: "#191F2C"
  ink-elevated: "#262F41"
  porcelain: "#F7FAFF"
  porcelain-soft: "#EEF3FA"
  porcelain-muted: "#B8C2D2"
  paper: "#F5F8FC"
  paper-raised: "#FFFFFF"
  paper-muted: "#5F6B7E"
  silver: "#D2DDEE"
  steel: "#8A99B2"
  ice: "#C4D6F2"
  aurora-blue: "#8FB8F0"
  aurora-steel: "#7C96C4"
  overlay-scrim: "#06080C"
  watching: "#3DDC97"
  planned: "#5AA9FF"
  completed: "#B388FF"
  on-hold: "#F5B04C"
  dropped: "#F26D6D"
  glass-fill-dark: "rgba(255,255,255,0.125)"
  glass-rim-dark: "rgba(250,252,255,0.82)"
typography:
  display:
    fontFamily: "Poppins"
    fontSize: "32sp"
    fontWeight: 700
    lineHeight: "36sp"
  headline:
    fontFamily: "Poppins"
    fontSize: "24sp"
    fontWeight: 600
    lineHeight: "30sp"
  title:
    fontFamily: "Poppins"
    fontSize: "16sp"
    fontWeight: 600
    lineHeight: "22sp"
  body:
    fontFamily: "Roboto"
    fontSize: "14sp"
    fontWeight: 400
    lineHeight: "20sp"
  label:
    fontFamily: "Poppins"
    fontSize: "12sp"
    fontWeight: 600
    lineHeight: "16sp"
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
  glass-card:
    backgroundColor: "{colors.ink-panel}"
    textColor: "{colors.porcelain}"
    rounded: "{rounded.card}"
    padding: "16dp"
  glass-bar:
    backgroundColor: "{colors.ink-raised}"
    textColor: "{colors.porcelain}"
    rounded: "{rounded.panel}"
    padding: "8dp"
  button-primary:
    backgroundColor: "{colors.silver}"
    textColor: "{colors.ink}"
    rounded: "{rounded.pill}"
    height: "50dp"
  button-tonal:
    backgroundColor: "{colors.ink-elevated}"
    textColor: "{colors.porcelain}"
    rounded: "{rounded.pill}"
    height: "50dp"
  chip:
    backgroundColor: "{colors.ink-panel}"
    textColor: "{colors.porcelain}"
    rounded: "{rounded.pill}"
    padding: "10dp"
  field:
    backgroundColor: "{colors.ink-raised}"
    textColor: "{colors.porcelain}"
    rounded: "{rounded.control}"
    height: "54dp"
---

# AniBasic Design System

## Overview

AniBasic's visual world is **Silver Chrome** — a cool, precision chrome finish: a deep blue-black ink
canvas (or cool porcelain paper in light mode), a blurred artwork/ambient backdrop washed with ice
blue, steel and soft platinum bloom, and translucent silver glass panes that catch a top-left
specular light and fade into a bright cool-silver rim. Every surface in the app — cards, chips,
buttons, inputs, the floating bottom navigation and bottom-sheet chrome — belongs to this one
material family. The **Liquid Glass** appearance style is the default; Cinematic (richer artwork
glow, less translucent) and Minimal (flat opaque surfaces, no glass) remain opt-in presets in
Appearance.

Colour is organised into **color worlds** (`anibasic.android.ui.theme.ColorWorlds`). Six authored
worlds come from the V8 design system — **Silver** (`#D2DDEE` dark / `#44536C` light, the
first-boot default), **Red** (`#FF9AA2` / `#C8283E`), **Yellow** (`#FFD964` / `#B87E05`), **Brown**
(`#E8B48A` / `#95562E`), **Gold** (`#F2CE7A` / `#9A7018`) and **Emerald** (`#8CE8B8` / `#1A7A52`).
Each world owns its canvas, text, accents, field pools, glass fill/rim, CTA gradient, dock fill,
glints, shadow and CTA ink, so selecting a colour in Appearance recolours the entire interface —
without changing any layout or component. Legacy palettes (Crimson, Violet, Azure, Amber, Rose,
Monochrome) and the custom colour stay selectable for saved preferences and receive a generated
world around their accent. Status colours carry tracking state only. A fresh install or reset
defaults to Silver; saved user choices are never overwritten.

## Colors

- **Canvas:** taken from the active world's tokens (Silver dark: ink `#0E1118` / surface `#191F2C` /
  variant `#262F41` / elevated `#2A3448` / bar `#121723`; light: paper `#F5F8FC` / surface
  `#FFFFFF` / variant `#E8EEF7` / bar `#F7FAFE`). **AMOLED** pins the canvas to true black
  `#000000` with neutral near-black surfaces (`#07080A` / `#0D0F13` / `#0C1016` / `#141A24` /
  `#080B11`); the cinematic colour field, glows, pools and artwork backdrop are skipped entirely so
  nothing washes over the black, while the selected world still drives accents, buttons and chrome.
  The full Material `surfaceContainer*` family is pinned to these tones so sheets, dialogs and menus
  never fall back to baseline greys.
- **Text:** porcelain `#F7FAFF` primary, `#1B2333`-inverted light side `#151C2A`, muted `#B8C2D2`
  dark / `#5F6B7E` light secondary. Secondary text is always the palette's muted tone, never pure
  grey.
- **Accent:** `MaterialTheme.colorScheme.primary`, resolved from the active world
  (`LocalAniWorld`); `onPrimary` flips automatically for light accents. World-aware surfaces and
  components read `LocalAniWorld` (`accent`, `accentSecondary`, `accentDeep`, `glowWarm`,
  `glowCool`, `ctaInk`, …) rather than hard-coded hues; `AniInk` is `#06080C` and `AniPorcelain`
  is `#F7FAFF`. Accent gradients come only from `LocalAniGradients` (`primary`, `selectedNav`,
  `focus`, `featured`, `glassRim`, `glassFill`, `glassCta`, `glassDockFill`, `glassCtaInk`), which
  `AniGradientTokens.from(..., world)` fills from the active world.
- **Over artwork:** fixed tokens `OverlayOnArt` (`#F7FAFF`), `OverlayOnArtStrong` (`#EEF3FA`),
  `OverlayOnArtMuted` (`#DCE5F2`), `OverlayScrim` (`#080B12`) so hero text stays legible over any
  poster in either theme.
- **Status:** Watching green, Planned blue, Completed purple, On Hold amber, Dropped red; each has
  a darker light-theme variant chosen via `adaptiveStatusColor`.

## Typography

Poppins for display/titles/labels; Roboto for body copy. `AppTypography.from(settings)` scales every
role by the user's font scale and line-height density, and adjusts weights per font preset. Section
headings use `headlineMedium` and are marked with `semantics { heading() }`; screen titles use
`headlineLarge`. Do not put kicker/eyebrow labels above headings — the heading names the section.

## Layout

Spacing comes from `LocalAppSpacing` (`xs` 4, `sm` 8, `md` 14, `lg` 20, `xl` 28; `screenHorizontal`
20, `sectionGap` 20, `cardGap` 14), with Compact/Comfortable/Spacious density presets. Screen
content is edge-to-edge: screens handle `statusBarsPadding()` at the top and leave
`LocalAppDimensions.current.bottomBarClearance` at the bottom for the floating bar. Touch targets are
at least 48dp even when the painted control is smaller. Posters use the user's aspect ratio and width
(default 140dp) through `AniPoster`.

## Elevation & Depth

- **Backdrop:** `AniBackground` + `CinematicBackdrop` draw the canvas, a layered ice-blue halo
  top-left, a platinum/silver bloom top-right, a steel-blue falloff bottom-right and a pre-blurred,
  downsampled artwork bitmap with a tonal scrim. Glass panes are translucent over this blur, so
  depth comes from refraction rather than heavy drop shadows.
- **Glass pane (`Modifier.aniSurface`):** translucent tonal fill, a diagonal `glassFill` light wash
  (top-left bright to bottom-right shaded), a vertical `panelSheen`, a 1dp specular `glassRim`
  border (bright top-left highlight fading into an accent catch-light bottom-right) and a soft shadow
  with offset/ambient/spot colours. `useGlass` is true only for Liquid Glass; Cinematic keeps a
  simpler sheen; Minimal drops glass, sheen and shadows.
- **Glass controls:** intensity (`SIMPLIFIED`/`SUBTLE`/`BALANCED`/`RICH`) sets base translucency,
  the "Floating chrome opacity" slider scales it inside a readable band, and the "Edge highlight" /
  "Depth shadow" toggles map to `glassBorderHighlight` and `depthShadow`.

## Shapes

Five radius roles from `AniRadius`: tiny 6dp, compact 12dp, control 16dp, card 16–24dp (user
preference, default 20dp, Liquid Glass preset 22dp), panel 24dp, sheet 28dp. Pills, chips, buttons
and the floating nav bar are fully rounded (`AniShapes.pill` / `AniShapes.nav`); bottom sheets use
28dp top corners (`AniShapes.sheet`).

## Components

- `AniBackground` — full-screen canvas + backdrop for every screen.
- `AniPoster` / `AniListPosterImage` / `RemoteArtwork` — poster card with rating badge, status badge,
  rank numeral, favourite marker and glass rim; one press target per card.
- `AniCard`, `AniStatTile`, `AniActionRow`, `AniMetaChip`, `SectionHeading` — shared glass containers
  and editorial building blocks. Chips and pill actions use `aniSurface(shadow = false)` so they
  carry the same rim without a shadow per element.
- `AniPrimaryButton` (accent gradient + rim), `AniTonalButton`, `AniIconButton`, `AniPill`
  (selected = accent gradient capsule with specular rim; unselected = glass pill).
- `AniScreenHeader` — shared title/back/trailing header for secondary routes.
- `AniBasicEmblem` / `AniBasicWordmark` — the authored five-petal sakura blossom vector mark paired
  with a plain semibold wordmark; also used by the launch overlay.
- `AniBottomBar` — floating glass capsule (`Floating Pill`, `Docked Bar`, `Compact` styles) with a
  specular-rimmed selected capsule, a soft accent halo behind the active destination, an adaptive
  top-edge wash, 48dp targets and selected-state animation.
- Screen compositions: every tab uses the shared silver bento language — `aniSurface` cards with
  sentence-case `titleMedium`/`titleSmall` semibold headings (never uppercase kickers or leading
  accent bars), muted supporting labels, `AniMetaChip`/`AniPill` chips at 48dp. Discover pairs an
  artwork hero with a weekly pulse, Up next and bento sections; Search leads with a filter sheet and
  sentence-case filter groups; Library shows tracking stats and sort/filter pills with icons instead
  of glyphs; Calendar uses icon chevrons for month/week navigation and neutral status cards; Profile
  summarises identity, tracking stats and sync status; Collections uses tall art covers with an ink
  scrim, title overlay and accent hairline; the launch overlay blooms ice/silver behind the emblem
  and the “Track. Organise. Enjoy.” line.
- Inputs: `phase3FieldColors()` / `settingsFieldColors()` and the Search/Library search fields use
  the glass card fill with a primary focus border. Bottom sheets use `AniShapes.sheet` and the
  pinned `surfaceContainerHigh` tone.
- States: skeletons (`Skeletons.kt`, shared shimmer clock, flat under reduced motion), empty/error
  states (`EmptyStateView`, `ErrorStateView` with a real Material icon), loading spinners in place of
  refresh actions.

## Do's and Don'ts

- Do build new surfaces from `Modifier.aniSurface` and the shared components; do not hand-roll
  `.background(surfaces.card).border(...)` panes.
- Do keep glass as the app's material language, with the blurred backdrop behind it; don't stack
  glass on glass as decoration or put it on poster artwork itself.
- Do use 48dp minimum touch targets, content descriptions, heading semantics and reduced-motion-aware
  animation.
- Don't add kicker/eyebrow labels above headings, gradient text, unicode-glyph icons, one-sided
  accent bars on cards, hard offset shadows, or nested cards.
- Don't introduce raw hex colours in screens; extend the tokens in `theme/Color.kt`,
  `theme/Gradients.kt` and `theme/Surfaces.kt` instead.
- Don't show factual copy changes or remove actions/information without owner approval.

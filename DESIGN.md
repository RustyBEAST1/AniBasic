---
name: AniBasic 2.0
description: Anime tracker with a Liquid Glass interface layered over an Ink & Ember canvas.
colors:
  ink: "#08090C"
  ink-raised: "#101217"
  ink-panel: "#171A21"
  ink-elevated: "#1D212A"
  porcelain: "#F3EEE4"
  porcelain-soft: "#EAE5DC"
  porcelain-muted: "#989EAB"
  paper: "#F2EEE6"
  paper-raised: "#FFFFFF"
  paper-muted: "#5E6370"
  ember: "#F0A94B"
  ember-pressed: "#D99032"
  overlay-scrim: "#0B0C10"
  watching: "#3DDC97"
  planned: "#5AA9FF"
  completed: "#B388FF"
  on-hold: "#F5B04C"
  dropped: "#F26D6D"
  glass-fill-dark: "rgba(255,255,255,0.11)"
  glass-rim-dark: "rgba(255,255,255,0.46)"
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
    backgroundColor: "{colors.ember}"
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

AniBasic's visual world is **Liquid Glass over Ink & Ember**: a deep ink (or warm porcelain paper in
light mode) canvas, a blurred artwork/ambient backdrop, and translucent glass panes that catch a
top-left specular light and fade into a faint accent edge. Every surface in the app — cards, chips,
buttons, inputs, the floating bottom navigation and bottom-sheet chrome — belongs to this one material
family. The **Liquid Glass** appearance style is the default; Cinematic (richer artwork glow, less
translucent) and Minimal (flat opaque surfaces, no glass) remain opt-in presets in Appearance.

The single accent hue (default Ember, with Crimson, Violet, Azure, Emerald and Rose palettes plus a
custom colour) is the only chromatic accent. Status colours carry tracking state only.

## Colors

- **Canvas:** ink `#08090C` / raised `#101217` / panel `#171A21` / elevated `#1D212A` in dark and
  AMOLED; paper `#F2EEE6` / raised `#FFFFFF` in light. The full Material `surfaceContainer*` family
  is pinned to these tones so sheets, dialogs and menus never fall back to baseline purple-greys.
- **Text:** porcelain `#F3EEE4` primary, `#EAE5DC` on surfaces, `#989EAB` secondary in dark;
  `#14151A` / `#1C1D23` / `#5E6370` in light. Secondary text is always the palette's muted tone,
  never pure grey.
- **Accent:** `MaterialTheme.colorScheme.primary`; `onPrimary` flips automatically for light
  accents. Accent gradients come only from `LocalAniGradients` (`primary`, `selectedNav`, `focus`,
  `featured`, `glassRim`, `glassFill`).
- **Over artwork:** fixed tokens `OverlayOnArt`, `OverlayOnArtStrong`, `OverlayOnArtMuted`,
  `OverlayScrim` so hero text stays legible over any poster in either theme.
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

- **Backdrop:** `AniBackground` + `CinematicBackdrop` draw the canvas, a radial accent/art glow and a
  pre-blurred, downsampled artwork bitmap with a tonal scrim. Glass panes are translucent over this
  blur, so depth comes from refraction rather than heavy drop shadows.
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
- `AniPoster` / `BetterPosterImage` / `RemoteArtwork` — poster card with rating badge, status badge,
  rank numeral, favourite marker and glass rim; one press target per card.
- `AniCard`, `AniStatTile`, `AniActionRow`, `AniMetaChip`, `SectionHeading` — shared glass containers
  and editorial building blocks. Chips and pill actions use `aniSurface(shadow = false)` so they
  carry the same rim without a shadow per element.
- `AniPrimaryButton` (accent gradient + rim), `AniTonalButton`, `AniIconButton`, `AniPill`
  (selected = accent gradient capsule with specular rim; unselected = glass pill).
- `AniScreenHeader` — shared title/back/trailing header for secondary routes.
- `AniBottomBar` — floating glass capsule (`Floating Pill`, `Docked Bar`, `Compact` styles) with a
  specular-rimmed selected capsule, 48dp targets and selected-state animation.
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

# Design System — "Floating Cinematic Interface" (Ink & Ember, 1.4.0)

AniBasic's design system lives in `ui/theme/` (tokens) and `ui/components/` (backdrop + shared kit). The guiding idea: artwork is the loudest thing on screen, floating translucent layers sit above a soft blurred version of that artwork, and every shape, gradient, font and animation comes from one token set so no screen invents its own look.

## Tokens

### Colour (`Color.kt`)
- Dark ink palette (`DarkBackground #08090C`, `DarkSurface #101217`, `DarkSurfaceVariant #171A21`, `DarkSurfaceElevated #1D212A`), warm porcelain text (`#F3EEE4` / `#EAE5DC`), a warm-paper light palette, `AniEmber #F0A94B`, and semantic status colours (`StatusWatching`, `StatusCompleted`, `StatusPlanning`, `StatusOnHold`, `StatusDropped`, `RatingGold`).
- `AccentPreset` mirrors the five core accent hues for legacy preferences. Each status has a bright dark-theme hue and a deeper `*Light` variant for light mode.
- `AniBasicTheme` still computes light / dark / AMOLED schemes from the user's `AppearanceSettings`; the accent drives every gradient token below.

### Typography (`Type.kt`)
- **Poppins** (`AniDisplay`: `poppins_regular`, `poppins_medium`, `poppins_semibold`, `poppins_bold`) for display, headline and title styles, button labels and important labels (eyebrows, badges, tab labels, section actions).
- **Roboto** (`AniSans`: `roboto_regular`, `roboto_medium`, `roboto_bold`) for `bodyLarge`, `bodyMedium`, `bodySmall` and `labelSmall`: descriptions, metadata, long-form text and synopses.
- Reason: Poppins is a geometric sans with round, confident letterforms that read as "premium app" rather than a generic Material template and gives screen titles a recognisable voice; Roboto is the Android system face, so dense body copy and long synopses stay familiar, compact and legible at small sizes, and both are SIL Open Font License fonts bundled in `res/font/` (`docs/OFL_Poppins.txt`, `docs/OFL_Roboto.txt`). Instrument Serif and Barlow (1.1.0–1.3.0) were removed together with their font files and licences.
- `AniBasicTypography` provides `displayMedium` (36sp/40sp, SemiBold), `displaySmall`, `headlineLarge`/`headlineMedium`/`headlineSmall`, `titleLarge`/`titleMedium`, `bodyLarge`/`bodyMedium`/`bodySmall`, `labelLarge`/`labelMedium`/`labelSmall`. `AppTypography.from(appearance)` applies the user's font scale (`0.85–1.25`) and weight preset, and the theme honours the Android system font scale on top.

### Shapes (`Shape.kt`, `DesignSystem.kt`)
`AniRadius` is the single radius scale:

| Token | Value | Used for |
|---|---|---|
| `AniRadius.compact` | 12dp | inner bones, tiny thumbnails, nested chips, chart bars |
| `AniRadius.control` | 16dp | inputs, small buttons, text fields, nested click targets |
| `AniRadius.card` | 20dp | cards and media tiles (follows the user's card radius preference, clamped 16–24dp) |
| `AniRadius.panel` | 24dp | large panels and floating header blocks |
| `AniRadius.sheet` | 28dp | top corners of bottom sheets and dialogs |

- `AniShapes.pill` (50%) for badges, filter chips and selected pills; `AniShapes.nav` (50%) for the floating bottom navigation; `AniShapes.sheet` (28dp top corners only) for bottom sheets.
- `AniBasicShapes` is the default `Shapes(extraSmall = 12, small = 16, medium = 20, large = 24, extraLarge = 28)`. `AppShapes.from(radiusDp)` clamps the card radius with `cardRadiusDp()` to `16..24` and keeps the other four roles fixed; `AniBasicTheme` provides it as `MaterialTheme.shapes`. `MaterialTheme.shapes.medium` is the default card, `large` the floating panel, `extraLarge` dialogs, `small` controls and `extraSmall` compact nested shapes.

### Gradients (`Gradients.kt`)
One gradient family derived from the accent ("Ink & Ember" charcoal, near-black, porcelain, restrained ember):

- `AniGradients(isDark, primary, selectedNav, focus, panelSheen, heroScrim, backdropScrim, featured)` provided through `LocalAniGradients`.
- Pure factory `AniGradientTokens.from(primary, background, isDark, cinematic, glassOpacity, tintStrength)`:
  - `primary` (3 stops): top = accent lightened towards white (10% dark / 5% light), middle = accent, bottom = accent darkened (24% dark / 18% light). Used by primary buttons and filled icon buttons.
  - `selectedNav` (2 stops): selected navigation indicator.
  - `focus` (2 stops): focus ring / selected-border stroke for inputs and selected cards.
  - `panelSheen` (3 stops): top sheen over floating surfaces (white 8.5% dark / 58% light when cinematic, scaled 0.7 otherwise; fades to transparent).
  - `heroScrim` (4 stops): bottom-up ink overlay on hero artwork so text stays readable (transparent → background at 22/78/98% dark, 30/86/99% light).
  - `backdropScrim` (3 stops): tonal overlay on the blurred backdrop; base alpha is `0.55 + max(0, 0.72 − glassOpacity) × 0.3` clamped to `0.55..0.74`, then −0.06 for the top stop and +0.30 dark / +0.24 light for the bottom stop. Thinner glass gets a slightly stronger scrim so text stays readable.
  - `featured` (3 stops): accent wash (alpha `0.20 + tint × 0.30`, capped 0.40; 0.06 + tint × 0.06; transparent) for featured blocks and the Library collections shortcut.
- No other gradient hue is introduced anywhere in the app.

### Surfaces (`Surfaces.kt`)
- `AniSurfaces(isDark, card, cardElevated, cardBorder, floatingBar, floatingBorder, useGlass, showBorder, depthShadow, glowAlpha, sheenAlpha, backdropAlpha)` provided through `LocalAniSurfaces`.
- `card`, `cardElevated` and `floatingBar` are translucent floating fills: Minimal style is near opaque; Cinematic uses ~0.84 / 0.86; Liquid Glass uses `0.48 + 0.44 × glassOpacity` / `0.52 + 0.42 × glassOpacity`; AMOLED uses darker bases.
- `sheenAlpha` (0 Minimal, 0.65 Liquid Glass, 1 Cinematic; ×0.8 in the light theme) scales the top sheen; `backdropAlpha` is 0 for Minimal or a Solid background, 0.55 for Subtle Tint and 1 for Ambient Glow; `glowAlpha` is 0 in Minimal, `0.06 + tint × 0.15` in Liquid Glass and `0.10 + tint × 0.30` in Cinematic (×0.7 in the light theme).
- `Modifier.aniSurface(shape, elevated, floating, border)` = soft shadow (18dp on floating surfaces, 0/8/4dp otherwise), clip, translucent fill, vertical sheen gradient, 1dp hairline border. `AniCard`, `EmptyStateView`, `ErrorStateView`, header panels, list rows and search results all use it, so elevation, border and translucency stay consistent.

### Motion (`DesignSystem.kt`)
- `AppMotion.duration(baseMillis, settings)` returns 0 when reduced motion is active (system animator scale or the in-app override) and scales 0.45 (Reduced) / 0.8 (Balanced) / 1.0 (Fluid).
- `Modifier.pressScale()` gives buttons, pills, posters and rows a subtle press feedback (no bounce). Nav selection uses `animateFloatAsState` / `animateColorAsState` at 220 ms scaled by `AppMotion.duration`.
- `AppTypography.from`, `AppSpacing.forDensity`, `AppDimensions.from` unchanged in role.

### Backdrop (`ui/components/BackdropMath.kt`, `ui/components/CinematicBackdrop.kt`)
- Pre-blur approach; **no `RenderEffect`, `Modifier.blur` or per-item blur**:
  1. `loadBlurredBackdrop` asks Coil for the artwork at `64x96` (`allowHardware(false)`), off the main thread (`Dispatchers.IO`), so decoding a huge poster never allocates a full-size bitmap.
  2. `blurBitmapForBackdrop` scales it to `BackdropMath.targetSize` (aspect kept, never upscaled, ≤ 64×96), then blurs the ARGB buffer with `BackdropMath.blurArgb` — a separable box blur, radius 7, 2 passes, clamped edges, alpha blurred too.
  3. The result is cached in `BackdropCache` (10-entry `LruCache<String, ImageBitmap>`, ~24 KB per entry).
- `BackdropMemory` stores the last focused artwork URL (Discover hero focus, Details poster, Library first item, Profile banner/avatar) so screens that do not pass their own artwork inherit it and the colour field stays continuous across navigation.
- `CinematicBackdrop(artworkUrl, glowColor)` draws: ambient radial glow → blurred artwork stretched full-screen with a cross-fade (0 ms under reduced motion, else 520 ms) → `backdropScrim` → a warm ember wash near the bottom (or a quiet ink wash when no art is available). Foreground content, text, posters and icons are drawn on top and are never blurred.
- `AniBackground(modifier, glowColor, artworkUrl, content)` = base canvas + `CinematicBackdrop` + content. It skips the backdrop when `backdropAlpha <= 0` and there is no glow (Minimal style, Solid background).

## Styles

| Style | Floating surface behaviour | Background | Default card radius |
|---|---|---|---|
| Minimal | Near-opaque (card 0.95, floating 0.97), no sheen, no backdrop, no glow, no depth shadow | Solid | 14dp (clamped to 16dp by `AppShapes`) |
| Liquid Glass | Most translucent (`0.48 + 0.44 × opacity` / `0.52 + 0.42 × opacity`), sheen 0.65, backdrop on | Subtle tint (backdropAlpha 0.55) | 20dp |
| Cinematic (default) | Translucent ~0.84 / 0.86, full sheen, depth shadow | Ambient glow (backdropAlpha 1) | 24dp (cards use the preference, e.g. 20dp default) |

## Status colours

Tracking status hues live in `ui/theme/Color.kt` and are selected through `statusColor(status, isDark = true)` or the composable `adaptiveStatusColor(status)` (both in `ui/components/AniComponents.kt`), so badges stay readable on ink and on paper.

| Status | Dark theme | Light theme |
|---|---|---|
| Watching | `#3DDC97` green | `#0B7A52` |
| Planned | `#5AA9FF` blue | `#1A5FC4` |
| Completed | `#B388FF` purple | `#6437BD` |
| On Hold | `#F5B04C` amber | `#955600` |
| Dropped | `#F26D6D` red | `#C22B2B` |

- `StatusBadge` (compact, on poster corners and dense rows) sits on a fixed dark scrim with a coloured dot and porcelain label, so it reads over any artwork in either theme.
- `StatusPill` (details, library rows) uses the adaptive hue for text and border over a 16% tint of the same hue on the current surface.
- Status is only shown when a real library entry exists for the anime; it is never inferred from trending/featured data.

## Theme provision
`AniBasicTheme(appearance, atmosphere, content)` computes light/dark/AMOLED colour schemes, typography, shapes (`AppShapes.from`), spacing, `AniSurfaces`, `AniGradients` and the dynamic `AniBackground` glow once and provides them via `CompositionLocalProvider` + `MaterialTheme`. `accentPalette` (with `customAccentArgb` for `CUSTOM`) drives `primary`; when `dynamicDetailAtmosphere` is on and a details atmosphere is supplied, its accent temporarily overrides the palette and recolours the gradient tokens with it.

## Accessibility
- Text scale slider `85%`–`125%`; Android system font scaling is honoured; reduced-motion override plus system animator scale collapse motion durations, shimmer, the backdrop cross-fade and the launch reveal.
- Interactive controls carry roles, selected state and content descriptions; `AniPill` exposes `Role.Tab` + selected state; sheet rows, poster press targets, credit rows and collection tiles use `Role.Button`.
- Minimum touch target ~48dp on primary/tonal buttons (50dp min height) and icon buttons; tab min height 50dp (46dp compact) with optional labels; bottom bar clearance is 126dp so scrolling content is never hidden behind the floating bar.
- Status badges pair colour with a text label (`StatusPill`, `StatusBadge(showLabel = true)`) and never rely on hue alone.

## Known limitations (1.4.0)
- No device or emulator was available, so contrast, blur strength, font-scale rendering and touch-target sizes were verified by construction and unit tests only, not by screenshots.
- A few decorative micro-shapes (profile preview swatch ticks in `AppearanceScreen`, mini-bar corners in `ActivityScreen`, collection accent stripes) still use small literal radii where a token would look wrong at 2–7dp; they are cosmetic and not interactive surfaces.
- `AppearanceScreen` and `SettingsScreen` preview blocks still contain a few hard-coded preview colours that intentionally depict the theme cards rather than app chrome.

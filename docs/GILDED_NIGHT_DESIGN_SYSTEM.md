# AniBasic — Gilded Night Design System (Phase 1)

> Single reference for the shared visual foundation introduced in Phase 1 of the Gilded Night UI overhaul.
> Scope: design tokens, selective Liquid Glass material variants, typography/shape roles, insets and content spacing, and the preview showcase. No screen redesigns, no business-logic, ViewModel, repository, Room or API changes.
> Roadmap: `AniBasic_UI_Overhaul_Roadmap.md` · Audit and Phase 1 plan: `UI_AUDIT_REPORT.md`.

---

## 1. Visual direction

**Gilded Night** is a calm, nocturnal reading environment:

- Deep charcoal/midnight canvas (`#0B0E12` ladder) with solid, readable content surfaces.
- A single restrained champagne-gold accent (reference `#F2CE7A`) used sparingly for selection, focus, primary actions and small highlights — never as a large fill.
- Porcelain-white primary text, muted grey secondary text, cool-grey hairlines and subtle borders.
- Layered glass is reserved for floating chrome (dock, floating controls, sheets, popovers, small indicators); content stays on solid/tinted surfaces for contrast and legibility.

Gold and glass are accents, not wallpaper.

---

## 2. Token source of truth

All primitives live in [`GildedNightTokens.kt`](../app/src/main/java/app/anibasic/android/ui/theme/GildedNightTokens.kt), [`Shape.kt`](../app/src/main/java/app/anibasic/android/ui/theme/Shape.kt), [`DesignSystem.kt`](../app/src/main/java/app/anibasic/android/ui/theme/DesignSystem.kt), [`Color.kt`](../app/src/main/java/app/anibasic/android/ui/theme/Color.kt) and [`ColorWorlds.kt`](../app/src/main/java/app/anibasic/android/ui/theme/ColorWorlds.kt).

| Concern | Tokens | Notes |
| --- | --- | --- |
| Colour | `GildedNightPalette` | Canonical dark palette. Legacy `Dark*` / `Midnight*` names and new `Gilded*` aliases map onto it so existing call sites keep compiling. |
| Default dark world | `AniColorWorlds.resolve(AccentPalette.MIDNIGHT, ..., isDark = true)` | The `midnight` / "Smoked Gold" world is retuned to Gilded Night. Its key and label are unchanged. The light midnight world stays warm ivory; other accent worlds are untouched. |
| Spacing | `AniSpacingScale` + `AppSpacing` | 4/8/12/16/20/24/32dp, every density variant on the 4dp grid. |
| Radii / shapes | `AniRadius`, `AniShapes`, `AniBasicShapes`, `AppShapes` | See §5. |
| Borders | `AniBorders` | Hairline 1dp, focus 1.5dp, subtle/strong cool-grey colours, focus gold. |
| Elevation | `AniElevation` | 0/2/4/8/12/20dp plus ambient/spot alpha. |
| Motion | `AniMotion` + `AppMotion` | Raw durations/easings and the runtime-scaled helpers. |
| Icons | `AniIconSize` | 14/18/20/24/28/32dp; clickable icons still need a 48dp+ touch target. |
| Layout / insets | `AniLayout`, `AniInsets`, `LocalAniInsets` | Screen horizontal inset, top bar height, dock reservation, touch target, max content width. |
| Glass material | `AniGlassVariant`, `AniGlassSpec`, `AniGlass`, `AniGlassSurface` | Deterministic layered material spec + composable. |
| Typography roles | `AniType` | Composable getters over `MaterialTheme.typography`. |

### 2.1 Colour palette (dark)

| Token | Value | Use |
| --- | --- | --- |
| `Background` | `#0B0E12` | Main canvas |
| `BackgroundElevated` | `#111720` | Top bars, section backdrops, alternate rows |
| `Surface` | `#151E28` | Standard content surfaces |
| `SurfaceRaised` | `#1B2632` | Raised content cards, menus |
| `GlassTint` | `#B51A2632` | Translucent glass base |
| `Gold` | `#F2CE7A` | Primary/selected accent |
| `GoldSoft` | `#F0D99F` | Small highlights, secondary selection |
| `GoldDeep` | `#9D793A` | Tonal borders, pressed details (never a large fill) |
| `TextPrimary` | `#F4F2EC` | Porcelain primary text |
| `TextSecondary` | `#AAB3BE` | Secondary text |
| `TextMuted` | `#808D9B` | Low-priority metadata only |
| `DockInactive` | `#E6E9EC` | Idle floating-dock icons/labels on dark glass (selected uses `TextPrimary`) |
| `Divider` | `#34404C` | Separators |
| `Border` / `BorderStrong` | `#339AA8B8` / `#4D9AA8B8` | Cool-grey hairlines |
| `EdgeHighlight` | `#40FFFFFF` | Top-edge specular highlight |
| `Success` / `Warning` / `Error` | `#72C6A1` / `#E5B66D` / `#E18484` | Status colours |
| `OnGold` | `#0D0D0F` | Ink on filled gold |
| `Scrim` | `#0B0E12` | Artwork/dim scrim |

Reference vs. roadmap notes:

- `#F2CE7A` is kept as `Gold` per the owner's reference value (the roadmap listed `#E7C477` as a starting point).
- `TextMuted` was nudged from `#778391` to `#808D9B` so metadata still meets WCAG AA contrast on `SurfaceRaised` as well as `Background` and `Surface`. Token tests assert the contrast ratios.
- Existing status colours (`StatusWatching` etc.) and every `AccentPreset` / `AppearanceSettings` key are unchanged.

### 2.2 Spacing (`AppSpacing`)

| Token | Comfortable | Compact | Spacious |
| --- | --- | --- | --- |
| `xs` | 4 | 4 | 4 |
| `sm` | 8 | 8 | 8 |
| `md` | 12 | 12 | 16 |
| `lg` | 20 | 16 | 24 |
| `xl` | 32 | 24 | 32 |
| `screenHorizontal` | 20 | 16 | 24 |
| `sectionGap` | 24 | 16 | 32 |
| `cardGap` | 12 | 8 | 20 |
| `itemGap` (new) | 8 | 4 | 12 |

Every value in every density variant is a multiple of 4dp. Raw values should only appear in previews or one-off illustrations.

---

## 3. Glass vs. content — the one rule

**Glass is for floating chrome; content is solid.**

### Use glass only for these surfaces (`AniGlassSurface`)

| `AniGlassVariant` | Default shape | Intended for |
| --- | --- | --- |
| `DOCK` | `AniShapes.nav` (28dp) | Floating bottom navigation dock |
| `FLOATING_CONTROL` | `AniShapes.featured` (20dp) | Floating back / overflow / filter / search controls |
| `SHEET` | `AniShapes.sheet` (24dp top) | Modal bottom sheets and transient menus |
| `POPOVER` | `AniShapes.card` (16dp) | Small popovers and compact overlay menus |
| `INDICATOR` | `AniShapes.control` (12dp) | Small selected indicator / pill inside chrome |

```kotlin
AniGlassSurface(
    variant = AniGlassVariant.FLOATING_CONTROL,
    modifier = Modifier.align(Alignment.TopStart),
    ambientTint = atmosphereColor, // optional: background-aware tint, defaults to world.accent
    contentPadding = PaddingValues(AniSpacingScale.space3),
) {
    // icon button etc.
}
```

### Use solid content surfaces for content

For synopsis, staff/cast lists, library rows, search results, statistics, notes, episode lists and empty states use `Modifier.aniContentSurface(shape, raised, border)` (from `Surfaces.kt`). It draws `AniSurfaces.contentSurface` / `contentSurfaceRaised` with a cool-grey hairline and no glass wash, sheen or rim.

```kotlin
Column(
    modifier = Modifier
        .fillMaxWidth()
        .aniContentSurface(shape = MaterialTheme.shapes.medium, raised = true)
        .padding(AniSpacingScale.space4),
) { /* readable content */ }
```

The legacy `Modifier.aniSurface` / `GlassSurface` composable and the older `AniSurfaces` `card` / `floatingBar` glass fills are untouched so existing screens keep compiling. Phase 2 changed only the app shell, the floating dock and the per-screen root scaffold; migrating screen content onto `Modifier.aniContentSurface` remains part of the later screen-redesign work.

### How `AniGlassSurface` is built

Layers, in order:

1. Soft ambient/spot shadow from `AniElevation` (skipped on `INDICATOR` and in reduced effects).
2. Translucent tonal fill from the active world + `AniGlassSpec.fillAlpha`.
3. Background-aware tint wash: `ambientTint` when supplied (e.g. artwork atmosphere colour on Details), else the active world accent — animated with the runtime motion duration, capped by the variant's low `tintAlpha`.
4. Restrained top sheen.
5. Edge highlight / rim gradient (1dp) with a hairline cool-grey fallback border.

It is **not** `Modifier.blur()` and does not capture or blur scrolling content at runtime. All layers are cheap draw-time fills/gradients, which keeps API 26+ support and avoids per-frame full-screen blur. If real backdrop sampling is ever added (for example on the dock or sheets), it must be isolated to small surfaces, performance-tested on a mid-range device, and must keep this spec as the fallback.

### Reduced-effects fallback

`AniGlass.specFor(variant, isDark, reducedEffects)` is a pure, deterministic function. `AniGlass.useReducedEffects(useGlass, glassIntensity)` resolves the two **independent** triggers for `reducedEffects`:

1. **Glass disabled** — `surfaces.useGlass == false` (Minimal style or any non-Liquid-Glass style).
2. **Simplified glass** — `GlassIntensity.SIMPLIFIED` selected by the user.

When either trigger applies, the spec becomes:

- near-opaque fill (dark `0.96`, light `0.98`),
- no sheen, no rim gradient, no shadow, `usesLayeredEffects = false`,
- `AniGlassSurface` paints a single flat fill and a hairline border.

**Reduced motion is not a glass-fallback trigger.** It only zeroes animation durations through `AppMotion.duration` (the tint wash switches instantly instead of animating) while the static layered material — fill, tint wash, sheen, rim highlight and shadow — stays intact. Disabling motion should not strip visual identity; disabling glass should.

### Text on glass and measured contrast

Glass surfaces sit over arbitrary content (canvas, glow pools, poster artwork), so the top edge — where the tint wash and sheen overlap — is the brightest point and the worst case for text. Dark fill alphas are tuned so porcelain `TextPrimary` keeps WCAG AA (`>= 4.5:1`) at every vertical fraction of the surface over the canvas (`#0B0E12`), dark artwork (`#404040`), mid-tone artwork (`#808080`) and white backdrops.

- Put **only `TextPrimary` text and icons on glass** (dock labels, control icons, sheet titles, popover items).
- **Never put `TextSecondary` or `TextMuted` copy on glass** — secondary text over a translucent, tinted surface falls below AA. Supporting copy belongs on `Modifier.aniContentSurface`.
- `AniGlass.renderedFill(spec, baseFill, backdrop, tint, isDark, fraction)` mirrors the component's layer order in pure code; `GildedNightTokensTest` uses it to assert the ratios above and that the flat fallback ignores tint and sheen.

---

## 4. Typography roles (`AniType`)

`AniType` exposes semantic roles as composable getters over `MaterialTheme.typography`, so runtime font-scale/weight/line-height handling in `AppTypography.from` is applied automatically. Base sizes in `Type.kt` are unchanged.

| Role | Material style | Base size |
| --- | --- | --- |
| `AniType.screenTitle` | `headlineLarge` | 29sp semibold |
| `AniType.sectionTitle` | `headlineSmall` | 20sp semibold |
| `AniType.cardTitle` | `titleLarge` | 17sp semibold |
| `AniType.cardTitleSmall` | `titleMedium` | 15sp medium |
| `AniType.body` | `bodyLarge` | 15sp |
| `AniType.bodySmall` | `bodyMedium` | 14sp |
| `AniType.metadata` | `labelMedium` | 12sp medium |
| `AniType.tinyLabel` | `labelSmall` | 11sp |
| `AniType.statistic` | `headlineMedium` | 24sp semibold |
| `AniType.button` | `labelLarge` | 14sp medium |

Use porcelains/greys from `GildedNightPalette` (or the world tokens) for text colour; keep essential text at `TextPrimary` or `TextSecondary`.

---

## 5. Shape system

| Radius token | Value | `AniShapes` | Role |
| --- | --- | --- | --- |
| `AniRadius.tiny` | 6dp | — | Skeleton lines, miniature bars |
| `AniRadius.compact` | 10dp | Material `extraSmall` | Chips, nested thumbnails, compact controls |
| `AniRadius.control` | 12dp | Material `small`, `AniShapes.control` | Inputs, small buttons, list rows |
| `AniRadius.card` | 16dp | `AniShapes.card`, Material `medium` default | Content cards, media tiles |
| `AniRadius.featured` | 20dp | `AniShapes.featured` | Featured cards, spotlights, floating controls |
| `AniRadius.panel` | 24dp | Material `large` | Large panels, hero blocks |
| `AniRadius.sheet` | 24dp | `AniShapes.sheet`, Material `extraLarge` | Bottom sheets (top corners only) |
| `AniRadius.dock` | 28dp | `AniShapes.nav` | Floating bottom navigation dock |
| — | pill | `AniShapes.pill` | Badges, filter chips, selected nav indicator |

`AppShapes.cardRadiusDp` still clamps the user's card radius preference to 16..24dp and maps it onto Material `medium`; the fixed roles above stay independent. `AniShapes.nav` changed from a full pill to `RoundedCornerShape(AniRadius.dock)`, so the existing dock picks up the new shape immediately through the token.

---

## 6. Insets, spacing and layout

`AniBasicTheme` computes the base insets with `AniInsets.from(AppSpacing.forDensity(...))` (dock assumed visible, no navigation-bar inset measured yet) and provides them through `LocalAniInsets`. While the app shell is on screen, `AniAppScaffold` overrides `LocalAniInsets` per route with measured values (§7). New and migrated code reads `LocalAniInsets.current` — or `AniLayout` tokens — instead of hard-coding `20.dp` / `126.dp`.

| `AniInsets` field | Source | Value |
| --- | --- | --- |
| `screenHorizontal` | `AppSpacing.screenHorizontal` | 20dp (16 compact, 24 spacious) |
| `contentTop` | `AniLayout.screenTop` | 12dp below the status bar |
| `contentBottom` | `AniLayout.bottomClearance(...)` | dock visible: `dockHeight` (68dp) + `dockBottomMargin` (12dp, or 8dp for `DOCKED_BAR`) + navigation-bar inset + `dockContentGap` (16dp) → 96dp + nav inset; dock hidden: nav inset + `scrollEndGap` (24dp) |
| `sectionGap` | `AppSpacing.sectionGap` | 24dp (16 compact, 32 spacious) |
| `cardGap` | `AppSpacing.cardGap` | 12dp |
| `itemGap` | `AppSpacing.itemGap` | 8dp |
| `dockVisible` | route (shell) | `true` on the five destinations and Activity; `false` on secondary routes |
| `dockHeight` | measured dock height, min `AniLayout.dockHeight` | 68dp (grows if a large font scale needs it) |
| `navigationBarBottom` | `WindowInsets.navigationBars` bottom padding | device-dependent (gesture or three-button) |

`AniInsets.from(spacing, dockVisible = true, navigationBarBottom = 0.dp, dockHeight = AniLayout.dockHeight, dockBottomMargin = AniLayout.dockBottomMargin)` computes `contentBottom` with the pure function `AniLayout.bottomClearance(...)`. Unit tests pin the formula, the taller-dock / taller-navigation-bar / docked-margin cases and the dock-hidden case.

`AniLayout` records `topBarHeight` (56dp), `touchTargetMin` (48dp), `screenTop` (12dp), the dock tokens — `dockHeight` (68dp), `dockInnerPadding` (8dp), `dockTileMinHeight` (52dp = height − 2 × inner padding, ≥ 48dp touch target), `dockSideMargin` (16dp), `dockBottomMargin` (12dp), `dockDockedSideMargin` (8dp), `dockDockedBottomMargin` (8dp), `dockContentGap` (16dp), `dockMaxWidth` (560dp), legacy `dockClearance` (126dp) — `scrollEndGap` (24dp) and `contentMaxWidth` (720dp). `AppDimensions.cardCornerRadius` defaults to `AniRadius.card` (16dp). `AppDimensions.bottomBarClearance` is kept equal to `AniLayout.dockClearance` for source compatibility only; production screens no longer read it because `contentBottom` replaces it.

---

## 7. App shell, floating dock and screen scaffolds

All 17 screens and the navigation shell share one scaffold and one inset override; there is no second inset system.

### `AniAppScaffold` (`ui/components/AniScreenScaffold.kt`)

- Root `Box` painted with `MaterialTheme.colorScheme.background` (deep charcoal) behind the system bars.
- The content wrapper applies the horizontal `safeDrawing` inset only, so content never sits under a display cutout or side system bar in landscape. Vertical insets stay per screen (header `statusBarsPadding`, `LocalAniInsets.current.contentBottom` at the end of scrollable content).
- Measures `WindowInsets.navigationBars` bottom padding and the dock's real height via `onSizeChanged` (0.5dp threshold; never below `AniLayout.dockHeight`), so a taller dock at large font scale still grows the reserved clearance.
- Publishes one `LocalAniInsets` copy per route: `contentBottom = AniLayout.bottomClearance(dockVisible, navigationBarBottom, dockHeight, dockBottomMargin)`, plus `dockVisible`, `dockHeight` and `navigationBarBottom`.
- Dock slot: bottom-centre, `widthIn(max = AniLayout.dockMaxWidth).fillMaxWidth()`, horizontal `safeDrawing` inset, side margin (16dp, or 8dp for `DOCKED_BAR`) and bottom padding `navigationBarBottom + dockBottomMargin` (12dp, or 8dp for `DOCKED_BAR`). Hidden on routes without a dock (secondary routes); the launch overlay still draws over the dock during the splash.

### `AniScreenScaffold`

`AniScreenScaffold(modifier, glowColor, artworkUrl, applyStatusBarInset = false, content)` is the root of every screen. It delegates to `AniBackground`, so backdrop artwork, ambient glow, colour worlds, AMOLED and Minimal behaviour are unchanged. It adds no top padding by default (headers keep their own handling); `applyStatusBarInset = true` wraps content in `statusBarsPadding()` for screens whose header cannot. No current redesigned screen needs it: Calendar (Phase 3D) and Profile (Phase 3E) apply `statusBarsPadding()` once on their root list while their headers keep `statusBarsPadding = false`.

### `AniFloatingDock` (`ui/components/AniFloatingDock.kt`)

- `AniFloatingDock(destinations, currentRoute, onNavigate, modifier, showLabels = true, compact = false)` draws the bar only; placement, margins and clearance belong to `AniAppScaffold`.
- One `AniGlassSurface(AniGlassVariant.DOCK, shape = AniShapes.nav, contentPadding = 8dp)` holds a `Row(selectableGroup())` of five evenly weighted items (`weight(1f)`, `heightIn(min = dockTileMinHeight)` = 52dp, `pressScale` 0.96). No live blur; Simplified or disabled glass use the Phase 1 flat fallback.
- Selection: a raised gold-tinted `AniGlassSurface(AniGlassVariant.INDICATOR, shape = AniShapes.featured, ambientTint = world.accent)` tile is always composed and animated with `graphicsLayer { alpha = selection; scale = 0.90 + 0.10 × selection }`; an always-present 16dp × 2dp gold underline animates `scaleX = 0.4 + 0.6 × selection`; the icon scales 0.94 → 1.02; the label is SemiBold when selected and Medium when idle. Motion uses a restrained spring (`dampingRatio 0.82`, `StiffnessMediumLow`), replaced by an instant switch under reduced motion; the tint colour animates over `AppMotion.duration(220ms)`. No excessive glow.
- Colours: dark worlds — selected `TextPrimary`, idle `DockInactive` (#E6E9EC); light worlds — selected `world.onBackground`, idle `world.muted`. Selection is never colour-only (tile, underline, weight and scale).
- Accessibility: each item is `selectable(selected, onClick, role = Role.Tab)` inside `selectableGroup()`; labels are shown when `showLabels = true && !compact` (ellipsized to one line), and the icon carries `contentDescription = destination.label` only when labels are hidden; touch target ≥ 48dp. Dock foregrounds are unit-tested through `AniGlass.renderedFill`: worst case over white artwork is 4.66 (`DockInactive`) and 5.87 (selected `TextPrimary`), flat fallback 11.20 / 13.63.
- Shell mapping (`AniBasicNav.kt`): `FLOATING_PILL` → 16dp side / 12dp bottom; `DOCKED_BAR` → 8dp / 8dp; `COMPACT_ICONS` → compact icon-only tiles (same shape, height and selection treatment); labels follow `appearance.showNavLabels`. Re-tapping the current route is a no-op. The five routes, arguments, deep links, `navigateTab` and the `NavHost` block are unchanged. The legacy `AniBottomBar` was removed; `GlassNavigationBar`/`GlassNavDestination` in `MidnightGlass.kt` remain untouched but unused.
- Cutouts (`MainActivity.kt`): on API 28–34 the window sets `LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES` after `enableEdgeToEdge()`; API 35+ keeps the platform default. Status/navigation bar icon contrast is unchanged.

---

## 8. Motion

`AniMotion` holds raw durations: `instant 0`, `fast 140`, `standard 240`, `emphasized 320`, `slow 420`, `backdropFade 520` ms, plus easings (`standardEasing = FastOutSlowInEasing`, `emphasizedEasing = CubicBezier(0.2, 0, 0, 1)`, `decelerateEasing = LinearOutSlowInEasing`).

`AppMotion` keeps the existing runtime behaviour:

- `AppMotion.duration(base, settings)` returns 0 when system animators are off or `reducedMotionOverride` is set, otherwise scales by `AnimationIntensity`.
- `AppMotion.standardTween()` now defaults to `AniMotion.emphasized` and uses `AniMotion.standardEasing`.
- `Modifier.pressScale` uses `AniMotion.fast`.
- `rememberReducedMotion()` is the composable source of truth for reduced motion; use it before any decorative animation or glass effect.

---

## 9. Component showcase (preview only)

[`AniComponentShowcase.kt`](../app/src/main/java/app/anibasic/android/ui/components/AniComponentShowcase.kt) contains three `@Preview` composables (tokens/type, all five glass variants, shapes/spacing). They are **not** wired into navigation and contain no mock app data. Open them in Android Studio's preview panel to inspect Phase 1 visually; they require no device.

---

## 10. Test coverage added

- `ui/theme/GildedNightTokensTest.kt` (21 tests): palette hex values including `DockInactive` and the glass tint alpha byte, WCAG AA contrast for text/accent pairs on Gilded Night surfaces, 4dp spacing grid across all densities, density monotonicity, radius/border/elevation tokens, motion ordering and reduced-motion zero duration, glass specs in normal and reduced-effects modes, glass variant radii, **rendered-glass contrast for `TextPrimary` over canvas/dark/mid/white dark backdrops and ivory/white/mid light backdrops at multiple vertical fractions**, flat-fallback equality/contrast (no tint or sheen), independent `useReducedEffects` triggers (disabled glass vs. Simplified intensity), insets/dock/layout/icon tokens, retuned default dark world, untouched warm-ivory light world. Phase 2 added: `AniInsets.from(spacing)` + `dockVisible`/`dockHeight`/`navigationBarBottom`, dock token values incl. `dockTileMinHeight >= touchTargetMin`, the pure `AniLayout.bottomClearance` formula (with dock/hidden, navigation inset, taller dock, docked-style margin, above-dock-top assertion) and **dock foreground contrast** (`DockInactive` / selected `TextPrimary` over the constrained `DOCK` + `INDICATOR` rendered-glass stack on canvas/dark/mid/white backdrops at fractions 0–1, plus the flat fallback over white).
- `ui/theme/AppShapesTest.kt`: updated to the new radius ladder, 16..24dp card clamp, fixed role mapping, 16dp `AniBasicShapes` default, 28dp dock and 24dp sheet corners.
- `ui/screens/discover/DiscoverPresentationTest.kt` (Phase 3A, 6 tests): Discover subtitle precedence and singular/plural counts, seasonal vs. schedule wording, airing summary empty/singular/plural cases, For You genre separator/null cases, and a mojibake guard for `Â` / `â`.
- `ui/screens/search/SearchPresentationTest.kt` (Phase 3B, 15 tests): active-filter chips and per-field removal for every `SearchFilters` field, case-insensitive genre ids, unknown-id no-op, stable result keys (provider remote id → local id → title/year), the four real browse presets and their removable chips, result/sort/loading/empty/provider copy, apply/count labels, and a mojibake guard.
- `ui/screens/library/LibraryPresentationTest.kt` (Phase 3C, 17 tests): subtitle, status tabs/counts, filter flag, empty-state/action copy, collection heading/count, row meta, feature meta, progress labels, keys and a mojibake guard.
- `ui/screens/calendar/CalendarPresentationTest.kt` (Phase 3D, 22 tests): empty-state gating, subtitle, day/mode labels, month/week labels, selected/upcoming headings and counts, time/episode/studio-genre formatting, countdown/next progress, upcoming filtering/grouping, stable keys, unavailable reasons and a mojibake guard.
- `ui/screens/profile/ProfilePresentationTest.kt` (Phase 3E, 26 tests): empty-library onboarding, de-duplicated overview metrics and meaningful zeros, supporting facts/gating, identity/artwork URL policy, account/provider copy, sync labels/tones/history/relative time, conflict snapshots/meta, grouped counts, stable keys and a mojibake guard.
- `ui/screens/details/DetailsPresentationTest.kt` (Phase 3F, 21 tests): hero eyebrow (season/year/episode plural, singular, format fallback), alternate-title preference and Japanese-script guard, provider-labelled score and all-time RATED rank gating, meta chips (status/studio/genre), case-insensitive genre-tag de-duplication/collapse/toggle, credits gate, status hints, facts ordering/omission, stable relation/character keys and a mojibake guard.
- `ui/screens/details/CreditsPresentationTest.kt` (Phase 3G, 12 tests): role-priority featured selection and primary-vs-department-director/storyboard guards, multi-role grouping and exact joined roles, character role/voice-language labels without inference, cast search across character/role/VA/language, distinct character vs. VA sheet targets with every VA and language, staff sheet target roles/id/additional credits, production studio/source helpers, studio target role/id, staff search filtering, per-category empty copy/search message and stable lazy keys, and the header subtitle. The existing `CreditsGroupingTest` (5 tests) stays unchanged and green.

Existing `AniGradientTokensTest`, `StatusPaletteTest`, `AppearanceSettingsTest` expectations are unaffected by the token changes.

---

## 11. Migration notes (later phases)

1. Replace glass cards on content with `Modifier.aniContentSurface`; keep `AniGlassSurface` for dock, floating controls, sheets, popovers and indicators.
2. Done in Phase 2 for the shared shell: all 17 screens root with `AniScreenScaffold`, and the 12 manual `126.dp` clearance sites now read `LocalAniInsets.current.contentBottom`. New or redesigned scrollable screens must do the same and must not hard-code dock clearance or their own bottom-bar padding.
3. Use `AniType` roles for new/edited text instead of ad-hoc `MaterialTheme.typography` selections.
4. Keep the two concerns separate: any new animation must honour `rememberReducedMotion()` (duration 0, static visuals kept); any new glass effect must return to the flat near-opaque surface under `AniGlass.useReducedEffects(useGlass, glassIntensity)` (disabled glass / Simplified).
5. No live blur was added. If a future phase adds bounded backdrop sampling, it must be limited to the dock/small surfaces, measured on a mid-range device, and keep the layered tint spec as fallback.
6. Apply the status-bar inset exactly once: either pass `applyStatusBarInset = true` to `AniScreenScaffold`, or (as Calendar has since Phase 3D) apply `statusBarsPadding()` once on the screen's root scrollable and set `statusBarsPadding = false` on `AniScreenHeader`. Never double-apply.
7. Phases 3A–3G migrated Discover (§12), Search (§13), Library (§15), Calendar (§16), Profile (§17), Anime Details (§18) and Staff & Credits (§19); other screens still follow the legacy content patterns until their own redesign phase. Reuse `DiscoverPresentation`/`SearchPresentation`/`LibraryPresentation`/`CalendarPresentation`/`ProfilePresentation`/`DetailsPresentation`/`CreditsPresentation`-style pure helpers when new derived copy needs wording tests.

---

## 12. Discover screen pattern (Phase 3A)

`DiscoverScreen.kt` is the reference migration for a Gilded Night content feed; pure copy rules live in `DiscoverPresentation.kt`.

- **Feed order** (one root `LazyColumn`, keyed items): compact header → featured spotlight (only when `featuredItems.firstOrNull()` exists) → weekly pulse → airing strip → Up next (only when `continueWatching` has an item) → recommendations entry → visible `appearance.homeSections` in their configured order → For You fallback → personal summary (only when `trackedTitles > 0 || episodesLogged > 0`) → footer. Continue Watching keeps its existing For You placement, even when the Continue rail itself is empty.
- **Header**: `AniBasicWordmark`, a solid `aniContentSurface` pill provider chip, a 48dp refresh control, the `Discover` heading and a real-data subtitle from `buildDiscoverSubtitle`. The refresh control is the **only** floating glass in the content area: `AniGlassSurface(AniGlassVariant.FLOATING_CONTROL, shape = CircleShape, contentPadding = 0.dp)`, wrapped in a 48dp `Box` with `pressScale` and a `Role.Button` click; while loading it is replaced by a 20dp `CircularProgressIndicator` inside a 48dp accessible box.
- **Featured spotlight**: rounded `AniShapes.featured` card, `heightIn(min = 248.dp)`. Artwork is the real `bannerImage` via `RemoteArtwork` only when `ArtworkPolicy.isValidImageUrl` accepts it; otherwise the real AniList poster via `AniListPosterImage`. The vertical `OverlayScrim` gradient is transparent over the top artwork and only deepens under the text. Overlay content: `Featured` pill, tracked `StatusBadge` when present, title (max 2 lines), `format · year · ★ rating` meta, progress bar + `Ep x/y` when tracked, and a static gold `View details` affordance; the whole card is the button.
- **Content cards**: weekly pulse, airing strip, Up next, recommendation entry, Continue cards, Seasonal rows and the personal summary all use `Modifier.aniContentSurface(shape = MaterialTheme.shapes.medium, raised = …)`. No glass cards, nested glass, blur or glowing borders. `OverlayScrim` + `OverlayOnArt`/`OverlayOnArtStrong`/`OverlayOnArtMuted` are used only on artwork overlays (hero, ContinueCard).
- **Weekly pulse**: `This week` heading, large display-font episode count with singular/plural label, optional streak chip (green status tint, not a glass chip), seven-day bars (best/today distinguished by gradient, weight and gold label), best-day summary using `·`, and the shared `LogEpisodeButton` for the first Continue Watching title. Each day column carries a merged spoken label (`Mon: 2 episodes, today, best day`).
- **Airing strip**: title `Airing this week` only when `airingIsSchedule`, otherwise `This season`; supporting copy comes from `buildAiringSummary` so seasonal-only data never claims a schedule. Rows stack vertically (initial medallion, title, episode label, day label), have a 48dp minimum height, and are keyed by real item data; an honest empty message replaces the rows when the list is empty.
- **Up next**: solid raised card with heading, `StatusPill`, a real-poster thumbnail (64×92dp), title, `Ep x of y`, `AniProgressBar`, percentage/label and a full-width `AniPrimaryButton` (`Log episode`). The whole card opens details; the button logs +1.
- **Poster rails**: one `PosterRail` composable serves Trending (ranked), Popular, Recently updated and For You. It pairs shared `SectionHeading` with a `LazyRow` using `spacing.screenHorizontal` content padding, `spacing.cardGap` arrangement, `dims.posterWidth` and keys `"prefix_<animeId>"`. In-progress cards (`ContinueCard`, 262dp wide) use a 16:9 real-artwork crop with a bottom scrim, top-left `EP n` pill, nested 38dp `AniIconButton` for +1, 2-line title, progress bar and episode count.
- **Seasonal rows**: capped at four, solid surface with an 88×126dp real poster, optional `StatusBadge`/`RatingBadge`, display rank, 2-line title, meta line and 2-line synopsis; no glass genre chips.
- **Personal summary**: one solid card with a 2×2 stats grid (Titles tracked, Watching, Episodes logged, Watch time) separated by thin dividers; decorative icons are hidden. It is omitted entirely for a brand-new profile with no tracked titles and no logged episodes.
- **Footer and dock clearance**: footer is a divider, emblem, wordmark and attribution line with `·` separators; it adds no navigation-bar padding. The root `LazyColumn` reserves `LocalAniInsets.current.contentBottom`. Error and empty shells reuse the compact header above a card centred in a scrollable area padded by the same `contentBottom`.
- **Loading**: `DiscoverSkeleton` in `ui/components/Skeletons.kt` mirrors the header → spotlight → pulse → airing → Up next → recommendation → rail hierarchy using only `SkeletonShimmer`, `SkeletonBone`, `PosterCardSkeleton` and tonal `cardTint` containers, so loading and loaded layouts share one silhouette.
- **Copy rules**: `DiscoverPresentation.kt` is Compose-free and unit-tested by `DiscoverPresentationTest` (6 tests). Separators and dashes are written as Unicode escapes (`\u00B7`, `\u2014`); no literal mojibake sequences. Subtitle precedence is real airing schedule → seasonal titles → weekly episodes → neutral tagline; singular/plural forms are explicit.

---

## 13. Search screen pattern (Phase 3B)

`SearchScreen.kt` is the reference migration for a Gilded Night exploration/filtering screen; pure rules live in `SearchPresentation.kt`. All search, debounce, cancellation, history, suggestion, filter and pagination behavior stays in the untouched `SearchViewModel`.

- **Layout and insets**: `AniScreenScaffold` + one root `LazyVerticalGrid` using `gridCellsFor(appearance, dims)`. The grid applies `statusBarsPadding()`, `imePadding()` and content padding `start/end = 20.dp`, `top = 4.dp`, `bottom = LocalAniInsets.current.contentBottom`; full-width items (header, suggestions, idle sections, messages, results header/footer) use `GridItemSpan(maxLineSpan)`. No duplicate navigation-bar padding.
- **Header**: compact `AniScreenHeader` (`statusBarsPadding = false`, `applyHorizontalPadding = false` because the grid handles both horizontally and vertically), then the solid raised pill `SearchField`: search icon, `Search anime titles…` placeholder, 48dp clear button, 48dp filter button with active-count badge, gold border when focused or filtered, IME Search action. `ProviderSegmentedControl` is a solid pill track with a gold selected segment and `Role.Tab`/selected semantics.
- **Active filter state**: `QuickFilterRow` (All, `QUICK_FILTER_GENRES`, Movies) appears while a query or filter is active. Every active `SearchFilters` field renders as a removable gold chip via `activeSearchFilters(filters)` and `filters.withoutActiveFilter(id)`, plus `Clear all`. Genres are individual chips; the year, season, format, airing status, min rating and non-default sort each get one chip. Removal applies the reduced filter through `viewModel.applyFilters`; toggle chips call the existing `toggleGenre`/`clearGenreFilters`/`applyFilters`.
- **Idle start (real data only)**: guidance card, `RecentQueriesCard` (up to 8 real history terms; select, per-item remove, clear all), `BrowseCategoriesSection` (AniList only) as a two-column grid of solid cards with gold icon medallions and 2-line label/subtitle, and wrapped `genreSuggestions` chips. Browse presets are real `SearchFilters`: Top rated, Seasonal airing (current device season + airing + popularity), Popular movies, Upcoming. No `SyncStatusChip`, no invented trending or history.
- **Results**: artwork-first solid cards with real `AniListPosterImage`, `StatusBadge` (top-start) when tracked, `RatingBadge` (bottom-end) when rated, 2-line title, real `metaLine()` and up to two real genres in gold. Grid keys come from `Anime.searchResultKey()` (provider remote id → local id → trimmed title + year), matching the ViewModel's dedupe identity. `ResultsHeader` shows real count/next-page/provider summary, sort summary and a non-AniList filter caveat.
- **States and pagination**: searching heading + real loading message + updated `SearchSkeleton` (full-span heading/count/sort placeholders and two-column tonal `PosterCardSkeleton`s; the caller provides horizontal padding); single-character notice; solid state card for error (Try again) and empty results (Clear filters only when filters are active). The footer preserves the `LaunchedEffect(hasNextPage, page, errorMessage)` auto-load, loading-more pill, retry-on-error-with-existing-results, manual load more and end text.
- **Filter sheet**: `ModalBottomSheet` on `LocalAniSurfaces.current.contentSurfaceRaised` with `AniShapes.sheet`, draft state, all existing sections (Sort, Genres multi-select, Year first 40 + Any, Season, Format, Airing status, Minimum rating), Apply/Reset/dismiss semantics, active-count chip, `Show results (n)` label and provider note for non-AniList catalogs.
- **Keyboard**: keyboard hides on IME Search submit, suggestion/history selection, opening the filter sheet, Apply and Reset; clearing text keeps focus. `imePadding()` is local to Search and does not change global navigation behavior.
- **Glass restraint**: no `AniGlassSurface` in `SearchScreen.kt`; content, chips, cards, messages and the sheet use `aniContentSurface`/`contentSurfaceRaised`. Pure copy/helpers are unit-tested by `SearchPresentationTest` (15 tests).

---

## 14. Status & limitations

- **Phase 1 (design system): validated.** Unit tests, lint and debug build pass; see `PHASE_1_VALIDATION.md`.
- **Phase 2 (app shell & floating navigation): implemented and validated** — unit tests (35 suites, 261 tests, 0 failures), lint (39 pre-existing issues, none in Phase 2 files) and debug build pass; see `PHASE_2_VALIDATION.md`.
- **Phase 3A (Discover screen redesign): implemented and validated** — unit tests (36 suites, 267 tests, 0 failures; +6 in `DiscoverPresentationTest`), lint (39 issues = 38 warnings + 1 hint + 0 errors, same baseline, none in Discover/Skeletons) and debug build pass; see `PHASE_3A_VALIDATION.md`. Discover now follows §12.
- **Phase 3B (Search screen redesign): implemented and validated** — unit tests (37 suites, 282 tests, 0 failures; +15 in `SearchPresentationTest`), lint (39 issues = 38 warnings + 1 hint + 0 errors, same baseline, none in Search/Skeletons) and debug build pass; see `PHASE_3B_VALIDATION.md`. Search now follows §13.
- **Phase 3C (Library screen redesign): implemented and validated** — unit tests (38 suites, 299 tests, 0 failures; +17 in `LibraryPresentationTest`), lint (39 issues = 38 warnings + 1 hint + 0 errors, same baseline, none in Library/Skeletons) and debug build pass; see `PHASE_3C_VALIDATION.md`. Library now follows §15.
- **Phase 3D (Calendar screen redesign): implemented and validated** — unit tests (39 suites, 321 tests, 0 failures; +22 in `CalendarPresentationTest`), lint (39 issues = 38 warnings + 1 hint + 0 errors, same baseline, none in Calendar/Skeletons) and debug build pass; see `PHASE_3D_VALIDATION.md`. Calendar now follows §16; checkpoint `8a00ac523f033f852cb6a6ece7f3dae7c0e28bb2` (`feat(ui): redesign Calendar screen with Gilded Night`).
- **Phase 3E (Profile screen redesign): implemented and validated** — unit tests (40 suites, 347 tests, 0 failures; +26 in `ProfilePresentationTest`), lint (39 issues = 38 warnings + 1 hint + 0 errors, same baseline, none in Profile/Skeletons) and debug build pass; see `PHASE_3E_VALIDATION.md`. Profile now follows §17; remaining screen redesigns and shared-component migration remain to do.
- **Phase 3F (Anime Details screen redesign): implemented and validated** — unit tests (41 suites, 368 tests, 0 failures; +21 in `DetailsPresentationTest`), lint (38 issues = 37 warnings + 1 hint + 0 errors; one fewer warning than the Phase 3E baseline, remaining findings are dependency-version notices plus SettingsScreen/TrailerPlayerScreen, none in Details/Skeletons) and debug build pass; see `PHASE_3F_VALIDATION.md`. Anime Details now follows §18; preserved in checkpoint `d75a8294677fa8b556635309ad090bc13e408b5b` (`feat(ui): redesign Anime Details with Gilded Night`).
- **Phase 3G (Staff & Credits screen redesign): implemented and validated** — unit tests (42 suites, 380 tests, 0 failures; +12 in `CreditsPresentationTest`, existing `CreditsGroupingTest` 5 tests unchanged), lint (38 issues = 37 warnings + 1 hint + 0 errors, same as Phase 3F; none in Credits/Skeletons) and debug build pass; see `PHASE_3G_VALIDATION.md`. Staff & Credits now follows §19; `CreditsViewModel`, `CreditInfoSheet` and provider/navigation layers are unchanged.
- **Phases 3H–3O: implemented, validated and committed** on `anibasic-gilded-night-ui` — 3H audit; 3I shared settings/content primitives; 3J Collections/CollectionDetail; 3K Settings/Appearance; 3L NotificationSettings/ProfileCustomize; 3M Recommendations; 3N Activity/Browse; 3O TrailerPlayer/CreditInfoSheet and dead-legacy cleanup. Each has a matching `PHASE_3x_VALIDATION.md`; see `PROGRESS.md` and §20–§26. All 17 routes are migrated and root in `AniScreenScaffold`; Activity keeps the dock because it has no own back affordance. Residual design-system inconsistencies remain documented (Discover legacy empty/error wrappers, Profile `AniTonalButton`, gradient/glass `AniPrimaryButton` branch, raw `dp`/`sp` drift).
- **Phase 3P (final QA, documentation reconciliation & release readiness): completed as uncommitted review deliverable** — independent source audit + fresh validation: 61 suites / 555 tests green, lint 0 errors / 36 warnings / 0 hints, debug build successful with `-x exportVersionedDebugApk`; release artifact `releases/v2.7.5/AniBasic-2.7.5-debug.apk` unchanged (23,662,532 bytes, SHA-256 `1E4A82725C64E16C508962DAD5A6C97C3BCF4BC680F392EB49FC6D5B7795CEFA`). Two small accessibility fixes landed in `AnimeDetailsScreen.kt` (Favourite row now uses `toggleable` so state is announced; synopsis/tags expand rows raised to 48dp). Classification: **CONDITIONALLY READY** pending owner device/emulator QA; see `PHASE_3P_FINAL_QA.md` and `PHASE_3P_VALIDATION.md`.
- No real-device visual, TalkBack, font-scale, landscape/cutout or performance measurements were possible here; contrast ratios are computed from the pure layer model in unit tests (`AniGlass.renderedFill`), not sampled from rendered pixels, and the `@Preview`s compile but were not rendered. Discover overlay contrast over real artwork, Search keyboard/IME behavior, Library list/grid rendering (including status counts, large fonts and keyboard overlap), Calendar month/week/upcoming rendering, live countdowns, large-font date cells, Profile rendering (identity/avatar, overview cards, favourites rail, account/sync/conflict/history states, large fonts and skeletons), Anime Details rendering (hero artwork/gradient, floating glass controls, provider score/rank, chips, control deck, expandable synopsis/tags, status sheet, remove dialog, trailer frame, related rail, credits preview, facts, notes and skeleton), and Staff & Credits rendering (compact header and search, segmented tabs, featured cards, crew rows with show-more, cast cards with multiple VAs/languages, studio/source rows, per-tab empty/no-match states, credit sheet and skeleton) were likewise not observed at runtime.
- No push was made. Phase 0–2 are preserved in checkpoint `fbf5de0c2ae289a7c5211e97b6c524eb82805cfc`; Phase 3A–3O are preserved in checkpoints `a443d23`, `1b81324`, `d9b4117`, `8a00ac5`, `a8e21e0`, `d75a829`, `92ded24`, `81df6e8`, `326e4ab`, `f82a45e`, `0590867`, `a8e1e4a`, `a80feed`, `10c4983` and `f30b3a6` on branch `anibasic-gilded-night-ui` (HEAD `f30b3a6a1db4c5825074d8bb213d73b62a76f9aa`). Phase 3P changes (one source file, reports and doc reconciliation) are uncommitted and unstaged for owner review. `releases/v2.7.5/` is untouched and the version was not bumped (owner decision).

---

## 15. Library screen pattern (Phase 3C)

`LibraryScreen.kt` is the reference migration for a Gilded Night personal library; pure copy/formatting rules live in `LibraryPresentation.kt`. All tracking, query, sort, view-mode and episode-logging behavior stays in the untouched `LibraryViewModel`.

- **Layout and insets**: `AniScreenScaffold` (first library poster as backdrop) + one root `LazyVerticalGrid` — `gridCellsFor(appearance, dims)` in grid mode, `GridCells.Fixed(1)` in list mode. The grid applies `statusBarsPadding()`, `imePadding()` and content padding `start/end = spacing.screenHorizontal`, `top = 4.dp`, `bottom = LocalAniInsets.current.contentBottom`; header, search, status selector, results header, feature card, empty card and collections row are full-span items.
- **Header**: compact `AniScreenHeader("My Library", subtitle = librarySubtitle(counts, episodesWatched), statusBarsPadding = false, applyHorizontalPadding = false)` with a 48dp solid raised circular view-mode toggle (`Icons.AutoMirrored.Rounded.ViewList` / `Icons.Rounded.GridView`, press scale, Role.Button) calling `viewModel.toggleViewMode()`. Subtitle is `N titles · M episodes watched` (singular/plural, negative clamp) or the empty-library line; it is hidden while `counts == null`.
- **Search and sort**: solid raised pill field with search icon, placeholder `Filter by title, studio or genre…`, 48dp clear button, gold focus/active border, IME Search action that hides the keyboard, and an embedded 48dp sort button opening a `DropdownMenu` on `contentSurfaceRaised` with every `LibrarySort.entries` option and a gold check on the active sort.
- **Status navigation**: a horizontally scrollable solid pill track with All + Watching, Planning, Completed, On hold, Dropped (the real `TrackingStatus` values; no Paused), real counts from `libraryStatusTabs(counts)` (null while loading), gold selected tab with `onPrimary` text, 48dp minimum height, `Role.Tab` + selected semantics. All is selected when `status == null && !favouritesOnly`; tapping All clears favourites-only via `toggleFavouritesOnly()` when needed and calls `selectStatus(null)`. Status taps call `selectStatus(status)`.
- **Filter row**: Favourites chip with real `counts.favourites` and selected heart; Clear filters chip appears only when `isLibraryFiltered(query)` (search, status or favourites; sort alone is not a filter) and calls `clearFilters()`. Both are 48dp solid chips with press scale.
- **Results header**: shown only when items are non-empty; heading from `libraryCollectionHeading(query)` (All titles / status / Favourites / Status favourites / Search results) with heading semantics and a solid count pill from `libraryCollectionCount(visible, total, filtered)` (`N titles` or `N of M`).
- **Feature card**: list mode only, the first Watching item; solid raised card with IN PROGRESS label, optional rating pill (personal rating then anime average), `LogEpisodeButton` (`1 Ep`) when a next episode exists, real 88×132dp `AniListPosterImage`, 2-line title, uppercase season/year/genre meta, studio · `Next Ep NN` (or `Final episode logged`), `SegmentProgressBar` and `current / total`. The card opens details and its +1 logs an episode; the item is excluded from the list rows below but always appears in grid mode.
- **Grid cells**: solid `aniContentSurface` cards with real `AniListPosterImage` at the user's poster aspect ratio, favourite heart (top-start), average-rating `RatingBadge` (top-end), `StatusBadge` (bottom-start), 2-line title, status-tinted `AniProgressBar`, status dot + `EP n / total` / `EP n` / status label, and a 48dp gold-gradient `+1` button with per-title content description.
- **List rows**: keyed full-span lazy items (not one non-lazy column) with a real poster thumbnail 56dp wide, `StatusBadge`/favourite/rating cues, 2-line title, studio · first genre meta, episode/status line, progress bar and 48dp `+1` button. Item keys are `lib_<animeId>` from `libraryItemKey`; feature/header/controls/empty/collections use fixed keys.
- **Loading and empty states**: while `counts == null`, the real header renders with no subtitle or toggle, followed by `LibrarySkeleton(modifier, isGridView, gridColumns, aspectRatio)` mirroring the search field, status track, chips, heading, list-or-grid placeholder and collections row with tonal bones and the shared shimmer (no nested lazy grid, no glass; caller supplies horizontal padding). Empty states are compact solid raised cards with a gold medallion, status-aware copy and `AniPrimaryButton`: empty library -> `onOpenDiscover()`, filtered empty -> `viewModel.clearFilters()`. No error UI is invented.
- **Collections**: local solid `LibraryCollectionsRow` (gold Bookmarks medallion, real saved names and shelf count via `collectionsSummary`, chevron, 64dp minimum, press scale) replaces the shared glass `AniActionRow` and opens the existing Collections destination.
- **Glass restraint**: no `AniGlassSurface`, legacy `AniPoster`, `EmptyState` or `AniActionRow` in `LibraryScreen.kt`; content, chips, rows and cards use `aniContentSurface`/`contentSurfaceRaised` only. Pure helpers are unit-tested by `LibraryPresentationTest` (17 tests).

---

## 16. Calendar screen pattern (Phase 3D)

`CalendarScreen.kt` is the reference migration for a Gilded Night schedule screen; pure copy/formatting/grouping rules live in `CalendarPresentation.kt`. All schedule state, filtering, countdown and navigation behavior stays in the untouched `CalendarViewModel` and `CalendarPlanner`.

- **Layout and insets**: `AniScreenScaffold` + one root `LazyColumn` with `statusBarsPadding()` and content padding `start/end = spacing.screenHorizontal`, `top = 4.dp`, `bottom = LocalAniInsets.current.contentBottom`. The header uses `statusBarsPadding = false` and `applyHorizontalPadding = false` so the status-bar inset is applied exactly once by the list. No glass is used anywhere in the screen.
- **Header**: compact `AniScreenHeader("Airing Calendar")` with the real season/year subtitle from `calendarSubtitle` (hidden while loading) and solid raised 48dp refresh and notification buttons; refresh shows a 20dp progress indicator while `isRefreshing`, and notification settings call the existing `onOpenNotifications` callback.
- **Controls**: a solid pill Mode selector (`Month`, `Week`, `Upcoming`, `Role.Tab` + selected semantics, 48dp minimum height, gold selected segment) followed by a horizontally scrollable row of solid season and title filter chips (`DropdownMenu` on `contentSurfaceRaised`, gold check on the active item, active border when filtered). `state.message` renders as a solid "Schedule status" card with the existing text and no invented retry action.
- **Month card**: month label, previous/next month 48dp controls, Monday-first weekday headers, real `state.monthCells` rows with episode dots, muted-gold fill + border for the selected date, a lighter gold hairline for today, a scheduled-episode legend and the Today action. **Week card**: real seven-day range label, previous/next week controls, seven real `weekDays` cells with weekday labels and up to four dots, real episode count and the Today action. Selected and today states are never colour-only (fill, border and weight all differ).
- **Selected day and schedule**: selected-day heading from `calendarSelectedDayHeading` with real airing count; solid raised Up next card with real `AniListPosterImage`, time · episode, countdown/status from `calendarNextCountdown`/`calendarCountdownStatusText`, studio · genre metadata, notification action and detail click; separate keyed lazy `TimelineEventRow` items with a real poster, time · episode, Watching status dot, 2-line title, studio · genre meta, 48dp hide action and detail click. A day with no matches shows a compact solid message card; tomorrow's real schedule appears only when today is selected; week mode shows the real remaining-episode count.
- **Upcoming mode**: heading `Upcoming episodes` with real episode count, local-date groups from `calendarGroupUpcoming` (chronological airing order, Today/Tomorrow/date headings, real distinct-title count), time + countdown/status labels, and keyed lazy `UpcomingEventRow` items with a real poster, 2-line title, episode label, optional average rating, format · when line, Watching `StatusBadge`, 48dp hide action and detail click. Empty copy distinguishes cached schedules from no schedule data via `calendarUpcomingEmptyMessage`.
- **Unavailable and hidden**: unchanged data from the ViewModel rendered as solid sections with real reasons from `calendarUnavailableReason` (no AniList match, no upcoming episodes listed, or schedule could not be loaded — nothing guessed); hidden titles remain sorted and offer "Show again".
- **Loading and empty states**: while `state.isLoading`, the real header renders without a subtitle and `CalendarSkeleton(modifier, monthView = state.mode == CalendarMode.MONTH)` mirrors the mode track, filter chips, month or week card, day heading, next-airing card and three schedule row placeholders on tonal bones with the shared shimmer. `Nothing airing yet` appears only after loading when `watchingCount == 0`. The calendar never shows a false empty while loading and invents no error UI.
- **Stable keys and glass restraint**: timeline keys are `cal_timeline_<animeId>_<episode>`, upcoming keys use the same identity with fixed prefixes, and date groups use `cal_upcoming_day_<date>`. No `AniGlassSurface`, `GlassSurface`, `AniCard`, `EmptyState`, initials tile or remote-artwork wrapper remains in `CalendarScreen.kt`; content uses `aniContentSurface` and existing badges/progress components. Pure helpers are unit-tested by `CalendarPresentationTest` (22 tests).

---

## 17. Profile screen pattern (Phase 3E)

`ProfileScreen.kt` is the reference migration for a Gilded Night personal profile and sync hub; pure copy/projection rules live in `ProfilePresentation.kt`. All stats, account, sync, conflict, history, persistence and navigation behavior stays in the untouched `ProfileViewModel` and existing callbacks.

- **Layout and insets**: `AniScreenScaffold` (profile banner or avatar as backdrop when https) + one root `LazyColumn` with `statusBarsPadding()`; content padding is `start/end = spacing.screenHorizontal`, `top = 4.dp`, `bottom = LocalAniInsets.current.contentBottom`. `AniScreenHeader("Profile", statusBarsPadding = false, applyHorizontalPadding = false)` carries solid raised 48dp Settings and Edit profile icon buttons. No `AniGlassSurface`, legacy `GlassSurface`, `AniCard`, `AniPoster`, `EmptyState` or `AniActionRow` is used; all content uses `aniContentSurface`.
- **Identity card**: compact solid raised card with a 64dp avatar (`RemoteArtwork` only for https URLs, otherwise `AniBasicEmblem`), display name from `profileIdentity` (trimmed, blank falls back to "Your display name"), optional connected-provider badge, joined date, 3-line bio, character/studio line and favourite-genres line. Copy rules are unit-tested and Unicode-escaped.
- **Single tracking overview**: shown only when `profile.showStats`. While loading, only the header and `ProfileSkeleton` render, so zeros never flash. For a brand-new profile (`totalAnime == 0`), a compact solid onboarding card replaces all metrics/charts. For a tracked library, one solid raised card holds the 2×2 primary metrics (Titles, Episodes, Completed, Watching) from real state values, followed by one FlowRow of supporting facts: Watch time (`formatWatchTime`), Streak (`No streak`/`1 day`/`N days`), Avg rating (`formatRating` or `Not rated yet`), and conditionally Busiest year (only when non-null), Planned (only when > 0) and Collections (only when `showCollections` and count > 0). Each metric appears once; meaningful zeros stay visible in the primary grid while absent optional facts are omitted.
- **Status and genres**: solid cards appear only for a tracked library with non-empty real distribution data. Status distribution is one proportional bar with adaptive status colours and a legend of real counts; genres show the top five with progress bars relative to the highest count. No fake charts, achievements or duplicated grids.
- **Favourites rail**: rendered only when real favourites exist, as a keyed `LazyRow` of 108dp real-poster cards via `AniListPosterImage` with title and detail click (`onOpenAnime`). No invented favourites.
- **Accounts and sync**: "Connected accounts" heading with real linked-count subtitle; one solid row per `Provider.entries` (initial medallion, provider name, Connected dot/label or Connect chip, signed-in username or provider hint, 48dp sync icon for connected services). "Sync all accounts"/"Syncing…" primary action stays disabled without a connected account or while syncing; the Activity text action calls `onOpenActivity` once; `state.syncMessage` renders in a solid "Last sync report" card. Conflicts keep their real provider/reason meta, title, two snapshot columns and Keep local/Keep remote buttons; sync history keeps provider, trigger, relative time, status pill tone and imported/pulled/pushed/deleted/conflicts/failed line.
- **Settings shortcuts and footer**: one solid grouped card holds the four existing rows (Edit profile, Notifications, Settings, Appearance) with preserved copy and callbacks, separated by dividers. Footer keeps emblem, `AniBasic ${BuildConfig.VERSION_NAME}` and "Artwork-first anime discovery and tracking".
- **Loading, empty and error semantics**: `isLoading` shows the header plus `ProfileSkeleton(modifier, applyHorizontalPadding = false)`, which mirrors identity, overview card, status card, favourites rail, three account rows, sync row and grouped shortcuts with shared shimmer/tonal bones and no glass. The skeleton's default `applyHorizontalPadding = true` keeps `ProfileCustomizeScreen` unchanged. Empty stats use onboarding copy; absent optional sections are omitted; no retry is invented because the ViewModel exposes no profile load error.
- **Pure helpers and tests**: `ProfilePresentation.kt` is Compose-free (overview/identity/artwork policy, account hints/subtitles, sync labels/tones/history/relative time, conflict copy, stable keys) and `ProfilePresentationTest` adds 26 unit tests.

---

## 18. Anime Details screen pattern (Phase 3F)

`AnimeDetailsScreen.kt` is the reference migration for a Gilded Night title-detail screen; pure projection/copy rules live in `DetailsPresentation.kt`. ViewModel state, tracking actions, trailer launch, related navigation, credit-profile loading and notes persistence stay untouched. Staff & Credits was redesigned separately in Phase 3G (§19); the Details credits preview/callbacks remain as described here.

- **Layout and insets**: `AniScreenScaffold` + one root `LazyColumn` with content padding `bottom = LocalAniInsets.current.contentBottom`; artwork runs full-bleed behind the status bar. The hero content column and the floating top-control row each apply `statusBarsPadding()` so neither overlaps system bars. Section items use fixed keys (`hero`, `hero_meta`, `ranking_chips`, `add_actions`/`control_deck`, `synopsis`, `trailer`, `related`, `credits`, `facts`, `notes`), with `detailsRelatedKey` / `detailsCharacterKey` for rail and card identity.
- **Artwork hero**: `heightIn(min = 320.dp)` full-width hero using the real `AniListPosterImage` with vertical and horizontal `OverlayScrim` gradients (readable bottom gradient fading into the background). Bottom content: uppercase season/year · episode-count eyebrow (or format fallback) with a gold dot; `anime.preferredTitle` (respects the user's title-display setting); muted alternate title from `detailsAlternateTitle` (English/romaji only: skips duplicates, blanks and native Japanese script); optional solid raised score card from `detailsScore` showing `formatRating` value, provider label (`{PROVIDER} SCORE`), real score bars and an optional `GLOBAL #n` rank derived only from provider `RATED` all-time rankings. No score or rank is invented when the provider omits them.
- **Floating top controls (only glass)**: back, bookmark/add-to-library (`BookmarkAdd` when untracked, gold `Bookmark` when tracked; opens the status sheet) and overflow (`MoreHoriz`, only when tracked or credits exist) are `AniGlassSurface(AniGlassVariant.FLOATING_CONTROL, shape = CircleShape)` buttons. The overflow `DropdownMenu` opens on `contentSurfaceRaised` and keeps the existing actions: toggle favourite, `View Staff & Cast` (only when `detailsHasCredits`) and `Remove from library`.
- **Supporting chips**: compact solid `aniContentSurface` chips under the hero — status, first real studio and first genre from `detailsMetaChips`; provider ranking chips from the existing `extras.rankingChips(...)` rendered as solid pills only when the provider supplied them. No large capsule for every metadata item.
- **Add to Library / control deck**: untracked titles show one solid raised panel with `AniPrimaryButton` "Add to Library", a solid "Planning" status dropdown (`DropdownMenu` on `contentSurfaceRaised`, all `TrackingStatus.entries`) and a 44dp solid reminder button (existing Calendar-reminder snackbar). Tracked titles show one solid raised "In your library" deck: remove button, wrapped status pills from `TrackingStatus.entries` (with `detailsStatusHint` descriptions, selected state not colour-only), a solid episode control row (minus, editable `EpisodeNumberField`, `/ total` or `?`, filled +1) with `AniProgressBar` (or an "Episode total unknown" note), rating row (`Your rating`, `formatRating` or "Not rated yet", 0.5 minus/plus via `nudgeRating`), and a solid Favourite toggle row (`toggleable` with `Role.Switch` and real on/off toggle state, On/Off pill).
- **Synopsis and tags**: `SynopsisPanel` is a solid card with heading, `SynopsisParser` blocks with bold/italic annotations and expandable max-6-line text (`Read more`/`Show less` measured from real visual overflow, reduced-motion aware `animateContentSize`), or `DETAILS_SYNOPSIS_EMPTY` when blank. When `detailsTagList(anime.genres, anime.tags)` is non-empty, `DetailsTagSection` shows at most five case-insensitively de-duplicated tags with a "Show more"/"Show less" toggle and keeps the existing "View Staff & Cast" action when credits exist.
- **Trailer**: shown only when `state.showTrailers` and the real `extras.trailer` is playable; solid 16:9 frame with real preview artwork when present, `OverlayScrim` tint, 64dp play circle and the existing safe-YouTube-id → in-app player / external-URL fallback.
- **Related anime**: heading + subtitle only when `extras.relations` is non-empty; the related rail uses 128dp real-poster cards with format/episode meta and the existing `viewModel.openRelated` click. While `state.relatedLoading`, the real rail is replaced by `RelatedSkeletonRail` (three tonal poster placeholders with shared shimmer); the real list returns when loading ends.
- **Credits preview (behavior preserved, later phase owns full redesign)**: `CreditsSection` stays gated by `detailsHasCredits` (real staff, characters or studios) and keeps its existing authors/creators, studio chips, staff rows, character cards with voice actors, sheet callbacks and "View all" navigation. Only surface classes were migrated: `CreditRow`/`CharacterCreditCard` use `aniContentSurface`, voice-actor rows use `contentSurfaceRaised`, and studios use a local solid `CreditStudioChip` (48dp, press scale) instead of legacy `AniPill`.
- **Facts and notes**: `FactsCard` is a solid card of divided label/value rows built by `detailsFacts` (only real populated fields; unknown episode count is stated honestly as "Unknown / ongoing"; themes capped at six; catalog provider always shown). When a library entry exists, `NotesCard` is a solid card with a multiline notes draft, dirty-state Save action calling `viewModel.updateNotes(notesDraft.trim())` and the existing `LaunchedEffect` sync that never overwrites unsaved edits.
- **Error, loading and sheets**: a missing title shows `DetailsErrorPanel` (solid raised card with real message, existing fallback copy, Try again and a floating-glass back control). While loading, the body uses the rewritten `DetailsSkeleton`, which mirrors hero (min 320dp), meta/ranking chips, action card, synopsis/tags cards, trailer 16:9, related rail, credits rows and facts card using only the shared shimmer and tonal bones — no glass. Status sheet and remove dialog use solid `contentSurfaceRaised`; remove-dialog queue note, matching credit-profile guard and sheet retry/open actions are unchanged.
- **Glass restraint**: only the hero floating controls (and the error panel's floating back control) use `AniGlassSurface`; every content card, chip, control deck, row, section and sheet uses `aniContentSurface`/`contentSurfaceRaised`. Pure helpers in `DetailsPresentation.kt` are unit-tested by `DetailsPresentationTest` (21 tests).

---

## 19. Staff & Credits screen pattern (Phase 3G)

`CreditsScreen.kt` is the reference migration for a Gilded Night credit roster; pure grouping, projection and copy rules live in `CreditsPresentation.kt`. `CreditsViewModel` is untouched: `uiState` (anime/loading/error), `creditProfile` cache/retry/close and `openCreditProfile`/`closeCreditProfile`/`retryCreditProfile` are used as before. The catalog is AniList only; the screen never invents producers, licensors, publishers, broadcasters, distributors, character↔VA links, voice languages, roles or destinations.

- **Layout and insets**: `AniScreenScaffold(artworkUrl = rememberAniListPosterUrl(anime))` hosts one root `LazyColumn` with content padding `bottom = LocalAniInsets.current.contentBottom`. Status-bar inset is applied once via `statusBarsPadding()` on the header item (and loading/empty columns), not on the scaffold. Fixed keys: `header`, `tabs`, then per-tab lazy items — staff: `staff_featured`, `staff_crew_label`, `staff_<name hash>`, `staff_toggle`, `staff_empty`, `staff_no_match`; cast: `cast_label`, `cast_<remoteId|index>_<name hash>`, `cast_empty`, `cast_no_match`; production: `production_studios_label`, `studio_<name hash>`, `production_source_label`, `production_source`, `production_empty`, `production_no_match`. No nested vertical lazy layout.
- **Header**: compact solid top bar with 48dp circular Back and Search/Close controls (`aniContentSurface` raised, press scale, `Role.Button`), the heading `Staff & Credits` and the anime title subtitle from `creditsSubtitle` (`anime.preferredTitle`). No oversized hero. Opening search shows a solid pill field with search icon, `Search credits…` placeholder, IME Search action and a 48dp clear button; closing clears the query.
- **Segments**: `Main Staff`, `Cast` and `Production` (`CreditsTab.entries`) are always offered in a solid pill track (`heightIn(min = 48.dp)`), each segment `selectableGroup`/`Role.Tab` with `selected` semantics and 44dp+ inner height. Selected state is not colour-only (gold tint/border, leading gold dot, bold weight). Selected tab, query and search-open state survive recreation via `rememberSaveable`.
- **Main Staff**: `groupStaffCredits` groups one person's multiple catalog credits by trimmed case-insensitive name, preserving catalog order and every exact provider role. `splitFeaturedStaff(filteredGroups, 2)` features up to two people by real role semantics (`staffRolePriority`: 0 original creator/story, 1 primary director — Director/Chief/Series/General/Supervising/Overall/Co-director only, excluding animation/episode/assistant/sound/art/department directing — 2 series composition/screenplay/script, 3 character design, 4 production/producer, 5 other; word-boundary regex avoids misclassifying `Storyboard`/`Original Character Design`). Featured cards (`heightIn(min = 132.dp)`, raised, 56dp portrait/initials) show exact joined roles (`staffRoleSummary`, ` · `) and open the credit sheet. Remaining people render as 68dp structured rows (44dp portrait/initials, exact roles, chevron); the first four show with a `N more crew members` / `Show fewer crew` footer. Blank names are skipped; blank roles render no role line.
- **Cast**: each `CharacterCredit` is one solid card with a separately clickable character row (52dp portrait/initials, `Character` label, name, human role from `characterRoleLabel` for `MAIN`/`SUPPORTING`/`BACKGROUND`/raw text, chevron, `onClickLabel = "Open character profile for <name>"`) and a `Voiced by` column of separately clickable VA rows (32dp portrait, VA name, `Voice of <character>`, explicit language badge from `voiceActorLanguage` — blank becomes `Language not listed`, never `Japanese`, chevron, `onClickLabel = "Open voice actor profile for <name>"`). Every real VA is rendered and no primary actor is chosen. Sheet targets stay distinct: `characterCreditInfo` (`CreditKind.CHARACTER`, real character id, description/otherWorks list every VA + language, AniList character search URL) and `voiceActorCreditInfo` (`CreditKind.STAFF`, real VA id, role `"<language> voice of <character>"`, AniList staff search URL).
- **Production**: organisations are separate from people. Only real main studios (`productionStudios`: trimmed, blank-dropped, case-insensitively de-duplicated) and real `sourceMaterial` (`productionSource` via `mediaSourceLabel`) appear. Studio rows use the organisation row (44dp initials fallback because the provider supplies no company logos, role `Animation studio`, chevron) and open `studioCreditInfo` (`CreditKind.STUDIO`, positive `studioIds` id or null, co-credited studios as other works, AniList studio search URL). Source renders as a non-clickable solid `Source material` card. No producer/publisher/licensor/broadcaster relationships are invented.
- **Local search**: filtering is in-memory only (`filterStaffGroups`, `filterCastCredits`, `filterProduction`); no network requests. Staff matches name or exact role text; Cast matches character name/role label or any VA name/language and keeps all of the character's VAs; Production matches studio name or the literal role wording `animation studio`, plus source label / `source material` / `production`. The selected tab is preserved across queries. A filtered-empty tab shows `No credits match "<query>".` (`creditsSearchEmptyMessage`), distinct from genuine per-category empty copy (`emptyCopyFor`).
- **Loading, empty and error states**: loading (`state.isLoading && anime == null`) shows the real top bar with a `Loading credits…` subtitle and `CreditsSkeleton`, which mirrors the tab track (48dp), two featured cards (132dp), a section label and four crew rows (68dp) using the shared shimmer and tonal bones only (no fake data, no glass, no empty flash). A missing title after loading shows `Credits unavailable` with a `Go back` action; the ViewModel exposes no credits-load error/retry, so no retry is invented. Credit-profile loading/error/retry inside `CreditInfoSheet` is unchanged, guarded by `kind` + `remoteId` matching the open sheet; closing clears the sheet and calls `closeCreditProfile()`. Cancellation is not swallowed.
- **Credit sheet and links**: every roster card/row opens `CreditInfoSheet` via `openCreditProfile`. `onOpenUrl` opens the real AniList search/source URL externally (`openCreditUrl`, `runCatching` + `ACTION_VIEW`); `onOpenWork` opens `work.siteUrl` when non-blank; `onOpenCharacter` opens a nested character sheet only for a positive real character id. `CreditInfoSheet` is unchanged.
- **Accessibility and glass restraint**: portraits use `"Portrait of <name>"`, `"Character portrait of <name>"`, `"Voice actor portrait of <name>"` or `"Studio logo for <name>"` only for real images; initials fall back to one/two letters (or `?`) with `clearAndSetSemantics {}` so they are not announced as meaningless images. Section labels use `heading()`; tabs expose `Role.Tab` + selected; cards/rows expose `Role.Button` with descriptive `onClickLabel`s; controls meet 44–48dp targets (icon buttons 48dp, tabs 44dp inner/48dp track, VA rows 52dp, person/organisation rows 68dp, featured cards 132dp). Text wraps/truncates with `maxLines`/`TextOverflow.Ellipsis`. No `AniGlassSurface`, legacy `AniPill`, blur or glow is used; surfaces are solid `aniContentSurface`/`surfaceVariant`; press feedback uses shared `pressScale`.
- **Pure helpers and tests**: `CreditsPresentation.kt` is Compose-free (tabs/empty copy, role priority/word-boundary detection, featured split, grouping, initials, character/VA labels, filtering, production helpers, stable lazy keys, URL encoding with `%20`, `CreditInfo` builders, subtitle) and `CreditsPresentationTest` adds 12 tests alongside the unchanged `CreditsGroupingTest` (5 tests).

---

## 20. Shared settings & content primitives (Phase 3I)

Phase 3I extracts the reusable Gilded Night presentation pieces that the remaining screen migrations depend on. No screen workflow, ViewModel, repository, navigation, persistence key or dependency changed.

### New / extracted components

| Component | File | Responsibility / intended consumers |
| --- | --- | --- |
| `AniSettingsSectionLabel` | `ui/components/SettingsComponents.kt` | Grouped settings heading using `AniType.sectionTitle`, heading semantics and spacing tokens. Settings family (`SectionLabel` alias in `SettingsScreen.kt`). |
| `AniSettingsCard` | `ui/components/SettingsComponents.kt` | Solid grouped settings panel on `aniContentSurface` (no glass), radius `MaterialTheme.shapes.large`. Settings family (`SettingsCard` alias). |
| `AniSettingsToggleRow` | `ui/components/SettingsComponents.kt` | Title + supporting description + trailing switch; switch is the only toggle target; >=48dp minimum row height. Settings family (`ToggleRow` alias). |
| `AniSettingsLinkRow` | `ui/components/SettingsComponents.kt` | Navigation/dialog settings row with leading icon tile, title, subtitle, trailing chevron, `Role.Button` and `pressScale`. Settings family (`SettingLinkRow` alias). |
| `AniContentCard` | `ui/components/ContentComponents.kt` | Solid content container on `aniContentSurface` with configurable shape, `raised` and padding; replaces legacy glass `AniCard` for future content cards/notices. |
| `AniEmptyState` | `ui/components/ContentComponents.kt` | Compact solid empty state: gold medallion icon, heading, message and optional single primary action. Follows the Library/Discover pattern. |
| `AniErrorState` | `ui/components/ContentComponents.kt` | Compact solid error state: error medallion, heading, message and single retry action. |
| `AniAccentSwatch` | `ui/components/ContentComponents.kt` | Shared accent swatch: 38dp circle inside a >=48dp target, optional caption, `Role.RadioButton` + `selected`, selected ring + inner ink dot (never colour alone). Used by `AccentColorPicker` and the Settings appearance swatches. |
| `AniActionPill` | `ui/components/AniComponents.kt` | Imperative action pill with `Role.Button` and no selected state; `primary` gold fill or tonal solid surface, optional icon, disabled state. Use for Connect/Disconnect/Clear/Retry/Load more/Add to collection. |

### Usage rules

- **Pills:** `AniPill` remains the single-choice/filter control (`Role.Tab` + `selected`). Never use it for imperative actions — use `AniActionPill` so screen readers announce a button, not a tab. Phase 3I migrated the existing action call sites in Settings, Browse and Recommendations only; selection pills stay `AniPill`.
- **Settings surfaces:** use `AniSettingsCard` + `AniSettingsLinkRow` / `AniSettingsToggleRow` and `AniSettingsSectionLabel`. Legacy `internal` names (`SectionLabel`, `SettingsCard`, `SettingLinkRow`, `ToggleRow`) in `SettingsScreen.kt` are thin aliases so existing screens (Appearance, NotificationSettings, ProfileCustomize, Collections) pick up the solid primitives without import churn; they should be replaced with the `AniSettings*` names during each screen's own redesign.
- **Solid content:** prefer `AniContentCard` / `AniEmptyState` / `AniErrorState` for new or redesigned content. Legacy `AniCard`, `EmptyStateView` and `ErrorStateView` remain unchanged so already-migrated screens are not regressed; `Phase3NoticeCard` now renders on `AniContentCard`.
- **Accents:** `AniAccentSwatch` is the only accent swatch implementation for new work; `AccentColorPicker` uses `accentSwatchRows`, `accentColorContentDescription` and `accentSwatchContentDescription` (Compose-free helpers in `ContentComponents.kt`).
- **Previews and tests:** preview-only states live in `ui/components/SharedComponentsShowcase.kt` (not wired into navigation, no app data); `SharedComponentsTest` covers the pure accent-grid/description helpers. Compose interaction tests remain a documented gap until a Compose test rule is configured.
- **Still deferred:** screen redesigns (3J–3O), destructive-action confirmations, dialog error placement, appearance-editor ownership, and legacy `AniCard`/`EmptyStateView`/`ErrorStateView` call-site migration.

---

## 21. Collections screen pattern (Phase 3J)

`CollectionsScreen.kt` and `CollectionDetailScreen.kt` are the reference migration for a Gilded Night content-management flow: solid cover cards and poster rows on `AniContentCard`, dialogs on the raised solid surface, and dialog-scoped errors. Compose-free rules live in `CollectionPresentation.kt`; shared dialogs live in `CollectionDialogs.kt`. Routes, navigation callbacks, `Phase3Repository` collection operations, `LibraryRepository` candidates and ordering semantics are unchanged.

- **Collections list**: `AniScreenScaffold` + one `LazyColumn` with `LocalAniInsets.current.contentBottom`; compact `AniScreenHeader` with the real `collectionsSubtitle` count and a filled Add `AniIconButton`. Loading uses `CollectionsSkeleton` mirroring the real cover card (152dp cover bone, text bones, two action bones) inside one `SkeletonShimmer`. Empty uses solid `AniEmptyState` (`Bookmarks`, "No collections yet", "New collection"). Cards use `AniContentCard` with a 152dp cover (real cover URL -> first item poster URL -> accent gradient + initial; never invented art), ink scrim, display title, optional description, real count + visibility + accent dot, a solid 3dp accent strip, and `AniActionPill` Open (primary) / Edit / Delete. The cover is clickable (`Role.Button`, "Open <name>" label, press-scale). Keys are `col_<id>`.
- **CollectionDetail overview and list**: compact header with the collection name; `CollectionDetailSkeleton` (overview card + three poster rows) while loading; solid `AniEmptyState` for not-found and empty collections. The overview is an `AniContentCard` with real cover/initial, 4dp accent strip, description, count + visibility metadata (plain text, not fake filter pills), an honest public-flag note when public, and a wrapped `FlowRow` of `AniActionPill`s (Add anime primary, Edit, Delete). `SectionHeading` renders "In this order" with the real count plus `Use the arrows to change the order.`. Rows are solid `AniContentCard`s keyed `cd_item_<animeId>`: zero-padded position, 60x84 real poster (opens the anime, single `RatingBadge`), 2-line title (also opens), `collectionItemMeta` (year + up to two genres; the rating is never repeated), and always-visible up/down/remove `AniIconButton`s. Move up is disabled on the first row and Move down on the last via `canMoveCollectionItemUp/Down`; disabled uses `AniIconButton(enabled = false)` (`disabled()` semantics, 0.38 alpha, no press scale). Labels: "Move <title> up/down", "Remove <title> from collection", "Open <title>". Order is repository-driven, so it survives recomposition.
- **Dialogs on the raised solid surface**: `CollectionEditorDialog` (heading, inline error slot at the top, name max 80, description max 400, https-only cover URL with `KeyboardType.Uri`, `AccentColorPicker`, `AniSettingsToggleRow` public toggle with honest "nothing is uploaded" copy, `AniActionPill` Create/Save + Cancel), `CollectionDeleteDialog` (real saved-title count, promises library/tracking/provider safety, error-coloured Delete + Keep `TextButton`s at >= 48dp), and `CollectionPickerDialog` (bounded `LazyColumn` at 42% of window height coerced >= 160dp, stable `picker_<animeId>` keys, inline error + Try again first, 64dp rows with 38x54 real poster/initial and real tracking status, `Role.Button` + "Add <title>" click label, Close pill). `LocalAniSurfaces.current.contentSurfaceRaised` is the dialog container colour.
- **Dialog-scoped errors (H-01 rule)**: validation and in-dialog operation failures render inside the owning dialog through `CollectionDialogError` (error-tinted panel, `ErrorOutline`, `LiveRegionMode.Polite`, optional `Try again` `AniActionPill`). State stays small and dialog-scoped: `editorError`, `pickerError`, plus a retry candidate for the picker. The screen-level `Phase3NoticeCard` is reserved for results visible after a dialog closes (success or delete failure); `message` is null whenever a dialog-scoped error is set, so the same failure is never shown both behind and inside a dialog. Opening or dismissing a dialog clears its stale error; success closes the dialog, clears its error and then sets the success message. Errors name the failed operation ("Couldn't create/save/delete the collection...", "Couldn't add <title>. Try again.", "Couldn't remove/reorder that title. Try again.").
- **Reordering copy (H-02 rule)**: never tell users to drag when only arrows exist. Use `COLLECTION_REORDER_INSTRUCTION` / `collectionOrderSubtitle` / `COLLECTION_EMPTY_MESSAGE`. Do not hide boundary controls; render them disabled instead. Do not add drag-and-drop to satisfy copy.
- **Shared pieces reused**: `AniContentCard`, `AniEmptyState`, `Phase3NoticeCard`, `AniActionPill` (actions only; `AniPill` stays selection/filter), `AniIconButton`, `AniSettingsToggleRow`, `AccentColorPicker`, `AniScreenHeader`, `AniScreenScaffold`, `RatingBadge`, `SectionHeading`, `RemoteArtwork`, `SkeletonShimmer`/`SkeletonBone`. `AniIconButton` gained only an optional `enabled = true` parameter; all existing callers are unaffected.
- **Pure helpers and tests**: `CollectionPresentation.kt` (limits, validation, messages, reorder copy, boundary guards, labels, meta excluding rating, cover/initial, positions, stable keys) is covered by `CollectionsPresentationTest` (14 tests). `CollectionsViewModelTest` (6) and `CollectionDetailViewModelTest` (10) cover the H-01 state transitions (inline validation/failure, retry, stale clearing, no behind-dialog message) and preserved operations using test-only fakes.

### Status (Phase 3J)

Implemented and validated on `anibasic-gilded-night-ui` (uncommitted, based on `326e4ab`): 46 suites / 415 tests green, lint 0 errors / 37 warnings / 1 hint (baseline unchanged), debug assemble successful with `-x exportVersionedDebugApk`, `git diff --check` clean. H-01 for Collections + CollectionDetail and H-02 are resolved for these two screens; the Recommendations picker still has H-01 (planned for the Recommendations phase). Device/emulator, TalkBack, large-font and landscape QA remain unperformed (`adb-unavailable`), and Compose interaction tests remain unconfigured. See `PHASE_3J_VALIDATION.md`.

---

## 22. Settings & Appearance pattern (Phase 3K)

`SettingsScreen.kt` and `AppearanceScreen.kt` are the reference migration for settings-style screens: compact header, solid grouped `AniSettingsCard` sections with `AniSettingsSectionLabel`, shared Phase 3I primitives, and a shared destructive-confirmation flow. Compose-free rules live in `SettingsPresentation.kt` and `AppearancePresentation.kt`; dialogs live in `SettingsDialogs.kt`. Routes `settings` / `appearance`, both Profile entry points, the Settings → Appearance link row, DataStore keys and ViewModel persistence behavior are unchanged.

- **Settings layout**: `AniScreenScaffold` + one `LazyColumn` with `LocalAniInsets.current.contentBottom`; compact `AniScreenHeader` ("Settings"); `Phase3NoticeCard` only for screen-level results; solid cards for Appearance, Accounts, Catalog & sync, When devices disagree and Data on this device; footer with real version name/code. `AniPill` is used only for selection; `AniActionPill` for Connect/Disconnect/Clear; `AniAccentSwatch` for accents; `AniSettingsToggleRow` for booleans; `AniChoiceRow` for conflict-policy radios.
- **Appearance layout**: compact header ("Look & feel"); grouped solid cards for Theme & colour, Surface style, Motion, Layout & typography, Navigation bar, Discover sections and Reset & restore. Style presets use compact real previews built from app preview/surface/accent tokens. All accent swatches use `AniAccentSwatch` (the private `AccentDot` was removed); `AniPill` stays selection-only.
- **Destructive confirmations (M-05 rule)**: Disconnect provider, Clear search history, Reset theme & colours, Reset surface style, Reset layout & type and Reset everything must open `DestructiveConfirmDialog` on `LocalAniSurfaces.current.contentSurfaceRaised` and never execute on open. Cancel/Back/outside dismissal are no-ops on data; Cancel is the safe default; confirm is error-coloured, shows a spinner and disables both buttons while busy, and the ViewModel guards against repeat confirm/request/dismiss. Success closes the dialog and sets a success notice; failure keeps the dialog open with `SettingsDialogError` (polite live region). Harmless changes and Restore previous look do **not** require confirmation. Old direct ViewModel APIs remain for compatibility, but screens use request → confirm.
- **Move-up boundary (M-08 rule)**: never leave an immovable Move-up control clickable. `HomeSectionRow` uses `AniIconButton(enabled = !isFirst, onClick = onMoveUp)`; `AniIconButton` provides disabled semantics, 0.38 alpha and no press scale. Do not add a manual dim tint. Pure `canMoveHomeSectionUp` / `moveHomeSectionUp` guard first/missing sections and return the same list so no write occurs.
- **ChoiceRow semantics (L-04 rule)**: `AniChoiceRow` + `ChoiceRowKind` (Radio, Checkbox, Switch, Action, Info) + pure `choiceRowSemantics` / `choiceRowOnClick` in `SettingsComponents.kt`. Radio rows use `selectable` with `Role.RadioButton` + selected, a single row click target, `RadioButton(onClick = null)` and >=48dp height; action rows use `Role.Button` without selected; toggles expose toggle state; info rows have no role and no click; disabled rows expose `disabled()` and drop the callback. Never use `Role.Tab` for ordinary settings actions.
- **Dialog extraction**: `SettingsDialogs.kt` owns `DestructiveConfirmDialog`, `SettingsDialogError`, `KitsuSignInDialog`, `AniListCallbackDialog` and `AniListSignInDialog`. Auth fields clear before submit/dismiss; the AniList WebView configuration (including JavaScript enabled) is preserved, so the existing `SetJavaScriptEnabled` lint warning moves with it.
- **Ownership (M-04)**: appearance editing is intentionally duplicated (Settings inline theme/accent/title-language controls vs. the full Appearance screen). Both share `PreferencesRepositoryImpl` keys (`ui.appearance_settings_v1`, `ui.previous_appearance_v1`, `ui.search_history`, `ui.preferred_title_language`). No consolidation was performed; choose a canonical owner in a future phase before removing either set of controls.
- **Pure helpers and tests**: `SettingsPresentationTest` (6), `AppearancePresentationTest` (11), `SettingsComponentsTest` (7), `SettingsViewModelTest` (8), `AppearanceViewModelTest` (14) — 46 JVM tests covering confirmation no-op/cancel/confirm/busy/failure, persistence keys and shared state, Move-up boundaries/order, reset scope isolation, ChoiceRow semantics and copy. Compose interaction tests remain unconfigured. Device/emulator, TalkBack, large-font and landscape QA remain unperformed (`adb-unavailable`).

### Status (Phase 3K)

Implemented and validated on `anibasic-gilded-night-ui` (uncommitted, based on `f82a45e`): 51 suites / 461 tests green, lint 0 errors / 37 warnings / 1 hint (baseline unchanged; only pre-existing AniList WebView warning moved into `SettingsDialogs.kt`), debug assemble successful with `-x exportVersionedDebugApk`, `git diff --check` clean. M-05 and M-08 are resolved for Settings and Appearance; L-04 has the shared `AniChoiceRow` foundation; M-04 duplication is documented and awaits an owner decision. See `PHASE_3K_VALIDATION.md`.

---

## 23. Notification settings & profile customization pattern (Phase 3L)

`NotificationSettingsScreen.kt` and `ProfileCustomizeScreen.kt` complete the settings/profile family migration: compact header, grouped solid `AniSettingsCard` sections, `AniContentCard` list rows, and checkbox/radio `AniChoiceRow` controls instead of `AniPill`. Compose-free rules live in `NotificationPresentation.kt` and `ProfileCustomizePresentation.kt`. Routes `notifications` and `profile/edit`, `onBack` callbacks, entry points, ViewModel persistence/scheduling behavior and the compatibility aliases in `SettingsScreen.kt` are unchanged; no shared component source was modified.

- **NotificationSettings layout**: `AniScreenScaffold` + one `LazyColumn` with `LocalAniInsets.current.contentBottom`; compact "Smart alerts" header; real `ListRowsSkeleton` while `state.isLoading`; solid `AniContentCard` system-access card (status dot + label, single primary `AniActionPill` only when blocked); grouped `AniSettingsCard` sections for Master switch, Categories, Timing, Quiet hours, Title filter and Recent alerts; footnote. Boolean preferences use `AniSettingsToggleRow`, timing/quiet hours use bounded stepper rows with disabled `AniIconButton`s (38dp painted, 48dp target), separators use `AniDivider`.
- **Lazy lists (M-06 rule)**: watching titles in the title filter are top-level lazy `items` keyed `notif_title_<animeId>` (solid `AniContentCard` + checkbox `AniChoiceRow` with episode progress), never an eagerly composed list. Show the real selected/total summary only when `selectedOnly` is on; keep the empty-hint card for an empty watching list.
- **Recent alerts (H-03 rule)**: never render `dedupeKey` or the raw stored type string. `notificationAlertSubtitle(entry, watchingTitles)` uses the stored type/timestamps plus an optional Watching-title lookup by `animeId`; unknown types fall back to "Notification" / "Delivered on this device". `notificationTypeLabel` maps known types to friendly labels; `formatNotificationStamp` formats in the device time zone by default (an explicit zone, such as UTC in tests, can be passed) and hides missing timestamps.
- **Permission and scheduling**: no runtime permission request on open; the blocked-state action on API 33+ launches `POST_NOTIFICATIONS` (explicit `Build.VERSION.SDK_INT >= TIRAMISU` guard keeps lint clean), otherwise opens `ACTION_APP_NOTIFICATION_SETTINGS`; `LifecycleResumeEffect` re-checks access on resume; allowed state shows no action. The screen never claims a notification was scheduled or delivered. ViewModel updates remain ordered (save then `NotificationScheduler.sync`), master-off cancels unique work `anibasic_notification_check`, master-on updates the unique periodic work.
- **L-03 limitation**: `NotificationSettingsViewModel` has no load/save error state, so the screen adds no invented error card or retry action. Documented as a remaining limitation for a future contract change.
- **ProfileCustomize layout**: compact "Edit profile" header; `ProfileSkeleton` while loading; dismissible `Phase3NoticeCard` for `state.message`; solid raised `AniContentCard` live preview using `profileIdentity`, https-only avatar/banner, `AniBasicEmblem` fallback and an accent banner gradient; grouped solid cards for Identity (inline avatar/banner validation, bio counter), Favourite anime (lazy `pc_anime_<id>` rows with real poster + checkbox `AniChoiceRow`), Favourite genres (checkbox rows with real counts), Favourite character and studio, Accent and theme preference (shared `AccentColorPicker` / `AniAccentSwatch`, radio `AniChoiceRow` for `ThemeMode`, honest "not applied app-wide yet" copy), Stats (real stored `ProfileStats` + show toggles), Visibility (local-only public flag), and a full-width `AniPrimaryButton` Save block disabled while saving.
- **Profile draft/save rule**: the draft stays in the ViewModel `StateFlow` across recomposition; edits truncate at existing limits (40/200/60, 6 anime, 5 genres); blank URLs clean to null; https-only validation runs avatar-first; `save()` ignores calls while loading or `isSaving`, sets `isSaving` before launching `runSuspendCatching { saveProfile(clean) }`, and shows honest success/failure copy. Cancel/Back never saves or clears the stored profile. There is no image picker and none was added.
- **Semantics rule**: multi-select options (watching titles, favourite anime, favourite genres) use `AniChoiceRow(ChoiceRowKind.Checkbox)`; theme single-choice uses `AniChoiceRow(ChoiceRowKind.Radio)`; the permission action uses `AniActionPill`. Do not use `AniPill`/`Role.Tab` in these flows; selection is never conveyed by colour alone.
- **Pure helpers and tests**: `NotificationPresentationTest` (13), `NotificationSettingsViewModelTest` (5), `ProfileCustomizePresentationTest` (9), `ProfileCustomizeViewModelTest` (7) - 34 JVM tests with shared fakes in `Phase3ScreenTestFakes.kt`. Compose interaction tests remain unconfigured; device/emulator, TalkBack, large-font and landscape QA remain unperformed (`adb-unavailable`).

### Status (Phase 3L)

Implemented and validated on `anibasic-gilded-night-ui` (uncommitted, based on `0590867`): 55 suites / 495 tests green, lint 0 errors / 37 warnings / 1 hint (baseline unchanged; no findings in Phase 3L files), debug assemble successful with `-x exportVersionedDebugApk`, `git diff --check` clean. H-03 and the scoped M-06 lists are resolved; M-03/L-02 are resolved for these two screens; L-03 remains documented (no NotificationSettings error surface). See `PHASE_3L_VALIDATION.md`.

---

## 24. Recommendations screen pattern (Phase 3M)

`RecommendationsScreen.kt` and `RecommendationsViewModel.kt` are the reference migration for an on-device recommendation feed: solid Gilded Night cards, a truthful refresh busy state, wrapping imperative action rows and a dialog-owned picker error. Compose-free rules live in `RecommendationsPresentation.kt`; the collection picker lives in `RecommendationsCollectionPickerDialog.kt` and the initial-load skeleton in `RecommendationsSkeleton.kt`. Route `recommendations`, Discover entry, `onBack`/`onOpenAnime` callbacks, `RecommendationEngine` computation, ranking, cache key `recs_v1_<PROVIDER>`, provider fallback and repository contracts are unchanged; no shared component source was modified.

- **Layout and header:** `AniScreenScaffold` + one `LazyColumn` with `LocalAniInsets.current.contentBottom`; compact `AniScreenHeader` ("Recommended for you.") with the real provider-aware "computed on this device, not a remote recommendation service" subtitle and the local refresh control as trailing content. Stable keys preserve `rec_top`, `rec_loading`, `rec_message`, `rec_hint`, `rec_empty`, `rec_head_<SECTION>`, `rec_<SECTION>_<animeId>` and add `rec_picker_collection_<id>`.
- **Truthful refresh (M-01):** `isLoading` is initial load only (`!hasLoadedOnce`); `isRefreshing` is any fetch in flight. `refresh()` sets the busy state and clears the stale message synchronously before launching, ignores duplicate calls while `loadJob` is active, keeps existing sections visible during a manual refresh, rethrows `CancellationException`, converts other throwables to an honest error, sets `hasLoadedOnce` only on non-cancelled completion, and always clears both flags in `finally`. `recompute()` never owns loading flags. While busy the header control is a non-clickable 48dp disabled button ("Refreshing recommendations") holding a 44dp solid raised surface + 20dp `CircularProgressIndicator`; when idle it is the enabled `AniIconButton` ("Refresh recommendations"). The empty state offers Refresh only when no refresh is already running and switches to refreshing copy while busy.
- **Content and states:** initial load uses `RecommendationsSkeleton` (two section + two-card sketches with poster/title/meta/reason and wrapping action bones, shared shimmer, no fake data); no empty-state flash. `Phase3NoticeCard` renders real provider/cache/partial/result notices ("Cached picks" vs "Recommendation notes") and the empty-library hint; it is suppressed while the picker dialog is open. Empty uses solid `AniEmptyState` with `Lightbulb`. Cards use solid `AniContentCard` with a 76x108 real `RemoteArtwork` poster, a clickable poster/title block (`Role.Button`, "Open <title>", press-scale), one `RatingBadge` only when the model has a rating, `recommendationMetaLine` (format/year/episodes; never repeats the score), a direct `Lightbulb` reason row (no nested glass), and wrapped action groups.
- **Wrapping and imperative semantics (M-02/M-03):** the Like/Dislike/Hide and Add to Planned/Add to collection groups are `FlowRow`s with `fillMaxWidth()` and 8dp horizontal + vertical spacing; the final card padding provides bottom spacing. All are imperative `AniActionPill` buttons (`Role.Button`, no `selected`, no `Role.Tab`); no `AniPill` remains in Recommendations because there are no selectable filter controls. Feedback labels reflect the active reaction without relying on colour: `Like`/`Remove like`, `Dislike`/`Remove dislike`, `Hide`/`Unhide`. Tapping the active reaction still clears it.
- **Picker errors (H-01) and lazy rows (M-06):** `pickerError`, `pendingCollectionId` and `collectionAddJob` are screen-scoped ViewModel state. Requesting with no collections sets the existing screen message; otherwise the candidate opens with stale errors/messages cleared. `addToCollection` guards a duplicate in-flight job, clears state synchronously, uses `runSuspendCatching` + `ensureActive()` so cancellation propagates, and on failure keeps the candidate/id, stores "Couldn't add <title> to <collection>. Try again." in `pickerError` and keeps `message = null`. Success/already clear the picker and set the post-close notice; `retryAddToCollection` repeats the same collection and candidate; dismiss cancels the job and clears candidate/id/error. The dialog uses `LocalAniSurfaces.current.contentSurfaceRaised`, renders the error panel (error tint, `ErrorOutline`, `LiveRegionMode.Polite`, optional "Try again" `AniActionPill`) above a `LazyColumn` bounded to 42% of window height (min 160dp), and uses 56dp collection rows with `Role.Button` + "Add <title> to <collection>" labels and a "Cancel" `AniActionPill`.
- **Pure helpers and tests:** `RecommendationsPresentationTest` (7) covers refresh mapping, empty action/copy, header/notice copy, rating exclusion, keys, feedback labels and picker copy; `RecommendationsViewModelTest` (17) covers initial/manual refresh busy, duplicates, provider/unexpected failure, cancellation, picker failure/retry/success/already/dismiss/cancellation/duplicate/no-collections and preserved feedback/Planned behavior - 24 new tests with screen-local fakes (no shared fake or dependency changed). Compose interaction tests remain unconfigured.

### Status (Phase 3M)

Implemented and validated on `anibasic-gilded-night-ui` (uncommitted, based on `a8e1e4a`): 57 suites / 519 tests green (baseline 55/495), lint 0 errors / 37 warnings / 1 hint (baseline unchanged; no Recommendations findings), debug assemble successful with `-x exportVersionedDebugApk` (23,941,060 bytes, SHA-256 `0963D4649DB917EBB2AB384C0C505F5E838BBA500235744BADE9EB778D33362E`), `git diff --check` clean. The remaining Recommendations instances of H-01, M-01, M-02, M-03, L-01 and scoped M-06 are resolved. Device/emulator, TalkBack, large-font, landscape and preview QA remain unperformed (`adb-unavailable`), and picker rows have no per-row busy indicator while an add is in flight (ViewModel ignores duplicates). See `PHASE_3M_VALIDATION.md`.

---

## 25. Activity & Browse screens pattern (Phase 3N)

`ActivityScreen.kt` and `BrowseScreen.kt` are the reference migrations for data-heavy history and catalog screens: solid Gilded Night cards, a lazily flattened Activity timeline, stable identity-based Browse grid keys, shared content inset clearance and single-grid scrolling. Compose-free rules live in `ActivityPresentation.kt` and `BrowsePresentation.kt`; initial-load sketches live in screen-local `ActivityLoadingSkeleton.kt` and `BrowseSkeleton.kt`. `ActivityViewModel`, `BrowseViewModel`, routes `activity`/`browse?category={category}`, callbacks and navigation are unchanged; no shared component source was modified.

- **Activity layout and header:** `AniScreenScaffold` + one `LazyColumn` with `top = 4.dp` and `bottom = LocalAniInsets.current.contentBottom`; existing `AniScreenHeader` title/subtitle ("Your episode history" + local-data explanation). Horizontal spacing uses `LocalAppSpacing.current.screenHorizontal` and section gaps use `sectionGap`; card paddings use `AniSpacingScale`.
- **Activity overview (solid):** raised `AniContentCard` with the 116dp Canvas completion ring (kept `"Overall completion N percent"` semantics; sweep gradient uses `LocalAniWorld.current.accentSecondary`), three real metrics (Episodes/Hours/Completed), the `≈ <watch time> tracked · <streak> streak` summary and "Watch time estimated at 24 min per episode"; below, three solid `ActivityMetricTile`s for Watching, Avg rating (`formatRating` or `—`) and Day streak. Watch-time text uses minutes under an hour, floored hours otherwise.
- **Activity sections:** status mix ("Where your titles sit", only when `librarySize > 0`) = solid card with a proportional segmented bar + wrapping `FlowRow` label/count legend, zero segments omitted in canonical Watching/Completed/Planning/On hold/Dropped order, existing `Status*` colours; genres ("Genres you gravitate to", only when non-empty) = solid card using shared `AniProgressBar` with the leading genre in primary and others at 55% alpha; monthly ("Last six months", only when `episodesWatched > 0`) = six real month bars (zero months at a 0.04 stub, non-zero minimum 0.12, latest month in primary) with the timestamp footnote.
- **Activity lazy timeline (M-06 rule):** `buildActivityTimelineEntries(days, today, zone, locale)` flattens day groups into top-level lazy items (`DayHeader` then `Episode` rows) so no day ever composes as one tall eager column. Keys are `activity_day_<date>` and `activity_ep_<animeId>_<episodeNumber>_<watchedAt>` with deterministic `_2`, `_3` suffixes for duplicate exact identities. Day headers show the label (carrying `heading()` semantics), a hairline and `N ep`; episode rows are solid clickable `AniContentCard`s (58x82 real `RemoteArtwork`, gold episode label, 2-line title, `<day label> · HH:mm`, `Role.Button` + "Open <title>", press-scale) opening `onOpenAnime(animeId)`. Day labels recompute the ViewModel's Today/Yesterday/`EEE, MMM d` rules from the real date; the 24-minute heuristic, 400-item activity limit and 16-day grouping stay in `ActivityViewModel`.
- **Activity states:** loading uses local `ActivityLoadingSkeleton` (overview, three tiles, section card and timeline-row bones inside shared `SkeletonShimmer`/`SkeletonBone`/`SkeletonTile`); empty uses solid `AniEmptyState(Icons.Rounded.History)` with the existing copy and "Open library" -> `onOpenLibrary`. No error state is invented because Activity observes local Room flows only. No `AniCard`, `AniStatTile`, `AniMetaChip`, `EmptyStateView` or shared `ActivitySkeleton` remains in Activity.
- **Browse layout and header (M-09 rule):** `AniScreenScaffold` + a single scrolling `LazyVerticalGrid` (`gridCellsFor(appearance, dims)`, `dims.posterAspectRatio`) that owns `statusBarsPadding()` once and `PaddingValues(start/end = spacing.screenHorizontal, top = 4.dp, bottom = LocalAniInsets.current.contentBottom)`, with `spacing.cardGap` horizontal and `spacing.lg` vertical gaps. `AniScreenHeader(title = state.category.label, onBack, statusBarsPadding = false, applyHorizontalPadding = false, trailing = BrowseCountChip)` scrolls as a full-span item; the count chip is a solid `aniContentSurface(shape = AniShapes.pill, raised = false)` showing the existing `"<count>[+] titles"` text. Never add a fixed header column plus a separate 44dp-padded grid again.
- **Browse filter rails and sort:** nested `LazyRow`s for categories (`browse_category_<name>`), providers (`browse_provider_<name>`) and genres (`browse_genre_all`, `browse_genre_<lowercase>`, only when `state.genres` is non-empty) use `AniPill` for selection (`Role.Tab`), with case-insensitive `browseGenreMatches` and "All genres" clearing via `selectGenre(state.selectedGenre)`. The sort row keeps `browseResultsContextLabel` ("Showing <genre>" / "Sorted by") and a solid `SortMenu` trigger (`aniContentSurface(shape = AniShapes.pill, raised = false)`, min 48dp, `Role.Button`, "Change sort order") whose `DropdownMenu` uses `LocalAniSurfaces.current.contentSurfaceRaised`. Imperative actions (Load more, Retry, empty/no-genre actions) use `AniActionPill`; `AniPill` is reserved for real selected filters.
- **Browse grid keys (M-07 rule):** `Anime.browseGridKey()` derives identity only - `browse_<provider>_<remoteId>` (via `Anime.remoteId(sourceProvider)`), else `browse_local_<id>` when `id != 0`, else `browse_title_<trimmed lowercase title>_<releaseYear or 0>` - mirroring Search without position. `browseGridItems(visibleItems)` adds deterministic occurrence suffixes for identical fallback identities so keys are unique; the grid uses `gridItems(key = { it.key })`, never index-based keys, so filter/sort reorder keeps item identity.
- **Browse result cards:** solid `AniContentCard` (`raised = false`, `AniSpacingScale.space2` padding) with press-scale and one click target (`Role.Button`, click label "Open <title>" -> `onOpenAnime(anime.id)`): aspect-ratio artwork box with `surfaceVariant` placeholder + `AniListPosterImage(320x480, contentDescription = null)`, a single `RatingBadge` at bottom-end only when rated, 2-line title, `browseMetaLine` = `Anime.metaLine()` (format/year/episodes, rating excluded) and `browseGenreLine` (first two genres, primary colour). No `AniPoster`, glass rim or scrim gradients; `AniAccentSwatch` is not used because Browse has no accent picker/state and none was invented.
- **Browse states and paging:** `browseInitialLoading`/`browseInitialError` apply only while `items` is empty (loading a new category/provider keeps current items visible; errors with items go to the footer). Initial loading uses local `BrowseGridSkeleton` (two-column `PosterCardSkeleton` rows in shared shimmer); initial error uses solid `AniErrorState("Couldn't load this catalog", real message, retry)`; empty uses `AniEmptyState(Icons.Rounded.Movie, "Nothing here yet", ... "Refresh" -> retry)`; no-genre uses `AniEmptyState(Icons.Rounded.FilterList, "No <genre> titles on this page", ... "Clear genre" -> selectGenre(selectedGenre))`. Footer order: loading-more 120x34 pill `SkeletonBone` -> `AniActionPill("Load more")` when `hasNextPage` -> error text + `AniActionPill("Retry")` -> end copy. Pagination `snapshotFlow` uses `browseShouldLoadNextPage(lastVisibleIndex, totalItems, threshold = 5)` (same trigger as the previous `lastVisible >= total - 5`).
- **Pure helpers and tests:** `ActivityPresentationTest` (14) covers day/time labels with explicit locale/zone, episode labels/keys, timeline flattening and duplicate suffixes, empty days, watch-time/streak/summary/completion helpers, overview metrics, status slices, genre bars and month bars; `BrowsePresentationTest` (11) covers identity grid keys and fallbacks, key stability across reorder, duplicate suffixes, count/context labels, genre matching, rating-free meta/genre lines, initial loading/error predicates, preserved empty/no-genre/footer copy and the pagination trigger - 25 new JUnit4 tests, no new dependency. Compose interaction tests remain unconfigured; device/emulator, TalkBack, large-font, landscape, inset and preview QA remain unperformed (`adb-unavailable`).

### Status (Phase 3N)

Implemented and validated on `anibasic-gilded-night-ui` (uncommitted, based on `a80feed`): 59 suites / 544 tests green (baseline 57/519; +25 tests), lint 0 errors / 37 warnings / 1 hint (baseline unchanged; zero findings in Activity/Browse files), debug assemble successful with `-x exportVersionedDebugApk` (23,973,828 bytes, SHA-256 `5E3C384BD3D47E426048433B380F50FCB7C0191FAA841E403DC478E64DA0C611`), `git diff --check` clean. Activity M-06 and Browse M-07/M-09/M-10 are resolved for these screens; rating remains single-source (badge only); accent swatch reuse is documented as not applicable (no accent control exists in Browse). Audit cross-check: the prompt summary's Browse "duplicated rating", "multiple accent swatches" and "non-lazy lists" items are not Browse audit findings - L-01 names CollectionDetail/Recommendations, L-02 swatches were Settings/Appearance/NotificationSettings (already consolidated in Phases 3K/3L) and M-06 did not include Browse (rails already `LazyRow`, results already `LazyVerticalGrid`); they are documented in `PHASE_3N_VALIDATION.md` section 2 rather than applied blindly. Device/emulator, TalkBack, large-font, landscape, inset and preview QA remain unperformed (`adb-unavailable`), and Activity's view-style day labels are intentionally mirrored in the presentation helper while the ViewModel stays untouched. See `PHASE_3N_VALIDATION.md`.

---

## 26. TrailerPlayer & CreditInfoSheet pattern (Phase 3O)

`TrailerPlayerScreen.kt` and `CreditInfoSheet.kt` received selective Gilded Night refinement rather than a redesign; Compose-free rules live in `TrailerPresentation.kt` and `CreditInfoPresentation.kt`. Routes/callers, trailer URL helpers, WebView security/lifecycle, credit data, states and callbacks are unchanged. Unused legacy components with zero remaining callers were removed.

- **TrailerPlayer chrome and insets:** `AniScreenScaffold` + root `Column` padded by `LocalAniInsets.current.navigationBarBottom` only (the header owns status-bar insets). `AniScreenHeader(title = "Trailer", subtitle = "Official YouTube player", onBack, trailing = AniIconButton(Icons.Rounded.Close, "Close trailer", onBack))` replaces the legacy `GlassIconButton` top bar; no deprecated `ArrowBack`/`OpenInNew` icons remain.
- **TrailerPlayer frame, loading and error:** the 16:9 black frame (`MaterialTheme.shapes.large`, `AniSpacingScale.space5` horizontal padding) hosts the `AndroidView` WebView. `trailerPlayerUiState(embedUrl, errorMessage, isLoading)` maps to exactly one state with precedence invalid link -> error -> loading -> ready. `TrailerLoadingPanel` is a solid raised `aniContentSurface` (`AniRadius.control`) with a 26dp `CircularProgressIndicator` and `TRAILER_LOADING_MESSAGE` ("Loading trailer…"); `TrailerErrorPanel` fills the frame with `LocalAniSurfaces.current.contentSurfaceRaised` (never `surfaceContainerHigh`), `ErrorOutline`, "Trailer unavailable", 3-line message and (only when retry is wired) `AniActionPill("Retry", primary = true, Icons.Rounded.Refresh)`. Invalid links use `TRAILER_INVALID_LINK_MESSAGE` without retry.
- **TrailerPlayer actions:** "Open on YouTube" is `AniActionPill(leadingIcon = Icons.AutoMirrored.Rounded.OpenInNew)` shown only when the safe external URL exists. The explanatory note stays unchanged in `AniType.bodySmall`/`onSurfaceVariant`.
- **TrailerPlayer security/lifecycle rule:** keep `isSafeYoutubeVideoId`, `youtubeEmbedUrl` (`autoplay=0&playsinline=1&rel=0`), `youtubeExternalWatchUrl`, WebView settings (JavaScript required for YouTube's official embed, DOM storage, no JS-opened/multiple windows, user-gesture media) and `DisposableEffect` stop/clear-client/destroy intact. `trailerNavigationDecision(scheme, host, path)` is the single navigation policy: only `http`/`https` on YouTube hosts (`youtube.com`, `www.youtube.com`, `m.youtube.com`, `youtu.be`, `www.youtube-nocookie.com`) are allowed; only `www.youtube.com` + `/embed/` stays in the player; other allowed YouTube URLs open externally; null, non-http(s) and non-YouTube targets are blocked. `url.toUri()` and `mutableIntStateOf(0)` replace `Uri.parse`/`mutableStateOf(0)`; `@SuppressLint("SetJavaScriptEnabled")` stays until a security-reviewed alternative exists.
- **CreditInfoSheet content rule:** `creditSheetSections(info, profileState)` resolves `occupations`, `providerDescription` (non-blank provider bio wins), `localDescription` (non-blank fallback), `showProfileSkeleton` (`isLoading && profile == null`), `profileErrorMessage` (only while `profile == null`), `topWorks`, `characters`, `otherWorks` and `sourceUrl` (non-blank). Provider list order is never sorted or rewritten; empty sections and blank source links stay hidden.
- **CreditInfoSheet surfaces and tokens:** `ModalBottomSheet` keeps `AniShapes.sheet`/`surfaceContainerHigh` and the drag handle; the scroll column uses `LocalAppSpacing.current.screenHorizontal` and `AniSpacingScale.space8`. The 68dp avatar is solid raised `aniContentSurface(CircleShape, raised = true)`. Occupations use local `CreditOccupationChip` (`aniContentSurface(RoundedCornerShape(AniRadius.compact), raised = false)` + `AniType.metadata`) instead of `AniMetaChip`. Character chips are 48dp-min solid raised `aniContentSurface(AniShapes.pill, raised = true)` with a 30dp `surfaceVariant` avatar circle. `CreditSectionLabel` uses `AniType.cardTitleSmall` SemiBold + `heading()`; Try again and the provider source link use `AniActionPill` (`Icons.AutoMirrored.Rounded.OpenInNew`).
- **CreditInfoSheet preserved contract:** `CreditInfo` fields/defaults, real-provider-only content, provider ordering, section visibility, layout-matching `CreditProfileSkeleton`, error + retry, "Tap a title..." hint only when `onOpenWork != null`, openable gating on works/characters, rating/poster fallback and every callback (`onDismiss`, `onOpenUrl`, `onRetryProfile`, `onOpenWork`, `onOpenCharacter`) stay identical. Helper keys: `creditWorkKey = remoteId`, `creditCharacterKey = remoteId ?: name`, `creditWorkMeta = "Year · Format"`.
- **Removed legacy components (zero remaining callers after migration):** `GlassIconButton` (`MidnightGlass.kt`), `AniMetaChip` (`EditorialComponents.kt`), `GridSkeleton` and `ActivitySkeleton` (`Skeletons.kt`), `AniCard` (`AniComponents.kt`); KDoc mentions of `AniCard` in `ContentComponents.kt`/`SettingsComponents.kt` reworded. Do not reintroduce these names.
- **Kept legacy components (real callers or out of scope):** `ListRowsSkeleton` (NotificationSettings), `AniPoster` and `EmptyStateView`/`ErrorStateView` wrappers (Discover), `AniTonalButton` (ProfileScreen), `AniStatTile`/`StatCard` and the broad `MidnightGlass.kt` legacy set, `AniPrimaryButton` and `AniIconButton`. Removing a shared component merely because most screens no longer use it is not allowed; re-run the repo-wide caller search before any removal.
- **Pure helpers and tests:** `TrailerPresentationTest` (3) covers state precedence and the navigation allow-list (blocked schemes/hosts, only official embed stays, other YouTube pages open externally); `CreditInfoPresentationTest` (8) covers provider order, description fallback, hidden empty sections/blank links, skeleton/error only without a loaded profile, work metadata, stable keys, top-works hint and `CreditInfo` defaults. Existing `TrailerUrlTest` (2) is unchanged.

### Status (Phase 3O)

Implemented and validated on `anibasic-gilded-night-ui` (uncommitted, based on `10c4983`): 61 suites / 555 tests green (baseline 59/544; +2 suites, +11 tests), lint 0 errors / 36 warnings / 0 hints (baseline 0/37/1; `TrailerPlayerScreen` `UseKtx` warning and `AutoboxingStateCreation` hint removed; only dependency/plugin notices and the pre-existing `SettingsDialogs.kt` `SetJavaScriptEnabled` warning remain; zero findings in Phase 3O files), debug assemble successful with `-x exportVersionedDebugApk` (23,957,444 bytes, SHA-256 `199EF7E2E60F7399FB496403CFCC9C8DD488D1FA0AA137F46915B8FB7F5B9E09`), `git diff --check` clean. Audit L-05 is resolved; M-10 is resolved for TrailerPlayer and CreditInfoSheet; row 3O cleanup is complete for the five dead components. `CreditInfoSheet` keeps a local `CreditSectionLabel` synced to `AniType.cardTitleSmall` (not the settings-oriented shared label). Device/emulator, YouTube embed playback, WebView, sheet, TalkBack, large-font, landscape and preview QA remain unperformed (`adb-unavailable`). Phase 3P final QA followed 3O; see `PHASE_3P_FINAL_QA.md` and `PHASE_3P_VALIDATION.md`.

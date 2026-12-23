# Appearance Customization

`AppearanceSettings` (`domain/model/AppearanceSettings.kt`) is persisted in DataStore and exposed as a `StateFlow<AppearanceSettings>` by `PreferencesRepositoryImpl`, so every change applies immediately without restarting the app. The previous settings object is also kept so "Restore previous look" can undo the last change.

Defaults for AniBasic: **Dark · Amber accent · Cinematic style · Fluid animation · Ambient Glow background**.

## Where to change things
- **Settings** shows a compact shortcut: theme mode pills and five core accent swatches, plus a link into the full studio.
- **Appearance** (`AppearanceScreen.kt`, "Look & feel") is the full studio, organised as a single scrolling page:

| Section | Controls |
|---|---|
| Theme & colour | `ExtendedThemeMode` (System, Light, Dark, AMOLED), all eight `AccentPalette` entries (Crimson, Violet, Azure, Emerald, Amber, Rose, Monochrome, Custom). Choosing Custom reveals preset custom shades. "Reset theme & colours". |
| Surface style | `AppearanceStyle` cards with live miniature previews (Minimal, Liquid Glass, Cinematic); `BackgroundStyle` (Minimal Solid, Subtle Tint, Ambient Glow); Detail atmosphere toggle; Ambient tint strength `0–60%`; `GlassIntensity` (Simplified, Subtle, Balanced, Rich); Floating chrome opacity `40–100%`; Edge highlight switch; Depth shadow switch; Corner radius slider `8–28dp` (the saved value is kept as-is; card surfaces use it clamped to the supported `16–24dp` band and the fixed roles stay 12/16/24/28dp); "Reset surface style". |
| Motion | `AnimationIntensity` (Reduced, Balanced, Fluid) and "Always reduce motion". |
| Layout & typography | `LayoutDensity` (Compact, Comfortable, Spacious), `PosterSize` (Compact 116dp, Medium 140dp, Large 168dp), `PosterAspectRatio` (2:3, 3:4, 5:7), `GridColumns` (Auto, 2, 3, 4), `FontWeightPreset` (Light, Regular, Medium, Bold), Text size `85–125%`; "Reset layout & type". |
| Navigation bar | `NavBarStyle` (Floating Pill, Docked Bar, Compact) and tab labels toggle. |
| Discover sections | Reorder the six configured sections with the up arrow and show/hide each with a switch. The featured hero is always shown (its switch is locked on) and **For You** is computed automatically, so neither depends on this list. |
| Reset & restore | "Restore previous look" (enabled only when a previous look differs from the current one) and "Reset everything" (confirmation dialog, error-coloured confirm). |

## Style presets
Each `AppearanceStyle` sets a cohesive bundle in `withStylePreset`:
- **Minimal** — Simplified intensity, solid background, no edge highlight, no depth shadow, `14dp` radius (clamped to the global 16dp card minimum), `8%` tint. Surfaces become near-opaque and the blurred backdrop and glow are switched off.
- **Liquid Glass** — Balanced intensity, subtle tint, edge highlight + depth shadow, `20dp` radius, `24%` tint. Floating chrome is at its most translucent (`0.48 + 0.44 × glassOpacity` for cards, `0.52 + 0.42 × glassOpacity` for floating bars) over the blurred backdrop.
- **Cinematic** — Rich intensity, ambient glow background, edge highlight + depth shadow, `24dp` radius, `36%` tint. Surfaces are translucent (`0.84` cards / `0.86` floating) with the full top sheen over the blurred backdrop.

## How settings map to the UI
- Accent → `primary` colour (`CUSTOM` uses `customAccentArgb`; otherwise `darkHex`/`lightHex` per theme) and every token in `AniGradients` (primary, selected navigation, focus, panel sheen, scrims, featured wash), so changing one accent recolours all gradients together.
- Style + tint → ambient glow alpha in `AniBackground` / `LocalAniSurfaces`, surface translucency (`card`, `cardElevated`, `floatingBar`) and `sheenAlpha`.
- `backgroundStyle` / Minimal style → `backdropAlpha` for the blurred backdrop: `0` for Minimal or Minimal Solid (no backdrop is loaded or drawn), `0.55` for Subtle Tint, `1` for Ambient Glow.
- `glassOpacity` → floating bar alpha in Liquid Glass style only; it also nudges the backdrop scrim slightly stronger when glass is more transparent so text stays readable.
- `glassBorderHighlight` → `showBorder`; floating and elevated surfaces always keep a hairline border in the Floating Cinematic system, and the switch remains persisted for compatibility.
- `glassDepthShadow` → soft shadow on elevated and regular surfaces (`8dp` elevated, `4dp` cards) in Liquid Glass and Cinematic; Minimal gives non-floating surfaces no shadow, while floating chrome (bottom bar, sheets) always keeps its `18dp` floating shadow.
- `cardCornerRadiusDp` → `MaterialTheme.shapes.medium` via `AppShapes.from` (clamped `16–24dp`), so grid cards, poster tiles, list rows and sheets follow it; the other four shape roles are fixed (`12/16/24/28dp`). `fontScale` and `fontWeightPreset` → `AppTypography`; `layoutDensity` → `AppSpacing`; poster size, aspect ratio and grid columns → library grids and rails.
- `homeSections` → Discover rail order/visibility via `appearance.homeSections.filter { it.visible }`.

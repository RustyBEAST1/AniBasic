# 02 — AniBasic Design System

## Objective

Create one coherent visual language for the entire app. Preserve AniBasic's existing dark, cinematic identity and refine it rather than replacing it with a generic template.

The current README describes a dark ink canvas, warm amber accent, porcelain text, Poppins headings and Roboto body text. Verify the actual theme implementation and existing design decisions before changing tokens.

## 1. Design audit

Inspect all screens and components for:
- Inconsistent colors and contrast.
- Duplicated typography definitions.
- Inconsistent spacing and alignment.
- Different corner radii for equivalent components.
- Inconsistent icon sizes and stroke weights.
- Inconsistent button heights and touch targets.
- Different poster ratios or content padding.
- Overuse of blur, gradients, borders and shadows.
- Inconsistent animation durations and easing.
- Missing dark/light or system theme handling, if supported.

## 2. Centralized tokens

Create or consolidate a single source of truth for:
- Color roles: background, surface, elevated surface, primary text, secondary text, accent, divider, success, warning and error.
- Typography: display, headline, title, body, label and caption styles.
- Spacing scale.
- Corner-radius scale.
- Elevation and tonal surface rules.
- Icon dimensions.
- Component heights and minimum touch targets.
- Animation durations and easing.
- Poster aspect ratios and image treatments.

Use semantic token names rather than scattering raw hex values and arbitrary dimensions through screens.

Do not change the established brand palette without documenting why.

## 3. Shared component library

Audit and standardize reusable implementations for:
- Anime poster/card.
- Featured/hero content.
- Section heading and trailing action.
- Primary, secondary, text and icon buttons.
- Search field.
- Filter and sort chips.
- Tabs and segmented controls.
- Progress indicators.
- Rating and status badges.
- Dialogs and confirmation dialogs.
- Bottom sheets.
- Dropdowns and menus.
- Snackbar/toast presentation.
- Loading skeletons.
- Empty states.
- Error states and retry actions.
- Offline indicators.
- Profile/statistic tiles.
- Calendar schedule rows.

Components must expose sensible parameters and accessibility semantics. Avoid creating an over-generalized component with dozens of unrelated flags.

## 4. State design

For each reusable data component, define consistent:
- Loading state.
- Loaded state.
- Empty state.
- Error state.
- Offline/cached state.
- Disabled state.
- Selected/pressed/focused state.

Skeletons should match the final component's dimensions to prevent layout jumps.

## 5. Motion and feedback

Use motion to communicate state changes, not as decoration.

- Keep durations consistent.
- Prefer small, purposeful transitions.
- Avoid expensive animations in long scrolling lists.
- Respect system reduced-motion settings.
- Provide clear pressed, selected and disabled feedback.
- Avoid transitions that delay navigation or actions.

## 6. Responsive behavior and accessibility

Verify:
- Small and large phone layouts.
- Different density and font-scale settings.
- Landscape behavior where supported.
- Contrast and readable text.
- Touch targets.
- TalkBack labels and semantics.
- Focus order.
- Reduced motion.

Do not clip important text or rely on color alone.

## 7. Rendering profiles

If implementing appearance profiles, make them meaningful:
- Cinematic: richer artwork atmosphere and optional effects.
- Balanced: restrained effects and good everyday performance.
- Performance: reduce costly blur/background work and nonessential animation.

Keep layout, information hierarchy and component behavior consistent across profiles. Persist the user's selection using the existing settings architecture.

## Acceptance criteria

- Equivalent components look and behave consistently across screens.
- Design tokens are centralized.
- No accidental mix of old and new styles remains.
- Accessibility and reduced-motion behavior are considered.
- No visual change removes an existing action or information field.

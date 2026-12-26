# 03 — Complete UI and UX Overhaul

## Objective

Review and improve every existing screen and every meaningful UI element. Do not stop after redesigning Discover. Preserve all existing functionality and information.

Use the audit inventory from `01_CODEBASE_AUDIT.md` and shared tokens/components from `02_DESIGN_SYSTEM.md`.

## Global rule

For every screen:
1. Understand its current purpose and behavior.
2. Inventory every visible component and user action.
3. Record current loading, empty, error, offline and success states.
4. Improve hierarchy, spacing, alignment, typography and consistency.
5. Reuse shared components.
6. Preserve existing navigation and data behavior.
7. Test all interactions and state transitions.

## Global elements

Audit and refine:
- Status/system bar integration.
- Top app bars and title rows.
- Bottom navigation.
- Navigation icons and selected states.
- Floating action buttons, if present.
- Buttons and icon buttons.
- Cards and poster containers.
- Text fields and search fields.
- Chips, badges and filters.
- Tabs and segmented controls.
- Dropdowns and overflow menus.
- Dialogs and confirmation prompts.
- Modal and persistent bottom sheets.
- Snackbars and transient feedback.
- Dividers and section spacing.
- Tooltips.
- Loading indicators and skeletons.
- Empty, error and offline surfaces.
- Pull-to-refresh behavior.
- Press, focus, selected and disabled states.

## Screen-by-screen checklist

### Discover / Home
- Hero content, artwork, title, synopsis and actions.
- Continue Watching.
- Trending.
- This Season.
- All-Time Popular.
- Recently Updated.
- Personalized feed/recommendations.
- Section headings and see-all actions.
- Horizontal carousels and poster cards.
- Refresh, loading, empty, offline and error states.
- Avoid excessive hero height and layout shifts.

### Search
- Search input, clear action and keyboard behavior.
- Debounce and cancellation behavior.
- Suggestions and history, if already supported or safely added.
- Filters, sorting and provider selection.
- Result cards and metadata.
- Pagination/incremental loading.
- Empty, loading, offline and error states.

### Library / Watchlist
- Existing status categories and tabs.
- Grid/list presentation, if supported.
- Search, filter and sort.
- Watch progress and status indicators.
- Add/remove/edit actions.
- Bulk actions only if they fit current product behavior.
- Empty and offline states.
- Preserve all saved records and progress.

### Anime details
- Main artwork and title hierarchy.
- Alternative titles where available.
- Synopsis and expandable text.
- Score, format, year, season, status and episode count.
- Genres, studios, characters and staff when supported.
- Library and watch-progress actions.
- Related anime and recommendations.
- Missing metadata handling.
- Avoid displaying fabricated values.

### Calendar / Airing schedule
- Date navigation and selected date.
- Today's schedule and upcoming episodes.
- Poster and title presentation.
- Time and timezone clarity.
- Loading, empty, error and offline states.
- Verify date boundaries and timezone conversions.

### Profile / Statistics
- Account and provider information.
- Existing statistics and activity.
- Clear hierarchy and readable visualizations.
- Loading and empty states.
- Do not invent metrics or imply unsupported account capabilities.

### Collections
- Collection list and detail.
- Create, rename, edit and delete flows.
- Add/remove anime.
- Empty states and confirmation dialogs.
- Preserve existing collection contents.

### Recommendations
- Recommendation categories and explanations where available.
- Consistent poster cards.
- Filtering and navigation.
- Loading and unavailable states.
- Do not label arbitrary popular items as personalized recommendations.

### Notifications
- Read/unread state.
- Grouping and timestamps.
- Clear actions and navigation targets.
- Permission-denied and disabled states.
- Avoid duplicate notifications.

### Settings / Appearance
- Logical grouping and section descriptions.
- Consistent switches, sliders, selectors and dialogs.
- Clear account/provider actions.
- Theme and rendering preferences.
- Safe confirmation for destructive actions.
- Do not expose secrets or tokens.

### Activity and other destinations
Inspect every remaining route discovered in the audit. Apply the same component and state standards. No existing destination may be skipped.

## Interaction audit

For every visible control verify:
- It has a real action.
- It responds promptly.
- It has correct enabled/disabled state.
- It provides feedback.
- It is accessible.
- It handles repeated taps safely.
- It does not trigger duplicate requests.
- Back navigation and state restoration work.

Remove dead controls only after confirming they are genuinely unused and documenting the change.

## Visual quality rules

- Maintain a clear hierarchy.
- Use consistent content gutters.
- Keep equivalent cards the same size.
- Avoid excessive decoration.
- Avoid text over busy artwork without sufficient contrast.
- Prevent abrupt poster size changes.
- Avoid layout shifts when images load.
- Respect font scaling.
- Keep important actions easy to reach.

## Acceptance criteria

Every route from the audit has been reviewed. Every meaningful visible control has been tested. All important UI states are present. No existing feature has been silently removed.

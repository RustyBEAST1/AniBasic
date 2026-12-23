# 01 — Complete Codebase Audit

## Objective

Understand the entire existing AniBasic application before changing it. Build a factual map of the UI, data flow, backend, dependencies, tests and release process.

## 1. Repository safety and baseline

Record:
- Current branch and commit.
- Working-tree status.
- Existing local changes.
- Remotes and repository layout.
- Current app version and version code.
- Build variants and signing setup (never reveal secret values).
- Gradle and Kotlin versions.
- Android SDK/minimum/target configuration.

Read `README.md`, `AGENTS.md`, development notes and relevant documentation.

Do not discard, reset or overwrite existing changes.

## 2. Architecture inventory

Identify the actual implementation and paths for:
- Application and activity entry points.
- Navigation graph and destinations.
- Compose screens and shared components.
- ViewModels and UI state models.
- Domain models and use cases.
- Repositories and data sources.
- Room entities, DAOs, database and migrations.
- Retrofit services, DTOs and network configuration.
- Provider authentication and account handling.
- Image loading, artwork selection and caching.
- Dependency injection.
- Background work, notifications and scheduling.
- Tests, benchmarks and build automation.

Create a dependency/data-flow map. Verify actual file names; do not assume that a class or path exists.

## 3. Screen and UI inventory

Visit every navigation destination and identify:
- Screen purpose.
- Main composables.
- Reusable components used.
- Local and remote data dependencies.
- User actions.
- Loading, empty, error, offline and success states.
- Navigation behavior and state restoration.
- Accessibility considerations.
- Known visual inconsistencies.

Include secondary surfaces: dialogs, bottom sheets, menus, dropdowns, snackbars, tooltips, settings controls and confirmation flows.

## 4. Backend inventory

Trace important flows end-to-end:
- App launch and home feed.
- Search and pagination.
- Anime detail loading.
- Library read/write.
- Watch progress updates.
- Provider account linking and authentication.
- Cross-provider identity mapping.
- Synchronization and conflict resolution.
- Calendar/airing data.
- Collections and recommendations.
- Notifications.
- Offline reads and later synchronization.
- Artwork resolution and fallback.

For each flow, identify its UI entry point, ViewModel, use case (if any), repository, local source, remote source and persistence behavior.

## 5. Performance investigation

Do not label something a bottleneck based only on code appearance. Verify it through tracing, profiling, measurements or a clear complexity analysis.

Investigate:
- Sequential independent network calls.
- Repeated database lookups and per-item writes.
- N+1 query patterns.
- Duplicate requests.
- Unbounded concurrency.
- Unnecessary Flow emissions.
- Expensive transformations on the main thread.
- Compose recomposition and unstable parameters.
- Lazy list keys and item content types.
- Image dimensions, decoding and cache behavior.
- Large bitmap/background allocations.
- Startup work.
- Memory retention and lifecycle leaks.

Potential areas to inspect include repository caching, Discover feed enrichment, image resolution, search cancellation and provider synchronization. Treat these as hypotheses until verified in the current checkout.

## 6. Findings format

For each finding record:
- ID.
- Severity: Critical / High / Medium / Low.
- File and symbol.
- Evidence.
- User-visible impact.
- Root cause.
- Proposed fix.
- Risk and regression tests needed.
- Measurement method, where applicable.

Separate confirmed defects from opportunities and speculative ideas.

## 7. Audit deliverables

Produce:
1. Architecture overview.
2. Screen/component inventory.
3. Backend flow map.
4. Confirmed bug and bottleneck list.
5. Data-loss and migration risks.
6. Test coverage gaps.
7. Prioritized implementation plan.

Do not begin broad refactoring until the audit is complete. Then update `PROGRESS.md` and continue with the master plan.

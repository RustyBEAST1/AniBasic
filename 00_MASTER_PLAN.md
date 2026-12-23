# AniBasic 2.0 — Master Development Plan

## Project

- Repository: https://github.com/RustyBEAST1/AniBasic
- Baseline: existing `main` branch / v1.4.0 codebase (verify the actual checked-out version before work).
- Target: a comprehensive UI, UX, backend, reliability, and performance overhaul.
- Platform: native Android.
- Existing stack to preserve unless evidence justifies change: Kotlin, Jetpack Compose, Material 3, Room, Retrofit, OkHttp, Coil, Hilt, coroutines and Flow.

## Mission

Improve **every existing screen, UI element, interaction and backend subsystem**. Preserve the application's features, identity, user data, provider integrations and offline-first behavior.

This is not a rewrite. It is a controlled engineering overhaul.

The finished app should be:
- Visually cohesive across every screen.
- Responsive and smooth during navigation, scrolling, search and data loading.
- Reliable across AniList, MyAnimeList and Kitsu.
- Useful offline wherever cached data exists.
- Efficient with CPU, memory, network and battery.
- Maintainable, testable and release-ready.

## Non-negotiable principles

1. Audit before editing.
2. Inspect the actual code; do not assume file paths or implementation details.
3. Preserve all existing user-facing features unless the owner explicitly approves removal.
4. Preserve user data and provider identity mappings.
5. Never use destructive Room migrations as a shortcut.
6. Do not swallow `CancellationException`.
7. Do not fabricate data, functionality, test results or performance claims.
8. Avoid unnecessary dependencies and broad dependency upgrades.
9. Do not replace Room, Retrofit, Compose or the existing architecture without a documented technical reason.
10. Do not introduce a custom server merely to make the architecture appear more sophisticated.
11. Prefer shared, reusable components over duplicated screen-specific implementations.
12. Make changes in small, reviewable phases and keep the project buildable.

## Git safety

- Inspect `git status`, current branch, recent commits and remotes before editing.
- Preserve all pre-existing uncommitted user changes.
- Create a dedicated branch such as `anibasic-2.0-overhaul`.
- Never force-push, reset away user work, or overwrite the baseline.
- Do not commit secrets, tokens, signing credentials or local configuration.
- Use logical commits/checkpoints when appropriate.

## Required execution order

1. Repository and architecture audit.
2. UI inventory and design-system specification.
3. Shared component foundation.
4. Screen-by-screen UI refinement.
5. Backend and data-layer improvements.
6. Performance work based on measured bottlenecks.
7. Integration, regression and accessibility testing.
8. Documentation and release preparation.

The detailed requirements live in:
- `01_CODEBASE_AUDIT.md`
- `02_DESIGN_SYSTEM.md`
- `03_UI_OVERHAUL.md`
- `04_BACKEND_OVERHAUL.md`
- `05_PERFORMANCE.md`
- `06_TESTING_QA.md`
- `07_RELEASE.md`

Track implementation in `PROGRESS.md`.

## Execution behavior

First complete the audit and report findings. Then continue with implementation without waiting for approval for routine, reversible engineering decisions. Stop and ask before destructive changes, data migrations with unresolved risk, feature removals, credential changes, or decisions that materially change product behavior.

Do not stop after writing a plan. Implement the work phase by phase.

## Completion criteria

The project is complete only when:
- Every existing screen and meaningful UI element has been inventoried and reviewed.
- Shared components and design tokens are consistently applied.
- Existing features still work.
- Backend changes are justified and tested.
- Data migrations are safe.
- Important loading, empty, error, offline and success states are covered.
- Required tests and build checks have been run and their real results reported.
- Documentation and progress records are updated.
- The final APK path is reported only after verifying that the file exists.

## Final report

Provide:
1. Baseline and branch details.
2. Audit findings.
3. Screens/components reviewed.
4. UI changes by screen.
5. Backend changes by subsystem.
6. Performance changes and before/after measurements where available.
7. Tests actually executed and results.
8. Known limitations and unresolved risks.
9. Version and build variant.
10. Verified APK location.

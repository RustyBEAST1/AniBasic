# 06 — Testing, Regression and Quality Assurance

## Objective

Prove that the overhaul improves the application without breaking existing behavior or user data.

## 1. Baseline checks

Before major changes, run the existing test suite and record the result. Record pre-existing failures separately from newly introduced failures.

## 2. Unit tests

Add or improve tests for:
- Repository behavior.
- Provider mapping and identity matching.
- Duplicate detection.
- Batch cache operations.
- Search debounce and cancellation.
- Pagination.
- Feed loading and partial failures.
- Artwork fallback and request cancellation.
- Synchronization and conflict resolution.
- Error mapping.
- Offline behavior.
- ViewModel state transitions.
- Date/timezone logic.

## 3. Database tests

Test:
- DAO queries.
- Insert/update/delete behavior.
- Transactions.
- Index-dependent query behavior where practical.
- Migration from each supported previous schema.
- Preservation of library entries, watch progress, collections and provider IDs.

Never mark a migration safe based only on compilation.

## 4. UI tests

Test important routes and user journeys:
- App launch.
- Bottom navigation.
- Discover sections.
- Search and result selection.
- Anime details.
- Add/remove from library.
- Watch progress update.
- Calendar navigation.
- Collection creation/editing.
- Settings interactions.
- Dialog and bottom-sheet dismissal.
- Back navigation and state restoration.
- Loading, empty, error and offline states.

Verify controls perform real actions and are not decorative dead ends.

## 5. Regression checklist

Check:
- AniList authentication and data.
- MyAnimeList integration.
- Kitsu integration.
- Cross-provider identity.
- Search selection.
- Anime detail metadata.
- Library persistence.
- Watch progress.
- Collections.
- Recommendations.
- Calendar.
- Notifications.
- Artwork and BetterPoster fallback.
- Offline reads.
- Synchronization.

## 6. Accessibility and device checks

Where possible, test:
- Small screens.
- Large font scale.
- Different densities.
- Dark/light/system themes if supported.
- Reduced motion.
- TalkBack labels and focus order.
- Touch target sizes.
- Slow network and offline mode.
- Low-memory conditions.

## 7. Required Gradle checks

Run the commands supported by the actual project. The following are expected if the tasks exist:

```powershell
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:lintDebug
.\gradlew.bat :app:assembleDebug
```

Discover actual task names before assuming them. Run relevant instrumentation or benchmark tasks only when the environment supports them.

## 8. Failure handling

For every failure:
- Capture the actual error.
- Identify whether it predates the change.
- Find the root cause.
- Fix it or document a genuine blocker.
- Rerun the relevant test.

Do not disable tests, weaken assertions or hide failures to obtain a green build.

## Acceptance criteria

All required checks have real recorded outcomes. Critical user journeys pass. Existing data is preserved. Known failures and environment limitations are documented honestly.

# 04 — Backend and Data Architecture Overhaul

## Objective

Improve the existing Android data architecture. In this project, “backend” primarily means local persistence, domain/repository logic, remote API integration, synchronization, caching and background work. Do not introduce a custom server unless a concrete product requirement demands one.

Preserve Kotlin, Room, Retrofit, OkHttp, Hilt and coroutines unless measured evidence justifies a change.

## 1. Data-flow correctness

Trace and document important flows:
- Discover feed.
- Search and pagination.
- Anime details.
- Library updates.
- Watch progress.
- Provider account linking.
- Cross-provider matching.
- Sync and conflict resolution.
- Calendar/airing.
- Collections.
- Notifications.
- Artwork resolution.
- Offline reads and later sync.

Keep responsibilities clear between UI, ViewModel, domain/use case, repository, local data source and remote data source.

Avoid moving business logic into composables or bloating ViewModels.

## 2. Repository improvements

Investigate:
- Repeated lookups.
- N+1 query patterns.
- Per-item writes.
- Duplicate network calls.
- Unclear source-of-truth rules.
- Inconsistent error handling.
- Race conditions between refreshes.
- Excessive model conversion.
- Unnecessary full-list updates.

Where appropriate:
- Batch reads and writes.
- Build in-memory indexes for matching.
- Use transactions for related changes.
- Deduplicate in-flight requests.
- Keep mapping logic in focused functions.
- Make repository contracts explicit.
- Keep local and remote failure behavior predictable.

Do not batch blindly if it increases memory or changes transactional semantics.

## 3. Room and persistence

Review:
- Entity design.
- Primary and foreign keys.
- Indexes.
- Query plans where useful.
- DAO query efficiency.
- Transaction boundaries.
- Flow invalidation behavior.
- Database size and cleanup.
- Migration history.

Requirements:
- Preserve all user data.
- Add explicit migrations for schema changes.
- Test upgrades from supported prior schemas.
- Never use destructive migration as a shortcut.
- Avoid redundant writes that trigger unnecessary observers.
- Keep query results deterministic where ordering matters.

## 4. Provider/API layer

Preserve AniList, MyAnimeList and Kitsu integrations.

Review:
- DTO correctness and nullability.
- API error parsing.
- Authentication and token refresh.
- Rate limits.
- Pagination.
- Timeouts.
- Request cancellation.
- Retry policies.
- Response parsing.
- Provider-specific identity and metadata.

Do not assume APIs have identical models or semantics. Keep provider-specific details behind clear adapters/mappers.

Do not log tokens, private user data or sensitive request headers.

Use conditional HTTP caching only where the provider supports it and it is correct for the endpoint.

## 5. Identity and mapping correctness

Anime identity is critical.

Ensure:
- Provider IDs remain associated with the correct anime.
- Different provider IDs are not confused.
- Duplicate records are not created unnecessarily.
- Matching uses reliable identifiers and carefully tested fallbacks.
- Missing or conflicting metadata is handled explicitly.
- Search selection does not silently switch to a different anime.
- Season/episode information is not fabricated or incorrectly inferred.

Add regression tests for every discovered identity bug.

## 6. Synchronization

Review:
- Local versus remote source of truth.
- Concurrent sync prevention.
- Partial failures.
- Retry and backoff.
- Rate limiting.
- Stale response handling.
- Conflict resolution.
- Deleted/removed entries.
- Watch progress updates.
- Authentication expiry.
- User-visible sync status.

Never overwrite newer user changes with stale remote data. Define conflict rules explicitly and test them.

## 7. Offline-first behavior

When offline:
- Show cached Discover content when available.
- Show local library and watch progress.
- Show cached details and artwork where available.
- Avoid blank screens caused solely by network failure.
- Queue only those user changes that can safely be synchronized later.
- Clearly communicate when information may be stale.

When connectivity returns, synchronize safely without duplicate operations.

## 8. Coroutines and Flow

- Use structured concurrency.
- Respect ViewModel and application lifecycles.
- Rethrow `CancellationException`.
- Avoid broad exception handling that swallows cancellation.
- Prevent duplicate collectors.
- Cancel obsolete search and refresh work.
- Use appropriate dispatchers for blocking work.
- Avoid blocking the main thread.
- Prevent stale responses from overwriting newer state.
- Apply Flow operators only where their semantics are understood.

Review `runCatching` around suspend operations because it catches cancellation exceptions too.

## 9. Error model

Use a consistent error representation for:
- Offline/no connectivity.
- Rate limited.
- Authentication failure.
- Server failure.
- Parsing failure.
- Missing content.
- Local database failure.
- Cancellation.

Keep technical details available for diagnostics without exposing stack traces or secrets to users.

## Acceptance criteria

Backend changes have documented reasoning, regression tests and safe failure behavior. Provider integrations and user data remain intact. Offline behavior is improved rather than weakened.

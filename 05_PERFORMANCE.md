# 05 — Performance and Responsiveness

## Objective

Make the app genuinely faster and smoother through measurement-led optimization. Do not equate more animation or visual effects with quality.

## 1. Establish a baseline

Where the environment supports it, measure:
- Cold startup.
- Warm startup.
- Time to first useful content.
- Discover first render.
- Search response time.
- Poster load latency.
- Scroll frame performance.
- Memory usage.
- Database operation duration.
- Network request count and duration.

Record device, Android version, build type, test data and measurement method. Do not compare measurements from materially different conditions.

## 2. Compose performance

Inspect:
- Unnecessary recompositions.
- Unstable parameters and collections.
- Expensive work inside composables.
- Missing or unstable LazyColumn/LazyRow keys.
- Missing content types where useful.
- Excessive nested layouts.
- State read too high in the composition tree.
- Unnecessary animation work.
- Repeated formatting and sorting.
- Large image/bitmap composition costs.

Use `remember`, derived state, stable models and appropriate state hoisting only where they improve correctness or measured performance. Do not add them mechanically.

## 3. Artwork and image pipeline

Review Coil configuration and all image request paths.

Improve where justified:
- Correct target dimensions.
- Thumbnail versus full-size requests.
- Memory and disk cache policy.
- Request prioritization.
- Cancellation when items leave the relevant lifecycle.
- Placeholder dimensions.
- Error fallback.
- Duplicate request prevention.
- Artwork URL fallback order.
- Decode and bitmap memory pressure.

Do not request huge source images for small thumbnails. Do not introduce unlimited concurrent image work.

Preserve BetterPoster and existing artwork selection semantics.

## 4. Concurrency and feed loading

For independent requests or artwork tasks:
- Use bounded concurrency.
- Prioritize visible/hero content.
- Cancel obsolete work.
- Avoid duplicate work.
- Handle partial failures.
- Avoid emitting a new entire screen state for every minor item update if a more efficient state model is appropriate.

Do not parallelize dependent operations or violate API rate limits.

## 5. Database performance

Measure and improve expensive queries, repeated lookups, indexes, transaction use and write amplification. Avoid unnecessary writes that cause Flow invalidations and UI work.

## 6. Network efficiency

Measure request counts and durations. Investigate duplicate calls, search debounce, pagination, retries, rate limits and request cancellation. Do not add unsafe caching or aggressive retries.

## 7. Memory and battery

Investigate:
- Large image allocations.
- Retained Activity/Context references.
- Long-lived collectors.
- Unbounded caches.
- Background work that runs unnecessarily.
- Repeated blur or image processing.
- Animation work while off-screen.

Ensure lifecycle-aware work and sensible cache sizing.

## 8. Rendering profiles

If the design includes Cinematic, Balanced and Performance modes:
- Cinematic may enable richer optional atmosphere.
- Balanced should be the sensible default.
- Performance should reduce expensive effects and nonessential motion.

Do not create three separate UI implementations. Keep shared layouts and components, changing only the presentation cost where appropriate.

## 9. Measurement and reporting

Use Android Studio Profiler, Compose tracing, Macrobenchmark, JankStats or Baseline Profiles where compatible and practical.

Report:
- Baseline.
- Change made.
- Measurement after change.
- Test conditions.
- Whether improvement was repeatable.
- Any trade-offs.

If device-level benchmarking cannot be performed, say so clearly. Never invent numbers or claim a frame-rate improvement without evidence.

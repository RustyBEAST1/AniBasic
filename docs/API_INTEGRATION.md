# API Integration

`AniBasic` integrates anime metadata, tracking, and synchronization providers independently of artwork display:

| Provider | Role | Protocol | Poster Display |
|---|---|---|---|
| **AniList** | Metadata, Search, Discovery, User Lists, OAuth | GraphQL (`https://graphql.anilist.co/`) | Prohibited (metadata only) |
| **MyAnimeList** | Metadata, Search, Rankings, Seasonal, User Lists, OAuth PKCE | REST v2 (`https://api.myanimelist.net/v2/`) | Prohibited (metadata only) |
| **Kitsu** | Metadata, Search, Categories, User Library | JSON:API (`https://kitsu.io/api/edge/`) | Prohibited (metadata only) |
| **BetterPosters** | Preferred Poster Source & IMDb ID Lookup | Stremio Addon + `poster-qa/imdb/poster-default/{imdb_id}.jpg` | Preferred, with invisible fallbacks |

Catalogue and search work against AniList, MyAnimeList (client-id public endpoints where available) and Kitsu without user sign-in. Sign-in and sync require credentials below.

## Local Credentials (`local.properties` / `secrets.properties` / Environment Variables)
Configured in `app/build.gradle.kts` (`local.properties` and `secrets.properties` are gitignored; secrets are never committed or logged). Environment variable keys use the `ANIBASIC_` prefix, e.g. `ANIBASIC_ANILIST_CLIENT_ID`.

| BuildConfig field | Default | Notes |
|---|---|---|
| `ANILIST_CLIENT_ID` | empty | AniList API client ID |
| `ANILIST_CLIENT_SECRET` | empty | Optional. When present, the authorization-code flow is used (`?code=` callback); otherwise AniList's implicit token flow (`#access_token=` callback) |
| `ANILIST_REDIRECT_URI` | `anibasic://anilist-callback` | Must match the redirect URI registered on the AniList client. The app also accepts a pasted redirect URL or token from Settings. |
| `MAL_CLIENT_ID` | empty | MyAnimeList client ID (PKCE, no secret) |
| `MAL_REDIRECT_URI` | `anibasic://mal-callback` | Must match the redirect URI registered on the MAL app |
| `KITSU_CLIENT_ID` / `KITSU_CLIENT_SECRET` | empty | Optional; Kitsu sign-in uses the provider's token endpoint via credential exchange inside the app |

The manifest registers the `anibasic` scheme on `MainActivity`, so `anibasic://anilist-callback` and `anibasic://mal-callback` both return to the app.

## Catalogue, details and search (Phase 2)
- **Details extras (AniList GraphQL only)** — `AniListRemoteDataSource.details()` requests `relations` (label, titles, format, type, cover, status), `characters` (portraits, names, Japanese voice actors), `staff` (authors/source with roles, other staff), `studios`, `source`, `externalLinks` and `trailer { id site thumbnail }`. All image URLs pass `ArtworkPolicy.isValidImageUrl` (HTTPS on trusted CDNs only); non-http(s) links are dropped.
- **Trailer opt-out** — when the `Show Anime Trailers` preference is off, `AnimeDetailsViewModel` calls `refreshAnime(id, includeTrailers = false)` and the data source sends `DETAILS_DOCUMENT_NO_TRAILER` (the trailer field is removed from the GraphQL document), so no trailer metadata or thumbnail is fetched. Only YouTube trailers are playable: `TrailerInfo.watchUrl` builds `https://www.youtube.com/watch?v=<id>`; other sites yield `isPlayable == false` and no play action. Playback hands off to the system browser (`Intent.ACTION_VIEW`) — no scraping and no embedded player SDK.
- **Filters (AniList GraphQL only)** — `SEARCH_QUERY` accepts `genre_in`, `seasonYear`, `season`, `format`, `status`, `averageScore_greater` (`round(minRating * 10) - 1`) and `sort`; `search` is sent only for non-blank queries, and a blank query with relevance sort falls back to `POPULARITY_DESC`. MyAnimeList and Kitsu remain text-only searches; the UI notes filters apply on AniList.
- **Credits** — the credit info sheet shows only provider-supplied fields (name, role, portrait, other credits on the same title), optional provider profile data (see below) and a link out to AniList public search — `https://anilist.co/search/staff?search=<name>` for staff, `/search/studio?search=<name>` for studios, `/search/character?search=<name>` for characters. Unknown people or missing ids never get an invented identity or biography.
- **Trending searches** — none of the supported providers exposes a trending-search endpoint, so Search shows persisted recent searches, history-based suggestions and curated genre chips instead of fabricated trending data.

## Credit profiles (1.2.1, AniList GraphQL only)
Tapping a credit in Details calls `AnimeRepository.creditProfile(kind, remoteId)` (`CreditKind.STAFF`, `STUDIO` or `CHARACTER`), which is pinned to `Provider.ANILIST`; a non-positive id is rejected as a validation error before any request. Characters, voice actors, staff and studios carry provider ids from the details query (`remoteIds`, `AnimeDetailsExtras.studioIds`); old cached extras without ids show the local summary only.

| Kind | GraphQL root | Works connection | Voiced / related people |
|---|---|---|---|
| `STAFF` | `Staff(id: $id)` | `staffMedia(page: 1, perPage: 12, sort: [POPULARITY_DESC], type: ANIME)` | `characters(page: 1, perPage: 12, sort: [FAVOURITES_DESC])` |
| `STUDIO` | `Studio(id: $id)` | `media(page: 1, perPage: 20, sort: [POPULARITY_DESC])` | — |
| `CHARACTER` | `Character(id: $id)` | `media(page: 1, perPage: 12, sort: [POPULARITY_DESC], type: ANIME)` | — |

- Each work selects `id`, `title { romaji english }`, `format`, `type`, `startDate { year }`, `averageScore`, `meanScore`, `coverImage { large medium }` and `siteUrl`.
- **Ordering** — AniList exposes a popularity sort, not a rating sort, on these connections, so "top works" are the provider's most popular works, labelled **TOP WORKS · MOST POPULAR ON ANILIST**. Staff voiced characters are labelled **CHARACTERS VOICED · ANILIST FAVOURITES ORDER**. Up to 12 works (and up to 12 voiced characters) are kept. Works show a score only when the provider returns `meanScore`/`averageScore`; nothing is re-ranked or given a synthetic rating.
- **Filtering** — `Studio.media` takes no `type` argument, so non-`ANIME` entries are dropped client-side after mapping (entries that omit `type` entirely are kept). Duplicate works/characters (by id) are removed, untrusted cover/portrait URLs fail `ArtworkPolicy.isValidImageUrl` and are dropped, and `siteUrl` is kept only when it starts with `https://`.
- **Descriptions** — `description(asHtml: false)` is cleaned by `AniListMapper.cleanCreditDescription`: `<spoiler>`…`</spoiler>` blocks removed, remaining HTML/markdown/entities/underscores stripped, whitespace collapsed, then cut at a word boundary to at most 360 characters plus `…`.
- **Errors** — a `null` root (`{"data":{"Staff":null}}`) becomes a `NotFound` provider error ("That staff/studio/character profile could not be found."); any failure shows "Couldn't load the provider profile: <message>" with a Try again button and leaves the local credit summary on screen.
- **Opening a work** — works with an AniList id open the normal details flow (`AnimeDetailsViewModel.openRelated`) so a cached title is reused without a provider call.
- **Caching** — `AnimeDetailsViewModel` keeps at most 24 profiles in a session-only in-memory map; nothing is persisted.
- **Not live-validated** — `https://graphql.anilist.co` returned HTTP 403 from the build environment, so these three documents and their variables are verified against MockWebServer fixtures (`AniListCreditProfileTest`) only, not against the live schema.

## Release schedule and Smart Recommendations (1.3.0)

### Airing schedule (AniList GraphQL only)
- `AniListRemoteDataSource.airingSchedule(remoteId)` sends `AIRING_SCHEDULE_QUERY`: `Media(id: @id, type: ANIME) { airingSchedule(perPage: 100) { nodes { id episode airingAt } } }`. `airingAt` is a Unix epoch in seconds (UTC); the app converts it to the device's local timezone at display time and shows the zone id on the Calendar screen.
- Nodes with null or non-positive `episode` or `airingAt` are dropped; episodes are de-duplicated and sorted by episode. A non-numeric AniList id is rejected locally as a validation error before any request.
- `AnimeRepository.airingSchedule(provider, remoteId)` exists for the provider abstraction, but the Calendar and notification refresh pin the call to `Provider.ANILIST`. Titles without an AniList id, and titles catalogued through other providers, stay off the calendar as `Schedule unavailable` / `Without a schedule` - no dates are guessed.
- Refresh runs only for titles in **Watching**, in bounded windows (1 day back to 14 days ahead for the Calendar screen; 2 days back to 3 days ahead for the notification pass). Results are cached in `schedule_cache` as `OK`, `EMPTY` or `UNAVAILABLE`; a failed refresh keeps an earlier cached row and writes `UNAVAILABLE` only when nothing was cached.
- Delayed, postponed or cancelled episodes have no verified upcoming node in the provider response and therefore appear as empty/unavailable; the app never estimates a replacement air date, countdown or episode number.
- **Not live-validated** - `https://graphql.anilist.co` returned HTTP 403 from this environment; the request body, variables and parsing are covered by `RemoteDataSourcesTest` with MockWebServer only.

### Recommendations (local algorithm, no recommendation endpoint)
- There is no provider or third-party recommendation endpoint and no "AI" service behind Smart Recommendations. `RecommendationsViewModel` calls the app's existing catalog methods on the user's default catalog provider in parallel: `trending(provider, 1, 20)`, `popular(provider, 1, 20)` and `seasonal(provider, year, currentSeason, 1, 20)`. The same calls back Discover, Browse and Search; no new network API was added for recommendations.
- `RecommendationEngine.build` (pure Kotlin, unit-tested) combines those candidates with the real local library: statuses, personal ratings, favourites, genres, studios, formats, tags and release years. The six sections are:
  - **Because You Watched** - up to two strongest rated/completed/watching/on-hold anchors, matching genres and studios (up to 5 picks).
  - **Similar Anime** - closest metadata matches (genres, tags, studio, format) to the higher-rated anchors (up to 5 picks).
  - **Popular In Your Favourite Genres** - catalog candidates in the viewer's most frequent genres (up to 5 picks).
  - **Trending This Season** - provider order preserved for titles airing now or released this season (up to 5 picks).
  - **Hidden Gems** - candidates at index 7 or later in the provider's popular+seasonal pool with a provider rating of at least 7.8 (up to 5 picks).
  - **Continue Exploring** - adjacent themes, followed studios, frequent formats and nearby eras (up to 5 picks).
- Every title already in the library is excluded (not only completed/watching), disliked/hidden titles are blocked, a Like adds a +2.0 score boost, and both anime ids and normalised titles are de-duplicated across sections. Each pick carries a generated reason naming the shared genres/studio/tags/genre count/rating or provider order behind it.
- Picks are cached per provider (`recommendation_cache`, key `recs_v1_<PROVIDER>`). The cache is read only when all three provider calls fail, and cached picks are re-filtered against the current library and feedback. There is no remote ranking, no tracking of viewing behaviour beyond the local library, and no claim of learning or AI.
- `NEW_SEASON` and matching-interests (`RECOMMENDATION`) notification toggles exist in the settings UI, but no background feed is wired, so nothing is posted for them.

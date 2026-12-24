# AniBasic

**Your anime. Your journey.**

![AniBasic 1.4.0 - Your anime. Your journey.](docs/images/hero.png)

AniBasic is a native Android anime discovery and tracking app built with Kotlin, Jetpack Compose and Material 3, wrapped in its own artwork-first design language ("Ink & Ember"). It brings **AniList**, **MyAnimeList** and **Kitsu** together behind one domain model and an offline-first Room database. Posters are resolved from **AniList** only (MAL and Kitsu titles are matched to their AniList cover), and AniList sign-in happens inside the app.

> Version 2.3.2 - Poster resolution and sign-in update: **BetterPoster is removed** and every poster is resolved from **AniList** only (MAL and Kitsu catalog titles are matched to their AniList cover by ID or title and cached in Room), and **AniList sign-in now happens inside the app** in a WebView sheet that intercepts the redirect, with a paste-redirect fallback. AniList sign-in works out of the box: AniBasic ships its own AniList API client ID, so tapping Connect opens AniList's login page inside the app (enter your AniList username and password there) and redirects straight back; a build-time `ANIBASIC_ANILIST_CLIENT_ID` still overrides it. Includes the 2.2.0 V8 color worlds and AMOLED true-black fix, and the 2.0.x Phase 3 UI overhaul and reliability passes. 210 unit tests; verified via GitHub Actions (unit tests + debug APK). No device/emulator visual or sign-in QA was available; details are tracked in `PROGRESS.md` and `AUDIT_REPORT.md`. Earlier: Version 1.4.0 - **Floating Cinematic Interface** redesign. Every screen, dialog, sheet, loading state and the bottom navigation now share one premium cinematic system: floating translucent panels over a soft pre-blurred artwork backdrop, one shape scale (panels 24dp, cards 20dp, controls 16dp, sheets 28dp top corners, pills and a fully rounded floating navigation bar), one ember-derived gradient family, **Poppins** headings with **Roboto** body text, and layout-matched poster skeletons instead of spinners on every screen. All features, Room v5, providers and stored data are unchanged. Earlier: 1.3.0 added the cinematic launch, Release Calendar, Smart Recommendations, Custom Collections, Smart Notifications and Profile customisation; 1.2.1 added credit profiles; 1.2.0 added the details overhaul, trailer switch, status badges and search revamp; 1.1.0 rebuilt the UI.

![Discover, My Library and Details in the Floating Cinematic Interface](docs/images/showcase.png)

> Both images are **design renders** built from the app's real theme tokens and bundled fonts, not device screenshots - no emulator or device was available in the build environment.

## Design language — Floating Cinematic (Ink & Ember)
- **Deep ink canvases** (`#08090C` / `#101217`) with warm porcelain text (`#F3EEE4`) and an ember accent (`#F0A94B`). A warm-paper light mode mirrors it.
- **Poppins** for headings, screen titles and important labels, **Roboto** for body text, descriptions, metadata and long-form content - both bundled under the SIL Open Font License (`docs/OFL_Poppins.txt`, `docs/OFL_Roboto.txt`).
- **One shape scale and one gradient family** - `AniRadius` (compact 12dp, control 16dp, card 20dp, panel 24dp, sheet 28dp), pills at 50% and the bottom bar fully rounded; every gradient (primary buttons, selected navigation, focus stroke, panel sheen, hero/backdrop scrims, featured wash) comes from `AniGradients`, derived from the active accent.
- **Floating translucent layers over a soft blurred backdrop** - cards, header panels, inputs, sheets, list rows and the bottom bar are translucent floating surfaces with a hairline border, a restrained top sheen and a soft shadow. Behind them `CinematicBackdrop` draws a pre-blurred, cached 64x96 version of the focused artwork under a tonal scrim so text stays readable; foreground artwork and text are never blurred. Minimal style and the Solid background turn the backdrop off; the blur is never applied per list item or in real time.
- **A distinct layout per section** rather than one repeated poster grid, unified by the same floating header panels, shapes, typography and motion.
- **Layout-matched skeletons on every screen** - Discover, Search, Library, Details, Calendar, Profile, Collections, Recommendations, Notifications, the related-anime rail and the credit profile sheet all render poster-shaped shimmer bones that cross-fade into real artwork. There are no spinners or mascots in the UI, every skeleton screen shares one shimmer clock, and all motion collapses to static tonal blocks under reduced motion.
- **Cinematic launch** - one short logo reveal per cold start (deep charcoal, a warm ember light, a thin streak, the emblem and wordmark, then Discover) plays over the already-loading app and becomes a still title card under reduced motion.
- **Readable status colours** — Watching green, Planned blue, Completed purple, On Hold amber, Dropped red — shown only for anime you actually track, with separate dark- and light-theme hues.

## Sections
| Tab / entry | What it does |
|---|---|
| **Discover** | Featured hero with artwork-tinted atmosphere, Continue Watching, Trending, This Season, All-Time Popular, Recently Updated, a **For You** rail ranked by your library's genre affinity, and a **Recommended for you** entry into Smart Recommendations. Section order/visibility is configurable. |
| **Search** | Prominent search field with debounce and stale-request cancellation across AniList, MyAnimeList and Kitsu; recent searches, suggestions, genre chips, a filter sheet (multi-select genres, year, season, format, airing status, minimum rating, sort) and lazy paginated results with deduplicated pages and real tracking badges. |
| **Library** | A cinematic personal collection: floating header panel with library stats (titles, episodes watched, mean score), a gradient **Collections** shortcut tile, in-library search, status filters (Watching, Completed, Planned, On Hold, Dropped), sort, grid/list toggle, floating list rows with poster, progress and status badges, plus your own curated shelves. |
| **Calendar** | Airing calendar for titles in **Watching**, built from AniList airing schedules and shown in local time: Month, Week and Upcoming views, next-episode countdown, title filter, hide/unhide, offline cache, refresh and explicit empty/unavailable states. Tapping a release opens Details. |
| **Profile** | Editable identity (avatar, banner, display name, bio, favourite anime/genres/character/studio), library stats (completed, watching, planned, episodes, estimated watch time at 24 min/episode, top genres, most-watched year), privacy toggles, an Activity link, connected accounts, sync history and shortcuts to Edit profile, Notifications, Settings and Appearance. |
| **Recommendations** (from Discover) | Six local, explainable sections - Because You Watched, Similar Anime, Popular In Your Favourite Genres, Trending This Season, Hidden Gems and Continue Exploring - computed on-device from library metadata and catalog candidates. Like, Dislike, Hide, Add to Planned, Add to collection, open Details or Refresh. |
| **Collections** (from Library) | Create, edit and delete custom collections (name, description, optional https cover image, accent colour, optional public flag), add titles from your library or from Recommendations, remove them and reorder manually. Deleting a collection never deletes library entries. |
| **Notifications** (from Profile) | Android 13+ permission prompt, master switch, category toggles, reminder lead time (5-120 min), check frequency (1-24 h), quiet hours, selected-titles-only mode, channel list and recent delivery log. Background checks use WorkManager and verified schedules of titles in Watching. |
| **Activity** (from Profile) | Recent episode timeline, current streak, status counts, average rating, genre and monthly breakdown, and a watch-time estimate (24 min/episode heuristic) - all built from real progress and library rows. Keeps the bottom bar when opened. |
| **Details** | Full-bleed artwork hero, formatted synopsis (paragraphs, bold/italic, no raw HTML), trailer card (switchable off in Settings), related-anime rail from provider relations, credits for authors, studios, characters with voice actors and staff (tap for an info sheet with the provider description, top works and voiced characters), tracking controls, numeric episode jump plus +/- stepper, rating, favourites and notes. |
| **Browse / Settings / Appearance** | Full-screen catalogue browsing, account + sync settings (including **Show Anime Trailers**), and a complete appearance studio (incl. poster fallback display: Text default or Artwork). |


## Build & run
```powershell
.\gradlew.bat :app:assembleDebug        # APK -> app/build/outputs/apk/debug/
.\gradlew.bat :app:testDebugUnitTest    # 210 unit tests
.\gradlew.bat :app:lintDebug            # Android Lint
```
`assembleDebug` automatically runs `exportVersionedDebugApk`, which copies the APK to `releases/v<versionName>/AniBasic-<versionName>-<buildType>.apk` and refuses to overwrite an existing file (see `AGENTS.md`). Current release: `releases/v2.3.2/AniBasic-2.3.2-debug.apk` (versionCode 14, debug variant `app.anibasic.android.debug`, SHA-256 `78368daa962bbde219959c789a7768d50ab5a0cabb8dd0a61b472a0ce9811601`). Earlier versioned APKs in `releases/` are preserved untouched.

## Credentials
No API secrets are bundled or hardcoded. AniList, MyAnimeList and Kitsu all work unauthenticated for catalogue browsing and search. To enable sign-in and sync, copy `secrets.properties.example` to `secrets.properties` (gitignored) or set environment variables prefixed with `ANIBASIC_`.

- AniList redirect URI default: `anibasic://anilist-callback`
- MyAnimeList redirect URI default: `anibasic://mal-callback`
- AniList sign-in uses AniBasic's bundled AniList API client ID (implicit grant, redirect URI `anibasic://anilist-callback`); set `ANIBASIC_ANILIST_CLIENT_ID` (and optionally `ANIBASIC_ANILIST_CLIENT_SECRET`) to override it at build time.

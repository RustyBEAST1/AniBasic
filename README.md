<div align="center">

# AniBasic

**Your anime. Your journey.**

[![Release](https://img.shields.io/badge/release-v1.4.0-F0A94B?style=for-the-badge&labelColor=101217)](https://github.com/RustyBEAST1/AniBasic/releases/tag/v1.4.0)
[![Android](https://img.shields.io/badge/Android-API%2026%E2%80%9336-3DDC97?style=for-the-badge&labelColor=101217)](app/build.gradle.kts)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2.0-B388FF?style=for-the-badge&labelColor=101217)](gradle/libs.versions.toml)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-5AA9FF?style=for-the-badge&labelColor=101217)](gradle/libs.versions.toml)
[![Tests](https://img.shields.io/badge/unit%20tests-172%20passing-3DDC97?style=for-the-badge&labelColor=101217)](#build--run)

Track, discover, and plan anime across **AniList**, **MyAnimeList**, and **Kitsu** in one offline-first Android app — wrapped in the **Floating Cinematic (*Ink & Ember*)** interface.

[Download](#download--install) · [Features](#features) · [Screens](#screens) · [Design System](#design-system) · [Tech Stack](#tech-stack) · [Build & Run](#build--run) · [Credentials](#credentials)

<br />

<img src="docs/images/hero.png" alt="AniBasic 1.4.0 — Your anime. Your journey." width="100%" />

</div>

---

> **Latest Release — [v1.4.0 (Floating Cinematic Interface)](https://github.com/RustyBEAST1/AniBasic/releases/tag/v1.4.0)**  
> A unified visual redesign across every screen, dialog, sheet, skeleton state, and the floating bottom navigation bar.  
> [Download Debug APK (`AniBasic-1.4.0-debug.apk`)](https://github.com/RustyBEAST1/AniBasic/releases/download/v1.4.0/AniBasic-1.4.0-debug.apk) · Release build (unsigned): [`AniBasic-1.4.0-release.apk`](releases/v1.4.0/AniBasic-1.4.0-release.apk) · Local archive: [`releases/v1.4.0/`](releases/v1.4.0)

---

## Visual Showcase

<div align="center">
  <img src="docs/images/showcase.png" alt="Discover, My Library, and Details in the Floating Cinematic Interface" width="100%" />
  <p><em>Design renders built from AniBasic's real theme tokens and bundled fonts (Poppins &amp; Roboto).</em></p>
</div>

---

## Download & Install

1. Download the latest APK:
   - **Debug APK (signed, installs right away):** [`AniBasic-1.4.0-debug.apk`](https://github.com/RustyBEAST1/AniBasic/releases/download/v1.4.0/AniBasic-1.4.0-debug.apk) from [GitHub Releases v1.4.0](https://github.com/RustyBEAST1/AniBasic/releases/tag/v1.4.0) - 23.1 MB, debug-signed, installs alongside the release build as `app.anibasic.android.debug`. A copy also lives in the repo at [`releases/v1.4.0/`](releases/v1.4.0).
   - **Release APK (R8-minified):** [`AniBasic-1.4.0-release.apk`](releases/v1.4.0/AniBasic-1.4.0-release.apk) - 3.6 MB, minified and resource-shrunk. It is **unsigned** (no release keystore is configured), so Android only installs it after you sign it with your own key.
2. Open the `.apk` on your Android device (Android 8.0 / API 26 or newer) and allow installation from your browser or file manager if prompted.
3. Launch **AniBasic** - track offline immediately, or connect **AniList**, **MyAnimeList**, or **Kitsu** in **Settings**.

---

## Features

- **Multi-Provider Discovery & Sync** — Unifies **AniList**, **MyAnimeList**, and **Kitsu** behind one domain model and an offline-first **Room** (v5) database, with OAuth sign-in, sync history, and durable conflict tracking.
- **BetterPoster Artwork Resolution** — Uses **BetterPoster** as the preferred poster source with automatic, invisible fallbacks and optional typographic fallback tiles.
- **Offline-First Library & Custom Collections** — Filter by `Watching`, `Completed`, `Planned`, `On Hold`, or `Dropped`; sort, search, switch between grid and list views, and organize titles into custom curated shelves.
- **Airing Calendar & Smart Notifications** — Local-time **Month**, **Week**, and **Upcoming** airing views for `Watching` titles, backed by **WorkManager** reminders, lead-time controls, quiet hours, and a delivery log.
- **On-Device Smart Recommendations** — Six explainable rails (*Because You Watched*, *Similar Anime*, *Popular In Your Favourite Genres*, *Trending This Season*, *Hidden Gems*, *Continue Exploring*) computed locally from your library metadata.
- **Rich Details & Activity Timeline** — Formatted synopses, toggleable trailers, relation rails, interactive character/VA/staff credit sheets, numeric episode stepper, and watch-time/streak analytics.
- **Deep Personalization** — Editable profile (avatar, banner, bio, favourites) and a full Appearance Studio covering theme modes (`System`, `Light`, `Dark`, `AMOLED`), accent palettes, backdrop styles, glass intensity, font scaling, card radii, and poster fallback display.

---

## Screens

| Section | Purpose |
|---|---|
| **Discover** | Featured hero with artwork-tinted atmosphere, *Continue Watching*, *Trending*, *This Season*, *All-Time Popular*, *Recently Updated*, a genre-affinity *For You* rail, and *Smart Recommendations* (configurable order & visibility). |
| **Search** | Debounced search across AniList, MyAnimeList, and Kitsu with recent queries, genre chips, multi-filter sheet (genres, year, season, format, airing status, minimum rating, sort), and deduplicated pagination. |
| **Library** | Floating stats header (titles, episodes watched, mean score), **Collections** shortcut, in-library search, status pills, sort, grid/list toggle, and status badges. |
| **Calendar** | Airing schedule for `Watching` titles in local time with Month, Week, and Upcoming modes, next-episode countdowns, hide/unhide controls, and offline caching. |
| **Profile** | Editable identity, watch-time estimate (`24 min/ep`), top genres, most-watched year, privacy toggles, connected accounts, sync history, and shortcuts to **Activity**, **Notifications**, **Settings**, and **Appearance**. |
| **Details** | Full-bleed hero, clean HTML-free synopsis, optional trailer card, related titles, tappable author/studio/character/staff sheets, tracking controls, episode `+/-` & numeric jump, rating, and notes. |
| **Collections & Recommendations** | Custom shelves (cover URL, accent color, manual reorder) that never delete underlying library entries, plus interactive recommendation feedback (`Like`, `Dislike`, `Hide`, quick-add). |

---

## Design System

AniBasic uses the **Floating Cinematic (*Ink & Ember*)** design language:

- **Ink & Ember Palette** — Deep ink canvases (`#08090C` / `#101217`) with warm porcelain typography (`#F3EEE4`) and an ember accent (`#F0A94B`), mirrored by a warm-paper light theme (`#F2EEE6`) and pure black `AMOLED` mode.
- **Typography** — **Poppins** for headings and labels paired with **Roboto** for body copy and metadata (both bundled under the SIL Open Font License).
- **Translucent Floating Layers** — Cards, panels, inputs, sheets, and the pill-shaped bottom navigation float over `CinematicBackdrop`, a pre-blurred, cached artwork wash behind a tonal scrim (disabled automatically in Minimal style or Solid background mode).
- **Zero-Spinner Loading & Reduced Motion** — Every screen renders layout-matched poster shimmer skeletons on a shared clock, collapsing to static tonal blocks when reduced motion is active, alongside a short cold-start logo reveal.

<details>
<summary><strong>Design tokens, shape scale &amp; status colors</strong></summary>

| Token Group | Values |
|---|---|
| **Shape Scale (`AniRadius`)** | `compact` `12dp` · `control` `16dp` · `card` `20dp` *(configurable `16–24dp`)* · `panel` `24dp` · `sheet` `28dp` top corners · pills &amp; nav bar `50%` |
| **Dark Palette** | Background `#08090C` · Surface `#101217` · Variant `#171A21` · Elevated `#1D212A` · OnBackground `#F3EEE4` |
| **Light Palette** | Background `#F2EEE6` · Surface `#FFFFFF` · Variant `#E8E3D9` · Elevated `#FFFCF7` · OnBackground `#14151A` |
| **Status Hues (Dark / Light)** | Watching `#3DDC97` / `#0B7A52` · Planned `#5AA9FF` / `#1A5FC4` · Completed `#B388FF` / `#6437BD` · On Hold `#F5B04C` / `#955600` · Dropped `#F26D6D` / `#C22B2B` |
| **Gradient Family (`AniGradients`)** | Primary CTAs, selected nav, focus strokes, panel sheens, hero/backdrop scrims, and featured washes derived from the active accent |

</details>

---

## Tech Stack

| Layer | Technologies |
|---|---|
| **Language & Build** | Kotlin `2.2.0` · AGP `8.11.1` · KSP · Compile/Target SDK `36` · Min SDK `26` |
| **UI** | Jetpack Compose (`2025.06.01` BOM) · Material 3 · Navigation Compose |
| **DI & Async** | Hilt `2.56.2` · Kotlin Coroutines `1.10.2` · WorkManager `2.10.2` |
| **Persistence** | Room `2.7.2` (schema v5 with explicit migrations) · DataStore Preferences |
| **Networking & Media** | Retrofit `2.11.0` · OkHttp `4.12.0` · Kotlinx Serialization `1.8.1` · Coil `2.7.0` · Chrome Custom Tabs (`androidx.browser`) |
| **Testing** | JUnit 4 · Robolectric · MockWebServer · Turbine · Room Testing |

---

## Build & Run

**Windows (PowerShell):**
```powershell
.\gradlew.bat :app:assembleDebug        # Builds debug APK -> app/build/outputs/apk/debug/
.\gradlew.bat :app:assembleRelease      # Builds R8-minified release APK -> app/build/outputs/apk/release/
.\gradlew.bat :app:testDebugUnitTest    # Runs all 172 unit tests (20 test files)
.\gradlew.bat :app:lintDebug            # Runs Android Lint
```

**macOS / Linux:**
```bash
./gradlew :app:assembleDebug
./gradlew :app:assembleRelease
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
```

> [!NOTE]
> `assembleDebug` and `assembleRelease` automatically invoke `exportVersionedDebugApk` / `exportVersionedReleaseApk`, exporting the APK to `releases/v<versionName>/AniBasic-<versionName>-<buildType>.apk` and refusing to overwrite an existing build (see [`AGENTS.md`](AGENTS.md)). The release APK is unsigned because the project has no release signing config; see [`CONTRIBUTING.md`](CONTRIBUTING.md) for release-build notes.

---

## Credentials

No API secrets are bundled or hardcoded. **AniList**, **MyAnimeList**, and **Kitsu** all work unauthenticated for catalogue browsing and search.

To enable OAuth sign-in and library sync, copy [`secrets.properties.example`](secrets.properties.example) to `secrets.properties` (gitignored) or set environment variables prefixed with `ANIBASIC_`:

<details>
<summary><strong>Configuration keys &amp; default redirect URIs</strong></summary>

```properties
ANILIST_CLIENT_ID=
ANILIST_CLIENT_SECRET=
ANILIST_REDIRECT_URI=anibasic://anilist-callback

MAL_CLIENT_ID=
MAL_REDIRECT_URI=anibasic://mal-callback

KITSU_CLIENT_ID=
KITSU_CLIENT_SECRET=
```

</details>

---

<details>
<summary><strong>Release History</strong></summary>

- **v1.4.0** — *Floating Cinematic Interface* redesign across all screens, sheets, dialogs, skeletons, and navigation; Room v5, features, and stored data preserved.
- **v1.3.0** — Cinematic launch reveal, Release Calendar, Smart Recommendations, Custom Collections, Smart Notifications, and Profile customization.
- **v1.2.1** — Interactive character, voice actor, author, and staff credit profile sheets.
- **v1.2.0** — Details screen overhaul, trailer toggle in Settings, tracking status badges, and search revamp.
- **v1.1.0** — Initial UI rebuild.

</details>

---

<div align="center">
  <sub>Bundled typography: <a href="docs/OFL_Poppins.txt">Poppins</a> &amp; <a href="docs/OFL_Roboto.txt">Roboto</a> (SIL Open Font License).</sub><br />
  <sub>Built with ❤️ in Kotlin &amp; Jetpack Compose • <a href="CONTRIBUTING.md">Contributing</a> • <a href="https://github.com/RustyBEAST1/AniBasic/issues">Report an Issue</a></sub>
</div>

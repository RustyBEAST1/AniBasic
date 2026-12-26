# Contributing to AniBasic

Thank you for your interest in **AniBasic**!

## Development Setup
1. Clone the repository:
   ```bash
   git clone https://github.com/RustyBEAST1/AniBasic.git
   ```
2. Open the project in Android Studio (JDK 17+, Android SDK 36).
3. *(Optional)* Copy `secrets.properties.example` to `secrets.properties` and add your AniList / MyAnimeList / Kitsu OAuth credentials if testing account sync. Never commit real secrets - `secrets.properties` is gitignored, and environment variables prefixed with `ANIBASIC_` work too.
4. Build and run unit tests:
   ```powershell
   .\gradlew.bat :app:testDebugUnitTest
   .\gradlew.bat :app:assembleDebug
   ```

## Guidelines
- Keep **BetterPoster** as the preferred displayed poster artwork source, with the existing fallbacks kept invisible.
- Preserve offline-first Room data (schema v5) and the existing AniList / MyAnimeList / Kitsu sync flows.
- Follow the centralized Floating Cinematic ("Ink & Ember") design system in `ui/theme/` - colours, gradients, surfaces, shapes and typography come from `AniGradients`, `AniSurfaces`, `AniRadius` and `Type`, not hardcoded values in screens.
- Run `:app:testDebugUnitTest` before opening a pull request.

## Building a release APK
Release builds enable R8 minification and resource shrinking and are exported by the Gradle finalizer:

```powershell
.\gradlew.bat :app:assembleRelease
```

The APK is written to `releases/v<versionName>/AniBasic-<versionName>-release.apk` (alongside the debug build in the same folder). The export refuses to overwrite an existing APK, so bump `versionName` and `versionCode` in `app/build.gradle.kts` before building a new one. The project has no release signing config, so the output is an unsigned release APK unless you supply your own keystore.

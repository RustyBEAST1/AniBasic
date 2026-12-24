package app.anibasic.android.core

import app.anibasic.android.BuildConfig

/**
 * Single source of truth for API base URLs and local credential configuration.
 * Credentials are injected via BuildConfig from local.properties, secrets.properties,
 * gradle.properties, or environment variables (never hardcoded or logged).
 */
object ApiConfig {
    const val ANILIST_GRAPHQL_BASE_URL = "https://graphql.anilist.co/"
    const val ANILIST_AUTH_URL = "https://anilist.co/api/v2/oauth/authorize"
    const val ANILIST_TOKEN_URL = "https://anilist.co/api/v2/oauth/token"

    const val MAL_API_BASE_URL = "https://api.myanimelist.net/"
    const val MAL_AUTH_URL = "https://myanimelist.net/v1/oauth2/authorize"
    const val MAL_TOKEN_URL = "https://myanimelist.net/v1/oauth2/token"

    const val KITSU_BASE_URL = "https://kitsu.io/"
    const val KITSU_TOKEN_URL = "https://kitsu.io/api/oauth/token"

    /**
     * AniBasic's own registered AniList API client (implicit grant, redirect
     * `anibasic://anilist-callback`), so AniList sign-in works out of the box like other AniList
     * clients. A client ID injected from local configuration still takes priority.
     */
    private const val BUNDLED_ANILIST_CLIENT_ID = "61341"

    val anilistClientId: String
        get() = BuildConfig.ANILIST_CLIENT_ID.trim().ifEmpty { BUNDLED_ANILIST_CLIENT_ID }

    // A client secret only belongs to a build-provided client ID; the bundled client uses the
    // implicit grant and never sends a secret.
    val anilistClientSecret: String
        get() = if (BuildConfig.ANILIST_CLIENT_ID.trim().isNotEmpty()) BuildConfig.ANILIST_CLIENT_SECRET.trim() else ""
    val anilistRedirectUri: String get() = BuildConfig.ANILIST_REDIRECT_URI.trim()

    val malClientId: String get() = BuildConfig.MAL_CLIENT_ID.trim()
    val malRedirectUri: String get() = BuildConfig.MAL_REDIRECT_URI.trim()

    val kitsuClientId: String get() = BuildConfig.KITSU_CLIENT_ID.trim()
    val kitsuClientSecret: String get() = BuildConfig.KITSU_CLIENT_SECRET.trim()

    val isAniListConfigured: Boolean get() = anilistClientId.isNotEmpty()
    val isMalConfigured: Boolean get() = malClientId.isNotEmpty()
}

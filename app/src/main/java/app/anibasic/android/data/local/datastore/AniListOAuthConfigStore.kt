package app.anibasic.android.data.local.datastore

import app.anibasic.android.core.ApiConfig
import javax.inject.Inject
import javax.inject.Singleton

/**
 * AniList OAuth client settings used for sign-in. A client ID injected into the build from
 * secrets.properties / environment variables wins; otherwise the ID the user saved on this
 * device is used, so sign-in works without a local build configuration. The client ID is not a
 * secret; no client secret is stored on device (the on-device flow uses AniList's implicit grant).
 */
data class AniListOAuthConfig(
    val clientId: String,
    val redirectUri: String,
    val clientSecret: String? = null,
    val fromBuild: Boolean = false,
)

@Singleton
class AniListOAuthConfigStore @Inject constructor(
    private val store: KeyValueStore,
) {
    /** On-device client ID saved from Settings, or null when none is saved. */
    suspend fun getLocal(): AniListOAuthConfig? {
        val clientId = store.get(KEY_CLIENT_ID)?.trim().orEmpty()
        if (clientId.isEmpty()) return null
        val redirectUri = store.get(KEY_REDIRECT_URI)?.trim().orEmpty()
            .ifEmpty { DEFAULT_REDIRECT_URI }
        return AniListOAuthConfig(
            clientId = clientId,
            redirectUri = redirectUri,
            clientSecret = null,
            fromBuild = false,
        )
    }

    suspend fun saveLocal(clientId: String, redirectUri: String) {
        val trimmedId = clientId.trim()
        if (trimmedId.isEmpty()) return
        store.put(KEY_CLIENT_ID, trimmedId)
        store.put(KEY_REDIRECT_URI, redirectUri.trim().ifEmpty { DEFAULT_REDIRECT_URI })
    }

    suspend fun clearLocal() {
        store.removeAll(listOf(KEY_CLIENT_ID, KEY_REDIRECT_URI))
    }

    /** Effective config for sign-in, preferring the build-time client ID when present. */
    suspend fun effective(): AniListOAuthConfig? {
        val buildClientId = ApiConfig.anilistClientId
        if (buildClientId.isNotEmpty()) {
            return AniListOAuthConfig(
                clientId = buildClientId,
                redirectUri = ApiConfig.anilistRedirectUri.ifEmpty { DEFAULT_REDIRECT_URI },
                clientSecret = ApiConfig.anilistClientSecret.takeIf { it.isNotEmpty() },
                fromBuild = true,
            )
        }
        return getLocal()
    }

    companion object {
        const val DEFAULT_REDIRECT_URI = "anibasic://anilist-callback"
        private const val KEY_CLIENT_ID = "oauth_anilist_client_id"
        private const val KEY_REDIRECT_URI = "oauth_anilist_redirect_uri"
    }
}

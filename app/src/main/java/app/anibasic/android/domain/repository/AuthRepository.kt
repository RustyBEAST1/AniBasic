package app.anibasic.android.domain.repository

import app.anibasic.android.core.AppResult
import app.anibasic.android.domain.model.AuthLaunch
import app.anibasic.android.domain.model.ConnectedAccount
import app.anibasic.android.domain.model.Provider
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    fun observeAccounts(): Flow<List<ConnectedAccount>>
    suspend fun getAccount(provider: Provider): ConnectedAccount?
    suspend fun getConnectedProviders(): Set<Provider>

    /** Prepares the provider's login step. AniList/MAL return a browser URL; Kitsu returns CREDENTIAL_EXCHANGE. */
    suspend fun beginAuth(provider: Provider): AppResult<AuthLaunch>
    /** Handles the anibasic:// OAuth redirect, validates state for PKCE, exchanges codes, and saves tokens. */
    suspend fun handleRedirect(uri: String): AppResult<ConnectedAccount>
    /** Kitsu's currently supported public OAuth grant. Credentials are exchanged once and never persisted. */
    suspend fun signInWithPassword(provider: Provider, identifier: String, password: String): AppResult<ConnectedAccount>
    suspend fun refreshAccount(provider: Provider): AppResult<ConnectedAccount>
    suspend fun disconnect(provider: Provider)

    /**
     * Returns a valid access token, refreshing it when it is close to expiry. Tokens are held in an
     * Android Keystore-encrypted vault and never stored in Room or logged.
     */
    suspend fun getAccessToken(provider: Provider): AppResult<String>
}
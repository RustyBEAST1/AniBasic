package app.anibasic.android.ui.screens.settings

import app.anibasic.android.core.AppResult
import app.anibasic.android.data.local.dao.UserPreferencesDao
import app.anibasic.android.data.local.datastore.KeyValueStore
import app.anibasic.android.data.local.entity.UserPreferencesEntity
import app.anibasic.android.domain.model.AuthLaunch
import app.anibasic.android.domain.model.ConflictResolution
import app.anibasic.android.domain.model.ConnectedAccount
import app.anibasic.android.domain.model.Provider
import app.anibasic.android.domain.model.SyncConflict
import app.anibasic.android.domain.model.SyncOutcome
import app.anibasic.android.domain.model.SyncRecord
import app.anibasic.android.domain.model.SyncTrigger
import app.anibasic.android.domain.repository.AuthRepository
import app.anibasic.android.domain.repository.SyncRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf

internal class FakeSettingsPrefsDao : UserPreferencesDao {
    val state = MutableStateFlow<UserPreferencesEntity?>(null)
    override fun observe(): Flow<UserPreferencesEntity?> = state
    override suspend fun get(): UserPreferencesEntity? = state.value
    override suspend fun upsert(entity: UserPreferencesEntity) {
        state.value = entity
    }
}

/** In-memory DataStore stand-in with failure and gate hooks for busy/failure ViewModel tests. */
internal class FakeSettingsKeyValueStore : KeyValueStore {
    val values = mutableMapOf<String, String>()
    val puts = mutableListOf<String>()
    var failRemove = false
    val failPutKeys = mutableSetOf<String>()
    var putGate: CompletableDeferred<Unit>? = null

    override suspend fun get(key: String): String? = values[key]

    override suspend fun put(key: String, value: String) {
        putGate?.await()
        if (key in failPutKeys) throw IllegalStateException("disk full")
        puts += key
        values[key] = value
    }

    override suspend fun remove(key: String) {
        if (failRemove) throw IllegalStateException("disk full")
        values.remove(key)
    }

    override suspend fun removeAll(keys: Collection<String>) {
        keys.forEach { values.remove(it) }
    }
}

internal class FakeSettingsAuthRepository : AuthRepository {
    val accounts = MutableStateFlow<List<ConnectedAccount>>(emptyList())
    val disconnectCalls = mutableListOf<Provider>()
    var failDisconnect = false
    var disconnectGate: CompletableDeferred<Unit>? = null

    override fun observeAccounts(): Flow<List<ConnectedAccount>> = accounts

    override suspend fun getAccount(provider: Provider): ConnectedAccount? =
        accounts.value.firstOrNull { it.provider == provider }

    override suspend fun getConnectedProviders(): Set<Provider> =
        accounts.value.map { it.provider }.toSet()

    override suspend fun beginAuth(provider: Provider): AppResult<AuthLaunch> =
        error("beginAuth unused in Settings tests")

    override suspend fun handleRedirect(uri: String): AppResult<ConnectedAccount> =
        error("handleRedirect unused in Settings tests")

    override suspend fun signInWithPassword(
        provider: Provider,
        identifier: String,
        password: String,
    ): AppResult<ConnectedAccount> = error("signInWithPassword unused in Settings tests")

    override suspend fun refreshAccount(provider: Provider): AppResult<ConnectedAccount> =
        error("refreshAccount unused in Settings tests")

    override suspend fun disconnect(provider: Provider) {
        disconnectCalls += provider
        disconnectGate?.await()
        if (failDisconnect) throw IllegalStateException("network down")
        accounts.value = accounts.value.filterNot { it.provider == provider }
    }

    override suspend fun getAccessToken(provider: Provider): AppResult<String> =
        error("getAccessToken unused in Settings tests")
}

internal class FakeSettingsSyncRepository : SyncRepository {
    override fun observeHistory(provider: Provider?): Flow<List<SyncRecord>> = flowOf(emptyList())
    override fun observeConflicts(unresolvedOnly: Boolean): Flow<List<SyncConflict>> = flowOf(emptyList())
    override suspend fun getUnresolvedConflict(conflictId: Long): SyncConflict? = null
    override suspend fun sync(provider: Provider?, trigger: SyncTrigger): AppResult<SyncOutcome> =
        error("sync unused in Settings tests")
    override suspend fun resolveConflict(conflictId: Long, resolution: ConflictResolution): AppResult<Unit> =
        error("resolveConflict unused in Settings tests")
}

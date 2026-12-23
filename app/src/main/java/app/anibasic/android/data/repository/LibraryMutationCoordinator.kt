package app.anibasic.android.data.repository

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Serialises short local library write transactions across user edits and sync/conflict apply steps.
 *
 * Never hold this lock across network calls: callers perform remote work first, then take the
 * coordinator only around the database compare-and-set transaction that applies the result.
 */
@Singleton
class LibraryMutationCoordinator @Inject constructor() {
    private val mutex = Mutex()

    suspend fun <T> withLock(block: suspend () -> T): T = mutex.withLock { block() }
}

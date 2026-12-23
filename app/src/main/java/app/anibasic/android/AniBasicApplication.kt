package app.anibasic.android

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import app.anibasic.android.core.runSuspendCatching
import app.anibasic.android.data.repository.PreferencesRepositoryImpl
import app.anibasic.android.domain.repository.Phase3Repository
import app.anibasic.android.notifications.NotificationScheduler
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.HiltAndroidApp
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class AniBasicApplication : Application(), ImageLoaderFactory {

    @Inject
    lateinit var preferencesRepository: PreferencesRepositoryImpl

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface ApplicationEntryPoint {
        fun phase3Repository(): Phase3Repository
    }

    override fun onCreate() {
        super.onCreate()
        appScope.launch {
            preferencesRepository.loadExtras()
            runSuspendCatching {
                val entry = EntryPointAccessors.fromApplication(
                    this@AniBasicApplication,
                    ApplicationEntryPoint::class.java,
                )
                NotificationScheduler.sync(
                    this@AniBasicApplication,
                    entry.phase3Repository().getNotificationSettings(),
                )
            }
        }
    }

    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.20)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("coil_artwork_cache"))
                    .maxSizeBytes(150L * 1024L * 1024L)
                    .build()
            }
            .crossfade(true)
            .build()
}

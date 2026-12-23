package app.anibasic.android.notifications

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import app.anibasic.android.core.runSuspendCatching
import app.anibasic.android.domain.model.NotificationSettings
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.TimeUnit

@EntryPoint
@InstallIn(SingletonComponent::class)
interface NotificationEntryPoint {
    fun notificationEngine(): NotificationEngine
}

/** Periodic background pass; plain CoroutineWorker so no extra Hilt-WorkManager artifact is needed. */
class AniBasicNotificationWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val engine = EntryPointAccessors.fromApplication(
            applicationContext,
            NotificationEntryPoint::class.java,
        ).notificationEngine()
        return runSuspendCatching {
            engine.createChannels()
            engine.runCheck()
            Result.success()
        }.getOrElse { Result.retry() }
    }
}

/** Keeps the single periodic notification pass in step with the saved settings. */
object NotificationScheduler {
    const val UNIQUE_WORK_NAME = "anibasic_notification_check"

    fun sync(context: Context, settings: NotificationSettings) {
        val workManager = WorkManager.getInstance(context)
        if (!settings.masterEnabled) {
            workManager.cancelUniqueWork(UNIQUE_WORK_NAME)
            return
        }
        val intervalHours = settings.frequencyHours.coerceIn(1, 24).toLong()
        val request = PeriodicWorkRequestBuilder<AniBasicNotificationWorker>(intervalHours, TimeUnit.HOURS)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build(),
            )
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.MINUTES)
            .build()
        workManager.enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }
}

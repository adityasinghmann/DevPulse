package io.github.adityasinghmann.devpulse.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import io.github.adityasinghmann.devpulse.data.repository.DevPulseRepository
import java.util.concurrent.TimeUnit

/** Background refresh every few hours, then an evening check on whether the streak is at risk. */
@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val repository: DevPulseRepository,
    private val notifier: StreakNotifier,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val report = repository.sync()
        if (report.allFailed && runAttemptCount < MAX_RETRIES) return Result.retry()
        notifier.notifyIfStreakAtRisk(repository.streak())
        return Result.success()
    }

    companion object {
        private const val UNIQUE_NAME = "devpulse-periodic-sync"
        private const val MAX_RETRIES = 3

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<SyncWorker>(3, TimeUnit.HOURS)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .setRequiresBatteryNotLow(true)
                        .build(),
                )
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(UNIQUE_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}

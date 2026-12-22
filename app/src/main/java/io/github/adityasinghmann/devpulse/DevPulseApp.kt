package io.github.adityasinghmann.devpulse

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import dagger.hilt.android.HiltAndroidApp
import io.github.adityasinghmann.devpulse.work.StreakNotifier
import io.github.adityasinghmann.devpulse.work.SyncWorker
import javax.inject.Inject

@HiltAndroidApp
class DevPulseApp : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        StreakNotifier.createChannel(this)
        SyncWorker.schedule(this)
    }
}

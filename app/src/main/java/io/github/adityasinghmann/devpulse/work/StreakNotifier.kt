package io.github.adityasinghmann.devpulse.work

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.adityasinghmann.devpulse.MainActivity
import io.github.adityasinghmann.devpulse.R
import io.github.adityasinghmann.devpulse.data.settings.SettingsStore
import io.github.adityasinghmann.devpulse.domain.StreakStats
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StreakNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settings: SettingsStore,
    private val clock: Clock,
) {

    /**
     * After 7 pm, if there is a live streak but nothing logged today, nudge once per day.
     * Kept as a pure decision ([shouldNotify]) plus a side effect, so the rule is unit-testable.
     */
    suspend fun notifyIfStreakAtRisk(stats: StreakStats) {
        val today = LocalDate.now(clock)
        val now = LocalTime.now(clock)
        if (!shouldNotify(stats, now, today.toEpochDay(), settings.lastReminderDay())) return
        if (!canPostNotifications()) return
        post(stats.current)
        settings.setLastReminderDay(today.toEpochDay())
    }

    private fun canPostNotifications(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission") // checked in canPostNotifications()
    private fun post(streak: Int) {
        val intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pending = PendingIntent.getActivity(
            context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_pulse)
            .setContentTitle("Your $streak-day streak ends at midnight")
            .setContentText("One submission or commit keeps it alive.")
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    companion object {
        const val CHANNEL_ID = "streak_reminders"
        private const val NOTIFICATION_ID = 1001
        private val REMINDER_AFTER: LocalTime = LocalTime.of(19, 0)

        fun shouldNotify(stats: StreakStats, now: LocalTime, todayEpochDay: Long, lastReminderDay: Long): Boolean =
            stats.current > 0 &&
                stats.today == 0 &&
                !now.isBefore(REMINDER_AFTER) &&
                lastReminderDay != todayEpochDay

        fun createChannel(context: Context) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.channel_streak_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply { description = context.getString(R.string.channel_streak_description) }
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }
}

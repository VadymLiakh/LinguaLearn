package ua.kpi.lingualearn.reminder

import android.Manifest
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
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.flow.first
import ua.kpi.lingualearn.LinguaApp
import ua.kpi.lingualearn.MainActivity
import ua.kpi.lingualearn.R
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.TimeUnit

/** Розрахунок часу до наступного нагадування (чиста функція — покрита модульним тестом). */
object ReminderTime {
    /** Мілісекунди від [now] до найближчого моменту hour:minute у часовому поясі [tz] (сьогодні або завтра). */
    fun millisUntil(now: Long, hour: Int, minute: Int, tz: TimeZone = TimeZone.getDefault()): Long {
        val target = Calendar.getInstance(tz).apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now) add(Calendar.DAY_OF_YEAR, 1)
        }
        return target.timeInMillis - now
    }
}

/**
 * Планувальник щоденного нагадування на WorkManager.
 * WorkManager переживає перезапуск пристрою і сам обирає момент з урахуванням режиму енергозбереження.
 */
object ReminderScheduler {
    private const val WORK_NAME = "daily_reminder"

    fun schedule(context: Context, enabled: Boolean, hour: Int, minute: Int) {
        val wm = WorkManager.getInstance(context)
        if (!enabled) {
            wm.cancelUniqueWork(WORK_NAME)
            return
        }
        val delay = ReminderTime.millisUntil(System.currentTimeMillis(), hour, minute)
        val request = PeriodicWorkRequestBuilder<ReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .build()
        // UPDATE: при зміні часу замінюємо розклад, не створюючи дублікатів.
        wm.enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
    }
}

/** Фонова задача: показує сповіщення, лише якщо сьогодні ще не було занять. */
class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val container = (applicationContext as LinguaApp).container
        val todayXp = container.progress.observeTodayXp().first()
        val streak = container.progress.observeStats().first().currentStreak
        if (todayXp == 0) Notifications.showReminder(applicationContext, streak)
        return Result.success()
    }
}

object Notifications {
    private const val CHANNEL_ID = "reminders"
    private const val REMINDER_ID = 1001

    fun canPost(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "Нагадування про заняття", NotificationManager.IMPORTANCE_DEFAULT)
            channel.description = "Щоденне нагадування, якщо сьогодні ще не було занять"
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    fun reminderText(streak: Int): String = when {
        streak >= 2 -> "Не переривайте серію: вже $streak дн. поспіль! Кілька хвилин практики збережуть її."
        else -> "Кілька хвилин сьогодні: одна тема слів або граматики."
    }

    fun showReminder(context: Context, streak: Int) {
        if (!canPost(context)) return
        ensureChannel(context)
        val intent = Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pending = PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("LinguaLearn: час позайматися")
            .setContentText(reminderText(streak))
            .setStyle(NotificationCompat.BigTextStyle().bigText(reminderText(streak)))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        @Suppress("MissingPermission")
        NotificationManagerCompat.from(context).notify(REMINDER_ID, notification)
    }
}

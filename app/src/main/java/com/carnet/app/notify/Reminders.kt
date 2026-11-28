package com.carnet.app.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.carnet.app.MainActivity
import com.carnet.app.R
import com.carnet.app.data.Repo
import com.carnet.app.logic.Engine
import java.time.LocalDate
import java.util.concurrent.TimeUnit

object Reminders {
    private const val CHANNEL = "reminders"
    const val EXTRA_ODOMETER = "odometer"

    fun setup(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Maintenance reminders", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Service, document and odometer reminders"
            }
        )
        WorkManager.getInstance(ctx).enqueueUniquePeriodicWork(
            "carnet-daily",
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<ReminderWorker>(12, TimeUnit.HOURS).build(),
        )
    }

    fun canPost(ctx: Context): Boolean =
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED &&
            NotificationManagerCompat.from(ctx).areNotificationsEnabled()

    /** Posts any reminder not sent yet. Alerts are only marked as sent once they could be posted. */
    @Synchronized
    fun check(ctx: Context, today: LocalDate = LocalDate.now()) {
        val repo = Repo.get(ctx)
        val d = repo.data.value
        if (!d.settings.onboarded || !canPost(ctx)) return
        val fr = d.settings.lang == "fr"
        val alerts = Engine.pendingAlerts(d, today)
        alerts.forEach { a ->
            post(ctx, a.keys.first().hashCode(), if (fr) a.titleFr else a.titleEn, if (fr) a.bodyFr else a.bodyEn, odometer = false)
        }
        val nudge = Engine.needsNudge(d, today)
        if (nudge) {
            post(
                ctx, 7_000_001,
                if (fr) "Quel est votre kilométrage ?" else "What's your odometer reading?",
                if (fr) "Un relevé par semaine garde les rappels d'entretien précis." else "A weekly reading keeps maintenance reminders accurate.",
                odometer = true,
            )
        }
        if (alerts.isNotEmpty() || nudge) repo.update { cur ->
            cur.copy(
                firedAlerts = (cur.firedAlerts + alerts.flatMap { it.keys }).distinct().takeLast(400),
                lastNudge = if (nudge) today.toString() else cur.lastNudge,
            )
        }
    }

    private fun post(ctx: Context, id: Int, title: String, body: String, odometer: Boolean) {
        val intent = Intent(ctx, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra(EXTRA_ODOMETER, odometer)
        val pi = PendingIntent.getActivity(ctx, id, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_notif)
            .setColor(0xFF1C69D4.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        runCatching { NotificationManagerCompat.from(ctx).notify(id, n) }
    }
}

class ReminderWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        Reminders.check(applicationContext)
        return Result.success()
    }
}

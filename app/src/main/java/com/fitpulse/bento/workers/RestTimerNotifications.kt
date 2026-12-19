package com.fitpulse.bento.workers

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object RestTimerNotifications {
    private const val notificationId = 251
    private const val workName = "rest-timer-complete"

    fun start(context: Context, seconds: Int) {
        val manager = context.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel("rest_timer", "Workout rest timer", NotificationManager.IMPORTANCE_LOW)
            )
        }
        val endTime = System.currentTimeMillis() + seconds * 1_000L
        val notification = NotificationCompat.Builder(context, "rest_timer")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle("Rest timer · next set")
            .setContentText("Your next set starts in")
            .setWhen(endTime)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()
        if (manager.areNotificationsEnabled()) manager.notify(notificationId, notification)

        val request = OneTimeWorkRequestBuilder<RestTimerWorker>()
            .setInitialDelay(seconds.toLong(), TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(workName, ExistingWorkPolicy.REPLACE, request)
    }

    fun stop(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(workName)
        context.getSystemService(NotificationManager::class.java).cancel(notificationId)
    }

    fun showComplete(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        if (manager.areNotificationsEnabled()) {
            manager.notify(
                notificationId,
                NotificationCompat.Builder(context, "rest_timer")
                    .setSmallIcon(android.R.drawable.ic_media_play)
                    .setContentTitle("Rest complete")
                    .setContentText("You're ready for your next set.")
                    .setAutoCancel(true)
                    .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                    .build()
            )
        }
    }
}

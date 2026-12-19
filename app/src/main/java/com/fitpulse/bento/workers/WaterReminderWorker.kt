package com.fitpulse.bento.workers

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.fitpulse.bento.R
import java.time.LocalTime

class WaterReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val settings = applicationContext.getSharedPreferences("fitpulse_settings", Context.MODE_PRIVATE)
        if (settings.getBoolean("workout_active", false)) return Result.success()
        val now = LocalTime.now()
        val quietStart = settings.getInt("quiet_start", 22)
        val quietEnd = settings.getInt("quiet_end", 7)
        val hour = now.hour
        val quiet = if (quietStart > quietEnd) hour >= quietStart || hour < quietEnd
        else hour in quietStart until quietEnd
        if (quiet) return Result.success()

        val manager = applicationContext.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel("water_reminders", "Water reminders", NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
        val notification = NotificationCompat.Builder(applicationContext, "water_reminders")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("A little water, a lot of momentum")
            .setContentText("Take a quick sip and keep your hydration streak going.")
            .setAutoCancel(true)
            .build()
        if (manager.areNotificationsEnabled()) manager.notify(250, notification)
        return Result.success()
    }
}

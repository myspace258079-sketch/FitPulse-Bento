package com.fitpulse.bento.workers

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class RestTimerWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        RestTimerNotifications.showComplete(applicationContext)
        return Result.success()
    }
}

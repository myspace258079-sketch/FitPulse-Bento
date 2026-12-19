package com.fitpulse.bento.workers

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class BackupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        // Local-first backup is deliberately a no-op until a user-configured destination exists.
        return Result.success()
    }
}

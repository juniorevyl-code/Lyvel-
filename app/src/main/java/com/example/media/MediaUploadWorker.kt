package com.example.media

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

@Suppress("unused")
class MediaUploadWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val outcome = PendingUploadCoordinator.processPendingQueue(applicationContext)
        return if (outcome.needsNetworkRetry) {
            Result.retry()
        } else {
            Result.success()
        }
    }
}

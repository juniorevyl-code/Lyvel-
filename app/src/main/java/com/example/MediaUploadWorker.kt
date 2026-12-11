package com.example.media

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class MediaUploadWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        return Result.success()
    }
}

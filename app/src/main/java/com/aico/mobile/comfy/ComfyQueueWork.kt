package com.aico.mobile.comfy

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.aico.mobile.AicoApplication
import java.util.concurrent.TimeUnit

class ComfyQueueWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as? AicoApplication ?: return Result.failure()
        return runCatching {
            app.graph.comfy.awaitInitialized()
            app.graph.comfy.reconcileNow()
            Result.success()
        }.getOrElse {
            Result.retry()
        }
    }
}

object ComfyQueueWork {
    private const val UNIQUE_NAME = "aico-comfy-reconcile"

    fun schedule(context: Context) {
        val request = PeriodicWorkRequestBuilder<ComfyQueueWorker>(
            15,
            TimeUnit.MINUTES,
        ).setConstraints(
            Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build(),
        ).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            UNIQUE_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_NAME)
    }
}
